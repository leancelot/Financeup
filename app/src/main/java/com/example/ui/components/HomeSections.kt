package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.util.CurrencyFormatter
import com.example.ui.FinanceUiState
import com.example.ui.TransactionFilterMode
import com.example.ui.theme.LocalSunsetAtmosphere

/**
 * Cartão principal com seletor do mês integrado diretamente ao resumo de receitas, gastos e saldo.
 */
@Composable
fun HomeHeroSummaryCard(
  monthLabel: String,
  state: FinanceUiState,
  onShiftMonth: (Int) -> Unit,
  onAddTransactionClick: () -> Unit,
  onExportCsvClick: () -> Unit,
  onExportPdfClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val atmosphere = LocalSunsetAtmosphere.current
  var exportMenuExpanded by remember { mutableStateOf(false) }

  val sunsetWash = Brush.linearGradient(
    colors = listOf(
      atmosphere.orbWarmPeach.copy(alpha = if (atmosphere.isDark) 0.14f else 0.22f),
      atmosphere.orbDuskRose.copy(alpha = if (atmosphere.isDark) 0.11f else 0.15f),
      atmosphere.orbAccent.copy(alpha = if (atmosphere.isDark) 0.09f else 0.13f),
    ),
  )

  PastelCard(
    shape = RoundedCornerShape(14.dp),
    containerColor = atmosphere.glassElevated,
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .background(sunsetWash)
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Seletor mensal adaptado diretamente ao bloco de gastos/saldo + ação de exportação
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = atmosphere.glassSurface.copy(alpha = if (atmosphere.isDark) 0.78f else 0.72f),
          contentColor = MaterialTheme.colorScheme.onSurface,
          border = BorderStroke(0.75.dp, atmosphere.glassBorderBottom),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
              onClick = { onShiftMonth(-1) },
              modifier = Modifier.testTag("prev_month_button"),
            ) {
              Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDescription = "Mês anterior",
                tint = MaterialTheme.colorScheme.onSurface,
              )
            }
            Text(
              text = monthLabel,
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.padding(horizontal = 4.dp),
            )
            IconButton(
              onClick = { onShiftMonth(1) },
              modifier = Modifier.testTag("next_month_button"),
            ) {
              Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Próximo mês",
                tint = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }

        Box {
          IconButton(
            onClick = { exportMenuExpanded = true },
            modifier = Modifier
              .clip(RoundedCornerShape(8.dp))
              .border(0.75.dp, atmosphere.hairlineDivider, RoundedCornerShape(8.dp))
              .testTag("export_menu_button"),
          ) {
            Icon(
              Icons.Rounded.Download,
              contentDescription = "Exportar relatório",
              tint = MaterialTheme.colorScheme.onSurface,
            )
          }
          DropdownMenu(
            expanded = exportMenuExpanded,
            onDismissRequest = { exportMenuExpanded = false },
          ) {
            DropdownMenuItem(
              text = { Text("Exportar CSV (Excel)") },
              onClick = {
                exportMenuExpanded = false
                onExportCsvClick()
              },
              modifier = Modifier.testTag("export_csv_item"),
            )
            DropdownMenuItem(
              text = { Text("Exportar PDF") },
              onClick = {
                exportMenuExpanded = false
                onExportPdfClick()
              },
              modifier = Modifier.testTag("export_pdf_item"),
            )
          }
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = "SALDO DO MÊS",
          style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        AnimatedCurrencyText(
          amountCents = state.monthNetBalanceCents,
          style = MaterialTheme.typography.displaySmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }

      HorizontalDivider(thickness = 0.75.dp, color = atmosphere.hairlineDivider)

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            "Entradas",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            "+ ${CurrencyFormatter.formatCents(state.monthIncomeCents)}",
            style = MaterialTheme.typography.titleSmall,
            color = atmosphere.success,
          )
        }
        VerticalDivider(
          modifier = Modifier
            .height(26.dp)
            .padding(horizontal = 8.dp),
          thickness = 0.75.dp,
          color = atmosphere.hairlineDivider,
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            "Gastos",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            "- ${CurrencyFormatter.formatCents(state.monthExpenseCents)}",
            style = MaterialTheme.typography.titleSmall,
            color = atmosphere.danger,
          )
        }
        VerticalDivider(
          modifier = Modifier
            .height(26.dp)
            .padding(horizontal = 8.dp),
          thickness = 0.75.dp,
          color = atmosphere.hairlineDivider,
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            "A pagar",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            CurrencyFormatter.formatCompact(state.monthUnpaidCents),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }

      PastelTonalButton(
        text = "Novo lançamento",
        icon = Icons.Rounded.Add,
        onClick = onAddTransactionClick,
        containerColor = atmosphere.glassElevated,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("home_add_expense_button"),
      )
    }
  }
}

