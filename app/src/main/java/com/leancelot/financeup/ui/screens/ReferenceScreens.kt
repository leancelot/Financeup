package com.leancelot.financeup.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.NorthEast
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.leancelot.financeup.core.util.CurrencyFormatter
import com.leancelot.financeup.core.util.DateUtils
import com.leancelot.financeup.ui.FinanceUiState
import com.leancelot.financeup.ui.components.CategoryDonutChart
import com.leancelot.financeup.ui.components.FinanceCard
import com.leancelot.financeup.ui.components.FinanceEmptyState
import com.leancelot.financeup.ui.components.FinancePrimaryButton
import com.leancelot.financeup.ui.components.ReferenceHeader
import com.leancelot.financeup.ui.components.categoryIconFor
import com.leancelot.financeup.ui.theme.LocalFinanceAtmosphere
import com.leancelot.financeup.ui.theme.financeChartPalette

private fun referencePadding(bottom: Dp) =
  PaddingValues(start = 20.dp, top = 20.dp, end = 20.dp, bottom = bottom)

@Composable
private fun MonthPill(
  state: FinanceUiState,
  onShiftMonth: (Int) -> Unit,
  testTagPrefix: String,
) {
  val monthLabel = DateUtils.formatMonthYear(state.selectedYear, state.selectedMonth)
    .replaceFirstChar { it.uppercase() }
  Row(
    modifier = Modifier
      .clip(RoundedCornerShape(999.dp))
      .background(MaterialTheme.colorScheme.surfaceVariant)
      .padding(horizontal = 4.dp, vertical = 2.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    IconButton(
      onClick = { onShiftMonth(-1) },
      modifier = Modifier
        .size(32.dp)
        .testTag("${testTagPrefix}_prev_month_button"),
    ) {
      Icon(
        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
        contentDescription = "Mês anterior",
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(19.dp),
      )
    }
    Text(
      text = monthLabel,
      style = MaterialTheme.typography.labelLarge,
      color = MaterialTheme.colorScheme.onSurface,
      maxLines = 1,
    )
    IconButton(
      onClick = { onShiftMonth(1) },
      modifier = Modifier
        .size(32.dp)
        .testTag("${testTagPrefix}_next_month_button"),
    ) {
      Icon(
        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
        contentDescription = "Próximo mês",
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(19.dp),
      )
    }
  }
}

@Composable
private fun PercentPill(percent: Int) {
  Box(
    modifier = Modifier
      .clip(RoundedCornerShape(999.dp))
      .background(MaterialTheme.colorScheme.surfaceVariant)
      .padding(horizontal = 10.dp, vertical = 5.dp),
  ) {
    Text(
      text = "$percent%",
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.primary,
    )
  }
}

@Composable
private fun NavyProgressBar(fraction: Float) {
  LinearProgressIndicator(
    progress = { fraction.coerceIn(0f, 1f) },
    color = MaterialTheme.colorScheme.primary,
    trackColor = MaterialTheme.colorScheme.surfaceVariant,
    modifier = Modifier
      .fillMaxWidth()
      .height(6.dp)
      .clip(RoundedCornerShape(999.dp)),
  )
}

/**
 * Tela 2 da referência: análise mensal com rosca grossa multicolorida,
 * média diária e maiores gastos reais do mês.
 */
@Composable
fun AnalyticsScreen(
  state: FinanceUiState,
  onShiftMonth: (Int) -> Unit,
  onSelectChartCategory: (Long?) -> Unit,
  onOpenApprovalQueue: () -> Unit,
  onOpenHistoryCategory: (Long?) -> Unit,
  contentBottomPadding: Dp = 110.dp,
  modifier: Modifier = Modifier,
) {
  val atmosphere = LocalFinanceAtmosphere.current
  val palette = financeChartPalette(atmosphere.isDark)
  val monthLabel = DateUtils.formatMonthYear(state.selectedYear, state.selectedMonth)
    .replaceFirstChar { it.uppercase() }
  val daysInMonth = DateUtils.daysInMonth(state.selectedYear, state.selectedMonth).coerceAtLeast(1)
  val dailyAverage = state.monthExpenseCents / daysInMonth

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = referencePadding(contentBottomPadding),
    verticalArrangement = Arrangement.spacedBy(22.dp),
  ) {
    item {
      ReferenceHeader(
        title = "Carteira",
        pendingCount = state.pendingCount,
        onOpenApprovalQueue = onOpenApprovalQueue,
      )
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Visão mensal",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = "Análise de gastos",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
          )
        }
        MonthPill(state = state, onShiftMonth = onShiftMonth, testTagPrefix = "analytics")
      }
    }

    item {
      FinanceCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(32.dp),
      ) {
        Column(
          modifier = Modifier.padding(horizontal = 22.dp, vertical = 20.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(horizontal = 12.dp, vertical = 7.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
              Icon(
                imageVector = Icons.Outlined.PieChart,
                contentDescription = null,
                tint = atmosphere.iconTint,
                modifier = Modifier.size(17.dp),
              )
              Text(
                text = "Total de saídas",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Box(
              modifier = Modifier
                .size(42.dp)
                .shadow(
                  elevation = 12.dp,
                  shape = CircleShape,
                  clip = false,
                  ambientColor = atmosphere.softShadow.copy(alpha = if (atmosphere.isDark) 0.20f else 0.05f),
                  spotColor = atmosphere.softShadow.copy(alpha = if (atmosphere.isDark) 0.24f else 0.08f),
                )
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
                .clickable { onOpenHistoryCategory(state.selectedChartCategoryId) }
                .testTag("analytics_open_history_button"),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Outlined.NorthEast,
                contentDescription = "Ver lançamentos do mês",
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(20.dp),
              )
            }
          }

          CategoryDonutChart(
            slices = state.categorySlices,
            selectedCategoryId = state.selectedChartCategoryId,
            onSelectCategory = onSelectChartCategory,
            centerSubLabel = monthLabel,
            showLegend = false,
          )

          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(999.dp))
              .background(atmosphere.accentSoft)
              .padding(horizontal = 14.dp, vertical = 8.dp),
          ) {
            Text(
              text = "Média diária: ${CurrencyFormatter.formatCents(dailyAverage)}",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.primary,
            )
          }

          if (state.categorySlices.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            LazyRow(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              itemsIndexed(state.categorySlices, key = { _, slice -> slice.category.id }) { index, slice ->
                val selected = state.selectedChartCategoryId == slice.category.id
                Row(
                  modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                      if (selected) MaterialTheme.colorScheme.primaryContainer
                      else MaterialTheme.colorScheme.surfaceVariant,
                    )
                    .clickable {
                      onSelectChartCategory(if (selected) null else slice.category.id)
                    }
                    .padding(horizontal = 11.dp, vertical = 7.dp)
                    .testTag("analytics_category_${slice.category.id}"),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                  Box(
                    modifier = Modifier
                      .size(9.dp)
                      .clip(CircleShape)
                      .background(palette[index % palette.size]),
                  )
                  Text(
                    text = "${slice.category.name} • ${(slice.share * 100).toInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                  )
                }
              }
            }
          }
        }
      }
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Maiores gastos",
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onBackground,
          modifier = Modifier.weight(1f),
        )
        Text(
          text = "Ver tudo",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
          modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable { onOpenHistoryCategory(null) }
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag("analytics_view_all_button"),
        )
      }
    }

    if (state.topMerchants.isEmpty()) {
      item {
        FinanceEmptyState(
          title = "Sem gastos em $monthLabel",
          subtitle = "Quando você lançar despesas, os maiores gastos aparecem aqui.",
          showIllustration = false,
        )
      }
    } else {
      item {
        FinanceCard(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(32.dp),
        ) {
          Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
            state.topMerchants.forEachIndexed { index, merchant ->
              val category = state.categories.firstOrNull { it.id == merchant.categoryId }
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(16.dp))
                  .clickable { onOpenHistoryCategory(merchant.categoryId) }
                  .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
              ) {
                Box(
                  modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(atmosphere.accentSoft),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = categoryIconFor(category?.iconKey ?: ""),
                    contentDescription = null,
                    tint = atmosphere.iconTint,
                    modifier = Modifier.size(21.dp),
                  )
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = merchant.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = "${merchant.count} lançamento(s) • ${merchant.categoryName}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                Text(
                  text = CurrencyFormatter.formatCents(merchant.totalCents),
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
              if (index < state.topMerchants.lastIndex) {
                HorizontalDivider(thickness = 0.75.dp, color = atmosphere.divider)
              }
            }
          }
        }
      }
    }
  }
}

