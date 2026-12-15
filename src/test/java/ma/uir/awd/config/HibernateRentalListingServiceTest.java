package ma.uir.awd.config;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import ma.uir.awd.entity.User;
import ma.uir.awd.entity.Vehicle;
import ma.uir.awd.entity.VehicleCategory;
import ma.uir.awd.metier.service.RentalService;
import ma.uir.awd.metier.service.impl.HibernateRentalService;
import ma.uir.awd.metier.service.impl.HibernateReservationService;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;

public final class HibernateRentalListingServiceTest {

    private HibernateRentalListingServiceTest() {
    }

    private static void require(boolean condition, String message) {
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

        SessionFactory factory =
                HibernateUtil.getSessionFactory();

        Long categoryId = null;
        Long vehicleId = null;
        Long customerId = null;
        Long agentId = null;
        Long reservationId = null;
        Long rentalId = null;
        Long invoiceId = null;
        Long createdSettingsId = null;

        int passed = 0;

        try {
            try (Session session = factory.openSession()) {
                Transaction tx = session.beginTransaction();

                try {
                    createdSettingsId = BillingTestSettings.ensurePresent(session);

                    VehicleCategory category =
                            new VehicleCategory(
                                    "Listing " + suffix,
                                    "Temporary test category"
                            );
                    session.persist(category);

                    Vehicle vehicle = new Vehicle(
                            category,
                            "Toyota",
                            "Corolla",
                            "LIST-" + suffix,
                            Vehicle.FuelType.HYBRID,
                            Vehicle.Gearbox.AUTOMATIC,
                            5,
                            new BigDecimal("350.00"),
                            12000
                    );
                    session.persist(vehicle);

                    User customer = new User(
                            "Listing Test Customer",
                            "list-c-" + suffix + "@example.invalid",
                            "TEST_ONLY_NOT_A_REAL_PASSWORD_HASH",
                            User.Role.CUSTOMER,
                            LocalDateTime.now()
                    );
                    session.persist(customer);

                    User agent = new User(
                            "Listing Test Agent",
                            "list-a-" + suffix + "@example.invalid",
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

            require(
                    categoryId != null
                            && vehicleId != null
                            && customerId != null
                            && agentId != null,
                    "Fixture creation failed"
            );

            passed++;
            System.out.println("PASS: Fixtures created");

            HibernateReservationService reservations =
                    new HibernateReservationService();

            RentalService rentals =
                    new HibernateRentalService();

            LocalDateTime pickup =
                    LocalDateTime.of(2027, 7, 10, 10, 0);

            LocalDateTime end =
                    LocalDateTime.of(2027, 7, 15, 10, 0);

            reservationId = reservations.createReservation(
                    customerId, vehicleId, pickup, end
            );

            reservations.confirmReservation(reservationId);

            rentalId = rentals.startRental(
                    reservationId,
                    agentId,
                    pickup,
                    12000,
                    new BigDecimal("85.00")
            );

            require(rentalId != null, "Rental creation failed");

            passed++;
            System.out.println("PASS: Rental started through service");

            List<Long> active = rentals.getActiveRentalIds();

            require(
                    active.contains(rentalId),
                    "New rental missing from active list"
            );

            passed++;
            System.out.println("PASS: Active rental listed");

            List<Long> vehicleHistory =
                    rentals.getVehicleRentalIds(vehicleId);

            require(
                    vehicleHistory.contains(rentalId),
                    "Rental missing from vehicle history"
            );

            passed++;
            System.out.println("PASS: Vehicle rental history listed");

            List<Long> customerHistory =
                    rentals.getCustomerRentalIds(customerId);

            require(
                    customerHistory.contains(rentalId),
                    "Rental missing from customer history"
            );

            passed++;
            System.out.println("PASS: Customer rental history listed");

            invoiceId = rentals.completeRental(
                    rentalId,
                    end.plusHours(2),
                    12500,
                    new BigDecimal("60.00")
            );

            require(
                    !rentals.getActiveRentalIds().contains(rentalId),
                    "Returned rental remains active"
            );

            passed++;
            System.out.println(
                    "PASS: Returned rental removed from active list"
            );

            require(
                    rentals.getVehicleRentalIds(vehicleId)
                            .contains(rentalId),
                    "Returned rental missing from vehicle history"
            );

            passed++;
            System.out.println(
                    "PASS: Returned rental retained in vehicle history"
            );

            require(
                    rentals.getCustomerRentalIds(customerId)
                            .contains(rentalId),
                    "Returned rental missing from customer history"
            );

            passed++;
            System.out.println(
                    "PASS: Returned rental retained in customer history"
            );

            boolean invalidVehicleIdRejected = false;

            try {
                rentals.getVehicleRentalIds(-1L);
            } catch (IllegalArgumentException expected) {
                invalidVehicleIdRejected = true;
            }

            require(
                    invalidVehicleIdRejected,
                    "Invalid vehicle ID accepted"
            );

            passed++;
            System.out.println("PASS: Invalid vehicle ID rejected");

            boolean invalidCustomerIdRejected = false;

            try {
                rentals.getCustomerRentalIds(-1L);
            } catch (IllegalArgumentException expected) {
                invalidCustomerIdRejected = true;
            }

            require(
                    invalidCustomerIdRejected,
                    "Invalid customer ID accepted"
            );

            passed++;
            System.out.println("PASS: Invalid customer ID rejected");

            require(passed == 10,
                    "Expected 10 checks, got " + passed);

        } finally {
            try {
                if (categoryId != null) {
                    try (Session session = factory.openSession()) {
                        Transaction tx = session.beginTransaction();

                        try {
                            delete(session, "invoices", invoiceId);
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
                            delete(session, "agency_settings", createdSettingsId);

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
                "Hibernate Rental listing: "
                        + passed + " passed, 0 failed"
        );
    }
}
