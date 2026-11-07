# Rentique — Database Design

## Project
Rentique — Intelligent Car Rental & Fleet Management Platform

## Database
MySQL with Hibernate ORM.

## Core Entities

| Entity | Responsibility |
|---|---|
| User | Authentication, user accounts, and roles |
| VehicleCategory | Vehicle classification |
| Vehicle | Fleet specifications and pricing |
| Maintenance | Vehicle maintenance history, scheduled periods and lifecycle status |
| MaintenanceCorrection | Append-only audit of administrator-approved completed-maintenance corrections |
| Equipment | Priced physical equipment and service-type extras (no V1 stock tracking) |
| Reservation | Customer bookings and selected dates |
| ReservationEquipment | Selected equipment, quantities, and prices |
| Rental | Pickup and return lifecycle |
| Invoice | Rental charges, taxes, and penalties |
| AgencySettings | VAT and late-fee configuration |
| ForecastModel | ML model version and evaluation metadata |
| DemandForecast | Predicted demand by vehicle category and week |

## Core Relationships

- One VehicleCategory has many Vehicles.
- One Vehicle has many Reservations.
- One Vehicle has many Rentals.
- One Vehicle has many Maintenance records.
- One Maintenance may have many MaintenanceCorrection audit entries.
- One User acting as an administrator may approve many MaintenanceCorrection entries.
- A VehicleCategory can be deactivated while retaining historical vehicle references.
- One User can create many Reservations.
- One User acting as an agent can handle many Rentals.
- One Reservation may produce one Rental.
- One Rental may produce one Invoice.
- Reservations and Equipment have a many-to-many relationship,
  represented through ReservationEquipment.
- One VehicleCategory can have many DemandForecast records.
- One ForecastModel can produce many DemandForecast records.

## Business Constraints

1. Reservations must not overlap for the same vehicle.
2. Maintenance periods must prevent conflicting bookings.
3. Vehicle operational status and administrative `active` flag must be distinguished from date-based availability.
4. Referenced vehicle categories and vehicles are deactivated rather than deleted.
5. Maintenance scheduling rejects overlaps with confirmed reservations and active rentals, under shared vehicle-row locking.
6. Completed maintenance corrections are administrator-authorized and append-only audited.
7. Optional extras are tagged PHYSICAL or SERVICE; V1 does not track stock.
8. Catalogue browsing is public; reservation submission requires authentication.
9. Historical rental prices must remain unchanged.
10. Pickup and return operations must enforce valid lifecycle transitions.
11. Only authorized roles may access protected operations; authorized agents may manage vehicle records.
12. ML training data must be retrieved through the DAO layer.
13. Forecasts must be identified as predictions rather than actual rentals.

## Machine Learning

Primary task: weekly rental demand forecasting by vehicle category.

Training source: MySQL rental history obtained through Hibernate DAOs.

Minimum historical data: two years and 1,000 rentals.

Evaluation: chronological train/test split, baseline comparison,
MAE and RMSE.

Secondary feature: forecast-assisted pricing recommendations
implemented through configurable business rules.

## Status

Conceptual design updated after fleet architecture review.
Detailed SQL migrations, exact Hibernate mappings, constraints and indexes
still require implementation and testing; no tables are created by these documents.
