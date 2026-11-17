/**
 * RENTIQUE — Vehicle Details Demo
 * Assignment 3: Fleet UI Foundation
 *
 * Client-side rental date validation only.
 *
 * IMPORTANT:
 * - Does not check actual vehicle availability.
 * - Does not contact a reservation service.
 * - Does not calculate rental charges.
 * - Does not create reservations.
 */

document.addEventListener("DOMContentLoaded", function () {
    const form = document.getElementById("rental-date-form");
    const pickupInput = document.getElementById("pickup-date");
    const returnInput = document.getElementById("return-date");
    const availabilityMessage =
        document.getElementById("availability-message");

    if (!form || !pickupInput || !returnInput || !availabilityMessage) {
        return;
    }

    function displayMessage(type, title, description) {
        const badge = document.createElement("span");
        badge.className = "status-badge " + type;
        badge.textContent = title;

        const paragraph = document.createElement("p");
        paragraph.textContent = description;

        availabilityMessage.replaceChildren(badge, paragraph);
    }

    function resetAvailabilityMessage() {
        displayMessage(
            "status-neutral",
            "Availability not checked",
            "Select your rental dates. Live availability " +
            "will be verified through the reservation " +
            "service in a future integration phase."
        );
    }

    function parseLocalDateTime(value) {
        if (!value) {
            return null;
        }

        const date = new Date(value);

        if (Number.isNaN(date.getTime())) {
            return null;
        }

        return date;
    }

    form.addEventListener("submit", function (event) {
        event.preventDefault();

        const pickup = parseLocalDateTime(pickupInput.value);
        const plannedReturn = parseLocalDateTime(returnInput.value);

        if (!pickup || !plannedReturn) {
            displayMessage(
                "status-error",
                "Invalid dates",
                "Please select valid pickup and return dates."
            );
            return;
        }

        if (pickup >= plannedReturn) {
            displayMessage(
                "status-error",
                "Invalid rental period",
                "The return date and time must be after the pickup."
            );
            return;
        }

        displayMessage(
            "status-neutral",
            "Dates validated — availability unknown",
            "Your selected rental period is chronologically valid. " +
            "This demo does not check existing reservations, " +
            "maintenance periods, or real vehicle availability."
        );
    });

    pickupInput.addEventListener("change", resetAvailabilityMessage);
    returnInput.addEventListener("change", resetAvailabilityMessage);

    resetAvailabilityMessage();
});
