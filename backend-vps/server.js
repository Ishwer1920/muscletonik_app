'use strict';

const crypto = require('crypto');
const fs = require('fs');
const path = require('path');
const express = require('express');
const helmet = require('helmet');
const jwt = require('jsonwebtoken');
const multer = require('multer');
const { Pool } = require('pg');

const PORT = Number(process.env.PORT || 4100);
const PUBLIC_ORIGIN = (process.env.PUBLIC_ORIGIN || 'https://muscletonik.com').replace(/\/$/, '');
const JWT_SECRET = process.env.JWT_SECRET || crypto.randomBytes(32).toString('hex');
const ACCESS_TTL = Number(process.env.JWT_ACCESS_TTL_SECONDS || 900);
const REFRESH_TTL_DAYS = Number(process.env.JWT_REFRESH_TTL_DAYS || 30);
const UPLOAD_ROOT = path.resolve(process.env.UPLOAD_DIR || path.join(__dirname, 'uploads'));
fs.mkdirSync(UPLOAD_ROOT, { recursive: true });

const pool = new Pool({
  host: process.env.DATABASE_HOST || '127.0.0.1',
  port: Number(process.env.DATABASE_PORT || 5432),
  database: process.env.DATABASE_NAME || 'muscletonik_prod',
  user: process.env.DATABASE_USER || 'muscletonik_app',
  password: process.env.DATABASE_PASSWORD || undefined,
  max: 20,
  idleTimeoutMillis: 30000
});

const app = express();
app.set('trust proxy', 1);
app.use(helmet({ contentSecurityPolicy: false }));

// Preserve raw body exclusively for payment gateway HMAC webhook signature verification
app.use(express.json({
  limit: '1mb',
  verify: (req, _res, buf) => { req.rawBody = buf; }
}));

// Strict CORS — never wildcard on authenticated endpoints
app.use((req, res, next) => {
  const origin = req.headers.origin;
  if (origin && origin === PUBLIC_ORIGIN) {
    res.setHeader('Access-Control-Allow-Origin', origin);
    res.setHeader('Vary', 'Origin');
    res.setHeader('Access-Control-Allow-Headers', 'Authorization, Content-Type, Idempotency-Key, X-Client-Platform, X-Requested-With');
    res.setHeader('Access-Control-Allow-Methods', 'GET, POST, PUT, PATCH, DELETE, OPTIONS');
  }
  if (req.method === 'OPTIONS') return res.sendStatus(204);
  next();
});

// Simple sliding-window rate limiter per IP + route group
const rateBuckets = new Map();
function rateLimit(keyPrefix, maxHits, windowMs) {
  return (req, res, next) => {
    const now = Date.now();
    const key = `${keyPrefix}:${req.ip}`;
    const entries = (rateBuckets.get(key) || []).filter((t) => now - t < windowMs);
    if (entries.length >= maxHits) {
      return res.status(429).json({ error: 'Too many requests. Please slow down.' });
    }
    entries.push(now);
    rateBuckets.set(key, entries);
    next();
  };
}

// Password hashing via scrypt + timing-safe verify
function hashPassword(password) {
  const salt = crypto.randomBytes(16).toString('hex');
  const derived = crypto.scryptSync(password, salt, 64).toString('hex');
  return `scrypt:${salt}:${derived}`;
}

function verifyPassword(password, storedHash) {
  if (!storedHash || !storedHash.startsWith('scrypt:')) return false;
  const [, salt, hex] = storedHash.split(':');
  if (!salt || !hex) return false;
  const derived = crypto.scryptSync(password, salt, 64);
  const expected = Buffer.from(hex, 'hex');
  return derived.length === expected.length && crypto.timingSafeEqual(derived, expected);
}

function sha256(value) {
  return crypto.createHash('sha256').update(value).digest('hex');
}

const ROLE_PERMISSIONS = {
  CUSTOMER: [],
  SUPER_ADMIN: ['*'],
  PRODUCT_MANAGER: ['products:read', 'products:write', 'categories:write', 'inventory:write'],
  ORDER_MANAGER: ['orders:read', 'orders:write', 'dashboard:read'],
  CUSTOMER_SUPPORT: ['customers:read', 'orders:read', 'authenticity:read'],
  INVENTORY_MANAGER: ['products:read', 'inventory:write', 'dashboard:read'],
  MARKETING_MANAGER: ['banners:write', 'coupons:write', 'notifications:write', 'dashboard:read']
};

function permissionsForRole(role, customPerms) {
  const base = ROLE_PERMISSIONS[role] || [];
  const extra = Array.isArray(customPerms) ? customPerms : [];
  return Array.from(new Set([...base, ...extra]));
}

async function issueSessionTokens(user) {
  const perms = permissionsForRole(user.role, user.permissions);
  const accessToken = jwt.sign(
    { sub: user.id, email: user.email, role: user.role, permissions: perms },
    JWT_SECRET,
    { expiresIn: ACCESS_TTL }
  );
  const rawRefresh = crypto.randomBytes(48).toString('hex');
  const refreshHash = sha256(rawRefresh);
  await pool.query(
    `INSERT INTO refresh_tokens (user_id, token_hash, expires_at)
     VALUES ($1, $2, NOW() + ($3 || ' days')::interval)`,
    [user.id, refreshHash, String(REFRESH_TTL_DAYS)]
  );
  return { accessToken, refreshToken: rawRefresh, permissions: perms };
}

function sanitizeUser(u, passToken = null) {
  return {
    id: u.id,
    full_name: u.full_name,
    email: u.email,
    phone: u.phone || '',
    role: u.role,
    permissions: permissionsForRole(u.role, u.permissions),
    member_id: u.member_id || '',
    pass_token: passToken,
    tier: u.tier || 'Member',
    reward_points: u.reward_points || 0
  };
}

// Auth middleware
function requireAuth(req, res, next) {
  const header = req.headers.authorization || '';
  if (!header.startsWith('Bearer ')) {
    return res.status(401).json({ error: 'Authentication required' });
  }
  try {
    req.auth = jwt.verify(header.slice(7).trim(), JWT_SECRET);
    next();
  } catch (_err) {
    return res.status(401).json({ error: 'Invalid or expired access token' });
  }
}

function optionalAuth(req, _res, next) {
  const header = req.headers.authorization || '';
  if (header.startsWith('Bearer ')) {
    try { req.auth = jwt.verify(header.slice(7).trim(), JWT_SECRET); } catch (_e) {}
  }
  next();
}

function requireAdminPermission(permission) {
  return async (req, res, next) => {
    try {
      const { rows } = await pool.query(
        'SELECT id, email, role, permissions, is_active FROM users WHERE id = $1',
        [req.auth.sub]
      );
      const actor = rows[0];
      if (!actor || !actor.is_active || actor.role === 'CUSTOMER') {
        return res.status(403).json({ error: 'Administrator access denied' });
      }
      const perms = permissionsForRole(actor.role, actor.permissions);
      if (permission && !perms.includes('*') && !perms.includes(permission)) {
        return res.status(403).json({ error: `Missing required permission: ${permission}` });
      }
      req.adminActor = { ...actor, permissions: perms };
      next();
    } catch (_err) {
      return res.status(500).json({ error: 'Authorization check failed' });
    }
  };
}

