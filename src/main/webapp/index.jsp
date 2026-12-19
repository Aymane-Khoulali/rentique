<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<jsp:include page="/WEB-INF/views/shared/header.jsp">
    <jsp:param name="pageTitle" value="Rentique | Premium Car Rental" />
</jsp:include>
<%@ include file="/WEB-INF/views/shared/navigation.jspf" %>

<main id="main-content">

    <section class="section">
        <div class="container">

            <p class="eyebrow">THE ART OF DRIVING</p>

            <h1 class="page-title">
                Every journey deserves
                <span style="color: #A38650;">something exceptional.</span>
            </h1>

            <p class="text-muted"
               style="max-width: 620px; font-size: 1.1rem;">
                Discover a refined car rental experience.
                Explore our carefully selected fleet and
                find the perfect vehicle for your next journey.
            </p>

            <div style="display: flex; gap: 16px;
                        flex-wrap: wrap; margin-top: 32px;">

                <a class="btn btn-primary"
                   href="#fleet-preview">
                    Explore Rentique
                </a>

                <a class="btn btn-outline"
                   href="#about">
                    Our Philosophy
                </a>

            </div>

        </div>
    </section>

    <section class="section" id="fleet-preview"
             style="background: #FFFFFF;">

        <div class="container">

            <p class="eyebrow">THE RENTIQUE EXPERIENCE</p>

            <h2 class="section-title">
                Designed for the journey ahead.
            </h2>

            <p class="text-muted"
               style="max-width: 640px;">
                From everyday comfort to premium elegance,
                Rentique brings simplicity and sophistication
                together in one rental experience.
            </p>

            <div class="card"
                 style="margin-top: 32px; max-width: 680px;">

                <div class="card-body">

                    <h3>A smarter way to rent.</h3>

                    <p class="text-muted">
                        Explore vehicles, compare specifications,
                        and choose rental dates through a modern,
                        intuitive interface.
                    </p>

                    <a class="btn btn-outline" href="${pageContext.request.contextPath}/vehicles">
                        Browse the fleet
                    </a>

                </div>

            </div>

        </div>
    </section>

</main>

<%@ include file="/WEB-INF/views/shared/footer.jspf" %>
