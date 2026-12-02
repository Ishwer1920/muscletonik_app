/**
 * Muscle Tonik Website Synchronization SDK (Drop-in for https://muscletonik.com/)
 * Connects the website storefront to the EXACT SAME /api/v1/ central backend
 * and shared database used by the Android app and Admin Dashboard.
 */
(function (global) {
  'use strict';

  const API_BASE = '/api/v1';
  let accessToken = null; // Kept in memory only (never localStorage)

  async function request(path, options = {}) {
    const headers = {
      'Accept': 'application/json',
      'X-Client-Platform': 'web',
      ...(options.body ? { 'Content-Type': 'application/json' } : {}),
      ...(accessToken ? { 'Authorization': `Bearer ${accessToken}` } : {}),
      ...(options.headers || {})
    };
    const res = await fetch(`${API_BASE}${path}`, { ...options, headers });
    const data = await res.json().catch(() => ({}));
    if (!res.ok) throw new Error(data.error || `HTTP ${res.status}`);
    return data;
  }

  global.MuscleTonikWebSDK = {
    getProducts: (params = {}) => {
      const qs = new URLSearchParams(params).toString();
      return request(`/products${qs ? '?' + qs : ''}`);
    },
    getPromotions: () => request('/promotions'),
    login: async (identifier, password) => {
      const res = await request('/auth/login', {
        method: 'POST',
        body: JSON.stringify({ identifier, password })
      });
      accessToken = res.access_token;
      return res.user;
    },
    register: async (payload) => {
      const res = await request('/auth/register', {
        method: 'POST',
        body: JSON.stringify(payload)
      });
      accessToken = res.access_token;
      return res.user;
    },
    logout: async () => {
      try { await request('/auth/logout', { method: 'POST' }); } finally { accessToken = null; }
    },
    validateCoupon: (code, subtotalInr) =>
      request('/coupons/validate', { method: 'POST', body: JSON.stringify({ code, subtotal_inr: subtotalInr }) }),
    placeOrder: (orderPayload, idempotencyKey) =>
      request('/orders', {
        method: 'POST',
        headers: { 'Idempotency-Key': idempotencyKey || crypto.randomUUID() },
        body: JSON.stringify(orderPayload)
      }),
    trackOrder: (orderNumber) => request(`/orders/${encodeURIComponent(orderNumber)}/track`),
    verifySeal: (batchCode) =>
      request('/verify-seal', { method: 'POST', body: JSON.stringify({ batch_code: batchCode }) }),
    subscribeLiveSync: (onCatalogEvent) => {
      const es = new EventSource(`${API_BASE}/events/catalog-sync`);
      ['product_created', 'product_updated', 'product_archived', 'inventory_changed', 'banner_changed'].forEach((evt) => {
        es.addEventListener(evt, (e) => {
          try { onCatalogEvent(evt, JSON.parse(e.data)); } catch (_err) {}
        });
      });
      return () => es.close();
    }
  };
})(window);
