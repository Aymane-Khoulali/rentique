#!/usr/bin/env python3
"""Emit transactional MySQL seed data for a fresh, isolated Rentique demo database."""

import argparse
from collections import Counter, defaultdict
from datetime import date, datetime, time, timedelta
from decimal import Decimal
import math
import random
import re
import sys
from zoneinfo import ZoneInfo

WEEKS = 156
FLEET_SIZE = 32
PROFILE_COUNT = 30
PEAK_PICKUP_DAY_WEIGHT = 5
PROFILES = (
    # Category, vehicle, fuel, gearbox, seats, rate, level, seasonal peak month, preferred pickup days.
    ("Economy", "Fiat", "500", "PETROL", "MANUAL", 4, 250, 18, 7, (4, 5, 6)),
    ("Family SUV", "Dacia", "Duster", "DIESEL", "MANUAL", 5, 450, 16, 8, (4, 5)),
    ("Business", "Toyota", "Corolla", "HYBRID", "AUTOMATIC", 5, 380, 17, 10, (0, 1, 2)),
)
COLUMNS = {
    "users": "id,full_name,email,password_hash,role,active,created_at",
    "vehicle_categories": "id,name,description",
    "vehicles": "id,category_id,brand,model,license_plate,fuel_type,gearbox,seats,daily_rate,mileage",
    "reservations": "id,customer_id,vehicle_id,pickup_date,planned_return_date,status,agreed_daily_rate,created_at",
    "rentals": "id,reservation_id,agent_id,actual_pickup_at,actual_return_at,planned_return_at,"
               "pickup_mileage,return_mileage,pickup_fuel_level,return_fuel_level,status",
    "invoices": "rental_id,rental_days,rental_subtotal,equipment_subtotal,late_fee_total,"
                "late_fee_rate_snapshot,vat_rate_snapshot,vat_amount,grand_total,issued_at",
    "schema_metadata": "metadata_key,metadata_value",
}


def build_rows(as_of, random_seed):
    rng = random.Random(random_seed)
    cutoff = as_of - timedelta(days=as_of.weekday())
    first_week = cutoff - timedelta(weeks=WEEKS)
    created = datetime.combine(first_week - timedelta(days=30), time())
    rows = defaultdict(list)
    mileage = {}
    counts = Counter()

    # Fictional accounts are inactive and have no usable login password.
    rows["users"].append((1, "Seeded demo agent", "seed-agent@example.invalid", "disabled", "AGENT", 0, created))
    for category_id, (name, *_) in enumerate(PROFILES, start=1):
        rows["vehicle_categories"].append((category_id, name, "Synthetic demo fleet category"))
        for customer in range(PROFILE_COUNT):
            account_id = 2 + (category_id - 1) * PROFILE_COUNT + customer
            rows["users"].append((account_id, f"{name} demo customer {customer + 1}",
                                  f"seed-customer-{account_id}@example.invalid",
                                  "disabled", "CUSTOMER", 0, created))

    for week_index in range(WEEKS):
        monday = first_week + timedelta(weeks=week_index)
        for category_id, profile in enumerate(PROFILES, start=1):
            _, _, _, _, _, _, rate, level, peak_month, preferred = profile
            peak = date(monday.year, peak_month, 15)
            seasonal = 6 * math.cos(2 * math.pi * (monday - peak).days / 365.25)
            starts = round(level + seasonal + week_index / 52 + rng.randint(-3, 3))
            counts[category_id, monday] = starts
            vehicles = range((category_id - 1) * FLEET_SIZE + 1, category_id * FLEET_SIZE + 1)
            for vehicle_id in rng.sample(vehicles, starts):
                days = rng.choices((1, 2, 3), weights=(5, 4, 2), k=1)[0]
                possible_days = range(7 - days)
                weekday = rng.choices(possible_days,
                                      weights=[PEAK_PICKUP_DAY_WEIGHT if d in preferred else 1 for d in possible_days],
                                      k=1)[0]
                pickup = datetime.combine(monday + timedelta(days=weekday), time(rng.choice((8, 10, 14))))
                planned = pickup + timedelta(days=days)
                actual_return = planned + (timedelta(hours=2) if rng.random() < 0.09 else -timedelta(hours=1))
                customer = rng.choices(range(PROFILE_COUNT), weights=range(PROFILE_COUNT, 0, -1), k=1)[0]
                customer_id = 2 + (category_id - 1) * PROFILE_COUNT + customer
                rental_id = len(rows["rentals"]) + 1

                before = mileage.get(vehicle_id, 15000 + vehicle_id * 22)
                after = before + rng.randint(35, 190) * days
                mileage[vehicle_id] = after

                rows["reservations"].append((rental_id, customer_id, vehicle_id, pickup, planned, "COMPLETED",
                                             rate, pickup - timedelta(days=rng.randint(1, 14))))
                rows["rentals"].append((rental_id, rental_id, 1, pickup, actual_return, planned, before, after,
                                        rng.choice((80, 90, 100)), rng.choice((30, 40, 50, 60)), "RETURNED"))
                base = rate * days
                fee = 100 if actual_return > planned else 0
                vat = Decimal(base + fee) * Decimal("0.20")
                rows["invoices"].append((rental_id, days, base, 0, fee, 100, 20, vat, base + fee + vat,
                                         actual_return + timedelta(minutes=15)))

    for category_id, profile in enumerate(PROFILES, start=1):
        _, brand, model, fuel, gearbox, seats, rate, _, _, _ = profile
        for slot in range(1, FLEET_SIZE + 1):
            vehicle_id = (category_id - 1) * FLEET_SIZE + slot
            rows["vehicles"].append((vehicle_id, category_id, brand, model, f"DEMO-{vehicle_id:04d}", fuel,
                                     gearbox, seats, rate, mileage.get(vehicle_id, 15000 + vehicle_id * 22)))
    rows["schema_metadata"].append(("rental_history_source", "SYNTHETIC_DEMO"))
    return rows, counts, first_week


