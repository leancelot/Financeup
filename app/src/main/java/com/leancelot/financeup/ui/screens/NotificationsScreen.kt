package com.leancelot.financeup.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.leancelot.financeup.core.avisos.SystemNotice
import com.leancelot.financeup.core.model.PendingNotification
import com.leancelot.financeup.core.model.TransactionType
import com.leancelot.financeup.core.util.CurrencyFormatter
import com.leancelot.financeup.core.util.DateUtils
import com.leancelot.financeup.ui.FinanceUiState
import com.leancelot.financeup.ui.components.FinanceCard
import com.leancelot.financeup.ui.components.FinancePrimaryButton
import com.leancelot.financeup.ui.components.FinanceTonalButton
import com.leancelot.financeup.ui.components.categoryIconFor
import com.leancelot.financeup.ui.theme.LocalFinanceAtmosphere
import kotlin.math.roundToInt

/**
 * Central de notificações aberta pelo sino: despesas e receitas detectadas
 * nas notificações dos bancos aguardando aprovação/rejeição (mesma fila da
 * aba Aprovar da Carteira), avisos do sistema publicados pelo desenvolvedor
 * e mensagens do app derivadas dos dados reais (alertas de orçamento e
 * vencimentos em aberto).
 */
@Composable
fun NotificationsScreen(
  state: FinanceUiState,
  onBack: () -> Unit,
  onApprovePending: (PendingNotification) -> Unit,
  onEditBeforeApprove: (PendingNotification) -> Unit,
  onDismissPending: (PendingNotification) -> Unit,
  contentBottomPadding: Dp = 112.dp,
  modifier: Modifier = Modifier,
) {
  val categoriesById = remember(state.categories) { state.categories.associateBy { it.id } }
  val alerts = remember(state.budgetAlerts, state.upcomingDueTransactions) {
    buildAppAlerts(state)
  }

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .testTag("notifications_screen"),
    contentPadding = PaddingValues(start = 20.dp, top = 14.dp, end = 20.dp, bottom = contentBottomPadding),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item {
      NotificationsHeader(
        pendingCount = state.pendingCount,
        alertCount = alerts.size + state.systemNotices.size,
        onBack = onBack,
      )
    }

    item {
      SectionTitle(
        title = "Aguardando aprovação",
        count = state.pendingCount,
        modifier = Modifier.testTag("notifications_pending_section"),
      )
    }

    if (state.pendingNotifications.isEmpty()) {
      item {
        EmptyNotificationsCard(
          icon = Icons.Rounded.NotificationsNone,
          title = "Nenhuma notificação aguardando aprovação.",
          subtitle = "Despesas e receitas detectadas nas notificações dos bancos aparecem aqui para você aprovar ou rejeitar.",
        )
      }
    } else {
      items(state.pendingNotifications, key = { it.id }) { item ->
        PendingApprovalCard(
          item = item,
          categoryName = categoriesById[item.suggestedCategoryId]?.name ?: "Outros",
          categoryIconKey = categoriesById[item.suggestedCategoryId]?.iconKey ?: "",
          onApprove = { onApprovePending(item) },
          onEdit = { onEditBeforeApprove(item) },
          onReject = { onDismissPending(item) },
        )
      }
    }

    item {
      SectionTitle(
        title = "Mensagens do app",
        count = alerts.size + state.systemNotices.size,
        modifier = Modifier.testTag("notifications_messages_section"),
      )
    }

    if (state.systemNotices.isNotEmpty()) {
      item {
        SystemNoticesCard(notices = state.systemNotices)
      }
    }

    item {
      if (alerts.isEmpty()) {
        if (state.systemNotices.isEmpty()) {
          EmptyNotificationsCard(
            icon = Icons.Rounded.CheckCircle,
            title = "Nenhuma mensagem no momento.",
            subtitle = "Avisos do FinanceUp, alertas de orçamento e vencimentos próximos aparecem aqui.",
          )
        }
      } else {
        AppAlertsCard(alerts = alerts)
      }
    }
  }
}

