package ma.uir.awd.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Table;
import javax.persistence.UniqueConstraint;

import org.hibernate.annotations.Type;

@Entity
@Table(
        name = "forecast_models",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_forecast_models_version",
                columnNames = "model_version"
        )
)
public class ForecastModel {

    public enum Status {
        TRAINING,
        READY,
        FAILED,
        ARCHIVED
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

    @Column(
            name = "model_version",
            nullable = false,
            length = 100
    )
    private String modelVersion;

    @Column(
            name = "algorithm",
            nullable = false,
            length = 100
    )
    private String algorithm;

    @Column(name = "artifact_path", length = 500)
    private String artifactPath;

    @Column(name = "model_payload", columnDefinition = "TEXT")
    private String modelPayload;

    @Column(name = "training_start_date", nullable = false)
    private LocalDate trainingStartDate;

    @Column(name = "training_end_date", nullable = false)
    private LocalDate trainingEndDate;

    @Column(name = "test_start_date", nullable = false)
    private LocalDate testStartDate;

    @Column(name = "test_end_date", nullable = false)
    private LocalDate testEndDate;

    @Column(name = "mae", precision = 12, scale = 4)
    private BigDecimal mae;

    @Column(name = "rmse", precision = 12, scale = 4)
    private BigDecimal rmse;

    @Column(name = "baseline_mae", precision = 12, scale = 4)
    private BigDecimal baselineMae;

    @Column(name = "baseline_rmse", precision = 12, scale = 4)
    private BigDecimal baselineRmse;

    @Column(name = "trained_at", nullable = false)
    private LocalDateTime trainedAt;

    @Type(type = "ma.uir.awd.entity.ForecastModel$StatusMapping")
    @Column(name = "status", nullable = false)
    private Status status;

    protected ForecastModel() {
    }

    public ForecastModel(
            String modelVersion,
            String algorithm,
            String artifactPath,
            LocalDate trainingStartDate,
            LocalDate trainingEndDate,
            LocalDate testStartDate,
            LocalDate testEndDate,
            LocalDateTime trainedAt,
            Status status
    ) {
        this.modelVersion = modelVersion;
        this.algorithm = algorithm;
        this.artifactPath = artifactPath;
        this.trainingStartDate = trainingStartDate;
        this.trainingEndDate = trainingEndDate;
        this.testStartDate = testStartDate;
        this.testEndDate = testEndDate;
        this.trainedAt = trainedAt;
        this.status = status;
    }

    public Long getId() {
        return id;
    }

    public String getModelVersion() {
        return modelVersion;
    }

    public void setModelVersion(String modelVersion) {
        this.modelVersion = modelVersion;
    }

    public String getAlgorithm() {
        return algorithm;
    }

    public void setAlgorithm(String algorithm) {
        this.algorithm = algorithm;
    }

    public String getArtifactPath() {
        return artifactPath;
    }

    public void setArtifactPath(String artifactPath) {
        this.artifactPath = artifactPath;
    }

    public String getModelPayload() {
        return modelPayload;
    }

    public void setModelPayload(String modelPayload) {
        this.modelPayload = modelPayload;
    }

    public LocalDate getTrainingStartDate() {
        return trainingStartDate;
    }

    public void setTrainingStartDate(LocalDate trainingStartDate) {
        this.trainingStartDate = trainingStartDate;
    }

    public LocalDate getTrainingEndDate() {
        return trainingEndDate;
    }

    public void setTrainingEndDate(LocalDate trainingEndDate) {
        this.trainingEndDate = trainingEndDate;
    }

    public LocalDate getTestStartDate() {
        return testStartDate;
    }

    public void setTestStartDate(LocalDate testStartDate) {
        this.testStartDate = testStartDate;
    }

    public LocalDate getTestEndDate() {
        return testEndDate;
    }

    public void setTestEndDate(LocalDate testEndDate) {
        this.testEndDate = testEndDate;
    }

    public BigDecimal getMae() {
        return mae;
    }

    public void setMae(BigDecimal mae) {
        this.mae = mae;
    }

    public BigDecimal getRmse() {
        return rmse;
    }

    public void setRmse(BigDecimal rmse) {
        this.rmse = rmse;
    }

    public BigDecimal getBaselineMae() {
        return baselineMae;
    }

    public void setBaselineMae(BigDecimal baselineMae) {
        this.baselineMae = baselineMae;
    }

    public BigDecimal getBaselineRmse() {
        return baselineRmse;
    }

    public void setBaselineRmse(BigDecimal baselineRmse) {
        this.baselineRmse = baselineRmse;
    }

    public LocalDateTime getTrainedAt() {
        return trainedAt;
    }

    public void setTrainedAt(LocalDateTime trainedAt) {
        this.trainedAt = trainedAt;
    }

    public Status getStatus() {
        return status;
    }

    public void setStatus(Status status) {
        this.status = status;
    }
}
