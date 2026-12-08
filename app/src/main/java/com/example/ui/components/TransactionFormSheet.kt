package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.model.Category
import com.example.core.model.RecurrenceType
import com.example.core.model.Transaction
import com.example.core.model.TransactionSource
import com.example.core.util.CurrencyFormatter
import com.example.core.util.DateUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionFormSheet(
  initialTransaction: Transaction?,
  categories: List<Category>,
  sheetTitle: String,
  confirmLabel: String,
  onCreateCategory: ((String, (Long) -> Unit) -> Unit)? = null,
  onDismiss: () -> Unit,
  onSave: (Transaction) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  var title by remember(initialTransaction) { mutableStateOf(initialTransaction?.title.orEmpty()) }
  var amountText by remember(initialTransaction) {
    mutableStateOf(
      if (initialTransaction != null && initialTransaction.amountCents > 0L) {
        CurrencyFormatter.centsToEditableString(initialTransaction.amountCents)
      } else {
        ""
      },
    )
  }
  var selectedCategoryId by remember(initialTransaction, categories) {
    mutableLongStateOf(initialTransaction?.categoryId ?: categories.firstOrNull()?.id ?: 1L)
  }
  var dateMillis by remember(initialTransaction) {
    mutableLongStateOf(initialTransaction?.dateMillis ?: System.currentTimeMillis())
  }
  var hasDueDate by remember(initialTransaction) {
    mutableStateOf(initialTransaction?.dueDateMillis != null)
  }
  var dueDateMillis by remember(initialTransaction) {
    mutableLongStateOf(initialTransaction?.dueDateMillis ?: DateUtils.addDays(System.currentTimeMillis(), 5))
  }
  var recurrence by remember(initialTransaction) {
    mutableStateOf(initialTransaction?.recurrence ?: RecurrenceType.NONE)
  }
  var isPaid by remember(initialTransaction) {
    mutableStateOf(initialTransaction?.isPaid ?: true)
  }
  var reminderEnabled by remember(initialTransaction) {
    mutableStateOf(initialTransaction?.reminderEnabled ?: false)
  }
  var reminderDaysBefore by remember(initialTransaction) {
    mutableIntStateOf(initialTransaction?.reminderDaysBefore ?: 1)
  }
  var notes by remember(initialTransaction) {
    mutableStateOf(initialTransaction?.notes.orEmpty())
  }

  var titleError by remember { mutableStateOf<String?>(null) }
  var amountError by remember { mutableStateOf<String?>(null) }
  var showDatePickerFor by remember { mutableStateOf<String?>(null) } // "TX" or "DUE"

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp)
        .navigationBarsPadding()
        .imePadding(),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(sheetTitle, style = MaterialTheme.typography.headlineSmall)
        IconButton(onClick = onDismiss) {
          Icon(Icons.Rounded.Close, contentDescription = "Fechar formulário")
        }
      }

      OutlinedTextField(
        value = title,
        onValueChange = {
          title = it
          titleError = null
        },
        label = { Text("Descrição da despesa") },
        placeholder = { Text("Ex.: Mercado, Energia, InfinitePay...") },
        isError = titleError != null,
        supportingText = titleError?.let { { Text(it) } },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("tx_title_input"),
      )

      OutlinedTextField(
        value = amountText,
        onValueChange = {
          amountText = it
          amountError = null
        },
        label = { Text("Valor (R$)") },
        placeholder = { Text("0,00") },
        prefix = { Text("R$ ") },
        isError = amountError != null,
        supportingText = amountError?.let { { Text(it) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("tx_amount_input"),
      )

      CategoryDropdownSelector(
        categories = categories,
        selectedCategoryId = selectedCategoryId,
        onSelectCategory = { id -> if (id != null) selectedCategoryId = id },
        label = "Categoria",
        includeAllOption = false,
        onCreateCategory = onCreateCategory?.let { creator ->
          { newName -> creator(newName) { createdId -> selectedCategoryId = createdId } }
        },
        testTagPrefix = "form_category_dropdown",
      )

      // Data da despesa & Recorrencia
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        PastelOutlinedButton(
          text = "Data: ${DateUtils.formatShortDate(dateMillis)}",
          icon = Icons.Rounded.CalendarToday,
          onClick = { showDatePickerFor = "TX" },
          modifier = Modifier.weight(1f),
        )
      }

      Text("Recorrência", style = MaterialTheme.typography.titleSmall)
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        RecurrenceType.entries.forEach { type ->
          FilterChip(
            selected = recurrence == type,
            onClick = { recurrence = type },
            label = { Text(type.labelPt) },
            shape = RoundedCornerShape(12.dp),
          )
        }
      }

      // Status pago / Vencimento / Lembrete
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("Já foi pago?", style = MaterialTheme.typography.titleSmall)
          Text(
            if (isPaid) "Marcado como quitado" else "Pendente na lista de contas",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Switch(
          checked = isPaid,
          onCheckedChange = {
            isPaid = it
            if (!it) hasDueDate = true
          },
          modifier = Modifier.testTag("tx_paid_switch"),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("Definir vencimento", style = MaterialTheme.typography.titleSmall)
          Text(
            if (hasDueDate) DateUtils.formatShortDate(dueDateMillis) else "Sem data de vencimento",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Switch(
          checked = hasDueDate,
          onCheckedChange = {
            hasDueDate = it
            if (!it) reminderEnabled = false
          },
        )
      }

      AnimatedVisibility(visible = hasDueDate) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          PastelOutlinedButton(
            text = "Vencimento: ${DateUtils.formatShortDate(dueDateMillis)}",
            icon = Icons.Rounded.CalendarToday,
            onClick = { showDatePickerFor = "DUE" },
            modifier = Modifier.fillMaxWidth(),
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.weight(1f),
            ) {
              Icon(
                Icons.Rounded.NotificationsActive,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(8.dp))
              Text("Lembrete de pagamento", style = MaterialTheme.typography.titleSmall)
            }
            Switch(
              checked = reminderEnabled,
              onCheckedChange = { reminderEnabled = it },
            )
          }

          AnimatedVisibility(visible = reminderEnabled) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              listOf(0 to "No dia", 1 to "1 dia antes", 3 to "3 dias antes").forEach { (days, label) ->
                FilterChip(
                  selected = reminderDaysBefore == days,
                  onClick = { reminderDaysBefore = days },
                  label = { Text(label) },
                  shape = RoundedCornerShape(12.dp),
                )
              }
            }
          }
        }
      }

      OutlinedTextField(
        value = notes,
        onValueChange = { notes = it },
        label = { Text("Anotações (opcional)") },
        placeholder = { Text("Detalhes, número de parcela, observações...") },
        minLines = 2,
        maxLines = 4,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("tx_notes_input"),
      )

      PastelPrimaryButton(
        text = confirmLabel,
        icon = Icons.Rounded.Check,
        onClick = {
          val cleanTitle = title.trim()
          val parsedCents = CurrencyFormatter.parseBrlInputToCents(amountText)
          if (cleanTitle.isBlank()) {
            titleError = "Informe uma descrição para a despesa."
          }
          if (parsedCents == null || parsedCents <= 0L) {
            amountError = "Informe um valor válido maior que R$ 0,00."
          }
          if (cleanTitle.isNotBlank() && parsedCents != null && parsedCents > 0L) {
            onSave(
              Transaction(
                id = initialTransaction?.id ?: 0L,
                title = cleanTitle,
                amountCents = parsedCents,
                categoryId = selectedCategoryId,
                dateMillis = dateMillis,
                dueDateMillis = if (hasDueDate) dueDateMillis else null,
                recurrence = recurrence,
                isPaid = isPaid,
                reminderDaysBefore = reminderDaysBefore,
                reminderEnabled = hasDueDate && reminderEnabled,
                notes = notes.trim(),
                source = initialTransaction?.source ?: TransactionSource.MANUAL,
                sourceAppName = initialTransaction?.sourceAppName,
              ),
            )
          }
        },
        modifier = Modifier
          .fillMaxWidth()
          .padding(bottom = 24.dp)
          .testTag("save_transaction_button"),
      )
    }
  }

  if (showDatePickerFor != null) {
    val initialSelected = if (showDatePickerFor == "DUE") dueDateMillis else dateMillis
    val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialSelected)
    DatePickerDialog(
      onDismissRequest = { showDatePickerFor = null },
      confirmButton = {
        TextButton(
          onClick = {
            pickerState.selectedDateMillis?.let { chosen ->
              // DatePicker retorna meia-noite UTC; soma 12h para evitar deslocamento de fuso local
              val adjusted = chosen + 12 * 3600 * 1000L
              if (showDatePickerFor == "DUE") {
                dueDateMillis = adjusted
              } else {
                dateMillis = adjusted
              }
            }
            showDatePickerFor = null
          },
        ) {
          Text("Confirmar")
        }
      },
      dismissButton = {
        TextButton(onClick = { showDatePickerFor = null }) {
          Text("Cancelar")
        }
      },
    ) {
      DatePicker(state = pickerState)
    }
  }
}
