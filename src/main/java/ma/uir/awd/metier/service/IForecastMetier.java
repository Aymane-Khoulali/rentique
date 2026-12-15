package ma.uir.awd.metier.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import ma.uir.awd.metier.service.ForecastPricingService.Policy;
import ma.uir.awd.metier.service.ForecastPricingService.Recommendation;

public interface IForecastMetier extends AutoCloseable {

    enum HistoryStatus { INSUFFICIENT_DATA, ELIGIBLE, READY, HISTORY_UNAVAILABLE }

    enum RetrainingState { IDLE, RUNNING, READY, INSUFFICIENT_DATA, FAILED }

    enum RetrainingRequest { ACCEPTED, ALREADY_RUNNING, UNAVAILABLE }

    record RetrainingStatus(RetrainingState state, Instant updatedAt, int evaluated, int published) {}

    record DemoForecast(String category, LocalDate weekStart, BigDecimal seasonalNaive, BigDecimal ridge) {}

    record ModelSummary(String categoryName, String version, String algorithm,
                        LocalDate trainingStart, LocalDate trainingEnd, LocalDate testStart, LocalDate testEnd,
                        LocalDateTime trainedAt, BigDecimal mae, BigDecimal rmse,
                        BigDecimal baselineMae, BigDecimal baselineRmse) {}

    record PublishedForecast(String categoryName, LocalDate weekStart, BigDecimal rentals) {}

    record Dashboard(HistoryStatus status, boolean seededHistory, long historyRentals, LocalDate lastCompleteWeek,
                     int eligibleCategories, int minimumWeeks, long minimumRentals,
                     List<PublishedForecast> forecasts, List<ModelSummary> models,
                     Policy pricingPolicy, List<Recommendation> recommendations,
                     List<DemoForecast> demoForecasts, RetrainingStatus retrainingStatus) {}

    Dashboard dashboard();

    RetrainingRequest requestRetraining();

    @Override
    void close();
}