async function recordAudit(actor, action, entityType, entityId, details = {}) {
  try {
    await pool.query(
      `INSERT INTO admin_audit_logs (actor_user_id, actor_email, actor_role, action, entity_type, entity_id, details)
       VALUES ($1, $2, $3, $4, $5, $6, $7::jsonb)`,
      [actor.id, actor.email, actor.role, action, entityType, String(entityId), JSON.stringify(details)]
    );
  } catch (_err) {
    // Non-fatal audit write failure
  }
}

// Server-Sent Events (SSE) hub for live catalog/banner/order synchronization
const sseClients = new Set();
async function broadcastCatalogSync(eventType, payload = {}) {
  const version = `v-${Date.now()}`;
  try {
    await pool.query('UPDATE store_settings SET catalog_version = $1, updated_at = NOW() WHERE id = 1', [version]);
  } catch (_err) {}
  const msg = `event: ${eventType}\ndata: ${JSON.stringify({ version, ...payload })}\n\n`;
  for (const client of sseClients) {
    try { client.write(msg); } catch (_e) { sseClients.delete(client); }
  }
}

// Secure image upload validation (magic bytes + MIME + confined directory)
const upload = multer({
  storage: multer.memoryStorage(),
  limits: { fileSize: 5 * 1024 * 1024 }
});

function detectImageType(buf) {
  if (!buf || buf.length < 12) return null;
  if (buf[0] === 0xFF && buf[1] === 0xD8 && buf[2] === 0xFF) return { ext: 'jpg', mime: 'image/jpeg' };
  if (buf[0] === 0x89 && buf[1] === 0x50 && buf[2] === 0x4E && buf[3] === 0x47) return { ext: 'png', mime: 'image/png' };
  if (buf.toString('ascii', 0, 4) === 'RIFF' && buf.toString('ascii', 8, 12) === 'WEBP') return { ext: 'webp', mime: 'image/webp' };
  return null;
}

const api = express.Router();

// ============================================================================
// PUBLIC HEALTH, SSE SYNC & STOREFRONT CATALOG ENDPOINTS
// ============================================================================
api.get('/health', async (_req, res) => {
  try {
    const { rows } = await pool.query('SELECT catalog_version FROM store_settings WHERE id = 1');
    res.json({ status: 'ok', catalog_version: rows[0]?.catalog_version || 'v1' });
  } catch (_err) {
    res.status(503).json({ status: 'degraded' });
  }
});

api.get('/events/catalog-sync', (req, res) => {
  res.setHeader('Content-Type', 'text/event-stream');
  res.setHeader('Cache-Control', 'no-cache');
  res.setHeader('Connection', 'keep-alive');
  res.flushHeaders?.();
  res.write(`event: connected\ndata: ${JSON.stringify({ ok: true })}\n\n`);
  sseClients.add(res);
  req.on('close', () => sseClients.delete(res));
});

api.get('/promotions', async (_req, res) => {
  const [settingsRes, bannersRes] = await Promise.all([
    pool.query('SELECT announcements FROM store_settings WHERE id = 1'),
    pool.query(
      `SELECT id, eyebrow, headline, price_highlight, subtitle, cta_label, badge_text,
              linked_product_id, linked_category, image_url, active
       FROM promotional_banners
       WHERE active = TRUE
         AND (starts_at IS NULL OR starts_at <= NOW())
         AND (ends_at IS NULL OR ends_at >= NOW())
       ORDER BY sort_order ASC, created_at DESC`
    )
  ]);
  res.setHeader('Cache-Control', 'no-cache');
  res.json({
    announcements: settingsRes.rows[0]?.announcements || [],
    banners: bannersRes.rows
  });
});

api.get('/offers', async (_req, res) => {
  const { rows } = await pool.query(
    `SELECT id, eyebrow, headline, price_highlight, subtitle, cta_label, badge_text,
            linked_product_id, linked_category, image_url, active
     FROM promotional_banners WHERE active = TRUE ORDER BY sort_order ASC, created_at DESC`
  );
  res.setHeader('Cache-Control', 'no-cache');
  res.json(rows);
});

api.get('/categories', async (_req, res) => {
  const { rows } = await pool.query(
    'SELECT id, slug, name, image_url, sort_order, is_visible FROM categories WHERE is_visible = TRUE ORDER BY sort_order ASC, name ASC'
  );
  res.json(rows);
});

api.get('/brands', async (_req, res) => {
  const { rows } = await pool.query(
    'SELECT DISTINCT brand AS name FROM products WHERE is_archived = FALSE ORDER BY brand ASC'
  );
  res.json(rows);
});

function formatProductRow(r) {
  return {
    id: r.id,
    name: r.name,
    brand: r.brand,
    category: r.category_slug,
    price_inr: r.price_inr,
    mrp_inr: r.mrp_inr,
    weight_label: r.weight_label,
    image_url: r.image_url,
    gallery_urls: r.gallery_urls || [],
    in_stock: r.stock_quantity > 0,
    stock_quantity: r.stock_quantity,
    rating: r.avg_rating ? Number(r.avg_rating) : null,
    review_count: Number(r.review_count || 0),
    description: r.description,
    benefits: r.benefits || [],
    ingredients: r.ingredients,
    nutrition_info: r.nutrition_info,
    how_to_use: r.how_to_use,
    flavor_options: r.flavor_options || [],
    size_options: r.size_options || [],
    is_launching_offer: r.is_launching_offer,
    is_trending: r.is_trending,
    is_new: r.is_new
  };
}

api.get('/products', async (req, res) => {
  const conditions = ['p.is_archived = FALSE'];
  const params = [];
  if (req.query.search) {
    params.push(`%${String(req.query.search).trim()}%`);
    conditions.push(`(p.name ILIKE $${params.length} OR p.brand ILIKE $${params.length} OR p.category_slug ILIKE $${params.length})`);
  }
  if (req.query.category && req.query.category !== 'ALL') {
    params.push(String(req.query.category).trim().toUpperCase());
    conditions.push(`UPPER(p.category_slug) = $${params.length}`);
  }
  if (req.query.brand) {
    params.push(String(req.query.brand).trim());
    conditions.push(`LOWER(p.brand) = LOWER($${params.length})`);
  }
  const limit = Math.min(Math.max(Number(req.query.limit || 100), 1), 200);
  const page = Math.max(Number(req.query.page || 1), 1);
  params.push(limit, (page - 1) * limit);

  const { rows } = await pool.query(
    `SELECT p.*,
            (SELECT ROUND(AVG(r.rating)::numeric, 1) FROM product_reviews r WHERE r.product_id = p.id) AS avg_rating,
            (SELECT COUNT(*) FROM product_reviews r WHERE r.product_id = p.id) AS review_count
     FROM products p
     WHERE ${conditions.join(' AND ')}
     ORDER BY p.is_launching_offer DESC, p.is_trending DESC, p.updated_at DESC
     LIMIT $${params.length - 1} OFFSET $${params.length}`,
    params
  );
  res.setHeader('Cache-Control', 'no-cache');
  res.json(rows.map(formatProductRow));
});

