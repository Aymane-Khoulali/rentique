package ma.uir.awd.metier.service.impl;

import ma.uir.awd.dao.QueryKey;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import ma.uir.awd.dao.IUnitOfWorkDao;
import ma.uir.awd.dao.HibernateUnitOfWorkDao;
import ma.uir.awd.metier.service.RentalService;

import ma.uir.awd.dao.IDataSession;

public final class HibernateRentalService implements RentalService {
    private static final IUnitOfWorkDao persistence = new HibernateUnitOfWorkDao();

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
        try (IDataSession session =
                persistence.open()) {

            return session.query(QueryKey.RENTAL_IDS_BY_STATUS,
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

        try (IDataSession session =
                persistence.open()) {

            return session.query(QueryKey.RENTAL_IDS_FOR_VEHICLE,
                    Long.class
            )
            .setParameter("vehicleId", vehicleId)
            .getResultList();
        }
    }

    @Override
    public List<Long> getCustomerRentalIds(Long customerId) {
        validateId(customerId, "Customer");

        try (IDataSession session =
                persistence.open()) {

            return session.query(QueryKey.RENTAL_IDS_FOR_CUSTOMER,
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
