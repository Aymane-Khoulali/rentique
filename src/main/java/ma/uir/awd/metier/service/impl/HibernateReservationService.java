package ma.uir.awd.metier.service.impl;

import ma.uir.awd.dao.QueryKey;

import java.time.LocalDateTime;
import java.util.List;

import ma.uir.awd.dao.IUnitOfWorkDao;
import ma.uir.awd.dao.HibernateUnitOfWorkDao;
import ma.uir.awd.entity.Maintenance;
import ma.uir.awd.entity.Rental;
import ma.uir.awd.entity.Reservation;
import ma.uir.awd.entity.Vehicle;
import ma.uir.awd.metier.service.ReservationService;

import ma.uir.awd.dao.IDataSession.Lock;
import ma.uir.awd.dao.IDataSession;
import ma.uir.awd.dao.IDataSession.Transaction;

public final class HibernateReservationService
        implements ReservationService {
    private static final IUnitOfWorkDao persistence = new HibernateUnitOfWorkDao();

    private final ReservationCreationRepository creator =
            new ReservationCreationRepository();

    private final ReservationConfirmationRepository confirmer =
            new ReservationConfirmationRepository();

    @Override
    public Long createReservation(
            Long customerId,
            Long vehicleId,
            LocalDateTime pickupDate,
            LocalDateTime plannedReturnDate
    ) {
        return creator.create(
                customerId,
                vehicleId,
                pickupDate,
                plannedReturnDate
        );
    }

    @Override
    public Long createReservation(Long customerId, Long vehicleId, LocalDateTime pickupDate,
                                  LocalDateTime plannedReturnDate, List<Long> equipmentIds) {
        return creator.create(customerId, vehicleId, pickupDate, plannedReturnDate, equipmentIds);
    }

    @Override
    public void confirmReservation(Long reservationId) {
        confirmer.confirm(reservationId);
    }

    @Override
    public void cancelReservation(Long reservationId) {
        changeStatus(
                reservationId,
                Reservation.Status.CANCELLED, false
        );
    }

    @Override
    public void expireReservation(Long reservationId) {
        changeStatus(
                reservationId,
                Reservation.Status.EXPIRED, false
        );
    }

    @Override
    public void expireElapsedReservation(Long reservationId) {
        changeStatus(reservationId, Reservation.Status.EXPIRED, true);
    }

    private void changeStatus(
            Long reservationId,
            Reservation.Status targetStatus, boolean elapsedOnly
    ) {
        validateId(reservationId, "Reservation");

        try (IDataSession session =
                persistence.open()) {

            Transaction tx = session.beginTransaction();

            try {
                Reservation reservation = session.get(
                        Reservation.class,
                        reservationId
                );

                if (reservation == null) {
                    throw new IllegalStateException(
                            "Reservation not found"
                    );
                }

                Long vehicleId = reservation.getVehicle().getId();

                // Follow the same lock ordering convention
                // as reservation confirmation.
                session.get(
                        Vehicle.class,
                        vehicleId,
                        Lock.PESSIMISTIC_WRITE
                );

                // Refresh after acquiring the vehicle lock.
                session.refresh(reservation);

                if (elapsedOnly && reservation.getPlannedReturnDate().isAfter(LocalDateTime.now())) {
                    throw new IllegalStateException("The reservation pickup window is still open");
                }
                Reservation.Status current =
                        reservation.getStatus();

                if (targetStatus == Reservation.Status.CANCELLED) {
                    if (current != Reservation.Status.PENDING
                            && current != Reservation.Status.CONFIRMED) {
                        throw new IllegalStateException(
                                "Only PENDING or CONFIRMED "
                              + "reservations can be cancelled"
                        );
                    }

                    reservation.setCancelledAt(LocalDateTime.now());

                } else if (targetStatus == Reservation.Status.EXPIRED) {
                    if (current != Reservation.Status.PENDING
                            && !(current == Reservation.Status.CONFIRMED
                                 && !reservation.getPlannedReturnDate().isAfter(LocalDateTime.now()))) {
                        throw new IllegalStateException("Only pending or elapsed confirmed reservations can expire");
                    }
                } else {
                    throw new IllegalArgumentException(
                            "Unsupported reservation transition"
                    );
                }

                reservation.setStatus(targetStatus);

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

    @Override
    public boolean isVehicleAvailable(
            Long vehicleId,
            LocalDateTime pickupDate,
            LocalDateTime plannedReturnDate
    ) {
        validateId(vehicleId, "Vehicle");

        ReservationAvailability.validatePeriod(
                pickupDate,
                plannedReturnDate
        );

        try (IDataSession session =
                persistence.open()) {

            Transaction tx = session.beginTransaction();

            try {
                Vehicle vehicle = session.get(
                        Vehicle.class,
                        vehicleId
                );

                if (vehicle == null
                        || !vehicle.isActive()
                        || !vehicle.getCategory().isActive()) {
                    tx.commit();
                    return false;
                }

                boolean reservationConflict =
                        ReservationAvailability.hasConfirmedConflict(
                                session,
                                vehicleId,
                                pickupDate,
                                plannedReturnDate,
                                null
                        );

                Long maintenanceCount = session.query(QueryKey.MAINTENANCE_OVERLAP_COUNT,
                        Long.class
                )
                .setParameter("vehicleId", vehicleId)
                .setParameter(
                        "status",
                        Maintenance.Status.PLANNED
                )
                .setParameter("startDate", pickupDate)
                .setParameter("endDate", plannedReturnDate)
                .getSingleResult();

                Long activeRentalCount = session.query(QueryKey.ACTIVE_RENTAL_COUNT_FOR_VEHICLE,
                        Long.class
                )
                .setParameter("vehicleId", vehicleId)
                .setParameter("status", Rental.Status.ACTIVE)
                .getSingleResult();

                boolean available =
                        !reservationConflict
                        && maintenanceCount == 0
                        && activeRentalCount == 0;

                tx.commit();
                return available;

            } catch (RuntimeException e) {
                if (tx.isActive()) {
                    tx.rollback();
                }
                throw e;
            }
        }
    }

    @Override
    public List<Long> getCustomerReservationIds(Long customerId) {
        validateId(customerId, "Customer");

        try (IDataSession session =
                persistence.open()) {

            return session.query(QueryKey.RESERVATION_IDS_FOR_CUSTOMER,
                    Long.class
            )
            .setParameter("customerId", customerId)
            .getResultList();
        }
    }

    @Override
    public List<Long> getVehicleReservationIds(Long vehicleId) {
        validateId(vehicleId, "Vehicle");

        try (IDataSession session =
                persistence.open()) {

            return session.query(QueryKey.RESERVATION_IDS_FOR_VEHICLE,
                    Long.class
            )
            .setParameter("vehicleId", vehicleId)
            .getResultList();
        }
    }

    private static void validateId(Long id, String label) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    label + " ID must be positive"
            );
        }
    }
}
