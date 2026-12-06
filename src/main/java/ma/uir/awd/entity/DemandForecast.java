package ma.uir.awd.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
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
import javax.persistence.UniqueConstraint;

@Entity
@Table(
        name = "demand_forecasts",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_demand_forecasts_model_category_week",
                columnNames = {
                        "forecast_model_id",
                        "category_id",
                        "forecast_week_start"
                }
        )
)
public class DemandForecast {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "forecast_model_id",
            nullable = false
    )
    private ForecastModel forecastModel;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "category_id",
            nullable = false
    )
    private VehicleCategory category;

    @Column(
            name = "forecast_week_start",
            nullable = false
    )
    private LocalDate forecastWeekStart;

    @Column(
            name = "predicted_rentals",
            nullable = false,
            precision = 12,
            scale = 2
    )
    private BigDecimal predictedRentals;

    @Column(
            name = "generated_at",
            nullable = false
    )
    private LocalDateTime generatedAt;

    protected DemandForecast() {
    }

    public DemandForecast(
            ForecastModel forecastModel,
            VehicleCategory category,
            LocalDate forecastWeekStart,
            BigDecimal predictedRentals,
            LocalDateTime generatedAt
    ) {
        this.forecastModel = forecastModel;
        this.category = category;
        this.forecastWeekStart = forecastWeekStart;
        this.predictedRentals = predictedRentals;
        this.generatedAt = generatedAt;
    }

    public Long getId() {
        return id;
    }

    public ForecastModel getForecastModel() {
        return forecastModel;
    }

    public void setForecastModel(
            ForecastModel forecastModel
    ) {
        this.forecastModel = forecastModel;
    }

    public VehicleCategory getCategory() {
        return category;
    }

    public void setCategory(
            VehicleCategory category
    ) {
        this.category = category;
    }

    public LocalDate getForecastWeekStart() {
        return forecastWeekStart;
    }

    public void setForecastWeekStart(
            LocalDate forecastWeekStart
    ) {
        this.forecastWeekStart = forecastWeekStart;
    }

    public BigDecimal getPredictedRentals() {
        return predictedRentals;
    }

    public void setPredictedRentals(
            BigDecimal predictedRentals
    ) {
        this.predictedRentals = predictedRentals;
    }

    public LocalDateTime getGeneratedAt() {
        return generatedAt;
    }

    public void setGeneratedAt(
            LocalDateTime generatedAt
    ) {
        this.generatedAt = generatedAt;
    }
}
