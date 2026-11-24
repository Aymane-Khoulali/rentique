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
@Table(name = "maintenance")
public class Maintenance {

    public enum Status {
        PLANNED,
        COMPLETED,
        CANCELLED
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
    @JoinColumn(name = "vehicle_id", nullable = false)
    private Vehicle vehicle;

    @Column(name = "start_date", nullable = false)
    private LocalDateTime startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDateTime endDate;

    @Column(name = "type", nullable = false, length = 100)
    private String type;

    @Column(name = "cost", nullable = false, precision = 10, scale = 2)
    private BigDecimal cost;

    @Column(name = "mileage", nullable = false)
    private int mileage;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    @Type(type = "ma.uir.awd.entity.Maintenance$StatusMapping")
    @Column(name = "status", nullable = false)
    private Status status = Status.PLANNED;

    protected Maintenance() {
    }

    public Maintenance(
            Vehicle vehicle,
            LocalDateTime startDate,
            LocalDateTime endDate,
            String type,
            BigDecimal cost,
            int mileage,
            String notes
    ) {
        this.vehicle = vehicle;
        this.startDate = startDate;
        this.endDate = endDate;
        this.type = type;
        this.cost = cost;
        this.mileage = mileage;
        this.notes = notes;
        this.status = Status.PLANNED;
    }

    public Long getId() {
        return id;
    }

    public Vehicle getVehicle() {
        return vehicle;
    }

    public void setVehicle(Vehicle vehicle) {
        this.vehicle = vehicle;
    }

    public LocalDateTime getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDateTime startDate) {
        this.startDate = startDate;
    }

    public LocalDateTime getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDateTime endDate) {
        this.endDate = endDate;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public BigDecimal getCost() {
        return cost;
    }

    public void setCost(BigDecimal cost) {
        this.cost = cost;
    }

    public int getMileage() {
        return mileage;
    }

    public void setMileage(int mileage) {
        this.mileage = mileage;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public Status getStatus() {
        return status;
    }

    public void setStatus(Status status) {
        this.status = status;
    }
}
