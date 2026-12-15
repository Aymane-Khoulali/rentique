<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>

<jsp:include page="/WEB-INF/views/shared/header.jsp">
    <jsp:param name="pageTitle" value="Billing Settings | Rentique" />
</jsp:include>
<%@ include file="/WEB-INF/views/shared/navigation.jspf" %>

<main id="main-content" class="section">
    <div class="container">
        <h1>Billing Settings</h1>
        <p>Set the VAT and daily late fee used when issuing invoices.</p>
        <c:if test="${param.saved eq '1' and empty requestScope.error}">
            <p role="status">Billing settings saved.</p>
        </c:if>
        <c:if test="${not empty requestScope.error}">
            <p role="alert"><c:out value="${requestScope.error}"/></p>
        </c:if>

        <c:url var="settingsUrl" value="/admin/settings"/>
        <form method="post" action="<c:out value="${settingsUrl}"/>" class="card card-body">
            <input type="hidden" name="_csrf" value="<c:out value="${requestScope.csrfToken}"/>">
            <div class="form-group">
                <label for="vatRate">VAT rate (%)</label>
                <input id="vatRate" name="vatRate" type="number" required min="0" max="100" step="0.01"
                       value="<c:out value="${requestScope.submitted ? param.vatRate : requestScope.settings.vatRate}"/>">
            </div>
            <div class="form-group">
                <label for="lateFeePerDay">Late fee per day (<c:out value="${empty requestScope.settings ? 'MAD' : requestScope.settings.currencyCode}"/>)</label>
                <input id="lateFeePerDay" name="lateFeePerDay" type="number" required min="0" max="99999999.99"
                       step="0.01"
                       value="<c:out value="${requestScope.submitted ? param.lateFeePerDay : requestScope.settings.lateFeePerDay}"/>">
            </div>
            <button class="btn btn-primary" type="submit">Save billing settings</button>
        </form>
    </div>
</main>

<%@ include file="/WEB-INF/views/shared/footer.jspf" %>
