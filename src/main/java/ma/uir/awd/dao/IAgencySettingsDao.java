package ma.uir.awd.dao;


import ma.uir.awd.entity.AgencySettings;

public interface IAgencySettingsDao {
    AgencySettings findCurrent(IDataSession session);
    void lockForUpdate(IDataSession session);
}
