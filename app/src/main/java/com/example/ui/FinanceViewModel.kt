package com.example.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import androidx.activity.result.IntentSenderRequest
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.drive.DriveAuthorizationState
import com.example.core.drive.DriveBackupScheduler
import com.example.core.model.Category
import com.example.core.model.CustomPastelColor
import com.example.core.model.PastelPalettePreset
import com.example.core.model.PendingNotification
import com.example.core.model.ThemeMode
import com.example.core.model.Transaction
import com.example.core.model.UserPreferences
import com.example.core.notifications.BankNotificationParser
import com.example.core.result.AppError
import com.example.core.result.AppResult
import com.example.core.result.toUserMessage
import com.example.core.util.DateUtils
import com.example.di.AppContainer
import com.example.service.ReminderScheduler
import com.example.ui.components.CategorySpendSlice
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

enum class TransactionFilterMode(val labelPt: String) {
  ALL("Todas"),
  PAID("Pagas"),
  UNPAID("A pagar"),
  RECURRING("Recorrentes"),
}

data class FinanceUiState(
  val selectedYear: Int = DateUtils.currentYearMonth().first,
  val selectedMonth: Int = DateUtils.currentYearMonth().second,
  val categories: List<Category> = emptyList(),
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
  val isDriveBusy: Boolean = false,
) {
  val monthTotalCents: Long
    get() = monthTransactions.sumOf { it.amountCents }

  val monthUnpaidCents: Long
    get() = monthTransactions.filter { !it.isPaid }.sumOf { it.amountCents }

  val totalBudgetCents: Long
    get() = categories.sumOf { it.monthlyBudgetCents }

  val categorySlices: List<CategorySpendSlice>
    get() {
      if (monthTotalCents <= 0L) return emptyList()
      val grouped = monthTransactions.groupBy { it.categoryId }
      return categories.mapNotNull { cat ->
        val sum = grouped[cat.id]?.sumOf { it.amountCents } ?: 0L
        if (sum > 0L) {
          CategorySpendSlice(
            category = cat,
            totalCents = sum,
            share = (sum.toFloat() / monthTotalCents.toFloat()).coerceIn(0f, 1f),
          )
        } else {
          null
        }
      }.sortedByDescending { it.totalCents }
    }

  val dailySpendingTotals: List<Pair<Int, Long>>
    get() {
      val daysCount = DateUtils.daysInMonth(selectedYear, selectedMonth)
      val byDay = monthTransactions.groupBy { DateUtils.dayOfMonth(it.dateMillis) }
      return (1..daysCount).map { day ->
        day to (byDay[day]?.sumOf { it.amountCents } ?: 0L)
      }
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
          TransactionFilterMode.PAID -> tx.isPaid
          TransactionFilterMode.UNPAID -> !tx.isPaid
          TransactionFilterMode.RECURRING -> tx.recurrence.name != "NONE"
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

  private val selectedYearMonth = MutableStateFlow(DateUtils.currentYearMonth())
  private val searchQuery = MutableStateFlow("")
  private val filterMode = MutableStateFlow(TransactionFilterMode.ALL)
  private val filterCategoryId = MutableStateFlow<Long?>(null)
  private val selectedChartCategoryId = MutableStateFlow<Long?>(null)
  private val isDriveBusy = MutableStateFlow(false)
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
    CoreTuple(ym, categories, monthTx, prevMonthTx.sumOf { it.amountCents }, upcoming)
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

  val uiState: StateFlow<FinanceUiState> = combine(
    coreDataFlow,
    secondaryDataFlow,
    filterDataFlow,
  ) { core, secondary, filter ->
    FinanceUiState(
      selectedYear = core.ym.first,
      selectedMonth = core.ym.second,
      categories = core.categories,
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
      isDriveBusy = filter.driveBusy,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = FinanceUiState(),
  )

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

  fun createCategory(name: String, onCreated: (Long) -> Unit = {}) {
    val pastelCycle = listOf(0xFFA8DFD0L, 0xFFC8BFE7L, 0xFFF7C6B3L, 0xFFA9D2F5L, 0xFFF4BBD3L, 0xFFE6D5B8L)
    val chosenColor = pastelCycle[uiState.value.categories.size % pastelCycle.size]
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

  fun saveTransaction(transaction: Transaction) {
    viewModelScope.launch {
      when (val result = financeRepo.saveTransaction(transaction)) {
        is AppResult.Success -> {
          ReminderScheduler.checkNow(appContext)
          _events.tryEmit(UiEvent.ShowMessage("Despesa salva com sucesso."))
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
          val msg = if (nextPaid) "Conta marcada como paga!" else "Conta marcada como pendente."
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
          _events.tryEmit(UiEvent.ShowUndoDelete("Despesa \"${removed.title}\" removida.", removed))
        }
        is AppResult.Error -> _events.tryEmit(UiEvent.ShowMessage(result.error.toUserMessage(appContext)))
      }
    }
  }

  fun undoDelete(transaction: Transaction) {
    viewModelScope.launch {
      when (val result = financeRepo.restoreDeletedTransaction(transaction)) {
        is AppResult.Success -> _events.tryEmit(UiEvent.ShowMessage("Despesa restaurada."))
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

  fun setThemeMode(mode: ThemeMode) {
    viewModelScope.launch { prefsRepo.setThemeMode(mode) }
  }

  fun setPalettePreset(preset: PastelPalettePreset) {
    viewModelScope.launch { prefsRepo.setPalettePreset(preset) }
  }

  fun setCustomColor(color: CustomPastelColor) {
    viewModelScope.launch { prefsRepo.setCustomColor(color) }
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
              UiEvent.ShowMessage("Restauração concluída: ${res.data} despesas carregadas."),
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
