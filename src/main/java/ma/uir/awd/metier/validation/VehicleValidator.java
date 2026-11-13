package ma.uir.awd.metier.validation;

import java.math.BigDecimal;
import java.util.Set;

public final class VehicleValidator {

    private static final Set<String> FUEL_TYPES =
            Set.of("PETROL", "DIESEL", "HYBRID", "ELECTRIC");

    private static final Set<String> GEARBOX_TYPES =
            Set.of("MANUAL", "AUTOMATIC");

    private VehicleValidator() {
    }

    public static void validateRequiredText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " is required");
        }
    }

    public static void validateLicensePlate(String licensePlate) {
        validateRequiredText(licensePlate, "License plate");

        if (licensePlate.trim().length() > 30) {
            throw new IllegalArgumentException(
                    "License plate cannot exceed 30 characters");
        }
    }

    public static void validateSeats(int seats) {
        if (seats <= 0) {
            throw new IllegalArgumentException(
                    "Number of seats must be positive");
        }
    }

    public static void validateMileage(int mileage) {
        if (mileage < 0) {
            throw new IllegalArgumentException(
                    "Mileage cannot be negative");
        }
    }

    public static void validateDailyRate(BigDecimal dailyRate) {
        if (dailyRate == null
                || dailyRate.signum() < 0
                || dailyRate.scale() > 2
                || dailyRate.precision() - dailyRate.scale() > 8) {
            throw new IllegalArgumentException(
                    "Daily rate must be between 0 and 99999999.99 "
                    + "with at most two decimal places");
        }
    }

    public static void validateFuelType(String fuelType) {
        if (fuelType == null || !FUEL_TYPES.contains(fuelType)) {
            throw new IllegalArgumentException("Invalid fuel type");
        }
    }

    public static void validateGearbox(String gearbox) {
        if (gearbox == null || !GEARBOX_TYPES.contains(gearbox)) {
            throw new IllegalArgumentException("Invalid gearbox");
        }
    }

    public static void validateCategoryId(Long categoryId) {
        if (categoryId == null || categoryId <= 0) {
            throw new IllegalArgumentException(
                    "A valid vehicle category is required");
        }
    }
}
