package ma.uir.awd.metier.validation;

import java.math.BigDecimal;

public class EquipmentValidatorTest {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {

        expectValid("Valid equipment name",
                () -> EquipmentValidator.validateName("GPS"));

        expectValid("Maximum length name",
                () -> EquipmentValidator.validateName("A".repeat(100)));

        expectInvalid("Null equipment name",
                () -> EquipmentValidator.validateName(null));

        expectInvalid("Blank equipment name",
                () -> EquipmentValidator.validateName("   "));

        expectInvalid("Name exceeds 100 characters",
                () -> EquipmentValidator.validateName("A".repeat(101)));

        expectValid("Valid daily price",
                () -> EquipmentValidator.validateDailyPrice(
                        new BigDecimal("75.00")));

        expectValid("Zero daily price",
                () -> EquipmentValidator.validateDailyPrice(
                        BigDecimal.ZERO));

        expectInvalid("Negative daily price",
                () -> EquipmentValidator.validateDailyPrice(
                        new BigDecimal("-10.00")));

        expectInvalid("Null daily price",
                () -> EquipmentValidator.validateDailyPrice(null));

        expectInvalid("Excessive decimal places",
                () -> EquipmentValidator.validateDailyPrice(
                        new BigDecimal("50.123")));

        expectInvalid("Excessive daily price",
                () -> EquipmentValidator.validateDailyPrice(
                        new BigDecimal("100000000.00")));

        expectValid("Physical equipment type",
                () -> EquipmentValidator.validateKind("PHYSICAL"));

        expectValid("Service add-on type",
                () -> EquipmentValidator.validateKind("SERVICE"));

        expectInvalid("Invalid equipment type",
                () -> EquipmentValidator.validateKind("DIGITAL"));

        expectValid("Valid equipment ID",
                () -> EquipmentValidator.validateEquipmentId(1L));

        expectInvalid("Zero equipment ID",
                () -> EquipmentValidator.validateEquipmentId(0L));

        expectInvalid("Null equipment ID",
                () -> EquipmentValidator.validateEquipmentId(null));

        expectNormalized("Name normalization",
                "  GPS  ", "GPS");

        System.out.println(
                "EquipmentValidator tests: " + passed
                + " passed, " + failed + " failed");

        if (failed > 0) {
            throw new AssertionError(failed + " tests failed");
        }
    }

    private static void expectValid(String name, Runnable action) {
        try {
            action.run();
            passed++;
            System.out.println("PASS: " + name);
        } catch (Throwable e) {
            failed++;
            System.out.println("FAIL: " + name + " - " + e);
        }
    }

    private static void expectInvalid(String name, Runnable action) {
        try {
            action.run();
            failed++;
            System.out.println("FAIL: " + name
                    + " - expected IllegalArgumentException");
        } catch (IllegalArgumentException e) {
            passed++;
            System.out.println("PASS: " + name);
        } catch (Throwable e) {
            failed++;
            System.out.println("FAIL: " + name
                    + " - unexpected " + e);
        }
    }

    private static void expectNormalized(
            String name, String input, String expected) {

        try {
            String result = EquipmentValidator.normalizeName(input);

            if (expected.equals(result)) {
                passed++;
                System.out.println("PASS: " + name);
            } else {
                failed++;
                System.out.println("FAIL: " + name);
            }
        } catch (Throwable e) {
            failed++;
            System.out.println("FAIL: " + name + " - " + e);
        }
    }
}
