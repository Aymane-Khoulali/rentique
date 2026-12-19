package ma.uir.awd.metier.service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import ma.uir.awd.dao.IWeeklyRentalDemandDao.DemandHistory;
import ma.uir.awd.dao.IWeeklyRentalDemandDao.WeeklyDemand;

public final class ForecastEligibility {

    public static final int MIN_WEEKS = 104;
    public static final long MIN_RENTALS = 1000;

    public record CategoryResult(
            Long categoryId,
            String categoryName,
            long completeWeeks,
            long rentalStarts,
            boolean eligible
    ) {}

    private ForecastEligibility() {
    }

    public static List<CategoryResult> evaluate(
            DemandHistory history
    ) {
        Map<Long, List<WeeklyDemand>> grouped =
                history.observations()
                        .stream()
                        .collect(Collectors.groupingBy(
                                WeeklyDemand::categoryId
                        ));

        List<CategoryResult> results = new ArrayList<>();

        for (Map.Entry<Long, List<WeeklyDemand>> entry
                : grouped.entrySet()) {

            List<WeeklyDemand> rows = entry.getValue()
                    .stream()
                    .sorted(Comparator.comparing(
                            WeeklyDemand::weekStart
                    ))
                    .toList();

            // Conservatively exclude the first observed week.
            LocalDate firstCompleteWeek =
                    rows.get(0).weekStart().plusWeeks(1);

            LocalDate lastCompleteWeek =
                    history.lastCompleteWeekStart();

            long weeks = Math.max(
                    0,
                    ChronoUnit.WEEKS.between(
                            firstCompleteWeek,
                            lastCompleteWeek.plusWeeks(1)
                    )
            );

            long rentals = rows.stream()
                    .filter(row ->
                            !row.weekStart()
                                    .isBefore(firstCompleteWeek))
                    .mapToLong(WeeklyDemand::rentalStarts)
                    .sum();

            boolean eligible =
                    weeks >= MIN_WEEKS
                    && rentals >= MIN_RENTALS;

            results.add(new CategoryResult(
                    entry.getKey(),
                    rows.get(0).categoryName(),
                    weeks,
                    rentals,
                    eligible
            ));
        }

        results.sort(Comparator.comparing(
                CategoryResult::categoryId
        ));

        return List.copyOf(results);
    }
}
