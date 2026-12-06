package ma.uir.awd.config;

import javax.persistence.metamodel.Attribute;
import javax.persistence.metamodel.EntityType;

import ma.uir.awd.entity.AgencySettings;
import ma.uir.awd.entity.DemandForecast;
import ma.uir.awd.entity.Equipment;
import ma.uir.awd.entity.ForecastModel;
import ma.uir.awd.entity.Invoice;
import ma.uir.awd.entity.Maintenance;
import ma.uir.awd.entity.MaintenanceCorrection;
import ma.uir.awd.entity.Rental;
import ma.uir.awd.entity.Reservation;
import ma.uir.awd.entity.ReservationEquipment;
import ma.uir.awd.entity.User;
import ma.uir.awd.entity.Vehicle;
import ma.uir.awd.entity.VehicleCategory;

import org.hibernate.Session;
import org.hibernate.SessionFactory;

public final class HibernateSchemaValidationTest {

    private HibernateSchemaValidationTest() {
    }

    public static void main(String[] args) {
        try {
            SessionFactory factory =
                    HibernateUtil.getSessionFactory();

            Class<?>[] entities = {
                    VehicleCategory.class,
                    Vehicle.class,
                    Equipment.class,
                    Maintenance.class,
                    User.class,
                    AgencySettings.class,
                    Reservation.class,
                    ReservationEquipment.class,
                    Rental.class,
                    Invoice.class,
                    MaintenanceCorrection.class,
                    ForecastModel.class,
                    DemandForecast.class
            };

            int passed = 0;

            for (Class<?> entity : entities) {
                factory.getMetamodel().entity(entity);

                System.out.println(
                    "PASS: " + entity.getSimpleName() + " registered"
                );
                passed++;
            }

            System.out.println(
                    "PASS: Hibernate schema validation completed"
            );
            passed++;

            checkRelationship(
                    factory.getMetamodel().entity(Vehicle.class),
                    "category",
                    VehicleCategory.class,
                    Attribute.PersistentAttributeType.MANY_TO_ONE
            );
            passed++;

            checkRelationship(
                    factory.getMetamodel().entity(Maintenance.class),
                    "vehicle",
                    Vehicle.class,
                    Attribute.PersistentAttributeType.MANY_TO_ONE
            );
            passed++;

            checkRelationship(
                    factory.getMetamodel().entity(Reservation.class),
                    "customer",
                    User.class,
                    Attribute.PersistentAttributeType.MANY_TO_ONE
            );
            passed++;

            checkRelationship(
                    factory.getMetamodel().entity(Reservation.class),
                    "vehicle",
                    Vehicle.class,
                    Attribute.PersistentAttributeType.MANY_TO_ONE
            );
            passed++;

            checkRelationship(
                    factory.getMetamodel().entity(
                            ReservationEquipment.class
                    ),
                    "reservation",
                    Reservation.class,
                    Attribute.PersistentAttributeType.MANY_TO_ONE
            );
            passed++;

            checkRelationship(
                    factory.getMetamodel().entity(
                            ReservationEquipment.class
                    ),
                    "equipment",
                    Equipment.class,
                    Attribute.PersistentAttributeType.MANY_TO_ONE
            );
            passed++;

            checkRelationship(
                    factory.getMetamodel().entity(Rental.class),
                    "reservation",
                    Reservation.class,
                    Attribute.PersistentAttributeType.ONE_TO_ONE
            );
            passed++;

            checkRelationship(
                    factory.getMetamodel().entity(Rental.class),
                    "agent",
                    User.class,
                    Attribute.PersistentAttributeType.MANY_TO_ONE
            );
            passed++;

            checkRelationship(
                    factory.getMetamodel().entity(Invoice.class),
                    "rental",
                    Rental.class,
                    Attribute.PersistentAttributeType.ONE_TO_ONE
            );
            passed++;

            checkRelationship(
                    factory.getMetamodel().entity(
                            MaintenanceCorrection.class
                    ),
                    "maintenance",
                    Maintenance.class,
                    Attribute.PersistentAttributeType.MANY_TO_ONE
            );
            passed++;

            checkRelationship(
                    factory.getMetamodel().entity(
                            MaintenanceCorrection.class
                    ),
                    "approvedByUser",
                    User.class,
                    Attribute.PersistentAttributeType.MANY_TO_ONE
            );
            passed++;

            checkRelationship(
                    factory.getMetamodel().entity(
                            DemandForecast.class
                    ),
                    "forecastModel",
                    ForecastModel.class,
                    Attribute.PersistentAttributeType.MANY_TO_ONE
            );
            passed++;

            checkRelationship(
                    factory.getMetamodel().entity(
                            DemandForecast.class
                    ),
                    "category",
                    VehicleCategory.class,
                    Attribute.PersistentAttributeType.MANY_TO_ONE
            );
            passed++;

            try (Session session = factory.openSession()) {
                String[] tables = {
                    "vehicle_categories",
                    "vehicles",
                    "equipment",
                    "maintenance",
                    "users",
                    "agency_settings",
                    "reservations",
                    "reservation_equipment",
                    "rentals",
                    "invoices",
                    "maintenance_corrections",
                    "forecast_models",
                    "demand_forecasts"
                };

                for (String table : tables) {
                    Number count = (Number) session.createNativeQuery(
                            "SELECT COUNT(*) FROM " + table
                    ).getSingleResult();

                    System.out.println(
                            "PASS: " + table + " accessible (rows: "
                                    + count.longValue() + ")"
                    );
                    passed++;
                }
            }

            if (passed != 40) {
                throw new AssertionError(
                    "Expected 40 checks, got " + passed
                );
            }

            System.out.println(
                    "Hibernate entity integration: "
                            + passed + " passed, 0 failed"
            );

        } finally {
            HibernateUtil.shutdown();
        }
    }

    private static void checkRelationship(
            EntityType<?> entityType,
            String attributeName,
            Class<?> targetClass,
            Attribute.PersistentAttributeType expectedType
    ) {
        Attribute<?, ?> attribute =
                entityType.getAttribute(attributeName);

        if (attribute.getPersistentAttributeType() != expectedType
                || !attribute.getJavaType().equals(targetClass)) {
            throw new AssertionError(
                    entityType.getJavaType().getSimpleName()
                            + "." + attributeName
                            + " relationship is incorrect"
            );
        }

        System.out.println(
                "PASS: "
                        + entityType.getJavaType().getSimpleName()
                        + "." + attributeName
                        + " is " + expectedType
        );
    }
}
