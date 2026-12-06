package ma.uir.awd.config;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import ma.uir.awd.entity.Rental;
import ma.uir.awd.entity.Reservation;
import ma.uir.awd.entity.User;
import ma.uir.awd.entity.Vehicle;
import ma.uir.awd.entity.VehicleCategory;
import ma.uir.awd.metier.service.impl.HibernateRentalService;
import ma.uir.awd.metier.service.impl.HibernateReservationService;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;

public final class HibernateRentalConcurrencyTest {

    private HibernateRentalConcurrencyTest() {
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void delete(
            Session session, String table, Long id
    ) {
        if (id != null) {
            session.createNativeQuery(
                    "DELETE FROM " + table + " WHERE id = :id"
            ).setParameter("id", id).executeUpdate();
        }
    }

    private static String pickup(
            Long reservationId,
            Long agentId,
            LocalDateTime pickupAt,
            CountDownLatch ready,
            CountDownLatch start
    ) throws Exception {
        ready.countDown();

        if (!start.await(10, TimeUnit.SECONDS)) {
            throw new IllegalStateException(
                    "Concurrent start signal timed out"
            );
        }

        try {
            new HibernateRentalService().startRental(
                    reservationId,
                    agentId,
                    pickupAt,
                    12000,
                    new BigDecimal("85.00")
            );
            return "SUCCESS";
        } catch (IllegalStateException expected) {
            return "REJECTED";
        }
    }

    public static void main(String[] args) throws Exception {
        String suffix = UUID.randomUUID()
                .toString().substring(0, 8);

        SessionFactory factory =
                HibernateUtil.getSessionFactory();

        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        Long categoryId = null;
        Long vehicleId = null;
        Long customerId = null;
        Long agentId = null;
        Long reservationId = null;

        int passed = 0;

        LocalDateTime pickupAt =
                LocalDateTime.of(2027, 8, 10, 10, 0);

        try {
            try (Session session = factory.openSession()) {
                Transaction tx = session.beginTransaction();

                try {
                    VehicleCategory category =
                            new VehicleCategory(
                                    "Race Pickup " + suffix,
                                    "Concurrent pickup test"
                            );
                    session.persist(category);

                    Vehicle vehicle = new Vehicle(
                            category,
                            "Toyota",
                            "Corolla",
                            "RACEP-" + suffix,
                            Vehicle.FuelType.HYBRID,
                            Vehicle.Gearbox.AUTOMATIC,
                            5,
                            new BigDecimal("350.00"),
                            12000
                    );
                    session.persist(vehicle);

                    User customer = new User(
                            "Race Customer",
                            "race-c-" + suffix + "@example.invalid",
                            "TEST_ONLY_NOT_A_REAL_PASSWORD_HASH",
                            User.Role.CUSTOMER,
                            LocalDateTime.now()
                    );
                    session.persist(customer);

                    User agent = new User(
                            "Race Agent",
                            "race-a-" + suffix + "@example.invalid",
                            "TEST_ONLY_NOT_A_REAL_PASSWORD_HASH",
                            User.Role.AGENT,
                            LocalDateTime.now()
                    );
                    session.persist(agent);

                    session.flush();

                    categoryId = category.getId();
                    vehicleId = vehicle.getId();
                    customerId = customer.getId();
                    agentId = agent.getId();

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
                    && customerId != null
                    && agentId != null,
                    "Fixtures missing"
            );
            passed++;
            System.out.println("PASS: Fixtures created");

            HibernateReservationService reservations =
                    new HibernateReservationService();

            reservationId = reservations.createReservation(
                    customerId,
                    vehicleId,
                    pickupAt,
                    pickupAt.plusDays(5)
            );
            reservations.confirmReservation(reservationId);

            passed++;
            System.out.println(
                    "PASS: Reservation confirmed before race"
            );

            CountDownLatch ready = new CountDownLatch(2);
            CountDownLatch start = new CountDownLatch(1);

            final Long reservation = reservationId;
            final Long agent = agentId;

            Future<String> first = executor.submit(
                    () -> pickup(
                            reservation, agent, pickupAt,
                            ready, start
                    )
            );

            Future<String> second = executor.submit(
                    () -> pickup(
                            reservation, agent, pickupAt,
                            ready, start
                    )
            );

            require(
                    ready.await(10, TimeUnit.SECONDS),
                    "Workers not ready"
            );

            start.countDown();

            String resultA =
                    first.get(20, TimeUnit.SECONDS);

            String resultB =
                    second.get(20, TimeUnit.SECONDS);

            int successes =
                    ("SUCCESS".equals(resultA) ? 1 : 0)
                    + ("SUCCESS".equals(resultB) ? 1 : 0);

            int rejections =
                    ("REJECTED".equals(resultA) ? 1 : 0)
                    + ("REJECTED".equals(resultB) ? 1 : 0);

            require(
                    successes == 1 && rejections == 1,
                    "Exactly one pickup must succeed"
            );
            passed++;
            System.out.println(
                    "PASS: Exactly one concurrent pickup succeeded"
            );

            try (Session session = factory.openSession()) {
                Long rentalCount = session.createQuery(
                        "select count(r.id) from Rental r "
                      + "where r.reservation.id = :id "
                      + "and r.status = :status",
                        Long.class
                )
                .setParameter("id", reservationId)
                .setParameter("status", Rental.Status.ACTIVE)
                .getSingleResult();

                require(rentalCount == 1,
                        "Expected one ACTIVE rental");

                passed++;
                System.out.println(
                        "PASS: Exactly one ACTIVE rental persisted"
                );

                Reservation stored = session.get(
                        Reservation.class, reservationId
                );
                Vehicle vehicle = session.get(
                        Vehicle.class, vehicleId
                );

                require(
                        stored.getStatus()
                                == Reservation.Status.PICKED_UP
                        && vehicle.getStatus()
                                == Vehicle.Status.RENTED,
                        "Reservation or vehicle state incorrect"
                );

                passed++;
                System.out.println(
                        "PASS: Reservation and vehicle states consistent"
                );
            }

            require(passed == 5, "Expected five checks");

        } finally {
            executor.shutdownNow();

            try {
                if (categoryId != null) {
                    try (Session session = factory.openSession()) {
                        Transaction tx = session.beginTransaction();

                        try {
                            if (reservationId != null) {
                                session.createNativeQuery(
                                        "DELETE FROM rentals "
                                      + "WHERE reservation_id = :id"
                                )
                                .setParameter("id", reservationId)
                                .executeUpdate();
                            }

                            delete(
                                    session, "reservations",
                                    reservationId
                            );
                            delete(session, "vehicles", vehicleId);
                            delete(session, "users", customerId);
                            delete(session, "users", agentId);
                            delete(
                                    session, "vehicle_categories",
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
                "Hibernate Rental concurrency: "
                        + passed + " passed, 0 failed"
        );
    }
}
