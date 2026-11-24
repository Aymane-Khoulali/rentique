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

import org.hibernate.annotations.Type;

@Entity
@Table(name = "vehicles")
public class Vehicle {

    public enum FuelType {
        PETROL, DIESEL, HYBRID, ELECTRIC
    }

    public enum Gearbox {
        MANUAL, AUTOMATIC
    }

    public enum Status {
        AVAILABLE, RENTED, MAINTENANCE
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private VehicleCategory category;

    @Column(name = "brand", nullable = false, length = 100)
    private String brand;

    @Column(name = "model", nullable = false, length = 100)
    private String model;

    @Column(name = "license_plate", nullable = false, length = 30, unique = true)
    private String licensePlate;

    @Type(type = "ma.uir.awd.entity.MySqlEnumTypes$FuelTypeMapping")
    @Column(name = "fuel_type", nullable = false)
    private FuelType fuelType;

    @Type(type = "ma.uir.awd.entity.MySqlEnumTypes$GearboxMapping")
    @Column(name = "gearbox", nullable = false)
    private Gearbox gearbox;

    @Column(name = "seats", nullable = false)
    private int seats;

    @Column(name = "daily_rate", nullable = false, precision = 10, scale = 2)
    private BigDecimal dailyRate;

    @Column(name = "mileage", nullable = false)
    private int mileage;

    @Column(name = "photo_path", length = 500)
    private String photoPath;

    @Type(type = "ma.uir.awd.entity.MySqlEnumTypes$StatusMapping")
    @Column(name = "status", nullable = false)
    private Status status = Status.AVAILABLE;

    @Column(name = "active", nullable = false)
    private boolean active = true;

    protected Vehicle() {
    }

    public Vehicle(
            VehicleCategory category,
            String brand,
            String model,
            String licensePlate,
            FuelType fuelType,
            Gearbox gearbox,
            int seats,
            BigDecimal dailyRate,
            int mileage
    ) {
        this.category = category;
        this.brand = brand;
        this.model = model;
        this.licensePlate = licensePlate;
        this.fuelType = fuelType;
        this.gearbox = gearbox;
        this.seats = seats;
        this.dailyRate = dailyRate;
        this.mileage = mileage;
    }

    public Long getId() {
        return id;
    }

    public VehicleCategory getCategory() {
        return category;
    }

    public void setCategory(VehicleCategory category) {
        this.category = category;
    }

    public String getBrand() {
        return brand;
    }

    public void setBrand(String brand) {
        this.brand = brand;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public String getLicensePlate() {
        return licensePlate;
    }

    public void setLicensePlate(String licensePlate) {
        this.licensePlate = licensePlate;
    }

    public FuelType getFuelType() {
        return fuelType;
    }

    public void setFuelType(FuelType fuelType) {
        this.fuelType = fuelType;
    }

    public Gearbox getGearbox() {
        return gearbox;
    }

    public void setGearbox(Gearbox gearbox) {
        this.gearbox = gearbox;
    }

    public int getSeats() {
        return seats;
    }

    public void setSeats(int seats) {
        this.seats = seats;
    }

    public BigDecimal getDailyRate() {
        return dailyRate;
    }

    public void setDailyRate(BigDecimal dailyRate) {
        this.dailyRate = dailyRate;
    }

    public int getMileage() {
        return mileage;
    }

    public void setMileage(int mileage) {
        this.mileage = mileage;
    }

    public String getPhotoPath() {
        return photoPath;
    }

    public void setPhotoPath(String photoPath) {
        this.photoPath = photoPath;
    }

    public Status getStatus() {
        return status;
    }

    public void setStatus(Status status) {
        this.status = status;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