@Composable
private fun NotificationsHeader(
  pendingCount: Int,
  alertCount: Int,
  onBack: () -> Unit,
) {
  val atmosphere = LocalFinanceAtmosphere.current
  val subtitle = when {
    pendingCount > 0 && alertCount > 0 ->
      "$pendingCount aguardando aprovação • $alertCount mensagem(ns) do app"
    pendingCount > 0 -> "$pendingCount lançamento(s) aguardando aprovação"
    alertCount > 0 -> "$alertCount mensagem(ns) do app"
    else -> "Tudo em dia por aqui"
  }

  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Box(
      modifier = Modifier
        .size(46.dp)
        .shadow(
          elevation = 12.dp,
          shape = CircleShape,
          clip = false,
          ambientColor = atmosphere.softShadow.copy(alpha = if (atmosphere.isDark) 0.20f else 0.05f),
          spotColor = atmosphere.softShadow.copy(alpha = if (atmosphere.isDark) 0.24f else 0.08f),
        )
        .clip(CircleShape)
        .background(atmosphere.cardSurface)
        .clickable { onBack() }
        .testTag("notifications_back_button"),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
        contentDescription = "Voltar",
        tint = atmosphere.iconTint,
        modifier = Modifier.size(22.dp),
      )
    }
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = "Notificações",
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onBackground,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun SectionTitle(
  title: String,
  count: Int,
  modifier: Modifier = Modifier,
) {
  val atmosphere = LocalFinanceAtmosphere.current
  Row(
    modifier = modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Text(
      text = title,
      style = MaterialTheme.typography.titleLarge,
      color = MaterialTheme.colorScheme.onBackground,
    )
    if (count > 0) {
      Box(
        modifier = Modifier
          .clip(RoundedCornerShape(999.dp))
          .background(atmosphere.accentSoft)
          .padding(horizontal = 9.dp, vertical = 3.dp),
      ) {
        Text(
          text = count.toString(),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
        )
      }
    }
  }
}

