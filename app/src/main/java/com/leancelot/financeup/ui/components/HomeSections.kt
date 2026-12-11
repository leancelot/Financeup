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
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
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
import androidx.compose.ui.draw.scale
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
import com.leancelot.financeup.ui.theme.LocalFinanceAtmosphere


/**
 * Cabeçalho da tela inicial no estilo da referência: avatar circular,
 * saudação com o nome do app e sino com a fila de aprovações pendentes.
 */
@Composable
fun HomeHeader(
  pendingCount: Int,
  onOpenApprovalQueue: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val atmosphere = LocalFinanceAtmosphere.current
  Row(
    modifier = modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
      modifier = Modifier
        .size(44.dp)
        .clip(CircleShape)
        .background(MaterialTheme.colorScheme.primary),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = "F",
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onPrimary,
      )
    }
    Column(
      modifier = Modifier
        .weight(1f)
        .padding(start = 12.dp),
      verticalArrangement = Arrangement.spacedBy(1.dp),
    ) {
      Text(
        text = "Olá, bem-vindo de volta",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = "FinanceUp",
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
    Box(
      modifier = Modifier
        .size(44.dp)
        .clip(CircleShape)
        .background(atmosphere.cardSurface)
        .border(1.dp, atmosphere.border, CircleShape)
        .clickable(onClick = onOpenApprovalQueue)
        .testTag("home_notifications_button"),
      contentAlignment = Alignment.Center,
    ) {
      if (pendingCount > 0) {
        BadgedBox(
          badge = {
            Badge(
              containerColor = MaterialTheme.colorScheme.error,
              contentColor = MaterialTheme.colorScheme.onError,
            ) {
              Text("$pendingCount")
            }
          },
        ) {
          Icon(
            Icons.Rounded.Notifications,
            contentDescription = "Lançamentos aguardando aprovação",
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(21.dp),
          )
        }
      } else {
        Icon(
          Icons.Rounded.Notifications,
          contentDescription = "Notificações bancárias",
          tint = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.size(21.dp),
        )
      }
    }
  }
}

/**
 * Ações rápidas circulares da referência, ligadas às ações que já existem:
 * nova despesa, nova receita, cartões e metas.
 */
@Composable
fun HomeQuickActions(
  onAddExpenseClick: () -> Unit,
  onAddIncomeClick: () -> Unit,
  onOpenCards: () -> Unit,
  onOpenGoals: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier.fillMaxWidth()) {
    Text(
      text = "Ações rápidas",
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.onSurface,
    )
    Spacer(Modifier.height(12.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      QuickActionButton(
        label = "Despesa",
        icon = Icons.Rounded.ArrowUpward,
        onClick = onAddExpenseClick,
        testTag = "quick_add_expense",
        modifier = Modifier.weight(1f),
      )
      QuickActionButton(
        label = "Receita",
        icon = Icons.Rounded.ArrowDownward,
        onClick = onAddIncomeClick,
        testTag = "quick_add_income",
        modifier = Modifier.weight(1f),
      )
      QuickActionButton(
        label = "Cartões",
        icon = Icons.Rounded.CreditCard,
        onClick = onOpenCards,
        testTag = "quick_open_cards",
        modifier = Modifier.weight(1f),
      )
      QuickActionButton(
        label = "Metas",
        icon = Icons.Rounded.Savings,
        onClick = onOpenGoals,
        testTag = "quick_open_goals",
        modifier = Modifier.weight(1f),
      )
    }
  }
}

@Composable
private fun QuickActionButton(
  label: String,
  icon: ImageVector,
  onClick: () -> Unit,
  testTag: String,
  modifier: Modifier = Modifier,
) {
  val atmosphere = LocalFinanceAtmosphere.current
  val interactionSource = remember { MutableInteractionSource() }
  val pressed by interactionSource.collectIsPressedAsState()
  val scale by animateFloatAsState(
    targetValue = if (pressed) 0.94f else 1f,
    animationSpec = spring(dampingRatio = 0.76f, stiffness = 360f),
    label = "quick_action_scale",
  )
  Column(
    modifier = modifier,
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(7.dp),
  ) {
    Box(
      modifier = Modifier
        .size(56.dp)
        .scale(scale)
        .clip(CircleShape)
        .background(atmosphere.cardSurface)
        .border(1.dp, atmosphere.border, CircleShape)
        .clickable(
          interactionSource = interactionSource,
          indication = ripple(bounded = true),
          onClick = onClick,
        )
        .testTag(testTag),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(23.dp),
      )
    }
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
    )
  }
}

