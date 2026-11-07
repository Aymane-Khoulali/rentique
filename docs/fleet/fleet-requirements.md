# Rentique — Fleet Module Requirements

## 1. Purpose and Scope

This document defines the functional requirements and user stories for the fleet-related modules of Rentique: vehicle management, maintenance management, optional equipment management, and the customer-facing vehicle catalogue.

The design follows the existing architecture in `docs/database-design.md`, `docs/entity-attributes.md`, `docs/physical-schema-rules.md`, and `docs/architecture-decisions.md`.

This document is a design proposal. It does not authorize changes to the shared schema.

## 2. User Roles

- **Administrator:** Manages vehicle categories, vehicle records, equipment catalogue, and fleet oversight.
- **Agent:** Views vehicles, records maintenance operations, and reviews maintenance history.
- **Customer:** Browses and filters vehicles, views details, selects rental dates, and requests availability checks.

Role permissions are proposed and require agreement before implementation.

## 3. Module A — Vehicle Management

### Functional Requirements

- FR-VEH-01: Administrators can create vehicles using an existing category.
- FR-VEH-02: Administrators can edit vehicle specifications and pricing.
- FR-VEH-03: Authorized staff can view and search the fleet.
- FR-VEH-04: Administrators can deactivate vehicles without removing historical references.
- FR-VEH-05: Administrators can manage vehicle categories.
- FR-VEH-06: The system rejects duplicate licence plates.
- FR-VEH-07: Vehicle records include brand, model, licence plate, fuel type, gearbox, seats, daily rate, mileage, optional photo path, and operational status.
- FR-VEH-08: The system distinguishes operational status from availability for selected rental dates.

### User Stories

- As an administrator, I want to register new vehicles so that the fleet catalogue stays current.
- As an administrator, I want to update rates and specifications without changing previously agreed reservation prices.
- As an agent, I want to inspect vehicle status and maintenance history before handling a rental.
- As an administrator, I want to deactivate vehicles while preserving reservation and rental history.

## 4. Module B — Maintenance Management

### Functional Requirements

- FR-MNT-01: Authorized agents can record maintenance for an existing vehicle.
- FR-MNT-02: Maintenance records include start and end timestamps, type, mileage, cost, and optional notes.
- FR-MNT-03: Authorized staff can view maintenance history by vehicle.
- FR-MNT-04: Maintenance intervals are validated before saving.
- FR-MNT-05: Maintenance periods prevent conflicting reservations through the shared reservation availability service.
- FR-MNT-06: Planned maintenance that conflicts with an existing booking must be rejected or escalated for an agreed resolution workflow.

### User Stories

- As an agent, I want to schedule maintenance to keep unavailable vehicles from being booked.
- As an agent, I want to record servicing expenses and mileage for traceability.
- As an administrator, I want to view maintenance history and costs by vehicle.

## 5. Module C — Optional Equipment

### Functional Requirements

- FR-EQP-01: Administrators can create and edit optional equipment catalogue entries.
- FR-EQP-02: Each equipment entry has a unique name, daily price, and active flag.
- FR-EQP-03: Administrators can activate or deactivate catalogue entries.
- FR-EQP-04: Customers can view active optional extras during reservation.
- FR-EQP-05: Reservation equipment selections store quantities and agreed daily prices through the existing ReservationEquipment entity.
- FR-EQP-06: Price changes do not modify historical reservation prices.

### User Stories

- As an administrator, I want to maintain the optional equipment catalogue.
- As a customer, I want to select optional extras and understand their daily cost.
- As an administrator, I want to deactivate unavailable extras without deleting historical bookings.

## 6. Module D — Customer Vehicle Catalogue

### Functional Requirements

- FR-CAT-01: Customers and visitors can browse eligible vehicle cards.
- FR-CAT-02: Cards display a photo or placeholder, category, brand, model, daily price, and essential specifications.
- FR-CAT-03: Customers can filter by category, fuel type, gearbox, and price range.
- FR-CAT-04: Customers can select pickup and planned return timestamps.
- FR-CAT-05: The catalogue validates that the return occurs after pickup.
- FR-CAT-06: Vehicle detail pages show complete specifications and pricing.
- FR-CAT-07: Date-based availability is supplied by the shared reservation business service.
- FR-CAT-08: The interface distinguishes operational status from confirmed date-based availability.
- FR-CAT-09: The booking action delegates to the shared reservation workflow.

### User Stories

- As a customer, I want to compare vehicles by price and specifications.
- As a customer, I want to filter results to find suitable vehicles.
- As a customer, I want to choose rental dates and see whether a vehicle is available.
- As a customer, I want to open a vehicle details page before proceeding with a reservation.

## 7. Cross-Module Requirements

- Use the established Model → DAO → Métier → Web architecture.
- Use Hibernate ORM and the existing MySQL schema conventions.
- Represent monetary amounts with BigDecimal.
- Store timestamps consistently in UTC and display them in the agency's local time zone.
- Treat reservation and maintenance intervals as half-open: [start, end).
- Preserve historical rental and equipment prices.
- Enforce authorization in the web and business layers.
- Validate user input on the server even when client-side validation exists.
- Do not create a separate availability algorithm in the fleet module.
- Provide unit tests for validation and business rules, plus integration tests when persistence is implemented.

## 8. Out of Scope for This Assignment

- Hibernate entity implementation
- MySQL tables and migrations
- Shared reservation availability algorithm
- Authentication implementation
- Rental and invoicing lifecycle
- Machine-learning model implementation
- Maven configuration changes
- Shared schema modifications

## 9. Open Decisions for Architecture Review

1. Should Vehicle include a separate active flag for administrative deactivation?
2. Does optional equipment require stock tracking, or will it be a priced extras catalogue only?
3. Is an additional driver represented as equipment or as a separate service?
4. Which vehicle maintenance operations can agents modify after creation?
5. What should happen when new maintenance conflicts with an existing confirmed reservation?
6. Should the vehicle catalogue be publicly browsable, with authentication required only for booking?

These decisions must be reviewed with the technical lead before implementation.