/**
 * Painel unificado e compacto para Contas, Cartões, Metas e Orçamentos em um único cartão modular.
 */
@Composable
fun HomeCompactHubCard(
  state: FinanceUiState,
  onOpenWallets: () -> Unit,
  onOpenCards: () -> Unit,
  onOpenGoals: () -> Unit,
  onOpenBudgets: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val atmosphere = LocalSunsetAtmosphere.current
  val openInvoicesTotalCents = state.cardInvoices.sumOf { it.openAmountCents }
  val totalGoalsSavedCents = state.goals.sumOf { it.savedCents }

  PastelCard(
    shape = RoundedCornerShape(12.dp),
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        CompactHubCell(
          title = "Contas",
          value = CurrencyFormatter.formatCompact(state.totalWalletsBalanceCents),
          icon = Icons.Rounded.AccountBalanceWallet,
          onClick = onOpenWallets,
          modifier = Modifier
            .weight(1f)
            .testTag("hub_wallets_card"),
        )
        VerticalDivider(
          modifier = Modifier.height(54.dp),
          thickness = 0.75.dp,
          color = atmosphere.hairlineDivider,
        )
        CompactHubCell(
          title = "Cartões",
          value = CurrencyFormatter.formatCompact(openInvoicesTotalCents),
          icon = Icons.Rounded.CreditCard,
          onClick = onOpenCards,
          modifier = Modifier
            .weight(1f)
            .testTag("hub_cards_card"),
        )
      }
      HorizontalDivider(thickness = 0.75.dp, color = atmosphere.hairlineDivider)
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        CompactHubCell(
          title = "Metas",
          value = CurrencyFormatter.formatCompact(totalGoalsSavedCents),
          icon = Icons.Rounded.Savings,
          onClick = onOpenGoals,
          modifier = Modifier
            .weight(1f)
            .testTag("hub_goals_card"),
        )
        VerticalDivider(
          modifier = Modifier.height(54.dp),
          thickness = 0.75.dp,
          color = atmosphere.hairlineDivider,
        )
        CompactHubCell(
          title = "Orçamentos",
          value = if (state.budgetAlerts.isEmpty()) "Em dia" else "${state.budgetAlerts.size} alerta(s)",
          icon = Icons.Rounded.PieChart,
          highlightWarning = state.budgetAlerts.isNotEmpty(),
          onClick = onOpenBudgets,
          modifier = Modifier
            .weight(1f)
            .testTag("hub_budgets_card"),
        )
      }
    }
  }
}

