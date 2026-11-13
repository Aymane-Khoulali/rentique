package ma.uir.awd.metier.validation;

public class VehicleCategoryValidatorTest {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        expectValid("Valid category name",
                () -> VehicleCategoryValidator.validateName("Luxury"));

        expectValid("Valid category ID",
                () -> VehicleCategoryValidator.validateCategoryId(1L));

        expectValid("Maximum length name",
                () -> VehicleCategoryValidator.validateName("A".repeat(100)));

        expectInvalid("Null category name",
                () -> VehicleCategoryValidator.validateName(null));

        expectInvalid("Blank category name",
                () -> VehicleCategoryValidator.validateName("   "));

        expectInvalid("Name exceeds 100 characters",
                () -> VehicleCategoryValidator.validateName("A".repeat(101)));

        expectInvalid("Null category ID",
                () -> VehicleCategoryValidator.validateCategoryId(null));

        expectInvalid("Zero category ID",
                () -> VehicleCategoryValidator.validateCategoryId(0L));

        expectInvalid("Negative category ID",
                () -> VehicleCategoryValidator.validateCategoryId(-5L));

        expectNormalized("Category name normalization",
                "  Luxury  ", "Luxury");

        System.out.println("VehicleCategoryValidator tests: "
                + passed + " passed, " + failed + " failed");

        if (failed > 0) {
            throw new AssertionError(failed + " tests failed");
        }
    }

    private static void expectValid(String name, Runnable action) {
        try {
            action.run();
            passed++;
            System.out.println("PASS: " + name);
        } catch (Exception e) {
            failed++;
            System.out.println("FAIL: " + name + " - " + e);
        }
    }

    private static void expectInvalid(String name, Runnable action) {
        try {
            action.run();
            failed++;
            System.out.println("FAIL: " + name + " - expected exception");
        } catch (IllegalArgumentException e) {
            passed++;
            System.out.println("PASS: " + name);
        } catch (Exception e) {
            failed++;
            System.out.println("FAIL: " + name + " - " + e);
        }
    }

    private static void expectNormalized(
            String name, String input, String expected) {

        String result = VehicleCategoryValidator.normalizeName(input);

        if (expected.equals(result)) {
            passed++;
            System.out.println("PASS: " + name);
        } else {
            failed++;
            System.out.println("FAIL: " + name);
        }
    }
}
