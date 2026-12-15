package ma.uir.awd.config;

import java.math.BigDecimal;

import ma.uir.awd.entity.AgencySettings;
import org.hibernate.Session;

final class BillingTestSettings {

    private BillingTestSettings() {}

    static Long ensurePresent(Session session) {
        long count = session.createQuery("select count(settings.id) from AgencySettings settings", Long.class)
                .getSingleResult();
        if (count > 1) {
            throw new IllegalStateException("Test database has multiple agency settings records");
        }
        return count == 0 ? add(session) : null;
    }

    static Long add(Session session) {
        AgencySettings settings = new AgencySettings(new BigDecimal("20.00"), new BigDecimal("100.00"), "MAD");
        session.persist(settings);
        return settings.getId();
    }
}
