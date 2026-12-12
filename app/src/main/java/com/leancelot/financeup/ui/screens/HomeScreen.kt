package com.leancelot.financeup.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.leancelot.financeup.ui.FinanceUiState
import com.leancelot.financeup.ui.components.HomeCompactNoticesCard
import com.leancelot.financeup.ui.components.HomeHeader
import com.leancelot.financeup.ui.components.HomeHeroSummaryCard
import com.leancelot.financeup.ui.components.HomeQuickActions
import com.leancelot.financeup.ui.components.HomeSpendingOverviewCard

/**
 * Tela inicial no layout da referência: cabeçalho, cartão de gasto mensal,
 * ações rápidas e visão semanal de gastos. Contas, histórico, análise,
 * cartões e metas vivem nas suas telas (Carteira, Análise, Cartões, Metas).
 */
@Composable
fun HomeScreen(
  state: FinanceUiState,
  onShiftMonth: (Int) -> Unit,
  onAddTransactionClick: () -> Unit,
  onAddIncomeClick: () -> Unit,
  onOpenNotifications: () -> Unit,
  onOpenCards: () -> Unit,
  onOpenGoals: () -> Unit,
  onOpenBudgets: () -> Unit,
  onOpenAnalytics: () -> Unit,
  contentBottomPadding: Dp = 110.dp,
  modifier: Modifier = Modifier,
  onOpenAgent: () -> Unit = {},
) {
  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 20.dp, top = 14.dp, end = 20.dp, bottom = contentBottomPadding),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item {
      HomeHeader(
        pendingCount = state.pendingCount,
        onOpenNotifications = onOpenNotifications,
        onOpenAgent = onOpenAgent,
        hasUnreadSystemNotices = state.hasUnreadSystemNotices,
      )
    }

    item {
      HomeHeroSummaryCard(
        state = state,
        onOpenAnalytics = onOpenAnalytics,
      )
    }

    item {
      HomeQuickActions(
        onAddExpense = onAddTransactionClick,
        onAddIncome = onAddIncomeClick,
        onOpenCards = onOpenCards,
        onOpenGoals = onOpenGoals,
      )
    }

    if (state.pendingCount > 0 || state.budgetAlerts.isNotEmpty()) {
      item {
        HomeCompactNoticesCard(
          state = state,
          onOpenNotifications = onOpenNotifications,
          onOpenBudgets = onOpenBudgets,
        )
      }
    }

    item {
      HomeSpendingOverviewCard(
        state = state,
        onShiftMonth = onShiftMonth,
        onOpenAnalytics = onOpenAnalytics,
      )
    }
  }
}
