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
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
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
import com.example.service.FinanceNotificationListenerService
import com.example.ui.components.TransactionFormSheet
import com.example.ui.screens.ApprovalQueueScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.FinanceUpTheme
import kotlinx.serialization.Serializable

@Serializable data object HomeRoute
@Serializable data object ApprovalRoute
@Serializable data object SettingsRoute

private data class TopLevelDestination<T : Any>(
  val route: T,
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
)

@Composable
fun FinanceUpRoot(viewModel: FinanceViewModel) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val activity = context as? Activity
  val navController = rememberNavController()
  val snackbarHostState = remember { SnackbarHostState() }

  var isListenerGranted by remember {
    mutableStateOf(FinanceNotificationListenerService.isPermissionGranted(context))
  }
  var isPostNotifGranted by remember {
    mutableStateOf(hasPostNotificationPermission(context))
  }

  var editingTransaction by remember { mutableStateOf<Transaction?>(null) }
  var pendingToEdit by remember { mutableStateOf<PendingNotification?>(null) }
  var showFormSheet by remember { mutableStateOf(false) }

  LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
    isListenerGranted = FinanceNotificationListenerService.isPermissionGranted(context)
    isPostNotifGranted = hasPostNotificationPermission(context)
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
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val useRail = maxWidth >= 600.dp
      val showFab = currentDestination?.hasRoute(HomeRoute::class) == true

      Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
          if (showFab) {
            FloatingActionButton(
              onClick = {
                pendingToEdit = null
                editingTransaction = null
                showFormSheet = true
              },
              shape = RoundedCornerShape(16.dp),
              containerColor = MaterialTheme.colorScheme.primaryContainer,
              contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.testTag("fab_add_expense"),
            ) {
              Icon(Icons.Rounded.Add, contentDescription = "Adicionar despesa")
            }
          }
        },
        bottomBar = {
          if (!useRail) {
            NavigationBar(
              windowInsets = WindowInsets.navigationBars,
              containerColor = MaterialTheme.colorScheme.surface,
            ) {
              destinations.forEach { dest ->
                val selected = currentDestination?.hasRoute(dest.route::class) == true
                NavigationBarItem(
                  selected = selected,
                  onClick = { navigateToTab(dest.route) },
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
          }
        },
      ) { innerPadding ->
        Row(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
        ) {
          if (useRail) {
            NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
              destinations.forEach { dest ->
                val selected = currentDestination?.hasRoute(dest.route::class) == true
                NavigationRailItem(
                  selected = selected,
                  onClick = { navigateToTab(dest.route) },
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
          }

          Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
          ) {
            NavHost(
              navController = navController,
              startDestination = HomeRoute,
              enterTransition = {
                fadeIn(tween(220)) + slideInHorizontally(tween(220)) { it / 20 }
              },
              exitTransition = { fadeOut(tween(180)) },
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
                  onAddExpenseClick = {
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
                      categoryId = pending.suggestedCategoryId,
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
                )
              }

              composable<SettingsRoute> {
                SettingsScreen(
                  state = state,
                  onThemeModeChange = viewModel::setThemeMode,
                  onPalettePresetChange = viewModel::setPalettePreset,
                  onCustomColorChange = viewModel::setCustomColor,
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
          pendingToEdit != null -> "Revisar e aprovar despesa"
          editingTransaction != null -> "Editar despesa"
          else -> "Nova despesa"
        }
        val confirmLabel = if (pendingToEdit != null) "Aprovar e salvar" else "Salvar despesa"

        TransactionFormSheet(
          initialTransaction = editingTransaction,
          categories = state.categories,
          sheetTitle = sheetTitle,
          confirmLabel = confirmLabel,
          onCreateCategory = viewModel::createCategory,
          onDismiss = {
            showFormSheet = false
            editingTransaction = null
            pendingToEdit = null
          },
          onSave = { tx ->
            val pending = pendingToEdit
            if (pending != null) {
              viewModel.approvePending(pending, tx)
            } else {
              viewModel.saveTransaction(tx)
            }
            showFormSheet = false
            editingTransaction = null
            pendingToEdit = null
          },
        )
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
