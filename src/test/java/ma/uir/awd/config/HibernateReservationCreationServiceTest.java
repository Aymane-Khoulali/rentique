package ma.uir.awd.config;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import ma.uir.awd.entity.Equipment;
import ma.uir.awd.entity.ReservationEquipment;
import ma.uir.awd.entity.Reservation;
import ma.uir.awd.entity.User;
import ma.uir.awd.entity.Vehicle;
import ma.uir.awd.entity.VehicleCategory;
import ma.uir.awd.metier.service.impl.ReservationCreationRepository;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;

public final class HibernateReservationCreationServiceTest {

    private HibernateReservationCreationServiceTest() {
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    public static void main(String[] args) {
        String suffix = UUID.randomUUID()
                .toString().substring(0, 8);

        SessionFactory factory =
                HibernateUtil.getSessionFactory();

        Long categoryId = null;
        Long vehicleId = null;
        Long customerId = null;
        Long reservationId = null;
        Long equipmentId = null;

        int passed = 0;

        try {
            // Create isolated test fixtures.
            try (Session session = factory.openSession()) {
                Transaction tx = session.beginTransaction();

                try {
                    VehicleCategory category =
                            new VehicleCategory(
                                    "Booking Test " + suffix,
                                    "Temporary test category"
                            );

                    session.persist(category);

                    Vehicle vehicle = new Vehicle(
                            category,
                            "Toyota",
                            "Corolla",
                            "TEST-" + suffix,
                            Vehicle.FuelType.HYBRID,
                            Vehicle.Gearbox.AUTOMATIC,
                            5,
                            new BigDecimal("350.00"),
                            12000
                    );

                    session.persist(vehicle);

                    User customer = new User(
                            "Booking Test Customer",
                            "booking-" + suffix + "@example.invalid",
                            "TEST_ONLY_NOT_A_REAL_PASSWORD_HASH",
                            User.Role.CUSTOMER,
                            LocalDateTime.now()
                    );

                    session.persist(customer);
                    Equipment equipment = new Equipment("GPS " + suffix, new BigDecimal("25.00"), Equipment.Kind.PHYSICAL);
                    session.persist(equipment);
                    equipmentId = equipment.getId();
                    session.flush();

                    categoryId = category.getId();
                    vehicleId = vehicle.getId();
                    customerId = customer.getId();

                    tx.commit();
                } catch (RuntimeException e) {
                    if (tx.isActive()) {
                        tx.rollback();
                    }
                    throw e;
                }
            }

            require(
                    categoryId != null
                    && vehicleId != null
                    && customerId != null,
                    "Fixture IDs missing"
            );

            System.out.println("PASS: Test fixtures created");
            passed++;

            ReservationCreationRepository repository =
                    new ReservationCreationRepository();

            LocalDateTime pickup =
                    LocalDateTime.of(2027, 2, 1, 10, 0);

            LocalDateTime plannedReturn =
                    LocalDateTime.of(2027, 2, 5, 10, 0);

            reservationId = repository.create(
                    customerId,
                    vehicleId,
                    pickup,
                    plannedReturn, java.util.List.of(equipmentId)
            );

            require(reservationId != null,
                    "Reservation ID missing");

            System.out.println("PASS: Reservation created");
            passed++;

            // Repeating the exact same booking must be idempotent.
            Long repeatedId = repository.create(
                    customerId, vehicleId, pickup, plannedReturn, java.util.List.of(equipmentId));

            require(reservationId.equals(repeatedId),
                    "Duplicate booking produced a different ID");

            System.out.println(
                    "PASS: Identical booking reuses existing reservation");
            passed++;

            try (Session session = factory.openSession()) {
                var items = session.createQuery("from ReservationEquipment e where e.reservation.id = :id", ReservationEquipment.class)
                        .setParameter("id", reservationId).list();
                require(items.size() == 1 && items.get(0).getEquipment().getId().equals(equipmentId)
                                && items.get(0).getAgreedDailyPrice().compareTo(new BigDecimal("25.00")) == 0,
                        "Equipment must be saved once at its agreed rate");
            }
            passed++;
            // Check the database, not only the returned identifier.
            try (Session session = factory.openSession()) {
                Long matchingCount = session.createQuery(
                        "select count(r.id) from Reservation r "
                      + "where r.customer.id = :customerId "
                      + "and r.vehicle.id = :vehicleId "
                      + "and r.pickupDate = :pickup "
                      + "and r.plannedReturnDate = :plannedReturn",
                        Long.class)
                        .setParameter("customerId", customerId)
                        .setParameter("vehicleId", vehicleId)
                        .setParameter("pickup", pickup)
                        .setParameter("plannedReturn", plannedReturn)
                        .getSingleResult();

                require(matchingCount == 1L,
                        "Duplicate booking created multiple database rows");
            }

            System.out.println(
                    "PASS: Only one matching reservation stored");
            passed++;

            try (Session session = factory.openSession()) {
                Reservation reservation = session.get(
                        Reservation.class,
                        reservationId
                );

                require(reservation != null,
                        "Committed reservation not found");

                System.out.println(
                        "PASS: Reservation persisted in MySQL"
                );
                passed++;

                require(
                        reservation.getStatus()
                                == Reservation.Status.PENDING,
                        "Initial reservation status incorrect"
                );

                System.out.println(
                        "PASS: Initial status is PENDING"
                );
                passed++;

                require(
                        reservation.getCustomer().getId()
                                .equals(customerId)
                        && reservation.getVehicle().getId()
                                .equals(vehicleId),
                        "Reservation relationships incorrect"
                );

                System.out.println(
                        "PASS: Customer and vehicle preserved"
                );
                passed++;

                require(
                        pickup.equals(reservation.getPickupDate())
                        && plannedReturn.equals(
                                reservation.getPlannedReturnDate()),
                        "Reservation dates incorrect"
                );

                System.out.println(
                        "PASS: Reservation dates preserved"
                );
                passed++;

                require(
                        reservation.getAgreedDailyRate()
                                .compareTo(
                                        new BigDecimal("350.00")
                                ) == 0,
                        "Agreed rate snapshot incorrect"
                );

                System.out.println(
                        "PASS: Agreed daily rate snapshot"
                );
                passed++;

                require(
                        reservation.getCreatedAt() != null,
                        "Creation timestamp missing"
                );

                System.out.println(
                        "PASS: Creation timestamp recorded"
                );
                passed++;
            }

            try {
                repository.create(
                        customerId,
                        vehicleId,
                        pickup,
                        pickup
                );
                throw new AssertionError(
                        "Invalid reservation dates accepted"
                );
            } catch (IllegalArgumentException expected) {
                System.out.println(
                        "PASS: Invalid date period rejected"
                );
                passed++;
            }

            require(passed == 12,
                    "Expected 12 checks, got " + passed);

        } finally {
            // Remove only records created by this test.
            // Child reservation must be deleted before its parents.
            try {
                if (categoryId != null) {
                    try (Session session = factory.openSession()) {
                        Transaction tx = session.beginTransaction();

                        try {
                            if (reservationId != null) {
                                session.createNativeQuery("DELETE FROM reservation_equipment WHERE reservation_id = :id")
                                        .setParameter("id", reservationId).executeUpdate();
                                session.createNativeQuery(
                                        "DELETE FROM reservations "
                                      + "WHERE id = :id"
                                )
                                .setParameter("id", reservationId)
                                .executeUpdate();
                            }

                            if (equipmentId != null) {
                                session.createNativeQuery("DELETE FROM equipment WHERE id = :id")
                                        .setParameter("id", equipmentId).executeUpdate();
                            }
                            if (vehicleId != null) {
                                session.createNativeQuery(
                                        "DELETE FROM vehicles "
                                      + "WHERE id = :id"
                                )
                                .setParameter("id", vehicleId)
                                .executeUpdate();
                            }

                            if (customerId != null) {
                                session.createNativeQuery(
                                        "DELETE FROM users "
                                      + "WHERE id = :id"
                                )
                                .setParameter("id", customerId)
                                .executeUpdate();
                            }

                            session.createNativeQuery(
                                    "DELETE FROM vehicle_categories "
                                  + "WHERE id = :id"
                            )
                            .setParameter("id", categoryId)
                            .executeUpdate();

                            tx.commit();
                        } catch (RuntimeException e) {
                            if (tx.isActive()) {
                                tx.rollback();
                            }
                            throw e;
                        }
                    }
                }
            } finally {
                HibernateUtil.shutdown();
            }
        }

        System.out.println(
                "Hibernate Reservation creation service: "
                        + passed + " passed, 0 failed"
        );
    }
}
