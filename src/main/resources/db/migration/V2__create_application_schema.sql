-- Rentique V2: initial physical application schema (MySQL 8.4, InnoDB).
-- Apply ONLY after V1. All DATETIME(6) values represent UTC instants;
-- application/migration sessions must supply UTC values consistently.
-- Historical FKs use RESTRICT; never cascade-delete reservations/invoices.
-- Cross-row conflicts, authorization, and status transitions belong to Metier.

CREATE TABLE users (
    id BIGINT NOT NULL AUTO_INCREMENT,
    full_name VARCHAR(150) NOT NULL,
    email VARCHAR(255) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role ENUM('ADMIN','AGENT','CUSTOMER') NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_users_email UNIQUE (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE vehicle_categories (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL,
    description TEXT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    PRIMARY KEY (id),
    CONSTRAINT uq_vehicle_categories_name UNIQUE (name),
    KEY idx_vehicle_categories_active (active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE vehicles (
    id BIGINT NOT NULL AUTO_INCREMENT,
    category_id BIGINT NOT NULL,
    brand VARCHAR(100) NOT NULL,
    model VARCHAR(100) NOT NULL,
    license_plate VARCHAR(30) NOT NULL,
    fuel_type ENUM('PETROL','DIESEL','HYBRID','ELECTRIC') NOT NULL,
    gearbox ENUM('MANUAL','AUTOMATIC') NOT NULL,
    seats INT NOT NULL,
    daily_rate DECIMAL(10,2) NOT NULL,
    mileage INT NOT NULL,
    photo_path VARCHAR(500) NULL,
    status ENUM('AVAILABLE','RENTED','MAINTENANCE') NOT NULL DEFAULT 'AVAILABLE',
    active BOOLEAN NOT NULL DEFAULT TRUE,
    PRIMARY KEY (id),
    CONSTRAINT uq_vehicles_license_plate UNIQUE (license_plate),
    KEY idx_vehicles_category_active (category_id,active),
    KEY idx_vehicles_catalogue (active,status,fuel_type,gearbox,daily_rate),
    CONSTRAINT fk_vehicles_category FOREIGN KEY (category_id)
        REFERENCES vehicle_categories(id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT chk_vehicles_seats CHECK (seats > 0),
    CONSTRAINT chk_vehicles_daily_rate CHECK (daily_rate >= 0),
    CONSTRAINT chk_vehicles_mileage CHECK (mileage >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE equipment (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL,
    daily_price DECIMAL(10,2) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    kind ENUM('PHYSICAL','SERVICE') NOT NULL DEFAULT 'PHYSICAL',
    PRIMARY KEY (id),
    CONSTRAINT uq_equipment_name UNIQUE (name),
    KEY idx_equipment_kind_active (kind,active),
    CONSTRAINT chk_equipment_daily_price CHECK (daily_price >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE agency_settings (
    id BIGINT NOT NULL AUTO_INCREMENT,
    vat_rate DECIMAL(5,2) NOT NULL,
    late_fee_per_day DECIMAL(10,2) NOT NULL,
    currency_code VARCHAR(3) NOT NULL DEFAULT 'MAD',
    PRIMARY KEY (id),
    CONSTRAINT chk_agency_settings_vat CHECK (vat_rate BETWEEN 0 AND 100),
    CONSTRAINT chk_agency_settings_late_fee CHECK (late_fee_per_day >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE maintenance (
    id BIGINT NOT NULL AUTO_INCREMENT,
    vehicle_id BIGINT NOT NULL,
    start_date DATETIME(6) NOT NULL,
    end_date DATETIME(6) NOT NULL,
    type VARCHAR(100) NOT NULL,
    cost DECIMAL(10,2) NOT NULL,
    mileage INT NOT NULL,
    notes TEXT NULL,
    status ENUM('PLANNED','COMPLETED','CANCELLED') NOT NULL DEFAULT 'PLANNED',
    PRIMARY KEY (id),
    KEY idx_maintenance_vehicle_period (vehicle_id,start_date,end_date),
    CONSTRAINT fk_maintenance_vehicle FOREIGN KEY (vehicle_id)
        REFERENCES vehicles(id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT chk_maintenance_period CHECK (end_date > start_date),
    CONSTRAINT chk_maintenance_cost CHECK (cost >= 0),
    CONSTRAINT chk_maintenance_mileage CHECK (mileage >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE maintenance_corrections (
    id BIGINT NOT NULL AUTO_INCREMENT,
    maintenance_id BIGINT NOT NULL,
    approved_by_user_id BIGINT NOT NULL,
    field_name VARCHAR(100) NOT NULL,
    old_value TEXT NULL,
    new_value TEXT NULL,
    reason TEXT NOT NULL,
    corrected_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    KEY idx_maintenance_corrections_history (maintenance_id,corrected_at),
    KEY idx_maintenance_corrections_approver (approved_by_user_id),
    CONSTRAINT fk_maintenance_corrections_maintenance FOREIGN KEY (maintenance_id)
        REFERENCES maintenance(id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_maintenance_corrections_approver FOREIGN KEY (approved_by_user_id)
        REFERENCES users(id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE reservations (
    id BIGINT NOT NULL AUTO_INCREMENT,
    customer_id BIGINT NOT NULL,
    vehicle_id BIGINT NOT NULL,
    pickup_date DATETIME(6) NOT NULL,
    planned_return_date DATETIME(6) NOT NULL,
    status ENUM('PENDING','CONFIRMED','PICKED_UP','COMPLETED','CANCELLED','EXPIRED')
        NOT NULL DEFAULT 'PENDING',
    agreed_daily_rate DECIMAL(10,2) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    cancelled_at DATETIME(6) NULL,
    PRIMARY KEY (id),
    KEY idx_reservations_vehicle_period (vehicle_id,pickup_date,planned_return_date,status),
    KEY idx_reservations_customer (customer_id,created_at),
    CONSTRAINT fk_reservations_customer FOREIGN KEY (customer_id)
        REFERENCES users(id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_reservations_vehicle FOREIGN KEY (vehicle_id)
        REFERENCES vehicles(id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT chk_reservations_period CHECK (planned_return_date > pickup_date),
    CONSTRAINT chk_reservations_agreed_rate CHECK (agreed_daily_rate >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE reservation_equipment (
    id BIGINT NOT NULL AUTO_INCREMENT,
    reservation_id BIGINT NOT NULL,
    equipment_id BIGINT NOT NULL,
    quantity INT NOT NULL,
    agreed_daily_price DECIMAL(10,2) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_reservation_equipment UNIQUE (reservation_id,equipment_id),
    KEY idx_reservation_equipment_equipment (equipment_id),
    CONSTRAINT fk_reservation_equipment_reservation FOREIGN KEY (reservation_id)
        REFERENCES reservations(id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_reservation_equipment_equipment FOREIGN KEY (equipment_id)
        REFERENCES equipment(id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT chk_reservation_equipment_quantity CHECK (quantity > 0),
    CONSTRAINT chk_reservation_equipment_price CHECK (agreed_daily_price >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE rentals (
    id BIGINT NOT NULL AUTO_INCREMENT,
    reservation_id BIGINT NOT NULL,
    agent_id BIGINT NOT NULL,
    actual_pickup_at DATETIME(6) NOT NULL,
    actual_return_at DATETIME(6) NULL,
    planned_return_at DATETIME(6) NOT NULL,
    pickup_mileage INT NOT NULL,
    return_mileage INT NULL,
    pickup_fuel_level DECIMAL(5,2) NOT NULL,
    return_fuel_level DECIMAL(5,2) NULL,
    status ENUM('ACTIVE','RETURNED') NOT NULL DEFAULT 'ACTIVE',
    PRIMARY KEY (id),
    CONSTRAINT uq_rentals_reservation UNIQUE (reservation_id),
    KEY idx_rentals_agent (agent_id),
    CONSTRAINT fk_rentals_reservation FOREIGN KEY (reservation_id)
        REFERENCES reservations(id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_rentals_agent FOREIGN KEY (agent_id)
        REFERENCES users(id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT chk_rentals_pickup_mileage CHECK (pickup_mileage >= 0),
    CONSTRAINT chk_rentals_return_mileage CHECK (return_mileage IS NULL OR return_mileage >= pickup_mileage),
    CONSTRAINT chk_rentals_pickup_fuel CHECK (pickup_fuel_level BETWEEN 0 AND 100),
    CONSTRAINT chk_rentals_return_fuel CHECK (return_fuel_level IS NULL OR return_fuel_level BETWEEN 0 AND 100),
    CONSTRAINT chk_rentals_actual_return CHECK (actual_return_at IS NULL OR actual_return_at >= actual_pickup_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE invoices (
    id BIGINT NOT NULL AUTO_INCREMENT,
    rental_id BIGINT NOT NULL,
    rental_days INT NOT NULL,
    rental_subtotal DECIMAL(12,2) NOT NULL,
    equipment_subtotal DECIMAL(12,2) NOT NULL,
    late_fee_total DECIMAL(12,2) NOT NULL,
    late_fee_rate_snapshot DECIMAL(10,2) NOT NULL,
    vat_rate_snapshot DECIMAL(5,2) NOT NULL,
    vat_amount DECIMAL(12,2) NOT NULL,
    grand_total DECIMAL(12,2) NOT NULL,
    issued_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_invoices_rental UNIQUE (rental_id),
    CONSTRAINT fk_invoices_rental FOREIGN KEY (rental_id)
        REFERENCES rentals(id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT chk_invoices_rental_days CHECK (rental_days > 0),
    CONSTRAINT chk_invoices_rental_subtotal CHECK (rental_subtotal >= 0),
    CONSTRAINT chk_invoices_equipment_subtotal CHECK (equipment_subtotal >= 0),
    CONSTRAINT chk_invoices_late_fee_total CHECK (late_fee_total >= 0),
    CONSTRAINT chk_invoices_late_fee_rate CHECK (late_fee_rate_snapshot >= 0),
    CONSTRAINT chk_invoices_vat_rate CHECK (vat_rate_snapshot BETWEEN 0 AND 100),
    CONSTRAINT chk_invoices_vat_amount CHECK (vat_amount >= 0),
    CONSTRAINT chk_invoices_grand_total CHECK (grand_total >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE forecast_models (
    id BIGINT NOT NULL AUTO_INCREMENT,
    model_version VARCHAR(100) NOT NULL,
    algorithm VARCHAR(100) NOT NULL,
    artifact_path VARCHAR(500) NULL,
    training_start_date DATE NOT NULL,
    training_end_date DATE NOT NULL,
    test_start_date DATE NOT NULL,
    test_end_date DATE NOT NULL,
    mae DECIMAL(12,4) NULL,
    rmse DECIMAL(12,4) NULL,
    baseline_mae DECIMAL(12,4) NULL,
    baseline_rmse DECIMAL(12,4) NULL,
    trained_at DATETIME(6) NOT NULL,
    status ENUM('TRAINING','READY','FAILED','ARCHIVED') NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_forecast_models_version UNIQUE (model_version),
    KEY idx_forecast_models_status_time (status,trained_at),
    CONSTRAINT chk_forecast_models_train_dates CHECK (training_end_date >= training_start_date),
    CONSTRAINT chk_forecast_models_test_dates CHECK (test_end_date >= test_start_date),
    CONSTRAINT chk_forecast_models_holdout CHECK (test_start_date > training_end_date),
    CONSTRAINT chk_forecast_models_mae CHECK (mae IS NULL OR mae >= 0),
    CONSTRAINT chk_forecast_models_rmse CHECK (rmse IS NULL OR rmse >= 0),
    CONSTRAINT chk_forecast_models_baseline_mae CHECK (baseline_mae IS NULL OR baseline_mae >= 0),
    CONSTRAINT chk_forecast_models_baseline_rmse CHECK (baseline_rmse IS NULL OR baseline_rmse >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE demand_forecasts (
    id BIGINT NOT NULL AUTO_INCREMENT,
    forecast_model_id BIGINT NOT NULL,
    category_id BIGINT NOT NULL,
    forecast_week_start DATE NOT NULL,
    predicted_rentals DECIMAL(12,2) NOT NULL,
    generated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_demand_forecasts_model_category_week
        UNIQUE (forecast_model_id,category_id,forecast_week_start),
    KEY idx_demand_forecasts_category_week (category_id,forecast_week_start),
    CONSTRAINT fk_demand_forecasts_model FOREIGN KEY (forecast_model_id)
        REFERENCES forecast_models(id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_demand_forecasts_category FOREIGN KEY (category_id)
        REFERENCES vehicle_categories(id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT chk_demand_forecasts_rentals CHECK (predicted_rentals >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
