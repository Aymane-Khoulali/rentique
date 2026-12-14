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
     if [ "$DB_PORT" != 13318 ] || ! printf '%s\n' "$DB_NAME" | grep -Eq '^rentique_demo_[0-9a-f]{8}$'; then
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
3. Under **Administration → Category Management**, create `Demo Compact`.
4. Under **Administration → Vehicle Management → Add Vehicle**, register an available
   vehicle in that category. Use any valid unique plate, 10,000 km for mileage, and
   a daily rate of MAD 300. Equipment is optional and should be left out for this
   invoice example.

## Walk through the rental

Use separate browser profiles or sign out when switching between the customer and
operator.

| Role | Action | Expected result |
| --- | --- | --- |
| Customer | Sign in, open **Our Fleet**, select the demo vehicle, and request a rental. Use the timezone and server clock shown on the booking page. Set pickup a few minutes in the future and planned return exactly 24 hours after pickup. | **My Reservations** shows the request as `PENDING`. |
| Operator | Open **Staff Reservations** and choose **Confirm reservation**. | The booking becomes `CONFIRMED`. |
| Operator | At or just after scheduled pickup, open **Rental Operations → Ready for Pickup**. Record 10,000 km and 80% fuel. | The reservation becomes `PICKED_UP`, the vehicle becomes `RENTED`, and an active rental appears. |
| Operator | Open the active rental, record the return with 10,020 km and 75% fuel, and choose **Complete Return**. | The rental is returned, the reservation becomes `COMPLETED`, and the vehicle returns to `AVAILABLE`. |
| Operator | Open **Invoices** and choose **Generate Invoice** for that rental. | The invoice shows MAD 300 rental subtotal, MAD 60 VAT, and MAD 360 total if returned before deadline with no equipment. |
| Customer | Reopen **My Reservations**. | The same reservation appears as `COMPLETED`. |
| Operator | Open **Administration → Demand Forecasting**. | The operational history is `INSUFFICIENT_DATA`. The four-week snapshot is labeled `SYNTHETIC_DEMO`. |

A pickup can only be recorded during its confirmed booking window. The demo can be
returned immediately after pickup. Billing uses the agreed 24-hour reservation
window. A pickup in the current incomplete week does not increase the count shown
for historical complete weeks on the forecasting page.

After checking the invoice, press **Ctrl+C** in the launcher terminal to stop Tomcat and MySQL.
