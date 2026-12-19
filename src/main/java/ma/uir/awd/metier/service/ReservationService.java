package ma.uir.awd.metier.service;

import java.time.LocalDateTime;
import java.util.List;

public interface ReservationService {

    Long createReservation(
            Long customerId,
            Long vehicleId,
            LocalDateTime pickupDate,
            LocalDateTime plannedReturnDate
    );

    Long createReservation(Long customerId, Long vehicleId, LocalDateTime pickupDate,
                           LocalDateTime plannedReturnDate, List<Long> equipmentIds);

    void confirmReservation(Long reservationId);

    void cancelReservation(Long reservationId);

    void expireReservation(Long reservationId);

    void expireElapsedReservation(Long reservationId);

    boolean isVehicleAvailable(
            Long vehicleId,
            LocalDateTime pickupDate,
            LocalDateTime plannedReturnDate
    );

    List<Long> getCustomerReservationIds(Long customerId);

    List<Long> getVehicleReservationIds(Long vehicleId);
}
