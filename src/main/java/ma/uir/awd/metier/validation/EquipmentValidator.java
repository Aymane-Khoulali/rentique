package ma.uir.awd.metier.validation;

import java.math.BigDecimal;
import java.util.Set;

public final class EquipmentValidator {

    private static final Set<String> KINDS =
            Set.of("PHYSICAL", "SERVICE");

    private EquipmentValidator() {
    }

    public static void validateName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException(
                    "Equipment name is required");
        }

        if (name.trim().length() > 100) {
            throw new IllegalArgumentException(
                    "Equipment name cannot exceed 100 characters");
        }
    }

    public static void validateDailyPrice(BigDecimal dailyPrice) {
        if (dailyPrice == null
                || dailyPrice.signum() < 0
                || dailyPrice.scale() > 2
                || dailyPrice.precision() - dailyPrice.scale() > 8) {
            throw new IllegalArgumentException(
                    "Equipment daily price must be between 0 and 99999999.99 "
                    + "with at most two decimal places");
        }
    }

    public static void validateKind(String kind) {
        if (kind == null || !KINDS.contains(kind)) {
            throw new IllegalArgumentException(
                    "Equipment kind must be PHYSICAL or SERVICE");
        }
    }

    public static void validateEquipmentId(Long equipmentId) {
        if (equipmentId == null || equipmentId <= 0) {
            throw new IllegalArgumentException(
                    "A valid equipment ID is required");
        }
    }

    public static String normalizeName(String name) {
        validateName(name);
        return name.trim();
    }
}
