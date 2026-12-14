<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.time.ZonedDateTime" %>
<%@ page import="java.time.format.DateTimeFormatter" %>
<%@ page import="ma.uir.awd.entity.Vehicle" %>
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
Vehicle vehicle = (Vehicle) request.getAttribute("vehicle");

if (vehicle == null) {
    response.sendError(404, "Vehicle not found");
    return;
}

String vehicleName = vehicle.getBrand() + " " + vehicle.getModel();
String category = vehicle.getCategory().getName();

boolean canRequestBooking =
        vehicle.getStatus() == Vehicle.Status.AVAILABLE;
%>

<jsp:include page="/WEB-INF/views/shared/header.jsp">
    <jsp:param name="pageTitle" value="Vehicle Details | Rentique" />
    <jsp:param name="pageStylesheet" value="vehicle-details.css" />
</jsp:include>

<%@ include file="/WEB-INF/views/shared/navigation.jspf" %>

<main id="main-content">

    <section class="section vehicle-details-section">
        <div class="container">

            <nav class="details-breadcrumb" aria-label="Breadcrumb">
                <a href="<%= request.getContextPath() %>/">Home</a>
                <span aria-hidden="true">/</span>
                <a href="<%= request.getContextPath() %>/vehicles">
                    Our Fleet
                </a>
                <span aria-hidden="true">/</span>
                <span aria-current="page">
                    <%= html(vehicleName) %>
                </span>
            </nav>

            <div class="details-heading">
                <div>
                    <p class="eyebrow">THE RENTIQUE COLLECTION</p>

                    <h1 class="page-title">
                        <%= html(vehicleName) %>
                    </h1>

                    <p class="text-muted">
                        <%= html(category) %> ·
                        <%= html(vehicle.getFuelType().name()) %> ·
                        <%= html(vehicle.getGearbox().name()) %>
                    </p>
                </div>

                <div class="details-heading-price">
                    <strong>
                        <%= vehicle.getDailyRate().toPlainString() %> MAD
                    </strong>
                    <span>/ day</span>
                </div>
            </div>

            <div class="details-layout">
                <div class="details-main">

                    <div class="vehicle-details-image"
                         role="img"
                         aria-label="Vehicle category illustration">
                        <div>
                            <span class="details-image-label">
                                RENTIQUE <%= html(category.toUpperCase(
                                    java.util.Locale.ROOT)) %> COLLECTION
                            </span>

                            <strong>
                                <%= html(vehicle.getBrand()) %>
                            </strong>

                            <span>
                                <%= html(vehicle.getModel()) %>
                            </span>
                        </div>
                    </div>

                    <div class="details-description">
                        <p class="eyebrow">
                            DISCOVER YOUR NEXT DRIVE
                        </p>

                        <h2>
                            <%= html(vehicleName) %>
                        </h2>

                        <p class="text-muted">
                            Explore this vehicle from Rentique's
                            current fleet. Its specifications
                            and daily rate are retrieved directly
                            from our database.
                        </p>

                        <p class="catalogue-demo-note">
                            Images are illustrative placeholders.
                            Vehicle availability must be verified
                            for your selected rental dates.
                        </p>
                    </div>

                    <section class="details-specifications"
                             aria-labelledby="specifications-title">

                        <h2 id="specifications-title">
                            Vehicle specifications
                        </h2>

                        <div class="specifications-grid">

                            <div class="specification-item">
                                <span>Category</span>
                                <strong><%= html(category) %></strong>
                            </div>

                            <div class="specification-item">
                                <span>Fuel type</span>
                                <strong>
                                    <%= html(vehicle.getFuelType().name()) %>
                                </strong>
                            </div>

                            <div class="specification-item">
                                <span>Transmission</span>
                                <strong>
                                    <%= html(vehicle.getGearbox().name()) %>
                                </strong>
                            </div>

                            <div class="specification-item">
                                <span>Seats</span>
                                <strong>
                                    <%= vehicle.getSeats() %> passengers
                                </strong>
                            </div>

                            <div class="specification-item">
                                <span>Daily rate</span>
                                <strong>
                                    <%= vehicle.getDailyRate().toPlainString() %>
                                    MAD
                                </strong>
                            </div>

                            <div class="specification-item">
                                <span>Fleet status</span>
                                <strong>
                                    <%= html(vehicle.getStatus().name()) %>
                                </strong>
                            </div>

                        </div>
                    </section>
                </div>

                <aside class="card details-booking-panel"
                       aria-labelledby="rental-dates-title">

                    <div class="card-body">
                        <p class="eyebrow">PLAN YOUR JOURNEY</p>

                        <h2 id="rental-dates-title">
                            Select your dates
                        </h2>

                        <p class="text-muted">
                            Explore your preferred rental period.
                            Select your rental dates and submit
                            a reservation request. Confirmation is
                            handled separately.
                        </p>

                        <%
                        ZonedDateTime bookingTime = (ZonedDateTime) request.getAttribute("bookingTime");
                        String bookingResult = request.getParameter("booking");
                        %>
                        <p class="text-muted">
                            Booking times use <%= html(bookingTime.getZone().getId()) %>.
                            Server time when this page loaded was
                            <time datetime="<%= bookingTime.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME) %>"><%=
                                    bookingTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")) %></time>.
                        </p>

                        <form id="rental-date-form"
                              method="post"
                              action="<%= request.getContextPath() %>/customer/reservations">

                            <input type="hidden"
                                   name="_csrf"
                                   value="<%= WebSessionSecurity.csrfToken(request) %>">

                            <input type="hidden"
                                   name="vehicleId"
                                   value="<%= vehicle.getId() %>">

                            <% if ("pickup-past".equals(bookingResult) || "return-order".equals(bookingResult)) { %>
                            <p class="details-availability" role="alert">
                                <% if ("pickup-past".equals(bookingResult)) { %>
                                    Choose a pickup time after the current booking time.
                                <% } else { %>
                                    Choose a return time after pickup.
                                <% } %>
                            </p>
                            <% } %>

                            <div class="form-group">
                                <label class="form-label"
                                       for="pickup-date">
                                    Pickup date and time
                                </label>

                                <input class="form-control"
                                       type="datetime-local"
                                       id="pickup-date"
                                       name="pickupDate"
                                       min="<%= request.getAttribute("earliestPickup") %>"
                                       required>
                            </div>

                            <div class="form-group">
                                <label class="form-label"
                                       for="return-date">
                                    Return date and time
                                </label>

                                <input class="form-control"
                                       type="datetime-local"
                                       id="return-date"
                                       name="returnDate"
                                       required>
                            </div>

                            <button class="btn btn-primary"
                                    type="submit">
                                Request reservation
                            </button>
                        </form>

                        <div class="details-availability"
                             id="availability-message"
                             role="status"
                             aria-live="polite">

                            <span class="status-badge status-neutral">
                                Availability not checked
                            </span>

                            <p>
                                Availability is checked when
                                your reservation request is submitted.
                            </p>
                        </div>

                        <% if (!canRequestBooking) { %>
                        <p class="text-muted">
                            This vehicle is not currently marked
                            available in the fleet.
                        </p>
                        <% } %>

                        <%
                        if ("created".equals(bookingResult)) {
                        %>
                        <div class="details-availability"
                             role="status">
                            <strong>Reservation request received!</strong>
                            <p>
                                Your reservation is pending confirmation.
                                You can review its status when customer
                                booking history is connected.
                            </p>
                        </div>
                        <% } else if ("unavailable".equals(bookingResult)) { %>
                        <div class="details-availability"
                             role="alert">
                            <strong>Reservation could not be created.</strong>
                            <p>
                                The vehicle may be unavailable for
                                those dates. Please try another period.
                            </p>
                        </div>
                        <% } else if ("invalid".equals(bookingResult)) { %>
                        <div class="details-availability"
                             role="alert">
                            <strong>Invalid reservation request.</strong>
                            <p>Please review the selected vehicle and dates.</p>
                        </div>
                        <% } %>

                        <p class="details-disclaimer">
                            Submitting this form creates a pending
                            reservation request, not a confirmed rental.
                        </p>
                    </div>
                </aside>
            </div>
        </div>
    </section>
</main>



<%@ include file="/WEB-INF/views/shared/footer.jspf" %>
