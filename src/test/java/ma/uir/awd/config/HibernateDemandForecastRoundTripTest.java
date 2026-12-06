package ma.uir.awd.config;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import ma.uir.awd.entity.DemandForecast;
import ma.uir.awd.entity.ForecastModel;
import ma.uir.awd.entity.VehicleCategory;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;

public final class HibernateDemandForecastRoundTripTest {

    private HibernateDemandForecastRoundTripTest() {
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static boolean sameAmount(
            BigDecimal actual,
            String expected
    ) {
        return actual != null
                && actual.compareTo(new BigDecimal(expected)) == 0;
    }

    public static void main(String[] args) {

        String suffix = UUID.randomUUID()
                .toString().substring(0, 8);

        LocalDate forecastWeek = LocalDate.of(2027, 1, 4);

        LocalDateTime generatedAt = LocalDateTime.of(
                2026, 12, 6, 12, 30, 15, 123456000
        );

        Long modelId = null;
        Long categoryId = null;
        Long forecastId = null;
        Long secondForecastId = null;

        try {
            SessionFactory factory =
                    HibernateUtil.getSessionFactory();

            try (Session session = factory.openSession()) {

                Transaction transaction =
                        session.beginTransaction();

                try {
                    ForecastModel model = new ForecastModel(
                            "demand-test-" + suffix,
                            "RandomForestRegressor",
                            "models/test-" + suffix + ".joblib",
                            LocalDate.of(2025, 1, 1),
                            LocalDate.of(2025, 9, 30),
                            LocalDate.of(2025, 10, 1),
                            LocalDate.of(2025, 12, 31),
                            LocalDateTime.of(2026, 12, 6, 10, 0),
                            ForecastModel.Status.READY
                    );

                    session.persist(model);

                    VehicleCategory category =
                            new VehicleCategory(
                                    "Forecast Category " + suffix,
                                    "Temporary prediction test category"
                            );

                    session.persist(category);

                    DemandForecast forecast =
                            new DemandForecast(
                                    model,
                                    category,
                                    forecastWeek,
                                    new BigDecimal("24.75"),
                                    generatedAt
                            );

                    session.persist(forecast);
                    session.flush();

                    modelId = model.getId();
                    categoryId = category.getId();
                    forecastId = forecast.getId();

                    require(
                            modelId != null
                                    && categoryId != null
                                    && forecastId != null,
                            "Generated identifiers missing"
                    );

                    System.out.println(
                            "PASS: Model, category and forecast inserted"
                    );

                    session.clear();

                    DemandForecast loaded = session.get(
                            DemandForecast.class,
                            forecastId
                    );

                    require(
                            loaded != null,
                            "DemandForecast retrieval failed"
                    );

                    System.out.println(
                            "PASS: DemandForecast retrieved from MySQL"
                    );

                    require(
                            loaded.getForecastModel().getId()
                                    .equals(modelId),
                            "ForecastModel relationship mismatch"
                    );

                    System.out.println(
                            "PASS: ForecastModel foreign key preserved"
                    );

                    require(
                            loaded.getCategory().getId()
                                    .equals(categoryId),
                            "VehicleCategory relationship mismatch"
                    );

                    System.out.println(
                            "PASS: VehicleCategory foreign key preserved"
                    );

                    require(
                            forecastWeek.equals(
                                    loaded.getForecastWeekStart()),
                            "Forecast week mismatch"
                    );

                    System.out.println(
                            "PASS: Forecast week preserved"
                    );

                    require(
                            sameAmount(
                                    loaded.getPredictedRentals(),
                                    "24.75"),
                            "Predicted rentals precision mismatch"
                    );

                    System.out.println(
                            "PASS: Predicted rentals decimal precision"
                    );

                    require(
                            generatedAt.equals(
                                    loaded.getGeneratedAt()),
                            "Generated timestamp mismatch"
                    );

                    System.out.println(
                            "PASS: Generated timestamp precision"
                    );

                    loaded.setPredictedRentals(
                            new BigDecimal("27.50")
                    );

                    session.flush();
                    session.clear();

                    loaded = session.get(
                            DemandForecast.class,
                            forecastId
                    );

                    require(
                            loaded != null
                                    && sameAmount(
                                    loaded.getPredictedRentals(),
                                    "27.50"),
                            "Forecast update was not persisted"
                    );

                    System.out.println(
                            "PASS: Forecast prediction update preserved"
                    );

                    DemandForecast secondForecast =
                            new DemandForecast(
                                    session.get(
                                            ForecastModel.class,
                                            modelId),
                                    session.get(
                                            VehicleCategory.class,
                                            categoryId),
                                    forecastWeek.plusWeeks(1),
                                    new BigDecimal("31.25"),
                                    generatedAt.plusMinutes(5)
                            );

                    session.persist(secondForecast);
                    session.flush();

                    secondForecastId = secondForecast.getId();

                    require(
                            secondForecastId != null
                                    && !secondForecastId.equals(
                                            forecastId),
                            "Second forecast was not inserted"
                    );

                    System.out.println(
                            "PASS: Second forecast for another week"
                    );

                    session.clear();

                    DemandForecast loadedSecond = session.get(
                            DemandForecast.class,
                            secondForecastId
                    );

                    require(
                            loadedSecond != null
                                    && forecastWeek.plusWeeks(1).equals(
                                    loadedSecond.getForecastWeekStart())
                                    && sameAmount(
                                    loadedSecond.getPredictedRentals(),
                                    "31.25"),
                            "Second forecast values mismatch"
                    );

                    System.out.println(
                            "PASS: Second forecast retrieved correctly"
                    );

                } finally {
                    if (transaction.isActive()) {
                        transaction.rollback();
                    }
                }
            }

            require(
                    modelId != null
                            && categoryId != null
                            && forecastId != null
                            && secondForecastId != null,
                    "Rollback verification IDs missing"
            );

            try (Session verification = factory.openSession()) {

                require(
                        verification.get(
                                DemandForecast.class,
                                forecastId) == null
                                && verification.get(
                                DemandForecast.class,
                                secondForecastId) == null
                                && verification.get(
                                ForecastModel.class,
                                modelId) == null
                                && verification.get(
                                VehicleCategory.class,
                                categoryId) == null,
                        "Test records remained after rollback"
                );
            }

            System.out.println(
                    "PASS: Rollback removed all four records"
            );

            System.out.println(
                    "Hibernate DemandForecast round-trip: "
                            + "11 passed, 0 failed"
            );

        } finally {
            HibernateUtil.shutdown();
        }
    }
}
