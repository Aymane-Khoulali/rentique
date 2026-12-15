"""Evaluate eligible, exported Rentique rental history without database writes."""

import argparse
import json
from pathlib import Path
import sys

import numpy as np
import pandas as pd

from benchmark_forecasting import HORIZON, TEST_WEEKS, forecast_baseline, forecast_ml
from forecast_artifact import fit_artifact, forecast_saved

REQUIRED_COLUMNS = {"week_start", "category_id", "category_name", "rental_starts", "data_source"}
MIN_WEEKS = 104
MIN_RENTALS = 1000
REAL_SOURCE = "MYSQL_ACTUAL_RENTALS"
DEMO_SOURCE = "MYSQL_SEEDED_DEMO"


def read_history(source, training_source):
    data = pd.read_csv(source, dtype=str, keep_default_na=False)
    if set(data.columns) != REQUIRED_COLUMNS:
        raise ValueError("Expected the WeeklyDemandExport CSV columns")
    if data.empty or not data["data_source"].eq(training_source).all():
        raise ValueError(f"Expected nonempty {training_source} history")
    if not data["category_id"].str.fullmatch(r"[1-9][0-9]*").all():
        raise ValueError("Invalid category ID")
    if not data["rental_starts"].str.fullmatch(r"[0-9]+").all():
        raise ValueError("Rental starts must be nonnegative integers")
    data["category_id"] = data["category_id"].astype("int64")
    data["rental_starts"] = data["rental_starts"].astype("int64")
    if not data["week_start"].str.fullmatch(r"[0-9]{4}-[0-9]{2}-[0-9]{2}").all():
        raise ValueError("Week dates must use YYYY-MM-DD")
    dates = pd.to_datetime(data["week_start"], format="%Y-%m-%d")
    if not dates.dt.dayofweek.eq(0).all():
        raise ValueError("Week dates must start on Mondays")
    data["week_start"] = dates
    if data.duplicated(["category_id", "week_start"]).any():
        raise ValueError("Duplicate category-week observation")
    return data.sort_values(["category_id", "week_start"])


def moving_average(history, horizon):
    return [float(np.mean(history[-HORIZON:]))] * horizon


def ridge(history, dates, horizon):
    return forecast_ml(history, dates, horizon)


def predictions(history, dates):
    return {
        "SEASONAL_NAIVE": forecast_baseline(history, HORIZON),
        "MOVING_AVERAGE": moving_average(history, HORIZON),
        "RIDGE": ridge(history, dates, HORIZON),
    }


def evaluate(source, training_source=REAL_SOURCE):
    data = read_history(source, training_source)
    results = []
    last_week = data["week_start"].max()

    for category_id, group in data.groupby("category_id"):
        dates = group["week_start"]
        history = group["rental_starts"].tolist()
        if len(history) < MIN_WEEKS or sum(history) < MIN_RENTALS:
            raise ValueError(f"Category {category_id} is ineligible")
        if dates.iloc[-1] != last_week or not dates.diff().dropna().eq(pd.Timedelta(weeks=1)).all():
            raise ValueError(f"Category {category_id} must have a contiguous history through the latest week")

        weeks = dates.dt.date.tolist()
        first_test = len(history) - TEST_WEEKS
        errors = {algorithm: [] for algorithm in ("SEASONAL_NAIVE", "MOVING_AVERAGE", "RIDGE")}

        for origin in range(first_test, len(history), HORIZON):
            actual = np.asarray(history[origin:origin + HORIZON])
            for algorithm, forecast in predictions(history[:origin], weeks[:origin]).items():
                errors[algorithm].extend((actual - forecast).tolist())

        metrics = {
            algorithm: {
                "mae": float(np.mean(np.abs(errors))),
                "rmse": float(np.sqrt(np.mean(np.square(errors)))),
            }
            for algorithm, errors in errors.items()
        }
        # Stable ties favor the baselines in the order supplied above.
        selected = min(metrics, key=lambda algorithm: (metrics[algorithm]["mae"], metrics[algorithm]["rmse"]))
        artifact = fit_artifact(selected, history, weeks)
        results.append({
            "category_id": int(category_id),
            "training_start_date": weeks[0].isoformat(),
            "training_end_date": weeks[first_test - 1].isoformat(),
            "test_start_date": weeks[first_test].isoformat(),
            "test_end_date": weeks[-1].isoformat(),
            "selected_algorithm": selected,
            "metrics": metrics,
            "artifact": artifact,
            "forecast": [
                {"week_start": week.isoformat(), "predicted_rentals": value}
                for week, value in forecast_saved(artifact)
            ],
        })

    return {"data_source": training_source, "horizon": HORIZON, "categories": results}


def publication_lines(report):
    for category in report["categories"]:
        metrics = category["metrics"]
        selected = category["selected_algorithm"]
        baseline = min(
            ("SEASONAL_NAIVE", "MOVING_AVERAGE"),
            key=lambda name: (metrics[name]["mae"], metrics[name]["rmse"]),
        )
        fields = [
            category["category_id"], selected,
            category["training_start_date"], category["training_end_date"],
            category["test_start_date"], category["test_end_date"],
            metrics[selected]["mae"], metrics[selected]["rmse"],
            metrics[baseline]["mae"], metrics[baseline]["rmse"],
            *(point["predicted_rentals"] for point in category["forecast"]),
            category["artifact"],
        ]
        yield "\t".join(map(str, fields))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("source", nargs="?", type=Path, help="Export file. Defaults to stdin.")
    parser.add_argument("--publication-tsv", action="store_true", help=argparse.SUPPRESS)
    parser.add_argument("--training-source", choices=(REAL_SOURCE, DEMO_SOURCE), default=REAL_SOURCE)
    args = parser.parse_args()

    try:
        report = evaluate(args.source if args.source else sys.stdin, args.training_source)
        if args.publication_tsv:
            print("\n".join(publication_lines(report)))
        else:
            print(json.dumps(report, allow_nan=False))
    except (ValueError, OSError) as error:
        parser.exit(2, f"Evaluation refused: {error}\n")


if __name__ == "__main__":
    main()
