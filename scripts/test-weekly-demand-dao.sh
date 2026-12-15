#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/.."
mode="${1:-}"
if [[ "$#" -gt 1 || ("$mode" != "" && "$mode" != --publication && "$mode" != --regression) ]]; then
    echo "Usage: $0 [--publication | --regression]" >&2
    exit 2
fi
if [[ "$mode" != --regression ]]; then
    source scripts/use-java17.sh
    mvn -q test-compile dependency:build-classpath -Dmdep.outputFile=target/weekly-demand-classpath.txt
fi

mysql_bin="$(brew --prefix mysql@8.4)/bin"
fixture_dir="$(mktemp -d /tmp/rentique-weekly-demand.XXXXXX)"
fixture_password="$(openssl rand -hex 24)"
fixture_port="${RENTIQUE_FIXTURE_PORT:-13316}"
fixture_pid=""
fixture_mysql() {
    MYSQL_PWD="$fixture_password" "$mysql_bin/mysql" --no-defaults \
        --protocol=SOCKET --socket="$fixture_dir/mysql.sock" --user=root "$@"
}

cleanup() {
    if [[ -n "$fixture_pid" ]] && kill -0 "$fixture_pid" 2>/dev/null; then
        kill "$fixture_pid" 2>/dev/null || true
        wait "$fixture_pid" 2>/dev/null || true
    fi
    rm -rf "$fixture_dir"
}
trap cleanup EXIT
trap 'exit 130' INT
trap 'exit 143' TERM

if ! "$mysql_bin/mysqld" --no-defaults --initialize-insecure \
    --datadir="$fixture_dir/data" --log-error="$fixture_dir/mysql.log"; then
    echo "Disposable MySQL initialization failed." >&2
    if [[ -f "$fixture_dir/mysql.log" ]]; then
        head -n 12 "$fixture_dir/mysql.log" >&2
    fi
    exit 1
fi
printf "ALTER USER 'root'@'localhost' IDENTIFIED BY '%s';\n" "$fixture_password" > "$fixture_dir/bootstrap.sql"
"$mysql_bin/mysqld" --no-defaults --datadir="$fixture_dir/data" \
    --bind-address=127.0.0.1 --port="$fixture_port" --mysqlx=OFF \
    --socket="$fixture_dir/mysql.sock" --pid-file="$fixture_dir/mysql.pid" \
    --init-file="$fixture_dir/bootstrap.sql" --log-error="$fixture_dir/mysql.log" &
fixture_pid=$!

ready=false
for ((attempt = 0; attempt < 30; attempt++)); do
    if fixture_mysql --execute='SELECT 1' >/dev/null 2>&1; then
        ready=true
        break
    fi
    kill -0 "$fixture_pid" 2>/dev/null || break
    sleep 1
done
if [[ "$ready" != true ]]; then
    echo "Disposable MySQL failed to start on port $fixture_port." >&2
    exit 1
fi

fixture_mysql --execute='CREATE DATABASE rentique_forecast_fixture'
for sql in src/main/resources/db/migration/V*.sql; do
    fixture_mysql rentique_forecast_fixture < "$sql"
done

if [[ "$mode" == --regression ]]; then
    printf "CREATE USER 'regression_runner'@'%%' IDENTIFIED BY '%s';\nGRANT ALL ON rentique_forecast_fixture.* TO 'regression_runner'@'%%';\n" \
        "$fixture_password" | fixture_mysql
    DB_HOST=127.0.0.1 DB_PORT="$fixture_port" DB_NAME=rentique_forecast_fixture \
        DB_USER=regression_runner DB_PASSWORD="$fixture_password" \
        bash scripts/run-db-regression.sh
    exit 0
fi

fixture_mysql rentique_forecast_fixture < src/test/resources/forecasting/weekly-demand-fixture.sql

# Give the DAO read-only access to this disposable schema.
printf "CREATE USER 'forecast_reader'@'%%' IDENTIFIED BY '%s';\nGRANT SELECT ON rentique_forecast_fixture.* TO 'forecast_reader'@'%%';\n" \
    "$fixture_password" | fixture_mysql

if [[ "$mode" != --publication ]]; then
    DB_HOST=127.0.0.1 DB_PORT="$fixture_port" DB_NAME=rentique_forecast_fixture \
        DB_USER=forecast_reader DB_PASSWORD="$fixture_password" \
        java -cp "target/classes:target/test-classes:$(cat target/weekly-demand-classpath.txt)" \
            ma.uir.awd.dao.WeeklyRentalDemandDaoIntegrationTest
    exit 0
