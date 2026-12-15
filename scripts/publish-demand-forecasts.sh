#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/.."
job=ma.uir.awd.metier.service.impl.RealDemandForecastJob
if [[ "${1:-}" == --verify-saved && "$#" -eq 1 ]]; then
    job=ma.uir.awd.model.SavedDemandForecastCheck
elif [[ "$#" -ne 0 ]]; then
    echo "Usage: $0 [--verify-saved]" >&2
    exit 2
fi
source scripts/use-java17.sh
mvn -q compile dependency:build-classpath -Dmdep.outputFile=target/forecast-classpath.txt
java -cp "target/classes:$(cat target/forecast-classpath.txt)" \
    "$job" "${RENTIQUE_FORECAST_PYTHON:-.venv-ml/bin/python}"
