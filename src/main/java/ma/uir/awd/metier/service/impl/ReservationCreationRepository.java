package ma.uir.awd.metier.service.impl;

import ma.uir.awd.dao.QueryKey;

import java.time.LocalDateTime;
import java.util.List;
import java.util.TreeSet;
import ma.uir.awd.entity.Equipment;
import ma.uir.awd.entity.ReservationEquipment;

import ma.uir.awd.dao.IUnitOfWorkDao;
import ma.uir.awd.dao.HibernateUnitOfWorkDao;
import ma.uir.awd.entity.Rental;
import ma.uir.awd.entity.Reservation;
import ma.uir.awd.entity.User;
import ma.uir.awd.entity.Vehicle;

import ma.uir.awd.dao.IDataSession.Lock;
import ma.uir.awd.dao.IDataSession;
import ma.uir.awd.dao.IDataSession.Transaction;

public final class ReservationCreationRepository {
    private static final IUnitOfWorkDao persistence = new HibernateUnitOfWorkDao();

    public Long create(
            Long customerId,
            Long vehicleId,
            LocalDateTime pickupDate,
            LocalDateTime plannedReturnDate
    ) {
        return create(customerId, vehicleId, pickupDate, plannedReturnDate, List.of());
    }

    public Long create(Long customerId, Long vehicleId, LocalDateTime pickupDate,
                       LocalDateTime plannedReturnDate, List<Long> equipmentIds) {
        if (equipmentIds == null || equipmentIds.stream().anyMatch(id -> id == null || id <= 0)) {
            throw new IllegalArgumentException("Invalid equipment selection");
        }
        var selected = new TreeSet<>(equipmentIds);
        validateId(customerId, "Customer");
        validateId(vehicleId, "Vehicle");

        ReservationAvailability.validatePeriod(
                pickupDate,
                plannedReturnDate
        );

        try (IDataSession session = persistence.open()) {

            Transaction transaction = session.beginTransaction();

            try {
                // Serialize competing reservation operations
                // for this particular vehicle.
                Vehicle vehicle = session.get(
                        Vehicle.class,
                        vehicleId,
                        Lock.PESSIMISTIC_WRITE
                );

                if (vehicle == null || !vehicle.isActive()) {
                    throw new IllegalStateException(
                            "Vehicle does not exist or is inactive"
                    );
                }

                if (!vehicle.getCategory().isActive()
                        || vehicle.getStatus()
                                != Vehicle.Status.AVAILABLE) {
                    throw new IllegalStateException(
                            "Vehicle is not available for booking"
                    );
                }

                User customer = session.get(User.class, customerId);

                if (customer == null
                        || !customer.isActive()
                        || customer.getRole() != User.Role.CUSTOMER) {
                    throw new IllegalStateException(
                            "An active customer account is required"
                    );
                }

                // Idempotent booking creation:
                // an identical pending request from the same customer
                // must reuse its existing reservation instead of creating
                // another record.
                java.util.List<Long> existingReservations =
                        session.query(QueryKey.IDENTICAL_PENDING_RESERVATION,
                                Long.class
                        )
                        .setParameter("customerId", customerId)
                        .setParameter("vehicleId", vehicleId)
                        .setParameter("pickupDate", pickupDate)
                        .setParameter("returnDate", plannedReturnDate)
                        .setParameter("status", Reservation.Status.PENDING)
                        .setMaxResults(1)
                        .getResultList();

                if (!existingReservations.isEmpty()) {
                    Long existingId = existingReservations.get(0);
                    var existingEquipment = session.query(QueryKey.RESERVATION_EQUIPMENT_IDS, Long.class)
                            .setParameter("id", existingId).list();
                    if (!selected.equals(new TreeSet<>(existingEquipment))) {
                        throw new IllegalStateException("A pending reservation already exists with different equipment");
                    }
                    transaction.commit();
                    return existingId;
                }

                boolean reservationConflict =
                        ReservationAvailability.hasConfirmedConflict(
                                session,
                                vehicleId,
                                pickupDate,
                                plannedReturnDate,
                                null
                        );

                if (reservationConflict) {
                    throw new IllegalStateException(
                            "Vehicle has a conflicting reservation"
                    );
                }

                boolean maintenanceConflict =
                        session.query(QueryKey.MAINTENANCE_OVERLAP_COUNT,
                                Long.class
                        )
                        .setParameter("vehicleId", vehicleId)
                        .setParameter(
                                "status",
                                ma.uir.awd.entity.Maintenance.Status.PLANNED
                        )
                        .setParameter("startDate", pickupDate)
                        .setParameter("endDate", plannedReturnDate)
                        .getSingleResult() > 0;

                if (maintenanceConflict) {
                    throw new IllegalStateException(
                            "Vehicle has conflicting maintenance"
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

                Reservation reservation = new Reservation(
                        customer,
                        vehicle,
                        pickupDate,
                        plannedReturnDate,
                        vehicle.getDailyRate(),
                        LocalDateTime.now()
                );

                session.persist(reservation);
                for (Long equipmentId : selected) {
                    Equipment equipment = session.get(Equipment.class, equipmentId, Lock.PESSIMISTIC_READ);
                    if (equipment == null || !equipment.isActive()) {
                        throw new IllegalArgumentException("Selected equipment is unavailable");
                    }
                    session.persist(new ReservationEquipment(reservation, equipment, 1, equipment.getDailyPrice()));
                }
                session.flush();

                Long reservationId = reservation.getId();

                if (reservationId == null) {
                    throw new IllegalStateException(
                            "Reservation ID was not generated"
                    );
                }

                transaction.commit();
                return reservationId;

            } catch (RuntimeException exception) {
                if (transaction.isActive()) {
                    transaction.rollback();
                }

                throw exception;
            }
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
