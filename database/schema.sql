-- =====================================================
-- RETECH REPAIR MANAGEMENT SYSTEM
-- DATABASE SCHEMA
-- =====================================================

CREATE DATABASE IF NOT EXISTS retech_db
CHARACTER SET utf8mb4
COLLATE utf8mb4_unicode_ci;

USE retech_db;


-- =====================================================
-- 1. USERS TABLE
-- =====================================================

CREATE TABLE IF NOT EXISTS users (
    user_id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_users_username UNIQUE (username)
) ENGINE=InnoDB;


-- =====================================================
-- 2. CUSTOMERS TABLE
-- =====================================================

CREATE TABLE IF NOT EXISTS customers (
    customer_id INT AUTO_INCREMENT PRIMARY KEY,
    customer_code VARCHAR(20) NOT NULL,
    full_name VARCHAR(100) NOT NULL,
    email VARCHAR(100),
    phone VARCHAR(20) NOT NULL,
    address VARCHAR(255),

    CONSTRAINT uq_customer_code UNIQUE (customer_code)
) ENGINE=InnoDB;


-- =====================================================
-- 3. SPARE PARTS TABLE
-- =====================================================

CREATE TABLE IF NOT EXISTS spare_parts (
    part_id INT AUTO_INCREMENT PRIMARY KEY,
    part_code VARCHAR(20) NOT NULL,
    part_name VARCHAR(100) NOT NULL,
    category VARCHAR(50),
    compatible_device VARCHAR(100),
    unit_price DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    stock_quantity INT NOT NULL DEFAULT 0,
    reorder_level INT NOT NULL DEFAULT 0,

    CONSTRAINT uq_part_code UNIQUE (part_code),

    CONSTRAINT chk_part_price
        CHECK (unit_price >= 0),

    CONSTRAINT chk_part_stock
        CHECK (stock_quantity >= 0),

    CONSTRAINT chk_reorder_level
        CHECK (reorder_level >= 0)
) ENGINE=InnoDB;


-- =====================================================
-- 4. REPAIRS TABLE
-- =====================================================

CREATE TABLE IF NOT EXISTS repairs (
    repair_id INT AUTO_INCREMENT PRIMARY KEY,
    repair_code VARCHAR(20) NOT NULL,
    customer_id INT NOT NULL,
    device_type VARCHAR(50) NOT NULL,
    brand VARCHAR(50) NOT NULL,
    model VARCHAR(100) NOT NULL,
    serial_number VARCHAR(100),
    reported_fault TEXT NOT NULL,
    diagnosis TEXT,
    technician VARCHAR(100),
    technician_notes TEXT,
    received_date DATE NOT NULL,
    estimated_completion_date DATE NOT NULL,
    service_charge DECIMAL(10,2) NOT NULL DEFAULT 0.00,

    status ENUM(
        'Received',
        'Diagnosing',
        'In Progress',
        'Ready for Collection',
        'Collected',
        'Cancelled'
    ) NOT NULL DEFAULT 'Received',

    CONSTRAINT uq_repair_code UNIQUE (repair_code),

    CONSTRAINT fk_repair_customer
        FOREIGN KEY (customer_id)
        REFERENCES customers(customer_id)
        ON UPDATE CASCADE
        ON DELETE RESTRICT,

    CONSTRAINT chk_service_charge
        CHECK (service_charge >= 0),

    INDEX idx_repair_customer (customer_id),
    INDEX idx_repair_status (status),
    INDEX idx_repair_received_date (received_date)
) ENGINE=InnoDB;


-- =====================================================
-- 5. REPAIR PART ALLOCATIONS TABLE
-- =====================================================

CREATE TABLE IF NOT EXISTS repair_part_allocations (
    allocation_id INT AUTO_INCREMENT PRIMARY KEY,
    repair_id INT NOT NULL,
    part_id INT NOT NULL,
    quantity INT NOT NULL,
    recorded_unit_price DECIMAL(10,2) NOT NULL,
    line_total DECIMAL(10,2) NOT NULL,
    stock_restored BOOLEAN NOT NULL DEFAULT FALSE,

    CONSTRAINT fk_allocation_repair
        FOREIGN KEY (repair_id)
        REFERENCES repairs(repair_id)
        ON UPDATE CASCADE
        ON DELETE RESTRICT,

    CONSTRAINT fk_allocation_part
        FOREIGN KEY (part_id)
        REFERENCES spare_parts(part_id)
        ON UPDATE CASCADE
        ON DELETE RESTRICT,

    CONSTRAINT chk_allocation_quantity
        CHECK (quantity > 0),

    CONSTRAINT chk_allocation_price
        CHECK (recorded_unit_price >= 0),

    CONSTRAINT chk_allocation_total
        CHECK (line_total >= 0),

    INDEX idx_allocation_repair (repair_id),
    INDEX idx_allocation_part (part_id)
) ENGINE=InnoDB;


-- =====================================================
-- 6. INVOICES TABLE
-- =====================================================

CREATE TABLE IF NOT EXISTS invoices (
    invoice_id INT AUTO_INCREMENT PRIMARY KEY,
    invoice_code VARCHAR(30) NOT NULL,
    repair_id INT NOT NULL,
    parts_total DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    service_charge DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    grand_total DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    invoice_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_invoice_code UNIQUE (invoice_code),
    CONSTRAINT uq_invoice_repair UNIQUE (repair_id),

    CONSTRAINT fk_invoice_repair
        FOREIGN KEY (repair_id)
        REFERENCES repairs(repair_id)
        ON UPDATE CASCADE
        ON DELETE RESTRICT,

    CONSTRAINT chk_invoice_parts
        CHECK (parts_total >= 0),

    CONSTRAINT chk_invoice_service
        CHECK (service_charge >= 0),

    CONSTRAINT chk_invoice_total
        CHECK (grand_total >= 0)
) ENGINE=InnoDB;


-- =====================================================
-- 7. PAYMENTS TABLE
-- =====================================================

CREATE TABLE IF NOT EXISTS payments (
    payment_id INT AUTO_INCREMENT PRIMARY KEY,
    invoice_id INT NOT NULL,
    amount_paid DECIMAL(10,2) NOT NULL,
    payment_method ENUM('Cash', 'Card') NOT NULL,
    change_amount DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    payment_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_payment_invoice UNIQUE (invoice_id),

    CONSTRAINT fk_payment_invoice
        FOREIGN KEY (invoice_id)
        REFERENCES invoices(invoice_id)
        ON UPDATE CASCADE
        ON DELETE RESTRICT,

    CONSTRAINT chk_payment_amount
        CHECK (amount_paid > 0),

    CONSTRAINT chk_payment_change
        CHECK (change_amount >= 0)
) ENGINE=InnoDB;


-- =====================================================
-- DATABASE VERIFICATION
-- =====================================================

SHOW TABLES;

DESCRIBE users;
DESCRIBE customers;
DESCRIBE spare_parts;
DESCRIBE repairs;
DESCRIBE repair_part_allocations;
DESCRIBE invoices;
DESCRIBE payments;

-- =====================================================
-- END OF DATABASE SCHEMA
-- =====================================================