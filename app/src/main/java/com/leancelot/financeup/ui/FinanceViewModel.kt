package com.leancelot.financeup.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.result.IntentSenderRequest
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.leancelot.financeup.core.ai.ExtractedTransactionData
import com.leancelot.financeup.core.ai.TransactionAiExtractor
import com.leancelot.financeup.core.avisos.SystemNotice
import com.leancelot.financeup.core.avisos.SystemNoticeParser
import com.leancelot.financeup.core.drive.DriveAuthorizationState
import com.leancelot.financeup.core.drive.DriveBackupScheduler
import com.leancelot.financeup.core.export.ReportExporter
import com.leancelot.financeup.core.model.AccountWithBalance
import com.leancelot.financeup.core.model.BudgetAlert
import com.leancelot.financeup.core.model.CardInvoiceSummary
import com.leancelot.financeup.core.model.Category
import com.leancelot.financeup.core.model.CreditCard
import com.leancelot.financeup.core.model.CustomPastelColor
import com.leancelot.financeup.core.model.PastelPalettePreset
import com.leancelot.financeup.core.model.PendingNotification
import com.leancelot.financeup.core.model.SavingsGoal
import com.leancelot.financeup.core.model.ThemeMode
import com.leancelot.financeup.core.model.Transaction
import com.leancelot.financeup.core.model.TransactionType
import com.leancelot.financeup.core.model.UserPreferences
import com.leancelot.financeup.core.model.WalletAccount
import com.leancelot.financeup.core.notifications.BankNotificationParser
import com.leancelot.financeup.core.result.AppError
import com.leancelot.financeup.core.result.AppResult
import com.leancelot.financeup.core.result.toUserMessage
import com.leancelot.financeup.core.util.DateUtils
import com.leancelot.financeup.di.AppContainer
import com.leancelot.financeup.service.ReminderScheduler
import com.leancelot.financeup.ui.components.CategorySpendSlice
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

enum class TransactionFilterMode(val labelPt: String) {
  ALL("Todas"),
  EXPENSES("Despesas"),
  INCOME("Receitas"),
  UNPAID("A pagar"),
  INSTALLMENTS("Parceladas"),
}

data class MerchantSpend(
  val title: String,
  val count: Int,
  val categoryId: Long,
  val categoryName: String,
  val totalCents: Long,
)

