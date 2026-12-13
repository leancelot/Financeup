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
          ?: return AppResult.Error(
            AppError.DrivePermissionDenied,
            DriveFailureDetail(DriveFailureStage.AUTHORIZE, reason = "sem_pending_intent").format(),
          )
        val senderRequest = IntentSenderRequest.Builder(pendingIntent.intentSender).build()
        AppResult.Success(DriveAuthorizationState.NeedsConsent(senderRequest))
      } else {
        val token = result.accessToken
        val granted = result.grantedScopes
        when {
          token.isNullOrBlank() -> AppResult.Error(
            AppError.AuthRequired,
            DriveFailureDetail(DriveFailureStage.AUTHORIZE, reason = "token_ausente").format(),
          )
          // Token sem o escopo do Drive não serve: foi assim que a conta
          // "conectava" mas o backup era recusado sem explicação.
          granted.isNotEmpty() && !DriveDiagnostics.hasDriveScope(granted) ->
            AppResult.Error(
              AppError.DrivePermissionDenied,
              DriveFailureDetail(
                DriveFailureStage.AUTHORIZE,
                reason = "escopo_drive_nao_concedido",
              ).format(),
            )
          else -> AppResult.Success(DriveAuthorizationState.Authorized(token))
        }
      }
    } catch (ce: CancellationException) {
      throw ce
    } catch (apiEx: ApiException) {
      SafeLogger.w("DriveAuthManager", "ApiException ao autorizar Drive (code=${apiEx.statusCode}).")
      AppResult.Error(
        AppError.DrivePermissionDenied,
        DriveFailureDetail(DriveFailureStage.AUTHORIZE, apiExceptionCode = apiEx.statusCode).format(),
      )
    } catch (t: Throwable) {
      SafeLogger.w("DriveAuthManager", "Falha controlada ao solicitar acesso ao Drive.", t)
      AppResult.Error(
        AppError.AuthRequired,
        DriveFailureDetail(
          DriveFailureStage.AUTHORIZE,
          reason = t.javaClass.simpleName,
        ).format(),
      )
    }
  }

  fun parseTokenFromActivityResult(data: Intent?): AppResult<String> {
    if (data == null) {
      return AppResult.Error(
        AppError.DrivePermissionDenied,
        DriveFailureDetail(DriveFailureStage.CONSENT, reason = "resultado_vazio").format(),
      )
    }
    return try {
      val result = Identity.getAuthorizationClient(context)
        .getAuthorizationResultFromIntent(data)
      val token = result.accessToken
      val granted = result.grantedScopes
      when {
        token.isNullOrBlank() -> AppResult.Error(
          AppError.DrivePermissionDenied,
          DriveFailureDetail(DriveFailureStage.CONSENT, reason = "token_ausente").format(),
        )
        granted.isNotEmpty() && !DriveDiagnostics.hasDriveScope(granted) ->
          AppResult.Error(
            AppError.DrivePermissionDenied,
            DriveFailureDetail(
              DriveFailureStage.CONSENT,
              reason = "escopo_drive_nao_concedido",
            ).format(),
          )
        else -> AppResult.Success(token)
      }
    } catch (apiEx: ApiException) {
      SafeLogger.w(
        "DriveAuthManager",
        "ApiException no consentimento do Drive (code=${apiEx.statusCode}).",
      )
      AppResult.Error(
        AppError.DrivePermissionDenied,
        DriveFailureDetail(DriveFailureStage.CONSENT, apiExceptionCode = apiEx.statusCode).format(),
      )
    } catch (t: Throwable) {
      SafeLogger.w("DriveAuthManager", "Nao foi possivel concluir a autorizacao do Drive.", t)
      AppResult.Error(
        AppError.DrivePermissionDenied,
        DriveFailureDetail(DriveFailureStage.CONSENT, reason = t.javaClass.simpleName).format(),
      )
    }
  }
}
