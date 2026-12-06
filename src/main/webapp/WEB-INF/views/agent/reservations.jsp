<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.List" %>
<%@ page import="java.time.format.DateTimeFormatter" %>
<%@ page import="ma.uir.awd.entity.Reservation" %>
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
List<Reservation> reservations =
        (List<Reservation>) request.getAttribute("reservations");

if (reservations == null) {
    reservations = java.util.Collections.emptyList();
}

DateTimeFormatter formatter =
        DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");

String notice = (String) request.getAttribute("staffNotice");
%>

<jsp:include page="/WEB-INF/views/shared/header.jsp">
    <jsp:param name="pageTitle"
               value="Staff Reservations | Rentique" />
</jsp:include>

<%@ include file="/WEB-INF/views/shared/navigation.jspf" %>

<main id="main-content">
    <section class="section">
        <div class="container">

            <p class="eyebrow">RENTIQUE OPERATIONS</p>

            <h1 class="page-title">
                Pending Reservations
            </h1>

            <p class="text-muted">
                Review incoming booking requests before
                confirming vehicle availability.
            </p>

            <% if (notice != null) { %>
                <div class="card">
                    <div class="card-body" role="status">
                        <p><%= html(notice) %></p>
                    </div>
                </div>
            <% } %>

            <% if (reservations.isEmpty()) { %>

                <div class="card">
                    <div class="card-body">
                        <h2>No pending reservations</h2>
                        <p class="text-muted">
                            New customer requests will appear here.
                        </p>
                    </div>
                </div>

            <% } else { %>

                <p class="text-muted">
                    Showing <%= reservations.size() %>
                    pending reservation requests.
                </p>

                <div class="vehicle-grid">

                    <% for (Reservation reservation : reservations) { %>

                    <article class="card vehicle-card">
                        <div class="card-body">

                            <p class="eyebrow">
                                RESERVATION #<%= reservation.getId() %>
                            </p>

                            <h2>
                                <%= html(reservation.getVehicle().getBrand()) %>
                                <%= html(reservation.getVehicle().getModel()) %>
                            </h2>

                            <p>
                                Customer:
                                <strong>
                                    <%= html(reservation.getCustomer().getFullName()) %>
                                </strong>
                            </p>

                            <p>
                                Pickup:
                                <strong>
                                    <%= reservation.getPickupDate()
                                            .format(formatter) %>
                                </strong>
                            </p>

                            <p>
                                Return:
                                <strong>
                                    <%= reservation.getPlannedReturnDate()
                                            .format(formatter) %>
                                </strong>
                            </p>

                            <p class="vehicle-price">
                                <strong>
                                    <%= reservation.getAgreedDailyRate()
                                            .toPlainString() %> MAD
                                </strong>
                                / day
                            </p>

                            <p>
                                Status: <strong>PENDING</strong>
                            </p>

                            <form method="post"
                                  action="<%= request.getContextPath() %>/agent/reservations">

                                <input type="hidden"
                                       name="_csrf"
                                       value="<%= WebSessionSecurity.csrfToken(request) %>">

                                <input type="hidden"
                                       name="action"
                                       value="confirm">

                                <input type="hidden"
                                       name="reservationId"
                                       value="<%= reservation.getId() %>">

                                <button class="btn btn-primary"
                                        type="submit">
                                    Confirm reservation
                                </button>

                            </form>
                        </div>
                    </article>

                    <% } %>

                </div>

            <% } %>

        </div>
    </section>
</main>

<%@ include file="/WEB-INF/views/shared/footer.jspf" %>
