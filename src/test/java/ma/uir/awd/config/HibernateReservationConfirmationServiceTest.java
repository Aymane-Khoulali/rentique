package ma.uir.awd.config;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import ma.uir.awd.entity.Reservation;
import ma.uir.awd.entity.User;
import ma.uir.awd.entity.Vehicle;
import ma.uir.awd.entity.VehicleCategory;
import ma.uir.awd.metier.service.impl.ReservationCreationRepository;
import ma.uir.awd.metier.service.impl.ReservationConfirmationRepository;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;

public final class HibernateReservationConfirmationServiceTest {

    private HibernateReservationConfirmationServiceTest() {
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    public static void main(String[] args) {
        String suffix = UUID.randomUUID()
                .toString().substring(0, 8);

        SessionFactory factory = HibernateUtil.getSessionFactory();

        Long categoryId = null;
        Long vehicleId = null;
        Long customerId = null;
        Long firstId = null;
        Long secondId = null;

        int passed = 0;

        try {
            try (Session session = factory.openSession()) {
                Transaction tx = session.beginTransaction();

                try {
                    VehicleCategory category =
                            new VehicleCategory(
                                    "Confirm Test " + suffix,
                                    "Temporary test category"
                            );
                    session.persist(category);

                    Vehicle vehicle = new Vehicle(
                            category,
                            "Toyota",
                            "Corolla",
                            "CONF-" + suffix,
                            Vehicle.FuelType.HYBRID,
                            Vehicle.Gearbox.AUTOMATIC,
                            5,
                            new BigDecimal("350.00"),
                            12000
                    );
                    session.persist(vehicle);

                    User customer = new User(
                            "Confirmation Test Customer",
                            "confirm-" + suffix + "@example.invalid",
                            "TEST_ONLY_NOT_A_REAL_PASSWORD_HASH",
                            User.Role.CUSTOMER,
                            LocalDateTime.now()
                    );
                    session.persist(customer);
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

            require(categoryId != null
                    && vehicleId != null
                    && customerId != null,
                    "Test fixture creation failed");
            passed++;
            System.out.println("PASS: Test fixtures created");

            ReservationCreationRepository creator =
                    new ReservationCreationRepository();

            ReservationConfirmationRepository confirmer =
                    new ReservationConfirmationRepository();

            firstId = creator.create(
                    customerId,
                    vehicleId,
                    LocalDateTime.of(2027, 3, 10, 10, 0),
                    LocalDateTime.of(2027, 3, 15, 10, 0)
            );

            secondId = creator.create(
                    customerId,
                    vehicleId,
                    LocalDateTime.of(2027, 3, 12, 10, 0),
                    LocalDateTime.of(2027, 3, 17, 10, 0)
            );

            require(firstId != null && secondId != null,
                    "Reservation IDs missing");
            passed++;
            System.out.println(
                    "PASS: Two overlapping PENDING reservations created"
            );

            confirmer.confirm(firstId);
            passed++;
            System.out.println("PASS: First reservation confirmed");

            boolean conflictRejected = false;
            try {
                confirmer.confirm(secondId);
            } catch (IllegalStateException expected) {
                conflictRejected = true;
            }

            require(conflictRejected,
                    "Overlapping reservation was confirmed");
            passed++;
            System.out.println(
                    "PASS: Overlapping confirmation rejected"
            );

            try (Session session = factory.openSession()) {
                Reservation first =
                        session.get(Reservation.class, firstId);

                Reservation second =
                        session.get(Reservation.class, secondId);

                require(first != null
                        && first.getStatus()
                        == Reservation.Status.CONFIRMED,
                        "First reservation status incorrect");
                passed++;
                System.out.println(
                        "PASS: First status persisted as CONFIRMED"
                );

                require(second != null
                        && second.getStatus()
                        == Reservation.Status.PENDING,
                        "Rejected reservation status changed");
                passed++;
                System.out.println(
                        "PASS: Second status remains PENDING"
                );
            }

            boolean duplicateRejected = false;
            try {
                confirmer.confirm(firstId);
            } catch (IllegalStateException expected) {
                duplicateRejected = true;
            }

            require(duplicateRejected,
                    "Already confirmed reservation accepted");
            passed++;
            System.out.println(
                    "PASS: Duplicate confirmation rejected"
            );

            boolean missingRejected = false;
            try {
                confirmer.confirm(-1L);
            } catch (IllegalArgumentException expected) {
                missingRejected = true;
            }

            require(missingRejected,
                    "Invalid reservation ID accepted");
            passed++;
            System.out.println(
                    "PASS: Invalid reservation ID rejected"
            );

            require(passed == 8,
                    "Expected 8 checks, got " + passed);

        } finally {
            try {
                if (categoryId != null) {
                    try (Session session = factory.openSession()) {
                        Transaction tx = session.beginTransaction();

                        try {
                            if (firstId != null) {
                                session.createNativeQuery(
                                        "DELETE FROM reservations "
                                      + "WHERE id = :id"
                                )
                                .setParameter("id", firstId)
                                .executeUpdate();
                            }

                            if (secondId != null) {
                                session.createNativeQuery(
                                        "DELETE FROM reservations "
                                      + "WHERE id = :id"
                                )
                                .setParameter("id", secondId)
                                .executeUpdate();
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
                "Hibernate Reservation confirmation: "
                        + passed + " passed, 0 failed"
        );
    }
}
