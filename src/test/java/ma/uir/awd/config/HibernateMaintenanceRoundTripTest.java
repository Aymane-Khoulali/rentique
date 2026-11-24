package ma.uir.awd.config;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import ma.uir.awd.entity.Maintenance;
import ma.uir.awd.entity.Vehicle;
import ma.uir.awd.entity.VehicleCategory;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;

public final class HibernateMaintenanceRoundTripTest {

    private HibernateMaintenanceRoundTripTest() {
    }

    public static void main(String[] args) {
        String suffix = UUID.randomUUID()
                .toString()
                .substring(0, 8)
                .toUpperCase();

        LocalDateTime start =
                LocalDateTime.of(2026, 12, 1, 9, 30, 0);

        LocalDateTime end =
                LocalDateTime.of(2026, 12, 2, 16, 45, 0);

        Long categoryId = null;
        Long vehicleId = null;
        Long maintenanceId = null;

        try {
            SessionFactory factory =
                    HibernateUtil.getSessionFactory();

            try (Session session = factory.openSession()) {
                Transaction transaction = session.beginTransaction();

                try {
                    VehicleCategory category =
                            new VehicleCategory(
                                    "Maintenance Test " + suffix,
                                    "Temporary test category"
                            );

                    session.persist(category);

                    Vehicle vehicle = new Vehicle(
                            category,
                            "Toyota",
                            "Corolla",
                            "MAINT-" + suffix,
                            Vehicle.FuelType.HYBRID,
                            Vehicle.Gearbox.AUTOMATIC,
                            5,
                            new BigDecimal("450.00"),
                            25000
                    );

                    session.persist(vehicle);

                    Maintenance maintenance = new Maintenance(
                            vehicle,
                            start,
                            end,
                            "Scheduled inspection",
                            new BigDecimal("1250.75"),
                            25000,
                            "Temporary Hibernate integration test"
                    );

                    session.persist(maintenance);
                    session.flush();

                    categoryId = category.getId();
                    vehicleId = vehicle.getId();
                    maintenanceId = maintenance.getId();

                    if (categoryId == null
                            || vehicleId == null
                            || maintenanceId == null) {
                        throw new AssertionError(
                                "Generated identifiers are missing"
                        );
                    }

                    System.out.println(
                            "PASS: Category, vehicle and maintenance inserted"
                    );

                    session.clear();

                    Maintenance loaded =
                            session.get(Maintenance.class, maintenanceId);

                    if (loaded == null) {
                        throw new AssertionError(
                                "Maintenance retrieval failed"
                        );
                    }

                    System.out.println(
                            "PASS: Maintenance retrieved from MySQL"
                    );

                    if (loaded.getStatus()
                            != Maintenance.Status.PLANNED) {
                        throw new AssertionError(
                                "Maintenance status enum mismatch"
                        );
                    }

                    System.out.println(
                            "PASS: PLANNED enum round-trip"
                    );

                    if (!start.equals(loaded.getStartDate())
                            || !end.equals(loaded.getEndDate())) {
                        throw new AssertionError(
                                "Maintenance timestamps changed"
                        );
                    }

                    System.out.println(
                            "PASS: LocalDateTime values preserved"
                    );

                    if (loaded.getCost().compareTo(
                            new BigDecimal("1250.75")) != 0) {
                        throw new AssertionError(
                                "Maintenance cost precision mismatch"
                        );
                    }

                    System.out.println(
                            "PASS: BigDecimal maintenance cost preserved"
                    );

                    if (!loaded.getVehicle().getId()
                            .equals(vehicleId)) {
                        throw new AssertionError(
                                "Maintenance vehicle relationship mismatch"
                        );
                    }

                    System.out.println(
                            "PASS: Maintenance-to-Vehicle relationship"
                    );

                    if (loaded.getMileage() != 25000
                            || !"Scheduled inspection"
                            .equals(loaded.getType())
                            || !"Temporary Hibernate integration test"
                            .equals(loaded.getNotes())) {
                        throw new AssertionError(
                                "Maintenance attributes changed"
                        );
                    }

                    System.out.println(
                            "PASS: Maintenance attributes preserved"
                    );

                } finally {
                    if (transaction.isActive()) {
                        transaction.rollback();
                    }
                }
            }

            try (Session verification = factory.openSession()) {
                if (verification.get(
                        Maintenance.class, maintenanceId) != null
                        || verification.get(
                        Vehicle.class, vehicleId) != null
                        || verification.get(
                        VehicleCategory.class, categoryId) != null) {
                    throw new AssertionError(
                            "Test records remained after rollback"
                    );
                }
            }

            System.out.println(
                    "PASS: Transaction rollback removed all test records"
            );

            System.out.println(
                    "Hibernate Maintenance round-trip: "
                            + "8 passed, 0 failed"
            );

        } finally {
            HibernateUtil.shutdown();
        }
    }
}
