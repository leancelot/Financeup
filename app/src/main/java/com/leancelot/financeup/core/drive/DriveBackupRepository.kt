package com.leancelot.financeup.core.drive

import com.leancelot.financeup.core.datastore.PreferencesRepository
import com.leancelot.financeup.core.model.BackupPayload
import com.leancelot.financeup.core.repository.FinanceRepository
import com.leancelot.financeup.core.result.AppError
import com.leancelot.financeup.core.result.AppResult
import com.leancelot.financeup.core.result.safeSuspendCall
import com.leancelot.financeup.core.security.SafeLogger
import com.squareup.moshi.Moshi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * Orquestra upload e restauracao de backups JSON estruturados no Google Drive.
 */
class DriveBackupRepository(
  private val driveApi: DriveApiService,
  private val authManager: DriveAuthManager,
  private val financeRepository: FinanceRepository,
  private val preferencesRepository: PreferencesRepository,
  moshi: Moshi,
) {
  private val backupAdapter = moshi.adapter(BackupPayload::class.java)

  companion object {
    private const val BACKUP_FILE_NAME = "financeup_backup.json"
    private const val JSON_MIME = "application/json"
  }

  suspend fun performBackupWithToken(accessToken: String): AppResult<Long> {
    val payloadResult = financeRepository.createBackupPayload()
    if (payloadResult is AppResult.Error) return payloadResult
    val payload = (payloadResult as AppResult.Success).data

    val jsonString = try {
      backupAdapter.toJson(payload)
    } catch (t: Throwable) {
      SafeLogger.e("DriveBackupRepo", "Falha ao serializar backup.", t)
      return AppResult.Error(AppError.Unknown)
    }

    val bearer = "Bearer $accessToken"
    val uploadResult = safeSuspendCall(
      onErrorLog = { SafeLogger.w("DriveBackupRepo", "Falha controlada ao enviar backup para o Drive.", it) },
    ) {
      withContext(Dispatchers.IO) {
        val existing = driveApi.findBackupFiles(bearer).files.firstOrNull()
        val metadataJson = """{"name":"$BACKUP_FILE_NAME","mimeType":"$JSON_MIME"}"""
        val metadataPart = MultipartBody.Part.createFormData(
          "metadata",
          null,
          metadataJson.toRequestBody("application/json; charset=utf-8".toMediaType()),
        )
        val mediaPart = MultipartBody.Part.createFormData(
          "file",
          BACKUP_FILE_NAME,
          jsonString.toRequestBody("application/json; charset=utf-8".toMediaType()),
        )

        if (existing != null) {
          driveApi.updateBackupFile(bearer, existing.id, metadataPart, mediaPart)
        } else {
          driveApi.createBackupFile(bearer, metadataPart, mediaPart)
        }
        System.currentTimeMillis()
      }
    }

    if (uploadResult is AppResult.Success) {
      preferencesRepository.recordBackupSuccess(uploadResult.data)
    }
    return uploadResult
  }

  suspend fun performSilentAutoBackup(): AppResult<Long> {
    return when (val auth = authManager.requestDriveAuthorization()) {
      is AppResult.Error -> auth
      is AppResult.Success -> when (val state = auth.data) {
        is DriveAuthorizationState.Authorized -> performBackupWithToken(state.accessToken)
        is DriveAuthorizationState.NeedsConsent -> AppResult.Error(AppError.AuthExpired)
      }
    }
  }

  /**
   * JSON dos dados atuais, para gravar uma cópia local de segurança antes
   * de restaurar (se algo der errado, os dados de antes não se perdem).
   */
  suspend fun localSafetyCopyJson(): AppResult<String> {
    val payloadResult = financeRepository.createBackupPayload()
    if (payloadResult is AppResult.Error) return payloadResult
    return try {
      AppResult.Success(backupAdapter.toJson((payloadResult as AppResult.Success).data))
    } catch (t: Throwable) {
      SafeLogger.e("DriveBackupRepo", "Falha ao serializar copia de seguranca.", t)
      AppResult.Error(AppError.Unknown)
    }
  }

  /**
   * Apaga o arquivo de backup do Drive do usuário. Só é chamado no reset
   * quando a pessoa marca explicitamente essa opção.
   */
  suspend fun deleteBackupWithToken(accessToken: String): AppResult<Unit> {
    val bearer = "Bearer $accessToken"
    return safeSuspendCall(
      onErrorLog = { SafeLogger.w("DriveBackupRepo", "Falha ao apagar backup do Drive.", it) },
    ) {
      withContext(Dispatchers.IO) {
        val existing = driveApi.findBackupFiles(bearer).files.firstOrNull()
        if (existing != null) {
          driveApi.deleteBackupFile(bearer, existing.id)
        }
      }
    }
  }

  suspend fun restoreBackupWithToken(accessToken: String): AppResult<Int> {
    val bearer = "Bearer $accessToken"
    val downloadResult = safeSuspendCall(
      onErrorLog = { SafeLogger.w("DriveBackupRepo", "Falha controlada ao baixar backup do Drive.", it) },
    ) {
      withContext(Dispatchers.IO) {
        val existing = driveApi.findBackupFiles(bearer).files.firstOrNull()
          ?: return@withContext null
        driveApi.downloadBackupFile(bearer, existing.id).use { body ->
          body.string()
        }
      }
    }

    if (downloadResult is AppResult.Error) return downloadResult
    val rawJson = (downloadResult as AppResult.Success).data
      ?: return AppResult.Error(AppError.BackupCorrupted)

    val parsedPayload = try {
      backupAdapter.fromJson(rawJson)
    } catch (t: Throwable) {
      SafeLogger.w("DriveBackupRepo", "JSON de backup invalido ou corrompido.", t)
      null
    } ?: return AppResult.Error(AppError.BackupCorrupted)

    return financeRepository.restoreFromBackupPayload(parsedPayload)
  }
}
