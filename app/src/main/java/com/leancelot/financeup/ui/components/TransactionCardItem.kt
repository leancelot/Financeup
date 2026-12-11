package com.leancelot.financeup.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.leancelot.financeup.core.model.Category
import com.leancelot.financeup.core.model.CreditCard
import com.leancelot.financeup.core.model.RecurrenceType
import com.leancelot.financeup.core.model.Transaction
import com.leancelot.financeup.core.model.TransactionSource
import com.leancelot.financeup.core.model.TransactionType
import com.leancelot.financeup.core.model.WalletAccount
import com.leancelot.financeup.core.util.CurrencyFormatter
import com.leancelot.financeup.core.util.DateUtils
import com.leancelot.financeup.ui.theme.LocalSunsetAtmosphere

@Composable
fun TransactionCardItem(
  tx: Transaction,
  category: Category?,
  account: WalletAccount?,
  card: CreditCard?,
  todayStartMillis: Long,
  onEdit: () -> Unit,
  onTogglePaid: () -> Unit,
  onDelete: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val atmosphere = LocalSunsetAtmosphere.current
  val interactionSource = remember { MutableInteractionSource() }
  val pressed by interactionSource.collectIsPressedAsState()
  val cardScale by animateFloatAsState(
    targetValue = if (pressed) 0.985f else 1f,
    animationSpec = spring(dampingRatio = 0.78f, stiffness = 360f),
    label = "tx_card_scale",
  )
  val paidScale by animateFloatAsState(
    targetValue = if (tx.isPaid) 1.08f else 1f,
    animationSpec = spring(dampingRatio = 0.65f, stiffness = 320f),
    label = "tx_paid_scale",
  )
  val paidTint by animateColorAsState(
    targetValue = if (tx.isPaid) atmosphere.success else MaterialTheme.colorScheme.onSurfaceVariant,
    animationSpec = tween(durationMillis = 300),
    label = "tx_paid_tint",
  )

  val isOverdue = tx.type == TransactionType.EXPENSE &&
    tx.dueDateMillis != null &&
    !tx.isPaid &&
    tx.dueDateMillis < todayStartMillis
  val isIncome = tx.type == TransactionType.INCOME

  PastelCard(
    shape = RoundedCornerShape(10.dp),
    modifier = modifier
      .fillMaxWidth()
      .graphicsLayer {
        scaleX = cardScale
        scaleY = cardScale
      }
      .clickable(
        interactionSource = interactionSource,
        indication = androidx.compose.material3.ripple(),
        onClick = onEdit,
      )
      .testTag("transaction_card_${tx.id}"),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Box(
          modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(category?.colorHex ?: 0xFFA8DFD0).copy(alpha = if (atmosphere.isDark) 0.28f else 0.42f))
            .border(0.75.dp, atmosphere.glassBorderTop, RoundedCornerShape(8.dp)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            categoryIconFor(category?.iconKey ?: "category"),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(19.dp),
          )
        }

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = tx.title,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "${category?.name ?: "Outros"} • ${DateUtils.formatDayMonth(tx.dateMillis)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        Text(
          text = if (isIncome) "+ ${CurrencyFormatter.formatCents(tx.amountCents)}" else CurrencyFormatter.formatCents(tx.amountCents),
          style = MaterialTheme.typography.titleMedium,
          color = if (isIncome) atmosphere.success else MaterialTheme.colorScheme.onSurface,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier
            .weight(1f)
            .horizontalScroll(rememberScrollState()),
        ) {
          if (tx.installmentTotal > 1) {
            StatusPill(
              label = "${tx.installmentIndex}/${tx.installmentTotal}",
              containerColor = MaterialTheme.colorScheme.primaryContainer,
              contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            )
          }
          if (card != null) {
            StatusPill(
              label = card.name,
              icon = Icons.Rounded.CreditCard,
              containerColor = MaterialTheme.colorScheme.secondaryContainer,
              contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            )
          } else if (account != null) {
            StatusPill(
              label = account.name,
              icon = Icons.Rounded.AccountBalanceWallet,
              containerColor = MaterialTheme.colorScheme.surfaceVariant,
              contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          if (tx.source == TransactionSource.NOTIFICATION && !tx.sourceAppName.isNullOrBlank()) {
            StatusPill(
              label = tx.sourceAppName,
              icon = Icons.Rounded.Notifications,
              containerColor = MaterialTheme.colorScheme.secondaryContainer,
              contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            )
          }
          if (tx.recurrence != RecurrenceType.NONE) {
            StatusPill(
              label = tx.recurrence.labelPt,
              icon = Icons.Rounded.Repeat,
              containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
              contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            )
          }
          if (tx.dueDateMillis != null && !tx.isPaid) {
            StatusPill(
              label = if (isOverdue) "Atrasado ${DateUtils.formatDayMonth(tx.dueDateMillis)}"
              else "Vence ${DateUtils.formatDayMonth(tx.dueDateMillis)}",
              icon = Icons.Rounded.Schedule,
              containerColor = if (isOverdue) atmosphere.dangerContainer else atmosphere.warningContainer,
              contentColor = if (isOverdue) atmosphere.danger else atmosphere.warning,
            )
          }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = onTogglePaid,
            modifier = Modifier
              .graphicsLayer {
                scaleX = paidScale
                scaleY = paidScale
              }
              .testTag("toggle_paid_${tx.id}"),
          ) {
            Icon(
              imageVector = if (tx.isPaid) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
              contentDescription = if (tx.isPaid) "Quitado" else "Marcar como quitado",
              tint = paidTint,
            )
          }
          IconButton(
            onClick = onDelete,
            modifier = Modifier.testTag("delete_tx_${tx.id}"),
          ) {
            Icon(
              Icons.Rounded.DeleteOutline,
              contentDescription = "Excluir lançamento",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      if (tx.notes.isNotBlank()) {
        Text(
          text = tx.notes,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}
