package ma.uir.awd.config;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import ma.uir.awd.entity.Maintenance;
import ma.uir.awd.entity.MaintenanceCorrection;
import ma.uir.awd.entity.User;
import ma.uir.awd.entity.Vehicle;
import ma.uir.awd.entity.VehicleCategory;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;

public final class HibernateMaintenanceCorrectionRoundTripTest {

    private HibernateMaintenanceCorrectionRoundTripTest() {
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    public static void main(String[] args) {
        String suffix = UUID.randomUUID()
                .toString().substring(0, 8).toUpperCase();

        LocalDateTime createdAt =
                LocalDateTime.of(2026, 12, 5, 10, 0);

        LocalDateTime correctedAt =
                LocalDateTime.of(2026, 12, 5, 14, 30, 25, 123456000);

        String longReason =
                "Maintenance cost correction: "
                + "The supplier invoice was reviewed. ".repeat(150);

        Long categoryId = null;
        Long vehicleId = null;
        Long maintenanceId = null;
        Long approverId = null;
        Long correctionId = null;
        Long nullableCorrectionId = null;

        try {
            SessionFactory factory =
                    HibernateUtil.getSessionFactory();

            try (Session session = factory.openSession()) {
                Transaction transaction = session.beginTransaction();

                try {
                    VehicleCategory category = new VehicleCategory(
                            "Correction Test " + suffix,
                            "Temporary integration test"
                    );
                    session.persist(category);

                    Vehicle vehicle = new Vehicle(
                            category,
                            "Toyota",
                            "Corolla",
                            "MC-" + suffix,
                            Vehicle.FuelType.HYBRID,
                            Vehicle.Gearbox.AUTOMATIC,
                            5,
                            new BigDecimal("650.00"),
                            20000
                    );
                    session.persist(vehicle);

                    User approver = new User(
                            "Synthetic Maintenance Approver",
                            "mc-" + suffix.toLowerCase()
                                    + "@example.invalid",
                            "TEST_ONLY_NOT_A_REAL_PASSWORD_HASH",
                            User.Role.ADMIN,
                            createdAt
                    );
                    session.persist(approver);

                    Maintenance maintenance = new Maintenance(
                            vehicle,
                            LocalDateTime.of(2027, 1, 10, 9, 0),
                            LocalDateTime.of(2027, 1, 11, 17, 0),
                            "Inspection",
                            new BigDecimal("1200.00"),
                            20000,
                            "Initial inspection record"
                    );
                    session.persist(maintenance);

                    MaintenanceCorrection correction =
                            new MaintenanceCorrection(
                                    maintenance,
                                    approver,
                                    "cost",
                                    "1200.00",
                                    "1500.00",
                                    longReason,
                                    correctedAt
                            );
                    session.persist(correction);

                    MaintenanceCorrection nullableCorrection =
                            new MaintenanceCorrection(
                                    maintenance,
                                    approver,
                                    "notes",
                                    null,
                                    null,
                                    "Review of optional maintenance notes",
                                    correctedAt.plusMinutes(5)
                            );
                    session.persist(nullableCorrection);

                    session.flush();

                    categoryId = category.getId();
                    vehicleId = vehicle.getId();
                    maintenanceId = maintenance.getId();
                    approverId = approver.getId();
                    correctionId = correction.getId();
                    nullableCorrectionId = nullableCorrection.getId();

                    require(
                            categoryId != null
                                    && vehicleId != null
                                    && maintenanceId != null
                                    && approverId != null
                                    && correctionId != null
                                    && nullableCorrectionId != null,
                            "Missing generated IDs"
                    );

                    System.out.println(
                            "PASS: Six linked records inserted"
                    );

                    session.clear();

                    MaintenanceCorrection loaded = session.get(
                            MaintenanceCorrection.class,
                            correctionId
                    );

                    require(loaded != null,
                            "Correction retrieval failed");

                    System.out.println(
                            "PASS: Correction retrieved"
                    );

                    require(
                            loaded.getMaintenance().getId()
                                    .equals(maintenanceId),
                            "Maintenance relationship mismatch"
                    );

                    System.out.println(
                            "PASS: Maintenance relationship preserved"
                    );

                    require(
                            loaded.getApprovedByUser().getId()
                                    .equals(approverId),
                            "Approver relationship mismatch"
                    );

                    System.out.println(
                            "PASS: Approver relationship preserved"
                    );

                    require(
                            "cost".equals(loaded.getFieldName())
                                    && "1200.00".equals(
                                    loaded.getOldValue())
                                    && "1500.00".equals(
                                    loaded.getNewValue()),
                            "Audit field values mismatch"
                    );

                    System.out.println(
                            "PASS: Audit field and original/new values"
                    );

                    require(
                            longReason.equals(loaded.getReason())
                                    && loaded.getReason().length() > 5000,
                            "Long TEXT reason mismatch"
                    );

                    System.out.println(
                            "PASS: Long TEXT reason preserved"
                    );

                    require(
                            correctedAt.equals(loaded.getCorrectedAt()),
                            "Timestamp precision mismatch"
                    );

                    System.out.println(
                            "PASS: Correction timestamp precision"
                    );

                    MaintenanceCorrection nullableLoaded = session.get(
                            MaintenanceCorrection.class,
                            nullableCorrectionId
                    );

                    require(
                            nullableLoaded != null
                                    && nullableLoaded.getOldValue() == null
                                    && nullableLoaded.getNewValue() == null,
                            "Nullable TEXT values mismatch"
                    );

                    System.out.println(
                            "PASS: Nullable audit values preserved"
                    );

                    require(
                            nullableLoaded.getMaintenance().getId()
                                    .equals(maintenanceId)
                                    && nullableLoaded.getApprovedByUser()
                                    .getId().equals(approverId),
                            "Multiple corrections relationship mismatch"
                    );

                    System.out.println(
                            "PASS: Multiple corrections for one maintenance"
                    );

                } finally {
                    if (transaction.isActive()) {
                        transaction.rollback();
                    }
                }
            }

            try (Session verification = factory.openSession()) {
                require(
                        verification.get(
                                MaintenanceCorrection.class,
                                correctionId) == null
                                && verification.get(
                                MaintenanceCorrection.class,
                                nullableCorrectionId) == null
                                && verification.get(
                                Maintenance.class,
                                maintenanceId) == null
                                && verification.get(
                                User.class,
                                approverId) == null
                                && verification.get(
                                Vehicle.class,
                                vehicleId) == null
                                && verification.get(
                                VehicleCategory.class,
                                categoryId) == null,
                        "Test records remained after rollback"
                );
            }

            System.out.println(
                    "PASS: Rollback removed all six records"
            );

            System.out.println(
                    "Hibernate MaintenanceCorrection round-trip: "
                            + "10 passed, 0 failed"
            );

        } finally {
            HibernateUtil.shutdown();
        }
    }
}
