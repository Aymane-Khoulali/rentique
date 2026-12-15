#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/.."

if [[ $# -gt 1 || ( $# -eq 1 && "$1" != --seed-history ) ]]; then
    echo "Usage: $0 [--seed-history]" >&2
    exit 2
fi

if [[ ! -f docs/local-demo.md || ! -f pom.xml || -e .env ]]; then
    echo "Use a fresh Rentique clone with no .env for the isolated walkthrough." >&2
    exit 1
fi

source scripts/use-java17.sh
mysql_bin="$(brew --prefix mysql@8.4)/bin"
export CATALINA_HOME="$(brew --prefix tomcat@9)/libexec"
mysql_port=13318
tomcat_port=18083
for port in "$mysql_port" "$tomcat_port"; do
    if lsof -nP -iTCP:"$port" -sTCP:LISTEN >/dev/null 2>&1; then
        printf 'Port %s is already in use. Stop the other demo instance first.\n' "$port" >&2
        exit 1
    fi
done

umask 077
work="$(mktemp -d /tmp/rentique-walkthrough.XXXXXX)"
root_password="$(openssl rand -hex 24)"
demo_password="$(openssl rand -hex 24)"
demo_schema="rentique_demo_$(openssl rand -hex 4)"
mysql_pid=""
cleanup() {
    if [[ -n "$mysql_pid" ]] && kill -0 "$mysql_pid" 2>/dev/null; then
        kill "$mysql_pid" 2>/dev/null || true
        wait "$mysql_pid" 2>/dev/null || true
    fi
    if [[ -f "$work/demo.env" ]] && cmp -s "$work/demo.env" .env; then
        rm -f .env
    fi
    rm -rf "$work"
}
trap cleanup EXIT
trap 'exit 130' INT
trap 'exit 143' TERM

fixture_mysql() {
    MYSQL_PWD="$root_password" "$mysql_bin/mysql" --no-defaults \
        --protocol=SOCKET --socket="$work/mysql.sock" --user=root "$@"
}

"$mysql_bin/mysqld" --no-defaults --initialize-insecure \
    --datadir="$work/data" --log-error="$work/mysql.log"
printf "ALTER USER 'root'@'localhost' IDENTIFIED BY '%s';\n" "$root_password" > "$work/bootstrap.sql"
"$mysql_bin/mysqld" --no-defaults --datadir="$work/data" \
    --bind-address=127.0.0.1 --port="$mysql_port" --mysqlx=OFF \
    --socket="$work/mysql.sock" --pid-file="$work/mysql.pid" \
    --init-file="$work/bootstrap.sql" --log-error="$work/mysql.log" &
mysql_pid=$!

ready=false
for ((attempt = 0; attempt < 30; attempt++)); do
    if fixture_mysql --execute='SELECT 1' >/dev/null 2>&1; then
        ready=true
        break
    fi
    kill -0 "$mysql_pid" 2>/dev/null || break
    sleep 1
done
if [[ "$ready" != true ]]; then
    echo "The isolated MySQL instance failed to start." >&2
    exit 1
fi

fixture_mysql <<SQL
CREATE DATABASE \`$demo_schema\` CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE USER '$demo_schema'@'127.0.0.1' IDENTIFIED BY '$demo_password';
GRANT ALL PRIVILEGES ON \`$demo_schema\`.* TO '$demo_schema'@'127.0.0.1';
SQL

FLYWAY_URL="jdbc:mysql://127.0.0.1:$mysql_port/$demo_schema" \
    FLYWAY_USER="$demo_schema" FLYWAY_PASSWORD="$demo_password" \
    mvn -q flyway:migrate
fixture_mysql "$demo_schema" <<'SQL'
INSERT INTO agency_settings (vat_rate, late_fee_per_day, currency_code)
VALUES (20.00, 100.00, 'MAD');
SQL

if [[ "${1:-}" == --seed-history ]]; then
    python3 scripts/generate-demo-rental-history.py --schema "$demo_schema" > "$work/history.sql"
    fixture_mysql --skip-force "$demo_schema" < "$work/history.sql"
    fixture_mysql --table "$demo_schema" <<'SQL'
SELECT c.name AS category, COUNT(*) AS starts, COUNT(DISTINCT DATE_SUB(
    DATE(r.actual_pickup_at), INTERVAL WEEKDAY(r.actual_pickup_at) DAY
)) AS complete_weeks
FROM rentals r
JOIN reservations b ON b.id = r.reservation_id
JOIN vehicles v ON v.id = b.vehicle_id
JOIN vehicle_categories c ON c.id = v.category_id
GROUP BY c.id, c.name
ORDER BY c.id;
SQL
    forecast_python="${RENTIQUE_FORECAST_PYTHON:-$PWD/.venv-ml/bin/python}"
    if [[ -x "$forecast_python" ]]; then
        export RENTIQUE_FORECAST_PYTHON="$(cd "$(dirname "$forecast_python")" && pwd)/$(basename "$forecast_python")"
        export RENTIQUE_FORECAST_EVALUATOR="$PWD/ml/evaluate_real_demand.py"
    else
        echo "Set up the Python forecasting environment from docs/local-demo.md to enable browser retraining."
    fi
fi

cat > "$work/demo.env" <<CONFIG
DB_HOST=127.0.0.1
DB_PORT=$mysql_port
DB_NAME=$demo_schema
DB_USER=$demo_schema
DB_PASSWORD=$demo_password
CONFIG
(set -o noclobber; cat "$work/demo.env" > .env)
set -a
. ./.env
set +a

mvn -q -DskipTests clean package
export CATALINA_BASE="$work/tomcat"
mkdir -p "$CATALINA_BASE"/{conf,logs,temp,webapps,work}
for file in "$CATALINA_HOME"/conf/*; do
    if [[ -f "$file" ]]; then
        cp "$file" "$CATALINA_BASE/conf/"
    fi
done
sed -e 's/<Server port="8005"/<Server port="-1"/' \
    -e "s/<Connector port=\"8080\"/<Connector address=\"127.0.0.1\" port=\"$tomcat_port\"/" \
    "$CATALINA_HOME/conf/server.xml" > "$CATALINA_BASE/conf/server.xml"
grep -q "address=\"127.0.0.1\" port=\"$tomcat_port\"" "$CATALINA_BASE/conf/server.xml"
cp target/rentique.war "$CATALINA_BASE/webapps/rentique.war"

printf 'Walkthrough URL: http://127.0.0.1:%s/rentique/\n' "$tomcat_port"
echo 'Leave this terminal open during the walkthrough. Ctrl+C stops the temporary Tomcat and MySQL.'
"$CATALINA_HOME/bin/catalina.sh" run
