ALTER TABLE bookings
    ADD COLUMN checkin_code VARCHAR(6) NULL,
    ADD COLUMN checkin_attempts INT NOT NULL DEFAULT 0;

UPDATE bookings
SET checkin_code = LPAD(FLOOR(RAND() * 1000000), 6, '0')
WHERE status = 'CONFIRMED'
  AND payment_status = 'PAID'
  AND checkin_code IS NULL;
