<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>

<c:set var="notice" value="${vehicleNotice}"/>
<c:set var="error" value="${vehicleError}"/>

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
                   href="${pageContext.request.contextPath}/admin/vehicles?view=form">
                    + Add Vehicle
                </a>
            </div>

            <c:choose><c:when test="${not empty notice}">
                <div class="card admin-form-feedback"
                     role="status" style="padding: 1rem; margin-bottom: 1rem;">
                    <c:out value="${notice}"/>
                </div>
            </c:when></c:choose>

            <c:choose><c:when test="${not empty error}">
                <div class="card admin-form-feedback"
                     role="alert" style="padding: 1rem; margin-bottom: 1rem;">
                    <strong>Action rejected:</strong>
                    <c:out value="${error}"/>
                </div>
            </c:when></c:choose>

            <div class="admin-summary-grid">

                <div class="card admin-summary-card">
                    <span>Total vehicles</span>
                    <strong><c:out value="${vehicleCount}"/></strong>
                    <p>Vehicles in the current listing</p>
                </div>

                <div class="card admin-summary-card">
                    <span>Available</span>
                    <strong><c:out value="${availableCount}"/></strong>
                    <p>Active, operationally available vehicles</p>
                </div>

                <div class="card admin-summary-card">
                    <span>Rented</span>
                    <strong><c:out value="${rentedCount}"/></strong>
                    <p>Vehicles marked as rented</p>
                </div>

                <div class="card admin-summary-card">
                    <span>Maintenance</span>
                    <strong><c:out value="${maintenanceCount}"/></strong>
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
                            <c:choose><c:when test="${empty vehicles}">
                                <tr>
                                    <td colspan="7">
                                        No vehicles found.
                                        Create your first vehicle to get started.
                                    </td>
                                </tr>
                            </c:when></c:choose>

                            <c:forEach items="${vehicles}" var="vehicle">
                                <tr>
                                    <td>
                                        <strong>
                                            <c:out value="${vehicle.brand}"/>
                                            <c:out value="${vehicle.model}"/>
                                        </strong>
                                        <div class="text-muted">
                                            <c:out value="${vehicle.fuelType}"/>
                                            ·
                                            <c:out value="${vehicle.gearbox}"/>
                                        </div>
                                    </td>

                                    <td>
                                        <c:out value="${vehicle.licensePlate}"/>
                                    </td>

                                    <td>
                                        <c:out value="${vehicle.category.name}"/>
                                    </td>

                                    <td>
                                        <c:out value="${vehicle.dailyRate}"/> MAD
                                    </td>

                                    <td>
                                        <c:set var="statusClass" value="${vehicle.status.name() eq 'AVAILABLE' ? 'status-success' : vehicle.status.name() eq 'MAINTENANCE' ? 'status-error' : 'status-neutral'}"/>
                                        <span class="status-badge ${statusClass}">
                                            <c:out value="${vehicle.status}"/>
                                        </span>
                                    </td>

                                    <td>
                                        <c:choose><c:when test="${vehicle.active}">
                                            <span class="status-badge status-success">
                                                Active
                                            </span>
                                        </c:when><c:otherwise>
                                            <span class="status-badge status-neutral">
                                                Inactive
                                            </span>
                                        </c:otherwise></c:choose>
                                    </td>

                                    <td>
                                        <a class="btn btn-outline"
                                           href="${pageContext.request.contextPath}/admin/vehicles?view=form&amp;id=${vehicle.id}">
                                            Edit
                                        </a>

                                        <form method="post"
                                              action="${pageContext.request.contextPath}/admin/vehicles"
                                              style="display:inline-block; margin-top:0.5rem;">

                                            <input type="hidden"
                                                   name="_csrf"
                                                   value="<c:out value="${requestScope.navigationCsrfToken}"/>">

                                            <input type="hidden"
                                                   name="vehicleId"
                                                   value="${vehicle.id}">

                                            <input type="hidden"
                                                   name="action"
                                                   value="${vehicle.active ? 'deactivate' : 'reactivate'}">

                                            <button type="submit"
                                                    class="btn btn-outline">
                                                ${vehicle.active ? 'Deactivate' : 'Reactivate'}
                                            </button>
                                        </form>
                                    </td>
                                </tr>
                            </c:forEach>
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
