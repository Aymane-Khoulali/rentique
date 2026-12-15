package ma.uir.awd.config;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import ma.uir.awd.entity.Rental;
import ma.uir.awd.entity.Reservation;
import ma.uir.awd.entity.User;
import ma.uir.awd.entity.Vehicle;
import ma.uir.awd.entity.VehicleCategory;
import ma.uir.awd.metier.service.impl.HibernateInvoiceService;
import ma.uir.awd.metier.service.impl.HibernateReservationService;
import ma.uir.awd.metier.service.impl.RentalStartRepository;
import ma.uir.awd.metier.service.impl.RentalReturnRepository;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;

public final class HibernateRentalReturnServiceTest {

    private HibernateRentalReturnServiceTest() {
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

        SessionFactory factory = HibernateUtil.getSessionFactory();

        Long categoryId = null;
        Long vehicleId = null;
        Long customerId = null;
        Long agentId = null;
        Long reservationId = null;
        Long rentalId = null;
        Long invoiceId = null;
        Long createdSettingsId = null;

        int passed = 0;

        LocalDateTime pickup =
                LocalDateTime.of(2027, 6, 10, 10, 0);

        LocalDateTime plannedReturn =
                LocalDateTime.of(2027, 6, 15, 10, 0);

        LocalDateTime actualReturn =
                LocalDateTime.of(2027, 6, 15, 12, 30);

        try {
            try (Session session = factory.openSession()) {
                Transaction tx = session.beginTransaction();

                try {
                    createdSettingsId = BillingTestSettings.ensurePresent(session);

                    VehicleCategory category =
                            new VehicleCategory(
                                    "Return " + suffix,
                                    "Temporary return test"
                            );
                    session.persist(category);

                    Vehicle vehicle = new Vehicle(
                            category,
                            "Toyota",
                            "Corolla",
                            "RTRN-" + suffix,
                            Vehicle.FuelType.HYBRID,
                            Vehicle.Gearbox.AUTOMATIC,
                            5,
                            new BigDecimal("350.00"),
                            12000
                    );
                    session.persist(vehicle);

                    User customer = new User(
                            "Return Test Customer",
                            "return-c-" + suffix
                                    + "@example.invalid",
                            "TEST_ONLY_NOT_A_REAL_PASSWORD_HASH",
                            User.Role.CUSTOMER,
                            LocalDateTime.now()
                    );
                    session.persist(customer);

                    User agent = new User(
                            "Return Test Agent",
                            "return-a-" + suffix
                                    + "@example.invalid",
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

            reservationId = reservations.createReservation(
                    customerId,
                    vehicleId,
                    pickup,
                    plannedReturn
            );

            reservations.confirmReservation(reservationId);

            RentalStartRepository starter =
                    new RentalStartRepository();

            rentalId = starter.start(
                    reservationId,
                    agentId,
                    pickup,
                    12000,
                    new BigDecimal("85.00")
            );

            require(rentalId != null, "Rental creation failed");
            passed++;
            System.out.println(
                    "PASS: Confirmed reservation picked up"
            );

            RentalReturnRepository returns =
                    new RentalReturnRepository();

            boolean mileageRejected = false;

            try {
                returns.complete(
                        rentalId,
                        actualReturn,
                        11999,
                        new BigDecimal("60.00")
                );
            } catch (IllegalArgumentException expected) {
                mileageRejected = true;
            }

            require(mileageRejected,
                    "Decreasing mileage was accepted");
            passed++;
            System.out.println(
                    "PASS: Decreasing mileage rejected"
            );

            boolean timestampRejected = false;

            try {
                returns.complete(
                        rentalId,
                        pickup.minusMinutes(1),
                        12500,
                        new BigDecimal("60.00")
                );
            } catch (IllegalArgumentException expected) {
                timestampRejected = true;
            }

            require(timestampRejected,
                    "Return before pickup was accepted");
            passed++;
            System.out.println(
                    "PASS: Return before pickup rejected"
            );

            boolean fuelRejected = false;

            try {
                returns.complete(
                        rentalId,
                        actualReturn,
                        12500,
                        new BigDecimal("101.00")
                );
            } catch (IllegalArgumentException expected) {
                fuelRejected = true;
            }

            require(fuelRejected,
                    "Invalid fuel level was accepted");
            passed++;
            System.out.println(
                    "PASS: Invalid fuel level rejected"
            );

            // Failed attempts must leave all three records
            // in their original active/picked-up/rented states.
            try (Session session = factory.openSession()) {
                Rental rental = session.get(Rental.class, rentalId);
                Reservation reservation = session.get(
                        Reservation.class, reservationId
                );
                Vehicle vehicle = session.get(
                        Vehicle.class, vehicleId
                );

                require(
                        rental.getStatus() == Rental.Status.ACTIVE
                        && rental.getActualReturnAt() == null
                        && reservation.getStatus()
                                == Reservation.Status.PICKED_UP
                        && vehicle.getStatus()
                                == Vehicle.Status.RENTED,
                        "Failed return changed database state"
                );
            }

            passed++;
            System.out.println(
                    "PASS: Invalid returns preserve database state"
            );

            Long extraSettingsId;
            try (Session session = factory.openSession()) {
                Transaction tx = session.beginTransaction();
                extraSettingsId = BillingTestSettings.add(session);
                tx.commit();
            }
            try {
                boolean rejected = false;
                try {
                    returns.complete(rentalId, actualReturn, 12500, new BigDecimal("60.00"));
                } catch (IllegalStateException expected) {
                    rejected = "Exactly one agency settings record is required".equals(expected.getMessage());
                }
                require(rejected, "Invalid billing settings did not stop the return");

                try (Session session = factory.openSession()) {
                    Rental rental = session.get(Rental.class, rentalId);
                    Reservation reservation = session.get(Reservation.class, reservationId);
                    Vehicle vehicle = session.get(Vehicle.class, vehicleId);
                    require(rental.getStatus() == Rental.Status.ACTIVE && rental.getActualReturnAt() == null
                                    && reservation.getStatus() == Reservation.Status.PICKED_UP
                                    && vehicle.getStatus() == Vehicle.Status.RENTED && vehicle.getMileage() == 12000,
                            "Billing failure did not roll back the return");
                }
                require(new HibernateInvoiceService().getInvoiceIdForRental(rentalId) == null,
                        "Failed return issued an invoice");
                passed++;
                System.out.println("PASS: Billing failure rolls back return, vehicle state, and invoice");
            } finally {
                try (Session session = factory.openSession()) {
                    Transaction tx = session.beginTransaction();
                    delete(session, "agency_settings", extraSettingsId);
                    tx.commit();
                }
            }

            invoiceId = returns.complete(
                    rentalId,
                    actualReturn,
                    12500,
                    new BigDecimal("60.00")
            );

            passed++;
            System.out.println(
                    "PASS: Valid return transaction committed"
            );

            try (Session session = factory.openSession()) {
                Rental rental = session.get(Rental.class, rentalId);
                Reservation reservation = session.get(
                        Reservation.class, reservationId
                );
                Vehicle vehicle = session.get(
                        Vehicle.class, vehicleId
                );

                require(
                        rental.getStatus() == Rental.Status.RETURNED,
                        "Rental not marked RETURNED"
                );
                passed++;
                System.out.println(
                        "PASS: Rental status RETURNED"
                );

                require(
                        reservation.getStatus()
                                == Reservation.Status.COMPLETED,
                        "Reservation not marked COMPLETED"
                );
                passed++;
                System.out.println(
                        "PASS: Reservation status COMPLETED"
                );

                require(
                        vehicle.getStatus()
                                == Vehicle.Status.AVAILABLE,
                        "Vehicle not marked AVAILABLE"
                );
                passed++;
                System.out.println(
                        "PASS: Vehicle status AVAILABLE"
                );

                require(
                        actualReturn.equals(rental.getActualReturnAt())
                        && rental.getReturnMileage() != null
                        && rental.getReturnMileage() == 12500
                        && rental.getReturnFuelLevel().compareTo(
                                new BigDecimal("60.00")
                        ) == 0,
                        "Return data was not preserved"
                );
                passed++;
                System.out.println(
                        "PASS: Return timestamp, mileage and fuel"
                );

                require(
                        vehicle.getMileage() == 12500,
                        "Vehicle odometer was not updated"
                );
                passed++;
                System.out.println(
                        "PASS: Vehicle odometer updated"
                );
            }

            boolean duplicateRejected = false;

            try {
                returns.complete(
                        rentalId,
                        actualReturn.plusHours(1),
                        12600,
                        new BigDecimal("55.00")
                );
            } catch (IllegalStateException expected) {
                duplicateRejected = true;
            }

            require(
                    duplicateRejected,
                    "Duplicate return was accepted"
            );
            passed++;
            System.out.println(
                    "PASS: Duplicate return rejected"
            );

            require(passed == 14,
                    "Expected 14 checks, got " + passed);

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
                "Hibernate Rental return: "
                + passed + " passed, 0 failed"
        );
    }
}
