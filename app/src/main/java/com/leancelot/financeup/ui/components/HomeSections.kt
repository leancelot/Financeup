package com.leancelot.financeup.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.ripple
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leancelot.financeup.core.model.Transaction
import com.leancelot.financeup.core.model.TransactionType
import com.leancelot.financeup.core.util.CurrencyFormatter
import com.leancelot.financeup.core.util.DateUtils
import com.leancelot.financeup.ui.FinanceUiState
import com.leancelot.financeup.ui.theme.LocalSunsetAtmosphere

/**
 * Cartão principal com seletor do mês integrado diretamente ao resumo de receitas, gastos e saldo.
 */
@Composable
fun HomeHeroSummaryCard(
  monthLabel: String,
  state: FinanceUiState,
  onShiftMonth: (Int) -> Unit,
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
        .padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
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
            val labelEasing = CubicBezierEasing(0.25f, 0.72f, 0.22f, 1.0f)
            AnimatedContent(
              targetState = monthLabel,
              transitionSpec = {
                (fadeIn(tween(300, easing = labelEasing)) +
                  slideInVertically(tween(300, easing = labelEasing)) { it / 3 }) togetherWith
                  (fadeOut(tween(200, easing = labelEasing)) +
                    slideOutVertically(tween(200, easing = labelEasing)) { -it / 3 })
              },
              label = "home_month_label",
            ) { label ->
              Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 4.dp),
              )
            }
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
          text = "SAÍDAS DO MÊS",
          style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        AnimatedCurrencyText(
          amountCents = state.monthExpenseCents,
          style = MaterialTheme.typography.displaySmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }

      HorizontalDivider(thickness = 0.75.dp, color = atmosphere.hairlineDivider)

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        HeroMetricColumn(
          label = "Quitado",
          value = CurrencyFormatter.formatCents(state.monthPaidExpenseCents),
          dotColor = atmosphere.success,
          valueColor = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.weight(1f),
        )
        VerticalDivider(
          modifier = Modifier
            .height(30.dp)
            .padding(horizontal = 12.dp),
          thickness = 0.75.dp,
          color = atmosphere.hairlineDivider,
        )
        HeroMetricColumn(
          label = "A pagar",
          value = if (state.monthUnpaidCents > 0L) {
            CurrencyFormatter.formatCents(state.monthUnpaidCents)
          } else {
            "Tudo quitado"
          },
          dotColor = if (state.monthUnpaidCents > 0L) atmosphere.warning else atmosphere.success,
          valueColor = if (state.monthUnpaidCents > 0L) atmosphere.warning else atmosphere.success,
          modifier = Modifier.weight(1f),
        )
      }
    }
  }
}

