package ma.uir.awd.config;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import ma.uir.awd.entity.DemandForecast;
import ma.uir.awd.entity.ForecastModel;
import ma.uir.awd.entity.VehicleCategory;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;

public final class HibernateDemandForecastConstraintTest {

    private HibernateDemandForecastConstraintTest() {
    }

    private static final LocalDate FORECAST_WEEK =
            LocalDate.of(2027, 1, 4);

    private static final LocalDateTime GENERATED_AT =
            LocalDateTime.of(2026, 12, 6, 12, 30);

    private static final class Fixture {
        ForecastModel model;
        VehicleCategory category;
        Long forecastId;
    }

    public static void main(String[] args) {
        try {
            SessionFactory factory =
                    HibernateUtil.getSessionFactory();

            verify(factory, "DUPLICATE_FORECAST", 1062);
            verify(factory, "NEGATIVE_PREDICTION", 3819);
            verify(factory, "INVALID_MODEL", 1452);
            verify(factory, "INVALID_CATEGORY", 1452);
            verify(factory, "DELETE_MODEL", 1451);
            verify(factory, "DELETE_CATEGORY", 1451);

            System.out.println(
                    "Hibernate DemandForecast constraints: "
                            + "6 passed, 0 failed"
            );

        } finally {
            HibernateUtil.shutdown();
        }
    }

    private static Fixture createFixture(Session session) {
        String suffix = UUID.randomUUID()
                .toString()
                .substring(0, 8);

        ForecastModel model = new ForecastModel(
                "forecast-constraint-" + suffix,
                "RandomForestRegressor",
                null,
                LocalDate.of(2025, 1, 1),
                LocalDate.of(2025, 9, 30),
                LocalDate.of(2025, 10, 1),
                LocalDate.of(2025, 12, 31),
                LocalDateTime.of(2026, 12, 6, 10, 0),
                ForecastModel.Status.READY
        );
        session.persist(model);

        VehicleCategory category = new VehicleCategory(
                "Forecast FK " + suffix,
                "Temporary test category"
        );
        session.persist(category);

        DemandForecast forecast = new DemandForecast(
                model,
                category,
                FORECAST_WEEK,
                new BigDecimal("24.75"),
                GENERATED_AT
        );
        session.persist(forecast);
        session.flush();

        if (model.getId() == null
                || category.getId() == null
                || forecast.getId() == null) {
            throw new AssertionError(
                    "Fixture identifiers were not generated"
            );
        }

        Fixture fixture = new Fixture();
        fixture.model = model;
        fixture.category = category;
        fixture.forecastId = forecast.getId();

        return fixture;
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

                long missingId = Long.MAX_VALUE - 1000;

                switch (scenario) {

                    case "DUPLICATE_FORECAST":
                        session.persist(new DemandForecast(
                                fixture.model,
                                fixture.category,
                                FORECAST_WEEK,
                                new BigDecimal("30.00"),
                                GENERATED_AT
                        ));
                        session.flush();
                        break;

                    case "NEGATIVE_PREDICTION":
                        session.createNativeQuery(
                                "UPDATE demand_forecasts "
                              + "SET predicted_rentals = -1.00 "
                              + "WHERE id = :id"
                        )
                        .setParameter("id", fixture.forecastId)
                        .executeUpdate();
                        break;

                    case "INVALID_MODEL":
                        session.createNativeQuery(
                                "UPDATE demand_forecasts "
                              + "SET forecast_model_id = :missing "
                              + "WHERE id = :id"
                        )
                        .setParameter("missing", missingId)
                        .setParameter("id", fixture.forecastId)
                        .executeUpdate();
                        break;

                    case "INVALID_CATEGORY":
                        session.createNativeQuery(
                                "UPDATE demand_forecasts "
                              + "SET category_id = :missing "
                              + "WHERE id = :id"
                        )
                        .setParameter("missing", missingId)
                        .setParameter("id", fixture.forecastId)
                        .executeUpdate();
                        break;

                    case "DELETE_MODEL":
                        session.createNativeQuery(
                                "DELETE FROM forecast_models "
                              + "WHERE id = :id"
                        )
                        .setParameter("id", fixture.model.getId())
                        .executeUpdate();
                        break;

                    case "DELETE_CATEGORY":
                        session.createNativeQuery(
                                "DELETE FROM vehicle_categories "
                              + "WHERE id = :id"
                        )
                        .setParameter("id", fixture.category.getId())
                        .executeUpdate();
                        break;

                    default:
                        throw new IllegalArgumentException(
                                "Unknown scenario: " + scenario
                        );
                }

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
                    "MySQL accepted invalid scenario: " + scenario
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
                SQLException sqlException = (SQLException) current;

                if (sqlException.getErrorCode() == expectedCode) {
                    return true;
                }
            }

            current = current.getCause();
        }

        return false;
    }
}
