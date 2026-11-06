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
| Maintenance | Vehicle maintenance history and periods |
| Equipment | Optional rental equipment |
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
3. Vehicle status must be distinguished from date-based availability.
4. Historical rental prices must remain unchanged.
5. Pickup and return operations must enforce valid lifecycle transitions.
6. Only authorized roles may access protected operations.
7. ML training data must be retrieved through the DAO layer.
8. Forecasts must be identified as predictions rather than actual rentals.

## Machine Learning

Primary task: weekly rental demand forecasting by vehicle category.

Training source: MySQL rental history obtained through Hibernate DAOs.

Minimum historical data: two years and 1,000 rentals.

Evaluation: chronological train/test split, baseline comparison,
MAE and RMSE.

Secondary feature: forecast-assisted pricing recommendations
implemented through configurable business rules.

## Status

Initial conceptual design.
Attributes, constraints, cardinalities, indexes, and Hibernate mappings
will be refined before database implementation.
