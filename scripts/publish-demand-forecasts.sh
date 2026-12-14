#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/.."
source scripts/use-java17.sh
mvn -q compile dependency:build-classpath -Dmdep.outputFile=target/forecast-classpath.txt
java -cp "target/classes:$(cat target/forecast-classpath.txt)" \
    ma.uir.awd.model.RealDemandForecastJob "${RENTIQUE_FORECAST_PYTHON:-.venv-ml/bin/python}"
