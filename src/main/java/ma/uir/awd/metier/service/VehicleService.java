package ma.uir.awd.metier.service;

import java.math.BigDecimal;
import java.util.List;

public interface VehicleService {

    Long createVehicle(
            Long categoryId,
            String brand,
            String model,
            String licensePlate,
            String fuelType,
            String gearbox,
            int seats,
            BigDecimal dailyRate,
            int mileage,
            String photoPath
    );

    void updateVehicle(
            Long vehicleId,
            Long categoryId,
            String brand,
            String model,
            String licensePlate,
            String fuelType,
            String gearbox,
            int seats,
            BigDecimal dailyRate,
            int mileage,
            String photoPath
    );

    void deactivateVehicle(Long vehicleId);

    void reactivateVehicle(Long vehicleId);

    List<Long> listVehicleIds();

    boolean isVehicleActive(Long vehicleId);
}
