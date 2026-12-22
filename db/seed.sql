-- Demo data only. Demo password for all users: Demo@1234

INSERT INTO users (name, email, phone, password_hash, role) VALUES
('Rahul Sharma', 'owner1@urbanpark.demo', '9876500001', '$2a$10$N5zoy20wS.L8KNbanfkHM.JHjlqAg5RJ0TXP/tm8xL7E4TtO6U3SG', 'OWNER'),
('Priya Singh', 'owner2@urbanpark.demo', '9876500002', '$2a$10$N5zoy20wS.L8KNbanfkHM.JHjlqAg5RJ0TXP/tm8xL7E4TtO6U3SG', 'OWNER'),
('Amit Verma', 'driver1@urbanpark.demo', '9876500003', '$2a$10$N5zoy20wS.L8KNbanfkHM.JHjlqAg5RJ0TXP/tm8xL7E4TtO6U3SG', 'DRIVER'),
('Neha Gupta', 'driver2@urbanpark.demo', '9876500004', '$2a$10$N5zoy20wS.L8KNbanfkHM.JHjlqAg5RJ0TXP/tm8xL7E4TtO6U3SG', 'DRIVER');

INSERT INTO listings (owner_id, title, description, address, city, latitude, longitude, vehicle_type, price_per_hour, photo_url, parking_details, active)
SELECT id, 'Alpha 1 Residential Slot', 'Shaded driveway parking inside gated Alpha 1 residential block.', 'Alpha 1, Greater Noida', 'Greater Noida', 28.4744, 77.5040, 'CAR', 50.00, 'https://picsum.photos/seed/urbanpark1/600/400', 'Open-air gated driveway, fits hatchbacks and sedans up to 4.6 m.', TRUE FROM users WHERE email = 'owner1@urbanpark.demo';

INSERT INTO listings (owner_id, title, description, address, city, latitude, longitude, vehicle_type, price_per_hour, photo_url, parking_details, active)
SELECT id, 'Pari Chowk Covered Spot', 'Covered stilt parking space two minutes from Pari Chowk metro.', 'Near Pari Chowk', 'Greater Noida', 28.4660, 77.5090, 'CAR', 60.00, 'https://picsum.photos/seed/urbanpark2/600/400', 'Covered stilt bay, height clearance 2.1 m, fits sedans and compact SUVs.', TRUE FROM users WHERE email = 'owner1@urbanpark.demo';

INSERT INTO listings (owner_id, title, description, address, city, latitude, longitude, vehicle_type, price_per_hour, photo_url, parking_details, active)
SELECT id, 'Gamma 1 Bike Bay', 'Dedicated two-wheeler bay with CCTV coverage on weekends.', 'Gamma 1, Greater Noida', 'Greater Noida', 28.4725, 77.5190, 'BIKE', 20.00, 'https://picsum.photos/seed/urbanpark3/600/400', 'Covered two-wheeler bay with lockable anchor point.', TRUE FROM users WHERE email = 'owner1@urbanpark.demo';

INSERT INTO listings (owner_id, title, description, address, city, latitude, longitude, vehicle_type, price_per_hour, photo_url, parking_details, active)
SELECT id, 'Knowledge Park III SUV Slot', 'Wide open-air bay suitable for large SUVs near college campuses.', 'Knowledge Park III', 'Greater Noida', 28.4570, 77.4960, 'SUV', 80.00, 'https://picsum.photos/seed/urbanpark4/600/400', 'Wide 2.6 m open-air bay, no height limit, fits full-size SUVs.', TRUE FROM users WHERE email = 'owner1@urbanpark.demo';

INSERT INTO listings (owner_id, title, description, address, city, latitude, longitude, vehicle_type, price_per_hour, photo_url, parking_details, active)
SELECT id, 'Beta 1 Market Parking', 'Convenient daytime slot right behind Beta 1 shopping complex.', 'Beta 1, Greater Noida', 'Greater Noida', 28.4860, 77.5210, 'CAR', 40.00, 'https://picsum.photos/seed/urbanpark5/600/400', 'Open-air paved bay, easy street entry, fits standard cars.', TRUE FROM users WHERE email = 'owner2@urbanpark.demo';

