package ma.uir.awd.metier.service.impl;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import ma.uir.awd.config.HibernateUtil;
import ma.uir.awd.entity.Maintenance;
import ma.uir.awd.entity.Rental;
import ma.uir.awd.entity.Reservation;
import ma.uir.awd.entity.Vehicle;

import org.hibernate.LockMode;
import org.hibernate.Session;
import org.hibernate.Transaction;

public final class RentalReturnRepository {

    public Long complete(
            Long rentalId,
            LocalDateTime actualReturnAt,
            int returnMileage,
            BigDecimal returnFuelLevel
    ) {
        if (rentalId == null || rentalId <= 0) {
            throw new IllegalArgumentException(
                    "Rental ID must be positive"
            );
        }

        if (actualReturnAt == null) {
            throw new IllegalArgumentException(
                    "Actual return date is required"
            );
        }

        if (returnMileage < 0) {
            throw new IllegalArgumentException(
                    "Return mileage cannot be negative"
            );
        }

        if (returnFuelLevel == null
                || returnFuelLevel.compareTo(BigDecimal.ZERO) < 0
                || returnFuelLevel.compareTo(
                        new BigDecimal("100.00")) > 0) {
            throw new IllegalArgumentException(
                    "Fuel level must be between 0 and 100"
            );
        }

        // Resolve the vehicle before the write transaction.
        // No return decision is made during this lookup.
        Long vehicleId;

        try (Session lookup =
                HibernateUtil.getSessionFactory().openSession()) {

            Rental existing = lookup.get(Rental.class, rentalId);

            if (existing == null) {
                throw new IllegalStateException(
                        "Rental not found"
                );
            }

            vehicleId = existing.getReservation()
                    .getVehicle().getId();
        }

        try (Session session =
                HibernateUtil.getSessionFactory().openSession()) {

            Transaction tx = session.beginTransaction();

            try {
                // Shared lock ordering: vehicle first.
                Vehicle vehicle = session.get(
                        Vehicle.class,
                        vehicleId,
                        LockMode.PESSIMISTIC_WRITE
                );

                if (vehicle == null) {
                    throw new IllegalStateException(
                            "Rental vehicle not found"
                    );
                }

                Rental rental = session.get(
                        Rental.class,
                        rentalId,
                        LockMode.PESSIMISTIC_WRITE
                );

                if (rental == null
                        || !rental.getReservation()
                                .getVehicle()
                                .getId()
                                .equals(vehicleId)) {
                    throw new IllegalStateException(
                            "Rental changed during return"
                    );
                }

                Reservation reservation =
                        rental.getReservation();

                if (rental.getStatus() != Rental.Status.ACTIVE) {
                    throw new IllegalStateException(
                            "Only ACTIVE rentals can be returned"
                    );
                }

                if (reservation.getStatus()
                        != Reservation.Status.PICKED_UP) {
                    throw new IllegalStateException(
                            "Reservation is not PICKED_UP"
                    );
                }

                if (vehicle.getStatus()
                        != Vehicle.Status.RENTED) {
                    throw new IllegalStateException(
                            "Vehicle is not marked RENTED"
                    );
                }

                if (actualReturnAt.isBefore(
                        rental.getActualPickupAt())) {
                    throw new IllegalArgumentException(
                            "Return cannot precede pickup"
                    );
                }

                if (returnMileage < rental.getPickupMileage()
                        || returnMileage < vehicle.getMileage()) {
                    throw new IllegalArgumentException(
                            "Return mileage cannot decrease"
                    );
                }

                Long overlappingMaintenance = session.createQuery(
                        "select count(m.id) "
                      + "from Maintenance m "
                      + "where m.vehicle.id = :vehicleId "
                      + "and m.status = :planned "
                      + "and m.startDate <= :returnAt "
                      + "and m.endDate > :returnAt",
                        Long.class
                )
                .setParameter("vehicleId", vehicleId)
                .setParameter(
                        "planned",
                        Maintenance.Status.PLANNED
                )
                .setParameter("returnAt", actualReturnAt)
                .getSingleResult();

                rental.setActualReturnAt(actualReturnAt);
                rental.setReturnMileage(returnMileage);
                rental.setReturnFuelLevel(returnFuelLevel);
                rental.setStatus(Rental.Status.RETURNED);

                reservation.setStatus(
                        Reservation.Status.COMPLETED
                );

                vehicle.setMileage(returnMileage);

                if (overlappingMaintenance > 0) {
                    vehicle.setStatus(
                            Vehicle.Status.MAINTENANCE
                    );
                } else {
                    vehicle.setStatus(
                            Vehicle.Status.AVAILABLE
                    );
                }

                Long invoiceId = HibernateInvoiceService.issueForLockedRental(session, rental);
                session.flush();
                tx.commit();
                return invoiceId;

            } catch (RuntimeException exception) {
                if (tx.isActive()) {
                    tx.rollback();
                }
                throw exception;
            }
        }
    }
}
