package ma.uir.awd.metier.service.impl;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;
import java.util.stream.Collectors;

import javax.persistence.PersistenceException;

import ma.uir.awd.dao.PublishedDemandForecastDao;
import ma.uir.awd.dao.IPublishedDemandForecastDao;
import ma.uir.awd.dao.IPublishedDemandForecastDao.Published;
import ma.uir.awd.dao.WeeklyRentalDemandDao;
import ma.uir.awd.dao.IWeeklyRentalDemandDao;
import ma.uir.awd.dao.IWeeklyRentalDemandDao.DemandHistory;
import ma.uir.awd.dao.IWeeklyRentalDemandDao.Source;
import ma.uir.awd.metier.service.ForecastPricingService;
import ma.uir.awd.metier.service.ForecastPricingService.Policy;
import ma.uir.awd.metier.service.ForecastRetraining;
import ma.uir.awd.metier.service.IForecastMetier;
import ma.uir.awd.metier.service.ForecastEligibility;
import ma.uir.awd.metier.service.ForecastEligibility.CategoryResult;

public final class ForecastMetierImpl implements IForecastMetier {
    private static final IPublishedDemandForecastDao publishedDemandForecastDao = new PublishedDemandForecastDao();
    private static final IWeeklyRentalDemandDao weeklyRentalDemandDao = new WeeklyRentalDemandDao();

    private static final Logger LOG = Logger.getLogger(ForecastMetierImpl.class.getName());
    private static final String DEMO_SNAPSHOT = "/forecasting/synthetic-demo.csv";
    private static final String DEMO_HEADER =
            "category,week_start,baseline_prediction,ridge_prediction,data_source";

    private final List<DemoForecast> demoForecasts;
    private final ForecastRetraining retraining;
    private final Policy pricingPolicy;

    public ForecastMetierImpl() throws IOException {
        this(System.getenv());
    }

    ForecastMetierImpl(Map<String, String> environment) throws IOException {
        demoForecasts = loadDemoForecasts();
        pricingPolicy = loadPricingPolicy(environment);

        Path python = configuredFile(environment, "RENTIQUE_FORECAST_PYTHON");
        Path evaluator = configuredFile(environment, "RENTIQUE_FORECAST_EVALUATOR");
        retraining = python != null && evaluator != null && Files.isExecutable(python) && Files.isReadable(evaluator)
                ? new ForecastRetraining(() -> RealDemandForecastJob.run(python, evaluator),
                        failure -> LOG.warning("Forecast retraining failed (" + failure.getClass().getSimpleName() + ")"))
                : null;
    }

    @Override
    public Dashboard dashboard() {
        RetrainingStatus retrainingStatus = retraining == null ? null : retraining.status();
        boolean seeded = false;
        try {
            Source source = weeklyRentalDemandDao.source();
            seeded = source == Source.MYSQL_SEEDED_DEMO;
            DemandHistory history = weeklyRentalDemandDao.extract(LocalDate.now());
            Set<Long> eligibleIds = ForecastEligibility.evaluate(history).stream()
                    .filter(CategoryResult::eligible)
                    .map(CategoryResult::categoryId)
                    .collect(Collectors.toSet());
            var forecasts = publishedDemandForecastDao.findCurrent(history.lastCompleteWeekStart(), eligibleIds, source);
            HistoryStatus status = eligibleIds.isEmpty() ? HistoryStatus.INSUFFICIENT_DATA : HistoryStatus.ELIGIBLE;
            if (!forecasts.isEmpty()) {
                status = HistoryStatus.READY;
            }
            return new Dashboard(status, seeded, history.totalRentals(), history.lastCompleteWeekStart(),
                    eligibleIds.size(), ForecastEligibility.MIN_WEEKS, ForecastEligibility.MIN_RENTALS,
                    forecasts.stream().map(row -> new PublishedForecast(
                            row.model().categoryName(), row.weekStart(), row.rentals())).toList(),
                    forecasts.stream().map(Published::model).distinct().map(ForecastMetierImpl::summary).toList(),
                    pricingPolicy, pricingPolicy == null ? List.of() :
                            ForecastPricingService.recommend(history, forecasts, pricingPolicy),
                    demoForecasts, retrainingStatus);
        } catch (PersistenceException | IllegalStateException exception) {
            LOG.warning("Unable to read forecast history (" + exception.getClass().getSimpleName() + ")");
            return new Dashboard(HistoryStatus.HISTORY_UNAVAILABLE, seeded, 0, null, 0,
                    ForecastEligibility.MIN_WEEKS, ForecastEligibility.MIN_RENTALS, List.of(), List.of(),
                    pricingPolicy, List.of(), demoForecasts, retrainingStatus);
        }
    }