@Composable
private fun EmptyNotificationsCard(
  icon: ImageVector,
  title: String,
  subtitle: String,
) {
  val atmosphere = LocalFinanceAtmosphere.current
  FinanceCard(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(32.dp),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      IconDisc(
        icon = icon,
        tint = atmosphere.iconTint,
        container = atmosphere.iconDisc,
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun PendingApprovalCard(
  item: PendingNotification,
  categoryName: String,
  categoryIconKey: String,
  onApprove: () -> Unit,
  onEdit: () -> Unit,
  onReject: () -> Unit,
) {
  val atmosphere = LocalFinanceAtmosphere.current
  val isIncome = item.detectedType == TransactionType.INCOME
  val amountColor = if (isIncome) atmosphere.success else atmosphere.danger
  val amountText = (if (isIncome) "+ " else "- ") +
    CurrencyFormatter.formatCents(item.detectedAmountCents)

  FinanceCard(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("notif_pending_card_${item.id}"),
    shape = RoundedCornerShape(32.dp),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        IconDisc(
          icon = categoryIconFor(categoryIconKey),
          tint = if (isIncome) atmosphere.success else atmosphere.iconTint,
          container = if (isIncome) atmosphere.successContainer else atmosphere.iconDisc,
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = item.title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "${item.appDisplayName} • $categoryName • ${DateUtils.formatDateTime(item.receivedAtMillis)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Text(
          text = amountText,
          style = MaterialTheme.typography.titleMedium,
          color = amountColor,
          maxLines = 1,
        )
      }

      if (item.snippet.isNotBlank() && item.snippet != item.title) {
        Text(
          text = item.snippet,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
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
          icon = Icons.Rounded.Check,
          onClick = onApprove,
          modifier = Modifier
            .weight(1f)
            .testTag("notif_approve_${item.id}"),
        )
        FinanceTonalButton(
          text = "Editar",
          icon = Icons.Rounded.Edit,
          onClick = onEdit,
          modifier = Modifier.testTag("notif_edit_${item.id}"),
        )
        FinanceTonalButton(
          text = "Rejeitar",
          icon = Icons.Rounded.Close,
          onClick = onReject,
          containerColor = atmosphere.dangerContainer,
          contentColor = atmosphere.danger,
          modifier = Modifier.testTag("notif_reject_${item.id}"),
        )
      }
    }
  }
}

private data class AppAlert(
  val key: String,
  val icon: ImageVector,
  val isDanger: Boolean,
  val title: String,
  val subtitle: String,
)

/**
 * Mensagens do app a partir dos dados reais: orçamentos perto/acima do
 * limite e vencimentos em aberto (atrasados, de hoje ou próximos).
 */
private fun buildAppAlerts(state: FinanceUiState): List<AppAlert> {
  val alerts = mutableListOf<AppAlert>()

  state.budgetAlerts.forEach { alert ->
    val percent = (alert.ratio * 100f).roundToInt()
    val over = alert.ratio >= 1f
    alerts += AppAlert(
      key = "budget_${alert.category.id}",
      icon = Icons.Rounded.WarningAmber,
      isDanger = over,
      title = if (over) {
        "Orçamento de ${alert.category.name} estourado"
      } else {
        "Orçamento de ${alert.category.name} perto do limite"
      },
      subtitle = "$percent% usado • ${CurrencyFormatter.formatCents(alert.spentCents)} " +
        "de ${CurrencyFormatter.formatCents(alert.budgetCents)} neste mês",
    )
  }

  val todayStart = DateUtils.startOfTodayMillis()
  state.upcomingDueTransactions
    .filter { it.dueDateMillis != null }
    .sortedBy { it.dueDateMillis }
    .take(5)
    .forEach { tx ->
      val due = tx.dueDateMillis ?: return@forEach
      val daysUntilDue = ((due - todayStart) / 86_400_000L).toInt()
      val overdue = daysUntilDue < 0
      val title = when {
        overdue -> "Vencimento atrasado: ${tx.title}"
        daysUntilDue == 0 -> "Vence hoje: ${tx.title}"
        daysUntilDue == 1 -> "Vence amanhã: ${tx.title}"
        else -> "Vence em breve: ${tx.title}"
      }
      alerts += AppAlert(
        key = "due_${tx.id}",
        icon = Icons.Rounded.Schedule,
        isDanger = overdue,
        title = title,
        subtitle = "${CurrencyFormatter.formatCents(tx.amountCents)} • " +
          "vence em ${DateUtils.formatDayMonth(due)}",
      )
    }

  return alerts
}

@Composable
private fun AppAlertsCard(alerts: List<AppAlert>) {
  val atmosphere = LocalFinanceAtmosphere.current
  FinanceCard(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(32.dp),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
    ) {
      alerts.forEachIndexed { index, alert ->
        if (index > 0) {
          HorizontalDivider(thickness = 0.75.dp, color = atmosphere.divider)
        }
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
            .testTag("notif_alert_${alert.key}"),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          IconDisc(
            icon = alert.icon,
            tint = if (alert.isDanger) atmosphere.danger else atmosphere.warning,
            container = if (alert.isDanger) atmosphere.dangerContainer else atmosphere.warningContainer,
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = alert.title,
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = alert.subtitle,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun SystemNoticesCard(notices: List<SystemNotice>) {
  val atmosphere = LocalFinanceAtmosphere.current
  FinanceCard(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("notifications_system_notices_card"),
    shape = RoundedCornerShape(32.dp),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
    ) {
      notices.forEachIndexed { index, notice ->
        if (index > 0) {
          HorizontalDivider(thickness = 0.75.dp, color = atmosphere.divider)
        }
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
            .testTag("notif_system_${notice.id}"),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          IconDisc(
            icon = Icons.Rounded.Campaign,
            tint = MaterialTheme.colorScheme.primary,
            container = atmosphere.accentSoft,
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Aviso do FinanceUp",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = notice.title,
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = notice.message,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (notice.dateMillis > 0L) {
              Text(
                text = DateUtils.formatShortDate(notice.dateMillis),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun IconDisc(
  icon: ImageVector,
  tint: Color,
  container: Color,
) {
  Box(
    modifier = Modifier
      .size(44.dp)
      .clip(CircleShape)
      .background(container),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = tint,
      modifier = Modifier.size(21.dp),
    )
  }
}
