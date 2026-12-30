package com.alex.gestor3d.data.remote

import android.app.Activity
import android.content.Context
import android.content.Intent
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import com.alex.gestor3d.config.AppConfig
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.tasks.await

data class GoogleUserInfo(
    val email: String,
    val displayName: String
)

sealed class DriveAuthState {
    data class Authorized(val accessToken: String) : DriveAuthState()
    data class NeedsResolution(val intentSender: android.app.PendingIntent) : DriveAuthState()
    data class Error(val message: String) : DriveAuthState()
}

class GoogleAuthManager(private val context: Context) {

    private val credentialManager = CredentialManager.create(context)
    private val driveScope = Scope("https://www.googleapis.com/auth/drive.appdata")

    suspend fun signInWithGoogle(activity: Activity): Result<GoogleUserInfo> {
        return try {
            if (!AppConfig.isGoogleClientIdConfigured()) {
                return Result.failure(
                    IllegalStateException(
                        "WEB_CLIENT_ID não configurado em AppConfig.kt"
                    )
                )
            }

            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(AppConfig.GOOGLE_WEB_CLIENT_ID)
                .setAutoSelectEnabled(true)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()

            val result = credentialManager.getCredential(
                request = request,
                context = activity
            )

            val credential = result.credential
            val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
            Result.success(
                GoogleUserInfo(
                    email = googleIdTokenCredential.id,
                    displayName = googleIdTokenCredential.displayName ?: googleIdTokenCredential.id
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun authorizeDriveAppData(): DriveAuthState {
        return try {
            val authRequest = AuthorizationRequest.builder()
                .setRequestedScopes(listOf(driveScope))
                .build()

            val result: AuthorizationResult = Identity.getAuthorizationClient(context)
                .authorize(authRequest)
                .await()

            if (result.hasResolution()) {
                val pendingIntent = result.pendingIntent
                if (pendingIntent != null) {
                    DriveAuthState.NeedsResolution(pendingIntent)
                } else {
                    DriveAuthState.Error("PendingIntent nulo para autorização do Drive")
                }
            } else {
                val token = result.accessToken
                if (!token.isNullOrBlank()) {
                    DriveAuthState.Authorized(token)
                } else {
                    DriveAuthState.Error("Token de acesso do Drive não obtido")
                }
            }
        } catch (e: Exception) {
            DriveAuthState.Error(e.message ?: "Erro ao autorizar Google Drive")
        }
    }

    fun extractTokenFromActivityResult(data: Intent?): String? {
        if (data == null) return null
        return try {
            val result = Identity.getAuthorizationClient(context)
                .getAuthorizationResultFromIntent(data)
            result.accessToken
        } catch (_: Exception) {
            null
        }
    }

    suspend fun signOut() {
        try {
            credentialManager.clearCredentialState(ClearCredentialStateRequest())
        } catch (_: Exception) {
        }
    }
}