@Composable
private fun CompactHubCell(
  title: String,
  value: String,
  icon: ImageVector,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  highlightWarning: Boolean = false,
) {
  val atmosphere = LocalSunsetAtmosphere.current
  val iconTint = if (highlightWarning) atmosphere.warning else MaterialTheme.colorScheme.primary
  Row(
    modifier = modifier
      .defaultMinSize(minHeight = 56.dp)
      .clickable(onClick = onClick)
      .padding(horizontal = 14.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Box(
      modifier = Modifier
        .size(30.dp)
        .clip(RoundedCornerShape(7.dp))
        .background(
          if (highlightWarning) atmosphere.warningContainer
          else MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (atmosphere.isDark) 0.7f else 0.6f),
        ),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = iconTint,
        modifier = Modifier.size(16.dp),
      )
    }
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = value,
        style = MaterialTheme.typography.titleSmall,
        color = if (highlightWarning) atmosphere.warning else MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

/**
 * Faixa compacta de avisos (fila de aprovação, alertas de orçamento e permissões).
 */
@Composable
fun HomeCompactNoticesCard(
  state: FinanceUiState,
  isListenerPermissionGranted: Boolean,
  isNotificationPostGranted: Boolean,
  onOpenApprovalQueue: () -> Unit,
  onOpenBudgets: () -> Unit,
  onRequestPostNotifications: () -> Unit,
  onOpenListenerSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val atmosphere = LocalSunsetAtmosphere.current
  val hasPending = state.pendingCount > 0
  val hasBudgetAlert = state.budgetAlerts.isNotEmpty()
  val needsPermissions = !isListenerPermissionGranted || !isNotificationPostGranted

  if (!hasPending && !hasBudgetAlert && !needsPermissions) return

  PastelCard(
    shape = RoundedCornerShape(12.dp),
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      var shownAny = false

      if (hasPending) {
        shownAny = true
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clickable(onClick = onOpenApprovalQueue)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("pending_approval_banner"),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            Icons.Rounded.PendingActions,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = "${state.pendingCount} lançamento(s) aguardando aprovação",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
          )
          Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = "Abrir fila de aprovação",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      if (hasBudgetAlert) {
        if (shownAny) HorizontalDivider(thickness = 0.75.dp, color = atmosphere.hairlineDivider)
        shownAny = true
        val topAlert = state.budgetAlerts.first()
        val isExceeded = topAlert.ratio >= 1.0f
        val accent = if (isExceeded) atmosphere.danger else atmosphere.warning
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clickable(onClick = onOpenBudgets)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("budget_alert_banner"),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            Icons.Rounded.WarningAmber,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = if (isExceeded) {
              "Orçamento excedido: ${topAlert.category.name}"
            } else {
              "${topAlert.category.name}: ${(topAlert.ratio * 100).toInt()}% do teto"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = accent,
            modifier = Modifier.weight(1f),
          )
          Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = "Abrir orçamentos",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      if (needsPermissions) {
        if (shownAny) HorizontalDivider(thickness = 0.75.dp, color = atmosphere.hairlineDivider)
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            Icons.Rounded.NotificationsActive,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = "Ativar leitura e lembretes",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
          )
          if (!isNotificationPostGranted) {
            TextButton(onClick = onRequestPostNotifications) {
              Text("Lembretes")
            }
          }
          if (!isListenerPermissionGranted) {
            TextButton(onClick = onOpenListenerSettings) {
              Text("Push")
            }
          }
        }
      }
    }
  }
}

/**
 * Gráficos mensais recolhíveis (iniciam compactados para manter a tela limpa e minimalista).
 */
