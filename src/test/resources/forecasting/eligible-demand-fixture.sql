INSERT INTO vehicle_categories (id, name) VALUES (44, 'Fixture Forecast Category');

INSERT INTO vehicles
    (id, category_id, brand, model, license_plate, fuel_type, gearbox, seats, daily_rate, mileage)
WITH RECURSIVE slots AS (
    SELECT 0 AS slot UNION ALL SELECT slot + 1 FROM slots WHERE slot < 9
)
SELECT 400 + slot, 44, 'Fixture', 'Compact', CONCAT('FORECAST-', slot),
       'PETROL', 'MANUAL', 5, 200, 10
FROM slots;

-- Export excludes the earliest week, leaving exactly 104 weeks and 1,040 rentals.
INSERT INTO reservations
    (id, customer_id, vehicle_id, pickup_date, planned_return_date, status, agreed_daily_rate, created_at)
WITH RECURSIVE calendar AS (
    SELECT 1 AS offset_weeks,
           DATE_SUB(CURRENT_DATE, INTERVAL WEEKDAY(CURRENT_DATE) DAY) - INTERVAL 1 WEEK AS pickup
    UNION ALL
    SELECT offset_weeks + 1, pickup - INTERVAL 1 WEEK FROM calendar WHERE offset_weeks < 105
)
SELECT 1000 + offset_weeks * 10 + (v.id - 400), 1, v.id, pickup,
       pickup + INTERVAL 1 DAY, 'COMPLETED', 200, pickup - INTERVAL 1 DAY
FROM calendar CROSS JOIN vehicles v
WHERE v.category_id = 44;

INSERT INTO rentals
    (reservation_id, agent_id, actual_pickup_at, actual_return_at, planned_return_at,
     pickup_mileage, return_mileage, pickup_fuel_level, return_fuel_level, status)
SELECT id, 2, pickup_date, planned_return_date, planned_return_date, 10, 20, 100, 90, 'RETURNED'
FROM reservations
WHERE id >= 1010;
