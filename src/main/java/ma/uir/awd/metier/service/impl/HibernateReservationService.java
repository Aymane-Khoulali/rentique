package ma.uir.awd.metier.service.impl;

import java.time.LocalDateTime;
import java.util.List;

import ma.uir.awd.config.HibernateUtil;
import ma.uir.awd.entity.Maintenance;
import ma.uir.awd.entity.Rental;
import ma.uir.awd.entity.Reservation;
import ma.uir.awd.entity.Vehicle;
import ma.uir.awd.metier.service.ReservationService;

import org.hibernate.LockMode;
import org.hibernate.Session;
import org.hibernate.Transaction;

public final class HibernateReservationService
        implements ReservationService {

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
                Reservation.Status.CANCELLED
        );
    }

    @Override
    public void expireReservation(Long reservationId) {
        changeStatus(
                reservationId,
                Reservation.Status.EXPIRED
        );
    }

    private void changeStatus(
            Long reservationId,
            Reservation.Status targetStatus
    ) {
        validateId(reservationId, "Reservation");

        try (Session session =
                HibernateUtil.getSessionFactory().openSession()) {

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
                        LockMode.PESSIMISTIC_WRITE
                );

                // Refresh after acquiring the vehicle lock.
                session.refresh(reservation);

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
                    if (current != Reservation.Status.PENDING) {
                        throw new IllegalStateException(
                                "Only PENDING reservations can expire"
                        );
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

        try (Session session =
                HibernateUtil.getSessionFactory().openSession()) {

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
                .setParameter("startDate", pickupDate)
                .setParameter("endDate", plannedReturnDate)
                .getSingleResult();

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

        try (Session session =
                HibernateUtil.getSessionFactory().openSession()) {

            return session.createQuery(
                    "select r.id from Reservation r "
                  + "where r.customer.id = :customerId "
                  + "order by r.createdAt desc, r.id desc",
                    Long.class
            )
            .setParameter("customerId", customerId)
            .getResultList();
        }
    }

    @Override
    public List<Long> getVehicleReservationIds(Long vehicleId) {
        validateId(vehicleId, "Vehicle");

        try (Session session =
                HibernateUtil.getSessionFactory().openSession()) {

            return session.createQuery(
                    "select r.id from Reservation r "
                  + "where r.vehicle.id = :vehicleId "
                  + "order by r.createdAt desc, r.id desc",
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
