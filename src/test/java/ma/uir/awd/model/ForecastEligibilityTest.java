package ma.uir.awd.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import ma.uir.awd.dao.IWeeklyRentalDemandDao.DemandHistory;
import ma.uir.awd.dao.IWeeklyRentalDemandDao.WeeklyDemand;

import ma.uir.awd.metier.service.ForecastEligibility;

public final class ForecastEligibilityTest {

    private static final LocalDate FIRST_MONDAY =
            LocalDate.of(2024, 1, 1);

    private static int passed = 0;

    private static void check(
            String name, boolean condition
    ) {
        if (!condition) {
            throw new AssertionError("FAIL: " + name);
        }
        passed++;
        System.out.println("PASS: " + name);
    }

    private static List<WeeklyDemand> category(
            long id,
            int completeWeeks,
            long completeWeekRentals,
            long firstWeekRentals
    ) {
        List<WeeklyDemand> rows = new ArrayList<>();

        rows.add(new WeeklyDemand(
                id,
                "Category " + id,
                FIRST_MONDAY,
                firstWeekRentals
        ));

        for (int week = 1; week <= completeWeeks; week++) {
            long starts = week == 1
                    ? completeWeekRentals
                    : 0;

            rows.add(new WeeklyDemand(
                    id,
                    "Category " + id,
                    FIRST_MONDAY.plusWeeks(week),
                    starts
            ));
        }

        return rows;
    }

    private static DemandHistory history(
            List<WeeklyDemand> rows,
            int completeWeeks
    ) {
        long total = rows.stream()
                .mapToLong(WeeklyDemand::rentalStarts)
                .sum();

        return new DemandHistory(
                List.copyOf(rows),
                total,
                rows.isEmpty() ? null : FIRST_MONDAY,
                FIRST_MONDAY.plusWeeks(completeWeeks)
        );
    }

    public static void main(String[] args) {

        var exactlyEligible = ForecastEligibility.evaluate(
                history(category(1, 104, 1000, 0), 104)
        );

        check(
                "Exactly 104 weeks and 1000 rentals accepted",
                exactlyEligible.size() == 1
                        && exactlyEligible.get(0).eligible()
                        && exactlyEligible.get(0).completeWeeks() == 104
                        && exactlyEligible.get(0).rentalStarts() == 1000
        );

        var tooFewRentals = ForecastEligibility.evaluate(
                history(category(1, 104, 999, 0), 104)
        );

        check(
                "999 rentals rejected",
                !tooFewRentals.get(0).eligible()
        );

        var tooFewWeeks = ForecastEligibility.evaluate(
                history(category(1, 103, 1000, 0), 103)
        );

        check(
                "103 complete weeks rejected",
                !tooFewWeeks.get(0).eligible()
        );

        var excludeFirstWeek = ForecastEligibility.evaluate(
                history(category(1, 104, 999, 50), 104)
        );

        check(
                "First observed week excluded",
                !excludeFirstWeek.get(0).eligible()
                        && excludeFirstWeek.get(0).rentalStarts() == 999
        );

        List<WeeklyDemand> mixed = new ArrayList<>();
        mixed.addAll(category(1, 104, 1000, 0));
        mixed.addAll(category(2, 104, 999, 0));

        var mixedResults = ForecastEligibility.evaluate(
                history(mixed, 104)
        );

        check(
                "Mixed eligibility assessed per category",
                mixedResults.size() == 2
                        && mixedResults.get(0).eligible()
                        && !mixedResults.get(1).eligible()
        );

        var emptyResults = ForecastEligibility.evaluate(
                history(List.of(), 0)
        );

        check(
                "Empty history produces no eligible categories",
                emptyResults.isEmpty()
        );

        System.out.println();
        System.out.println(
                "=== ELIGIBILITY TESTS: "
                        + passed + "/6 PASS ==="
        );
    }
}
