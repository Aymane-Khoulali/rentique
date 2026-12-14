# Run Rentique locally and demonstrate a complete rental

This walkthrough uses a fresh clone and a dedicated MySQL schema. Use it to demonstrate
the customer reservation, staff pickup and return, billing, and admin forecasting flows.

## Prerequisites

- Java 17 and Maven 3.10
- MySQL 8.4 running locally on port 3306, with an account that can create a database and user
- Tomcat 9
- On macOS with Homebrew, the commands below use `brew --prefix mysql@8.4`
  and `brew --prefix tomcat@9` to locate the installed versions

## Clone and initialize a demo database

Clone the repository into a new directory so it has its own `.env`.

```sh
git clone https://github.com/Aymane-Khoulali/rentique.git rentique-demo
cd rentique-demo
source scripts/use-java17.sh
```

Run the following from that clone. The MySQL client prompts privately for the local
database administrator password. The demo user gets a generated password and access
to only its dedicated schema.

```sh
(
  set -e
  umask 077
  if [ -e .env ]; then
    printf '%s\n' 'This clone already has a .env. Use a fresh demo clone.' >&2
    exit 1
  fi

  mysql="$(brew --prefix mysql@8.4)/bin/mysql"
  demo_schema="rentique_demo_$(openssl rand -hex 4)"
  demo_password="$(openssl rand -hex 24)"

  "$mysql" --host=127.0.0.1 --port=3306 --user=root --password <<SQL
CREATE DATABASE \`$demo_schema\` CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE USER '$demo_schema'@'127.0.0.1' IDENTIFIED BY '$demo_password';
GRANT ALL PRIVILEGES ON \`$demo_schema\`.* TO '$demo_schema'@'127.0.0.1';
SQL

  cat > .env <<CONFIG
DB_HOST=127.0.0.1
DB_PORT=3306
DB_NAME=$demo_schema
DB_USER=$demo_schema
DB_PASSWORD=$demo_password
CONFIG

  FLYWAY_URL="jdbc:mysql://127.0.0.1:3306/$demo_schema" \
    FLYWAY_USER="$demo_schema" FLYWAY_PASSWORD="$demo_password" \
    mvn -q flyway:migrate

  MYSQL_PWD="$demo_password" "$mysql" --host=127.0.0.1 --port=3306 \
    --user="$demo_schema" "$demo_schema" <<'SQL'
INSERT INTO agency_settings (vat_rate, late_fee_per_day, currency_code)
VALUES (20.00, 100.00, 'MAD');
SQL
)
```

The application reads the gitignored `.env` at startup. Flyway builds the schema
before Hibernate validates it. The single agency settings row supplies the demo's
20% VAT and MAD 100 daily late fee for invoicing.

## Build and launch Tomcat

Run this from the demo clone. The temporary Tomcat instance listens on loopback port
18083 and uses the demo clone's database configuration.

```sh
(
  set -e
  source scripts/use-java17.sh
  mvn -q -DskipTests clean package

  export CATALINA_HOME="$(brew --prefix tomcat@9)/libexec"
  export CATALINA_BASE="$(mktemp -d /tmp/rentique-local-demo.XXXXXX)"
  mkdir -p "$CATALINA_BASE"/{conf,logs,temp,webapps,work}
  for config_file in "$CATALINA_HOME"/conf/*; do
    if [ -f "$config_file" ]; then
      cp "$config_file" "$CATALINA_BASE/conf/"
    fi
  done
  sed -e 's/<Server port="8005"/<Server port="-1"/' \
      -e 's/<Connector port="8080"/<Connector address="127.0.0.1" port="18083"/' \
      "$CATALINA_HOME/conf/server.xml" > "$CATALINA_BASE/conf/server.xml"
  grep -q 'address="127.0.0.1" port="18083"' "$CATALINA_BASE/conf/server.xml"
  cp target/rentique.war "$CATALINA_BASE/webapps/rentique.war"
  "$CATALINA_HOME/bin/catalina.sh" run
)
```

Open [Rentique](http://127.0.0.1:18083/rentique/). In a second terminal, from the
same clone, check the public catalogue and admin redirects:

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
     if ! printf '%s\n' "$DB_NAME" | grep -Eq '^rentique_demo_[0-9a-f]{8}$'; then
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
| Customer | Sign in, open **Our Fleet**, select the demo vehicle, and request a rental. Set pickup a few minutes in the future and planned return exactly 24 hours after pickup. | **My Reservations** shows the request as `PENDING`. |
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

Stop this Tomcat instance with **Ctrl+C** when the walkthrough is complete.
