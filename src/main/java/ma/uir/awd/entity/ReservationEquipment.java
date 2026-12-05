package ma.uir.awd.entity;

import java.math.BigDecimal;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.FetchType;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.Table;
import javax.persistence.UniqueConstraint;

@Entity
@Table(
        name = "reservation_equipment",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_reservation_equipment",
                columnNames = {"reservation_id", "equipment_id"}
        )
)
public class ReservationEquipment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reservation_id", nullable = false)
    private Reservation reservation;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "equipment_id", nullable = false)
    private Equipment equipment;

    @Column(name = "quantity", nullable = false)
    private int quantity;

    @Column(
            name = "agreed_daily_price",
            nullable = false,
            precision = 10,
            scale = 2
    )
    private BigDecimal agreedDailyPrice;

    protected ReservationEquipment() {
    }

    public ReservationEquipment(
            Reservation reservation,
            Equipment equipment,
            int quantity,
            BigDecimal agreedDailyPrice
    ) {
        this.reservation = reservation;
        this.equipment = equipment;
        this.quantity = quantity;
        this.agreedDailyPrice = agreedDailyPrice;
    }

    public Long getId() {
        return id;
    }

    public Reservation getReservation() {
        return reservation;
    }

    public void setReservation(Reservation reservation) {
        this.reservation = reservation;
    }

    public Equipment getEquipment() {
        return equipment;
    }

    public void setEquipment(Equipment equipment) {
        this.equipment = equipment;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public BigDecimal getAgreedDailyPrice() {
        return agreedDailyPrice;
    }

    public void setAgreedDailyPrice(
            BigDecimal agreedDailyPrice
    ) {
        this.agreedDailyPrice = agreedDailyPrice;
    }
}
