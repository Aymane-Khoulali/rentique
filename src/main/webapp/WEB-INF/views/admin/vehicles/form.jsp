<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.List" %>
<%@ page import="java.util.Collections" %>
<%@ page import="ma.uir.awd.entity.Vehicle" %>
<%@ page import="ma.uir.awd.entity.VehicleCategory" %>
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

    private String selected(Object actual, Object expected) {
        return actual != null && actual.equals(expected)
                ? "selected" : "";
    }
%>

<%
    Vehicle vehicle = (Vehicle) request.getAttribute("vehicle");
    boolean editing = vehicle != null;

    List<VehicleCategory> categories =
            (List<VehicleCategory>) request.getAttribute("categories");

    if (categories == null) {
        categories = Collections.emptyList();
    }

    String context = request.getContextPath();
    String csrf = WebSessionSecurity.csrfToken(request);

    String pageHeading = editing ? "Edit Vehicle" : "Add Vehicle";
    String buttonLabel = editing ? "Save Changes" : "Create Vehicle";
    String action = editing ? "update" : "create";

    Long selectedCategoryId = editing
            ? vehicle.getCategory().getId()
            : null;

    boolean hasSelectedCategory = false;
    for (VehicleCategory category : categories) {
        if (category.getId().equals(selectedCategoryId)) {
            hasSelectedCategory = true;
            break;
        }
    }
%>