/**
 * Tela 3 da referência: total guardado em metas e cartões de meta com
 * pílula de porcentagem, barra marinha e ação de aporte.
 */
@Composable
fun GoalsScreen(
  state: FinanceUiState,
  onOpenApprovalQueue: () -> Unit,
  onAddGoal: () -> Unit,
  onContributeGoal: (Long) -> Unit,
  onManageGoals: () -> Unit,
  contentBottomPadding: Dp = 110.dp,
  modifier: Modifier = Modifier,
) {
  val atmosphere = LocalFinanceAtmosphere.current
  var valuesHidden by rememberSaveable { mutableStateOf(false) }
  val totalSaved = state.goals.sumOf { it.savedCents }
  val totalTarget = state.goals.sumOf { it.targetCents }
  val overallPercent = if (totalTarget > 0L) {
    ((totalSaved * 100L) / totalTarget).toInt().coerceIn(0, 100)
  } else {
    0
  }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = referencePadding(contentBottomPadding),
    verticalArrangement = Arrangement.spacedBy(22.dp),
  ) {
    item {
      ReferenceHeader(
        title = "Metas",
        pendingCount = state.pendingCount,
        onOpenApprovalQueue = onOpenApprovalQueue,
      )
    }

    item {
      FinanceCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(32.dp),
      ) {
        Column(
          modifier = Modifier.padding(horizontal = 22.dp, vertical = 20.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(horizontal = 12.dp, vertical = 7.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
              Icon(
                imageVector = Icons.Outlined.Savings,
                contentDescription = null,
                tint = atmosphere.iconTint,
                modifier = Modifier.size(17.dp),
              )
              Text(
                text = "Total guardado em metas",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            IconButton(
              onClick = { valuesHidden = !valuesHidden },
              modifier = Modifier
                .size(40.dp)
                .testTag("goals_toggle_visibility"),
            ) {
              Icon(
                imageVector = if (valuesHidden) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                contentDescription = if (valuesHidden) "Mostrar valores" else "Ocultar valores",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
              )
            }
          }

          Text(
            text = if (valuesHidden) "R$ ••••••" else CurrencyFormatter.formatCents(totalSaved),
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = if (valuesHidden) {
                "Meta geral oculta"
              } else {
                "Meta geral: ${CurrencyFormatter.formatCents(totalTarget)}"
              },
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(atmosphere.accentSoft)
                .padding(horizontal = 11.dp, vertical = 6.dp),
            ) {
              Text(
                text = "$overallPercent% alcançado",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }

          NavyProgressBar(
            fraction = if (totalTarget > 0L) totalSaved.toFloat() / totalTarget.toFloat() else 0f,
          )
        }
      }
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Suas metas",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = "Construa seu futuro, uma meta de cada vez.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 11.dp, vertical = 6.dp),
        ) {
          Text(
            text = "${state.goals.size} ativa(s)",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }
    }

    if (state.goals.isEmpty()) {
      item {
        FinanceEmptyState(
          title = "Nenhuma meta ainda",
          subtitle = "Crie sua primeira meta e acompanhe o progresso aqui.",
          actionLabel = "Nova meta",
          onAction = onAddGoal,
        )
      }
    } else {
      items(state.goals, key = { it.id }) { goal ->
        val percent = if (goal.targetCents > 0L) {
          ((goal.savedCents * 100L) / goal.targetCents).toInt().coerceIn(0, 100)
        } else {
          0
        }
        val remaining = (goal.targetCents - goal.savedCents).coerceAtLeast(0L)
        FinanceCard(
          modifier = Modifier
            .fillMaxWidth()
            .clickable { onManageGoals() },
          shape = RoundedCornerShape(32.dp),
        ) {
          Column(
            modifier = Modifier.padding(horizontal = 22.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              Box(
                modifier = Modifier
                  .size(52.dp)
                  .clip(CircleShape)
                  .background(atmosphere.accentSoft),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Outlined.Flag,
                  contentDescription = null,
                  tint = atmosphere.iconTint,
                  modifier = Modifier.size(22.dp),
                )
              }
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = goal.title,
                  style = MaterialTheme.typography.titleLarge,
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = goal.deadlineMillis?.let { "Prazo: ${DateUtils.formatDayMonth(it)}" }
                    ?: "Reserva financeira",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              PercentPill(percent = percent)
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = if (valuesHidden) {
                  "R$ •••• / R$ ••••"
                } else {
                  "${CurrencyFormatter.formatCents(goal.savedCents)} / ${CurrencyFormatter.formatCents(goal.targetCents)}"
                },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = if (valuesHidden) "Faltam R$ ••••" else "Faltam ${CurrencyFormatter.formatCents(remaining)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }

            NavyProgressBar(
              fraction = if (goal.targetCents > 0L) {
                goal.savedCents.toFloat() / goal.targetCents.toFloat()
              } else {
                0f
              },
            )

            HorizontalDivider(thickness = 0.75.dp, color = atmosphere.divider)

            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Outlined.Savings,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.size(8.dp))
              Text(
                text = "Registrar aporte",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
              )
              Box(
                modifier = Modifier
                  .size(42.dp)
                  .shadow(
                    elevation = 12.dp,
                    shape = CircleShape,
                    clip = false,
                    ambientColor = atmosphere.softShadow.copy(alpha = if (atmosphere.isDark) 0.20f else 0.05f),
                    spotColor = atmosphere.softShadow.copy(alpha = if (atmosphere.isDark) 0.24f else 0.08f),
                  )
                  .clip(CircleShape)
                  .background(MaterialTheme.colorScheme.primary)
                  .clickable { onContributeGoal(goal.id) }
                  .testTag("goal_contribute_${goal.id}"),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Rounded.Add,
                  contentDescription = "Registrar aporte em ${goal.title}",
                  tint = MaterialTheme.colorScheme.onPrimary,
                  modifier = Modifier.size(21.dp),
                )
              }
            }
          }
        }
      }

      item {
        FinancePrimaryButton(
          text = "Nova meta",
          icon = Icons.Rounded.Add,
          onClick = onAddGoal,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("goals_add_button"),
        )
      }
    }
  }
}

