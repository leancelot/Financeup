package com.leancelot.financeup.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.leancelot.financeup.core.model.CustomPastelColor
import com.leancelot.financeup.core.model.DefaultMonitoredApps
import com.leancelot.financeup.core.model.PastelPalettePreset
import com.leancelot.financeup.core.model.ThemeMode
import com.leancelot.financeup.core.model.UserPreferences
import com.leancelot.financeup.core.security.SafeLogger
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.financeDataStore: DataStore<Preferences> by preferencesDataStore(
  name = "financeup_preferences"
)

class PreferencesRepository(private val context: Context) {

  private object Keys {
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val PALETTE_PRESET = stringPreferencesKey("palette_preset")
    val CUSTOM_HUE = floatPreferencesKey("custom_hue")
    val CUSTOM_SATURATION = floatPreferencesKey("custom_saturation")
    val CUSTOM_LIGHTNESS = floatPreferencesKey("custom_lightness")
    val AUTO_BACKUP_ENABLED = booleanPreferencesKey("auto_backup_enabled")
    val LAST_BACKUP_MILLIS = longPreferencesKey("last_backup_millis")
    val LAST_DATA_CHANGE_MILLIS = longPreferencesKey("last_data_change_millis")
    val LAST_BACKUP_ERROR = stringPreferencesKey("last_backup_error")
    val LAST_DRIVE_FAILURE_DETAIL = stringPreferencesKey("last_drive_failure_detail")
    val AWAITING_RESTORE = booleanPreferencesKey("awaiting_restore")
    val CONNECTED_ACCOUNT_EMAIL = stringPreferencesKey("connected_account_email")
    val BIOMETRIC_LOCK_ENABLED = booleanPreferencesKey("biometric_lock_enabled")
    val AGENT_CLOUD_FALLBACK_ENABLED = booleanPreferencesKey("agent_cloud_fallback_enabled")
    val MONITORED_PACKAGES = stringSetPreferencesKey("monitored_packages")
    val SYSTEM_NOTICES_CACHE = stringPreferencesKey("system_notices_cache")
    val SYSTEM_NOTICES_LAST_SEEN = longPreferencesKey("system_notices_last_seen_millis")
  }

  val userPreferences: Flow<UserPreferences> = context.financeDataStore.data
    .catch { exception ->
      if (exception is IOException) {
        SafeLogger.w("PreferencesRepository", "Falha de leitura do DataStore; usando padroes.", exception)
        emit(emptyPreferences())
      } else {
        throw exception
      }
    }
    .map { prefs ->
      val themeMode = prefs[Keys.THEME_MODE]
        ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
        ?: ThemeMode.SYSTEM

      val palettePreset = prefs[Keys.PALETTE_PRESET]
        ?.let { runCatching { PastelPalettePreset.valueOf(it) }.getOrNull() }
        ?: PastelPalettePreset.MINT

      val customHue = (prefs[Keys.CUSTOM_HUE] ?: 162f).coerceIn(0f, 360f)
      val customSat = (prefs[Keys.CUSTOM_SATURATION] ?: 0.36f).coerceIn(0.18f, 0.60f)
      val customLight = (prefs[Keys.CUSTOM_LIGHTNESS] ?: 0.72f).coerceIn(0.55f, 0.85f)

      val autoBackup = prefs[Keys.AUTO_BACKUP_ENABLED] ?: true
      val lastBackup = prefs[Keys.LAST_BACKUP_MILLIS]
      val lastDataChange = prefs[Keys.LAST_DATA_CHANGE_MILLIS]
      val lastBackupError = prefs[Keys.LAST_BACKUP_ERROR]
      val lastDriveFailureDetail = prefs[Keys.LAST_DRIVE_FAILURE_DETAIL]
      val awaitingRestore = prefs[Keys.AWAITING_RESTORE] ?: false
      val accountEmail = prefs[Keys.CONNECTED_ACCOUNT_EMAIL]
      val biometricLock = prefs[Keys.BIOMETRIC_LOCK_ENABLED] ?: false
      val agentCloudFallback = prefs[Keys.AGENT_CLOUD_FALLBACK_ENABLED] ?: true
      val monitored = prefs[Keys.MONITORED_PACKAGES] ?: DefaultMonitoredApps.defaultEnabledPackages()
      val noticesLastSeen = prefs[Keys.SYSTEM_NOTICES_LAST_SEEN] ?: 0L

      UserPreferences(
        themeMode = themeMode,
        palettePreset = palettePreset,
        customColor = CustomPastelColor(customHue, customSat, customLight),
        autoBackupEnabled = autoBackup,
        lastBackupMillis = lastBackup,
        lastDataChangeMillis = lastDataChange,
        lastBackupError = lastBackupError,
        lastDriveFailureDetail = lastDriveFailureDetail,
        awaitingRestore = awaitingRestore,
        connectedAccountEmail = accountEmail,
        biometricLockEnabled = biometricLock,
        agentCloudFallbackEnabled = agentCloudFallback,
        systemNoticesLastSeenMillis = noticesLastSeen,
        monitoredPackages = monitored,
      )
    }

