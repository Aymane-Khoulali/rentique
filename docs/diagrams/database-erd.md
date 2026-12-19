# Rentique — Entity Relationship Diagram

> Design-stage reference. See the [technical report](../technical-report.md) for the implemented application.

Initial conceptual database model.

~~~mermaid
erDiagram
    USER ||--o{ RESERVATION : creates
    USER ||--o{ RENTAL : handles

    VEHICLE_CATEGORY ||--o{ VEHICLE : contains

    VEHICLE ||--o{ RESERVATION : booked_for
    VEHICLE ||--o{ RENTAL : rented_as
    VEHICLE ||--o{ MAINTENANCE : undergoes

    RESERVATION ||--o| RENTAL : becomes
    RENTAL ||--o| INVOICE : generates

    RESERVATION ||--o{ RESERVATION_EQUIPMENT : includes
    EQUIPMENT ||--o{ RESERVATION_EQUIPMENT : selected_in

    VEHICLE_CATEGORY ||--o{ DEMAND_FORECAST : forecasts
    FORECAST_MODEL ||--o{ DEMAND_FORECAST : produces
~~~

## Design Status

This is the initial conceptual ERD, not the final physical MySQL schema.

The detailed design will additionally include:
- Primary keys and foreign keys.
- Entity attributes and database constraints.
- AgencySettings configuration.
- ReservationEquipment quantity and historical pricing.
- Unique relationships between reservations, rentals, and invoices.
- Indexes supporting availability searches and demand forecasting.
- Hibernate association mappings.

The complete physical ERD will be finalized before database implementation.
