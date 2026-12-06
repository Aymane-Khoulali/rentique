<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.List" %>
<%@ page import="ma.uir.awd.entity.Vehicle" %>
<%@ page import="ma.uir.awd.web.security.WebSessionSecurity" %>

<%!
    private String escapeHtml(Object value) {
        if (value == null) return "";
        return String.valueOf(value)
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
%>

<%
    List<Vehicle> vehicles =
            (List<Vehicle>) request.getAttribute("vehicles");

    if (vehicles == null) {
        vehicles = java.util.Collections.emptyList();
    }

    Object vehicleCount = request.getAttribute("vehicleCount");
    Object availableCount = request.getAttribute("availableCount");
    Object rentedCount = request.getAttribute("rentedCount");
    Object maintenanceCount = request.getAttribute("maintenanceCount");

    String notice = (String) request.getAttribute("vehicleNotice");
    String error = (String) request.getAttribute("vehicleError");

    String context = request.getContextPath();
    String csrf = WebSessionSecurity.csrfToken(request);
%>

<jsp:include page="/WEB-INF/views/shared/header.jsp">
    <jsp:param name="pageTitle" value="Vehicle Management | Rentique" />
</jsp:include>

<%@ include file="/WEB-INF/views/shared/navigation.jspf" %>

<main id="main-content">
    <section class="section admin-fleet-section">
        <div class="container">

            <div class="admin-page-heading">
                <div>
                    <p class="eyebrow">FLEET ADMINISTRATION</p>
                    <h1 class="page-title">Vehicle Management</h1>
                    <p class="text-muted">
                        Manage vehicles, specifications, pricing
                        and administrative activation.
                    </p>
                </div>

                <a class="btn btn-primary"
                   href="<%= escapeHtml(context) %>/admin/vehicles?view=form">
                    + Add Vehicle
                </a>
            </div>

            <% if (notice != null) { %>
                <div class="card admin-form-feedback"
                     role="status" style="padding: 1rem; margin-bottom: 1rem;">
                    <%= escapeHtml(notice) %>
                </div>
            <% } %>

            <% if (error != null) { %>
                <div class="card admin-form-feedback"
                     role="alert" style="padding: 1rem; margin-bottom: 1rem;">
                    <strong>Action rejected:</strong>
                    <%= escapeHtml(error) %>
                </div>
            <% } %>

            <div class="admin-summary-grid">

                <div class="card admin-summary-card">
                    <span>Total vehicles</span>
                    <strong><%= escapeHtml(vehicleCount) %></strong>
                    <p>Vehicles in the current listing</p>
                </div>

                <div class="card admin-summary-card">
                    <span>Available</span>
                    <strong><%= escapeHtml(availableCount) %></strong>
                    <p>Active, operationally available vehicles</p>
                </div>

                <div class="card admin-summary-card">
                    <span>Rented</span>
                    <strong><%= escapeHtml(rentedCount) %></strong>
                    <p>Vehicles marked as rented</p>
                </div>

                <div class="card admin-summary-card">
                    <span>Maintenance</span>
                    <strong><%= escapeHtml(maintenanceCount) %></strong>
                    <p>Vehicles marked in maintenance</p>
                </div>

            </div>

            <div class="card admin-table-card">
                <div class="admin-table-heading">
                    <div>
                        <h2>Fleet Overview</h2>
                        <p class="text-muted">
                            Current vehicles from the Rentique database
                        </p>
                    </div>
                    <span class="status-badge status-neutral">
                        Live Fleet Data
                    </span>
                </div>

                <div class="admin-table-wrapper">
                    <table class="admin-vehicle-table">
                        <thead>
                            <tr>
                                <th scope="col">Vehicle</th>
                                <th scope="col">Licence Plate</th>
                                <th scope="col">Category</th>
                                <th scope="col">Daily Rate</th>
                                <th scope="col">Operational Status</th>
                                <th scope="col">Active</th>
                                <th scope="col">Actions</th>
                            </tr>
                        </thead>

                        <tbody>
                            <% if (vehicles.isEmpty()) { %>
                                <tr>
                                    <td colspan="7">
                                        No vehicles found.
                                        Create your first vehicle to get started.
                                    </td>
                                </tr>
                            <% } %>

                            <% for (Vehicle vehicle : vehicles) { %>
                                <tr>
                                    <td>
                                        <strong>
                                            <%= escapeHtml(vehicle.getBrand()) %>
                                            <%= escapeHtml(vehicle.getModel()) %>
                                        </strong>
                                        <div class="text-muted">
                                            <%= escapeHtml(vehicle.getFuelType()) %>
                                            ·
                                            <%= escapeHtml(vehicle.getGearbox()) %>
                                        </div>
                                    </td>

                                    <td>
                                        <%= escapeHtml(vehicle.getLicensePlate()) %>
                                    </td>

                                    <td>
                                        <%= escapeHtml(vehicle.getCategory().getName()) %>
                                    </td>

                                    <td>
                                        <%= escapeHtml(vehicle.getDailyRate()) %> MAD
                                    </td>

                                    <td>
                                        <%
                                            String statusClass =
                                                vehicle.getStatus() == Vehicle.Status.AVAILABLE
                                                    ? "status-success"
                                                    : vehicle.getStatus() == Vehicle.Status.MAINTENANCE
                                                        ? "status-error"
                                                        : "status-neutral";
                                        %>
                                        <span class="status-badge <%= statusClass %>">
                                            <%= escapeHtml(vehicle.getStatus()) %>
                                        </span>
                                    </td>

                                    <td>
                                        <% if (vehicle.isActive()) { %>
                                            <span class="status-badge status-success">
                                                Active
                                            </span>
                                        <% } else { %>
                                            <span class="status-badge status-neutral">
                                                Inactive
                                            </span>
                                        <% } %>
                                    </td>

                                    <td>
                                        <a class="btn btn-outline"
                                           href="<%= escapeHtml(context) %>/admin/vehicles?view=form&amp;id=<%= vehicle.getId() %>">
                                            Edit
                                        </a>

                                        <form method="post"
                                              action="<%= escapeHtml(context) %>/admin/vehicles"
                                              style="display:inline-block; margin-top:0.5rem;">

                                            <input type="hidden"
                                                   name="_csrf"
                                                   value="<%= escapeHtml(csrf) %>">

                                            <input type="hidden"
                                                   name="vehicleId"
                                                   value="<%= vehicle.getId() %>">

                                            <input type="hidden"
                                                   name="action"
                                                   value="<%= vehicle.isActive() ? "deactivate" : "reactivate" %>">

                                            <button type="submit"
                                                    class="btn btn-outline">
                                                <%= vehicle.isActive()
                                                        ? "Deactivate"
                                                        : "Reactivate" %>
                                            </button>
                                        </form>
                                    </td>
                                </tr>
                            <% } %>
                        </tbody>
                    </table>
                </div>
            </div>

            <p class="admin-security-note">
                Administrative activation does not change rental
                lifecycle status. Vehicles with active rentals or
                future confirmed bookings are protected against
                unsafe modifications.
            </p>

        </div>
    </section>
</main>

<%@ include file="/WEB-INF/views/shared/footer.jspf" %>
