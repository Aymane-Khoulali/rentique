package ma.uir.awd.entity;

import java.math.BigDecimal;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Table;

@Entity
@Table(name = "agency_settings")
public class AgencySettings {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @Column(
            name = "vat_rate",
            nullable = false,
            precision = 5,
            scale = 2
    )
    private BigDecimal vatRate;

    @Column(
            name = "late_fee_per_day",
            nullable = false,
            precision = 10,
            scale = 2
    )
    private BigDecimal lateFeePerDay;

    @Column(
            name = "currency_code",
            nullable = false,
            length = 3
    )
    private String currencyCode = "MAD";

    protected AgencySettings() {
    }

    public AgencySettings(
            BigDecimal vatRate,
            BigDecimal lateFeePerDay,
            String currencyCode
    ) {
        this.vatRate = vatRate;
        this.lateFeePerDay = lateFeePerDay;
        this.currencyCode = currencyCode;
    }

    public Long getId() {
        return id;
    }

    public BigDecimal getVatRate() {
        return vatRate;
    }

    public void setVatRate(BigDecimal vatRate) {
        this.vatRate = vatRate;
    }

    public BigDecimal getLateFeePerDay() {
        return lateFeePerDay;
    }

    public void setLateFeePerDay(BigDecimal lateFeePerDay) {
        this.lateFeePerDay = lateFeePerDay;
    }

    public String getCurrencyCode() {
        return currencyCode;
    }

    public void setCurrencyCode(String currencyCode) {
        this.currencyCode = currencyCode;
    }
}