api.get('/products/search', async (req, res) => {
  const q = `%${String(req.query.q || '').trim()}%`;
  const { rows } = await pool.query(
    `SELECT * FROM products WHERE is_archived = FALSE AND (name ILIKE $1 OR brand ILIKE $1 OR category_slug ILIKE $1) LIMIT 60`,
    [q]
  );
  res.json(rows.map(formatProductRow));
});

api.get('/products/featured', async (_req, res) => {
  const { rows } = await pool.query('SELECT * FROM products WHERE is_archived = FALSE AND is_launching_offer = TRUE ORDER BY updated_at DESC LIMIT 20');
  res.json(rows.map(formatProductRow));
});

api.get('/products/trending', async (_req, res) => {
  const { rows } = await pool.query('SELECT * FROM products WHERE is_archived = FALSE AND is_trending = TRUE ORDER BY updated_at DESC LIMIT 20');
  res.json(rows.map(formatProductRow));
});

api.get('/products/:id', async (req, res) => {
  const { rows } = await pool.query('SELECT * FROM products WHERE id = $1 AND is_archived = FALSE', [req.params.id]);
  if (!rows[0]) return res.status(404).json({ error: 'Product not found' });
  res.json(formatProductRow(rows[0]));
});

api.get('/products/:id/availability', async (req, res) => {
  const { rows } = await pool.query('SELECT id, stock_quantity, price_inr, mrp_inr FROM products WHERE id = $1 AND is_archived = FALSE', [req.params.id]);
  if (!rows[0]) return res.status(404).json({ error: 'Product not found' });
  res.json({ id: rows[0].id, in_stock: rows[0].stock_quantity > 0, stock_quantity: rows[0].stock_quantity, price_inr: rows[0].price_inr, mrp_inr: rows[0].mrp_inr });
});

api.get('/products/:id/reviews', async (req, res) => {
  const { rows } = await pool.query(
    `SELECT r.id, r.rating, r.comment, r.verified_purchase, r.created_at, u.full_name AS author_name
     FROM product_reviews r JOIN users u ON u.id = r.user_id
     WHERE r.product_id = $1 ORDER BY r.created_at DESC LIMIT 50`,
    [req.params.id]
  );
  res.json(rows);
});

// ============================================================================
// SHARED CUSTOMER & ADMIN AUTHENTICATION (WEBSITE + ANDROID)
// ============================================================================
api.post('/auth/register', rateLimit('auth_reg', 15, 15 * 60 * 1000), async (req, res) => {
  const fullName = String(req.body.full_name || '').trim();
  const email = String(req.body.email || '').trim().toLowerCase();
  const phone = String(req.body.phone || '').replace(/\D/g, '').slice(-10);
  const password = String(req.body.password || '');

  if (fullName.length < 2 || !email.includes('@') || phone.length < 10 || password.length < 8) {
    return res.status(400).json({ error: 'Valid name, email, 10-digit phone, and 8+ char password are required.' });
  }
  const existing = await pool.query('SELECT id FROM users WHERE LOWER(email) = $1 OR phone = $2', [email, phone]);
  if (existing.rows.length > 0) {
    return res.status(409).json({ error: 'An account with this email or mobile already exists.' });
  }

  const memberId = `MT-${crypto.randomInt(100000, 999999)}`;
  const isInitialAdmin = process.env.INITIAL_SUPER_ADMIN_EMAIL &&
    email === process.env.INITIAL_SUPER_ADMIN_EMAIL.trim().toLowerCase();
  const initialRole = isInitialAdmin ? 'SUPER_ADMIN' : 'CUSTOMER';

  const { rows } = await pool.query(
    `INSERT INTO users (full_name, email, phone, password_hash, role, member_id)
     VALUES ($1, $2, $3, $4, $5, $6) RETURNING *`,
    [fullName, email, phone, hashPassword(password), initialRole, memberId]
  );
  const user = rows[0];
  const opaquePass = crypto.randomBytes(24).toString('hex');
  await pool.query('INSERT INTO membership_passes (user_id, opaque_token) VALUES ($1, $2)', [user.id, opaquePass]);
  const tokens = await issueSessionTokens(user);
  res.status(201).json({
    access_token: tokens.accessToken,
    refresh_token: tokens.refreshToken,
    user: sanitizeUser(user, opaquePass)
  });
});

api.post('/auth/login', rateLimit('auth_login', 20, 15 * 60 * 1000), async (req, res) => {
  const identifier = String(req.body.identifier || '').trim().toLowerCase();
  const digits = identifier.replace(/\D/g, '').slice(-10);
  const password = String(req.body.password || '');
  const { rows } = await pool.query(
    'SELECT * FROM users WHERE LOWER(email) = $1 OR ($2 <> \'\' AND phone = $2) LIMIT 1',
    [identifier, digits]
  );
  const user = rows[0];
  if (!user || !user.is_active) {
    return res.status(401).json({ error: 'Invalid credentials' });
  }
  if (user.locked_until && new Date(user.locked_until) > new Date()) {
    return res.status(429).json({ error: 'Account temporarily locked after repeated failed attempts.' });
  }
  if (!verifyPassword(password, user.password_hash)) {
    const nextAttempts = (user.failed_login_attempts || 0) + 1;
    await pool.query(
      `UPDATE users SET failed_login_attempts = $1,
       locked_until = CASE WHEN $1 >= 5 THEN NOW() + interval '15 minutes' ELSE locked_until END
       WHERE id = $2`,
      [nextAttempts, user.id]
    );
    return res.status(401).json({ error: 'Invalid credentials' });
  }

  await pool.query('UPDATE users SET failed_login_attempts = 0, locked_until = NULL WHERE id = $1', [user.id]);
  const passRow = await pool.query('SELECT opaque_token FROM membership_passes WHERE user_id = $1', [user.id]);
  const tokens = await issueSessionTokens(user);
  res.json({
    access_token: tokens.accessToken,
    refresh_token: tokens.refreshToken,
    user: sanitizeUser(user, passRow.rows[0]?.opaque_token || null)
  });
});

api.post('/auth/refresh', rateLimit('auth_refresh', 30, 15 * 60 * 1000), async (req, res) => {
  const raw = String(req.body.refresh_token || '');
  if (!raw) return res.status(400).json({ error: 'refresh_token required' });
  const hashed = sha256(raw);
  const { rows } = await pool.query(
    `SELECT rt.id AS token_id, u.*
     FROM refresh_tokens rt JOIN users u ON u.id = rt.user_id
     WHERE rt.token_hash = $1 AND rt.revoked_at IS NULL AND rt.expires_at > NOW()`,
    [hashed]
  );
  if (!rows[0]) return res.status(401).json({ error: 'Refresh token invalid or expired' });
  await pool.query('UPDATE refresh_tokens SET revoked_at = NOW() WHERE id = $1', [rows[0].token_id]);
  const tokens = await issueSessionTokens(rows[0]);
  res.json({
    access_token: tokens.accessToken,
    refresh_token: tokens.refreshToken,
    user: sanitizeUser(rows[0])
  });
});

