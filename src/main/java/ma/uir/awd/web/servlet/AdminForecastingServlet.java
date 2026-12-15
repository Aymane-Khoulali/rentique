package ma.uir.awd.web.servlet;

import java.io.IOException;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import ma.uir.awd.metier.service.IForecastMetier;
import ma.uir.awd.metier.service.IForecastMetier.Dashboard;
import ma.uir.awd.metier.service.IForecastMetier.HistoryStatus;
import ma.uir.awd.metier.service.IForecastMetier.RetrainingRequest;
import ma.uir.awd.metier.service.impl.ForecastMetierImpl;
import ma.uir.awd.web.security.WebSessionSecurity;

@WebServlet({"/admin/forecasting", "/admin/forecasting/retrain"})
public final class AdminForecastingServlet extends HttpServlet {

    private static final String DASHBOARD = "/admin/forecasting";
    private static final String RETRAIN = DASHBOARD + "/retrain";

    private IForecastMetier forecasts;

    @Override
    public void init() throws ServletException {
        try {
            forecasts = new ForecastMetierImpl();
        } catch (IOException | IllegalArgumentException exception) {
            throw new ServletException("Unable to initialize forecasting", exception);
        }
    }

    @Override
    public void destroy() {
        if (forecasts != null) {
            forecasts.close();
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
        if (forecasts.requestRetraining() == RetrainingRequest.UNAVAILABLE) {
            response.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
            return;
        }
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

        Dashboard dashboard = forecasts.dashboard();
        if (dashboard.status() == HistoryStatus.HISTORY_UNAVAILABLE) {
            response.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
        }
        if (dashboard.retrainingStatus() != null) {
            request.setAttribute("retrainingStatus", dashboard.retrainingStatus());
            request.setAttribute("forecastCsrfToken", WebSessionSecurity.csrfToken(request));
        }
        request.setAttribute("demoForecasts", dashboard.demoForecasts());
        request.setAttribute("minimumWeeks", dashboard.minimumWeeks());
        request.setAttribute("minimumRentals", dashboard.minimumRentals());
        request.setAttribute("seededHistory", dashboard.seededHistory());
        request.setAttribute("historyRentals", dashboard.historyRentals());
        request.setAttribute("lastCompleteWeek", dashboard.lastCompleteWeek());
        request.setAttribute("eligibleCategories", dashboard.eligibleCategories());
        request.setAttribute("publishedForecasts", dashboard.forecasts());
        request.setAttribute("publishedModels", dashboard.models());
        request.setAttribute("pricingPolicy", dashboard.pricingPolicy());
        request.setAttribute("pricingRecommendations", dashboard.recommendations());
        request.setAttribute("historyStatus", dashboard.status().name());
        request.getRequestDispatcher("/WEB-INF/views/admin/forecasting/index.jsp")
                .forward(request, response);
    }
}
