package com.leancelot.financeup.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leancelot.financeup.core.model.Category
import com.leancelot.financeup.core.util.CurrencyFormatter
import com.leancelot.financeup.ui.theme.LocalFinanceAtmosphere
import com.leancelot.financeup.ui.theme.financeChartPalette
import kotlin.math.atan2
import kotlin.math.hypot

data class CategorySpendSlice(
  val category: Category,
  val totalCents: Long,
  val share: Float,
)

@Composable
fun CategoryDonutChart(
  slices: List<CategorySpendSlice>,
  selectedCategoryId: Long?,
  onSelectCategory: (Long?) -> Unit,
  modifier: Modifier = Modifier,
  centerSubLabel: String? = null,
  showLegend: Boolean = true,
) {
  val totalCents = slices.sumOf { it.totalCents }
  val progress = remember { Animatable(0f) }

  LaunchedEffect(slices) {
    progress.snapTo(0f)
    progress.animateTo(
      1f,
      animationSpec = tween(760, easing = androidx.compose.animation.core.CubicBezierEasing(0.24f, 0.76f, 0.22f, 1.0f)),
    )
  }

  val atmosphere = LocalFinanceAtmosphere.current
  val palette = financeChartPalette(atmosphere.isDark)
  val selectedSlice = slices.firstOrNull { it.category.id == selectedCategoryId }

  Column(modifier = modifier.fillMaxWidth()) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(248.dp),
      contentAlignment = Alignment.Center,
    ) {
      val surfaceBg = MaterialTheme.colorScheme.surfaceVariant
      Canvas(
        modifier = Modifier
          .size(224.dp)
          .semantics { contentDescription = "Gráfico de distribuição de gastos por categoria" }
          .pointerInput(slices) {
            detectTapGestures { tapOffset ->
              if (slices.isEmpty()) return@detectTapGestures
              val center = Offset(size.width / 2f, size.height / 2f)
              val dx = tapOffset.x - center.x
              val dy = tapOffset.y - center.y
              val dist = hypot(dx, dy)
              val radius = size.width / 2f
              if (dist < radius * 0.45f || dist > radius) {
                onSelectCategory(null)
                return@detectTapGestures
              }
              var angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat() + 90f
              if (angle < 0f) angle += 360f
              var accum = 0f
              for (slice in slices) {
                val sweep = slice.share * 360f
                if (angle >= accum && angle <= accum + sweep) {
                  val nextId = if (selectedCategoryId == slice.category.id) null else slice.category.id
                  onSelectCategory(nextId)
                  break
                }
                accum += sweep
              }
            }
          },
      ) {
        val strokeWidth = 34.dp.toPx()
        val inset = strokeWidth / 2f
        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
        val topLeft = Offset(inset, inset)

        if (slices.isEmpty() || totalCents <= 0L) {
          drawArc(
            color = surfaceBg,
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth),
          )
        } else {
          var startAngle = -90f
          val gap = if (slices.size > 1) 3.5f else 0f
          slices.forEachIndexed { index, slice ->
            val fullSweep = (slice.share * 360f - gap).coerceAtLeast(1f)
            val animatedSweep = fullSweep * progress.value
            val isHighlighted = selectedCategoryId == null || selectedCategoryId == slice.category.id
            val baseColor = palette[index % palette.size]
            val drawColor = if (isHighlighted) baseColor else baseColor.copy(alpha = 0.28f)
            val width = if (selectedCategoryId == slice.category.id) strokeWidth + 5.dp.toPx() else strokeWidth

            drawArc(
              color = drawColor,
              startAngle = startAngle,
              sweepAngle = animatedSweep,
              useCenter = false,
              topLeft = topLeft,
              size = arcSize,
              style = Stroke(width = width, cap = StrokeCap.Round),
            )
            startAngle += slice.share * 360f
          }
        }
      }

      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
          text = (selectedSlice?.category?.name ?: "Saídas no mês").uppercase(),
          style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = CurrencyFormatter.formatCents(selectedSlice?.totalCents ?: totalCents),
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
        )
        if (selectedSlice != null) {
          Text(
            text = "${(selectedSlice.share * 100).toInt()}% do mês",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
          )
        } else if (centerSubLabel != null) {
          Text(
            text = centerSubLabel,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    if (showLegend && slices.isNotEmpty()) {
      Spacer(Modifier.height(12.dp))
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        slices.forEachIndexed { index, slice ->
          val selected = selectedCategoryId == slice.category.id
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(8.dp))
              .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer
                else Color.Transparent,
              )
              .clickable {
                onSelectCategory(if (selected) null else slice.category.id)
              }
              .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier = Modifier
                .size(11.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(palette[index % palette.size]),
            )
            Spacer(Modifier.width(10.dp))
            Text(
              text = slice.category.name,
              style = MaterialTheme.typography.bodyMedium,
              modifier = Modifier.weight(1f),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "${(slice.share * 100).toInt()}%",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.width(10.dp))
            Text(
              text = CurrencyFormatter.formatCents(slice.totalCents),
              style = MaterialTheme.typography.labelLarge,
            )
          }
        }
      }
    }
  }
}

