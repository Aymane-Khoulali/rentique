#!/usr/bin/env bash
set -euo pipefail

if [[ "$#" != 1 ]]; then
    echo "Usage: $0 <Rentique base URL>" >&2
    exit 2
fi
base="${1%/}"

expect_status() {
    local route="$1" expected="$2" actual
    actual="$(curl --silent --show-error --max-time 10 --output /dev/null \
        --write-out '%{http_code}' "${base}${route}")"
    if [[ "$actual" != "$expected" ]]; then
        printf '%s: expected HTTP %s, got %s\n' "$route" "$expected" "$actual" >&2
        exit 1
    fi
}

expect_status / 200
expect_status /login 200
expect_status /vehicles 200

for route in /admin/vehicles /admin/forecasting /admin/users /admin/settings /admin/revenue; do
    redirect="$(curl --silent --show-error --max-time 10 --output /dev/null \
        --write-out '%{http_code} %{redirect_url}' "${base}${route}")"
    if [[ "$redirect" != "302 $base/login" ]]; then
        printf '%s: expected a redirect to Rentique sign-in, got %s\n' "$route" "$redirect" >&2
        exit 1
    fi
done

for route in /catalogue-demo.jsp /vehicle-details-demo.jsp /admin-vehicles-demo.jsp \
    /admin-vehicle-form-demo.jsp /WEB-INF/views/admin/vehicles/list.jsp \
    /WEB-INF/views/admin/vehicles/form.jsp; do
    expect_status "$route" 404
done

echo "Release routes passed: public catalogue, admin sign-in, private JSPs, and removed demo URLs"
