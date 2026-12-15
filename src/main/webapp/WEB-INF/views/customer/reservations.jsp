<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>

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
                   href="${pageContext.request.contextPath}/vehicles">
                    Explore vehicles
                </a>
            </p>

            <c:choose>
            <c:when test="${empty reservations}">

                <div class="card">
                    <div class="card-body">
                        <h2>No reservations yet</h2>
                        <p class="text-muted">
                            Your bookings will appear here once
                            you submit a reservation request.
                        </p>
                    </div>
                </div>

            </c:when>
            <c:otherwise>

                <p class="text-muted">
                    Showing your latest
                    ${fn:length(reservations)} reservations.
                </p>

                <div class="vehicle-grid">

                    <c:forEach items="${reservations}" var="reservation">

                    <article class="card vehicle-card">
                        <div class="card-body">

                            <p class="eyebrow">
                                RESERVATION #${reservation.id}
                            </p>

                            <h2><c:out value="${reservation.vehicle.brand}"/> <c:out value="${reservation.vehicle.model}"/></h2>

                            <p class="vehicle-specs">
                                Pickup:
                                <strong>
                                    ${reservation.pickupDate.format(reservationDateFormatter)}
                                </strong>
                            </p>

                            <p class="vehicle-specs">
                                Return:
                                <strong>
                                    ${reservation.plannedReturnDate.format(reservationDateFormatter)}
                                </strong>
                            </p>

                            <p class="vehicle-price">
                                <strong>
                                    ${reservation.agreedDailyRate.toPlainString()} MAD
                                </strong>
                                / day
                            </p>

                            <p>
                                Status:
                                <strong>
                                    ${reservation.status}
                                </strong>
                            </p>

                            <a class="btn btn-outline"
                               href="${pageContext.request.contextPath}/vehicle?id=${reservation.vehicle.id}">
                                View vehicle
                            </a>

                        </div>
                    </article>

                    </c:forEach>

                </div>

            </c:otherwise>
            </c:choose>

        </div>
    </section>
</main>

<%@ include file="/WEB-INF/views/shared/footer.jspf" %>
