package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.core.model.Transaction
import com.example.core.util.DateUtils
import com.example.ui.FinanceUiState
import com.example.ui.TransactionFilterMode
import com.example.ui.components.HomeCompactHubCard
import com.example.ui.components.HomeCompactNoticesCard
import com.example.ui.components.HomeHeroSummaryCard
import com.example.ui.components.HomeMovementsHeader
import com.example.ui.components.HomeVisualAnalysisCard
import com.example.ui.components.PastelEmptyState
import com.example.ui.components.TransactionCardItem

/**
 * Tela principal minimalista e modular com espaço vazio limpo no topo,
 * seletor mensal integrado diretamente aos gastos/saldo e painéis compactos.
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
  onAddTransactionClick: () -> Unit,
  onEditTransaction: (Transaction) -> Unit,
  onTogglePaid: (Transaction) -> Unit,
  onDeleteTransaction: (Transaction) -> Unit,
  onOpenApprovalQueue: () -> Unit,
  onOpenWallets: () -> Unit,
  onOpenCards: () -> Unit,
  onOpenGoals: () -> Unit,
  onOpenBudgets: () -> Unit,
  onExportCsvClick: () -> Unit,
  onExportPdfClick: () -> Unit,
  onRequestPostNotifications: () -> Unit,
  onOpenListenerSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val monthLabel = DateUtils.formatMonthYear(state.selectedYear, state.selectedMonth)
  val list = state.filteredTransactions
  val todayStart = DateUtils.startOfTodayMillis()

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Espaço vazio limpo no topo (sem "Visão do mês", "RESUMO FINANCEIRO" nem seletor lateral)
    item { Spacer(Modifier.height(10.dp)) }

    item {
      HomeHeroSummaryCard(
        monthLabel = monthLabel,
        state = state,
        onShiftMonth = onShiftMonth,
        onAddTransactionClick = onAddTransactionClick,
        onExportCsvClick = onExportCsvClick,
        onExportPdfClick = onExportPdfClick,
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
        isListenerPermissionGranted = isListenerPermissionGranted,
        isNotificationPostGranted = isNotificationPostGranted,
        onOpenApprovalQueue = onOpenApprovalQueue,
        onOpenBudgets = onOpenBudgets,
        onRequestPostNotifications = onRequestPostNotifications,
        onOpenListenerSettings = onOpenListenerSettings,
      )
    }

    if (state.monthTransactions.isNotEmpty()) {
      item {
        HomeVisualAnalysisCard(
          monthLabel = monthLabel,
          state = state,
          onSelectChartCategory = onSelectChartCategory,
        )
      }
    }

    item {
      HomeMovementsHeader(
        monthLabel = monthLabel,
        state = state,
        onSearchChange = onSearchChange,
        onFilterModeChange = onFilterModeChange,
        onFilterCategoryChange = onFilterCategoryChange,
        onCreateCategory = onCreateCategory,
      )
    }

    if (state.monthTransactions.isEmpty()) {
      item {
        PastelEmptyState(
          title = "Nenhuma movimentação em $monthLabel",
          subtitle = "Adicione receitas, despesas ou compras parceladas para acompanhar todo o seu mês.",
          actionLabel = "Novo lançamento",
          onAction = onAddTransactionClick,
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
        TransactionCardItem(
          tx = tx,
          category = state.categories.firstOrNull { it.id == tx.categoryId },
          account = state.accounts.firstOrNull { it.id == tx.accountId },
          card = state.cards.firstOrNull { it.id == tx.cardId },
          todayStartMillis = todayStart,
          onEdit = { onEditTransaction(tx) },
          onTogglePaid = { onTogglePaid(tx) },
          onDelete = { onDeleteTransaction(tx) },
        )
      }
    }

    item { Spacer(Modifier.height(84.dp)) }
  }
}
