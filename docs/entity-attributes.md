# Rentique — Entity Attributes and Constraints

> Design-stage reference. See the [technical report](technical-report.md) for the implemented application.

## 1. User

| Attribute | Type | Constraints |
|---|---|---|
| id | BIGINT | Primary key |
| full_name | VARCHAR(150) | NOT NULL |
| email | VARCHAR(255) | UNIQUE, NOT NULL |
| password_hash | VARCHAR(255) | NOT NULL |
| role | ENUM | ADMIN, AGENT, CUSTOMER |
| active | BOOLEAN | DEFAULT TRUE |
| created_at | DATETIME | NOT NULL |

## 2. VehicleCategory

| Attribute | Type | Constraints |
|---|---|---|
| id | BIGINT | Primary key |
| name | VARCHAR(100) | UNIQUE, NOT NULL |
| description | TEXT | Nullable |
| active | BOOLEAN | NOT NULL, DEFAULT TRUE; referenced categories are deactivated, not deleted |

## 3. Vehicle

| Attribute | Type | Constraints |
|---|---|---|
| id | BIGINT | Primary key |
| category_id | BIGINT | Foreign key to VehicleCategory |
| brand | VARCHAR(100) | NOT NULL |
| model | VARCHAR(100) | NOT NULL |
| license_plate | VARCHAR(30) | UNIQUE, NOT NULL |
| fuel_type | ENUM | PETROL, DIESEL, HYBRID, ELECTRIC |
| gearbox | ENUM | MANUAL, AUTOMATIC |
| seats | INT | Positive |
| daily_rate | DECIMAL(10,2) | Nonnegative |
| mileage | INT | Nonnegative |
| photo_path | VARCHAR(500) | Nullable |
| status | ENUM | AVAILABLE, RENTED, MAINTENANCE |
| active | BOOLEAN | NOT NULL, DEFAULT TRUE; administrative activation, distinct from operational status |

## 4. Maintenance

| Attribute | Type | Constraints |
|---|---|---|
| id | BIGINT | Primary key |
| vehicle_id | BIGINT | Foreign key to Vehicle |
| start_date | DATETIME | NOT NULL |
| end_date | DATETIME | NOT NULL, after start_date |
| type | VARCHAR(100) | NOT NULL |
| cost | DECIMAL(10,2) | Nonnegative |
| mileage | INT | Nonnegative |
| notes | TEXT | Nullable |
| status | ENUM | PLANNED, COMPLETED, CANCELLED; NOT NULL, DEFAULT PLANNED |

## 4A. MaintenanceCorrection

Append-only audit trail for administrator-approved changes to completed maintenance.

| Attribute | Type | Constraints |
|---|---|---|
| id | BIGINT | Primary key |
| maintenance_id | BIGINT | FK to Maintenance, NOT NULL |
| approved_by_user_id | BIGINT | FK to User (ADMIN), NOT NULL |
| field_name | VARCHAR(100) | NOT NULL |
| old_value | TEXT | Nullable; serialized prior field value |
| new_value | TEXT | Nullable; serialized replacement field value |
| reason | TEXT | NOT NULL |
| corrected_at | DATETIME | NOT NULL, UTC |

## 5. Equipment

| Attribute | Type | Constraints |
|---|---|---|
| id | BIGINT | Primary key |
| name | VARCHAR(100) | UNIQUE, NOT NULL |
| daily_price | DECIMAL(10,2) | Nonnegative |
| active | BOOLEAN | DEFAULT TRUE |
| kind | ENUM | PHYSICAL, SERVICE; NOT NULL, DEFAULT PHYSICAL |

## Architectural Notes

- Monetary amounts use BigDecimal in Java.
- Passwords must be hashed using BCrypt or equivalent.
- Role-based authorization is enforced in the application.
- Vehicle status does not replace date-based availability checks.
- Vehicle.active and VehicleCategory.active control catalogue and category selection independently from vehicle operational status.
- Completed maintenance corrections create MaintenanceCorrection audit rows; planned maintenance cancellation is preserved with status CANCELLED.
- Physical equipment stock is out of scope in V1; additional-driver price entries use kind SERVICE.
- Maintenance records preserve historical servicing information.
- Database constraints complement business-layer validation.
- The model will be mapped through Hibernate ORM.

## Status

Architecture-reviewed entity proposal. Actual SQL migrations, Hibernate mappings, and audit enforcement are pending.

## 6. Reservation

| Attribute | Type | Constraints |
|---|---|---|
| id | BIGINT | Primary key |
| customer_id | BIGINT | FK to User, NOT NULL |
| vehicle_id | BIGINT | FK to Vehicle, NOT NULL |
| pickup_date | DATETIME | NOT NULL |
| planned_return_date | DATETIME | NOT NULL, after pickup |
| status | ENUM | PENDING, CONFIRMED, PICKED_UP, COMPLETED, CANCELLED, EXPIRED |
| agreed_daily_rate | DECIMAL(10,2) | NOT NULL, nonnegative |
| created_at | DATETIME | NOT NULL |
| cancelled_at | DATETIME | Nullable |

## 7. ReservationEquipment

| Attribute | Type | Constraints |
|---|---|---|
| id | BIGINT | Primary key |
| reservation_id | BIGINT | FK to Reservation, NOT NULL |
| equipment_id | BIGINT | FK to Equipment, NOT NULL |
| quantity | INT | Greater than zero |
| agreed_daily_price | DECIMAL(10,2) | NOT NULL, nonnegative |

Unique constraint: (reservation_id, equipment_id).

## 8. Rental

