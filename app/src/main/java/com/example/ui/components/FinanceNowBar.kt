package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import com.example.ui.theme.LocalSunsetAtmosphere

data class TopLevelDestination<T : Any>(
  val route: T,
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
  val showPendingBadge: Boolean = false,
)

@Composable
fun FinanceNowBar(
  destinations: List<TopLevelDestination<out Any>>,
  currentDestination: NavDestination?,
  pendingCount: Int,
  onNavigate: (Any) -> Unit,
  modifier: Modifier = Modifier,
) {
  val atmosphere = LocalSunsetAtmosphere.current
  val barShape = RoundedCornerShape(14.dp)

  Box(
    modifier = modifier
      .fillMaxWidth()
      .navigationBarsPadding()
      .padding(horizontal = 20.dp, vertical = 10.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      shape = barShape,
      color = atmosphere.glassElevated,
      contentColor = MaterialTheme.colorScheme.onSurface,
      border = BorderStroke(
        1.dp,
        Brush.verticalGradient(listOf(atmosphere.glassBorderTop, atmosphere.glassBorderBottom)),
      ),
      tonalElevation = 0.dp,
      shadowElevation = 6.dp,
      modifier = Modifier.widthIn(max = 460.dp),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 8.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        destinations.forEach { dest ->
          val selected = currentDestination?.hasRoute(dest.route::class) == true
          val label = stringResource(dest.labelRes)
          val pillBg by animateColorAsState(
            targetValue = if (selected) {
              MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (atmosphere.isDark) 0.90f else 0.88f)
            } else {
              Color.Transparent
            },
            animationSpec = tween(220),
            label = "nowBarPillBg",
          )
          val pillBorder by animateColorAsState(
            targetValue = if (selected) {
              MaterialTheme.colorScheme.primary.copy(alpha = if (atmosphere.isDark) 0.45f else 0.28f)
            } else {
              Color.Transparent
            },
            animationSpec = tween(220),
            label = "nowBarPillBorder",
          )
          val contentTint by animateColorAsState(
            targetValue = if (selected) {
              MaterialTheme.colorScheme.onPrimaryContainer
            } else {
              MaterialTheme.colorScheme.onSurfaceVariant
            },
            animationSpec = tween(200),
            label = "nowBarTint",
          )
          val iconScale by animateFloatAsState(
            targetValue = if (selected) 1.08f else 1.0f,
            animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
            label = "nowBarIconScale",
          )
          val pillShape = RoundedCornerShape(10.dp)
          val interactionSource = remember { MutableInteractionSource() }

          Box(
            modifier = Modifier
              .animateContentSize(
                animationSpec = spring(
                  dampingRatio = 0.80f,
                  stiffness = Spring.StiffnessMediumLow,
                ),
              )
              .defaultMinSize(minWidth = 52.dp, minHeight = 48.dp)
              .clip(pillShape)
              .background(pillBg, pillShape)
              .border(0.75.dp, pillBorder, pillShape)
              .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                onClick = { onNavigate(dest.route) },
              )
              .padding(horizontal = if (selected) 16.dp else 14.dp, vertical = 10.dp)
              .testTag(dest.testTag),
            contentAlignment = Alignment.Center,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center,
            ) {
              val iconModifier = Modifier
                .size(22.dp)
                .scale(iconScale)
              if (dest.showPendingBadge && pendingCount > 0) {
                BadgedBox(badge = { Badge { Text("$pendingCount") } }) {
                  Icon(
                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                    contentDescription = label,
                    tint = contentTint,
                    modifier = iconModifier,
                  )
                }
              } else {
                Icon(
                  imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                  contentDescription = label,
                  tint = contentTint,
                  modifier = iconModifier,
                )
              }

              AnimatedVisibility(
                visible = selected,
                enter = fadeIn(tween(180)) + expandHorizontally(
                  animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
                  expandFrom = Alignment.Start,
                ),
                exit = fadeOut(tween(110)) + shrinkHorizontally(
                  animationSpec = tween(150),
                  shrinkTowards = Alignment.Start,
                ),
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Spacer(Modifier.width(8.dp))
                  Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = contentTint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}
