package ma.uir.awd.config;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import ma.uir.awd.entity.Reservation;
import ma.uir.awd.entity.User;
import ma.uir.awd.entity.Vehicle;
import ma.uir.awd.entity.VehicleCategory;
import ma.uir.awd.metier.service.impl.HibernateReservationService;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;

public final class HibernateReservationConcurrencyTest {

    private HibernateReservationConcurrencyTest() {
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static String confirm(
            Long reservationId,
            CountDownLatch ready,
            CountDownLatch start
    ) throws Exception {

        ready.countDown();

        if (!start.await(10, TimeUnit.SECONDS)) {
            throw new IllegalStateException(
                    "Start signal timed out"
            );
        }

        try {
            new HibernateReservationService()
                    .confirmReservation(reservationId);

            return "CONFIRMED";

        } catch (IllegalStateException expected) {
            return "REJECTED";
        }
    }

    private static void delete(
            Session session,
            String table,
            Long id
    ) {
        if (id != null) {
            session.createNativeQuery(
                    "DELETE FROM " + table + " WHERE id = :id"
            )
            .setParameter("id", id)
            .executeUpdate();
        }
    }

    public static void main(String[] args) throws Exception {
        String suffix = UUID.randomUUID()
                .toString().substring(0, 8);

        SessionFactory factory = HibernateUtil.getSessionFactory();

        Long categoryId = null;
        Long vehicleId = null;
        Long customerId = null;
        Long otherCustomerId = null;
        Long otherReservationId = null;
        Long firstId = null;
        Long secondId = null;
        Long duplicateId = null;

        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        int passed = 0;

        try {
            try (Session session = factory.openSession()) {
                Transaction tx = session.beginTransaction();

                try {
                    VehicleCategory category =
                            new VehicleCategory(
                                    "Concurrent " + suffix,
                                    "Temporary test category"
                            );

                    session.persist(category);

                    Vehicle vehicle = new Vehicle(
                            category,
                            "Toyota",
                            "Corolla",
                            "RACE-" + suffix,
                            Vehicle.FuelType.HYBRID,
                            Vehicle.Gearbox.AUTOMATIC,
                            5,
                            new BigDecimal("350.00"),
                            12000
                    );

                    session.persist(vehicle);

                    User customer = new User(
                            "Concurrency Test Customer",
                            "race-" + suffix + "@example.invalid",
                            "TEST_ONLY_NOT_A_REAL_PASSWORD_HASH",
                            User.Role.CUSTOMER,
                            LocalDateTime.now()
                    );

                    session.persist(customer);

                    User otherCustomer = new User(
                            "Second Concurrency Test Customer",
                            "race-other-" + suffix + "@example.invalid",
                            "TEST_ONLY_NOT_A_REAL_PASSWORD_HASH",
                            User.Role.CUSTOMER,
                            LocalDateTime.now()
                    );
                    session.persist(otherCustomer);
                    session.flush();

                    categoryId = category.getId();
                    vehicleId = vehicle.getId();
                    customerId = customer.getId();
                    otherCustomerId = otherCustomer.getId();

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
                    "Fixture creation failed"
            );

            passed++;
            System.out.println("PASS: Fixtures created");

            HibernateReservationService service =
                    new HibernateReservationService();

            // Simulate two identical bookings arriving simultaneously.
            final Long concurrentCustomerId = customerId;
            final Long concurrentVehicleId = vehicleId;
            final LocalDateTime duplicatePickup =
                    LocalDateTime.of(2027, 6, 10, 10, 0);
            final LocalDateTime duplicateReturn =
                    LocalDateTime.of(2027, 6, 15, 10, 0);

            CountDownLatch duplicateReady = new CountDownLatch(2);
            CountDownLatch duplicateStart = new CountDownLatch(1);

            java.util.concurrent.Callable<Long> duplicateBooking = () -> {
                duplicateReady.countDown();

                if (!duplicateStart.await(10, TimeUnit.SECONDS)) {
                    throw new IllegalStateException(
                            "Duplicate booking start timed out");
                }

                return service.createReservation(
                        concurrentCustomerId,
                        concurrentVehicleId,
                        duplicatePickup,
                        duplicateReturn);
            };

            Future<Long> duplicateA = executor.submit(duplicateBooking);
            Future<Long> duplicateB = executor.submit(duplicateBooking);

            require(duplicateReady.await(10, TimeUnit.SECONDS),
                    "Duplicate booking workers not ready");

            duplicateStart.countDown();

            Long duplicateResultA = duplicateA.get(30, TimeUnit.SECONDS);
            Long duplicateResultB = duplicateB.get(30, TimeUnit.SECONDS);

            duplicateId = duplicateResultA;

            require(duplicateResultA != null
                    && duplicateResultA.equals(duplicateResultB),
                    "Concurrent duplicate requests returned different IDs");

            passed++;
            System.out.println(
                    "PASS: Concurrent duplicate requests share one ID");

            try (Session session = factory.openSession()) {
                Long duplicateCount = session.createQuery(
                        "select count(r.id) from Reservation r "
                        + "where r.customer.id = :customerId "
                        + "and r.vehicle.id = :vehicleId "
                        + "and r.pickupDate = :pickup "
                        + "and r.plannedReturnDate = :plannedReturn",
                        Long.class)
                        .setParameter("customerId", concurrentCustomerId)
                        .setParameter("vehicleId", concurrentVehicleId)
                        .setParameter("pickup", duplicatePickup)
                        .setParameter("plannedReturn", duplicateReturn)
                        .getSingleResult();

                require(duplicateCount == 1L,
                        "Concurrent submissions created duplicate rows");
            }

            passed++;
            System.out.println(
                    "PASS: Concurrent duplicate creates only one database row");

            // Different customers may request identical dates.
            otherReservationId = service.createReservation(
                    otherCustomerId,
                    vehicleId,
                    duplicatePickup,
                    duplicateReturn
            );

            require(otherReservationId != null
                    && !otherReservationId.equals(duplicateId),
                    "Different customers shared one reservation ID");

            passed++;
            System.out.println(
                    "PASS: Different customers receive independent bookings");

            try (Session session = factory.openSession()) {
                Long count = session.createQuery(
                        "select count(r.id) from Reservation r "
                        + "where r.vehicle.id = :vehicleId "
                        + "and r.pickupDate = :pickup "
                        + "and r.plannedReturnDate = :returnDate "
                        + "and r.status = :status",
                        Long.class)
                        .setParameter("vehicleId", vehicleId)
                        .setParameter("pickup", duplicatePickup)
                        .setParameter("returnDate", duplicateReturn)
                        .setParameter("status", Reservation.Status.PENDING)
                        .getSingleResult();

                require(count == 2L,
                        "Expected two independent pending reservations");
            }

            passed++;
            System.out.println(
                    "PASS: Both customers have separate PENDING bookings");

            firstId = service.createReservation(
                    customerId,
                    vehicleId,
                    LocalDateTime.of(2027, 5, 10, 10, 0),
                    LocalDateTime.of(2027, 5, 15, 10, 0)
            );

            secondId = service.createReservation(
                    customerId,
                    vehicleId,
                    LocalDateTime.of(2027, 5, 12, 10, 0),
                    LocalDateTime.of(2027, 5, 17, 10, 0)
            );

            require(firstId != null && secondId != null,
                    "Reservation creation failed");

            passed++;
            System.out.println(
                    "PASS: Overlapping PENDING reservations created"
            );

            CountDownLatch ready = new CountDownLatch(2);
            CountDownLatch start = new CountDownLatch(1);

            final Long a = firstId;
            final Long b = secondId;

            Future<String> resultA = executor.submit(
                    () -> confirm(a, ready, start)
            );

            Future<String> resultB = executor.submit(
                    () -> confirm(b, ready, start)
            );

            require(
                    ready.await(10, TimeUnit.SECONDS),
                    "Workers did not become ready"
            );

            start.countDown();

            String outcomeA =
                    resultA.get(20, TimeUnit.SECONDS);

            String outcomeB =
                    resultB.get(20, TimeUnit.SECONDS);

            int successes =
                    ("CONFIRMED".equals(outcomeA) ? 1 : 0)
                    + ("CONFIRMED".equals(outcomeB) ? 1 : 0);

            int rejections =
                    ("REJECTED".equals(outcomeA) ? 1 : 0)
                    + ("REJECTED".equals(outcomeB) ? 1 : 0);

            require(
                    successes == 1 && rejections == 1,
                    "Expected exactly one confirmation"
            );

            passed++;
            System.out.println(
                    "PASS: Exactly one concurrent confirmation succeeded"
            );

            try (Session session = factory.openSession()) {
                Reservation first =
                        session.get(Reservation.class, firstId);

                Reservation second =
                        session.get(Reservation.class, secondId);

                require(first != null && second != null,
                        "Reservation missing");

                int confirmed = 0;
                int pending = 0;

                for (Reservation reservation :
                        new Reservation[]{first, second}) {

                    if (reservation.getStatus()
                            == Reservation.Status.CONFIRMED) {
                        confirmed++;
                    }

                    if (reservation.getStatus()
                            == Reservation.Status.PENDING) {
                        pending++;
                    }
                }

                require(
                        confirmed == 1 && pending == 1,
                        "Persisted statuses violate booking invariant"
                );

                passed++;
                System.out.println(
                        "PASS: MySQL contains one CONFIRMED and one PENDING"
                );
            }

            require(passed == 8,
                    "Expected four checks");

        } finally {
            executor.shutdownNow();

            try {
                if (categoryId != null) {
                    try (Session session = factory.openSession()) {
                        Transaction tx = session.beginTransaction();

                        try {
                            delete(session, "reservations", firstId);
                            delete(session, "reservations", secondId);
                        delete(session, "reservations", duplicateId);
                        delete(session, "reservations", otherReservationId);
                            delete(session, "vehicles", vehicleId);
                            delete(session, "users", customerId);
                        delete(session, "users", otherCustomerId);
                            delete(
                                    session,
                                    "vehicle_categories",
                                    categoryId
                            );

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
                "Hibernate Reservation concurrency: "
                + passed + " passed, 0 failed"
        );
    }
}