data class FinanceUiState(
  val selectedYear: Int = DateUtils.currentYearMonth().first,
  val selectedMonth: Int = DateUtils.currentYearMonth().second,
  val categories: List<Category> = emptyList(),
  val accounts: List<WalletAccount> = emptyList(),
  val cards: List<CreditCard> = emptyList(),
  val goals: List<SavingsGoal> = emptyList(),
  val monthTransactions: List<Transaction> = emptyList(),
  val allTransactions: List<Transaction> = emptyList(),
  val upcomingDueTransactions: List<Transaction> = emptyList(),
  val previousMonthTotalCents: Long = 0L,
  val pendingNotifications: List<PendingNotification> = emptyList(),
  val pendingCount: Int = 0,
  val preferences: UserPreferences = UserPreferences(),
  val searchQuery: String = "",
  val filterMode: TransactionFilterMode = TransactionFilterMode.ALL,
  val filterCategoryId: Long? = null,
  val selectedChartCategoryId: Long? = null,
  val historyTabIndex: Int = 0,
  val isDriveBusy: Boolean = false,
  val isAiBusy: Boolean = false,
  val aiStatusMessage: String? = null,
  val aiErrorMessage: String? = null,
  val refiningPendingId: Long? = null,
  val systemNotices: List<SystemNotice> = emptyList(),
) {
  /** Avisos do sistema ainda não vistos na central (ponto no sino). */
  val unreadSystemNoticesCount: Int
    get() = SystemNoticeParser.unreadCount(systemNotices, preferences.systemNoticesLastSeenMillis)

  val hasUnreadSystemNotices: Boolean
    get() = unreadSystemNoticesCount > 0

  val monthExpenseTransactions: List<Transaction>
    get() = monthTransactions.filter { it.type == TransactionType.EXPENSE }

  val monthIncomeCents: Long
    get() = monthTransactions.filter { it.type == TransactionType.INCOME }.sumOf { it.amountCents }

  val monthExpenseCents: Long
    get() = monthExpenseTransactions.sumOf { it.amountCents }

  val monthPaidExpenseCents: Long
    get() = monthExpenseTransactions.filter { it.isPaid }.sumOf { it.amountCents }

  val monthNetBalanceCents: Long
    get() = monthIncomeCents - monthExpenseCents

  val monthTotalCents: Long
    get() = monthExpenseCents

  val monthUnpaidCents: Long
    get() = monthExpenseTransactions
      .filter { !it.isPaid }
      .sumOf { it.amountCents }

  val totalBudgetCents: Long
    get() = categories.sumOf { it.monthlyBudgetCents }

  val accountsWithBalances: List<AccountWithBalance>
    get() = accounts.map { account ->
      val income = allTransactions
        .filter { it.accountId == account.id && it.type == TransactionType.INCOME && it.isPaid }
        .sumOf { it.amountCents }
      val expense = allTransactions
        .filter { it.accountId == account.id && it.type == TransactionType.EXPENSE && it.isPaid }
        .sumOf { it.amountCents }
      AccountWithBalance(
        account = account,
        currentBalanceCents = account.initialBalanceCents + income - expense,
      )
    }

  val totalWalletsBalanceCents: Long
    get() = accountsWithBalances.sumOf { it.currentBalanceCents }

  val cardInvoices: List<CardInvoiceSummary>
    get() = cards.map { card ->
      val items = monthTransactions.filter { it.cardId == card.id }
      CardInvoiceSummary(
        card = card,
        openAmountCents = items.filter { !it.isPaid }.sumOf { it.amountCents },
        totalMonthAmountCents = items.sumOf { it.amountCents },
        items = items,
      )
    }

  val budgetAlerts: List<BudgetAlert>
    get() {
      val spentByCat = monthTransactions
        .filter { it.type == TransactionType.EXPENSE }
        .groupBy { it.categoryId }
        .mapValues { (_, txs) -> txs.sumOf { it.amountCents } }

      return categories
        .filter { it.monthlyBudgetCents > 0L }
        .mapNotNull { cat ->
          val spent = spentByCat[cat.id] ?: 0L
          val ratio = spent.toFloat() / cat.monthlyBudgetCents.toFloat()
          if (ratio >= 0.80f) {
            BudgetAlert(
              category = cat,
              spentCents = spent,
              budgetCents = cat.monthlyBudgetCents,
              ratio = ratio,
            )
          } else {
            null
          }
        }
        .sortedByDescending { it.ratio }
    }

  val categorySlices: List<CategorySpendSlice>
    get() {
      val expenses = monthTransactions.filter { it.type == TransactionType.EXPENSE }
      val totalExpenses = expenses.sumOf { it.amountCents }
      if (totalExpenses <= 0L) return emptyList()
      val grouped = expenses.groupBy { it.categoryId }
      return categories.mapNotNull { cat ->
        val sum = grouped[cat.id]?.sumOf { it.amountCents } ?: 0L
        if (sum > 0L) {
          CategorySpendSlice(
            category = cat,
            totalCents = sum,
            share = (sum.toFloat() / totalExpenses.toFloat()).coerceIn(0f, 1f),
          )
        } else {
          null
        }
      }.sortedByDescending { it.totalCents }
    }

  val dailySpendingTotals: List<Pair<Int, Long>>
    get() {
      val daysCount = DateUtils.daysInMonth(selectedYear, selectedMonth)
      val byDay = monthTransactions
        .filter { it.type == TransactionType.EXPENSE }
        .groupBy { DateUtils.dayOfMonth(it.dateMillis) }
      return (1..daysCount).map { day ->
        day to (byDay[day]?.sumOf { it.amountCents } ?: 0L)
      }
    }

  /**
   * Gastos da semana (segunda a domingo) que contém hoje, quando o mês
   * selecionado é o atual, ou o último dia do mês selecionado. Usa todas as
   * transações porque a semana pode atravessar a virada do mês.
   */
  val weeklySpendingTotals: List<Pair<String, Long>>
    get() {
      val labels = listOf("Seg", "Ter", "Qua", "Qui", "Sex", "Sáb", "Dom")
      val (currentYear, currentMonth) = DateUtils.currentYearMonth()
      val anchorDay = if (selectedYear == currentYear && selectedMonth == currentMonth) {
        Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
      } else {
        DateUtils.daysInMonth(selectedYear, selectedMonth)
      }
      val monday = Calendar.getInstance().apply {
        set(Calendar.YEAR, selectedYear)
        set(Calendar.MONTH, selectedMonth - 1)
        set(Calendar.DAY_OF_MONTH, anchorDay)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        val offsetFromMonday = (get(Calendar.DAY_OF_WEEK) + 5) % 7
        add(Calendar.DAY_OF_YEAR, -offsetFromMonday)
      }
      val startMillis = monday.timeInMillis
      val endMillis = DateUtils.addDays(startMillis, 7)
      val totals = LongArray(7)
      allTransactions
        .filter {
          it.type == TransactionType.EXPENSE &&
            it.dateMillis >= startMillis &&
            it.dateMillis < endMillis
        }
        .forEach { tx ->
          val dayIndex = ((tx.dateMillis - startMillis) / 86_400_000L).toInt().coerceIn(0, 6)
          totals[dayIndex] += tx.amountCents
        }
      return labels.mapIndexed { index, label -> label to totals[index] }
    }

  val weeklySpendingTotalCents: Long
    get() = weeklySpendingTotals.sumOf { it.second }

  val weeklyDailyAverageCents: Long
    get() = weeklySpendingTotalCents / 7L

  /** Maiores estabelecimentos do mês selecionado, para a tela de análise. */
  val topMerchants: List<MerchantSpend>
    get() {
      val categoriesById = categories.associateBy { it.id }
      return monthExpenseTransactions
        .groupBy { tx -> tx.title.trim().lowercase() to tx.categoryId }
        .map { (key, txs) ->
          MerchantSpend(
            title = txs.first().title,
            count = txs.size,
            categoryId = key.second,
            categoryName = categoriesById[key.second]?.name ?: "Outros",
            totalCents = txs.sumOf { it.amountCents },
          )
        }
        .sortedByDescending { it.totalCents }
        .take(5)
    }

  val filteredTransactions: List<Transaction>
    get() {
      val query = searchQuery.trim().lowercase()
      return monthTransactions.filter { tx ->
        val matchesQuery = query.isEmpty() ||
          tx.title.lowercase().contains(query) ||
          tx.notes.lowercase().contains(query) ||
          (tx.sourceAppName?.lowercase()?.contains(query) == true)

        val matchesFilter = when (filterMode) {
          TransactionFilterMode.ALL -> true
          TransactionFilterMode.EXPENSES -> tx.type == TransactionType.EXPENSE
          TransactionFilterMode.INCOME -> tx.type == TransactionType.INCOME
          TransactionFilterMode.UNPAID -> tx.type == TransactionType.EXPENSE && !tx.isPaid
          TransactionFilterMode.INSTALLMENTS -> tx.installmentTotal > 1
        }

        val matchesCategory = filterCategoryId == null || tx.categoryId == filterCategoryId
        matchesQuery && matchesFilter && matchesCategory
      }
    }
}

