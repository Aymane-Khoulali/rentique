<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.List" %>
<%@ page import="java.time.format.DateTimeFormatter" %>
<%@ page import="ma.uir.awd.entity.Reservation" %>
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
List<Reservation> ready =
        (List<Reservation>) request.getAttribute("readyReservations");

List<Rental> active =
        (List<Rental>) request.getAttribute("activeRentals");

if (ready == null) ready = java.util.Collections.emptyList();
if (active == null) active = java.util.Collections.emptyList();

String notice = (String) request.getAttribute("staffNotice");

DateTimeFormatter formatter =
        DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");
%>

<jsp:include page="/WEB-INF/views/shared/header.jsp">
    <jsp:param name="pageTitle" value="Rental Operations | Rentique" />
</jsp:include>

<%@ include file="/WEB-INF/views/shared/navigation.jspf" %>

<main id="main-content">
    <section class="section">
        <div class="container">

            <p class="eyebrow">RENTIQUE OPERATIONS</p>

            <h1 class="page-title">Rental Operations</h1>

            <p class="text-muted">
                Record vehicle pickup and return information.
                All operations are verified by the rental service.
            </p>

            <p>
                <a class="btn btn-outline"
                   href="<%= request.getContextPath() %>/agent/reservations">
                    Pending reservations
                </a>
            </p>

            <% if (notice != null) { %>
                <div class="card">
                    <div class="card-body" role="status">
                        <p><%= html(notice) %></p>
                    </div>
                </div>
            <% } %>

            <h2>Ready for Pickup</h2>

            <p class="text-muted">
                Confirmed reservations within their scheduled
                pickup and return window.
            </p>

            <% if (ready.isEmpty()) { %>
                <div class="card">
                    <div class="card-body">
                        <p>No reservations are ready for pickup.</p>
                    </div>
                </div>
            <% } else { %>

                <div class="vehicle-grid">
                <% for (Reservation reservation : ready) { %>

                    <article class="card vehicle-card">
                        <div class="card-body">

                            <p class="eyebrow">
                                RESERVATION #<%= reservation.getId() %>
                            </p>

                            <h3>
                                <%= html(reservation.getVehicle().getBrand()) %>
                                <%= html(reservation.getVehicle().getModel()) %>
                            </h3>

                            <p>
                                Customer:
                                <%= html(reservation.getCustomer().getFullName()) %>
                            </p>

                            <p>
                                Pickup:
                                <%= reservation.getPickupDate().format(formatter) %>
                            </p>

                            <p>
                                Return:
                                <%= reservation.getPlannedReturnDate().format(formatter) %>
                            </p>

                            <p>
                                Current mileage:
                                <strong>
                                    <%= reservation.getVehicle().getMileage() %> km
                                </strong>
                            </p>

                            <form method="post"
                                  action="<%= request.getContextPath() %>/agent/rentals">

                                <input type="hidden" name="_csrf"
                                       value="<%= WebSessionSecurity.csrfToken(request) %>">

                                <input type="hidden"
                                       name="action" value="pickup">

                                <input type="hidden" name="reservationId"
                                       value="<%= reservation.getId() %>">

                                <div class="form-group">
                                    <label class="form-label">
                                        Pickup mileage (km)
                                    </label>

                                    <input class="form-control"
                                           type="number"
                                           name="mileage"
                                           min="<%= reservation.getVehicle().getMileage() %>"
                                           value="<%= reservation.getVehicle().getMileage() %>"
                                           required>
                                </div>

                                <div class="form-group">
                                    <label class="form-label">
                                        Fuel level (%)
                                    </label>

                                    <input class="form-control"
                                           type="number"
                                           name="fuel"
                                           min="0" max="100"
                                           step="0.01"
                                           value="100"
                                           required>
                                </div>

                                <button class="btn btn-primary" type="submit">
                                    Start Rental
                                </button>
                            </form>
                        </div>
                    </article>

                <% } %>
                </div>
            <% } %>

            <h2>Active Rentals</h2>

            <% if (active.isEmpty()) { %>
                <div class="card">
                    <div class="card-body">
                        <p>No active rentals currently.</p>
                    </div>
                </div>
            <% } else { %>

                <div class="vehicle-grid">
                <% for (Rental rental : active) { %>

                    <article class="card vehicle-card">
                        <div class="card-body">

                            <p class="eyebrow">
                                RENTAL #<%= rental.getId() %>
                            </p>

                            <h3>
                                <%= html(rental.getReservation().getVehicle().getBrand()) %>
                                <%= html(rental.getReservation().getVehicle().getModel()) %>
                            </h3>

                            <p>
                                Reservation:
                                #<%= rental.getReservation().getId() %>
                            </p>

                            <p>
                                Picked up:
                                <%= rental.getActualPickupAt().format(formatter) %>
                            </p>

                            <p>
                                Pickup mileage:
                                <strong>
                                    <%= rental.getPickupMileage() %> km
                                </strong>
                            </p>

                            <p>
                                Pickup fuel:
                                <%= rental.getPickupFuelLevel().toPlainString() %>%
                            </p>

                            <form method="post"
                                  action="<%= request.getContextPath() %>/agent/rentals">

                                <input type="hidden" name="_csrf"
                                       value="<%= WebSessionSecurity.csrfToken(request) %>">

                                <input type="hidden"
                                       name="action" value="return">

                                <input type="hidden" name="rentalId"
                                       value="<%= rental.getId() %>">

                                <div class="form-group">
                                    <label class="form-label">
                                        Return mileage (km)
                                    </label>

                                    <input class="form-control"
                                           type="number"
                                           name="mileage"
                                           min="<%= rental.getPickupMileage() %>"
                                           value="<%= rental.getPickupMileage() %>"
                                           required>
                                </div>

                                <div class="form-group">
                                    <label class="form-label">
                                        Return fuel (%)
                                    </label>

                                    <input class="form-control"
                                           type="number"
                                           name="fuel"
                                           min="0" max="100"
                                           step="0.01"
                                           value="<%= rental.getPickupFuelLevel().toPlainString() %>"
                                           required>
                                </div>

                                <button class="btn btn-primary" type="submit">
                                    Complete Return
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
