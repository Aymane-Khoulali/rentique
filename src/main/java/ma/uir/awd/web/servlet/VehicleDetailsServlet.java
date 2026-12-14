package ma.uir.awd.web.servlet;

import java.io.IOException;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.hibernate.Session;

import ma.uir.awd.config.HibernateUtil;
import ma.uir.awd.entity.Vehicle;

@WebServlet("/vehicle")
public final class VehicleDetailsServlet extends HttpServlet {

    @Override
    protected void doGet(
            HttpServletRequest request,
            HttpServletResponse response
    ) throws ServletException, IOException {

        String rawId = request.getParameter("id");
        Long vehicleId;

        try {
            vehicleId = Long.valueOf(rawId);

            if (vehicleId <= 0) {
                response.sendError(
                        HttpServletResponse.SC_BAD_REQUEST,
                        "Invalid vehicle ID"
                );
                return;
            }
        } catch (NumberFormatException exception) {
            response.sendError(
                    HttpServletResponse.SC_BAD_REQUEST,
                    "Invalid vehicle ID"
            );
            return;
        }

        try (Session session =
                HibernateUtil.getSessionFactory().openSession()) {

            List<Vehicle> vehicles = session.createQuery(
                    "SELECT v FROM Vehicle v " +
                    "JOIN FETCH v.category c " +
                    "WHERE v.id = :id " +
                    "AND v.active = true " +
                    "AND c.active = true",
                    Vehicle.class
            )
            .setParameter("id", vehicleId)
            .setMaxResults(1)
            .getResultList();

            if (vehicles.isEmpty()) {
                response.sendError(
                        HttpServletResponse.SC_NOT_FOUND,
                        "Vehicle not found"
                );
                return;
            }

            request.setAttribute("vehicle", vehicles.get(0));
            ZonedDateTime bookingTime = ZonedDateTime.now();
            request.setAttribute("bookingTime", bookingTime);
            request.setAttribute("earliestPickup", bookingTime.toLocalDateTime()
                    .truncatedTo(ChronoUnit.MINUTES).plusMinutes(1));

            response.setHeader("Cache-Control", "no-store");

            request.getRequestDispatcher(
                    "/WEB-INF/views/catalogue/vehicle-details.jsp"
            ).forward(request, response);
        }
    }
}
