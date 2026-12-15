"""Rentique synthetic demand forecasting benchmark.

Four-week rolling-origin evaluation.
Synthetic data only; no database reads or writes.
"""

from datetime import timedelta
from pathlib import Path

import numpy as np
import pandas as pd
from sklearn.linear_model import Ridge
from sklearn.metrics import mean_absolute_error, mean_squared_error
from sklearn.pipeline import make_pipeline
from sklearn.preprocessing import StandardScaler

SOURCE = Path("target/forecast-demo/weekly_demand.csv")
OUTPUT = Path("target/forecast-demo")

HORIZON = 4
SEASON = 52
TEST_WEEKS = 16
MIN_TRAIN_WEEKS = 104


def make_features(history, week_dates, index):
    """Features available at the prediction origin."""
    return feature_vector(history[index - SEASON:index], week_dates[index], index)


def feature_vector(history, week_date, trend_index):
    week_number = week_date.isocalendar().week
    angle = 2 * np.pi * (week_number - 1) / 52.1775

    return [
        float(history[-1]),
        float(np.mean(history[-4:])),
        float(history[-SEASON]),
        np.sin(angle),
        np.cos(angle),
        float(trend_index),
    ]


def train_model(history, week_dates):
    x, y = [], []

    for index in range(SEASON, len(history)):
        x.append(make_features(history, week_dates, index))
        y.append(history[index])

    model = make_pipeline(
        StandardScaler(),
        Ridge(alpha=10.0),
    )
    model.fit(x, y)

    return model


def forecast_ml(history, dates, horizon):
    model = train_model(history, dates)

    extended_history = list(history)
    extended_dates = list(dates)
    predictions = []

    for _ in range(horizon):
        next_date = extended_dates[-1] + timedelta(weeks=1)
        extended_dates.append(next_date)

        index = len(extended_history)
        features = make_features(
            extended_history,
            extended_dates,
            index,
        )

        prediction = max(
            0.0,
            float(model.predict([features])[0]),
        )

        predictions.append(prediction)
        extended_history.append(prediction)

    return predictions


def forecast_baseline(history, horizon):
    if len(history) < SEASON:
        raise ValueError("Insufficient seasonal history")

    return [
        float(history[-SEASON + offset])
        for offset in range(horizon)
    ]


def load_data():
    if not SOURCE.exists():
        raise FileNotFoundError(
            f"{SOURCE} not found. Generate the demo data first."
        )

    data = pd.read_csv(SOURCE, parse_dates=["week_start"])

    if data.empty:
        raise ValueError("Empty dataset")

    if not data["data_source"].eq("SYNTHETIC_DEMO").all():
        raise ValueError("Only synthetic demonstration data is allowed")

    if data.duplicated(["category", "week_start"]).any():
        raise ValueError("Duplicate category-week records")

    if data["rental_starts"].isna().any():
        raise ValueError("Missing demand values")

    if (data["rental_starts"] < 0).any():
        raise ValueError("Negative rental demand")

    for category, group in data.groupby("category"):
        dates = group.sort_values("week_start")["week_start"]

        if not dates.dt.dayofweek.eq(0).all():
            raise ValueError(f"Non-Monday observation: {category}")

        if not dates.diff().dropna().eq(
            pd.Timedelta(days=7)
        ).all():
            raise ValueError(f"Missing weekly observations: {category}")

    return data.sort_values(["category", "week_start"])


def main():
    data = load_data()
    OUTPUT.mkdir(parents=True, exist_ok=True)

    backtest_rows = []
    forecast_rows = []

    for category, group in data.groupby("category"):
        group = group.sort_values("week_start")

        history = group["rental_starts"].astype(float).tolist()
        dates = [
            timestamp.date()
            for timestamp in group["week_start"]
        ]

        if len(history) < MIN_TRAIN_WEEKS + TEST_WEEKS:
            raise ValueError(f"Insufficient history: {category}")

        first_test = len(history) - TEST_WEEKS

        for cutoff in range(first_test, len(history), HORIZON):
            training = history[:cutoff]
            training_dates = dates[:cutoff]

            observed = history[cutoff:cutoff + HORIZON]

            baseline = forecast_baseline(training, HORIZON)
            ridge = forecast_ml(
                training,
                training_dates,
                HORIZON,
            )

            for step, actual in enumerate(observed):
                backtest_rows.append({
                    "category": category,
                    "week_start": dates[cutoff + step].isoformat(),
                    "actual": actual,
                    "baseline_prediction": baseline[step],
                    "ridge_prediction": ridge[step],
                    "data_source": "SYNTHETIC_DEMO",
                })

        baseline = forecast_baseline(history, HORIZON)
        ridge = forecast_ml(history, dates, HORIZON)

        for step in range(HORIZON):
            next_week = dates[-1] + timedelta(weeks=step + 1)

            forecast_rows.append({
                "category": category,
                "week_start": next_week.isoformat(),
                "baseline_prediction": baseline[step],
                "ridge_prediction": ridge[step],
                "data_source": "SYNTHETIC_DEMO",
            })

    results = pd.DataFrame(backtest_rows)
    future = pd.DataFrame(forecast_rows)

    actual = results["actual"]

    baseline_mae = mean_absolute_error(
        actual, results["baseline_prediction"]
    )
    baseline_rmse = np.sqrt(mean_squared_error(
        actual, results["baseline_prediction"]
    ))

    ridge_mae = mean_absolute_error(
        actual, results["ridge_prediction"]
    )
    ridge_rmse = np.sqrt(mean_squared_error(
        actual, results["ridge_prediction"]
    ))

    results.to_csv(
        OUTPUT / "backtest_predictions.csv",
        index=False,
    )
    future.to_csv(
        OUTPUT / "future_forecasts.csv",
        index=False,
    )

    print("=== RENTIQUE FORECASTING BENCHMARK ===")
    print("Dataset         : SYNTHETIC_DEMO")
    print("Evaluation      : 4-week rolling-origin")
    print("Backtest rows   :", len(results))
    print("Future rows     :", len(future))
    print()
    print(f"Baseline MAE    : {baseline_mae:.4f}")
    print(f"Baseline RMSE   : {baseline_rmse:.4f}")
    print(f"Ridge MAE       : {ridge_mae:.4f}")
    print(f"Ridge RMSE      : {ridge_rmse:.4f}")
    print()

    if ridge_mae < baseline_mae and ridge_rmse < baseline_rmse:
        print("RESULT: Ridge beats the baseline on both metrics.")
    else:
        print("RESULT: Ridge does not beat the baseline on both metrics.")

    print()
    print("PASS: Forecast benchmark completed")


if __name__ == "__main__":
    main()
