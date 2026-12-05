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
import javax.persistence.ManyToOne;
import javax.persistence.OneToOne;
import javax.persistence.Table;

import org.hibernate.annotations.Type;

@Entity
@Table(name = "rentals")
public class Rental {

    public enum Status {
        ACTIVE,
        RETURNED
    }

    public static final class StatusMapping
            extends MySqlEnumTypes.Base<Status> {

        public StatusMapping() {
            super(Status.class);
        }
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "reservation_id",
            nullable = false,
            unique = true
    )
    private Reservation reservation;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "agent_id", nullable = false)
    private User agent;

    @Column(name = "actual_pickup_at", nullable = false)
    private LocalDateTime actualPickupAt;

    @Column(name = "actual_return_at")
    private LocalDateTime actualReturnAt;

    @Column(name = "planned_return_at", nullable = false)
    private LocalDateTime plannedReturnAt;

    @Column(name = "pickup_mileage", nullable = false)
    private int pickupMileage;

    @Column(name = "return_mileage")
    private Integer returnMileage;

    @Column(
            name = "pickup_fuel_level",
            nullable = false,
            precision = 5,
            scale = 2
    )
    private BigDecimal pickupFuelLevel;

    @Column(
            name = "return_fuel_level",
            precision = 5,
            scale = 2
    )
    private BigDecimal returnFuelLevel;

    @Type(type = "ma.uir.awd.entity.Rental$StatusMapping")
    @Column(name = "status", nullable = false)
    private Status status = Status.ACTIVE;

    protected Rental() {
    }

    public Rental(
            Reservation reservation,
            User agent,
            LocalDateTime actualPickupAt,
            LocalDateTime plannedReturnAt,
            int pickupMileage,
            BigDecimal pickupFuelLevel
    ) {
        this.reservation = reservation;
        this.agent = agent;
        this.actualPickupAt = actualPickupAt;
        this.plannedReturnAt = plannedReturnAt;
        this.pickupMileage = pickupMileage;
        this.pickupFuelLevel = pickupFuelLevel;
        this.status = Status.ACTIVE;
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

    public User getAgent() {
        return agent;
    }

    public void setAgent(User agent) {
        this.agent = agent;
    }

    public LocalDateTime getActualPickupAt() {
        return actualPickupAt;
    }

    public void setActualPickupAt(LocalDateTime actualPickupAt) {
        this.actualPickupAt = actualPickupAt;
    }

    public LocalDateTime getActualReturnAt() {
        return actualReturnAt;
    }

    public void setActualReturnAt(LocalDateTime actualReturnAt) {
        this.actualReturnAt = actualReturnAt;
    }

    public LocalDateTime getPlannedReturnAt() {
        return plannedReturnAt;
    }

    public void setPlannedReturnAt(LocalDateTime plannedReturnAt) {
        this.plannedReturnAt = plannedReturnAt;
    }

    public int getPickupMileage() {
        return pickupMileage;
    }

    public void setPickupMileage(int pickupMileage) {
        this.pickupMileage = pickupMileage;
    }

    public Integer getReturnMileage() {
        return returnMileage;
    }

    public void setReturnMileage(Integer returnMileage) {
        this.returnMileage = returnMileage;
    }

    public BigDecimal getPickupFuelLevel() {
        return pickupFuelLevel;
    }

    public void setPickupFuelLevel(BigDecimal pickupFuelLevel) {
        this.pickupFuelLevel = pickupFuelLevel;
    }

    public BigDecimal getReturnFuelLevel() {
        return returnFuelLevel;
    }

    public void setReturnFuelLevel(BigDecimal returnFuelLevel) {
        this.returnFuelLevel = returnFuelLevel;
    }

    public Status getStatus() {
        return status;
    }

    public void setStatus(Status status) {
        this.status = status;
    }
}
