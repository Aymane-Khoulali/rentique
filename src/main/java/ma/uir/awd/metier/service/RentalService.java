package ma.uir.awd.metier.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public interface RentalService {

    Long startRental(
            Long reservationId,
            Long agentId,
            LocalDateTime actualPickupAt,
            int pickupMileage,
            BigDecimal pickupFuelLevel
    );

    void completeRental(
            Long rentalId,
            LocalDateTime actualReturnAt,
            int returnMileage,
            BigDecimal returnFuelLevel
    );

    List<Long> getActiveRentalIds();

    List<Long> getVehicleRentalIds(Long vehicleId);

    List<Long> getCustomerRentalIds(Long customerId);
}
