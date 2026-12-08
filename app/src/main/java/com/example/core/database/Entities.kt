package com.example.core.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.core.model.Category
import com.example.core.model.PendingNotification
import com.example.core.model.RecurrenceType
import com.example.core.model.Transaction
import com.example.core.model.TransactionSource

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
  ],
)
data class TransactionEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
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
) {
  fun toDomain(): Transaction = Transaction(
    id = id,
    title = title,
    amountCents = amountCents,
    categoryId = categoryId,
    dateMillis = dateMillis,
    dueDateMillis = dueDateMillis,
    recurrence = runCatching { RecurrenceType.valueOf(recurrence) }.getOrDefault(RecurrenceType.NONE),
    isPaid = isPaid,
    reminderDaysBefore = reminderDaysBefore,
    reminderEnabled = reminderEnabled,
    notes = notes,
    source = runCatching { TransactionSource.valueOf(source) }.getOrDefault(TransactionSource.MANUAL),
    sourceAppName = sourceAppName,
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

fun Transaction.toEntity(): TransactionEntity = TransactionEntity(
  id = id,
  title = title,
  amountCents = amountCents,
  categoryId = categoryId,
  dateMillis = dateMillis,
  dueDateMillis = dueDateMillis,
  recurrence = recurrence.name,
  isPaid = isPaid,
  reminderDaysBefore = reminderDaysBefore,
  reminderEnabled = reminderEnabled,
  notes = notes,
  source = source.name,
  sourceAppName = sourceAppName,
)

fun PendingNotification.toEntity(): PendingNotificationEntity = PendingNotificationEntity(
  id = id,
  packageName = packageName,
  appDisplayName = appDisplayName,
  title = title,
  snippet = snippet,
  detectedAmountCents = detectedAmountCents,
  suggestedCategoryId = suggestedCategoryId,
  receivedAtMillis = receivedAtMillis,
  dedupKey = dedupKey,
)
