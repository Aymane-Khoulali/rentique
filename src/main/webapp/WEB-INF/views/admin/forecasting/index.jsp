<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.List" %>
<%@ page import="ma.uir.awd.metier.service.IForecastMetier.DemoForecast" %>
<%@ page import="ma.uir.awd.metier.service.IForecastMetier.ModelSummary" %>
<%@ page import="ma.uir.awd.metier.service.IForecastMetier.PublishedForecast" %>
<%@ page import="ma.uir.awd.metier.service.ForecastPricingService.Policy" %>
<%@ page import="ma.uir.awd.metier.service.ForecastPricingService.Recommendation" %>
<%@ page import="ma.uir.awd.metier.service.ForecastPricingService.Signal" %>
<%@ page import="ma.uir.awd.metier.service.IForecastMetier.RetrainingStatus" %>
<%@ page import="ma.uir.awd.metier.service.IForecastMetier.RetrainingState" %>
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
                <h2 id="history-heading">${seededHistory ? 'Seeded rental history' : 'Operational rental history'}</h2>
                <% if (Boolean.TRUE.equals(request.getAttribute("seededHistory"))) { %>
                    <p><strong>SYNTHETIC DEMO DATABASE</strong>. Forecasts, evaluation metrics and pricing
                       suggestions below use the generated rental history in this isolated database.</p>
                <% } %>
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
                        <p>${seededHistory ? 'Seeded-data forecasts' : 'Production forecasts'} are pending training and validation.</p>
                    <% } %>
                <% } %>
            </section>

            <section class="card card-body" aria-labelledby="retraining-heading">
                <h2 id="retraining-heading">Retraining</h2>
                <% RetrainingStatus retraining = (RetrainingStatus) request.getAttribute("retrainingStatus");
                   if (retraining == null) { %>
                    <p>Browser retraining is disabled on this deployment. Run the forecasting job from the CLI.</p>
                <% } else { %>
                    <p role="status">
                        <% switch (retraining.state()) {
                            case IDLE: %> No retraining requested since the application started. <% break;
                            case RUNNING: %> Retraining in progress. Reload this page for the outcome. <% break;
                            case INSUFFICIENT_DATA: %> Retraining skipped. No category has sufficient rental history. <% break;
                            case READY: %> Evaluated <%= retraining.evaluated() %> categories.
                                           Published <%= retraining.published() %> model versions. <% break;
                            case FAILED: %> Retraining failed. Check the application logs. <% break;
                        } %>
                        <% if (retraining.updatedAt() != null) { %>
                            <time datetime="<%= retraining.updatedAt() %>"><%= retraining.updatedAt().truncatedTo(
                                    java.time.temporal.ChronoUnit.SECONDS) %></time>
                        <% } %>
                    </p>
                    <% if (retraining.state() != RetrainingState.RUNNING) { %>
                        <form method="post" action="${pageContext.request.contextPath}/admin/forecasting/retrain">
                            <input type="hidden" name="_csrf"
                                   value="<%= html((String) request.getAttribute("forecastCsrfToken")) %>">
                            <button class="btn btn-primary" type="submit">Run retraining</button>
                        </form>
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
                                </tr>
                            </thead>
                            <tbody>
                            <% for (Object row : (List<?>) request.getAttribute("publishedForecasts")) {
                                   PublishedForecast forecast = (PublishedForecast) row;
                            %>
                                <tr>
                                    <td><%= html(forecast.categoryName()) %></td>
                                    <td><time datetime="<%= forecast.weekStart() %>"><%= forecast.weekStart() %></time></td>
                                    <td><%= forecast.rentals() %></td>
                                </tr>
                            <% } %>
                            </tbody>
                        </table>
                    </div>
                </section>
                <section class="card admin-table-card" aria-labelledby="model-heading">
                    <div class="admin-table-heading">
                        <div>
                            <h2 id="model-heading">Model evaluation</h2>
                            <p>MAE and RMSE measure errors in weekly rental starts over the held-out weeks.</p>
                        </div>
                    </div>
                    <div class="admin-table-wrapper" role="region" aria-labelledby="model-heading" tabindex="0">
                        <table class="admin-vehicle-table" aria-labelledby="model-heading">
                            <thead>
                                <tr>
                                    <th scope="col">Category</th>
                                    <th scope="col">Published model</th>
                                    <th scope="col">Evaluation weeks</th>
                                    <th scope="col">Model MAE / RMSE</th>
                                    <th scope="col">Best baseline MAE / RMSE</th>
                                </tr>
                            </thead>
                            <tbody>
                            <% for (Object row : (List<?>) request.getAttribute("publishedModels")) {
                                   ModelSummary model = (ModelSummary) row;
                            %>
                                <tr>
                                    <th scope="row"><%= html(model.categoryName()) %></th>
                                    <td>
                                        <strong><%= html(model.algorithm().replace('_', ' ')) %></strong><br>
                                        <code class="forecast-model-version"><%= html(model.version()) %></code>
                                        Trained <time datetime="<%= model.trainedAt() %>Z"><%= model.trainedAt().toLocalDate() %>
                                            <%= model.trainedAt().toLocalTime().withSecond(0).withNano(0) %></time> UTC
                                    </td>
                                    <td>
                                        Initial training <%= model.trainingStart() %> to <%= model.trainingEnd() %><br>
                                        Holdout <%= model.testStart() %> to <%= model.testEnd() %>
                                    </td>
                                    <td><%= model.mae().toPlainString() %> / <%= model.rmse().toPlainString() %></td>
                                    <td><%= model.baselineMae().toPlainString() %> / <%= model.baselineRmse().toPlainString() %></td>
                                </tr>
                            <% } %>
                            </tbody>
                        </table>
                    </div>
                </section>
            <% } %>

            <section class="card admin-table-card" aria-labelledby="pricing-heading">
                <div class="admin-table-heading">
                    <div>
                        <h2 id="pricing-heading">Forecast-assisted pricing</h2>
                        <% Policy pricing = (Policy) request.getAttribute("pricingPolicy");
                           List<?> suggestions = (List<?>) request.getAttribute("pricingRecommendations");
                           if ("HISTORY_UNAVAILABLE".equals(request.getAttribute("historyStatus"))) { %>
                            <p>Recommendations are unavailable while rental history is unavailable.</p>
                        <% } else if (pricing == null) { %>
                            <p>Pricing recommendation settings need review.</p>
                        <% } else if (suggestions.isEmpty()) { %>
                            <p>Recommendations require a current published forecast for an active category.</p>
                        <% } else { %>
                            <p>Forecasts at least <%= pricing.demandBandPercent() %>% above or below the
                               <%= pricing.referenceWeeks() %>-week average suggest a
                               <%= pricing.adjustmentPercent() %>% increase or decrease.
                               Review each suggestion before changing a daily rate.</p>
                        <% } %>
                    </div>
                </div>
                <% if (suggestions != null && !suggestions.isEmpty()) { %>
                    <div class="admin-table-wrapper" role="region" aria-labelledby="pricing-heading" tabindex="0">
                        <table class="admin-vehicle-table" aria-labelledby="pricing-heading">
                            <thead>
                                <tr>
                                    <th scope="col">Category</th>
                                    <th scope="col">Week starting</th>
                                    <th scope="col">Forecast starts</th>
                                    <th scope="col">Recent weekly average</th>
                                    <th scope="col">Suggested daily rate change</th>
                                    <th scope="col">Reason</th>
                                </tr>
                            </thead>
                            <tbody>
                            <% for (Object row : suggestions) {
                                   Recommendation suggestion = (Recommendation) row;
                                   boolean noReference = suggestion.signal() == Signal.NO_REFERENCE;
                                   int adjustment = suggestion.adjustmentPercent();
                            %>
                                <tr>
                                    <td><%= html(suggestion.categoryName()) %></td>
                                    <td><time datetime="<%= suggestion.weekStart() %>"><%= suggestion.weekStart() %></time></td>
                                    <td><%= suggestion.predictedStarts().toPlainString() %></td>
                                    <td><%= noReference ? "Unavailable" : suggestion.referenceStarts().toPlainString() %></td>
                                    <td><%= noReference ? "Unavailable" : (adjustment > 0 ? "+" : "") + adjustment + "%" %></td>
                                    <td><%= suggestion.signal().reason() %></td>
                                </tr>
                            <% } %>
                            </tbody>
                        </table>
                    </div>
                <% } %>
            </section>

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
