#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/.."
source scripts/use-java17.sh
mvn -q test-compile dependency:build-classpath -Dmdep.outputFile=target/weekly-demand-classpath.txt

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
for sql in src/main/resources/db/migration/V*.sql src/test/resources/forecasting/weekly-demand-fixture.sql; do
    fixture_mysql rentique_forecast_fixture < "$sql"
done

# Give the DAO read-only access to this disposable schema.
printf "CREATE USER 'forecast_reader'@'%%' IDENTIFIED BY '%s';\nGRANT SELECT ON rentique_forecast_fixture.* TO 'forecast_reader'@'%%';\n" \
    "$fixture_password" | fixture_mysql

DB_HOST=127.0.0.1 DB_PORT="$fixture_port" DB_NAME=rentique_forecast_fixture \
    DB_USER=forecast_reader DB_PASSWORD="$fixture_password" \
    java -cp "target/classes:target/test-classes:$(cat target/weekly-demand-classpath.txt)" \
        ma.uir.awd.dao.WeeklyRentalDemandDaoIntegrationTest
