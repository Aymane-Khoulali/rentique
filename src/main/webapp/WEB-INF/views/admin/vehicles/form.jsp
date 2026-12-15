<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>

<c:set var="editing" value="${not empty vehicle}"/>
<c:set var="pageHeading" value="${editing ? 'Edit Vehicle' : 'Add Vehicle'}"/>
<c:set var="buttonLabel" value="${editing ? 'Save Changes' : 'Create Vehicle'}"/>
<c:set var="action" value="${editing ? 'update' : 'create'}"/>
<c:set var="selectedCategoryId" value="${editing ? vehicle.category.id : null}"/>

<jsp:include page="/WEB-INF/views/shared/header.jsp">
    <jsp:param name="pageTitle" value="Vehicle Administration | Rentique" />
</jsp:include>

<%@ include file="/WEB-INF/views/shared/navigation.jspf" %>

<main id="main-content">
    <section class="section admin-fleet-section">
        <div class="container">

            <nav class="details-breadcrumb"
                 aria-label="Breadcrumb">
                <a href="${pageContext.request.contextPath}/">
                    Home
                </a>
                <span aria-hidden="true">/</span>
                <a href="${pageContext.request.contextPath}/admin/vehicles">
                    Fleet Management
                </a>
                <span aria-hidden="true">/</span>
                <span aria-current="page">
                    <c:out value="${pageHeading}"/>
                </span>
            </nav>

            <div class="admin-page-heading">
                <div>
                    <p class="eyebrow">FLEET ADMINISTRATION</p>
                    <h1 class="page-title">
                        <c:out value="${pageHeading}"/>
                    </h1>
                    <p class="text-muted">
                        ${editing ? 'Update vehicle specifications and pricing.' : 'Register a new vehicle in the Rentique fleet.'}
                    </p>
                </div>
            </div>

            <div class="admin-form-layout">

                <div class="card admin-form-card">
                    <div class="card-body">

                        <h2>Vehicle Information</h2>

                        <form method="post"
                              action="${pageContext.request.contextPath}/admin/vehicles">

                            <input type="hidden"
                                   name="_csrf"
                                   value="<c:out value="${requestScope.navigationCsrfToken}"/>">

                            <input type="hidden"
                                   name="action"
                                   value="${action}">

                            <c:choose><c:when test="${editing}">
                                <input type="hidden"
                                       name="vehicleId"
                                       value="${vehicle.id}">
                            </c:when></c:choose>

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
                                           value="<c:out value="${editing ? vehicle.brand : ''}"/>"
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
                                           value="<c:out value="${editing ? vehicle.model : ''}"/>"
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
                                           value="<c:out value="${editing ? vehicle.licensePlate : ''}"/>"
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

                                        <c:forEach items="${categories}" var="category">
                                            <option value="${category.id}"
                                                ${category.id eq selectedCategoryId ? 'selected' : ''}>
                                                <c:out value="${category.name}"/>
                                            </option>
                                        </c:forEach>

                                        <c:choose><c:when test="${editing and not hasSelectedCategory}">
                                            <option value="${selectedCategoryId}"
                                                    selected>
                                                <c:out value="${vehicle.category.name}"/>
                                                (Inactive)
                                            </option>
                                        </c:when></c:choose>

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

                                        <c:forEach items="${fuelTypes}" var="fuel">
                                            <option value="${fuel.name()}"
                                                ${editing and vehicle.fuelType eq fuel ? 'selected' : ''}>
                                                ${fuel.name()}
                                            </option>
                                        </c:forEach>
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

                                        <c:forEach items="${gearboxes}" var="gearbox">
                                            <option value="${gearbox.name()}"
                                                ${editing and vehicle.gearbox eq gearbox ? 'selected' : ''}>
                                                ${gearbox.name()}
                                            </option>
                                        </c:forEach>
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
                                           value="${editing ? vehicle.seats : 5}"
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
                                           value="<c:out value="${editing ? vehicle.dailyRate : ''}"/>"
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
                                           value="${editing ? vehicle.mileage : 0}"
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
                                       value="<c:out value="${editing ? vehicle.photoPath : ''}"/>">

                                <p class="admin-field-hint">
                                    Enter a path to an existing vehicle image.
                                    File upload is not enabled.
                                </p>
                            </div>

                            <div class="admin-form-actions">
                                <button class="btn btn-primary"
                                        type="submit"
                                        ${empty categories ? 'disabled' : ''}>
                                    <c:out value="${buttonLabel}"/>
                                </button>

                                <a class="btn btn-outline"
                                   href="${pageContext.request.contextPath}/admin/vehicles">
                                    Back to Fleet
                                </a>
                            </div>

                        </form>

                        <c:choose><c:when test="${empty categories}">
                            <p class="admin-security-note"
                               role="alert">
                                No active categories are available.
                                Create or reactivate a category before
                                saving a vehicle.
                            </p>
                        </c:when></c:choose>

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

                        <c:choose><c:when test="${editing}">
                            <p>
                                <strong>Vehicle ID:</strong>
                                #${vehicle.id}
                            </p>

                            <p>
                                <strong>Operational Status:</strong>
                                <c:out value="${vehicle.status}"/>
                            </p>

                            <p>
                                <strong>Administrative Status:</strong>
                                ${vehicle.active ? 'Active' : 'Inactive'}
                            </p>
                        </c:when></c:choose>

                    </div>
                </aside>

            </div>
        </div>
    </section>
</main>

<%@ include file="/WEB-INF/views/shared/footer.jspf" %>
