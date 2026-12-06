package ma.uir.awd.config;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.hibernate.Session;
import org.hibernate.Transaction;

import ma.uir.awd.entity.Rental;
import ma.uir.awd.entity.Reservation;
import ma.uir.awd.entity.User;
import ma.uir.awd.entity.Vehicle;
import ma.uir.awd.metier.service.VehicleCategoryService;
import ma.uir.awd.metier.service.VehicleService;
import ma.uir.awd.metier.service.impl.VehicleCategoryServiceImpl;
import ma.uir.awd.metier.service.impl.VehicleServiceImpl;

public final class HibernateFleetServiceIntegrationTest {
    private static final BigDecimal RATE = new BigDecimal("450.00");

    public static void main(String[] args) {
        VehicleCategoryService categories = new VehicleCategoryServiceImpl();
        VehicleService vehicles = new VehicleServiceImpl();
        String suffix = UUID.randomUUID().toString().substring(0, 12);
        String name = "Fleet regression " + suffix;
        String plate = "TEST-" + suffix;

        try {
            Long category = categories.createCategory(" " + name + " ", null);
            reject(IllegalArgumentException.class, () -> categories.createCategory(name, null));
            categories.updateCategory(category, name + " updated", "Regression");
            reject(IllegalArgumentException.class, () -> categories.isCategoryActive(null));
            reject(IllegalArgumentException.class, () -> categories.isCategoryActive(Long.MAX_VALUE));

            Long vehicle = vehicles.createVehicle(category, "Toyota", "Yaris", plate,
                    "HYBRID", "AUTOMATIC", 5, RATE, 100, null);
            reject(IllegalArgumentException.class, () -> vehicles.createVehicle(category,
                    "Toyota", "Yaris", plate, "HYBRID", "AUTOMATIC", 5, RATE, 100, null));
            reject(IllegalArgumentException.class, () -> vehicles.isVehicleActive(Long.MAX_VALUE));
            categories.deactivateCategory(category);
            check(!categories.isCategoryActive(category) && categories.listCategoryIds().contains(category));
            reject(IllegalStateException.class, () -> vehicles.createVehicle(category,
                    "Toyota", "Yaris", plate + "B", "HYBRID", "AUTOMATIC", 5, RATE, 100, null));
            categories.reactivateCategory(category);

            try (Session session = HibernateUtil.getSessionFactory().openSession()) {
                Transaction tx = session.beginTransaction();
                LocalDateTime now = LocalDateTime.now().withNano(0);
                User customer = new User("Fleet test customer", suffix + "@example.test", "test",
                        User.Role.CUSTOMER, now);
                User agent = new User("Fleet test agent", "agent-" + suffix + "@example.test", "test",
                        User.Role.AGENT, now);
                Vehicle record = session.get(Vehicle.class, vehicle);
                record.setStatus(Vehicle.Status.MAINTENANCE);
                Reservation reservation = new Reservation(customer, record, now.plusDays(1),
                        now.plusDays(2), RATE, now);
                reservation.setStatus(Reservation.Status.CONFIRMED);
                session.persist(customer);
                session.persist(agent);
                session.persist(reservation);
                tx.commit();

                reject(IllegalStateException.class, () -> vehicles.deactivateVehicle(vehicle));
                reject(IllegalStateException.class, () -> categories.deactivateCategory(category));
                tx = session.beginTransaction();
                reservation.setStatus(Reservation.Status.PICKED_UP);
                Rental rental = new Rental(reservation, agent, now, now.plusDays(2), 100, BigDecimal.ONE);
                session.persist(rental);
                tx.commit();

                reject(IllegalStateException.class, () -> vehicles.deactivateVehicle(vehicle));
                reject(IllegalStateException.class, () -> categories.deactivateCategory(category));
            }

            reject(IllegalStateException.class, () -> vehicles.updateVehicle(
                    vehicle, category, "Toyota", "Yaris", plate, "HYBRID", "AUTOMATIC", 5, RATE, 99, null));
            reject(IllegalStateException.class, () -> vehicles.updateVehicle(
                    vehicle, category, "Toyota", "Yaris Cross", plate,
                    "HYBRID", "AUTOMATIC", 5, RATE.add(BigDecimal.TEN), 200, "/fleet/yaris.jpg"));

            try (Session session = HibernateUtil.getSessionFactory().openSession()) {
                Reservation reservation = session.createQuery(
                        "from Reservation where vehicle.id = :id", Reservation.class)
                        .setParameter("id", vehicle).getSingleResult();
                check(reservation.getAgreedDailyRate().compareTo(RATE) == 0);
                Transaction tx = session.beginTransaction();
                session.createQuery("delete from Rental where reservation.id = :id")
                        .setParameter("id", reservation.getId()).executeUpdate();
                session.delete(reservation);
                tx.commit();
            }

            reject(IllegalArgumentException.class, () -> vehicles.updateVehicle(
                    vehicle, category, "Toyota", "Yaris", plate, "HYBRID", "AUTOMATIC", 5, RATE, 99, null));

            vehicles.updateVehicle(vehicle, category, "Toyota", "Yaris Cross", plate,
                    "HYBRID", "AUTOMATIC", 5, RATE.add(BigDecimal.TEN), 200, "/fleet/yaris.jpg");

            try (Session session = HibernateUtil.getSessionFactory().openSession()) {
                Vehicle record = session.get(Vehicle.class, vehicle);
                check(record.getModel().equals("Yaris Cross") && record.getMileage() == 200);
                check(record.getStatus() == Vehicle.Status.MAINTENANCE && record.isActive());
            }

            vehicles.deactivateVehicle(vehicle);
            check(!vehicles.isVehicleActive(vehicle) && vehicles.listVehicleIds().contains(vehicle));
            vehicles.reactivateVehicle(vehicle);
            check(vehicles.isVehicleActive(vehicle));
            try (Session session = HibernateUtil.getSessionFactory().openSession()) {
                Vehicle record = session.get(Vehicle.class, vehicle);
                check(record.getStatus() == Vehicle.Status.MAINTENANCE);
                check(record.getCategory().getId().equals(category));
            }
            System.out.println("Fleet service integration: passed");
        } finally {
            try (Session session = HibernateUtil.getSessionFactory().openSession()) {
                Transaction tx = session.beginTransaction();
                session.createQuery("delete from Rental where reservation.id in "
                        + "(select r.id from Reservation r where r.vehicle.licensePlate = :plate)")
                        .setParameter("plate", plate).executeUpdate();
                session.createQuery("delete from Reservation where vehicle.id in "
                        + "(select v.id from Vehicle v where v.licensePlate = :plate)")
                        .setParameter("plate", plate).executeUpdate();
                session.createQuery("delete from Vehicle where licensePlate = :plate")
                        .setParameter("plate", plate).executeUpdate();
                session.createQuery("delete from VehicleCategory where name in (:names)")
                        .setParameterList("names", List.of(name, name + " updated")).executeUpdate();
                session.createQuery("delete from User where email in (:emails)")
                        .setParameterList("emails", List.of(
                                suffix + "@example.test", "agent-" + suffix + "@example.test")).executeUpdate();
                tx.commit();
            } finally {
                HibernateUtil.shutdown();
            }
        }
    }

    private static void reject(Class<? extends RuntimeException> type, Runnable operation) {
        try {
            operation.run();
        } catch (RuntimeException failure) {
            if (type.isInstance(failure)) {
                return;
            }
            throw failure;
        }
        throw new AssertionError("Expected " + type.getSimpleName());
    }

    private static void check(boolean condition) {
        if (!condition) {
            throw new AssertionError("Fleet service assertion failed");
        }
    }
}
