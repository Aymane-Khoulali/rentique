INSERT INTO users (id, full_name, email, password_hash, role, created_at) VALUES
    (1, 'Fixture Customer', 'forecast-customer@example.invalid', 'fixture', 'CUSTOMER', '2025-12-01'),
    (2, 'Fixture Agent', 'forecast-agent@example.invalid', 'fixture', 'AGENT', '2025-12-01');

INSERT INTO vehicle_categories (id, name) VALUES
    (11, 'Fixture Compact'), (22, 'Fixture SUV'), (33, 'Fixture Unused');

INSERT INTO vehicles
    (id, category_id, brand, model, license_plate, fuel_type, gearbox, seats, daily_rate, mileage)
VALUES
    (101, 11, 'Fixture', 'Compact A', 'FIX-101', 'PETROL', 'MANUAL', 5, 200, 10),
    (102, 11, 'Fixture', 'Compact B', 'FIX-102', 'PETROL', 'MANUAL', 5, 200, 10),
    (201, 22, 'Fixture', 'SUV', 'FIX-201', 'DIESEL', 'AUTOMATIC', 5, 300, 10),
    (301, 33, 'Fixture', 'Unused', 'FIX-301', 'ELECTRIC', 'AUTOMATIC', 5, 300, 10);

INSERT INTO reservations
    (id, customer_id, vehicle_id, pickup_date, planned_return_date, status, agreed_daily_rate, created_at)
VALUES
    (1, 1, 101, '2025-12-22', '2025-12-23', 'COMPLETED', 200, '2025-12-01'),
    (2, 1, 102, '2025-12-28', '2025-12-29', 'COMPLETED', 200, '2025-12-01'),
    (3, 1, 101, '2026-01-04', '2026-01-09', 'COMPLETED', 200, '2025-12-01'),
    (4, 1, 102, '2026-01-18', '2026-01-20', 'PICKED_UP', 200, '2025-12-01'),
    (5, 1, 201, '2026-01-05', '2026-01-06', 'COMPLETED', 300, '2025-12-01'),
    (6, 1, 101, '2026-01-19', '2026-01-21', 'PICKED_UP', 200, '2025-12-01'),
    (7, 1, 301, '2026-01-06', '2026-01-07', 'CONFIRMED', 300, '2025-12-01');

-- Reservation 3's actual pickup is in a later week than its scheduled pickup.
-- Reservation 7 has a booking but no fulfilled start.
INSERT INTO rentals
    (reservation_id, agent_id, actual_pickup_at, actual_return_at, planned_return_at,
     pickup_mileage, return_mileage, pickup_fuel_level, return_fuel_level, status)
SELECT id, 2,
       CASE id
           WHEN 3 THEN '2026-01-08 10:00:00'
           WHEN 4 THEN '2026-01-18 23:59:59.999999'
           WHEN 6 THEN '2026-01-19 00:00:00'
           ELSE TIMESTAMP(pickup_date) + INTERVAL 10 HOUR
       END,
       IF(status = 'COMPLETED', planned_return_date, NULL),
       planned_return_date, 10,
       IF(status = 'COMPLETED', 20, NULL),
       100, IF(status = 'COMPLETED', 90, NULL),
       IF(status = 'COMPLETED', 'RETURNED', 'ACTIVE')
FROM reservations
WHERE id BETWEEN 1 AND 6;
