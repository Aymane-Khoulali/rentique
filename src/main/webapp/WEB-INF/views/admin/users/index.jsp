<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<jsp:include page="/WEB-INF/views/shared/header.jsp"><jsp:param name="pageTitle" value="User Management | Rentique"/></jsp:include>
<%@ include file="/WEB-INF/views/shared/navigation.jspf" %>
<main id="main-content" class="section admin-fleet-section">
<div class="container forecasting-panels">
    <h1>User Management</h1>
    <c:if test="${param.saved eq '1' and empty error}"><p role="status">Account saved.</p></c:if>
    <c:if test="${not empty error}"><p role="alert"><c:out value="${error}"/></p></c:if>
    <c:url var="route" value="/admin/users"/>
    <form method="post" action="${route}" class="card card-body">
        <h2>${empty editing ? 'Create account' : 'Edit account'}</h2>
        <input type="hidden" name="_csrf" value="<c:out value="${csrf}"/>">
        <input type="hidden" name="action" value="${empty editing ? 'create' : 'update'}">
        <c:if test="${not empty editing}"><input type="hidden" name="id" value="${editing.id()}"></c:if>
        <label for="name">Full name</label>
        <input id="name" name="name" required maxlength="150" value="<c:out value="${empty editing ? '' : editing.fullName()}"/>">
        <label for="email">Email</label>
        <input id="email" name="email" type="email" required maxlength="254" value="<c:out value="${empty editing ? '' : editing.email()}"/>">
        <label for="password">${empty editing ? 'Password' : 'New password (leave blank to keep current password)'}</label>
        <input id="password" name="password" type="password" autocomplete="new-password" minlength="12" maxlength="1024" ${empty editing ? 'required' : ''}>
        <label for="role">Role</label>
        <select id="role" name="role">
            <c:forEach var="role" items="${roles}"><option value="${role}" ${(empty editing and role.name() eq 'CUSTOMER') or (not empty editing and editing.role() eq role) ? 'selected' : ''}>${role}</option></c:forEach>
        </select>
        <button class="btn btn-primary" type="submit">Save account</button>
        <c:if test="${not empty editing}"><a href="${route}">Cancel editing</a></c:if>
    </form>
    <div class="admin-table-wrapper">
        <table class="admin-vehicle-table">
            <thead><tr><th>Name</th><th>Email</th><th>Role</th><th>Status</th><th>Actions</th></tr></thead>
            <tbody>
            <c:forEach var="account" items="${accounts}">
                <tr><td><c:out value="${account.fullName()}"/></td><td><c:out value="${account.email()}"/></td>
                    <td>${account.role()}</td><td>${account.active() ? 'Active' : 'Inactive'}</td>
                    <td><a href="${route}?edit=${account.id()}">Edit</a>
                        <c:if test="${account.id() ne requestScope.authenticatedUserId}">
                            <form method="post" action="${route}">
                                <input type="hidden" name="_csrf" value="<c:out value="${csrf}"/>">
                                <input type="hidden" name="id" value="${account.id()}">
                                <button type="submit" class="btn btn-outline" name="action" value="${account.active() ? 'deactivate' : 'activate'}">${account.active() ? 'Deactivate' : 'Activate'}</button>
                            </form>
                        </c:if>
                    </td>
                </tr>
            </c:forEach>
            </tbody>
        </table>
    </div>
</div>
</main>
<%@ include file="/WEB-INF/views/shared/footer.jspf" %>