<jsp:include page="/WEB-INF/views/shared/header.jsp">
    <jsp:param name="pageTitle" value="Vehicle Administration | Rentique" />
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
                <a href="<%= escapeHtml(context) %>/admin/vehicles">
                    Fleet Management
                </a>
                <span aria-hidden="true">/</span>
                <span aria-current="page">
                    <%= escapeHtml(pageHeading) %>
                </span>
            </nav>

            <div class="admin-page-heading">
                <div>
                    <p class="eyebrow">FLEET ADMINISTRATION</p>
                    <h1 class="page-title">
                        <%= escapeHtml(pageHeading) %>
                    </h1>
                    <p class="text-muted">
                        <%= editing
                                ? "Update vehicle specifications and pricing."
                                : "Register a new vehicle in the Rentique fleet." %>
                    </p>
                </div>
            </div>

            <div class="admin-form-layout">

                <div class="card admin-form-card">
                    <div class="card-body">

                        <h2>Vehicle Information</h2>

                        <form method="post"
                              action="<%= escapeHtml(context) %>/admin/vehicles">

                            <input type="hidden"
                                   name="_csrf"
                                   value="<%= escapeHtml(csrf) %>">

                            <input type="hidden"
                                   name="action"
                                   value="<%= action %>">

                            <% if (editing) { %>
                                <input type="hidden"
                                       name="vehicleId"
                                       value="<%= vehicle.getId() %>">
                            <% } %>

                            <div class="admin-form-grid">

                                <div class="form-group">
                                    <label class="form-label" for="brand">
                                        Brand
                                    </label>
                                    <input class="form-control"
                                           id="brand"
                                           name="brand"
                                           type="text"
                                           maxlength="100"
                                           value="<%= editing ? escapeHtml(vehicle.getBrand()) : "" %>"
                                           required>
                                </div>

                                <div class="form-group">
                                    <label class="form-label" for="model">
                                        Model
                                    </label>
                                    <input class="form-control"
                                           id="model"
                                           name="model"
                                           type="text"
                                           maxlength="100"
                                           value="<%= editing ? escapeHtml(vehicle.getModel()) : "" %>"
                                           required>
                                </div>

                                <div class="form-group">
                                    <label class="form-label" for="licensePlate">
                                        Licence Plate
                                    </label>
                                    <input class="form-control"
                                           id="licensePlate"
                                           name="licensePlate"
                                           type="text"
                                           maxlength="30"
                                           value="<%= editing ? escapeHtml(vehicle.getLicensePlate()) : "" %>"
                                           required>
                                </div>

                                <div class="form-group">
                                    <label class="form-label" for="categoryId">
                                        Vehicle Category
                                    </label>

                                    <select class="form-control"
                                            id="categoryId"
                                            name="categoryId"
                                            required>

                                        <option value="">
                                            Select Category
                                        </option>

                                        <% for (VehicleCategory category : categories) { %>
                                            <option value="<%= category.getId() %>"
                                                <%= selected(
                                                        category.getId(),
                                                        selectedCategoryId
                                                    ) %>>
                                                <%= escapeHtml(category.getName()) %>
                                            </option>
                                        <% } %>

                                        <% if (editing && !hasSelectedCategory) { %>
                                            <option value="<%= selectedCategoryId %>"
                                                    selected>
                                                <%= escapeHtml(vehicle.getCategory().getName()) %>
                                                (Inactive)
                                            </option>
                                        <% } %>

                                    </select>
                                </div>

                                <div class="form-group">
                                    <label class="form-label" for="fuelType">
                                        Fuel Type
                                    </label>

                                    <select class="form-control"
                                            id="fuelType"
                                            name="fuelType"
                                            required>
                                        <option value="">Select Fuel</option>

                                        <% for (Vehicle.FuelType fuel : Vehicle.FuelType.values()) { %>
                                            <option value="<%= fuel.name() %>"
                                                <%= selected(
                                                        editing ? vehicle.getFuelType() : null,
                                                        fuel
                                                    ) %>>
                                                <%= fuel.name() %>
                                            </option>
                                        <% } %>
                                    </select>
                                </div>

                                <div class="form-group">
                                    <label class="form-label" for="gearbox">
                                        Gearbox
                                    </label>

                                    <select class="form-control"
                                            id="gearbox"
                                            name="gearbox"
                                            required>
                                        <option value="">Select Gearbox</option>

                                        <% for (Vehicle.Gearbox gearbox : Vehicle.Gearbox.values()) { %>
                                            <option value="<%= gearbox.name() %>"
                                                <%= selected(
                                                        editing ? vehicle.getGearbox() : null,
                                                        gearbox
                                                    ) %>>
                                                <%= gearbox.name() %>
                                            </option>
                                        <% } %>
                                    </select>
                                </div>

                                <div class="form-group">
                                    <label class="form-label" for="seats">
                                        Number of Seats
                                    </label>
                                    <input class="form-control"
                                           id="seats"
                                           name="seats"
                                           type="number"
                                           min="1"
                                           step="1"
                                           value="<%= editing ? vehicle.getSeats() : 5 %>"
                                           required>
                                </div>

                                <div class="form-group">
                                    <label class="form-label" for="dailyRate">
                                        Daily Rental Rate (MAD)
                                    </label>
                                    <input class="form-control"
                                           id="dailyRate"
                                           name="dailyRate"
                                           type="number"
                                           min="0"
                                           max="99999999.99"
                                           step="0.01"
                                           value="<%= editing ? escapeHtml(vehicle.getDailyRate()) : "" %>"
                                           required>
                                </div>

                                <div class="form-group">
                                    <label class="form-label" for="mileage">
                                        Mileage (km)
                                    </label>
                                    <input class="form-control"
                                           id="mileage"
                                           name="mileage"
                                           type="number"
                                           min="0"
                                           step="1"
                                           value="<%= editing ? vehicle.getMileage() : 0 %>"
                                           required>
                                </div>

                            </div>

                            <div class="form-group">
                                <label class="form-label" for="photoPath">
                                    Vehicle Photo Path (Optional)
                                </label>
                                <input class="form-control"
                                       id="photoPath"
                                       name="photoPath"
                                       type="text"
                                       maxlength="500"
                                       placeholder="/assets/images/vehicle.jpg"
                                       value="<%= editing ? escapeHtml(vehicle.getPhotoPath()) : "" %>">

                                <p class="admin-field-hint">
                                    Enter a path to an existing vehicle image.
                                    File upload is not enabled.
                                </p>
                            </div>

                            <div class="admin-form-actions">
                                <button class="btn btn-primary"
                                        type="submit"
                                        <%= categories.isEmpty() ? "disabled" : "" %>>
                                    <%= escapeHtml(buttonLabel) %>
                                </button>

                                <a class="btn btn-outline"
                                   href="<%= escapeHtml(context) %>/admin/vehicles">
                                    Back to Fleet
                                </a>
                            </div>

                        </form>

                        <% if (categories.isEmpty()) { %>
                            <p class="admin-security-note"
                               role="alert">
                                No active categories are available.
                                Create or reactivate a category before
                                saving a vehicle.
                            </p>
                        <% } %>

                    </div>
                </div>

                <aside class="card admin-form-info">
                    <div class="card-body">

                        <p class="eyebrow">FLEET GUIDELINES</p>
                        <h2>Important Information</h2>

                        <p class="text-muted">
                            Licence plates must be unique.
                            Vehicle specifications and pricing are
                            validated by the backend.
                        </p>

                        <p class="text-muted">
                            Existing reservation prices are preserved
                            when vehicle daily rates change.
                        </p>

                        <p class="text-muted">
                            Operational statuses such as RENTED
                            and MAINTENANCE are controlled by
                            rental and maintenance workflows.
                        </p>

                        <% if (editing) { %>
                            <p>
                                <strong>Vehicle ID:</strong>
                                #<%= vehicle.getId() %>
                            </p>

                            <p>
                                <strong>Operational Status:</strong>
                                <%= escapeHtml(vehicle.getStatus()) %>
                            </p>

                            <p>
                                <strong>Administrative Status:</strong>
                                <%= vehicle.isActive()
                                        ? "Active"
                                        : "Inactive" %>
                            </p>
                        <% } %>

                    </div>
                </aside>

            </div>
        </div>
    </section>
</main>

<%@ include file="/WEB-INF/views/shared/footer.jspf" %>
