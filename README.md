<div align="center">
  <h1>Rentique</h1>
  <p><img src="docs/assets/rentique-hero.jpg" alt="Rentique: intelligent car rental and fleet management, with UIR logos, two vehicles and a demand forecasting illustration" width="100%"></p>
  <p><strong>Intelligent Car Rental &amp; Fleet Management Platform</strong></p>
  <p>Java 17 · Java EE · Hibernate · MySQL · Python / scikit-learn</p>
  <p>
    <a href="#quick-start">Quick start</a> ·
    <a href="#features">Features</a> ·
    <a href="#architecture">Architecture</a> ·
    <a href="#demand-forecasting">Machine learning</a> ·
    <a href="#verification">Verification</a>
  </p>
</div>

Rentique is a full-stack car rental application that connects customer bookings, staff rental operations, fleet availability, maintenance, billing, and administrative insights. Its machine learning component forecasts fulfilled weekly rental starts by vehicle category and provides advisory rate adjustments to help administrators plan ahead.

Developed by **Aymane Khoulali** and **Ghizlane Chahid** at Université Internationale de Rabat (UIR), Advanced Web Development, 2026–2027.

<p align="center">
  <img src="docs/evidence/fleet-ui/01-rentique-landing-desktop.png" alt="Rentique landing page with charcoal and champagne styling" width="820">
</p>

<p align="center"><em>Landing page from the development walkthrough.</em></p>

## Features

| Customer | Agent | Administrator |
| --- | --- | --- |
| Search cars by category, fuel, gearbox, price and rental dates | Confirm, cancel and expire reservations | Manage users, roles and activation |
| Select rental dates and optional equipment | Record vehicle pickup, odometer and fuel | Manage vehicle categories and equipment |
| Track personal reservations | Record vehicle return and automatic invoice issuance | Configure VAT and late fees |
| View personal invoices | Manage vehicles and maintenance records | Review revenue by month and category, forecasts and pricing recommendations |

The public catalogue includes representative vehicle model images and availability filters.

<p align="center">
  <img src="src/main/webapp/assets/images/vehicles/fiat-500.jpg" alt="Fiat 500 Economy model illustration" width="30%">
  <img src="src/main/webapp/assets/images/vehicles/dacia-duster.jpg" alt="Dacia Duster Family SUV model illustration" width="30%">
  <img src="src/main/webapp/assets/images/vehicles/toyota-corolla.jpg" alt="Toyota Corolla Business model illustration" width="30%">
</p>

### End-to-end rental workflow

```mermaid
flowchart LR
    A["PENDING"] --> B["CONFIRMED"]
    B --> C["PICKED_UP"]
    C --> D["COMPLETED"]
    D --> E["Invoice"]
```

Availability is validated in the business layer, with transaction-level conflict checks and pessimistic vehicle locking. A completed return updates the rental, reservation, vehicle and invoice in one transaction. Rental and equipment price snapshots preserve agreed amounts, while VAT and late-fee snapshots preserve issued invoices.

## Architecture

The application uses MVC 2 with server-rendered JSP/JSTL views and a layered service and persistence design. Business operations depend on DAO contracts rather than directly managing Hibernate queries.

```mermaid
flowchart TD
    A["Browser / JSP + JSTL"] --> B["Servlet controllers + authorization filter"]
    B --> C["Métier interfaces and implementations"]
    C --> D["DAO interfaces + Hibernate adapter"]
    D --> E[(MySQL 8.4)]
    C --> F["Python forecast evaluator"]
    F --> C
```

| Layer | Technology / implementation |
| --- | --- |
| Web | Java Servlets, JSP, JSTL, Expression Language, HTML, CSS and JavaScript |
| Business | Métier interfaces, validation, transaction coordination and forecasting services |
| Persistence | Hibernate 5.6, JPA 2.2, HQL and parameterized SQL, DAO contracts |
| Database | MySQL 8.4, Flyway migrations, relational constraints |
| ML | Python, NumPy, pandas, scikit-learn, persisted fitted model state |
| Build | Java 17, Maven, Apache Tomcat 9, WAR packaging |

Security measures include salted PBKDF2-HMAC-SHA256 password hashes, session-based authentication, role checks, customer-scoped records, CSRF-protected form actions, server-side validation and parameter binding.

Explore the [technical report](docs/technical-report.md) for UML class diagrams, the [database ERD](docs/diagrams/database-erd.md) and the [versioned database schema](src/main/resources/db/migration/).

## Demand forecasting

The administrator dashboard forecasts fulfilled rental starts per category for the next **four weeks**. Training begins with actual pickup timestamps aggregated from MySQL by the weekly-demand DAO. Java fills missing complete weeks, excludes partial periods and gates training on at least 104 complete eligible weeks and 1,000 fulfilled starts per category.

The evaluator compares Ridge regression (seasonal lags, short-term demand features and calendar harmonics) with seasonal-naive and four-week moving-average baselines. Four successive rolling origins each predict four weeks. Model snapshots, evaluation metrics and forecasts are persisted together in MySQL and reloaded for inference.

### Evaluation on seeded history

