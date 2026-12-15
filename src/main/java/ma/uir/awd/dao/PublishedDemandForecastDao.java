package ma.uir.awd.dao;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;

import javax.persistence.LockModeType;

import org.hibernate.LockMode;
import org.hibernate.Session;

import ma.uir.awd.config.HibernateUtil;
import ma.uir.awd.dao.WeeklyRentalDemandDao.Source;
import ma.uir.awd.entity.DemandForecast;
import ma.uir.awd.entity.ForecastModel;
import ma.uir.awd.entity.ForecastModel.Status;
import ma.uir.awd.entity.VehicleCategory;

public final class PublishedDemandForecastDao {

    public static final int HORIZON = 4;
    private static final String ACTUAL_PREFIX = "actual-demand-";
    private static final String DEMO_PREFIX = "seeded-demand-";
    private static final String MODEL_VERSION = "v2-";

    public record Candidate(long categoryId, String historyDigest, String algorithm,
                            LocalDate firstWeek, LocalDate trainEnd, LocalDate testStart,
                            LocalDate lastWeek, BigDecimal mae, BigDecimal rmse,
                            BigDecimal baselineMae, BigDecimal baselineRmse,
                            List<BigDecimal> predictions, String payload) {}

    public record ModelSummary(String categoryName, String version, String algorithm,
                               LocalDate trainingStart, LocalDate trainingEnd,
                               LocalDate testStart, LocalDate testEnd, LocalDateTime trainedAt,
                               BigDecimal mae, BigDecimal rmse,
                               BigDecimal baselineMae, BigDecimal baselineRmse) {}

    public record Published(long categoryId, boolean categoryActive, LocalDate weekStart,
                            BigDecimal rentals, ModelSummary model) {}

    public record StoredPrediction(String modelVersion, String payload, LocalDate weekStart, BigDecimal rentals) {}

    private PublishedDemandForecastDao() {}

    private static String versionPrefix(Source source) {
        return source == Source.MYSQL_SEEDED_DEMO ? DEMO_PREFIX : ACTUAL_PREFIX;
    }

