package ma.uir.awd.config;

import javax.persistence.metamodel.Attribute;
import javax.persistence.metamodel.EntityType;

import ma.uir.awd.entity.AgencySettings;
import ma.uir.awd.entity.Equipment;
import ma.uir.awd.entity.Maintenance;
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

            EntityType<VehicleCategory> categoryType =
                    factory.getMetamodel().entity(VehicleCategory.class);

            EntityType<Vehicle> vehicleType =
                    factory.getMetamodel().entity(Vehicle.class);

            EntityType<Equipment> equipmentType =
                    factory.getMetamodel().entity(Equipment.class);

            EntityType<Maintenance> maintenanceType =
                    factory.getMetamodel().entity(Maintenance.class);

            EntityType<User> userType =
                    factory.getMetamodel().entity(User.class);

            EntityType<AgencySettings> settingsType =
                    factory.getMetamodel().entity(AgencySettings.class);

            System.out.println("PASS: VehicleCategory registered");
            System.out.println("PASS: Vehicle registered");
            System.out.println("PASS: Equipment registered");
            System.out.println("PASS: Maintenance registered");
            System.out.println("PASS: User registered");
            System.out.println("PASS: AgencySettings registered");

            System.out.println(
                    "PASS: Hibernate schema validation completed"
            );

            Attribute<? super Vehicle, ?> categoryAttribute =
                    vehicleType.getAttribute("category");

            if (categoryAttribute.getPersistentAttributeType()
                    != Attribute.PersistentAttributeType.MANY_TO_ONE
                    || !categoryAttribute.getJavaType()
                    .equals(VehicleCategory.class)) {
                throw new AssertionError(
                        "Vehicle.category relationship is incorrect"
                );
            }

            System.out.println(
                    "PASS: Vehicle.category is MANY_TO_ONE"
            );

            Attribute<? super Maintenance, ?> vehicleAttribute =
                    maintenanceType.getAttribute("vehicle");

            if (vehicleAttribute.getPersistentAttributeType()
                    != Attribute.PersistentAttributeType.MANY_TO_ONE
                    || !vehicleAttribute.getJavaType()
                    .equals(Vehicle.class)) {
                throw new AssertionError(
                        "Maintenance.vehicle relationship is incorrect"
                );
            }

            System.out.println(
                    "PASS: Maintenance.vehicle is MANY_TO_ONE"
            );

            if (!categoryType.getJavaType()
                    .equals(VehicleCategory.class)
                    || !equipmentType.getJavaType()
                    .equals(Equipment.class)
                    || !userType.getJavaType()
                    .equals(User.class)
                    || !settingsType.getJavaType()
                    .equals(AgencySettings.class)) {
                throw new AssertionError(
                        "Entity metadata mismatch"
                );
            }

            try (Session session = factory.openSession()) {
                String[] tables = {
                    "vehicle_categories",
                    "vehicles",
                    "equipment",
                    "maintenance",
                    "users",
                    "agency_settings"
                };

                for (String table : tables) {
                    Number count = (Number) session.createNativeQuery(
                            "SELECT COUNT(*) FROM " + table
                    ).getSingleResult();

                    System.out.println(
                            "PASS: " + table + " accessible (rows: "
                                    + count.longValue() + ")"
                    );
                }
            }

            System.out.println(
                    "Hibernate entity integration: 15 passed, 0 failed"
            );

        } finally {
            HibernateUtil.shutdown();
        }
    }
}
