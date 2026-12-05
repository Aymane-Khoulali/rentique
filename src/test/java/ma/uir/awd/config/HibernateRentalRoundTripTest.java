package ma.uir.awd.config;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import ma.uir.awd.entity.Rental;
import ma.uir.awd.entity.Reservation;
import ma.uir.awd.entity.User;
import ma.uir.awd.entity.Vehicle;
import ma.uir.awd.entity.VehicleCategory;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;

public final class HibernateRentalRoundTripTest {

    private HibernateRentalRoundTripTest() {
    }

    public static void main(String[] args) {
        String suffix = UUID.randomUUID()
                .toString().substring(0, 8).toUpperCase();

        LocalDateTime created =
                LocalDateTime.of(2026, 12, 5, 10, 0, 0, 123456000);

        LocalDateTime pickup =
                LocalDateTime.of(2027, 1, 10, 9, 30);

        LocalDateTime plannedReturn =
                LocalDateTime.of(2027, 1, 13, 18, 0);

        LocalDateTime actualReturn =
                LocalDateTime.of(2027, 1, 13, 16, 45);

        Long categoryId = null;
        Long vehicleId = null;
        Long customerId = null;
        Long agentId = null;
        Long reservationId = null;
        Long rentalId = null;

        try {
            SessionFactory factory =
                    HibernateUtil.getSessionFactory();

            try (Session session = factory.openSession()) {
                Transaction transaction = session.beginTransaction();

                try {
                    VehicleCategory category = new VehicleCategory(
                            "Rental Test " + suffix,
                            "Temporary test category"
                    );
                    session.persist(category);

                    Vehicle vehicle = new Vehicle(
                            category,
                            "Toyota",
                            "Corolla",
                            "RENT-" + suffix,
                            Vehicle.FuelType.HYBRID,
                            Vehicle.Gearbox.AUTOMATIC,
                            5,
                            new BigDecimal("650.00"),
                            20000
                    );
                    session.persist(vehicle);

                    User customer = new User(
                            "Synthetic Customer",
                            "customer-" + suffix.toLowerCase()
                                    + "@example.invalid",
                            "TEST_ONLY_NOT_A_REAL_PASSWORD_HASH",
                            User.Role.CUSTOMER,
                            created
                    );
                    session.persist(customer);

                    User agent = new User(
                            "Synthetic Agent",
                            "agent-" + suffix.toLowerCase()
                                    + "@example.invalid",
                            "TEST_ONLY_NOT_A_REAL_PASSWORD_HASH",
                            User.Role.AGENT,
                            created
                    );
                    session.persist(agent);

                    Reservation reservation = new Reservation(
                            customer,
                            vehicle,
                            pickup,
                            plannedReturn,
                            new BigDecimal("650.00"),
                            created
                    );
                    session.persist(reservation);

                    Rental rental = new Rental(
                            reservation,
                            agent,
                            pickup,
                            plannedReturn,
                            20000,
                            new BigDecimal("85.50")
                    );
                    session.persist(rental);
                    session.flush();

                    categoryId = category.getId();
                    vehicleId = vehicle.getId();
                    customerId = customer.getId();
                    agentId = agent.getId();
                    reservationId = reservation.getId();
                    rentalId = rental.getId();

                    if (categoryId == null
                            || vehicleId == null
                            || customerId == null
                            || agentId == null
                            || reservationId == null
                            || rentalId == null) {
                        throw new AssertionError(
                                "Missing generated identifier"
                        );
                    }

                    System.out.println(
                            "PASS: All six linked records inserted"
                    );

                    session.clear();

                    Rental loaded = session.get(Rental.class, rentalId);

                    if (loaded == null) {
                        throw new AssertionError(
                                "Rental could not be retrieved"
                        );
                    }

                    System.out.println(
                            "PASS: Rental retrieved from MySQL"
                    );

                    if (!loaded.getReservation()
                            .getId().equals(reservationId)) {
                        throw new AssertionError(
                                "Reservation relationship mismatch"
                        );
                    }

                    System.out.println(
                            "PASS: Rental-to-Reservation relationship"
                    );

                    if (!loaded.getAgent().getId().equals(agentId)
                            || loaded.getAgent().getRole()
                            != User.Role.AGENT) {
                        throw new AssertionError(
                                "Rental agent relationship mismatch"
                        );
                    }

                    System.out.println(
                            "PASS: Rental-to-Agent relationship"
                    );

                    if (!pickup.equals(loaded.getActualPickupAt())
                            || !plannedReturn.equals(
                                    loaded.getPlannedReturnAt())) {
                        throw new AssertionError(
                                "Rental timestamps mismatch"
                        );
                    }

                    System.out.println(
                            "PASS: Pickup and planned return timestamps"
                    );

                    if (loaded.getPickupMileage() != 20000
                            || loaded.getPickupFuelLevel().compareTo(
                                    new BigDecimal("85.50")) != 0) {
                        throw new AssertionError(
                                "Pickup measurements mismatch"
                        );
                    }

                    System.out.println(
                            "PASS: Pickup mileage and fuel precision"
                    );

                    if (loaded.getActualReturnAt() != null
                            || loaded.getReturnMileage() != null
                            || loaded.getReturnFuelLevel() != null) {
                        throw new AssertionError(
                                "Return fields must initially be null"
                        );
                    }

                    System.out.println(
                            "PASS: Nullable return fields preserved"
                    );

                    if (loaded.getStatus() != Rental.Status.ACTIVE) {
                        throw new AssertionError(
                                "Initial rental status mismatch"
                        );
                    }

                    System.out.println(
                            "PASS: ACTIVE status round-trip"
                    );

                    loaded.setActualReturnAt(actualReturn);
                    loaded.setReturnMileage(20350);
                    loaded.setReturnFuelLevel(
                            new BigDecimal("72.25")
                    );
                    loaded.setStatus(Rental.Status.RETURNED);

                    session.flush();
                    session.clear();

                    loaded = session.get(Rental.class, rentalId);

                    if (loaded == null
                            || loaded.getStatus()
                            != Rental.Status.RETURNED) {
                        throw new AssertionError(
                                "RETURNED status round-trip failed"
                        );
                    }

                    System.out.println(
                            "PASS: RETURNED status round-trip"
                    );

                    if (!actualReturn.equals(
                            loaded.getActualReturnAt())) {
                        throw new AssertionError(
                                "Actual return timestamp mismatch"
                        );
                    }

                    System.out.println(
                            "PASS: Actual return timestamp preserved"
                    );

                    if (!Integer.valueOf(20350).equals(
                            loaded.getReturnMileage())
                            || loaded.getReturnFuelLevel().compareTo(
                                    new BigDecimal("72.25")) != 0) {
                        throw new AssertionError(
                                "Return measurements mismatch"
                        );
                    }

                    System.out.println(
                            "PASS: Return mileage and fuel precision"
                    );

                } finally {
                    if (transaction.isActive()) {
                        transaction.rollback();
                    }
                }
            }

            try (Session verification = factory.openSession()) {
                if (verification.get(Rental.class, rentalId) != null
                        || verification.get(
                                Reservation.class, reservationId) != null
                        || verification.get(
                                User.class, customerId) != null
                        || verification.get(
                                User.class, agentId) != null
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
                    "PASS: Rollback removed all six records"
            );

            System.out.println(
                    "Hibernate Rental round-trip: 12 passed, 0 failed"
            );

        } finally {
            HibernateUtil.shutdown();
        }
    }
}
