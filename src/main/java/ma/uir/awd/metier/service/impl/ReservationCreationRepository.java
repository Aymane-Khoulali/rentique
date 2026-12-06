package ma.uir.awd.metier.service.impl;

import java.time.LocalDateTime;

import ma.uir.awd.config.HibernateUtil;
import ma.uir.awd.entity.Rental;
import ma.uir.awd.entity.Reservation;
import ma.uir.awd.entity.User;
import ma.uir.awd.entity.Vehicle;

import org.hibernate.LockMode;
import org.hibernate.Session;
import org.hibernate.Transaction;

public final class ReservationCreationRepository {

    public Long create(
            Long customerId,
            Long vehicleId,
            LocalDateTime pickupDate,
            LocalDateTime plannedReturnDate
    ) {
        validateId(customerId, "Customer");
        validateId(vehicleId, "Vehicle");

        ReservationAvailability.validatePeriod(
                pickupDate,
                plannedReturnDate
        );

        try (Session session = HibernateUtil
                .getSessionFactory()
                .openSession()) {

            Transaction transaction = session.beginTransaction();

            try {
                // Serialize competing reservation operations
                // for this particular vehicle.
                Vehicle vehicle = session.get(
                        Vehicle.class,
                        vehicleId,
                        LockMode.PESSIMISTIC_WRITE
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
                        session.createQuery(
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

                Long activeRentalCount = session.createQuery(
                        "select count(r.id) from Rental r "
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

                Reservation reservation = new Reservation(
                        customer,
                        vehicle,
                        pickupDate,
                        plannedReturnDate,
                        vehicle.getDailyRate(),
                        LocalDateTime.now()
                );

                session.persist(reservation);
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
