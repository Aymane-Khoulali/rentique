package ma.uir.awd.config;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import ma.uir.awd.entity.Rental;
import ma.uir.awd.entity.Reservation;
import ma.uir.awd.entity.User;
import ma.uir.awd.entity.Vehicle;
import ma.uir.awd.entity.VehicleCategory;
import ma.uir.awd.metier.service.impl.HibernateReservationService;
import ma.uir.awd.metier.service.impl.RentalStartRepository;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;

public final class HibernateRentalStartServiceTest {

    private HibernateRentalStartServiceTest() {
    }

    private static void require(
            boolean condition,
            String message
    ) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void delete(
            Session session,
            String table,
            Long id
    ) {
        if (id != null) {
            session.createNativeQuery(
                    "DELETE FROM " + table + " WHERE id = :id"
            )
            .setParameter("id", id)
            .executeUpdate();
        }
    }

    public static void main(String[] args) {
        String suffix = UUID.randomUUID()
                .toString().substring(0, 8);

        SessionFactory factory = HibernateUtil.getSessionFactory();

        Long categoryId = null;
        Long vehicleId = null;
        Long customerId = null;
        Long agentId = null;
        Long reservationId = null;
        Long rentalId = null;

        int passed = 0;

        try {
            try (Session session = factory.openSession()) {
                Transaction tx = session.beginTransaction();

                try {
                    VehicleCategory category =
                            new VehicleCategory(
                                    "Pickup " + suffix,
                                    "Temporary pickup test"
                            );
                    session.persist(category);

                    Vehicle vehicle = new Vehicle(
                            category,
                            "Toyota",
                            "Corolla",
                            "PICK-" + suffix,
                            Vehicle.FuelType.HYBRID,
                            Vehicle.Gearbox.AUTOMATIC,
                            5,
                            new BigDecimal("350.00"),
                            12000
                    );
                    session.persist(vehicle);

                    User customer = new User(
                            "Pickup Test Customer",
                            "pickup-c-" + suffix + "@example.invalid",
                            "TEST_ONLY_NOT_A_REAL_PASSWORD_HASH",
                            User.Role.CUSTOMER,
                            LocalDateTime.now()
                    );
                    session.persist(customer);

                    User agent = new User(
                            "Pickup Test Agent",
                            "pickup-a-" + suffix + "@example.invalid",
                            "TEST_ONLY_NOT_A_REAL_PASSWORD_HASH",
                            User.Role.AGENT,
                            LocalDateTime.now()
                    );
                    session.persist(agent);

                    session.flush();

                    categoryId = category.getId();
                    vehicleId = vehicle.getId();
                    customerId = customer.getId();
                    agentId = agent.getId();

                    tx.commit();
                } catch (RuntimeException e) {
                    if (tx.isActive()) {
                        tx.rollback();
                    }
                    throw e;
                }
            }

            require(categoryId != null
                    && vehicleId != null
                    && customerId != null
                    && agentId != null,
                    "Fixture creation failed");

            passed++;
            System.out.println("PASS: Fixtures created");

            HibernateReservationService reservations =
                    new HibernateReservationService();

            LocalDateTime pickup =
                    LocalDateTime.of(2027, 6, 10, 10, 0);

            LocalDateTime plannedReturn =
                    LocalDateTime.of(2027, 6, 15, 10, 0);

            reservationId = reservations.createReservation(
                    customerId,
                    vehicleId,
                    pickup,
                    plannedReturn
            );

            reservations.confirmReservation(reservationId);

            passed++;
            System.out.println(
                    "PASS: Reservation created and confirmed"
            );

            RentalStartRepository rentalService =
                    new RentalStartRepository();

            boolean customerRejected = false;

            try {
                rentalService.start(
                        reservationId,
                        customerId,
                        pickup,
                        12000,
                        new BigDecimal("85.00")
                );
            } catch (IllegalStateException expected) {
                customerRejected = true;
            }

            require(
                    customerRejected,
                    "CUSTOMER was accepted as pickup agent"
            );

            passed++;
            System.out.println(
                    "PASS: Unauthorized customer role rejected"
            );

            rentalId = rentalService.start(
                    reservationId,
                    agentId,
                    pickup,
                    12000,
                    new BigDecimal("85.00")
            );

            require(rentalId != null,
                    "Rental ID not generated");

            passed++;
            System.out.println(
                    "PASS: Rental pickup committed"
            );

            try (Session session = factory.openSession()) {

                Rental rental = session.get(
                        Rental.class,
                        rentalId
                );

                Reservation reservation = session.get(
                        Reservation.class,
                        reservationId
                );

                Vehicle vehicle = session.get(
                        Vehicle.class,
                        vehicleId
                );

                require(rental != null
                        && rental.getStatus()
                                == Rental.Status.ACTIVE,
                        "Rental is not ACTIVE");

                passed++;
                System.out.println(
                        "PASS: Rental status ACTIVE"
                );

                require(
                        reservation.getStatus()
                                == Reservation.Status.PICKED_UP,
                        "Reservation is not PICKED_UP"
                );

                passed++;
                System.out.println(
                        "PASS: Reservation status PICKED_UP"
                );

                require(
                        vehicle.getStatus()
                                == Vehicle.Status.RENTED,
                        "Vehicle is not RENTED"
                );

                passed++;
                System.out.println(
                        "PASS: Vehicle status RENTED"
                );

                require(
                        rental.getAgent().getId().equals(agentId)
                        && rental.getReservation()
                                .getId().equals(reservationId),
                        "Rental relationships incorrect"
                );

                passed++;
                System.out.println(
                        "PASS: Agent and reservation relationships"
                );

                require(
                        pickup.equals(rental.getActualPickupAt())
                        && plannedReturn.equals(
                                rental.getPlannedReturnAt()),
                        "Rental timestamps incorrect"
                );

                passed++;
                System.out.println(
                        "PASS: Pickup and planned return timestamps"
                );

                require(
                        rental.getPickupMileage() == 12000
                        && rental.getPickupFuelLevel().compareTo(
                                new BigDecimal("85.00")
                        ) == 0,
                        "Pickup mileage or fuel incorrect"
                );

                passed++;
                System.out.println(
                        "PASS: Pickup mileage and fuel recorded"
                );
            }

            boolean duplicateRejected = false;

            try {
                rentalService.start(
                        reservationId,
                        agentId,
                        pickup,
                        12000,
                        new BigDecimal("85.00")
                );
            } catch (IllegalStateException expected) {
                duplicateRejected = true;
            }

            require(
                    duplicateRejected,
                    "Duplicate pickup was accepted"
            );

            passed++;
            System.out.println(
                    "PASS: Duplicate pickup rejected"
            );

            require(passed == 11,
                    "Expected 11 checks, got " + passed);

        } finally {
            try {
                if (categoryId != null) {
                    try (Session session = factory.openSession()) {
                        Transaction tx = session.beginTransaction();

                        try {
                            delete(session, "rentals", rentalId);
                            delete(
                                    session,
                                    "reservations",
                                    reservationId
                            );
                            delete(session, "vehicles", vehicleId);
                            delete(session, "users", customerId);
                            delete(session, "users", agentId);
                            delete(
                                    session,
                                    "vehicle_categories",
                                    categoryId
                            );

                            tx.commit();

                        } catch (RuntimeException e) {
                            if (tx.isActive()) {
                                tx.rollback();
                            }
                            throw e;
                        }
                    }
                }
            } finally {
                HibernateUtil.shutdown();
            }
        }

        System.out.println(
                "Hibernate Rental pickup: "
                + passed + " passed, 0 failed"
        );
    }
}
