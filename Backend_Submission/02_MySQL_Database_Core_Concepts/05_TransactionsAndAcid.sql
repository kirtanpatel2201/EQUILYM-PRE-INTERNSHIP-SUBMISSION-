-- Topic: Transactions & ACID (MySQL 8.4 LTS)
-- Sub-topics: COMMIT, ROLLBACK, isolation, concurrency, and locking
-- Reference: https://dev.mysql.com/doc/refman/8.4/en/innodb-transaction-model.html
-- Duration: 1 Day
--
-- ACID recap:
-- - Atomicity:   all statements succeed together (COMMIT) or none take effect (ROLLBACK).
-- - Consistency: constraints and foreign keys stay valid before and after the transaction.
-- - Isolation:   concurrent transactions do not see corrupt intermediate states.
-- - Durability:  committed data survives crashes (InnoDB redo log + doublewrite buffer).
--
-- MySQL InnoDB default isolation level: REPEATABLE READ.

USE caretrack_db;

CREATE TABLE IF NOT EXISTS slot_inventory (
  slot_id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  doctor_id       BIGINT UNSIGNED NOT NULL,
  slot_date       DATE            NOT NULL,
  available_seats INT             NOT NULL,
  PRIMARY KEY (slot_id),
  UNIQUE KEY uq_doctor_slot_date (doctor_id, slot_date),
  CONSTRAINT chk_seats_non_negative CHECK (available_seats >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO slot_inventory (doctor_id, slot_date, available_seats)
VALUES (1, '2026-12-24', 5)
AS new_slot
ON DUPLICATE KEY UPDATE
  available_seats = new_slot.available_seats;

-- Check current session isolation level
SELECT @@transaction_isolation;

-- 1. COMMIT EXAMPLE: reserve one appointment seat atomically
SET TRANSACTION ISOLATION LEVEL REPEATABLE READ;
START TRANSACTION;

-- Pessimistic row lock (FOR UPDATE) prevents double-booking under concurrency
SELECT available_seats
FROM slot_inventory
WHERE doctor_id = 1 AND slot_date = '2026-12-24'
FOR UPDATE;

UPDATE slot_inventory
SET available_seats = available_seats - 1
WHERE doctor_id = 1
  AND slot_date = '2026-12-24'
  AND available_seats > 0;

COMMIT;

-- 2. ROLLBACK & SAVEPOINT EXAMPLE
START TRANSACTION;

UPDATE slot_inventory
SET available_seats = available_seats - 1
WHERE doctor_id = 1 AND slot_date = '2026-12-24';

SAVEPOINT after_seat_hold;

-- Simulate a mistake or failed follow-up step
UPDATE slot_inventory
SET available_seats = 0
WHERE doctor_id = 1 AND slot_date = '2026-12-24';

-- Undo only back to the savepoint, then cancel the whole transaction
ROLLBACK TO SAVEPOINT after_seat_hold;
ROLLBACK;

-- 3. SHARED READ LOCK (MySQL 8.4 syntax: FOR SHARE instead of deprecated LOCK IN SHARE MODE)
START TRANSACTION;
SELECT slot_id, available_seats
FROM slot_inventory
WHERE doctor_id = 1 AND slot_date = '2026-12-24'
FOR SHARE;
COMMIT;
