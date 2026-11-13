package ma.uir.awd.metier.validation;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class MaintenanceValidatorTest {

private static int passed = 0;
private static int failed = 0;

public static void main(String[] args) {

        LocalDateTime start = LocalDateTime.of(2026, 11, 20, 9, 0);
        LocalDateTime end = LocalDateTime.of(2026, 11, 21, 9, 0);

        expectValid("Valid maintenance period",
                () -> MaintenanceValidator.validatePeriod(start, end));

        expectInvalid("End before start",
                () -> MaintenanceValidator.validatePeriod(end, start));

        expectInvalid("Start equals end",
                () -> MaintenanceValidator.validatePeriod(start, start));

        expectInvalid("Null start date",
                () -> MaintenanceValidator.validatePeriod(null, end));

        expectInvalid("Null end date",
                () -> MaintenanceValidator.validatePeriod(start, null));

        expectValid("Valid maintenance cost",
                () -> MaintenanceValidator.validateCost(new BigDecimal("500.00")));

        expectInvalid("Negative maintenance cost",
                () -> MaintenanceValidator.validateCost(new BigDecimal("-50.00")));

        expectInvalid("Excessive decimal places",
                () -> MaintenanceValidator.validateCost(new BigDecimal("100.123")));

        expectInvalid("Excessive maintenance cost",
                () -> MaintenanceValidator.validateCost(new BigDecimal("100000000.00")));

        expectValid("Valid maintenance mileage",
                () -> MaintenanceValidator.validateMileage(50000));

        expectInvalid("Negative maintenance mileage",
                () -> MaintenanceValidator.validateMileage(-1));

        expectValid("Valid maintenance type",
                () -> MaintenanceValidator.validateType("Oil Change"));

        expectInvalid("Blank maintenance type",
                () -> MaintenanceValidator.validateType(" "));

        expectInvalid("Maintenance type exceeds 100 characters",
                () -> MaintenanceValidator.validateType("A".repeat(101)));

        expectValid("Valid maintenance status",
                () -> MaintenanceValidator.validateStatus("PLANNED"));

        expectInvalid("Invalid maintenance status",
                () -> MaintenanceValidator.validateStatus("PENDING"));

        expectValid("Valid vehicle ID",
                () -> MaintenanceValidator.validateVehicleId(1L));

        expectInvalid("Invalid vehicle ID",
                () -> MaintenanceValidator.validateVehicleId(-1L));

        System.out.println(
                "MaintenanceValidator tests: " + passed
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
            System.out.println("FAIL: " + name + " - expected IllegalArgumentException");
        } catch (IllegalArgumentException e) {
            passed++;
            System.out.println("PASS: " + name);
        } catch (Throwable e) {
            failed++;
            System.out.println("FAIL: " + name + " - unexpected " + e);
        }
    }
}