/**
 * Cartões no mesmo padrão visual da tela 3: hero de faturas abertas e
 * cartões com uso do limite. Criar, pagar fatura e excluir continuam no
 * fluxo existente, aberto a partir daqui.
 */
@Composable
fun CardsScreen(
  state: FinanceUiState,
  onOpenApprovalQueue: () -> Unit,
  onAddCard: () -> Unit,
  onManageCards: () -> Unit,
  contentBottomPadding: Dp = 110.dp,
  modifier: Modifier = Modifier,
) {
  val atmosphere = LocalFinanceAtmosphere.current
  val totalOpen = state.cardInvoices.sumOf { it.openAmountCents }
  val totalLimit = state.cards.sumOf { it.limitCents }
  val limitPercent = if (totalLimit > 0L) {
    ((totalOpen * 100L) / totalLimit).toInt().coerceIn(0, 100)
  } else {
    0
  }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = referencePadding(contentBottomPadding),
    verticalArrangement = Arrangement.spacedBy(22.dp),
  ) {
    item {
      ReferenceHeader(
        title = "Cartões",
        pendingCount = state.pendingCount,
        onOpenApprovalQueue = onOpenApprovalQueue,
      )
    }

    item {
      FinanceCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(32.dp),
      ) {
        Column(
          modifier = Modifier.padding(horizontal = 22.dp, vertical = 20.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Row(
            modifier = Modifier
              .clip(RoundedCornerShape(999.dp))
              .background(MaterialTheme.colorScheme.surfaceVariant)
              .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
          ) {
            Icon(
              imageVector = Icons.Outlined.CreditCard,
              contentDescription = null,
              tint = atmosphere.iconTint,
              modifier = Modifier.size(17.dp),
            )
            Text(
              text = "Faturas em aberto",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Text(
            text = CurrencyFormatter.formatCents(totalOpen),
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "Limite total: ${CurrencyFormatter.formatCents(totalLimit)}",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(atmosphere.accentSoft)
                .padding(horizontal = 11.dp, vertical = 6.dp),
            ) {
              Text(
                text = "$limitPercent% do limite",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }
          NavyProgressBar(
            fraction = if (totalLimit > 0L) totalOpen.toFloat() / totalLimit.toFloat() else 0f,
          )
        }
      }
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Seus cartões",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = "Acompanhe faturas, limites e vencimentos.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 11.dp, vertical = 6.dp),
        ) {
          Text(
            text = "${state.cards.size} cartão(ões)",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }
    }

    if (state.cardInvoices.isEmpty()) {
      item {
        FinanceEmptyState(
          title = "Nenhum cartão ainda",
          subtitle = "Cadastre um cartão para acompanhar fatura e parcelas.",
          actionLabel = "Novo cartão",
          onAction = onAddCard,
        )
      }
    } else {
      items(state.cardInvoices, key = { it.card.id }) { summary ->
        val card = summary.card
        val percent = if (card.limitCents > 0L) {
          ((summary.openAmountCents * 100L) / card.limitCents).toInt().coerceIn(0, 100)
        } else {
          0
        }
        val available = (card.limitCents - summary.openAmountCents).coerceAtLeast(0L)
        FinanceCard(
          modifier = Modifier
            .fillMaxWidth()
            .clickable { onManageCards() },
          shape = RoundedCornerShape(32.dp),
        ) {
          Column(
            modifier = Modifier.padding(horizontal = 22.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              Box(
                modifier = Modifier
                  .size(52.dp)
                  .clip(CircleShape)
                  .background(atmosphere.accentSoft),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Outlined.CreditCard,
                  contentDescription = null,
                  tint = atmosphere.iconTint,
                  modifier = Modifier.size(22.dp),
                )
              }
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = card.name,
                  style = MaterialTheme.typography.titleLarge,
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = "Fecha dia ${card.closingDay} • vence dia ${card.dueDay}",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              PercentPill(percent = percent)
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "${CurrencyFormatter.formatCents(summary.openAmountCents)} / ${CurrencyFormatter.formatCents(card.limitCents)}",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = "Disponível ${CurrencyFormatter.formatCents(available)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }

            NavyProgressBar(
              fraction = if (card.limitCents > 0L) {
                summary.openAmountCents.toFloat() / card.limitCents.toFloat()
              } else {
                0f
              },
            )

            HorizontalDivider(thickness = 0.75.dp, color = atmosphere.divider)

            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Outlined.CreditCard,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.size(8.dp))
              Text(
                text = if (summary.openAmountCents > 0L) "Pagar fatura e ver itens" else "Fatura quitada",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
              )
              Box(
                modifier = Modifier
                  .size(42.dp)
                  .shadow(
                    elevation = 12.dp,
                    shape = CircleShape,
                    clip = false,
                    ambientColor = atmosphere.softShadow.copy(alpha = if (atmosphere.isDark) 0.20f else 0.05f),
                    spotColor = atmosphere.softShadow.copy(alpha = if (atmosphere.isDark) 0.24f else 0.08f),
                  )
                  .clip(CircleShape)
                  .background(MaterialTheme.colorScheme.primary)
                  .clickable { onManageCards() }
                  .testTag("card_manage_${card.id}"),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Outlined.NorthEast,
                  contentDescription = "Gerenciar ${card.name}",
                  tint = MaterialTheme.colorScheme.onPrimary,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
          }
        }
      }

      item {
        FinancePrimaryButton(
          text = "Novo cartão",
          icon = Icons.Rounded.Add,
          onClick = onAddCard,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("cards_add_button"),
        )
      }
    }
  }
}

private data class WalletShortcut(
  val label: String,
  val icon: ImageVector,
  val testTag: String,
  val onClick: () -> Unit,
)

/**
 * Bloco de contas da Carteira, exibido acima do histórico: saldos reais,
 * quitado/a pagar do mês e atalhos para análise, metas, orçamentos e contas.
 */
@Composable
fun WalletAccountsStrip(
  state: FinanceUiState,
  onOpenWallets: () -> Unit,
  onOpenAnalytics: () -> Unit,
  onOpenGoals: () -> Unit,
  onOpenBudgets: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val atmosphere = LocalFinanceAtmosphere.current
  val shortcuts = listOf(
    WalletShortcut("Análise", Icons.Outlined.BarChart, "wallet_open_analytics", onOpenAnalytics),
    WalletShortcut("Metas", Icons.Outlined.Savings, "wallet_open_goals", onOpenGoals),
    WalletShortcut("Orçamentos", Icons.Outlined.PieChart, "wallet_open_budgets", onOpenBudgets),
    WalletShortcut("Contas", Icons.Outlined.AccountBalanceWallet, "wallet_open_accounts", onOpenWallets),
  )

  FinanceCard(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(32.dp),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 22.dp, vertical = 20.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Contas",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "Saldo total ${CurrencyFormatter.formatCents(state.totalWalletsBalanceCents)}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Box(
          modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable { onOpenWallets() }
            .testTag("wallet_manage_accounts_button"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Outlined.NorthEast,
            contentDescription = "Gerenciar contas",
            tint = atmosphere.iconTint,
            modifier = Modifier.size(18.dp),
          )
        }
      }

      state.accountsWithBalances.forEach { accountWithBalance ->
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Box(
            modifier = Modifier
              .size(42.dp)
              .clip(CircleShape)
              .background(atmosphere.accentSoft),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = categoryIconFor(accountWithBalance.account.iconKey),
              contentDescription = null,
              tint = atmosphere.iconTint,
              modifier = Modifier.size(20.dp),
            )
          }
          Text(
            text = accountWithBalance.account.name,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          Text(
            text = CurrencyFormatter.formatCents(accountWithBalance.currentBalanceCents),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }

      HorizontalDivider(thickness = 0.75.dp, color = atmosphere.divider)

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column {
          Text(
            text = "Quitado no mês",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = CurrencyFormatter.formatCents(state.monthPaidExpenseCents),
            style = MaterialTheme.typography.titleMedium,
            color = atmosphere.success,
          )
        }
        Column(horizontalAlignment = Alignment.End) {
          Text(
            text = "A pagar no mês",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = CurrencyFormatter.formatCents(state.monthUnpaidCents),
            style = MaterialTheme.typography.titleMedium,
            color = if (state.monthUnpaidCents > 0L) atmosphere.warning else MaterialTheme.colorScheme.onSurface,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        shortcuts.forEach { shortcut ->
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier.size(width = 72.dp, height = 84.dp),
          ) {
            Box(
              modifier = Modifier
                .size(54.dp)
                .shadow(
                  elevation = 12.dp,
                  shape = CircleShape,
                  clip = false,
                  ambientColor = atmosphere.softShadow.copy(alpha = if (atmosphere.isDark) 0.20f else 0.05f),
                  spotColor = atmosphere.softShadow.copy(alpha = if (atmosphere.isDark) 0.24f else 0.08f),
                )
                .clip(CircleShape)
                .background(atmosphere.cardSurface)
                .clickable { shortcut.onClick() }
                .testTag(shortcut.testTag),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = shortcut.icon,
                contentDescription = shortcut.label,
                tint = atmosphere.iconTint,
                modifier = Modifier.size(21.dp),
              )
            }
            Text(
              text = shortcut.label,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
            )
          }
        }
      }
    }
  }
}
