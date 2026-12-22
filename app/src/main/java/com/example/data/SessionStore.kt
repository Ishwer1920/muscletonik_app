package com.example.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private val Context.sessionDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "muscletonik_secure_session_prefs"
)

data class SavedWebAccount(
    val identifier: String,
    val fullName: String,
    val roleLabel: String = "Member",
    val syncedViaWebManager: Boolean = false
)

data class StoredSession(
    val accessToken: String = "",
    val refreshToken: String = "",
    val isSignedIn: Boolean = false,
    val isVpsVerifiedSession: Boolean = false,
    val role: UserRole = UserRole.CUSTOMER,
    val permissions: Set<String> = emptySet(),
    val email: String = "",
    val fullName: String = "",
    val phone: String = "",
    val memberId: String = "",
    val passToken: String? = null,
    val tier: String = "Member",
    val rewardPoints: Int = 0,
    val addressLine: String = "",
    val city: String = "Jalandhar",
    val state: String = "Punjab",
    val pincode: String = "144003",
    val recentSearches: List<String> = emptyList(),
    val savedAccounts: List<SavedWebAccount> = emptyList()
)

/**
 * Encrypts sensitive session access & refresh tokens at rest using an Android Keystore-backed AES-256-GCM key.
 * Passwords and payment gateway secrets are NEVER persisted locally.
 */
private object SecureTokenCipher {
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "muscletonik_auth_token_aes_key"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_TAG_BITS = 128

    private fun getOrCreateKey(): SecretKey? {
        return try {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
            if (existing != null) return existing

            val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
            val spec = KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
            keyGenerator.init(spec)
            keyGenerator.generateKey()
        } catch (_: Throwable) {
            null
        }
    }

    fun encrypt(plainText: String): String {
        if (plainText.isBlank()) return ""
        val key = getOrCreateKey() ?: return ""
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val iv = cipher.iv
            val encrypted = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
            val combined = ByteArray(1 + iv.size + encrypted.size)
            combined[0] = iv.size.toByte()
            System.arraycopy(iv, 0, combined, 1, iv.size)
            System.arraycopy(encrypted, 0, combined, 1 + iv.size, encrypted.size)
            "ks1:" + Base64.encodeToString(combined, Base64.NO_WRAP)
        } catch (_: Throwable) {
            ""
        }
    }

    fun decrypt(storedValue: String): String {
        if (storedValue.isBlank()) return ""
        if (!storedValue.startsWith("ks1:")) return ""
        val key = getOrCreateKey() ?: return ""
        return try {
            val combined = Base64.decode(storedValue.removePrefix("ks1:"), Base64.NO_WRAP)
            if (combined.size < 2) return ""
            val ivLen = combined[0].toInt() and 0xFF
            if (combined.size <= 1 + ivLen) return ""
            val iv = combined.copyOfRange(1, 1 + ivLen)
            val cipherBytes = combined.copyOfRange(1 + ivLen, combined.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
        } catch (_: Throwable) {
            ""
        }
    }
}

class SessionStore(private val context: Context) {

    private object Keys {
        val ENCRYPTED_ACCESS_TOKEN = stringPreferencesKey("enc_access_token")
        val ENCRYPTED_REFRESH_TOKEN = stringPreferencesKey("enc_refresh_token")
        val ENCRYPTED_SESSION_COOKIES = stringPreferencesKey("enc_session_cookies")
        val IS_SIGNED_IN = booleanPreferencesKey("is_signed_in")
        val IS_VPS_VERIFIED = booleanPreferencesKey("is_vps_verified")
        val USER_ROLE = stringPreferencesKey("user_role")
        val USER_PERMISSIONS = stringPreferencesKey("user_permissions")
        val EMAIL = stringPreferencesKey("email")
        val FULL_NAME = stringPreferencesKey("full_name")
        val PHONE = stringPreferencesKey("phone")
        val MEMBER_ID = stringPreferencesKey("member_id")
        val PASS_TOKEN = stringPreferencesKey("pass_token")
        val TIER = stringPreferencesKey("tier")
        val REWARD_POINTS = intPreferencesKey("reward_points")
        val ADDRESS_LINE = stringPreferencesKey("address_line")
        val CITY = stringPreferencesKey("city")
        val STATE = stringPreferencesKey("state")
        val PINCODE = stringPreferencesKey("pincode")
        val RECENT_SEARCHES = stringPreferencesKey("recent_searches")
        val ENCRYPTED_SAVED_ACCOUNTS = stringPreferencesKey("enc_saved_accounts")
    }

