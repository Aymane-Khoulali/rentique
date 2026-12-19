package ma.uir.awd.config;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import ma.uir.awd.entity.AgencySettings;
import ma.uir.awd.entity.Equipment;
import ma.uir.awd.entity.Reservation;
import ma.uir.awd.entity.ReservationEquipment;
import ma.uir.awd.entity.Invoice;
import ma.uir.awd.entity.User;
import ma.uir.awd.entity.Vehicle;
import ma.uir.awd.entity.VehicleCategory;
import ma.uir.awd.metier.service.IAgencySettingsMetier;
import ma.uir.awd.metier.service.InvoiceService;
import ma.uir.awd.metier.service.IRevenueMetier;
import ma.uir.awd.metier.service.IRevenueMetier.RevenueRow;
import ma.uir.awd.metier.service.IRevenueMetier.Totals;
import ma.uir.awd.metier.service.RentalService;
import ma.uir.awd.metier.service.impl.AgencySettingsMetierImpl;
import ma.uir.awd.metier.service.impl.HibernateInvoiceService;
import ma.uir.awd.metier.service.impl.HibernateRentalService;
import ma.uir.awd.metier.service.impl.HibernateReservationService;
import ma.uir.awd.metier.service.impl.RevenueMetierImpl;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;

public final class HibernateInvoiceGenerationServiceTest {

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void delete(Session session, String table, Long id) {
        if (id != null) {
            session.createNativeQuery(
                    "DELETE FROM " + table + " WHERE id = :id"
            ).setParameter("id", id).executeUpdate();
        }
    }

