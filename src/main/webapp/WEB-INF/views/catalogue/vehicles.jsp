<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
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
                Demo catalogue — sample vehicles and prices.
                Live availability is not connected yet.
            </p>
        </div>
    </section>

    <section class="container catalogue-layout">

        <aside class="card catalogue-filters" aria-label="Vehicle filters">
            <div class="card-body">
                <h2>Refine your search</h2>

                <form id="vehicle-filter-form">
                    <div class="form-group">
                        <label class="form-label" for="category">Category</label>
                        <select class="form-control" id="category" name="category">
                            <option value="">All categories</option>
                            <option value="economy">Economy</option>
                            <option value="suv">SUV</option>
                            <option value="luxury">Luxury</option>
                        </select>
                    </div>

                    <div class="form-group">
                        <label class="form-label" for="fuel">Fuel type</label>
                        <select class="form-control" id="fuel" name="fuel">
                            <option value="">All fuel types</option>
                            <option value="petrol">Petrol</option>
                            <option value="diesel">Diesel</option>
                            <option value="hybrid">Hybrid</option>
                            <option value="electric">Electric</option>
                        </select>
                    </div>

                    <div class="form-group">
                        <label class="form-label" for="gearbox">Gearbox</label>
                        <select class="form-control" id="gearbox" name="gearbox">
                            <option value="">All gearboxes</option>
                            <option value="manual">Manual</option>
                            <option value="automatic">Automatic</option>
                        </select>
                    </div>

                    <div class="form-group">
                        <label class="form-label" for="max-price">Maximum daily price (MAD)</label>
                        <input class="form-control" type="number"
                               id="max-price" name="maxPrice"
                               min="0" step="50" placeholder="Any price">
                    </div>

                    <button class="btn btn-primary" type="submit">
                        Apply filters
                    </button>
                    <button class="btn btn-outline" type="reset">
                        Clear filters
                    </button>
                </form>
            </div>
        </aside>

        <div class="catalogue-results">
            <div class="catalogue-results-header">
                <div>
                    <h2>Our vehicles</h2>
                    <p class="text-muted" id="vehicle-result-count">
                        4 sample vehicles
                    </p>
                </div>
            </div>

            <div class="vehicle-grid" id="vehicle-grid">

                <article class="card vehicle-card"
                         data-category="economy"
                         data-fuel="petrol"
                         data-gearbox="manual"
                         data-price="280">
                    <div class="vehicle-image vehicle-image-economy"
                         role="img"
                         aria-label="Illustrative economy vehicle placeholder">
                        <span>ECONOMY</span>
                    </div>
                    <div class="card-body">
                        <p class="eyebrow">ECONOMY</p>
                        <h3>Renault Clio</h3>
                        <p class="vehicle-specs">Petrol · Manual · 5 seats</p>
                        <p class="vehicle-price"><strong>280 MAD</strong> / day</p>
                        <a class="btn btn-outline"
                           href="${pageContext.request.contextPath}/vehicle-details-demo.jsp">
                            View details (demo)
                        </a>
                    </div>
                </article>

                <article class="card vehicle-card"
                         data-category="suv"
                         data-fuel="diesel"
                         data-gearbox="automatic"
                         data-price="650">
                    <div class="vehicle-image vehicle-image-suv"
                         role="img"
                         aria-label="Illustrative SUV vehicle placeholder">
                        <span>SUV</span>
                    </div>
                    <div class="card-body">
                        <p class="eyebrow">SUV</p>
                        <h3>Hyundai Tucson</h3>
                        <p class="vehicle-specs">Diesel · Automatic · 5 seats</p>
                        <p class="vehicle-price"><strong>650 MAD</strong> / day</p>
                        <a class="btn btn-outline"
                           href="${pageContext.request.contextPath}/vehicle-details-demo.jsp">
                            View details (demo)
                        </a>
                    </div>
                </article>

                <article class="card vehicle-card"
                         data-category="luxury"
                         data-fuel="hybrid"
                         data-gearbox="automatic"
                         data-price="1200">
                    <div class="vehicle-image vehicle-image-luxury"
                         role="img"
                         aria-label="Illustrative luxury vehicle placeholder">
                        <span>LUXURY</span>
                    </div>
                    <div class="card-body">
                        <p class="eyebrow">LUXURY</p>
                        <h3>Mercedes-Benz E-Class</h3>
                        <p class="vehicle-specs">Hybrid · Automatic · 5 seats</p>
                        <p class="vehicle-price"><strong>1,200 MAD</strong> / day</p>
                        <a class="btn btn-outline"
                           href="${pageContext.request.contextPath}/vehicle-details-demo.jsp">
                            View details (demo)
                        </a>
                    </div>
                </article>

                <article class="card vehicle-card"
                         data-category="economy"
                         data-fuel="electric"
                         data-gearbox="automatic"
                         data-price="480">
                    <div class="vehicle-image vehicle-image-electric"
                         role="img"
                         aria-label="Illustrative electric vehicle placeholder">
                        <span>ELECTRIC</span>
                    </div>
                    <div class="card-body">
                        <p class="eyebrow">ELECTRIC</p>
                        <h3>Renault Zoe</h3>
                        <p class="vehicle-specs">Electric · Automatic · 5 seats</p>
                        <p class="vehicle-price"><strong>480 MAD</strong> / day</p>
                        <a class="btn btn-outline"
                           href="${pageContext.request.contextPath}/vehicle-details-demo.jsp">
                            View details (demo)
                        </a>
                    </div>
                </article>

            </div>

            <p class="catalogue-empty" id="catalogue-empty" hidden>
                No sample vehicles match your filters.
                Try adjusting your selection.
            </p>

        </div>
    </section>

</main>

<script src="${pageContext.request.contextPath}/assets/js/catalogue.js" defer></script>

<%@ include file="/WEB-INF/views/shared/footer.jspf" %>
