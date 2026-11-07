# Rentique — Fleet Business Rules and Service Design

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
- Category deletion or deactivation requires a separate approved policy.

### BR-VEH-06 — Vehicle Deactivation

- Vehicles referenced by historical reservations or rentals must not
  be physically deleted.
- The current schema does not contain an administrative active flag.
- Proposed addition: Vehicle.active BOOLEAN DEFAULT TRUE.
- Deactivated vehicles must not appear as bookable catalogue entries.
- Deactivation during an active rental or future confirmed reservation
  requires an agreed operational procedure.

This proposal requires architecture approval before implementation.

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

- New reservations must be rejected when they conflict with maintenance.
- Planned maintenance must check existing confirmed reservations and
  active rentals before being accepted.
- Conflicts must be resolved through an agreed workflow.
- Maintenance scheduling must follow the shared vehicle-locking convention
  when checking and persisting allocation changes.
- No independent availability algorithm will be implemented.

### BR-MNT-05 — History Integrity

- Historical maintenance records should remain traceable.
- Editing completed maintenance requires authorization.
- Changes to costs or mileage must not silently erase relevant history.
- An audit/correction mechanism is proposed but not yet part of the schema.

## 5. Optional Equipment Business Rules

### BR-EQP-01 — Catalogue Validation

- Equipment name must be unique and nonempty.
- Daily price must be nonnegative.
- Equipment is active by default.
- Only active equipment is selectable for new reservations.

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

Equipment stock tracking is not currently defined.

For the initial version, the proposed scope is a priced extras catalogue.
Physical stock quantities and allocation checks require separate approval.

The classification of additional drivers as equipment or service remains open.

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
- Administrative actions require the ADMIN role.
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

Before implementation, confirm:

1. Vehicle administrative deactivation representation.
2. Equipment inventory requirements.
3. Treatment of additional drivers.
4. Maintenance correction and cancellation policy.
5. Resolution of maintenance conflicts with confirmed reservations.
6. Final DAO and service method signatures.
7. Vehicle status synchronization with rental and maintenance lifecycles.
8. Category deletion and deactivation policy.

These proposals must be reviewed with the technical lead before
changing shared entities, mappings, or database constraints.