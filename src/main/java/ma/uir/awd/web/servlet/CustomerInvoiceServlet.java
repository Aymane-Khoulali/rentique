package ma.uir.awd.web.servlet;

import java.io.IOException;
import java.time.format.DateTimeFormatter;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import ma.uir.awd.metier.service.InvoiceService;
import ma.uir.awd.metier.service.impl.HibernateInvoiceService;
import ma.uir.awd.web.security.WebSessionSecurity;

@WebServlet("/customer/invoices")
public final class CustomerInvoiceServlet extends HttpServlet {

    private static final DateTimeFormatter INVOICE_DATE = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");

    private final InvoiceService invoices = new HibernateInvoiceService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        response.setHeader("Cache-Control", "no-store");

        Long customerId = WebSessionSecurity.currentUserId(request);
        if (customerId == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }

        request.setAttribute("invoices", invoices.getCustomerInvoices(customerId));
        request.setAttribute("invoiceDateFormatter", INVOICE_DATE);
        request.getRequestDispatcher("/WEB-INF/views/customer/invoices.jsp").forward(request, response);
    }
}
