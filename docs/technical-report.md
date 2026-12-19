# Rentique | Technical report

**Advanced Web Development (JEE), 2026–2027 · Université Internationale de Rabat**
**Aymane Khoulali and Ghizlane Chahid**

## Application and architecture

Rentique manages vehicle inventory and maintenance, customer reservations, staff pickup and return, and invoicing. The administration area displays four-week demand forecasts, model evaluation, and advisory rate adjustments.

Rentique uses Java 17, Maven, Tomcat 9, Hibernate and MySQL. Servlets handle HTTP requests and invoke business services. JSP views use JSTL and Expression Language to render the results. Session authentication identifies the user and the authorization filter checks their active role for protected URLs. Invoice history queries are scoped to the signed-in customer.

The catalogue supports category, fuel, gearbox, price range and date range searches. Customers select optional equipment at booking; the reservation stores the agreed equipment price and quantity for subsequent invoicing. Administrators manage account identity, role and activation with password hashing and self-deactivation protection. Staff can manage vehicles and ordinary maintenance operations, and can review completed rentals assigned to them. Maintenance corrections require administrator authorization. The billing settings page persists VAT and late-fee rates. The revenue dashboard aggregates VAT-inclusive invoice totals by issue month and by the vehicle's current category.

Staff can cancel pending or confirmed bookings and expire a request whose pickup window has ended. Maintenance transitions update vehicle status while holding the vehicle lock.

During pickup the service records the actual time, odometer and fuel readings. During return it updates the rental, reservation and vehicle, then issues the invoice in the same transaction. The invoice stores amounts and rate snapshots. A billing failure rolls back the return. MySQL also enforces one invoice per rental.

Controllers invoke Métier interfaces for both reads and writes. The Métier layer calls DAO contracts, including `IApplicationReadDao`, `IWeeklyRentalDemandDao`, `IPublishedDemandForecastDao`, `IRevenueDao`, and `IAgencySettingsDao`. Transactional business operations use `IUnitOfWorkDao` and `IDataSession` to control transactions, locks and persistence without Hibernate-specific code. HQL and SQL statements live in the DAO package.

The forecasting servlet calls `IForecastMetier`. Its implementation reads dashboard data through forecasting DAO interfaces and delegates retraining to the business layer, which invokes the Python evaluator.

## UML class diagrams

### Persistence boundary

~~~mermaid
classDiagram
    direction TB
    StaffRentalServlet ..> IApplicationReadMetier
    IApplicationReadMetier <|.. ApplicationReadMetierImpl
    ApplicationReadMetierImpl ..> IApplicationReadDao
    IApplicationReadDao <|.. ApplicationReadDaoImpl
    HibernateRentalService ..> IUnitOfWorkDao
    IUnitOfWorkDao <|.. HibernateUnitOfWorkDao
    IUnitOfWorkDao --> IDataSession
~~~

### Rental and billing

~~~mermaid
classDiagram
    direction TB
    class RentalService {
        <<interface>>
    }
    class InvoiceService {
        <<interface>>
    }
    StaffRentalServlet ..> RentalService
    CustomerInvoiceServlet ..> InvoiceService
    RentalService <|.. HibernateRentalService
    InvoiceService <|.. HibernateInvoiceService
    HibernateRentalService --> RentalReturnRepository
    RentalReturnRepository ..> Rental
    RentalReturnRepository ..> HibernateInvoiceService : issues within return transaction
    HibernateInvoiceService ..> Invoice
~~~

### Forecasting

~~~mermaid
classDiagram
    direction TB
    class IForecastMetier {
        <<interface>>
    }
    AdminForecastingServlet ..> IForecastMetier
    IForecastMetier <|.. ForecastMetierImpl
    ForecastMetierImpl ..> RealDemandForecastJob : delegates through retraining service
    ForecastMetierImpl ..> IWeeklyRentalDemandDao
    ForecastMetierImpl ..> IPublishedDemandForecastDao
    RealDemandForecastJob ..> IWeeklyRentalDemandDao
    RealDemandForecastJob ..> IPublishedDemandForecastDao
    IPublishedDemandForecastDao <|.. PublishedDemandForecastDao
    IWeeklyRentalDemandDao <|.. WeeklyRentalDemandDao
    PublishedDemandForecastDao ..> ForecastModel
    PublishedDemandForecastDao ..> DemandForecast
~~~

### Administration

~~~mermaid
classDiagram
    direction TB
    AdminUsersServlet ..> IUserMetier
    IUserMetier <|.. UserMetierImpl
    UserMetierImpl ..> User
    AdminAgencySettingsServlet ..> IAgencySettingsMetier
    IAgencySettingsMetier <|.. AgencySettingsMetierImpl
    AgencySettingsMetierImpl ..> IAgencySettingsDao
    IAgencySettingsDao <|.. AgencySettingsDao
    AgencySettingsDao ..> AgencySettings
    AdminRevenueServlet ..> IRevenueMetier
    IRevenueMetier <|.. RevenueMetierImpl
    RevenueMetierImpl ..> IRevenueDao
    IRevenueDao <|.. RevenueDao
    RevenueDao ..> Invoice
~~~

### Core entity associations

~~~mermaid
classDiagram
    direction TB
    User "1" -- "0..*" Reservation : customer
    User "1" -- "0..*" Rental : agent
    VehicleCategory "1" -- "0..*" Vehicle
    Vehicle "1" -- "0..*" Reservation
    Vehicle "1" -- "0..*" Maintenance
    Reservation "1" -- "0..1" Rental
    Rental "1" -- "0..1" Invoice
    Reservation "1" -- "0..*" ReservationEquipment
    Equipment "1" -- "0..*" ReservationEquipment
    VehicleCategory "1" -- "0..*" DemandForecast
    ForecastModel "1" -- "0..*" DemandForecast
    Maintenance "1" -- "0..*" MaintenanceCorrection
