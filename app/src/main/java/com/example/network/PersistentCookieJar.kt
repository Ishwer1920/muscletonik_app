package com.example.network

import com.example.data.SessionStore
import kotlinx.coroutines.runBlocking
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

/**
 * Shared OkHttp CookieJar that persists the live muscletonik.com HttpOnly session cookies
 * encrypted at rest via SessionStore (Android Keystore AES-256-GCM).
 * Both storefront and admin Retrofit clients share this cookie jar so web and Android
 * share the exact same authenticated session.
 */
class PersistentCookieJar private constructor(
    private val sessionStore: SessionStore
) : CookieJar {

    private val lock = Any()
    private val cookiesByKey = ConcurrentHashMap<String, Cookie>()
    @Volatile
    private var loaded = false

    private fun ensureLoaded() {
        if (loaded) return
        synchronized(lock) {
            if (loaded) return
            val raw = runBlocking { sessionStore.getStoredCookiesJson() }
            if (raw.isNotBlank()) {
                try {
                    val arr = JSONArray(raw)
                    val now = System.currentTimeMillis()
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val expiresAt = obj.optLong("expiresAt", Long.MAX_VALUE)
                        if (expiresAt <= now) continue
                        val builder = Cookie.Builder()
                            .name(obj.optString("name"))
                            .value(obj.optString("value"))
                            .domain(obj.optString("domain"))
                            .path(obj.optString("path", "/"))
                            .expiresAt(expiresAt)
                        if (obj.optBoolean("secure", false)) builder.secure()
                        if (obj.optBoolean("httpOnly", false)) builder.httpOnly()
                        if (obj.optBoolean("hostOnly", false)) {
                            builder.hostOnlyDomain(obj.optString("domain"))
                        }
                        val cookie = runCatching { builder.build() }.getOrNull() ?: continue
                        cookiesByKey[cookieKey(cookie)] = cookie
                    }
                } catch (_: Exception) {
                    // Ignore malformed cache and start clean
                }
            }
            loaded = true
        }
    }

    private fun cookieKey(cookie: Cookie): String =
        "${cookie.domain}|${cookie.path}|${cookie.name}"

    private fun persistLocked() {
        val now = System.currentTimeMillis()
        val arr = JSONArray()
        cookiesByKey.values.forEach { c ->
            if (c.expiresAt <= now) return@forEach
            val obj = JSONObject()
                .put("name", c.name)
                .put("value", c.value)
                .put("domain", c.domain)
                .put("path", c.path)
                .put("expiresAt", c.expiresAt)
                .put("secure", c.secure)
                .put("httpOnly", c.httpOnly)
                .put("hostOnly", c.hostOnly)
            arr.put(obj)
        }
        val serialized = if (arr.length() == 0) "" else arr.toString()
        runBlocking { sessionStore.saveStoredCookiesJson(serialized) }
    }

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        if (cookies.isEmpty()) return
        ensureLoaded()
        synchronized(lock) {
            val now = System.currentTimeMillis()
            for (cookie in cookies) {
                val key = cookieKey(cookie)
                if (cookie.expiresAt <= now || cookie.value.isEmpty()) {
                    cookiesByKey.remove(key)
                } else {
                    cookiesByKey[key] = cookie
                }
            }
            persistLocked()
        }
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        ensureLoaded()
        synchronized(lock) {
            val now = System.currentTimeMillis()
            val matching = mutableListOf<Cookie>()
            val expiredKeys = mutableListOf<String>()
            for ((key, cookie) in cookiesByKey) {
                if (cookie.expiresAt <= now) {
                    expiredKeys.add(key)
                } else if (cookie.matches(url)) {
                    matching.add(cookie)
                }
            }
            if (expiredKeys.isNotEmpty()) {
                expiredKeys.forEach { cookiesByKey.remove(it) }
                persistLocked()
            }
            return matching
        }
    }

    fun hasActiveCookies(): Boolean {
        ensureLoaded()
        synchronized(lock) {
            val now = System.currentTimeMillis()
            return cookiesByKey.values.any { it.expiresAt > now && it.value.isNotBlank() }
        }
    }

    fun clearAll() {
        synchronized(lock) {
            cookiesByKey.clear()
            loaded = true
            runBlocking { sessionStore.saveStoredCookiesJson("") }
        }
    }

    companion object {
        @Volatile
        private var instance: PersistentCookieJar? = null

        fun getInstance(sessionStore: SessionStore): PersistentCookieJar {
            return instance ?: synchronized(this) {
                instance ?: PersistentCookieJar(sessionStore).also { instance = it }
            }
        }
    }
}
