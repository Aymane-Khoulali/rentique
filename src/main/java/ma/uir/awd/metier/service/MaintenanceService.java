package ma.uir.awd.metier.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public interface MaintenanceService {

    Long scheduleMaintenance(
            Long vehicleId,
            LocalDateTime start,
            LocalDateTime end,
            String type,
            BigDecimal cost,
            int mileage,
            String notes
    );

    void updatePlannedMaintenance(
            Long maintenanceId,
            LocalDateTime start,
            LocalDateTime end,
            String type,
            BigDecimal cost,
            int mileage,
            String notes
    );

    void completeMaintenance(Long maintenanceId);

    void cancelPlannedMaintenance(Long maintenanceId);

    void correctCompletedMaintenance(
            Long maintenanceId,
            String fieldName,
            String newValue,
            String reason,
            Long approvingAdminId
    );

    List<Long> getVehicleMaintenanceHistory(Long vehicleId);
}
