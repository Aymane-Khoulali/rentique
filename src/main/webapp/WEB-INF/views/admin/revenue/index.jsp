<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>

<jsp:include page="/WEB-INF/views/shared/header.jsp">
    <jsp:param name="pageTitle" value="Revenue Dashboard | Rentique" />
</jsp:include>
<%@ include file="/WEB-INF/views/shared/navigation.jspf" %>

<main id="main-content" class="section admin-fleet-section">
    <div class="container forecasting-panels">
        <h1>Revenue Dashboard</h1>
        <p>Totals include VAT and reflect amounts billed on issued invoices.</p>

        <c:set var="summary" value="${requestScope.revenue}"/>
        <c:choose>
            <c:when test="${summary.total().invoiceCount() eq 0}">
                <p>No invoices have been issued yet.</p>
            </c:when>
            <c:otherwise>
                <section class="card card-body" aria-labelledby="revenue-total">
                    <h2 id="revenue-total">Total invoiced</h2>
                    <p><strong><fmt:formatNumber value="${summary.total().billedTotal()}"
                             minFractionDigits="2" maxFractionDigits="2"/> MAD</strong>
                        across <fmt:formatNumber value="${summary.total().invoiceCount()}"/> invoices</p>
                </section>

                <section aria-labelledby="revenue-months">
                    <h2 id="revenue-months">Revenue by issue month</h2>
                    <div class="admin-table-wrapper">
                        <table class="admin-vehicle-table">
                            <thead>
                                <tr><th scope="col">Issue month</th><th scope="col">Invoices</th><th scope="col">Total (MAD)</th></tr>
                            </thead>
                            <tbody>
                                <c:forEach var="row" items="${summary.byMonth()}">
                                    <tr>
                                        <th scope="row"><c:out value="${row.label()}"/></th>
                                        <td><fmt:formatNumber value="${row.totals().invoiceCount()}"/></td>
                                        <td><fmt:formatNumber value="${row.totals().billedTotal()}"
                                                minFractionDigits="2" maxFractionDigits="2"/></td>
                                    </tr>
                                </c:forEach>
                            </tbody>
                        </table>
                    </div>
                </section>

                <section aria-labelledby="revenue-categories">
                    <h2 id="revenue-categories">Revenue by vehicle category</h2>
                    <p>Invoices are grouped by each vehicle’s current category.</p>
                    <div class="admin-table-wrapper">
                        <table class="admin-vehicle-table">
                            <thead>
                                <tr><th scope="col">Category</th><th scope="col">Invoices</th><th scope="col">Total (MAD)</th></tr>
                            </thead>
                            <tbody>
                                <c:forEach var="row" items="${summary.byCategory()}">
                                    <tr>
                                        <th scope="row"><c:out value="${row.label()}"/></th>
                                        <td><fmt:formatNumber value="${row.totals().invoiceCount()}"/></td>
                                        <td><fmt:formatNumber value="${row.totals().billedTotal()}"
                                                minFractionDigits="2" maxFractionDigits="2"/></td>
                                    </tr>
                                </c:forEach>
                            </tbody>
                        </table>
                    </div>
                </section>
            </c:otherwise>
        </c:choose>
    </div>
</main>

<%@ include file="/WEB-INF/views/shared/footer.jspf" %>
