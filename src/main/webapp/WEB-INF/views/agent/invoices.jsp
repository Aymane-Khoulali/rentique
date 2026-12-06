<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.List" %>
<%@ page import="java.time.format.DateTimeFormatter" %>
<%@ page import="ma.uir.awd.entity.Invoice" %>
<%@ page import="ma.uir.awd.entity.Rental" %>
<%@ page import="ma.uir.awd.web.security.WebSessionSecurity" %>
<%!
private static String html(String value) {
    if (value == null) return "";
    return value.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;");
}
%>
<%
List<Rental> awaiting =
        (List<Rental>) request.getAttribute("awaitingInvoices");

List<Invoice> issued =
        (List<Invoice>) request.getAttribute("issuedInvoices");

if (awaiting == null) {
    awaiting = java.util.Collections.emptyList();
}

if (issued == null) {
    issued = java.util.Collections.emptyList();
}

String notice = (String) request.getAttribute("staffNotice");

DateTimeFormatter formatter =
        DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");
%>

<jsp:include page="/WEB-INF/views/shared/header.jsp">
    <jsp:param name="pageTitle"
               value="Invoice Management | Rentique" />
</jsp:include>

<%@ include file="/WEB-INF/views/shared/navigation.jspf" %>

<main id="main-content">
    <section class="section">
        <div class="container">

            <p class="eyebrow">RENTIQUE BILLING</p>

            <h1 class="page-title">Invoice Management</h1>

            <p class="text-muted">
                Generate invoices for completed rentals and
                review issued billing records.
            </p>

            <p>
                <a class="btn btn-outline"
                   href="<%= request.getContextPath() %>/agent/rentals">
                    Rental Operations
                </a>
            </p>

            <% if (notice != null) { %>
                <div class="card">
                    <div class="card-body" role="status">
                        <p><%= html(notice) %></p>
                    </div>
                </div>
            <% } %>

            <h2>Completed Rentals Awaiting Invoice</h2>

            <% if (awaiting.isEmpty()) { %>
                <div class="card">
                    <div class="card-body">
                        <p>No completed rentals awaiting invoices.</p>
                    </div>
                </div>
            <% } else { %>

                <div class="vehicle-grid">
                <% for (Rental rental : awaiting) { %>

                    <article class="card vehicle-card">
                        <div class="card-body">

                            <p class="eyebrow">
                                RENTAL #<%= rental.getId() %>
                            </p>

                            <h3>
                                <%= html(rental.getReservation()
                                        .getVehicle().getBrand()) %>
                                <%= html(rental.getReservation()
                                        .getVehicle().getModel()) %>
                            </h3>

                            <p>
                                Reservation:
                                #<%= rental.getReservation().getId() %>
                            </p>

                            <p>
                                Customer:
                                <%= html(rental.getReservation()
                                        .getCustomer().getFullName()) %>
                            </p>

                            <p>
                                Returned:
                                <%= rental.getActualReturnAt()
                                        .format(formatter) %>
                            </p>

                            <form method="post"
                                  action="<%= request.getContextPath() %>/agent/invoices">

                                <input type="hidden"
                                       name="_csrf"
                                       value="<%= WebSessionSecurity.csrfToken(request) %>">

                                <input type="hidden"
                                       name="action"
                                       value="generate">

                                <input type="hidden"
                                       name="rentalId"
                                       value="<%= rental.getId() %>">

                                <button class="btn btn-primary"
                                        type="submit">
                                    Generate Invoice
                                </button>
                            </form>

                        </div>
                    </article>

                <% } %>
                </div>

            <% } %>

            <h2>Issued Invoices</h2>

            <% if (issued.isEmpty()) { %>
                <div class="card">
                    <div class="card-body">
                        <p>No invoices issued yet.</p>
                    </div>
                </div>
            <% } else { %>

                <div class="vehicle-grid">
                <% for (Invoice invoice : issued) { %>

                    <article class="card vehicle-card">
                        <div class="card-body">

                            <p class="eyebrow">
                                INVOICE #<%= invoice.getId() %>
                            </p>

                            <h3>
                                <%= html(invoice.getRental()
                                        .getReservation().getVehicle()
                                        .getBrand()) %>
                                <%= html(invoice.getRental()
                                        .getReservation().getVehicle()
                                        .getModel()) %>
                            </h3>

                            <p>
                                Customer:
                                <%= html(invoice.getRental()
                                        .getReservation().getCustomer()
                                        .getFullName()) %>
                            </p>

                            <p>
                                Rental:
                                #<%= invoice.getRental().getId() %>
                            </p>

                            <p>
                                Issued:
                                <%= invoice.getIssuedAt()
                                        .format(formatter) %>
                            </p>

                            <p>
                                Rental days:
                                <strong><%= invoice.getRentalDays() %></strong>
                            </p>

                            <p>
                                Rental subtotal:
                                <%= invoice.getRentalSubtotal()
                                        .toPlainString() %> MAD
                            </p>

                            <p>
                                Equipment:
                                <%= invoice.getEquipmentSubtotal()
                                        .toPlainString() %> MAD
                            </p>

                            <p>
                                Late fees:
                                <%= invoice.getLateFeeTotal()
                                        .toPlainString() %> MAD
                            </p>

                            <p>
                                VAT
                                (<%= invoice.getVatRateSnapshot()
                                        .toPlainString() %>%):
                                <%= invoice.getVatAmount()
                                        .toPlainString() %> MAD
                            </p>

                            <p class="vehicle-price">
                                <strong>
                                    Total:
                                    <%= invoice.getGrandTotal()
                                            .toPlainString() %> MAD
                                </strong>
                            </p>

                        </div>
                    </article>

                <% } %>
                </div>

            <% } %>

        </div>
    </section>
</main>

<%@ include file="/WEB-INF/views/shared/footer.jspf" %>
