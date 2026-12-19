# Run Rentique locally and demonstrate a complete rental

This walkthrough uses a fresh clone and a dedicated MySQL schema. Use it to demonstrate
the customer reservation, staff pickup and return, billing, and admin forecasting flows.

## Start the isolated demo

On macOS, install Java 17, Maven 3.10, Homebrew MySQL 8.4, and Homebrew Tomcat 9.
Clone into a new directory, then run the bundled demo launcher:

```sh
git clone https://github.com/Aymane-Khoulali/rentique.git rentique-demo
cd rentique-demo
bash scripts/run-isolated-demo.sh
```

The launcher starts a private MySQL 8.4 instance on loopback port 13318, configures
its own credentials, runs Flyway, and seeds one billing settings row with 20% VAT
and a MAD 100 daily late fee. It builds the WAR and starts Tomcat on loopback port
18083. The demo database is temporary and the launcher removes it when you stop
the process. Keep this terminal running until you finish the walkthrough.

Open [Rentique](http://127.0.0.1:18083/rentique/) after Tomcat reports startup.
In a second terminal, from the same clone, check the public catalogue and admin
redirects:

```sh
bash scripts/test-release-routes.sh http://127.0.0.1:18083/rentique
```

## Create users and a vehicle

1. Register two local accounts at [Create account](http://127.0.0.1:18083/rentique/register)
   using `operator-demo@example.invalid` and `customer-demo@example.invalid`.
   Choose your own passwords in the browser.
2. In a second terminal, promote only the operator registered in the demo schema:

   ```sh
   (
     set -e
     . ./.env
     if [ "$DB_HOST" != 127.0.0.1 ] || [ "$DB_PORT" != 13318 ] || ! printf '%s\n' "$DB_NAME" | grep -Eq '^rentique_demo_[0-9a-f]{8}$'; then
       printf '%s\n' 'Run this only in the isolated demo clone.' >&2
       exit 1
     fi
     mysql="$(brew --prefix mysql@8.4)/bin/mysql"
     MYSQL_PWD="$DB_PASSWORD" "$mysql" --host="$DB_HOST" --port="$DB_PORT" \
       --user="$DB_USER" "$DB_NAME" <<'SQL'
   UPDATE users SET role = 'ADMIN'
   WHERE email = 'operator-demo@example.invalid' AND role = 'CUSTOMER';
   SELECT email, role FROM users WHERE email = 'operator-demo@example.invalid';
   SQL
   )
   ```

   Verify the result shows `ADMIN`, then sign in with that account.
3. Verify **Administration → User Management** can create an agent account, edit it and deactivate/reactivate it. Verify **Billing Settings** can save VAT and the daily fee. Keep the original 20% / 100 MAD rates for the example below.
4. Under **Administration → Category Management**, create `Demo Compact`.
5. Under **Administration → Vehicle Management → Add Vehicle**, register an available
   vehicle in that category. Use any valid unique plate, 10,000 km for mileage, and
   a daily rate of MAD 300. Equipment is optional and should be left out for this
   invoice example. Catalogue images are bundled for the supported vehicle models.
   An existing image under `/assets/images/` can be assigned through the Vehicle Photo Path field.
   Bundled images are representative model illustrations.

## Walk through the rental

Use separate browser profiles or sign out when switching between the customer and
operator.

| Role | Action | Expected result |
| --- | --- | --- |
| Customer | Sign in, open **Our Fleet**, select the demo vehicle, and request a rental. Use the timezone and server clock shown on the booking page. Set pickup a few minutes in the future and planned return exactly 24 hours after pickup. | **My Reservations** shows the request as `PENDING`. |
| Operator | Open **Staff Reservations** and choose **Confirm reservation**. | The booking becomes `CONFIRMED`. |
| Operator | At or just after scheduled pickup, open **Rental Operations → Ready for Pickup**. Record 10,000 km and 80% fuel. | The reservation becomes `PICKED_UP`, the vehicle becomes `RENTED`, and an active rental appears. |
| Operator | Open the active rental, record the return with 10,020 km and 75% fuel, and choose **Complete Return**. | The rental is returned, the reservation becomes `COMPLETED`, and the vehicle returns to `AVAILABLE`. Rentique issues the invoice in the same transaction. |
| Operator | Open **Invoices** and locate the invoice number from the return confirmation. | The invoice shows MAD 300 rental subtotal, MAD 60 VAT, and MAD 360 total if returned before deadline with no equipment. |
| Operator | Open **Administration → Revenue Dashboard**. | The issued invoice is included once in the overall, month and category totals. |
| Customer | Reopen **My Reservations**. | The same reservation appears as `COMPLETED`. |
| Operator | Open **Administration → Demand Forecasting**. | The operational history is `INSUFFICIENT_DATA`. The four-week snapshot is labeled `SYNTHETIC_DEMO`. |

A pickup can only be recorded during its confirmed booking window. The demo can be
returned immediately after pickup. Billing uses the agreed 24-hour reservation
window. A pickup in the current incomplete week does not increase the count shown
for historical complete weeks on the forecasting page.

After checking the invoice, press **Ctrl+C** in the launcher terminal to stop Tomcat and MySQL.

## Demonstrate forecasting with seeded history

From a fresh demo clone, set up the local evaluator and start the launcher with the
seed enabled:

```sh
python3 -m venv .venv-ml
.venv-ml/bin/python -m pip install numpy pandas scikit-learn
bash scripts/run-isolated-demo.sh --seed-history
```

The launcher imports generated rows into its temporary MySQL database after Flyway.
It reports counts for 156 complete Monday–Sunday weeks. The forecast eligibility
check discards the first week, leaving 155 weeks for each seeded category. The
generator uses a repeatable random seed and accepts an explicit `--as-of YYYY-MM-DD`
date when reproducing a particular dataset.

| Series | Generated patterns |
| --- | --- |
| Economy | July demand peak, more Friday and Saturday starts |
| Family SUV | August demand peak, more Friday and Saturday starts |
| Business | October demand peak, more Monday to Wednesday starts |

All three series have a modest annual trend and random variation. Repeat customers
have different booking weights. Fleet assignments use distinct cars within each week.
The seed also creates completed reservations, returns, and corresponding invoices.
Those rows represent fictional activity. The launcher deletes the database at exit.

Register and promote the operator as described above. Open **Administration →
Demand Forecasting** and select **Run retraining**. The dashboard marks the input
as **SYNTHETIC DEMO DATABASE**. The model job reads the reservation and rental rows
through the same MySQL DAO used for operational history. Review the selected model
and the best baseline’s MAE and RMSE after training. If you run the ordinary launcher without
the seed, the original zero-history walkthrough still applies.

### Verify saved-model inference

After training from the seeded dashboard, leave the launcher running. In a second
terminal in the same clone, run:

```sh
(
  set -e
  set -a
  . ./.env
  set +a
  if [ "$DB_HOST" != 127.0.0.1 ] || [ "$DB_PORT" != 13318 ] || ! printf '%s\n' "$DB_NAME" | grep -Eq '^rentique_demo_[0-9a-f]{8}$'; then
    printf '%s\n' 'Run this only in the isolated demo clone.' >&2
    exit 1
  fi
  bash scripts/publish-demand-forecasts.sh --verify-saved
)
```

The check opens a fresh process, loads the fitted model state from MySQL and
reproduces the stored four-week predictions to their published precision. A
saved Ridge model contains the feature scaler, coefficients, intercept and the
origin state needed for recursive inference. Baselines persist the origin state
for their rules. Evaluation metrics and forecasts commit in the same transaction
as the payload. Models created before migration V3 remain readable and gain a
payload when retraining publishes their replacement.
