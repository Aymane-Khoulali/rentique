package ma.uir.awd.dao;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;

import org.hibernate.Session;

public final class RevenueDao {

    private RevenueDao() {
    }

    public record InvoiceGroup(YearMonth month, Long categoryId, String categoryName,
                               long invoiceCount, BigDecimal billedTotal) {
    }

    public static List<InvoiceGroup> summarizeIssuedInvoices(Session session) {
        return session.createQuery("""
                select year(i.issuedAt), month(i.issuedAt), c.id, c.name, count(i.id), sum(i.grandTotal)
                from Invoice i
                join i.rental r
                join r.reservation booking
                join booking.vehicle v
                join v.category c
                group by year(i.issuedAt), month(i.issuedAt), c.id, c.name
                order by year(i.issuedAt) desc, month(i.issuedAt) desc, c.name, c.id
                """, Object[].class)
                .getResultList()
                .stream()
                .map(row -> new InvoiceGroup(
                        YearMonth.of((Integer) row[0], (Integer) row[1]),
                        (Long) row[2], (String) row[3], (Long) row[4], (BigDecimal) row[5]))
                .toList();
    }
}
