package com.example.auth

import android.content.Context
import android.content.MutableContextWrapper
import androidx.credentials.CreatePasswordRequest
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetPasswordOption
import androidx.credentials.PasswordCredential
import androidx.credentials.exceptions.CreateCredentialCancellationException
import androidx.credentials.exceptions.CreateCredentialException
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException

sealed class WebCredentialFetchResult {
    data class PasswordFound(val username: String, val password: String) : WebCredentialFetchResult()
    data object Cancelled : WebCredentialFetchResult()
    data object NoSavedCredentials : WebCredentialFetchResult()
    data class Error(val message: String) : WebCredentialFetchResult()
}

/**
 * Integrates Jetpack Credential Manager to securely read and save Muscle Tonik
 * email/password credentials synced with Google Password Manager & mobile Chrome.
 * Passwords are never stored in app preferences or plain text.
 */
object WebCredentialSyncHelper {

    suspend fun fetchSavedWebPassword(
        activityContext: Context,
        allowedUserIds: Set<String> = emptySet()
    ): WebCredentialFetchResult {
        val credentialManager = CredentialManager.create(activityContext)
        val passwordOption = if (allowedUserIds.isEmpty()) {
            GetPasswordOption()
        } else {
            GetPasswordOption(allowedUserIds = allowedUserIds)
        }
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(passwordOption)
            .build()

        return try {
            val response = credentialManager.getCredential(
                context = MutableContextWrapper(activityContext),
                request = request
            )
            val credential = response.credential
            if (credential is PasswordCredential &&
                credential.id.isNotBlank() &&
                credential.password.isNotBlank()
            ) {
                WebCredentialFetchResult.PasswordFound(
                    username = credential.id.trim(),
                    password = credential.password
                )
            } else {
                WebCredentialFetchResult.NoSavedCredentials
            }
        } catch (_: GetCredentialCancellationException) {
            WebCredentialFetchResult.Cancelled
        } catch (_: NoCredentialException) {
            WebCredentialFetchResult.NoSavedCredentials
        } catch (_: GetCredentialUnsupportedException) {
            WebCredentialFetchResult.Error(
                "Password Manager is not enabled on this device. Sign in with your email and password below."
            )
        } catch (e: GetCredentialException) {
            WebCredentialFetchResult.Error(
                e.errorMessage?.toString()?.takeIf { it.isNotBlank() }
                    ?: "Could not access saved logins from Password Manager right now."
            )
        } catch (_: Throwable) {
            WebCredentialFetchResult.Error(
                "Saved login picker is unavailable on this device. You can still sign in directly below."
            )
        }
    }

    suspend fun saveLoginToPasswordManager(
        activityContext: Context,
        identifier: String,
        password: String
    ): Boolean {
        val cleanId = identifier.trim()
        if (cleanId.isBlank() || password.isBlank()) return false
        val credentialManager = CredentialManager.create(activityContext)
        return try {
            val request = CreatePasswordRequest(id = cleanId, password = password)
            credentialManager.createCredential(
                context = MutableContextWrapper(activityContext),
                request = request
            )
            true
        } catch (_: CreateCredentialCancellationException) {
            false
        } catch (_: CreateCredentialException) {
            false
        } catch (_: Throwable) {
            false
        }
    }
}
