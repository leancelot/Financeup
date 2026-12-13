package com.leancelot.financeup.core.model

import com.squareup.moshi.JsonClass

enum class TransactionType(val labelPt: String) {
  EXPENSE("Despesa"),
  INCOME("Receita"),
}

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

data class WalletAccount(
  val id: Long = 0L,
  val name: String,
  val initialBalanceCents: Long = 0L,
  val iconKey: String = "account_balance",
  val colorHex: Long = 0xFFA8DFD0,
)

data class AccountWithBalance(
  val account: WalletAccount,
  val currentBalanceCents: Long,
)

data class CreditCard(
  val id: Long = 0L,
  val name: String,
  val limitCents: Long,
  val closingDay: Int, // 1..28
  val dueDay: Int,     // 1..28
  val colorHex: Long = 0xFFC8BFE7,
)

data class CardInvoiceSummary(
  val card: CreditCard,
  val openAmountCents: Long,
  val totalMonthAmountCents: Long,
  val items: List<Transaction>,
)

data class SavingsGoal(
  val id: Long = 0L,
  val title: String,
  val targetCents: Long,
  val savedCents: Long = 0L,
  val deadlineMillis: Long? = null,
  val colorHex: Long = 0xFFA9D2F5,
)

data class BudgetAlert(
  val category: Category,
  val spentCents: Long,
  val budgetCents: Long,
  val ratio: Float,
)

data class Transaction(
  val id: Long = 0L,
  val title: String,
  val amountCents: Long,
  val type: TransactionType = TransactionType.EXPENSE,
  val categoryId: Long,
  val accountId: Long? = null,
  val cardId: Long? = null,
  val dateMillis: Long,
  val dueDateMillis: Long? = null,
  val recurrence: RecurrenceType = RecurrenceType.NONE,
  val isPaid: Boolean = true,
  val reminderDaysBefore: Int = 1,
  val reminderEnabled: Boolean = false,
  val notes: String = "",
  val source: TransactionSource = TransactionSource.MANUAL,
  val sourceAppName: String? = null,
  val installmentGroupId: String? = null,
  val installmentIndex: Int = 1,
  val installmentTotal: Int = 1,
)

data class PendingNotification(
  val id: Long = 0L,
  val packageName: String,
  val appDisplayName: String,
  val title: String,
  val snippet: String,
  val detectedAmountCents: Long,
  val detectedType: TransactionType = TransactionType.EXPENSE,
  val suggestedCategoryId: Long,
  val receivedAtMillis: Long,
  val dedupKey: String,
)

enum class FinancialAppCategory(val labelPt: String) {
  DIGITAL_BANKS("Bancos digitais"),
  TRADITIONAL_BANKS("Bancos tradicionais"),
  WALLETS_AND_TERMINALS("Carteiras e maquininhas"),
}

data class MonitoredApp(
  val packageName: String,
  val displayName: String,
  val enabled: Boolean,
  val category: FinancialAppCategory = FinancialAppCategory.DIGITAL_BANKS,
)

data class CustomPastelColor(
  val hue: Float = 162f,
  val saturation: Float = 0.36f,
  val lightness: Float = 0.72f,
)

data class UserPreferences(
  val themeMode: ThemeMode = ThemeMode.SYSTEM,
  val palettePreset: PastelPalettePreset = PastelPalettePreset.MINT,
  val customColor: CustomPastelColor = CustomPastelColor(),
  val autoBackupEnabled: Boolean = true,
  val lastBackupMillis: Long? = null,
  val lastDataChangeMillis: Long? = null,
  val lastBackupError: String? = null,
  /** Detalhe técnico seguro da última falha do Drive (etapa/códigos). */
  val lastDriveFailureDetail: String? = null,
  /** Pós-reset: automático travado até restaurar ou ligar manualmente. */
  val awaitingRestore: Boolean = false,
  val connectedAccountEmail: String? = null,
  val biometricLockEnabled: Boolean = false,
  val agentCloudFallbackEnabled: Boolean = true,
  val systemNoticesLastSeenMillis: Long = 0L,
  val monitoredPackages: Set<String> = DefaultMonitoredApps.defaultEnabledPackages(),
)

