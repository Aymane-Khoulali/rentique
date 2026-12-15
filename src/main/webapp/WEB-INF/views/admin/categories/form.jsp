<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>

<c:set var="itemId" value="${empty item ? requestScope.editId : item.id}"/>
<c:set var="name" value="${submitted ? param.name : item.name}"/>
<c:set var="description" value="${submitted ? param.description : item.description}"/>

<jsp:include page="/WEB-INF/views/shared/header.jsp">
    <jsp:param name="pageTitle" value="Vehicle Categories | Rentique" />
</jsp:include>
<%@ include file="/WEB-INF/views/shared/navigation.jspf" %>

<main id="main-content" class="section">
    <div class="container">
        <h1>${empty itemId ? 'Add' : 'Edit'} category</h1>
        <p><a href="<c:out value="${requestScope.adminRoute}"/>">Back to vehicle categories</a></p>
        <c:choose><c:when test="${not empty requestScope.error}">
            <p role="alert"><c:out value="${error}"/></p>
        </c:when></c:choose>
        <form method="post" action="<c:out value="${requestScope.adminRoute}"/>" class="card card-body">
            <input type="hidden" name="_csrf" value="<c:out value="${requestScope.csrfToken}"/>">
            <input type="hidden" name="action" value="${empty itemId ? 'create' : 'update'}">
            <c:choose><c:when test="${not empty itemId}">
                <input type="hidden" name="id" value="${itemId}">
            </c:when></c:choose>
            <div class="form-group">
                <label for="name">Name</label>
                <input id="name" name="name" required maxlength="100" value="<c:out value="${name}"/>">
            </div>

            <div class="form-group">
                <label for="description">Description</label>
                <textarea id="description" name="description" rows="4"><c:out value="${description}"/></textarea>
            </div>
            <button class="btn btn-primary" type="submit">Save category</button>
        </form>
    </div>
</main>
<%@ include file="/WEB-INF/views/shared/footer.jspf" %>