    val sessionFlow: Flow<StoredSession> = context.sessionDataStore.data.map { prefs ->
        val decryptedToken = SecureTokenCipher.decrypt(prefs[Keys.ENCRYPTED_ACCESS_TOKEN].orEmpty())
        val decryptedRefresh = SecureTokenCipher.decrypt(prefs[Keys.ENCRYPTED_REFRESH_TOKEN].orEmpty())
        val decryptedCookies = SecureTokenCipher.decrypt(prefs[Keys.ENCRYPTED_SESSION_COOKIES].orEmpty())
        val hasCredential = decryptedToken.isNotBlank() || decryptedCookies.isNotBlank()
        val rawSearches = prefs[Keys.RECENT_SEARCHES].orEmpty()
        val recentList = if (rawSearches.isBlank()) {
            emptyList()
        } else {
            rawSearches.split("|").map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(6)
        }
        val isVerifiedSession = (prefs[Keys.IS_VPS_VERIFIED] ?: false) && hasCredential
        val role = if (isVerifiedSession) UserRole.fromApi(prefs[Keys.USER_ROLE]) else UserRole.CUSTOMER
        val permissions = if (isVerifiedSession) {
            prefs[Keys.USER_PERMISSIONS].orEmpty()
                .split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toSet()
        } else {
            emptySet()
        }

        StoredSession(
            accessToken = decryptedToken,
            refreshToken = decryptedRefresh,
            isSignedIn = (prefs[Keys.IS_SIGNED_IN] ?: false) && hasCredential,
            isVpsVerifiedSession = isVerifiedSession,
            role = role,
            permissions = permissions,
            email = prefs[Keys.EMAIL].orEmpty(),
            fullName = prefs[Keys.FULL_NAME].orEmpty(),
            phone = prefs[Keys.PHONE].orEmpty(),
            memberId = prefs[Keys.MEMBER_ID].orEmpty(),
            passToken = prefs[Keys.PASS_TOKEN],
            tier = prefs[Keys.TIER] ?: "Member",
            rewardPoints = prefs[Keys.REWARD_POINTS] ?: 0,
            addressLine = prefs[Keys.ADDRESS_LINE].orEmpty(),
            city = prefs[Keys.CITY] ?: "Jalandhar",
            state = prefs[Keys.STATE] ?: "Punjab",
            pincode = prefs[Keys.PINCODE] ?: "144003",
            recentSearches = recentList,
            savedAccounts = parseSavedAccounts(
                SecureTokenCipher.decrypt(prefs[Keys.ENCRYPTED_SAVED_ACCOUNTS].orEmpty())
            )
        )
    }

