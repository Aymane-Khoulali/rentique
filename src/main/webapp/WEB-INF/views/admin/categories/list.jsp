<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="ma.uir.awd.entity.VehicleCategory" %>
<%@ include file="../admin-values.jspf" %>
<jsp:include page="/WEB-INF/views/shared/header.jsp">
    <jsp:param name="pageTitle" value="Vehicle Categories | Rentique" />
</jsp:include>
<%@ include file="/WEB-INF/views/shared/navigation.jspf" %>

<main id="main-content" class="section">
    <div class="container">
        <h1>Vehicle Categories</h1>
        <p><a class="btn btn-primary" href="<%= route %>?action=new">Add category</a></p>
        <% if (error != null) { %>
            <p role="alert"><%= html(error) %></p>
        <% } else if ("1".equals(request.getParameter("saved"))) { %>
            <p role="status">Change saved.</p>
        <% } %>
        <% java.util.List<?> items = (java.util.List<?>) request.getAttribute("items"); %>
        <% if (items.isEmpty()) { %>
            <p>No categories found.</p>
        <% } else { %>
        <div class="card admin-table-wrapper">
            <table class="admin-vehicle-table" aria-label="Vehicle Categories">
                <thead>
                    <tr><th scope="col">Name</th><th scope="col">Description</th><th scope="col">Status</th><th scope="col">Actions</th></tr>
                </thead>
                <tbody>
                <% for (Object row : items) {
                    VehicleCategory item = (VehicleCategory) row;
                %>
                    <tr>
                        <td><%= html(item.getName()) %></td>
                        <td><%= html(item.getDescription()) %></td>
                        <td><%= item.isActive() ? "Active" : "Inactive" %></td>
                        <td>
                            <a href="<%= route %>?action=edit&amp;id=<%= item.getId() %>">Edit</a>
                            <form method="post" action="<%= route %>">
                                <input type="hidden" name="_csrf" value="<%= csrf %>">
                                <input type="hidden" name="id" value="<%= item.getId() %>">
                                <button type="submit" name="action" value="<%= item.isActive() ? "deactivate" : "activate" %>">
                                    <%= item.isActive() ? "Deactivate" : "Reactivate" %>
                                </button>
                            </form>
                        </td>
                    </tr>
                <% } %>
                </tbody>
            </table>
        </div>
        <% } %>
    </div>
</main>
<%@ include file="/WEB-INF/views/shared/footer.jspf" %>
