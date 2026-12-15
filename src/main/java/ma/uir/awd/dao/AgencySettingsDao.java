package ma.uir.awd.dao;

import java.util.List;

import org.hibernate.Session;

import ma.uir.awd.entity.AgencySettings;

public final class AgencySettingsDao {

    private AgencySettingsDao() {
    }

    public static AgencySettings findCurrent(Session session) {
        List<AgencySettings> rows = session.createQuery(
                "from AgencySettings order by id", AgencySettings.class)
                .setMaxResults(2)
                .getResultList();
        if (rows.size() > 1) {
            throw new IllegalStateException("Exactly one agency settings record is required");
        }
        return rows.isEmpty() ? null : rows.get(0);
    }

    public static void lockForUpdate(Session session) {
        // The migration provides a stable row to lock even before settings exist.
        List<?> rows = session.createNativeQuery("""
                SELECT id FROM schema_metadata
                WHERE metadata_key = 'agency_settings_write_lock' FOR UPDATE
                """).getResultList();
        if (rows.isEmpty()) {
            throw new IllegalStateException("The billing settings migration must be applied");
        }
    }
}
