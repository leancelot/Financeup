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
import com.leancelot.financeup.core.avisos.SystemNotice
import com.leancelot.financeup.core.avisos.SystemNoticeParser
import com.leancelot.financeup.core.drive.DriveAuthorizationState
import com.leancelot.financeup.core.drive.DriveBackupPolicy
import com.leancelot.financeup.core.drive.DriveBackupScheduler
import com.leancelot.financeup.core.drive.DriveFailureDetail
import com.leancelot.financeup.core.drive.DriveFailureStage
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
import com.leancelot.financeup.core.result.AppError
import com.leancelot.financeup.core.result.AppResult
import com.leancelot.financeup.core.result.toUserMessage
import com.leancelot.financeup.core.util.DateUtils
import com.leancelot.financeup.di.AppContainer
import com.leancelot.financeup.service.ReminderScheduler
import com.leancelot.financeup.ui.components.CategorySpendSlice
import com.leancelot.financeup.ui.viewmodel.AiReceiptActions
import com.leancelot.financeup.ui.viewmodel.PendingNotificationActions
import com.leancelot.financeup.ui.viewmodel.PortfolioActions
import com.leancelot.financeup.ui.viewmodel.PreferencesActions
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
  RESET_DELETE_DRIVE,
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
  // E-mail identificado, ainda NÃO conectado: só persiste após o token
  // com o escopo do Drive ser concedido (senão a UI dizia "conectado"
  // mesmo com a permissão recusada).
  private var pendingConnectedEmail: String? = null

  // Ações por área (delegados): o ViewModel mantém a API pública e só
  // lança a corrotina e emite a mensagem devolvida por cada ação.
  private val portfolioActions = PortfolioActions(financeRepo) { error ->
    error.toUserMessage(appContext)
  }
  private val pendingActions = PendingNotificationActions(
    financeRepo = financeRepo,
    errorMessage = { error -> error.toUserMessage(appContext) },
    onApprovedWithInstallments = { ReminderScheduler.checkNow(appContext) },
  )
  private val preferencesActions = PreferencesActions(prefsRepo) { enabled ->
    if (enabled) {
      DriveBackupScheduler.scheduleDailyBackup(appContext)
    } else {
      DriveBackupScheduler.cancelDailyBackup(appContext)
    }
  }

  private val aiActions = AiReceiptActions(
    appContext = appContext,
    aiExtractor = aiExtractor,
    financeRepo = financeRepo,
    scope = viewModelScope,
    isAiBusy = isAiBusy,
    aiStatusMessage = aiStatusMessage,
    aiErrorMessage = aiErrorMessage,
    refiningPendingId = refiningPendingId,
    emitMessage = { message -> _events.tryEmit(UiEvent.ShowMessage(message)) },
    errorMessage = { error -> error.toUserMessage(appContext) },
  )

  private fun launchWithMessage(block: suspend () -> String) {
    viewModelScope.launch {
      _events.tryEmit(UiEvent.ShowMessage(block()))
    }
  }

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
    observeDataChangesForAutoBackup()
  }

  /**
   * Observa os dados financeiros e, a cada mudança real (a primeira
   * emissão é só a linha de base), marca a alteração e agenda o backup
   * automático com debounce. O periódico diário cobre o app fechado.
   */
  private fun observeDataChangesForAutoBackup() {
    viewModelScope.launch {
      var baseline: Int? = null
      combine(
        financeRepo.observeAllTransactions(),
        financeRepo.observeWalletAccounts(),
        financeRepo.observeCreditCards(),
        financeRepo.observeSavingsGoals(),
        financeRepo.observeCategories(),
      ) { transactions, accounts, cards, goals, categories ->
        listOf(transactions, accounts, cards, goals, categories).hashCode()
      }.collect { fingerprint ->
        val previous = baseline
        baseline = fingerprint
        if (previous == null || previous == fingerprint) return@collect
        val prefs = prefsRepo.getCurrentPreferences()
        if (prefs.awaitingRestore ||
          prefs.connectedAccountEmail.isNullOrBlank() || !prefs.autoBackupEnabled
        ) {
          return@collect
        }
        val now = System.currentTimeMillis()
        prefsRepo.recordDataChange(now)
        DriveBackupScheduler.scheduleDebouncedBackup(
          appContext,
          DriveBackupPolicy.debounceDelayMillis(now, now),
        )
      }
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

  fun saveWalletAccount(account: WalletAccount) =
    launchWithMessage { portfolioActions.saveWalletAccount(account) }

  fun deleteWalletAccount(accountId: Long) =
    launchWithMessage { portfolioActions.deleteWalletAccount(accountId) }

  fun saveCreditCard(card: CreditCard) =
    launchWithMessage { portfolioActions.saveCreditCard(card) }

  fun deleteCreditCard(cardId: Long) =
    launchWithMessage { portfolioActions.deleteCreditCard(cardId) }

  fun payCardInvoice(cardId: Long, paidFromAccountId: Long?) {
    val (year, month) = selectedYearMonth.value
    launchWithMessage {
      portfolioActions.payCardInvoice(cardId, year, month, paidFromAccountId)
    }
  }

  fun saveSavingsGoal(goal: SavingsGoal) =
    launchWithMessage { portfolioActions.saveSavingsGoal(goal) }

  fun contributeToGoal(goalId: Long, amountCents: Long, fromAccountId: Long?) =
    launchWithMessage { portfolioActions.contributeToGoal(goalId, amountCents, fromAccountId) }

  fun deleteSavingsGoal(goalId: Long) =
    launchWithMessage { portfolioActions.deleteSavingsGoal(goalId) }

  fun approvePending(pending: PendingNotification, editedTransaction: Transaction? = null) =
    launchWithMessage { pendingActions.approvePending(pending, editedTransaction) }

  fun approvePendingWithOptions(
    pending: PendingNotification,
    base: Transaction,
    totalCents: Long,
    installmentCount: Int,
    cardId: Long?,
  ) = launchWithMessage {
    pendingActions.approvePendingWithOptions(
      pending,
      base,
      totalCents,
      installmentCount,
      cardId,
    )
  }

  fun dismissPending(pending: PendingNotification) =
    launchWithMessage { pendingActions.dismissPending(pending) }

  fun simulateBankNotification(packageName: String, title: String, text: String) =
    launchWithMessage { pendingActions.simulateBankNotification(packageName, title, text) }

  fun clearAiError() = aiActions.clearAiError()

  fun extractTransactionFromReceiptUri(
    uri: Uri,
    onExtracted: (ExtractedTransactionData) -> Unit,
  ) = aiActions.extractTransactionFromReceiptUri(uri, uiState.value.categories, onExtracted)

  fun extractTransactionFromText(
    rawText: String,
    onExtracted: (ExtractedTransactionData) -> Unit,
  ) = aiActions.extractTransactionFromText(rawText, uiState.value.categories, onExtracted)

  fun scanReceiptIntoPendingQueue(uri: Uri) =
    aiActions.scanReceiptIntoPendingQueue(uri, uiState.value.categories)

  fun refinePendingWithAi(pending: PendingNotification) =
    aiActions.refinePendingWithAi(pending, uiState.value.categories)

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
    viewModelScope.launch { preferencesActions.setThemeMode(mode) }
  }

  fun setPalettePreset(preset: PastelPalettePreset) {
    viewModelScope.launch { preferencesActions.setPalettePreset(preset) }
  }

  fun setCustomColor(color: CustomPastelColor) {
    viewModelScope.launch { preferencesActions.setCustomColor(color) }
  }

  fun setBiometricLockEnabled(enabled: Boolean) =
    launchWithMessage { preferencesActions.setBiometricLockEnabled(enabled) }

  fun emitMessage(message: String) {
    _events.tryEmit(UiEvent.ShowMessage(message))
  }

  fun setAgentCloudFallbackEnabled(enabled: Boolean) {
    viewModelScope.launch { preferencesActions.setAgentCloudFallbackEnabled(enabled) }
  }

  fun toggleMonitoredApp(packageName: String, enabled: Boolean) {
    viewModelScope.launch { preferencesActions.toggleMonitoredApp(packageName, enabled) }
  }

  fun setAutoBackupEnabled(enabled: Boolean) {
    if (enabled && uiState.value.preferences.connectedAccountEmail.isNullOrBlank()) {
      emitMessage("Conecte sua conta Google primeiro para ativar o backup automático.")
      return
    }
    launchWithMessage { preferencesActions.setAutoBackupEnabled(enabled) }
  }

  fun triggerDriveAction(kind: DriveActionKind, activity: Activity?) {
    if (isDriveBusy.value) return
    viewModelScope.launch {
      isDriveBusy.value = true
      pendingDriveAction = kind

      if (activity != null && uiState.value.preferences.connectedAccountEmail.isNullOrBlank()) {
        val email = driveAuth.signInWithCredentialManagerIfConfigured(activity)
        if (!email.isNullOrBlank()) {
          pendingConnectedEmail = email
        }
      }

      when (val authResult = driveAuth.requestDriveAuthorization()) {
        is AppResult.Error -> {
          isDriveBusy.value = false
          pendingDriveAction = null
          pendingConnectedEmail = null
          prefsRepo.recordDriveFailureDetail(authResult.detail)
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
      pendingConnectedEmail = null
      viewModelScope.launch {
        prefsRepo.recordDriveFailureDetail(
          DriveFailureDetail(
            DriveFailureStage.CONSENT,
            reason = "cancelado_ou_recusado_$resultCode",
          ).format(),
        )
      }
      _events.tryEmit(UiEvent.ShowMessage(AppError.DrivePermissionDenied.toUserMessage(appContext)))
      return
    }
    viewModelScope.launch {
      isDriveBusy.value = true
      when (val tokenRes = driveAuth.parseTokenFromActivityResult(data)) {
        is AppResult.Error -> {
          isDriveBusy.value = false
          pendingConnectedEmail = null
          prefsRepo.recordDriveFailureDetail(tokenRes.detail)
          _events.tryEmit(UiEvent.ShowMessage(tokenRes.error.toUserMessage(appContext)))
        }
        is AppResult.Success -> {
          executeDriveActionWithToken(action, tokenRes.data)
        }
      }
    }
  }

  private suspend fun executeDriveActionWithToken(kind: DriveActionKind, accessToken: String) {
    try {
      // Só agora, com token concedido, a conta conta como conectada.
      val identifiedEmail = pendingConnectedEmail
      pendingConnectedEmail = null
      if (!identifiedEmail.isNullOrBlank()) {
        prefsRepo.setConnectedAccount(identifiedEmail)
      } else if (uiState.value.preferences.connectedAccountEmail.isNullOrBlank()) {
        prefsRepo.setConnectedAccount("Conta Google conectada")
      }
      when (kind) {
        DriveActionKind.CONNECT_ONLY -> {
          val prefs = prefsRepo.getCurrentPreferences()
          if (DriveBackupPolicy.shouldEnableAutoBackupOnConnect(prefs.awaitingRestore)) {
            // Conectar já liga o salvamento automático e agenda o diário.
            prefsRepo.setAutoBackupEnabled(true)
            DriveBackupScheduler.scheduleDailyBackup(appContext)
            DriveBackupScheduler.scheduleDebouncedBackup(
              appContext,
              DriveBackupPolicy.DEBOUNCE_MILLIS,
            )
            _events.tryEmit(
              UiEvent.ShowMessage(
                "Conta Google conectada! O backup automático no Drive está ativado.",
              ),
            )
          } else {
            // Pós-reset aguardando restauração: conectar é neutro.
            // Nada é ligado nem agendado, para o banco vazio não
            // sobrescrever o backup bom que está no Drive.
            prefsRepo.setAutoBackupEnabled(false)
            DriveBackupScheduler.cancelAllBackups(appContext)
            _events.tryEmit(
              UiEvent.ShowMessage(
                "Conta Google conectada. Como o app foi resetado, o backup " +
                  "automático continua desligado: restaure seu backup ou " +
                  "ligue o automático manualmente para começar a salvar.",
              ),
            )
          }
        }
        DriveActionKind.BACKUP_NOW -> {
          when (val res = driveRepo.performBackupWithToken(accessToken)) {
            is AppResult.Success -> _events.tryEmit(UiEvent.ShowMessage("Backup enviado para o Google Drive!"))
            is AppResult.Error -> {
              prefsRepo.recordBackupError(res.error.toUserMessage(appContext), res.detail)
              _events.tryEmit(UiEvent.ShowMessage(res.error.toUserMessage(appContext)))
            }
          }
        }
        DriveActionKind.RESTORE_NOW -> {
          if (!saveLocalSafetyCopy()) {
            _events.tryEmit(
              UiEvent.ShowMessage(
                "Não consegui guardar a cópia de segurança local; restauração cancelada.",
              ),
            )
          } else {
            when (val res = driveRepo.restoreBackupWithToken(accessToken)) {
              is AppResult.Success -> {
                // Restaurado: destrava o pós-reset e reativa o automático.
                prefsRepo.setAwaitingRestore(false)
                prefsRepo.setAutoBackupEnabled(true)
                DriveBackupScheduler.scheduleDailyBackup(appContext)
                _events.tryEmit(
                  UiEvent.ShowMessage(
                    "Restauração concluída: ${res.data} lançamentos carregados. " +
                      "Backup automático reativado.",
                  ),
                )
              }
              is AppResult.Error -> {
                prefsRepo.recordDriveFailureDetail(res.detail)
                _events.tryEmit(UiEvent.ShowMessage(res.error.toUserMessage(appContext)))
              }
            }
          }
        }
        DriveActionKind.RESET_DELETE_DRIVE -> {
          when (val res = driveRepo.deleteBackupWithToken(accessToken)) {
            is AppResult.Success -> performLocalReset()
            is AppResult.Error -> {
              prefsRepo.recordDriveFailureDetail(res.detail)
              _events.tryEmit(
                UiEvent.ShowMessage(
                  "Não consegui apagar o backup no Drive; nada foi resetado. " +
                    res.error.toUserMessage(appContext),
                ),
              )
            }
          }
        }
      }
    } finally {
      isDriveBusy.value = false
    }
  }

  fun disconnectDriveAccount() {
    viewModelScope.launch {
      DriveBackupScheduler.cancelAllBackups(appContext)
      prefsRepo.setAutoBackupEnabled(false)
      prefsRepo.setConnectedAccount(null)
      _events.tryEmit(
        UiEvent.ShowMessage(
          "Conta desconectada deste aparelho. O backup que já está no Drive foi mantido.",
        ),
      )
    }
  }

  /** Grava os dados atuais num arquivo local antes de restaurar. */
  private suspend fun saveLocalSafetyCopy(): Boolean {
    val json = when (val res = driveRepo.localSafetyCopyJson()) {
      is AppResult.Success -> res.data
      is AppResult.Error -> return false
    }
    return runCatching {
      val file = java.io.File(appContext.filesDir, "backup-seguranca-antes-restaurar.json")
      file.writeText(json)
      true
    }.getOrDefault(false)
  }

  /**
   * Reset do app, chamado só depois da confirmação forte na tela.
   * Com [deleteDriveBackup], apaga primeiro o arquivo do Drive (com o
   * fluxo de consentimento se preciso); se isso falhar, nada é apagado.
   */
  fun resetApp(deleteDriveBackup: Boolean, activity: Activity?) {
    if (deleteDriveBackup &&
      !uiState.value.preferences.connectedAccountEmail.isNullOrBlank()
    ) {
      triggerDriveAction(DriveActionKind.RESET_DELETE_DRIVE, activity)
    } else {
      viewModelScope.launch {
        isDriveBusy.value = true
        try {
          performLocalReset()
        } finally {
          isDriveBusy.value = false
        }
      }
    }
  }

  /**
   * Apaga dados e preferências locais e volta ao estado de instalação
   * nova. Não mexe na permissão de leitura de notificações nem na
   * sessão da área reservada de avisos.
   */
  private suspend fun performLocalReset() {
    DriveBackupScheduler.cancelAllBackups(appContext)
    when (val res = financeRepo.resetAllData()) {
      is AppResult.Success -> {
        prefsRepo.resetAllPreferences()
        _events.tryEmit(
          UiEvent.ShowMessage("App resetado. Começando do zero, como numa instalação nova."),
        )
      }
      is AppResult.Error -> _events.tryEmit(
        UiEvent.ShowMessage("Não consegui resetar: " + res.error.toUserMessage(appContext)),
      )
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