    private static BigDecimal money(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    private static Totals totalsFor(List<RevenueRow> rows, String label) {
        return rows.stream()
                .filter(row -> label.equals(row.label()))
                .findFirst()
                .map(RevenueRow::totals)
                .orElse(new Totals(0, new BigDecimal("0.00")));
    }

    public static void main(String[] args) throws Exception {
        String suffix = UUID.randomUUID()
                .toString().substring(0, 8);

        SessionFactory factory = HibernateUtil.getSessionFactory();

        Long settingsId = null;
        Long categoryId = null;
        Long vehicleId = null;
        Long customerId = null;
        Long otherCustomerId = null;
        Long agentId = null;
        Long reservationId = null;
        Long rentalId = null;
        Long invoiceId = null;
        Long equipmentId = null;
        Long reservationEquipmentId = null;

        boolean createdSettings = false;
        int passed = 0;

        BigDecimal originalVat = null;
        BigDecimal originalLateFee = null;
        BigDecimal vatRate = new BigDecimal("17.50");
        BigDecimal lateRate = new BigDecimal("42.25");
        IAgencySettingsMetier billing = new AgencySettingsMetierImpl();

        LocalDateTime pickup =
                LocalDateTime.of(2027, 9, 10, 10, 0);
        LocalDateTime plannedReturn =
                pickup.plusDays(5);
        LocalDateTime actualReturn =
                plannedReturn.plusHours(2);

        try {
            try (Session session = factory.openSession()) {
                Transaction tx = session.beginTransaction();
                try {
                    List<AgencySettings> existing =
                            session.createQuery(
                                    "from AgencySettings order by id",
                                    AgencySettings.class
                            ).getResultList();

                    require(existing.size() <= 1,
                            "Expected at most one agency settings row");

                    AgencySettings settings;

                    if (existing.isEmpty()) {
                        settings = new AgencySettings(
                                new BigDecimal("20.00"),
                                new BigDecimal("100.00"),
                                "MAD"
                        );
                        session.persist(settings);
                        createdSettings = true;
                    } else {
                        settings = existing.get(0);
                    }

                    require(
                            settings.getVatRate() != null
                            && settings.getLateFeePerDay() != null,
                            "Billing settings missing"
                    );

                    originalVat = settings.getVatRate();
                    originalLateFee = settings.getLateFeePerDay();

                    VehicleCategory category =
                            new VehicleCategory(
                                    "Invoice " + suffix,
                                    "Billing integration fixture"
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
                            new BigDecimal("350.00"),
                            12000
                    );
                    session.persist(vehicle);

                    Equipment equipment = new Equipment(
                            "GPS-" + suffix,
                            new BigDecimal("40.00"),
                            Equipment.Kind.PHYSICAL
                    );
                    session.persist(equipment);

                    User customer = new User(
                            "Invoice Test Customer",
                            "inv-c-" + suffix + "@example.invalid",
                            "TEST_ONLY_NOT_A_REAL_PASSWORD_HASH",
                            User.Role.CUSTOMER,
                            LocalDateTime.now()
                    );
                    session.persist(customer);
                    User otherCustomer = new User(
                            "Other Invoice Test Customer", "inv-other-" + suffix + "@example.invalid",
                            "TEST_ONLY_NOT_A_REAL_PASSWORD_HASH", User.Role.CUSTOMER, LocalDateTime.now()
                    );
                    session.persist(otherCustomer);

                    User agent = new User(
                            "Invoice Test Agent",
                            "inv-a-" + suffix + "@example.invalid",
                            "TEST_ONLY_NOT_A_REAL_PASSWORD_HASH",
                            User.Role.AGENT,
                            LocalDateTime.now()
                    );
                    session.persist(agent);

                    session.flush();

                    settingsId = settings.getId();
                    categoryId = category.getId();
                    vehicleId = vehicle.getId();
                    equipmentId = equipment.getId();
                    customerId = customer.getId();
                    otherCustomerId = otherCustomer.getId();
                    agentId = agent.getId();

                    tx.commit();

                } catch (RuntimeException | AssertionError e) {
                    if (tx.isActive()) {
                        tx.rollback();
                    }
                    throw e;
                }
            }

            passed++;
            System.out.println("PASS: Billing fixtures prepared");

            HibernateReservationService reservations =
                    new HibernateReservationService();

            reservationId = reservations.createReservation(
                    customerId, vehicleId, pickup, plannedReturn
            );
            // Snapshot the equipment price at reservation time.
            try (Session session = factory.openSession()) {
                Transaction tx = session.beginTransaction();

                try {
                    Reservation reservation = session.get(
                            Reservation.class, reservationId
                    );

                    Equipment equipment = session.get(
                            Equipment.class, equipmentId
                    );

                    ReservationEquipment selected =
                            new ReservationEquipment(
                                    reservation,
                                    equipment,
                                    2,
                                    equipment.getDailyPrice()
                            );

                    session.persist(selected);

                    // Change the catalog price afterwards.
                    equipment.setDailyPrice(
                            new BigDecimal("99.00")
                    );

                    session.flush();
                    reservationEquipmentId = selected.getId();
                    tx.commit();

                } catch (RuntimeException e) {
                    if (tx.isActive()) {
                        tx.rollback();
                    }
                    throw e;
                }
            }

            reservations.confirmReservation(reservationId);

            RentalService rentals = new HibernateRentalService();
            rentalId = rentals.startRental(
                    reservationId,
                    agentId,
                    pickup,
                    12000,
                    new BigDecimal("90.00")
            );

            require(rentalId != null, "Rental was not created");
            passed++;
            System.out.println("PASS: Rental started");

            InvoiceService invoices = new HibernateInvoiceService();

            boolean earlyInvoiceRejected = false;
            try {
                invoices.generateInvoice(rentalId);
            } catch (IllegalStateException expected) {
                earlyInvoiceRejected = true;
            }

            require(
                    earlyInvoiceRejected,
                    "Invoice generated before return"
            );
            passed++;
            System.out.println(
                    "PASS: Invoicing active rental rejected"
            );

            boolean invalidRateRejected = false;
            try {
                billing.saveBillingRates("18.123", "30.00");
            } catch (IllegalArgumentException expected) {
                invalidRateRejected = true;
            }
            AgencySettings before = billing.findCurrent();
            require(invalidRateRejected && before.getVatRate().compareTo(originalVat) == 0
                            && before.getLateFeePerDay().compareTo(originalLateFee) == 0,
                    "Invalid settings changed saved rates");
            billing.saveBillingRates(vatRate.toPlainString(), lateRate.toPlainString());
            passed++;
            System.out.println("PASS: Billing rates updated after validating both inputs");

            IRevenueMetier revenue = new RevenueMetierImpl();
            var revenueBefore = revenue.summarize();

            // Two staff requests try to complete the same return.
            ExecutorService executor =
                    Executors.newFixedThreadPool(2);

            CountDownLatch ready = new CountDownLatch(2);
            CountDownLatch start = new CountDownLatch(1);

            final Long completedRentalId = rentalId;

            try {
                java.util.concurrent.Callable<Long> task = () -> {
                    ready.countDown();

                    if (!start.await(10, TimeUnit.SECONDS)) {
                        throw new IllegalStateException(
                                "Start signal timed out"
                        );
                    }

                    try {
                        return new HibernateRentalService().completeRental(
                                completedRentalId, actualReturn, 12500, new BigDecimal("70.00"));
                    } catch (IllegalStateException expected) {
                        return null;
                    }
                };

                Future<Long> first = executor.submit(task);
                Future<Long> second = executor.submit(task);

                require(
                        ready.await(10, TimeUnit.SECONDS),
                        "Workers did not become ready"
                );

                start.countDown();

                Long firstResult =
                        first.get(20, TimeUnit.SECONDS);

                Long secondResult =
                        second.get(20, TimeUnit.SECONDS);

                require(
                        (firstResult == null)
                                != (secondResult == null),
                        "Exactly one return and invoice attempt must succeed"
                );

                invoiceId = firstResult != null
                        ? firstResult
                        : secondResult;

                passed++;
                System.out.println(
                        "PASS: Concurrent returns issued exactly one invoice"
                );

            } finally {
                start.countDown();
                executor.shutdownNow();
            }

            require(invoiceId != null, "Invoice ID missing");
            passed++;
            System.out.println("PASS: Invoice generated by return");

            try (Session session = factory.openSession()) {
                Invoice invoice = session.get(Invoice.class, invoiceId);

                require(invoice != null, "Invoice not persisted");

                require(invoice.getRentalDays() == 5,
                        "Contractual day count incorrect");
                passed++;
                System.out.println("PASS: Five contractual rental days");

                BigDecimal rentalSubtotal =
                        new BigDecimal("1750.00");

                require(
                        invoice.getRentalSubtotal()
                                .compareTo(rentalSubtotal) == 0,
                        "Rental subtotal incorrect"
                );
                passed++;
                System.out.println("PASS: Rental subtotal 1750.00");

                BigDecimal expectedEquipmentSubtotal =
                        new BigDecimal("400.00");

                require(
                        invoice.getEquipmentSubtotal()
                                .compareTo(expectedEquipmentSubtotal) == 0,
                        "Equipment subtotal incorrect"
                );
                passed++;
                System.out.println(
                        "PASS: Equipment subtotal 400.00 MAD"
                );

                Equipment equipment = session.get(
                        Equipment.class, equipmentId
                );

                ReservationEquipment selected = session.get(
                        ReservationEquipment.class,
                        reservationEquipmentId
                );

                require(
                        equipment.getDailyPrice().compareTo(
                                new BigDecimal("99.00")
                        ) == 0
                        && selected.getAgreedDailyPrice().compareTo(
                                new BigDecimal("40.00")
                        ) == 0,
                        "Equipment price snapshot changed"
                );
                passed++;
                System.out.println(
                        "PASS: Equipment agreed price preserved"
                );

                BigDecimal expectedLateFee = money(lateRate);

                require(
                        invoice.getLateFeeTotal()
                                .compareTo(expectedLateFee) == 0,
                        "Two-hour delay should charge one late day"
                );
                passed++;
                System.out.println(
                        "PASS: Partial late day charged correctly"
                );

                BigDecimal taxable =
                        rentalSubtotal
                                .add(expectedEquipmentSubtotal)
                                .add(expectedLateFee);

                BigDecimal expectedVAT = money(
                        taxable.multiply(vatRate)
                                .divide(new BigDecimal("100"))
                );

                BigDecimal expectedTotal =
                        money(taxable.add(expectedVAT));

                require(
                        invoice.getVatAmount()
                                .compareTo(expectedVAT) == 0,
                        "VAT calculation incorrect"
                );
                passed++;
                System.out.println("PASS: VAT calculation");

                require(
                        invoice.getGrandTotal()
                                .compareTo(expectedTotal) == 0,
                        "Grand total incorrect"
                );
                passed++;
                System.out.println(
                        "PASS: Grand total " + expectedTotal + " MAD"
                );

                require(
                        invoice.getVatRateSnapshot()
                                .compareTo(vatRate) == 0
                        && invoice.getLateFeeRateSnapshot()
                                .compareTo(lateRate) == 0,
                        "Billing settings snapshots incorrect"
                );
                passed++;
                System.out.println(
                        "PASS: VAT and late-fee snapshots preserved"
                );
            }

            billing.saveBillingRates("9.00", "14.00");
            String issueMonth;
            Totals newInvoice;
            try (Session session = factory.openSession()) {
                Invoice issued = session.get(Invoice.class, invoiceId);
                require(issued.getVatRateSnapshot().compareTo(vatRate) == 0
                                && issued.getLateFeeRateSnapshot().compareTo(lateRate) == 0,
                        "Editing billing settings changed an issued invoice");
                issueMonth = YearMonth.from(issued.getIssuedAt()).toString();
                newInvoice = new Totals(1, issued.getGrandTotal());
            }
            passed++;
            System.out.println("PASS: Issued invoice keeps its rates after settings change");

            var revenueAfter = revenue.summarize();
            Totals previousMonth = totalsFor(revenueBefore.byMonth(), issueMonth);
            require(revenueAfter.total().equals(revenueBefore.total().add(newInvoice))
                            && totalsFor(revenueAfter.byMonth(), issueMonth).equals(previousMonth.add(newInvoice))
                            && totalsFor(revenueAfter.byCategory(), "Invoice " + suffix).equals(newInvoice),
                    "The revenue dashboard must count the invoice once in its issue month and category");
            passed++;
            System.out.println("PASS: Revenue counts the invoice once by issue month and vehicle category");

            require(
                    invoiceId.equals(
                            invoices.getInvoiceIdForRental(rentalId)),
                    "Invoice lookup incorrect"
            );
            passed++;
            System.out.println("PASS: Invoice lookup by rental");

            require(
                    invoices.getCustomerInvoiceIds(customerId)
                            .contains(invoiceId),
                    "Invoice missing from customer history"
            );
            passed++;
            System.out.println("PASS: Customer invoice history");

            List<Invoice> customerInvoices = invoices.getCustomerInvoices(customerId);
            require(customerInvoices.size() == 1 && invoiceId.equals(customerInvoices.get(0).getId()),
                    "Customer should see the issued invoice");
            require("Corolla".equals(customerInvoices.get(0).getRental().getReservation().getVehicle().getModel()),
                    "Invoice vehicle details should be available after closing the Hibernate session");
            require(invoices.getCustomerInvoices(otherCustomerId).isEmpty(),
                    "A different customer must not see the issued invoice");
            passed++;
            System.out.println("PASS: Customer invoice details and ownership");

            boolean duplicateRejected = false;
            try {
                invoices.generateInvoice(rentalId);
            } catch (IllegalStateException expected) {
                duplicateRejected = true;
            }

            require(duplicateRejected,
                    "Duplicate invoice generation accepted");
            passed++;
            System.out.println("PASS: Duplicate invoice rejected");

            require(passed == 20,
                    "Expected 20 checks; found " + passed);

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
                                    "reservation_equipment",
                                    reservationEquipmentId
                            );
                            delete(session, "reservations", reservationId);
                            delete(session, "equipment", equipmentId);
                            delete(session, "vehicles", vehicleId);
                            delete(session, "users", customerId);
                            delete(session, "users", otherCustomerId);
                            delete(session, "users", agentId);
                            delete(session, "vehicle_categories", categoryId);

                            if (createdSettings) {
                                delete(
                                        session,
                                        "agency_settings",
                                        settingsId
                                );
                            } else {
                                AgencySettings settings = session.get(AgencySettings.class, settingsId);
                                settings.setVatRate(originalVat);
                                settings.setLateFeePerDay(originalLateFee);
                            }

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
                "Hibernate Invoice generation: "
                + passed + " passed, 0 failed"
        );
    }
}
