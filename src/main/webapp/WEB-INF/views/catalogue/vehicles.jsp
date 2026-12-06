<%@ page import="java.util.List,java.util.Set,java.util.LinkedHashSet,java.util.Locale,ma.uir.awd.entity.Vehicle" %>
<%!
private static String html(String input) {
    if (input == null) return "";
    return input.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;");
}
%>
<%
List<Vehicle> vehicles =
        (List<Vehicle>) request.getAttribute("vehicles");
if (vehicles == null) {
    vehicles = java.util.Collections.emptyList();
}
%>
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
                Live fleet information from Rentique's database.
                Availability depends on your selected rental dates.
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
<%
Set<String> categories = new LinkedHashSet<>();
for (Vehicle vehicle : vehicles) {
    categories.add(vehicle.getCategory().getName());
}
for (String category : categories) {
    String value = category.toLowerCase(Locale.ROOT);
%>
                            <option value="<%= html(value) %>"><%= html(category) %></option>
<% } %>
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
                        <%= vehicles.size() %> vehicles
                    </p>
                </div>
            </div>

            <div class="vehicle-grid" id="vehicle-grid">
<%
for (Vehicle vehicle : vehicles) {
    String category = vehicle.getCategory().getName();
    String categoryKey = category.toLowerCase(Locale.ROOT);
    String fuel = vehicle.getFuelType().name()
            .toLowerCase(Locale.ROOT);
    String gearbox = vehicle.getGearbox().name()
            .toLowerCase(Locale.ROOT);
    String imageClass = "vehicle-image-economy";

    if (fuel.equals("electric")) {
        imageClass = "vehicle-image-electric";
    } else if (categoryKey.equals("suv")) {
        imageClass = "vehicle-image-suv";
    } else if (categoryKey.equals("luxury")) {
        imageClass = "vehicle-image-luxury";
    }
%>
                <article class="card vehicle-card"
                         data-category="<%= html(categoryKey) %>"
                         data-fuel="<%= html(fuel) %>"
                         data-gearbox="<%= html(gearbox) %>"
                         data-price="<%= vehicle.getDailyRate().toPlainString() %>">

                    <div class="vehicle-image <%= imageClass %>"
                         role="img"
                         aria-label="Vehicle category illustration">
                        <span><%= html(category) %></span>
                    </div>

                    <div class="card-body">
                        <p class="eyebrow"><%= html(category) %></p>

                        <h3><%= html(vehicle.getBrand()) %>
                            <%= html(vehicle.getModel()) %></h3>

                        <p class="vehicle-specs">
                            <%= html(vehicle.getFuelType().name()) %>
                            · <%= html(vehicle.getGearbox().name()) %>
                            · <%= vehicle.getSeats() %> seats
                        </p>

                        <p class="vehicle-price">
                            <strong><%= vehicle.getDailyRate().toPlainString() %> MAD</strong>
                            / day
                        </p>

                        <p class="text-muted">
                            Status: <%= html(vehicle.getStatus().name()) %>
                        </p>

                        <a class="btn btn-outline"
                           href="<%= request.getContextPath() %>/vehicle?id=<%= vehicle.getId() %>">
                            View details
                        </a>
                    </div>
                </article>
<% } %>
            </div>

            <p class="catalogue-empty" id="catalogue-empty" hidden>
                No vehicles match your filters.
                Try adjusting your selection.
            </p>

        </div>
    </section>

</main>

<script src="${pageContext.request.contextPath}/assets/js/catalogue.js" defer></script>

<%@ include file="/WEB-INF/views/shared/footer.jspf" %>
