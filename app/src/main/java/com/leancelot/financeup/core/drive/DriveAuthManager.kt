package com.leancelot.financeup.core.drive

import android.app.Activity
import android.content.Context
import android.content.Intent
import androidx.activity.result.IntentSenderRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.leancelot.financeup.BuildConfig
import com.leancelot.financeup.core.result.AppError
import com.leancelot.financeup.core.result.AppResult
import com.leancelot.financeup.core.security.SafeLogger
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Scope
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

sealed interface DriveAuthorizationState {
  data class Authorized(val accessToken: String) : DriveAuthorizationState
  data class NeedsConsent(val intentSenderRequest: IntentSenderRequest) : DriveAuthorizationState
}

/**
 * Gerencia autenticacao Google via Credential Manager e autorizacao de escopo minimo
 * do Google Drive (drive.file) via AuthorizationClient sem persistir tokens em disco.
 */
class DriveAuthManager(private val context: Context) {

  companion object {
    const val DRIVE_FILE_SCOPE = "https://www.googleapis.com/auth/drive.file"
  }

  /**
   * Tenta identificar a conta Google via Credential Manager quando GOOGLE_OAUTH_WEB_CLIENT_ID
   * esta configurado. Caso contrario, segue direto para autorizacao OAuth do Drive.
   */
  suspend fun signInWithCredentialManagerIfConfigured(activity: Activity): String? {
    val webClientId = BuildConfig.GOOGLE_OAUTH_WEB_CLIENT_ID.trim()
    if (webClientId.isBlank() || webClientId == "UNSET" || webClientId.startsWith("MY_")) {
      return null
    }

    return try {
      val credentialManager = CredentialManager.create(activity)
      val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(false)
        .setServerClientId(webClientId)
        .setAutoSelectEnabled(true)
        .build()

      val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()

      val response = credentialManager.getCredential(activity, request)
      val credential = response.credential
      if (credential is CustomCredential &&
        credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
      ) {
        val idCredential = GoogleIdTokenCredential.createFrom(credential.data)
        idCredential.id
      } else {
        null
      }
    } catch (ce: CancellationException) {
      throw ce
    } catch (t: Throwable) {
      SafeLogger.w("DriveAuthManager", "Login CredentialManager indisponivel ou cancelado.", t)
      null
    }
  }

  suspend fun requestDriveAuthorization(): AppResult<DriveAuthorizationState> {
    return try {
      val authRequest = AuthorizationRequest.Builder()
        .setRequestedScopes(listOf(Scope(DRIVE_FILE_SCOPE)))
        .build()

      val result = suspendCancellableCoroutine { continuation ->
        Identity.getAuthorizationClient(context)
          .authorize(authRequest)
          .addOnSuccessListener { authResult ->
            if (continuation.isActive) continuation.resume(authResult)
          }
          .addOnFailureListener { exception ->
            if (continuation.isActive) continuation.resumeWithException(exception)
          }
          .addOnCanceledListener {
            if (continuation.isActive) continuation.cancel()
          }
      }

      if (result.hasResolution()) {
        val pendingIntent = result.pendingIntent
          ?: return AppResult.Error(AppError.DrivePermissionDenied)
        val senderRequest = IntentSenderRequest.Builder(pendingIntent.intentSender).build()
        AppResult.Success(DriveAuthorizationState.NeedsConsent(senderRequest))
      } else {
        val token = result.accessToken
        if (token.isNullOrBlank()) {
          AppResult.Error(AppError.AuthRequired)
        } else {
          AppResult.Success(DriveAuthorizationState.Authorized(token))
        }
      }
    } catch (ce: CancellationException) {
      throw ce
    } catch (apiEx: ApiException) {
      SafeLogger.w("DriveAuthManager", "ApiException ao autorizar Drive (code=${apiEx.statusCode}).")
      AppResult.Error(AppError.DrivePermissionDenied)
    } catch (t: Throwable) {
      SafeLogger.w("DriveAuthManager", "Falha controlada ao solicitar acesso ao Drive.", t)
      AppResult.Error(AppError.AuthRequired)
    }
  }

  fun parseTokenFromActivityResult(data: Intent?): AppResult<String> {
    if (data == null) return AppResult.Error(AppError.DrivePermissionDenied)
    return try {
      val result = Identity.getAuthorizationClient(context)
        .getAuthorizationResultFromIntent(data)
      val token = result.accessToken
      if (token.isNullOrBlank()) {
        AppResult.Error(AppError.DrivePermissionDenied)
      } else {
        AppResult.Success(token)
      }
    } catch (t: Throwable) {
      SafeLogger.w("DriveAuthManager", "Nao foi possivel concluir a autorizacao do Drive.", t)
      AppResult.Error(AppError.DrivePermissionDenied)
    }
  }
}