enum class DriveActionKind {
  CONNECT_ONLY,
  BACKUP_NOW,
  RESTORE_NOW,
}

sealed interface UiEvent {
  data class ShowMessage(val message: String) : UiEvent
  data class ShowUndoDelete(val message: String, val deleted: Transaction) : UiEvent
  data class LaunchDriveConsent(val intentSenderRequest: IntentSenderRequest) : UiEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
class FinanceViewModel(
  private val appContext: Context,
  private val container: AppContainer,
) : ViewModel() {

  private val financeRepo = container.financeRepository
  private val prefsRepo = container.preferencesRepository
  private val driveAuth = container.driveAuthManager
  private val driveRepo = container.driveBackupRepository
  private val aiExtractor = container.transactionAiExtractor
  private val systemNoticesRepo = container.systemNoticesRepository

  private val selectedYearMonth = MutableStateFlow(DateUtils.currentYearMonth())
  private val searchQuery = MutableStateFlow("")
  private val filterMode = MutableStateFlow(TransactionFilterMode.ALL)
  private val filterCategoryId = MutableStateFlow<Long?>(null)
  private val selectedChartCategoryId = MutableStateFlow<Long?>(null)
  private val historyTabIndex = MutableStateFlow(0)
  private val isDriveBusy = MutableStateFlow(false)
  private val isAiBusy = MutableStateFlow(false)
  private val aiStatusMessage = MutableStateFlow<String?>(null)
  private val aiErrorMessage = MutableStateFlow<String?>(null)
  private val refiningPendingId = MutableStateFlow<Long?>(null)
  private val systemNotices = MutableStateFlow<List<SystemNotice>>(emptyList())
  private var pendingDriveAction: DriveActionKind? = null

  private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 8)
  val events: SharedFlow<UiEvent> = _events.asSharedFlow()

  private val monthTransactionsFlow = selectedYearMonth.flatMapLatest { (y, m) ->
    financeRepo.observeTransactionsInMonth(y, m)
  }

  private val previousMonthTransactionsFlow = selectedYearMonth.flatMapLatest { (y, m) ->
    val (prevY, prevM) = DateUtils.shiftYearMonth(y, m, -1)
    financeRepo.observeTransactionsInMonth(prevY, prevM)
  }

