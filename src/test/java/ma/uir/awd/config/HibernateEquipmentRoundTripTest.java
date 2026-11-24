package ma.uir.awd.config;

import java.math.BigDecimal;
import java.util.UUID;

import ma.uir.awd.entity.Equipment;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;

public final class HibernateEquipmentRoundTripTest {

    private HibernateEquipmentRoundTripTest() {
    }

    public static void main(String[] args) {
        SessionFactory factory = null;

        Long physicalId = null;
        Long serviceId = null;

        String suffix = UUID.randomUUID()
                .toString()
                .substring(0, 8);

        try {
            factory = HibernateUtil.getSessionFactory();

            try (Session session = factory.openSession()) {
                Transaction transaction = session.beginTransaction();

                try {
                    Equipment physical = new Equipment(
                            "Test GPS " + suffix,
                            new BigDecimal("49.99"),
                            Equipment.Kind.PHYSICAL
                    );

                    Equipment service = new Equipment(
                            "Test Driver " + suffix,
                            new BigDecimal("250.50"),
                            Equipment.Kind.SERVICE
                    );

                    session.persist(physical);
                    session.persist(service);
                    session.flush();

                    physicalId = physical.getId();
                    serviceId = service.getId();

                    if (physicalId == null || serviceId == null) {
                        throw new AssertionError(
                                "Equipment IDs were not generated"
                        );
                    }

                    System.out.println(
                            "PASS: Both equipment records inserted"
                    );

                    session.clear();

                    Equipment loadedPhysical =
                            session.get(Equipment.class, physicalId);

                    Equipment loadedService =
                            session.get(Equipment.class, serviceId);

                    if (loadedPhysical == null || loadedService == null) {
                        throw new AssertionError(
                                "Equipment retrieval failed"
                        );
                    }

                    System.out.println(
                            "PASS: Both equipment records retrieved"
                    );

                    if (loadedPhysical.getKind()
                            != Equipment.Kind.PHYSICAL) {
                        throw new AssertionError(
                                "PHYSICAL enum conversion failed"
                        );
                    }

                    System.out.println(
                            "PASS: PHYSICAL enum round-trip"
                    );

                    if (loadedService.getKind()
                            != Equipment.Kind.SERVICE) {
                        throw new AssertionError(
                                "SERVICE enum conversion failed"
                        );
                    }

                    System.out.println(
                            "PASS: SERVICE enum round-trip"
                    );

                    if (loadedPhysical.getDailyPrice()
                            .compareTo(new BigDecimal("49.99")) != 0
                            || loadedService.getDailyPrice()
                            .compareTo(new BigDecimal("250.50")) != 0) {
                        throw new AssertionError(
                                "Equipment price precision mismatch"
                        );
                    }

                    System.out.println(
                            "PASS: BigDecimal prices preserved"
                    );

                    if (!loadedPhysical.isActive()
                            || !loadedService.isActive()) {
                        throw new AssertionError(
                                "Equipment active defaults not preserved"
                        );
                    }

                    System.out.println(
                            "PASS: Equipment active defaults preserved"
                    );

                } finally {
                    if (transaction.isActive()) {
                        transaction.rollback();
                    }
                }
            }

            try (Session verification = factory.openSession()) {
                if (verification.get(Equipment.class, physicalId) != null
                        || verification.get(Equipment.class, serviceId)
                        != null) {
                    throw new AssertionError(
                            "Equipment records remained after rollback"
                    );
                }
            }

            System.out.println(
                    "PASS: Transaction rollback verified"
            );

            System.out.println(
                    "Hibernate Equipment round-trip: 7 passed, 0 failed"
            );

        } finally {
            HibernateUtil.shutdown();
        }
    }
}
