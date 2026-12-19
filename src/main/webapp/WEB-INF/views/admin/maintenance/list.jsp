<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>

<c:set var="notice" value="${maintenanceNotice}"/>
<c:set var="error" value="${maintenanceError}"/>

<jsp:include page="/WEB-INF/views/shared/header.jsp">
    <jsp:param name="pageTitle" value="Maintenance Management | Rentique" />
</jsp:include>

<%@ include file="/WEB-INF/views/shared/navigation.jspf" %>

<main id="main-content">
    <section class="section admin-fleet-section">
        <div class="container">

            <div class="admin-page-heading">
                <div>
                    <p class="eyebrow">FLEET ADMINISTRATION</p>
                    <h1 class="page-title">Maintenance Management</h1>
                    <p class="text-muted">
                        Schedule vehicle maintenance, manage work
                        status and review correction history.
                    </p>
                </div>

                <a class="btn btn-primary"
                   href="${pageContext.request.contextPath}/admin/maintenance?view=form">
                    + Schedule Maintenance
                </a>
            </div>

            <c:choose><c:when test="${not empty notice}">
                <div class="card admin-form-feedback"
                     role="status"
                     style="padding:1rem; margin-bottom:1rem;">
                    <c:out value="${notice}"/>
                </div>
            </c:when></c:choose>

            <c:choose><c:when test="${not empty error}">
                <div class="card admin-form-feedback"
                     role="alert"
                     style="padding:1rem; margin-bottom:1rem;">
                    <strong>Action rejected:</strong>
                    <c:out value="${error}"/>
                </div>
            </c:when></c:choose>

            <div class="admin-summary-grid">

                <div class="card admin-summary-card">
                    <span>Maintenance Records</span>
                    <strong>${fn:length(maintenanceRecords)}</strong>
                    <p>Recent maintenance history</p>
                </div>

                <div class="card admin-summary-card">
                    <span>Planned</span>
                    <strong>${planned}</strong>
                    <p>Scheduled maintenance</p>
                </div>

                <div class="card admin-summary-card">
                    <span>Completed</span>
                    <strong>${completed}</strong>
                    <p>Finished maintenance</p>
                </div>

                <div class="card admin-summary-card">
                    <span>Cancelled</span>
                    <strong>${cancelled}</strong>
                    <p>Cancelled appointments</p>
                </div>

            </div>

            <div class="card admin-table-card">

                <div class="admin-table-heading">
                    <div>
                        <h2>Maintenance Records</h2>
                        <p class="text-muted">
                            Latest 200 maintenance records
                        </p>
                    </div>

                    <span class="status-badge status-neutral">
                        Database Records
                    </span>
                </div>

                <div class="admin-table-wrapper">
                    <table class="admin-vehicle-table">

                        <thead>
                            <tr>
                                <th scope="col">Vehicle</th>
                                <th scope="col">Maintenance</th>
                                <th scope="col">Period</th>
                                <th scope="col">Cost</th>
                                <th scope="col">Status</th>
                                <th scope="col">Actions</th>
                            </tr>
                        </thead>

                        <tbody>

                            <c:choose><c:when test="${empty maintenanceRecords}">
                                <tr>
                                    <td colspan="6">
                                        No maintenance records yet.
                                    </td>
                                </tr>
                            </c:when></c:choose>

                            <c:forEach items="${maintenanceRecords}" var="record">

                                <tr>
                                    <td>
                                        <strong>
                                            <c:out value="${record.vehicle.brand}"/>
                                            <c:out value="${record.vehicle.model}"/>
                                        </strong>
                                        <div class="text-muted">
                                            Vehicle #${record.vehicle.id}
                                        </div>
                                    </td>

                                    <td>
                                        <strong>
                                            <c:out value="${record.type}"/>
                                        </strong>
                                        <div class="text-muted">
                                            Record #${record.id}
                                            · ${record.mileage} km
                                        </div>
                                        <c:choose><c:when test="${not empty record.notes}">
                                            <div class="text-muted">
                                                <c:out value="${record.notes}"/>
                                            </div>
                                        </c:when></c:choose>
                                    </td>

                                    <td>
                                        <div>
                                            <c:out value="${record.startDate}"/>
                                        </div>
                                        <div class="text-muted">
                                            to <c:out value="${record.endDate}"/>
                                        </div>
                                    </td>

                                    <td>
                                        <c:out value="${record.cost}"/> MAD
                                    </td>

                                    <td>
                                        <c:set var="badgeClass" value="${record.status.name() eq 'COMPLETED' ? 'status-success' : record.status.name() eq 'CANCELLED' ? 'status-error' : 'status-neutral'}"/>
                                        <span class="status-badge ${badgeClass}">
                                            <c:out value="${record.status}"/>
                                        </span>
                                    </td>

                                    <td>

                                        <c:choose><c:when test="${record.status.name() eq 'PLANNED'}">

                                            <a class="btn btn-outline"
                                               href="${pageContext.request.contextPath}/admin/maintenance?view=form&amp;id=${record.id}">
                                                Edit
                                            </a>

                                            <form method="post"
                                                  action="${pageContext.request.contextPath}/admin/maintenance"
                                                  style="display:inline-block;">

                                                <input type="hidden" name="_csrf"
                                                       value="<c:out value="${requestScope.navigationCsrfToken}"/>">
                                                <input type="hidden" name="maintenanceId"
                                                       value="${record.id}">
                                                <input type="hidden" name="action"
                                                       value="complete">

                                                <button class="btn btn-outline"
                                                        type="submit">
                                                    Complete
                                                </button>
                                            </form>

                                            <form method="post"
                                                  action="${pageContext.request.contextPath}/admin/maintenance"
                                                  style="display:inline-block;">

                                                <input type="hidden" name="_csrf"
                                                       value="<c:out value="${requestScope.navigationCsrfToken}"/>">
                                                <input type="hidden" name="maintenanceId"
                                                       value="${record.id}">
                                                <input type="hidden" name="action"
                                                       value="cancel">

                                                <button class="btn btn-outline"
                                                        type="submit">
                                                    Cancel
                                                </button>
                                            </form>

                                        </c:when><c:when test="${record.status.name() eq 'COMPLETED' and navigationRole eq 'ADMIN'}">

                                            <details>
                                                <summary class="btn btn-outline">
                                                    Correct Record
                                                </summary>

                                                <form method="post"
                                                      action="${pageContext.request.contextPath}/admin/maintenance"
                                                      style="margin-top:1rem; min-width:220px;">

                                                    <input type="hidden" name="_csrf"
                                                           value="<c:out value="${requestScope.navigationCsrfToken}"/>">
                                                    <input type="hidden" name="action"
                                                           value="correct">
                                                    <input type="hidden" name="maintenanceId"
                                                           value="${record.id}">

                                                    <div class="form-group">
                                                        <label class="form-label">
                                                            Field
                                                        </label>
                                                        <select class="form-control"
                                                                name="fieldName" required>
                                                            <option value="type">Type</option>
                                                            <option value="cost">Cost</option>
                                                            <option value="mileage">Mileage</option>
                                                            <option value="notes">Notes</option>
                                                            <option value="startDate">Start Date</option>
                                                            <option value="endDate">End Date</option>
                                                        </select>
                                                    </div>

                                                    <div class="form-group">
                                                        <label class="form-label">
                                                            Corrected Value
                                                        </label>
                                                        <input class="form-control"
                                                               type="text"
                                                               name="newValue" required>
                                                    </div>

                                                    <div class="form-group">
                                                        <label class="form-label">
                                                            Correction Reason
                                                        </label>
                                                        <textarea class="form-control"
                                                                  name="reason"
                                                                  rows="2"
                                                                  required></textarea>
                                                    </div>

                                                    <button class="btn btn-primary"
                                                            type="submit">
                                                        Record Correction
                                                    </button>
                                                </form>
                                            </details>

                                        </c:when><c:otherwise>
                                            <span class="text-muted">
                                                No actions available
                                            </span>
                                        </c:otherwise></c:choose>
                                    </td>
                                </tr>

                            </c:forEach>

                        </tbody>
                    </table>
                </div>
            </div>

            <div class="card admin-table-card"
                 style="margin-top:2rem;">

                <div class="admin-table-heading">
                    <div>
                        <h2>Correction Audit Trail</h2>
                        <p class="text-muted">
                            Latest 100 approved maintenance corrections
                        </p>
                    </div>
                </div>

                <div class="admin-table-wrapper">
                    <table class="admin-vehicle-table">
                        <thead>
                            <tr>
                                <th scope="col">Maintenance</th>
                                <th scope="col">Field</th>
                                <th scope="col">Previous Value</th>
                                <th scope="col">New Value</th>
                                <th scope="col">Reason</th>
                                <th scope="col">Approved By</th>
                                <th scope="col">Date</th>
                            </tr>
                        </thead>

                        <tbody>
                            <c:choose><c:when test="${empty corrections}">
                                <tr>
                                    <td colspan="7">
                                        No correction audit entries.
                                    </td>
                                </tr>
                            </c:when></c:choose>

                            <c:forEach items="${corrections}" var="correction">
                                <tr>
                                    <td>
                                        #${correction.maintenance.id}
                                    </td>
                                    <td>
                                        <c:out value="${correction.fieldName}"/>
                                    </td>
                                    <td>
                                        <c:out value="${correction.oldValue}"/>
                                    </td>
                                    <td>
                                        <c:out value="${correction.newValue}"/>
                                    </td>
                                    <td>
                                        <c:out value="${correction.reason}"/>
                                    </td>
                                    <td>
                                        <c:out value="${correction.approvedByUser.fullName}"/>
                                    </td>
                                    <td>
                                        <c:out value="${correction.correctedAt}"/>
                                    </td>
                                </tr>
                            </c:forEach>
                        </tbody>
                    </table>
                </div>
            </div>

            <p class="admin-security-note">
                Maintenance corrections are audited with the
                authenticated administrator identity.
                Completed records cannot be edited directly.
            </p>

        </div>
    </section>
</main>

<%@ include file="/WEB-INF/views/shared/footer.jspf" %>
