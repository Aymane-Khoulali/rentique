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
import ma.uir.awd.entity.Invoice;
import ma.uir.awd.entity.Rental;
import ma.uir.awd.metier.service.InvoiceService;
import ma.uir.awd.metier.service.impl.HibernateInvoiceService;
import ma.uir.awd.web.security.WebSessionSecurity;

@WebServlet("/agent/invoices")
public final class StaffInvoiceServlet extends HttpServlet {

    private static final DateTimeFormatter STAFF_DATE = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");

    private static final String NOTICE =
            "rentique.staff.invoiceNotice";

    private final InvoiceService service =
            new HibernateInvoiceService();

    @Override
    protected void doGet(
            HttpServletRequest request,
            HttpServletResponse response
    ) throws ServletException, IOException {

        response.setHeader("Cache-Control", "no-store");

        List<Rental> awaiting;
        List<Invoice> issued;

        try (Session session =
                HibernateUtil.getSessionFactory().openSession()) {

            awaiting = session.createQuery(
                    "select r from Rental r "
                  + "join fetch r.reservation booking "
                  + "join fetch booking.vehicle "
                  + "join fetch booking.customer "
                  + "where r.status = :returned "
                  + "and not exists ("
                  + "select i.id from Invoice i "
                  + "where i.rental.id = r.id"
                  + ") "
                  + "order by r.actualReturnAt desc, r.id desc",
                    Rental.class
            )
            .setParameter("returned", Rental.Status.RETURNED)
            .setMaxResults(100)
            .getResultList();

            issued = session.createQuery(
                    "select i from Invoice i "
                  + "join fetch i.rental rental "
                  + "join fetch rental.reservation booking "
                  + "join fetch booking.vehicle "
                  + "join fetch booking.customer "
                  + "order by i.issuedAt desc, i.id desc",
                    Invoice.class
            )
            .setMaxResults(100)
            .getResultList();
        }

        HttpSession webSession = request.getSession(false);

        if (webSession != null) {
            request.setAttribute(
                    "staffNotice",
                    webSession.getAttribute(NOTICE)
            );
            webSession.removeAttribute(NOTICE);
        }

        request.setAttribute("awaitingInvoices", awaiting);
        request.setAttribute("issuedInvoices", issued);

        request.setAttribute("staffDateFormatter", STAFF_DATE);

        request.getRequestDispatcher(
                "/WEB-INF/views/agent/invoices.jsp"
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

        if (!"generate".equals(request.getParameter("action"))) {
            response.sendError(
                    HttpServletResponse.SC_BAD_REQUEST,
                    "Unsupported invoice action"
            );
            return;
        }

        Long rentalId;

        try {
            rentalId = Long.valueOf(
                    request.getParameter("rentalId")
            );

            if (rentalId <= 0) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException exception) {
            response.sendError(
                    HttpServletResponse.SC_BAD_REQUEST,
                    "Invalid rental ID"
            );
            return;
        }

        String message;

        try {
            Long invoiceId = service.generateInvoice(rentalId);

            message = "Invoice #" + invoiceId
                    + " generated successfully for rental #"
                    + rentalId + ".";

        } catch (IllegalArgumentException
                 | IllegalStateException exception) {

            getServletContext().log(
                    "Invoice generation rejected for rental #"
                    + rentalId,
                    exception
            );

            message = "Invoice could not be generated for rental #"
                    + rentalId
                    + ". Check its status, existing invoices "
                    + "and billing settings.";
        }

        request.getSession().setAttribute(NOTICE, message);

        response.sendRedirect(
                request.getContextPath() + "/agent/invoices"
        );
    }
}
