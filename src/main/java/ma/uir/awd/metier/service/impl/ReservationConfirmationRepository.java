package ma.uir.awd.metier.service.impl;

import ma.uir.awd.dao.QueryKey;

import ma.uir.awd.dao.IUnitOfWorkDao;
import ma.uir.awd.dao.HibernateUnitOfWorkDao;
import ma.uir.awd.entity.Maintenance;
import ma.uir.awd.entity.Rental;
import ma.uir.awd.entity.Reservation;
import ma.uir.awd.entity.Vehicle;

import ma.uir.awd.dao.IDataSession.Lock;
import ma.uir.awd.dao.IDataSession;
import ma.uir.awd.dao.IDataSession.Transaction;

public final class ReservationConfirmationRepository {
    private static final IUnitOfWorkDao persistence = new HibernateUnitOfWorkDao();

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

        try (IDataSession lookup = persistence.open()) {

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

        try (IDataSession session = persistence.open()) {

            Transaction tx = session.beginTransaction();

            try {
                /*
                 * Acquire the vehicle lock before any ordinary
                 * transactional SELECT establishes a read snapshot.
                 */
                Vehicle vehicle = session.get(
                        Vehicle.class,
                        vehicleId,
                        Lock.PESSIMISTIC_WRITE
                );

                if (vehicle == null) {
                    throw new IllegalStateException(
                            "Vehicle not found"
                    );
                }

                Reservation reservation = session.get(
                        Reservation.class,
                        reservationId,
                        Lock.PESSIMISTIC_WRITE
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

                if (!reservation.getPlannedReturnDate().isAfter(java.time.LocalDateTime.now())) {
                    throw new IllegalStateException("The reservation pickup window has ended");
                }
                if (!reservation.getCustomer().isActive()
                        || reservation.getCustomer().getRole() != ma.uir.awd.entity.User.Role.CUSTOMER) {
                    throw new IllegalStateException("An active customer is required");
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

                Long maintenanceCount = session.query(QueryKey.MAINTENANCE_OVERLAP_COUNT,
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

                Long activeRentalCount = session.query(QueryKey.ACTIVE_RENTAL_COUNT_FOR_VEHICLE,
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
