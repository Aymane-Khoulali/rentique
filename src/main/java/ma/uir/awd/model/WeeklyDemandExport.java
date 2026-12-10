package ma.uir.awd.model;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import ma.uir.awd.dao.WeeklyRentalDemandDao;
import ma.uir.awd.dao.WeeklyRentalDemandDao.DemandHistory;
import ma.uir.awd.dao.WeeklyRentalDemandDao.WeeklyDemand;
import ma.uir.awd.model.ForecastEligibility.CategoryResult;

public final class WeeklyDemandExport {

    private static final Path OUTPUT = Path.of(
            "target", "forecast-real", "weekly_demand.csv"
    );

    private WeeklyDemandExport() {
    }

    public static void main(String[] args) throws IOException {

        if (args.length > 1) {
            throw new IllegalArgumentException(
                    "Usage: WeeklyDemandExport [YYYY-MM-DD]"
            );
        }

        LocalDate asOf = args.length == 0
                ? LocalDate.now()
                : LocalDate.parse(args[0]);

        System.out.println(
                "=== RENTIQUE REAL DEMAND AUDIT ==="
        );
        System.out.println("Source: MYSQL_ACTUAL_RENTALS");
        System.out.println("As-of date: " + asOf);

        DemandHistory history =
                WeeklyRentalDemandDao.extract(asOf);

        List<CategoryResult> evaluations =
                ForecastEligibility.evaluate(history);

        System.out.println(
                "Actual rentals: " + history.totalRentals()
        );
        System.out.println(
                "Weekly observations: "
                + history.observations().size()
        );
        System.out.println(
                "Categories with history: "
                + evaluations.size()
        );

        System.out.println();
        System.out.println(
                "=== CATEGORY TRAINING ELIGIBILITY ==="
        );

        for (CategoryResult result : evaluations) {
            System.out.printf(
                    "Category %d (%s): weeks=%d, rentals=%d, status=%s%n",
                    result.categoryId(),
                    result.categoryName(),
                    result.completeWeeks(),
                    result.rentalStarts(),
                    result.eligible()
                            ? "ELIGIBLE"
                            : "INSUFFICIENT_DATA"
            );
        }

        Set<Long> eligibleIds =
                evaluations.stream()
                        .filter(CategoryResult::eligible)
                        .map(CategoryResult::categoryId)
                        .collect(Collectors.toSet());

        if (eligibleIds.isEmpty()) {
            // Prevent an older export from being mistaken
            // for the result of this ineligible run.
            Files.deleteIfExists(OUTPUT);

            System.out.println();
            System.out.println("STATUS: INSUFFICIENT_DATA");
            System.out.println(
                    "Required per category: >= 1000 rentals "
                    + "and >= 104 complete weeks"
            );
            System.out.println(
                    "No real-data training CSV exported."
            );
            return;
        }

        List<String> lines = new ArrayList<>();
        lines.add(
                "week_start,category_id,category_name,"
                + "rental_starts,data_source"
        );

        for (WeeklyDemand row : history.observations()) {

            if (!eligibleIds.contains(row.categoryId())) {
                continue;
            }

            // First observed rental week is conservatively
            // excluded because its coverage is unknown.
            LocalDate firstWeek =
                    history.observations().stream()
                            .filter(observation ->
                                    observation.categoryId()
                                            .equals(row.categoryId()))
                            .map(WeeklyDemand::weekStart)
                            .min(LocalDate::compareTo)
                            .orElseThrow();

            if (!row.weekStart().isAfter(firstWeek)) {
                continue;
            }

            lines.add(
                    row.weekStart()
                    + ","
                    + row.categoryId()
                    + ","
                    + escapeCsv(row.categoryName())
                    + ","
                    + row.rentalStarts()
                    + ",MYSQL_ACTUAL_RENTALS"
            );
        }

        Files.createDirectories(OUTPUT.getParent());
        Files.write(
                OUTPUT,
                lines,
                StandardCharsets.UTF_8
        );

        System.out.println();
        System.out.println("STATUS: ELIGIBLE");
        System.out.println(
                "Eligible categories: " + eligibleIds.size()
        );
        System.out.println(
                "Exported observations: " + (lines.size() - 1)
        );
        System.out.println("Output: " + OUTPUT);
    }

    private static String escapeCsv(String value) {
        if (value == null) {
            return "\"\"";
        }
        return "\""
                + value.replace("\"", "\"\"")
                + "\"";
    }
}
