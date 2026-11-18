<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<jsp:include page="/WEB-INF/views/shared/header.jsp">
    <jsp:param name="pageTitle" value="Add Vehicle | Rentique" />
</jsp:include>
<%@ include file="/WEB-INF/views/shared/navigation.jspf" %>

<main id="main-content">

    <section class="section admin-fleet-section">
        <div class="container">

            <nav class="details-breadcrumb" aria-label="Breadcrumb">
                <a href="${pageContext.request.contextPath}/">Home</a>
                <span aria-hidden="true">/</span>
                <a href="${pageContext.request.contextPath}/admin-vehicles-demo.jsp">
                    Fleet Management
                </a>
                <span aria-hidden="true">/</span>
                <span aria-current="page">Add Vehicle</span>
            </nav>

            <div class="admin-page-heading">
                <div>
                    <p class="eyebrow">FLEET ADMINISTRATION</p>
                    <h1 class="page-title">Add a vehicle.</h1>
                    <p class="text-muted">
                        Enter the specifications and rental information
                        for a new vehicle in the Rentique fleet.
                    </p>
                </div>
            </div>

            <p class="catalogue-demo-note">
                Demonstration form — no vehicle information is saved.
                Real vehicle creation will require authorization
                and backend validation.
            </p>

            <div class="admin-form-layout">

                <div class="card admin-form-card">
                    <div class="card-body">

                        <h2>Vehicle information</h2>

                        <form id="vehicle-demo-form">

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
                                           placeholder="e.g. Mercedes-Benz"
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
                                           placeholder="e.g. E-Class"
                                           required>
                                </div>

                                <div class="form-group">
                                    <label class="form-label" for="licensePlate">
                                        Licence plate
                                    </label>
                                    <input class="form-control"
                                           id="licensePlate"
                                           name="licensePlate"
                                           type="text"
                                           maxlength="30"
                                           placeholder="e.g. 12345-A-6"
                                           required>
                                </div>

                                <div class="form-group">
                                    <label class="form-label" for="category">
                                        Vehicle category
                                    </label>
                                    <select class="form-control"
                                            id="category"
                                            name="category"
                                            required>
                                        <option value="">Select category</option>
                                        <option value="economy">Economy</option>
                                        <option value="suv">SUV</option>
                                        <option value="luxury">Luxury</option>
                                    </select>
                                </div>

                                <div class="form-group">
                                    <label class="form-label" for="fuelType">
                                        Fuel type
                                    </label>
                                    <select class="form-control"
                                            id="fuelType"
                                            name="fuelType"
                                            required>
                                        <option value="">Select fuel</option>
                                        <option value="PETROL">Petrol</option>
                                        <option value="DIESEL">Diesel</option>
                                        <option value="HYBRID">Hybrid</option>
                                        <option value="ELECTRIC">Electric</option>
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
                                        <option value="">Select gearbox</option>
                                        <option value="MANUAL">Manual</option>
                                        <option value="AUTOMATIC">Automatic</option>
                                    </select>
                                </div>

                                <div class="form-group">
                                    <label class="form-label" for="seats">
                                        Number of seats
                                    </label>
                                    <input class="form-control"
                                           id="seats"
                                           name="seats"
                                           type="number"
                                           min="1"
                                           step="1"
                                           placeholder="5"
                                           required>
                                </div>

                                <div class="form-group">
                                    <label class="form-label" for="dailyRate">
                                        Daily rental rate (MAD)
                                    </label>
                                    <input class="form-control"
                                           id="dailyRate"
                                           name="dailyRate"
                                           type="number"
                                           min="0"
                                           max="99999999.99"
                                           step="0.01"
                                           placeholder="650.00"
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
                                           placeholder="25000"
                                           required>
                                </div>

                                <div class="form-group">
                                    <label class="form-label" for="status">
                                        Operational status
                                    </label>
                                    <select class="form-control"
                                            id="status"
                                            name="status"
                                            required>
                                        <option value="AVAILABLE">Available</option>
                                        <option value="RENTED">Rented</option>
                                        <option value="MAINTENANCE">Maintenance</option>
                                    </select>
                                </div>

                            </div>

                            <div class="form-group">
                                <label class="form-label" for="photoPath">
                                    Vehicle photo path (optional)
                                </label>
                                <input class="form-control"
                                       id="photoPath"
                                       name="photoPath"
                                       type="text"
                                       maxlength="500"
                                       placeholder="/assets/images/vehicle.jpg">
                                <p class="admin-field-hint">
                                    Image upload and storage will be connected
                                    during backend integration.
                                </p>
                            </div>

                            <div class="admin-form-actions">
                                <button class="btn btn-primary"
                                        type="submit">
                                    Validate vehicle (demo)
                                </button>

                                <button class="btn btn-outline"
                                        type="reset">
                                    Clear form
                                </button>

                                <a class="btn btn-outline"
                                   href="${pageContext.request.contextPath}/admin-vehicles-demo.jsp">
                                    Back to fleet
                                </a>
                            </div>

                        </form>

                        <div id="vehicle-form-feedback"
                             class="admin-form-feedback"
                             role="status"
                             aria-live="polite"
                             hidden>
                        </div>

                    </div>
                </div>

                <aside class="card admin-form-info">
                    <div class="card-body">
                        <p class="eyebrow">FLEET GUIDELINES</p>
                        <h2>Before you begin</h2>

                        <p class="text-muted">
                            All vehicles must have complete
                            specifications and a unique licence plate.
                        </p>

                        <p class="text-muted">
                            Operational status is different from
                            administrative activation and
                            rental-date availability.
                        </p>

                        <p class="text-muted">
                            Existing reservation prices must remain
                            unchanged when daily rates are updated.
                        </p>

                        <span class="status-badge status-neutral">
                            Demo Mode
                        </span>
                    </div>
                </aside>

            </div>

        </div>
    </section>

</main>

<script src="${pageContext.request.contextPath}/assets/js/admin-vehicle-form.js"
        defer></script>

<%@ include file="/WEB-INF/views/shared/footer.jspf" %>