api.post('/auth/logout', requireAuth, async (req, res) => {
  await pool.query('UPDATE refresh_tokens SET revoked_at = NOW() WHERE user_id = $1 AND revoked_at IS NULL', [req.auth.sub]);
  res.json({ success: true, message: 'Signed out and sessions revoked.' });
});

api.get('/auth/me', requireAuth, async (req, res) => {
  const { rows } = await pool.query('SELECT * FROM users WHERE id = $1', [req.auth.sub]);
  if (!rows[0]) return res.status(404).json({ error: 'User not found' });
  const passRow = await pool.query('SELECT opaque_token FROM membership_passes WHERE user_id = $1', [rows[0].id]);
  res.json(sanitizeUser(rows[0], passRow.rows[0]?.opaque_token || null));
});

api.patch('/auth/me', requireAuth, async (req, res) => {
  const fullName = String(req.body.full_name || '').trim();
  const phone = String(req.body.phone || '').replace(/\D/g, '').slice(-10);
  if (fullName.length < 2) return res.status(400).json({ error: 'Invalid full_name' });
  const { rows } = await pool.query(
    'UPDATE users SET full_name = $1, phone = COALESCE(NULLIF($2, \'\'), phone), updated_at = NOW() WHERE id = $3 RETURNING *',
    [fullName, phone, req.auth.sub]
  );
  res.json(sanitizeUser(rows[0]));
});

api.get('/auth/addresses', requireAuth, async (req, res) => {
  const { rows } = await pool.query('SELECT * FROM user_addresses WHERE user_id = $1 ORDER BY is_default DESC, created_at DESC', [req.auth.sub]);
  res.json(rows);
});

api.post('/auth/addresses', requireAuth, async (req, res) => {
  const { full_name, phone, address_line, city, state, pincode, is_default } = req.body;
  if (!address_line || !city || !pincode) return res.status(400).json({ error: 'Incomplete address' });
  if (is_default) {
    await pool.query('UPDATE user_addresses SET is_default = FALSE WHERE user_id = $1', [req.auth.sub]);
  }
  const { rows } = await pool.query(
    `INSERT INTO user_addresses (user_id, full_name, phone, address_line, city, state, pincode, is_default)
     VALUES ($1, $2, $3, $4, $5, $6, $7, $8) RETURNING *`,
    [req.auth.sub, full_name || '', phone || '', address_line, city, state || 'Punjab', String(pincode).slice(0, 6), Boolean(is_default)]
  );
  res.status(201).json(rows[0]);
});

api.get('/member-pass', requireAuth, async (req, res) => {
  const { rows } = await pool.query(
    'SELECT u.member_id, mp.opaque_token, mp.status FROM users u LEFT JOIN membership_passes mp ON mp.user_id = u.id WHERE u.id = $1',
    [req.auth.sub]
  );
  if (!rows[0]) return res.status(404).json({ error: 'Member not found' });
  let token = rows[0].opaque_token;
  if (!token) {
    token = crypto.randomBytes(24).toString('hex');
    await pool.query('INSERT INTO membership_passes (user_id, opaque_token) VALUES ($1, $2) ON CONFLICT (user_id) DO UPDATE SET opaque_token = EXCLUDED.opaque_token', [req.auth.sub, token]);
  }
  res.json({ member_id: rows[0].member_id || '', pass_token: token, status: rows[0].status || 'Active' });
});

// ============================================================================
// SERVER-AUTHORITATIVE COUPONS, CHECKOUT, ORDERS & RAZORPAY WEBHOOK
// ============================================================================
async function evaluateCouponServer(codeRaw, subtotalInr) {
  const code = String(codeRaw || '').trim().toUpperCase();
  if (!code) return { valid: false, discountInr: 0, message: 'Enter a coupon code.' };
  const { rows } = await pool.query('SELECT * FROM coupons WHERE UPPER(code) = $1', [code]);
  const c = rows[0];
  if (!c || !c.active) return { valid: false, discountInr: 0, message: `Coupon ${code} is invalid or inactive.` };
  if (c.expires_at && new Date(c.expires_at) < new Date()) return { valid: false, discountInr: 0, message: `Coupon ${code} has expired.` };
  if (c.usage_limit !== null && c.used_count >= c.usage_limit) return { valid: false, discountInr: 0, message: `Coupon ${code} usage limit reached.` };
  if (subtotalInr < c.min_order_inr) return { valid: false, discountInr: 0, message: `Minimum order of ₹${c.min_order_inr} required for ${code}.` };
  const discountInr = c.discount_type === 'PERCENT'
    ? Math.floor((subtotalInr * c.discount_value) / 100)
    : Math.min(c.discount_value, subtotalInr);
  return { valid: true, code: c.code, discountInr, message: `Coupon ${c.code} applied (-₹${discountInr}).` };
}

api.post(['/coupons/validate', '/cart/apply-coupon'], async (req, res) => {
  const subtotal = Math.max(Number(req.body.subtotal_inr || 0), 0);
  const result = await evaluateCouponServer(req.body.code, subtotal);
  res.json({
    valid: result.valid,
    code: result.code || '',
    discount_inr: result.discountInr,
    message: result.message
  });
});

