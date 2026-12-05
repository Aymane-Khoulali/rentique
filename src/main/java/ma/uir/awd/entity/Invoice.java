package ma.uir.awd.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.FetchType;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.OneToOne;
import javax.persistence.Table;

@Entity
@Table(name = "invoices")
public class Invoice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "rental_id",
            nullable = false,
            unique = true
    )
    private Rental rental;

    @Column(name = "rental_days", nullable = false)
    private int rentalDays;

    @Column(
            name = "rental_subtotal",
            nullable = false,
            precision = 12,
            scale = 2
    )
    private BigDecimal rentalSubtotal;

    @Column(
            name = "equipment_subtotal",
            nullable = false,
            precision = 12,
            scale = 2
    )
    private BigDecimal equipmentSubtotal;

    @Column(
            name = "late_fee_total",
            nullable = false,
            precision = 12,
            scale = 2
    )
    private BigDecimal lateFeeTotal;

    @Column(
            name = "late_fee_rate_snapshot",
            nullable = false,
            precision = 10,
            scale = 2
    )
    private BigDecimal lateFeeRateSnapshot;

    @Column(
            name = "vat_rate_snapshot",
            nullable = false,
            precision = 5,
            scale = 2
    )
    private BigDecimal vatRateSnapshot;

    @Column(
            name = "vat_amount",
            nullable = false,
            precision = 12,
            scale = 2
    )
    private BigDecimal vatAmount;

    @Column(
            name = "grand_total",
            nullable = false,
            precision = 12,
            scale = 2
    )
    private BigDecimal grandTotal;

    @Column(name = "issued_at", nullable = false)
    private LocalDateTime issuedAt;

    protected Invoice() {
    }

    public Invoice(
            Rental rental,
            int rentalDays,
            BigDecimal rentalSubtotal,
            BigDecimal equipmentSubtotal,
            BigDecimal lateFeeTotal,
            BigDecimal lateFeeRateSnapshot,
            BigDecimal vatRateSnapshot,
            BigDecimal vatAmount,
            BigDecimal grandTotal,
            LocalDateTime issuedAt
    ) {
        this.rental = rental;
        this.rentalDays = rentalDays;
        this.rentalSubtotal = rentalSubtotal;
        this.equipmentSubtotal = equipmentSubtotal;
        this.lateFeeTotal = lateFeeTotal;
        this.lateFeeRateSnapshot = lateFeeRateSnapshot;
        this.vatRateSnapshot = vatRateSnapshot;
        this.vatAmount = vatAmount;
        this.grandTotal = grandTotal;
        this.issuedAt = issuedAt;
    }

    public Long getId() {
        return id;
    }

    public Rental getRental() {
        return rental;
    }

    public void setRental(Rental rental) {
        this.rental = rental;
    }

    public int getRentalDays() {
        return rentalDays;
    }

    public void setRentalDays(int rentalDays) {
        this.rentalDays = rentalDays;
    }

    public BigDecimal getRentalSubtotal() {
        return rentalSubtotal;
    }

    public void setRentalSubtotal(BigDecimal rentalSubtotal) {
        this.rentalSubtotal = rentalSubtotal;
    }

    public BigDecimal getEquipmentSubtotal() {
        return equipmentSubtotal;
    }

    public void setEquipmentSubtotal(BigDecimal equipmentSubtotal) {
        this.equipmentSubtotal = equipmentSubtotal;
    }

    public BigDecimal getLateFeeTotal() {
        return lateFeeTotal;
    }

    public void setLateFeeTotal(BigDecimal lateFeeTotal) {
        this.lateFeeTotal = lateFeeTotal;
    }

    public BigDecimal getLateFeeRateSnapshot() {
        return lateFeeRateSnapshot;
    }

    public void setLateFeeRateSnapshot(
            BigDecimal lateFeeRateSnapshot
    ) {
        this.lateFeeRateSnapshot = lateFeeRateSnapshot;
    }

    public BigDecimal getVatRateSnapshot() {
        return vatRateSnapshot;
    }

    public void setVatRateSnapshot(
            BigDecimal vatRateSnapshot
    ) {
        this.vatRateSnapshot = vatRateSnapshot;
    }

    public BigDecimal getVatAmount() {
        return vatAmount;
    }

    public void setVatAmount(BigDecimal vatAmount) {
        this.vatAmount = vatAmount;
    }

    public BigDecimal getGrandTotal() {
        return grandTotal;
    }

    public void setGrandTotal(BigDecimal grandTotal) {
        this.grandTotal = grandTotal;
    }

    public LocalDateTime getIssuedAt() {
        return issuedAt;
    }

    public void setIssuedAt(LocalDateTime issuedAt) {
        this.issuedAt = issuedAt;
    }
}
