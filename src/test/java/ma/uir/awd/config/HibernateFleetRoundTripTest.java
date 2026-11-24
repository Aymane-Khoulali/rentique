package ma.uir.awd.config;

import java.math.BigDecimal;
import java.util.UUID;

import ma.uir.awd.entity.Vehicle;
import ma.uir.awd.entity.VehicleCategory;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;

public final class HibernateFleetRoundTripTest {

    private HibernateFleetRoundTripTest() {
    }

    public static void main(String[] args) {
        Long categoryId = null;
        Long vehicleId = null;

        String licensePlate =
                "TEST-" + UUID.randomUUID()
                        .toString()
                        .substring(0, 8)
                        .toUpperCase();

        SessionFactory factory = null;

        try {
            factory = HibernateUtil.getSessionFactory();

            try (Session session = factory.openSession()) {
                Transaction transaction = session.beginTransaction();

                try {
                    VehicleCategory category = new VehicleCategory(
                            "Integration Test " + UUID.randomUUID(),
                            "Temporary Hibernate test category"
                    );

                    session.persist(category);

                    Vehicle vehicle = new Vehicle(
                            category,
                            "Mercedes-Benz",
                            "E-Class",
                            licensePlate,
                            Vehicle.FuelType.HYBRID,
                            Vehicle.Gearbox.AUTOMATIC,
                            5,
                            new BigDecimal("850.75"),
                            12500
                    );

                    session.persist(vehicle);
                    session.flush();

                    categoryId = category.getId();
                    vehicleId = vehicle.getId();

                    if (categoryId == null || vehicleId == null) {
                        throw new AssertionError(
                                "Generated entity identifiers are missing"
                        );
                    }

                    System.out.println(
                            "PASS: VehicleCategory and Vehicle inserted"
                    );

                    session.clear();

                    Vehicle loaded = session.get(Vehicle.class, vehicleId);

                    if (loaded == null) {
                        throw new AssertionError(
                                "Vehicle could not be retrieved"
                        );
                    }

                    System.out.println("PASS: Vehicle retrieved from MySQL");

                    if (loaded.getFuelType()
                            != Vehicle.FuelType.HYBRID) {
                        throw new AssertionError(
                                "Fuel type enum round-trip failed"
                        );
                    }

                    if (loaded.getGearbox()
                            != Vehicle.Gearbox.AUTOMATIC) {
                        throw new AssertionError(
                                "Gearbox enum round-trip failed"
                        );
                    }

                    if (loaded.getStatus()
                            != Vehicle.Status.AVAILABLE) {
                        throw new AssertionError(
                                "Vehicle status round-trip failed"
                        );
                    }

                    System.out.println(
                            "PASS: Native MySQL enum values round-trip"
                    );

                    if (!loaded.getDailyRate()
                            .equals(new BigDecimal("850.75"))) {
                        throw new AssertionError(
                                "Daily rate precision was not preserved"
                        );
                    }

                    System.out.println(
                            "PASS: BigDecimal daily rate preserved"
                    );

                    if (!loaded.getCategory().getId()
                            .equals(categoryId)) {
                        throw new AssertionError(
                                "Vehicle category relationship failed"
                        );
                    }

                    System.out.println(
                            "PASS: VehicleCategory relationship restored"
                    );

                } finally {
                    if (transaction.isActive()) {
                        transaction.rollback();
                    }
                }
            }

            try (Session verification = factory.openSession()) {
                if (verification.get(Vehicle.class, vehicleId) != null) {
                    throw new AssertionError(
                            "Vehicle remained after rollback"
                    );
                }

                if (verification.get(
                        VehicleCategory.class, categoryId) != null) {
                    throw new AssertionError(
                            "Category remained after rollback"
                    );
                }
            }

            System.out.println(
                    "PASS: Transaction rollback removed test records"
            );

            System.out.println(
                    "Hibernate fleet round-trip: 6 passed, 0 failed"
            );

        } finally {
            HibernateUtil.shutdown();
        }
    }
}
