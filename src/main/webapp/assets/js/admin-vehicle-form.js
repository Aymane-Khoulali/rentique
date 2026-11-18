/**
 * RENTIQUE — Administrator Vehicle Form Demo
 * Assignment 3: Fleet UI Foundation
 *
 * Presentation-only input validation.
 *
 * Does NOT:
 * - Save vehicles to MySQL
 * - Access Hibernate or Java services
 * - Check licence plate uniqueness
 * - Authenticate or authorize users
 * - Change rental or maintenance statuses
 */

document.addEventListener("DOMContentLoaded", function () {
    "use strict";

    const form = document.getElementById("vehicle-demo-form");
    const feedback = document.getElementById("vehicle-form-feedback");

    if (!form || !feedback) {
        return;
    }

    const fields = {
        brand: form.elements.namedItem("brand"),
        model: form.elements.namedItem("model"),
        licensePlate: form.elements.namedItem("licensePlate"),
        category: form.elements.namedItem("category"),
        fuelType: form.elements.namedItem("fuelType"),
        gearbox: form.elements.namedItem("gearbox"),
        seats: form.elements.namedItem("seats"),
        dailyRate: form.elements.namedItem("dailyRate"),
        mileage: form.elements.namedItem("mileage"),
        status: form.elements.namedItem("status"),
        photoPath: form.elements.namedItem("photoPath")
    };

    function showFeedback(isValid, heading, message) {
        feedback.hidden = false;
        feedback.className = "admin-form-feedback " +
            (isValid ? "is-valid" : "is-invalid");

        const title = document.createElement("strong");
        title.textContent = heading;

        const description = document.createElement("p");
        description.textContent = message;

        feedback.replaceChildren(title, description);
    }

    function clearFeedback() {
        feedback.hidden = true;
        feedback.className = "admin-form-feedback";
        feedback.replaceChildren();
    }

    function validateText(input, label, maximumLength) {
        const value = input.value.trim();

        if (!value) {
            return label + " is required.";
        }

        if (value.length > maximumLength) {
            return label + " must not exceed " +
                maximumLength + " characters.";
        }

        return null;
    }

    function validateInteger(input, label, minimum) {
        const value = input.value.trim();

        if (!/^\d+$/.test(value)) {
            return label + " must be a whole number.";
        }

        const number = Number(value);

        if (!Number.isSafeInteger(number) || number < minimum) {
            return label + " must be at least " + minimum + ".";
        }

        return null;
    }

    function validateDailyRate(input) {
        const value = input.value.trim();

        if (!/^\d+(\.\d{1,2})?$/.test(value)) {
            return "Daily rate must be a nonnegative amount " +
                "with at most two decimal places.";
        }

        const rate = Number(value);

        if (!Number.isFinite(rate) || rate > 99999999.99) {
            return "Daily rate must not exceed 99999999.99 MAD.";
        }

        return null;
    }

    function validateChoice(input, allowedValues, label) {
        if (!allowedValues.includes(input.value)) {
            return "Please select a valid " + label + ".";
        }

        return null;
    }

    function validateVehicle() {
        const checks = [
            validateText(fields.brand, "Brand", 100),
            validateText(fields.model, "Model", 100),
            validateText(fields.licensePlate, "Licence plate", 30),
            validateChoice(
                fields.category,
                ["economy", "suv", "luxury"],
                "vehicle category"
            ),
            validateChoice(
                fields.fuelType,
                ["PETROL", "DIESEL", "HYBRID", "ELECTRIC"],
                "fuel type"
            ),
            validateChoice(
                fields.gearbox,
                ["MANUAL", "AUTOMATIC"],
                "gearbox"
            ),
            validateInteger(fields.seats, "Number of seats", 1),
            validateDailyRate(fields.dailyRate),
            validateInteger(fields.mileage, "Mileage", 0),
            validateChoice(
                fields.status,
                ["AVAILABLE", "RENTED", "MAINTENANCE"],
                "operational status"
            )
        ];

        const photoPath = fields.photoPath.value.trim();

        if (photoPath.length > 500) {
            checks.push("Photo path must not exceed 500 characters.");
        }

        return checks.filter(Boolean);
    }

    form.addEventListener("submit", function (event) {
        event.preventDefault();

        clearFeedback();

        const errors = validateVehicle();

        if (errors.length > 0) {
            showFeedback(
                false,
                "Vehicle information needs correction",
                errors[0]
            );
            return;
        }

        showFeedback(
            true,
            "Vehicle information validated",
            "The sample vehicle information passed frontend " +
            "validation. No vehicle was created or saved. " +
            "Licence plate uniqueness, authorization, and " +
            "business rules will be verified by the shared " +
            "Java backend during integration."
        );
    });

    form.addEventListener("reset", function () {
        clearFeedback();
    });

    form.addEventListener("input", function () {
        if (!feedback.hidden) {
            clearFeedback();
        }
    });

    form.addEventListener("change", function () {
        if (!feedback.hidden) {
            clearFeedback();
        }
    });
});
