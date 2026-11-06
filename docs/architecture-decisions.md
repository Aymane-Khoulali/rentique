# Rentique — Architecture Decisions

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
- The precise locking strategy will be selected and tested during
  implementation.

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
