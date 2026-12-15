package ma.uir.awd.web.servlet;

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
import java.util.Set;
import java.util.stream.Collectors;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.hibernate.HibernateException;

import ma.uir.awd.dao.PublishedDemandForecastDao;
import ma.uir.awd.dao.PublishedDemandForecastDao.Published;
import ma.uir.awd.dao.WeeklyRentalDemandDao;
import ma.uir.awd.dao.WeeklyRentalDemandDao.DemandHistory;
import ma.uir.awd.dao.WeeklyRentalDemandDao.Source;
import ma.uir.awd.metier.service.ForecastPricingService;
import ma.uir.awd.metier.service.ForecastPricingService.Policy;
import ma.uir.awd.metier.service.ForecastRetraining;
import ma.uir.awd.model.ForecastEligibility;
import ma.uir.awd.model.ForecastEligibility.CategoryResult;
import ma.uir.awd.model.RealDemandForecastJob;
import ma.uir.awd.web.security.WebSessionSecurity;

@WebServlet({"/admin/forecasting", "/admin/forecasting/retrain"})
public final class AdminForecastingServlet extends HttpServlet {

    private static final String DASHBOARD = "/admin/forecasting";
    private static final String RETRAIN = DASHBOARD + "/retrain";
    private static final String DEMO_SNAPSHOT = "/forecasting/synthetic-demo.csv";
    private static final String DEMO_HEADER =
            "category,week_start,baseline_prediction,ridge_prediction,data_source";

    public record DemoForecast(String category, LocalDate weekStart,
                               BigDecimal seasonalNaive, BigDecimal ridge) {}

    private List<DemoForecast> demoForecasts;
    private ForecastRetraining retraining;
    private Policy pricingPolicy;

    @Override
    public void init() throws ServletException {
        try {
            demoForecasts = loadDemoForecasts();
        } catch (IOException | IllegalArgumentException exception) {
            throw new ServletException("Unable to load the synthetic forecast snapshot", exception);
        }

        pricingPolicy = loadPricingPolicy();

        Path python = configuredFile("RENTIQUE_FORECAST_PYTHON");
        Path evaluator = configuredFile("RENTIQUE_FORECAST_EVALUATOR");
        if (python != null && evaluator != null && Files.isExecutable(python) && Files.isReadable(evaluator)) {
            retraining = new ForecastRetraining(() -> RealDemandForecastJob.run(python, evaluator),
                    failure -> log("Forecast retraining failed (" + failure.getClass().getSimpleName() + ")"));
        }
    }

    @Override
    public void destroy() {
        if (retraining != null) {
            retraining.close();
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        if (!RETRAIN.equals(request.getServletPath())) {
            response.setHeader("Allow", "GET, HEAD, OPTIONS");
            response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            return;
        }
        if (!WebSessionSecurity.validCsrf(request)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        if (retraining == null) {
            response.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
            return;
        }
        retraining.request();
        response.setStatus(HttpServletResponse.SC_SEE_OTHER);
        response.setHeader("Location", response.encodeRedirectURL(request.getContextPath() + DASHBOARD));
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!DASHBOARD.equals(request.getServletPath())) {
            response.setHeader("Allow", "POST, OPTIONS");
            response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            return;
        }
        response.setHeader("Cache-Control", "no-store");

        if (retraining != null) {
            request.setAttribute("retrainingStatus", retraining.status());
            request.setAttribute("forecastCsrfToken", WebSessionSecurity.csrfToken(request));
        }
        request.setAttribute("demoForecasts", demoForecasts);
        request.setAttribute("minimumWeeks", ForecastEligibility.MIN_WEEKS);
        request.setAttribute("minimumRentals", ForecastEligibility.MIN_RENTALS);

        try {
            Source source = WeeklyRentalDemandDao.source();
            request.setAttribute("seededHistory", source == Source.MYSQL_SEEDED_DEMO);
            DemandHistory history = WeeklyRentalDemandDao.extract(LocalDate.now());
            Set<Long> eligibleIds = ForecastEligibility.evaluate(history).stream()
                    .filter(CategoryResult::eligible)
                    .map(CategoryResult::categoryId)
                    .collect(Collectors.toSet());
            var forecasts = PublishedDemandForecastDao.findCurrent(history.lastCompleteWeekStart(), eligibleIds, source);

            request.setAttribute("historyRentals", history.totalRentals());
            request.setAttribute("lastCompleteWeek", history.lastCompleteWeekStart());
            request.setAttribute("eligibleCategories", eligibleIds.size());
            request.setAttribute("publishedForecasts", forecasts);
            request.setAttribute("publishedModels", forecasts.stream().map(Published::model).distinct().toList());
            if (pricingPolicy != null) {
                request.setAttribute("pricingPolicy", pricingPolicy);
                request.setAttribute("pricingRecommendations",
                        ForecastPricingService.recommend(history, forecasts, pricingPolicy));
            }
            String status = eligibleIds.isEmpty() ? "INSUFFICIENT_DATA" : "ELIGIBLE";
            if (!forecasts.isEmpty()) {
                status = "READY";
            }
            request.setAttribute("historyStatus", status);
        } catch (HibernateException | IllegalStateException exception) {
            log("Unable to read rental demand history (" + exception.getClass().getSimpleName() + ")");
            response.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
            request.setAttribute("historyStatus", "HISTORY_UNAVAILABLE");
        }

        request.getRequestDispatcher("/WEB-INF/views/admin/forecasting/index.jsp")
                .forward(request, response);
    }

    private Policy loadPricingPolicy() {
        Policy defaults = ForecastPricingService.DEFAULT_POLICY;
        try {
            return new Policy(
                    configuredNumber("RENTIQUE_PRICING_REFERENCE_WEEKS", defaults.referenceWeeks()),
                    configuredNumber("RENTIQUE_PRICING_DEMAND_BAND_PERCENT", defaults.demandBandPercent()),
                    configuredNumber("RENTIQUE_PRICING_ADJUSTMENT_PERCENT", defaults.adjustmentPercent()));
        } catch (IllegalArgumentException exception) {
            log("Forecast pricing recommendations disabled due to invalid policy settings");
            return null;
        }
    }

    private static int configuredNumber(String key, int fallback) {
        String value = System.getenv(key);
        return value == null || value.isBlank() ? fallback : Integer.parseInt(value.strip());
    }

    private Path configuredFile(String key) {
        String value = System.getenv(key);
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
        log("Invalid forecasting file configured in " + key);
        return null;
    }

    private static List<DemoForecast> loadDemoForecasts() throws IOException {
        InputStream snapshot = AdminForecastingServlet.class.getResourceAsStream(DEMO_SNAPSHOT);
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
                // The benchmark writes fixed, unquoted demo category identifiers.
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
