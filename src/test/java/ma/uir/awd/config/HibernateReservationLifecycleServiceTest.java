package ma.uir.awd.config;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import ma.uir.awd.entity.Reservation;
import ma.uir.awd.entity.User;
import ma.uir.awd.entity.Vehicle;
import ma.uir.awd.entity.VehicleCategory;
import ma.uir.awd.metier.service.ReservationService;
import ma.uir.awd.metier.service.impl.HibernateReservationService;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;

public final class HibernateReservationLifecycleServiceTest {

    private HibernateReservationLifecycleServiceTest() {
    }

    private static void require(
            boolean condition,
            String message
    ) {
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
            // Create temporary, isolated database records.
            try (Session session = factory.openSession()) {
                Transaction tx = session.beginTransaction();

                try {
                    VehicleCategory category = new VehicleCategory(
                            "Lifecycle " + suffix,
                            "Temporary lifecycle test"
                    );
                    session.persist(category);

                    Vehicle vehicle = new Vehicle(
                            category,
                            "Toyota",
                            "Corolla",
                            "LIFE-" + suffix,
                            Vehicle.FuelType.HYBRID,
                            Vehicle.Gearbox.AUTOMATIC,
                            5,
                            new BigDecimal("350.00"),
                            12000
                    );
                    session.persist(vehicle);

                    User customer = new User(
                            "Lifecycle Test Customer",
                            "lifecycle-" + suffix + "@example.invalid",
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

            ReservationService service =
                    new HibernateReservationService();

            LocalDateTime pickup =
                    LocalDateTime.of(2027, 4, 10, 10, 0);

            LocalDateTime end =
                    LocalDateTime.of(2027, 4, 15, 10, 0);

            require(
                    service.isVehicleAvailable(
                            vehicleId, pickup, end),
                    "New vehicle should be available"
            );
            passed++;
            System.out.println(
                    "PASS: Vehicle initially available"
            );

            firstId = service.createReservation(
                    customerId, vehicleId, pickup, end
            );

            require(firstId != null, "Creation failed");
            passed++;
            System.out.println(
                    "PASS: Reservation created through service"
            );

            service.confirmReservation(firstId);

            try (Session session = factory.openSession()) {
                Reservation reservation = session.get(
                        Reservation.class, firstId
                );
                require(
                        reservation.getStatus()
                                == Reservation.Status.CONFIRMED,
                        "Confirmation not persisted"
                );
            }
            passed++;
            System.out.println(
                    "PASS: Confirmation persisted"
            );

            require(
                    !service.isVehicleAvailable(
                            vehicleId, pickup, end),
                    "Confirmed period should be unavailable"
            );
            passed++;
            System.out.println(
                    "PASS: Confirmed period unavailable"
            );

            // Half-open date intervals: touching endpoints
            // do not overlap.
            require(
                    service.isVehicleAvailable(
                            vehicleId,
                            end,
                            end.plusDays(2)),
                    "Back-to-back period should be available"
            );
            passed++;
            System.out.println(
                    "PASS: Back-to-back period available"
            );

            service.cancelReservation(firstId);

            try (Session session = factory.openSession()) {
                Reservation reservation = session.get(
                        Reservation.class, firstId
                );
                require(
                        reservation.getStatus()
                                == Reservation.Status.CANCELLED
                                && reservation.getCancelledAt() != null,
                        "Cancellation state or timestamp missing"
                );
            }
            passed++;
            System.out.println(
                    "PASS: Cancellation and timestamp persisted"
            );

            require(
                    service.isVehicleAvailable(
                            vehicleId, pickup, end),
                    "Cancelled reservation should release period"
            );
            passed++;
            System.out.println(
                    "PASS: Cancelled period available again"
            );

            boolean repeatCancellationRejected = false;
            try {
                service.cancelReservation(firstId);
            } catch (IllegalStateException expected) {
                repeatCancellationRejected = true;
            }

            require(
                    repeatCancellationRejected,
                    "Repeated cancellation was accepted"
            );
            passed++;
            System.out.println(
                    "PASS: Repeated cancellation rejected"
            );

            secondId = service.createReservation(
                    customerId,
                    vehicleId,
                    pickup.plusDays(1),
                    end.plusDays(1)
            );

            boolean prematureExpirationRejected = false;
            try {
                service.expireElapsedReservation(secondId);
            } catch (IllegalStateException expected) {
                prematureExpirationRejected = true;
            }
            require(prematureExpirationRejected, "Future reservation was expired");
            passed++;
            System.out.println("PASS: Staff expiry rejects future reservations");

            service.confirmReservation(secondId);
            try (Session session = factory.openSession()) {
                Transaction tx = session.beginTransaction();
                Reservation noShow = session.get(Reservation.class, secondId);
                noShow.setPickupDate(LocalDateTime.now().minusDays(2));
                noShow.setPlannedReturnDate(LocalDateTime.now().minusDays(1));
                tx.commit();
            }
            service.expireElapsedReservation(secondId);


            try (Session session = factory.openSession()) {
                Reservation reservation = session.get(
                        Reservation.class, secondId
                );
                require(
                        reservation.getStatus()
                                == Reservation.Status.EXPIRED,
                        "Expiration not persisted"
                );
            }
            passed++;
            System.out.println(
                    "PASS: Elapsed confirmed reservation expired"
            );

            boolean repeatExpirationRejected = false;
            try {
                service.expireReservation(secondId);
            } catch (IllegalStateException expected) {
                repeatExpirationRejected = true;
            }

            require(
                    repeatExpirationRejected,
                    "Repeated expiration was accepted"
            );
            passed++;
            System.out.println(
                    "PASS: Repeated expiration rejected"
            );

            List<Long> customerReservations =
                    service.getCustomerReservationIds(customerId);

            require(
                    customerReservations.contains(firstId)
                            && customerReservations.contains(secondId),
                    "Customer reservation listing incomplete"
            );
            passed++;
            System.out.println(
                    "PASS: Customer reservation listing"
            );

            List<Long> vehicleReservations =
                    service.getVehicleReservationIds(vehicleId);

            require(
                    vehicleReservations.contains(firstId)
                            && vehicleReservations.contains(secondId),
                    "Vehicle reservation listing incomplete"
            );
            passed++;
            System.out.println(
                    "PASS: Vehicle reservation listing"
            );

            require(passed == 13,
                    "Expected 13 checks; got " + passed);

        } finally {
            // Delete only fixtures created by this test.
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
                "Hibernate Reservation lifecycle: "
                        + passed + " passed, 0 failed"
        );
    }
}
