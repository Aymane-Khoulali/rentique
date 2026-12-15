package ma.uir.awd.web.servlet;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import org.hibernate.Session;

import ma.uir.awd.config.HibernateUtil;
import ma.uir.awd.entity.Vehicle;
import ma.uir.awd.entity.VehicleCategory;
import ma.uir.awd.metier.service.VehicleService;
import ma.uir.awd.metier.service.impl.VehicleServiceImpl;
import ma.uir.awd.web.security.WebSessionSecurity;

@WebServlet("/admin/vehicles")
public final class AdminVehicleServlet extends HttpServlet {

    private static final String NOTICE = "rentique.admin.vehicleNotice";
    private static final String ERROR = "rentique.admin.vehicleError";

    private final VehicleService service = new VehicleServiceImpl();

    @Override
    protected void doGet(HttpServletRequest request,
                         HttpServletResponse response)
            throws ServletException, IOException {

        response.setHeader("Cache-Control", "no-store");
        consumeFlash(request);

        if ("form".equals(request.getParameter("view"))) {
            showForm(request, response);
        } else {
            showList(request, response);
        }
    }

    private void showList(HttpServletRequest request,
                          HttpServletResponse response)
            throws ServletException, IOException {

        try (Session session =
                     HibernateUtil.getSessionFactory().openSession()) {

            List<Vehicle> vehicles = session.createQuery(
                    "select v from Vehicle v "
                            + "join fetch v.category "
                            + "order by v.id desc",
                    Vehicle.class)
                    .setMaxResults(500)
                    .list();

            long activeCount = vehicles.stream()
                    .filter(Vehicle::isActive)
                    .count();

            long availableCount = vehicles.stream()
                    .filter(v -> v.isActive()
                            && v.getStatus() == Vehicle.Status.AVAILABLE)
                    .count();

            long rentedCount = vehicles.stream()
                    .filter(v -> v.getStatus() == Vehicle.Status.RENTED)
                    .count();

            long maintenanceCount = vehicles.stream()
                    .filter(v -> v.getStatus() == Vehicle.Status.MAINTENANCE)
                    .count();

            request.setAttribute("vehicles", vehicles);
            request.setAttribute("vehicleCount", vehicles.size());
            request.setAttribute("activeCount", activeCount);
            request.setAttribute("availableCount", availableCount);
            request.setAttribute("rentedCount", rentedCount);
            request.setAttribute("maintenanceCount", maintenanceCount);
        }

        request.getRequestDispatcher(
                "/WEB-INF/views/admin/vehicles/list.jsp"
        ).forward(request, response);
    }

    private void showForm(HttpServletRequest request,
                          HttpServletResponse response)
            throws ServletException, IOException {

        String idValue = request.getParameter("id");

        try (Session session =
                     HibernateUtil.getSessionFactory().openSession()) {

            if (idValue != null && !idValue.isBlank()) {
                Long vehicleId = parseId(idValue);

                Vehicle vehicle = session.createQuery(
                        "select v from Vehicle v "
                                + "join fetch v.category "
                                + "where v.id = :id",
                        Vehicle.class)
                        .setParameter("id", vehicleId)
                        .uniqueResult();

                if (vehicle == null) {
                    response.sendError(
                            HttpServletResponse.SC_NOT_FOUND,
                            "Vehicle not found"
                    );
                    return;
                }

                request.setAttribute("vehicle", vehicle);
            }

            List<VehicleCategory> categories = session.createQuery(
                    "from VehicleCategory "
                            + "where active = true "
                            + "order by name, id",
                    VehicleCategory.class)
                    .list();

            request.setAttribute("categories", categories);
            Vehicle selectedVehicle = (Vehicle) request.getAttribute("vehicle");
            request.setAttribute("hasSelectedCategory", selectedVehicle != null && categories.stream().anyMatch(
                    category -> category.getId().equals(selectedVehicle.getCategory().getId())));
            request.setAttribute("fuelTypes", Vehicle.FuelType.values());
            request.setAttribute("gearboxes", Vehicle.Gearbox.values());

        } catch (IllegalArgumentException invalidId) {
            response.sendError(
                    HttpServletResponse.SC_BAD_REQUEST,
                    "Invalid vehicle ID"
            );
            return;
        }

        request.getRequestDispatcher(
                "/WEB-INF/views/admin/vehicles/form.jsp"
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
                    "Invalid form token"
            );
            return;
        }

