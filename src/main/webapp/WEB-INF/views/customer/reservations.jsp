<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.List" %>
<%@ page import="java.time.format.DateTimeFormatter" %>
<%@ page import="ma.uir.awd.entity.Reservation" %>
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
%>

<jsp:include page="/WEB-INF/views/shared/header.jsp">
    <jsp:param name="pageTitle" value="My Reservations | Rentique" />
</jsp:include>

<%@ include file="/WEB-INF/views/shared/navigation.jspf" %>

<main id="main-content">
    <section class="section">
        <div class="container">

            <p class="eyebrow">YOUR RENTIQUE JOURNEY</p>

            <h1 class="page-title">My Reservations</h1>

            <p class="text-muted">
                Review your rental requests and their current status.
                Pending requests are not yet confirmed bookings.
            </p>

            <p>
                <a class="btn btn-outline"
                   href="<%= request.getContextPath() %>/vehicles">
                    Explore vehicles
                </a>
            </p>

            <% if (reservations.isEmpty()) { %>

                <div class="card">
                    <div class="card-body">
                        <h2>No reservations yet</h2>
                        <p class="text-muted">
                            Your bookings will appear here once
                            you submit a reservation request.
                        </p>
                    </div>
                </div>

            <% } else { %>

                <p class="text-muted">
                    Showing your latest
                    <%= reservations.size() %> reservations.
                </p>

                <div class="vehicle-grid">

                    <% for (Reservation reservation : reservations) {
                        String vehicleName =
                                reservation.getVehicle().getBrand()
                                + " "
                                + reservation.getVehicle().getModel();
                    %>

                    <article class="card vehicle-card">
                        <div class="card-body">

                            <p class="eyebrow">
                                RESERVATION #<%= reservation.getId() %>
                            </p>

                            <h2><%= html(vehicleName) %></h2>

                            <p class="vehicle-specs">
                                Pickup:
                                <strong>
                                    <%= reservation.getPickupDate()
                                            .format(formatter) %>
                                </strong>
                            </p>

                            <p class="vehicle-specs">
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
                                Status:
                                <strong>
                                    <%= html(reservation.getStatus().name()) %>
                                </strong>
                            </p>

                            <a class="btn btn-outline"
                               href="<%= request.getContextPath() %>/vehicle?id=<%= reservation.getVehicle().getId() %>">
                                View vehicle
                            </a>

                        </div>
                    </article>

                    <% } %>

                </div>

            <% } %>

        </div>
    </section>
</main>

<%@ include file="/WEB-INF/views/shared/footer.jspf" %>
