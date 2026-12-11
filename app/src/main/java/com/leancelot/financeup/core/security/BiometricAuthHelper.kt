package com.leancelot.financeup.core.security

import android.app.KeyguardManager
import android.content.Context
import android.os.Build
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

/**
 * Helper seguro para autenticacao por biometria ou credencial do dispositivo (PIN/padrao/senha).
 * Respeita as restricoes da API BiometricPrompt (nao definir negativeButtonText quando DEVICE_CREDENTIAL esta ativo).
 */
object BiometricAuthHelper {

  private fun allowedAuthenticators(): Int {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      BiometricManager.Authenticators.BIOMETRIC_STRONG or
        BiometricManager.Authenticators.BIOMETRIC_WEAK or
        BiometricManager.Authenticators.DEVICE_CREDENTIAL
    } else {
      BiometricManager.Authenticators.BIOMETRIC_WEAK or
        BiometricManager.Authenticators.DEVICE_CREDENTIAL
    }
  }

  fun isDeviceAuthAvailable(context: Context): Boolean {
    val manager = BiometricManager.from(context)
    val biometricResult = runCatching {
      manager.canAuthenticate(allowedAuthenticators())
    }.getOrDefault(BiometricManager.BIOMETRIC_ERROR_UNSUPPORTED)

    if (biometricResult == BiometricManager.BIOMETRIC_SUCCESS) {
      return true
    }

    val keyguard = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
    return keyguard?.isDeviceSecure == true
  }

  fun authenticate(
    activity: FragmentActivity,
    title: String = "Desbloquear financeup",
    subtitle: String = "Confirme sua biometria ou PIN do aparelho para acessar seus dados",
    onSuccess: () -> Unit,
    onError: (String) -> Unit,
  ) {
    if (!isDeviceAuthAvailable(activity)) {
      onError("Configure uma senha, PIN ou biometria nas configurações do celular antes de ativar o bloqueio.")
      return
    }

    val executor = ContextCompat.getMainExecutor(activity)
    val callback = object : BiometricPrompt.AuthenticationCallback() {
      override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
        super.onAuthenticationSucceeded(result)
        onSuccess()
      }

      override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
        super.onAuthenticationError(errorCode, errString)
        val message = if (errorCode == BiometricPrompt.ERROR_USER_CANCELED ||
          errorCode == BiometricPrompt.ERROR_CANCELED
        ) {
          "Autenticação cancelada."
        } else {
          errString.toString().ifBlank { "Não foi possível confirmar sua identidade." }
        }
        onError(message)
      }

      override fun onAuthenticationFailed() {
        super.onAuthenticationFailed()
        // Usuario pode tentar novamente no dialogo do sistema
      }
    }

    val promptInfo = BiometricPrompt.PromptInfo.Builder()
      .setTitle(title)
      .setSubtitle(subtitle)
      .setAllowedAuthenticators(allowedAuthenticators())
      .build()

    runCatching {
      BiometricPrompt(activity, executor, callback).authenticate(promptInfo)
    }.onFailure { throwable ->
      SafeLogger.w("BiometricAuthHelper", "Falha ao abrir prompt biometrico.", throwable)
      onError("Não foi possível iniciar a verificação de segurança neste aparelho.")
    }
  }
}
