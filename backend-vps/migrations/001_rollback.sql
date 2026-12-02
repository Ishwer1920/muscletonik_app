-- ============================================================================
-- ROLLBACK SCRIPT FOR MIGRATION 001 (ONLY RUN IF REVERTING A FRESH INSTALL)
-- Do NOT run on a database containing live production orders without backup!
-- ============================================================================
BEGIN;
DROP TABLE IF EXISTS admin_audit_logs;
DROP TABLE IF EXISTS store_settings;
DROP TABLE IF EXISTS notifications;
DROP TABLE IF EXISTS authenticity_verifications;
DROP TABLE IF EXISTS authenticity_batches;
DROP TABLE IF EXISTS promotional_banners;
DROP TABLE IF EXISTS order_items;
DROP TABLE IF EXISTS orders;
DROP TABLE IF EXISTS coupons;
DROP TABLE IF EXISTS wishlists;
DROP TABLE IF EXISTS cart_items;
DROP TABLE IF EXISTS carts;
DROP TABLE IF EXISTS inventory_movements;
DROP TABLE IF EXISTS product_reviews;
DROP TABLE IF EXISTS products;
DROP TABLE IF EXISTS categories;
DROP TABLE IF EXISTS brands;
DROP TABLE IF EXISTS membership_passes;
DROP TABLE IF EXISTS otp_verifications;
DROP TABLE IF EXISTS refresh_tokens;
DROP TABLE IF EXISTS user_addresses;
DELETE FROM schema_migrations WHERE version = '001_central_schema';
COMMIT;