fi

# MySQL requires UPDATE privilege to lock category rows with SELECT FOR UPDATE.
# The job only updates forecast model statuses and inserts model and forecast rows.
printf '%s\n' \
    "GRANT INSERT, UPDATE ON rentique_forecast_fixture.forecast_models TO 'forecast_reader'@'%';" \
    "GRANT INSERT ON rentique_forecast_fixture.demand_forecasts TO 'forecast_reader'@'%';" \
    "GRANT UPDATE ON rentique_forecast_fixture.vehicle_categories TO 'forecast_reader'@'%';" \
    | fixture_mysql

test_publication() {
    DB_HOST=127.0.0.1 DB_PORT="$fixture_port" DB_NAME=rentique_forecast_fixture \
        DB_USER=forecast_reader DB_PASSWORD="$fixture_password" \
        java -cp "target/classes:$(cat target/weekly-demand-classpath.txt)" \
            ma.uir.awd.metier.service.impl.RealDemandForecastJob "${RENTIQUE_FORECAST_PYTHON:-.venv-ml/bin/python}"
}
assert_count() {
    local expected="$1" query="$2" result
    result="$(fixture_mysql --batch --skip-column-names rentique_forecast_fixture --execute="$query")"
    if [[ "$result" != "$expected" ]]; then
        printf 'Expected %s, got %s for %s\n' "$expected" "$result" "$query" >&2
        exit 1
    fi
}

test_publication
assert_count 0 'SELECT COUNT(*) FROM forecast_models'
assert_count 0 'SELECT COUNT(*) FROM demand_forecasts'

fixture_mysql rentique_forecast_fixture < src/test/resources/forecasting/eligible-demand-fixture.sql
test_publication
assert_count 1 "SELECT COUNT(*) FROM forecast_models WHERE status = 'READY' AND algorithm = 'SEASONAL_NAIVE'"
assert_count 4 'SELECT COUNT(*) FROM demand_forecasts WHERE category_id = 44 AND predicted_rentals = 10'

test_publication
assert_count 1 'SELECT COUNT(*) FROM forecast_models'
assert_count 4 'SELECT COUNT(*) FROM demand_forecasts'

fixture_mysql rentique_forecast_fixture --execute='DELETE FROM rentals WHERE reservation_id = 1010'
fixture_mysql rentique_forecast_fixture --execute="
    CREATE TRIGGER reject_fixture_forecast BEFORE INSERT ON demand_forecasts
    FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Fixture rejected forecast insert'"
if test_publication > "$fixture_dir/rejected-publication.log" 2>&1; then
    echo "Expected publication to fail when forecast inserts are blocked." >&2
    exit 1
fi
if ! grep -q 'Fixture rejected forecast insert' "$fixture_dir/rejected-publication.log"; then
    echo "Publication failed before reaching the fixture trigger." >&2
    tail -n 15 "$fixture_dir/rejected-publication.log" >&2
    exit 1
fi
assert_count 1 'SELECT COUNT(*) FROM forecast_models'
assert_count 1 "SELECT COUNT(*) FROM forecast_models WHERE status = 'READY'"
assert_count 4 'SELECT COUNT(*) FROM demand_forecasts'
fixture_mysql rentique_forecast_fixture --execute='DROP TRIGGER reject_fixture_forecast'
test_publication
assert_count 1 "SELECT COUNT(*) FROM forecast_models WHERE status = 'ARCHIVED'"
assert_count 1 "SELECT COUNT(*) FROM forecast_models WHERE status = 'READY'"
assert_count 8 'SELECT COUNT(*) FROM demand_forecasts'
DB_HOST=127.0.0.1 DB_PORT="$fixture_port" DB_NAME=rentique_forecast_fixture \
    DB_USER=forecast_reader DB_PASSWORD="$fixture_password" \
    java -cp "target/classes:target/test-classes:$(cat target/weekly-demand-classpath.txt)" \
        ma.uir.awd.dao.WeeklyRentalDemandDaoIntegrationTest --published
DB_HOST=127.0.0.1 DB_PORT="$fixture_port" DB_NAME=rentique_forecast_fixture \
    DB_USER=forecast_reader DB_PASSWORD="$fixture_password" \
    java -cp "target/classes:$(cat target/weekly-demand-classpath.txt)" \
        ma.uir.awd.model.SavedDemandForecastCheck "${RENTIQUE_FORECAST_PYTHON:-.venv-ml/bin/python}"
echo "Real forecast publication: eligibility gate, READY results, idempotence, rollback and archival passed"
