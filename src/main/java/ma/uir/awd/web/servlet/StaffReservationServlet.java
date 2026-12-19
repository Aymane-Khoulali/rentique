package ma.uir.awd.web.servlet;

import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.List;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import ma.uir.awd.metier.service.IApplicationReadMetier;
import ma.uir.awd.metier.service.impl.ApplicationReadMetierImpl;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import ma.uir.awd.entity.Reservation;
import ma.uir.awd.metier.service.ReservationService;
import ma.uir.awd.metier.service.impl.HibernateReservationService;
import ma.uir.awd.web.security.WebSessionSecurity;

@WebServlet("/agent/reservations")
public final class StaffReservationServlet extends HttpServlet {
    private final IApplicationReadMetier reads = new ApplicationReadMetierImpl();

    private static final DateTimeFormatter STAFF_DATE = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");

    private static final String NOTICE =
            "rentique.staff.reservationNotice";

    private final ReservationService service =
            new HibernateReservationService();

    @Override
    protected void doGet(
            HttpServletRequest request,
            HttpServletResponse response
    ) throws ServletException, IOException {

        response.setHeader("Cache-Control", "no-store");


        List<Reservation> reservations = reads.staffReservations(java.time.LocalDateTime.now());

        HttpSession webSession = request.getSession(false);

        if (webSession != null) {
            Object notice = webSession.getAttribute(NOTICE);
            request.setAttribute("staffNotice", notice);
            webSession.removeAttribute(NOTICE);
        }

        request.setAttribute("reservations", reservations);
        request.setAttribute("staffNow", java.time.LocalDateTime.now());

        request.setAttribute("staffDateFormatter", STAFF_DATE);

        request.getRequestDispatcher(
                "/WEB-INF/views/agent/reservations.jsp"
        ).forward(request, response);
    }

    @Override
    protected void doPost(
            HttpServletRequest request,
            HttpServletResponse response
    ) throws ServletException, IOException {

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
        if (!"confirm".equals(action) && !"cancel".equals(action) && !"expire".equals(action)) {
            response.sendError(
                    HttpServletResponse.SC_BAD_REQUEST,
                    "Unsupported action"
            );
            return;
        }

        Long reservationId;

        try {
            reservationId = Long.valueOf(
                    request.getParameter("reservationId")
            );

            if (reservationId <= 0) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException exception) {
            response.sendError(
                    HttpServletResponse.SC_BAD_REQUEST,
                    "Invalid reservation ID"
            );
            return;
        }

        String message;

        try {
            switch (action) {
                case "confirm" -> service.confirmReservation(reservationId);
                case "cancel" -> service.cancelReservation(reservationId);
                case "expire" -> service.expireElapsedReservation(reservationId);
                default -> throw new IllegalArgumentException("Unsupported action");
            }
            message = "Reservation #" + reservationId + " updated successfully.";

        } catch (IllegalArgumentException
                 | IllegalStateException exception) {

            message = "Reservation #" + reservationId
                    + " could not be updated. "
                    + "It may no longer be pending or available.";
        }

        request.getSession().setAttribute(NOTICE, message);

        response.sendRedirect(
                request.getContextPath() + "/agent/reservations"
        );
    }
}
