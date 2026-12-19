package ma.uir.awd.dao;

import java.util.List;



import ma.uir.awd.entity.AgencySettings;

public final class AgencySettingsDao implements IAgencySettingsDao {

    public AgencySettingsDao() {
    }

    @Override
    public AgencySettings findCurrent(IDataSession session) {
        List<AgencySettings> rows = session.query(QueryKey.AGENCY_SETTINGS, AgencySettings.class)
                .setMaxResults(2)
                .getResultList();
        if (rows.size() > 1) {
            throw new IllegalStateException("Exactly one agency settings record is required");
        }
        return rows.isEmpty() ? null : rows.get(0);
    }

    @Override
    public void lockForUpdate(IDataSession session) {
        // The migration provides a stable row to lock even before settings exist.
        List<?> rows = session.nativeQuery(QueryKey.AGENCY_SETTINGS_LOCK).getResultList();
        if (rows.isEmpty()) {
            throw new IllegalStateException("The billing settings migration must be applied");
        }
    }
}
