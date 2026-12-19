package ma.uir.awd.config;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import org.hibernate.Session;
import org.hibernate.Transaction;

import ma.uir.awd.entity.Maintenance;
import ma.uir.awd.entity.MaintenanceCorrection;
import ma.uir.awd.entity.Rental;
import ma.uir.awd.entity.Reservation;
import ma.uir.awd.entity.User;
import ma.uir.awd.entity.Vehicle;
import ma.uir.awd.entity.VehicleCategory;
import ma.uir.awd.metier.service.MaintenanceService;
import ma.uir.awd.metier.service.impl.MaintenanceServiceImpl;

public final class HibernateMaintenanceServiceIntegrationTest {
    private static final LocalDateTime START = LocalDateTime.of(2030, 1, 1, 8, 0);
    private static final BigDecimal COST = new BigDecimal("25.00");

    private final MaintenanceService service = new MaintenanceServiceImpl();
    private VehicleCategory category;
    private Vehicle vehicle;
    private User customer;
    private User admin;
    private Reservation reservation;
    private Rental rental;

    public static void main(String[] args) {
        var test = new HibernateMaintenanceServiceIntegrationTest();
        try {
            test.run();
        } finally {
            try {
                test.cleanUp();
            } finally {
                HibernateUtil.shutdown();
            }
        }
    }

