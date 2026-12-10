package ma.uir.awd.model;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

import ma.uir.awd.dao.WeeklyRentalDemandDao;
import ma.uir.awd.dao.WeeklyRentalDemandDao.DemandHistory;
import ma.uir.awd.dao.WeeklyRentalDemandDao.WeeklyDemand;

public final class WeeklyDemandExport {

    private static final int MIN_WEEKS = 104;
    private static final long MIN_RENTALS = 1000;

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

        long completeWeeks = 0;

        if (history.firstRentalDate() != null) {

            LocalDate firstWeek =
                    history.firstRentalDate()
                            .minusDays(
                                history.firstRentalDate()
                                    .getDayOfWeek()
                                    .getValue() - 1
                            );

            completeWeeks = ChronoUnit.WEEKS.between(
                    firstWeek,
                    history.lastCompleteWeekStart()
                            .plusWeeks(1)
            );
        }

        System.out.println(
                "Actual rentals: " + history.totalRentals()
        );
        System.out.println(
                "Historical weeks: " + completeWeeks
        );
        System.out.println(
                "Weekly observations: "
                + history.observations().size()
        );

        boolean eligible =
                history.totalRentals() >= MIN_RENTALS
                && completeWeeks >= MIN_WEEKS;

        if (!eligible) {
            System.out.println();
            System.out.println("STATUS: INSUFFICIENT_DATA");
            System.out.println(
                    "Required: >= 1000 rentals and >= 104 complete weeks"
            );
            System.out.println(
                    "No real-data training CSV will be exported."
            );
            return;
        }

        Path output = Path.of(
                "target",
                "forecast-real",
                "weekly_demand.csv"
        );

        Files.createDirectories(output.getParent());

        List<String> lines = new java.util.ArrayList<>();

        lines.add(
                "week_start,category_id,category_name,"
                + "rental_starts,data_source"
        );

        for (WeeklyDemand row : history.observations()) {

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

        Files.write(
                output,
                lines,
                StandardCharsets.UTF_8
        );

        System.out.println();
        System.out.println("STATUS: ELIGIBLE");
        System.out.println(
                "Export completed: " + output
        );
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
