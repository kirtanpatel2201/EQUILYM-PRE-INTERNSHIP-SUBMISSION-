-- Topic: Indexing & Query Optimization (MySQL 8.4 LTS)
-- Sub-topics: Indexes, composite indexes, EXPLAIN, and pagination
-- Reference: https://dev.mysql.com/doc/refman/8.4/en/optimization.html
-- Duration: 1 Day
--
-- Study notes:
-- - Leftmost prefix rule: an index on (doctor_id, status, scheduled_at) helps queries
--   filtering on (doctor_id), (doctor_id, status), or all three â€” NOT status alone.
-- - Avoid wrapping indexed columns in functions (e.g. WHERE DATE(scheduled_at) = ...)
--   because that prevents index range scans. Use range bounds instead.
-- - For deep pagination, keyset (seek) pagination outperforms large OFFSET scans.

USE caretrack_db;

CREATE TABLE IF NOT EXISTS visit_logs (
  visit_id      BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  doctor_id     BIGINT UNSIGNED NOT NULL,
  patient_email VARCHAR(120)    NOT NULL,
  status        ENUM('BOOKED', 'COMPLETED', 'CANCELLED') NOT NULL DEFAULT 'BOOKED',
  scheduled_at  DATETIME        NOT NULL,
  notes         VARCHAR(255)    NULL,
  PRIMARY KEY (visit_id),
  -- Single-column index for direct email lookups
  KEY idx_visit_patient_email (patient_email),
  -- Composite index following equality-first, range-last ordering
  KEY idx_visit_doctor_status_date (doctor_id, status, scheduled_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 1. EXPLAIN: inspect execution plan (watch type, key, rows, Extra)
EXPLAIN
SELECT visit_id, patient_email, scheduled_at
FROM visit_logs
WHERE doctor_id = 10
  AND status = 'BOOKED'
  AND scheduled_at >= '2026-12-01 00:00:00'
  AND scheduled_at <  '2027-01-01 00:00:00'
ORDER BY scheduled_at ASC
LIMIT 20;

-- 2. Offset pagination (simple for small page numbers, slower when OFFSET is huge)
SELECT visit_id, doctor_id, status, scheduled_at
FROM visit_logs
WHERE status = 'BOOKED'
ORDER BY scheduled_at ASC, visit_id ASC
LIMIT 20 OFFSET 40; -- page 3 (pageSize = 20)

-- 3. Keyset (cursor) pagination (fast at any depth when paired with composite index)
-- Suppose the last row on the previous page had scheduled_at = '2026-12-22 10:30:00', visit_id = 148
SELECT visit_id, doctor_id, status, scheduled_at
FROM visit_logs
WHERE doctor_id = 10
  AND status = 'BOOKED'
  AND (
    scheduled_at > '2026-12-22 10:30:00'
    OR (scheduled_at = '2026-12-22 10:30:00' AND visit_id > 148)
  )
ORDER BY scheduled_at ASC, visit_id ASC
LIMIT 20;

-- 4. Inspect existing indexes on a table
SHOW INDEX FROM visit_logs;

-- 5. Analyze table statistics so the optimizer chooses the best plan
ANALYZE TABLE visit_logs;
