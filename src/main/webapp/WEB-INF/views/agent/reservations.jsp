<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>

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
                Reservation Management
            </h1>

            <p class="text-muted">
                Review incoming booking requests before
                confirming vehicle availability.
            </p>

            <c:if test="${not empty requestScope.staffNotice}">
                <div class="card">
                    <div class="card-body" role="status">
                        <p><c:out value="${requestScope.staffNotice}"/></p>
                    </div>
                </div>
            </c:if>

            <c:choose>
            <c:when test="${empty reservations}">

                <div class="card">
                    <div class="card-body">
                        <h2>No open reservations</h2>
                        <p class="text-muted">
                            New customer requests will appear here.
                        </p>
                    </div>
                </div>

            </c:when>
            <c:otherwise>

                <p class="text-muted">
                    Showing ${fn:length(reservations)}
                    open reservations and requests.
                </p>

                <div class="vehicle-grid">

                    <c:forEach items="${reservations}" var="reservation">

                    <article class="card vehicle-card">
                        <div class="card-body">

                            <p class="eyebrow">
                                RESERVATION #${reservation.id}
                            </p>

                            <h2>
                                <c:out value="${reservation.vehicle.brand}"/>
                                <c:out value="${reservation.vehicle.model}"/>
                            </h2>

                            <p>
                                Customer:
                                <strong>
                                    <c:out value="${reservation.customer.fullName}"/>
                                </strong>
                            </p>

                            <p>
                                Pickup:
                                <strong>
                                    ${reservation.pickupDate.format(requestScope.staffDateFormatter)}
                                </strong>
                            </p>

                            <p>
                                Return:
                                <strong>
                                    ${reservation.plannedReturnDate.format(requestScope.staffDateFormatter)}
                                </strong>
                            </p>

                            <p class="vehicle-price">
                                <strong>
                                    ${reservation.agreedDailyRate.toPlainString()} MAD
                                </strong>
                                / day
                            </p>

                            <p>
                                Status: <strong>${reservation.status}</strong>
                            </p>

                            <form method="post"
                                  action="${pageContext.request.contextPath}/agent/reservations">

                                <input type="hidden"
                                       name="_csrf"
                                       value="<c:out value='${requestScope.navigationCsrfToken}'/>">

                                <input type="hidden"
                                       name="reservationId"
                                       value="${reservation.id}">

                                <c:choose>
                                    <c:when test="${not reservation.plannedReturnDate.isAfter(staffNow)}">
                                        <p class="status-badge status-error">Pickup window ended</p>
                                        <button class="btn btn-outline" type="submit" name="action" value="expire">Expire reservation</button>
                                    </c:when>
                                    <c:otherwise>
                                        <c:if test="${reservation.status.name() eq 'PENDING'}">
                                            <button class="btn btn-primary" type="submit" name="action" value="confirm">Confirm reservation</button>
                                        </c:if>
                                        <button class="btn btn-outline" type="submit" name="action" value="cancel">Cancel reservation</button>
                                    </c:otherwise>
                                </c:choose>

                            </form>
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