| Attribute | Type | Constraints |
|---|---|---|
| id | BIGINT | Primary key |
| reservation_id | BIGINT | UNIQUE FK to Reservation |
| agent_id | BIGINT | FK to User |
| actual_pickup_at | DATETIME | NOT NULL |
| actual_return_at | DATETIME | Nullable until return |
| planned_return_at | DATETIME | NOT NULL |
| pickup_mileage | INT | NOT NULL, nonnegative |
| return_mileage | INT | Nullable until return |
| pickup_fuel_level | DECIMAL(5,2) | Between 0 and 100 |
| return_fuel_level | DECIMAL(5,2) | Nullable, between 0 and 100 |
| status | ENUM | ACTIVE, RETURNED |

## 9. Invoice

| Attribute | Type | Constraints |
|---|---|---|
| id | BIGINT | Primary key |
| rental_id | BIGINT | UNIQUE FK to Rental |
| rental_days | INT | Greater than zero |
| rental_subtotal | DECIMAL(12,2) | Nonnegative |
| equipment_subtotal | DECIMAL(12,2) | Nonnegative |
| late_fee_total | DECIMAL(12,2) | Nonnegative |
| late_fee_rate_snapshot | DECIMAL(10,2) | Nonnegative, applicable late-fee rate per day |
| vat_rate_snapshot | DECIMAL(5,2) | Between 0 and 100 |
| vat_amount | DECIMAL(12,2) | Nonnegative |
| grand_total | DECIMAL(12,2) | Nonnegative |
| issued_at | DATETIME | NOT NULL |

## 10. AgencySettings

| Attribute | Type | Constraints |
|---|---|---|
| id | BIGINT | Primary key |
| vat_rate | DECIMAL(5,2) | Between 0 and 100 |
| late_fee_per_day | DECIMAL(10,2) | Nonnegative |
| currency_code | VARCHAR(3) | Default MAD |

## Rental Business Rules

1. The planned return must occur after the pickup.
2. Two confirmed reservations cannot overlap for the same vehicle.
3. Maintenance periods must block conflicting reservations.
4. Reservation creation and availability validation must be transactional.
5. Reservations preserve agreed vehicle and equipment prices.
6. A reservation produces at most one rental.
7. A rental produces at most one invoice.
8. Return mileage cannot be lower than pickup mileage.
9. Fuel levels must be between 0 and 100 percent.
10. An invoice is generated when a rental is returned.
11. Late fees are calculated from the actual return date and applicable policy.
12. VAT and penalty settings used for an invoice must be preserved historically.

## Pending Design Decisions

- Final reservation status transitions.
- Cancellation and no-show handling.
- Partial-day rental and late-fee rounding policies.
- Invoice line items and whether to store a late-fee policy snapshot.
- Equipment does not require inventory tracking in V1 (approved).
- Time zone handling: store UTC instants; render in agency-local time (approved).
- All vehicle allocations lock the corresponding Vehicle row in the same transaction; implementation and concurrency tests pending.

These decisions must be finalized before implementing the rental business layer.

## 11. ForecastModel

| Attribute | Type | Constraints |
|---|---|---|
| id | BIGINT | Primary key |
| model_version | VARCHAR(100) | UNIQUE, NOT NULL |
| algorithm | VARCHAR(100) | NOT NULL |
| artifact_path | VARCHAR(500) | NOT NULL |
| training_start_date | DATE | NOT NULL |
| training_end_date | DATE | NOT NULL |
| test_start_date | DATE | NOT NULL |
| test_end_date | DATE | NOT NULL |
| mae | DECIMAL(12,4) | Nonnegative |
| rmse | DECIMAL(12,4) | Nonnegative |
| baseline_mae | DECIMAL(12,4) | Nonnegative |
| baseline_rmse | DECIMAL(12,4) | Nonnegative |
| trained_at | DATETIME | NOT NULL |
| status | ENUM | TRAINING, READY, FAILED, ARCHIVED |

## 12. DemandForecast

| Attribute | Type | Constraints |
|---|---|---|
| id | BIGINT | Primary key |
| forecast_model_id | BIGINT | FK to ForecastModel, NOT NULL |
| category_id | BIGINT | FK to VehicleCategory, NOT NULL |
| forecast_week_start | DATE | NOT NULL |
| predicted_rentals | DECIMAL(12,2) | Nonnegative |
| generated_at | DATETIME | NOT NULL |

Unique constraint:
(forecast_model_id, category_id, forecast_week_start).

## Machine Learning Business Rules

1. Training data must be retrieved from MySQL through the DAO layer.
2. Training and testing periods must not overlap.
3. Evaluation must compare the model against a simple baseline.
4. Models must be persisted and reloaded for inference.
5. The administrator can trigger retraining.
6. Model evaluation metrics must be accessible to the administrator.
7. Forecasts must be associated with a specific model version.
8. Forecast weeks must use a consistent weekly calendar definition.
9. Predictions must be clearly distinguished from observed rental counts.
10. Failed model training must not replace the currently active model.
11. The application must remain operational when no trained model exists.
12. Forecast-assisted pricing must use configurable business rules rather
    than claiming to be a separately trained pricing model.

## Forecasting Design Decisions

- Forecast horizon: initially four weeks.
- Granularity: weekly demand per vehicle category.
- Week definition: Monday through Sunday.
- Initial target: number of rentals beginning during each week.
- Evaluation: chronological train/test split with MAE and RMSE.
- Baseline: previous-week or historical seasonal average.
- Model implementation: Java-compatible ML library.
- Dataset: minimum two years and 1,000 historical rentals.

The historical dataset will contain deliberate seasonality and category
patterns. These patterns must be documented and validated during evaluation.

Forecasting implementation details will be finalized during the ML phase.
