package ma.uir.awd.metier.service.impl;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import ma.uir.awd.dao.WeeklyRentalDemandDao;
import ma.uir.awd.dao.IWeeklyRentalDemandDao;
import ma.uir.awd.dao.IWeeklyRentalDemandDao.DemandHistory;
import ma.uir.awd.dao.IWeeklyRentalDemandDao.WeeklyDemand;
import ma.uir.awd.dao.IWeeklyRentalDemandDao.Source;
import ma.uir.awd.metier.service.ForecastEligibility;
import ma.uir.awd.metier.service.ForecastEligibility.CategoryResult;

public final class WeeklyDemandExport {
    private static final IWeeklyRentalDemandDao weeklyRentalDemandDao = new WeeklyRentalDemandDao();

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

        Source source = weeklyRentalDemandDao.source();
        Path output = Path.of("target", source == Source.MYSQL_SEEDED_DEMO
                ? "forecast-seeded-demo" : "forecast-real", "weekly_demand.csv");
        System.out.println("=== RENTIQUE DATABASE DEMAND AUDIT ===");
        System.out.println("Source: " + source);
        System.out.println("As-of date: " + asOf);

        DemandHistory history =
                weeklyRentalDemandDao.extract(asOf);

        List<CategoryResult> evaluations =
                ForecastEligibility.evaluate(history);

        System.out.println(
                "Recorded rentals: " + history.totalRentals()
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

        Map<Long, List<WeeklyDemand>> eligible = eligibleSeries(history, evaluations);
        if (eligible.isEmpty()) {
            // Prevent an older export from being mistaken
            // for the result of this ineligible run.
            Files.deleteIfExists(output);

            System.out.println();
            System.out.println("STATUS: INSUFFICIENT_DATA");
            System.out.println(
                    "Required per category: >= 1000 rentals "
                    + "and >= 104 complete weeks"
            );
            System.out.println(
                    "No training CSV exported."
            );
            return;
        }

        write(output, eligible, source);

        System.out.println();
        System.out.println("STATUS: ELIGIBLE");
        System.out.println("Eligible categories: " + eligible.size());
        System.out.println("Exported observations: "
                + eligible.values().stream().mapToInt(List::size).sum());
        System.out.println("Output: " + output);
    }

    static Map<Long, List<WeeklyDemand>> eligibleSeries(DemandHistory history) {
        return eligibleSeries(history, ForecastEligibility.evaluate(history));
    }

    private static Map<Long, List<WeeklyDemand>> eligibleSeries(
            DemandHistory history, List<CategoryResult> evaluations) {
        Set<Long> eligibleIds = evaluations.stream()
                .filter(CategoryResult::eligible)
                .map(CategoryResult::categoryId)
                .collect(Collectors.toSet());
        Map<Long, List<WeeklyDemand>> grouped = new LinkedHashMap<>();
        for (WeeklyDemand row : history.observations()) {
            if (eligibleIds.contains(row.categoryId())) {
                grouped.computeIfAbsent(row.categoryId(), id -> new ArrayList<>()).add(row);
            }
        }
        // DAO observations are ordered by category ID then week start.
        grouped.replaceAll((id, rows) -> List.copyOf(rows.subList(1, rows.size())));
        return grouped;
    }

    static void write(Path output, Map<Long, List<WeeklyDemand>> eligible, Source source) throws IOException {
        Files.createDirectories(output.toAbsolutePath().getParent());
        try (var writer = Files.newBufferedWriter(output, StandardCharsets.UTF_8)) {
            writer.write("week_start,category_id,category_name,rental_starts,data_source");
            writer.newLine();
            for (List<WeeklyDemand> rows : eligible.values()) {
                for (WeeklyDemand row : rows) {
                    writer.write(row.weekStart() + "," + row.categoryId() + ","
                            + escapeCsv(row.categoryName()) + "," + row.rentalStarts()
                            + "," + source.name());
                    writer.newLine();
                }
            }
        }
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
