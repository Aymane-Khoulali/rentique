<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<jsp:include page="/WEB-INF/views/shared/header.jsp">
    <jsp:param name="pageTitle" value="Explore Our Fleet | Rentique" />
</jsp:include>
<%@ include file="/WEB-INF/views/shared/navigation.jspf" %>

<main id="main-content">

    <section class="section catalogue-intro">
        <div class="container">
            <p class="eyebrow">THE RENTIQUE COLLECTION</p>
            <h1 class="page-title">Find your perfect drive.</h1>
            <p class="text-muted">
                Discover our curated collection of vehicles,
                designed for comfort, elegance, and every journey.
            </p>
            <p class="catalogue-demo-note">
                Live fleet information from Rentique's database.
                Availability depends on your selected rental dates.
            </p>
        </div>
    </section>

    <section class="container catalogue-layout">

        <aside class="card catalogue-filters" aria-label="Vehicle filters">
            <div class="card-body">
                <h2>Refine your search</h2>

                <form id="vehicle-filter-form" method="get" action="${pageContext.request.contextPath}/vehicles">
                    <div class="form-group">
                        <label class="form-label" for="category">Category</label>
                        <select class="form-control" id="category" name="category">
                            <option value="">All categories</option>
<c:forEach items="${catalogueCategories}" var="category">
                            <option value="<c:out value='${fn:toLowerCase(category)}'/>" ${param.category eq fn:toLowerCase(category) ? 'selected' : ''}><c:out value="${category}"/></option>
</c:forEach>
                        </select>
                    </div>

                    <div class="form-group">
                        <label class="form-label" for="fuel">Fuel type</label>
                        <select class="form-control" id="fuel" name="fuel">
                            <option value="">All fuel types</option>
                            <option value="petrol" ${param.fuel eq 'petrol' ? 'selected' : ''}>Petrol</option>
                            <option value="diesel" ${param.fuel eq 'diesel' ? 'selected' : ''}>Diesel</option>
                            <option value="hybrid" ${param.fuel eq 'hybrid' ? 'selected' : ''}>Hybrid</option>
                            <option value="electric" ${param.fuel eq 'electric' ? 'selected' : ''}>Electric</option>
                        </select>
                    </div>

                    <div class="form-group">
                        <label class="form-label" for="gearbox">Gearbox</label>
                        <select class="form-control" id="gearbox" name="gearbox">
                            <option value="">All gearboxes</option>
                            <option value="manual" ${param.gearbox eq 'manual' ? 'selected' : ''}>Manual</option>
                            <option value="automatic" ${param.gearbox eq 'automatic' ? 'selected' : ''}>Automatic</option>
                        </select>
                    </div>

                    <div class="form-group">
                        <label class="form-label" for="max-price">Maximum daily price (MAD)</label>
                        <input class="form-control" type="number"
                               id="max-price" name="maxPrice"
                               min="0" step="0.01" placeholder="Any price" value="<c:out value='${param.maxPrice}'/>">
                    </div>

                    <div class="form-group">
                        <label for="min-price">Minimum daily price (MAD)</label>
                        <input id="min-price" name="minPrice" type="number" min="0" step="0.01" value="<c:out value="${param.minPrice}"/>">
                    </div>
                    <div class="form-group">
                        <label for="search-pickup">Pickup date and time</label>
                        <input id="search-pickup" name="pickupDate" type="datetime-local" value="<c:out value="${param.pickupDate}"/>">
                    </div>
                    <div class="form-group">
                        <label for="search-return">Return date and time</label>
                        <input id="search-return" name="returnDate" type="datetime-local" value="<c:out value="${param.returnDate}"/>">
                    </div>
                    <button class="btn btn-primary" type="submit">
                        Apply filters
                    </button>
                    <a class="btn btn-outline" href="${pageContext.request.contextPath}/vehicles">Clear filters</a>
                </form>
            </div>
        </aside>

        <div class="catalogue-results">
            <div class="catalogue-results-header">
                <div>
                    <h2>Our vehicles</h2>
                    <p class="text-muted" id="vehicle-result-count">
                        ${fn:length(vehicles)} vehicles
                    </p>
                </div>
            </div>

            <div class="vehicle-grid" id="vehicle-grid">
<c:forEach items="${vehicles}" var="vehicle">
                <c:set var="category" value="${vehicle.category.name}"/>
                <c:set var="categoryKey" value="${fn:toLowerCase(category)}"/>
                <c:set var="fuel" value="${fn:toLowerCase(vehicle.fuelType.name())}"/>
                <c:set var="gearbox" value="${fn:toLowerCase(vehicle.gearbox.name())}"/>
                <c:set var="imageClass" value="${fuel eq 'electric' ? 'vehicle-image-electric' :
                        categoryKey eq 'suv' ? 'vehicle-image-suv' :
                        categoryKey eq 'luxury' ? 'vehicle-image-luxury' : 'vehicle-image-economy'}"/>
                <article class="card vehicle-card"
                         data-category="<c:out value='${categoryKey}'/>"
                         data-fuel="${fuel}"
                         data-gearbox="${gearbox}"
                         data-price="${vehicle.dailyRate.toPlainString()}">

                    <div class="vehicle-image ${imageClass}"
                         role="img"
                         aria-label="Vehicle category illustration">
                        <c:choose>
                            <c:when test="${fn:startsWith(vehicle.photoPath, '/assets/images/')}">
                                <img class="catalogue-vehicle-photo" src="<c:out value="${pageContext.request.contextPath}${vehicle.photoPath}"/>" alt="<c:out value="${vehicle.brand} ${vehicle.model}"/>">
                            </c:when>
                            <c:otherwise><span><c:out value="${category}"/></span></c:otherwise>
                        </c:choose>
                    </div>

                    <div class="card-body">
                        <p class="eyebrow"><c:out value="${category}"/></p>

                        <h3><c:out value="${vehicle.brand}"/>
                            <c:out value="${vehicle.model}"/></h3>

                        <p class="vehicle-specs">
                            ${vehicle.fuelType}
                            · ${vehicle.gearbox}
                            · ${vehicle.seats} seats
                        </p>

                        <p class="vehicle-price">
                            <strong>${vehicle.dailyRate.toPlainString()} MAD</strong>
                            / day
                        </p>

                        <p class="text-muted">
                            <span class="status-badge ${vehicle.status.name() eq 'AVAILABLE' ? 'status-success' : vehicle.status.name() eq 'MAINTENANCE' ? 'status-error' : 'status-neutral'}">${vehicle.status}</span>
                        </p>

                        <a class="btn btn-outline"
                           href="${pageContext.request.contextPath}/vehicle?id=${vehicle.id}">
                            View details
                        </a>
                    </div>
                </article>
</c:forEach>
            </div>

            <p class="catalogue-empty" id="catalogue-empty" ${empty vehicles ? '' : 'hidden'}>
                No vehicles match your filters.
                Try adjusting your selection.
            </p>

        </div>
    </section>

</main>



<%@ include file="/WEB-INF/views/shared/footer.jspf" %>
