package ma.uir.awd.dao;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import org.hibernate.Session;

import ma.uir.awd.config.HibernateUtil;

public final class WeeklyRentalDemandDao {

    public record WeeklyDemand(
            Long categoryId,
            String categoryName,
            LocalDate weekStart,
            long rentalStarts
    ) {}

    public record DemandHistory(
            List<WeeklyDemand> observations,
            long totalRentals,
            LocalDate firstRentalDate,
            LocalDate lastCompleteWeekStart
    ) {}

    private record Category(
            Long id,
            String name
    ) {}

    private record CategoryWeek(
            Long categoryId,
            LocalDate weekStart
    ) {}

    private WeeklyRentalDemandDao() {
    }

    public static DemandHistory extract(
            LocalDate asOfDate
    ) {
        if (asOfDate == null) {
            throw new IllegalArgumentException(
                    "An as-of date is required"
            );
        }

        LocalDate currentWeekStart = asOfDate.with(
                TemporalAdjusters.previousOrSame(
                        DayOfWeek.MONDAY
                )
        );

        LocalDate lastCompleteWeek =
                currentWeekStart.minusWeeks(1);

        LocalDateTime cutoff =
                currentWeekStart.atStartOfDay();

        Map<CategoryWeek, Long> counts =
                new HashMap<>();

        Set<Category> categories =
                new TreeSet<>(
                        Comparator.comparing(Category::id)
                );

        LocalDate firstRentalDate = null;
        long totalRentals = 0;

        try (Session session =
                     HibernateUtil.getSessionFactory()
                             .openSession()) {

            // Actual pickups, not reservation requests.
            // No future or incomplete-week observations.
            List<Object[]> rentals =
                    session.createQuery(
                            "select r.actualPickupAt, "
                            + "r.reservation.vehicle.category.id, "
                            + "r.reservation.vehicle.category.name "
                            + "from Rental r "
                            + "where r.actualPickupAt < :cutoff",
                            Object[].class
                    )
                    .setParameter("cutoff", cutoff)
                    .list();

            for (Object[] row : rentals) {
                LocalDate pickupDate =
                        ((LocalDateTime) row[0]).toLocalDate();

                Long categoryId = (Long) row[1];
                String categoryName = (String) row[2];

                LocalDate weekStart = pickupDate.with(
                        TemporalAdjusters.previousOrSame(
                                DayOfWeek.MONDAY
                        )
                );

                categories.add(
                        new Category(categoryId, categoryName)
                );

                counts.merge(
                        new CategoryWeek(categoryId, weekStart),
                        1L,
                        Long::sum
                );

                totalRentals++;

                if (firstRentalDate == null
                        || pickupDate.isBefore(firstRentalDate)) {
                    firstRentalDate = pickupDate;
                }
            }
        }

        if (firstRentalDate == null) {
            return new DemandHistory(
                    List.of(),
                    0,
                    null,
                    lastCompleteWeek
            );
        }

        LocalDate firstWeek = firstRentalDate.with(
                TemporalAdjusters.previousOrSame(
                        DayOfWeek.MONDAY
                )
        );

        List<WeeklyDemand> observations =
                new ArrayList<>();

        for (Category category : categories) {
            for (LocalDate week = firstWeek;
                 !week.isAfter(lastCompleteWeek);
                 week = week.plusWeeks(1)) {

                long count = counts.getOrDefault(
                        new CategoryWeek(category.id(), week),
                        0L
                );

                observations.add(
                        new WeeklyDemand(
                                category.id(),
                                category.name(),
                                week,
                                count
                        )
                );
            }
        }

        return new DemandHistory(
                List.copyOf(observations),
                totalRentals,
                firstRentalDate,
                lastCompleteWeek
        );
    }
}
