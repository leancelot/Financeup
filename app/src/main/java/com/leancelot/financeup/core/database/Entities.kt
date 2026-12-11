package com.leancelot.financeup.core.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.leancelot.financeup.core.model.Category
import com.leancelot.financeup.core.model.CreditCard
import com.leancelot.financeup.core.model.PendingNotification
import com.leancelot.financeup.core.model.RecurrenceType
import com.leancelot.financeup.core.model.SavingsGoal
import com.leancelot.financeup.core.model.Transaction
import com.leancelot.financeup.core.model.TransactionSource
import com.leancelot.financeup.core.model.TransactionType
import com.leancelot.financeup.core.model.WalletAccount

@Entity(tableName = "categories")
data class CategoryEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val name: String,
  val iconKey: String,
  val colorHex: Long,
  val monthlyBudgetCents: Long = 0L,
) {
  fun toDomain(): Category = Category(
    id = id,
    name = name,
    iconKey = iconKey,
    colorHex = colorHex,
    monthlyBudgetCents = monthlyBudgetCents,
  )
}

@Entity(tableName = "wallet_accounts")
data class WalletAccountEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val name: String,
  val initialBalanceCents: Long = 0L,
  val iconKey: String = "account_balance",
  val colorHex: Long = 0xFFA8DFD0,
) {
  fun toDomain(): WalletAccount = WalletAccount(
    id = id,
    name = name,
    initialBalanceCents = initialBalanceCents,
    iconKey = iconKey,
    colorHex = colorHex,
  )
}

@Entity(tableName = "credit_cards")
data class CreditCardEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val name: String,
  val limitCents: Long,
  val closingDay: Int,
  val dueDay: Int,
  val colorHex: Long = 0xFFC8BFE7,
) {
  fun toDomain(): CreditCard = CreditCard(
    id = id,
    name = name,
    limitCents = limitCents,
    closingDay = closingDay,
    dueDay = dueDay,
    colorHex = colorHex,
  )
}

@Entity(tableName = "savings_goals")
data class SavingsGoalEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val title: String,
  val targetCents: Long,
  val savedCents: Long = 0L,
  val deadlineMillis: Long? = null,
  val colorHex: Long = 0xFFA9D2F5,
) {
  fun toDomain(): SavingsGoal = SavingsGoal(
    id = id,
    title = title,
    targetCents = targetCents,
    savedCents = savedCents,
    deadlineMillis = deadlineMillis,
    colorHex = colorHex,
  )
}

@Entity(
  tableName = "transactions",
  foreignKeys = [
    ForeignKey(
      entity = CategoryEntity::class,
      parentColumns = ["id"],
      childColumns = ["categoryId"],
      onDelete = ForeignKey.RESTRICT,
    )
  ],
  indices = [
    Index(value = ["categoryId"]),
    Index(value = ["dateMillis"]),
    Index(value = ["dueDateMillis"]),
    Index(value = ["accountId"]),
    Index(value = ["cardId"]),
  ],
)
data class TransactionEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val title: String,
  val amountCents: Long,
  val type: String = TransactionType.EXPENSE.name,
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
) {
  fun toDomain(): Transaction = Transaction(
    id = id,
    title = title,
    amountCents = amountCents,
    type = runCatching { TransactionType.valueOf(type) }.getOrDefault(TransactionType.EXPENSE),
    categoryId = categoryId,
    accountId = accountId,
    cardId = cardId,
    dateMillis = dateMillis,
    dueDateMillis = dueDateMillis,
    recurrence = runCatching { RecurrenceType.valueOf(recurrence) }.getOrDefault(RecurrenceType.NONE),
    isPaid = isPaid,
    reminderDaysBefore = reminderDaysBefore,
    reminderEnabled = reminderEnabled,
    notes = notes,
    source = runCatching { TransactionSource.valueOf(source) }.getOrDefault(TransactionSource.MANUAL),
    sourceAppName = sourceAppName,
    installmentGroupId = installmentGroupId,
    installmentIndex = installmentIndex.coerceAtLeast(1),
    installmentTotal = installmentTotal.coerceAtLeast(1),
  )
}

@Entity(
  tableName = "pending_notifications",
  indices = [
    Index(value = ["dedupKey"], unique = true),
    Index(value = ["receivedAtMillis"]),
  ],
)
data class PendingNotificationEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val packageName: String,
  val appDisplayName: String,
  val title: String,
  val snippet: String,
  val detectedAmountCents: Long,
  val detectedType: String = TransactionType.EXPENSE.name,
  val suggestedCategoryId: Long,
  val receivedAtMillis: Long,
  val dedupKey: String,
) {
  fun toDomain(): PendingNotification = PendingNotification(
    id = id,
    packageName = packageName,
    appDisplayName = appDisplayName,
    title = title,
    snippet = snippet,
    detectedAmountCents = detectedAmountCents,
    detectedType = runCatching { TransactionType.valueOf(detectedType) }.getOrDefault(TransactionType.EXPENSE),
    suggestedCategoryId = suggestedCategoryId,
    receivedAtMillis = receivedAtMillis,
    dedupKey = dedupKey,
  )
}

fun Category.toEntity(): CategoryEntity = CategoryEntity(
  id = id,
  name = name,
  iconKey = iconKey,
  colorHex = colorHex,
  monthlyBudgetCents = monthlyBudgetCents,
)

fun WalletAccount.toEntity(): WalletAccountEntity = WalletAccountEntity(
  id = id,
  name = name,
  initialBalanceCents = initialBalanceCents,
  iconKey = iconKey,
  colorHex = colorHex,
)

fun CreditCard.toEntity(): CreditCardEntity = CreditCardEntity(
  id = id,
  name = name,
  limitCents = limitCents,
  closingDay = closingDay,
  dueDay = dueDay,
  colorHex = colorHex,
)

fun SavingsGoal.toEntity(): SavingsGoalEntity = SavingsGoalEntity(
  id = id,
  title = title,
  targetCents = targetCents,
  savedCents = savedCents,
  deadlineMillis = deadlineMillis,
  colorHex = colorHex,
)

fun Transaction.toEntity(): TransactionEntity = TransactionEntity(
  id = id,
  title = title,
  amountCents = amountCents,
  type = type.name,
  categoryId = categoryId,
  accountId = accountId,
  cardId = cardId,
  dateMillis = dateMillis,
  dueDateMillis = dueDateMillis,
  recurrence = recurrence.name,
  isPaid = isPaid,
  reminderDaysBefore = reminderDaysBefore,
  reminderEnabled = reminderEnabled,
  notes = notes,
  source = source.name,
  sourceAppName = sourceAppName,
  installmentGroupId = installmentGroupId,
  installmentIndex = installmentIndex,
  installmentTotal = installmentTotal,
)

fun PendingNotification.toEntity(): PendingNotificationEntity = PendingNotificationEntity(
  id = id,
  packageName = packageName,
  appDisplayName = appDisplayName,
  title = title,
  snippet = snippet,
  detectedAmountCents = detectedAmountCents,
  detectedType = detectedType.name,
  suggestedCategoryId = suggestedCategoryId,
  receivedAtMillis = receivedAtMillis,
  dedupKey = dedupKey,
)
