package ma.uir.awd.metier.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.LongSummaryStatistics;

import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.summarizingLong;

import ma.uir.awd.dao.IPublishedDemandForecastDao.Published;
import ma.uir.awd.dao.IWeeklyRentalDemandDao.DemandHistory;
import ma.uir.awd.dao.IWeeklyRentalDemandDao.WeeklyDemand;

public final class ForecastPricingService {

    public static final Policy DEFAULT_POLICY = new Policy(8, 20, 10);
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    public record Policy(int referenceWeeks, int demandBandPercent, int adjustmentPercent) {
        public Policy {
            if (referenceWeeks < 1 || referenceWeeks > 52
                    || demandBandPercent < 1 || demandBandPercent > 99
                    || adjustmentPercent < 1 || adjustmentPercent > 99) {
                throw new IllegalArgumentException("Invalid forecast pricing policy");
            }
        }
    }

    public enum Signal {
        ABOVE_BASELINE("Forecast above the recent demand band"),
        WITHIN_BAND("Forecast within the recent demand band"),
        BELOW_BASELINE("Forecast below the recent demand band"),
        NO_REFERENCE("Requires a full reference window with recorded starts");

        private final String reason;

        Signal(String reason) {
            this.reason = reason;
        }

        public String reason() {
            return reason;
        }
    }

    public record Recommendation(String categoryName, LocalDate weekStart, BigDecimal predictedStarts,
                                 BigDecimal referenceStarts, int adjustmentPercent, Signal signal) {}

    private ForecastPricingService() {}

    public static List<Recommendation> recommend(DemandHistory history, List<Published> forecasts, Policy policy) {
        if (forecasts.isEmpty()) {
            return List.of();
        }

        LocalDate earliestWeek = history.lastCompleteWeekStart().minusWeeks(policy.referenceWeeks() - 1L);
        var recent = history.observations().stream()
                .filter(row -> !row.weekStart().isBefore(earliestWeek))
                .collect(groupingBy(WeeklyDemand::categoryId, summarizingLong(WeeklyDemand::rentalStarts)));

        return forecasts.stream()
                .filter(Published::categoryActive)
                .map(forecast -> recommend(forecast, recent.get(forecast.categoryId()), policy))
                .toList();
    }

    private static Recommendation recommend(Published forecast, LongSummaryStatistics recent, Policy policy) {
        var model = forecast.model();
        if (recent == null || recent.getCount() != policy.referenceWeeks() || recent.getSum() == 0) {
            return new Recommendation(model.categoryName(), forecast.weekStart(), forecast.rentals(),
                    null, 0, Signal.NO_REFERENCE);
        }

        BigDecimal total = BigDecimal.valueOf(recent.getSum());
        BigDecimal weeks = BigDecimal.valueOf(policy.referenceWeeks());
        BigDecimal reference = total.divide(weeks, 2, RoundingMode.HALF_UP);

        // Compare against the exact mean before rounding it for display.
        BigDecimal scaledForecast = forecast.rentals().multiply(weeks).multiply(HUNDRED);
        BigDecimal upper = total.multiply(BigDecimal.valueOf(100 + policy.demandBandPercent()));
        BigDecimal lower = total.multiply(BigDecimal.valueOf(100 - policy.demandBandPercent()));

        Signal signal = Signal.WITHIN_BAND;
        int adjustment = 0;
        if (scaledForecast.compareTo(upper) >= 0) {
            signal = Signal.ABOVE_BASELINE;
            adjustment = policy.adjustmentPercent();
        } else if (scaledForecast.compareTo(lower) <= 0) {
            signal = Signal.BELOW_BASELINE;
            adjustment = -policy.adjustmentPercent();
        }

        return new Recommendation(model.categoryName(), forecast.weekStart(), forecast.rentals(),
                reference, adjustment, signal);
    }
}