@Composable
private fun HeroMetricColumn(
  label: String,
  value: String,
  dotColor: Color,
  valueColor: Color,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Box(
        modifier = Modifier
          .size(6.dp)
          .clip(CircleShape)
          .background(dotColor),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
      )
    }
    Text(
      text = value,
      style = MaterialTheme.typography.titleSmall,
      color = valueColor,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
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
          modifier = Modifier.height(62.dp),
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
          modifier = Modifier.height(62.dp),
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
  val interactionSource = remember { MutableInteractionSource() }
  val pressed by interactionSource.collectIsPressedAsState()
  val cellScale by animateFloatAsState(
    targetValue = if (pressed) 0.97f else 1f,
    animationSpec = spring(dampingRatio = 0.76f, stiffness = 360f),
    label = "hub_cell_scale",
  )

  Row(
    modifier = modifier
      .defaultMinSize(minHeight = 62.dp)
      .graphicsLayer {
        scaleX = cellScale
        scaleY = cellScale
      }
      .clickable(
        interactionSource = interactionSource,
        indication = ripple(),
        onClick = onClick,
      )
      .padding(horizontal = 16.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Box(
      modifier = Modifier
        .size(34.dp)
        .clip(RoundedCornerShape(8.dp))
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
        modifier = Modifier.size(18.dp),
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
 * Faixa compacta de avisos financeiros (fila de aprovação e alertas de orçamento).
 */
@Composable
fun HomeCompactNoticesCard(
  state: FinanceUiState,
  onOpenApprovalQueue: () -> Unit,
  onOpenBudgets: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val atmosphere = LocalSunsetAtmosphere.current
  val hasPending = state.pendingCount > 0
  val hasBudgetAlert = state.budgetAlerts.isNotEmpty()

  if (!hasPending && !hasBudgetAlert) return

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
            .padding(horizontal = 16.dp, vertical = 12.dp)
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
            .padding(horizontal = 16.dp, vertical = 12.dp)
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

  val chevronRotation by animateFloatAsState(
    targetValue = if (chartsExpanded) 180f else 0f,
    animationSpec = spring(dampingRatio = 0.8f, stiffness = 280f),
    label = "charts_chevron_rotation",
  )

  PastelCard(
    shape = RoundedCornerShape(12.dp),
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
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
              text = "Categorias • Gastos diários",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        Icon(
          imageVector = Icons.Rounded.ExpandMore,
          contentDescription = if (chartsExpanded) "Recolher gráficos" else "Expandir gráficos",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.graphicsLayer { rotationZ = chevronRotation },
        )
      }

      val fluidEasing = CubicBezierEasing(0.25f, 0.72f, 0.22f, 1.0f)
      AnimatedVisibility(
        visible = chartsExpanded,
        enter = expandVertically(tween(380, easing = fluidEasing)) + fadeIn(tween(320, easing = fluidEasing)),
        exit = shrinkVertically(tween(280, easing = fluidEasing)) + fadeOut(tween(220, easing = fluidEasing)),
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
                count = 2,
                baseShape = RoundedCornerShape(8.dp),
              ),
            ) { Text("Categorias") }
            SegmentedButton(
              selected = selectedChartTab == 1,
              onClick = { selectedChartTab = 1 },
              colors = segmentedColors,
              shape = SegmentedButtonDefaults.itemShape(
                index = 1,
                count = 2,
                baseShape = RoundedCornerShape(8.dp),
              ),
            ) { Text("Diário") }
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

/**
 * Prévia enxuta dos últimos lançamentos do mês com atalho direto para o Histórico completo.
 */
@Composable
fun HomeRecentPreviewCard(
  monthLabel: String,
  state: FinanceUiState,
  onEditTransaction: (Transaction) -> Unit,
  onOpenHistory: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val atmosphere = LocalSunsetAtmosphere.current
  val monthExpenses = state.monthExpenseTransactions
  val recent = remember(monthExpenses) {
    monthExpenses.sortedByDescending { it.dateMillis }.take(3)
  }
  val categoriesById = remember(state.categories) { state.categories.associateBy { it.id } }

  PastelCard(
    shape = RoundedCornerShape(12.dp),
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            Icons.Rounded.ReceiptLong,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = "Últimas saídas em $monthLabel",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
        TextButton(
          onClick = onOpenHistory,
          modifier = Modifier.testTag("open_full_history_button"),
        ) {
          Text("Histórico")
          Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = "Abrir histórico completo",
            modifier = Modifier.size(18.dp),
          )
        }
      }

      recent.forEachIndexed { index, tx ->
        if (index > 0) {
          HorizontalDivider(
            modifier = Modifier.padding(horizontal = 16.dp),
            thickness = 0.75.dp,
            color = atmosphere.hairlineDivider,
          )
        }
        val cat = categoriesById[tx.categoryId]
        val rowInteraction = remember { MutableInteractionSource() }
        val rowPressed by rowInteraction.collectIsPressedAsState()
        val rowScale by animateFloatAsState(
          targetValue = if (rowPressed) 0.985f else 1f,
          animationSpec = spring(dampingRatio = 0.78f, stiffness = 360f),
          label = "recent_row_scale",
        )

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 58.dp)
            .graphicsLayer {
              scaleX = rowScale
              scaleY = rowScale
            }
            .clickable(
              interactionSource = rowInteraction,
              indication = ripple(),
              onClick = { onEditTransaction(tx) },
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Box(
            modifier = Modifier
              .size(34.dp)
              .clip(RoundedCornerShape(8.dp))
              .background(Color(cat?.colorHex ?: 0xFFA8DFD0).copy(alpha = if (atmosphere.isDark) 0.28f else 0.42f))
              .border(0.75.dp, atmosphere.glassBorderTop, RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              categoryIconFor(cat?.iconKey ?: "category"),
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.size(17.dp),
            )
          }

          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = tx.title,
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "${cat?.name ?: "Outros"} • ${DateUtils.formatDayMonth(tx.dateMillis)}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          Text(
            text = CurrencyFormatter.formatCents(tx.amountCents),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }

      if (monthExpenses.size > 3) {
        HorizontalDivider(thickness = 0.75.dp, color = atmosphere.hairlineDivider)
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clickable(onClick = onOpenHistory)
            .padding(horizontal = 16.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.Center,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Ver todas as ${monthExpenses.size} saídas no Histórico",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }
    }
  }
}
