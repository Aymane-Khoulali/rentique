package ma.uir.awd.metier.service.impl;

import java.math.BigDecimal;
import java.util.List;

import org.hibernate.LockMode;
import org.hibernate.Session;

import ma.uir.awd.entity.Equipment;
import ma.uir.awd.metier.service.EquipmentService;
import ma.uir.awd.metier.validation.EquipmentValidator;

public final class EquipmentServiceImpl implements EquipmentService {
    @Override
    public Long createEquipment(String name, BigDecimal dailyPrice, String kind) {
        String normalized = EquipmentValidator.normalizeName(name);
        Equipment.Kind equipmentKind = validateDetails(dailyPrice, kind);
        return FleetTransactions.run(session ->
                (Long) session.save(new Equipment(normalized, dailyPrice, equipmentKind)));
    }

    @Override
    public void updateEquipment(Long equipmentId, String name, BigDecimal dailyPrice, String kind) {
        String normalized = EquipmentValidator.normalizeName(name);
        Equipment.Kind equipmentKind = validateDetails(dailyPrice, kind);
        FleetTransactions.run(session -> {
            Equipment equipment = requireEquipment(session, equipmentId, LockMode.PESSIMISTIC_WRITE);
            equipment.setName(normalized);
            equipment.setDailyPrice(dailyPrice);
            equipment.setKind(equipmentKind);
            return null;
        });
    }

    private static Equipment.Kind validateDetails(BigDecimal price, String kind) {
        EquipmentValidator.validateDailyPrice(price);
        EquipmentValidator.validateKind(kind);
        return Equipment.Kind.valueOf(kind);
    }

    @Override
    public void deactivateEquipment(Long equipmentId) {
        setActive(equipmentId, false);
    }

    @Override
    public void reactivateEquipment(Long equipmentId) {
        setActive(equipmentId, true);
    }

    private void setActive(Long equipmentId, boolean active) {
        FleetTransactions.run(session -> {
            requireEquipment(session, equipmentId, LockMode.PESSIMISTIC_WRITE).setActive(active);
            return null;
        });
    }

    @Override
    public List<Long> listEquipmentIds() {
        return FleetTransactions.run(session -> session.createQuery(
                "select id from Equipment order by id", Long.class).list());
    }

    @Override
    public List<Long> listActiveEquipmentIds() {
        return FleetTransactions.run(session -> session.createQuery(
                "select id from Equipment where active = true order by id", Long.class).list());
    }

    @Override
    public boolean isEquipmentActive(Long equipmentId) {
        return FleetTransactions.run(session ->
                requireEquipment(session, equipmentId, LockMode.NONE).isActive());
    }

    private static Equipment requireEquipment(Session session, Long id, LockMode lock) {
        EquipmentValidator.validateEquipmentId(id);
        Equipment equipment = session.get(Equipment.class, id, lock);
        if (equipment == null) {
            throw new IllegalArgumentException("Unknown equipment ID: " + id);
        }
        return equipment;
    }
}
