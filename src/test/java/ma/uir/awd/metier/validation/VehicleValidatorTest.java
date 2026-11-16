package ma.uir.awd.metier.validation;

import java.math.BigDecimal;

public class VehicleValidatorTest {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        testValidVehicleInputs();
        testNegativeDailyRate();
        testNegativeMileage();
        testInvalidSeats();
        testMissingLicensePlate();
        testInvalidFuelType();
        testInvalidGearbox();
        testInvalidCategoryId();
        testExcessiveDailyRate();
        testExcessiveDecimalPlaces();

        System.out.println(
                "VehicleValidator tests: "
                + passed + " passed, "
                + failed + " failed");

        if (failed > 0) {
            throw new AssertionError(
                    failed + " validation tests failed");
        }
    }

    private static void expectValid(
            String testName, Runnable action) {
        try {
            action.run();
            passed++;
            System.out.println("PASS: " + testName);
        } catch (Throwable error) {
            failed++;
            System.out.println("FAIL: " + testName
                    + " - " + error.getMessage());
        }
    }

    private static void expectInvalid(
            String testName, Runnable action) {
        try {
            action.run();
            failed++;
            System.out.println("FAIL: " + testName
                    + " - expected IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            passed++;
            System.out.println("PASS: " + testName);
        } catch (Throwable error) {
            failed++;
            System.out.println("FAIL: " + testName
                    + " - unexpected " + error);
        }
    }

    private static void testValidVehicleInputs() {
        expectValid("Valid vehicle inputs", () -> {
            VehicleValidator.validateCategoryId(1L);
            VehicleValidator.validateRequiredText("Toyota", "Brand");
            VehicleValidator.validateRequiredText("Corolla", "Model");
            VehicleValidator.validateLicensePlate("12345-A-6");
            VehicleValidator.validateFuelType("HYBRID");
            VehicleValidator.validateGearbox("AUTOMATIC");
            VehicleValidator.validateSeats(5);
            VehicleValidator.validateMileage(25000);
            VehicleValidator.validateDailyRate(
                    new BigDecimal("450.00"));
        });
    }

    private static void testNegativeDailyRate() {
        expectInvalid("Negative daily rate",
                () -> VehicleValidator.validateDailyRate(
                        new BigDecimal("-50.00")));
    }

    private static void testNegativeMileage() {
        expectInvalid("Negative mileage",
                () -> VehicleValidator.validateMileage(-100));
    }

    private static void testInvalidSeats() {
        expectInvalid("Zero seats",
                () -> VehicleValidator.validateSeats(0));
    }

    private static void testMissingLicensePlate() {
        expectInvalid("Missing licence plate",
                () -> VehicleValidator.validateLicensePlate(" "));
    }

    private static void testInvalidFuelType() {
        expectInvalid("Unsupported fuel type",
                () -> VehicleValidator.validateFuelType("SOLAR"));
    }

    private static void testInvalidGearbox() {
        expectInvalid("Unsupported gearbox",
                () -> VehicleValidator.validateGearbox("CVT"));
    }

    private static void testInvalidCategoryId() {
        expectInvalid("Invalid category ID",
                () -> VehicleValidator.validateCategoryId(-1L));
    }

    private static void testExcessiveDailyRate() {
        expectInvalid("Excessive daily rate",
                () -> VehicleValidator.validateDailyRate(
                        new BigDecimal("100000000.00")));
    }

    private static void testExcessiveDecimalPlaces() {
        expectInvalid("Excessive decimal places",
                () -> VehicleValidator.validateDailyRate(
                        new BigDecimal("450.123")));
    }
}
