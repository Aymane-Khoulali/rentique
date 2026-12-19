
# Rentique — Fleet Business Layer Integration Dependencies

> Design-stage reference. See the [technical report](../technical-report.md) for the implemented application.

## 1. Purpose

This document describes the current fleet business-layer implementation,
its integration requirements, and the responsibilities shared between
the Fleet module and the rest of Rentique.

Development branch: `feat/fleet-business-layer`

The implementation follows the architecture approved in commit `f614248`.

## 2. Implemented Components

### Validation Classes

Located under:

`src/main/java/ma/uir/awd/metier/validation/`

- `VehicleValidator` — vehicle inputs, specifications, pricing, and identifiers.
- `VehicleCategoryValidator` — category names and identifiers.
- `MaintenanceValidator` — maintenance periods, costs, mileage, and statuses.
- `EquipmentValidator` — optional extras, pricing, identifiers, and types.

These classes validate individual inputs without requiring database
connections or Hibernate entities.

### Service Interfaces

Located under:

`src/main/java/ma/uir/awd/metier/service/`

- `VehicleService`
- `VehicleCategoryService`
- `MaintenanceService`
- `EquipmentService`

The interfaces define provisional operations for fleet management.

Their implementations and persistence integration are not yet complete.

## 3. Shared Persistence Dependencies

The following components are required from the shared backend:

### Vehicle

- Vehicle entity and Hibernate mapping.
- VehicleCategory relationship.
- Unique licence plate constraint.
- Vehicle DAO for lookup and persistence.
- Administrative active flag.
- Operational status mappings.

Licence plate uniqueness must be checked against persisted vehicles.

The database UNIQUE constraint remains authoritative under concurrency.

### VehicleCategory

- VehicleCategory entity and Hibernate mapping.
- Unique category name constraint.
- Active/inactive state.
- DAO for category lookup and management.

Inactive categories cannot be selected for newly registered vehicles.

### Maintenance

- Maintenance entity and Hibernate mapping.
- Maintenance status enum.
- Maintenance DAO.
- MaintenanceCorrection entity and append-only audit persistence.
- Transaction coordination with reservation operations.

### Equipment

- Equipment entity and Hibernate mapping.
- Equipment DAO.
- Unique equipment name constraint.
- Active flag.
- PHYSICAL and SERVICE kind mapping.

Physical stock management is not required for V1.

## 4. Reservation Service Dependencies

The Fleet module must use the shared reservation business service.

The shared service is responsible for:

- Checking confirmed reservation conflicts.
- Checking active rental conflicts.
- Enforcing maintenance blocking periods.
- Coordinating vehicle-level locking.
- Preventing overlapping confirmed bookings.

Maintenance scheduling must reject conflicting reservations or rentals.

The check and maintenance insertion must execute within the same
database transaction using the shared locking convention.

The Fleet module must not implement an independent availability algorithm.

## 5. Authentication and Authorization

The shared authentication module must provide authenticated user
identity and role information.

Required permissions:

| Operation | Authorized roles |
|---|---|
| Create/edit vehicle | ADMIN, AGENT |
| Deactivate/reactivate vehicle | ADMIN |
| Manage categories | ADMIN |
| Create/update planned maintenance | ADMIN, AGENT |
| Approve completed maintenance corrections | ADMIN |
| Manage equipment catalogue | ADMIN |
| Browse customer catalogue | Public |
| Create reservation | Authenticated CUSTOMER |

Authorization must be enforced server-side.

The interfaces currently do not implement authorization.

## 6. Historical Data Integrity

The shared persistence and billing modules must preserve:

- Agreed vehicle rental prices.
- Agreed optional equipment prices.
- Completed maintenance history.
- Maintenance correction audit records.
- Historical reservations and invoices.

Changing current catalogue prices must not modify existing agreements.

## 7. Time and Money Conventions

### Dates

Maintenance intervals follow the half-open convention:

`[start, end)`

The start must occur before the end.

Stored timestamps follow the shared UTC policy.

The agency-local time zone is applied at the presentation boundary.

### Money

- Java uses `BigDecimal`.
- MySQL uses `DECIMAL(10,2)` for fleet prices and costs.
- Negative prices and costs are rejected.
- More than two decimal places are rejected.

## 8. Testing Status

Standalone validation test classes:

- `VehicleValidatorTest`
- `VehicleCategoryValidatorTest`
- `MaintenanceValidatorTest`
- `EquipmentValidatorTest`

The tests use dependency-free Java main methods because JUnit is
not yet configured in the shared Maven project.

Expected standalone test coverage:

| Validator | Test cases |
|---|---:|
| Vehicle | 10 |
| VehicleCategory | 10 |
| Maintenance | 18 |
| Equipment | 18 |
| Total | 56 |

Actual passing results must be confirmed by executing all four
test classes before the final assignment handoff.

The current tests cover local input validation only.

They do not yet cover database uniqueness, authentication,
reservation conflicts, Hibernate persistence, transaction locking,
or maintenance correction audit persistence.

## 9. Remaining Integration Work

Before full business-layer implementation:

1. Finalize Hibernate entity classes and mappings.
2. Define shared DAO interfaces and implementations.
3. Agree on service method signatures and DTOs.
4. Integrate licence plate and category-name uniqueness checks.
5. Integrate equipment-name uniqueness checks.
6. Provide transactional reservation/maintenance conflict coordination.
7. Implement authorization using the shared authentication module.
8. Implement maintenance correction audit persistence.
9. Add integration tests for concurrent booking and maintenance.
10. Confirm JUnit configuration with the technical lead.

## 10. Assignment Boundaries

This feature branch does not:

- Create or modify Hibernate entities.
- Create MySQL tables or migrations.
- Modify the Maven configuration.
- Implement Servlet or JSP pages.
- Implement independent reservation availability logic.
- Implement billing or forecasting calculations.

The current deliverable is a validated Java contract and input
validation foundation for future fleet business-layer integration.

## 11. Coordination Notes

The Fleet module can be integrated once Aymane's shared entity,
DAO, transaction, and authentication contracts are available.

Service methods are provisional and should be reviewed together
before writing persistence-connected implementations.

The next milestone is integration of the fleet business layer
with shared Hibernate persistence and transactional services.

## 12. Milestone 2 implementation and integration

The Hibernate equipment service updates catalogue rows in place and deactivates
them without deleting them. Reservation equipment retains its agreed price and
quantity. Reservation creation must validate the equipment's active state and
capture the current price within its own transaction.

The maintenance service checks committed confirmed reservations, active rentals
and planned maintenance for half-open overlaps while holding the vehicle write
lock. Active rental checks use actual pickup and planned return. The checks cover
maintenance-side writes on this branch. Reservation confirmation and rental
pickup must take the same vehicle write lock before reading availability or
writing a commitment. Their final availability check must include planned
maintenance and use a fresh read after acquiring the lock. Booking and pickup
writers should read maintenance without taking maintenance row locks while they
hold the vehicle lock, since lifecycle edits lock the maintenance row first.
Verify the shared protocol with concurrent confirmation and pickup tests when
integrating Aymane's branch.

Keep both services behind authenticated server-side entry points. Equipment
writes require ADMIN. Maintenance scheduling and lifecycle changes require ADMIN
or AGENT. Completed corrections require an authenticated ADMIN whose identity
the caller supplies from the session. The correction transaction verifies that
the approver exists, is active and holds the ADMIN role. The approver ID must
come from the authenticated session. Supported correction fields are
`startDate`, `endDate`, `type`, `cost`, `mileage` and `notes`.
Date corrections use ISO local date-time strings interpreted as UTC. The
record update and its audit entry commit together.
