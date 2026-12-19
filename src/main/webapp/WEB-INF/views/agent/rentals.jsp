<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>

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
                   href="${pageContext.request.contextPath}/agent/reservations">
                    Pending reservations
                </a>
            </p>

            <c:if test="${not empty requestScope.staffNotice}">
                <div class="card">
                    <div class="card-body" role="status">
                        <p><c:out value="${requestScope.staffNotice}"/></p>
                    </div>
                </div>
            </c:if>

            <h2>Ready for Pickup</h2>

            <p class="text-muted">
                Confirmed reservations within their scheduled
                pickup and return window.
            </p>

            <c:choose>
            <c:when test="${empty readyReservations}">
                <div class="card">
                    <div class="card-body">
                        <p>No reservations are ready for pickup.</p>
                    </div>
                </div>
            </c:when>
            <c:otherwise>

                <div class="vehicle-grid">
                <c:forEach items="${readyReservations}" var="reservation">

                    <article class="card vehicle-card">
                        <div class="card-body">

                            <p class="eyebrow">
                                RESERVATION #${reservation.id}
                            </p>

                            <h3>
                                <c:out value="${reservation.vehicle.brand}"/>
                                <c:out value="${reservation.vehicle.model}"/>
                            </h3>

                            <p>
                                Customer:
                                <c:out value="${reservation.customer.fullName}"/>
                            </p>

                            <p>
                                Pickup:
                                ${reservation.pickupDate.format(requestScope.staffDateFormatter)}
                            </p>

                            <p>
                                Return:
                                ${reservation.plannedReturnDate.format(requestScope.staffDateFormatter)}
                            </p>

                            <p>
                                Current mileage:
                                <strong>
                                    ${reservation.vehicle.mileage} km
                                </strong>
                            </p>

                            <form method="post"
                                  action="${pageContext.request.contextPath}/agent/rentals">

                                <input type="hidden" name="_csrf"
                                       value="<c:out value='${requestScope.navigationCsrfToken}'/>">

                                <input type="hidden"
                                       name="action" value="pickup">

                                <input type="hidden" name="reservationId"
                                       value="${reservation.id}">

                                <div class="form-group">
                                    <label class="form-label">
                                        Pickup mileage (km)
                                    </label>

                                    <input class="form-control"
                                           type="number"
                                           name="mileage"
                                           min="${reservation.vehicle.mileage}"
                                           value="${reservation.vehicle.mileage}"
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

                </c:forEach>
                </div>
            </c:otherwise>
            </c:choose>

            <h2>Active Rentals</h2>

            <c:choose>
            <c:when test="${empty activeRentals}">
                <div class="card">
                    <div class="card-body">
                        <p>No active rentals currently.</p>
                    </div>
                </div>
            </c:when>
            <c:otherwise>

                <div class="vehicle-grid">
                <c:forEach items="${activeRentals}" var="rental">

                    <article class="card vehicle-card">
                        <div class="card-body">

                            <p class="eyebrow">
                                RENTAL #${rental.id}
                                <c:if test="${rental.plannedReturnAt.isBefore(staffNow)}"><span class="status-badge status-error">Overdue</span></c:if>
                            </p>

                            <h3>
                                <c:out value="${rental.reservation.vehicle.brand}"/>
                                <c:out value="${rental.reservation.vehicle.model}"/>
                            </h3>

                            <p>
                                Reservation:
                                #${rental.reservation.id}
                            </p>

                            <p>
                                Picked up:
                                ${rental.actualPickupAt.format(requestScope.staffDateFormatter)}
                            </p>

                            <p>
                                Pickup mileage:
                                <strong>
                                    ${rental.pickupMileage} km
                                </strong>
                            </p>

                            <p>
                                Pickup fuel:
                                ${rental.pickupFuelLevel.toPlainString()}%
                            </p>

                            <form method="post"
                                  action="${pageContext.request.contextPath}/agent/rentals">

                                <input type="hidden" name="_csrf"
                                       value="<c:out value='${requestScope.navigationCsrfToken}'/>">

                                <input type="hidden"
                                       name="action" value="return">

                                <input type="hidden" name="rentalId"
                                       value="${rental.id}">

                                <div class="form-group">
                                    <label class="form-label">
                                        Return mileage (km)
                                    </label>

                                    <input class="form-control"
                                           type="number"
                                           name="mileage"
                                           min="${rental.pickupMileage}"
                                           value="${rental.pickupMileage}"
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
                                           value="${rental.pickupFuelLevel.toPlainString()}"
                                           required>
                                </div>

                                <button class="btn btn-primary" type="submit">
                                    Complete Return
                                </button>
                            </form>
                        </div>
                    </article>

                </c:forEach>
                </div>
            </c:otherwise>
            </c:choose>

        </div>
    </section>
    <section class="section">
        <div class="container">
            <h2>Completed rental history</h2>
            <p>Most recent 100 returns ${navigationRole eq 'ADMIN' ? 'across the agency' : 'for rentals you handled'}.</p>
            <c:if test="${empty rentalHistory}"><p>No completed rentals.</p></c:if>
            <div class="admin-table-wrapper">
                <table class="admin-vehicle-table">
                    <thead><tr><th>Rental</th><th>Vehicle</th><th>Pickup</th><th>Return</th><th>Mileage</th></tr></thead>
                    <tbody><c:forEach var="rental" items="${rentalHistory}">
                        <tr><td>#${rental.id}</td><td><c:out value="${rental.reservation.vehicle.brand}"/> <c:out value="${rental.reservation.vehicle.model}"/></td>
                            <td>${rental.actualPickupAt.format(staffDateFormatter)}</td>
                            <td>${rental.actualReturnAt.format(staffDateFormatter)}</td><td>${rental.returnMileage} km</td></tr>
                    </c:forEach></tbody>
                </table>
            </div>
        </div>
    </section>
</main>

<%@ include file="/WEB-INF/views/shared/footer.jspf" %>
