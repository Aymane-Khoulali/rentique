# Rentique — Rental Backend Checkpoint

Date: 2026-12-06
Branch: feat/core-application-services

## Implemented

- RentalService interface and Hibernate implementation
- Transactional rental pickup
- Transactional rental return
- Rental ACTIVE / RETURNED lifecycle
- Reservation PICKED_UP / COMPLETED transitions
- Vehicle RENTED / AVAILABLE transitions
- Pickup and return mileage, fuel and timestamps
- Active, vehicle and customer rental listings

## Verified

- Rental pickup integration: 11 checks passed
- Rental return integration: 13 checks passed
- Rental listing integration: 10 checks passed
- Concurrent pickup integration: 5 checks passed
- Full database regression: 28/28 executable classes passed

## Remaining before HTTP integration

1. Enforce authenticated staff authorization for rental returns.
2. Coordinate maintenance scheduling with rental/reservation vehicle locks.
3. Verify late returns and future reservation interactions.
4. Review historical return timestamps and current maintenance state.
5. Add cross-service conflict and rollback integration tests.
6. Configure a production-appropriate Hibernate connection pool.
7. Keep invoice generation in the separate invoice service.

## Status

Completed development checkpoint, not production-ready.
Do not expose rental mutations publicly until authorization
and cross-service safety requirements are addressed.
