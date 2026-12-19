package ma.uir.awd.dao;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;



public final class RevenueDao implements IRevenueDao {

    public RevenueDao() {
    }

    @Override
    public List<InvoiceGroup> summarizeIssuedInvoices(IDataSession session) {
        return session.query(QueryKey.REVENUE_GROUPS, Object[].class)
                .getResultList()
                .stream()
                .map(row -> new InvoiceGroup(
                        YearMonth.of((Integer) row[0], (Integer) row[1]),
                        (Long) row[2], (String) row[3], (Long) row[4], (BigDecimal) row[5]))
                .toList();
    }
}
