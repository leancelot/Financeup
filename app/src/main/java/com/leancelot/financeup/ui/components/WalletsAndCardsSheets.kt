package com.leancelot.financeup.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.leancelot.financeup.core.model.AccountWithBalance
import com.leancelot.financeup.core.model.CardInvoiceSummary
import com.leancelot.financeup.core.model.CreditCard
import com.leancelot.financeup.core.model.WalletAccount
import com.leancelot.financeup.core.util.CurrencyFormatter
import com.leancelot.financeup.ui.theme.LocalSunsetAtmosphere

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletsSheet(
  accountsWithBalances: List<AccountWithBalance>,
  totalBalanceCents: Long,
  onSaveAccount: (WalletAccount) -> Unit,
  onDeleteAccount: (Long) -> Unit,
  onDismiss: () -> Unit,
) {
  val atmosphere = LocalSunsetAtmosphere.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var showAddForm by remember { mutableStateOf(false) }
  var accountName by remember { mutableStateOf("") }
  var initialBalanceText by remember { mutableStateOf("") }
  var nameError by remember { mutableStateOf<String?>(null) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
    shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp)
        .navigationBarsPadding(),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column {
          Text("Contas e carteiras", style = MaterialTheme.typography.headlineSmall)
          Text(
            "Saldo consolidado: ${CurrencyFormatter.formatCents(totalBalanceCents)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
          )
        }
        IconButton(onClick = onDismiss) {
          Icon(Icons.Rounded.Close, contentDescription = "Fechar contas")
        }
      }

      accountsWithBalances.forEach { item ->
        PastelCard(modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Box(
              modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(item.account.colorHex).copy(alpha = if (atmosphere.isDark) 0.24f else 0.36f))
                .border(0.75.dp, Color(item.account.colorHex).copy(alpha = 0.45f), RoundedCornerShape(8.dp)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                categoryIconFor(item.account.iconKey),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp),
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(item.account.name, style = MaterialTheme.typography.titleSmall)
              Text(
                "Saldo inicial: ${CurrencyFormatter.formatCents(item.account.initialBalanceCents)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Text(
              text = CurrencyFormatter.formatCents(item.currentBalanceCents),
              style = MaterialTheme.typography.titleMedium,
              color = if (item.currentBalanceCents >= 0L) atmosphere.success else atmosphere.danger,
            )
            if (accountsWithBalances.size > 1) {
              IconButton(onClick = { onDeleteAccount(item.account.id) }) {
                Icon(
                  Icons.Rounded.DeleteOutline,
                  contentDescription = "Excluir conta ${item.account.name}",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }

      AnimatedVisibility(visible = showAddForm) {
        PastelCard(containerColor = atmosphere.glassElevated.copy(alpha = 0.7f)) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text("Nova conta ou carteira", style = MaterialTheme.typography.titleSmall)
            val walletFieldColors = OutlinedTextFieldDefaults.colors(
              focusedContainerColor = atmosphere.glassElevated.copy(alpha = 0.65f),
              unfocusedContainerColor = atmosphere.glassSurface.copy(alpha = 0.55f),
              unfocusedBorderColor = atmosphere.glassBorderBottom,
              focusedTextColor = MaterialTheme.colorScheme.onSurface,
              unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
              focusedLabelColor = MaterialTheme.colorScheme.primary,
              unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
              focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
              unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
              focusedPrefixColor = MaterialTheme.colorScheme.onSurface,
              unfocusedPrefixColor = MaterialTheme.colorScheme.onSurface,
            )
            OutlinedTextField(
              value = accountName,
              onValueChange = {
                accountName = it
                nameError = null
              },
              label = { Text("Nome (ex.: Banco Inter, Dinheiro)") },
              isError = nameError != null,
              supportingText = nameError?.let { { Text(it) } },
              singleLine = true,
              shape = RoundedCornerShape(8.dp),
              colors = walletFieldColors,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("wallet_name_input"),
            )
            OutlinedTextField(
              value = initialBalanceText,
              onValueChange = { initialBalanceText = it },
              label = { Text("Saldo inicial (opcional)") },
              prefix = { Text("R$ ") },
              placeholder = { Text("0,00") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              shape = RoundedCornerShape(8.dp),
              colors = walletFieldColors,
              modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              PastelOutlinedButton(
                text = "Cancelar",
                onClick = { showAddForm = false },
                modifier = Modifier.weight(1f),
              )
              PastelPrimaryButton(
                text = "Salvar conta",
                onClick = {
                  val clean = accountName.trim()
                  if (clean.isBlank()) {
                    nameError = "Informe o nome da conta."
                    return@PastelPrimaryButton
                  }
                  val initialCents = if (initialBalanceText.isBlank()) {
                    0L
                  } else {
                    CurrencyFormatter.parseBrlInputToCents(initialBalanceText) ?: 0L
                  }
                  val palette = listOf(0xFFA8DFD0L, 0xFFA9D2F5L, 0xFFC8BFE7L, 0xFFF7C6B3L)
                  onSaveAccount(
                    WalletAccount(
                      name = clean,
                      initialBalanceCents = initialCents,
                      iconKey = "account_balance_wallet",
                      colorHex = palette[accountsWithBalances.size % palette.size],
                    ),
                  )
                  accountName = ""
                  initialBalanceText = ""
                  showAddForm = false
                },
                modifier = Modifier
                  .weight(1f)
                  .testTag("save_wallet_button"),
              )
            }
          }
        }
      }

      if (!showAddForm) {
        PastelTonalButton(
          text = "Adicionar conta ou carteira",
          icon = Icons.Rounded.Add,
          onClick = { showAddForm = true },
          modifier = Modifier
            .fillMaxWidth()
            .testTag("add_wallet_button"),
        )
      }

      Spacer(Modifier.height(20.dp))
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardsAndInvoicesSheet(
  monthLabel: String,
  cardInvoices: List<CardInvoiceSummary>,
  accounts: List<WalletAccount>,
  onSaveCard: (CreditCard) -> Unit,
  onDeleteCard: (Long) -> Unit,
  onPayInvoice: (cardId: Long, fromAccountId: Long?) -> Unit,
  onDismiss: () -> Unit,
) {
  val atmosphere = LocalSunsetAtmosphere.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var showAddCard by remember { mutableStateOf(false) }
  var cardName by remember { mutableStateOf("") }
  var limitText by remember { mutableStateOf("") }
  var closingDayText by remember { mutableStateOf("10") }
  var dueDayText by remember { mutableStateOf("17") }
  var formError by remember { mutableStateOf<String?>(null) }
  var payTargetInvoice by remember { mutableStateOf<CardInvoiceSummary?>(null) }
  var selectedPayAccountId by remember(accounts) { mutableStateOf(accounts.firstOrNull()?.id) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
    shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp)
        .navigationBarsPadding(),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column {
          Text("Cartões e faturas", style = MaterialTheme.typography.headlineSmall)
          Text(
            "Faturas de $monthLabel",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        IconButton(onClick = onDismiss) {
          Icon(Icons.Rounded.Close, contentDescription = "Fechar cartões")
        }
      }

      if (cardInvoices.isEmpty() && !showAddCard) {
        PastelEmptyState(
          title = "Nenhum cartão cadastrado",
          subtitle = "Cadastre seu cartão para acompanhar o limite, fechamento e compras parceladas automaticamente.",
          showIllustration = false,
        )
      } else {
        cardInvoices.forEach { summary ->
          val ratio = if (summary.card.limitCents > 0L) {
            (summary.openAmountCents.toFloat() / summary.card.limitCents.toFloat()).coerceIn(0f, 1f)
          } else {
            0f
          }
          PastelCard(modifier = Modifier.fillMaxWidth()) {
            Column(
              modifier = Modifier.padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                  modifier = Modifier.weight(1f),
                ) {
                  Box(
                    modifier = Modifier
                      .size(38.dp)
                      .clip(RoundedCornerShape(8.dp))
                      .background(Color(summary.card.colorHex).copy(alpha = if (atmosphere.isDark) 0.24f else 0.36f))
                      .border(0.75.dp, Color(summary.card.colorHex).copy(alpha = 0.45f), RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(
                      Icons.Rounded.CreditCard,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.onSurface,
                      modifier = Modifier.size(20.dp),
                    )
                  }
                  Column {
                    Text(summary.card.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                      "Fecha dia ${summary.card.closingDay} • Vence dia ${summary.card.dueDay}",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
                IconButton(onClick = { onDeleteCard(summary.card.id) }) {
                  Icon(Icons.Rounded.DeleteOutline, contentDescription = "Excluir cartão ${summary.card.name}")
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column {
                  Text("Fatura em aberto", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  Text(
                    CurrencyFormatter.formatCents(summary.openAmountCents),
                    style = MaterialTheme.typography.titleLarge,
                    color = if (summary.openAmountCents > 0L) MaterialTheme.colorScheme.primary else atmosphere.success,
                  )
                }
                Column(horizontalAlignment = Alignment.End) {
                  Text("Limite total", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  Text(CurrencyFormatter.formatCompact(summary.card.limitCents), style = MaterialTheme.typography.titleSmall)
                }
              }

              LinearProgressIndicator(
                progress = { ratio },
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                  .fillMaxWidth()
                  .height(6.dp)
                  .clip(RoundedCornerShape(3.dp)),
              )

              if (summary.items.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  summary.items.take(4).forEach { tx ->
                    val parcel = if (tx.installmentTotal > 1) " (${tx.installmentIndex}/${tx.installmentTotal})" else ""
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                      Text(
                        "${tx.title}$parcel",
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                      )
                      Text(
                        CurrencyFormatter.formatCents(tx.amountCents),
                        style = MaterialTheme.typography.labelMedium,
                      )
                    }
                  }
                  if (summary.items.size > 4) {
                    Text(
                      "+ ${summary.items.size - 4} lançamento(s) na fatura",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }

              if (summary.openAmountCents > 0L) {
                PastelPrimaryButton(
                  text = "Pagar fatura (${CurrencyFormatter.formatCents(summary.openAmountCents)})",
                  icon = Icons.Rounded.CheckCircle,
                  onClick = { payTargetInvoice = summary },
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pay_invoice_${summary.card.id}"),
                )
              } else if (summary.totalMonthAmountCents > 0L) {
                StatusPill(
                  label = "Fatura do mês quitada",
                  icon = Icons.Rounded.CheckCircle,
                  containerColor = atmosphere.successContainer,
                  contentColor = atmosphere.success,
                )
              }
            }
          }
        }
      }

      AnimatedVisibility(visible = showAddCard) {
        PastelCard(containerColor = atmosphere.glassElevated.copy(alpha = 0.7f)) {
          val cardFieldColors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = atmosphere.glassElevated.copy(alpha = 0.65f),
            unfocusedContainerColor = atmosphere.glassSurface.copy(alpha = 0.55f),
            unfocusedBorderColor = atmosphere.glassBorderBottom,
            focusedTextColor = MaterialTheme.colorScheme.onSurface,
            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
            focusedLabelColor = MaterialTheme.colorScheme.primary,
            unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
            unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
            focusedPrefixColor = MaterialTheme.colorScheme.onSurface,
            unfocusedPrefixColor = MaterialTheme.colorScheme.onSurface,
          )
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text("Novo cartão de crédito", style = MaterialTheme.typography.titleSmall)
            OutlinedTextField(
              value = cardName,
              onValueChange = {
                cardName = it
                formError = null
              },
              label = { Text("Nome do cartão (ex.: Nubank Roxinho)") },
              singleLine = true,
              shape = RoundedCornerShape(8.dp),
              colors = cardFieldColors,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("card_name_input"),
            )
            OutlinedTextField(
              value = limitText,
              onValueChange = {
                limitText = it
                formError = null
              },
              label = { Text("Limite do cartão (R$)") },
              prefix = { Text("R$ ") },
              placeholder = { Text("3000,00") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              shape = RoundedCornerShape(8.dp),
              colors = cardFieldColors,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("card_limit_input"),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              OutlinedTextField(
                value = closingDayText,
                onValueChange = { closingDayText = it.filter(Char::isDigit).take(2) },
                label = { Text("Dia fechamento") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(8.dp),
                colors = cardFieldColors,
                modifier = Modifier.weight(1f),
              )
              OutlinedTextField(
                value = dueDayText,
                onValueChange = { dueDayText = it.filter(Char::isDigit).take(2) },
                label = { Text("Dia vencimento") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(8.dp),
                colors = cardFieldColors,
                modifier = Modifier.weight(1f),
              )
            }
            if (formError != null) {
              Text(formError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              PastelOutlinedButton(
                text = "Cancelar",
                onClick = { showAddCard = false },
                modifier = Modifier.weight(1f),
              )
              PastelPrimaryButton(
                text = "Salvar cartão",
                onClick = {
                  val clean = cardName.trim()
                  val limitCents = CurrencyFormatter.parseBrlInputToCents(limitText)
                  val closing = closingDayText.toIntOrNull()?.coerceIn(1, 28) ?: 10
                  val due = dueDayText.toIntOrNull()?.coerceIn(1, 28) ?: 17
                  if (clean.isBlank() || limitCents == null || limitCents <= 0L) {
                    formError = "Informe o nome e um limite válido maior que R$ 0,00."
                    return@PastelPrimaryButton
                  }
                  val palette = listOf(0xFFC8BFE7L, 0xFFA8DFD0L, 0xFFF7C6B3L, 0xFFA9D2F5L)
                  onSaveCard(
                    CreditCard(
                      name = clean,
                      limitCents = limitCents,
                      closingDay = closing,
                      dueDay = due,
                      colorHex = palette[cardInvoices.size % palette.size],
                    ),
                  )
                  cardName = ""
                  limitText = ""
                  showAddCard = false
                },
                modifier = Modifier
                  .weight(1f)
                  .testTag("save_card_button"),
              )
            }
          }
        }
      }

      if (!showAddCard) {
        PastelTonalButton(
          text = "Adicionar cartão de crédito",
          icon = Icons.Rounded.Add,
          onClick = { showAddCard = true },
          modifier = Modifier
            .fillMaxWidth()
            .testTag("add_card_button"),
        )
      }

      Spacer(Modifier.height(20.dp))
    }
  }

  payTargetInvoice?.let { target ->
    AlertDialog(
      onDismissRequest = { payTargetInvoice = null },
      shape = RoundedCornerShape(14.dp),
      title = { Text("Pagar fatura ${target.card.name}") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            "Valor em aberto: ${CurrencyFormatter.formatCents(target.openAmountCents)}. Escolha de qual conta deseja debitar:",
            style = MaterialTheme.typography.bodyMedium,
          )
          accounts.forEach { acc ->
            FilterChip(
              selected = selectedPayAccountId == acc.id,
              onClick = { selectedPayAccountId = acc.id },
              leadingIcon = { Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(16.dp)) },
              label = { Text(acc.name) },
              shape = RoundedCornerShape(8.dp),
              colors = FilterChipDefaults.filterChipColors(
                containerColor = atmosphere.glassSurface,
                labelColor = MaterialTheme.colorScheme.onSurface,
                iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
              ),
            )
          }
        }
      },
      confirmButton = {
        TextButton(
          onClick = {
            onPayInvoice(target.card.id, selectedPayAccountId)
            payTargetInvoice = null
          },
        ) {
          Text("Confirmar pagamento")
        }
      },
      dismissButton = {
        TextButton(onClick = { payTargetInvoice = null }) { Text("Cancelar") }
      },
    )
  }
}
