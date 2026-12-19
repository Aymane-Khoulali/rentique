package ma.uir.awd.dao;

import java.time.LocalDate;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;
import ma.uir.awd.dao.IWeeklyRentalDemandDao.Source;

public interface IPublishedDemandForecastDao {
    int HORIZON = 4;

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


    int publish(List<Candidate> candidates, LocalDateTime generatedAt, Source source, BooleanSupplier historyIsCurrent);
    List<Published> findCurrent(LocalDate lastCompleteWeek, Set<Long> eligibleIds, Source source);
    List<StoredPrediction> loadSavedPredictions(Source source);
}
