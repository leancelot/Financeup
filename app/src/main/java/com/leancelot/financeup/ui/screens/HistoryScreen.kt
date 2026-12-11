package com.leancelot.financeup.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.leancelot.financeup.core.model.PendingNotification
import com.leancelot.financeup.core.model.Transaction
import com.leancelot.financeup.core.model.TransactionType
import com.leancelot.financeup.core.util.CurrencyFormatter
import com.leancelot.financeup.core.util.DateUtils
import com.leancelot.financeup.ui.FinanceUiState
import com.leancelot.financeup.ui.components.CategoryDropdownSelector
import com.leancelot.financeup.ui.components.FinanceCard
import com.leancelot.financeup.ui.components.FinanceEmptyState
import com.leancelot.financeup.ui.components.FinanceOutlinedButton
import com.leancelot.financeup.ui.components.FinancePrimaryButton
import com.leancelot.financeup.ui.components.FinanceTonalButton
import com.leancelot.financeup.ui.components.ReferenceHeader
import com.leancelot.financeup.ui.components.StatusPill
import com.leancelot.financeup.ui.components.TransactionCardItem
import com.leancelot.financeup.ui.theme.LocalFinanceAtmosphere
import java.util.Calendar

/**
 * Tela unificada de Histórico (lançamentos de receitas e saídas) e Fila de aprovação (notificações e OCR/IA),
 * seguindo o mesmo layout modular em cartões translúcidos da tela inicial.
 */
