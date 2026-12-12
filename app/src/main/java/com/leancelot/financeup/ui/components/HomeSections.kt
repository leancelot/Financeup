package com.leancelot.financeup.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.leancelot.financeup.core.util.CurrencyFormatter
import com.leancelot.financeup.ui.FinanceUiState
import com.leancelot.financeup.ui.theme.LocalFinanceAtmosphere

/**
 * Cabeçalho da referência: avatar circular, saudação pequena sobre o título
 * em negrito e sino em círculo branco com badge de pendências.
 */
@Composable
fun ReferenceHeader(
  title: String,
  pendingCount: Int,
  onOpenNotifications: () -> Unit,
  modifier: Modifier = Modifier,
  onOpenAgent: (() -> Unit)? = null,
  hasUnreadSystemNotices: Boolean = false,
) {
  val atmosphere = LocalFinanceAtmosphere.current
  Row(
    modifier = modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Box(
      modifier = Modifier
        .size(46.dp)
        .shadow(
          elevation = 12.dp,
          shape = CircleShape,
          clip = false,
          ambientColor = atmosphere.softShadow.copy(alpha = if (atmosphere.isDark) 0.20f else 0.05f),
          spotColor = atmosphere.softShadow.copy(alpha = if (atmosphere.isDark) 0.24f else 0.08f),
        )
        .clip(CircleShape)
        .background(
          Brush.linearGradient(
            colors = listOf(
              MaterialTheme.colorScheme.primary,
              MaterialTheme.colorScheme.secondary,
            ),
          ),
        ),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = "L",
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onPrimary,
      )
    }
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = "Olá, Leandro",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = title,
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onBackground,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
    if (onOpenAgent != null) {
      Box(
        modifier = Modifier
          .size(46.dp)
          .shadow(
            elevation = 12.dp,
            shape = CircleShape,
            clip = false,
            ambientColor = atmosphere.softShadow.copy(alpha = if (atmosphere.isDark) 0.20f else 0.05f),
            spotColor = atmosphere.softShadow.copy(alpha = if (atmosphere.isDark) 0.24f else 0.08f),
          )
          .clip(CircleShape)
          .background(atmosphere.cardSurface)
          .clickable(role = Role.Button) { onOpenAgent() }
          .testTag("home_agent_button"),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.AutoAwesome,
          contentDescription = "Assistente",
          tint = atmosphere.iconTint,
          modifier = Modifier.size(22.dp),
        )
      }
    }
    BadgedBox(
      badge = {
        when {
          pendingCount > 0 -> Badge(
            containerColor = atmosphere.danger,
            contentColor = MaterialTheme.colorScheme.onError,
          ) {
            Text(pendingCount.toString())
          }
          // Ponto simples: aviso novo do sistema ainda não visto.
          hasUnreadSystemNotices -> Badge(
            containerColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier.testTag("home_notifications_unread_dot"),
          )
        }
      },
    ) {
      Box(
        modifier = Modifier
          .size(46.dp)
          .shadow(
            elevation = 12.dp,
            shape = CircleShape,
            clip = false,
            ambientColor = atmosphere.softShadow.copy(alpha = if (atmosphere.isDark) 0.20f else 0.05f),
            spotColor = atmosphere.softShadow.copy(alpha = if (atmosphere.isDark) 0.24f else 0.08f),
          )
          .clip(CircleShape)
          .background(atmosphere.cardSurface)
          .clickable(role = Role.Button) { onOpenNotifications() }
          .testTag("home_notifications_button"),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.Notifications,
          contentDescription = "Notificações",
          tint = atmosphere.iconTint,
          modifier = Modifier.size(22.dp),
        )
      }
    }
  }
}

@Composable
fun HomeHeader(
  pendingCount: Int,
  onOpenNotifications: () -> Unit,
  modifier: Modifier = Modifier,
  onOpenAgent: (() -> Unit)? = null,
  hasUnreadSystemNotices: Boolean = false,
) {
  ReferenceHeader(
    title = "Visão geral",
    pendingCount = pendingCount,
    onOpenNotifications = onOpenNotifications,
    modifier = modifier,
    onOpenAgent = onOpenAgent,
    hasUnreadSystemNotices = hasUnreadSystemNotices,
  )
}

/**
 * Cartão principal da referência: rótulo com ícone, botão circular marinho,
 * gasto mensal em valor enorme com olho para ocultar e os dois subitens
 * Receitas/Saldo do mês. Seletor de mês, exportação e quitado/a pagar
 * vivem fora daqui (seção de gastos e Carteira/Histórico).
 */