/**
 * Cartão de saldo no estilo da referência: rótulo, valor total bem grande e
 * receitas/despesas do mês como subitens com setas. O seletor de mês e a
 * exportação ficam no topo do cartão.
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
  val atmosphere = LocalFinanceAtmosphere.current
  var exportMenuExpanded by remember { mutableStateOf(false) }

  FinanceCard(
    shape = RoundedCornerShape(24.dp),
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          shape = RoundedCornerShape(50),
          color = MaterialTheme.colorScheme.surfaceVariant,
          contentColor = MaterialTheme.colorScheme.onSurface,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
              onClick = { onShiftMonth(-1) },
              modifier = Modifier
                .size(36.dp)
                .testTag("prev_month_button"),
            ) {
              Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDescription = "Mês anterior",
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp),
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
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 2.dp),
              )
            }
            IconButton(
              onClick = { onShiftMonth(1) },
              modifier = Modifier
                .size(36.dp)
                .testTag("next_month_button"),
            ) {
              Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Próximo mês",
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp),
              )
            }
          }
        }

        Box {
          Box(
            modifier = Modifier
              .size(40.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.primary)
              .clickable { exportMenuExpanded = true }
              .testTag("export_menu_button"),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              Icons.Rounded.Download,
              contentDescription = "Exportar relatório",
              tint = MaterialTheme.colorScheme.onPrimary,
              modifier = Modifier.size(19.dp),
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

      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
          Icon(
            Icons.Rounded.AccountBalanceWallet,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = "Saldo total",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        AnimatedCurrencyText(
          amountCents = state.totalWalletsBalanceCents,
          style = MaterialTheme.typography.displaySmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = "Saldo líquido de $monthLabel: ${CurrencyFormatter.formatCents(state.monthNetBalanceCents)}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        HeroFlowItem(
          label = "Receitas",
          value = CurrencyFormatter.formatCents(state.monthIncomeCents),
          icon = Icons.Rounded.ArrowDownward,
          accentColor = atmosphere.success,
          containerColor = atmosphere.successContainer,
          modifier = Modifier.weight(1f),
        )
        HeroFlowItem(
          label = "Despesas",
          value = CurrencyFormatter.formatCents(state.monthExpenseCents),
          icon = Icons.Rounded.ArrowUpward,
          accentColor = atmosphere.danger,
          containerColor = atmosphere.dangerContainer,
          modifier = Modifier.weight(1f),
        )
      }

      HorizontalDivider(thickness = 1.dp, color = atmosphere.divider)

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
          thickness = 1.dp,
          color = atmosphere.divider,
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
private fun HeroFlowItem(
  label: String,
  value: String,
  icon: ImageVector,
  accentColor: Color,
  containerColor: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surfaceVariant,
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(
        modifier = Modifier
          .size(32.dp)
          .clip(CircleShape)
          .background(containerColor),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = accentColor,
          modifier = Modifier.size(17.dp),
        )
      }
      Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
        )
        Text(
          text = value,
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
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
  val atmosphere = LocalFinanceAtmosphere.current
  val openInvoicesTotalCents = state.cardInvoices.sumOf { it.openAmountCents }
  val totalGoalsSavedCents = state.goals.sumOf { it.savedCents }

  FinanceCard(
    shape = RoundedCornerShape(20.dp),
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
          color = atmosphere.divider,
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
      HorizontalDivider(thickness = 0.75.dp, color = atmosphere.divider)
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
          color = atmosphere.divider,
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
  val atmosphere = LocalFinanceAtmosphere.current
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
        .size(38.dp)
        .clip(CircleShape)
        .background(
          if (highlightWarning) atmosphere.warningContainer
          else MaterialTheme.colorScheme.primaryContainer,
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
  val atmosphere = LocalFinanceAtmosphere.current
  val hasPending = state.pendingCount > 0
  val hasBudgetAlert = state.budgetAlerts.isNotEmpty()

  if (!hasPending && !hasBudgetAlert) return

  FinanceCard(
    shape = RoundedCornerShape(20.dp),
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
        if (shownAny) HorizontalDivider(thickness = 0.75.dp, color = atmosphere.divider)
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
  val atmosphere = LocalFinanceAtmosphere.current
  var chartsExpanded by remember { mutableStateOf(true) }
  var selectedChartTab by remember { mutableIntStateOf(0) }

  val segmentedColors = SegmentedButtonDefaults.colors(
    activeContainerColor = MaterialTheme.colorScheme.primaryContainer,
    activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    inactiveContainerColor = atmosphere.cardSurface,
    inactiveContentColor = MaterialTheme.colorScheme.onSurface,
  )

  val chevronRotation by animateFloatAsState(
    targetValue = if (chartsExpanded) 180f else 0f,
    animationSpec = spring(dampingRatio = 0.8f, stiffness = 280f),
    label = "charts_chevron_rotation",
  )

  FinanceCard(
    shape = RoundedCornerShape(20.dp),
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
              text = "Visão de gastos",
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = "$monthLabel • Categorias e gastos diários",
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
  val atmosphere = LocalFinanceAtmosphere.current
  val monthExpenses = state.monthExpenseTransactions
  val recent = remember(monthExpenses) {
    monthExpenses.sortedByDescending { it.dateMillis }.take(3)
  }
  val categoriesById = remember(state.categories) { state.categories.associateBy { it.id } }

  FinanceCard(
    shape = RoundedCornerShape(20.dp),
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
            color = atmosphere.divider,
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
              .background(MaterialTheme.colorScheme.surfaceVariant)
              .border(0.75.dp, atmosphere.border, RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              categoryIconFor(cat?.iconKey ?: "category"),
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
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
            text = "- ${CurrencyFormatter.formatCents(tx.amountCents)}",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }

      if (monthExpenses.size > 3) {
        HorizontalDivider(thickness = 0.75.dp, color = atmosphere.divider)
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
