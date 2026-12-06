package ma.uir.awd.config;

import java.math.BigDecimal;
import java.util.UUID;

import org.hibernate.Session;
import org.hibernate.Transaction;

import ma.uir.awd.entity.Equipment;
import ma.uir.awd.metier.service.EquipmentService;
import ma.uir.awd.metier.service.impl.EquipmentServiceImpl;

public final class HibernateEquipmentServiceIntegrationTest {
    public static void main(String[] args) {
        EquipmentService service = new EquipmentServiceImpl();
        String name = "Equipment service test " + UUID.randomUUID();
        Long physical = null;
        Long extra = null;
        try {
            physical = service.createEquipment(" " + name + " ", BigDecimal.ONE, "PHYSICAL");
            extra = service.createEquipment(name + " driver", BigDecimal.TEN, "SERVICE");
            service.updateEquipment(extra, name + " driver", BigDecimal.ONE, "SERVICE");
            try {
                service.createEquipment(name, BigDecimal.ZERO, "SERVICE");
                throw new AssertionError("Duplicate name accepted");
            } catch (IllegalArgumentException expected) {
                // The unique index rejects the normalized duplicate.
            }
            service.deactivateEquipment(physical);
            if (service.isEquipmentActive(physical) || service.listActiveEquipmentIds().contains(physical)
                    || !service.listEquipmentIds().contains(physical)) {
                throw new AssertionError("Inactive equipment must remain in catalogue history");
            }
            service.reactivateEquipment(physical);
            try (Session session = HibernateUtil.getSessionFactory().openSession()) {
                Equipment loaded = session.get(Equipment.class, extra);
                if (!service.isEquipmentActive(physical) || loaded.getKind() != Equipment.Kind.SERVICE
                        || loaded.getDailyPrice().compareTo(BigDecimal.ONE) != 0) {
                    throw new AssertionError("Equipment lifecycle or persisted update failed");
                }
            }
            System.out.println("Equipment service integration: passed");
        } finally {
            try (Session session = HibernateUtil.getSessionFactory().openSession()) {
                Transaction transaction = session.beginTransaction();
                if (extra != null) {
                    session.delete(session.load(Equipment.class, extra));
                }
                if (physical != null) {
                    session.delete(session.load(Equipment.class, physical));
                }
                transaction.commit();
            } finally {
                HibernateUtil.shutdown();
            }
        }
    }
}
