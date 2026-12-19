-- Inventory Management System Database Schema
-- Generated from Liquibase migrations

-- ============================================
-- USERS TABLE
-- ============================================
CREATE TABLE users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    username VARCHAR(50) NOT NULL UNIQUE,
    email VARCHAR(100) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(100),
    phone_number VARCHAR(20),
    role VARCHAR(20) NOT NULL DEFAULT 'VIEWER' CHECK (role IN ('ADMIN', 'MANAGER', 'STAFF', 'VIEWER')),
    is_active BOOLEAN NOT NULL DEFAULT true,
    is_locked BOOLEAN NOT NULL DEFAULT false,
    failed_login_attempts INT NOT NULL DEFAULT 0,
    last_login_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    version INT NOT NULL DEFAULT 0
);

-- ============================================
-- CATEGORIES TABLE
-- ============================================
CREATE TABLE categories (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(100) NOT NULL UNIQUE,
    description VARCHAR(500),
    icon_name VARCHAR(100),
    sort_order INT NOT NULL DEFAULT 0,
    is_active BOOLEAN NOT NULL DEFAULT true,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    version INT NOT NULL DEFAULT 0
);

-- ============================================
-- ITEMS TABLE
-- ============================================
CREATE TABLE items (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    item_code VARCHAR(50) NOT NULL UNIQUE,
    name VARCHAR(200) NOT NULL,
    description VARCHAR(1000),
    category_id UUID NOT NULL REFERENCES categories(id),
    unit_of_measure VARCHAR(100),
    unit_price DECIMAL(15,4) NOT NULL DEFAULT 0.0000,
    quantity INT NOT NULL DEFAULT 0,
    reorder_level INT NOT NULL DEFAULT 10,
    max_stock_level INT,
    location VARCHAR(100),
    supplier VARCHAR(100),
    manufacturer VARCHAR(100),
    barcode VARCHAR(100),
    serial_number VARCHAR(100),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'LOW_STOCK', 'OUT_OF_STOCK', 'DISCONTINUED', 'PENDING_REORDER')),
    is_active BOOLEAN NOT NULL DEFAULT true,
    is_asset BOOLEAN NOT NULL DEFAULT false,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    version INT NOT NULL DEFAULT 0
);

-- ============================================
-- TRANSACTIONS TABLE
-- ============================================
CREATE TABLE transactions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    item_id UUID NOT NULL REFERENCES items(id),
    transaction_type VARCHAR(30) NOT NULL CHECK (transaction_type IN (
        'RECEIPT', 'ISSUE', 'ADJUSTMENT_INCREASE', 'ADJUSTMENT_DECREASE',
        'TRANSFER_IN', 'TRANSFER_OUT', 'RETURN', 'DAMAGE', 'INITIAL_STOCK'
    )),
    quantity INT NOT NULL CHECK (quantity > 0),
    unit_cost DECIMAL(15,4),
    total_cost DECIMAL(15,4),
    reference_number VARCHAR(200),
    notes VARCHAR(500),
    source_location VARCHAR(100),
    destination_location VARCHAR(100),
    transaction_date TIMESTAMP NOT NULL,
    performed_by_id UUID NOT NULL REFERENCES users(id),
    performed_by_name VARCHAR(100) NOT NULL,
    approved_by_id UUID REFERENCES users(id),
    approved_by_name VARCHAR(100),
    approved_at TIMESTAMP,
    is_approved BOOLEAN NOT NULL DEFAULT false,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    version INT NOT NULL DEFAULT 0
);

-- ============================================
-- INDEXES
-- ============================================
-- Items indexes
CREATE INDEX idx_items_category_id ON items(category_id);
CREATE INDEX idx_items_status ON items(status);
CREATE INDEX idx_items_is_active ON items(is_active);
CREATE INDEX idx_items_item_code ON items(item_code);
CREATE INDEX idx_items_barcode ON items(barcode);
CREATE INDEX idx_items_low_stock ON items(quantity, reorder_level) WHERE is_active = true;

