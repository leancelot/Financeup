package com.example.core.model

import com.squareup.moshi.JsonClass

enum class RecurrenceType(val labelPt: String) {
  NONE("Única"),
  WEEKLY("Semanal"),
  MONTHLY("Mensal"),
  YEARLY("Anual"),
}

enum class TransactionSource(val labelPt: String) {
  MANUAL("Manual"),
  NOTIFICATION("Push bancário"),
}

enum class ThemeMode(val labelPt: String) {
  SYSTEM("Sistema"),
  LIGHT("Claro"),
  DARK("Escuro"),
}

enum class PastelPalettePreset(
  val labelPt: String,
  val primaryHexLight: Long,
  val secondaryHexLight: Long,
  val tertiaryHexLight: Long,
  val defaultHue: Float,
) {
  MINT("Menta", 0xFF2D7A67, 0xFF6B7F82, 0xFFD98A6C, 162f),
  LAVENDER("Lavanda", 0xFF6B5B95, 0xFF7B7D94, 0xFFD489A6, 258f),
  PEACH("Pêssego", 0xFFB86B52, 0xFF8C736B, 0xFF5D8A7B, 18f),
  SKY("Céu", 0xFF3E729E, 0xFF6B7F91, 0xFF8C6FA8, 208f),
  ROSE("Rosa", 0xFFA85C78, 0xFF876F78, 0xFF5E887E, 338f),
  SAND("Areia", 0xFF8E744B, 0xFF7D7466, 0xFF5E8377, 38f),
  CUSTOM("Cor Livre", 0xFF2D7A67, 0xFF6B7F82, 0xFFD98A6C, 162f),
}

data class Category(
  val id: Long,
  val name: String,
  val iconKey: String,
  val colorHex: Long,
  val monthlyBudgetCents: Long = 0L,
)

data class Transaction(
  val id: Long = 0L,
  val title: String,
  val amountCents: Long,
  val categoryId: Long,
  val dateMillis: Long,
  val dueDateMillis: Long? = null,
  val recurrence: RecurrenceType = RecurrenceType.NONE,
  val isPaid: Boolean = true,
  val reminderDaysBefore: Int = 1,
  val reminderEnabled: Boolean = false,
  val notes: String = "",
  val source: TransactionSource = TransactionSource.MANUAL,
  val sourceAppName: String? = null,
)

data class PendingNotification(
  val id: Long = 0L,
  val packageName: String,
  val appDisplayName: String,
  val title: String,
  val snippet: String,
  val detectedAmountCents: Long,
  val suggestedCategoryId: Long,
  val receivedAtMillis: Long,
  val dedupKey: String,
)

data class MonitoredApp(
  val packageName: String,
  val displayName: String,
  val enabled: Boolean,
)

data class CustomPastelColor(
  val hue: Float = 162f,        // 0f..360f
  val saturation: Float = 0.36f, // 0.18f..0.60f (faixa pastel harmoniosa)
  val lightness: Float = 0.72f,  // 0.55f..0.85f
)

data class UserPreferences(
  val themeMode: ThemeMode = ThemeMode.SYSTEM,
  val palettePreset: PastelPalettePreset = PastelPalettePreset.MINT,
  val customColor: CustomPastelColor = CustomPastelColor(),
  val autoBackupEnabled: Boolean = true,
  val lastBackupMillis: Long? = null,
  val connectedAccountEmail: String? = null,
  val monitoredPackages: Set<String> = DefaultMonitoredApps.defaultEnabledPackages(),
)

object DefaultMonitoredApps {
  val catalog: List<MonitoredApp> = listOf(
    MonitoredApp("br.com.gabba.Caixa", "Caixa Econômica", true),
    MonitoredApp("br.com.caixa.tem", "Caixa Tem", true),
    MonitoredApp("cl.infinitepay.app", "InfinitePay", true),
    MonitoredApp("com.nu.production", "Nubank", true),
    MonitoredApp("br.com.intermedium", "Banco Inter", true),
    MonitoredApp("com.itau", "Itaú", true),
    MonitoredApp("com.bradesco", "Bradesco", true),
    MonitoredApp("com.santander.app", "Santander", true),
    MonitoredApp("com.picpay", "PicPay", true),
    MonitoredApp("com.mercadopago.wallet", "Mercado Pago", true),
  )

  fun defaultEnabledPackages(): Set<String> = catalog.map { it.packageName }.toSet()

  fun displayNameFor(packageName: String): String =
    catalog.firstOrNull { it.packageName == packageName }?.displayName
      ?: packageName.substringAfterLast('.').replaceFirstChar { it.uppercase() }
}

@JsonClass(generateAdapter = true)
data class BackupPayload(
  val schemaVersion: Int = 1,
  val exportedAtMillis: Long,
  val appName: String = "financeup",
  val categories: List<BackupCategoryDto>,
  val transactions: List<BackupTransactionDto>,
)

@JsonClass(generateAdapter = true)
data class BackupCategoryDto(
  val id: Long,
  val name: String,
  val iconKey: String,
  val colorHex: Long,
  val monthlyBudgetCents: Long,
)

@JsonClass(generateAdapter = true)
data class BackupTransactionDto(
  val id: Long,
  val title: String,
  val amountCents: Long,
  val categoryId: Long,
  val dateMillis: Long,
  val dueDateMillis: Long?,
  val recurrence: String,
  val isPaid: Boolean,
  val reminderDaysBefore: Int,
  val reminderEnabled: Boolean,
  val notes: String,
  val source: String,
  val sourceAppName: String?,
)