    private fun parseSavedAccounts(rawJson: String): List<SavedWebAccount> {
        if (rawJson.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(rawJson)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("identifier").trim()
                    if (id.isNotBlank()) {
                        add(
                            SavedWebAccount(
                                identifier = id,
                                fullName = obj.optString("fullName").ifBlank { "Muscle Tonik Member" },
                                roleLabel = obj.optString("roleLabel").ifBlank { "Member" },
                                syncedViaWebManager = obj.optBoolean("syncedViaWebManager", false)
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun serializeSavedAccounts(accounts: List<SavedWebAccount>): String {
        val arr = JSONArray()
        accounts.distinctBy { it.identifier.lowercase() }.take(8).forEach { acct ->
            arr.put(
                JSONObject().apply {
                    put("identifier", acct.identifier)
                    put("fullName", acct.fullName)
                    put("roleLabel", acct.roleLabel)
                    put("syncedViaWebManager", acct.syncedViaWebManager)
                }
            )
        }
        return arr.toString()
    }

    suspend fun getAccessToken(): String {
        val encrypted = context.sessionDataStore.data.first()[Keys.ENCRYPTED_ACCESS_TOKEN].orEmpty()
        return SecureTokenCipher.decrypt(encrypted)
    }

    suspend fun getRefreshToken(): String {
        val encrypted = context.sessionDataStore.data.first()[Keys.ENCRYPTED_REFRESH_TOKEN].orEmpty()
        return SecureTokenCipher.decrypt(encrypted)
    }

    suspend fun getStoredCookiesJson(): String {
        val encrypted = context.sessionDataStore.data.first()[Keys.ENCRYPTED_SESSION_COOKIES].orEmpty()
        return SecureTokenCipher.decrypt(encrypted)
    }

    suspend fun saveStoredCookiesJson(rawJson: String) {
        val encrypted = if (rawJson.isBlank()) "" else SecureTokenCipher.encrypt(rawJson)
        context.sessionDataStore.edit { prefs ->
            if (encrypted.isBlank()) {
                prefs.remove(Keys.ENCRYPTED_SESSION_COOKIES)
            } else {
                prefs[Keys.ENCRYPTED_SESSION_COOKIES] = encrypted
            }
        }
    }

    suspend fun hasActiveSessionCredential(): Boolean {
        val prefs = context.sessionDataStore.data.first()
        val token = SecureTokenCipher.decrypt(prefs[Keys.ENCRYPTED_ACCESS_TOKEN].orEmpty())
        val cookies = SecureTokenCipher.decrypt(prefs[Keys.ENCRYPTED_SESSION_COOKIES].orEmpty())
        return token.isNotBlank() || cookies.isNotBlank()
    }

    suspend fun updateTokens(accessToken: String, refreshToken: String?) {
        val encAccess = SecureTokenCipher.encrypt(accessToken)
        context.sessionDataStore.edit { prefs ->
            if (encAccess.isNotBlank()) {
                prefs[Keys.ENCRYPTED_ACCESS_TOKEN] = encAccess
                prefs[Keys.IS_SIGNED_IN] = true
                prefs[Keys.IS_VPS_VERIFIED] = true
            }
            if (!refreshToken.isNullOrBlank()) {
                val encRefresh = SecureTokenCipher.encrypt(refreshToken)
                if (encRefresh.isNotBlank()) {
                    prefs[Keys.ENCRYPTED_REFRESH_TOKEN] = encRefresh
                }
            }
        }
    }

    suspend fun saveAuthenticatedSession(
        accessToken: String,
        refreshToken: String? = null,
        isVpsVerified: Boolean,
        hasCookieSession: Boolean = false,
        role: UserRole = UserRole.CUSTOMER,
        permissions: Set<String> = emptySet(),
        email: String,
        fullName: String,
        phone: String,
        memberId: String,
        passToken: String?,
        tier: String,
        rewardPoints: Int
    ) {
        val encrypted = SecureTokenCipher.encrypt(accessToken)
        val encryptedRefresh = refreshToken?.takeIf { it.isNotBlank() }?.let { SecureTokenCipher.encrypt(it) }.orEmpty()
        val hasCred = encrypted.isNotBlank() || hasCookieSession
        context.sessionDataStore.edit { prefs ->
            if (encrypted.isNotBlank()) {
                prefs[Keys.ENCRYPTED_ACCESS_TOKEN] = encrypted
            } else {
                prefs.remove(Keys.ENCRYPTED_ACCESS_TOKEN)
            }
            if (encryptedRefresh.isNotBlank()) {
                prefs[Keys.ENCRYPTED_REFRESH_TOKEN] = encryptedRefresh
            }
            prefs[Keys.IS_SIGNED_IN] = hasCred
            prefs[Keys.IS_VPS_VERIFIED] = isVpsVerified && hasCred
            prefs[Keys.USER_ROLE] = if (isVpsVerified && hasCred) role.apiValue else UserRole.CUSTOMER.apiValue
            prefs[Keys.USER_PERMISSIONS] = if (isVpsVerified && hasCred) permissions.joinToString(",") else ""
            prefs[Keys.EMAIL] = email
            prefs[Keys.FULL_NAME] = fullName
            prefs[Keys.PHONE] = phone
            prefs[Keys.MEMBER_ID] = memberId
            if (!passToken.isNullOrBlank()) {
                prefs[Keys.PASS_TOKEN] = passToken
            }
            prefs[Keys.TIER] = tier
            prefs[Keys.REWARD_POINTS] = rewardPoints

            val primaryId = email.ifBlank { phone }.trim()
            if (primaryId.isNotBlank() && hasCred) {
                val existing = parseSavedAccounts(
                    SecureTokenCipher.decrypt(prefs[Keys.ENCRYPTED_SAVED_ACCOUNTS].orEmpty())
                ).filterNot { it.identifier.equals(primaryId, ignoreCase = true) }
                val updated = listOf(
                    SavedWebAccount(
                        identifier = primaryId,
                        fullName = fullName.ifBlank { "Muscle Tonik Member" },
                        roleLabel = role.displayName,
                        syncedViaWebManager = true
                    )
                ) + existing
                val encAccounts = SecureTokenCipher.encrypt(serializeSavedAccounts(updated))
                if (encAccounts.isNotBlank()) {
                    prefs[Keys.ENCRYPTED_SAVED_ACCOUNTS] = encAccounts
                }
            }
        }
    }

    suspend fun removeSavedAccount(identifier: String) {
        val clean = identifier.trim()
        if (clean.isBlank()) return
        context.sessionDataStore.edit { prefs ->
            val remaining = parseSavedAccounts(
                SecureTokenCipher.decrypt(prefs[Keys.ENCRYPTED_SAVED_ACCOUNTS].orEmpty())
            ).filterNot { it.identifier.equals(clean, ignoreCase = true) }
            if (remaining.isEmpty()) {
                prefs.remove(Keys.ENCRYPTED_SAVED_ACCOUNTS)
            } else {
                val enc = SecureTokenCipher.encrypt(serializeSavedAccounts(remaining))
                if (enc.isNotBlank()) {
                    prefs[Keys.ENCRYPTED_SAVED_ACCOUNTS] = enc
                }
            }
        }
    }

    suspend fun updateRoleAndProfileFromServer(
        role: UserRole,
        permissions: Set<String>,
        email: String,
        fullName: String,
        phone: String,
        memberId: String,
        passToken: String?,
        tier: String,
        rewardPoints: Int
    ) {
        context.sessionDataStore.edit { prefs ->
            prefs[Keys.USER_ROLE] = role.apiValue
            prefs[Keys.USER_PERMISSIONS] = permissions.joinToString(",")
            if (email.isNotBlank()) prefs[Keys.EMAIL] = email
            if (fullName.isNotBlank()) prefs[Keys.FULL_NAME] = fullName
            if (phone.isNotBlank()) prefs[Keys.PHONE] = phone
            if (memberId.isNotBlank()) prefs[Keys.MEMBER_ID] = memberId
            if (!passToken.isNullOrBlank()) prefs[Keys.PASS_TOKEN] = passToken
            if (tier.isNotBlank()) prefs[Keys.TIER] = tier
            prefs[Keys.REWARD_POINTS] = rewardPoints
        }
    }

    suspend fun savePassToken(passToken: String) {
        context.sessionDataStore.edit { prefs ->
            prefs[Keys.PASS_TOKEN] = passToken
        }
    }

    suspend fun updateProfile(
        fullName: String,
        phone: String,
        email: String,
        addressLine: String,
        city: String,
        state: String,
        pincode: String
    ) {
        context.sessionDataStore.edit { prefs ->
            prefs[Keys.FULL_NAME] = fullName
            prefs[Keys.PHONE] = phone
            prefs[Keys.EMAIL] = email
            prefs[Keys.ADDRESS_LINE] = addressLine
            prefs[Keys.CITY] = city
            prefs[Keys.STATE] = state
            prefs[Keys.PINCODE] = pincode
        }
    }

    suspend fun updatePincode(pincode: String) {
        context.sessionDataStore.edit { prefs ->
            prefs[Keys.PINCODE] = pincode
        }
    }

    suspend fun recordRecentSearch(query: String) {
        val clean = query.trim().replace("|", "")
        if (clean.length < 2) return
        context.sessionDataStore.edit { prefs ->
            val current = prefs[Keys.RECENT_SEARCHES].orEmpty()
                .split("|")
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.equals(clean, ignoreCase = true) }
            val updated = (listOf(clean) + current).take(6)
            prefs[Keys.RECENT_SEARCHES] = updated.joinToString("|")
        }
    }

    suspend fun clearRecentSearches() {
        context.sessionDataStore.edit { prefs ->
            prefs.remove(Keys.RECENT_SEARCHES)
        }
    }

    suspend fun signOut() {
        context.sessionDataStore.edit { prefs ->
            prefs.remove(Keys.ENCRYPTED_ACCESS_TOKEN)
            prefs.remove(Keys.ENCRYPTED_REFRESH_TOKEN)
            prefs.remove(Keys.ENCRYPTED_SESSION_COOKIES)
            prefs.remove(Keys.PASS_TOKEN)
            prefs.remove(Keys.USER_ROLE)
            prefs.remove(Keys.USER_PERMISSIONS)
            prefs[Keys.IS_SIGNED_IN] = false
            prefs[Keys.IS_VPS_VERIFIED] = false
            prefs.remove(Keys.EMAIL)
            prefs.remove(Keys.MEMBER_ID)
            prefs[Keys.REWARD_POINTS] = 0
        }
    }
}
