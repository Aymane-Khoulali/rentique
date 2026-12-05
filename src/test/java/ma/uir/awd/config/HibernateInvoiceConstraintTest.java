package ma.uir.awd.config;

import java.math.BigDecimal;
import java.sql.SQLException;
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

public final class HibernateInvoiceConstraintTest {

    private HibernateInvoiceConstraintTest() {
    }

    private static final LocalDateTime PICKUP =
            LocalDateTime.of(2027, 1, 10, 9, 30);

    private static final LocalDateTime RETURN =
            LocalDateTime.of(2027, 1, 13, 18, 0);

    private static final LocalDateTime ISSUED =
            LocalDateTime.of(2027, 1, 13, 19, 0);

    public static void main(String[] args) {
        try {
            SessionFactory factory =
                    HibernateUtil.getSessionFactory();

            String[] scenarios = {
                    "DUPLICATE",
                    "ZERO_RENTAL_DAYS",
                    "NEGATIVE_RENTAL_SUBTOTAL",
                    "NEGATIVE_EQUIPMENT_SUBTOTAL",
                    "NEGATIVE_LATE_FEE_TOTAL",
                    "NEGATIVE_LATE_FEE_RATE",
                    "VAT_ABOVE_100",
                    "NEGATIVE_VAT_RATE",
                    "NEGATIVE_VAT_AMOUNT",
                    "NEGATIVE_GRAND_TOTAL"
            };

            int passed = 0;

            for (String scenario : scenarios) {
                verify(factory, scenario);
                passed++;
            }

            if (passed != 10) {
                throw new AssertionError(
                        "Expected 10 checks, got " + passed
                );
            }

            System.out.println(
                    "Hibernate Invoice constraints: "
                            + passed + " passed, 0 failed"
            );

        } finally {
            HibernateUtil.shutdown();
        }
    }

    private static Rental createRental(Session session) {
        String suffix = UUID.randomUUID()
                .toString()
                .substring(0, 8)
                .toUpperCase();

        LocalDateTime created =
                LocalDateTime.of(2026, 12, 5, 10, 0);

        VehicleCategory category = new VehicleCategory(
                "Invoice Constraint " + suffix,
                "Temporary integration test"
        );
        session.persist(category);

        Vehicle vehicle = new Vehicle(
                category,
                "Toyota",
                "Corolla",
                "IC-" + suffix,
                Vehicle.FuelType.HYBRID,
                Vehicle.Gearbox.AUTOMATIC,
                5,
                new BigDecimal("650.00"),
                20000
        );
        session.persist(vehicle);

        User customer = new User(
                "Synthetic Invoice Customer",
                "ic-customer-" + suffix.toLowerCase()
                        + "@example.invalid",
                "TEST_ONLY_NOT_A_REAL_PASSWORD_HASH",
                User.Role.CUSTOMER,
                created
        );
        session.persist(customer);

        User agent = new User(
                "Synthetic Invoice Agent",
                "ic-agent-" + suffix.toLowerCase()
                        + "@example.invalid",
                "TEST_ONLY_NOT_A_REAL_PASSWORD_HASH",
                User.Role.AGENT,
                created
        );
        session.persist(agent);

        Reservation reservation = new Reservation(
                customer,
                vehicle,
                PICKUP,
                RETURN,
                new BigDecimal("650.00"),
                created
        );
        session.persist(reservation);

        Rental rental = new Rental(
                reservation,
                agent,
                PICKUP,
                RETURN,
                20000,
                new BigDecimal("85.00")
        );
        session.persist(rental);

        session.flush();

        return rental;
    }

    private static Invoice newInvoice(Rental rental) {
        return new Invoice(
                rental,
                3,
                new BigDecimal("1950.00"),
                new BigDecimal("150.00"),
                new BigDecimal("100.00"),
                new BigDecimal("50.00"),
                new BigDecimal("20.00"),
                new BigDecimal("440.00"),
                new BigDecimal("2640.00"),
                ISSUED
        );
    }

    private static void verify(
            SessionFactory factory,
            String scenario
    ) {
        int expectedError =
                "DUPLICATE".equals(scenario) ? 1062 : 3819;

        boolean rejected = false;

        try (Session session = factory.openSession()) {
            Transaction transaction =
                    session.beginTransaction();

            try {
                Rental rental = createRental(session);
                Invoice invoice = newInvoice(rental);

                switch (scenario) {
                    case "DUPLICATE":
                        session.persist(invoice);
                        session.flush();

                        session.persist(newInvoice(rental));
                        break;

                    case "ZERO_RENTAL_DAYS":
                        invoice.setRentalDays(0);
                        session.persist(invoice);
                        break;

                    case "NEGATIVE_RENTAL_SUBTOTAL":
                        invoice.setRentalSubtotal(
                                new BigDecimal("-1.00")
                        );
                        session.persist(invoice);
                        break;

                    case "NEGATIVE_EQUIPMENT_SUBTOTAL":
                        invoice.setEquipmentSubtotal(
                                new BigDecimal("-1.00")
                        );
                        session.persist(invoice);
                        break;

                    case "NEGATIVE_LATE_FEE_TOTAL":
                        invoice.setLateFeeTotal(
                                new BigDecimal("-1.00")
                        );
                        session.persist(invoice);
                        break;

                    case "NEGATIVE_LATE_FEE_RATE":
                        invoice.setLateFeeRateSnapshot(
                                new BigDecimal("-1.00")
                        );
                        session.persist(invoice);
                        break;

                    case "VAT_ABOVE_100":
                        invoice.setVatRateSnapshot(
                                new BigDecimal("101.00")
                        );
                        session.persist(invoice);
                        break;

                    case "NEGATIVE_VAT_RATE":
                        invoice.setVatRateSnapshot(
                                new BigDecimal("-1.00")
                        );
                        session.persist(invoice);
                        break;

                    case "NEGATIVE_VAT_AMOUNT":
                        invoice.setVatAmount(
                                new BigDecimal("-1.00")
                        );
                        session.persist(invoice);
                        break;

                    case "NEGATIVE_GRAND_TOTAL":
                        invoice.setGrandTotal(
                                new BigDecimal("-1.00")
                        );
                        session.persist(invoice);
                        break;

                    default:
                        throw new IllegalArgumentException(
                                "Unknown scenario: " + scenario
                        );
                }

                session.flush();

            } catch (RuntimeException exception) {
                rejected = containsSqlError(
                        exception,
                        expectedError
                );

                if (!rejected) {
                    throw exception;
                }

            } finally {
                if (transaction.isActive()) {
                    transaction.rollback();
                }
            }
        }

        if (!rejected) {
            throw new AssertionError(
                    "MySQL accepted invalid invoice: "
                            + scenario
            );
        }

        System.out.println(
                "PASS: Database rejected " + scenario
        );
    }

    private static boolean containsSqlError(
            Throwable exception,
            int expectedCode
    ) {
        Throwable current = exception;

        while (current != null) {
            if (current instanceof SQLException) {
                SQLException sqlException =
                        (SQLException) current;

                if (sqlException.getErrorCode()
                        == expectedCode) {
                    return true;
                }
            }

            current = current.getCause();
        }

        return false;
    }
}
