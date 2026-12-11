package com.leancelot.financeup.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import com.leancelot.financeup.ui.theme.LocalFinanceAtmosphere

data class TopLevelDestination<T : Any>(
  val route: T,
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
  val showPendingBadge: Boolean = false,
)

private val GentleGlideEasing = CubicBezierEasing(0.25f, 0.72f, 0.22f, 1.0f)

/**
 * Barra de navegação da referência: superfície branca flutuante com cantos
 * superiores bem arredondados, sem linha divisória — separada do fundo só
 * por uma sombra larga e difusa. Ícones de linha cinza com rótulo pequeno,
 * item selecionado preenchido em marinho e botão circular marinho de novo
 * lançamento elevado, com sombra macia. No tema escuro, cinza-azulado.
 */
@Composable
fun FinanceNowBar(
  destinations: List<TopLevelDestination<out Any>>,
  currentDestination: NavDestination?,
  pendingCount: Int,
  onNavigate: (Any) -> Unit,
  onAddClick: () -> Unit,
  modifier: Modifier = Modifier,
  selectedRoute: Any? = null,
) {
  val atmosphere = LocalFinanceAtmosphere.current
  // O botão central fica entre o segundo destino e o restante da barra.
  val leadingDestinations = destinations.take(2)
  val trailingDestinations = destinations.drop(2)

  val barShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
  Surface(
    color = atmosphere.cardSurface,
    contentColor = MaterialTheme.colorScheme.onSurface,
    shape = barShape,
    shadowElevation = 0.dp,
    modifier = modifier
      .fillMaxWidth()
      .shadow(
        elevation = 20.dp,
        shape = barShape,
        clip = false,
        ambientColor = atmosphere.softShadow.copy(alpha = if (atmosphere.isDark) 0.22f else 0.05f),
        spotColor = atmosphere.softShadow.copy(alpha = if (atmosphere.isDark) 0.26f else 0.07f),
      ),
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(top = 18.dp, bottom = 4.dp),
      contentAlignment = Alignment.TopCenter,
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 560.dp)
          .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        leadingDestinations.forEach { dest ->
          NowBarItem(
            destination = dest,
            selected = if (selectedRoute != null) {
              dest.route == selectedRoute
            } else {
              currentDestination?.hasRoute(dest.route::class) == true
            },
            pendingCount = pendingCount,
            onNavigate = onNavigate,
            modifier = Modifier.weight(1f),
          )
        }

        CenterAddButton(
          onClick = onAddClick,
          modifier = Modifier
            .weight(1f)
            .offset(y = (-16).dp),
        )

        trailingDestinations.forEach { dest ->
          NowBarItem(
            destination = dest,
            selected = if (selectedRoute != null) {
              dest.route == selectedRoute
            } else {
              currentDestination?.hasRoute(dest.route::class) == true
            },
            pendingCount = pendingCount,
            onNavigate = onNavigate,
            modifier = Modifier.weight(1f),
          )
        }
      }
    }
  }
}

@Composable
private fun CenterAddButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val atmosphere = LocalFinanceAtmosphere.current
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val pressScale by animateFloatAsState(
    targetValue = if (isPressed) 0.93f else 1f,
    animationSpec = spring(dampingRatio = 0.74f, stiffness = 360f),
    label = "center_add_scale",
  )

  Box(
    modifier = modifier,
    contentAlignment = Alignment.Center,
  ) {
    Box(
    modifier = Modifier
      .size(58.dp)
      .scale(pressScale)
      .shadow(
        elevation = 14.dp,
        shape = CircleShape,
        clip = false,
        ambientColor = atmosphere.softShadow.copy(alpha = if (atmosphere.isDark) 0.30f else 0.14f),
        spotColor = atmosphere.softShadow.copy(alpha = if (atmosphere.isDark) 0.34f else 0.18f),
      )
      .clip(CircleShape)
      .background(MaterialTheme.colorScheme.primary)
      .border(5.dp, atmosphere.cardSurface, CircleShape)
      .clickable(
        interactionSource = interactionSource,
        indication = ripple(bounded = true),
        onClick = onClick,
      )
      .testTag("fab_add_expense"),
    contentAlignment = Alignment.Center,
    ) {
    Icon(
      imageVector = Icons.Rounded.Add,
      contentDescription = "Novo lançamento",
      tint = MaterialTheme.colorScheme.onPrimary,
      modifier = Modifier.size(24.dp),
    )
    }
  }
}

@Composable
private fun NowBarItem(
  destination: TopLevelDestination<out Any>,
  selected: Boolean,
  pendingCount: Int,
  onNavigate: (Any) -> Unit,
  modifier: Modifier = Modifier,
) {
  val label = stringResource(destination.labelRes)
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val contentTint by animateColorAsState(
    targetValue = if (selected) {
      MaterialTheme.colorScheme.primary
    } else {
      MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
    },
    animationSpec = tween(durationMillis = 300, easing = GentleGlideEasing),
    label = "nowBarTint",
  )
  val pressScale by animateFloatAsState(
    targetValue = if (isPressed) 0.94f else 1f,
    animationSpec = spring(dampingRatio = 0.76f, stiffness = 320f),
    label = "nowBarPressScale",
  )

  Column(
    modifier = modifier
      .height(56.dp)
      .scale(pressScale)
      .clip(CircleShape)
      .clickable(
        interactionSource = interactionSource,
        indication = ripple(bounded = false),
        onClick = { onNavigate(destination.route) },
      )
      .testTag(destination.testTag),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    if (destination.showPendingBadge && pendingCount > 0) {
      BadgedBox(
        badge = {
          Badge(
            containerColor = MaterialTheme.colorScheme.error,
            contentColor = MaterialTheme.colorScheme.onError,
          ) {
            Text("$pendingCount")
          }
        },
      ) {
        Icon(
          imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
          contentDescription = label,
          tint = contentTint,
          modifier = Modifier.size(22.dp),
        )
      }
    } else {
      Icon(
        imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
        contentDescription = label,
        tint = contentTint,
        modifier = Modifier.size(22.dp),
      )
    }
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall.copy(
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
      ),
      color = contentTint,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(top = 2.dp),
    )
  }
}
