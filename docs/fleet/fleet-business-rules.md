# Rentique — Fleet Business Rules and Service Design

> Design-stage reference. See the [technical report](../technical-report.md) for the implemented application.

## 1. Purpose

This document specifies the proposed validation rules, business constraints,
entity relationships, DAO responsibilities, and Métier service interfaces
for the fleet modules.

It complements `fleet-requirements.md` and follows the existing shared
database architecture. No shared schema modifications are implemented here.

## 2. Entity Relationships

The fleet modules use the following existing entities:

- VehicleCategory (1) → (N) Vehicle
- Vehicle (1) → (N) Maintenance
- Vehicle (1) → (N) Reservation
- Reservation (1) → (N) ReservationEquipment
- Equipment (1) → (N) ReservationEquipment

The catalogue reads vehicle information but does not own reservations.

The existing ReservationEquipment association stores quantities and
historical agreed equipment prices.

## 3. Vehicle Validation Rules

### BR-VEH-01 — Required Fields

Vehicle creation requires:

- Existing vehicle category
- Brand and model
- Unique licence plate
- Fuel type
- Gearbox
- Number of seats
- Daily rental rate
- Mileage
- Operational status

The photo path is optional.

### BR-VEH-02 — Licence Plate Uniqueness

- Licence plates must be unique across the fleet.
- Leading and trailing whitespace must be removed.
- Uniqueness must be enforced by both business validation and the
  existing database UNIQUE constraint.
- A normalization strategy for case and separators must be agreed upon.

### BR-VEH-03 — Numeric Values

- Seats must be greater than zero.
- Daily rental rate must be nonnegative.
- Mileage must be nonnegative.
- Money uses Java BigDecimal and MySQL DECIMAL(10,2).
- Mileage must not be reduced without an authorized correction process.

### BR-VEH-04 — Allowed Values

Fuel types:

- PETROL
- DIESEL
- HYBRID
- ELECTRIC

Gearbox types:

- MANUAL
- AUTOMATIC

Operational statuses:

- AVAILABLE
- RENTED
- MAINTENANCE

Date-based availability must never be inferred from status alone.

### BR-VEH-05 — Category Management

- Category names must be nonempty and unique.
- Vehicles must reference an existing category.
- A category referenced by vehicles cannot be physically deleted.
- Categories referenced by vehicles cannot be physically deleted; use administrative deactivation.
- Categories receive an `active` flag; inactive categories are not selectable for newly registered vehicles, but historical references remain intact.

### BR-VEH-06 — Vehicle Deactivation

- Each vehicle has an administrative `active` flag.
- `active` defaults to `true`.
- The `active` flag is independent of operational status:
  `AVAILABLE`, `RENTED`, or `MAINTENANCE`.
- Only administrators may deactivate or reactivate vehicles.
- Deactivated vehicles remain in the database to preserve
  reservation, rental, maintenance, and invoice history.
- Deactivated vehicles must not appear as bookable catalogue entries.
- Deactivation is rejected when an active rental or future confirmed
  reservation exists for the vehicle.
- Staff must resolve outstanding commitments before deactivation.
- Reactivation requires an authorized administrator and does not
  automatically make a vehicle available for a selected date range.
- Deactivation and reactivation must be validated in the Métier layer.

The Vehicle.active design decision is approved. Its database mapping
and migration will be implemented as part of the shared schema.

## 4. Maintenance Business Rules

### BR-MNT-01 — Required Information

Each maintenance record requires:

- Existing vehicle
- Start timestamp
- End timestamp
- Maintenance type
- Mileage
- Cost

Notes are optional.

### BR-MNT-02 — Date Validation

- Maintenance start must occur before maintenance end.
- Timestamps follow the shared UTC storage policy.
- The interface displays dates in agency-local time.
- Maintenance intervals use [start, end).

### BR-MNT-03 — Date Conflicts

Two intervals overlap when:

existing_start < requested_end

AND

existing_end > requested_start

Maintenance records must not create conflicting vehicle allocations.

The shared reservation business service owns availability checks.

### BR-MNT-04 — Reservation Interaction

- New reservations must be rejected when they overlap scheduled
  maintenance for the selected vehicle.
- Maintenance scheduling must check existing confirmed
  reservations and active rentals before acceptance.
- If a conflict exists, scheduling is rejected with a clear
  explanation identifying the affected vehicle and period.
- Confirmed reservations must never be automatically cancelled
  or rescheduled by the maintenance module.
