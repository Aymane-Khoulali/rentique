package ma.uir.awd.config;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import ma.uir.awd.entity.ForecastModel;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;

public final class HibernateForecastModelRoundTripTest {

    private HibernateForecastModelRoundTripTest() {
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

        LocalDate trainingStart = LocalDate.of(2025, 1, 1);
        LocalDate trainingEnd = LocalDate.of(2025, 9, 30);
        LocalDate testStart = LocalDate.of(2025, 10, 1);
        LocalDate testEnd = LocalDate.of(2025, 12, 31);

        LocalDateTime trainedAt = LocalDateTime.of(
                2026, 12, 6, 10, 15, 30, 123456000
        );

        Long modelId = null;

        try {
            SessionFactory factory =
                    HibernateUtil.getSessionFactory();

            try (Session session = factory.openSession()) {
                Transaction transaction = session.beginTransaction();

                try {
                    ForecastModel model = new ForecastModel(
                            "rentique-demand-" + suffix,
                            "RandomForestRegressor",
                            null,
                            trainingStart,
                            trainingEnd,
                            testStart,
                            testEnd,
                            trainedAt,
                            ForecastModel.Status.TRAINING
                    );

                    session.persist(model);
                    session.flush();

                    modelId = model.getId();

                    require(modelId != null,
                            "Model ID was not generated");

                    System.out.println(
                            "PASS: ForecastModel inserted"
                    );

                    session.clear();

                    ForecastModel loaded = session.get(
                            ForecastModel.class,
                            modelId
                    );

                    require(loaded != null,
                            "ForecastModel retrieval failed");

                    System.out.println(
                            "PASS: ForecastModel retrieved"
                    );

                    require(
                            "rentique-demand-".concat(suffix)
                                    .equals(loaded.getModelVersion())
                            && "RandomForestRegressor"
                                    .equals(loaded.getAlgorithm()),
                            "Model metadata mismatch"
                    );

                    System.out.println(
                            "PASS: Model version and algorithm preserved"
                    );

                    require(
                            loaded.getArtifactPath() == null
                            && loaded.getMae() == null
                            && loaded.getRmse() == null
                            && loaded.getBaselineMae() == null
                            && loaded.getBaselineRmse() == null,
                            "Nullable model fields mismatch"
                    );

                    System.out.println(
                            "PASS: Nullable artifact and metrics preserved"
                    );

                    require(
                            trainingStart.equals(loaded.getTrainingStartDate())
                            && trainingEnd.equals(
                                    loaded.getTrainingEndDate())
                            && testStart.equals(
                                    loaded.getTestStartDate())
                            && testEnd.equals(
                                    loaded.getTestEndDate()),
                            "Training/test date mismatch"
                    );

                    System.out.println(
                            "PASS: Training and test dates preserved"
                    );

                    require(
                            trainedAt.equals(loaded.getTrainedAt()),
                            "Training timestamp mismatch"
                    );

                    System.out.println(
                            "PASS: Training timestamp precision preserved"
                    );

                    require(
                            loaded.getStatus()
                                    == ForecastModel.Status.TRAINING,
                            "Initial model status mismatch"
                    );

                    System.out.println(
                            "PASS: TRAINING status preserved"
                    );

                    loaded.setArtifactPath(
                            "models/demand/" + suffix + "/model.joblib"
                    );

                    loaded.setMae(new BigDecimal("2.1234"));
                    loaded.setRmse(new BigDecimal("3.5678"));
                    loaded.setBaselineMae(new BigDecimal("4.2500"));
                    loaded.setBaselineRmse(new BigDecimal("5.7500"));
                    loaded.setStatus(ForecastModel.Status.READY);

                    session.flush();
                    session.clear();

                    loaded = session.get(ForecastModel.class, modelId);

                    require(
                            loaded.getStatus()
                                    == ForecastModel.Status.READY,
                            "READY status mismatch"
                    );

                    System.out.println(
                            "PASS: READY status preserved"
                    );

                    require(
                            loaded.getArtifactPath().equals(
                                    "models/demand/" + suffix
                                            + "/model.joblib"),
                            "Artifact path mismatch"
                    );

                    System.out.println(
                            "PASS: Artifact path preserved"
                    );

                    require(
                            sameAmount(loaded.getMae(), "2.1234")
                            && sameAmount(loaded.getRmse(), "3.5678")
                            && sameAmount(
                                    loaded.getBaselineMae(), "4.2500")
                            && sameAmount(
                                    loaded.getBaselineRmse(), "5.7500"),
                            "Evaluation metrics mismatch"
                    );

                    System.out.println(
                            "PASS: MAE/RMSE and baseline precision"
                    );

                    loaded.setStatus(ForecastModel.Status.FAILED);
                    session.flush();
                    session.clear();

                    loaded = session.get(ForecastModel.class, modelId);

                    require(
                            loaded.getStatus()
                                    == ForecastModel.Status.FAILED,
                            "FAILED status mismatch"
                    );

                    System.out.println(
                            "PASS: FAILED status preserved"
                    );

                    loaded.setStatus(ForecastModel.Status.ARCHIVED);
                    session.flush();
                    session.clear();

                    loaded = session.get(ForecastModel.class, modelId);

                    require(
                            loaded.getStatus()
                                    == ForecastModel.Status.ARCHIVED,
                            "ARCHIVED status mismatch"
                    );

                    System.out.println(
                            "PASS: ARCHIVED status preserved"
                    );

                } finally {
                    if (transaction.isActive()) {
                        transaction.rollback();
                    }
                }
            }

            require(modelId != null, "Missing model ID");

            try (Session verification = factory.openSession()) {
                require(
                        verification.get(
                                ForecastModel.class, modelId) == null,
                        "ForecastModel remained after rollback"
                );
            }

            System.out.println(
                    "PASS: Transaction rollback verified"
            );

            System.out.println(
                    "Hibernate ForecastModel round-trip: "
                            + "13 passed, 0 failed"
            );

        } finally {
            HibernateUtil.shutdown();
        }
    }
}
