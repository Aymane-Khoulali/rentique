"""Compare Rentique forecasts against a rolling-mean baseline."""

from pathlib import Path

import numpy as np
import pandas as pd

ROOT = Path("target/forecast-demo")

history = pd.read_csv(
    ROOT / "weekly_demand.csv",
    parse_dates=["week_start"]
)

backtest = pd.read_csv(
    ROOT / "backtest_predictions.csv",
    parse_dates=["week_start"]
)

assert history["data_source"].eq("SYNTHETIC_DEMO").all()
assert backtest["data_source"].eq("SYNTHETIC_DEMO").all()

predictions = []

for category, group in backtest.groupby("category"):
    group = group.sort_values("week_start").copy()

    category_history = (
        history[history["category"] == category]
        .sort_values("week_start")
    )

    if len(group) != 16:
        raise ValueError("Expected 16 evaluation weeks per category")

    for start in range(0, len(group), 4):
        window = group.iloc[start:start + 4]
        origin = window["week_start"].iloc[0]

        past = category_history[
            category_history["week_start"] < origin
        ]

        if len(past) < 4:
            raise ValueError("Insufficient past observations")

        mean_prediction = float(
            past["rental_starts"].tail(4).mean()
        )

        predictions.extend(
            [mean_prediction] * len(window)
        )

backtest = backtest.sort_values(
    ["category", "week_start"]
).copy()

backtest["moving_average_prediction"] = predictions

def metrics(column):
    error = (
        backtest["actual"].to_numpy()
        - backtest[column].to_numpy()
    )
    return (
        float(np.abs(error).mean()),
        float(np.sqrt(np.mean(error ** 2)))
    )

print("=== RENTIQUE BASELINE COMPARISON ===")
print("Source: SYNTHETIC_DEMO")
print("Evaluation observations:", len(backtest))
print()

for name, column in [
    ("Seasonal naive", "baseline_prediction"),
    ("4-week moving average", "moving_average_prediction"),
    ("Ridge regression", "ridge_prediction"),
]:
    mae, rmse = metrics(column)
    print(f"{name:24s} MAE={mae:.4f}  RMSE={rmse:.4f}")

backtest.to_csv(
    ROOT / "backtest_with_baselines.csv",
    index=False
)

print()
print("PASS: Additional baseline evaluation complete")
