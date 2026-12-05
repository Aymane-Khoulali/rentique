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
import javax.persistence.Table;

import org.hibernate.annotations.Type;

@Entity
@Table(name = "reservations")
public class Reservation {

    public enum Status {
        PENDING,
        CONFIRMED,
        PICKED_UP,
        COMPLETED,
        CANCELLED,
        EXPIRED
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

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private User customer;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vehicle_id", nullable = false)
    private Vehicle vehicle;

    @Column(name = "pickup_date", nullable = false)
    private LocalDateTime pickupDate;

    @Column(name = "planned_return_date", nullable = false)
    private LocalDateTime plannedReturnDate;

    @Type(type = "ma.uir.awd.entity.Reservation$StatusMapping")
    @Column(name = "status", nullable = false)
    private Status status = Status.PENDING;

    @Column(
            name = "agreed_daily_rate",
            nullable = false,
            precision = 10,
            scale = 2
    )
    private BigDecimal agreedDailyRate;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "cancelled_at")
    private LocalDateTime cancelledAt;

    protected Reservation() {
    }

    public Reservation(
            User customer,
            Vehicle vehicle,
            LocalDateTime pickupDate,
            LocalDateTime plannedReturnDate,
            BigDecimal agreedDailyRate,
            LocalDateTime createdAt
    ) {
        this.customer = customer;
        this.vehicle = vehicle;
        this.pickupDate = pickupDate;
        this.plannedReturnDate = plannedReturnDate;
        this.agreedDailyRate = agreedDailyRate;
        this.createdAt = createdAt;
        this.status = Status.PENDING;
    }

    public Long getId() {
        return id;
    }

    public User getCustomer() {
        return customer;
    }

    public void setCustomer(User customer) {
        this.customer = customer;
    }

    public Vehicle getVehicle() {
        return vehicle;
    }

    public void setVehicle(Vehicle vehicle) {
        this.vehicle = vehicle;
    }

    public LocalDateTime getPickupDate() {
        return pickupDate;
    }

    public void setPickupDate(LocalDateTime pickupDate) {
        this.pickupDate = pickupDate;
    }

    public LocalDateTime getPlannedReturnDate() {
        return plannedReturnDate;
    }

    public void setPlannedReturnDate(
            LocalDateTime plannedReturnDate
    ) {
        this.plannedReturnDate = plannedReturnDate;
    }

    public Status getStatus() {
        return status;
    }

    public void setStatus(Status status) {
        this.status = status;
    }

    public BigDecimal getAgreedDailyRate() {
        return agreedDailyRate;
    }

    public void setAgreedDailyRate(BigDecimal agreedDailyRate) {
        this.agreedDailyRate = agreedDailyRate;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getCancelledAt() {
        return cancelledAt;
    }

    public void setCancelledAt(LocalDateTime cancelledAt) {
        this.cancelledAt = cancelledAt;
    }
}
