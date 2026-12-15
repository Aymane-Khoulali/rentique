package ma.uir.awd.dao;

import java.sql.Date;
import java.sql.Timestamp;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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

    private record CategoryWeek(
            Long categoryId,
            LocalDate weekStart
    ) {}

    private record CategoryHistory(
            Long id,
            String name,
            LocalDate firstWeek
    ) {}

    private WeeklyRentalDemandDao() {
    }

    public enum Source {
        MYSQL_ACTUAL_RENTALS, MYSQL_SEEDED_DEMO
    }

    public static Source source() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Object marker = session.createNativeQuery("""
                    SELECT metadata_value FROM schema_metadata
                    WHERE metadata_key = 'rental_history_source'
                    """).uniqueResult();
            if (marker == null) {
                return Source.MYSQL_ACTUAL_RENTALS;
            }
            Object schema = session.createNativeQuery("SELECT DATABASE()").uniqueResult();
            if (!"SYNTHETIC_DEMO".equals(marker) || !(schema instanceof String name)
                    || !name.matches("rentique_demo_[0-9a-f]{8}")) {
                throw new IllegalStateException("Seeded rental history requires an isolated demo database");
            }
            return Source.MYSQL_SEEDED_DEMO;
        }
    }

    public static DemandHistory extract(LocalDate asOfDate) {

        if (asOfDate == null) {
            throw new IllegalArgumentException(
                    "An as-of date is required"
            );
        }

        LocalDate currentWeek = asOfDate.with(
                TemporalAdjusters.previousOrSame(
                        DayOfWeek.MONDAY
                )
        );

        LocalDate lastCompleteWeek =
                currentWeek.minusWeeks(1);

        LocalDateTime cutoff =
                currentWeek.atStartOfDay();

        String sql = """
                SELECT
                    vc.id AS category_id,
                    vc.name AS category_name,
                    DATE_SUB(
                        DATE(r.actual_pickup_at),
                        INTERVAL WEEKDAY(r.actual_pickup_at) DAY
                    ) AS week_start,
                    COUNT(*) AS rental_starts,
                    MIN(r.actual_pickup_at) AS first_pickup
                FROM rentals r
                JOIN reservations res
                    ON res.id = r.reservation_id
                JOIN vehicles v
                    ON v.id = res.vehicle_id
                JOIN vehicle_categories vc
                    ON vc.id = v.category_id
                WHERE r.actual_pickup_at < :cutoff
                GROUP BY
                    vc.id,
                    vc.name,
                    week_start
                ORDER BY
                    vc.id,
                    week_start
                """;

        Map<CategoryWeek, Long> counts =
                new HashMap<>();

        Map<Long, CategoryHistory> categories =
                new HashMap<>();

        LocalDate firstRentalDate = null;
        long totalRentals = 0;

        try (Session session =
                     HibernateUtil.getSessionFactory()
                             .openSession()) {

            @SuppressWarnings("unchecked")
            List<Object[]> rows =
                    session.createNativeQuery(sql)
                            .setParameter("cutoff", cutoff)
                            .getResultList();

            for (Object[] row : rows) {

                Long categoryId =
                        ((Number) row[0]).longValue();

                String categoryName =
                        (String) row[1];

                LocalDate weekStart =
                        ((Date) row[2]).toLocalDate();

                long rentalStarts =
                        ((Number) row[3]).longValue();

                LocalDate pickupDate =
                        ((Timestamp) row[4])
                                .toLocalDateTime()
                                .toLocalDate();

                counts.put(
                        new CategoryWeek(
                                categoryId, weekStart
                        ),
                        rentalStarts
                );

                categories.compute(
                        categoryId,
                        (id, previous) -> {
                            if (previous == null
                                    || weekStart.isBefore(
                                            previous.firstWeek())) {
                                return new CategoryHistory(
                                        id,
                                        categoryName,
                                        weekStart
                                );
                            }
                            return previous;
                        }
                );

                totalRentals += rentalStarts;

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

        List<CategoryHistory> sortedCategories =
                new ArrayList<>(categories.values());

        sortedCategories.sort(
                Comparator.comparing(CategoryHistory::id)
        );

        List<WeeklyDemand> observations =
                new ArrayList<>();

        for (CategoryHistory category : sortedCategories) {

            for (LocalDate week = category.firstWeek();
                 !week.isAfter(lastCompleteWeek);
                 week = week.plusWeeks(1)) {

                long count = counts.getOrDefault(
                        new CategoryWeek(
                                category.id(),
                                week
                        ),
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
