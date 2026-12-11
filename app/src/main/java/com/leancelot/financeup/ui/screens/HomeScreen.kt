package com.leancelot.financeup.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.leancelot.financeup.core.model.Transaction
import com.leancelot.financeup.core.util.DateUtils
import com.leancelot.financeup.ui.FinanceUiState
import com.leancelot.financeup.ui.components.FinanceEmptyState
import com.leancelot.financeup.ui.components.HomeCompactHubCard
import com.leancelot.financeup.ui.components.HomeCompactNoticesCard
import com.leancelot.financeup.ui.components.HomeHeader
import com.leancelot.financeup.ui.components.HomeHeroSummaryCard
import com.leancelot.financeup.ui.components.HomeQuickActions
import com.leancelot.financeup.ui.components.HomeRecentPreviewCard
import com.leancelot.financeup.ui.components.HomeVisualAnalysisCard

/**
 * Tela inicial profissional: cabeçalho, cartão de saldo, ações rápidas,
 * painel de contas/cartões/metas, avisos, gráficos e últimas saídas.
 * O histórico completo fica na aba dedicada "Histórico".
 */
@Composable
fun HomeScreen(
  state: FinanceUiState,
  onShiftMonth: (Int) -> Unit,
  onSelectChartCategory: (Long?) -> Unit,
  onAddTransactionClick: () -> Unit,
  onAddIncomeClick: () -> Unit,
  onEditTransaction: (Transaction) -> Unit,
  onTogglePaid: (Transaction) -> Unit,
  onDeleteTransaction: (Transaction) -> Unit,
  onOpenHistory: () -> Unit,
  onOpenApprovalQueue: () -> Unit,
  onOpenWallets: () -> Unit,
  onOpenCards: () -> Unit,
  onOpenGoals: () -> Unit,
  onOpenBudgets: () -> Unit,
  onExportCsvClick: () -> Unit,
  onExportPdfClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val monthLabel = DateUtils.formatMonthYear(state.selectedYear, state.selectedMonth)

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {

    item {
      HomeHeader(
        pendingCount = state.pendingCount,
        onOpenApprovalQueue = onOpenApprovalQueue,
      )
    }

    item {
      HomeHeroSummaryCard(
        monthLabel = monthLabel,
        state = state,
        onShiftMonth = onShiftMonth,
        onExportCsvClick = onExportCsvClick,
        onExportPdfClick = onExportPdfClick,
      )
    }

    item {
      HomeQuickActions(
        onAddExpenseClick = onAddTransactionClick,
        onAddIncomeClick = onAddIncomeClick,
        onOpenCards = onOpenCards,
        onOpenGoals = onOpenGoals,
      )
    }

    item {
      HomeCompactHubCard(
        state = state,
        onOpenWallets = onOpenWallets,
        onOpenCards = onOpenCards,
        onOpenGoals = onOpenGoals,
        onOpenBudgets = onOpenBudgets,
      )
    }

    item {
      HomeCompactNoticesCard(
        state = state,
        onOpenApprovalQueue = onOpenApprovalQueue,
        onOpenBudgets = onOpenBudgets,
      )
    }

    if (state.monthExpenseTransactions.isNotEmpty()) {
      item {
        HomeVisualAnalysisCard(
          monthLabel = monthLabel,
          state = state,
          onSelectChartCategory = onSelectChartCategory,
        )
      }

      item {
        HomeRecentPreviewCard(
          monthLabel = monthLabel,
          state = state,
          onEditTransaction = onEditTransaction,
          onOpenHistory = onOpenHistory,
        )
      }
    } else {
      item {
        FinanceEmptyState(
          title = "Nenhuma saída em $monthLabel",
          subtitle = if (state.monthIncomeCents > 0L) {
            "Suas receitas estão registradas no Histórico. Toque no botão + para lançar uma saída."
          } else {
            "Toque no botão + para registrar suas despesas ou compras parceladas."
          },
          actionLabel = "Novo lançamento",
          onAction = onAddTransactionClick,
        )
      }
    }
  }
}