  suspend fun getCurrentPreferences(): UserPreferences = userPreferences.first()

  suspend fun setThemeMode(mode: ThemeMode) {
    context.financeDataStore.edit { it[Keys.THEME_MODE] = mode.name }
  }

  suspend fun setPalettePreset(preset: PastelPalettePreset) {
    context.financeDataStore.edit { it[Keys.PALETTE_PRESET] = preset.name }
  }

  suspend fun setCustomColor(color: CustomPastelColor) {
    context.financeDataStore.edit {
      it[Keys.PALETTE_PRESET] = PastelPalettePreset.CUSTOM.name
      it[Keys.CUSTOM_HUE] = color.hue.coerceIn(0f, 360f)
      it[Keys.CUSTOM_SATURATION] = color.saturation.coerceIn(0.18f, 0.60f)
      it[Keys.CUSTOM_LIGHTNESS] = color.lightness.coerceIn(0.55f, 0.85f)
    }
  }

  suspend fun setAutoBackupEnabled(enabled: Boolean) {
    context.financeDataStore.edit { it[Keys.AUTO_BACKUP_ENABLED] = enabled }
  }

  suspend fun setBiometricLockEnabled(enabled: Boolean) {
    context.financeDataStore.edit { it[Keys.BIOMETRIC_LOCK_ENABLED] = enabled }
  }

  suspend fun setAgentCloudFallbackEnabled(enabled: Boolean) {
    context.financeDataStore.edit { it[Keys.AGENT_CLOUD_FALLBACK_ENABLED] = enabled }
  }

  suspend fun recordBackupSuccess(timestampMillis: Long) {
    context.financeDataStore.edit {
      it[Keys.LAST_BACKUP_MILLIS] = timestampMillis
      it.remove(Keys.LAST_BACKUP_ERROR)
      it.remove(Keys.LAST_DRIVE_FAILURE_DETAIL)
    }
  }

  suspend fun recordBackupError(message: String, detail: String? = null) {
    context.financeDataStore.edit {
      it[Keys.LAST_BACKUP_ERROR] = message
      if (detail.isNullOrBlank()) {
        it.remove(Keys.LAST_DRIVE_FAILURE_DETAIL)
      } else {
        it[Keys.LAST_DRIVE_FAILURE_DETAIL] = detail
      }
    }
  }

  /** Guarda só o detalhe técnico da falha (ex. autorização negada). */
  suspend fun recordDriveFailureDetail(detail: String?) {
    if (detail.isNullOrBlank()) return
    context.financeDataStore.edit { it[Keys.LAST_DRIVE_FAILURE_DETAIL] = detail }
  }

  /** Marca que os dados mudaram (alimenta o debounce do backup automático). */
  suspend fun recordDataChange(timestampMillis: Long) {
    context.financeDataStore.edit { it[Keys.LAST_DATA_CHANGE_MILLIS] = timestampMillis }
  }

  /**
   * Volta todas as preferências locais ao estado de instalação nova e
   * marca "aguardando restauração" DEPOIS de limpar: o automático fica
   * travado até restaurar o backup ou o usuário ligá-lo manualmente,
   * para o banco vazio pós-reset não sobrescrever o backup do Drive.
   */
  suspend fun resetAllPreferences() {
    context.financeDataStore.edit {
      it.clear()
      it[Keys.AWAITING_RESTORE] = true
      it[Keys.AUTO_BACKUP_ENABLED] = false
    }
  }

  /** Limpa a trava pós-reset (restauração concluída ou toggle manual). */
  suspend fun setAwaitingRestore(awaiting: Boolean) {
    context.financeDataStore.edit { it[Keys.AWAITING_RESTORE] = awaiting }
  }

  suspend fun setConnectedAccount(email: String?) {
    context.financeDataStore.edit {
      if (email.isNullOrBlank()) {
        it.remove(Keys.CONNECTED_ACCOUNT_EMAIL)
      } else {
        it[Keys.CONNECTED_ACCOUNT_EMAIL] = email.trim()
      }
    }
  }

  suspend fun getSystemNoticesCache(): String? =
    runCatching {
      context.financeDataStore.data.first()[Keys.SYSTEM_NOTICES_CACHE]
    }.getOrNull()

  suspend fun setSystemNoticesCache(cache: String) {
    context.financeDataStore.edit { it[Keys.SYSTEM_NOTICES_CACHE] = cache }
  }

  suspend fun setSystemNoticesLastSeenMillis(millis: Long) {
    context.financeDataStore.edit { prefs ->
      val current = prefs[Keys.SYSTEM_NOTICES_LAST_SEEN] ?: 0L
      if (millis > current) prefs[Keys.SYSTEM_NOTICES_LAST_SEEN] = millis
    }
  }

  suspend fun toggleMonitoredPackage(packageName: String, enabled: Boolean) {
    context.financeDataStore.edit { prefs ->
      val current = (prefs[Keys.MONITORED_PACKAGES] ?: DefaultMonitoredApps.defaultEnabledPackages()).toMutableSet()
      if (enabled) current.add(packageName) else current.remove(packageName)
      prefs[Keys.MONITORED_PACKAGES] = current
    }
  }
}
