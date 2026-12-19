package ma.uir.awd.web.servlet;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import org.hibernate.Session;

import ma.uir.awd.config.HibernateUtil;
import ma.uir.awd.entity.Maintenance;
import ma.uir.awd.entity.MaintenanceCorrection;
import ma.uir.awd.entity.User;
import ma.uir.awd.entity.Vehicle;
import ma.uir.awd.metier.service.MaintenanceService;
import ma.uir.awd.metier.service.impl.MaintenanceServiceImpl;
import ma.uir.awd.web.security.WebSessionSecurity;

@WebServlet("/admin/maintenance")
public final class AdminMaintenanceServlet extends HttpServlet {

    private static final String NOTICE =
            "rentique.admin.maintenanceNotice";
    private static final String ERROR =
            "rentique.admin.maintenanceError";

    private final MaintenanceService service =
            new MaintenanceServiceImpl();

    @Override
    protected void doGet(HttpServletRequest request,
                         HttpServletResponse response)
            throws ServletException, IOException {

        response.setHeader("Cache-Control", "no-store");
        consumeFlash(request);

        String view = request.getParameter("view");

        if (view == null || view.isBlank()) {
            showList(request, response);
        } else if ("form".equals(view)) {
            showForm(request, response);
        } else {
            response.sendError(
                    HttpServletResponse.SC_BAD_REQUEST,
                    "Unsupported maintenance view");
        }
    }

    private void showList(HttpServletRequest request,
                          HttpServletResponse response)
            throws ServletException, IOException {

        try (Session session =
                     HibernateUtil.getSessionFactory().openSession()) {

            List<Maintenance> maintenanceRecords =
                    session.createQuery(
                            "select m from Maintenance m "
                            + "join fetch m.vehicle "
                            + "order by m.startDate desc, m.id desc",
                            Maintenance.class)
                    .setMaxResults(200)
                    .list();

            List<MaintenanceCorrection> corrections =
                    session.createQuery(
                            "select c from MaintenanceCorrection c "
                            + "join fetch c.maintenance "
                            + "join fetch c.approvedByUser "
                            + "order by c.correctedAt desc, c.id desc",
                            MaintenanceCorrection.class)
                    .setMaxResults(100)
                    .list();

            request.setAttribute(
                    "maintenanceRecords", maintenanceRecords);
            request.setAttribute("corrections", corrections);
            request.setAttribute("planned", maintenanceRecords.stream()
                    .filter(record -> record.getStatus() == Maintenance.Status.PLANNED).count());
            request.setAttribute("completed", maintenanceRecords.stream()
                    .filter(record -> record.getStatus() == Maintenance.Status.COMPLETED).count());
            request.setAttribute("cancelled", maintenanceRecords.stream()
                    .filter(record -> record.getStatus() == Maintenance.Status.CANCELLED).count());
        }

        request.getRequestDispatcher(
                "/WEB-INF/views/admin/maintenance/list.jsp"
        ).forward(request, response);
    }

