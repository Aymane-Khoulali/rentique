<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.List" %>
<%@ page import="java.util.Collections" %>
<%@ page import="ma.uir.awd.entity.Maintenance" %>
<%@ page import="ma.uir.awd.entity.MaintenanceCorrection" %>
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
    List<Maintenance> records =
            (List<Maintenance>) request.getAttribute("maintenanceRecords");

    List<MaintenanceCorrection> corrections =
            (List<MaintenanceCorrection>) request.getAttribute("corrections");

    if (records == null) records = Collections.emptyList();
    if (corrections == null) corrections = Collections.emptyList();

    String context = request.getContextPath();
    String csrf = WebSessionSecurity.csrfToken(request);

    String notice = (String) request.getAttribute("maintenanceNotice");
    String error = (String) request.getAttribute("maintenanceError");

    long planned = records.stream()
            .filter(m -> m.getStatus() == Maintenance.Status.PLANNED)
            .count();

    long completed = records.stream()
            .filter(m -> m.getStatus() == Maintenance.Status.COMPLETED)
            .count();

    long cancelled = records.stream()
            .filter(m -> m.getStatus() == Maintenance.Status.CANCELLED)
            .count();
%>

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
                   href="<%= escapeHtml(context) %>/admin/maintenance?view=form">
                    + Schedule Maintenance
                </a>
            </div>

            <% if (notice != null) { %>
                <div class="card admin-form-feedback"
                     role="status"
                     style="padding:1rem; margin-bottom:1rem;">
                    <%= escapeHtml(notice) %>
                </div>
            <% } %>

            <% if (error != null) { %>
                <div class="card admin-form-feedback"
                     role="alert"
                     style="padding:1rem; margin-bottom:1rem;">
                    <strong>Action rejected:</strong>
                    <%= escapeHtml(error) %>
                </div>
            <% } %>

            <div class="admin-summary-grid">

                <div class="card admin-summary-card">
                    <span>Maintenance Records</span>
                    <strong><%= records.size() %></strong>
                    <p>Recent maintenance history</p>
                </div>

                <div class="card admin-summary-card">
                    <span>Planned</span>
                    <strong><%= planned %></strong>
                    <p>Scheduled maintenance</p>
                </div>

                <div class="card admin-summary-card">
                    <span>Completed</span>
                    <strong><%= completed %></strong>
                    <p>Finished maintenance</p>
                </div>

                <div class="card admin-summary-card">
                    <span>Cancelled</span>
                    <strong><%= cancelled %></strong>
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

                            <% if (records.isEmpty()) { %>
                                <tr>
                                    <td colspan="6">
                                        No maintenance records yet.
                                    </td>
                                </tr>
                            <% } %>

                            <% for (Maintenance record : records) { %>

                                <tr>
                                    <td>
                                        <strong>
                                            <%= escapeHtml(record.getVehicle().getBrand()) %>
                                            <%= escapeHtml(record.getVehicle().getModel()) %>
                                        </strong>
                                        <div class="text-muted">
                                            Vehicle #<%= record.getVehicle().getId() %>
                                        </div>
                                    </td>

                                    <td>
                                        <strong>
                                            <%= escapeHtml(record.getType()) %>
                                        </strong>
                                        <div class="text-muted">
                                            Record #<%= record.getId() %>
                                            · <%= record.getMileage() %> km
                                        </div>
                                        <% if (record.getNotes() != null) { %>
                                            <div class="text-muted">
                                                <%= escapeHtml(record.getNotes()) %>
                                            </div>
                                        <% } %>
                                    </td>

                                    <td>
                                        <div>
                                            <%= escapeHtml(record.getStartDate()) %>
                                        </div>
                                        <div class="text-muted">
                                            to <%= escapeHtml(record.getEndDate()) %>
                                        </div>
                                    </td>

                                    <td>
                                        <%= escapeHtml(record.getCost()) %> MAD
                                    </td>

                                    <td>
                                        <%
                                            String badgeClass =
                                                record.getStatus() == Maintenance.Status.COMPLETED
                                                    ? "status-success"
                                                    : record.getStatus() == Maintenance.Status.CANCELLED
                                                        ? "status-error"
                                                        : "status-neutral";
                                        %>
                                        <span class="status-badge <%= badgeClass %>">
                                            <%= escapeHtml(record.getStatus()) %>
                                        </span>
                                    </td>

                                    <td>

                                        <% if (record.getStatus() == Maintenance.Status.PLANNED) { %>

                                            <a class="btn btn-outline"
                                               href="<%= escapeHtml(context) %>/admin/maintenance?view=form&amp;id=<%= record.getId() %>">
                                                Edit
                                            </a>

                                            <form method="post"
                                                  action="<%= escapeHtml(context) %>/admin/maintenance"
                                                  style="display:inline-block;">

                                                <input type="hidden" name="_csrf"
                                                       value="<%= escapeHtml(csrf) %>">
                                                <input type="hidden" name="maintenanceId"
                                                       value="<%= record.getId() %>">
                                                <input type="hidden" name="action"
                                                       value="complete">

                                                <button class="btn btn-outline"
                                                        type="submit">
                                                    Complete
                                                </button>
                                            </form>

                                            <form method="post"
                                                  action="<%= escapeHtml(context) %>/admin/maintenance"
                                                  style="display:inline-block;">

                                                <input type="hidden" name="_csrf"
                                                       value="<%= escapeHtml(csrf) %>">
                                                <input type="hidden" name="maintenanceId"
                                                       value="<%= record.getId() %>">
                                                <input type="hidden" name="action"
                                                       value="cancel">

                                                <button class="btn btn-outline"
                                                        type="submit">
                                                    Cancel
                                                </button>
                                            </form>

                                        <% } else if (record.getStatus() == Maintenance.Status.COMPLETED) { %>

                                            <details>
                                                <summary class="btn btn-outline">
                                                    Correct Record
                                                </summary>

                                                <form method="post"
                                                      action="<%= escapeHtml(context) %>/admin/maintenance"
                                                      style="margin-top:1rem; min-width:220px;">

                                                    <input type="hidden" name="_csrf"
                                                           value="<%= escapeHtml(csrf) %>">
                                                    <input type="hidden" name="action"
                                                           value="correct">
                                                    <input type="hidden" name="maintenanceId"
                                                           value="<%= record.getId() %>">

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

                                        <% } else { %>
                                            <span class="text-muted">
                                                No actions available
                                            </span>
                                        <% } %>
                                    </td>
                                </tr>

                            <% } %>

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
                            <% if (corrections.isEmpty()) { %>
                                <tr>
                                    <td colspan="7">
                                        No correction audit entries.
                                    </td>
                                </tr>
                            <% } %>

                            <% for (MaintenanceCorrection correction : corrections) { %>
                                <tr>
                                    <td>
                                        #<%= correction.getMaintenance().getId() %>
                                    </td>
                                    <td>
                                        <%= escapeHtml(correction.getFieldName()) %>
                                    </td>
                                    <td>
                                        <%= escapeHtml(correction.getOldValue()) %>
                                    </td>
                                    <td>
                                        <%= escapeHtml(correction.getNewValue()) %>
                                    </td>
                                    <td>
                                        <%= escapeHtml(correction.getReason()) %>
                                    </td>
                                    <td>
                                        <%= escapeHtml(correction.getApprovedByUser().getFullName()) %>
                                    </td>
                                    <td>
                                        <%= escapeHtml(correction.getCorrectedAt()) %>
                                    </td>
                                </tr>
                            <% } %>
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
