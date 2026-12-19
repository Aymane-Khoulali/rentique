package ma.uir.awd.dao;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Set;

import ma.uir.awd.config.DatabaseConfig;
import ma.uir.awd.config.HibernateUtil;
import ma.uir.awd.dao.IWeeklyRentalDemandDao.WeeklyDemand;
import ma.uir.awd.metier.service.ForecastPricingService;
import ma.uir.awd.metier.service.IForecastMetier;
import ma.uir.awd.metier.service.IForecastMetier.HistoryStatus;
import ma.uir.awd.metier.service.impl.ForecastMetierImpl;

public final class WeeklyRentalDemandDaoIntegrationTest {

    private WeeklyRentalDemandDaoIntegrationTest() {}

    public static void main(String[] args) throws IOException {
        if (!"rentique_forecast_fixture".equals(DatabaseConfig.load().get("DB_NAME"))) {
            throw new IllegalStateException("Run with scripts/test-weekly-demand-dao.sh");
        }

        try {
            if (List.of(args).equals(List.of("--published"))) {
                verifyPublishedForecasts();
                return;
            }
            var history = new WeeklyRentalDemandDao().extract(LocalDate.parse("2026-01-19"));
            var expected = List.of(
                    demand(11, "Fixture Compact", "2025-12-22", 2),
                    demand(11, "Fixture Compact", "2025-12-29", 0),
                    demand(11, "Fixture Compact", "2026-01-05", 1),
                    demand(11, "Fixture Compact", "2026-01-12", 1),
                    demand(22, "Fixture SUV", "2026-01-05", 1),
                    demand(22, "Fixture SUV", "2026-01-12", 0)
            );

            require(history.observations().equals(expected),
                    "Joined category weeks and zero-filled gaps: " + history.observations());
            require(history.totalRentals() == 5, "Five fulfilled starts in complete weeks");
            require(LocalDate.parse("2025-12-22").equals(history.firstRentalDate()),
                    "Earliest actual pickup date");
            require(LocalDate.parse("2026-01-12").equals(history.lastCompleteWeekStart()),
                    "Last complete week starts January 12");

            var afterAnotherWeek = new WeeklyRentalDemandDao().extract(LocalDate.parse("2026-01-26"));
            require(afterAnotherWeek.totalRentals() == 6
                            && afterAnotherWeek.observations().contains(
                                    demand(11, "Fixture Compact", "2026-01-19", 1)),
                    "Pickup at the previous cutoff appears once its week closes");
            System.out.println("Weekly rental demand DAO: 5/5 checks passed");
        } finally {
            HibernateUtil.shutdown();
        }
    }

    private static void verifyPublishedForecasts() throws IOException {
        LocalDate lastWeek = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                .minusWeeks(1);
        var forecasts = new PublishedDemandForecastDao().findCurrent(lastWeek, Set.of(44L), IWeeklyRentalDemandDao.Source.MYSQL_ACTUAL_RENTALS);
        require(forecasts.size() == 4, "Current forecast query returns one four-week horizon");
        var model = forecasts.get(0).model();
        require(model.categoryName().equals("Fixture Forecast Category")
                        && model.version().startsWith("actual-demand-v2-44-")
                        && model.trainedAt() != null,
                "Current forecasts identify the published model version and training timestamp");
        require(model.trainingStart().equals(lastWeek.minusWeeks(103))
                        && model.trainingEnd().equals(lastWeek.minusWeeks(16))
                        && model.testStart().equals(lastWeek.minusWeeks(15))
                        && model.testEnd().equals(lastWeek),
                "Model summary reports the initial training window and chronological holdout");
        require(model.mae().signum() >= 0 && model.rmse().signum() >= 0
                        && model.baselineMae().signum() >= 0 && model.baselineRmse().signum() >= 0,
                "Model and baseline evaluation metrics are available");
        for (int offset = 0; offset < forecasts.size(); offset++) {
            var forecast = forecasts.get(offset);
            require(forecast.model().equals(model)
                    && forecast.weekStart().equals(lastWeek.plusWeeks(offset + 1)),
                    "Published forecasts reference the same model for four consecutive weeks");
        }
        var suggestions = ForecastPricingService.recommend(new WeeklyRentalDemandDao().extract(LocalDate.now()),
                forecasts, ForecastPricingService.DEFAULT_POLICY);
        require(suggestions.size() == 4, "Published category is eligible for four weekly suggestions");
        require(suggestions.stream().allMatch(suggestion ->
                        suggestion.referenceStarts().compareTo(new BigDecimal("9.88")) == 0
                        && suggestion.adjustmentPercent() == 0),
                "Current forecast produces no price change against actual recent rentals");

        require(new PublishedDemandForecastDao().findCurrent(lastWeek, Set.of(11L), IWeeklyRentalDemandDao.Source.MYSQL_ACTUAL_RENTALS).isEmpty(),
                "Published forecasts are limited to eligible category IDs");
        require(new PublishedDemandForecastDao().findCurrent(lastWeek.plusWeeks(1), Set.of(44L), IWeeklyRentalDemandDao.Source.MYSQL_ACTUAL_RENTALS).isEmpty(),
                "Published forecasts from older history do not appear in the current horizon");

        try (IForecastMetier metier = new ForecastMetierImpl()) {
            var dashboard = metier.dashboard();
            require(dashboard.status() == HistoryStatus.READY && !dashboard.seededHistory()
                            && dashboard.eligibleCategories() == 1 && dashboard.forecasts().size() == 4,
                    "Métier dashboard exposes the eligible fixture forecast through its interface");
            require(dashboard.models().size() == 1 && dashboard.models().get(0).version().equals(model.version()),
                    "Métier dashboard exposes the published model summary");
            require(dashboard.demoForecasts().size() == 12, "Fixed demo data remains separate");
        }
        System.out.println("Forecast Métier dashboard checks passed");
    }

    private static WeeklyDemand demand(long id, String name, String week, long starts) {
        return new WeeklyDemand(id, name, LocalDate.parse(week), starts);
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