    private void showForm(HttpServletRequest request,
                          HttpServletResponse response)
            throws ServletException, IOException {

        try (Session session =
                     HibernateUtil.getSessionFactory().openSession()) {

            String rawId = request.getParameter("id");

            if (rawId != null && !rawId.isBlank()) {
                Long id = parseId(rawId);

                Maintenance record = session.createQuery(
                        "select m from Maintenance m "
                        + "join fetch m.vehicle "
                        + "where m.id = :id",
                        Maintenance.class)
                        .setParameter("id", id)
                        .uniqueResult();

                if (record == null) {
                    response.sendError(
                            HttpServletResponse.SC_NOT_FOUND,
                            "Maintenance record not found");
                    return;
                }

                if (record.getStatus() != Maintenance.Status.PLANNED) {
                    response.sendError(
                            HttpServletResponse.SC_CONFLICT,
                            "Only planned maintenance can be edited");
                    return;
                }

                request.setAttribute("maintenance", record);
            }

            List<Vehicle> vehicles = session.createQuery(
                    "select v from Vehicle v "
                    + "join fetch v.category "
                    + "order by v.brand, v.model, v.id",
                    Vehicle.class)
                    .list();

            request.setAttribute("vehicles", vehicles.stream().filter(Vehicle::isActive).toList());

        } catch (IllegalArgumentException invalid) {
            response.sendError(
                    HttpServletResponse.SC_BAD_REQUEST,
                    "Invalid maintenance record ID");
            return;
        }

        request.getRequestDispatcher(
                "/WEB-INF/views/admin/maintenance/form.jsp"
        ).forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request,
                          HttpServletResponse response)
            throws IOException {

        request.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-store");

        if (!WebSessionSecurity.validCsrf(request)) {
            response.sendError(
                    HttpServletResponse.SC_FORBIDDEN,
                    "Invalid form token");
            return;
        }

        // AuthorizationFilter verifies staff access to maintenance.
        // For audited corrections, use only verified session identity.
        Long sessionUserId = WebSessionSecurity.currentUserId(request);
        Object verifiedId = request.getAttribute("authenticatedUserId");
        Object verifiedRole = request.getAttribute("authenticatedUserRole");

        if (sessionUserId == null
                || !sessionUserId.equals(verifiedId)
                || (verifiedRole != User.Role.ADMIN && verifiedRole != User.Role.AGENT)) {
            response.sendError(
                    HttpServletResponse.SC_FORBIDDEN,
                    "Staff authentication required");
            return;
        }

        String action = request.getParameter("action");
        if ("correct".equals(action) && verifiedRole != User.Role.ADMIN) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        if (!"schedule".equals(action)
                && !"update".equals(action)
                && !"complete".equals(action)
                && !"cancel".equals(action)
                && !"correct".equals(action)) {
            response.sendError(
                    HttpServletResponse.SC_BAD_REQUEST,
                    "Unsupported maintenance action");
            return;
        }

        try {
            String notice;

            switch (action) {
                case "schedule": {
                    Long vehicleId = parseId(
                            request.getParameter("vehicleId"));

                    Long id = service.scheduleMaintenance(
                            vehicleId,
                            parseDate(request.getParameter("startDate")),
                            parseDate(request.getParameter("endDate")),
                            request.getParameter("type"),
                            parseMoney(request.getParameter("cost")),
                            parseMileage(request.getParameter("mileage")),
                            request.getParameter("notes"));

                    notice = "Maintenance #" + id
                            + " scheduled successfully.";
                    break;
                }

                case "update": {
                    Long id = parseId(
                            request.getParameter("maintenanceId"));

                    service.updatePlannedMaintenance(
                            id,
                            parseDate(request.getParameter("startDate")),
                            parseDate(request.getParameter("endDate")),
                            request.getParameter("type"),
                            parseMoney(request.getParameter("cost")),
                            parseMileage(request.getParameter("mileage")),
                            request.getParameter("notes"));

                    notice = "Maintenance #" + id + " updated.";
                    break;
                }

                case "complete": {
                    Long id = parseId(
                            request.getParameter("maintenanceId"));
                    service.completeMaintenance(id);
                    notice = "Maintenance #" + id + " completed.";
                    break;
                }

                case "cancel": {
                    Long id = parseId(
                            request.getParameter("maintenanceId"));
                    service.cancelPlannedMaintenance(id);
                    notice = "Maintenance #" + id + " cancelled.";
                    break;
                }

                case "correct": {
                    Long id = parseId(
                            request.getParameter("maintenanceId"));

                    service.correctCompletedMaintenance(
                            id,
                            request.getParameter("fieldName"),
                            request.getParameter("newValue"),
                            request.getParameter("reason"),
                            sessionUserId);

                    notice = "Correction recorded for maintenance #"
                            + id + ".";
                    break;
                }

                default:
                    throw new IllegalArgumentException(
                            "Unsupported maintenance action");
            }

            flash(request, NOTICE, notice);

        } catch (IllegalArgumentException
                 | IllegalStateException exception) {

            // Do not expose SQL, internal class names or stack traces.
            flash(request, ERROR,
                    "Operation rejected. Check the values, "
                    + "maintenance status and vehicle availability.");
        }

        response.sendRedirect(
                request.getContextPath() + "/admin/maintenance");
    }

    private static Long parseId(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("ID required");
        }

        try {
            Long id = Long.valueOf(value);
            if (id <= 0) {
                throw new IllegalArgumentException("Invalid ID");
            }
            return id;
        } catch (NumberFormatException invalid) {
            throw new IllegalArgumentException("Invalid ID", invalid);
        }
    }

    private static LocalDateTime parseDate(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Date required");
        }

        try {
            return LocalDateTime.parse(value);
        } catch (DateTimeParseException invalid) {
            throw new IllegalArgumentException(
                    "Invalid date format", invalid);
        }
    }

    private static BigDecimal parseMoney(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Cost required");
        }
        return new BigDecimal(value);
    }

    private static int parseMileage(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Mileage required");
        }

        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException invalid) {
            throw new IllegalArgumentException(
                    "Invalid mileage", invalid);
        }
    }

    private static void flash(HttpServletRequest request,
                              String key, String message) {
        request.getSession().setAttribute(key, message);
    }

    private static void consumeFlash(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return;
        }

        request.setAttribute(
                "maintenanceNotice", session.getAttribute(NOTICE));
        request.setAttribute(
                "maintenanceError", session.getAttribute(ERROR));

        session.removeAttribute(NOTICE);
        session.removeAttribute(ERROR);
    }
}
