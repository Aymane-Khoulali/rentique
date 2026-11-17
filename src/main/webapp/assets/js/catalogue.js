
/**
 * Rentique — Demo Vehicle Catalogue Filtering
 *
 * Presentation-only logic for Assignment 3.
 * Uses sample vehicle cards already rendered in the JSP.
 *
 * Real filtering and availability will be integrated
 * with the shared backend in a later development phase.
 */

document.addEventListener("DOMContentLoaded", function () {
    const form = document.getElementById("vehicle-filter-form");
    const grid = document.getElementById("vehicle-grid");
    const countLabel = document.getElementById("vehicle-result-count");
    const emptyMessage = document.getElementById("catalogue-empty");

    if (!form || !grid || !countLabel || !emptyMessage) {
        return;
    }

    const cards = Array.from(grid.querySelectorAll(".vehicle-card"));

    function applyFilters() {
        const category = form.elements["category"].value;
        const fuel = form.elements["fuel"].value;
        const gearbox = form.elements["gearbox"].value;
        const rawMaxPrice = form.elements["maxPrice"].value.trim();

        const maxPrice =
            rawMaxPrice === "" ? Infinity : Number(rawMaxPrice);

        if (Number.isNaN(maxPrice) || maxPrice < 0) {
            form.elements["maxPrice"].setCustomValidity(
                "Enter a valid nonnegative maximum price."
            );
            form.reportValidity();
            return;
        }

        form.elements["maxPrice"].setCustomValidity("");

        let visibleCount = 0;

        cards.forEach(function (card) {
            const cardPrice = Number(card.dataset.price);

            const matchesCategory =
                !category || card.dataset.category === category;

            const matchesFuel =
                !fuel || card.dataset.fuel === fuel;

            const matchesGearbox =
                !gearbox || card.dataset.gearbox === gearbox;

            const matchesPrice = cardPrice <= maxPrice;

            const isVisible =
                matchesCategory &&
                matchesFuel &&
                matchesGearbox &&
                matchesPrice;

            card.hidden = !isVisible;

            if (isVisible) {
                visibleCount++;
            }
        });

        countLabel.textContent =
            visibleCount + (visibleCount === 1
                ? " sample vehicle"
                : " sample vehicles");

        emptyMessage.hidden = visibleCount !== 0;
    }

    form.addEventListener("submit", function (event) {
        event.preventDefault();
        applyFilters();
    });

    form.addEventListener("reset", function () {
        form.elements["maxPrice"].setCustomValidity("");

        // Reset occurs after the event handler.
        // Queue filter updates after the browser restores defaults.
        queueMicrotask(applyFilters);
    });

    form.elements["maxPrice"].addEventListener("input", function () {
        form.elements["maxPrice"].setCustomValidity("");
    });

    applyFilters();
});