INSERT INTO listings (owner_id, title, description, address, city, latitude, longitude, vehicle_type, price_per_hour, photo_url, parking_details, active)
SELECT id, 'Sector 62 Noida Slot', 'Reserved office-hours car slot near Sector 62 IT parks.', 'Sector 62, Noida', 'Noida', 28.6270, 77.3650, 'CAR', 70.00, 'https://picsum.photos/seed/urbanpark6/600/400', 'Basement bay, height limit 2.0 m, security guard on duty.', TRUE FROM users WHERE email = 'owner2@urbanpark.demo';

INSERT INTO listings (owner_id, title, description, address, city, latitude, longitude, vehicle_type, price_per_hour, photo_url, parking_details, active)
SELECT id, 'Connaught Place Slot', 'Prime central Delhi private courtyard slot steps from CP.', 'Near Connaught Place', 'New Delhi', 28.6315, 77.2167, 'CAR', 150.00, 'https://picsum.photos/seed/urbanpark7/600/400', 'Shaded courtyard bay, tight gate turn—best for hatchbacks and sedans.', TRUE FROM users WHERE email = 'owner2@urbanpark.demo';

INSERT INTO listings (owner_id, title, description, address, city, latitude, longitude, vehicle_type, price_per_hour, photo_url, parking_details, active)
SELECT id, 'Cyber Hub Area Slot', 'Spacious SUV spot in DLF Phase 2 within walking distance of Cyber Hub.', 'Near Cyber Hub, DLF Phase 2', 'Gurugram', 28.4950, 77.0890, 'SUV', 120.00, 'https://picsum.photos/seed/urbanpark8/600/400', 'Covered stilt bay, height clearance 2.2 m, fits 7-seater SUVs.', TRUE FROM users WHERE email = 'owner2@urbanpark.demo';

-- Availability rules: Alpha 1 Residential Slot (MON-FRI 10:00-20:00)
INSERT INTO availability_rules (listing_id, day_of_week, start_time, end_time)
SELECT l.id, d.day_name, '10:00:00', '20:00:00'
FROM listings l
JOIN (SELECT 'MONDAY' AS day_name UNION ALL SELECT 'TUESDAY' UNION ALL SELECT 'WEDNESDAY' UNION ALL SELECT 'THURSDAY' UNION ALL SELECT 'FRIDAY') d
WHERE l.title = 'Alpha 1 Residential Slot';

-- Availability rules: Pari Chowk Covered Spot (MON-FRI 09:00-18:00)
INSERT INTO availability_rules (listing_id, day_of_week, start_time, end_time)
SELECT l.id, d.day_name, '09:00:00', '18:00:00'
FROM listings l
JOIN (SELECT 'MONDAY' AS day_name UNION ALL SELECT 'TUESDAY' UNION ALL SELECT 'WEDNESDAY' UNION ALL SELECT 'THURSDAY' UNION ALL SELECT 'FRIDAY') d
WHERE l.title = 'Pari Chowk Covered Spot';

-- Availability rules: Gamma 1 Bike Bay (SATURDAY, SUNDAY 08:00-22:00)
INSERT INTO availability_rules (listing_id, day_of_week, start_time, end_time)
SELECT l.id, d.day_name, '08:00:00', '22:00:00'
FROM listings l
JOIN (SELECT 'SATURDAY' AS day_name UNION ALL SELECT 'SUNDAY') d
WHERE l.title = 'Gamma 1 Bike Bay';

-- Availability rules: Knowledge Park III SUV Slot (MON-FRI 10:00-20:00)
INSERT INTO availability_rules (listing_id, day_of_week, start_time, end_time)
SELECT l.id, d.day_name, '10:00:00', '20:00:00'
FROM listings l
JOIN (SELECT 'MONDAY' AS day_name UNION ALL SELECT 'TUESDAY' UNION ALL SELECT 'WEDNESDAY' UNION ALL SELECT 'THURSDAY' UNION ALL SELECT 'FRIDAY') d
WHERE l.title = 'Knowledge Park III SUV Slot';

