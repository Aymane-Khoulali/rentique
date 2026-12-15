<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>



<jsp:include page="/WEB-INF/views/shared/header.jsp">
    <jsp:param name="pageTitle" value="Vehicle Categories | Rentique" />
</jsp:include>
<%@ include file="/WEB-INF/views/shared/navigation.jspf" %>

<main id="main-content" class="section">
    <div class="container">
        <h1>Vehicle Categories</h1>
        <p><a class="btn btn-primary" href="<c:out value="${requestScope.adminRoute}"/>?action=new">Add category</a></p>
        <c:choose><c:when test="${not empty requestScope.error}">
            <p role="alert"><c:out value="${error}"/></p>
        </c:when><c:when test="${param.saved eq '1'}">
            <p role="status">Change saved.</p>
        </c:when></c:choose>

        <c:choose><c:when test="${empty items}">
            <p>No categories found.</p>
        </c:when><c:otherwise>
        <div class="card admin-table-wrapper">
            <table class="admin-vehicle-table" aria-label="Vehicle Categories">
                <thead>
                    <tr><th scope="col">Name</th><th scope="col">Description</th><th scope="col">Status</th><th scope="col">Actions</th></tr>
                </thead>
                <tbody>
                <c:forEach items="${items}" var="item">
                    <tr>
                        <td><c:out value="${item.name}"/></td>
                        <td><c:out value="${item.description}"/></td>
                        <td>${item.active ? 'Active' : 'Inactive'}</td>
                        <td>
                            <a href="<c:out value="${requestScope.adminRoute}"/>?action=edit&amp;id=${item.id}">Edit</a>
                            <form method="post" action="<c:out value="${requestScope.adminRoute}"/>">
                                <input type="hidden" name="_csrf" value="<c:out value="${requestScope.csrfToken}"/>">
                                <input type="hidden" name="id" value="${item.id}">
                                <button type="submit" name="action" value="${item.active ? 'deactivate' : 'activate'}">
                                    ${item.active ? 'Deactivate' : 'Reactivate'}
                                </button>
                            </form>
                        </td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>
        </div>
        </c:otherwise></c:choose>
    </div>
</main>
<%@ include file="/WEB-INF/views/shared/footer.jspf" %>
