package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.model.RecurrenceType
import com.example.core.model.Transaction
import com.example.core.model.TransactionSource
import com.example.core.util.CurrencyFormatter
import com.example.core.util.DateUtils
import com.example.ui.FinanceUiState
import com.example.ui.TransactionFilterMode
import com.example.ui.components.AnimatedCurrencyText
import com.example.ui.components.CategoryDonutChart
import com.example.ui.components.CategoryDropdownSelector
import com.example.ui.components.DailySpendingBarChart
import com.example.ui.components.PastelCard
import com.example.ui.components.PastelEmptyState
import com.example.ui.components.PastelTonalButton
import com.example.ui.components.StatusPill
import com.example.ui.components.categoryIconFor
import com.example.ui.theme.PastelTokens

/**
 * Tela principal unificada do financeup: combina resumo mensal, graficos compactos,
 * seletor suspenso de categorias com busca, vencimentos e lista de gastos.
 */
@Composable
fun HomeScreen(
  state: FinanceUiState,
  isListenerPermissionGranted: Boolean,
  isNotificationPostGranted: Boolean,
  onShiftMonth: (Int) -> Unit,
  onSelectChartCategory: (Long?) -> Unit,
  onSearchChange: (String) -> Unit,
  onFilterModeChange: (TransactionFilterMode) -> Unit,
  onFilterCategoryChange: (Long?) -> Unit,
  onCreateCategory: (String, (Long) -> Unit) -> Unit,
  onAddExpenseClick: () -> Unit,
  onEditTransaction: (Transaction) -> Unit,
  onTogglePaid: (Transaction) -> Unit,
  onDeleteTransaction: (Transaction) -> Unit,
  onOpenApprovalQueue: () -> Unit,
  onRequestPostNotifications: () -> Unit,
  onOpenListenerSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val monthLabel = DateUtils.formatMonthYear(state.selectedYear, state.selectedMonth)
  val diffPercent = if (state.previousMonthTotalCents > 0L) {
    (((state.monthTotalCents - state.previousMonthTotalCents).toFloat() /
      state.previousMonthTotalCents.toFloat()) * 100f).toInt()
  } else {
    null
  }
  val budgetRatio = if (state.totalBudgetCents > 0L) {
    (state.monthTotalCents.toFloat() / state.totalBudgetCents.toFloat()).coerceIn(0f, 1f)
  } else {
    0f
  }

  var chartsExpanded by remember { mutableStateOf(true) }
  var selectedChartTab by remember { mutableIntStateOf(0) } // 0 = Categorias, 1 = Diário

  val list = state.filteredTransactions
  val todayStart = DateUtils.startOfTodayMillis()

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // Cabecalho com seletor mensal
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column {
          Text(
            text = "financeup",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = "Controle mensal",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surfaceVariant,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
              onClick = { onShiftMonth(-1) },
              modifier = Modifier.testTag("prev_month_button"),
            ) {
              Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Mês anterior")
            }
            Text(
              text = monthLabel,
              style = MaterialTheme.typography.titleSmall,
              modifier = Modifier.padding(horizontal = 4.dp),
            )
            IconButton(
              onClick = { onShiftMonth(1) },
              modifier = Modifier.testTag("next_month_button"),
            ) {
              Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Próximo mês")
            }
          }
        }
      }
    }

    // Cartao resumo pastel
    item {
      val heroBrush = Brush.linearGradient(
        colors = listOf(
          MaterialTheme.colorScheme.primaryContainer,
          MaterialTheme.colorScheme.secondaryContainer,
        ),
      )
      Surface(
        shape = MaterialTheme.shapes.extraLarge,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier
            .background(heroBrush)
            .padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Total em $monthLabel",
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            if (diffPercent != null) {
              val sign = if (diffPercent > 0) "+" else ""
              StatusPill(
                label = "$sign$diffPercent% vs mês ant.",
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                contentColor = MaterialTheme.colorScheme.onSurface,
              )
            }
          }

          AnimatedCurrencyText(
            amountCents = state.monthTotalCents,
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
          )

          if (state.totalBudgetCents > 0L) {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = "Orçamento",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                )
                Text(
                  text = "${(budgetRatio * 100).toInt()}% de ${CurrencyFormatter.formatCompact(state.totalBudgetCents)}",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
              }
              LinearProgressIndicator(
                progress = { budgetRatio },
                modifier = Modifier
                  .fillMaxWidth()
                  .height(7.dp)
                  .clip(RoundedCornerShape(6.dp)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.45f),
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column {
              Text(
                text = "A pagar no mês",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
              )
              Text(
                text = CurrencyFormatter.formatCents(state.monthUnpaidCents),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
              )
            }
            PastelTonalButton(
              text = "Nova despesa",
              icon = Icons.Rounded.Add,
              onClick = onAddExpenseClick,
              containerColor = MaterialTheme.colorScheme.surface,
              contentColor = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.testTag("home_add_expense_button"),
            )
          }
        }
      }
    }

    // Banner contextual da Fila de Aprovacao
    item {
      AnimatedVisibility(visible = state.pendingCount > 0) {
        PastelCard(
          containerColor = MaterialTheme.colorScheme.tertiaryContainer,
          modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenApprovalQueue)
            .testTag("pending_approval_banner"),
        ) {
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
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.2f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                Icons.Rounded.PendingActions,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onTertiaryContainer,
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "${state.pendingCount} notificação(ões) aguardando aprovação",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
              )
              Text(
                text = "Toque para revisar lançamentos capturados",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f),
              )
            }
            Icon(
              Icons.AutoMirrored.Rounded.KeyboardArrowRight,
              contentDescription = "Abrir fila de aprovação",
              tint = MaterialTheme.colorScheme.onTertiaryContainer,
            )
          }
        }
      }
    }

    // Permissoes orientativas compactas (quando ainda nao concedidas)
    if (!isListenerPermissionGranted || !isNotificationPostGranted) {
      item {
        PastelCard(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              Icons.Rounded.NotificationsActive,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp),
            )
            Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = "Ative lembretes e leitura de push bancário quando quiser.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!isNotificationPostGranted) {
                  PastelTonalButton(
                    text = "Lembretes",
                    onClick = onRequestPostNotifications,
                    modifier = Modifier.weight(1f),
                  )
                }
                if (!isListenerPermissionGranted) {
                  PastelTonalButton(
                    text = "Push bancos",
                    onClick = onOpenListenerSettings,
                    modifier = Modifier.weight(1f),
                  )
                }
              }
            }
          }
        }
      }
    }

    // Card de Analise Visual compacto (Alterna Categorias / Diario + recolhivel)
    if (state.monthTransactions.isNotEmpty()) {
      item {
        PastelCard(modifier = Modifier.fillMaxWidth()) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clickable { chartsExpanded = !chartsExpanded },
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text("Análise visual", style = MaterialTheme.typography.titleMedium)
              Icon(
                imageVector = if (chartsExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = if (chartsExpanded) "Recolher gráficos" else "Expandir gráficos",
              )
            }

            AnimatedVisibility(visible = chartsExpanded) {
              Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                  SegmentedButton(
                    selected = selectedChartTab == 0,
                    onClick = { selectedChartTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                  ) {
                    Text("Por categoria")
                  }
                  SegmentedButton(
                    selected = selectedChartTab == 1,
                    onClick = { selectedChartTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                  ) {
                    Text("Ritmo diário")
                  }
                }

                if (selectedChartTab == 0) {
                  CategoryDonutChart(
                    slices = state.categorySlices,
                    selectedCategoryId = state.selectedChartCategoryId,
                    onSelectCategory = onSelectChartCategory,
                  )
                } else {
                  DailySpendingBarChart(dailyTotalsCents = state.dailySpendingTotals)
                }
              }
            }
          }
        }
      }
    }

    // Filtros unificados: Busca + Seletor Suspenso de Categorias + Status
    item {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Despesas e vencimentos", style = MaterialTheme.typography.titleMedium)

        OutlinedTextField(
          value = state.searchQuery,
          onValueChange = onSearchChange,
          leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
          placeholder = { Text("Buscar descrição, banco ou nota...") },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("search_transactions_input"),
        )

        CategoryDropdownSelector(
          categories = state.categories,
          selectedCategoryId = state.filterCategoryId,
          onSelectCategory = onFilterCategoryChange,
          includeAllOption = true,
          allOptionLabel = "Todas as categorias",
          onCreateCategory = { name -> onCreateCategory(name) {} },
          testTagPrefix = "filter_category_dropdown",
        )

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          TransactionFilterMode.entries.forEach { mode ->
            FilterChip(
              selected = state.filterMode == mode,
              onClick = { onFilterModeChange(mode) },
              label = { Text(mode.labelPt) },
              shape = RoundedCornerShape(12.dp),
            )
          }
        }
      }
    }

    // Lista unificada de gastos
    if (state.monthTransactions.isEmpty()) {
      item {
        PastelEmptyState(
          title = "Nenhuma despesa em $monthLabel",
          subtitle = "Adicione seu primeiro gasto manualmente ou ative a leitura de notificações bancárias.",
          actionLabel = "Adicionar despesa",
          onAction = onAddExpenseClick,
        )
      }
    } else if (list.isEmpty()) {
      item {
        PastelEmptyState(
          title = "Nenhum resultado encontrado",
          subtitle = "Tente ajustar a busca, o filtro ou selecionar outra categoria.",
          showIllustration = false,
        )
      }
    } else {
      items(list, key = { it.id }) { tx ->
        val category = state.categories.firstOrNull { it.id == tx.categoryId }
        val isOverdue = tx.dueDateMillis != null && !tx.isPaid && tx.dueDateMillis < todayStart
        PastelCard(
          modifier = Modifier
            .fillMaxWidth()
            .clickable { onEditTransaction(tx) }
            .testTag("transaction_card_${tx.id}"),
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Box(
                modifier = Modifier
                  .size(40.dp)
                  .clip(CircleShape)
                  .background(Color(category?.colorHex ?: 0xFFA8DFD0).copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  categoryIconFor(category?.iconKey ?: "category"),
                  contentDescription = null,
                  modifier = Modifier.size(20.dp),
                )
              }

              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = tx.title,
                  style = MaterialTheme.typography.titleSmall,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = "${category?.name ?: "Outros"} • ${DateUtils.formatDayMonth(tx.dateMillis)}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }

              Text(
                text = CurrencyFormatter.formatCents(tx.amountCents),
                style = MaterialTheme.typography.titleMedium,
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
              ) {
                if (tx.source == TransactionSource.NOTIFICATION && !tx.sourceAppName.isNullOrBlank()) {
                  StatusPill(
                    label = tx.sourceAppName,
                    icon = Icons.Rounded.Notifications,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                  )
                }
                if (tx.recurrence != RecurrenceType.NONE) {
                  StatusPill(
                    label = tx.recurrence.labelPt,
                    icon = Icons.Rounded.Repeat,
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                  )
                }
                if (tx.dueDateMillis != null && !tx.isPaid) {
                  StatusPill(
                    label = if (isOverdue) "Atrasado ${DateUtils.formatDayMonth(tx.dueDateMillis)}"
                    else "Vence ${DateUtils.formatDayMonth(tx.dueDateMillis)}",
                    icon = Icons.Rounded.Schedule,
                    containerColor = if (isOverdue) PastelTokens.DangerContainerLight else PastelTokens.WarningContainerLight,
                    contentColor = if (isOverdue) PastelTokens.DangerPastel else PastelTokens.WarningPastel,
                  )
                }
              }

              Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                  onClick = { onTogglePaid(tx) },
                  modifier = Modifier.testTag("toggle_paid_${tx.id}"),
                ) {
                  Icon(
                    imageVector = if (tx.isPaid) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = if (tx.isPaid) "Pago" else "Marcar como pago",
                    tint = if (tx.isPaid) PastelTokens.SuccessPastel else MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                IconButton(
                  onClick = { onDeleteTransaction(tx) },
                  modifier = Modifier.testTag("delete_tx_${tx.id}"),
                ) {
                  Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = "Excluir despesa",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }

            if (tx.notes.isNotBlank()) {
              Text(
                text = tx.notes,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }

    item { Spacer(Modifier.height(80.dp)) }
  }
}
