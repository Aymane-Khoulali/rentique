package ma.uir.awd.config;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.UUID;

import ma.uir.awd.entity.Rental;
import ma.uir.awd.entity.Reservation;
import ma.uir.awd.entity.User;
import ma.uir.awd.entity.Vehicle;
import ma.uir.awd.entity.VehicleCategory;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;

public final class HibernateRentalConstraintTest {

    private HibernateRentalConstraintTest() {
    }

    private static final LocalDateTime PICKUP =
            LocalDateTime.of(2027, 1, 10, 9, 30);

    private static final LocalDateTime PLANNED_RETURN =
            LocalDateTime.of(2027, 1, 13, 18, 0);

    private static final class Fixture {
        Reservation reservation;
        User agent;
    }

    public static void main(String[] args) {
        try {
            SessionFactory factory =
                    HibernateUtil.getSessionFactory();

            verify(factory, "DUPLICATE", 1062);
            verify(factory, "NEGATIVE_PICKUP_MILEAGE", 3819);
            verify(factory, "LOW_RETURN_MILEAGE", 3819);
            verify(factory, "HIGH_PICKUP_FUEL", 3819);
            verify(factory, "NEGATIVE_RETURN_FUEL", 3819);
            verify(factory, "EARLY_ACTUAL_RETURN", 3819);

            System.out.println(
                    "Hibernate Rental constraints: "
                            + "6 passed, 0 failed"
            );

        } finally {
            HibernateUtil.shutdown();
        }
    }

    private static Fixture createFixture(Session session) {
        String suffix = UUID.randomUUID()
                .toString()
                .substring(0, 8)
                .toUpperCase();

        LocalDateTime createdAt =
                LocalDateTime.of(2026, 12, 5, 10, 0);

        VehicleCategory category = new VehicleCategory(
                "Rental Constraint " + suffix,
                "Temporary test category"
        );
        session.persist(category);

        Vehicle vehicle = new Vehicle(
                category,
                "Toyota",
                "Corolla",
                "RC-" + suffix,
                Vehicle.FuelType.HYBRID,
                Vehicle.Gearbox.AUTOMATIC,
                5,
                new BigDecimal("650.00"),
                20000
        );
        session.persist(vehicle);

        User customer = new User(
                "Synthetic Rental Customer",
                "rc-customer-" + suffix.toLowerCase()
                        + "@example.invalid",
                "TEST_ONLY_NOT_A_REAL_PASSWORD_HASH",
                User.Role.CUSTOMER,
                createdAt
        );
        session.persist(customer);

        User agent = new User(
                "Synthetic Rental Agent",
                "rc-agent-" + suffix.toLowerCase()
                        + "@example.invalid",
                "TEST_ONLY_NOT_A_REAL_PASSWORD_HASH",
                User.Role.AGENT,
                createdAt
        );
        session.persist(agent);

        Reservation reservation = new Reservation(
                customer,
                vehicle,
                PICKUP,
                PLANNED_RETURN,
                new BigDecimal("650.00"),
                createdAt
        );
        session.persist(reservation);

        session.flush();

        Fixture fixture = new Fixture();
        fixture.reservation = reservation;
        fixture.agent = agent;

        return fixture;
    }

    private static Rental newRental(Fixture fixture) {
        return new Rental(
                fixture.reservation,
                fixture.agent,
                PICKUP,
                PLANNED_RETURN,
                20000,
                new BigDecimal("75.00")
        );
    }

    private static void verify(
            SessionFactory factory,
            String scenario,
            int expectedSqlError
    ) {
        boolean rejected = false;

        try (Session session = factory.openSession()) {
            Transaction transaction = session.beginTransaction();

            try {
                Fixture fixture = createFixture(session);

                Rental rental = newRental(fixture);

                switch (scenario) {
                    case "DUPLICATE":
                        session.persist(rental);
                        session.flush();

                        Rental duplicate = newRental(fixture);
                        session.persist(duplicate);
                        break;

                    case "NEGATIVE_PICKUP_MILEAGE":
                        rental.setPickupMileage(-1);
                        session.persist(rental);
                        break;

                    case "LOW_RETURN_MILEAGE":
                        rental.setReturnMileage(19999);
                        session.persist(rental);
                        break;

                    case "HIGH_PICKUP_FUEL":
                        rental.setPickupFuelLevel(
                                new BigDecimal("101.00")
                        );
                        session.persist(rental);
                        break;

                    case "NEGATIVE_RETURN_FUEL":
                        rental.setReturnFuelLevel(
                                new BigDecimal("-1.00")
                        );
                        session.persist(rental);
                        break;

                    case "EARLY_ACTUAL_RETURN":
                        rental.setActualReturnAt(
                                PICKUP.minusMinutes(1)
                        );
                        session.persist(rental);
                        break;

                    default:
                        throw new IllegalArgumentException(
                                "Unknown scenario: " + scenario
                        );
                }

                session.flush();

            } catch (RuntimeException exception) {
                rejected = containsSqlError(
                        exception,
                        expectedSqlError
                );

                if (!rejected) {
                    throw exception;
                }

            } finally {
                if (transaction.isActive()) {
                    transaction.rollback();
                }
            }
        }

        if (!rejected) {
            throw new AssertionError(
                    "MySQL accepted invalid rental: " + scenario
            );
        }

        System.out.println(
                "PASS: Database rejected " + scenario
        );
    }

    private static boolean containsSqlError(
            Throwable exception,
            int expectedCode
    ) {
        Throwable current = exception;

        while (current != null) {
            if (current instanceof SQLException) {
                SQLException sqlException =
                        (SQLException) current;

                if (sqlException.getErrorCode() == expectedCode) {
                    return true;
                }
            }

            current = current.getCause();
        }

        return false;
    }
}
