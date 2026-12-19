package ma.uir.awd.metier.service.impl;

import ma.uir.awd.dao.QueryKey;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import ma.uir.awd.dao.IDataSession.Lock;
import ma.uir.awd.dao.IDataSession;

import ma.uir.awd.entity.Rental;
import ma.uir.awd.entity.Reservation;
import ma.uir.awd.entity.Vehicle;
import ma.uir.awd.entity.VehicleCategory;
import ma.uir.awd.metier.service.VehicleService;
import ma.uir.awd.metier.validation.VehicleValidator;

public final class VehicleServiceImpl implements VehicleService {
    @Override
    public Long createVehicle(Long categoryId, String brand, String model, String licensePlate,
            String fuelType, String gearbox, int seats, BigDecimal dailyRate, int mileage, String photoPath) {
        validate(categoryId, brand, model, licensePlate, fuelType, gearbox, seats, dailyRate, mileage, photoPath);
        return FleetTransactions.run(session -> {
            VehicleCategory category = requireActiveCategory(session, categoryId);
            String plate = licensePlate.trim();
            ensurePlateAvailable(session, plate, null);
            Vehicle vehicle = new Vehicle(category,
                    brand.trim(), model.trim(), plate, Vehicle.FuelType.valueOf(fuelType),
                    Vehicle.Gearbox.valueOf(gearbox), seats, dailyRate, mileage);
            vehicle.setPhotoPath(photoPath);
            return (Long) session.save(vehicle);
        });
    }

    @Override
    public void updateVehicle(Long vehicleId, Long categoryId, String brand, String model, String licensePlate,
            String fuelType, String gearbox, int seats, BigDecimal dailyRate, int mileage, String photoPath) {
        validate(categoryId, brand, model, licensePlate, fuelType, gearbox, seats, dailyRate, mileage, photoPath);
        FleetTransactions.run(session -> {
            Vehicle vehicle = requireVehicle(session, vehicleId, Lock.PESSIMISTIC_WRITE);
            ensureNoActiveCommitments(session, vehicleId);
            if (mileage < vehicle.getMileage()) {
                throw new IllegalArgumentException("Mileage cannot be reduced through a vehicle update");
            }
            String plate = licensePlate.trim();
            ensurePlateAvailable(session, plate, vehicleId);
            if (!categoryId.equals(vehicle.getCategory().getId())) {
                vehicle.setCategory(requireActiveCategory(session, categoryId));
            }
            vehicle.setBrand(brand.trim());
            vehicle.setModel(model.trim());
            vehicle.setLicensePlate(plate);
            vehicle.setFuelType(Vehicle.FuelType.valueOf(fuelType));
            vehicle.setGearbox(Vehicle.Gearbox.valueOf(gearbox));
            vehicle.setSeats(seats);
            vehicle.setDailyRate(dailyRate);
            vehicle.setMileage(mileage);
            vehicle.setPhotoPath(photoPath);
            return null;
        });
    }

    @Override
    public void deactivateVehicle(Long vehicleId) {
        FleetTransactions.run(session -> {
            Vehicle vehicle = requireVehicle(session, vehicleId, Lock.PESSIMISTIC_WRITE);
            if (vehicle.isActive()) {
                boolean rented = !session.query(QueryKey.ACTIVE_RENTAL_IDS_FOR_VEHICLE,
                        Long.class).setParameter("vehicleId", vehicleId)
                        .setParameter("status", Rental.Status.ACTIVE).setMaxResults(1).list().isEmpty();
                boolean reserved = !session.query(QueryKey.FUTURE_CONFIRMED_IDS_FOR_VEHICLE, Long.class)
                        .setParameter("vehicleId", vehicleId).setParameter("status", Reservation.Status.CONFIRMED)
                        .setParameter("now", LocalDateTime.now()).setMaxResults(1).list().isEmpty();
                if (rented || reserved) {
                    throw new IllegalStateException("Vehicle has an active rental or confirmed reservation");
                }
                vehicle.setActive(false);
            }
            return null;
        });
    }

    @Override
    public void reactivateVehicle(Long vehicleId) {
        FleetTransactions.run(session -> {
            Vehicle vehicle = requireVehicle(session, vehicleId, Lock.PESSIMISTIC_WRITE);
            vehicle.setActive(true);
            return null;
        });
    }

    @Override
    public List<Long> listVehicleIds() {
        return FleetTransactions.run(session -> session.query(QueryKey.VEHICLE_IDS, Long.class).list());
    }

    @Override
    public boolean isVehicleActive(Long vehicleId) {
        return FleetTransactions.run(session -> requireVehicle(session, vehicleId, Lock.NONE).isActive());
    }


    private static void ensureNoActiveCommitments(
            IDataSession session, Long vehicleId) {

        Long activeRentals = session.query(QueryKey.ACTIVE_RENTAL_COUNT_FOR_VEHICLE,
                Long.class
        )
        .setParameter("vehicleId", vehicleId)
        .setParameter("status", Rental.Status.ACTIVE)
        .getSingleResult();

        Long confirmedBookings = session.query(QueryKey.FUTURE_CONFIRMED_COUNT_FOR_VEHICLE,
                Long.class
        )
        .setParameter("vehicleId", vehicleId)
        .setParameter("status", Reservation.Status.CONFIRMED)
        .setParameter("now", LocalDateTime.now())
        .getSingleResult();

        if (activeRentals > 0 || confirmedBookings > 0) {
            throw new IllegalStateException(
                    "Vehicle has an active rental or confirmed booking"
            );
        }
    }

    private static void ensurePlateAvailable(IDataSession session, String plate, Long vehicleId) {
        Long existingId = session.query(QueryKey.VEHICLE_ID_FOR_PLATE, Long.class)
                .setParameter("plate", plate).uniqueResult();
        if (existingId != null && !existingId.equals(vehicleId)) {
            throw new IllegalArgumentException("License plate already exists");
        }
    }

    static Vehicle requireVehicle(IDataSession session, Long id, Lock lock) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException("A valid vehicle ID is required");
        }
        Vehicle vehicle = session.get(Vehicle.class, id, lock);
        if (vehicle == null) {
            throw new IllegalArgumentException("Unknown vehicle ID: " + id);
        }
        return vehicle;
    }

    private static VehicleCategory requireActiveCategory(IDataSession session, Long categoryId) {
        VehicleCategory category = VehicleCategoryServiceImpl.requireCategory(
                session, categoryId, Lock.PESSIMISTIC_READ);
        if (!category.isActive()) {
            throw new IllegalStateException("Vehicle category is inactive");
        }
        return category;
    }

    private static void validate(Long categoryId, String brand, String model, String licensePlate,
            String fuelType, String gearbox, int seats, BigDecimal dailyRate, int mileage, String photoPath) {
        VehicleValidator.validateCategoryId(categoryId);
        VehicleValidator.validateRequiredText(brand, "Brand");
        VehicleValidator.validateRequiredText(model, "Model");
        VehicleValidator.validateLicensePlate(licensePlate);
        VehicleValidator.validateFuelType(fuelType);
        VehicleValidator.validateGearbox(gearbox);
        VehicleValidator.validateSeats(seats);
        VehicleValidator.validateDailyRate(dailyRate);
        VehicleValidator.validateMileage(mileage);
        if (brand.trim().length() > 100 || model.trim().length() > 100
                || (photoPath != null && photoPath.length() > 500)) {
            throw new IllegalArgumentException("Brand, model or photo path exceeds its maximum length");
        }
    }
}