@Composable
fun HomeHeroSummaryCard(
  state: FinanceUiState,
  onOpenAnalytics: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val atmosphere = LocalFinanceAtmosphere.current
  var valuesHidden by rememberSaveable { mutableStateOf(false) }
  val net = state.monthNetBalanceCents

  FinanceCard(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(32.dp),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 22.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 12.dp, vertical = 7.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.AccountBalanceWallet,
            contentDescription = null,
            tint = atmosphere.iconTint,
            modifier = Modifier.size(17.dp),
          )
          Text(
            text = "Gasto mensal",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Box(
          modifier = Modifier
            .size(42.dp)
            .shadow(
              elevation = 12.dp,
              shape = CircleShape,
              clip = false,
              ambientColor = atmosphere.softShadow.copy(alpha = if (atmosphere.isDark) 0.20f else 0.05f),
              spotColor = atmosphere.softShadow.copy(alpha = if (atmosphere.isDark) 0.24f else 0.08f),
            )
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary)
            .clickable { onOpenAnalytics() }
            .testTag("home_open_analytics_button"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.NorthEast,
            contentDescription = "Abrir análise de gastos",
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(20.dp),
          )
        }
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (valuesHidden) {
          Text(
            text = "R$ ••••••",
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            modifier = Modifier.testTag("home_monthly_spending_amount"),
          )
        } else {
          AnimatedCurrencyText(
            amountCents = state.monthExpenseCents,
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.testTag("home_monthly_spending_amount"),
          )
        }
        IconButton(
          onClick = { valuesHidden = !valuesHidden },
          modifier = Modifier
            .size(40.dp)
            .testTag("home_toggle_balance_visibility"),
        ) {
          Icon(
            imageVector = if (valuesHidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
            contentDescription = if (valuesHidden) "Mostrar gasto mensal" else "Ocultar gasto mensal",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        HeroFlowItem(
          label = "Receitas",
          cents = state.monthIncomeCents,
          hidden = valuesHidden,
          icon = Icons.Rounded.ArrowDownward,
          iconTint = atmosphere.success,
          iconContainer = atmosphere.successContainer,
          modifier = Modifier.weight(1f),
        )
        HeroFlowItem(
          label = "Saldo do mês",
          cents = net,
          hidden = valuesHidden,
          icon = if (net >= 0L) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
          iconTint = if (net >= 0L) atmosphere.success else atmosphere.danger,
          iconContainer = if (net >= 0L) atmosphere.successContainer else atmosphere.dangerContainer,
          modifier = Modifier.weight(1f),
        )
      }
    }
  }
}

@Composable
private fun HeroFlowItem(
  label: String,
  cents: Long,
  hidden: Boolean,
  icon: ImageVector,
  iconTint: Color,
  iconContainer: Color,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier,
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Box(
      modifier = Modifier
        .size(38.dp)
        .clip(CircleShape)
        .background(iconContainer),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = iconTint,
        modifier = Modifier.size(19.dp),
      )
    }
    Column {
      Text(
        text = label,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = if (hidden) "R$ ••••" else CurrencyFormatter.formatCents(cents),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
      )
    }
  }
}

private data class QuickAction(
  val label: String,
  val icon: ImageVector,
  val testTag: String,
  val onClick: () -> Unit,
)

/** Quatro botões circulares brancos com sombra e rótulo embaixo, como na referência. */
@Composable
fun HomeQuickActions(
  onAddExpense: () -> Unit,
  onAddIncome: () -> Unit,
  onOpenCards: () -> Unit,
  onOpenGoals: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val atmosphere = LocalFinanceAtmosphere.current
  val actions = listOf(
    QuickAction("Despesa", Icons.Rounded.ArrowUpward, "quick_add_expense", onAddExpense),
    QuickAction("Receita", Icons.Rounded.ArrowDownward, "quick_add_income", onAddIncome),
    QuickAction("Cartões", Icons.Rounded.CreditCard, "quick_open_cards", onOpenCards),
    QuickAction("Metas", Icons.Rounded.Savings, "quick_open_goals", onOpenGoals),
  )

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Text(
      text = "Ações rápidas",
      style = MaterialTheme.typography.titleLarge,
      color = MaterialTheme.colorScheme.onBackground,
    )
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      actions.forEach { action ->
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.width(76.dp),
        ) {
          Box(
            modifier = Modifier
              .size(56.dp)
              .shadow(
                elevation = 12.dp,
                shape = CircleShape,
                clip = false,
                ambientColor = atmosphere.softShadow.copy(alpha = if (atmosphere.isDark) 0.20f else 0.05f),
                spotColor = atmosphere.softShadow.copy(alpha = if (atmosphere.isDark) 0.24f else 0.08f),
              )
              .clip(CircleShape)
              .background(atmosphere.cardSurface)
              .clickable { action.onClick() }
              .testTag(action.testTag),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = action.icon,
              contentDescription = action.label,
              tint = atmosphere.iconTint,
              modifier = Modifier.size(24.dp),
            )
          }
          Text(
            text = action.label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
          )
        }
      }
    }
  }
}