-- Transactions indexes
CREATE INDEX idx_transactions_item_id ON transactions(item_id);
CREATE INDEX idx_transactions_transaction_date ON transactions(transaction_date);
CREATE INDEX idx_transactions_transaction_type ON transactions(transaction_type);
CREATE INDEX idx_transactions_performed_by_id ON transactions(performed_by_id);
CREATE INDEX idx_transactions_item_date ON transactions(item_id, transaction_date);

-- Users indexes
CREATE INDEX idx_users_username ON users(username);
CREATE INDEX idx_users_email ON users(email);
CREATE INDEX idx_users_is_active ON users(is_active);

-- ============================================
-- VIEWS FOR REPORTING
-- ============================================

-- Low stock items view
CREATE VIEW v_low_stock_items AS
SELECT
    i.id,
    i.item_code,
    i.name,
    i.category_id,
    c.name AS category_name,
    i.quantity,
    i.reorder_level,
    i.unit_price,
    (i.unit_price * i.quantity) AS total_value,
    i.location,
    i.supplier
FROM items i
JOIN categories c ON i.category_id = c.id
WHERE i.is_active = true
    AND i.quantity <= i.reorder_level
    AND i.reorder_level > 0;

-- Inventory summary view
CREATE VIEW v_inventory_summary AS
SELECT
    COUNT(*) AS total_items,
    COUNT(*) FILTER (WHERE is_active = true) AS active_items,
    COUNT(*) FILTER (WHERE quantity = 0) AS out_of_stock_items,
    COUNT(*) FILTER (WHERE quantity <= reorder_level AND reorder_level > 0) AS low_stock_items,
    SUM(unit_price * quantity) FILTER (WHERE is_active = true) AS total_inventory_value,
    SUM(unit_price * quantity) FILTER (WHERE is_active = true AND is_asset = true) AS total_asset_value
FROM items;

-- Transaction summary by type
CREATE VIEW v_transaction_summary_by_type AS
SELECT
    transaction_type,
    COUNT(*) AS transaction_count,
    SUM(quantity) AS total_quantity,
    SUM(total_cost) AS total_value
FROM transactions
WHERE is_approved = true
GROUP BY transaction_type
ORDER BY transaction_count DESC;

-- ============================================
-- TRIGGERS FOR AUDITING
-- ============================================

-- Auto-update updated_at timestamp
CREATE OR REPLACE FUNCTION update_updated_at_column()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = CURRENT_TIMESTAMP;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER update_users_updated_at BEFORE UPDATE ON users
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER update_categories_updated_at BEFORE UPDATE ON categories
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER update_items_updated_at BEFORE UPDATE ON items
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER update_transactions_updated_at BEFORE UPDATE ON transactions
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

-- ============================================
-- SAMPLE DATA
-- ============================================

-- Default categories
INSERT INTO categories (id, name, description, sort_order, is_active, created_by, updated_by) VALUES
    ('a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a11', 'Electronics', 'Electronic devices and components', 1, true, 'system', 'system'),
    ('a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a12', 'Office Supplies', 'General office supplies and stationery', 2, true, 'system', 'system'),
    ('a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a13', 'Furniture', 'Office furniture and fixtures', 3, true, 'system', 'system'),
    ('a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a14', 'Safety Equipment', 'Personal protective equipment and safety gear', 4, true, 'system', 'system')
ON CONFLICT (name) DO NOTHING;

-- Default admin user (password: admin123, BCrypt hashed)
INSERT INTO users (id, username, email, password_hash, full_name, role, is_active, created_by, updated_by) VALUES
    ('b0eebc99-9c0b-4ef8-bb6d-6bb9bd380b11', 'admin', 'admin@inventory.local',
     '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVEFDa',
     'System Administrator', 'ADMIN', true, 'system', 'system')
ON CONFLICT (username) DO NOTHING;