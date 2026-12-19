<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="vehicleName" value="${vehicle.brand} ${vehicle.model}"/>
<c:set var="category" value="${vehicle.category.name}"/>
<c:set var="bookingResult" value="${param.booking}"/>

<jsp:include page="/WEB-INF/views/shared/header.jsp">
    <jsp:param name="pageTitle" value="Vehicle Details | Rentique" />
    <jsp:param name="pageStylesheet" value="vehicle-details.css" />
</jsp:include>

<%@ include file="/WEB-INF/views/shared/navigation.jspf" %>

<main id="main-content">

    <section class="section vehicle-details-section">
        <div class="container">

            <nav class="details-breadcrumb" aria-label="Breadcrumb">
                <a href="${pageContext.request.contextPath}/">Home</a>
                <span aria-hidden="true">/</span>
                <a href="${pageContext.request.contextPath}/vehicles">
                    Our Fleet
                </a>
                <span aria-hidden="true">/</span>
                <span aria-current="page">
                    <c:out value="${vehicleName}"/>
                </span>
            </nav>

            <div class="details-heading">
                <div>
                    <p class="eyebrow">THE RENTIQUE COLLECTION</p>

                    <h1 class="page-title">
                        <c:out value="${vehicleName}"/>
                    </h1>

                    <p class="text-muted">
                        <c:out value="${category}"/> ·
                        ${vehicle.fuelType} ·
                        ${vehicle.gearbox}
                    </p>
                </div>

                <div class="details-heading-price">
                    <strong>
                        ${vehicle.dailyRate.toPlainString()} MAD
                    </strong>
                    <span>/ day</span>
                </div>
            </div>

            <div class="details-layout">
                <div class="details-main">

                    <div class="vehicle-details-image"
                         role="img"
                         aria-label="Vehicle category illustration">
                        <c:choose>
                        <c:when test="${fn:startsWith(vehicle.photoPath, '/assets/images/')}">
                            <img class="details-vehicle-photo" src="<c:out value="${pageContext.request.contextPath}${vehicle.photoPath}"/>" alt="<c:out value="${vehicleName}"/>">
                        </c:when>
                        <c:otherwise><div>
                            <span class="details-image-label">
                                RENTIQUE <c:out value="${fn:toUpperCase(category)}"/> COLLECTION
                            </span>

                            <strong>
                                <c:out value="${vehicle.brand}"/>
                            </strong>

                            <span>
                                <c:out value="${vehicle.model}"/>
                            </span>
                        </div></c:otherwise>
                        </c:choose>
                    </div>

                    <div class="details-description">
                        <p class="eyebrow">
                            DISCOVER YOUR NEXT DRIVE
                        </p>

                        <h2>
                            <c:out value="${vehicleName}"/>
                        </h2>

                        <p class="text-muted">
                            Explore this vehicle from Rentique's
                            current fleet. Its specifications
                            and daily rate are retrieved directly
                            from our database.
                        </p>

                        <p class="catalogue-demo-note">
                            <c:if test="${not fn:startsWith(vehicle.photoPath, '/assets/images/')}">
                                Vehicle image is illustrative.
                            </c:if>
                            Availability is verified for the selected rental dates.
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
                                <strong><c:out value="${category}"/></strong>
                            </div>

                            <div class="specification-item">
                                <span>Fuel type</span>
                                <strong>
                                    ${vehicle.fuelType}
                                </strong>
                            </div>

                            <div class="specification-item">
                                <span>Transmission</span>
                                <strong>
                                    ${vehicle.gearbox}
                                </strong>
                            </div>

                            <div class="specification-item">
                                <span>Seats</span>
                                <strong>
                                    ${vehicle.seats} passengers
                                </strong>
                            </div>

                            <div class="specification-item">
                                <span>Daily rate</span>
                                <strong>
                                    ${vehicle.dailyRate.toPlainString()}
                                    MAD
                                </strong>
                            </div>

                            <div class="specification-item">
                                <span>Fleet status</span>
                                <strong>
                                    ${vehicle.status}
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


                        <p class="text-muted">
                            Booking times use <c:out value="${bookingZone}"/>.
                            Server time when this page loaded was
                            <time datetime="${bookingTimeIso}">${bookingTimeDisplay}</time>.
                        </p>

                        <form id="rental-date-form"
                              method="post"
                              action="${pageContext.request.contextPath}/customer/reservations">

                            <input type="hidden"
                                   name="_csrf"
                                   value="<c:out value='${bookingCsrfToken}'/>">

                            <input type="hidden"
                                   name="vehicleId"
                                   value="${vehicle.id}">

                            <c:if test="${bookingResult eq 'pickup-past' or bookingResult eq 'return-order'}">
                            <p class="details-availability" role="alert">
                                <c:choose>
                                <c:when test="${bookingResult eq 'pickup-past'}">
                                    Choose a pickup time after the current booking time.
                                </c:when>
                                <c:otherwise>
                                    Choose a return time after pickup.
                                </c:otherwise>
                                </c:choose>
                            </p>
                            </c:if>

                            <div class="form-group">
                                <label class="form-label"
                                       for="pickup-date">
                                    Pickup date and time
                                </label>

                                <input class="form-control"
                                       type="datetime-local"
                                       id="pickup-date"
                                       name="pickupDate"
                                       min="${earliestPickup}"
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

                            <c:if test="${not empty equipmentOptions}">
                                <fieldset class="form-group">
                                    <legend>Optional equipment (per day)</legend>
                                    <c:forEach var="item" items="${equipmentOptions}">
                                        <label><input type="checkbox" name="equipmentId" value="${item.id}">
                                            <c:out value="${item.name}"/> — ${item.dailyPrice} MAD</label><br>
                                    </c:forEach>
                                </fieldset>
                            </c:if>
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

                        <c:if test="${vehicle.status.name() ne 'AVAILABLE'}">
                        <p class="text-muted">
                            This vehicle is not currently marked
                            available in the fleet.
                        </p>
                        </c:if>

                        <c:choose>
                        <c:when test="${bookingResult eq 'created'}">
                        <div class="details-availability"
                             role="status">
                            <strong>Reservation request received!</strong>
                            <p>
                                Your reservation is pending confirmation.
                                You can review its status in My Reservations.
                            </p>
                        </div>
                        </c:when>
                        <c:when test="${bookingResult eq 'unavailable'}">
                        <div class="details-availability"
                             role="alert">
                            <strong>Reservation could not be created.</strong>
                            <p>
                                The vehicle may be unavailable for
                                those dates. Please try another period.
                            </p>
                        </div>
                        </c:when>
                        <c:when test="${bookingResult eq 'invalid'}">
                        <div class="details-availability"
                             role="alert">
                            <strong>Invalid reservation request.</strong>
                            <p>Please review the selected vehicle and dates.</p>
                        </div>
                        </c:when>
                        </c:choose>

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