object DefaultMonitoredApps {
  val catalog: List<MonitoredApp> = listOf(
    MonitoredApp("com.nu.production", "Nubank", true, FinancialAppCategory.DIGITAL_BANKS),
    MonitoredApp("br.com.intermedium", "Banco Inter", true, FinancialAppCategory.DIGITAL_BANKS),
    MonitoredApp("br.com.gabba.Caixa", "Caixa Econômica", true, FinancialAppCategory.TRADITIONAL_BANKS),
    MonitoredApp("br.com.caixa.tem", "Caixa Tem", true, FinancialAppCategory.TRADITIONAL_BANKS),
    MonitoredApp("com.itau", "Itaú", true, FinancialAppCategory.TRADITIONAL_BANKS),
    MonitoredApp("com.bradesco", "Bradesco", true, FinancialAppCategory.TRADITIONAL_BANKS),
    MonitoredApp("com.santander.app", "Santander", true, FinancialAppCategory.TRADITIONAL_BANKS),
    MonitoredApp("cl.infinitepay.app", "InfinitePay", true, FinancialAppCategory.WALLETS_AND_TERMINALS),
    MonitoredApp("com.picpay", "PicPay", true, FinancialAppCategory.WALLETS_AND_TERMINALS),
    MonitoredApp("com.mercadopago.wallet", "Mercado Pago", true, FinancialAppCategory.WALLETS_AND_TERMINALS),
    MonitoredApp("com.google.android.apps.walletnfcrel", "Google Wallet", true, FinancialAppCategory.WALLETS_AND_TERMINALS),
  )

  fun defaultEnabledPackages(): Set<String> = catalog.map { it.packageName }.toSet()

  fun displayNameFor(packageName: String): String =
    catalog.firstOrNull { it.packageName == packageName }?.displayName
      ?: packageName.substringAfterLast('.').replaceFirstChar { it.uppercase() }
}

@JsonClass(generateAdapter = true)
data class BackupPayload(
  val schemaVersion: Int = 2,
  val exportedAtMillis: Long,
  val appName: String = "financeup",
  val categories: List<BackupCategoryDto>,
  val transactions: List<BackupTransactionDto>,
  val accounts: List<BackupAccountDto> = emptyList(),
  val cards: List<BackupCardDto> = emptyList(),
  val goals: List<BackupGoalDto> = emptyList(),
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
data class BackupAccountDto(
  val id: Long,
  val name: String,
  val initialBalanceCents: Long,
  val iconKey: String,
  val colorHex: Long,
)

@JsonClass(generateAdapter = true)
data class BackupCardDto(
  val id: Long,
  val name: String,
  val limitCents: Long,
  val closingDay: Int,
  val dueDay: Int,
  val colorHex: Long,
)

@JsonClass(generateAdapter = true)
data class BackupGoalDto(
  val id: Long,
  val title: String,
  val targetCents: Long,
  val savedCents: Long,
  val deadlineMillis: Long?,
  val colorHex: Long,
)

@JsonClass(generateAdapter = true)
data class BackupTransactionDto(
  val id: Long,
  val title: String,
  val amountCents: Long,
  val type: String = "EXPENSE",
  val categoryId: Long,
  val accountId: Long? = null,
  val cardId: Long? = null,
  val dateMillis: Long,
  val dueDateMillis: Long?,
  val recurrence: String,
  val isPaid: Boolean,
  val reminderDaysBefore: Int,
  val reminderEnabled: Boolean,
  val notes: String,
  val source: String,
  val sourceAppName: String?,
  val installmentGroupId: String? = null,
  val installmentIndex: Int = 1,
  val installmentTotal: Int = 1,
)
