package ma.uir.awd.metier.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import ma.uir.awd.config.HibernateUtil;
import ma.uir.awd.entity.AgencySettings;
import ma.uir.awd.entity.Invoice;
import ma.uir.awd.entity.Rental;
import ma.uir.awd.entity.Reservation;
import ma.uir.awd.entity.ReservationEquipment;
import ma.uir.awd.metier.service.InvoiceService;

import org.hibernate.LockMode;
import org.hibernate.Session;
import org.hibernate.Transaction;

public final class HibernateInvoiceService
        implements InvoiceService {

    private static final BigDecimal ZERO =
            new BigDecimal("0.00");

    private static final BigDecimal HUNDRED =
            new BigDecimal("100");

    @Override
    public Long generateInvoice(Long rentalId) {
        validateId(rentalId, "Rental");

        try (Session session =
                HibernateUtil.getSessionFactory().openSession()) {

            Transaction tx = session.beginTransaction();

            try {
                // Serialize invoice generation for this rental.
                Rental rental = session.get(
                        Rental.class,
                        rentalId,
                        LockMode.PESSIMISTIC_WRITE
                );

                if (rental == null) {
                    throw new IllegalStateException(
                            "Rental not found"
                    );
                }

                if (rental.getStatus() != Rental.Status.RETURNED
                        || rental.getActualReturnAt() == null) {
                    throw new IllegalStateException(
                            "Only returned rentals can be invoiced"
                    );
                }

                Reservation reservation =
                        rental.getReservation();

                if (reservation.getStatus()
                        != Reservation.Status.COMPLETED) {
                    throw new IllegalStateException(
                            "Reservation must be completed"
                    );
                }

                Long existing = session.createQuery(
                        "select i.id from Invoice i "
                      + "where i.rental.id = :rentalId",
                        Long.class
                )
                .setParameter("rentalId", rentalId)
                .uniqueResult();

                if (existing != null) {
                    throw new IllegalStateException(
                            "Rental already has an invoice"
                    );
                }

                List<AgencySettings> settingsRows =
                        session.createQuery(
                                "from AgencySettings order by id",
                                AgencySettings.class
                        )
                        .setMaxResults(2)
                        .getResultList();

                if (settingsRows.size() != 1) {
                    throw new IllegalStateException(
                            "Exactly one agency settings record is required"
                    );
                }

                AgencySettings settings = settingsRows.get(0);

                BigDecimal vatRate = settings.getVatRate();
                BigDecimal lateRate = settings.getLateFeePerDay();

                if (vatRate == null
                        || vatRate.compareTo(BigDecimal.ZERO) < 0
                        || vatRate.compareTo(HUNDRED) > 0
                        || lateRate == null
                        || lateRate.compareTo(BigDecimal.ZERO) < 0) {
                    throw new IllegalStateException(
                            "Invalid billing settings"
                    );
                }

                int rentalDays = roundedUpDays(
                        reservation.getPickupDate(),
                        reservation.getPlannedReturnDate()
                );

                BigDecimal rentalSubtotal = money(
                        reservation.getAgreedDailyRate()
                                .multiply(
                                        BigDecimal.valueOf(rentalDays)
                                )
                );

                List<ReservationEquipment> equipmentItems =
                        session.createQuery(
                                "from ReservationEquipment re "
                              + "where re.reservation.id = :reservationId",
                                ReservationEquipment.class
                        )
                        .setParameter(
                                "reservationId",
                                reservation.getId()
                        )
                        .getResultList();

                BigDecimal equipmentSubtotal = ZERO;

                for (ReservationEquipment item : equipmentItems) {
                    if (item.getQuantity() <= 0
                            || item.getAgreedDailyPrice() == null
                            || item.getAgreedDailyPrice()
                                    .signum() < 0) {
                        throw new IllegalStateException(
                                "Invalid reservation equipment snapshot"
                        );
                    }

                    BigDecimal itemTotal =
                            item.getAgreedDailyPrice()
                                    .multiply(BigDecimal.valueOf(
                                            item.getQuantity()
                                    ))
                                    .multiply(BigDecimal.valueOf(
                                            rentalDays
                                    ));

                    equipmentSubtotal =
                            equipmentSubtotal.add(itemTotal);
                }

                equipmentSubtotal = money(equipmentSubtotal);

                int lateDays = 0;

                LocalDateTime plannedReturn =
                        rental.getPlannedReturnAt();

                LocalDateTime actualReturn =
                        rental.getActualReturnAt();

                if (actualReturn.isAfter(plannedReturn)) {
                    lateDays = roundedUpDays(
                            plannedReturn,
                            actualReturn
                    );
                }

                BigDecimal lateFeeTotal = money(
                        lateRate.multiply(
                                BigDecimal.valueOf(lateDays)
                        )
                );

                BigDecimal taxableSubtotal =
                        rentalSubtotal
                                .add(equipmentSubtotal)
                                .add(lateFeeTotal);

                BigDecimal vatAmount = money(
                        taxableSubtotal
                                .multiply(vatRate)
                                .divide(
                                        HUNDRED,
                                        4,
                                        RoundingMode.HALF_UP
                                )
                );

                BigDecimal grandTotal = money(
                        taxableSubtotal.add(vatAmount)
                );

                Invoice invoice = new Invoice(
                        rental,
                        rentalDays,
                        rentalSubtotal,
                        equipmentSubtotal,
                        lateFeeTotal,
                        money(lateRate),
                        money(vatRate),
                        vatAmount,
                        grandTotal,
                        LocalDateTime.now()
                );

                session.persist(invoice);
                session.flush();

                Long invoiceId = invoice.getId();

                tx.commit();
                return invoiceId;

            } catch (RuntimeException exception) {
                if (tx.isActive()) {
                    tx.rollback();
                }
                throw exception;
            }
        }
    }

    @Override
    public Long getInvoiceIdForRental(Long rentalId) {
        validateId(rentalId, "Rental");

        try (Session session =
                HibernateUtil.getSessionFactory().openSession()) {

            return session.createQuery(
                    "select i.id from Invoice i "
                  + "where i.rental.id = :rentalId",
                    Long.class
            )
            .setParameter("rentalId", rentalId)
            .uniqueResult();
        }
    }

    @Override
    public List<Long> getCustomerInvoiceIds(Long customerId) {
        validateId(customerId, "Customer");

        try (Session session =
                HibernateUtil.getSessionFactory().openSession()) {

            return session.createQuery(
                    "select i.id from Invoice i "
                  + "where i.rental.reservation.customer.id = :customerId "
                  + "order by i.issuedAt desc, i.id desc",
                    Long.class
            )
            .setParameter("customerId", customerId)
            .getResultList();
        }
    }

    @Override
    public List<Invoice> getCustomerInvoices(Long customerId) {
        validateId(customerId, "Customer");

        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery("""
                    select i from Invoice i
                    join fetch i.rental rental
                    join fetch rental.reservation reservation
                    join fetch reservation.vehicle
                    where reservation.customer.id = :customerId
                    order by i.issuedAt desc, i.id desc
                    """, Invoice.class)
                    .setParameter("customerId", customerId)
                    .getResultList();
        }
    }

    private static int roundedUpDays(
            LocalDateTime start,
            LocalDateTime end
    ) {
        if (start == null || end == null
                || !end.isAfter(start)) {
            throw new IllegalArgumentException(
                    "End must be after start"
            );
        }

        Duration duration = Duration.between(start, end);

        long wholeDays = duration.toDays();

        long days = duration.minusDays(wholeDays).isZero()
                ? wholeDays
                : wholeDays + 1;

        return Math.toIntExact(days);
    }

    private static BigDecimal money(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP);
    }

    private static void validateId(Long id, String label) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    label + " ID must be positive"
            );
        }
    }
}
