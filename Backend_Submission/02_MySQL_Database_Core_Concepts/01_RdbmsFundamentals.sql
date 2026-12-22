-- Topic: RDBMS Fundamentals (MySQL 8.4 LTS)
-- Sub-topics: MySQL architecture, tables, primary & foreign keys, relationships, constraints
-- Reference: https://dev.mysql.com/doc/refman/8.4/en/tutorial.html
-- Duration: 2 Days
--
-- Quick notes on MySQL 8.4 architecture:
-- - Client Layer: connectors/CLI send SQL statements over TCP/socket.
-- - Server Layer: Connection Manager -> Parser -> Optimizer -> Query Executor.
-- - Storage Engine Layer: InnoDB (default) provides ACID transactions, row-level locking,
--   and foreign key enforcement.

CREATE DATABASE IF NOT EXISTS caretrack_db
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_0900_ai_ci;

USE caretrack_db;

-- Parent table: departments (1 department -> many doctors)
CREATE TABLE IF NOT EXISTS departments (
  department_id   BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  code            VARCHAR(16)     NOT NULL,
  department_name VARCHAR(80)     NOT NULL,
  floor_number    TINYINT         NOT NULL,
  created_at      TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (department_id),
  UNIQUE KEY uq_departments_code (code),
  CONSTRAINT chk_departments_floor CHECK (floor_number BETWEEN 0 AND 20)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- Child table referencing departments via FOREIGN KEY (many doctors -> 1 department)
CREATE TABLE IF NOT EXISTS doctors_ref (
  doctor_id       BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  department_id   BIGINT UNSIGNED NOT NULL,
  full_name       VARCHAR(100)    NOT NULL,
  email           VARCHAR(120)    NOT NULL,
  consultation_fee DECIMAL(10, 2) NOT NULL DEFAULT 500.00,
  is_active       TINYINT(1)      NOT NULL DEFAULT 1,
  PRIMARY KEY (doctor_id),
  UNIQUE KEY uq_doctors_ref_email (email),
  CONSTRAINT chk_doctors_fee CHECK (consultation_fee >= 0),
  CONSTRAINT fk_doctors_department
    FOREIGN KEY (department_id)
    REFERENCES departments (department_id)
    ON UPDATE CASCADE
    ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- One-to-One example: each doctor has at most one unique license profile
CREATE TABLE IF NOT EXISTS doctor_licenses (
  license_id      BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  doctor_id       BIGINT UNSIGNED NOT NULL,
  license_number  VARCHAR(40)     NOT NULL,
  issued_date     DATE            NOT NULL,
  expiry_date     DATE            NOT NULL,
  PRIMARY KEY (license_id),
  UNIQUE KEY uq_license_doctor (doctor_id), -- enforces 1:1 relationship
  UNIQUE KEY uq_license_number (license_number),
  CONSTRAINT chk_license_dates CHECK (expiry_date > issued_date),
  CONSTRAINT fk_license_doctor
    FOREIGN KEY (doctor_id)
    REFERENCES doctors_ref (doctor_id)
    ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- Inspect table metadata and storage engine
SHOW TABLES;
SHOW CREATE TABLE doctors_ref;
