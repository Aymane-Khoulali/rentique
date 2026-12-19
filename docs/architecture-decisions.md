# Rentique — Architecture Decisions

> Design-stage reference. See the [technical report](technical-report.md) for the implemented application.

## ADR-001: Reservation Lifecycle

Proposed reservation states:
- PENDING
- CONFIRMED
- PICKED_UP
- COMPLETED
- CANCELLED
- EXPIRED

Normal transition:
PENDING -> CONFIRMED -> PICKED_UP -> COMPLETED

Alternative transitions:
PENDING -> CANCELLED
CONFIRMED -> CANCELLED
PENDING -> EXPIRED

Invalid transitions must be rejected by the business layer.

## ADR-002: Rental Time and Billing

- Store rental timestamps using a consistent time-zone policy.
- Planned and actual return timestamps are separate.
- Rental duration is calculated from agreed contractual dates.
- Started 24-hour rental periods may be rounded upward.
- Late fees are computed separately using a documented policy.
- Exact grace periods and rounding rules remain configurable design choices.

## ADR-003: Historical Financial Accuracy

- Reservations preserve agreed vehicle daily rates.
- Reservation equipment preserves agreed equipment prices.
- Invoices preserve VAT and late-fee policy snapshots.
- Completed invoices must not change when catalogue prices change.
- Monetary calculations use Java BigDecimal and MySQL DECIMAL.

## ADR-004: Forecasting Target

- Predict weekly rental starts by vehicle category.
- Weeks run Monday through Sunday.
- Initial forecast horizon: four weeks.
- Historical aggregates come from MySQL through Hibernate DAOs.
- Chronological evaluation prevents future-data leakage.
- Compare model performance with a simple baseline.
- Record model version, metrics, and forecast generation timestamps.
- Distinguish fulfilled rental demand from total customer demand.

## ADR-005: Reservation Concurrency

- Availability checks belong in the business layer.
- Database transactions must protect reservation creation.
- Concurrent requests for the same vehicle must not create overlapping
  confirmed reservations.
- The agreed implementation convention is a vehicle-row lock held through
  conflict validation and persistence; concurrency testing remains pending.

## Status

Initial architecture decisions.
Detailed validation and implementation remain pending.

## ADR-006: Invoice Calculation

The rental subtotal is based on the original agreed rental duration.

Rental subtotal =
    agreed rental days * agreed daily vehicle rate

Equipment subtotal =
    sum(agreed equipment daily price * quantity * agreed rental days)

Late fees =
    chargeable late days * applicable late-fee rate per day

Subtotal before VAT =
    rental subtotal + equipment subtotal + late fees

VAT amount =
    subtotal before VAT * VAT rate / 100

Grand total =
    subtotal before VAT + VAT amount

All monetary calculations use BigDecimal with a consistent rounding policy.

Late days must not be charged again as ordinary rental days.
The exact grace-period and late-day rounding rules will be finalized
before implementation.


## ADR-007: Fleet Administration and Public Catalogue (Approved Policy)

- ADMIN and authorized AGENT users can create and edit vehicle records.
- ADMIN controls vehicle/category activation and the equipment catalogue.
- Vehicle.active (NOT NULL, default TRUE) is separate from AVAILABLE, RENTED,
  and MAINTENANCE operational status. Deactivation is denied while there are
  active rentals or future confirmed reservations.
- VehicleCategory.active (NOT NULL, default TRUE) permits retiring a category
  without deleting historical vehicle relationships.
- Public browsing is permitted, but reservation submission requires an
  authenticated customer, server-side authorization and a fresh availability check.
- Servlet routes use context-relative `/vehicles`, `/admin`, and `/agent`;
  entity details use validated query parameters. State-changing operations are
  POST-only with CSRF protection.

## ADR-008: Maintenance and Extras Scope (Approved Policy)

- Maintenance scheduling rejects confirmed-reservation and active-rental
  conflicts inside a vehicle-row-locked transaction. No automatic cancellation.
- Planned maintenance may be modified/cancelled by authorized staff; completed
  record corrections require ADMIN approval, reason and append-only
  MaintenanceCorrection audit entries (old/new values, timestamp, approver).
- The Maintenance lifecycle distinguishes PLANNED, COMPLETED and CANCELLED.
- Equipment catalogue entries use `kind` PHYSICAL or SERVICE; additional-driver
  pricing is a SERVICE add-on in V1 using ReservationEquipment snapshots.
- Physical stock counts and allocations are explicitly out of scope in V1.
- Changes to shared entities require corresponding reviewed database migrations.

## ADR-009: Forecasting Dashboard Integration (Approved Design Contract)

- The Métier ForecastService provides latest valid category/week forecasts,
  model version and training status, chronological hold-out metrics (MAE/RMSE),
  baseline comparisons, and administrator-triggered retraining.
- Weeks start Monday; horizon is four future weeks. Forecasts are predictions,
  not observed demand, and pricing suggestions are deterministic rules.
- Retraining evaluates a candidate before activation and never discards the
  previous valid model on a failed run. Dashboard GET does not trigger training.
- Only ADMIN may request retraining through a CSRF-protected POST route.
- Final Java signatures, DTOs, scheduled model-loading strategy, and artifact
  publication mechanics remain implementation design tasks.
