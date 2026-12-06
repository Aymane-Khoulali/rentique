<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.List" %>
<%@ page import="java.util.Collections" %>
<%@ page import="ma.uir.awd.entity.Maintenance" %>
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
    Maintenance record =
            (Maintenance) request.getAttribute("maintenance");

    boolean editing = record != null;

    List<Vehicle> vehicles =
            (List<Vehicle>) request.getAttribute("vehicles");

    if (vehicles == null) {
        vehicles = Collections.emptyList();
    }

    String context = request.getContextPath();
    String csrf = WebSessionSecurity.csrfToken(request);

    String heading = editing
            ? "Edit Planned Maintenance"
            : "Schedule Maintenance";

    String action = editing ? "update" : "schedule";

    String startValue = editing
            ? record.getStartDate().toString()
            : "";

    String endValue = editing
            ? record.getEndDate().toString()
            : "";
%>

<jsp:include page="/WEB-INF/views/shared/header.jsp">
    <jsp:param name="pageTitle"
               value="Maintenance Administration | Rentique" />
</jsp:include>

<%@ include file="/WEB-INF/views/shared/navigation.jspf" %>

<main id="main-content">
    <section class="section admin-fleet-section">
        <div class="container">

            <nav class="details-breadcrumb"
                 aria-label="Breadcrumb">

                <a href="<%= escapeHtml(context) %>/">
                    Home
                </a>

                <span aria-hidden="true">/</span>

                <a href="<%= escapeHtml(context) %>/admin/maintenance">
                    Maintenance
                </a>

                <span aria-hidden="true">/</span>

                <span aria-current="page">
                    <%= escapeHtml(heading) %>
                </span>
            </nav>

            <div class="admin-page-heading">
                <div>
                    <p class="eyebrow">FLEET ADMINISTRATION</p>

                    <h1 class="page-title">
                        <%= escapeHtml(heading) %>
                    </h1>

                    <p class="text-muted">
                        <%= editing
                                ? "Update the details of a planned maintenance appointment."
                                : "Schedule maintenance while respecting existing reservations and rentals." %>
                    </p>
                </div>
            </div>

            <div class="admin-form-layout">

                <div class="card admin-form-card">
                    <div class="card-body">

                        <h2>Maintenance Information</h2>

                        <form method="post"
                              action="<%= escapeHtml(context) %>/admin/maintenance">

                            <input type="hidden"
                                   name="_csrf"
                                   value="<%= escapeHtml(csrf) %>">

                            <input type="hidden"
                                   name="action"
                                   value="<%= action %>">

                            <% if (editing) { %>
                                <input type="hidden"
                                       name="maintenanceId"
                                       value="<%= record.getId() %>">
                            <% } %>

                            <div class="admin-form-grid">

                                <div class="form-group">
                                    <label class="form-label"
                                           for="vehicleId">
                                        Vehicle
                                    </label>

                                    <% if (editing) { %>

                                        <input class="form-control"
                                               type="text"
                                               value="<%= escapeHtml(
                                                   record.getVehicle().getBrand()
                                                   + " "
                                                   + record.getVehicle().getModel()
                                                   + " (#"
                                                   + record.getVehicle().getId()
                                                   + ")"
                                               ) %>"
                                               readonly>

                                        <p class="admin-field-hint">
                                            The assigned vehicle cannot
                                            be changed during editing.
                                        </p>

                                    <% } else { %>

                                        <select class="form-control"
                                                id="vehicleId"
                                                name="vehicleId"
                                                required>

                                            <option value="">
                                                Select Vehicle
                                            </option>

                                            <% for (Vehicle vehicle : vehicles) { %>
                                                <% if (vehicle.isActive()) { %>

                                                    <option value="<%= vehicle.getId() %>">
                                                        <%= escapeHtml(vehicle.getBrand()) %>
                                                        <%= escapeHtml(vehicle.getModel()) %>
                                                        —
                                                        <%= escapeHtml(vehicle.getLicensePlate()) %>
                                                        (#<%= vehicle.getId() %>)
                                                    </option>

                                                <% } %>
                                            <% } %>

                                        </select>

                                    <% } %>
                                </div>

                                <div class="form-group">
                                    <label class="form-label"
                                           for="type">
                                        Maintenance Type
                                    </label>

                                    <input class="form-control"
                                           id="type"
                                           name="type"
                                           type="text"
                                           maxlength="100"
                                           placeholder="e.g. Oil change"
                                           value="<%= editing
                                               ? escapeHtml(record.getType())
                                               : "" %>"
                                           required>
                                </div>

                                <div class="form-group">
                                    <label class="form-label"
                                           for="startDate">
                                        Start Date and Time
                                    </label>

                                    <input class="form-control"
                                           id="startDate"
                                           name="startDate"
                                           type="datetime-local"
                                           step="60"
                                           value="<%= escapeHtml(startValue) %>"
                                           required>
                                </div>

                                <div class="form-group">
                                    <label class="form-label"
                                           for="endDate">
                                        End Date and Time
                                    </label>

                                    <input class="form-control"
                                           id="endDate"
                                           name="endDate"
                                           type="datetime-local"
                                           step="60"
                                           value="<%= escapeHtml(endValue) %>"
                                           required>
                                </div>

                                <div class="form-group">
                                    <label class="form-label"
                                           for="cost">
                                        Estimated Cost (MAD)
                                    </label>

                                    <input class="form-control"
                                           id="cost"
                                           name="cost"
                                           type="number"
                                           min="0"
                                           max="99999999.99"
                                           step="0.01"
                                           value="<%= editing
                                               ? escapeHtml(record.getCost())
                                               : "0.00" %>"
                                           required>
                                </div>

                                <div class="form-group">
                                    <label class="form-label"
                                           for="mileage">
                                        Vehicle Mileage (km)
                                    </label>

                                    <input class="form-control"
                                           id="mileage"
                                           name="mileage"
                                           type="number"
                                           min="0"
                                           step="1"
                                           value="<%= editing
                                               ? record.getMileage()
                                               : 0 %>"
                                           required>
                                </div>

                            </div>

                            <div class="form-group">
                                <label class="form-label"
                                       for="notes">
                                    Maintenance Notes (Optional)
                                </label>

                                <textarea class="form-control"
                                          id="notes"
                                          name="notes"
                                          rows="4"
                                          placeholder="Describe the planned work..."><%= editing
                                              ? escapeHtml(record.getNotes())
                                              : "" %></textarea>
                            </div>

                            <div class="admin-form-actions">

                                <button class="btn btn-primary"
                                        type="submit"
                                        <%= !editing && vehicles.stream()
                                            .noneMatch(Vehicle::isActive)
                                            ? "disabled"
                                            : "" %>>
                                    <%= editing
                                            ? "Save Maintenance Changes"
                                            : "Schedule Maintenance" %>
                                </button>

                                <a class="btn btn-outline"
                                   href="<%= escapeHtml(context) %>/admin/maintenance">
                                    Back to Maintenance
                                </a>

                            </div>

                        </form>
                    </div>
                </div>

                <aside class="card admin-form-info">
                    <div class="card-body">

                        <p class="eyebrow">MAINTENANCE RULES</p>
                        <h2>Before You Schedule</h2>

                        <p class="text-muted">
                            The end date must be after the start date.
                        </p>

                        <p class="text-muted">
                            Planned maintenance cannot conflict with
                            confirmed reservations, active rentals
                            or another planned maintenance period.
                        </p>

                        <p class="text-muted">
                            Completed maintenance cannot be edited
                            directly. Changes require an audited
                            administrator-approved correction.
                        </p>

                        <% if (editing) { %>

                            <p>
                                <strong>Maintenance ID:</strong>
                                #<%= record.getId() %>
                            </p>

                            <p>
                                <strong>Status:</strong>
                                <%= escapeHtml(record.getStatus()) %>
                            </p>

                        <% } %>

                    </div>
                </aside>

            </div>
        </div>
    </section>
</main>

<%@ include file="/WEB-INF/views/shared/footer.jspf" %>
