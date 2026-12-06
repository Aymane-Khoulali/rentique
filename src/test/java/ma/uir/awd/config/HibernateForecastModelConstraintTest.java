package ma.uir.awd.config;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import ma.uir.awd.entity.ForecastModel;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;

public final class HibernateForecastModelConstraintTest {

    private HibernateForecastModelConstraintTest() {
    }

    public static void main(String[] args) {
        try {
            SessionFactory factory =
                    HibernateUtil.getSessionFactory();

            String[] scenarios = {
                    "DUPLICATE_VERSION",
                    "INVALID_TRAIN_DATES",
                    "INVALID_TEST_DATES",
                    "OVERLAPPING_HOLDOUT",
                    "NEGATIVE_MAE",
                    "NEGATIVE_RMSE",
                    "NEGATIVE_BASELINE_MAE",
                    "NEGATIVE_BASELINE_RMSE"
            };

            int passed = 0;

            for (String scenario : scenarios) {
                verify(factory, scenario);
                passed++;
            }

            if (passed != 8) {
                throw new AssertionError(
                        "Expected 8 checks, got " + passed
                );
            }

            System.out.println(
                    "Hibernate ForecastModel constraints: "
                            + passed + " passed, 0 failed"
            );

        } finally {
            HibernateUtil.shutdown();
        }
    }

    private static ForecastModel newModel(String version) {
        return new ForecastModel(
                version,
                "RandomForestRegressor",
                null,
                LocalDate.of(2025, 1, 1),
                LocalDate.of(2025, 9, 30),
                LocalDate.of(2025, 10, 1),
                LocalDate.of(2025, 12, 31),
                LocalDateTime.of(
                        2026, 12, 6, 12, 0, 0, 123456000
                ),
                ForecastModel.Status.READY
        );
    }

    private static void verify(
            SessionFactory factory,
            String scenario
    ) {
        String version = "constraint-"
                + UUID.randomUUID().toString();

        int expectedError = "DUPLICATE_VERSION".equals(scenario)
                ? 1062 : 3819;

        boolean rejected = false;

        try (Session session = factory.openSession()) {
            Transaction transaction = session.beginTransaction();

            try {
                ForecastModel model = newModel(version);

                switch (scenario) {
                    case "DUPLICATE_VERSION":
                        session.persist(model);
                        session.flush();

                        session.persist(newModel(version));
                        break;

                    case "INVALID_TRAIN_DATES":
                        model.setTrainingEndDate(
                                LocalDate.of(2024, 12, 31)
                        );
                        session.persist(model);
                        break;

                    case "INVALID_TEST_DATES":
                        model.setTestEndDate(
                                LocalDate.of(2025, 9, 30)
                        );
                        session.persist(model);
                        break;

                    case "OVERLAPPING_HOLDOUT":
                        model.setTestStartDate(
                                LocalDate.of(2025, 9, 30)
                        );
                        session.persist(model);
                        break;

                    case "NEGATIVE_MAE":
                        model.setMae(new BigDecimal("-0.0001"));
                        session.persist(model);
                        break;

                    case "NEGATIVE_RMSE":
                        model.setRmse(new BigDecimal("-0.0001"));
                        session.persist(model);
                        break;

                    case "NEGATIVE_BASELINE_MAE":
                        model.setBaselineMae(
                                new BigDecimal("-0.0001")
                        );
                        session.persist(model);
                        break;

                    case "NEGATIVE_BASELINE_RMSE":
                        model.setBaselineRmse(
                                new BigDecimal("-0.0001")
                        );
                        session.persist(model);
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
                        expectedError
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
                    "MySQL accepted invalid ForecastModel: "
                            + scenario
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
