package ma.uir.awd.web.servlet;

import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.List;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import org.hibernate.Session;

import ma.uir.awd.config.HibernateUtil;
import ma.uir.awd.entity.Reservation;
import ma.uir.awd.metier.service.ReservationService;
import ma.uir.awd.metier.service.impl.HibernateReservationService;
import ma.uir.awd.web.security.WebSessionSecurity;

@WebServlet("/agent/reservations")
public final class StaffReservationServlet extends HttpServlet {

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

        List<Reservation> reservations;

        try (Session session =
                HibernateUtil.getSessionFactory().openSession()) {

            reservations = session.createQuery(
                    "select r from Reservation r "
                  + "join fetch r.customer "
                  + "join fetch r.vehicle "
                  + "where r.status = :status "
                  + "order by r.createdAt asc, r.id asc",
                    Reservation.class
            )
            .setParameter("status", Reservation.Status.PENDING)
            .setMaxResults(100)
            .getResultList();
        }

        HttpSession webSession = request.getSession(false);

        if (webSession != null) {
            Object notice = webSession.getAttribute(NOTICE);
            request.setAttribute("staffNotice", notice);
            webSession.removeAttribute(NOTICE);
        }

        request.setAttribute("reservations", reservations);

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

        if (!"confirm".equals(request.getParameter("action"))) {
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
            service.confirmReservation(reservationId);

            message = "Reservation #" + reservationId
                    + " confirmed successfully.";

        } catch (IllegalArgumentException
                 | IllegalStateException exception) {

            message = "Reservation #" + reservationId
                    + " could not be confirmed. "
                    + "It may no longer be pending or available.";
        }

        request.getSession().setAttribute(NOTICE, message);

        response.sendRedirect(
                request.getContextPath() + "/agent/reservations"
        );
    }
}