@Composable
fun DailySpendingBarChart(
  dailyTotalsCents: List<Pair<Int, Long>>, // (dayOfMonth, cents)
  modifier: Modifier = Modifier,
) {
  val maxCents = (dailyTotalsCents.maxOfOrNull { it.second } ?: 0L).coerceAtLeast(1L)
  val progress = remember { Animatable(0f) }

  LaunchedEffect(dailyTotalsCents) {
    progress.snapTo(0f)
    progress.animateTo(
      1f,
      animationSpec = tween(760, easing = androidx.compose.animation.core.CubicBezierEasing(0.24f, 0.76f, 0.22f, 1.0f)),
    )
  }

  val atmosphere = LocalFinanceAtmosphere.current
  val peakColor = MaterialTheme.colorScheme.primary
  val barColor = atmosphere.chartBar
  val baselineColor = MaterialTheme.colorScheme.outline
  val peakDay = dailyTotalsCents.maxByOrNull { it.second }

  Column(modifier = modifier.fillMaxWidth()) {
    if (peakDay != null && peakDay.second > 0L) {
      Box(
        modifier = Modifier
          .clip(RoundedCornerShape(50))
          .background(MaterialTheme.colorScheme.primary)
          .padding(horizontal = 12.dp, vertical = 5.dp),
      ) {
        Text(
          text = "Pico no dia ${peakDay.first}: ${CurrencyFormatter.formatCents(peakDay.second)}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onPrimary,
        )
      }
      Spacer(Modifier.height(10.dp))
    }
    Canvas(
      modifier = Modifier
        .fillMaxWidth()
        .height(120.dp)
        .semantics { contentDescription = "Gráfico de barras de gastos diários do mês" },
    ) {
      if (dailyTotalsCents.isEmpty()) return@Canvas
      val count = dailyTotalsCents.size
      val slotWidth = size.width / count.toFloat()
      val barWidth = (slotWidth * 0.56f).coerceIn(4.dp.toPx(), 16.dp.toPx())
      val chartHeight = size.height - 8.dp.toPx()

      drawLine(
        color = baselineColor,
        start = Offset(0f, chartHeight),
        end = Offset(size.width, chartHeight),
        strokeWidth = 1.dp.toPx(),
      )

      dailyTotalsCents.forEachIndexed { index, (day, cents) ->
        val left = index * slotWidth + (slotWidth - barWidth) / 2f
        val ratio = (cents.toFloat() / maxCents.toFloat()).coerceIn(0f, 1f)
        val barHeight = (chartHeight * ratio * progress.value).coerceAtLeast(
          if (cents > 0L) 6.dp.toPx() else 2.dp.toPx(),
        )
        val top = chartHeight - barHeight
        val isPeak = peakDay != null && day == peakDay.first && cents > 0L

        drawRoundRect(
          color = if (isPeak) peakColor else barColor,
          topLeft = Offset(left, top),
          size = Size(barWidth, barHeight),
          cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
        )
      }
    }
    Spacer(Modifier.height(6.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text("Dia 1", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Text("Dia 15", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Text(
        "Dia ${dailyTotalsCents.lastOrNull()?.first ?: 30}",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

/**
 * Barras da semana (Seg–Dom) como na referência: barras arredondadas
 * azul-acinzentadas, dia de pico em marinho com chip acima da barra.
 */
@Composable
fun WeeklySpendingBarChart(
  weeklyTotals: List<Pair<String, Long>>,
  modifier: Modifier = Modifier,
) {
  val atmosphere = LocalFinanceAtmosphere.current
  val maxCents = weeklyTotals.maxOfOrNull { it.second }?.coerceAtLeast(1L) ?: 1L
  val peakIndex = weeklyTotals.indices.maxByOrNull { weeklyTotals[it].second } ?: 0
  val peak = weeklyTotals.getOrNull(peakIndex)
  val progress = remember(weeklyTotals) { Animatable(0f) }

  LaunchedEffect(weeklyTotals) {
    progress.snapTo(0f)
    progress.animateTo(
      1f,
      animationSpec = tween(680, easing = FastOutSlowInEasing),
    )
  }

  Column(modifier = modifier.fillMaxWidth()) {
    BoxWithConstraints(
      modifier = Modifier
        .fillMaxWidth()
        .height(178.dp),
    ) {
      val columnWidth = maxWidth / weeklyTotals.size.coerceAtLeast(1)
      if (peak != null && peak.second > 0L) {
        val chipWidth = 150.dp
        val peakCenter = columnWidth * peakIndex + columnWidth / 2
        val chipX = (peakCenter - chipWidth / 2).coerceIn(0.dp, (maxWidth - chipWidth).coerceAtLeast(0.dp))
        Box(
          modifier = Modifier
            .offset(x = chipX, y = 0.dp)
            .width(chipWidth),
          contentAlignment = Alignment.Center,
        ) {
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(999.dp))
              .background(MaterialTheme.colorScheme.primary)
              .padding(horizontal = 12.dp, vertical = 6.dp),
          ) {
            Text(
              text = "Pico ${peak.first}: ${CurrencyFormatter.formatCents(peak.second)}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onPrimary,
              maxLines = 1,
            )
          }
        }
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .height(140.dp)
          .align(Alignment.BottomCenter),
        verticalAlignment = Alignment.Bottom,
      ) {
        weeklyTotals.forEachIndexed { index, day ->
          val fraction = (day.second.toFloat() / maxCents.toFloat()).coerceIn(0f, 1f)
          val barHeight = (18 + 112 * fraction * progress.value).dp
          Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Bottom,
          ) {
            Box(
              modifier = Modifier
                .width(30.dp)
                .height(barHeight)
                .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp, bottomStart = 8.dp, bottomEnd = 8.dp))
                .background(
                  if (index == peakIndex && day.second > 0L) {
                    MaterialTheme.colorScheme.primary
                  } else {
                    atmosphere.chartBar
                  },
                ),
            )
          }
        }
      }
    }

    Spacer(Modifier.height(8.dp))
    Row(modifier = Modifier.fillMaxWidth()) {
      weeklyTotals.forEachIndexed { index, day ->
        Text(
          text = day.first,
          style = MaterialTheme.typography.labelMedium,
          color = if (index == peakIndex && day.second > 0L) {
            MaterialTheme.colorScheme.primary
          } else {
            MaterialTheme.colorScheme.onSurfaceVariant
          },
          modifier = Modifier.weight(1f),
          textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
      }
    }
  }
}

@Composable
fun CashflowComparisonBar(
  incomeCents: Long,
  expenseCents: Long,
  netCents: Long,
  modifier: Modifier = Modifier,
) {
  val maxCents = maxOf(incomeCents, expenseCents, 1L)
  val progress = remember { Animatable(0f) }

  LaunchedEffect(incomeCents, expenseCents) {
    progress.snapTo(0f)
    progress.animateTo(
      1f,
      animationSpec = tween(720, easing = androidx.compose.animation.core.CubicBezierEasing(0.24f, 0.76f, 0.22f, 1.0f)),
    )
  }

  val atmosphere = LocalFinanceAtmosphere.current
  val incomeRatio = (incomeCents.toFloat() / maxCents.toFloat()).coerceIn(0f, 1f) * progress.value
  val expenseRatio = (expenseCents.toFloat() / maxCents.toFloat()).coerceIn(0f, 1f) * progress.value
  val trackColor = MaterialTheme.colorScheme.surfaceVariant
  val incomeColor = atmosphere.success
  val expenseColor = atmosphere.danger

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("Receitas", style = MaterialTheme.typography.labelMedium)
        Text(CurrencyFormatter.formatCents(incomeCents), style = MaterialTheme.typography.labelLarge, color = incomeColor)
      }
      Canvas(
        modifier = Modifier
          .fillMaxWidth()
          .height(10.dp)
          .semantics { contentDescription = "Barra comparativa de receitas do mês" },
      ) {
        drawRoundRect(color = trackColor, cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()))
        if (incomeCents > 0L) {
          drawRoundRect(
            color = incomeColor,
            size = Size(size.width * incomeRatio.coerceAtLeast(0.03f), size.height),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
          )
        }
      }
    }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("Despesas", style = MaterialTheme.typography.labelMedium)
        Text(CurrencyFormatter.formatCents(expenseCents), style = MaterialTheme.typography.labelLarge, color = expenseColor)
      }
      Canvas(
        modifier = Modifier
          .fillMaxWidth()
          .height(10.dp)
          .semantics { contentDescription = "Barra comparativa de despesas do mês" },
      ) {
        drawRoundRect(color = trackColor, cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()))
        if (expenseCents > 0L) {
          drawRoundRect(
            color = expenseColor,
            size = Size(size.width * expenseRatio.coerceAtLeast(0.03f), size.height),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
          )
        }
      }
    }

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(8.dp))
        .background(MaterialTheme.colorScheme.surfaceVariant)
        .padding(horizontal = 12.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text("Saldo líquido mensal", style = MaterialTheme.typography.labelMedium)
      Text(
        text = CurrencyFormatter.formatCents(netCents),
        style = MaterialTheme.typography.titleSmall,
        color = if (netCents >= 0L) incomeColor else expenseColor,
      )
    }
  }
}
