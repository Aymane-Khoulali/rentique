package ma.uir.awd.web.servlet;

import java.io.IOException;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import ma.uir.awd.metier.service.IAgencySettingsMetier;
import ma.uir.awd.metier.service.impl.AgencySettingsMetierImpl;
import ma.uir.awd.web.security.WebSessionSecurity;

@WebServlet("/admin/settings")
public final class AdminAgencySettingsServlet extends HttpServlet {

    private final IAgencySettingsMetier settings = new AgencySettingsMetierImpl();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException, ServletException {
        render(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException, ServletException {
        if (!WebSessionSecurity.validCsrf(request)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Invalid form token");
            return;
        }
        try {
            settings.saveBillingRates(request.getParameter("vatRate"), request.getParameter("lateFeePerDay"));
        } catch (IllegalArgumentException e) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            request.setAttribute("error", e.getMessage());
            request.setAttribute("submitted", true);
            render(request, response);
            return;
        } catch (IllegalStateException e) {
            response.sendError(HttpServletResponse.SC_CONFLICT, e.getMessage());
            return;
        }
        response.sendRedirect(request.getContextPath() + "/admin/settings?saved=1");
    }

    private void render(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            request.setAttribute("settings", settings.findCurrent());
        } catch (IllegalStateException e) {
            response.sendError(HttpServletResponse.SC_CONFLICT, e.getMessage());
            return;
        }
        request.setAttribute("csrfToken", WebSessionSecurity.csrfToken(request));
        request.getRequestDispatcher("/WEB-INF/views/admin/settings/index.jsp").forward(request, response);
    }
}