api.post('/orders', optionalAuth, async (req, res) => {
  const idempotencyKey = String(req.headers['idempotency-key'] || req.body.idempotency_key || '').trim();
  if (!idempotencyKey) return res.status(400).json({ error: 'Idempotency-Key header is required.' });

  const existing = await pool.query('SELECT * FROM orders WHERE idempotency_key = $1', [idempotencyKey]);
  if (existing.rows[0]) {
    const o = existing.rows[0];
    return res.json({ order_number: o.order_number, status: o.status, payment_status: o.payment_status, total_inr: o.total_inr, step_index: 0 });
  }

  const items = Array.isArray(req.body.items) ? req.body.items : [];
  if (items.length === 0) return res.status(400).json({ error: 'Order must contain at least one item.' });

  const pincode = String(req.body.pincode || '').replace(/\D/g, '');
  if (pincode.length !== 6) return res.status(400).json({ error: 'Valid 6-digit Indian PIN code required.' });

  const client = await pool.connect();
  try {
    await client.query('BEGIN');
    const settings = (await client.query('SELECT * FROM store_settings WHERE id = 1')).rows[0];
    const pinPrefix = Number(pincode.slice(0, 3));
    const codAllowed = settings.cod_enabled && pinPrefix >= settings.cod_pin_prefix_start && pinPrefix <= settings.cod_pin_prefix_end;
    const isCod = String(req.body.payment_method || '').toLowerCase().includes('cash on delivery');
    if (isCod && !codAllowed) {
      await client.query('ROLLBACK');
      return res.status(400).json({ error: `COD is restricted to Punjab PIN range ${settings.cod_pin_prefix_start}xxx–${settings.cod_pin_prefix_end}xxx.` });
    }

    let subtotal = 0;
    const resolvedItems = [];
    for (const item of items) {
      const qty = Math.max(Number(item.quantity || 0), 0);
      if (qty <= 0) throw new Error('Invalid item quantity');
      const prodRes = await client.query(
        'SELECT id, name, price_inr, stock_quantity FROM products WHERE id = $1 AND is_archived = FALSE FOR UPDATE',
        [String(item.product_id)]
      );
      const prod = prodRes.rows[0];
      if (!prod) throw new Error(`Product not found: ${item.product_id}`);
      if (prod.stock_quantity < qty) throw new Error(`Insufficient stock for ${prod.name}`);
      const nextStock = prod.stock_quantity - qty;
      await client.query('UPDATE products SET stock_quantity = $1, updated_at = NOW() WHERE id = $2', [nextStock, prod.id]);
      await client.query(
        'INSERT INTO inventory_movements (product_id, delta, resulting_stock, reason) VALUES ($1, $2, $3, $4)',
        [prod.id, -qty, nextStock, 'Customer order reservation']
      );
      const lineTotal = prod.price_inr * qty;
      subtotal += lineTotal;
      resolvedItems.push({ prod, variant: String(item.variant || ''), qty, lineTotal });
    }

    let discount = 0;
    let couponCode = null;
    if (req.body.promo_code) {
      const evaluated = await evaluateCouponServer(req.body.promo_code, subtotal);
      if (evaluated.valid) {
        discount = evaluated.discountInr;
        couponCode = evaluated.code;
        await client.query('UPDATE coupons SET used_count = used_count + 1 WHERE UPPER(code) = $1', [couponCode]);
      }
    }

    const shipping = subtotal >= settings.free_shipping_threshold_inr ? 0 : settings.flat_shipping_fee_inr;
    const grandTotal = Math.max(subtotal - discount + shipping, 0);
    const orderNumber = `MT-${Date.now().toString().slice(-6)}-${crypto.randomInt(10, 99)}`;
    const paymentStatus = isCod ? 'COD_DUE' : 'PENDING';
    const orderStatus = isCod ? 'CONFIRMED' : 'PENDING';

    const orderRes = await client.query(
      `INSERT INTO orders (
         order_number, idempotency_key, user_id, customer_name, customer_phone, customer_email,
         delivery_address, city, state, pincode, payment_method, payment_status, status,
         subtotal_inr, discount_inr, shipping_inr, total_inr, coupon_code, estimated_delivery, source_platform
       ) VALUES ($1,$2,$3,$4,$5,$6,$7,$8,$9,$10,$11,$12,$13,$14,$15,$16,$17,$18,$19,$20) RETURNING *`,
      [
        orderNumber, idempotencyKey, req.auth?.sub || null,
        String(req.body.customer_name || ''), String(req.body.customer_phone || ''), String(req.body.customer_email || ''),
        String(req.body.delivery_address || ''), String(req.body.city || ''), String(req.body.state || 'Punjab'), pincode,
        String(req.body.payment_method || 'UPI'), paymentStatus, orderStatus,
        subtotal, discount, shipping, grandTotal, couponCode,
        codAllowed ? 'Est. 1–2 Days • Punjab Hub' : 'Est. 3–5 Days • Pan-India',
        String(req.headers['x-client-platform'] || 'web')
      ]
    );
    const createdOrder = orderRes.rows[0];
    for (const ri of resolvedItems) {
      await client.query(
        `INSERT INTO order_items (order_id, product_id, product_name, variant, quantity, unit_price_inr, line_total_inr)
         VALUES ($1,$2,$3,$4,$5,$6,$7)`,
        [createdOrder.id, ri.prod.id, ri.prod.name, ri.variant, ri.qty, ri.prod.price_inr, ri.lineTotal]
      );
    }
    await client.query('COMMIT');
    broadcastCatalogSync('inventory_changed', { order_number: orderNumber });
    res.status(201).json({
      order_number: createdOrder.order_number,
      status: createdOrder.status,
      payment_status: createdOrder.payment_status,
      step_index: createdOrder.status === 'CONFIRMED' ? 0 : 0,
      total_inr: createdOrder.total_inr,
      payment_method: createdOrder.payment_method,
      delivery_city: `${createdOrder.city} (${createdOrder.pincode})`,
      estimated_delivery: createdOrder.estimated_delivery
    });
  } catch (err) {
    await client.query('ROLLBACK');
    res.status(400).json({ error: err.message || 'Order creation failed' });
  } finally {
    client.release();
  }
});

// Trusted Payment Gateway Webhook (Razorpay HMAC-SHA256) — ONLY way prepaid orders become PAID
api.post('/webhooks/razorpay', async (req, res) => {
  const secret = process.env.PAYMENT_WEBHOOK_SECRET;
  const sig = String(req.headers['x-razorpay-signature'] || '');
  if (!secret || !sig || !req.rawBody) return res.status(400).json({ error: 'Missing webhook signature configuration' });
  const expected = crypto.createHmac('sha256', secret).update(req.rawBody).digest('hex');
  if (sig.length !== expected.length || !crypto.timingSafeEqual(Buffer.from(sig), Buffer.from(expected))) {
    return res.status(401).json({ error: 'Invalid webhook signature' });
  }
  const event = req.body?.event;
  if (event === 'payment.captured') {
    const paymentEntity = req.body?.payload?.payment?.entity || {};
    const orderNumber = paymentEntity.notes?.order_number;
    if (orderNumber) {
      await pool.query(
        `UPDATE orders SET payment_status = 'PAID', status = 'CONFIRMED', gateway_payment_id = $1, updated_at = NOW()
         WHERE order_number = $2`,
        [paymentEntity.id || '', orderNumber]
      );
    }
  }
  res.json({ received: true });
});

api.get('/orders', requireAuth, async (req, res) => {
  const { rows } = await pool.query(
    'SELECT * FROM orders WHERE user_id = $1 ORDER BY created_at DESC LIMIT 50',
    [req.auth.sub]
  );
  res.json(rows.map((o) => ({
    order_number: o.order_number,
    status: o.status,
    payment_status: o.payment_status,
    step_index: ['PENDING', 'CONFIRMED', 'PROCESSING', 'SHIPPED', 'DELIVERED'].indexOf(o.status).toString() === '-1' ? 0 : Math.min(['CONFIRMED', 'PROCESSING', 'SHIPPED', 'DELIVERED'].indexOf(o.status), 3),
    total_inr: o.total_inr,
    payment_method: o.payment_method,
    delivery_city: `${o.city} (${o.pincode})`,
    estimated_delivery: o.estimated_delivery,
    courier_name: o.courier_name,
    tracking_number: o.tracking_number,
    updated_at: o.updated_at,
    courier_note: o.courier_note
  })));
});

