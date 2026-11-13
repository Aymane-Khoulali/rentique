package ma.uir.awd.metier.validation;

public final class VehicleCategoryValidator {

    private VehicleCategoryValidator() {
    }

    public static void validateName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException(
                    "Category name is required");
        }

        if (name.trim().length() > 100) {
            throw new IllegalArgumentException(
                    "Category name cannot exceed 100 characters");
        }
    }

    public static void validateCategoryId(Long categoryId) {
        if (categoryId == null || categoryId <= 0) {
            throw new IllegalArgumentException(
                    "A valid category ID is required");
        }
    }

    public static String normalizeName(String name) {
        validateName(name);
        return name.trim();
    }
}
