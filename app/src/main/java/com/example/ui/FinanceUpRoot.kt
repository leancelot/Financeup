package com.example.ui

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
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Settings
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
import com.example.R
import com.example.core.model.PendingNotification
import com.example.core.model.RecurrenceType
import com.example.core.model.Transaction
import com.example.core.model.TransactionSource
import com.example.core.security.BiometricAuthHelper
import com.example.core.util.DateUtils
import com.example.service.FinanceNotificationListenerService
import com.example.ui.components.BudgetsSheet
import com.example.ui.components.CardsAndInvoicesSheet
import com.example.ui.components.FinanceNowBar
import com.example.ui.components.GoalsSheet
import com.example.ui.components.LockGateScreen
import com.example.ui.components.SunsetAmbientBackdrop
import com.example.ui.components.TopLevelDestination
import com.example.ui.components.TransactionFormSheet
import com.example.ui.components.WalletsSheet
import com.example.ui.screens.ApprovalQueueScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.FinanceUpTheme
import com.example.ui.theme.LocalSunsetAtmosphere
import kotlinx.serialization.Serializable

@Serializable data object HomeRoute
@Serializable data object ApprovalRoute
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

  var showWalletsSheet by remember { mutableStateOf(false) }
  var showCardsSheet by remember { mutableStateOf(false) }
  var showGoalsSheet by remember { mutableStateOf(false) }
  var showBudgetsSheet by remember { mutableStateOf(false) }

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
        selectedIcon = Icons.Rounded.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_home",
      ),
      TopLevelDestination(
        route = ApprovalRoute,
        labelRes = R.string.nav_approval,
        selectedIcon = Icons.Rounded.Inbox,
        unselectedIcon = Icons.Outlined.Inbox,
        testTag = "nav_approval",
        showPendingBadge = true,
      ),
      TopLevelDestination(
        route = SettingsRoute,
        labelRes = R.string.nav_settings,
        selectedIcon = Icons.Rounded.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_settings",
      ),
    )
  }

  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentDestination = navBackStackEntry?.destination

  val navigateToTab: (Any) -> Unit = { route ->
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) {
        saveState = true
      }
      launchSingleTop = true
      restoreState = true
    }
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
    palettePreset = state.preferences.palettePreset,
    customColor = state.preferences.customColor,
  ) {
    val atmosphere = LocalSunsetAtmosphere.current

    Box(modifier = Modifier.fillMaxSize()) {
      SunsetAmbientBackdrop(modifier = Modifier.fillMaxSize())

      if (state.preferences.biometricLockEnabled && !isUnlocked) {
        LockGateScreen(onUnlockClick = promptBiometricUnlock)
        return@FinanceUpTheme
      }

      val monthLabel = DateUtils.formatMonthYear(state.selectedYear, state.selectedMonth)

      BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp
        val showFab = currentDestination?.hasRoute(HomeRoute::class) == true

        Scaffold(
          containerColor = Color.Transparent,
          contentColor = MaterialTheme.colorScheme.onBackground,
          contentWindowInsets = WindowInsets.safeDrawing,
          snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
          floatingActionButton = {
            if (showFab) {
              val fabShape = RoundedCornerShape(10.dp)
              FloatingActionButton(
                onClick = {
                  pendingToEdit = null
                  editingTransaction = null
                  showFormSheet = true
                },
                shape = fabShape,
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f),
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 2.dp),
                modifier = Modifier
                  .border(1.dp, atmosphere.glassBorderTop, fabShape)
                  .testTag("fab_add_expense"),
              ) {
                Icon(Icons.Rounded.Add, contentDescription = "Novo lançamento")
              }
            }
          },
          bottomBar = {
            if (!useRail) {
              FinanceNowBar(
                destinations = destinations,
                currentDestination = currentDestination,
                pendingCount = state.pendingCount,
                onNavigate = navigateToTab,
              )
            }
          },
        ) { innerPadding ->
          Row(
            modifier = Modifier
              .fillMaxSize()
              .padding(innerPadding),
          ) {
            if (useRail) {
              NavigationRail(containerColor = atmosphere.glassElevated) {
                val railColors = NavigationRailItemDefaults.colors(
                  selectedIconColor = MaterialTheme.colorScheme.primary,
                  selectedTextColor = MaterialTheme.colorScheme.primary,
                  indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                  unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                  unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                destinations.forEach { dest ->
                  val selected = currentDestination?.hasRoute(dest.route::class) == true
                  NavigationRailItem(
                    selected = selected,
                    onClick = { navigateToTab(dest.route) },
                    alwaysShowLabel = false,
                    colors = railColors,
                    icon = {
                      if (dest.route == ApprovalRoute && state.pendingCount > 0) {
                        BadgedBox(badge = { Badge { Text("${state.pendingCount}") } }) {
                          Icon(
                            if (selected) dest.selectedIcon else dest.unselectedIcon,
                            contentDescription = stringResource(dest.labelRes),
                          )
                        }
                      } else {
                        Icon(
                          if (selected) dest.selectedIcon else dest.unselectedIcon,
                          contentDescription = stringResource(dest.labelRes),
                        )
                      }
                    },
                    label = { Text(stringResource(dest.labelRes)) },
                    modifier = Modifier.testTag(dest.testTag),
                  )
                }
              }
              VerticalDivider(thickness = 0.75.dp, color = atmosphere.hairlineDivider)
            }

            Box(
              modifier = Modifier.fillMaxSize(),
              contentAlignment = Alignment.TopCenter,
            ) {
              val fluidEasing = CubicBezierEasing(0.18f, 1.0f, 0.30f, 1.0f)
              NavHost(
                navController = navController,
                startDestination = HomeRoute,
                enterTransition = {
                  fadeIn(tween(280, easing = fluidEasing)) +
                    slideInHorizontally(tween(300, easing = fluidEasing)) { it / 24 } +
                    scaleIn(tween(300, easing = fluidEasing), initialScale = 0.988f)
                },
                exitTransition = {
                  fadeOut(tween(200, easing = fluidEasing)) +
                    slideOutHorizontally(tween(220, easing = fluidEasing)) { -it / 32 }
                },
                popEnterTransition = {
                  fadeIn(tween(280, easing = fluidEasing)) +
                    slideInHorizontally(tween(300, easing = fluidEasing)) { -it / 24 }
                },
                popExitTransition = {
                  fadeOut(tween(200, easing = fluidEasing)) +
                    slideOutHorizontally(tween(220, easing = fluidEasing)) { it / 32 }
                },
                modifier = Modifier
                  .fillMaxSize()
                  .widthIn(max = 860.dp),
              ) {
                composable<HomeRoute> {
                  HomeScreen(
                    state = state,
                    isListenerPermissionGranted = isListenerGranted,
                    isNotificationPostGranted = isPostNotifGranted,
                    onShiftMonth = viewModel::shiftMonth,
                    onSelectChartCategory = viewModel::setSelectedChartCategory,
                    onSearchChange = viewModel::setSearchQuery,
                    onFilterModeChange = viewModel::setFilterMode,
                    onFilterCategoryChange = viewModel::setFilterCategory,
                    onCreateCategory = viewModel::createCategory,
                    onAddTransactionClick = {
                      pendingToEdit = null
                      editingTransaction = null
                      showFormSheet = true
                    },
                    onEditTransaction = { tx ->
                      pendingToEdit = null
                      editingTransaction = tx
                      showFormSheet = true
                    },
                    onTogglePaid = viewModel::togglePaidStatus,
                    onDeleteTransaction = viewModel::deleteTransaction,
                    onOpenApprovalQueue = { navigateToTab(ApprovalRoute) },
                    onOpenWallets = { showWalletsSheet = true },
                    onOpenCards = { showCardsSheet = true },
                    onOpenGoals = { showGoalsSheet = true },
                    onOpenBudgets = { showBudgetsSheet = true },
                    onExportCsvClick = {
                      val fileName = "financeup_${state.selectedYear}_${state.selectedMonth}.csv"
                      exportCsvLauncher.launch(fileName)
                    },
                    onExportPdfClick = {
                      val fileName = "financeup_${state.selectedYear}_${state.selectedMonth}.pdf"
                      exportPdfLauncher.launch(fileName)
                    },
                    onRequestPostNotifications = requestPostNotifications,
                    onOpenListenerSettings = openListenerSettings,
                  )
                }

                composable<ApprovalRoute> {
                  ApprovalQueueScreen(
                    state = state,
                    isListenerPermissionGranted = isListenerGranted,
                    onOpenListenerSettings = openListenerSettings,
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
                    onSimulatePush = viewModel::simulateBankNotification,
                    onScanReceiptToQueue = viewModel::scanReceiptIntoPendingQueue,
                    onRefinePendingWithAi = viewModel::refinePendingWithAi,
                    onClearAiError = viewModel::clearAiError,
                  )
                }

                composable<SettingsRoute> {
                  SettingsScreen(
                    state = state,
                    onThemeModeChange = viewModel::setThemeMode,
                    onPalettePresetChange = viewModel::setPalettePreset,
                    onCustomColorChange = viewModel::setCustomColor,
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
                    onOpenWallets = { showWalletsSheet = true },
                    onOpenCards = { showCardsSheet = true },
                    onOpenGoals = { showGoalsSheet = true },
                    onOpenBudgets = { showBudgetsSheet = true },
                    onAutoBackupToggle = viewModel::setAutoBackupEnabled,
                    onConnectDrive = { viewModel.triggerDriveAction(DriveActionKind.CONNECT_ONLY, activity) },
                    onBackupNow = { viewModel.triggerDriveAction(DriveActionKind.BACKUP_NOW, activity) },
                    onRestoreBackup = { viewModel.triggerDriveAction(DriveActionKind.RESTORE_NOW, activity) },
                    onDisconnectDrive = viewModel::disconnectDriveAccount,
                    onToggleMonitoredApp = viewModel::toggleMonitoredApp,
                  )
                }
              }
            }
          }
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
            onDismiss = { showCardsSheet = false },
          )
        }

        if (showGoalsSheet) {
          GoalsSheet(
            goals = state.goals,
            accounts = state.accounts,
            onSaveGoal = viewModel::saveSavingsGoal,
            onContributeGoal = viewModel::contributeToGoal,
            onDeleteGoal = viewModel::deleteSavingsGoal,
            onDismiss = { showGoalsSheet = false },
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
