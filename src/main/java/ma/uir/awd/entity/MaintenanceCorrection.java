package ma.uir.awd.entity;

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
@Table(name = "maintenance_corrections")
public class MaintenanceCorrection {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "maintenance_id", nullable = false)
    private Maintenance maintenance;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "approved_by_user_id",
            nullable = false
    )
    private User approvedByUser;

    @Column(
            name = "field_name",
            nullable = false,
            length = 100
    )
    private String fieldName;

    @Type(type = "org.hibernate.type.TextType")
    @Column(name = "old_value", columnDefinition = "TEXT")
    private String oldValue;

    @Type(type = "org.hibernate.type.TextType")
    @Column(name = "new_value", columnDefinition = "TEXT")
    private String newValue;

    @Type(type = "org.hibernate.type.TextType")
    @Column(
            name = "reason",
            nullable = false,
            columnDefinition = "TEXT"
    )
    private String reason;

    @Column(name = "corrected_at", nullable = false)
    private LocalDateTime correctedAt;

    protected MaintenanceCorrection() {
    }

    public MaintenanceCorrection(
            Maintenance maintenance,
            User approvedByUser,
            String fieldName,
            String oldValue,
            String newValue,
            String reason,
            LocalDateTime correctedAt
    ) {
        this.maintenance = maintenance;
        this.approvedByUser = approvedByUser;
        this.fieldName = fieldName;
        this.oldValue = oldValue;
        this.newValue = newValue;
        this.reason = reason;
        this.correctedAt = correctedAt;
    }

    public Long getId() {
        return id;
    }

    public Maintenance getMaintenance() {
        return maintenance;
    }

    public void setMaintenance(Maintenance maintenance) {
        this.maintenance = maintenance;
    }

    public User getApprovedByUser() {
        return approvedByUser;
    }

    public void setApprovedByUser(User approvedByUser) {
        this.approvedByUser = approvedByUser;
    }

    public String getFieldName() {
        return fieldName;
    }

    public void setFieldName(String fieldName) {
        this.fieldName = fieldName;
    }

    public String getOldValue() {
        return oldValue;
    }

    public void setOldValue(String oldValue) {
        this.oldValue = oldValue;
    }

    public String getNewValue() {
        return newValue;
    }

    public void setNewValue(String newValue) {
        this.newValue = newValue;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public LocalDateTime getCorrectedAt() {
        return correctedAt;
    }

    public void setCorrectedAt(LocalDateTime correctedAt) {
        this.correctedAt = correctedAt;
    }
}