@Composable
fun HistoryScreen(
  state: FinanceUiState,
  isListenerPermissionGranted: Boolean,
  isNotificationPostGranted: Boolean,
  onSelectTab: (Int) -> Unit,
  onShiftMonth: (Int) -> Unit,
  onSearchChange: (String) -> Unit,
  onFilterCategoryChange: (Long?) -> Unit,
  onCreateCategory: (String, (Long) -> Unit) -> Unit,
  onAddTransactionClick: () -> Unit,
  onEditTransaction: (Transaction) -> Unit,
  onTogglePaid: (Transaction) -> Unit,
  onDeleteTransaction: (Transaction) -> Unit,
  onExportCsvClick: () -> Unit,
  onExportPdfClick: () -> Unit,
  onOpenListenerSettings: () -> Unit,
  onRequestPostNotifications: () -> Unit,
  onApprovePending: (PendingNotification) -> Unit,
  onEditBeforeApprove: (PendingNotification) -> Unit,
  onDismissPending: (PendingNotification) -> Unit,
  onScanReceiptToQueue: (Uri) -> Unit = {},
  onRefinePendingWithAi: (PendingNotification) -> Unit = {},
  onClearAiError: () -> Unit = {},
  screenTitle: String = "Histórico",
  onOpenApprovalQueue: () -> Unit = {},
  headerContent: (@Composable () -> Unit)? = null,
  contentBottomPadding: Dp = 110.dp,
  modifier: Modifier = Modifier,
) {
  val atmosphere = LocalFinanceAtmosphere.current
  val monthLabel = DateUtils.formatMonthYear(state.selectedYear, state.selectedMonth)
  val todayStart = remember(state.selectedYear, state.selectedMonth, state.monthTransactions.size) {
    DateUtils.startOfTodayMillis()
  }
  val yesterdayStart = remember(todayStart) { DateUtils.addDays(todayStart, -1) }
  var exportMenuExpanded by remember { mutableStateOf(false) }

  val receiptPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      onScanReceiptToQueue(uri)
    }
  }

  val sortedTransactions = remember(state.filteredTransactions) {
    state.filteredTransactions.sortedByDescending { it.dateMillis }
  }

  val groupedByDay = remember(sortedTransactions, todayStart, yesterdayStart) {
    sortedTransactions.groupBy { dayKeyFor(it.dateMillis) }.entries.toList()
  }

  val categoriesById = remember(state.categories) { state.categories.associateBy { it.id } }
  val accountsById = remember(state.accounts) { state.accounts.associateBy { it.id } }
  val cardsById = remember(state.cards) { state.cards.associateBy { it.id } }

  val segmentedColors = SegmentedButtonDefaults.colors(
    activeContainerColor = MaterialTheme.colorScheme.primaryContainer,
    activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    inactiveContainerColor = atmosphere.cardSurface,
    inactiveContentColor = MaterialTheme.colorScheme.onSurface,
  )

  val fluidEasing = CubicBezierEasing(0.25f, 0.72f, 0.22f, 1.0f)
  val isApprovalsTab = state.historyTabIndex == 1

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(
      start = 20.dp,
      top = 20.dp,
      end = 20.dp,
      bottom = contentBottomPadding,
    ),
    verticalArrangement = Arrangement.spacedBy(18.dp),
  ) {
    if (screenTitle == "Carteira") {
      item {
        ReferenceHeader(
          title = "Carteira",
          pendingCount = state.pendingCount,
          onOpenApprovalQueue = onOpenApprovalQueue,
        )
      }
    }

    if (headerContent != null) {
      item { headerContent() }
    }

    item {
      FinanceCard(
        shape = RoundedCornerShape(32.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
              Text(
                text = when {
                  isApprovalsTab -> "Aprovar"
                  screenTitle == "Carteira" -> "Lançamentos"
                  else -> screenTitle
                },
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = if (isApprovalsTab) {
                  if (state.pendingCount > 0) "${state.pendingCount} pendente(s) para revisar"
                  else "Fila de notificações e comprovantes"
                } else {
                  "${sortedTransactions.size} lançamento(s) • entradas e saídas"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }

            if (!isApprovalsTab) {
              Box {
                IconButton(
                  onClick = { exportMenuExpanded = true },
                  modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .border(0.75.dp, atmosphere.divider, RoundedCornerShape(8.dp))
                    .testTag("history_export_menu_button"),
                ) {
                  Icon(
                    Icons.Outlined.Download,
                    contentDescription = "Exportar relatório",
                    tint = MaterialTheme.colorScheme.onSurface,
                  )
                }
                DropdownMenu(
                  expanded = exportMenuExpanded,
                  onDismissRequest = { exportMenuExpanded = false },
                ) {
                  DropdownMenuItem(
                    text = { Text("Exportar CSV (Excel)") },
                    onClick = {
                      exportMenuExpanded = false
                      onExportCsvClick()
                    },
                    modifier = Modifier.testTag("history_export_csv_item"),
                  )
                  DropdownMenuItem(
                    text = { Text("Exportar PDF") },
                    onClick = {
                      exportMenuExpanded = false
                      onExportPdfClick()
                    },
                    modifier = Modifier.testTag("history_export_pdf_item"),
                  )
                }
              }
            }
          }

          SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
              selected = !isApprovalsTab,
              onClick = { onSelectTab(0) },
              colors = segmentedColors,
              shape = SegmentedButtonDefaults.itemShape(
                index = 0,
                count = 2,
                baseShape = RoundedCornerShape(8.dp),
              ),
              modifier = Modifier.testTag("history_tab_ledger"),
            ) {
              Text("Lançamentos")
            }
            SegmentedButton(
              selected = isApprovalsTab,
              onClick = { onSelectTab(1) },
              colors = segmentedColors,
              shape = SegmentedButtonDefaults.itemShape(
                index = 1,
                count = 2,
                baseShape = RoundedCornerShape(8.dp),
              ),
              modifier = Modifier.testTag("history_tab_approvals"),
            ) {
              Text(if (state.pendingCount > 0) "Aprovar (${state.pendingCount})" else "Aprovar")
            }
          }

          AnimatedVisibility(
            visible = !isApprovalsTab,
            enter = expandVertically(tween(340, easing = fluidEasing)) + fadeIn(tween(280, easing = fluidEasing)),
            exit = shrinkVertically(tween(260, easing = fluidEasing)) + fadeOut(tween(200, easing = fluidEasing)),
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Surface(
                  shape = RoundedCornerShape(8.dp),
                  color = atmosphere.cardSurfaceElevated,
                  contentColor = MaterialTheme.colorScheme.onSurface,
                  border = BorderStroke(0.75.dp, atmosphere.borderSubtle),
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                      onClick = { onShiftMonth(-1) },
                      modifier = Modifier.testTag("history_prev_month_button"),
                    ) {
                      Icon(
                        Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                        contentDescription = "Mês anterior",
                        tint = MaterialTheme.colorScheme.onSurface,
                      )
                    }
                    AnimatedContent(
                      targetState = monthLabel,
                      transitionSpec = {
                        (fadeIn(tween(300, easing = fluidEasing)) +
                          slideInVertically(tween(300, easing = fluidEasing)) { it / 3 }) togetherWith
                          (fadeOut(tween(200, easing = fluidEasing)) +
                            slideOutVertically(tween(200, easing = fluidEasing)) { -it / 3 })
                      },
                      label = "history_month_label",
                    ) { label ->
                      Text(
                        text = label,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 4.dp),
                      )
                    }
                    IconButton(
                      onClick = { onShiftMonth(1) },
                      modifier = Modifier.testTag("history_next_month_button"),
                    ) {
                      Icon(
                        Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = "Próximo mês",
                        tint = MaterialTheme.colorScheme.onSurface,
                      )
                    }
                  }
                }

                Column(horizontalAlignment = Alignment.End) {
                  Text(
                    text = "Entradas ${CurrencyFormatter.formatCompact(state.monthIncomeCents)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = atmosphere.success,
                  )
                  Text(
                    text = "Saídas ${CurrencyFormatter.formatCompact(state.monthExpenseCents)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                }
              }

              OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onSearchChange,
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                placeholder = { Text("Buscar descrição, banco ou nota...") },
                singleLine = true,
                shape = RoundedCornerShape(8.dp),
                colors = OutlinedTextFieldDefaults.colors(
                  focusedContainerColor = atmosphere.cardSurface,
                  unfocusedContainerColor = atmosphere.cardSurface,
                  unfocusedBorderColor = atmosphere.borderSubtle,
                  focusedTextColor = MaterialTheme.colorScheme.onSurface,
                  unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                  focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                  unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("search_transactions_input"),
              )

              CategoryDropdownSelector(
                categories = state.categories,
                selectedCategoryId = state.filterCategoryId,
                onSelectCategory = onFilterCategoryChange,
                includeAllOption = true,
                allOptionLabel = "Todas as categorias",
                onCreateCategory = { name -> onCreateCategory(name) {} },
                testTagPrefix = "filter_category_dropdown",
              )
            }
          }
        }
      }
    }

    if (!isApprovalsTab) {
      if (state.monthTransactions.isEmpty()) {
        item {
          FinanceEmptyState(
            title = "Sem movimentações em $monthLabel",
            subtitle = "Toque no botão + para registrar receitas, despesas ou compras parceladas.",
            actionLabel = "Novo lançamento",
            onAction = onAddTransactionClick,
          )
        }
      } else if (sortedTransactions.isEmpty()) {
        item {
          FinanceEmptyState(
            title = "Nenhum resultado encontrado",
            subtitle = "Tente ajustar sua busca ou selecionar outra categoria.",
            showIllustration = false,
          )
        }
      } else {
        groupedByDay.forEach { (dayKey, dayTransactions) ->
          val sampleMillis = dayTransactions.first().dateMillis
          val dayTitle = when {
            sampleMillis >= todayStart -> "Hoje"
            sampleMillis >= yesterdayStart -> "Ontem"
            else -> DateUtils.formatDayMonth(sampleMillis)
          }
          val dayExpenses = dayTransactions
            .filter { it.type == TransactionType.EXPENSE }
            .sumOf { it.amountCents }
          val dayIncome = dayTransactions
            .filter { it.type == TransactionType.INCOME }
            .sumOf { it.amountCents }
          val daySummary = buildString {
            if (dayIncome > 0L) append("+${CurrencyFormatter.formatCompact(dayIncome)}")
            if (dayIncome > 0L && dayExpenses > 0L) append("  •  ")
            if (dayExpenses > 0L) append("-${CurrencyFormatter.formatCompact(dayExpenses)}")
          }

          item(key = "header_$dayKey") {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, bottom = 0.dp, start = 4.dp, end = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Text(
                text = dayTitle,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onBackground,
              )
              HorizontalDivider(
                modifier = Modifier.weight(1f),
                thickness = 0.75.dp,
                color = atmosphere.divider,
              )
              if (daySummary.isNotBlank()) {
                Text(
                  text = daySummary,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }

          items(dayTransactions, key = { it.id }) { tx ->
            TransactionCardItem(
              tx = tx,
              category = categoriesById[tx.categoryId],
              account = accountsById[tx.accountId],
              card = cardsById[tx.cardId],
              todayStartMillis = todayStart,
              onEdit = { onEditTransaction(tx) },
              onTogglePaid = { onTogglePaid(tx) },
              onDelete = { onDeleteTransaction(tx) },
              modifier = Modifier.animateItem(
                fadeInSpec = tween(320, easing = fluidEasing),
                fadeOutSpec = tween(220),
                placementSpec = spring(dampingRatio = 0.84f, stiffness = 280f),
              ),
            )
          }
        }
      }
    } else {
      item {
        FinanceCard(
          glowAccent = if (isListenerPermissionGranted) atmosphere.accentSoft else atmosphere.warning,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Box(
                modifier = Modifier
                  .size(36.dp)
                  .clip(RoundedCornerShape(8.dp))
                  .background(
                    if (isListenerPermissionGranted) atmosphere.successContainer else atmosphere.warningContainer,
                  ),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  Icons.Outlined.NotificationsActive,
                  contentDescription = null,
                  tint = if (isListenerPermissionGranted) atmosphere.success else atmosphere.warning,
                  modifier = Modifier.size(19.dp),
                )
              }
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = if (isListenerPermissionGranted) "Captura automática ativa" else "Permissão de leitura necessária",
                  style = MaterialTheme.typography.titleSmall,
                )
                Text(
                  text = if (isListenerPermissionGranted) {
                    "Monitorando ${state.preferences.monitoredPackages.size} app(s) financeiro(s)."
                  } else {
                    "Libere o leitor de notificações para capturar gastos automaticamente."
                  },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              TextButton(
                onClick = onOpenListenerSettings,
                modifier = Modifier.testTag("open_listener_settings_button"),
              ) {
                Text(if (isListenerPermissionGranted) "Ajustar" else "Ativar")
              }
            }

            if (!isNotificationPostGranted) {
              HorizontalDivider(thickness = 0.75.dp, color = atmosphere.divider)
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Box(
                  modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(atmosphere.warningContainer),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    Icons.Outlined.NotificationsNone,
                    contentDescription = null,
                    tint = atmosphere.warning,
                    modifier = Modifier.size(19.dp),
                  )
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "Lembretes de vencimento",
                    style = MaterialTheme.typography.titleSmall,
                  )
                  Text(
                    text = "Ative as notificações para receber avisos de contas a vencer.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                TextButton(
                  onClick = onRequestPostNotifications,
                  modifier = Modifier.testTag("request_post_notifications_button"),
                ) {
                  Text("Ativar")
                }
              }
            }

            FinanceTonalButton(
              text = "Ler cupom ou comprovante (IA)",
              icon = Icons.Outlined.DocumentScanner,
              enabled = !state.isAiBusy,
              onClick = {
                receiptPickerLauncher.launch(
                  PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
              },
              modifier = Modifier
                .fillMaxWidth()
                .testTag("scan_receipt_queue_button"),
            )

            AnimatedVisibility(visible = state.isAiBusy) {
              Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LinearProgressIndicator(
                  trackColor = MaterialTheme.colorScheme.surfaceVariant,
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(3.dp)),
                )
                Text(
                  text = state.aiStatusMessage ?: "Processando leitura inteligente...",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            }

            AnimatedVisibility(visible = state.aiErrorMessage != null) {
              state.aiErrorMessage?.let { errMsg ->
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(atmosphere.dangerContainer)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(
                    text = errMsg,
                    style = MaterialTheme.typography.bodySmall,
                    color = atmosphere.danger,
                    modifier = Modifier.weight(1f),
                  )
                  IconButton(onClick = onClearAiError) {
                    Icon(
                      Icons.Outlined.Close,
                      contentDescription = "Fechar aviso",
                      tint = atmosphere.danger,
                    )
                  }
                }
              }
            }
          }
        }
      }

      if (state.pendingNotifications.isEmpty()) {
        item {
          FinanceEmptyState(
            title = "Tudo revisado por aqui",
            subtitle = "Quando uma notificação chegar ou você escanear um comprovante, ela aparecerá aqui para aprovação.",
            showIllustration = true,
          )
        }
      } else {
        items(state.pendingNotifications, key = { it.id }) { item ->
          val category = categoriesById[item.suggestedCategoryId]
          val isIncome = item.detectedType == TransactionType.INCOME
          val isRefiningThis = state.refiningPendingId == item.id

          FinanceCard(
            glowAccent = if (isIncome) atmosphere.accentSoft else atmosphere.accentSoft,
            modifier = Modifier
              .fillMaxWidth()
              .animateItem(
                fadeInSpec = tween(320, easing = fluidEasing),
                fadeOutSpec = tween(220),
                placementSpec = spring(dampingRatio = 0.84f, stiffness = 280f),
              )
              .testTag("pending_card_${item.id}"),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  StatusPill(
                    label = item.appDisplayName,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                  )
                  StatusPill(
                    label = item.detectedType.labelPt,
                    containerColor = if (isIncome) atmosphere.successContainer else atmosphere.warningContainer,
                    contentColor = if (isIncome) atmosphere.success else atmosphere.warning,
                  )
                }
                Text(
                  text = DateUtils.formatDateTime(item.receivedAtMillis),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = "Categoria: ${category?.name ?: "Outros"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                  )
                }
                Text(
                  text = if (isIncome) "+ ${CurrencyFormatter.formatCents(item.detectedAmountCents)}"
                  else CurrencyFormatter.formatCents(item.detectedAmountCents),
                  style = MaterialTheme.typography.headlineSmall,
                  color = if (isIncome) atmosphere.success else MaterialTheme.colorScheme.onSurface,
                )
              }

              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(8.dp))
                  .background(atmosphere.cardSurfaceElevated)
                  .border(0.75.dp, atmosphere.borderSubtle, RoundedCornerShape(8.dp))
                  .padding(10.dp),
              ) {
                Text(
                  text = item.snippet,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 3,
                  overflow = TextOverflow.Ellipsis,
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                FinancePrimaryButton(
                  text = "Aprovar",
                  icon = Icons.Outlined.Check,
                  onClick = { onApprovePending(item) },
                  modifier = Modifier
                    .weight(1f)
                    .testTag("approve_pending_${item.id}"),
                )
                FinanceTonalButton(
                  text = "Editar",
                  icon = Icons.Outlined.Edit,
                  onClick = { onEditBeforeApprove(item) },
                  modifier = Modifier.testTag("edit_pending_${item.id}"),
                )
                FinanceOutlinedButton(
                  text = "",
                  icon = Icons.Outlined.Close,
                  onClick = { onDismissPending(item) },
                  modifier = Modifier.testTag("dismiss_pending_${item.id}"),
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                TextButton(
                  enabled = !isRefiningThis && state.refiningPendingId == null,
                  onClick = { onRefinePendingWithAi(item) },
                  modifier = Modifier.testTag("refine_pending_ai_${item.id}"),
                ) {
                  if (isRefiningThis) {
                    CircularProgressIndicator(
                      modifier = Modifier.size(16.dp),
                      strokeWidth = 2.dp,
                    )
                    Spacer(Modifier.size(8.dp))
                    Text("Refinando com IA...")
                  } else {
                    Icon(
                      Icons.Outlined.AutoAwesome,
                      contentDescription = "Refinar com IA",
                      modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.size(6.dp))
                    Text("Refinar estabelecimento e categoria (IA)")
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

private fun dayKeyFor(millis: Long): Int {
  val cal = Calendar.getInstance().apply { timeInMillis = millis }
  return cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR)
}
