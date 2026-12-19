package ma.uir.awd.metier.service.impl;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;

import org.hibernate.Session;

import ma.uir.awd.config.HibernateUtil;
import ma.uir.awd.dao.RevenueDao;
import ma.uir.awd.dao.RevenueDao.InvoiceGroup;
import ma.uir.awd.metier.service.IRevenueMetier;

public final class RevenueMetierImpl implements IRevenueMetier {

    private record Category(Long id, String name) {
    }

    @Override
    public Summary summarize() {
        Map<YearMonth, Totals> byMonth = new LinkedHashMap<>();
        Map<Category, Totals> byCategory = new LinkedHashMap<>();
        Totals total = new Totals(0, new BigDecimal("0.00"));

        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            for (InvoiceGroup group : RevenueDao.summarizeIssuedInvoices(session)) {
                Totals amount = new Totals(group.invoiceCount(), group.billedTotal());
                byMonth.merge(group.month(), amount, Totals::add);
                byCategory.merge(new Category(group.categoryId(), group.categoryName()), amount, Totals::add);
                total = total.add(amount);
            }
        }

        return new Summary(
                total,
                byMonth.entrySet().stream()
                        .map(row -> new RevenueRow(row.getKey().toString(), row.getValue()))
                        .toList(),
                byCategory.entrySet().stream()
                        .sorted(Map.Entry.comparingByKey(Comparator.comparing(Category::name)
                                .thenComparing(Category::id)))
                        .map(row -> new RevenueRow(row.getKey().name(), row.getValue()))
                        .toList());
    }
}
