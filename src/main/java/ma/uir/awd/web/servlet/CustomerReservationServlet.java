package ma.uir.awd.web.servlet;

import java.io.IOException;
import java.util.List;

import org.hibernate.Session;

import ma.uir.awd.config.HibernateUtil;
import ma.uir.awd.entity.Reservation;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.time.format.DateTimeFormatter;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import ma.uir.awd.metier.service.ReservationService;
import ma.uir.awd.metier.service.impl.HibernateReservationService;
import ma.uir.awd.web.security.WebSessionSecurity;

@WebServlet("/customer/reservations")
public final class CustomerReservationServlet extends HttpServlet {

    private static final DateTimeFormatter RESERVATION_DATE =
            DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");

    private final ReservationService reservations =
            new HibernateReservationService();

    @Override
    protected void doGet(
            HttpServletRequest request,
            HttpServletResponse response
    ) throws ServletException, IOException {

        response.setHeader("Cache-Control", "no-store");

        Long customerId = WebSessionSecurity.currentUserId(request);

        if (customerId == null) {
            response.sendRedirect(
                    request.getContextPath() + "/login"
            );
            return;
        }

        List<Reservation> history;

        try (Session session =
                HibernateUtil.getSessionFactory().openSession()) {

            history = session.createQuery(
                    "SELECT r FROM Reservation r "
                  + "JOIN FETCH r.vehicle v "
                  + "WHERE r.customer.id = :customerId "
                  + "ORDER BY r.createdAt DESC, r.id DESC",
                    Reservation.class
            )
            .setParameter("customerId", customerId)
            .setMaxResults(100)
            .getResultList();
        }

        request.setAttribute("reservations", history);
        request.setAttribute("reservationDateFormatter", RESERVATION_DATE);

        request.getRequestDispatcher(
                "/WEB-INF/views/customer/reservations.jsp"
        ).forward(request, response);
    }

    @Override
    protected void doPost(
            HttpServletRequest request,
            HttpServletResponse response
    ) throws ServletException, IOException {

        response.setHeader("Cache-Control", "no-store");

        Long customerId = WebSessionSecurity.currentUserId(request);

        if (customerId == null) {
            response.sendError(
                    HttpServletResponse.SC_UNAUTHORIZED,
                    "Authentication required"
            );
            return;
        }

        if (!WebSessionSecurity.validCsrf(request)) {
            response.sendError(
                    HttpServletResponse.SC_FORBIDDEN,
                    "Invalid form token"
            );
            return;
        }

        Long vehicleId;
        List<Long> equipmentIds;
        LocalDateTime pickupDate;
        LocalDateTime returnDate;

        try {
            String[] selected = request.getParameterValues("equipmentId");
            equipmentIds = selected == null ? List.of() : java.util.Arrays.stream(selected)
                    .map(Long::valueOf).toList();
            vehicleId = Long.valueOf(
                    request.getParameter("vehicleId")
            );

            pickupDate = LocalDateTime.parse(
                    request.getParameter("pickupDate")
            );

            returnDate = LocalDateTime.parse(
                    request.getParameter("returnDate")
            );

        } catch (NumberFormatException
                 | DateTimeParseException
                 | NullPointerException exception) {

            response.sendError(
                    HttpServletResponse.SC_BAD_REQUEST,
                    "Invalid reservation details"
            );
            return;

        }

        if (vehicleId <= 0) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid vehicle ID");
            return;
        }

        if (!pickupDate.isAfter(LocalDateTime.now())) {
            response.sendRedirect(request.getContextPath()
                    + "/vehicle?id=" + vehicleId + "&booking=pickup-past#rental-date-form");
            return;
        }

        if (!returnDate.isAfter(pickupDate)) {
            response.sendRedirect(request.getContextPath()
                    + "/vehicle?id=" + vehicleId + "&booking=return-order#rental-date-form");
            return;
        }

        try {
            Long reservationId = reservations.createReservation(
                    customerId,
                    vehicleId,
                    pickupDate,
                    returnDate, equipmentIds
            );

            response.sendRedirect(
                    request.getContextPath()
                    + "/vehicle?id=" + vehicleId
                    + "&booking=created"
                    + "&reservationId=" + reservationId
            );

        } catch (IllegalArgumentException exception) {

            response.sendRedirect(
                    request.getContextPath()
                    + "/vehicle?id=" + vehicleId
                    + "&booking=invalid"
            );

        } catch (IllegalStateException exception) {

            getServletContext().log(
                    "Reservation request rejected for vehicle "
                    + vehicleId,
                    exception
            );

            response.sendRedirect(
                    request.getContextPath()
                    + "/vehicle?id=" + vehicleId
                    + "&booking=unavailable"
            );
        }
    }
}