@Composable
fun HomeVisualAnalysisCard(
  monthLabel: String,
  state: FinanceUiState,
  onSelectChartCategory: (Long?) -> Unit,
  modifier: Modifier = Modifier,
) {
  val atmosphere = LocalSunsetAtmosphere.current
  var chartsExpanded by remember { mutableStateOf(false) }
  var selectedChartTab by remember { mutableIntStateOf(0) }

  val segmentedColors = SegmentedButtonDefaults.colors(
    activeContainerColor = MaterialTheme.colorScheme.primaryContainer,
    activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    inactiveContainerColor = atmosphere.glassSurface,
    inactiveContentColor = MaterialTheme.colorScheme.onSurface,
  )

  PastelCard(
    shape = RoundedCornerShape(12.dp),
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .defaultMinSize(minHeight = 48.dp)
          .clip(RoundedCornerShape(8.dp))
          .clickable { chartsExpanded = !chartsExpanded }
          .testTag("visual_analysis_toggle"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.weight(1f),
        ) {
          Icon(
            Icons.Rounded.BarChart,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
          )
          Column {
            Text(
              text = "Análise de $monthLabel",
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = "Categorias • Fluxo • Gastos diários",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        Icon(
          imageVector = if (chartsExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
          contentDescription = if (chartsExpanded) "Recolher gráficos" else "Expandir gráficos",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      val fluidEasing = CubicBezierEasing(0.18f, 1.0f, 0.30f, 1.0f)
      AnimatedVisibility(
        visible = chartsExpanded,
        enter = expandVertically(tween(300, easing = fluidEasing)) + fadeIn(tween(240, easing = fluidEasing)),
        exit = shrinkVertically(tween(240, easing = fluidEasing)) + fadeOut(tween(180, easing = fluidEasing)),
      ) {
        Column(
          modifier = Modifier.padding(top = 12.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
              selected = selectedChartTab == 0,
              onClick = { selectedChartTab = 0 },
              colors = segmentedColors,
              shape = SegmentedButtonDefaults.itemShape(
                index = 0,
                count = 3,
                baseShape = RoundedCornerShape(8.dp),
              ),
            ) { Text("Categorias") }
            SegmentedButton(
              selected = selectedChartTab == 1,
              onClick = { selectedChartTab = 1 },
              colors = segmentedColors,
              shape = SegmentedButtonDefaults.itemShape(
                index = 1,
                count = 3,
                baseShape = RoundedCornerShape(8.dp),
              ),
            ) { Text("Fluxo") }
            SegmentedButton(
              selected = selectedChartTab == 2,
              onClick = { selectedChartTab = 2 },
              colors = segmentedColors,
              shape = SegmentedButtonDefaults.itemShape(
                index = 2,
                count = 3,
                baseShape = RoundedCornerShape(8.dp),
              ),
            ) { Text("Diário") }
          }

          when (selectedChartTab) {
            0 -> CategoryDonutChart(
              slices = state.categorySlices,
              selectedCategoryId = state.selectedChartCategoryId,
              onSelectCategory = onSelectChartCategory,
            )
            1 -> CashflowComparisonBar(
              incomeCents = state.monthIncomeCents,
              expenseCents = state.monthExpenseCents,
              netCents = state.monthNetBalanceCents,
            )
            else -> DailySpendingBarChart(dailyTotalsCents = state.dailySpendingTotals)
          }
        }
      }
    }
  }
}

/**
 * Cabeçalho e filtros da lista de lançamentos do mês selecionado.
 */
@Composable
fun HomeMovementsHeader(
  monthLabel: String,
  state: FinanceUiState,
  onSearchChange: (String) -> Unit,
  onFilterModeChange: (TransactionFilterMode) -> Unit,
  onFilterCategoryChange: (Long?) -> Unit,
  onCreateCategory: (String, (Long) -> Unit) -> Unit,
  modifier: Modifier = Modifier,
) {
  val atmosphere = LocalSunsetAtmosphere.current
  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Text(
      text = "Movimentações • $monthLabel",
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.onBackground,
    )

    OutlinedTextField(
      value = state.searchQuery,
      onValueChange = onSearchChange,
      leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
      placeholder = { Text("Buscar descrição, banco ou nota...") },
      singleLine = true,
      shape = RoundedCornerShape(8.dp),
      colors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = atmosphere.glassSurface,
        unfocusedContainerColor = atmosphere.glassSurface,
        unfocusedBorderColor = atmosphere.glassBorderBottom,
        focusedTextColor = MaterialTheme.colorScheme.onSurface,
        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
        focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
      ),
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
          shape = RoundedCornerShape(8.dp),
          colors = FilterChipDefaults.filterChipColors(
            containerColor = atmosphere.glassSurface,
            labelColor = MaterialTheme.colorScheme.onSurface,
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
          ),
        )
      }
    }
  }
}
