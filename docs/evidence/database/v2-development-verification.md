# Rentique — Flyway V2 Development Database Verification

**Verification date:** 2026-11-24
**Environment:** Local development
**Database:** rentique
**MySQL version:** 8.4.13
**Flyway version:** 13.12.1

## Migration History

| Version | Description | Result |
|---|---|---|
| V1 | create schema metadata | Successful |
| V2 | create application schema | Successful |

## Schema Verification

| Metric | Actual | Expected | Result |
|---|---:|---:|---|
| Application tables | 13 | 13 | PASS |
| Foreign keys | 13 | 13 | PASS |
| CHECK constraints | 34 | 34 | PASS |
| Distinct secondary indexes | 24 | 24 | PASS |

## Independent Verification

The same schema was successfully created and verified in an isolated
Docker MySQL 8.4.13 database named `rentique_v2_test`.

## Scope

These results verify migration execution and database structure.
They do not establish application-level authorization, reservation
concurrency safety, or end-to-end billing correctness.
