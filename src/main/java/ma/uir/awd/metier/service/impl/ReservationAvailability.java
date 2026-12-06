package ma.uir.awd.metier.service.impl;

import java.time.LocalDateTime;

import ma.uir.awd.entity.Reservation;

import org.hibernate.Session;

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
            Session session,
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

        String hql =
                "select count(r.id) "
              + "from Reservation r "
              + "where r.vehicle.id = :vehicleId "
              + "and r.status in (:confirmed, :pickedUp) "
              + "and r.pickupDate < :requestedEnd "
              + "and r.plannedReturnDate > :requestedStart";

        if (excludedReservationId != null) {
            hql += " and r.id <> :excludedId";
        }

        org.hibernate.query.Query<Long> query =
                session.createQuery(hql, Long.class)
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
