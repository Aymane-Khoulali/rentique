package ma.uir.awd.web.servlet;

import java.io.IOException;
import java.time.LocalDateTime;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import org.hibernate.Session;
import ma.uir.awd.config.HibernateUtil;
import ma.uir.awd.entity.Vehicle;
import ma.uir.awd.metier.service.ReservationService;
import ma.uir.awd.metier.service.impl.HibernateReservationService;

@WebServlet("/vehicles")
public final class VehicleCatalogueServlet extends HttpServlet {
    private final ReservationService reservations = new HibernateReservationService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String category = filter(request, "category");
        String fuel = filter(request, "fuel");
        String gearbox = filter(request, "gearbox");
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            List<Vehicle> all = session.createQuery("""
                    select v from Vehicle v join fetch v.category c
                    where v.active = true and c.active = true order by v.brand, v.model, v.id
                    """, Vehicle.class).list();
            request.setAttribute("catalogueCategories", all.stream()
                    .map(v -> v.getCategory().getName()).distinct().toList());
            BigDecimal min = price(request, "minPrice");
            BigDecimal max = price(request, "maxPrice");
            if (min != null && max != null && min.compareTo(max) > 0) {
                throw new IllegalArgumentException("Minimum price must not exceed maximum price.");
            }
            String pickupText = filter(request, "pickupDate");
            String returnText = filter(request, "returnDate");
            LocalDateTime pickup = pickupText.isEmpty() ? null : LocalDateTime.parse(pickupText);
            LocalDateTime end = returnText.isEmpty() ? null : LocalDateTime.parse(returnText);
            if ((pickup == null) != (end == null) || (pickup != null && !end.isAfter(pickup))) {
                throw new IllegalArgumentException("Enter both dates with return after pickup.");
            }
            var vehicles = all.stream()
                    .filter(v -> category.isEmpty() || v.getCategory().getName().toLowerCase(Locale.ROOT).equals(category))
                    .filter(v -> fuel.isEmpty() || v.getFuelType().name().equalsIgnoreCase(fuel))
                    .filter(v -> gearbox.isEmpty() || v.getGearbox().name().equalsIgnoreCase(gearbox))
                    .filter(v -> min == null || v.getDailyRate().compareTo(min) >= 0)
                    .filter(v -> max == null || v.getDailyRate().compareTo(max) <= 0)
                    .filter(v -> pickup == null || (v.getStatus() == Vehicle.Status.AVAILABLE
                            && reservations.isVehicleAvailable(v.getId(), pickup, end)))
                    .toList();
            request.setAttribute("vehicles", vehicles);
            var photos = new java.util.HashMap<Long, VehiclePhotos.Photo>();
            for (Vehicle vehicle : vehicles) {
                photos.put(vehicle.getId(), VehiclePhotos.resolve(getServletContext(), vehicle));
            }
            request.setAttribute("vehiclePhotos", photos);
            request.getRequestDispatcher("/WEB-INF/views/catalogue/vehicles.jsp").forward(request, response);
        } catch (IllegalArgumentException | java.time.DateTimeException e) {
            response.sendError(400, "Invalid search filters. Enter nonnegative prices and a valid rental period.");
        }
    }

    private static String filter(HttpServletRequest request, String name) {
        String value = request.getParameter(name);
        return value == null ? "" : value.strip();
    }

    private static BigDecimal price(HttpServletRequest request, String name) {
        String value = filter(request, name);
        if (value.isEmpty()) return null;
        if (!value.matches("[0-9]{1,8}(\\.[0-9]{1,2})?")) {
            throw new IllegalArgumentException("Invalid price.");
        }
        return new BigDecimal(value);
    }
}
