-- Topic: SQL Fundamentals (MySQL 8.4 LTS)
-- Sub-topics: SELECT, INSERT, UPDATE, DELETE, JOIN, GROUP BY, HAVING, subqueries
-- Reference: https://dev.mysql.com/doc/refman/8.4/en/sql-statements.html
-- Duration: 2 Days
--
-- Note: Assumes the tables from 06_MysqlAssignment.sql (patients, doctors, appointments)
-- or the same schema columns exist in caretrack_db.

USE caretrack_db;

-- 1. INSERT (single and multi-row inserts)
INSERT INTO departments (code, department_name, floor_number)
VALUES
  ('CARD', 'Cardiology', 3),
  ('NEUR', 'Neurology', 4),
  ('ORTH', 'Orthopedics', 2)
AS new_dept
ON DUPLICATE KEY UPDATE
  department_name = new_dept.department_name,
  floor_number = new_dept.floor_number;

-- 2. SELECT with filtering, pattern matching, sorting, and LIMIT/OFFSET
SELECT
  doctor_id,
  full_name,
  email,
  consultation_fee
FROM doctors_ref
WHERE is_active = 1
  AND consultation_fee BETWEEN 400.00 AND 1500.00
  AND full_name LIKE 'Dr.%'
ORDER BY consultation_fee DESC, full_name ASC
LIMIT 10 OFFSET 0;

-- 3. UPDATE (always include a WHERE clause to avoid modifying every row)
UPDATE doctors_ref
SET consultation_fee = consultation_fee + 100.00
WHERE email = 'meera.desai@caretrack.local'
  AND is_active = 1;

-- 4. DELETE (targeted deletion with safe predicate)
DELETE FROM doctor_licenses
WHERE expiry_date < '2020-01-01';

-- 5. INNER JOIN & LEFT JOIN
-- INNER JOIN: only doctors that have matching departments
SELECT
  d.doctor_id,
  d.full_name,
  dep.department_name,
  l.license_number
FROM doctors_ref AS d
INNER JOIN departments AS dep
  ON dep.department_id = d.department_id
LEFT JOIN doctor_licenses AS l
  ON l.doctor_id = d.doctor_id;

-- 6. GROUP BY & HAVING (ONLY_FULL_GROUP_BY compliant)
SELECT
  dep.department_name,
  COUNT(d.doctor_id)       AS total_doctors,
  AVG(d.consultation_fee)  AS avg_fee
FROM departments AS dep
LEFT JOIN doctors_ref AS d
  ON d.department_id = dep.department_id
GROUP BY dep.department_id, dep.department_name
HAVING COUNT(d.doctor_id) >= 1
ORDER BY avg_fee DESC;

-- 7. SUBQUERY (scalar subquery + EXISTS)
-- Doctors whose fee is above the clinic average
SELECT
  d.full_name,
  d.consultation_fee
FROM doctors_ref AS d
WHERE d.consultation_fee > (
  SELECT AVG(consultation_fee) FROM doctors_ref
);

-- Departments that have at least one active doctor (correlated EXISTS)
SELECT dep.code, dep.department_name
FROM departments AS dep
WHERE EXISTS (
  SELECT 1
  FROM doctors_ref AS d
  WHERE d.department_id = dep.department_id
    AND d.is_active = 1
);
