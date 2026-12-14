package ma.uir.awd.web.servlet;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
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
import ma.uir.awd.model.ForecastEligibility;
import ma.uir.awd.model.ForecastEligibility.CategoryResult;

@WebServlet("/admin/forecasting")
public final class AdminForecastingServlet extends HttpServlet {

    private static final String DEMO_SNAPSHOT = "/forecasting/synthetic-demo.csv";
    private static final String DEMO_HEADER =
            "category,week_start,baseline_prediction,ridge_prediction,data_source";

    public record DemoForecast(String category, LocalDate weekStart,
                               BigDecimal seasonalNaive, BigDecimal ridge) {}

    private List<DemoForecast> demoForecasts;

    @Override
    public void init() throws ServletException {
        try {
            demoForecasts = loadDemoForecasts();
        } catch (IOException | IllegalArgumentException exception) {
            throw new ServletException("Unable to load the synthetic forecast snapshot", exception);
        }
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        response.setHeader("Cache-Control", "no-store");

        request.setAttribute("demoForecasts", demoForecasts);
        request.setAttribute("minimumWeeks", ForecastEligibility.MIN_WEEKS);
        request.setAttribute("minimumRentals", ForecastEligibility.MIN_RENTALS);

        try {
            DemandHistory history = WeeklyRentalDemandDao.extract(LocalDate.now());
            Set<Long> eligibleIds = ForecastEligibility.evaluate(history).stream()
                    .filter(CategoryResult::eligible)
                    .map(CategoryResult::categoryId)
                    .collect(Collectors.toSet());
            var forecasts = PublishedDemandForecastDao.findCurrent(history.lastCompleteWeekStart(), eligibleIds);

            request.setAttribute("historyRentals", history.totalRentals());
            request.setAttribute("lastCompleteWeek", history.lastCompleteWeekStart());
            request.setAttribute("eligibleCategories", eligibleIds.size());
            request.setAttribute("publishedForecasts", forecasts);
            request.setAttribute("publishedModels", forecasts.stream().map(Published::model).distinct().toList());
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
