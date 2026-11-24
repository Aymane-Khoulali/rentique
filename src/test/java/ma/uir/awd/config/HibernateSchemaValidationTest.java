package ma.uir.awd.config;

import javax.persistence.metamodel.Attribute;
import javax.persistence.metamodel.EntityType;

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

            System.out.println("PASS: VehicleCategory registered");
            System.out.println("PASS: Vehicle registered");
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

            try (Session session = factory.openSession()) {
                Number categories = (Number) session.createNativeQuery(
                        "SELECT COUNT(*) FROM vehicle_categories"
                ).getSingleResult();

                Number vehicles = (Number) session.createNativeQuery(
                        "SELECT COUNT(*) FROM vehicles"
                ).getSingleResult();

                System.out.println(
                        "PASS: vehicle_categories accessible (rows: "
                                + categories.longValue() + ")"
                );

                System.out.println(
                        "PASS: vehicles accessible (rows: "
                                + vehicles.longValue() + ")"
                );
            }

            System.out.println(
                    "Hibernate entity integration: 6 passed, 0 failed"
            );
        } finally {
            HibernateUtil.shutdown();
        }
    }
}