- An authorized administrator or agent must resolve conflicting
  reservations through the shared reservation workflow before
  maintenance can be scheduled.
- Maintenance scheduling and reservation confirmation must use
  the same vehicle-level locking convention.
- The conflict check and maintenance insertion must occur
  within the same database transaction.
- Intervals use the shared half-open convention [start, end).

### BR-MNT-05 — History Integrity

- Completed maintenance records must remain traceable.
- Administrators can authorize corrections to completed records.
- Agents can create and update planned maintenance records,
  subject to authorization and conflict validation.
- Corrections to completed maintenance must preserve the
  previous values, correction reason, responsible user,
  and correction timestamp.
- Historical maintenance records must not be physically deleted.
- Cancellation of planned maintenance must be explicit and
  must not erase its history.
- Maintenance records have a PLANNED, COMPLETED, or CANCELLED lifecycle status.
- Completed-record corrections create append-only `MaintenanceCorrection` rows
  containing field name, previous value, replacement value, reason,
  approving administrator, and correction timestamp.
- Corrections must be persisted transactionally with the underlying change.
- The final schema must support the approved correction and
  cancellation mechanisms before these operations are implemented.

## 5. Optional Equipment Business Rules

### BR-EQP-01 — Catalogue Validation

- Equipment name must be unique and nonempty.
- Daily price must be nonnegative.
- Equipment is active by default.
- Each extra has a `kind` of `PHYSICAL` or `SERVICE`. Additional drivers use `SERVICE` in V1.
- Only active equipment is selectable for new reservations.
- Service-type add-ons have no physical inventory allocation in V1.

### BR-EQP-02 — Reservation Selection

- Selections reference existing equipment.
- Quantity must be greater than zero.
- A reservation cannot contain duplicate entries for the same equipment.
- The existing unique constraint on (reservation_id, equipment_id)
  prevents duplicates.
- The agreed daily price must be saved at reservation time.

### BR-EQP-03 — Historical Pricing

- Changing catalogue prices must not modify past agreements.
- Deactivation must not remove equipment from historical reservations.
- Invoice calculations use agreed prices, not current catalogue prices.

### BR-EQP-04 — Inventory Scope

- Rentique V1 uses a priced optional-extras catalogue.
- Physical equipment stock quantities are not tracked in V1.
- Equipment availability depends on catalogue activation,
  not inventory allocation.
- Only active extras can be selected for new reservations.
- Existing reservations retain their equipment selections
  and agreed daily prices even after catalogue deactivation.

### BR-EQP-05 — Additional Drivers

- Additional drivers are classified as service-type add-ons,
  not physical equipment inventory.
- For V1, additional-driver pricing may use the existing
  Equipment and ReservationEquipment structures.
- Service-type add-ons must be clearly distinguished from
  physical equipment in the application interface.
- Additional-driver charges use agreed price snapshots,
  preserving historical invoice calculations.
- Driver identity verification is not implemented as a separate add-on feature in V1; any legal/insurance eligibility requirements must be evaluated before offering additional-driver booking in a real deployment.
- An additional driver is priced as an extra, not as a separate vehicle inventory item.

## 6. Customer Catalogue Business Rules

### BR-CAT-01 — Filtering

The catalogue supports filtering by:

- Vehicle category
- Fuel type
- Gearbox
- Minimum and maximum daily price

Invalid filter combinations must produce a clear validation message.

### BR-CAT-02 — Date Selection

- Pickup timestamp is required for a date-based availability search.
- Planned return timestamp is required.
- Planned return must occur after pickup.
- The interface must use the agency-local time zone.

### BR-CAT-03 — Availability

- Vehicle operational status and date-based availability are distinct.
- The reservation service supplies the authoritative availability result.
- The catalogue must not duplicate reservation conflict logic.
- Availability displayed to the customer is provisional until the
  reservation transaction successfully commits.
- Public catalogue browsing does not require authentication.
- Creating or confirming a reservation requires an authenticated
  customer account.
- A vehicle must be administratively active to be bookable.
- Unauthenticated booking attempts must redirect to login,
  preserving the intended vehicle and rental dates.
- Redirected reservation details must be validated again
  after authentication.

### BR-CAT-04 — Pricing Display

- Daily rental prices are displayed in MAD.
- The displayed estimate must identify its rental-period assumptions.
- Final pricing comes from the shared reservation and billing services.
- Catalogue rate changes cannot alter agreed reservation rates.

## 7. Proposed DAO Interfaces

