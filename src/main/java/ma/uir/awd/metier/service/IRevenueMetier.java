package ma.uir.awd.metier.service;

import java.math.BigDecimal;
import java.util.List;

public interface IRevenueMetier {

    record Totals(long invoiceCount, BigDecimal billedTotal) {
        public Totals add(Totals other) {
            return new Totals(invoiceCount + other.invoiceCount, billedTotal.add(other.billedTotal));
        }
    }

    record RevenueRow(String label, Totals totals) {
    }

    record Summary(Totals total, List<RevenueRow> byMonth, List<RevenueRow> byCategory) {
    }

    Summary summarize();
}
