package com.leancelot.financeup.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import com.leancelot.financeup.ui.theme.LocalSunsetAtmosphere

data class TopLevelDestination<T : Any>(
  val route: T,
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
  val showPendingBadge: Boolean = false,
)

private val GentleGlideEasing = CubicBezierEasing(0.25f, 0.72f, 0.22f, 1.0f)

@Composable
fun FinanceNowBar(
  destinations: List<TopLevelDestination<out Any>>,
  currentDestination: NavDestination?,
  pendingCount: Int,
  onNavigate: (Any) -> Unit,
  modifier: Modifier = Modifier,
) {
  val atmosphere = LocalSunsetAtmosphere.current
  val primaryColor = MaterialTheme.colorScheme.primary
  val barShape = RoundedCornerShape(14.dp)

  val glassTop = if (atmosphere.isDark) {
    lerp(Color(0xA42B273A), primaryColor.copy(alpha = 0.62f), 0.14f)
  } else {
    lerp(Color(0x9CFFFFFF), primaryColor.copy(alpha = 0.52f), 0.12f)
  }
  val glassBottom = if (atmosphere.isDark) {
    lerp(Color(0x90231F30), atmosphere.orbAccent.copy(alpha = 0.56f), 0.14f)
  } else {
    lerp(Color(0x7AFFFFFF), atmosphere.orbAccent.copy(alpha = 0.46f), 0.16f)
  }
  val glassBorder = Brush.verticalGradient(
    colors = listOf(
      if (atmosphere.isDark) Color.White.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.80f),
      primaryColor.copy(alpha = if (atmosphere.isDark) 0.30f else 0.26f),
    ),
  )

  Box(
    modifier = modifier
      .fillMaxWidth()
      .navigationBarsPadding()
      .padding(horizontal = 16.dp, vertical = 8.dp),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier = Modifier
        .widthIn(max = 460.dp)
        .height(IntrinsicSize.Min),
      contentAlignment = Alignment.Center,
    ) {
      // Halo suave com blur leve sob o vidro translúcido da Now Bar
      Box(
        modifier = Modifier
          .matchParentSize()
          .padding(horizontal = 10.dp, vertical = 3.dp)
          .blur(radius = 14.dp, edgeTreatment = BlurredEdgeTreatment.Unbounded)
          .clip(barShape)
          .background(
            Brush.horizontalGradient(
              colors = listOf(
                primaryColor.copy(alpha = if (atmosphere.isDark) 0.24f else 0.18f),
                atmosphere.orbAccent.copy(alpha = if (atmosphere.isDark) 0.20f else 0.16f),
                atmosphere.orbDuskRose.copy(alpha = if (atmosphere.isDark) 0.18f else 0.14f),
              ),
            ),
          ),
      )

      Surface(
        shape = barShape,
        color = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, glassBorder),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(glassTop, glassBottom)))
            .padding(horizontal = 6.dp, vertical = 6.dp),
          horizontalArrangement = Arrangement.SpaceEvenly,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          destinations.forEach { dest ->
            val selected = currentDestination?.hasRoute(dest.route::class) == true
            val label = stringResource(dest.labelRes)
            val interactionSource = remember { MutableInteractionSource() }
            val isPressed by interactionSource.collectIsPressedAsState()

            val pillBg by animateColorAsState(
              targetValue = if (selected) {
                primaryColor.copy(alpha = if (atmosphere.isDark) 0.90f else 0.92f)
              } else {
                Color.Transparent
              },
              animationSpec = tween(durationMillis = 340, easing = GentleGlideEasing),
              label = "nowBarPillBg",
            )
            val pillBorder by animateColorAsState(
              targetValue = if (selected) {
                MaterialTheme.colorScheme.onPrimary.copy(alpha = if (atmosphere.isDark) 0.16f else 0.22f)
              } else {
                Color.Transparent
              },
              animationSpec = tween(durationMillis = 320, easing = GentleGlideEasing),
              label = "nowBarPillBorder",
            )
            val contentTint by animateColorAsState(
              targetValue = if (selected) {
                MaterialTheme.colorScheme.onPrimary
              } else {
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
              },
              animationSpec = tween(durationMillis = 300, easing = GentleGlideEasing),
              label = "nowBarTint",
            )
            val iconScale by animateFloatAsState(
              targetValue = when {
                isPressed -> 0.90f
                selected -> 1.08f
                else -> 1.0f
              },
              animationSpec = spring(dampingRatio = 0.76f, stiffness = 280f),
              label = "nowBarIconScale",
            )
            val pressScale by animateFloatAsState(
              targetValue = if (isPressed) 0.95f else 1.0f,
              animationSpec = spring(dampingRatio = 0.76f, stiffness = 320f),
              label = "nowBarPressScale",
            )
            val horizontalPad by animateDpAsState(
              targetValue = if (selected) 15.dp else 11.dp,
              animationSpec = spring(dampingRatio = 0.82f, stiffness = 260f),
              label = "nowBarPad",
            )

            val pillShape = RoundedCornerShape(10.dp)

            Box(
              modifier = Modifier
                .scale(pressScale)
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .clip(pillShape)
                .background(pillBg, pillShape)
                .border(0.75.dp, pillBorder, pillShape)
                .clickable(
                  interactionSource = interactionSource,
                  indication = ripple(bounded = true),
                  onClick = { onNavigate(dest.route) },
                )
                .padding(horizontal = horizontalPad, vertical = 10.dp)
                .testTag(dest.testTag),
              contentAlignment = Alignment.Center,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
              ) {
                val iconModifier = Modifier
                  .size(21.dp)
                  .scale(iconScale)
                if (dest.showPendingBadge && pendingCount > 0) {
                  BadgedBox(
                    badge = {
                      Badge(
                        containerColor = MaterialTheme.colorScheme.tertiary,
                        contentColor = MaterialTheme.colorScheme.onTertiary,
                      ) {
                        Text("$pendingCount")
                      }
                    },
                  ) {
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
                  enter = fadeIn(tween(durationMillis = 320, delayMillis = 45, easing = FastOutSlowInEasing)) +
                    expandHorizontally(
                      animationSpec = spring(dampingRatio = 0.84f, stiffness = 250f),
                      expandFrom = Alignment.Start,
                    ),
                  exit = fadeOut(tween(durationMillis = 200, easing = GentleGlideEasing)) +
                    shrinkHorizontally(
                      animationSpec = spring(dampingRatio = 0.88f, stiffness = 310f),
                      shrinkTowards = Alignment.Start,
                    ),
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Spacer(Modifier.width(7.dp))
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
}
