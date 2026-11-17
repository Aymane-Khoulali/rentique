<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%
    request.setAttribute(
        "pageTitle",
        "Fleet Management | Rentique"
    );
%>

<%@ include file="/WEB-INF/views/shared/header.jspf" %>
<%@ include file="/WEB-INF/views/shared/navigation.jspf" %>

<main id="main-content">

    <section class="section admin-fleet-section">
        <div class="container">

            <div class="admin-page-heading">

                <div>
                    <p class="eyebrow">FLEET ADMINISTRATION</p>

                    <h1 class="page-title">
                        Vehicle Management
                    </h1>

                    <p class="text-muted">
                        Manage vehicle information, operational
                        statuses, and fleet organization.
                    </p>
                </div>

                <a class="btn btn-primary"
                   href="<%= request.getContextPath() %>/admin-vehicle-form-demo.jsp">
                    + Add Vehicle
                </a>

            </div>

            <p class="catalogue-demo-note">
                Demonstration interface — sample fleet data.
                Management actions are not connected to the backend.
            </p>

            <div class="admin-summary-grid">

                <div class="card admin-summary-card">
                    <span>Total vehicles</span>
                    <strong>4</strong>
                    <p>Sample fleet records</p>
                </div>

                <div class="card admin-summary-card">
                    <span>Available status</span>
                    <strong>2</strong>
                    <p>Operational status only</p>
                </div>

                <div class="card admin-summary-card">
                    <span>Rented status</span>
                    <strong>1</strong>
                    <p>Currently marked rented</p>
                </div>

                <div class="card admin-summary-card">
                    <span>Maintenance status</span>
                    <strong>1</strong>
                    <p>Currently marked in maintenance</p>
                </div>

            </div>

            <div class="card admin-table-card">

                <div class="admin-table-heading">
                    <div>
                        <h2>Fleet Overview</h2>
                        <p class="text-muted">
                            Current sample vehicle records
                        </p>
                    </div>

                    <span class="status-badge status-neutral">
                        Demo Data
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

                            <tr>
                                <td>
                                    <strong>Renault Clio</strong>
                                    <span>Petrol · Manual</span>
                                </td>
                                <td>12345-A-6</td>
                                <td>Economy</td>
                                <td>280 MAD</td>
                                <td>
                                    <span class="status-badge status-success">
                                        AVAILABLE
                                    </span>
                                </td>
                                <td>Yes</td>
                                <td>
                                    <span class="admin-demo-action">
                                        Edit (demo)
                                    </span>
                                </td>
                            </tr>

                            <tr>
                                <td>
                                    <strong>Hyundai Tucson</strong>
                                    <span>Diesel · Automatic</span>
                                </td>
                                <td>23456-B-6</td>
                                <td>SUV</td>
                                <td>650 MAD</td>
                                <td>
                                    <span class="status-badge status-neutral">
                                        RENTED
                                    </span>
                                </td>
                                <td>Yes</td>
                                <td>
                                    <span class="admin-demo-action">
                                        Edit (demo)
                                    </span>
                                </td>
                            </tr>

                            <tr>
                                <td>
                                    <strong>Mercedes-Benz E-Class</strong>
                                    <span>Hybrid · Automatic</span>
                                </td>
                                <td>34567-C-6</td>
                                <td>Luxury</td>
                                <td>1,200 MAD</td>
                                <td>
                                    <span class="status-badge status-success">
                                        AVAILABLE
                                    </span>
                                </td>
                                <td>Yes</td>
                                <td>
                                    <span class="admin-demo-action">
                                        Edit (demo)
                                    </span>
                                </td>
                            </tr>

                            <tr>
                                <td>
                                    <strong>Renault Zoe</strong>
                                    <span>Electric · Automatic</span>
                                </td>
                                <td>45678-D-6</td>
                                <td>Economy</td>
                                <td>480 MAD</td>
                                <td>
                                    <span class="status-badge status-error">
                                        MAINTENANCE
                                    </span>
                                </td>
                                <td>Yes</td>
                                <td>
                                    <span class="admin-demo-action">
                                        Edit (demo)
                                    </span>
                                </td>
                            </tr>

                        </tbody>

                    </table>
                </div>

            </div>

            <p class="admin-security-note">
                In the final application, access to fleet management
                will be restricted by the shared authentication and
                authorization system. Vehicle creation and editing
                will be available to authorized ADMIN and AGENT users.
            </p>

        </div>
    </section>

</main>

<%@ include file="/WEB-INF/views/shared/footer.jspf" %>
