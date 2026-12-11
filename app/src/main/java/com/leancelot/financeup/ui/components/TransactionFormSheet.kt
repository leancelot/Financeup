package com.leancelot.financeup.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.leancelot.financeup.core.ai.ExtractedTransactionData
import com.leancelot.financeup.core.ai.PaymentMethodHint
import com.leancelot.financeup.core.model.Category
import com.leancelot.financeup.core.model.CreditCard
import com.leancelot.financeup.core.model.RecurrenceType
import com.leancelot.financeup.core.model.Transaction
import com.leancelot.financeup.core.model.TransactionSource
import com.leancelot.financeup.core.model.TransactionType
import com.leancelot.financeup.core.model.WalletAccount
import com.leancelot.financeup.core.util.CurrencyFormatter
import com.leancelot.financeup.core.util.DateUtils
import com.leancelot.financeup.core.util.InstallmentCalculator
import com.leancelot.financeup.ui.theme.LocalFinanceAtmosphere

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionFormSheet(
  initialTransaction: Transaction?,
  initialType: TransactionType = TransactionType.EXPENSE,
  categories: List<Category>,
  accounts: List<WalletAccount>,
  cards: List<CreditCard>,
  sheetTitle: String,
  confirmLabel: String,
  isAiBusy: Boolean = false,
  aiStatusMessage: String? = null,
  aiErrorMessage: String? = null,
  onClearAiError: () -> Unit = {},
  onScanReceiptUri: (Uri, (ExtractedTransactionData) -> Unit) -> Unit = { _, _ -> },
  onAnalyzeTextWithAi: (String, (ExtractedTransactionData) -> Unit) -> Unit = { _, _ -> },
  onCreateCategory: ((String, (Long) -> Unit) -> Unit)? = null,
  onDismiss: () -> Unit,
  onSave: (base: Transaction, totalCents: Long, installmentCount: Int, cardId: Long?) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val isEditingExisting = initialTransaction != null && initialTransaction.id > 0L

  var txType by remember(initialTransaction) {
    mutableStateOf(initialTransaction?.type ?: initialType)
  }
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
  var useCreditCard by remember(initialTransaction) {
    mutableStateOf(initialTransaction?.cardId != null)
  }
  var selectedAccountId by remember(initialTransaction, accounts) {
    mutableStateOf(initialTransaction?.accountId ?: accounts.firstOrNull()?.id)
  }
  var selectedCardId by remember(initialTransaction, cards) {
    mutableStateOf(initialTransaction?.cardId ?: cards.firstOrNull()?.id)
  }
  var installmentCount by remember(initialTransaction) {
    mutableIntStateOf(1)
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
  var showDatePickerFor by remember { mutableStateOf<String?>(null) }
  var showPasteAiDialog by remember { mutableStateOf(false) }
  var pasteAiText by remember { mutableStateOf("") }

  val atmosphere = LocalFinanceAtmosphere.current
  val parsedPreviewCents = CurrencyFormatter.parseBrlInputToCents(amountText)
  val selectedCard = cards.firstOrNull { it.id == selectedCardId }
  val fieldColors = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = atmosphere.cardSurfaceElevated,
    unfocusedContainerColor = atmosphere.cardSurface,
    unfocusedBorderColor = atmosphere.borderSubtle,
    focusedTextColor = MaterialTheme.colorScheme.onSurface,
    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
    focusedLabelColor = MaterialTheme.colorScheme.primary,
    unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
    focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
    unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
    focusedPrefixColor = MaterialTheme.colorScheme.onSurface,
    unfocusedPrefixColor = MaterialTheme.colorScheme.onSurface,
  )
  val chipColors = FilterChipDefaults.filterChipColors(
    containerColor = atmosphere.cardSurface,
    labelColor = MaterialTheme.colorScheme.onSurface,
    iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
  )
  val segmentedColors = SegmentedButtonDefaults.colors(
    activeContainerColor = MaterialTheme.colorScheme.primaryContainer,
    activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    inactiveContainerColor = atmosphere.cardSurface,
    inactiveContentColor = MaterialTheme.colorScheme.onSurface,
  )

  val applyExtractedData: (ExtractedTransactionData) -> Unit = { extracted ->
    txType = extracted.transactionType
    title = extracted.merchantName
    amountText = CurrencyFormatter.centsToEditableString(extracted.amountCents)
    selectedCategoryId = extracted.categoryId
    titleError = null
    amountError = null
    if (extracted.dateMillis != null) {
      dateMillis = extracted.dateMillis
    }
    if (extracted.transactionType == TransactionType.EXPENSE) {
      if (!isEditingExisting) {
        installmentCount = extracted.installmentCount.coerceIn(1, 24)
        if ((extracted.paymentMethodHint == PaymentMethodHint.CREDIT_CARD || extracted.installmentCount > 1) && cards.isNotEmpty()) {
          useCreditCard = true
          if (selectedCardId == null) selectedCardId = cards.firstOrNull()?.id
        } else if (extracted.paymentMethodHint == PaymentMethodHint.PIX || extracted.paymentMethodHint == PaymentMethodHint.DEBIT) {
          useCreditCard = false
        }
      }
    } else {
      useCreditCard = false
      installmentCount = 1
    }
    if (extracted.notes.isNotBlank() && notes.isBlank()) {
      notes = extracted.notes
    }
  }

  val receiptPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      onScanReceiptUri(uri, applyExtractedData)
    }
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
    shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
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
          Icon(Icons.Outlined.Close, contentDescription = "Fechar formulário")
        }
      }

      // Painel compacto de leitura inteligente por OCR + IA
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(10.dp))
          .background(atmosphere.cardSurface)
          .border(0.75.dp, atmosphere.borderSubtle, RoundedCornerShape(10.dp))
          .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            Icons.Outlined.AutoAwesome,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = "Leitura inteligente (OCR & IA)",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FinanceTonalButton(
            text = "Foto / Cupom",
            icon = Icons.Outlined.DocumentScanner,
            enabled = !isAiBusy,
            onClick = {
              receiptPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
              )
            },
            modifier = Modifier
              .weight(1f)
              .testTag("form_scan_receipt_button"),
          )
          FinanceOutlinedButton(
            text = "Colar texto",
            icon = Icons.Outlined.AutoAwesome,
            enabled = !isAiBusy,
            onClick = {
              pasteAiText = ""
              showPasteAiDialog = true
            },
            modifier = Modifier
              .weight(1f)
              .testTag("form_paste_ai_button"),
          )
        }

        AnimatedVisibility(visible = isAiBusy) {
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            LinearProgressIndicator(
              trackColor = MaterialTheme.colorScheme.surfaceVariant,
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(3.dp)),
            )
            Text(
              text = aiStatusMessage ?: "Extraindo estabelecimento, valor e categoria...",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }

        AnimatedVisibility(visible = aiErrorMessage != null) {
          aiErrorMessage?.let { err ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(atmosphere.dangerContainer)
                .padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = err,
                style = MaterialTheme.typography.bodySmall,
                color = atmosphere.danger,
                modifier = Modifier.weight(1f),
              )
              IconButton(onClick = onClearAiError) {
                Icon(Icons.Outlined.Close, contentDescription = "Fechar erro", tint = atmosphere.danger)
              }
            }
          }
        }
      }

      // Tipo: Despesa vs Receita
      SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        TransactionType.entries.forEachIndexed { idx, type ->
          SegmentedButton(
            selected = txType == type,
            onClick = {
              txType = type
              if (type == TransactionType.INCOME) {
                useCreditCard = false
                installmentCount = 1
                val incomeCat = categories.firstOrNull { it.name.equals("Receitas", ignoreCase = true) }
                if (incomeCat != null && !isEditingExisting) {
                  selectedCategoryId = incomeCat.id
                }
              } else if (!isEditingExisting) {
                val firstExpenseCat = categories.firstOrNull { !it.name.equals("Receitas", ignoreCase = true) }
                if (firstExpenseCat != null && categories.firstOrNull { it.id == selectedCategoryId }?.name.equals("Receitas", ignoreCase = true)) {
                  selectedCategoryId = firstExpenseCat.id
                }
              }
            },
            shape = SegmentedButtonDefaults.itemShape(
              index = idx,
              count = TransactionType.entries.size,
              baseShape = RoundedCornerShape(8.dp),
            ),
            colors = segmentedColors,
            modifier = Modifier.testTag("tx_type_${type.name.lowercase()}"),
          ) {
            Text(type.labelPt)
          }
        }
      }

      OutlinedTextField(
        value = title,
        onValueChange = {
          title = it
          titleError = null
        },
        label = {
          Text(if (txType == TransactionType.INCOME) "Descrição da receita" else "Descrição da despesa")
        },
        placeholder = {
          Text(if (txType == TransactionType.INCOME) "Ex.: Salário, Venda InfinitePay, Pix..." else "Ex.: Mercado, Energia, Notebook...")
        },
        isError = titleError != null,
        supportingText = titleError?.let { { Text(it) } },
        singleLine = true,
        shape = RoundedCornerShape(8.dp),
        colors = fieldColors,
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
        label = {
          Text(
            if (txType == TransactionType.EXPENSE && installmentCount > 1) {
              "Valor TOTAL da compra (R$)"
            } else {
              "Valor (R$)"
            },
          )
        },
        placeholder = { Text("0,00") },
        prefix = { Text("R$ ") },
        isError = amountError != null,
        supportingText = amountError?.let { { Text(it) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        shape = RoundedCornerShape(8.dp),
        colors = fieldColors,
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

      // Forma de pagamento / conta
      if (txType == TransactionType.EXPENSE && cards.isNotEmpty() && !isEditingExisting) {
        Text("Forma de pagamento", style = MaterialTheme.typography.titleSmall)
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          SegmentedButton(
            selected = !useCreditCard,
            onClick = { useCreditCard = false },
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2, baseShape = RoundedCornerShape(8.dp)),
            colors = segmentedColors,
            icon = { Icon(Icons.Outlined.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(16.dp)) },
            modifier = Modifier.testTag("payment_method_wallet"),
          ) {
            Text("Conta / Pix")
          }
          SegmentedButton(
            selected = useCreditCard,
            onClick = {
              useCreditCard = true
              if (selectedCardId == null) selectedCardId = cards.firstOrNull()?.id
            },
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2, baseShape = RoundedCornerShape(8.dp)),
            colors = segmentedColors,
            icon = { Icon(Icons.Outlined.CreditCard, contentDescription = null, modifier = Modifier.size(16.dp)) },
            modifier = Modifier.testTag("payment_method_card"),
          ) {
            Text("Cartão de crédito")
          }
        }
      }

      if (useCreditCard && txType == TransactionType.EXPENSE && cards.isNotEmpty()) {
        Text("Escolha o cartão", style = MaterialTheme.typography.labelLarge)
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          cards.forEach { card ->
            FilterChip(
              selected = selectedCardId == card.id,
              onClick = { selectedCardId = card.id },
              label = { Text("${card.name} (fecha ${card.closingDay})") },
              shape = RoundedCornerShape(8.dp),
              colors = chipColors,
            )
          }
        }
        if (selectedCard != null) {
          val (invY, invM) = InstallmentCalculator.invoiceYearMonthForPurchase(dateMillis, selectedCard.closingDay)
          Text(
            text = "1ª parcela entra na fatura de ${DateUtils.formatMonthYear(invY, invM)} (vence dia ${selectedCard.dueDay}).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
          )
        }
      } else if (accounts.isNotEmpty()) {
        Text(
          if (txType == TransactionType.INCOME) "Conta de destino" else "Conta / carteira",
          style = MaterialTheme.typography.labelLarge,
        )
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          accounts.forEach { account ->
            FilterChip(
              selected = selectedAccountId == account.id,
              onClick = { selectedAccountId = account.id },
              label = { Text(account.name) },
              shape = RoundedCornerShape(8.dp),
              colors = chipColors,
            )
          }
        }
      }

      // Parcelamento (apenas novos lancamentos de despesa)
      if (!isEditingExisting && txType == TransactionType.EXPENSE) {
        Text("Parcelamento", style = MaterialTheme.typography.titleSmall)
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          listOf(1, 2, 3, 6, 10, 12).forEach { count ->
            FilterChip(
              selected = installmentCount == count,
              onClick = { installmentCount = count },
              label = { Text(if (count == 1) "À vista" else "${count}x") },
              shape = RoundedCornerShape(8.dp),
              colors = chipColors,
              modifier = Modifier.testTag("installment_chip_$count"),
            )
          }
          IconButton(
            onClick = { if (installmentCount > 1) installmentCount -= 1 },
          ) {
            Icon(Icons.Outlined.Remove, contentDescription = "Diminuir parcelas")
          }
          Text("${installmentCount}x", style = MaterialTheme.typography.titleSmall)
          IconButton(
            onClick = { if (installmentCount < 24) installmentCount += 1 },
          ) {
            Icon(Icons.Rounded.Add, contentDescription = "Aumentar parcelas")
          }
        }

        if (installmentCount > 1 && parsedPreviewCents != null) {
          val parts = InstallmentCalculator.splitAmountCents(parsedPreviewCents, installmentCount)
          val perPart = parts.lastOrNull() ?: 0L
          Text(
            text = "Serão geradas ${installmentCount} parcelas mensais (~${CurrencyFormatter.formatCents(perPart)} cada).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        FinanceOutlinedButton(
          text = "Data: ${DateUtils.formatShortDate(dateMillis)}",
          icon = Icons.Outlined.CalendarToday,
          onClick = { showDatePickerFor = "TX" },
          modifier = Modifier.weight(1f),
        )
      }

      if (!useCreditCard) {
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
              shape = RoundedCornerShape(8.dp),
              colors = chipColors,
            )
          }
        }

        HorizontalDivider(color = atmosphere.divider)

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              if (txType == TransactionType.INCOME) "Já foi recebida?" else "Já foi pago?",
              style = MaterialTheme.typography.titleSmall,
            )
            Text(
              if (isPaid) "Confirmado no saldo" else "Pendente",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Switch(
            checked = isPaid,
            onCheckedChange = {
              isPaid = it
              if (!it && txType == TransactionType.EXPENSE) hasDueDate = true
            },
            modifier = Modifier.testTag("tx_paid_switch"),
          )
        }

        if (txType == TransactionType.EXPENSE) {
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
              FinanceOutlinedButton(
                text = "Vencimento: ${DateUtils.formatShortDate(dueDateMillis)}",
                icon = Icons.Outlined.CalendarToday,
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
                    Icons.Outlined.NotificationsActive,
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
                      shape = RoundedCornerShape(8.dp),
                      colors = chipColors,
                    )
                  }
                }
              }
            }
          }
        }
      }

      OutlinedTextField(
        value = notes,
        onValueChange = { notes = it },
        label = { Text("Anotações (opcional)") },
        placeholder = { Text("Detalhes, observações...") },
        minLines = 2,
        maxLines = 4,
        shape = RoundedCornerShape(8.dp),
        colors = fieldColors,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("tx_notes_input"),
      )

      FinancePrimaryButton(
        text = confirmLabel,
        icon = Icons.Outlined.Check,
        onClick = {
          val cleanTitle = title.trim()
          val parsedCents = CurrencyFormatter.parseBrlInputToCents(amountText)
          if (cleanTitle.isBlank()) {
            titleError = "Informe uma descrição para o lançamento."
          }
          if (parsedCents == null || parsedCents <= 0L) {
            amountError = "Informe um valor válido maior que R$ 0,00."
          }
          if (cleanTitle.isNotBlank() && parsedCents != null && parsedCents > 0L) {
            val activeCardId = if (txType == TransactionType.EXPENSE && useCreditCard) selectedCardId else null
            val activeAccountId = if (activeCardId == null) selectedAccountId else null
            val baseTx = Transaction(
              id = initialTransaction?.id ?: 0L,
              title = cleanTitle,
              amountCents = parsedCents,
              type = txType,
              categoryId = selectedCategoryId,
              accountId = activeAccountId,
              cardId = activeCardId,
              dateMillis = dateMillis,
              dueDateMillis = if (!useCreditCard && hasDueDate && txType == TransactionType.EXPENSE) dueDateMillis else null,
              recurrence = if (useCreditCard) RecurrenceType.NONE else recurrence,
              isPaid = if (activeCardId != null) false else isPaid,
              reminderDaysBefore = reminderDaysBefore,
              reminderEnabled = !useCreditCard && hasDueDate && reminderEnabled,
              notes = notes.trim(),
              source = initialTransaction?.source ?: TransactionSource.MANUAL,
              sourceAppName = initialTransaction?.sourceAppName,
              installmentGroupId = initialTransaction?.installmentGroupId,
              installmentIndex = initialTransaction?.installmentIndex ?: 1,
              installmentTotal = initialTransaction?.installmentTotal ?: 1,
            )
            onSave(
              baseTx,
              parsedCents,
              if (isEditingExisting || txType == TransactionType.INCOME) 1 else installmentCount,
              activeCardId,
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

  if (showPasteAiDialog) {
    AlertDialog(
      onDismissRequest = { showPasteAiDialog = false },
      shape = RoundedCornerShape(14.dp),
      title = { Text("Extrair lançamento de texto") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            "Cole o texto de um comprovante Pix, SMS bancário ou notificação para preencher automaticamente:",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          OutlinedTextField(
            value = pasteAiText,
            onValueChange = { pasteAiText = it },
            placeholder = { Text("Ex.: Compra aprovada de R$ 129,90 em DROGARIA ARAUJO em 3x") },
            minLines = 3,
            maxLines = 6,
            shape = RoundedCornerShape(8.dp),
            colors = fieldColors,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("ai_paste_text_input"),
          )
        }
      },
      confirmButton = {
        TextButton(
          enabled = pasteAiText.isNotBlank() && !isAiBusy,
          onClick = {
            val snippet = pasteAiText.trim()
            showPasteAiDialog = false
            onAnalyzeTextWithAi(snippet, applyExtractedData)
          },
        ) {
          Text("Analisar com IA")
        }
      },
      dismissButton = {
        TextButton(onClick = { showPasteAiDialog = false }) {
          Text("Cancelar")
        }
      },
    )
  }
}