api.get('/orders/:orderNumber/track', async (req, res) => {
  const { rows } = await pool.query('SELECT * FROM orders WHERE UPPER(order_number) = UPPER($1)', [req.params.orderNumber]);
  const o = rows[0];
  if (!o) return res.status(404).json({ error: 'Order not found' });
  const stepMap = { PENDING: 0, CONFIRMED: 0, PROCESSING: 1, SHIPPED: 2, DELIVERED: 3 };
  res.json({
    order_number: o.order_number,
    status: o.status,
    payment_status: o.payment_status,
    step_index: stepMap[o.status] ?? 0,
    total_inr: o.total_inr,
    estimated_delivery: o.estimated_delivery,
    courier_name: o.courier_name,
    tracking_number: o.tracking_number,
    updated_at: o.updated_at,
    courier_note: o.courier_note
  });
});

api.post('/verify-seal', rateLimit('seal', 30, 15 * 60 * 1000), optionalAuth, async (req, res) => {
  const code = String(req.body.batch_code || '').trim().toUpperCase();
  const { rows } = await pool.query('SELECT * FROM authenticity_batches WHERE UPPER(batch_code) = $1 AND active = TRUE', [code]);
  const batch = rows[0];
  await pool.query(
    'INSERT INTO authenticity_verifications (batch_code, is_authentic, user_id) VALUES ($1, $2, $3)',
    [code, Boolean(batch), req.auth?.sub || null]
  );
  if (!batch) {
    return res.json({ authentic: false, message: `Batch code ${code} is not registered or has been disabled.` });
  }
  await pool.query('UPDATE authenticity_batches SET verification_count = verification_count + 1 WHERE id = $1', [batch.id]);
  res.json({
    authentic: true,
    product_name: batch.product_name,
    batch_info: `${batch.batch_code} • ${batch.importer_name}`,
    verified_at: new Date().toISOString(),
    message: 'Verified authentic in the central Muscle Tonik importer registry.'
  });
});

api.get('/notifications', optionalAuth, async (req, res) => {
  const { rows } = await pool.query(
    `SELECT id, title, body, category, product_id, order_number, is_unread, created_at AS timestamp
     FROM notifications WHERE user_id IS NULL OR user_id = $1 ORDER BY created_at DESC LIMIT 40`,
    [req.auth?.sub || null]
  );
  res.json(rows);
});

// ============================================================================
// RBAC ADMINISTRATOR ROUTES (/api/v1/admin/*) — SHARED BY WEB ADMIN & ANDROID
// ============================================================================
const admin = express.Router();
admin.use(requireAuth, requireAdminPermission(null));

admin.get('/session/verify', (req, res) => {
  res.json({
    authorized: true,
    role: req.adminActor.role,
    permissions: req.adminActor.permissions,
    server_time: new Date().toISOString()
  });
});

admin.get('/dashboard', requireAdminPermission('dashboard:read'), async (_req, res) => {
  const [kpi, counts, chart, recent] = await Promise.all([
    pool.query(`
      SELECT
        COALESCE(SUM(CASE WHEN status NOT IN ('CANCELLED','REFUNDED') THEN total_inr ELSE 0 END), 0)::int AS total_revenue_inr,
        COALESCE(SUM(CASE WHEN created_at >= CURRENT_DATE AND status NOT IN ('CANCELLED','REFUNDED') THEN total_inr ELSE 0 END), 0)::int AS today_sales_inr,
        COUNT(*)::int AS total_orders,
        COUNT(*) FILTER (WHERE status IN ('PENDING','CONFIRMED','PROCESSING'))::int AS pending_orders,
        COUNT(*) FILTER (WHERE status = 'DELIVERED')::int AS delivered_orders,
        COUNT(*) FILTER (WHERE status IN ('CANCELLED','REFUNDED'))::int AS cancelled_orders
      FROM orders
    `),
    pool.query(`
      SELECT
        (SELECT COUNT(*)::int FROM users WHERE role = 'CUSTOMER') AS total_customers,
        (SELECT COUNT(*)::int FROM products WHERE is_archived = FALSE) AS total_products,
        (SELECT COUNT(*)::int FROM products WHERE is_archived = FALSE AND stock_quantity <= 5) AS low_stock_products
    `),
    pool.query(`
      SELECT TO_CHAR(d::date, 'Dy') AS day_label,
             COALESCE(SUM(o.total_inr), 0)::int AS revenue_inr,
             COUNT(o.id)::int AS orders_count
      FROM generate_series(CURRENT_DATE - INTERVAL '6 days', CURRENT_DATE, INTERVAL '1 day') d
      LEFT JOIN orders o ON o.created_at::date = d::date AND o.status NOT IN ('CANCELLED','REFUNDED')
      GROUP BY d ORDER BY d ASC
    `),
    pool.query(`
      SELECT order_number, customer_name, total_inr, payment_status, status AS order_status, created_at
      FROM orders ORDER BY created_at DESC LIMIT 10
    `)
  ]);
  res.json({
    ...kpi.rows[0],
    ...counts.rows[0],
    sales_chart: chart.rows,
    recent_transactions: recent.rows
  });
});

admin.get('/products', requireAdminPermission('products:read'), async (_req, res) => {
  const { rows } = await pool.query('SELECT * FROM products WHERE is_archived = FALSE ORDER BY updated_at DESC');
  res.json(rows.map(formatProductRow));
});

admin.post('/products', requireAdminPermission('products:write'), async (req, res) => {
  const b = req.body;
  const id = String(b.id || `mt_${Date.now()}_${crypto.randomInt(100, 999)}`);
  const { rows } = await pool.query(
    `INSERT INTO products (
       id, name, brand, category_slug, price_inr, mrp_inr, stock_quantity, weight_label,
       image_url, description, nutrition_info, flavor_options, size_options,
       is_launching_offer, is_trending, is_new
     ) VALUES ($1,$2,$3,$4,$5,$6,$7,$8,$9,$10,$11,$12::jsonb,$13::jsonb,$14,$15,$16) RETURNING *`,
    [
      id, String(b.name), String(b.brand || 'Muscle Tonik'), String(b.category || 'WHEY_PROTEIN').toUpperCase(),
      Number(b.price_inr), Math.max(Number(b.mrp_inr || b.price_inr), Number(b.price_inr)),
      Math.max(Number(b.stock_quantity || 0), 0), String(b.weight_label || ''),
      b.image_url || null, String(b.description || ''), b.nutrition_info || null,
      JSON.stringify(b.flavor_options || []), JSON.stringify(b.size_options || []),
      Boolean(b.is_launching_offer), Boolean(b.is_trending), Boolean(b.is_new)
    ]
  );
  await recordAudit(req.adminActor, 'CREATE_PRODUCT', 'product', id, { name: b.name, price_inr: b.price_inr });
  await broadcastCatalogSync('product_created', { product_id: id });
  res.status(201).json(formatProductRow(rows[0]));
});