-- Availability rules: Beta 1 Market Parking (MON-SAT 09:00-19:00)
INSERT INTO availability_rules (listing_id, day_of_week, start_time, end_time)
SELECT l.id, d.day_name, '09:00:00', '19:00:00'
FROM listings l
JOIN (SELECT 'MONDAY' AS day_name UNION ALL SELECT 'TUESDAY' UNION ALL SELECT 'WEDNESDAY' UNION ALL SELECT 'THURSDAY' UNION ALL SELECT 'FRIDAY' UNION ALL SELECT 'SATURDAY') d
WHERE l.title = 'Beta 1 Market Parking';

-- Availability rules: Sector 62 Noida Slot (MON-FRI 10:00-19:00)
INSERT INTO availability_rules (listing_id, day_of_week, start_time, end_time)
SELECT l.id, d.day_name, '10:00:00', '19:00:00'
FROM listings l
JOIN (SELECT 'MONDAY' AS day_name UNION ALL SELECT 'TUESDAY' UNION ALL SELECT 'WEDNESDAY' UNION ALL SELECT 'THURSDAY' UNION ALL SELECT 'FRIDAY') d
WHERE l.title = 'Sector 62 Noida Slot';

-- Availability rules: Connaught Place Slot (MON-FRI 09:00-18:00)
INSERT INTO availability_rules (listing_id, day_of_week, start_time, end_time)
SELECT l.id, d.day_name, '09:00:00', '18:00:00'
FROM listings l
JOIN (SELECT 'MONDAY' AS day_name UNION ALL SELECT 'TUESDAY' UNION ALL SELECT 'WEDNESDAY' UNION ALL SELECT 'THURSDAY' UNION ALL SELECT 'FRIDAY') d
WHERE l.title = 'Connaught Place Slot';

-- Availability rules: Cyber Hub Area Slot (MON-FRI 10:00-20:00)
INSERT INTO availability_rules (listing_id, day_of_week, start_time, end_time)
SELECT l.id, d.day_name, '10:00:00', '20:00:00'
FROM listings l
JOIN (SELECT 'MONDAY' AS day_name UNION ALL SELECT 'TUESDAY' UNION ALL SELECT 'WEDNESDAY' UNION ALL SELECT 'THURSDAY' UNION ALL SELECT 'FRIDAY') d
WHERE l.title = 'Cyber Hub Area Slot';

-- Past bookings (October 2026)
INSERT INTO bookings (listing_id, driver_id, start_time, end_time, total_amount, status, payment_status)
SELECT l.id, u.id, '2026-10-12 10:00:00', '2026-10-12 12:00:00', 100.00, 'COMPLETED', 'PAID'
FROM listings l, users u
WHERE l.title = 'Alpha 1 Residential Slot' AND u.email = 'driver1@urbanpark.demo';

INSERT INTO bookings (listing_id, driver_id, start_time, end_time, total_amount, status, payment_status)
SELECT l.id, u.id, '2026-10-15 09:00:00', '2026-10-15 12:00:00', 180.00, 'COMPLETED', 'PAID'
FROM listings l, users u
WHERE l.title = 'Pari Chowk Covered Spot' AND u.email = 'driver1@urbanpark.demo';

INSERT INTO bookings (listing_id, driver_id, start_time, end_time, total_amount, status, payment_status)
SELECT l.id, u.id, '2026-10-20 14:00:00', '2026-10-20 15:00:00', 50.00, 'COMPLETED', 'PAID'
FROM listings l, users u
WHERE l.title = 'Alpha 1 Residential Slot' AND u.email = 'driver2@urbanpark.demo';

INSERT INTO bookings (listing_id, driver_id, start_time, end_time, total_amount, status, payment_status)
SELECT l.id, u.id, '2026-10-22 11:00:00', '2026-10-22 13:00:00', 160.00, 'CANCELLED', 'UNPAID'
FROM listings l, users u
WHERE l.title = 'Knowledge Park III SUV Slot' AND u.email = 'driver2@urbanpark.demo';
