package ma.uir.awd.config;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.UUID;

import ma.uir.awd.entity.Maintenance;
import ma.uir.awd.entity.MaintenanceCorrection;
import ma.uir.awd.entity.User;
import ma.uir.awd.entity.Vehicle;
import ma.uir.awd.entity.VehicleCategory;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;

public final class HibernateMaintenanceCorrectionConstraintTest {

    private HibernateMaintenanceCorrectionConstraintTest() {
    }

    private static final class Fixture {
        Long maintenanceId;
        Long approverId;
        Long correctionId;
    }

    public static void main(String[] args) {
        try {
            SessionFactory factory = HibernateUtil.getSessionFactory();

            verify(factory, "INVALID_MAINTENANCE", 1452);
            verify(factory, "INVALID_APPROVER", 1452);
            verify(factory, "DELETE_MAINTENANCE", 1451);
            verify(factory, "DELETE_APPROVER", 1451);

            System.out.println(
                    "Hibernate MaintenanceCorrection constraints: "
                            + "4 passed, 0 failed"
            );

        } finally {
            HibernateUtil.shutdown();
        }
    }

    private static Fixture createFixture(Session session) {
        String suffix = UUID.randomUUID()
                .toString().substring(0, 8).toUpperCase();

        LocalDateTime created =
                LocalDateTime.of(2026, 12, 5, 10, 0);

        VehicleCategory category = new VehicleCategory(
                "Correction FK " + suffix,
                "Temporary test category"
        );
        session.persist(category);

        Vehicle vehicle = new Vehicle(
                category,
                "Toyota",
                "Corolla",
                "FK-" + suffix,
                Vehicle.FuelType.HYBRID,
                Vehicle.Gearbox.AUTOMATIC,
                5,
                new BigDecimal("650.00"),
                20000
        );
        session.persist(vehicle);

        User approver = new User(
                "Synthetic Correction Approver",
                "fk-" + suffix.toLowerCase() + "@example.invalid",
                "TEST_ONLY_NOT_A_REAL_PASSWORD_HASH",
                User.Role.ADMIN,
                created
        );
        session.persist(approver);

        Maintenance maintenance = new Maintenance(
                vehicle,
                LocalDateTime.of(2027, 1, 10, 9, 0),
                LocalDateTime.of(2027, 1, 11, 17, 0),
                "Inspection",
                new BigDecimal("1200.00"),
                20000,
                "Temporary maintenance"
        );
        session.persist(maintenance);

        MaintenanceCorrection correction =
                new MaintenanceCorrection(
                        maintenance,
                        approver,
                        "cost",
                        "1200.00",
                        "1500.00",
                        "Approved supplier invoice correction",
                        created.plusHours(2)
                );

        session.persist(correction);
        session.flush();

        Fixture fixture = new Fixture();
        fixture.maintenanceId = maintenance.getId();
        fixture.approverId = approver.getId();
        fixture.correctionId = correction.getId();

        if (fixture.maintenanceId == null
                || fixture.approverId == null
                || fixture.correctionId == null) {
            throw new AssertionError("Fixture IDs missing");
        }

        return fixture;
    }

    private static void verify(
            SessionFactory factory,
            String scenario,
            int expectedError
    ) {
        boolean rejected = false;

        try (Session session = factory.openSession()) {
            Transaction transaction = session.beginTransaction();

            try {
                Fixture fixture = createFixture(session);

                // This intentionally invalid ID is outside the
                // generated fixture's IDs.
                long missingId = Long.MAX_VALUE - 1000;

                switch (scenario) {
                    case "INVALID_MAINTENANCE":
                        session.createNativeQuery(
                                "UPDATE maintenance_corrections "
                              + "SET maintenance_id = :missing "
                              + "WHERE id = :id"
                        )
                        .setParameter("missing", missingId)
                        .setParameter("id", fixture.correctionId)
                        .executeUpdate();
                        break;

                    case "INVALID_APPROVER":
                        session.createNativeQuery(
                                "UPDATE maintenance_corrections "
                              + "SET approved_by_user_id = :missing "
                              + "WHERE id = :id"
                        )
                        .setParameter("missing", missingId)
                        .setParameter("id", fixture.correctionId)
                        .executeUpdate();
                        break;

                    case "DELETE_MAINTENANCE":
                        session.createNativeQuery(
                                "DELETE FROM maintenance WHERE id = :id"
                        )
                        .setParameter("id", fixture.maintenanceId)
                        .executeUpdate();
                        break;

                    case "DELETE_APPROVER":
                        session.createNativeQuery(
                                "DELETE FROM users WHERE id = :id"
                        )
                        .setParameter("id", fixture.approverId)
                        .executeUpdate();
                        break;

                    default:
                        throw new IllegalArgumentException(
                                "Unknown scenario: " + scenario
                        );
                }

            } catch (RuntimeException exception) {
                rejected = containsSqlError(
                        exception, expectedError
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
                    "MySQL accepted invalid operation: " + scenario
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
            if (current instanceof SQLException
                    && ((SQLException) current).getErrorCode()
                    == expectedCode) {
                return true;
            }
            current = current.getCause();
        }

        return false;
    }
}
