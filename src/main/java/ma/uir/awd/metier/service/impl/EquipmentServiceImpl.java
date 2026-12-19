package ma.uir.awd.metier.service.impl;

import ma.uir.awd.dao.QueryKey;

import java.math.BigDecimal;
import java.util.List;

import ma.uir.awd.dao.IDataSession.Lock;
import ma.uir.awd.dao.IDataSession;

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
            Equipment equipment = requireEquipment(session, equipmentId, Lock.PESSIMISTIC_WRITE);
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
            requireEquipment(session, equipmentId, Lock.PESSIMISTIC_WRITE).setActive(active);
            return null;
        });
    }

    @Override
    public List<Long> listEquipmentIds() {
        return FleetTransactions.run(session -> session.query(QueryKey.EQUIPMENT_IDS, Long.class).list());
    }

    @Override
    public List<Long> listActiveEquipmentIds() {
        return FleetTransactions.run(session -> session.query(QueryKey.ACTIVE_EQUIPMENT_IDS, Long.class).list());
    }

    @Override
    public boolean isEquipmentActive(Long equipmentId) {
        return FleetTransactions.run(session ->
                requireEquipment(session, equipmentId, Lock.NONE).isActive());
    }

    private static Equipment requireEquipment(IDataSession session, Long id, Lock lock) {
        EquipmentValidator.validateEquipmentId(id);
        Equipment equipment = session.get(Equipment.class, id, lock);
        if (equipment == null) {
            throw new IllegalArgumentException("Unknown equipment ID: " + id);
        }
        return equipment;
    }
}