The reproducible demonstration seed creates **8,649 fictional rental starts across 156 complete weeks** and three categories (as of 15 December 2026). After excluding the first observed week, each category has 155 eligible weeks, with the last 16 held out for rolling-origin evaluation.

<p align="center"><img src="docs/portfolio/seeded-mae.png" alt="Grouped bar chart of seeded holdout MAE for seasonal-naive, four-week moving-average and Ridge models by category" width="820"></p>

| Category | Best baseline MAE / RMSE | Ridge MAE / RMSE | MAE reduction |
| --- | ---: | ---: | ---: |
| Economy | 2.3750 / 3.0000 | 1.5754 / 1.9767 | 33.7% |
| Family SUV | 2.1563 / 2.5280 | 1.5234 / 1.9879 | 29.3% |
| Business | 2.0000 / 2.5495 | 1.9319 / 2.2231 | 3.4% |

Errors are in weekly rental starts. Ridge was selected for all three seeded categories. A separate validation process reloaded three saved models and reproduced all 12 published forecast points.

**Data provenance:** these metrics describe comparative validation on generated history in an isolated demo database (`MYSQL_SEEDED_DEMO`). The operational database reports `INSUFFICIENT_DATA` when historical thresholds are unmet. Forecast accuracy on real-world rental demand remains to be evaluated. The dashboard also includes an explicitly labelled fixed `SYNTHETIC_DEMO` illustration.

### Forecast-assisted pricing

The dashboard compares each current forecast with the previous eight complete weeks of fulfilled rental starts. By default, deviations of at least 20% suggest a 10% increase or decrease in the daily rate. Recommendations are advisory, and administrators retain control over catalogue rates. These thresholds are configurable through Tomcat environment variables.

| Variable | Default | Range |
| --- | ---: | ---: |
| `RENTIQUE_PRICING_REFERENCE_WEEKS` | 8 | 1–52 |
| `RENTIQUE_PRICING_DEMAND_BAND_PERCENT` | 20 | 1–99 |
| `RENTIQUE_PRICING_ADJUSTMENT_PERCENT` | 10 | 1–99 |

## Quick start

The included launcher is designed for the tested macOS/Homebrew environment. Prerequisites: JDK 17, Maven, MySQL 8.4, Tomcat 9 and Python 3 (for the generated forecasting demo).

```bash
git clone https://github.com/Aymane-Khoulali/rentique.git
cd rentique
python3 -m venv .venv-ml
.venv-ml/bin/python -m pip install numpy pandas scikit-learn
bash scripts/run-isolated-demo.sh --seed-history
```

Open [localhost:18083/rentique](http://127.0.0.1:18083/rentique/). The launcher creates a private, temporary MySQL instance on port 13318, applies Flyway migrations, populates fictional history, builds the WAR and runs Tomcat. The instance is removed when the launcher exits.

Follow the [complete demo guide](docs/local-demo.md) for registering the demonstration accounts, promoting the local operator, creating a vehicle, completing a rental, running retraining and verifying saved models. Launch without `--seed-history` to demonstrate the empty operational-history case.

For a standalone WAR, use Java 17 and run `mvn -B -DskipTests clean package`. The output is `target/rentique.war`. The database schema is defined by the Flyway migrations; database credentials belong in local environment configuration (see [`.env.example`](.env.example)).

## Verification

The final implementation was verified on Java 17, Tomcat 9 and disposable MySQL 8.4 instances.

| Check | Recorded result |
| --- | --- |
| Java 17 WAR build | Passed |
| Database regression suites | 34/34 passed |
| Fleet and field validator assertions | 56/56 passed |
| Forecast eligibility assertions | 6/6 passed |
| Joined weekly-demand DAO checks | 5/5 passed |
| JSP translation (Jasper) | 23/23 compiled |
| Named and typed query plans | 57/57 compiled |
| Forecast publication, rollback and archival | Passed |
| Reloaded inference on seeded history | 3 models, 12 reproduced forecasts |

Run the database checks in the documented macOS development environment:

```bash
bash scripts/test-weekly-demand-dao.sh --regression
bash scripts/test-weekly-demand-dao.sh
bash scripts/test-weekly-demand-dao.sh --publication
```

GitHub Actions compiles and packages the WAR using Java 17. The disposable MySQL integration checks remain separately reproducible with the scripts above.

## Repository structure

```text
src/main/java/ma/uir/awd/
├── entity/             Hibernate domain entities
├── dao/                Query catalogue and persistence contracts
├── metier/             Business services and validation
├── web/                Servlet controllers and web security
└── config/             Hibernate and database configuration
src/main/webapp/        JSP views and static assets
src/main/resources/     Migrations and demonstration snapshot
src/test/               Executable integration and validation tests
ml/                     Evaluator, baselines and saved-model inference
scripts/                Local deployment, seeding and regression checks
docs/                   Technical documentation and development evidence
```

## Contributors

- [Aymane Khoulali](https://github.com/Aymane-Khoulali) — Computer Engineering, Big Data & Artificial Intelligence, UIR.
- Ghizlane Chahid — Computer Engineering, Big Data & Artificial Intelligence, UIR.

Rentique is an academic project with a reproducible local demonstration environment.
