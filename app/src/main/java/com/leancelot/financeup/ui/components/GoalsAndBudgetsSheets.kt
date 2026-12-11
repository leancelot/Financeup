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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.WarningAmber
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
import androidx.compose.ui.unit.dp
import com.leancelot.financeup.core.model.Category
import com.leancelot.financeup.core.model.SavingsGoal
import com.leancelot.financeup.core.model.Transaction
import com.leancelot.financeup.core.model.TransactionType
import com.leancelot.financeup.core.model.WalletAccount
import com.leancelot.financeup.core.util.CurrencyFormatter
import com.leancelot.financeup.ui.theme.LocalFinanceAtmosphere

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalsSheet(
  goals: List<SavingsGoal>,
  accounts: List<WalletAccount>,
  onSaveGoal: (SavingsGoal) -> Unit,
  onContributeGoal: (goalId: Long, amountCents: Long, fromAccountId: Long?) -> Unit,
  onDeleteGoal: (Long) -> Unit,
  onDismiss: () -> Unit,
  initialDepositGoalId: Long? = null,
  initialShowAddForm: Boolean = false,
) {
  val atmosphere = LocalFinanceAtmosphere.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var showAddForm by remember { mutableStateOf(initialShowAddForm) }
  var goalTitle by remember { mutableStateOf("") }
  var targetText by remember { mutableStateOf("") }
  var initialSavedText by remember { mutableStateOf("") }
  var formError by remember { mutableStateOf<String?>(null) }

  var depositGoal by remember {
    mutableStateOf<SavingsGoal?>(goals.firstOrNull { it.id == initialDepositGoalId })
  }
  var depositAmountText by remember { mutableStateOf("") }
  var depositAccountId by remember(accounts) { mutableStateOf<Long?>(accounts.firstOrNull()?.id) }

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
        .navigationBarsPadding(),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column {
          Text("Metas e reserva financeira", style = MaterialTheme.typography.headlineSmall)
          Text(
            "Acompanhe seus objetivos de economia",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        IconButton(onClick = onDismiss) {
          Icon(Icons.Outlined.Close, contentDescription = "Fechar metas")
        }
      }

      if (goals.isEmpty() && !showAddForm) {
        FinanceEmptyState(
          title = "Nenhuma meta criada ainda",
          subtitle = "Crie sua reserva de emergência, viagem ou meta de compra para acompanhar cada aporte.",
          showIllustration = false,
        )
      } else {
        goals.forEach { goal ->
          val ratio = if (goal.targetCents > 0L) {
            (goal.savedCents.toFloat() / goal.targetCents.toFloat()).coerceIn(0f, 1f)
          } else {
            0f
          }
          val pct = (ratio * 100f).toInt()
          FinanceCard(modifier = Modifier.fillMaxWidth()) {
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
                      .background(MaterialTheme.colorScheme.surfaceVariant)
                      .border(0.75.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(
                      Icons.Outlined.Savings,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.onSurface,
                      modifier = Modifier.size(20.dp),
                    )
                  }
                  Column {
                    Text(goal.title, style = MaterialTheme.typography.titleMedium)
                    Text(
                      "Faltam ${CurrencyFormatter.formatCents((goal.targetCents - goal.savedCents).coerceAtLeast(0L))} para a meta",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
                StatusPill(
                  label = "$pct%",
                  containerColor = MaterialTheme.colorScheme.primaryContainer,
                  contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                IconButton(onClick = { onDeleteGoal(goal.id) }) {
                  Icon(Icons.Rounded.DeleteOutline, contentDescription = "Excluir meta ${goal.title}")
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  "Guardado: ${CurrencyFormatter.formatCents(goal.savedCents)}",
                  style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                  "Alvo: ${CurrencyFormatter.formatCents(goal.targetCents)}",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }

              LinearProgressIndicator(
                progress = { ratio },
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                  .fillMaxWidth()
                  .height(6.dp)
                  .clip(RoundedCornerShape(4.dp)),
              )

              FinanceTonalButton(
                text = "Registrar aporte",
                icon = Icons.Rounded.Add,
                onClick = {
                  depositAmountText = ""
                  depositGoal = goal
                },
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("goal_deposit_${goal.id}"),
              )
            }
          }
        }
      }

      AnimatedVisibility(visible = showAddForm) {
        FinanceCard(containerColor = atmosphere.cardSurfaceElevated) {
          val goalFieldColors = OutlinedTextFieldDefaults.colors(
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
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text("Nova meta financeira", style = MaterialTheme.typography.titleSmall)
            OutlinedTextField(
              value = goalTitle,
              onValueChange = {
                goalTitle = it
                formError = null
              },
              label = { Text("Título (ex.: Reserva de emergência)") },
              singleLine = true,
              shape = RoundedCornerShape(8.dp),
              colors = goalFieldColors,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("goal_title_input"),
            )
            OutlinedTextField(
              value = targetText,
              onValueChange = {
                targetText = it
                formError = null
              },
              label = { Text("Valor alvo (R$)") },
              prefix = { Text("R$ ") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              shape = RoundedCornerShape(8.dp),
              colors = goalFieldColors,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("goal_target_input"),
            )
            OutlinedTextField(
              value = initialSavedText,
              onValueChange = { initialSavedText = it },
              label = { Text("Já guardado (opcional)") },
              prefix = { Text("R$ ") },
              placeholder = { Text("0,00") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              shape = RoundedCornerShape(8.dp),
              colors = goalFieldColors,
              modifier = Modifier.fillMaxWidth(),
            )
            if (formError != null) {
              Text(formError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              FinanceOutlinedButton(
                text = "Cancelar",
                onClick = { showAddForm = false },
                modifier = Modifier.weight(1f),
              )
              FinancePrimaryButton(
                text = "Salvar meta",
                onClick = {
                  val clean = goalTitle.trim()
                  val targetCents = CurrencyFormatter.parseBrlInputToCents(targetText)
                  if (clean.isBlank() || targetCents == null || targetCents <= 0L) {
                    formError = "Informe o título e um valor alvo válido."
                    return@FinancePrimaryButton
                  }
                  val savedCents = if (initialSavedText.isBlank()) {
                    0L
                  } else {
                    CurrencyFormatter.parseBrlInputToCents(initialSavedText) ?: 0L
                  }
                  val palette = listOf(0xFF16283FL, 0xFF2E6DA4L, 0xFF14855FL, 0xFFE8A33DL)
                  onSaveGoal(
                    SavingsGoal(
                      title = clean,
                      targetCents = targetCents,
                      savedCents = savedCents,
                      colorHex = palette[goals.size % palette.size],
                    ),
                  )
                  goalTitle = ""
                  targetText = ""
                  initialSavedText = ""
                  showAddForm = false
                },
                modifier = Modifier
                  .weight(1f)
                  .testTag("save_goal_button"),
              )
            }
          }
        }
      }

      if (!showAddForm) {
        FinancePrimaryButton(
          text = "Criar nova meta",
          icon = Icons.Rounded.Add,
          onClick = { showAddForm = true },
          modifier = Modifier
            .fillMaxWidth()
            .testTag("add_goal_button"),
        )
      }

      Spacer(Modifier.height(20.dp))
    }
  }

  depositGoal?.let { goal ->
    AlertDialog(
      onDismissRequest = { depositGoal = null },
      shape = RoundedCornerShape(14.dp),
      title = { Text("Aportar em ${goal.title}") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = depositAmountText,
            onValueChange = { depositAmountText = it },
            label = { Text("Valor do aporte (R$)") },
            prefix = { Text("R$ ") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            shape = RoundedCornerShape(8.dp),
            colors = OutlinedTextFieldDefaults.colors(
              focusedContainerColor = atmosphere.cardSurfaceElevated,
              unfocusedContainerColor = atmosphere.cardSurface,
              unfocusedBorderColor = atmosphere.borderSubtle,
              focusedTextColor = MaterialTheme.colorScheme.onSurface,
              unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
              focusedLabelColor = MaterialTheme.colorScheme.primary,
              unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
              focusedPrefixColor = MaterialTheme.colorScheme.onSurface,
              unfocusedPrefixColor = MaterialTheme.colorScheme.onSurface,
            ),
            modifier = Modifier.fillMaxWidth(),
          )
          val chipColors = FilterChipDefaults.filterChipColors(
            containerColor = atmosphere.cardSurface,
            labelColor = MaterialTheme.colorScheme.onSurface,
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
          )
          Text("Debitar saldo de qual conta?", style = MaterialTheme.typography.labelMedium)
          FilterChip(
            selected = depositAccountId == null,
            onClick = { depositAccountId = null },
            label = { Text("Somente registrar na meta") },
            shape = RoundedCornerShape(8.dp),
            colors = chipColors,
          )
          accounts.forEach { acc ->
            FilterChip(
              selected = depositAccountId == acc.id,
              onClick = { depositAccountId = acc.id },
              label = { Text(acc.name) },
              shape = RoundedCornerShape(8.dp),
              colors = chipColors,
            )
          }
        }
      },
      confirmButton = {
        TextButton(
          onClick = {
            val cents = CurrencyFormatter.parseBrlInputToCents(depositAmountText)
            if (cents != null && cents > 0L) {
              onContributeGoal(goal.id, cents, depositAccountId)
              depositGoal = null
            }
          },
        ) {
          Text("Confirmar aporte")
        }
      },
      dismissButton = {
        TextButton(onClick = { depositGoal = null }) { Text("Cancelar") }
      },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetsSheet(
  monthLabel: String,
  categories: List<Category>,
  monthTransactions: List<Transaction>,
  onUpdateBudget: (categoryId: Long, budgetCents: Long) -> Unit,
  onDismiss: () -> Unit,
) {
  val atmosphere = LocalFinanceAtmosphere.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val spentByCategory = remember(monthTransactions) {
    monthTransactions
      .filter { it.type == TransactionType.EXPENSE }
      .groupBy { it.categoryId }
      .mapValues { (_, list) -> list.sumOf { it.amountCents } }
  }
  val expenseCategories = remember(categories) {
    categories.filter { !it.name.equals("Receitas", ignoreCase = true) }
  }
  var editingCategory by remember { mutableStateOf<Category?>(null) }
  var budgetInput by remember { mutableStateOf("") }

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
        .navigationBarsPadding(),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column {
          Text("Orçamentos por categoria", style = MaterialTheme.typography.headlineSmall)
          Text(
            "Alertas automáticos ao atingir 80% e 100% em $monthLabel",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        IconButton(onClick = onDismiss) {
          Icon(Icons.Outlined.Close, contentDescription = "Fechar orçamentos")
        }
      }

      expenseCategories.forEach { cat ->
        val spent = spentByCategory[cat.id] ?: 0L
        val budget = cat.monthlyBudgetCents
        val ratio = if (budget > 0L) spent.toFloat() / budget.toFloat() else 0f
        val isDanger = budget > 0L && ratio >= 1.0f
        val isWarning = budget > 0L && ratio >= 0.80f && !isDanger

        FinanceCard(modifier = Modifier.fillMaxWidth()) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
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
                    .size(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .border(0.75.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp)),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    categoryIconFor(cat.iconKey),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(18.dp),
                  )
                }
                Column {
                  Text(cat.name, style = MaterialTheme.typography.titleSmall)
                  Text(
                    if (budget > 0L) {
                      "${CurrencyFormatter.formatCents(spent)} de ${CurrencyFormatter.formatCents(budget)}"
                    } else {
                      "Gasto: ${CurrencyFormatter.formatCents(spent)} • Sem teto"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }

              TextButton(
                onClick = {
                  editingCategory = cat
                  budgetInput = if (cat.monthlyBudgetCents > 0L) {
                    CurrencyFormatter.centsToEditableString(cat.monthlyBudgetCents)
                  } else {
                    ""
                  }
                },
                modifier = Modifier.testTag("edit_budget_${cat.id}"),
              ) {
                Text("Definir teto")
              }
            }

            if (budget > 0L) {
              LinearProgressIndicator(
                progress = { ratio.coerceIn(0f, 1f) },
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                color = when {
                  isDanger -> atmosphere.danger
                  isWarning -> atmosphere.warning
                  else -> MaterialTheme.colorScheme.primary
                },
                modifier = Modifier
                  .fillMaxWidth()
                  .height(6.dp)
                  .clip(RoundedCornerShape(3.dp)),
              )

              if (isDanger || isWarning) {
                StatusPill(
                  label = if (isDanger) "Limite excedido (${(ratio * 100).toInt()}%)" else "Atenção: ${(ratio * 100).toInt()}% usado",
                  icon = Icons.Outlined.WarningAmber,
                  containerColor = if (isDanger) atmosphere.dangerContainer else atmosphere.warningContainer,
                  contentColor = if (isDanger) atmosphere.danger else atmosphere.warning,
                )
              }
            }
          }
        }
      }

      Spacer(Modifier.height(20.dp))
    }
  }

  editingCategory?.let { cat ->
    AlertDialog(
      onDismissRequest = { editingCategory = null },
      shape = RoundedCornerShape(14.dp),
      title = { Text("Teto mensal: ${cat.name}") },
      text = {
        OutlinedTextField(
          value = budgetInput,
          onValueChange = { budgetInput = it },
          label = { Text("Valor máximo mensal (0 para remover)") },
          prefix = { Text("R$ ") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          shape = RoundedCornerShape(8.dp),
          colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = atmosphere.cardSurfaceElevated,
            unfocusedContainerColor = atmosphere.cardSurface,
            unfocusedBorderColor = atmosphere.borderSubtle,
            focusedTextColor = MaterialTheme.colorScheme.onSurface,
            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
            focusedLabelColor = MaterialTheme.colorScheme.primary,
            unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            focusedPrefixColor = MaterialTheme.colorScheme.onSurface,
            unfocusedPrefixColor = MaterialTheme.colorScheme.onSurface,
          ),
          modifier = Modifier.fillMaxWidth(),
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            val clean = budgetInput.trim()
            val cents = if (clean.isEmpty() || clean == "0" || clean == "0,00") {
              0L
            } else {
              CurrencyFormatter.parseBrlInputToCents(clean) ?: cat.monthlyBudgetCents
            }
            onUpdateBudget(cat.id, cents)
            editingCategory = null
          },
        ) {
          Text("Salvar")
        }
      },
      dismissButton = {
        TextButton(onClick = { editingCategory = null }) { Text("Cancelar") }
      },
    )
  }
}