    private void run() {
        transact(this::createFixture);
        Long vehicleId = vehicle.getId();
        reject(IllegalStateException.class, "confirmed reservation",
                () -> schedule(START.plusHours(1), START.plusHours(2)));
        reject(IllegalStateException.class, "active rental",
                () -> schedule(START.plusHours(4), START.plusHours(5)));

        // An overdue ACTIVE rental must continue blocking
        // maintenance beyond its planned return time.
        reject(IllegalStateException.class, "active rental",
                () -> schedule(START.plusHours(8), START.plusHours(9)));

        Long prior = schedule(START.minusHours(2), START);
        Long adjacent = schedule(START.minusHours(3), START.minusHours(2));
        reject(IllegalStateException.class, "planned maintenance",
                () -> schedule(START.minusHours(3), START.minusHours(1)));
        reject(IllegalStateException.class, "confirmed reservation",
                () -> service.updatePlannedMaintenance(prior, START, START.plusHours(1),
                        "Inspection", COST, 10, null));
        service.updatePlannedMaintenance(prior, START.minusHours(2), START,
                "Updated", COST, 11, null);
        service.cancelPlannedMaintenance(adjacent);
        Long replacement = schedule(START.minusHours(3), START.minusHours(2));
        service.completeMaintenance(prior);
        reject(IllegalStateException.class, "PLANNED", () -> service.cancelPlannedMaintenance(prior));
        reject(IllegalStateException.class, "COMPLETED",
                () -> service.correctCompletedMaintenance(adjacent, "cost", "30.00", "Receipt", admin.getId()));
        reject(IllegalArgumentException.class, "active administrator",
                () -> service.correctCompletedMaintenance(prior, "cost", "30.00", "Receipt", customer.getId()));
        reject(IllegalArgumentException.class, "reason",
                () -> service.correctCompletedMaintenance(prior, "cost", "30.00", " ", admin.getId()));
        reject(IllegalArgumentException.class, "must change",
                () -> service.correctCompletedMaintenance(prior, "cost", "25", "Receipt", admin.getId()));
        service.correctCompletedMaintenance(prior, "cost", "30", "Supplier receipt", admin.getId());
        service.correctCompletedMaintenance(prior, "notes", "Verified", "Inspection log", admin.getId());

        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Maintenance completed = session.get(Maintenance.class, prior);
            List<MaintenanceCorrection> audits = session.createQuery(
                    "from MaintenanceCorrection where maintenance.id = :id order by id",
                    MaintenanceCorrection.class).setParameter("id", prior).list();
            if (completed.getStatus() != Maintenance.Status.COMPLETED
                    || completed.getCost().compareTo(new BigDecimal("30.00")) != 0
                    || completed.getMileage() != 11 || !completed.getStartDate().equals(START.minusHours(2))
                    || !"Verified".equals(completed.getNotes()) || audits.size() != 2
                    || !"cost".equals(audits.get(0).getFieldName())
                    || !"25.00".equals(audits.get(0).getOldValue())
                    || !"30.00".equals(audits.get(0).getNewValue())
                    || !"Supplier receipt".equals(audits.get(0).getReason())
                    || !admin.getId().equals(audits.get(0).getApprovedByUser().getId())
                    || audits.get(0).getCorrectedAt() == null
                    || audits.get(1).getOldValue() != null
                    || session.get(Maintenance.class, adjacent).getStatus() != Maintenance.Status.CANCELLED
                    || !service.getVehicleMaintenanceHistory(vehicleId).equals(List.of(prior, replacement, adjacent))) {
                throw new AssertionError("Maintenance history or audit data differs from expected values");
            }
        }
        verifyConcurrentScheduling();
        verifyMaintenanceStatus();
        System.out.println("Maintenance service integration: passed");
    }

    private void verifyMaintenanceStatus() {
        LocalDateTime now = LocalDateTime.now();
        // The earlier fixture rental takes place in 2030, outside this window.
        Long current = schedule(now.minusMinutes(5), now.plusMinutes(30));
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            if (session.get(Vehicle.class, vehicle.getId()).getStatus() != Vehicle.Status.MAINTENANCE) {
                throw new AssertionError("Current maintenance must mark vehicle unavailable");
            }
        }
        service.completeMaintenance(current);
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            if (session.get(Vehicle.class, vehicle.getId()).getStatus() != Vehicle.Status.AVAILABLE) {
                throw new AssertionError("Completed maintenance must release vehicle");
            }
        }
        System.out.println("PASS: Current maintenance and completion synchronize vehicle state");
    }

    private void verifyConcurrentScheduling() {
        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        LocalDateTime windowStart = START.minusDays(5);
        LocalDateTime windowEnd = windowStart.plusHours(1);

        java.util.concurrent.Callable<Boolean> request = () -> {
            ready.countDown();

            if (!start.await(10, TimeUnit.SECONDS)) {
                throw new IllegalStateException(
                        "Concurrent maintenance start timed out");
            }

            try {
                schedule(windowStart, windowEnd);
                return true;
            } catch (IllegalStateException conflict) {
                if (!conflict.getMessage().contains("planned maintenance")) {
                    throw conflict;
                }
                return false;
            }
        };

        try {
            Future<Boolean> first = executor.submit(request);
            Future<Boolean> second = executor.submit(request);

            if (!ready.await(10, TimeUnit.SECONDS)) {
                throw new AssertionError(
                        "Maintenance workers did not become ready");
            }

            start.countDown();

            boolean firstSucceeded = first.get(30, TimeUnit.SECONDS);
            boolean secondSucceeded = second.get(30, TimeUnit.SECONDS);

            if (firstSucceeded == secondSucceeded) {
                throw new AssertionError(
                        "Expected exactly one successful maintenance request");
            }

            try (Session session = HibernateUtil
                    .getSessionFactory().openSession()) {

                Long count = session.createQuery(
                        "select count(m.id) from Maintenance m "
                        + "where m.vehicle.id = :vehicleId "
                        + "and m.status = :status "
                        + "and m.startDate = :start "
                        + "and m.endDate = :end",
                        Long.class)
                        .setParameter("vehicleId", vehicle.getId())
                        .setParameter("status", Maintenance.Status.PLANNED)
                        .setParameter("start", windowStart)
                        .setParameter("end", windowEnd)
                        .getSingleResult();

                if (count != 1L) {
                    throw new AssertionError(
                            "Concurrent requests created duplicate maintenance");
                }
            }

            System.out.println(
                    "PASS: Concurrent maintenance scheduling permits one request");

        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(
                    "Concurrency test interrupted", interrupted);
        } catch (ExecutionException | TimeoutException failure) {
            throw new IllegalStateException(
                    "Concurrency test failed", failure);
        } finally {
            executor.shutdownNow();
        }
    }

    private Long schedule(LocalDateTime start, LocalDateTime end) {
        return service.scheduleMaintenance(vehicle.getId(), start, end, "Inspection", COST, 10, null);
    }

    private void createFixture(Session session) {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        category = new VehicleCategory("Maintenance test " + suffix, null);
        session.persist(category);
        vehicle = new Vehicle(category, "Toyota", "Corolla", "M-" + suffix,
                Vehicle.FuelType.HYBRID, Vehicle.Gearbox.AUTOMATIC, 5, COST, 10);
        session.persist(vehicle);
        customer = new User("Test customer", suffix + "-customer@example.invalid",
                "test", User.Role.CUSTOMER, START.minusDays(1));
        admin = new User("Test admin", suffix + "-admin@example.invalid",
                "test", User.Role.ADMIN, START.minusDays(1));
        session.persist(customer);
        session.persist(admin);
        reservation = new Reservation(customer, vehicle, START, START.plusHours(2), COST, START.minusDays(1));
        reservation.setStatus(Reservation.Status.CONFIRMED);
        session.persist(reservation);
        rental = new Rental(reservation, admin, START.plusHours(4), START.plusHours(6), 10, BigDecimal.TEN);
        session.persist(rental);
    }

    private void cleanUp() {
        if (vehicle == null || vehicle.getId() == null) {
            return;
        }
        transact(session -> {
            List<Long> maintenanceIds = new ArrayList<>(service.getVehicleMaintenanceHistory(vehicle.getId()));
            for (Long id : maintenanceIds) {
                session.createQuery("delete from MaintenanceCorrection where maintenance.id = :id")
                        .setParameter("id", id).executeUpdate();
                session.delete(session.load(Maintenance.class, id));
            }
            session.delete(rental);
            session.delete(reservation);
            session.delete(vehicle);
            session.delete(category);
            session.delete(customer);
            session.delete(admin);
        });
    }

    private static void transact(Consumer<Session> action) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Transaction transaction = session.beginTransaction();
            try {
                action.accept(session);
                transaction.commit();
            } finally {
                if (transaction.isActive()) {
                    transaction.rollback();
                }
            }
        }
    }

    private static void reject(Class<? extends RuntimeException> type, String message, Runnable action) {
        try {
            action.run();
        } catch (RuntimeException failure) {
            if (type.isInstance(failure) && failure.getMessage().contains(message)) {
                return;
            }
            throw failure;
        }
        throw new AssertionError("Expected rejection: " + message);
    }
}
