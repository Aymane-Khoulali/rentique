"""Generate synthetic weekly rental demand for Rentique demonstrations.

Synthetic data must never be represented as genuine rental history.
No database connections or writes are performed by this script.
"""

import csv
import math
import random
from datetime import date, timedelta
from pathlib import Path

SEED = 42
WEEKS = 156
OUTPUT = Path("target/forecast-demo/weekly_demand.csv")

# Illustrative profiles, not actual Rentique category records.
PROFILES = {
    "demo_category_1": {"base": 8.0, "amplitude": 2.5},
    "demo_category_2": {"base": 6.0, "amplitude": 3.0},
    "demo_category_3": {"base": 4.5, "amplitude": 1.5},
}


def poisson(rng, rate):
    """Sample a nonnegative integer count without external packages."""
    threshold = math.exp(-rate)
    product = 1.0
    count = 0

    while product > threshold:
        count += 1
        product *= rng.random()

    return count - 1


def generate():
    rng = random.Random(SEED)

    today = date.today()
    current_monday = today - timedelta(days=today.weekday())

    # Exclude the current, potentially incomplete week.
    last_complete_monday = current_monday - timedelta(weeks=1)
    first_monday = last_complete_monday - timedelta(weeks=WEEKS - 1)

    rows = []

    for index in range(WEEKS):
        monday = first_monday + timedelta(weeks=index)

        for category, profile in PROFILES.items():
            seasonal = profile["amplitude"] * math.sin(
                2 * math.pi * index / 52
            )
            trend = 0.012 * index
            rate = max(0.2, profile["base"] + seasonal + trend)

            rows.append({
                "week_start": monday.isoformat(),
                "category": category,
                "rental_starts": poisson(rng, rate),
                "data_source": "SYNTHETIC_DEMO",
            })

    OUTPUT.parent.mkdir(parents=True, exist_ok=True)

    with OUTPUT.open("w", newline="", encoding="utf-8") as file:
        writer = csv.DictWriter(
            file,
            fieldnames=[
                "week_start",
                "category",
                "rental_starts",
                "data_source",
            ],
        )
        writer.writeheader()
        writer.writerows(rows)

    total = sum(row["rental_starts"] for row in rows)

    assert len(rows) == WEEKS * len(PROFILES)
    assert total >= 1000
    assert all(row["rental_starts"] >= 0 for row in rows)
    assert all(row["data_source"] == "SYNTHETIC_DEMO" for row in rows)

    print("=== RENTIQUE SYNTHETIC DEMO DATASET ===")
    print("Source      : SYNTHETIC_DEMO")
    print("Weeks       :", WEEKS)
    print("Categories  :", len(PROFILES))
    print("Rows        :", len(rows))
    print("Total starts:", total)
    print("First week  :", first_monday)
    print("Last week   :", last_complete_monday)
    print("Output      :", OUTPUT)
    print("PASS: Synthetic dataset generated")


if __name__ == "__main__":
    generate()
