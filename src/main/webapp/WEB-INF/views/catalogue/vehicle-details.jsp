<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%
    request.setAttribute(
        "pageTitle",
        "Mercedes-Benz E-Class | Rentique"
    );
%>

<%@ include file="/WEB-INF/views/shared/header.jspf" %>
<link rel="stylesheet"
    href="<%= request.getContextPath() %>/assets/css/vehicle-details.css">
<%@ include file="/WEB-INF/views/shared/navigation.jspf" %>

<main id="main-content">

    <section class="section vehicle-details-section">
        <div class="container">

            <nav class="details-breadcrumb" aria-label="Breadcrumb">
                <a href="<%= request.getContextPath() %>/">
                    Home
                </a>
                <span aria-hidden="true">/</span>
                <a href="<%= request.getContextPath() %>/catalogue-demo.jsp">
                    Our Fleet
                </a>
                <span aria-hidden="true">/</span>
                <span aria-current="page">Mercedes-Benz E-Class</span>
            </nav>

            <div class="details-heading">
                <div>
                    <p class="eyebrow">THE RENTIQUE COLLECTION</p>

                    <h1 class="page-title">
                        Mercedes-Benz E-Class
                    </h1>

                    <p class="text-muted">
                        Luxury · Hybrid · Automatic
                    </p>
                </div>

                <div class="details-heading-price">
                    <strong>1,200 MAD</strong>
                    <span>/ day</span>
                </div>
            </div>

            <div class="details-layout">

                <div class="details-main">

                    <div class="vehicle-details-image"
                         role="img"
                         aria-label="Illustrative Mercedes-Benz E-Class placeholder">
                        <div>
                            <span class="details-image-label">
                                RENTIQUE LUXURY COLLECTION
                            </span>
                            <strong>MERCEDES-BENZ</strong>
                            <span>E-CLASS</span>
                        </div>
                    </div>

                    <div class="details-description">
                        <p class="eyebrow">REFINED COMFORT</p>

                        <h2>Experience effortless elegance.</h2>

                        <p class="text-muted">
                            Discover the refined comfort of the
                            Mercedes-Benz E-Class. Designed for
                            sophisticated journeys, this premium
                            vehicle combines modern technology,
                            elegant styling, and exceptional comfort.
                        </p>

                        <p class="catalogue-demo-note">
                            Demonstration vehicle — specifications
                            and pricing are sample data.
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
                                <strong>Luxury</strong>
                            </div>

                            <div class="specification-item">
                                <span>Fuel type</span>
                                <strong>Hybrid</strong>
                            </div>

                            <div class="specification-item">
                                <span>Transmission</span>
                                <strong>Automatic</strong>
                            </div>

                            <div class="specification-item">
                                <span>Seats</span>
                                <strong>5 passengers</strong>
                            </div>

                            <div class="specification-item">
                                <span>Daily rate</span>
                                <strong>1,200 MAD</strong>
                            </div>

                            <div class="specification-item">
                                <span>Availability</span>
                                <strong>Not yet verified</strong>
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
                            Choose your preferred rental period.
                            Live availability is not yet connected.
                        </p>

                        <form id="rental-date-form">

                            <div class="form-group">
                                <label class="form-label"
                                       for="pickup-date">
                                    Pickup date and time
                                </label>

                                <input class="form-control"
                                       type="datetime-local"
                                       id="pickup-date"
                                       name="pickupDate"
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
                                Validate dates (demo)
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
                                Select your rental dates.
                                Availability will be checked
                                through the reservation service
                                in a future integration phase.
                            </p>

                        </div>

                        <button class="btn btn-gold"
                                type="button"
                                disabled>
                            Booking coming soon
                        </button>

                        <p class="details-disclaimer">
                            This demonstration does not create a
                            reservation or verify real vehicle availability.
                        </p>

                    </div>
                </aside>

            </div>

        </div>
    </section>

</main>

<script src="<%= request.getContextPath() %>/assets/js/vehicle-details.js"
        defer></script>

<%@ include file="/WEB-INF/views/shared/footer.jspf" %>
