package ma.uir.awd.dao;

import java.time.LocalDate;
import java.util.List;

public interface IWeeklyRentalDemandDao {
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

    public enum Source {
        MYSQL_ACTUAL_RENTALS, MYSQL_SEEDED_DEMO
    }


    Source source();
    DemandHistory extract(LocalDate asOfDate);
}
