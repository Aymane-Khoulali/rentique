package ma.uir.awd.metier.service;

import ma.uir.awd.entity.AgencySettings;

public interface IAgencySettingsMetier {

    AgencySettings findCurrent();

    void saveBillingRates(String vatRate, String lateFeePerDay);
}
