package com.leancelot.financeup.ui.viewmodel

import com.leancelot.financeup.core.datastore.PreferencesRepository
import com.leancelot.financeup.core.model.CustomPastelColor
import com.leancelot.financeup.core.model.PastelPalettePreset
import com.leancelot.financeup.core.model.ThemeMode

/**
 * Ações de preferências/ajustes, extraídas do FinanceViewModel.
 * [onAutoBackupChanged] cuida do agendamento do backup (efeito de
 * plataforma) fora desta classe. Devolve mensagem quando há uma para
 * exibir, ou null quando a ação é silenciosa.
 */
class PreferencesActions(
  private val prefsRepo: PreferencesRepository,
  private val onAutoBackupChanged: (Boolean) -> Unit = {},
) {

  suspend fun setThemeMode(mode: ThemeMode) = prefsRepo.setThemeMode(mode)

  suspend fun setPalettePreset(preset: PastelPalettePreset) =
    prefsRepo.setPalettePreset(preset)

  suspend fun setCustomColor(color: CustomPastelColor) =
    prefsRepo.setCustomColor(color)

  suspend fun setBiometricLockEnabled(enabled: Boolean): String {
    prefsRepo.setBiometricLockEnabled(enabled)
    return if (enabled) {
      "Bloqueio por biometria/PIN ativado."
    } else {
      "Bloqueio do aplicativo desativado."
    }
  }

  suspend fun setAgentCloudFallbackEnabled(enabled: Boolean) =
    prefsRepo.setAgentCloudFallbackEnabled(enabled)

  suspend fun toggleMonitoredApp(packageName: String, enabled: Boolean) =
    prefsRepo.toggleMonitoredPackage(packageName, enabled)

  suspend fun setAutoBackupEnabled(enabled: Boolean): String {
    // Ligar manualmente é o consentimento explícito que destrava o
    // estado pós-reset "aguardando restauração".
    if (enabled) prefsRepo.setAwaitingRestore(false)
    prefsRepo.setAutoBackupEnabled(enabled)
    onAutoBackupChanged(enabled)
    return if (enabled) {
      "Backup automático ativado: envia após alterações e uma vez por dia."
    } else {
      "Backup automático desativado."
    }
  }
}
