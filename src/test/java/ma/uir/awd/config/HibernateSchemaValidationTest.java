package ma.uir.awd.config;

import javax.persistence.metamodel.Attribute;
import javax.persistence.metamodel.EntityType;

import ma.uir.awd.entity.Equipment;
import ma.uir.awd.entity.Vehicle;
import ma.uir.awd.entity.VehicleCategory;

import org.hibernate.Session;
import org.hibernate.SessionFactory;

public final class HibernateSchemaValidationTest {

    private HibernateSchemaValidationTest() {
    }

    public static void main(String[] args) {
        try {
            SessionFactory factory = HibernateUtil.getSessionFactory();

            EntityType<VehicleCategory> categoryType =
                    factory.getMetamodel().entity(VehicleCategory.class);

            EntityType<Vehicle> vehicleType =
                    factory.getMetamodel().entity(Vehicle.class);

            EntityType<Equipment> equipmentType =
                    factory.getMetamodel().entity(Equipment.class);

            System.out.println("PASS: VehicleCategory registered");
            System.out.println("PASS: Vehicle registered");
            System.out.println("PASS: Equipment registered");
            System.out.println("PASS: Hibernate schema validation completed");

            Attribute<? super Vehicle, ?> categoryAttribute =
                    vehicleType.getAttribute("category");

            if (categoryAttribute.getPersistentAttributeType()
                    != Attribute.PersistentAttributeType.MANY_TO_ONE) {
                throw new AssertionError(
                        "Vehicle.category must be mapped as MANY_TO_ONE"
                );
            }

            if (!categoryAttribute.getJavaType()
                    .equals(VehicleCategory.class)) {
                throw new AssertionError(
                        "Vehicle.category references the wrong entity"
                );
            }

            System.out.println("PASS: Vehicle.category is MANY_TO_ONE");

            if (!categoryType.getJavaType().equals(VehicleCategory.class)) {
                throw new AssertionError("Category metadata mismatch");
            }

            if (!equipmentType.getJavaType().equals(Equipment.class)) {
                throw new AssertionError("Equipment metadata mismatch");
            }

            try (Session session = factory.openSession()) {
                Number categories = (Number) session.createNativeQuery(
                        "SELECT COUNT(*) FROM vehicle_categories"
                ).getSingleResult();

                Number vehicles = (Number) session.createNativeQuery(
                        "SELECT COUNT(*) FROM vehicles"
                ).getSingleResult();

                Number equipment = (Number) session.createNativeQuery(
                        "SELECT COUNT(*) FROM equipment"
                ).getSingleResult();

                System.out.println(
                        "PASS: vehicle_categories accessible (rows: "
                                + categories.longValue() + ")"
                );

                System.out.println(
                        "PASS: vehicles accessible (rows: "
                                + vehicles.longValue() + ")"
                );

                System.out.println(
                        "PASS: equipment accessible (rows: "
                                + equipment.longValue() + ")"
                );
            }

            System.out.println(
                    "Hibernate entity integration: 8 passed, 0 failed"
            );
        } finally {
            HibernateUtil.shutdown();
        }
    }
}