The DAO layer manages persistence and queries through Hibernate.

### VehicleDao

- findById(id)
- findAll()
- findByLicensePlate(licensePlate)
- findByCategory(categoryId)
- searchByFilters(categoryId, fuelType, gearbox, minRate, maxRate)
- save(vehicle)
- update(vehicle)

### VehicleCategoryDao

- findById(id)
- findAll()
- findByName(name)
- save(category)
- update(category)

### MaintenanceDao

- findById(id)
- findByVehicle(vehicleId)
- findOverlappingPeriods(vehicleId, start, end)
- save(maintenance)
- update(maintenance)

### EquipmentDao

- findById(id)
- findAll()
- findActive()
- findByName(name)
- save(equipment)
- update(equipment)

These are design-level method names, not finalized Java signatures.

## 8. Proposed Métier Service Interfaces

### VehicleService

Responsibilities:

- Validate vehicle information.
- Enforce licence plate uniqueness.
- Manage categories and fleet updates.
- Apply approved vehicle deactivation rules.
- Coordinate vehicle status changes.

Proposed operations:

- createVehicle(...)
- updateVehicle(...)
- deactivateVehicle(vehicleId)
- listVehicles(filters)
- getVehicleDetails(vehicleId)

### MaintenanceService

Responsibilities:

- Validate maintenance information and dates.
- Check conflicts using shared reservation coordination.
- Preserve maintenance history.
- Coordinate vehicle locking and transactional persistence.

Proposed operations:

- scheduleMaintenance(...)
- updateMaintenance(...)
- getVehicleMaintenanceHistory(vehicleId)

### EquipmentService

Responsibilities:

- Validate equipment information and pricing.
- Manage the equipment catalogue.
- Activate and deactivate optional extras.
- Expose eligible extras to reservation workflows.

Proposed operations:

- createEquipment(...)
- updateEquipment(...)
- deactivateEquipment(equipmentId)
- listActiveEquipment()

### VehicleCatalogueService

Responsibilities:

- Retrieve customer-visible vehicles.
- Apply catalogue filters.
- Delegate date-based availability checks.
- Prepare vehicle details and pricing display data.

Proposed operations:

- searchCatalogue(filters, rentalPeriod)
- getVehicleDetails(vehicleId)
- getAvailability(vehicleId, rentalPeriod)

## 9. Security and Error Handling

- Server-side validation is mandatory.
- Category, equipment catalogue, and activation/deactivation administration require the ADMIN role.
- Authorized ADMIN and AGENT users may create or update vehicle records; server-side permission checks apply to each operation.
- Maintenance write operations require an authorized AGENT or ADMIN role.
- Customers cannot modify fleet or maintenance records.
- Invalid entity references must be rejected.
- Validation errors must produce understandable messages.
- Persistence errors must not expose SQL statements or internal exceptions.
- Concurrent booking and maintenance operations must respect the
  approved locking and transaction strategy.

## 10. Important Edge Cases

1. Two vehicles are submitted with the same licence plate.
2. A vehicle is deactivated while future bookings exist.
3. An administrator changes a vehicle price after reservation confirmation.
4. Maintenance starts exactly when a reservation ends.
5. Maintenance overlaps an existing confirmed booking.
6. A maintenance record has an end time before its start.
7. A vehicle accumulates multiple maintenance records.
8. Equipment is deactivated after being reserved.
9. Two identical equipment selections are submitted for one reservation.
10. The catalogue receives a minimum price greater than its maximum.
11. A customer views a vehicle that becomes unavailable before booking.
12. A vehicle photo is missing or invalid.

## 11. Architecture Dependencies and Open Decisions

Architecture review decisions and remaining implementation work:

1. Approved: Vehicle uses a separate administrative `active` flag.
2. Approved: Equipment uses a priced extras catalogue without stock tracking in V1.
3. Approved: Additional drivers are service-type add-ons using the existing reservation extras structure in V1.
4. Approved policy: Maintenance conflicts are rejected, and completed maintenance corrections require an audit trail.
5. Approved: Vehicle availability and maintenance scheduling use shared transaction and locking conventions.
6. Pending implementation design: Final Java DAO and service method signatures.
7. Pending implementation design: Vehicle status synchronization with rental and maintenance lifecycles.
8. Approved policy: Vehicle categories referenced by existing vehicles cannot be physically deleted; deactivation is preferred.

The above policy decisions are agreed. Final Java interfaces, migrations,
locking tests, and synchronization mechanics must be confirmed before coding.
