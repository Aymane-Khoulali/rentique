# Rentique — Fleet Module Requirements

> Design-stage reference. See the [technical report](../technical-report.md) for the implemented application.

## 1. Purpose and Scope

This document defines the functional requirements and user stories for the fleet-related modules of Rentique: vehicle management, maintenance management, optional equipment management, and the customer-facing vehicle catalogue.

The design follows the existing architecture in `docs/database-design.md`, `docs/entity-attributes.md`, `docs/physical-schema-rules.md`, and `docs/architecture-decisions.md`.

This is the agreed requirements baseline. Shared schema changes are documented separately and require coordinated implementation and migrations.

## 2. User Roles

- **Administrator:** Manages users, vehicle categories, fleet configuration, equipment catalogue, and overall fleet oversight. Can also perform authorized fleet operations.
- **Agent:** Manages vehicle records, views the fleet, records maintenance operations, and reviews maintenance history.
- **Customer:** Browses and filters vehicles, views details, selects rental dates, and requests availability checks.

The access policy below was agreed at the architecture review. Authorization must be enforced on the server, not inferred from navigation visibility.

## 3. Module A — Vehicle Management

### Functional Requirements

- FR-VEH-01: Authorized administrators and agents can create vehicles using an existing category.
- FR-VEH-02: Authorized administrators and agents can edit vehicle specifications and pricing.
- FR-VEH-03: Authorized staff can view and search the fleet.
- FR-VEH-04: Administrators can deactivate vehicles without removing historical references.
- FR-VEH-05: Administrators can manage vehicle categories.
- FR-VEH-06: The system rejects duplicate licence plates.
- FR-VEH-07: Vehicle records include brand, model, licence plate, fuel type, gearbox, seats, daily rate, mileage, optional photo path, and operational status.
- FR-VEH-08: The system distinguishes operational status from availability for selected rental dates.
- FR-VEH-09: Each vehicle has an administrative active flag, independent of its operational status.
- FR-VEH-10: Deactivated vehicles are excluded from new customer reservations but remain accessible to authorized staff for historical records.
- FR-VEH-11: Vehicle deactivation is rejected when the vehicle has an active rental or future confirmed reservation; staff must resolve those commitments before deactivation.

### User Stories

- As an agent, I want to register new vehicles so that the fleet catalogue stays current.
- As an agent, I want to update vehicle specifications and pricing while preserving previously agreed reservation prices.
- As an agent, I want to inspect vehicle status and maintenance history before handling a rental.
- As an administrator, I want to deactivate vehicles while preserving reservation and rental history.

## 4. Module B — Maintenance Management

### Functional Requirements

- FR-MNT-01: Authorized agents can record maintenance for an existing vehicle.
- FR-MNT-02: Maintenance records include start and end timestamps, type, mileage, cost, and optional notes.
- FR-MNT-03: Authorized staff can view maintenance history by vehicle.
- FR-MNT-04: Maintenance intervals are validated before saving.
- FR-MNT-05: Maintenance periods prevent conflicting reservations through the shared reservation availability service.
- FR-MNT-06: Planned maintenance that conflicts with an existing confirmed booking or active rental is rejected; staff must resolve the underlying commitment before retrying.
- FR-MNT-07: Planned maintenance can be updated or cancelled by authorized agents or administrators, preserving history.
- FR-MNT-08: Completed maintenance corrections require administrator authorization, a reason, and an append-only audit record.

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
- FR-EQP-07: V1 does not track physical stock allocation; catalogue activation determines whether an extra can be newly selected.
- FR-EQP-08: Extras distinguish PHYSICAL equipment from SERVICE add-ons, including additional drivers; selection and agreed price snapshots use ReservationEquipment in V1.

### User Stories

- As an administrator, I want to maintain the optional equipment catalogue.
- As a customer, I want to select optional extras and understand their daily cost.
- As an administrator, I want to deactivate unavailable extras without deleting historical bookings.

## 6. Module D — Customer Vehicle Catalogue

### Functional Requirements

- FR-CAT-01: Visitors and authenticated customers can browse active vehicles through the public catalogue without logging in.
- FR-CAT-02: Cards display a photo or placeholder, category, brand, model, daily price, and essential specifications.
- FR-CAT-03: Customers can filter by category, fuel type, gearbox, and price range.
- FR-CAT-04: Customers can select pickup and planned return timestamps.
- FR-CAT-05: The catalogue validates that the return occurs after pickup.
- FR-CAT-06: Vehicle detail pages show complete specifications and pricing.
- FR-CAT-07: Date-based availability is supplied by the shared reservation business service.
- FR-CAT-08: The interface distinguishes operational status from confirmed date-based availability.
- FR-CAT-09: The booking action delegates to the shared reservation workflow.
- FR-CAT-10: Authentication is required before creating or confirming a reservation.
- FR-CAT-11: Visitors who attempt to reserve a vehicle are redirected to the login page, with their intended reservation details preserved.
- FR-CAT-12: Deactivated vehicles are excluded from public catalogue search results.
- FR-CAT-13: Vehicle availability remains provisional until the reservation transaction commits successfully.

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

## 8. Out of Scope for Ghizlane’s Original Design Assignment

- Hibernate entity implementation
- MySQL tables and migrations
- Shared reservation availability algorithm
- Authentication implementation
- Rental and invoicing lifecycle
- Machine-learning model implementation
- Maven configuration changes
- Shared schema modifications

## 9. Architecture Review Decisions

1. Approved: Vehicle includes a separate administrative `active` flag.
2. Approved: Optional equipment is a priced extras catalogue without stock tracking in V1.
3. Approved: Additional drivers are service-type add-ons.
4. Approved policy: Agents may modify planned maintenance, while completed maintenance corrections require administrator authorization and audit history.
5. Approved policy: Maintenance scheduling is rejected when it conflicts with confirmed reservations or active rentals.
6. Approved: The catalogue is public, but reservations require authentication.

These policy decisions were agreed during the joint architecture review. Java method signatures, final database migrations, and operational test cases remain implementation work.
