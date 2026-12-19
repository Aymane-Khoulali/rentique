package ma.uir.awd.metier.service.impl;

import ma.uir.awd.dao.QueryKey;

import java.time.LocalDateTime;

import ma.uir.awd.entity.Reservation;

import ma.uir.awd.dao.IDataSession;

public final class ReservationAvailability {

    private ReservationAvailability() {
    }

    public static void validatePeriod(
            LocalDateTime pickupDate,
            LocalDateTime plannedReturnDate
    ) {
        if (pickupDate == null || plannedReturnDate == null) {
            throw new IllegalArgumentException(
                    "Reservation dates are required"
            );
        }

        if (!plannedReturnDate.isAfter(pickupDate)) {
            throw new IllegalArgumentException(
                    "Return date must be after pickup date"
            );
        }
    }

    public static boolean hasConfirmedConflict(
            IDataSession session,
            Long vehicleId,
            LocalDateTime pickupDate,
            LocalDateTime plannedReturnDate,
            Long excludedReservationId
    ) {
        validatePeriod(pickupDate, plannedReturnDate);

        if (session == null || vehicleId == null || vehicleId <= 0) {
            throw new IllegalArgumentException(
                    "A valid session and vehicle ID are required"
            );
        }

        IDataSession.Query<Long> query =
                session.query(excludedReservationId == null ? QueryKey.CONFIRMED_RESERVATION_OVERLAP : QueryKey.CONFIRMED_RESERVATION_OVERLAP_EXCLUDING, Long.class)
                        .setParameter("vehicleId", vehicleId)
                        .setParameter(
                                "confirmed",
                                Reservation.Status.CONFIRMED
                        )
                        .setParameter(
                                "pickedUp",
                                Reservation.Status.PICKED_UP
                        )
                        .setParameter(
                                "requestedStart",
                                pickupDate
                        )
                        .setParameter(
                                "requestedEnd",
                                plannedReturnDate
                        );

        if (excludedReservationId != null) {
            query.setParameter(
                    "excludedId",
                    excludedReservationId
            );
        }

        return query.getSingleResult() > 0;
    }
}
