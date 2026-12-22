-- Topic: MySQL Assignment
-- Description: Design Patient, Doctor and Appointment tables; practice SQL queries
-- Reference: https://dev.mysql.com/doc/refman/8.4/en/tutorial.html
-- Duration: 1 Day

CREATE DATABASE IF NOT EXISTS caretrack_db
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_0900_ai_ci;

USE caretrack_db;

-- 1. PATIENT TABLE
CREATE TABLE IF NOT EXISTS patients (
  patient_id     BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  full_name      VARCHAR(100)    NOT NULL,
  email          VARCHAR(120)    NOT NULL,
  phone          VARCHAR(20)     NOT NULL,
  date_of_birth  DATE            NOT NULL,
  blood_group    VARCHAR(5)      NULL,
  created_at     TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (patient_id),
  UNIQUE KEY uq_patients_email (email),
  KEY idx_patients_name (full_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 2. DOCTOR TABLE
CREATE TABLE IF NOT EXISTS doctors (
  doctor_id        BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  full_name        VARCHAR(100)    NOT NULL,
  specialization   VARCHAR(80)     NOT NULL,
  email            VARCHAR(120)    NOT NULL,
  consultation_fee DECIMAL(10, 2)  NOT NULL,
  is_available     TINYINT(1)      NOT NULL DEFAULT 1,
  created_at       TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (doctor_id),
  UNIQUE KEY uq_doctors_email (email),
  KEY idx_doctors_specialization (specialization),
  CONSTRAINT chk_doc_fee CHECK (consultation_fee >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 3. APPOINTMENT TABLE (connects patients and doctors)
CREATE TABLE IF NOT EXISTS appointments (
  appointment_id   BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  patient_id       BIGINT UNSIGNED NOT NULL,
  doctor_id        BIGINT UNSIGNED NOT NULL,
  scheduled_at     DATETIME        NOT NULL,
  reason           VARCHAR(255)    NOT NULL,
  status           ENUM('SCHEDULED', 'COMPLETED', 'CANCELLED') NOT NULL DEFAULT 'SCHEDULED',
  created_at       TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (appointment_id),
  -- Prevent double-booking the exact same doctor at the exact same timestamp
  UNIQUE KEY uq_doctor_timeslot (doctor_id, scheduled_at),
  KEY idx_appt_patient_date (patient_id, scheduled_at),
  KEY idx_appt_status_date (status, scheduled_at),
  CONSTRAINT fk_appt_patient
    FOREIGN KEY (patient_id) REFERENCES patients (patient_id)
    ON UPDATE CASCADE ON DELETE RESTRICT,
  CONSTRAINT fk_appt_doctor
    FOREIGN KEY (doctor_id) REFERENCES doctors (doctor_id)
    ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 4. SAMPLE SEED DATA
INSERT INTO patients (full_name, email, phone, date_of_birth, blood_group)
VALUES
  ('Aarav Patel', 'aarav.patel@example.com', '9876543210', '1999-04-12', 'O+'),
  ('Diya Mehta', 'diya.mehta@example.com', '9876543211', '2001-09-25', 'A+'),
  ('Kabir Rao', 'kabir.rao@example.com', '9876543212', '1995-01-18', 'B+')
AS new_patient
ON DUPLICATE KEY UPDATE
  phone = new_patient.phone;

INSERT INTO doctors (full_name, specialization, email, consultation_fee, is_available)
VALUES
  ('Dr. Meera Desai', 'Cardiology', 'meera.desai@example.com', 900.00, 1),
  ('Dr. Rohan Kulkarni', 'Orthopedics', 'rohan.kulkarni@example.com', 700.00, 1),
  ('Dr. Ananya Nair', 'Dermatology', 'ananya.nair@example.com', 600.00, 1)
AS new_doctor
ON DUPLICATE KEY UPDATE
  consultation_fee = new_doctor.consultation_fee;

-- Insert appointments using subqueries so IDs stay accurate regardless of auto_increment offsets
INSERT INTO appointments (patient_id, doctor_id, scheduled_at, reason, status)
SELECT p.patient_id, d.doctor_id, '2026-12-23 10:00:00', 'Routine heart checkup', 'SCHEDULED'
FROM patients AS p
CROSS JOIN doctors AS d
WHERE p.email = 'aarav.patel@example.com'
  AND d.email = 'meera.desai@example.com'
ON DUPLICATE KEY UPDATE reason = reason;

INSERT INTO appointments (patient_id, doctor_id, scheduled_at, reason, status)
SELECT p.patient_id, d.doctor_id, '2026-12-24 11:30:00', 'Knee pain follow-up', 'COMPLETED'
FROM patients AS p
CROSS JOIN doctors AS d
WHERE p.email = 'diya.mehta@example.com'
  AND d.email = 'rohan.kulkarni@example.com'
ON DUPLICATE KEY UPDATE reason = reason;

-- 5. PRACTICE QUERIES
-- Q1: Full upcoming appointment schedule (JOIN across all 3 tables)
SELECT
  a.appointment_id,
  p.full_name      AS patient_name,
  d.full_name      AS doctor_name,
  d.specialization,
  a.scheduled_at,
  a.status
FROM appointments AS a
INNER JOIN patients AS p ON p.patient_id = a.patient_id
INNER JOIN doctors  AS d ON d.doctor_id  = a.doctor_id
WHERE a.status = 'SCHEDULED'
ORDER BY a.scheduled_at ASC;

-- Q2: Number of appointments and completed revenue per doctor
SELECT
  d.doctor_id,
  d.full_name,
  COUNT(a.appointment_id) AS total_appointments,
  SUM(CASE WHEN a.status = 'COMPLETED' THEN d.consultation_fee ELSE 0 END) AS completed_revenue
FROM doctors AS d
LEFT JOIN appointments AS a ON a.doctor_id = d.doctor_id
GROUP BY d.doctor_id, d.full_name
ORDER BY total_appointments DESC;

-- Q3: Patients with no appointments yet (LEFT JOIN anti-join pattern)
SELECT p.patient_id, p.full_name, p.email
FROM patients AS p
LEFT JOIN appointments AS a ON a.patient_id = p.patient_id
WHERE a.appointment_id IS NULL;

-- Q4: Mark a scheduled appointment as COMPLETED
UPDATE appointments
SET status = 'COMPLETED'
WHERE status = 'SCHEDULED'
  AND scheduled_at = '2026-12-23 10:00:00';
