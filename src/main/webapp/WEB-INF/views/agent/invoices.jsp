<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>

<jsp:include page="/WEB-INF/views/shared/header.jsp">
    <jsp:param name="pageTitle"
               value="Invoice Management | Rentique" />
</jsp:include>

<%@ include file="/WEB-INF/views/shared/navigation.jspf" %>

<main id="main-content">
    <section class="section">
        <div class="container">

            <p class="eyebrow">RENTIQUE BILLING</p>

            <h1 class="page-title">Invoice Management</h1>

            <p class="text-muted">
                Generate invoices for completed rentals and
                review issued billing records.
            </p>

            <p>
                <a class="btn btn-outline"
                   href="${pageContext.request.contextPath}/agent/rentals">
                    Rental Operations
                </a>
            </p>

            <c:if test="${not empty requestScope.staffNotice}">
                <div class="card">
                    <div class="card-body" role="status">
                        <p><c:out value="${requestScope.staffNotice}"/></p>
                    </div>
                </div>
            </c:if>

            <h2>Completed Rentals Awaiting Invoice</h2>

            <c:choose>
            <c:when test="${empty awaitingInvoices}">
                <div class="card">
                    <div class="card-body">
                        <p>No completed rentals awaiting invoices.</p>
                    </div>
                </div>
            </c:when>
            <c:otherwise>

                <div class="vehicle-grid">
                <c:forEach items="${awaitingInvoices}" var="rental">

                    <article class="card vehicle-card">
                        <div class="card-body">

                            <p class="eyebrow">
                                RENTAL #${rental.id}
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
                                Customer:
                                <c:out value="${rental.reservation.customer.fullName}"/>
                            </p>

                            <p>
                                Returned:
                                ${rental.actualReturnAt.format(requestScope.staffDateFormatter)}
                            </p>

                            <form method="post"
                                  action="${pageContext.request.contextPath}/agent/invoices">

                                <input type="hidden"
                                       name="_csrf"
                                       value="<c:out value='${requestScope.navigationCsrfToken}'/>">

                                <input type="hidden"
                                       name="action"
                                       value="generate">

                                <input type="hidden"
                                       name="rentalId"
                                       value="${rental.id}">

                                <button class="btn btn-primary"
                                        type="submit">
                                    Generate Invoice
                                </button>
                            </form>

                        </div>
                    </article>

                </c:forEach>
                </div>

            </c:otherwise>
            </c:choose>

            <h2>Issued Invoices</h2>

            <c:choose>
            <c:when test="${empty issuedInvoices}">
                <div class="card">
                    <div class="card-body">
                        <p>No invoices issued yet.</p>
                    </div>
                </div>
            </c:when>
            <c:otherwise>

                <div class="vehicle-grid">
                <c:forEach items="${issuedInvoices}" var="invoice">

                    <article class="card vehicle-card">
                        <div class="card-body">

                            <p class="eyebrow">
                                INVOICE #${invoice.id}
                            </p>

                            <h3>
                                <c:out value="${invoice.rental.reservation.vehicle.brand}"/>
                                <c:out value="${invoice.rental.reservation.vehicle.model}"/>
                            </h3>

                            <p>
                                Customer:
                                <c:out value="${invoice.rental.reservation.customer.fullName}"/>
                            </p>

                            <p>
                                Rental:
                                #${invoice.rental.id}
                            </p>

                            <p>
                                Issued:
                                ${invoice.issuedAt.format(requestScope.staffDateFormatter)}
                            </p>

                            <p>
                                Rental days:
                                <strong>${invoice.rentalDays}</strong>
                            </p>

                            <p>
                                Rental subtotal:
                                ${invoice.rentalSubtotal.toPlainString()} MAD
                            </p>

                            <p>
                                Equipment:
                                ${invoice.equipmentSubtotal.toPlainString()} MAD
                            </p>

                            <p>
                                Late fees:
                                ${invoice.lateFeeTotal.toPlainString()} MAD
                            </p>

                            <p>
                                VAT
                                (${invoice.vatRateSnapshot.toPlainString()}%):
                                ${invoice.vatAmount.toPlainString()} MAD
                            </p>

                            <p class="vehicle-price">
                                <strong>
                                    Total:
                                    ${invoice.grandTotal.toPlainString()} MAD
                                </strong>
                            </p>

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
