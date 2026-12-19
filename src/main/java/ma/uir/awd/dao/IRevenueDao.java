package ma.uir.awd.dao;

import java.util.List;

import java.math.BigDecimal;
import java.time.YearMonth;

public interface IRevenueDao {
    public record InvoiceGroup(YearMonth month, Long categoryId, String categoryName,
                               long invoiceCount, BigDecimal billedTotal) {
    }


    List<InvoiceGroup> summarizeIssuedInvoices(IDataSession session);
}