        String action = request.getParameter("action");

        if (!"create".equals(action)
                && !"update".equals(action)
                && !"deactivate".equals(action)
                && !"reactivate".equals(action)) {

            response.sendError(
                    HttpServletResponse.SC_BAD_REQUEST,
                    "Unsupported vehicle action"
            );
            return;
        }

        try {
            switch (action) {
                case "create":
                    Long createdId = createOrUpdate(request, null);
                    flash(request, NOTICE,
                            "Vehicle #" + createdId + " created successfully.");
                    break;

                case "update":
                    Long updateId = parseId(
                            request.getParameter("vehicleId")
                    );
                    createOrUpdate(request, updateId);
                    flash(request, NOTICE,
                            "Vehicle #" + updateId + " updated successfully.");
                    break;

                case "deactivate":
                    Long deactivateId = parseId(
                            request.getParameter("vehicleId")
                    );
                    service.deactivateVehicle(deactivateId);
                    flash(request, NOTICE,
                            "Vehicle #" + deactivateId + " deactivated.");
                    break;

                case "reactivate":
                    Long reactivateId = parseId(
                            request.getParameter("vehicleId")
                    );
                    service.reactivateVehicle(reactivateId);
                    flash(request, NOTICE,
                            "Vehicle #" + reactivateId + " reactivated.");
                    break;

                default:
                    throw new IllegalArgumentException(
                            "Unsupported vehicle action"
                    );
            }

        } catch (IllegalArgumentException
                 | IllegalStateException exception) {

            flash(request, ERROR,
                    "Vehicle operation rejected: "
                            + safeMessage(exception));
        }

        response.sendRedirect(
                request.getContextPath() + "/admin/vehicles"
        );
    }

    private Long createOrUpdate(HttpServletRequest request,
                                Long vehicleId) {

        Long categoryId = parseId(request.getParameter("categoryId"));
        String brand = request.getParameter("brand");
        String model = request.getParameter("model");
        String licensePlate = request.getParameter("licensePlate");
        String fuelType = request.getParameter("fuelType");
        String gearbox = request.getParameter("gearbox");

        int seats = Integer.parseInt(request.getParameter("seats"));
        BigDecimal dailyRate =
                new BigDecimal(request.getParameter("dailyRate"));
        int mileage = Integer.parseInt(request.getParameter("mileage"));

        String photoPath = request.getParameter("photoPath");

        if (photoPath != null) {
            photoPath = photoPath.trim();
            if (photoPath.isEmpty()) {
                photoPath = null;
            }
        }

        if (vehicleId == null) {
            return service.createVehicle(
                    categoryId, brand, model, licensePlate,
                    fuelType, gearbox, seats, dailyRate,
                    mileage, photoPath
            );
        }

        service.updateVehicle(
                vehicleId, categoryId, brand, model,
                licensePlate, fuelType, gearbox,
                seats, dailyRate, mileage, photoPath
        );

        return vehicleId;
    }

    private static Long parseId(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("A valid ID is required");
        }

        try {
            Long id = Long.valueOf(raw);

            if (id <= 0) {
                throw new IllegalArgumentException(
                        "ID must be positive"
                );
            }

            return id;

        } catch (NumberFormatException invalid) {
            throw new IllegalArgumentException(
                    "Invalid numeric ID", invalid
            );
        }
    }

    private static void flash(HttpServletRequest request,
                              String key,
                              String message) {
        request.getSession().setAttribute(key, message);
    }

    private static void consumeFlash(HttpServletRequest request) {
        HttpSession session = request.getSession(false);

        if (session == null) {
            return;
        }

        request.setAttribute(
                "vehicleNotice", session.getAttribute(NOTICE)
        );
        request.setAttribute(
                "vehicleError", session.getAttribute(ERROR)
        );

        session.removeAttribute(NOTICE);
        session.removeAttribute(ERROR);
    }

    private static String safeMessage(RuntimeException error) {
        String message = error.getMessage();

        if (message == null || message.isBlank()) {
            return "Please verify the submitted information.";
        }

        return message;
    }
}