admin.put('/products/:id', requireAdminPermission('products:write'), async (req, res) => {
  const b = req.body;
  const { rows } = await pool.query(
    `UPDATE products SET
       name = $1, brand = $2, category_slug = $3, price_inr = $4, mrp_inr = $5,
       stock_quantity = $6, weight_label = $7, description = $8, nutrition_info = $9,
       is_launching_offer = $10, is_trending = $11, is_new = $12,
       image_url = COALESCE($13, image_url), updated_at = NOW()
     WHERE id = $14 RETURNING *`,
    [
      String(b.name), String(b.brand || 'Muscle Tonik'), String(b.category || 'WHEY_PROTEIN').toUpperCase(),
      Number(b.price_inr), Math.max(Number(b.mrp_inr || b.price_inr), Number(b.price_inr)),
      Math.max(Number(b.stock_quantity || 0), 0), String(b.weight_label || ''),
      String(b.description || ''), b.nutrition_info || null,
      Boolean(b.is_launching_offer), Boolean(b.is_trending), Boolean(b.is_new),
      b.image_url || null, req.params.id
    ]
  );
  if (!rows[0]) return res.status(404).json({ error: 'Product not found' });
  await recordAudit(req.adminActor, 'UPDATE_PRODUCT', 'product', req.params.id, { price_inr: b.price_inr, stock: b.stock_quantity });
  await broadcastCatalogSync('product_updated', { product_id: req.params.id });
  res.json(formatProductRow(rows[0]));
});

admin.delete('/products/:id', requireAdminPermission('products:write'), async (req, res) => {
  await pool.query('UPDATE products SET is_archived = TRUE, updated_at = NOW() WHERE id = $1', [req.params.id]);
  await recordAudit(req.adminActor, 'ARCHIVE_PRODUCT', 'product', req.params.id);
  await broadcastCatalogSync('product_archived', { product_id: req.params.id });
  res.json({ success: true, message: 'Product archived.' });
});

admin.post('/products/:id/image', requireAdminPermission('products:write'), upload.single('image'), async (req, res) => {
  const detected = detectImageType(req.file?.buffer);
  if (!detected) return res.status(400).json({ error: 'Only valid JPEG, PNG, or WebP images under 5MB are allowed.' });
  const safeName = `prod_${crypto.randomBytes(12).toString('hex')}.${detected.ext}`;
  const targetPath = path.resolve(UPLOAD_ROOT, safeName);
  if (!targetPath.startsWith(UPLOAD_ROOT + path.sep)) {
    return res.status(400).json({ error: 'Invalid upload path.' });
  }
  await fs.promises.writeFile(targetPath, req.file.buffer);
  const publicUrl = `${PUBLIC_ORIGIN}/uploads/${safeName}`;
  await pool.query('UPDATE products SET image_url = $1, updated_at = NOW() WHERE id = $2', [publicUrl, req.params.id]);
  await recordAudit(req.adminActor, 'UPLOAD_PRODUCT_IMAGE', 'product', req.params.id, { image_url: publicUrl });
  await broadcastCatalogSync('product_updated', { product_id: req.params.id });
  res.json({ image_url: publicUrl, message: 'Image uploaded and synced.' });
});

admin.patch('/inventory/:id', requireAdminPermission('inventory:write'), async (req, res) => {
  const nextStock = Number(req.body.stock_quantity);
  if (!Number.isInteger(nextStock) || nextStock < 0) {
    return res.status(400).json({ error: 'Stock quantity must be a non-negative integer.' });
  }
  const { rows } = await pool.query(
    'UPDATE products SET stock_quantity = $1, updated_at = NOW() WHERE id = $2 RETURNING *',
    [nextStock, req.params.id]
  );
  if (!rows[0]) return res.status(404).json({ error: 'Product not found' });
  await pool.query(
    'INSERT INTO inventory_movements (product_id, delta, resulting_stock, reason, actor_user_id) VALUES ($1, 0, $2, $3, $4)',
    [req.params.id, nextStock, String(req.body.reason || 'Admin adjustment'), req.adminActor.id]
  );
  await recordAudit(req.adminActor, 'ADJUST_INVENTORY', 'product', req.params.id, { stock_quantity: nextStock });
  await broadcastCatalogSync('inventory_changed', { product_id: req.params.id, stock_quantity: nextStock });
  res.json(formatProductRow(rows[0]));
});

admin.get('/categories', async (_req, res) => {
  const { rows } = await pool.query('SELECT * FROM categories ORDER BY sort_order ASC, name ASC');
  res.json(rows);
});

admin.post('/categories', requireAdminPermission('categories:write'), async (req, res) => {
  const { rows } = await pool.query(
    'INSERT INTO categories (slug, name, sort_order, is_visible) VALUES ($1, $2, $3, $4) RETURNING *',
    [String(req.body.slug).toUpperCase(), String(req.body.name), Number(req.body.sort_order || 0), req.body.is_visible !== false]
  );
  await recordAudit(req.adminActor, 'CREATE_CATEGORY', 'category', rows[0].id);
  await broadcastCatalogSync('category_changed', {});
  res.status(201).json(rows[0]);
});

admin.get('/banners', async (_req, res) => {
  const { rows } = await pool.query('SELECT * FROM promotional_banners ORDER BY sort_order ASC, created_at DESC');
  res.json(rows);
});

admin.post('/banners', requireAdminPermission('banners:write'), async (req, res) => {
  const b = req.body;
  const { rows } = await pool.query(
    `INSERT INTO promotional_banners (eyebrow, headline, price_highlight, subtitle, cta_label, badge_text, linked_product_id, linked_category, image_url, active)
     VALUES ($1,$2,$3,$4,$5,$6,$7,$8,$9,$10) RETURNING *`,
    [b.eyebrow || '', b.headline, b.price_highlight || '', b.subtitle || '', b.cta_label || 'Shop Now', b.badge_text || '', b.linked_product_id || null, b.linked_category || null, b.image_url || null, b.active !== false]
  );
  await recordAudit(req.adminActor, 'CREATE_BANNER', 'banner', rows[0].id);
  await broadcastCatalogSync('banner_changed', { banner_id: rows[0].id });
  res.status(201).json(rows[0]);
});

admin.get('/orders', requireAdminPermission('orders:read'), async (_req, res) => {
  const { rows } = await pool.query(`
    SELECT o.*,
           (SELECT STRING_AGG(oi.quantity || 'x ' || oi.product_name, ', ') FROM order_items oi WHERE oi.order_id = o.id) AS items_summary
    FROM orders o ORDER BY o.created_at DESC LIMIT 100
  `);
  res.json(rows.map((o) => ({
    order_number: o.order_number,
    customer_name: o.customer_name,
    customer_phone: o.customer_phone,
    items_summary: o.items_summary || '',
    total_inr: o.total_inr,
    payment_method: o.payment_method,
    payment_status: o.payment_status,
    status: o.status,
    shipping_address: `${o.delivery_address}, ${o.city}`,
    pincode: o.pincode,
    courier_name: o.courier_name,
    tracking_number: o.tracking_number,
    created_at: o.created_at
  })));
});

