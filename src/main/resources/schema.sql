CREATE TABLE IF NOT EXISTS users (
    id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(64) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(120),
    phone VARCHAR(32),
    date_of_birth DATE,
    address VARCHAR(255),
    company VARCHAR(120) DEFAULT 'RepKhata Gym',
    position VARCHAR(80) DEFAULT 'Manager',
    avatar_path VARCHAR(255),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS trainers (
    id INT AUTO_INCREMENT PRIMARY KEY,
    trainer_code VARCHAR(32) NOT NULL UNIQUE,
    name VARCHAR(120) NOT NULL,
    gender VARCHAR(20) NOT NULL,
    email VARCHAR(120),
    phone VARCHAR(32) NOT NULL,
    date_of_birth DATE,
    specialty VARCHAR(120),
    shift VARCHAR(40) NOT NULL,
    joining_date DATE NOT NULL,
    monthly_fee DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    status VARCHAR(20) NOT NULL DEFAULT 'Active',
    photo_path VARCHAR(255),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS plans (
    plan_id VARCHAR(32) PRIMARY KEY,
    name VARCHAR(40) NOT NULL,
    duration_days INT NOT NULL,
    months INT NOT NULL,
    price DECIMAL(10, 2) NOT NULL
);

CREATE TABLE IF NOT EXISTS members (
    id INT AUTO_INCREMENT PRIMARY KEY,
    member_code VARCHAR(32) NOT NULL UNIQUE,
    name VARCHAR(120) NOT NULL,
    gender VARCHAR(20) NOT NULL,
    date_of_birth DATE,
    phone VARCHAR(32) NOT NULL,
    blood_group VARCHAR(10),
    height VARCHAR(20),
    weight VARCHAR(20),
    shift VARCHAR(40) NOT NULL,
    joining_date DATE NOT NULL,
    plan_id VARCHAR(32) NULL,
    trainer_id INT NULL,
    expiry_date DATE NULL,
    photo_path VARCHAR(255),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_members_plan FOREIGN KEY (plan_id) REFERENCES plans(plan_id) ON DELETE SET NULL,
    CONSTRAINT fk_members_trainer FOREIGN KEY (trainer_id) REFERENCES trainers(id) ON DELETE SET NULL
);

CREATE TABLE IF NOT EXISTS payments (
    id INT AUTO_INCREMENT PRIMARY KEY,
    member_id INT NOT NULL,
    plan_id VARCHAR(32) NOT NULL,
    trainer_id INT NULL,
    plan_price DECIMAL(10, 2) NOT NULL,
    trainer_fee_total DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    vat_percent DECIMAL(5, 2) NOT NULL DEFAULT 0.00,
    vat_amount DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    total_due DECIMAL(10, 2) NOT NULL,
    amount_paid DECIMAL(10, 2) NOT NULL,
    payment_method VARCHAR(30) NOT NULL,
    transaction_ref VARCHAR(64),
    card_last4 VARCHAR(4),
    payment_date DATE NOT NULL,
    new_expiry_date DATE NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_payments_member FOREIGN KEY (member_id) REFERENCES members(id) ON DELETE CASCADE,
    CONSTRAINT fk_payments_plan FOREIGN KEY (plan_id) REFERENCES plans(plan_id),
    CONSTRAINT fk_payments_trainer FOREIGN KEY (trainer_id) REFERENCES trainers(id) ON DELETE SET NULL
);

CREATE TABLE IF NOT EXISTS settings (
    id INT PRIMARY KEY DEFAULT 1,
    company_name VARCHAR(120) NOT NULL DEFAULT 'RepKhata Gym',
    company_phone VARCHAR(32) DEFAULT '',
    company_address VARCHAR(255) DEFAULT '',
    company_logo_path VARCHAR(255),
    vat_percent DECIMAL(5, 2) NOT NULL DEFAULT 0.00,
    currency VARCHAR(16) NOT NULL DEFAULT 'BDT'
);

INSERT IGNORE INTO plans (plan_id, name, duration_days, months, price) VALUES
    ('MONTHLY-30', 'Monthly', 30, 1, 1500.00),
    ('QUARTERLY-90', 'Quarterly', 90, 3, 4000.00),
    ('HALF-YEARLY-180', 'Half-Yearly', 180, 6, 7500.00),
    ('YEARLY-365', 'Yearly', 365, 12, 14000.00);

INSERT IGNORE INTO settings (id, company_name, vat_percent, currency) VALUES
    (1, 'RepKhata Gym', 0.00, 'BDT');
