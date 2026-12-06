package ma.uir.awd.metier.service.impl;

import ma.uir.awd.config.HibernateUtil;
import ma.uir.awd.entity.Maintenance;
import ma.uir.awd.entity.Rental;
import ma.uir.awd.entity.Reservation;
import ma.uir.awd.entity.Vehicle;

import org.hibernate.LockMode;
import org.hibernate.Session;
import org.hibernate.Transaction;

public final class ReservationConfirmationRepository {

    public void confirm(Long reservationId) {
        if (reservationId == null || reservationId <= 0) {
            throw new IllegalArgumentException(
                    "Reservation ID must be positive"
            );
        }

        /*
         * Resolve the vehicle before starting the write transaction.
         * This preliminary read is not an availability decision.
         */
        Long vehicleId;

        try (Session lookup = HibernateUtil
                .getSessionFactory().openSession()) {

            Reservation existing = lookup.get(
                    Reservation.class,
                    reservationId
            );

            if (existing == null) {
                throw new IllegalStateException(
                        "Reservation not found"
                );
            }

            vehicleId = existing.getVehicle().getId();
        }

        try (Session session = HibernateUtil
                .getSessionFactory().openSession()) {

            Transaction tx = session.beginTransaction();

            try {
                /*
                 * Acquire the vehicle lock before any ordinary
                 * transactional SELECT establishes a read snapshot.
                 */
                Vehicle vehicle = session.get(
                        Vehicle.class,
                        vehicleId,
                        LockMode.PESSIMISTIC_WRITE
                );

                if (vehicle == null) {
                    throw new IllegalStateException(
                            "Vehicle not found"
                    );
                }

                Reservation reservation = session.get(
                        Reservation.class,
                        reservationId,
                        LockMode.PESSIMISTIC_WRITE
                );

                if (reservation == null
                        || !reservation.getVehicle().getId()
                                .equals(vehicleId)) {
                    throw new IllegalStateException(
                            "Reservation changed during confirmation"
                    );
                }

                if (reservation.getStatus()
                        != Reservation.Status.PENDING) {
                    throw new IllegalStateException(
                            "Only PENDING reservations can be confirmed"
                    );
                }

                if (!vehicle.isActive()
                        || !vehicle.getCategory().isActive()) {
                    throw new IllegalStateException(
                            "Vehicle or category is inactive"
                    );
                }

                boolean reservationConflict =
                        ReservationAvailability.hasConfirmedConflict(
                                session,
                                vehicleId,
                                reservation.getPickupDate(),
                                reservation.getPlannedReturnDate(),
                                reservationId
                        );

                if (reservationConflict) {
                    throw new IllegalStateException(
                            "Another confirmed reservation overlaps"
                    );
                }

                Long maintenanceCount = session.createQuery(
                        "select count(m.id) "
                      + "from Maintenance m "
                      + "where m.vehicle.id = :vehicleId "
                      + "and m.status = :status "
                      + "and m.startDate < :endDate "
                      + "and m.endDate > :startDate",
                        Long.class
                )
                .setParameter("vehicleId", vehicleId)
                .setParameter(
                        "status",
                        Maintenance.Status.PLANNED
                )
                .setParameter(
                        "startDate",
                        reservation.getPickupDate()
                )
                .setParameter(
                        "endDate",
                        reservation.getPlannedReturnDate()
                )
                .getSingleResult();

                if (maintenanceCount > 0) {
                    throw new IllegalStateException(
                            "Planned maintenance conflicts with booking"
                    );
                }

                Long activeRentalCount = session.createQuery(
                        "select count(r.id) "
                      + "from Rental r "
                      + "where r.reservation.vehicle.id = :vehicleId "
                      + "and r.status = :status",
                        Long.class
                )
                .setParameter("vehicleId", vehicleId)
                .setParameter("status", Rental.Status.ACTIVE)
                .getSingleResult();

                if (activeRentalCount > 0) {
                    throw new IllegalStateException(
                            "Vehicle currently has an active rental"
                    );
                }

                reservation.setStatus(
                        Reservation.Status.CONFIRMED
                );

                session.flush();
                tx.commit();

            } catch (RuntimeException e) {
                if (tx.isActive()) {
                    tx.rollback();
                }
                throw e;
            }
        }
    }
}
