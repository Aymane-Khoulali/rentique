# Rentique — Physical Schema Rules

## 1. Primary Keys

All main entities use BIGINT AUTO_INCREMENT primary keys.

## 2. Foreign Keys

All relationships are enforced through MySQL foreign keys.

Historical rental, reservation, invoice, and forecasting records
must not be accidentally deleted through cascading operations.

## 3. Monetary Values

MySQL uses DECIMAL for all money and percentage values.
Java uses BigDecimal with explicit rounding rules.

## 4. Dates and Time Zones

Rental timestamps represent instants stored consistently in UTC.

The user interface displays timestamps in the agency's local time zone.

Reservation intervals use the half-open convention:

[pickup_at, planned_return_at)

Two intervals overlap when:

existing_start < requested_end
AND existing_end > requested_start

## 5. Reservation Concurrency

Booking operations execute inside a database transaction.

The business layer acquires a lock on the relevant vehicle
before checking conflicting bookings and maintenance periods.

The lock remains held until the reservation is persisted
and the transaction commits.

All operations that allocate the same vehicle must follow
the same locking convention.
Maintenance scheduling, deactivation, and reservation confirmation must
acquire the same vehicle-row lock before their conflict checks/updates.
Maintenance scheduling rejects overlaps with confirmed reservations and
active rentals without implicitly modifying the existing commitments.

## 6. Rental Lifecycle

Reservation statuses:

PENDING
CONFIRMED
PICKED_UP
COMPLETED
CANCELLED
EXPIRED

Rental statuses:

ACTIVE
RETURNED

Invalid transitions are rejected by the business layer.

## 7. Historical Pricing

Reservations preserve agreed vehicle and equipment prices.

Invoices preserve the VAT rate and late-fee rate applied.

Completed financial records must remain immutable.

## 8. Deletion Policy

Historical reservations, rentals, and invoices are retained.

Vehicles and users referenced by historical records are
deactivated rather than physically deleted.
Vehicle.active and VehicleCategory.active are separate NOT NULL booleans
(default TRUE); operational Vehicle.status does not substitute for activation.
Referenced vehicle categories are deactivated instead of deleted.
Maintenance has a PLANNED/COMPLETED/CANCELLED status; completed maintenance
corrections write append-only MaintenanceCorrection audit entries
with administrator, reason, previous/new values, and UTC timestamp.
Equipment.kind distinguishes PHYSICAL and SERVICE priced extras;
physical inventory quantity is not tracked in V1.

Foreign keys prevent accidental removal of referenced data.

## 9. Forecasting

Forecast target:
Number of rentals beginning in a week, grouped by vehicle category.

Week definition:
Monday through Sunday.

Forecast horizon:
Four weeks.

Training history:
At least two years and 1,000 rentals.

Training data is extracted through Hibernate DAOs.

Evaluation uses chronological splitting and compares
MAE and RMSE against a simple baseline.

## 10. Indexing Strategy

Proposed indexes:

- User email: UNIQUE
- Vehicle license plate: UNIQUE
- Vehicle category ID
- Reservation vehicle ID and pickup/return dates
- Reservation customer ID
- Rental reservation ID: UNIQUE
- Rental agent ID
- Maintenance vehicle ID and maintenance dates
- MaintenanceCorrection maintenance ID and corrected timestamp
- Vehicle active/category active filters (evaluate indexes against queries)
- Equipment kind and active filters (evaluate indexes against queries)
- Forecast model version: UNIQUE
- Forecast model/category/week: UNIQUE

Final indexes will be validated against actual query patterns.

## Status

Initial physical-schema conventions approved for implementation.

Exact SQL definitions, nullability, and Hibernate mappings
will be validated during implementation.