~~~

## Database schema and seed

The [Flyway migrations](../src/main/resources/db/migration/) are the importable MySQL schema. They create schema metadata and the application tables and add storage for fitted forecast payloads. Hibernate validates the deployed schema. The [isolated demo guide](local-demo.md) documents build, migration, seeding and browser verification.

| Tables | Relationships and purpose |
| --- | --- |
| `users`, `vehicle_categories`, `vehicles` | Accounts and roles. Each vehicle belongs to one category and has a unique plate. |
| `maintenance`, `maintenance_corrections` | Maintenance records belong to a vehicle. Corrections refer to the affected maintenance record. |
| `reservations`, `equipment`, `reservation_equipment` | Reservations reference a customer and vehicle. The association table implements the many-to-many relationship with equipment, quantity and historical rate. |
| `rentals`, `invoices`, `agency_settings` | Each rental references a unique reservation and a staff agent. Each invoice references a unique rental. Agency settings hold VAT and late-fee rates. |
| `forecast_models`, `demand_forecasts`, `schema_metadata` | Forecasts link a model and category to a Monday week start. Model, category and week form a unique forecast key. Metadata identifies the seeded database. |

The [seed generator](../scripts/generate-demo-rental-history.py) creates 156 complete weeks of fictional completed rentals and linked records in an isolated schema. With seed 2026 and an as-of date of 15 December 2026, it creates 8,649 starts across Economy (3,030), Family SUV (2,748) and Business (2,871). It varies the demand level and seasonal peak by category, adds growth and noise, and weights pickup weekdays and repeat customers differently. Economy peaks around July, Family SUV around August and Business around October.

## Demand forecasting

**Task.** Predict fulfilled rental starts per category for each of the next four Monday–Sunday weeks. The DAO groups actual pickup timestamps from rentals joined through reservations and vehicles to categories. Java fills missing category weeks with zero. Training excludes the current incomplete week and the first observed week of each category. Eligibility requires at least 104 complete weeks and 1,000 starts per category. Fulfilled starts measure realized activity. Lost demand and requests the agency could not serve are outside this target.

**Features and model.** Separate Ridge regressors use the prior week count, the previous four-week average, the count 52 weeks earlier, sine and cosine of week-of-year, and a time index. Features are standardized and Ridge uses `alpha=10`. Four-week prediction is recursive, with nonnegative predictions fed back into short lags. The baselines are the corresponding week 52 weeks earlier and the mean of the last four observed weeks.

**Split and selection.** The seeded series has 155 eligible weeks per category after the first week is excluded. The initial training period is 25 December 2023 through 17 August 2026. The 16-week holdout covers Monday starts from 24 August through 7 December 2026. Four successive origins predict four weeks each. Once a block has been scored, its actuals become available to the next origin. Model selection minimizes MAE, with RMSE as the tie-breaker. The selected algorithm is fitted on all eligible observations for publication. The holdout also informed model choice, so the reported scores are comparative validation results.

### Seeded holdout results

Errors are in weekly rental starts. Each cell gives MAE / RMSE. Results reproduce the evaluator output from the seeded weekly counts and match the isolated database demonstration.

| Category | Seasonal naïve | Four-week moving average | Ridge |
| --- | ---: | ---: | ---: |
| Economy | 2.3750 / 3.0000 | 2.7813 / 3.4843 | **1.5754 / 1.9767** |
| Family SUV | 2.1875 / 2.7951 | 2.1563 / 2.5280 | **1.5234 / 1.9879** |
| Business | 2.0000 / 2.5495 | 2.6875 / 2.9843 | **1.9319 / 2.2231** |

To test the annual pattern, a report-only ablation reran the same four origins and Ridge settings with the 52-week lag and the sine and cosine terms removed. MAE rose to 2.6381 for Economy, 2.1671 for Family SUV and 2.9646 for Business. The seasonal features improved prediction on this generated holdout. Weekly category aggregation leaves pickup-day and individual customer patterns outside the model's resolution.

**Persistence and use.** Publication stores the chosen model, scaler and coefficients for Ridge, validation metrics and four forecast points per category. A separate process reloaded three persisted models and reproduced all 12 published forecasts in the isolated demo. The administrator can run retraining and review the latest forecast and evaluation. Pricing suggestions compare each forecast with recent fulfilled demand for the category and leave the price decision to staff.

**Data provenance.** The real-history validation returned `INSUFFICIENT_DATA` with zero rentals. The results above are from the isolated `MYSQL_SEEDED_DEMO` database. The fixed `SYNTHETIC_DEMO` display is a separate illustration. Validation on operational history remains pending until the eligibility threshold is met.

## Verification

The application builds as a Java 17 WAR. The 34 database integration suites cover schema constraints, authentication, user management, fleet operations, booking and return concurrency, invoicing, rate snapshots and revenue aggregation, maintenance state synchronization and expired booking handling. Tomcat Jasper compiled all 23 JSPs. The forecasting eligibility, retraining and pricing checks passed, and the stand-alone synthetic benchmark reproduced its evaluation results.

The [local demonstration guide](local-demo.md) describes the isolated setup and workflows for each role. The seeded database provides repeatable forecasting and billing examples. The many-to-many reservation-equipment association is implemented through the `ReservationEquipment` entity, which preserves quantity and the agreed daily price.
