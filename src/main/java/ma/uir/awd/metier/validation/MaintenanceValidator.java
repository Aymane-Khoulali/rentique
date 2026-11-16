package ma.uir.awd.metier.validation;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Set;

public final class MaintenanceValidator {

    private static final Set<String> STATUSES =
            Set.of("PLANNED", "COMPLETED", "CANCELLED");

    private MaintenanceValidator() {
    }

    public static void validateVehicleId(Long vehicleId) {
        if (vehicleId == null || vehicleId <= 0) {
            throw new IllegalArgumentException(
                    "A valid vehicle ID is required");
        }
    }

    public static void validatePeriod(
            LocalDateTime start, LocalDateTime end) {

        if (start == null || end == null) {
            throw new IllegalArgumentException(
                    "Maintenance start and end dates are required");
        }

        if (!start.isBefore(end)) {
            throw new IllegalArgumentException(
                    "Maintenance end must be after start");
        }
    }

    public static void validateType(String type) {
        if (type == null || type.isBlank()) {
            throw new IllegalArgumentException(
                    "Maintenance type is required");
        }

        if (type.trim().length() > 100) {
            throw new IllegalArgumentException(
                    "Maintenance type cannot exceed 100 characters");
        }
    }

    public static void validateCost(BigDecimal cost) {
        if (cost == null
                || cost.signum() < 0
                || cost.scale() > 2
                || cost.precision() - cost.scale() > 8) {
            throw new IllegalArgumentException(
                    "Maintenance cost must be between 0 and 99999999.99 "
                    + "with at most two decimal places");
        }
    }

    public static void validateMileage(int mileage) {
        if (mileage < 0) {
            throw new IllegalArgumentException(
                    "Maintenance mileage cannot be negative");
        }
    }

    public static void validateStatus(String status) {
        if (status == null || !STATUSES.contains(status)) {
            throw new IllegalArgumentException(
                    "Invalid maintenance status");
        }
    }
}
