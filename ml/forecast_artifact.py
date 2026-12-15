"""Versioned, interoperable forecast model state. The reload path performs inference only."""

from datetime import date, timedelta
import json
import math
import sys

import numpy as np

from benchmark_forecasting import HORIZON, SEASON, feature_vector, train_model

FORMAT_VERSION = 1
ALGORITHMS = {"SEASONAL_NAIVE", "MOVING_AVERAGE", "RIDGE"}


def fit_artifact(algorithm, history, dates):
    artifact = {
        "format_version": FORMAT_VERSION,
        "algorithm": algorithm,
        "last_week": dates[-1].isoformat(),
        "weeks_observed": len(history),
        "history_tail": history[-SEASON:],
    }
    if algorithm == "RIDGE":
        pipeline = train_model(history, dates)
        scaler = pipeline.named_steps["standardscaler"]
        model = pipeline.named_steps["ridge"]
        artifact["mean"] = scaler.mean_.tolist()
        artifact["scale"] = scaler.scale_.tolist()
        artifact["coefficients"] = model.coef_.tolist()
        artifact["intercept"] = float(model.intercept_)
    return json.dumps(artifact, allow_nan=False, separators=(",", ":"))


def require_numbers(values, length):
    if not isinstance(values, list) or len(values) != length or not all(
        type(value) in (int, float) and math.isfinite(value) for value in values
    ):
        raise ValueError("Invalid numeric vector")
    return values


def forecast_saved(payload):
    model = json.loads(payload)
    if not isinstance(model, dict) or model.get("format_version") != FORMAT_VERSION:
        raise ValueError("Unsupported forecast artifact format")
    algorithm = model["algorithm"]
    if algorithm not in ALGORITHMS:
        raise ValueError("Unsupported forecast algorithm")
    last_week = date.fromisoformat(model["last_week"])
    trend = model["weeks_observed"]
    history = require_numbers(model["history_tail"], SEASON)
    if last_week.weekday() != 0 or type(trend) is not int or trend < SEASON or min(history) < 0:
        raise ValueError("Invalid forecast origin")
    weeks = [last_week + timedelta(weeks=step) for step in range(1, HORIZON + 1)]

    if algorithm == "SEASONAL_NAIVE":
        predictions = [float(value) for value in history[:HORIZON]]
    elif algorithm == "MOVING_AVERAGE":
        predictions = [float(np.mean(history[-4:]))] * HORIZON
    else:
        mean = np.asarray(require_numbers(model["mean"], 6))
        scale = np.asarray(require_numbers(model["scale"], 6))
        coefficients = np.asarray(require_numbers(model["coefficients"], 6))
        intercept = require_numbers([model["intercept"]], 1)[0]
        if min(scale) <= 0:
            raise ValueError("Invalid fitted scale")
        predictions = []
        for offset, week in enumerate(weeks):
            features = np.asarray(feature_vector(history, week, trend + offset))
            fitted = float(((features - mean) / scale) @ coefficients + intercept)
            if not math.isfinite(fitted):
                raise ValueError("Non-finite forecast")
            prediction = max(0.0, fitted)
            predictions.append(prediction)
            history.append(prediction)

    return list(zip(weeks, predictions))


def main():
    if len(sys.argv) != 1:
        sys.exit("Pass one stored model as JSON on standard input.")
    try:
        for week, prediction in forecast_saved(sys.stdin.read()):
            print(f"{week}\t{prediction}")
    except (KeyError, TypeError, ValueError, OverflowError) as error:
        sys.exit(f"Saved forecast rejected: {error}")


if __name__ == "__main__":
    main()
