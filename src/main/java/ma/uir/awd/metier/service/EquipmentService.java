package ma.uir.awd.metier.service;

import java.math.BigDecimal;
import java.util.List;

public interface EquipmentService {

    Long createEquipment(
            String name,
            BigDecimal dailyPrice,
            String kind
    );

    void updateEquipment(
            Long equipmentId,
            String name,
            BigDecimal dailyPrice,
            String kind
    );

    void deactivateEquipment(Long equipmentId);

    void reactivateEquipment(Long equipmentId);

    List<Long> listEquipmentIds();

    List<Long> listActiveEquipmentIds();

    boolean isEquipmentActive(Long equipmentId);
}
