package com.leancelot.financeup.core.result

import android.content.Context
import com.leancelot.financeup.R
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/**
 * Contrato tipado de resultado para todas as operacoes de repositorio, rede, banco e parser.
 * Impede que excecoes nao tratadas quebrem a UI ou vazem detalhes internos.
 */
sealed interface AppResult<out T> {
  data class Success<T>(val data: T) : AppResult<T>

  /** [detail] é o detalhe técnico seguro (sem token/dados), quando houver. */
  data class Error(val error: AppError, val detail: String? = null) : AppResult<Nothing>
}

sealed interface AppError {
  data object NetworkUnavailable : AppError
  data object AuthRequired : AppError
  data object AuthExpired : AppError
  data object DrivePermissionDenied : AppError
  data object BackupCorrupted : AppError
  data object DatabaseFailure : AppError
  data class Validation(val field: ValidationField) : AppError
  data object RateLimited : AppError
  data object Unknown : AppError
}

enum class ValidationField {
  AMOUNT,
  TITLE,
}

fun AppError.toUserMessage(context: Context): String =
  when (this) {
    AppError.NetworkUnavailable -> context.getString(R.string.error_network_unavailable)
    AppError.AuthRequired -> context.getString(R.string.error_auth_required)
    AppError.AuthExpired -> context.getString(R.string.error_auth_expired)
    AppError.DrivePermissionDenied -> context.getString(R.string.error_drive_permission)
    AppError.BackupCorrupted -> context.getString(R.string.error_drive_backup_corrupted)
    AppError.DatabaseFailure -> context.getString(R.string.error_database)
    is AppError.Validation ->
      when (field) {
        ValidationField.AMOUNT -> context.getString(R.string.error_validation_amount)
        ValidationField.TITLE -> context.getString(R.string.error_validation_title)
      }
    AppError.RateLimited -> context.getString(R.string.error_network_unavailable)
    AppError.Unknown -> context.getString(R.string.error_unknown)
  }

/**
 * Executa uma operacao suspensa capturando excecoes conhecidas e propagando CancellationException.
 */
suspend inline fun <T> safeSuspendCall(
  crossinline onErrorLog: (Throwable) -> Unit = {},
  crossinline block: suspend () -> T,
): AppResult<T> {
  return try {
    AppResult.Success(block())
  } catch (ce: CancellationException) {
    throw ce
  } catch (e: HttpException) {
    onErrorLog(e)
    AppResult.Error(
      when (e.code()) {
        401 -> AppError.AuthExpired
        403 -> AppError.DrivePermissionDenied
        429 -> AppError.RateLimited
        else -> AppError.NetworkUnavailable
      }
    )
  } catch (e: UnknownHostException) {
    onErrorLog(e)
    AppResult.Error(AppError.NetworkUnavailable)
  } catch (e: SocketTimeoutException) {
    onErrorLog(e)
    AppResult.Error(AppError.NetworkUnavailable)
  } catch (e: IOException) {
    onErrorLog(e)
    AppResult.Error(AppError.NetworkUnavailable)
  } catch (t: Throwable) {
    onErrorLog(t)
    AppResult.Error(AppError.Unknown)
  }
}