/**
 * Seção "Visão de gastos" da referência: ritmo semanal real, pílula do
 * período, seletor de mês (movido do cartão de saldo) e barras Seg–Dom.
 */
@Composable
fun HomeSpendingOverviewCard(
  state: FinanceUiState,
  onShiftMonth: (Int) -> Unit,
  onOpenAnalytics: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val atmosphere = LocalFinanceAtmosphere.current
  val monthNames = listOf(
    "jan", "fev", "mar", "abr", "mai", "jun",
    "jul", "ago", "set", "out", "nov", "dez",
  )
  val monthLabel = "${monthNames[(state.selectedMonth - 1).coerceIn(0, 11)]}/${state.selectedYear}"

  FinanceCard(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(32.dp),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 22.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Visão de gastos",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(Modifier.height(3.dp))
          Text(
            text = "Ritmo semanal • média de ${CurrencyFormatter.formatCents(state.weeklyDailyAverageCents)}/dia",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Box(
          modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable { onOpenAnalytics() }
            .testTag("spending_open_analytics_button"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.NorthEast,
            contentDescription = "Abrir análise de gastos",
            tint = atmosphere.iconTint,
            modifier = Modifier.size(18.dp),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(atmosphere.accentSoft)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        ) {
          Text(
            text = "Esta semana",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
          )
        }
        Row(
          modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 4.dp, vertical = 2.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(
            onClick = { onShiftMonth(-1) },
            modifier = Modifier
              .size(32.dp)
              .testTag("prev_month_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
              contentDescription = "Mês anterior",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(19.dp),
            )
          }
          Text(
            text = monthLabel,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
          IconButton(
            onClick = { onShiftMonth(1) },
            modifier = Modifier
              .size(32.dp)
              .testTag("next_month_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
              contentDescription = "Próximo mês",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(19.dp),
            )
          }
        }
      }

      WeeklySpendingBarChart(weeklyTotals = state.weeklySpendingTotals)
    }
  }
}

/** Aviso compacto: só aparece quando há pendências ou alertas de orçamento. */
@Composable
fun HomeCompactNoticesCard(
  state: FinanceUiState,
  onOpenNotifications: () -> Unit,
  onOpenBudgets: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val atmosphere = LocalFinanceAtmosphere.current
  val hasPending = state.pendingCount > 0
  val hasBudgetAlerts = state.budgetAlerts.isNotEmpty()
  if (!hasPending && !hasBudgetAlerts) return

  FinanceCard(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(28.dp),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      if (hasPending) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onOpenNotifications() }
            .padding(vertical = 4.dp)
            .testTag("pending_approval_banner"),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Box(
            modifier = Modifier
              .size(40.dp)
              .clip(CircleShape)
              .background(atmosphere.warningContainer),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.PendingActions,
              contentDescription = null,
              tint = atmosphere.warning,
              modifier = Modifier.size(20.dp),
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "${state.pendingCount} notificação(ões) para aprovar",
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = "Toque para revisar os lançamentos detectados.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      if (hasBudgetAlerts) {
        if (hasPending) {
          HorizontalDivider(thickness = 0.75.dp, color = atmosphere.divider)
        }
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onOpenBudgets() }
            .padding(vertical = 4.dp)
            .testTag("budget_alert_banner"),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Box(
            modifier = Modifier
              .size(40.dp)
              .clip(CircleShape)
              .background(atmosphere.dangerContainer),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.WarningAmber,
              contentDescription = null,
              tint = atmosphere.danger,
              modifier = Modifier.size(20.dp),
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "${state.budgetAlerts.size} orçamento(s) perto do limite",
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = "Toque para ver os orçamentos do mês.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}
