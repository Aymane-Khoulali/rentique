<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>

<jsp:include page="/WEB-INF/views/shared/header.jsp">
    <jsp:param name="pageTitle" value="My Invoices | Rentique" />
</jsp:include>
<%@ include file="/WEB-INF/views/shared/navigation.jspf" %>

<main id="main-content">
    <section class="section">
        <div class="container">
            <h1 class="page-title">My Invoices</h1>
            <p><a class="btn btn-outline" href="${pageContext.request.contextPath}/customer/reservations">My Reservations</a></p>

            <c:choose>
                <c:when test="${empty invoices}">
                    <div class="card">
                        <div class="card-body">
                            <h2>No invoices yet</h2>
                            <p>Issued invoices for your completed rentals will appear here.</p>
                        </div>
                    </div>
                </c:when>
                <c:otherwise>
                    <div class="vehicle-grid">
                        <c:forEach items="${invoices}" var="invoice">
                            <c:set var="vehicle" value="${invoice.rental.reservation.vehicle}"/>
                            <article class="card vehicle-card">
                                <div class="card-body">
                                    <p class="eyebrow">Invoice #${invoice.id}</p>
                                    <h2><c:out value="${vehicle.brand}"/> <c:out value="${vehicle.model}"/></h2>
                                    <p>Reservation #${invoice.rental.reservation.id}</p>
                                    <p>Issued <time datetime="${invoice.issuedAt}">${invoice.issuedAt.format(invoiceDateFormatter)}</time></p>
                                    <dl>
                                        <dt>Rental days</dt>
                                        <dd>${invoice.rentalDays}</dd>
                                        <dt>Rental subtotal</dt>
                                        <dd>${invoice.rentalSubtotal.toPlainString()} MAD</dd>
                                        <dt>Equipment</dt>
                                        <dd>${invoice.equipmentSubtotal.toPlainString()} MAD</dd>
                                        <dt>Late fees</dt>
                                        <dd>${invoice.lateFeeTotal.toPlainString()} MAD</dd>
                                        <dt>VAT (${invoice.vatRateSnapshot.toPlainString()}%)</dt>
                                        <dd>${invoice.vatAmount.toPlainString()} MAD</dd>
                                        <dt>Total</dt>
                                        <dd><strong>${invoice.grandTotal.toPlainString()} MAD</strong></dd>
                                    </dl>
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