    @Override
    public RetrainingRequest requestRetraining() {
        if (retraining == null) {
            return RetrainingRequest.UNAVAILABLE;
        }
        return retraining.request() ? RetrainingRequest.ACCEPTED : RetrainingRequest.ALREADY_RUNNING;
    }

    @Override
    public void close() {
        if (retraining != null) {
            retraining.close();
        }
    }

    private static ModelSummary summary(IPublishedDemandForecastDao.ModelSummary model) {
        return new ModelSummary(model.categoryName(), model.version(), model.algorithm(),
                model.trainingStart(), model.trainingEnd(), model.testStart(), model.testEnd(), model.trainedAt(),
                model.mae(), model.rmse(), model.baselineMae(), model.baselineRmse());
    }

    private static Policy loadPricingPolicy(Map<String, String> environment) {
        Policy defaults = ForecastPricingService.DEFAULT_POLICY;
        try {
            return new Policy(
                    configuredNumber(environment, "RENTIQUE_PRICING_REFERENCE_WEEKS", defaults.referenceWeeks()),
                    configuredNumber(environment, "RENTIQUE_PRICING_DEMAND_BAND_PERCENT", defaults.demandBandPercent()),
                    configuredNumber(environment, "RENTIQUE_PRICING_ADJUSTMENT_PERCENT", defaults.adjustmentPercent()));
        } catch (IllegalArgumentException exception) {
            LOG.warning("Forecast pricing recommendations disabled due to invalid policy settings");
            return null;
        }
    }

    private static int configuredNumber(Map<String, String> environment, String key, int fallback) {
        String value = environment.get(key);
        return value == null || value.isBlank() ? fallback : Integer.parseInt(value.strip());
    }

    private static Path configuredFile(Map<String, String> environment, String key) {
        String value = environment.get(key);
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            Path path = Path.of(value);
            if (path.isAbsolute() && Files.isRegularFile(path)) {
                return path;
            }
        } catch (IllegalArgumentException exception) {
            // Report the setting name without copying its value into logs.
        }
        LOG.warning("Invalid forecasting file configured in " + key);
        return null;
    }

    private static List<DemoForecast> loadDemoForecasts() throws IOException {
        InputStream snapshot = ForecastMetierImpl.class.getResourceAsStream(DEMO_SNAPSHOT);
        if (snapshot == null) {
            throw new IOException("Missing resource " + DEMO_SNAPSHOT);
        }

        List<DemoForecast> rows = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(snapshot, StandardCharsets.UTF_8))) {
            if (!DEMO_HEADER.equals(reader.readLine())) {
                throw new IOException("Unexpected synthetic forecast header");
            }
            String line;
            while ((line = reader.readLine()) != null) {
                String[] values = line.split(",", -1);
                if (values.length != 5 || !values[0].matches("demo_category_[1-3]")
                        || !"SYNTHETIC_DEMO".equals(values[4])) {
                    throw new IOException("Invalid synthetic forecast row");
                }
                rows.add(new DemoForecast("Demo Category " + values[0].substring("demo_category_".length()),
                        LocalDate.parse(values[1]),
                        new BigDecimal(values[2]).setScale(2, RoundingMode.HALF_UP),
                        new BigDecimal(values[3]).setScale(2, RoundingMode.HALF_UP)));
            }
        }
        if (rows.isEmpty()) {
            throw new IOException("Empty synthetic forecast snapshot");
        }
        return List.copyOf(rows);
    }
}
