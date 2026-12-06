package ma.uir.awd.metier.service.impl;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import ma.uir.awd.config.HibernateUtil;
import ma.uir.awd.entity.Maintenance;
import ma.uir.awd.entity.Rental;
import ma.uir.awd.entity.Reservation;
import ma.uir.awd.entity.User;
import ma.uir.awd.entity.Vehicle;

import org.hibernate.LockMode;
import org.hibernate.Session;
import org.hibernate.Transaction;

public final class RentalStartRepository {

    public Long start(
            Long reservationId,
            Long agentId,
            LocalDateTime actualPickupAt,
            int pickupMileage,
            BigDecimal pickupFuelLevel
    ) {
        validateId(reservationId, "Reservation");
        validateId(agentId, "Agent");

        if (actualPickupAt == null) {
            throw new IllegalArgumentException(
                    "Actual pickup date is required"
            );
        }

        if (pickupMileage < 0) {
            throw new IllegalArgumentException(
                    "Pickup mileage cannot be negative"
            );
        }

        validateFuel(pickupFuelLevel);

        /*
         * Resolve the vehicle ID separately.
         * This read does not authorize pickup.
         */
        Long vehicleId;

        try (Session lookup =
                HibernateUtil.getSessionFactory().openSession()) {

            Reservation existing =
                    lookup.get(Reservation.class, reservationId);

            if (existing == null) {
                throw new IllegalStateException(
                        "Reservation not found"
                );
            }

            vehicleId = existing.getVehicle().getId();
        }

        try (Session session =
                HibernateUtil.getSessionFactory().openSession()) {

            Transaction tx = session.beginTransaction();

            try {
                // Shared lock order: vehicle first.
                Vehicle vehicle = session.get(
                        Vehicle.class,
                        vehicleId,
                        LockMode.PESSIMISTIC_WRITE
                );

                if (vehicle == null
                        || !vehicle.isActive()
                        || !vehicle.getCategory().isActive()
                        || vehicle.getStatus()
                                != Vehicle.Status.AVAILABLE) {
                    throw new IllegalStateException(
                            "Vehicle is not operationally available"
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
                            "Reservation changed during pickup"
                    );
                }

                if (reservation.getStatus()
                        != Reservation.Status.CONFIRMED) {
                    throw new IllegalStateException(
                            "Only CONFIRMED reservations can be picked up"
                    );
                }

                if (actualPickupAt.isBefore(
                        reservation.getPickupDate())
                        || !actualPickupAt.isBefore(
                                reservation.getPlannedReturnDate())) {
                    throw new IllegalArgumentException(
                            "Pickup must occur within the agreed period"
                    );
                }

                if (pickupMileage < vehicle.getMileage()) {
                    throw new IllegalArgumentException(
                            "Pickup mileage cannot be below vehicle mileage"
                    );
                }

                User agent = session.get(User.class, agentId);

                if (agent == null
                        || !agent.isActive()
                        || (agent.getRole() != User.Role.AGENT
                            && agent.getRole() != User.Role.ADMIN)) {
                    throw new IllegalStateException(
                            "An active AGENT or ADMIN is required"
                    );
                }

                Long existingRentalCount = session.createQuery(
                        "select count(r.id) "
                      + "from Rental r "
                      + "where r.reservation.id = :reservationId",
                        Long.class
                )
                .setParameter("reservationId", reservationId)
                .getSingleResult();

                if (existingRentalCount > 0) {
                    throw new IllegalStateException(
                            "Reservation already has a rental"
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
                            "Vehicle already has an active rental"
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
                        actualPickupAt
                )
                .setParameter(
                        "endDate",
                        reservation.getPlannedReturnDate()
                )
                .getSingleResult();

                if (maintenanceCount > 0) {
                    throw new IllegalStateException(
                            "Maintenance conflicts with rental"
                    );
                }

                boolean bookingConflict =
                        ReservationAvailability.hasConfirmedConflict(
                                session,
                                vehicleId,
                                actualPickupAt,
                                reservation.getPlannedReturnDate(),
                                reservationId
                        );

                if (bookingConflict) {
                    throw new IllegalStateException(
                            "Another confirmed booking conflicts with pickup"
                    );
                }

                Rental rental = new Rental(
                        reservation,
                        agent,
                        actualPickupAt,
                        reservation.getPlannedReturnDate(),
                        pickupMileage,
                        pickupFuelLevel
                );

                session.persist(rental);

                reservation.setStatus(
                        Reservation.Status.PICKED_UP
                );

                vehicle.setStatus(Vehicle.Status.RENTED);
                vehicle.setMileage(pickupMileage);

                session.flush();

                Long rentalId = rental.getId();

                if (rentalId == null) {
                    throw new IllegalStateException(
                            "Rental ID was not generated"
                    );
                }

                tx.commit();
                return rentalId;

            } catch (RuntimeException exception) {
                if (tx.isActive()) {
                    tx.rollback();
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

    private static void validateFuel(BigDecimal fuelLevel) {
        if (fuelLevel == null
                || fuelLevel.compareTo(BigDecimal.ZERO) < 0
                || fuelLevel.compareTo(
                        new BigDecimal("100.00")) > 0) {
            throw new IllegalArgumentException(
                    "Fuel level must be between 0 and 100"
            );
        }
    }
}
