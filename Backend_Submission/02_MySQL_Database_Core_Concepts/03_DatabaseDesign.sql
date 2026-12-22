-- Topic: Database Design (MySQL 8.4 LTS)
-- Sub-topics: Normalization, ER diagrams, and table relationships
-- Reference: https://dev.mysql.com/doc/refman/8.4/en/create-table.html
-- Duration: 1 Day
--
-- Normalization walkthrough (Clinic Billing Example):
-- - Unnormalized (0NF): invoice stores repeating comma-separated services in one column.
-- - 1NF: one atomic value per cell, no repeating groups.
-- - 2NF: remove partial dependencies on composite primary keys.
-- - 3NF: remove transitive dependencies (e.g. store service_name/price in service_catalog,
--        not duplicated on every invoice line).
--
-- ASCII ER Diagram:
--
--   [patients] 1 ----< [invoices] 1 ----< [invoice_items] >---- 1 [service_catalog]
--
--   [students/patients] >----< [tags]  (resolved via junction table patient_tags for M:N)

USE caretrack_db;

-- Reference catalog table (3NF: keeps service name & standard fee in one place)
CREATE TABLE IF NOT EXISTS service_catalog (
  service_id    BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  service_code  VARCHAR(24)     NOT NULL,
  service_name  VARCHAR(100)    NOT NULL,
  standard_fee  DECIMAL(10, 2)  NOT NULL,
  PRIMARY KEY (service_id),
  UNIQUE KEY uq_service_code (service_code),
  CONSTRAINT chk_service_fee CHECK (standard_fee >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- Normalized invoice header
CREATE TABLE IF NOT EXISTS invoices (
  invoice_id    BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  patient_code  VARCHAR(24)     NOT NULL,
  issued_at     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
  payment_state ENUM('UNPAID', 'PAID', 'CANCELLED') NOT NULL DEFAULT 'UNPAID',
  PRIMARY KEY (invoice_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- Normalized invoice line items (stores snapshot unit_price at billing time)
CREATE TABLE IF NOT EXISTS invoice_items (
  item_id       BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  invoice_id    BIGINT UNSIGNED NOT NULL,
  service_id    BIGINT UNSIGNED NOT NULL,
  quantity      INT UNSIGNED    NOT NULL DEFAULT 1,
  unit_price    DECIMAL(10, 2)  NOT NULL,
  PRIMARY KEY (item_id),
  CONSTRAINT chk_item_qty CHECK (quantity > 0),
  CONSTRAINT chk_item_price CHECK (unit_price >= 0),
  CONSTRAINT fk_item_invoice
    FOREIGN KEY (invoice_id) REFERENCES invoices (invoice_id) ON DELETE CASCADE,
  CONSTRAINT fk_item_service
    FOREIGN KEY (service_id) REFERENCES service_catalog (service_id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- Many-to-Many (M:N) example: care_tags assigned to invoices via a junction table
CREATE TABLE IF NOT EXISTS care_tags (
  tag_id        BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  tag_name      VARCHAR(40)     NOT NULL,
  PRIMARY KEY (tag_id),
  UNIQUE KEY uq_tag_name (tag_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS invoice_tags (
  invoice_id    BIGINT UNSIGNED NOT NULL,
  tag_id        BIGINT UNSIGNED NOT NULL,
  PRIMARY KEY (invoice_id, tag_id), -- composite PK prevents duplicate tag links
  CONSTRAINT fk_inv_tags_invoice
    FOREIGN KEY (invoice_id) REFERENCES invoices (invoice_id) ON DELETE CASCADE,
  CONSTRAINT fk_inv_tags_tag
    FOREIGN KEY (tag_id) REFERENCES care_tags (tag_id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
