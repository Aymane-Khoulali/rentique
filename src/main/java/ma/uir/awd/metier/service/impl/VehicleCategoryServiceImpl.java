package ma.uir.awd.metier.service.impl;

import ma.uir.awd.dao.QueryKey;

import java.util.List;

import ma.uir.awd.dao.IDataSession.Lock;
import ma.uir.awd.dao.IDataSession;

import ma.uir.awd.entity.Rental;
import ma.uir.awd.entity.Reservation;
import ma.uir.awd.entity.VehicleCategory;
import ma.uir.awd.metier.service.VehicleCategoryService;
import ma.uir.awd.metier.validation.VehicleCategoryValidator;

public final class VehicleCategoryServiceImpl implements VehicleCategoryService {
    @Override
    public Long createCategory(String name, String description) {
        String normalized = VehicleCategoryValidator.normalizeName(name);
        return FleetTransactions.run(session ->
                (Long) session.save(new VehicleCategory(normalized, description)));
    }

    @Override
    public void updateCategory(Long categoryId, String name, String description) {
        String normalized = VehicleCategoryValidator.normalizeName(name);
        FleetTransactions.run(session -> {
            VehicleCategory category = requireCategory(session, categoryId, Lock.PESSIMISTIC_WRITE);
            category.setName(normalized);
            category.setDescription(description);
            return null;
        });
    }

    @Override
    public void deactivateCategory(Long categoryId) {
        setActive(categoryId, false);
    }

    @Override
    public void reactivateCategory(Long categoryId) {
        setActive(categoryId, true);
    }

    private void setActive(Long categoryId, boolean active) {
        FleetTransactions.run(session -> {
            VehicleCategory category = requireCategory(
                    session, categoryId, Lock.PESSIMISTIC_WRITE);

            if (!active) {
                Long activeRentals = session.query(QueryKey.ACTIVE_RENTAL_COUNT_FOR_CATEGORY,
                        Long.class
                )
                .setParameter("categoryId", categoryId)
                .setParameter("status", Rental.Status.ACTIVE)
                .getSingleResult();

                Long confirmedBookings = session.query(QueryKey.FUTURE_CONFIRMED_COUNT_FOR_CATEGORY,
                        Long.class
                )
                .setParameter("categoryId", categoryId)
                .setParameter("status", Reservation.Status.CONFIRMED)
                .setParameter("now", java.time.LocalDateTime.now())
                .getSingleResult();

                if (activeRentals > 0 || confirmedBookings > 0) {
                    throw new IllegalStateException(
                            "Category contains active rentals or confirmed bookings"
                    );
                }
            }

            category.setActive(active);
            return null;
        });
    }

    @Override
    public List<Long> listCategoryIds() {
        return FleetTransactions.run(session -> session.query(QueryKey.CATEGORY_IDS, Long.class).list());
    }

    @Override
    public boolean isCategoryActive(Long categoryId) {
        return FleetTransactions.run(session -> requireCategory(session, categoryId, Lock.NONE).isActive());
    }

    static VehicleCategory requireCategory(IDataSession session, Long categoryId, Lock lock) {
        VehicleCategoryValidator.validateCategoryId(categoryId);
        VehicleCategory category = session.get(VehicleCategory.class, categoryId, lock);
        if (category == null) {
            throw new IllegalArgumentException("Unknown vehicle category ID: " + categoryId);
        }
        return category;
    }
}
