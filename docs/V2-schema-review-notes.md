# Rentique — V2 Physical Schema Review Notes

**Source basis:** `entity-attributes.md`, `database-design.md`, `physical-schema-rules.md`, `architecture-decisions.md`, `database-erd.md` provided for review. The V2 migration is a *proposed implementation*; it has **not** been run against the local MySQL 8.4 server.

## Proposed implementation

- 13 application tables, matching the 13 named entities; Flyway V1 tables remain unchanged.
- Table naming: `users`, `vehicle_categories`, `vehicles`, `maintenance`, `maintenance_corrections`, `equipment`, `reservations`, `reservation_equipment`, `rentals`, `invoices`, `agency_settings`, `forecast_models`, `demand_forecasts`.
- InnoDB, utf8mb4, primary and unique keys, foreign keys (RESTRICT delete/update), appropriate indexes and row-level CHECK constraints.
- `DATETIME(6)` stores **UTC by application convention**. This type does not convert zones; Java/JDBC session behavior must be tested explicitly.
- Enum values align with the approved documents. Monetary types and agreed-price snapshots preserved.
- Nullable forecast performance metrics and artifact path enable a TRAINING/FAILED model record before successful evaluation (an implementation choice beyond the attribute table, which did not specify nullability).

## Open considerations before accepting as final design

1. **Reservation concurrency:** SQL cannot guarantee no overlapping intervals with these ordinary constraints. Vehicle-row locking, active status selection, and conflict checks must be implemented/tested atomically in the Métier layer.
2. **Maintenance correction audit:** A FK to `users` cannot guarantee approver has role ADMIN, nor enforce immutable audit entries. Role checks, append-only policy and correction transaction must be implemented, potentially augmented by DB privileges/triggers after design review.
3. **Rental status and invoice consistency:** CHECKs validate local numeric/time bounds, not cross-table lifecycle state or exact invoice arithmetic. These remain business-layer obligations.
4. **Forecast week starts Monday** and model artifact publication are not enforced in SQL; verify in the forecasting service and tests.
5. **License plate / category / equipment normalization** is not specified precisely; `utf8mb4_0900_ai_ci` gives case/accent-insensitive uniqueness, but whitespace and separator normalization must be specified and done before INSERT/UPDATE.
6. **Vehicle-to-rental** is derived through `rentals.reservation_id -> reservations.vehicle_id`, not duplicated as `rentals.vehicle_id`. This resolves a conceptual ERD edge without storing redundant data.
7. **Agency settings** allows several rows (no singleton rule specified). Add an explicit singleton policy in application code or a later reviewed migration.
8. **Billing policy** (partial-day rounding, late-fee grace period, line items) remains undecided and should not be silently encoded here.
9. **MySQL DDL is not transactionally rolled back** in the usual manner. Try V2 on a disposable database first; if a table creation fails halfway, inspect the partially created schema rather than blindly using `repair` or re-running against important data.
10. **Demo routes remain unauthenticated**; do not expose admin demos publicly even after the schema exists.

## Safe review procedure (do not run on the active `rentique` database yet)

1. Place `V2__create_application_schema.sql` at `src/main/resources/db/migration/`, preserving applied V1 unchanged.
2. Review this file and obtain agreement on the explicit physical choices (especially nullable metrics, physical table names, `agent_id` required, and UTC handling).
3. Test with a *disposable* MySQL database and separate migrator credentials; run `flyway:info` and `flyway:migrate` there first. Do **not** run `flyway:clean` on the active database.
4. Verify `information_schema` for 13 new tables, constraints, foreign keys, and indexes, and run negative-case SQL tests in the disposable DB.
5. Once verified, apply to the intended development database with a backup, then run `flyway:info`, `flyway:validate`, and `mvn clean package`.
6. Commit SQL, review notes, and verification evidence. Do not alter V2 after application; use V3+ for adjustments.