    public static int publish(List<Candidate> candidates, LocalDateTime generatedAt,
                              Source source, BooleanSupplier historyIsCurrent) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            var transaction = session.beginTransaction();
            try {
                Map<Candidate, VehicleCategory> locked = new LinkedHashMap<>();
                for (Candidate candidate : candidates.stream()
                        .sorted(Comparator.comparingLong(Candidate::categoryId)).toList()) {
                    VehicleCategory category = session.get(VehicleCategory.class, candidate.categoryId(),
                            LockMode.PESSIMISTIC_WRITE);
                    if (category == null) {
                        throw new IllegalStateException("Forecast category disappeared: " + candidate.categoryId());
                    }
                    locked.put(candidate, category);
                }
                if (!historyIsCurrent.getAsBoolean()) {
                    throw new IllegalStateException("Rental history changed during evaluation. Run the job again.");
                }

                int changed = 0;
                for (var entry : locked.entrySet()) {
                    if (publishCategory(session, entry.getValue(), entry.getKey(), generatedAt, source)) {
                        changed++;
                    }
                }
                transaction.commit();
                return changed;
            } catch (RuntimeException exception) {
                if (transaction.isActive()) {
                    transaction.rollback();
                }
                throw exception;
            }
        }
    }

    private static boolean publishCategory(Session session, VehicleCategory category, Candidate candidate,
                                           LocalDateTime generatedAt, Source source) {
        List<ForecastModel> ready = session.createQuery("""
                from ForecastModel model where model.status = :status and (model.modelVersion like :actual or model.modelVersion like :demo)
                    and exists (select 1 from DemandForecast forecast
                        where forecast.forecastModel.id = model.id and forecast.category.id = :category)
                """, ForecastModel.class)
                .setParameter("category", candidate.categoryId())
                .setParameter("status", Status.READY)
                .setParameter("actual", ACTUAL_PREFIX + "%")
                .setParameter("demo", DEMO_PREFIX + "%")
                .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .list();
        if (ready.stream().anyMatch(model -> model.getTestEndDate().isAfter(candidate.lastWeek()))) {
            return false;
        }

        String version = versionPrefix(source) + MODEL_VERSION + candidate.categoryId() + "-" + candidate.historyDigest();
        ForecastModel model = session.createQuery(
                        "from ForecastModel where modelVersion = :version", ForecastModel.class)
                .setParameter("version", version)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .uniqueResult();
        if (model != null && model.getStatus() == Status.READY) {
            return false;
        }

        if (model == null) {
            model = new ForecastModel(version, candidate.algorithm(), null, candidate.firstWeek(),
                    candidate.trainEnd(), candidate.testStart(), candidate.lastWeek(),
                    generatedAt, Status.TRAINING);
            model.setModelPayload(candidate.payload());
            model.setMae(candidate.mae());
            model.setRmse(candidate.rmse());
            model.setBaselineMae(candidate.baselineMae());
            model.setBaselineRmse(candidate.baselineRmse());
            session.persist(model);

            for (int offset = 0; offset < HORIZON; offset++) {
                session.persist(new DemandForecast(model, category, candidate.lastWeek().plusWeeks(offset + 1),
                        candidate.predictions().get(offset), generatedAt));
            }
        }
        ready.forEach(previous -> previous.setStatus(Status.ARCHIVED));
        model.setStatus(Status.READY);
        return true;
    }

    public static List<Published> findCurrent(LocalDate lastCompleteWeek, Set<Long> eligibleIds, Source source) {
        if (eligibleIds.isEmpty()) {
            return List.of();
        }
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery("""
                    select forecast.forecastWeekStart, forecast.predictedRentals, category, model
                    from DemandForecast forecast join forecast.forecastModel model join forecast.category category
                    where model.status = :status and (model.modelVersion like :prefix or (:seeded = true and model.modelVersion like :legacy))
                        and model.testEndDate = :lastWeek and category.id in (:eligibleIds)
                    order by category.name, category.id, forecast.forecastWeekStart
                    """, Object[].class)
                    .setParameter("status", Status.READY)
                    .setParameter("prefix", versionPrefix(source) + "%")
                    .setParameter("seeded", source == Source.MYSQL_SEEDED_DEMO)
                    .setParameter("legacy", ACTUAL_PREFIX + "v1-%")
                    .setParameter("lastWeek", lastCompleteWeek)
                    .setParameterList("eligibleIds", eligibleIds)
                    .list().stream()
                    .map(row -> {
                        VehicleCategory category = (VehicleCategory) row[2];
                        ForecastModel model = (ForecastModel) row[3];
                        var summary = new ModelSummary(category.getName(), model.getModelVersion(),
                                model.getAlgorithm(), model.getTrainingStartDate(), model.getTrainingEndDate(),
                                model.getTestStartDate(), model.getTestEndDate(), model.getTrainedAt(),
                                model.getMae(), model.getRmse(), model.getBaselineMae(), model.getBaselineRmse());
                        return new Published(category.getId(), category.isActive(), (LocalDate) row[0],
                                (BigDecimal) row[1], summary);
                    })
                    .toList();
        }
    }

    public static List<StoredPrediction> loadSavedPredictions(Source source) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery("""
                    select model.modelVersion, model.modelPayload, forecast.forecastWeekStart, forecast.predictedRentals
                    from DemandForecast forecast join forecast.forecastModel model
                    where model.status = :status and model.modelVersion like :prefix
                    order by model.id, forecast.forecastWeekStart
                    """, Object[].class)
                    .setParameter("status", Status.READY)
                    .setParameter("prefix", versionPrefix(source) + MODEL_VERSION + "%")
                    .list().stream()
                    .map(row -> new StoredPrediction((String) row[0], (String) row[1], (LocalDate) row[2],
                            (BigDecimal) row[3]))
                    .toList();
        }
    }

}
