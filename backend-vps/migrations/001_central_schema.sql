-- ============================================================================
-- MUSCLE TONIK CENTRALIZED PRODUCTION SCHEMA (VERSIONED MIGRATION 001)
-- Safe & Idempotent: Uses CREATE TABLE IF NOT EXISTS so existing production
-- tables, IDs, customer accounts, and order history are NEVER destroyed.
-- PostgreSQL 15+ (adaptable to MySQL 8+ with standard types).
-- ============================================================================

BEGIN;

CREATE TABLE IF NOT EXISTS schema_migrations (
    version VARCHAR(32) PRIMARY KEY,
    applied_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 1. CENTRAL USERS & RBAC IDENTITY
CREATE TABLE IF NOT EXISTS users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    full_name VARCHAR(150) NOT NULL,
    email VARCHAR(255) UNIQUE NOT NULL,
    phone VARCHAR(25) UNIQUE,
    password_hash TEXT NOT NULL,
    role VARCHAR(40) NOT NULL DEFAULT 'CUSTOMER'
        CHECK (role IN (
            'CUSTOMER', 'SUPER_ADMIN', 'PRODUCT_MANAGER',
            'ORDER_MANAGER', 'CUSTOMER_SUPPORT', 'INVENTORY_MANAGER', 'MARKETING_MANAGER'
        )),
    permissions JSONB NOT NULL DEFAULT '[]'::jsonb,
    member_id VARCHAR(40) UNIQUE,
    tier VARCHAR(40) NOT NULL DEFAULT 'Member',
    reward_points INTEGER NOT NULL DEFAULT 0 CHECK (reward_points >= 0),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    failed_login_attempts INTEGER NOT NULL DEFAULT 0,
    locked_until TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS user_addresses (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    full_name VARCHAR(150) NOT NULL,
    phone VARCHAR(25) NOT NULL,
    address_line TEXT NOT NULL,
    city VARCHAR(100) NOT NULL,
    state VARCHAR(100) NOT NULL,
    pincode VARCHAR(10) NOT NULL,
    is_default BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS refresh_tokens (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash VARCHAR(128) UNIQUE NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    revoked_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS otp_verifications (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    phone VARCHAR(25) NOT NULL,
    otp_hash VARCHAR(128) NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    consumed BOOLEAN NOT NULL DEFAULT FALSE,
    attempts INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS membership_passes (
    user_id UUID PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    opaque_token VARCHAR(128) UNIQUE NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'Active',
    rotated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 2. CENTRAL CATALOG, BRANDS, CATEGORIES, VARIANTS, IMAGES & INVENTORY
CREATE TABLE IF NOT EXISTS brands (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(120) UNIQUE NOT NULL,
    slug VARCHAR(120) UNIQUE NOT NULL,
    logo_url TEXT,
    is_active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS categories (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    slug VARCHAR(80) UNIQUE NOT NULL,
    name VARCHAR(120) NOT NULL,
    image_url TEXT,
    sort_order INTEGER NOT NULL DEFAULT 0,
    is_visible BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS products (
    id VARCHAR(80) PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    brand VARCHAR(120) NOT NULL,
    category_slug VARCHAR(80) NOT NULL,
    price_inr INTEGER NOT NULL CHECK (price_inr > 0),
    mrp_inr INTEGER NOT NULL CHECK (mrp_inr >= price_inr),
    stock_quantity INTEGER NOT NULL DEFAULT 0 CHECK (stock_quantity >= 0),
    weight_label VARCHAR(80) NOT NULL DEFAULT '',
    image_url TEXT,
    gallery_urls JSONB NOT NULL DEFAULT '[]'::jsonb,
    description TEXT NOT NULL DEFAULT '',
    benefits JSONB NOT NULL DEFAULT '[]'::jsonb,
    ingredients TEXT,
    nutrition_info TEXT,
    how_to_use TEXT,
    flavor_options JSONB NOT NULL DEFAULT '[]'::jsonb,
    size_options JSONB NOT NULL DEFAULT '[]'::jsonb,
    is_launching_offer BOOLEAN NOT NULL DEFAULT FALSE,
    is_trending BOOLEAN NOT NULL DEFAULT FALSE,
    is_new BOOLEAN NOT NULL DEFAULT FALSE,
    is_archived BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS product_reviews (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    product_id VARCHAR(80) NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    rating SMALLINT NOT NULL CHECK (rating BETWEEN 1 AND 5),
    comment TEXT NOT NULL DEFAULT '',
    verified_purchase BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS inventory_movements (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    product_id VARCHAR(80) NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    delta INTEGER NOT NULL,
    resulting_stock INTEGER NOT NULL CHECK (resulting_stock >= 0),
    reason VARCHAR(200) NOT NULL,
    actor_user_id UUID REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 3. CART, WISHLISTS & COUPONS
CREATE TABLE IF NOT EXISTS carts (
    user_id UUID PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS cart_items (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    product_id VARCHAR(80) NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    variant VARCHAR(120) NOT NULL DEFAULT 'Default',
    quantity INTEGER NOT NULL CHECK (quantity > 0),
    UNIQUE (user_id, product_id, variant)
);

CREATE TABLE IF NOT EXISTS wishlists (
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    product_id VARCHAR(80) NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (user_id, product_id)
);

CREATE TABLE IF NOT EXISTS coupons (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code VARCHAR(40) UNIQUE NOT NULL,
    discount_type VARCHAR(20) NOT NULL CHECK (discount_type IN ('PERCENT', 'FLAT')),
    discount_value INTEGER NOT NULL CHECK (discount_value > 0),
    min_order_inr INTEGER NOT NULL DEFAULT 0 CHECK (min_order_inr >= 0),
    usage_limit INTEGER,
    used_count INTEGER NOT NULL DEFAULT 0 CHECK (used_count >= 0),
    eligible_categories JSONB NOT NULL DEFAULT '[]'::jsonb,
    expires_at TIMESTAMPTZ,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 4. CENTRAL ORDERS, ITEMS, PAYMENTS & SHIPPING
CREATE TABLE IF NOT EXISTS orders (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    order_number VARCHAR(40) UNIQUE NOT NULL,
    idempotency_key VARCHAR(128) UNIQUE NOT NULL,
    user_id UUID REFERENCES users(id),
    customer_name VARCHAR(150) NOT NULL,
    customer_phone VARCHAR(25) NOT NULL,
    customer_email VARCHAR(255) NOT NULL DEFAULT '',
    delivery_address TEXT NOT NULL,
    city VARCHAR(100) NOT NULL,
    state VARCHAR(100) NOT NULL,
    pincode VARCHAR(10) NOT NULL,
    payment_method VARCHAR(60) NOT NULL,
    payment_status VARCHAR(30) NOT NULL DEFAULT 'PENDING'
        CHECK (payment_status IN ('PENDING', 'PAID', 'FAILED', 'REFUNDED', 'COD_DUE')),
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING'
        CHECK (status IN ('PENDING', 'CONFIRMED', 'PROCESSING', 'SHIPPED', 'DELIVERED', 'CANCELLED', 'REFUNDED')),
    subtotal_inr INTEGER NOT NULL CHECK (subtotal_inr >= 0),
    discount_inr INTEGER NOT NULL DEFAULT 0 CHECK (discount_inr >= 0),
    shipping_inr INTEGER NOT NULL DEFAULT 0 CHECK (shipping_inr >= 0),
    total_inr INTEGER NOT NULL CHECK (total_inr >= 0),
    coupon_code VARCHAR(40),
    courier_name VARCHAR(120) NOT NULL DEFAULT '',
    tracking_number VARCHAR(120) NOT NULL DEFAULT '',
    courier_note TEXT NOT NULL DEFAULT '',
    estimated_delivery VARCHAR(80) NOT NULL DEFAULT '',
    gateway_order_id VARCHAR(120),
    gateway_payment_id VARCHAR(120),
    source_platform VARCHAR(20) NOT NULL DEFAULT 'android',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS order_items (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    order_id UUID NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    product_id VARCHAR(80) NOT NULL REFERENCES products(id),
    product_name VARCHAR(255) NOT NULL,
    variant VARCHAR(120) NOT NULL DEFAULT '',
    quantity INTEGER NOT NULL CHECK (quantity > 0),
    unit_price_inr INTEGER NOT NULL CHECK (unit_price_inr >= 0),
    line_total_inr INTEGER NOT NULL CHECK (line_total_inr >= 0)
);

-- 5. BANNERS, AUTHENTICITY REGISTRY, NOTIFICATIONS, SETTINGS & AUDIT LOGS
CREATE TABLE IF NOT EXISTS promotional_banners (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    eyebrow VARCHAR(80) NOT NULL DEFAULT '',
    headline VARCHAR(180) NOT NULL,
    price_highlight VARCHAR(60) NOT NULL DEFAULT '',
    subtitle VARCHAR(255) NOT NULL DEFAULT '',
    cta_label VARCHAR(60) NOT NULL DEFAULT 'Shop Now',
    badge_text VARCHAR(60) NOT NULL DEFAULT '',
    linked_product_id VARCHAR(80),
    linked_category VARCHAR(80),
    image_url TEXT,
    starts_at TIMESTAMPTZ,
    ends_at TIMESTAMPTZ,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    sort_order INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS authenticity_batches (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    batch_code VARCHAR(80) UNIQUE NOT NULL,
    product_name VARCHAR(200) NOT NULL,
    importer_name VARCHAR(150) NOT NULL DEFAULT 'Muscle Tonik Official Importer',
    active BOOLEAN NOT NULL DEFAULT TRUE,
    verification_count INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS authenticity_verifications (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    batch_code VARCHAR(80) NOT NULL,
    is_authentic BOOLEAN NOT NULL,
    user_id UUID REFERENCES users(id),
    verified_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS notifications (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID REFERENCES users(id) ON DELETE CASCADE,
    title VARCHAR(180) NOT NULL,
    body TEXT NOT NULL,
    category VARCHAR(40) NOT NULL DEFAULT 'OFFER',
    product_id VARCHAR(80),
    order_number VARCHAR(40),
    is_unread BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS store_settings (
    id INTEGER PRIMARY KEY DEFAULT 1 CHECK (id = 1),
    free_shipping_threshold_inr INTEGER NOT NULL DEFAULT 1999,
    flat_shipping_fee_inr INTEGER NOT NULL DEFAULT 99,
    cod_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    cod_pin_prefix_start INTEGER NOT NULL DEFAULT 140,
    cod_pin_prefix_end INTEGER NOT NULL DEFAULT 160,
    gst_percent INTEGER NOT NULL DEFAULT 18,
    store_support_phone VARCHAR(30) NOT NULL DEFAULT '',
    announcements JSONB NOT NULL DEFAULT '["YOUR FITNESS JOURNEY STARTS HERE","EXCLUSIVE FITNESS DEALS","AUTHENTIC SUPPLEMENTS. REAL VALUE."]'::jsonb,
    catalog_version VARCHAR(64) NOT NULL DEFAULT 'v1',
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS admin_audit_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    actor_user_id UUID REFERENCES users(id),
    actor_email VARCHAR(255) NOT NULL,
    actor_role VARCHAR(40) NOT NULL,
    action VARCHAR(80) NOT NULL,
    entity_type VARCHAR(60) NOT NULL,
    entity_id VARCHAR(120) NOT NULL,
    details JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Seed default store settings & TONIK10 coupon idempotently
INSERT INTO store_settings (id) VALUES (1) ON CONFLICT (id) DO NOTHING;

INSERT INTO coupons (code, discount_type, discount_value, min_order_inr, active)
VALUES ('TONIK10', 'PERCENT', 10, 999, TRUE)
ON CONFLICT (code) DO NOTHING;

INSERT INTO schema_migrations (version) VALUES ('001_central_schema')
ON CONFLICT (version) DO NOTHING;

COMMIT;