def sql_value(value):
    if isinstance(value, datetime):
        return "'" + value.isoformat(sep=" ") + "'"
    if isinstance(value, str):
        return "'" + value.replace("'", "''") + "'"
    return str(value)


def emit_sql(schema, rows, output):
    if not re.fullmatch(r"rentique_demo_[0-9a-f]{8}", schema):
        raise ValueError("Expected a rentique_demo_<8 hex digits> schema")
    print("""CREATE TEMPORARY TABLE seed_guard (
    allowed INT NOT NULL,
    CHECK (allowed = 1)
);""", file=output)
    print(f"""INSERT INTO seed_guard VALUES (
    COALESCE(DATABASE() = '{schema}', 0)
    AND NOT EXISTS (SELECT 1 FROM users)
    AND NOT EXISTS (SELECT 1 FROM vehicles)
    AND NOT EXISTS (SELECT 1 FROM rentals)
    AND NOT EXISTS (SELECT 1 FROM forecast_models)
    AND NOT EXISTS (SELECT 1 FROM schema_metadata WHERE metadata_key = 'rental_history_source')
);
DROP TEMPORARY TABLE seed_guard;
START TRANSACTION;""", file=output)
    for table, columns in COLUMNS.items():
        for offset in range(0, len(rows[table]), 200):
            batch = rows[table][offset:offset + 200]
            values = (", ".join(map(sql_value, row)) for row in batch)
            print(f"INSERT INTO {table} ({columns}) VALUES", file=output)
            print(",\n".join(f"({row})" for row in values) + ";", file=output)
    print("COMMIT;", file=output)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--schema", required=True)
    parser.add_argument("--as-of", type=date.fromisoformat, default=datetime.now(ZoneInfo("Africa/Casablanca")).date())
    parser.add_argument("--random-seed", type=int, default=2026)
    args = parser.parse_args()
    rows, counts, first = build_rows(args.as_of, args.random_seed)
    try:
        emit_sql(args.schema, rows, sys.stdout)
    except ValueError as error:
        parser.error(str(error))
    for category_id, profile in enumerate(PROFILES, start=1):
        eligible = sum(count for (category, week), count in counts.items() if category == category_id and week > first)
        print(f"{profile[0]}: {eligible} starts across {WEEKS - 1} weeks after excluding the first week",
              file=sys.stderr)


if __name__ == "__main__":
    main()
