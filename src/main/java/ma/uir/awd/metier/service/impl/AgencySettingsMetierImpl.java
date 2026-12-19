package ma.uir.awd.metier.service.impl;

import java.math.BigDecimal;
import java.util.regex.Pattern;

import ma.uir.awd.dao.IDataSession;
import ma.uir.awd.dao.IDataSession.Transaction;

import ma.uir.awd.dao.IUnitOfWorkDao;
import ma.uir.awd.dao.HibernateUnitOfWorkDao;
import ma.uir.awd.dao.AgencySettingsDao;
import ma.uir.awd.dao.IAgencySettingsDao;
import ma.uir.awd.entity.AgencySettings;
import ma.uir.awd.metier.service.IAgencySettingsMetier;

public final class AgencySettingsMetierImpl implements IAgencySettingsMetier {
    private static final IUnitOfWorkDao persistence = new HibernateUnitOfWorkDao();
    private static final IAgencySettingsDao agencySettingsDao = new AgencySettingsDao();

    private static final BigDecimal MAX_VAT = new BigDecimal("100.00");
    private static final BigDecimal MAX_LATE_FEE = new BigDecimal("99999999.99");
    private static final Pattern AMOUNT = Pattern.compile("[0-9]{1,8}(\\.[0-9]{1,2})?");

    @Override
    public AgencySettings findCurrent() {
        try (IDataSession session = persistence.open()) {
            return agencySettingsDao.findCurrent(session);
        }
    }

    @Override
    public void saveBillingRates(String vatRate, String lateFeePerDay) {
        BigDecimal vat = parse(vatRate, MAX_VAT, "VAT rate");
        BigDecimal lateFee = parse(lateFeePerDay, MAX_LATE_FEE, "Late fee per day");

        try (IDataSession session = persistence.open()) {
            Transaction transaction = session.beginTransaction();
            try {
                agencySettingsDao.lockForUpdate(session);
                AgencySettings settings = agencySettingsDao.findCurrent(session);
                if (settings == null) {
                    session.persist(new AgencySettings(vat, lateFee, "MAD"));
                } else {
                    settings.setVatRate(vat);
                    settings.setLateFeePerDay(lateFee);
                }
                transaction.commit();
            } catch (RuntimeException e) {
                if (transaction.isActive()) {
                    transaction.rollback();
                }
                throw e;
            }
        }
    }

    private static BigDecimal parse(String input, BigDecimal maximum, String field) {
        String value = input == null ? "" : input.strip();
        BigDecimal amount = AMOUNT.matcher(value).matches() ? new BigDecimal(value) : null;
        if (amount == null || amount.compareTo(maximum) > 0) {
            throw new IllegalArgumentException(
                    field + " must be between 0 and " + maximum.toPlainString()
                            + " with at most two decimal places.");
        }
        return amount.setScale(2);
    }
}