  private val coreDataFlow = combine(
    selectedYearMonth,
    financeRepo.observeCategories(),
    monthTransactionsFlow,
    previousMonthTransactionsFlow,
    financeRepo.observeUpcomingDueTransactions(),
  ) { ym, categories, monthTx, prevMonthTx, upcoming ->
    val prevExpense = prevMonthTx.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountCents }
    CoreTuple(ym, categories, monthTx, prevExpense, upcoming)
  }

  private val portfoliosFlow = combine(
    financeRepo.observeWalletAccounts(),
    financeRepo.observeCreditCards(),
    financeRepo.observeSavingsGoals(),
  ) { accounts, cards, goals ->
    PortfolioTuple(accounts, cards, goals)
  }

  private val secondaryDataFlow = combine(
    financeRepo.observePendingNotifications(),
    financeRepo.observePendingCount(),
    prefsRepo.userPreferences,
    financeRepo.observeAllTransactions(),
  ) { pendingList, pendingCount, prefs, allTx ->
    SecondaryTuple(pendingList, pendingCount, prefs, allTx)
  }

  private val filterDataFlow = combine(
    searchQuery,
    filterMode,
    filterCategoryId,
    selectedChartCategoryId,
    isDriveBusy,
  ) { query, mode, catFilter, chartCat, driveBusy ->
    FilterTuple(query, mode, catFilter, chartCat, driveBusy)
  }

  private val aiDataFlow = combine(
    isAiBusy,
    aiStatusMessage,
    aiErrorMessage,
    refiningPendingId,
    historyTabIndex,
  ) { busy, status, err, refiningId, tabIdx ->
    AiTuple(busy, status, err, refiningId, tabIdx)
  }

  private val aiAndNoticesFlow = combine(aiDataFlow, systemNotices) { ai, notices ->
    ai to notices
  }

  val uiState: StateFlow<FinanceUiState> = combine(
    coreDataFlow,
    portfoliosFlow,
    secondaryDataFlow,
    filterDataFlow,
    aiAndNoticesFlow,
  ) { core, portfolio, secondary, filter, aiAndNotices ->
    val ai = aiAndNotices.first
    FinanceUiState(
      selectedYear = core.ym.first,
      selectedMonth = core.ym.second,
      categories = core.categories,
      accounts = portfolio.accounts,
      cards = portfolio.cards,
      goals = portfolio.goals,
      monthTransactions = core.monthTx,
      allTransactions = secondary.allTx,
      upcomingDueTransactions = core.upcoming,
      previousMonthTotalCents = core.prevTotalCents,
      pendingNotifications = secondary.pendingList,
      pendingCount = secondary.pendingCount,
      preferences = secondary.prefs,
      searchQuery = filter.query,
      filterMode = filter.mode,
      filterCategoryId = filter.catFilter,
      selectedChartCategoryId = filter.chartCat,
      historyTabIndex = ai.historyTabIndex,
      isDriveBusy = filter.driveBusy,
      isAiBusy = ai.busy,
      aiStatusMessage = ai.status,
      aiErrorMessage = ai.error,
      refiningPendingId = ai.refiningId,
      systemNotices = aiAndNotices.second,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = FinanceUiState(),
  )

  init {
    // Avisos do sistema: cache primeiro (instantâneo/offline), depois rede.
    viewModelScope.launch {
      systemNotices.value = systemNoticesRepo.cachedNotices()
      refreshSystemNotices()
    }
  }

  /** Busca avisos novos (abertura do app e da central de notificações). */
  fun refreshSystemNotices() {
    viewModelScope.launch {
      systemNotices.value = systemNoticesRepo.refreshNotices()
    }
  }

  /** Marca os avisos atuais como vistos (some o ponto do sino). */
  fun markSystemNoticesSeen() {
    val newest = systemNotices.value.maxOfOrNull { it.dateMillis } ?: return
    if (newest <= uiState.value.preferences.systemNoticesLastSeenMillis) return
    viewModelScope.launch {
      prefsRepo.setSystemNoticesLastSeenMillis(newest)
    }
  }

  fun shiftMonth(delta: Int) {
    val (y, m) = selectedYearMonth.value
    selectedYearMonth.value = DateUtils.shiftYearMonth(y, m, delta)
    selectedChartCategoryId.value = null
  }

  fun setSearchQuery(query: String) {
    searchQuery.value = query
  }

  fun setFilterMode(mode: TransactionFilterMode) {
    filterMode.value = mode
  }

  fun setFilterCategory(categoryId: Long?) {
    filterCategoryId.value = categoryId
    selectedChartCategoryId.value = categoryId
  }

  fun setSelectedChartCategory(categoryId: Long?) {
    selectedChartCategoryId.value = categoryId
    filterCategoryId.value = categoryId
  }

  fun setHistoryTabIndex(index: Int) {
    historyTabIndex.value = index.coerceIn(0, 1)
  }

  fun createCategory(name: String, onCreated: (Long) -> Unit = {}) {
    val categoryColorCycle = listOf(0xFF16283FL, 0xFF2E6DA4L, 0xFF14855FL, 0xFFE8A33DL, 0xFF667085L, 0xFF7FA8C9L)
    val chosenColor = categoryColorCycle[uiState.value.categories.size % categoryColorCycle.size]
    viewModelScope.launch {
      val newCat = Category(
        id = 0L,
        name = name,
        iconKey = "category",
        colorHex = chosenColor,
      )
      when (val result = financeRepo.saveCategory(newCat)) {
        is AppResult.Success -> {
          onCreated(result.data)
          _events.tryEmit(UiEvent.ShowMessage("Categoria \"$name\" criada."))
        }
        is AppResult.Error -> _events.tryEmit(UiEvent.ShowMessage(result.error.toUserMessage(appContext)))
      }
    }
  }

  fun updateCategoryBudget(categoryId: Long, budgetCents: Long) {
    viewModelScope.launch {
      when (val result = financeRepo.updateCategoryBudget(categoryId, budgetCents)) {
        is AppResult.Success -> _events.tryEmit(UiEvent.ShowMessage("Orçamento atualizado."))
        is AppResult.Error -> _events.tryEmit(UiEvent.ShowMessage(result.error.toUserMessage(appContext)))
      }
    }
  }

  fun saveTransaction(transaction: Transaction) {
    viewModelScope.launch {
      when (val result = financeRepo.saveTransaction(transaction)) {
        is AppResult.Success -> {
          ReminderScheduler.checkNow(appContext)
          val label = if (transaction.type == TransactionType.INCOME) "Receita salva com sucesso." else "Despesa salva com sucesso."
          _events.tryEmit(UiEvent.ShowMessage(label))
        }
        is AppResult.Error -> _events.tryEmit(UiEvent.ShowMessage(result.error.toUserMessage(appContext)))
      }
    }
  }

  fun saveTransactionWithOptions(
    base: Transaction,
    totalCents: Long,
    installmentCount: Int,
    cardId: Long?,
  ) {
    viewModelScope.launch {
      when (val result = financeRepo.saveTransactionOrInstallments(base, totalCents, installmentCount, cardId)) {
        is AppResult.Success -> {
          ReminderScheduler.checkNow(appContext)
          val msg = when {
            result.data > 1 -> "Compra parcelada salva em ${result.data} parcelas!"
            base.type == TransactionType.INCOME -> "Receita salva com sucesso."
            else -> "Despesa salva com sucesso."
          }
          _events.tryEmit(UiEvent.ShowMessage(msg))
        }
        is AppResult.Error -> _events.tryEmit(UiEvent.ShowMessage(result.error.toUserMessage(appContext)))
      }
    }
  }

  fun togglePaidStatus(transaction: Transaction) {
    viewModelScope.launch {
      val nextPaid = !transaction.isPaid
      when (val result = financeRepo.togglePaidStatus(transaction.id, nextPaid)) {
        is AppResult.Success -> {
          val msg = if (nextPaid) "Lançamento marcado como quitado!" else "Lançamento marcado como pendente."
          _events.tryEmit(UiEvent.ShowMessage(msg))
        }
        is AppResult.Error -> _events.tryEmit(UiEvent.ShowMessage(result.error.toUserMessage(appContext)))
      }
    }
  }

  fun deleteTransaction(transaction: Transaction) {
    viewModelScope.launch {
      when (val result = financeRepo.deleteTransaction(transaction.id)) {
        is AppResult.Success -> {
          val removed = result.data ?: transaction
          _events.tryEmit(UiEvent.ShowUndoDelete("Lançamento \"${removed.title}\" removido.", removed))
        }
        is AppResult.Error -> _events.tryEmit(UiEvent.ShowMessage(result.error.toUserMessage(appContext)))
      }
    }
  }

  fun undoDelete(transaction: Transaction) {
    viewModelScope.launch {
      when (val result = financeRepo.restoreDeletedTransaction(transaction)) {
        is AppResult.Success -> _events.tryEmit(UiEvent.ShowMessage("Lançamento restaurado."))
        is AppResult.Error -> _events.tryEmit(UiEvent.ShowMessage(result.error.toUserMessage(appContext)))
      }
    }
  }

  fun saveWalletAccount(account: WalletAccount) {
    viewModelScope.launch {
      when (val result = financeRepo.saveWalletAccount(account)) {
        is AppResult.Success -> _events.tryEmit(UiEvent.ShowMessage("Conta \"${account.name}\" salva."))
        is AppResult.Error -> _events.tryEmit(UiEvent.ShowMessage(result.error.toUserMessage(appContext)))
      }
    }
  }

  fun deleteWalletAccount(accountId: Long) {
    viewModelScope.launch {
      when (val result = financeRepo.deleteWalletAccount(accountId)) {
        is AppResult.Success -> _events.tryEmit(UiEvent.ShowMessage("Conta removida."))
        is AppResult.Error -> _events.tryEmit(UiEvent.ShowMessage(result.error.toUserMessage(appContext)))
      }
    }
  }

  fun saveCreditCard(card: CreditCard) {
    viewModelScope.launch {
      when (val result = financeRepo.saveCreditCard(card)) {
        is AppResult.Success -> _events.tryEmit(UiEvent.ShowMessage("Cartão \"${card.name}\" salvo."))
        is AppResult.Error -> _events.tryEmit(UiEvent.ShowMessage(result.error.toUserMessage(appContext)))
      }
    }
  }

  fun deleteCreditCard(cardId: Long) {
    viewModelScope.launch {
      when (val result = financeRepo.deleteCreditCard(cardId)) {
        is AppResult.Success -> _events.tryEmit(UiEvent.ShowMessage("Cartão removido."))
        is AppResult.Error -> _events.tryEmit(UiEvent.ShowMessage(result.error.toUserMessage(appContext)))
      }
    }
  }

  fun payCardInvoice(cardId: Long, paidFromAccountId: Long?) {
    viewModelScope.launch {
      val (year, month) = selectedYearMonth.value
      when (val result = financeRepo.payCardInvoice(cardId, year, month, paidFromAccountId)) {
        is AppResult.Success -> _events.tryEmit(UiEvent.ShowMessage("Fatura do mês marcada como paga!"))
        is AppResult.Error -> _events.tryEmit(UiEvent.ShowMessage(result.error.toUserMessage(appContext)))
      }
    }
  }

  fun saveSavingsGoal(goal: SavingsGoal) {
    viewModelScope.launch {
      when (val result = financeRepo.saveSavingsGoal(goal)) {
        is AppResult.Success -> _events.tryEmit(UiEvent.ShowMessage("Meta \"${goal.title}\" salva."))
        is AppResult.Error -> _events.tryEmit(UiEvent.ShowMessage(result.error.toUserMessage(appContext)))
      }
    }
  }

  fun contributeToGoal(goalId: Long, amountCents: Long, fromAccountId: Long?) {
    viewModelScope.launch {
      when (val result = financeRepo.contributeToGoal(goalId, amountCents, fromAccountId)) {
        is AppResult.Success -> _events.tryEmit(UiEvent.ShowMessage("Aporte registrado na meta!"))
        is AppResult.Error -> _events.tryEmit(UiEvent.ShowMessage(result.error.toUserMessage(appContext)))
      }
    }
  }

  fun deleteSavingsGoal(goalId: Long) {
    viewModelScope.launch {
      when (val result = financeRepo.deleteSavingsGoal(goalId)) {
        is AppResult.Success -> _events.tryEmit(UiEvent.ShowMessage("Meta removida."))
        is AppResult.Error -> _events.tryEmit(UiEvent.ShowMessage(result.error.toUserMessage(appContext)))
      }
    }
  }

  fun approvePending(pending: PendingNotification, editedTransaction: Transaction? = null) {
    viewModelScope.launch {
      when (val result = financeRepo.approvePendingNotification(pending.id, editedTransaction)) {
        is AppResult.Success -> _events.tryEmit(UiEvent.ShowMessage("Lançamento aprovado e salvo!"))
        is AppResult.Error -> _events.tryEmit(UiEvent.ShowMessage(result.error.toUserMessage(appContext)))
      }
    }
  }

  fun approvePendingWithOptions(
    pending: PendingNotification,
    base: Transaction,
    totalCents: Long,
    installmentCount: Int,
    cardId: Long?,
  ) {
    if (installmentCount <= 1 && cardId == null) {
      approvePending(pending, base.copy(amountCents = totalCents))
      return
    }
    viewModelScope.launch {
      when (val saveRes = financeRepo.saveTransactionOrInstallments(base, totalCents, installmentCount, cardId)) {
        is AppResult.Success -> {
          financeRepo.dismissPendingNotification(pending.id)
          ReminderScheduler.checkNow(appContext)
          _events.tryEmit(UiEvent.ShowMessage("Lançamento aprovado e salvo em ${saveRes.data} parcela(s)!"))
        }
        is AppResult.Error -> _events.tryEmit(UiEvent.ShowMessage(saveRes.error.toUserMessage(appContext)))
      }
    }
  }

  fun dismissPending(pending: PendingNotification) {
    viewModelScope.launch {
      when (val result = financeRepo.dismissPendingNotification(pending.id)) {
        is AppResult.Success -> _events.tryEmit(UiEvent.ShowMessage("Notificação descartada."))
        is AppResult.Error -> _events.tryEmit(UiEvent.ShowMessage(result.error.toUserMessage(appContext)))
      }
    }
  }

  fun simulateBankNotification(packageName: String, title: String, text: String) {
    viewModelScope.launch {
      val parsed = BankNotificationParser.parse(
        packageName = packageName,
        rawTitle = title,
        rawText = text,
        rawBigText = text,
        receivedAtMillis = System.currentTimeMillis(),
        monitoredPackages = setOf(packageName),
      )
      if (parsed == null) {
        _events.tryEmit(UiEvent.ShowMessage("Não foi possível identificar um valor em R$ nessa notificação."))
        return@launch
      }
      when (val res = financeRepo.enqueueNotification(parsed)) {
        is AppResult.Success -> {
          val msg = if (res.data) {
            "Notificação de ${parsed.appDisplayName} enviada para aprovação."
          } else {
            "Notificação duplicada ignorada automaticamente."
          }
          _events.tryEmit(UiEvent.ShowMessage(msg))
        }
        is AppResult.Error -> _events.tryEmit(UiEvent.ShowMessage(res.error.toUserMessage(appContext)))
      }
    }
  }

  fun clearAiError() {
    aiErrorMessage.value = null
  }

  fun extractTransactionFromReceiptUri(
    uri: Uri,
    onExtracted: (ExtractedTransactionData) -> Unit,
  ) {
    if (isAiBusy.value) return
    val categoriesSnapshot = uiState.value.categories
    viewModelScope.launch {
      isAiBusy.value = true
      aiErrorMessage.value = null
      aiStatusMessage.value = "Lendo comprovante com OCR e IA..."
      try {
        val bitmap = TransactionAiExtractor.decodeReceiptBitmap(appContext, uri)
        val extracted = aiExtractor.extractFromReceiptBitmap(bitmap, categoriesSnapshot)
        onExtracted(extracted)
        _events.tryEmit(UiEvent.ShowMessage("Dados extraídos: ${extracted.merchantName}"))
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        aiErrorMessage.value = formatAiErrorMessage(e)
      } finally {
        isAiBusy.value = false
        aiStatusMessage.value = null
      }
    }
  }

  fun extractTransactionFromText(
    rawText: String,
    onExtracted: (ExtractedTransactionData) -> Unit,
  ) {
    if (isAiBusy.value) return
    val categoriesSnapshot = uiState.value.categories
    viewModelScope.launch {
      isAiBusy.value = true
      aiErrorMessage.value = null
      aiStatusMessage.value = "Interpretando texto financeiro com IA..."
      try {
        val extracted = aiExtractor.extractFromText(rawText, sourceHint = null, categories = categoriesSnapshot)
        onExtracted(extracted)
        _events.tryEmit(UiEvent.ShowMessage("Dados extraídos: ${extracted.merchantName}"))
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        aiErrorMessage.value = formatAiErrorMessage(e)
      } finally {
        isAiBusy.value = false
        aiStatusMessage.value = null
      }
    }
  }

  fun scanReceiptIntoPendingQueue(uri: Uri) {
    if (isAiBusy.value) return
    val categoriesSnapshot = uiState.value.categories
    viewModelScope.launch {
      isAiBusy.value = true
      aiErrorMessage.value = null
      aiStatusMessage.value = "Escaneando cupom para a fila..."
      try {
        val bitmap = TransactionAiExtractor.decodeReceiptBitmap(appContext, uri)
        val extracted = aiExtractor.extractFromReceiptBitmap(bitmap, categoriesSnapshot)
        val now = System.currentTimeMillis()
        val pending = PendingNotification(
          packageName = "ai.ocr.receipt",
          appDisplayName = "OCR • IA",
          title = extracted.merchantName,
          snippet = extracted.notes.ifBlank { "Extraído automaticamente de imagem (${extracted.categoryName})" },
          detectedAmountCents = extracted.amountCents,
          detectedType = extracted.transactionType,
          suggestedCategoryId = extracted.categoryId,
          receivedAtMillis = extracted.dateMillis ?: now,
          dedupKey = "ai-ocr-$now-${extracted.amountCents}",
        )
        when (val res = financeRepo.enqueueNotification(pending)) {
          is AppResult.Success -> _events.tryEmit(
            UiEvent.ShowMessage("Comprovante \"${extracted.merchantName}\" adicionado para aprovação!"),
          )
          is AppResult.Error -> _events.tryEmit(UiEvent.ShowMessage(res.error.toUserMessage(appContext)))
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        val msg = formatAiErrorMessage(e)
        aiErrorMessage.value = msg
        _events.tryEmit(UiEvent.ShowMessage(msg))
      } finally {
        isAiBusy.value = false
        aiStatusMessage.value = null
      }
    }
  }

  fun refinePendingWithAi(pending: PendingNotification) {
    if (refiningPendingId.value != null || isAiBusy.value) return
    val categoriesSnapshot = uiState.value.categories
    viewModelScope.launch {
      refiningPendingId.value = pending.id
      aiErrorMessage.value = null
      try {
        val raw = buildString {
          appendLine("Banco/App: ${pending.appDisplayName}")
          appendLine("Título atual: ${pending.title}")
          appendLine("Conteúdo completo: ${pending.snippet}")
        }
        val extracted = aiExtractor.extractFromText(
          rawText = raw,
          sourceHint = pending.appDisplayName,
          categories = categoriesSnapshot,
        )
        val updated = pending.copy(
          title = extracted.merchantName,
          detectedAmountCents = extracted.amountCents,
          detectedType = extracted.transactionType,
          suggestedCategoryId = extracted.categoryId,
          snippet = if (extracted.notes.isNotBlank() && !pending.snippet.contains(extracted.notes, ignoreCase = true)) {
            "${pending.snippet} • ${extracted.notes}"
          } else {
            pending.snippet
          },
        )
        when (val res = financeRepo.updatePendingNotification(updated)) {
          is AppResult.Success -> _events.tryEmit(
            UiEvent.ShowMessage("Refinado com IA: ${extracted.merchantName} (${extracted.categoryName})"),
          )
          is AppResult.Error -> _events.tryEmit(UiEvent.ShowMessage(res.error.toUserMessage(appContext)))
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        val msg = formatAiErrorMessage(e)
        aiErrorMessage.value = msg
        _events.tryEmit(UiEvent.ShowMessage(msg))
      } finally {
        refiningPendingId.value = null
      }
    }
  }

  private fun formatAiErrorMessage(error: Throwable): String {
    val raw = error.message.orEmpty()
    return when {
      raw.contains("network", ignoreCase = true) ||
        raw.contains("unable to resolve", ignoreCase = true) ||
        raw.contains("timeout", ignoreCase = true) ->
        "Não foi possível conectar ao serviço de IA. Verifique sua internet e tente novamente."
      raw.contains("429") || raw.contains("quota", ignoreCase = true) ->
        "Limite temporário de leituras por IA atingido. Tente novamente em instantes."
      raw.isNotBlank() -> "Falha na leitura inteligente: ${raw.take(120)}"
      else -> "Não foi possível extrair os dados do comprovante."
    }
  }

  fun exportCsv(uri: Uri) {
    val snapshot = uiState.value
    val monthLabel = DateUtils.formatMonthYear(snapshot.selectedYear, snapshot.selectedMonth)
    viewModelScope.launch {
      when (
        val res = ReportExporter.exportCsvToUri(
          context = appContext,
          uri = uri,
          monthLabel = monthLabel,
          transactions = snapshot.monthTransactions,
          categories = snapshot.categories,
          accounts = snapshot.accounts,
          cards = snapshot.cards,
        )
      ) {
        is AppResult.Success -> _events.tryEmit(UiEvent.ShowMessage("Relatório CSV salvo com sucesso!"))
        is AppResult.Error -> _events.tryEmit(UiEvent.ShowMessage(res.error.toUserMessage(appContext)))
      }
    }
  }

  fun exportPdf(uri: Uri) {
    val snapshot = uiState.value
    val monthLabel = DateUtils.formatMonthYear(snapshot.selectedYear, snapshot.selectedMonth)
    viewModelScope.launch {
      when (
        val res = ReportExporter.exportPdfToUri(
          context = appContext,
          uri = uri,
          monthLabel = monthLabel,
          transactions = snapshot.monthTransactions,
          categories = snapshot.categories,
          accounts = snapshot.accounts,
          cards = snapshot.cards,
        )
      ) {
        is AppResult.Success -> _events.tryEmit(UiEvent.ShowMessage("Relatório PDF salvo com sucesso!"))
        is AppResult.Error -> _events.tryEmit(UiEvent.ShowMessage(res.error.toUserMessage(appContext)))
      }
    }
  }

  fun setThemeMode(mode: ThemeMode) {
    viewModelScope.launch { prefsRepo.setThemeMode(mode) }
  }

  fun setPalettePreset(preset: PastelPalettePreset) {
    viewModelScope.launch { prefsRepo.setPalettePreset(preset) }
  }

  fun setCustomColor(color: CustomPastelColor) {
    viewModelScope.launch { prefsRepo.setCustomColor(color) }
  }

  fun setBiometricLockEnabled(enabled: Boolean) {
    viewModelScope.launch {
      prefsRepo.setBiometricLockEnabled(enabled)
      val msg = if (enabled) "Bloqueio por biometria/PIN ativado." else "Bloqueio do aplicativo desativado."
      _events.tryEmit(UiEvent.ShowMessage(msg))
    }
  }

  fun emitMessage(message: String) {
    _events.tryEmit(UiEvent.ShowMessage(message))
  }

  fun setAgentCloudFallbackEnabled(enabled: Boolean) {
    viewModelScope.launch { prefsRepo.setAgentCloudFallbackEnabled(enabled) }
  }

  fun toggleMonitoredApp(packageName: String, enabled: Boolean) {
    viewModelScope.launch { prefsRepo.toggleMonitoredPackage(packageName, enabled) }
  }

  fun setAutoBackupEnabled(enabled: Boolean) {
    viewModelScope.launch {
      prefsRepo.setAutoBackupEnabled(enabled)
      if (enabled) {
        DriveBackupScheduler.scheduleDailyBackup(appContext)
        _events.tryEmit(UiEvent.ShowMessage("Backup automático diário ativado."))
      } else {
        DriveBackupScheduler.cancelDailyBackup(appContext)
        _events.tryEmit(UiEvent.ShowMessage("Backup automático diário desativado."))
      }
    }
  }

  fun triggerDriveAction(kind: DriveActionKind, activity: Activity?) {
    if (isDriveBusy.value) return
    viewModelScope.launch {
      isDriveBusy.value = true
      pendingDriveAction = kind

      if (activity != null && uiState.value.preferences.connectedAccountEmail.isNullOrBlank()) {
        val email = driveAuth.signInWithCredentialManagerIfConfigured(activity)
        if (!email.isNullOrBlank()) {
          prefsRepo.setConnectedAccount(email)
        }
      }

      when (val authResult = driveAuth.requestDriveAuthorization()) {
        is AppResult.Error -> {
          isDriveBusy.value = false
          pendingDriveAction = null
          _events.tryEmit(UiEvent.ShowMessage(authResult.error.toUserMessage(appContext)))
        }
        is AppResult.Success -> when (val authState = authResult.data) {
          is DriveAuthorizationState.NeedsConsent -> {
            isDriveBusy.value = false
            _events.tryEmit(UiEvent.LaunchDriveConsent(authState.intentSenderRequest))
          }
          is DriveAuthorizationState.Authorized -> {
            executeDriveActionWithToken(kind, authState.accessToken)
          }
        }
      }
    }
  }

  fun onDriveConsentResult(resultCode: Int, data: Intent?) {
    val action = pendingDriveAction ?: DriveActionKind.CONNECT_ONLY
    pendingDriveAction = null
    if (resultCode != Activity.RESULT_OK) {
      _events.tryEmit(UiEvent.ShowMessage(AppError.DrivePermissionDenied.toUserMessage(appContext)))
      return
    }
    viewModelScope.launch {
      isDriveBusy.value = true
      when (val tokenRes = driveAuth.parseTokenFromActivityResult(data)) {
        is AppResult.Error -> {
          isDriveBusy.value = false
          _events.tryEmit(UiEvent.ShowMessage(tokenRes.error.toUserMessage(appContext)))
        }
        is AppResult.Success -> {
          if (uiState.value.preferences.connectedAccountEmail.isNullOrBlank()) {
            prefsRepo.setConnectedAccount("Conta Google conectada")
          }
          executeDriveActionWithToken(action, tokenRes.data)
        }
      }
    }
  }

  private suspend fun executeDriveActionWithToken(kind: DriveActionKind, accessToken: String) {
    try {
      if (uiState.value.preferences.connectedAccountEmail.isNullOrBlank()) {
        prefsRepo.setConnectedAccount("Conta Google conectada")
      }
      when (kind) {
        DriveActionKind.CONNECT_ONLY -> {
          _events.tryEmit(UiEvent.ShowMessage("Google Drive conectado com sucesso!"))
        }
        DriveActionKind.BACKUP_NOW -> {
          when (val res = driveRepo.performBackupWithToken(accessToken)) {
            is AppResult.Success -> _events.tryEmit(UiEvent.ShowMessage("Backup enviado para o Google Drive!"))
            is AppResult.Error -> _events.tryEmit(UiEvent.ShowMessage(res.error.toUserMessage(appContext)))
          }
        }
        DriveActionKind.RESTORE_NOW -> {
          when (val res = driveRepo.restoreBackupWithToken(accessToken)) {
            is AppResult.Success -> _events.tryEmit(
              UiEvent.ShowMessage("Restauração concluída: ${res.data} lançamentos carregados."),
            )
            is AppResult.Error -> _events.tryEmit(UiEvent.ShowMessage(res.error.toUserMessage(appContext)))
          }
        }
      }
    } finally {
      isDriveBusy.value = false
    }
  }

  fun disconnectDriveAccount() {
    viewModelScope.launch {
      prefsRepo.setConnectedAccount(null)
      _events.tryEmit(UiEvent.ShowMessage("Conta desconectada deste aparelho."))
    }
  }

  private data class CoreTuple(
    val ym: Pair<Int, Int>,
    val categories: List<Category>,
    val monthTx: List<Transaction>,
    val prevTotalCents: Long,
    val upcoming: List<Transaction>,
  )

  private data class PortfolioTuple(
    val accounts: List<WalletAccount>,
    val cards: List<CreditCard>,
    val goals: List<SavingsGoal>,
  )

  private data class SecondaryTuple(
    val pendingList: List<PendingNotification>,
    val pendingCount: Int,
    val prefs: UserPreferences,
    val allTx: List<Transaction>,
  )

  private data class FilterTuple(
    val query: String,
    val mode: TransactionFilterMode,
    val catFilter: Long?,
    val chartCat: Long?,
    val driveBusy: Boolean,
  )

  private data class AiTuple(
    val busy: Boolean,
    val status: String?,
    val error: String?,
    val refiningId: Long?,
    val historyTabIndex: Int,
  )

  class Factory(
    private val context: Context,
    private val container: AppContainer,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return FinanceViewModel(context.applicationContext, container) as T
    }
  }
}
