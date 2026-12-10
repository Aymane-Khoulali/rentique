"""Analyze Rentique synthetic forecasting backtest results."""

from pathlib import Path
import numpy as np
import pandas as pd

PATH = Path("target/forecast-demo/backtest_predictions.csv")

df = pd.read_csv(PATH, parse_dates=["week_start"])

required = {
    "category",
    "week_start",
    "actual",
    "baseline_prediction",
    "ridge_prediction",
    "data_source",
}

assert required.issubset(df.columns)
assert df["data_source"].eq("SYNTHETIC_DEMO").all()

def metrics(group):
    actual = group["actual"].to_numpy()

    baseline_error = (
        actual - group["baseline_prediction"].to_numpy()
    )
    ridge_error = (
        actual - group["ridge_prediction"].to_numpy()
    )

    base_mae = np.mean(np.abs(baseline_error))
    ridge_mae = np.mean(np.abs(ridge_error))

    return pd.Series({
        "Observations": len(group),
        "Baseline MAE": round(base_mae, 3),
        "Ridge MAE": round(ridge_mae, 3),
        "Improvement %": round(
            100 * (base_mae - ridge_mae) / base_mae, 1
        ) if base_mae > 0 else np.nan,
        "Baseline RMSE": round(
            np.sqrt(np.mean(baseline_error ** 2)), 3
        ),
        "Ridge RMSE": round(
            np.sqrt(np.mean(ridge_error ** 2)), 3
        ),
    })

print("=== RESULTS BY VEHICLE CATEGORY ===")
print(df.groupby("category").apply(
    metrics, include_groups=False
).to_string())

# Every category has four consecutive four-week test windows.
df = df.sort_values(["category", "week_start"]).copy()
df["horizon"] = (
    df.groupby("category").cumcount() % 4
) + 1

print("\n=== RESULTS BY FORECAST HORIZON ===")
print(df.groupby("horizon").apply(
    metrics, include_groups=False
).to_string())

print("\n=== DATA QUALITY CHECKS ===")
print("Rows:", len(df))
print("Categories:", df["category"].nunique())
print("Missing predictions:", df[
    ["baseline_prediction", "ridge_prediction"]
].isna().sum().sum())

print("\nPASS: Benchmark diagnostics complete")
