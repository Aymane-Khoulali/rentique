package ma.uir.awd.web.servlet;

import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import org.hibernate.Session;

import ma.uir.awd.config.HibernateUtil;
import ma.uir.awd.entity.Rental;
import ma.uir.awd.entity.Reservation;
import ma.uir.awd.metier.service.RentalService;
import ma.uir.awd.metier.service.impl.HibernateRentalService;
import ma.uir.awd.web.security.WebSessionSecurity;

@WebServlet("/agent/rentals")
public final class StaffRentalServlet extends HttpServlet {

    private static final DateTimeFormatter STAFF_DATE = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");

    private static final String NOTICE =
            "rentique.staff.rentalNotice";

    private final RentalService service =
            new HibernateRentalService();

    @Override
    protected void doGet(
            HttpServletRequest request,
            HttpServletResponse response
    ) throws ServletException, IOException {

        response.setHeader("Cache-Control", "no-store");

        LocalDateTime now = LocalDateTime.now();

        List<Reservation> ready;
        List<Rental> active;
        List<Rental> history;

        try (Session session =
                HibernateUtil.getSessionFactory().openSession()) {

            ready = session.createQuery(
                    "select r from Reservation r "
                  + "join fetch r.vehicle v "
                  + "join fetch r.customer "
                  + "where r.status = :status "
                  + "and r.pickupDate <= :now "
                  + "and r.plannedReturnDate > :now "
                  + "and v.active = true "
                  + "and v.status = :vehicleStatus "
                  + "order by r.pickupDate asc, r.id asc",
                    Reservation.class
            )
            .setParameter("status", Reservation.Status.CONFIRMED)
            .setParameter("vehicleStatus",
                    ma.uir.awd.entity.Vehicle.Status.AVAILABLE)
            .setParameter("now", now)
            .setMaxResults(100)
            .getResultList();

            active = session.createQuery(
                    "select r from Rental r "
                  + "join fetch r.reservation booking "
                  + "join fetch booking.vehicle "
                  + "where r.status = :status "
                  + "order by r.actualPickupAt desc, r.id desc",
                    Rental.class
            )
            .setParameter("status", Rental.Status.ACTIVE)
            .setMaxResults(100)
            .getResultList();

            boolean admin = request.getAttribute("authenticatedUserRole") == ma.uir.awd.entity.User.Role.ADMIN;
            var historyQuery = session.createQuery(
                    "select r from Rental r join fetch r.reservation b join fetch b.vehicle "
                    + "where r.status = :status" + (admin ? "" : " and r.agent.id = :agentId")
                    + " order by r.actualReturnAt desc, r.id desc", Rental.class)
                    .setParameter("status", Rental.Status.RETURNED);
            if (!admin) historyQuery.setParameter("agentId", WebSessionSecurity.currentUserId(request));
            history = historyQuery.setMaxResults(100).list();
        }

        HttpSession webSession = request.getSession(false);

        if (webSession != null) {
            Object notice = webSession.getAttribute(NOTICE);
            request.setAttribute("staffNotice", notice);
            webSession.removeAttribute(NOTICE);
        }

        request.setAttribute("readyReservations", ready);
        request.setAttribute("activeRentals", active);
        request.setAttribute("staffNow", now);
        request.setAttribute("rentalHistory", history);

        request.setAttribute("staffDateFormatter", STAFF_DATE);

        request.getRequestDispatcher(
                "/WEB-INF/views/agent/rentals.jsp"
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

        Long agentId = WebSessionSecurity.currentUserId(request);

        if (agentId == null) {
            response.sendError(
                    HttpServletResponse.SC_UNAUTHORIZED
            );
            return;
        }

        String action = request.getParameter("action");
        String message;

        try {
            if ("pickup".equals(action)) {

                Long reservationId = positiveId(
                        request.getParameter("reservationId")
                );

                int mileage = mileage(
                        request.getParameter("mileage")
                );

                BigDecimal fuel = fuel(
                        request.getParameter("fuel")
                );

                Long rentalId = service.startRental(
                        reservationId,
                        agentId,
                        LocalDateTime.now(),
                        mileage,
                        fuel
                );

                message = "Rental #" + rentalId
                        + " started successfully.";

            } else if ("return".equals(action)) {

                Long rentalId = positiveId(
                        request.getParameter("rentalId")
                );

                int mileage = mileage(
                        request.getParameter("mileage")
                );

                BigDecimal fuel = fuel(
                        request.getParameter("fuel")
                );

                Long invoiceId = service.completeRental(
                        rentalId,
                        LocalDateTime.now(),
                        mileage,
                        fuel
                );

                message = "Rental #" + rentalId
                        + " returned successfully. Invoice #" + invoiceId + " issued.";

            } else {
                response.sendError(
                        HttpServletResponse.SC_BAD_REQUEST,
                        "Unsupported rental action"
                );
                return;
            }

        } catch (IllegalArgumentException exception) {
            response.sendError(
                    HttpServletResponse.SC_BAD_REQUEST,
                    "Invalid rental details"
            );
            return;

        } catch (IllegalStateException exception) {
            getServletContext().log(
                    "Rental operation rejected",
                    exception
            );
            message = "return".equals(action)
                    ? "Return could not be completed. Check rental details and agency billing settings."
                    : "Pickup could not be completed. Check reservation status, dates, availability and mileage.";
        }

        request.getSession().setAttribute(NOTICE, message);

        response.sendRedirect(
                request.getContextPath() + "/agent/rentals"
        );
    }

    private static Long positiveId(String value) {
        long id = Long.parseLong(value);
        if (id <= 0) {
            throw new IllegalArgumentException("Invalid ID");
        }
        return id;
    }

    private static int mileage(String value) {
        int parsed = Integer.parseInt(value);
        if (parsed < 0) {
            throw new IllegalArgumentException("Invalid mileage");
        }
        return parsed;
    }

    private static BigDecimal fuel(String value) {
        BigDecimal parsed = new BigDecimal(value);

        if (parsed.compareTo(BigDecimal.ZERO) < 0
                || parsed.compareTo(new BigDecimal("100")) > 0
                || parsed.scale() > 2) {
            throw new IllegalArgumentException("Invalid fuel level");
        }

        return parsed;
    }
}
