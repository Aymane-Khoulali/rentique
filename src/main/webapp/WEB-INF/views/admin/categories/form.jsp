<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="ma.uir.awd.entity.VehicleCategory" %>
<%@ include file="../admin-values.jspf" %>
<jsp:include page="/WEB-INF/views/shared/header.jsp">
    <jsp:param name="pageTitle" value="Vehicle Categories | Rentique" />
</jsp:include>
<%@ include file="/WEB-INF/views/shared/navigation.jspf" %>
<%
VehicleCategory item = (VehicleCategory) request.getAttribute("item");
boolean submitted = Boolean.TRUE.equals(request.getAttribute("submitted"));
Long id = item == null ? (Long) request.getAttribute("editId") : item.getId();
String name = submitted ? request.getParameter("name") : item == null ? "" : item.getName();
String description = submitted ? request.getParameter("description")
        : item == null ? "" : item.getDescription();
%>
<main id="main-content" class="section">
    <div class="container">
        <h1><%= id == null ? "Add" : "Edit" %> category</h1>
        <p><a href="<%= route %>">Back to vehicle categories</a></p>
        <% if (error != null) { %>
            <p role="alert"><%= html(error) %></p>
        <% } %>
        <form method="post" action="<%= route %>" class="card card-body">
            <input type="hidden" name="_csrf" value="<%= csrf %>">
            <input type="hidden" name="action" value="<%= id == null ? "create" : "update" %>">
            <% if (id != null) { %>
                <input type="hidden" name="id" value="<%= id %>">
            <% } %>
            <div class="form-group">
                <label for="name">Name</label>
                <input id="name" name="name" required maxlength="100" value="<%= html(name) %>">
            </div>

            <div class="form-group">
                <label for="description">Description</label>
                <textarea id="description" name="description" rows="4"><%= html(description) %></textarea>
            </div>
            <button class="btn btn-primary" type="submit">Save category</button>
        </form>
    </div>
</main>
<%@ include file="/WEB-INF/views/shared/footer.jspf" %>
