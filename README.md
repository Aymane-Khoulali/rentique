# Rentique
Intelligent Car Rental &amp; Fleet Management Platform powered by Java EE, Hibernate, MySQL, and Machine Learning.

## Local setup and walkthrough

Follow the [local demo guide](docs/local-demo.md) to set up an isolated database and
walk through reservation, pickup, return, invoicing, and forecasting.
The [technical report](docs/technical-report.md) documents the architecture, database and ML evaluation.
Administrators can also manage accounts, billing settings, and the revenue dashboard.
Staff can manage the fleet and review completed rentals.


## Verification

The disposable MySQL integration suite covers 34 executable tests. Run it with
`bash scripts/test-weekly-demand-dao.sh --regression` on the documented development environment.

The design notes and screenshots under `docs/fleet/` and `docs/evidence/`
document earlier implementation milestones. The technical report and local demo
guide describe the current application.

## Forecast-assisted pricing

The administration dashboard compares each current published weekly forecast for an
active category to the category's recent average of fulfilled rental starts. The
suggested percentage is advisory. It does not update vehicle rates, reservation rates,
or invoices.

| Tomcat environment variable | Default | Range |
| --- | ---: | ---: |
| `RENTIQUE_PRICING_REFERENCE_WEEKS` | 8 | 1–52 |
| `RENTIQUE_PRICING_DEMAND_BAND_PERCENT` | 20 | 1–99 |
| `RENTIQUE_PRICING_ADJUSTMENT_PERCENT` | 10 | 1–99 |

A forecast at or beyond the upper or lower boundary suggests the configured percentage
increase or decrease. A forecast inside the band suggests holding the rate. The
reference uses complete weeks and includes weeks with zero starts. A full reference
window with a positive average is required for a recommendation.