admin.patch('/orders/:orderNumber/status', requireAdminPermission('orders:write'), async (req, res) => {
  const allowed = ['PENDING', 'CONFIRMED', 'PROCESSING', 'SHIPPED', 'DELIVERED', 'CANCELLED', 'REFUNDED'];
  const status = String(req.body.status || '').toUpperCase();
  if (!allowed.includes(status)) return res.status(400).json({ error: 'Invalid order status' });
  const { rows } = await pool.query(
    `UPDATE orders SET status = $1,
       courier_name = COALESCE($2, courier_name),
       tracking_number = COALESCE($3, tracking_number),
       courier_note = COALESCE($4, courier_note),
       updated_at = NOW()
     WHERE UPPER(order_number) = UPPER($5) RETURNING *`,
    [status, req.body.courier_name || null, req.body.tracking_number || null, req.body.note || null, req.params.orderNumber]
  );
  if (!rows[0]) return res.status(404).json({ error: 'Order not found' });
  await recordAudit(req.adminActor, 'UPDATE_ORDER_STATUS', 'order', rows[0].order_number, { status });
  res.json({ order_number: rows[0].order_number, status: rows[0].status, payment_status: rows[0].payment_status });
});

admin.get('/customers', requireAdminPermission('customers:read'), async (_req, res) => {
  const { rows } = await pool.query(`
    SELECT u.id, u.full_name, u.email, u.phone, u.role, u.created_at,
           COUNT(o.id)::int AS orders_count,
           COALESCE(SUM(o.total_inr), 0)::int AS total_spent_inr
    FROM users u LEFT JOIN orders o ON o.user_id = u.id
    GROUP BY u.id ORDER BY u.created_at DESC LIMIT 100
  `);
  res.json(rows);
});

admin.get('/coupons', async (_req, res) => {
  const { rows } = await pool.query('SELECT * FROM coupons ORDER BY created_at DESC');
  res.json(rows);
});

admin.post('/coupons', requireAdminPermission('coupons:write'), async (req, res) => {
  const b = req.body;
  const { rows } = await pool.query(
    `INSERT INTO coupons (code, discount_type, discount_value, min_order_inr, usage_limit, expires_at, active)
     VALUES ($1,$2,$3,$4,$5,$6,$7) RETURNING *`,
    [String(b.code).trim().toUpperCase(), b.discount_type === 'FLAT' ? 'FLAT' : 'PERCENT', Number(b.discount_value), Number(b.min_order_inr || 0), b.usage_limit || null, b.expires_at || null, b.active !== false]
  );
  await recordAudit(req.adminActor, 'CREATE_COUPON', 'coupon', rows[0].code);
  res.status(201).json(rows[0]);
});

admin.patch('/coupons/:id/toggle', requireAdminPermission('coupons:write'), async (req, res) => {
  const { rows } = await pool.query('UPDATE coupons SET active = NOT active WHERE id = $1 RETURNING *', [req.params.id]);
  if (!rows[0]) return res.status(404).json({ error: 'Coupon not found' });
  await recordAudit(req.adminActor, 'TOGGLE_COUPON', 'coupon', rows[0].code, { active: rows[0].active });
  res.json(rows[0]);
});

admin.get('/authenticity-batches', async (_req, res) => {
  const { rows } = await pool.query('SELECT * FROM authenticity_batches ORDER BY created_at DESC');
  res.json(rows);
});

admin.post('/authenticity-batches', requireAdminPermission('products:write'), async (req, res) => {
  const { rows } = await pool.query(
    'INSERT INTO authenticity_batches (batch_code, product_name, importer_name, active) VALUES ($1,$2,$3,$4) RETURNING *',
    [String(req.body.batch_code).trim().toUpperCase(), String(req.body.product_name), String(req.body.importer_name || 'Muscle Tonik Importer'), req.body.active !== false]
  );
  await recordAudit(req.adminActor, 'REGISTER_BATCH', 'authenticity_batch', rows[0].batch_code);
  res.status(201).json(rows[0]);
});

admin.post('/notifications/broadcast', requireAdminPermission('notifications:write'), async (req, res) => {
  await pool.query(
    'INSERT INTO notifications (user_id, title, body, category, product_id) VALUES (NULL, $1, $2, $3, $4)',
    [String(req.body.title), String(req.body.body), String(req.body.category || 'OFFER'), req.body.product_id || null]
  );
  await recordAudit(req.adminActor, 'BROADCAST_NOTIFICATION', 'notification', 'all', { title: req.body.title });
  res.json({ success: true, message: 'Broadcast published to website & Android notification feeds.' });
});

admin.get('/settings', requireAdminPermission('*'), async (_req, res) => {
  const { rows } = await pool.query('SELECT free_shipping_threshold_inr, flat_shipping_fee_inr, cod_enabled, cod_pin_prefix_start, cod_pin_prefix_end, gst_percent, store_support_phone FROM store_settings WHERE id = 1');
  res.json(rows[0]);
});

admin.patch('/settings', requireAdminPermission('*'), async (req, res) => {
  const b = req.body;
  const { rows } = await pool.query(
    `UPDATE store_settings SET
       free_shipping_threshold_inr = COALESCE($1, free_shipping_threshold_inr),
       flat_shipping_fee_inr = COALESCE($2, flat_shipping_fee_inr),
       cod_enabled = COALESCE($3, cod_enabled),
       cod_pin_prefix_start = COALESCE($4, cod_pin_prefix_start),
       cod_pin_prefix_end = COALESCE($5, cod_pin_prefix_end),
       gst_percent = COALESCE($6, gst_percent),
       store_support_phone = COALESCE($7, store_support_phone),
       updated_at = NOW()
     WHERE id = 1 RETURNING free_shipping_threshold_inr, flat_shipping_fee_inr, cod_enabled, cod_pin_prefix_start, cod_pin_prefix_end, gst_percent, store_support_phone`,
    [b.free_shipping_threshold_inr, b.flat_shipping_fee_inr, b.cod_enabled, b.cod_pin_prefix_start, b.cod_pin_prefix_end, b.gst_percent, b.store_support_phone]
  );
  await recordAudit(req.adminActor, 'UPDATE_SETTINGS', 'store_settings', '1');
  res.json(rows[0]);
});

admin.get('/audit-logs', async (_req, res) => {
  const { rows } = await pool.query('SELECT id, actor_email, action, entity_type, entity_id, created_at FROM admin_audit_logs ORDER BY created_at DESC LIMIT 50');
  res.json(rows);
});

api.use('/admin', admin);
app.use('/api/v1', api);
app.use('/uploads', express.static(UPLOAD_ROOT, { dotfiles: 'deny', index: false }));
app.use('/admin', express.static(path.join(__dirname, 'public', 'admin')));
app.use('/sdk', express.static(path.join(__dirname, 'public')));

app.listen(PORT, '127.0.0.1', () => {
  console.log(`Muscle Tonik Central API listening on 127.0.0.1:${PORT} (proxied at ${PUBLIC_ORIGIN}/api/v1/)`);
});
