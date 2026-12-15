package ma.uir.awd.metier.service.impl;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import ma.uir.awd.config.HibernateUtil;
import ma.uir.awd.metier.service.RentalService;

import org.hibernate.Session;

public final class HibernateRentalService implements RentalService {

    private final RentalStartRepository starter =
            new RentalStartRepository();

    private final RentalReturnRepository returns =
            new RentalReturnRepository();

    @Override
    public Long startRental(
            Long reservationId,
            Long agentId,
            LocalDateTime actualPickupAt,
            int pickupMileage,
            BigDecimal pickupFuelLevel
    ) {
        return starter.start(
                reservationId,
                agentId,
                actualPickupAt,
                pickupMileage,
                pickupFuelLevel
        );
    }

    @Override
    public Long completeRental(
            Long rentalId,
            LocalDateTime actualReturnAt,
            int returnMileage,
            BigDecimal returnFuelLevel
    ) {
        return returns.complete(
                rentalId,
                actualReturnAt,
                returnMileage,
                returnFuelLevel
        );
    }

    @Override
    public List<Long> getActiveRentalIds() {
        try (Session session =
                HibernateUtil.getSessionFactory().openSession()) {

            return session.createQuery(
                    "select r.id from Rental r "
                  + "where r.status = :status "
                  + "order by r.actualPickupAt desc, r.id desc",
                    Long.class
            )
            .setParameter(
                    "status",
                    ma.uir.awd.entity.Rental.Status.ACTIVE
            )
            .getResultList();
        }
    }

    @Override
    public List<Long> getVehicleRentalIds(Long vehicleId) {
        validateId(vehicleId, "Vehicle");

        try (Session session =
                HibernateUtil.getSessionFactory().openSession()) {

            return session.createQuery(
                    "select r.id from Rental r "
                  + "where r.reservation.vehicle.id = :vehicleId "
                  + "order by r.actualPickupAt desc, r.id desc",
                    Long.class
            )
            .setParameter("vehicleId", vehicleId)
            .getResultList();
        }
    }

    @Override
    public List<Long> getCustomerRentalIds(Long customerId) {
        validateId(customerId, "Customer");

        try (Session session =
                HibernateUtil.getSessionFactory().openSession()) {

            return session.createQuery(
                    "select r.id from Rental r "
                  + "where r.reservation.customer.id = :customerId "
                  + "order by r.actualPickupAt desc, r.id desc",
                    Long.class
            )
            .setParameter("customerId", customerId)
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
