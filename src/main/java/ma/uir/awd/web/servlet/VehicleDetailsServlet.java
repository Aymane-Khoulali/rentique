package ma.uir.awd.web.servlet;

import java.io.IOException;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import ma.uir.awd.metier.service.IApplicationReadMetier;
import ma.uir.awd.metier.service.impl.ApplicationReadMetierImpl;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;


import ma.uir.awd.entity.Vehicle;
import ma.uir.awd.web.security.WebSessionSecurity;

@WebServlet("/vehicle")
public final class VehicleDetailsServlet extends HttpServlet {
    private final IApplicationReadMetier reads = new ApplicationReadMetierImpl();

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


        Vehicle vehicle = reads.publicVehicle(vehicleId);
        if (vehicle == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, "Vehicle not found");
            return;
        }
        request.setAttribute("vehicle", vehicle);
        request.setAttribute("vehiclePhoto", VehiclePhotos.resolve(getServletContext(), vehicle));
        request.setAttribute("equipmentOptions", reads.activeEquipment());
        ZonedDateTime bookingTime = ZonedDateTime.now();
        request.setAttribute("bookingZone", bookingTime.getZone().getId());
        request.setAttribute("bookingTimeIso", bookingTime.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME));
        request.setAttribute("bookingTimeDisplay", bookingTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));
        request.setAttribute("bookingCsrfToken", WebSessionSecurity.csrfToken(request));
        request.setAttribute("earliestPickup", bookingTime.toLocalDateTime()
                .truncatedTo(ChronoUnit.MINUTES).plusMinutes(1));

        response.setHeader("Cache-Control", "no-store");

        request.getRequestDispatcher(
                "/WEB-INF/views/catalogue/vehicle-details.jsp"
        ).forward(request, response);
    }
}
