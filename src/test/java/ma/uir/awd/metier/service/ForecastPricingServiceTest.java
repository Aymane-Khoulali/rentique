package ma.uir.awd.metier.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import ma.uir.awd.dao.IPublishedDemandForecastDao.ModelSummary;
import ma.uir.awd.dao.IPublishedDemandForecastDao.Published;
import ma.uir.awd.dao.IWeeklyRentalDemandDao.DemandHistory;
import ma.uir.awd.dao.IWeeklyRentalDemandDao.WeeklyDemand;
import ma.uir.awd.metier.service.ForecastPricingService.Policy;
import ma.uir.awd.metier.service.ForecastPricingService.Signal;

public final class ForecastPricingServiceTest {

    private static final LocalDate LAST_WEEK = LocalDate.of(2026, 12, 7);
    private static final ModelSummary MODEL = new ModelSummary(
            "Compact", "fixture", "RIDGE", null, null, null, null, null, null, null, null, null);

    private ForecastPricingServiceTest() {}

    public static void main(String[] args) {
        Policy rules = new Policy(2, 20, 10);
        var history = history(row(7, LAST_WEEK.minusWeeks(2), 100), row(7, LAST_WEEK.minusWeeks(1), 0),
                row(7, LAST_WEEK, 20), row(8, LAST_WEEK, 1000));

        var forecasts = List.of(
                forecast(7, true, 1, "12.00"), forecast(7, true, 2, "8.00"),
                forecast(7, true, 3, "11.99"), forecast(7, false, 4, "13.00"));
        var suggestions = ForecastPricingService.recommend(history, forecasts, rules);

        require(suggestions.size() == 3, "Inactive category rows are excluded");
        require(suggestions.stream().allMatch(row -> row.referenceStarts().equals(new BigDecimal("10.00"))),
                "Recent complete weeks include zeros and exclude other categories and earlier weeks");
        require(suggestions.get(0).adjustmentPercent() == 10
                        && suggestions.get(0).signal() == Signal.ABOVE_BASELINE,
                "Upper threshold is inclusive");
        require(suggestions.get(1).adjustmentPercent() == -10
                        && suggestions.get(1).signal() == Signal.BELOW_BASELINE,
                "Lower threshold is inclusive");
        require(suggestions.get(2).adjustmentPercent() == 0
                        && suggestions.get(2).signal() == Signal.WITHIN_BAND,
                "Forecast inside the band holds the current rate");

        var custom = ForecastPricingService.recommend(history,
                List.of(forecast(7, true, 1, "11.00")), new Policy(2, 10, 5));
        require(custom.get(0).adjustmentPercent() == 5, "Configuration controls both threshold and adjustment");

        var sparse = ForecastPricingService.recommend(history(row(7, LAST_WEEK, 12)),
                List.of(forecast(7, true, 1, "50")), rules);
        require(sparse.get(0).signal() == Signal.NO_REFERENCE, "Missing reference week prevents a suggestion");

        var zero = ForecastPricingService.recommend(history(row(7, LAST_WEEK.minusWeeks(1), 0), row(7, LAST_WEEK, 0)),
                List.of(forecast(7, true, 1, "50")), rules);
        require(zero.get(0).signal() == Signal.NO_REFERENCE, "Zero reference average prevents a suggestion");
        require(ForecastPricingService.recommend(history, List.of(), rules).isEmpty(),
                "No published real forecasts means no recommendations");
        System.out.println("Forecast pricing: thresholds, configuration, reference history and empty states passed");
    }

    private static DemandHistory history(WeeklyDemand... rows) {
        return new DemandHistory(List.of(rows), 0, null, LAST_WEEK);
    }

    private static WeeklyDemand row(long category, LocalDate weekStart, long rentals) {
        return new WeeklyDemand(category, "Compact", weekStart, rentals);
    }

    private static Published forecast(long category, boolean active, int offset, String prediction) {
        return new Published(category, active, LAST_WEEK.plusWeeks(offset), new BigDecimal(prediction), MODEL);
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
