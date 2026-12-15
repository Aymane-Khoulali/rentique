<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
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
                <c:if test="${seededHistory}">
                    <p><strong>SYNTHETIC DEMO DATABASE</strong>. Forecasts, evaluation metrics and pricing
                       suggestions below use the generated rental history in this isolated database.</p>
                </c:if>
                <p><strong>${historyStatus}</strong></p>
                <c:choose>
                <c:when test="${historyStatus eq 'HISTORY_UNAVAILABLE'}">
                    <p>Rental history is temporarily unavailable.</p>
                </c:when>
                <c:otherwise>
                    <p>${historyRentals} recorded rental starts through the week beginning
                       ${lastCompleteWeek}. ${eligibleCategories} categories eligible for training.</p>
                    <p>Training requires at least ${minimumWeeks} complete weeks and
                       ${minimumRentals} fulfilled rental starts per category.
                       The first observed week is excluded from eligibility.</p>
                    <c:if test="${historyStatus eq 'ELIGIBLE'}">
                        <p>${seededHistory ? 'Seeded-data forecasts' : 'Production forecasts'} are pending training and validation.</p>
                    </c:if>
                </c:otherwise>
                </c:choose>
            </section>

            <section class="card card-body" aria-labelledby="retraining-heading">
                <h2 id="retraining-heading">Retraining</h2>
                <c:choose>
                <c:when test="${empty retrainingStatus}">
                    <p>Browser retraining is disabled on this deployment. Run the forecasting job from the CLI.</p>
                </c:when>
                <c:otherwise>
                    <c:set var="retrainingState" value="${retrainingStatus.state().name()}"/>
                    <p role="status">
                        <c:choose>
                            <c:when test="${retrainingState eq 'IDLE'}">No retraining requested since the application started.</c:when>
                            <c:when test="${retrainingState eq 'RUNNING'}">Retraining in progress. Reload this page for the outcome.</c:when>
                            <c:when test="${retrainingState eq 'INSUFFICIENT_DATA'}">Retraining skipped. No category has sufficient rental history.</c:when>
                            <c:when test="${retrainingState eq 'READY'}">
                                Evaluated <c:out value="${retrainingStatus.evaluated()}"/> categories.
                                Published <c:out value="${retrainingStatus.published()}"/> model versions.
                            </c:when>
                            <c:when test="${retrainingState eq 'FAILED'}">Retraining failed. Check the application logs.</c:when>
                        </c:choose>
                        <c:if test="${not empty retrainingStatus.updatedAt()}">
                            <time datetime="<c:out value='${retrainingStatus.updatedAt()}'/>"><c:out value="${retrainingStatus.updatedAt()}"/></time>
                        </c:if>
                    </p>
                    <c:if test="${retrainingState ne 'RUNNING'}">
                        <form method="post" action="${pageContext.request.contextPath}/admin/forecasting/retrain">
                            <input type="hidden" name="_csrf" value="<c:out value='${forecastCsrfToken}'/>">
                            <button class="btn btn-primary" type="submit">Run retraining</button>
                        </form>
                    </c:if>
                </c:otherwise>
                </c:choose>
            </section>

            <c:if test="${historyStatus eq 'READY'}">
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
                            <c:forEach items="${publishedForecasts}" var="forecast">
                                <tr>
                                    <td><c:out value="${forecast.categoryName()}"/></td>
                                    <td><time datetime="${forecast.weekStart()}">${forecast.weekStart()}</time></td>
                                    <td>${forecast.rentals()}</td>
                                </tr>
                            </c:forEach>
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
                            <c:forEach items="${publishedModels}" var="model">
                                <tr>
                                    <th scope="row"><c:out value="${model.categoryName()}"/></th>
                                    <td>
                                        <strong><c:out value="${fn:replace(model.algorithm(), '_', ' ')}"/></strong><br>
                                        <code class="forecast-model-version"><c:out value="${model.version()}"/></code>
                                        Trained <time datetime="${model.trainedAt()}Z">${model.trainedAt().toLocalDate()}
                                            ${model.trainedAt().toLocalTime().withSecond(0).withNano(0)}</time> UTC
                                    </td>
                                    <td>
                                        Initial training ${model.trainingStart()} to ${model.trainingEnd()}<br>
                                        Holdout ${model.testStart()} to ${model.testEnd()}
                                    </td>
                                    <td>${model.mae().toPlainString()} / ${model.rmse().toPlainString()}</td>
                                    <td>${model.baselineMae().toPlainString()} / ${model.baselineRmse().toPlainString()}</td>
                                </tr>
                            </c:forEach>
                            </tbody>
                        </table>
                    </div>
                </section>
            </c:if>

            <section class="card admin-table-card" aria-labelledby="pricing-heading">
                <div class="admin-table-heading">
                    <div>
                        <h2 id="pricing-heading">Forecast-assisted pricing</h2>
                        <c:choose>
                            <c:when test="${historyStatus eq 'HISTORY_UNAVAILABLE'}">
                                <p>Recommendations are unavailable while rental history is unavailable.</p>
                            </c:when>
                            <c:when test="${empty pricingPolicy}">
                                <p>Pricing recommendation settings need review.</p>
                            </c:when>
                            <c:when test="${empty pricingRecommendations}">
                                <p>Recommendations require a current published forecast for an active category.</p>
                            </c:when>
                            <c:otherwise>
                                <p>Forecasts at least ${pricingPolicy.demandBandPercent()}% above or below the
                                   ${pricingPolicy.referenceWeeks()}-week average suggest a
                                   ${pricingPolicy.adjustmentPercent()}% increase or decrease.
                                   Review each suggestion before changing a daily rate.</p>
                            </c:otherwise>
                        </c:choose>
                    </div>
                </div>
                <c:if test="${not empty pricingRecommendations}">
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
                            <c:forEach items="${pricingRecommendations}" var="suggestion">
                                <c:set var="adjustment" value="${suggestion.adjustmentPercent()}"/>
                                <tr>
                                    <td><c:out value="${suggestion.categoryName()}"/></td>
                                    <td><time datetime="${suggestion.weekStart()}">${suggestion.weekStart()}</time></td>
                                    <td>${suggestion.predictedStarts().toPlainString()}</td>
                                    <c:choose>
                                        <c:when test="${empty suggestion.referenceStarts()}">
                                            <td>Unavailable</td>
                                            <td>Unavailable</td>
                                        </c:when>
                                        <c:otherwise>
                                            <td>${suggestion.referenceStarts().toPlainString()}</td>
                                            <td>${adjustment gt 0 ? '+' : ''}${adjustment}%</td>
                                        </c:otherwise>
                                    </c:choose>
                                    <td><c:out value="${suggestion.signal().reason()}"/></td>
                                </tr>
                            </c:forEach>
                            </tbody>
                        </table>
                    </div>
                </c:if>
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
                        <c:forEach items="${demoForecasts}" var="forecast">
                            <tr>
                                <td><c:out value="${forecast.category()}"/></td>
                                <td><time datetime="${forecast.weekStart()}">${forecast.weekStart()}</time></td>
                                <td>${forecast.seasonalNaive()}</td>
                                <td>${forecast.ridge()}</td>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </table>
                </div>
            </section>
        </div>
    </div>
</main>
<%@ include file="/WEB-INF/views/shared/footer.jspf" %>
