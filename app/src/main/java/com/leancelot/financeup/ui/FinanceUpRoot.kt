package com.leancelot.financeup.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.leancelot.financeup.R
import com.leancelot.financeup.core.model.PendingNotification
import com.leancelot.financeup.core.model.RecurrenceType
import com.leancelot.financeup.core.model.Transaction
import com.leancelot.financeup.core.model.TransactionSource
import com.leancelot.financeup.core.model.TransactionType
import com.leancelot.financeup.core.security.BiometricAuthHelper
import com.leancelot.financeup.core.util.DateUtils
import com.leancelot.financeup.service.FinanceNotificationListenerService
import com.leancelot.financeup.ui.agent.AgentChatSheet
import com.leancelot.financeup.ui.components.BudgetsSheet
import com.leancelot.financeup.ui.components.CardsAndInvoicesSheet
import com.leancelot.financeup.ui.components.FinanceNowBar
import com.leancelot.financeup.ui.components.GoalsSheet
import com.leancelot.financeup.ui.components.LockGateScreen
import com.leancelot.financeup.ui.components.FinanceBackdrop
import com.leancelot.financeup.ui.components.TopLevelDestination
import com.leancelot.financeup.ui.components.TransactionFormSheet
import com.leancelot.financeup.ui.components.WalletsSheet
import com.leancelot.financeup.ui.screens.AnalyticsScreen
import com.leancelot.financeup.ui.screens.CardsScreen
import com.leancelot.financeup.ui.screens.GoalsScreen
import com.leancelot.financeup.ui.screens.HistoryScreen
import com.leancelot.financeup.ui.screens.HomeScreen
import com.leancelot.financeup.ui.screens.NotificationsScreen
import com.leancelot.financeup.ui.screens.SettingsScreen
import com.leancelot.financeup.ui.screens.WalletAccountsStrip
import com.leancelot.financeup.ui.theme.FinanceUpTheme
import com.leancelot.financeup.ui.theme.LocalFinanceAtmosphere
import kotlinx.serialization.Serializable

@Serializable data object HomeRoute
@Serializable data object WalletRoute
@Serializable data object CardsRoute
@Serializable data object ProfileRoute
@Serializable data object AnalyticsRoute
@Serializable data object GoalsRoute
@Serializable data object NotificationsRoute
@Serializable data object HistoryRoute
@Serializable data object SettingsRoute

