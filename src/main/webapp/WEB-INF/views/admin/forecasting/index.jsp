<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.List" %>
<%@ page import="ma.uir.awd.web.servlet.AdminForecastingServlet.DemoForecast" %>
<%@ page import="ma.uir.awd.dao.PublishedDemandForecastDao.Published" %>
<%@ include file="../admin-values.jspf" %>
<jsp:include page="/WEB-INF/views/shared/header.jsp">
    <jsp:param name="pageTitle" value="Demand Forecasting | Rentique" />
</jsp:include>
<%@ include file="/WEB-INF/views/shared/navigation.jspf" %>

<main id="main-content" class="section admin-fleet-section">
    <div class="container">
        <div class="admin-page-heading">
            <div>
                <h1 class="page-title">Demand Forecasting</h1>
                <p class="text-muted">Four-week outlook for fulfilled rental starts by vehicle category.</p>
            </div>
        </div>

        <div class="forecasting-panels">
            <section class="card card-body" aria-labelledby="history-heading">
                <h2 id="history-heading">Operational rental history</h2>
                <p><strong>${historyStatus}</strong></p>
                <% if ("HISTORY_UNAVAILABLE".equals(request.getAttribute("historyStatus"))) { %>
                    <p>Rental history is temporarily unavailable.</p>
                <% } else { %>
                    <p>${historyRentals} recorded rental starts through the week beginning
                       ${lastCompleteWeek}. ${eligibleCategories} categories eligible for training.</p>
                    <p>Training requires at least ${minimumWeeks} complete weeks and
                       ${minimumRentals} fulfilled rental starts per category.
                       The first observed week is excluded from eligibility.</p>
                    <% if ("ELIGIBLE".equals(request.getAttribute("historyStatus"))) { %>
                        <p>Production forecasts are pending training and validation.</p>
                    <% } %>
                <% } %>
            </section>

            <% if ("READY".equals(request.getAttribute("historyStatus"))) { %>
                <section class="card admin-table-card" aria-labelledby="published-heading">
                    <div class="admin-table-heading">
                        <h2 id="published-heading">Published rental forecasts</h2>
                    </div>
                    <div class="admin-table-wrapper" role="region" aria-labelledby="published-heading" tabindex="0">
                        <table class="admin-vehicle-table" aria-labelledby="published-heading">
                            <thead>
                                <tr>
                                    <th scope="col">Category</th>
                                    <th scope="col">Week starting</th>
                                    <th scope="col">Expected rental starts</th>
                                    <th scope="col">Model</th>
                                </tr>
                            </thead>
                            <tbody>
                            <% for (Object row : (List<?>) request.getAttribute("publishedForecasts")) {
                                   Published forecast = (Published) row;
                            %>
                                <tr>
                                    <td><%= html(forecast.categoryName()) %></td>
                                    <td><time datetime="<%= forecast.weekStart() %>"><%= forecast.weekStart() %></time></td>
                                    <td><%= forecast.rentals() %></td>
                                    <td><%= html(forecast.algorithm()) %></td>
                                </tr>
                            <% } %>
                            </tbody>
                        </table>
                    </div>
                </section>
            <% } %>

            <section class="card admin-table-card" aria-labelledby="demo-heading">
                <div class="admin-table-heading">
                    <div>
                        <h2 id="demo-heading">Synthetic forecast demo</h2>
                        <p>Fixed SYNTHETIC_DEMO snapshot starting December 14, 2026.
                           Predictions use generated rental history for three demo categories.</p>
                    </div>
                </div>
                <div class="admin-table-wrapper" role="region" aria-labelledby="demo-heading" tabindex="0">
                    <table class="admin-vehicle-table" aria-labelledby="demo-heading">
                        <thead>
                            <tr>
                                <th scope="col">Demo category</th>
                                <th scope="col">Week starting</th>
                                <th scope="col">Seasonal-naive rental starts</th>
                                <th scope="col">Ridge rental starts</th>
                            </tr>
                        </thead>
                        <tbody>
                        <% for (Object row : (List<?>) request.getAttribute("demoForecasts")) {
                               DemoForecast forecast = (DemoForecast) row;
                        %>
                            <tr>
                                <td><%= forecast.category() %></td>
                                <td><time datetime="<%= forecast.weekStart() %>"><%= forecast.weekStart() %></time></td>
                                <td><%= forecast.seasonalNaive() %></td>
                                <td><%= forecast.ridge() %></td>
                            </tr>
                        <% } %>
                        </tbody>
                    </table>
                </div>
            </section>
        </div>
    </div>
</main>
<%@ include file="/WEB-INF/views/shared/footer.jspf" %>
