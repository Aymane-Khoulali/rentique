package ma.uir.awd.config;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import ma.uir.awd.entity.Invoice;
import ma.uir.awd.entity.Rental;
import ma.uir.awd.entity.Reservation;
import ma.uir.awd.entity.User;
import ma.uir.awd.entity.Vehicle;
import ma.uir.awd.entity.VehicleCategory;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;

public final class HibernateInvoiceRoundTripTest {

    private HibernateInvoiceRoundTripTest() {
    }

    private static void require(
            boolean condition,
            String message
    ) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static boolean sameAmount(
            BigDecimal actual,
            String expected
    ) {
        return actual != null
                && actual.compareTo(
                        new BigDecimal(expected)) == 0;
    }

    public static void main(String[] args) {
        String suffix = UUID.randomUUID()
                .toString()
                .substring(0, 8)
                .toUpperCase();

        LocalDateTime createdAt =
                LocalDateTime.of(
                        2026, 12, 5, 10, 0, 0, 123456000
                );

        LocalDateTime pickup =
                LocalDateTime.of(2027, 1, 10, 9, 30);

        LocalDateTime plannedReturn =
                LocalDateTime.of(2027, 1, 13, 18, 0);

        LocalDateTime issuedAt =
                LocalDateTime.of(
                        2027, 1, 13, 19, 15, 30, 654321000
                );

        Long categoryId = null;
        Long vehicleId = null;
        Long customerId = null;
        Long agentId = null;
        Long reservationId = null;
        Long rentalId = null;
        Long invoiceId = null;

        try {
            SessionFactory factory =
                    HibernateUtil.getSessionFactory();

            try (Session session = factory.openSession()) {
                Transaction transaction =
                        session.beginTransaction();

                try {
                    VehicleCategory category =
                            new VehicleCategory(
                                    "Invoice Test " + suffix,
                                    "Temporary invoice test category"
                            );
                    session.persist(category);

                    Vehicle vehicle = new Vehicle(
                            category,
                            "Toyota",
                            "Corolla",
                            "INV-" + suffix,
                            Vehicle.FuelType.HYBRID,
                            Vehicle.Gearbox.AUTOMATIC,
                            5,
                            new BigDecimal("650.00"),
                            20000
                    );
                    session.persist(vehicle);

                    User customer = new User(
                            "Synthetic Invoice Customer",
                            "invoice-customer-"
                                    + suffix.toLowerCase()
                                    + "@example.invalid",
                            "TEST_ONLY_NOT_A_REAL_PASSWORD_HASH",
                            User.Role.CUSTOMER,
                            createdAt
                    );
                    session.persist(customer);

                    User agent = new User(
                            "Synthetic Invoice Agent",
                            "invoice-agent-"
                                    + suffix.toLowerCase()
                                    + "@example.invalid",
                            "TEST_ONLY_NOT_A_REAL_PASSWORD_HASH",
                            User.Role.AGENT,
                            createdAt
                    );
                    session.persist(agent);

                    Reservation reservation =
                            new Reservation(
                                    customer,
                                    vehicle,
                                    pickup,
                                    plannedReturn,
                                    new BigDecimal("650.00"),
                                    createdAt
                            );
                    session.persist(reservation);

                    Rental rental = new Rental(
                            reservation,
                            agent,
                            pickup,
                            plannedReturn,
                            20000,
                            new BigDecimal("85.00")
                    );
                    session.persist(rental);

                    Invoice invoice = new Invoice(
                            rental,
                            3,
                            new BigDecimal("1950.00"),
                            new BigDecimal("150.00"),
                            new BigDecimal("100.00"),
                            new BigDecimal("50.00"),
                            new BigDecimal("20.00"),
                            new BigDecimal("440.00"),
                            new BigDecimal("2640.00"),
                            issuedAt
                    );
                    session.persist(invoice);
                    session.flush();

                    categoryId = category.getId();
                    vehicleId = vehicle.getId();
                    customerId = customer.getId();
                    agentId = agent.getId();
                    reservationId = reservation.getId();
                    rentalId = rental.getId();
                    invoiceId = invoice.getId();

                    require(
                            categoryId != null
                                    && vehicleId != null
                                    && customerId != null
                                    && agentId != null
                                    && reservationId != null
                                    && rentalId != null
                                    && invoiceId != null,
                            "Generated identifiers are missing"
                    );

                    System.out.println(
                            "PASS: Seven linked records inserted"
                    );

                    session.clear();

                    Invoice loaded =
                            session.get(Invoice.class, invoiceId);

                    require(
                            loaded != null,
                            "Invoice retrieval failed"
                    );

                    System.out.println(
                            "PASS: Invoice retrieved from MySQL"
                    );

                    require(
                            loaded.getRental().getId()
                                    .equals(rentalId),
                            "Invoice-to-Rental relationship mismatch"
                    );

                    System.out.println(
                            "PASS: Invoice-to-Rental relationship"
                    );

                    require(
                            loaded.getRental()
                                    .getReservation()
                                    .getId()
                                    .equals(reservationId)
                                    && loaded.getRental()
                                    .getAgent()
                                    .getId()
                                    .equals(agentId)
                                    && loaded.getRental()
                                    .getReservation()
                                    .getCustomer()
                                    .getId()
                                    .equals(customerId)
                                    && loaded.getRental()
                                    .getReservation()
                                    .getVehicle()
                                    .getId()
                                    .equals(vehicleId)
                                    && loaded.getRental()
                                    .getReservation()
                                    .getVehicle()
                                    .getCategory()
                                    .getId()
                                    .equals(categoryId),
                            "Invoice relationship chain mismatch"
                    );

                    System.out.println(
                            "PASS: Invoice relationship chain preserved"
                    );

                    require(
                            loaded.getRentalDays() == 3,
                            "Rental days mismatch"
                    );

                    System.out.println(
                            "PASS: Rental days preserved"
                    );

                    require(
                            sameAmount(
                                    loaded.getRentalSubtotal(),
                                    "1950.00")
                                    && sameAmount(
                                    loaded.getEquipmentSubtotal(),
                                    "150.00")
                                    && sameAmount(
                                    loaded.getLateFeeTotal(),
                                    "100.00"),
                            "Invoice subtotal mismatch"
                    );

                    System.out.println(
                            "PASS: Rental, equipment and late-fee totals"
                    );

                    require(
                            sameAmount(
                                    loaded.getLateFeeRateSnapshot(),
                                    "50.00")
                                    && sameAmount(
                                    loaded.getVatRateSnapshot(),
                                    "20.00"),
                            "Historical rate snapshot mismatch"
                    );

                    System.out.println(
                            "PASS: Late-fee and VAT snapshots preserved"
                    );

                    require(
                            sameAmount(
                                    loaded.getVatAmount(),
                                    "440.00")
                                    && sameAmount(
                                    loaded.getGrandTotal(),
                                    "2640.00"),
                            "Invoice tax or grand total mismatch"
                    );

                    System.out.println(
                            "PASS: VAT amount and grand total preserved"
                    );

                    require(
                            issuedAt.equals(loaded.getIssuedAt()),
                            "Invoice timestamp precision mismatch"
                    );

                    System.out.println(
                            "PASS: Invoice timestamp precision preserved"
                    );

                } finally {
                    if (transaction.isActive()) {
                        transaction.rollback();
                    }
                }
            }

            try (Session verification = factory.openSession()) {
                require(
                        verification.get(
                                Invoice.class, invoiceId) == null
                                && verification.get(
                                Rental.class, rentalId) == null
                                && verification.get(
                                Reservation.class,
                                reservationId) == null
                                && verification.get(
                                User.class, customerId) == null
                                && verification.get(
                                User.class, agentId) == null
                                && verification.get(
                                Vehicle.class, vehicleId) == null
                                && verification.get(
                                VehicleCategory.class,
                                categoryId) == null,
                        "Test records remained after rollback"
                );
            }

            System.out.println(
                    "PASS: Rollback removed all seven records"
            );

            System.out.println(
                    "Hibernate Invoice round-trip: "
                            + "10 passed, 0 failed"
            );

        } finally {
            HibernateUtil.shutdown();
        }
    }
}