@Composable
fun FinanceUpRoot(viewModel: FinanceViewModel) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val activity = context as? Activity
  val fragmentActivity = context as? FragmentActivity
  val navController = rememberNavController()
  val snackbarHostState = remember { SnackbarHostState() }

  var isListenerGranted by remember {
    mutableStateOf(FinanceNotificationListenerService.isPermissionGranted(context))
  }
  var isPostNotifGranted by remember {
    mutableStateOf(hasPostNotificationPermission(context))
  }

  var isUnlocked by rememberSaveable { mutableStateOf(false) }

  var editingTransaction by remember { mutableStateOf<Transaction?>(null) }
  var pendingToEdit by remember { mutableStateOf<PendingNotification?>(null) }
  var showFormSheet by remember { mutableStateOf(false) }
  var formInitialType by remember { mutableStateOf(TransactionType.EXPENSE) }

  var showWalletsSheet by remember { mutableStateOf(false) }
  var showCardsSheet by remember { mutableStateOf(false) }
  var showGoalsSheet by remember { mutableStateOf(false) }
  var showBudgetsSheet by remember { mutableStateOf(false) }
  var showAgentSheet by remember { mutableStateOf(false) }
  var goalsSheetInitialDepositId by remember { mutableStateOf<Long?>(null) }
  var goalsSheetInitialAdd by remember { mutableStateOf(false) }
  var cardsSheetInitialAdd by remember { mutableStateOf(false) }

  LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
    isListenerGranted = FinanceNotificationListenerService.isPermissionGranted(context)
    isPostNotifGranted = hasPostNotificationPermission(context)
  }

  val promptBiometricUnlock: () -> Unit = {
    if (fragmentActivity != null) {
      BiometricAuthHelper.authenticate(
        activity = fragmentActivity,
        onSuccess = { isUnlocked = true },
        onError = { msg -> viewModel.emitMessage(msg) },
      )
    }
  }

  LaunchedEffect(state.preferences.biometricLockEnabled, isUnlocked) {
    if (state.preferences.biometricLockEnabled && !isUnlocked && fragmentActivity != null) {
      promptBiometricUnlock()
    }
  }

  val postNotificationLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    isPostNotifGranted = granted
  }

  val driveConsentLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.StartIntentSenderForResult(),
  ) { result ->
    viewModel.onDriveConsentResult(result.resultCode, result.data)
  }

  val exportCsvLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("text/csv"),
  ) { uri ->
    if (uri != null) viewModel.exportCsv(uri)
  }

  val exportPdfLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/pdf"),
  ) { uri ->
    if (uri != null) viewModel.exportPdf(uri)
  }

  LaunchedEffect(Unit) {
    viewModel.events.collect { event ->
      when (event) {
        is UiEvent.ShowMessage -> {
          snackbarHostState.showSnackbar(
            message = event.message,
            duration = SnackbarDuration.Short,
          )
        }
        is UiEvent.ShowUndoDelete -> {
          val res = snackbarHostState.showSnackbar(
            message = event.message,
            actionLabel = "Desfazer",
            duration = SnackbarDuration.Long,
          )
          if (res == SnackbarResult.ActionPerformed) {
            viewModel.undoDelete(event.deleted)
          }
        }
        is UiEvent.LaunchDriveConsent -> {
          driveConsentLauncher.launch(event.intentSenderRequest)
        }
      }
    }
  }

  val destinations = remember {
    listOf(
      TopLevelDestination(
        route = HomeRoute,
        labelRes = R.string.nav_dashboard,
        icon = Icons.Rounded.Home,
        testTag = "nav_home",
      ),
      TopLevelDestination(
        route = WalletRoute,
        labelRes = R.string.nav_wallet,
        icon = Icons.Rounded.AccountBalanceWallet,
        testTag = "nav_wallet",
        showPendingBadge = true,
      ),
      TopLevelDestination(
        route = CardsRoute,
        labelRes = R.string.nav_cards,
        icon = Icons.Rounded.CreditCard,
        testTag = "nav_cards",
      ),
      TopLevelDestination(
        route = ProfileRoute,
        labelRes = R.string.nav_profile,
        icon = Icons.Rounded.Person,
        testTag = "nav_profile",
      ),
    )
  }

  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentDestination = navBackStackEntry?.destination

  // Navegação da barra inferior: sempre pousa na raiz da aba, removendo
  // qualquer tela empilhada acima dela (Metas, Análise, Notificações).
  // Sem saveState/restoreState de propósito: com telas de detalhe
  // empilhadas sobre as abas, o estado salvo capturava a tela de detalhe
  // e o restoreState a trazia de volta por cima ao tocar em Início —
  // parecia que o toque não fazia nada e só o gesto de voltar saía de
  // Metas. O estado que importa (aba do histórico, filtros, mês) vive
  // no ViewModel, então nada se perde ao trocar de aba.
  val navigateToTab: (Any) -> Unit = { route ->
    if (navController.currentDestination?.hasRoute(route::class) != true) {
      navController.navigate(route) {
        popUpTo(navController.graph.findStartDestination().id) {
          inclusive = false
        }
        launchSingleTop = true
      }
    }
  }

  // O sino abre a central de notificações (aprovação/rejeição dos
  // lançamentos automáticos + mensagens do app), não mais a Carteira.
  val openNotifications: () -> Unit = {
    // Busca avisos novos ao abrir a central (sem polling).
    viewModel.refreshSystemNotices()
    navController.navigate(NotificationsRoute) { launchSingleTop = true }
  }

  val editBeforeApprove: (PendingNotification) -> Unit = { pending ->
    pendingToEdit = pending
    editingTransaction = Transaction(
      title = pending.title,
      amountCents = pending.detectedAmountCents,
      type = pending.detectedType,
      categoryId = pending.suggestedCategoryId,
      accountId = state.accounts.firstOrNull()?.id,
      dateMillis = pending.receivedAtMillis,
      recurrence = RecurrenceType.NONE,
      isPaid = true,
      notes = pending.snippet,
      source = TransactionSource.NOTIFICATION,
      sourceAppName = pending.appDisplayName,
    )
    showFormSheet = true
  }

  val openWalletHistory: (Long?) -> Unit = { categoryId ->
    viewModel.setFilterCategory(categoryId)
    viewModel.setHistoryTabIndex(0)
    navigateToTab(WalletRoute)
  }

  val openAnalytics: () -> Unit = {
    navController.navigate(AnalyticsRoute) { launchSingleTop = true }
  }

  val openGoals: () -> Unit = {
    navController.navigate(GoalsRoute) { launchSingleTop = true }
  }

  val openListenerSettings: () -> Unit = {
    runCatching {
      context.startActivity(
        Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
      )
    }
  }

  val requestPostNotifications: () -> Unit = {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      postNotificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
  }

  FinanceUpTheme(
    themeMode = state.preferences.themeMode,
  ) {
    val atmosphere = LocalFinanceAtmosphere.current

    Box(modifier = Modifier.fillMaxSize()) {
      FinanceBackdrop(modifier = Modifier.fillMaxSize())

      if (state.preferences.biometricLockEnabled && !isUnlocked) {
        LockGateScreen(onUnlockClick = promptBiometricUnlock)
        return@FinanceUpTheme
      }

      val monthLabel = DateUtils.formatMonthYear(state.selectedYear, state.selectedMonth)

      BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp
        // No celular a pílula flutua como overlay sobre o conteúdo (fora
        // do slot bottomBar do Scaffold, sem faixa sólida atrás), então
        // as telas precisam de respiro inferior para o último item não
        // ficar escondido atrás dela: 68dp da pílula + 18dp de margem +
        // respiro. No layout largo o respiro livra o FAB sobreposto.
        val contentBottomPadding = if (useRail) 110.dp else 112.dp
        val showFab = useRail && (currentDestination?.hasRoute(HomeRoute::class) == true ||
          currentDestination?.hasRoute(AnalyticsRoute::class) == true ||
          currentDestination?.hasRoute(GoalsRoute::class) == true ||
          currentDestination?.hasRoute(CardsRoute::class) == true ||
          ((currentDestination?.hasRoute(WalletRoute::class) == true ||
            currentDestination?.hasRoute(HistoryRoute::class) == true) && state.historyTabIndex == 0))
        val selectedRoute: Any = when {
          currentDestination?.hasRoute(AnalyticsRoute::class) == true ||
            currentDestination?.hasRoute(HistoryRoute::class) == true -> WalletRoute
          currentDestination?.hasRoute(GoalsRoute::class) == true -> CardsRoute
          // Central de notificações não é uma aba: nenhum item selecionado.
          currentDestination?.hasRoute(NotificationsRoute::class) == true -> NotificationsRoute
          currentDestination?.hasRoute(SettingsRoute::class) == true -> ProfileRoute
          else -> destinations.firstOrNull { dest ->
            currentDestination?.hasRoute(dest.route::class) == true
          }?.route ?: HomeRoute
        }

        Scaffold(
          containerColor = Color.Transparent,
          contentColor = MaterialTheme.colorScheme.onBackground,
          contentWindowInsets = WindowInsets.safeDrawing,
          snackbarHost = {
            // Acima da pílula flutuante no celular (68dp + 18dp de margem
            // + respiro); no layout largo, posição padrão.
            SnackbarHost(
              hostState = snackbarHostState,
              modifier = Modifier.padding(bottom = if (useRail) 0.dp else 98.dp),
            )
          },
          floatingActionButton = {
            val fabEasing = CubicBezierEasing(0.25f, 0.72f, 0.22f, 1.0f)
            AnimatedVisibility(
              visible = showFab,
              enter = scaleIn(tween(320, easing = fabEasing), initialScale = 0.84f) +
                fadeIn(tween(260, easing = fabEasing)),
              exit = scaleOut(tween(220, easing = fabEasing), targetScale = 0.84f) +
                fadeOut(tween(180, easing = fabEasing)),
            ) {
              val fabShape = androidx.compose.foundation.shape.CircleShape
              val fabInteraction = remember { MutableInteractionSource() }
              val fabPressed by fabInteraction.collectIsPressedAsState()
              val fabScale by animateFloatAsState(
                targetValue = if (fabPressed) 0.93f else 1f,
                animationSpec = spring(dampingRatio = 0.74f, stiffness = 360f),
                label = "fab_press_scale",
              )
              FloatingActionButton(
                onClick = {
                  pendingToEdit = null
                  editingTransaction = null
                  formInitialType = TransactionType.EXPENSE
                  showFormSheet = true
                },
                interactionSource = fabInteraction,
                shape = fabShape,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                elevation = FloatingActionButtonDefaults.elevation(
                  defaultElevation = 4.dp,
                  pressedElevation = 1.dp,
                ),
                modifier = Modifier
                  .graphicsLayer {
                    scaleX = fabScale
                    scaleY = fabScale
                  }
                  .border(1.dp, MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f), fabShape)
                  .testTag("fab_add_expense"),
              ) {
                Icon(Icons.Rounded.Add, contentDescription = "Novo lançamento")
              }
            }
          },
          // Sem bottomBar: a pílula de navegação é um overlay sobre o
          // conteúdo (abaixo, depois do Scaffold), para flutuar de
          // verdade sobre o degradê, sem faixa sólida atrás dela.
        ) { innerPadding ->
          Row(
            modifier = Modifier
              .fillMaxSize()
              .padding(innerPadding),
          ) {
            if (useRail) {
              NavigationRail(containerColor = atmosphere.cardSurface) {
                val railColors = NavigationRailItemDefaults.colors(
                  selectedIconColor = MaterialTheme.colorScheme.primary,
                  selectedTextColor = MaterialTheme.colorScheme.primary,
                  indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                  unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                  unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                destinations.forEach { dest ->
                  val selected = dest.route == selectedRoute
                  NavigationRailItem(
                    selected = selected,
                    onClick = { navigateToTab(dest.route) },
                    alwaysShowLabel = false,
                    colors = railColors,
                    icon = {
                      if (dest.showPendingBadge && state.pendingCount > 0) {
                        BadgedBox(badge = { Badge { Text("${state.pendingCount}") } }) {
                          Icon(
                            dest.icon,
                            contentDescription = stringResource(dest.labelRes),
                          )
                        }
                      } else {
                        Icon(
                          dest.icon,
                          contentDescription = stringResource(dest.labelRes),
                        )
                      }
                    },
                    label = { Text(stringResource(dest.labelRes)) },
                    modifier = Modifier.testTag(dest.testTag),
                  )
                }
              }
              VerticalDivider(thickness = 0.75.dp, color = atmosphere.divider)
            }

            Box(
              modifier = Modifier.fillMaxSize(),
              contentAlignment = Alignment.TopCenter,
            ) {
              val fluidEasing = CubicBezierEasing(0.25f, 0.72f, 0.22f, 1.0f)
              NavHost(
                navController = navController,
                startDestination = HomeRoute,
                enterTransition = {
                  fadeIn(tween(360, easing = fluidEasing)) +
                    slideInHorizontally(tween(380, easing = fluidEasing)) { it / 18 } +
                    scaleIn(tween(380, easing = fluidEasing), initialScale = 0.985f)
                },
                exitTransition = {
                  fadeOut(tween(260, easing = fluidEasing)) +
                    slideOutHorizontally(tween(260, easing = fluidEasing)) { -it / 24 }
                },
                popEnterTransition = {
                  fadeIn(tween(360, easing = fluidEasing)) +
                    slideInHorizontally(tween(380, easing = fluidEasing)) { -it / 18 } +
                    scaleIn(tween(380, easing = fluidEasing), initialScale = 0.985f)
                },
                popExitTransition = {
                  fadeOut(tween(260, easing = fluidEasing)) +
                    slideOutHorizontally(tween(260, easing = fluidEasing)) { it / 24 }
                },
                modifier = Modifier
                  .fillMaxSize()
                  .widthIn(max = 860.dp),
              ) {
                composable<HomeRoute> {
                  HomeScreen(
                    state = state,
                    onShiftMonth = viewModel::shiftMonth,
                    onAddTransactionClick = {
                      pendingToEdit = null
                      editingTransaction = null
                      formInitialType = TransactionType.EXPENSE
                      showFormSheet = true
                    },
                    onAddIncomeClick = {
                      pendingToEdit = null
                      editingTransaction = null
                      formInitialType = TransactionType.INCOME
                      showFormSheet = true
                    },
                    onOpenNotifications = openNotifications,
                    onOpenCards = { navigateToTab(CardsRoute) },
                    onOpenGoals = openGoals,
                    onOpenBudgets = { showBudgetsSheet = true },
                    onOpenAnalytics = openAnalytics,
                    contentBottomPadding = contentBottomPadding,
                    onOpenAgent = { showAgentSheet = true },
                  )
                }

                composable<WalletRoute> {
                  HistoryScreen(
                    state = state,
                    isListenerPermissionGranted = isListenerGranted,
                    isNotificationPostGranted = isPostNotifGranted,
                    onSelectTab = viewModel::setHistoryTabIndex,
                    onShiftMonth = viewModel::shiftMonth,
                    onSearchChange = viewModel::setSearchQuery,
                    onFilterCategoryChange = viewModel::setFilterCategory,
                    onCreateCategory = viewModel::createCategory,
                    onAddTransactionClick = {
                      pendingToEdit = null
                      editingTransaction = null
                      formInitialType = TransactionType.EXPENSE
                      showFormSheet = true
                    },
                    onEditTransaction = { tx ->
                      pendingToEdit = null
                      editingTransaction = tx
                      showFormSheet = true
                    },
                    onTogglePaid = viewModel::togglePaidStatus,
                    onDeleteTransaction = viewModel::deleteTransaction,
                    onExportCsvClick = {
                      val fileName = "financeup_${state.selectedYear}_${state.selectedMonth}.csv"
                      exportCsvLauncher.launch(fileName)
                    },
                    onExportPdfClick = {
                      val fileName = "financeup_${state.selectedYear}_${state.selectedMonth}.pdf"
                      exportPdfLauncher.launch(fileName)
                    },
                    onOpenListenerSettings = openListenerSettings,
                    onRequestPostNotifications = requestPostNotifications,
                    onApprovePending = { pending -> viewModel.approvePending(pending) },
                    onEditBeforeApprove = { pending ->
                      pendingToEdit = pending
                      editingTransaction = Transaction(
                        title = pending.title,
                        amountCents = pending.detectedAmountCents,
                        type = pending.detectedType,
                        categoryId = pending.suggestedCategoryId,
                        accountId = state.accounts.firstOrNull()?.id,
                        dateMillis = pending.receivedAtMillis,
                        recurrence = RecurrenceType.NONE,
                        isPaid = true,
                        notes = pending.snippet,
                        source = TransactionSource.NOTIFICATION,
                        sourceAppName = pending.appDisplayName,
                      )
                      showFormSheet = true
                    },
                    onDismissPending = viewModel::dismissPending,
                    onScanReceiptToQueue = viewModel::scanReceiptIntoPendingQueue,
                    onRefinePendingWithAi = viewModel::refinePendingWithAi,
                    onClearAiError = viewModel::clearAiError,
                    screenTitle = "Carteira",
                    onOpenNotifications = openNotifications,
                    contentBottomPadding = contentBottomPadding,
                    headerContent = {
                      WalletAccountsStrip(
                        state = state,
                        onOpenWallets = { showWalletsSheet = true },
                        onOpenAnalytics = openAnalytics,
                        onOpenGoals = openGoals,
                        onOpenBudgets = { showBudgetsSheet = true },
                      )
                    },
                  )
                }

                composable<AnalyticsRoute> {
                  AnalyticsScreen(
                    state = state,
                    onShiftMonth = viewModel::shiftMonth,
                    onSelectChartCategory = viewModel::setSelectedChartCategory,
                    onOpenNotifications = openNotifications,
                    onOpenHistoryCategory = openWalletHistory,
                    contentBottomPadding = contentBottomPadding,
                  )
                }

                composable<GoalsRoute> {
                  GoalsScreen(
                    state = state,
                    onOpenNotifications = openNotifications,
                    onAddGoal = {
                      goalsSheetInitialDepositId = null
                      goalsSheetInitialAdd = true
                      showGoalsSheet = true
                    },
                    onContributeGoal = { goalId ->
                      goalsSheetInitialDepositId = goalId
                      goalsSheetInitialAdd = false
                      showGoalsSheet = true
                    },
                    onManageGoals = {
                      goalsSheetInitialDepositId = null
                      goalsSheetInitialAdd = false
                      showGoalsSheet = true
                    },
                    contentBottomPadding = contentBottomPadding,
                  )
                }

                composable<NotificationsRoute> {
                  // Avisos exibidos na central contam como vistos.
                  LaunchedEffect(state.systemNotices) {
                    viewModel.markSystemNoticesSeen()
                  }
                  NotificationsScreen(
                    state = state,
                    onBack = { navController.popBackStack() },
                    onApprovePending = { pending -> viewModel.approvePending(pending) },
                    onEditBeforeApprove = editBeforeApprove,
                    onDismissPending = viewModel::dismissPending,
                    contentBottomPadding = contentBottomPadding,
                  )
                }

                composable<CardsRoute> {
                  CardsScreen(
                    state = state,
                    onOpenNotifications = openNotifications,
                    onAddCard = {
                      cardsSheetInitialAdd = true
                      showCardsSheet = true
                    },
                    onManageCards = {
                      cardsSheetInitialAdd = false
                      showCardsSheet = true
                    },
                    contentBottomPadding = contentBottomPadding,
                  )
                }

                composable<HistoryRoute> {
                  HistoryScreen(
                    state = state,
                    isListenerPermissionGranted = isListenerGranted,
                    isNotificationPostGranted = isPostNotifGranted,
                    onSelectTab = viewModel::setHistoryTabIndex,
                    onShiftMonth = viewModel::shiftMonth,
                    onSearchChange = viewModel::setSearchQuery,
                    onFilterCategoryChange = viewModel::setFilterCategory,
                    onCreateCategory = viewModel::createCategory,
                    onAddTransactionClick = {
                      pendingToEdit = null
                      editingTransaction = null
                      formInitialType = TransactionType.EXPENSE
                      showFormSheet = true
                    },
                    onEditTransaction = { tx ->
                      pendingToEdit = null
                      editingTransaction = tx
                      showFormSheet = true
                    },
                    onTogglePaid = viewModel::togglePaidStatus,
                    onDeleteTransaction = viewModel::deleteTransaction,
                    onExportCsvClick = {
                      val fileName = "financeup_${state.selectedYear}_${state.selectedMonth}.csv"
                      exportCsvLauncher.launch(fileName)
                    },
                    onExportPdfClick = {
                      val fileName = "financeup_${state.selectedYear}_${state.selectedMonth}.pdf"
                      exportPdfLauncher.launch(fileName)
                    },
                    onOpenListenerSettings = openListenerSettings,
                    onRequestPostNotifications = requestPostNotifications,
                    onApprovePending = { pending -> viewModel.approvePending(pending) },
                    onEditBeforeApprove = { pending ->
                      pendingToEdit = pending
                      editingTransaction = Transaction(
                        title = pending.title,
                        amountCents = pending.detectedAmountCents,
                        type = pending.detectedType,
                        categoryId = pending.suggestedCategoryId,
                        accountId = state.accounts.firstOrNull()?.id,
                        dateMillis = pending.receivedAtMillis,
                        recurrence = RecurrenceType.NONE,
                        isPaid = true,
                        notes = pending.snippet,
                        source = TransactionSource.NOTIFICATION,
                        sourceAppName = pending.appDisplayName,
                      )
                      showFormSheet = true
                    },
                    onDismissPending = viewModel::dismissPending,
                    onScanReceiptToQueue = viewModel::scanReceiptIntoPendingQueue,
                    onRefinePendingWithAi = viewModel::refinePendingWithAi,
                    onClearAiError = viewModel::clearAiError,
                    contentBottomPadding = contentBottomPadding,
                  )
                }

                composable<ProfileRoute> {
                  SettingsScreen(
                    state = state,
                    isListenerPermissionGranted = isListenerGranted,
                    isNotificationPostGranted = isPostNotifGranted,
                    onThemeModeChange = viewModel::setThemeMode,
                    onToggleBiometricLock = { enabled ->
                      if (!enabled) {
                        viewModel.setBiometricLockEnabled(false)
                      } else if (fragmentActivity != null) {
                        BiometricAuthHelper.authenticate(
                          activity = fragmentActivity,
                          title = "Ativar bloqueio do financeup",
                          subtitle = "Confirme sua biometria ou PIN para habilitar o bloqueio",
                          onSuccess = {
                            isUnlocked = true
                            viewModel.setBiometricLockEnabled(true)
                          },
                          onError = { msg -> viewModel.emitMessage(msg) },
                        )
                      }
                    },
                    onAutoBackupToggle = viewModel::setAutoBackupEnabled,
                    onConnectDrive = { viewModel.triggerDriveAction(DriveActionKind.CONNECT_ONLY, activity) },
                    onBackupNow = { viewModel.triggerDriveAction(DriveActionKind.BACKUP_NOW, activity) },
                    onRestoreBackup = { viewModel.triggerDriveAction(DriveActionKind.RESTORE_NOW, activity) },
                    onDisconnectDrive = viewModel::disconnectDriveAccount,
                    onToggleMonitoredApp = viewModel::toggleMonitoredApp,
                    onOpenListenerSettings = openListenerSettings,
                    onRequestPostNotifications = requestPostNotifications,
                    onSimulatePush = viewModel::simulateBankNotification,
                    onOpenNotifications = openNotifications,
                    onToggleAgentCloudFallback = viewModel::setAgentCloudFallbackEnabled,
                    onRefreshSystemNotices = viewModel::refreshSystemNotices,
                    onResetApp = { deleteDrive -> viewModel.resetApp(deleteDrive, activity) },
                    contentBottomPadding = contentBottomPadding,
                  )
                }
                composable<SettingsRoute> {
                  SettingsScreen(
                    state = state,
                    isListenerPermissionGranted = isListenerGranted,
                    isNotificationPostGranted = isPostNotifGranted,
                    onThemeModeChange = viewModel::setThemeMode,
                    onToggleBiometricLock = { enabled ->
                      if (!enabled) {
                        viewModel.setBiometricLockEnabled(false)
                      } else if (fragmentActivity != null) {
                        BiometricAuthHelper.authenticate(
                          activity = fragmentActivity,
                          title = "Ativar bloqueio do financeup",
                          subtitle = "Confirme sua biometria ou PIN para habilitar o bloqueio",
                          onSuccess = {
                            isUnlocked = true
                            viewModel.setBiometricLockEnabled(true)
                          },
                          onError = { msg -> viewModel.emitMessage(msg) },
                        )
                      }
                    },
                    onAutoBackupToggle = viewModel::setAutoBackupEnabled,
                    onConnectDrive = { viewModel.triggerDriveAction(DriveActionKind.CONNECT_ONLY, activity) },
                    onBackupNow = { viewModel.triggerDriveAction(DriveActionKind.BACKUP_NOW, activity) },
                    onRestoreBackup = { viewModel.triggerDriveAction(DriveActionKind.RESTORE_NOW, activity) },
                    onDisconnectDrive = viewModel::disconnectDriveAccount,
                    onToggleMonitoredApp = viewModel::toggleMonitoredApp,
                    onOpenListenerSettings = openListenerSettings,
                    onRequestPostNotifications = requestPostNotifications,
                    onSimulatePush = viewModel::simulateBankNotification,
                    onOpenNotifications = openNotifications,
                    onToggleAgentCloudFallback = viewModel::setAgentCloudFallbackEnabled,
                    onRefreshSystemNotices = viewModel::refreshSystemNotices,
                    onResetApp = { deleteDrive -> viewModel.resetApp(deleteDrive, activity) },
                    contentBottomPadding = contentBottomPadding,
                  )
                }
              }
            }
          }
        }

        // Pílula de navegação flutuante: overlay alinhado embaixo, sobre
        // o conteúdo e o degradê. Nenhum contêiner sólido atrás dela —
        // o Scaffold é transparente e não reserva área para a barra.
        if (!useRail) {
          FinanceNowBar(
            destinations = destinations,
            currentDestination = currentDestination,
            pendingCount = state.pendingCount,
            onNavigate = navigateToTab,
            onAddClick = {
              pendingToEdit = null
              editingTransaction = null
              formInitialType = TransactionType.EXPENSE
              showFormSheet = true
            },
            selectedRoute = selectedRoute,
            modifier = Modifier.align(Alignment.BottomCenter),
          )
        }

        if (showFormSheet) {
          val sheetTitle = when {
            pendingToEdit != null -> "Revisar e aprovar"
            editingTransaction != null -> "Editar lançamento"
            else -> "Novo lançamento"
          }
          val confirmLabel = if (pendingToEdit != null) "Aprovar e salvar" else "Salvar lançamento"

          TransactionFormSheet(
            initialTransaction = editingTransaction,
            initialType = formInitialType,
            categories = state.categories,
            accounts = state.accounts,
            cards = state.cards,
            sheetTitle = sheetTitle,
            confirmLabel = confirmLabel,
            isAiBusy = state.isAiBusy,
            aiStatusMessage = state.aiStatusMessage,
            aiErrorMessage = state.aiErrorMessage,
            onClearAiError = viewModel::clearAiError,
            onScanReceiptUri = viewModel::extractTransactionFromReceiptUri,
            onAnalyzeTextWithAi = viewModel::extractTransactionFromText,
            onCreateCategory = viewModel::createCategory,
            onDismiss = {
              viewModel.clearAiError()
              showFormSheet = false
              editingTransaction = null
              pendingToEdit = null
            },
            onSave = { baseTx, totalCents, installments, cardId ->
              val pending = pendingToEdit
              if (pending != null) {
                viewModel.approvePendingWithOptions(pending, baseTx, totalCents, installments, cardId)
              } else {
                viewModel.saveTransactionWithOptions(baseTx, totalCents, installments, cardId)
              }
              showFormSheet = false
              editingTransaction = null
              pendingToEdit = null
            },
          )
        }

        if (showWalletsSheet) {
          WalletsSheet(
            accountsWithBalances = state.accountsWithBalances,
            totalBalanceCents = state.totalWalletsBalanceCents,
            onSaveAccount = viewModel::saveWalletAccount,
            onDeleteAccount = viewModel::deleteWalletAccount,
            onDismiss = { showWalletsSheet = false },
          )
        }

        if (showCardsSheet) {
          CardsAndInvoicesSheet(
            monthLabel = monthLabel,
            cardInvoices = state.cardInvoices,
            accounts = state.accounts,
            onSaveCard = viewModel::saveCreditCard,
            onDeleteCard = viewModel::deleteCreditCard,
            onPayInvoice = viewModel::payCardInvoice,
            onDismiss = {
              showCardsSheet = false
              cardsSheetInitialAdd = false
            },
            initialShowAddForm = cardsSheetInitialAdd,
          )
        }

        if (showGoalsSheet) {
          GoalsSheet(
            goals = state.goals,
            accounts = state.accounts,
            onSaveGoal = viewModel::saveSavingsGoal,
            onContributeGoal = viewModel::contributeToGoal,
            onDeleteGoal = viewModel::deleteSavingsGoal,
            onDismiss = {
              showGoalsSheet = false
              goalsSheetInitialDepositId = null
              goalsSheetInitialAdd = false
            },
            initialDepositGoalId = goalsSheetInitialDepositId,
            initialShowAddForm = goalsSheetInitialAdd,
          )
        }

        if (showBudgetsSheet) {
          BudgetsSheet(
            monthLabel = monthLabel,
            categories = state.categories,
            monthTransactions = state.monthTransactions,
            onUpdateBudget = viewModel::updateCategoryBudget,
            onDismiss = { showBudgetsSheet = false },
          )
        }

        if (showAgentSheet) {
          AgentChatSheet(
            state = state,
            onDismiss = { showAgentSheet = false },
            onSaveTransaction = viewModel::saveTransaction,
          )
        }
      }
    }
  }
}

private fun hasPostNotificationPermission(context: Context): Boolean {
  return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
    ContextCompat.checkSelfPermission(
      context,
      Manifest.permission.POST_NOTIFICATIONS,
    ) == PackageManager.PERMISSION_GRANTED
  } else {
    true
  }
}
