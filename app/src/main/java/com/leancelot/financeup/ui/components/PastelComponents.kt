package com.leancelot.financeup.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.leancelot.financeup.R
import com.leancelot.financeup.core.util.CurrencyFormatter
import com.leancelot.financeup.ui.theme.LocalSunsetAtmosphere
import kotlin.math.roundToLong

private val MinimalSquaredButtonShape = RoundedCornerShape(8.dp)
private val MinimalSquaredCardShape = RoundedCornerShape(12.dp)

@Composable
fun PastelPrimaryButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  icon: ImageVector? = null,
  enabled: Boolean = true,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by animateFloatAsState(
    targetValue = if (isPressed) 0.965f else 1f,
    animationSpec = spring(dampingRatio = 0.76f, stiffness = 360f),
    label = "btnScale",
  )

  Button(
    onClick = onClick,
    enabled = enabled,
    interactionSource = interactionSource,
    shape = MinimalSquaredButtonShape,
    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
    colors = ButtonDefaults.buttonColors(
      containerColor = MaterialTheme.colorScheme.primary,
      contentColor = MaterialTheme.colorScheme.onPrimary,
    ),
    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
    modifier = modifier
      .defaultMinSize(minHeight = 48.dp)
      .scale(scale),
  ) {
    if (icon != null) {
      Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
      Spacer(Modifier.width(8.dp))
    }
    Text(text, style = MaterialTheme.typography.labelLarge)
  }
}

@Composable
fun PastelTonalButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  icon: ImageVector? = null,
  enabled: Boolean = true,
  containerColor: Color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f),
  contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
) {
  val atmosphere = LocalSunsetAtmosphere.current
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by animateFloatAsState(
    targetValue = if (isPressed) 0.965f else 1f,
    animationSpec = spring(dampingRatio = 0.76f, stiffness = 360f),
    label = "tonalScale",
  )

  FilledTonalButton(
    onClick = onClick,
    enabled = enabled,
    interactionSource = interactionSource,
    shape = MinimalSquaredButtonShape,
    border = BorderStroke(0.75.dp, atmosphere.glassBorderBottom),
    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
    colors = ButtonDefaults.filledTonalButtonColors(
      containerColor = containerColor,
      contentColor = contentColor,
    ),
    modifier = modifier
      .defaultMinSize(minHeight = 48.dp)
      .scale(scale),
  ) {
    if (icon != null) {
      Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
      Spacer(Modifier.width(8.dp))
    }
    Text(text, style = MaterialTheme.typography.labelLarge)
  }
}

@Composable
fun PastelOutlinedButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  icon: ImageVector? = null,
  enabled: Boolean = true,
) {
  val atmosphere = LocalSunsetAtmosphere.current
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by animateFloatAsState(
    targetValue = if (isPressed) 0.965f else 1f,
    animationSpec = spring(dampingRatio = 0.76f, stiffness = 360f),
    label = "outlinedScale",
  )

  OutlinedButton(
    onClick = onClick,
    enabled = enabled,
    interactionSource = interactionSource,
    shape = MinimalSquaredButtonShape,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    colors = ButtonDefaults.outlinedButtonColors(
      containerColor = atmosphere.glassSurface.copy(alpha = if (atmosphere.isDark) 0.72f else 0.55f),
      contentColor = MaterialTheme.colorScheme.onSurface,
    ),
    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
    modifier = modifier
      .defaultMinSize(minHeight = 48.dp)
      .scale(scale),
  ) {
    if (icon != null) {
      Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
      if (text.isNotEmpty()) Spacer(Modifier.width(8.dp))
    }
    if (text.isNotEmpty()) {
      Text(text, style = MaterialTheme.typography.labelLarge)
    }
  }
}

@Composable
fun PastelCard(
  modifier: Modifier = Modifier,
  containerColor: Color? = null,
  borderColor: Color? = null,
  shape: Shape = MinimalSquaredCardShape,
  glowAccent: Color? = null,
  content: @Composable () -> Unit,
) {
  val atmosphere = LocalSunsetAtmosphere.current
  val resolvedContainer = containerColor ?: atmosphere.glassSurface
  val borderBrush = if (borderColor != null) {
    Brush.verticalGradient(listOf(borderColor, borderColor.copy(alpha = 0.4f)))
  } else {
    Brush.verticalGradient(listOf(atmosphere.glassBorderTop, atmosphere.glassBorderBottom))
  }

  Card(
    modifier = modifier,
    shape = shape,
    colors = CardDefaults.cardColors(
      containerColor = resolvedContainer,
      contentColor = MaterialTheme.colorScheme.onSurface,
    ),
    border = BorderStroke(1.dp, borderBrush),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
  ) {
    if (glowAccent != null) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .background(
            Brush.linearGradient(
              colors = listOf(
                glowAccent.copy(alpha = if (atmosphere.isDark) 0.14f else 0.18f),
                Color.Transparent,
              ),
            ),
          ),
      ) {
        content()
      }
    } else {
      content()
    }
  }
}

@Composable
fun AnimatedCurrencyText(
  amountCents: Long,
  style: TextStyle,
  color: Color = MaterialTheme.colorScheme.onSurface,
  modifier: Modifier = Modifier,
) {
  val animatedCents by animateFloatAsState(
    targetValue = amountCents.toFloat(),
    animationSpec = spring(dampingRatio = 0.88f, stiffness = 200f),
    label = "currencyCounter",
  )
  Text(
    text = CurrencyFormatter.formatCents(animatedCents.roundToLong()),
    style = style,
    color = color,
    modifier = modifier,
  )
}

@Composable
fun StatusPill(
  label: String,
  containerColor: Color,
  contentColor: Color,
  modifier: Modifier = Modifier,
  icon: ImageVector? = null,
) {
  val atmosphere = LocalSunsetAtmosphere.current
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(6.dp),
    color = containerColor.copy(alpha = if (atmosphere.isDark) 0.92f else 0.90f),
    contentColor = contentColor,
    border = BorderStroke(0.75.dp, contentColor.copy(alpha = if (atmosphere.isDark) 0.34f else 0.18f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      if (icon != null) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(13.dp))
      }
      Text(label, style = MaterialTheme.typography.labelSmall)
    }
  }
}

@Composable
fun PastelEmptyState(
  title: String,
  subtitle: String,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null,
  showIllustration: Boolean = true,
  modifier: Modifier = Modifier,
) {
  PastelCard(modifier = modifier.fillMaxWidth()) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      if (showIllustration) {
        Image(
          painter = painterResource(id = R.drawable.img_empty_finance_1796701477117),
          contentDescription = title,
          contentScale = ContentScale.Crop,
          modifier = Modifier
            .size(width = 180.dp, height = 132.dp)
            .clip(RoundedCornerShape(10.dp)),
        )
        Spacer(Modifier.height(16.dp))
      }
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        textAlign = TextAlign.Center,
      )
      Spacer(Modifier.height(6.dp))
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
      if (actionLabel != null && onAction != null) {
        Spacer(Modifier.height(16.dp))
        PastelTonalButton(text = actionLabel, onClick = onAction)
      }
    }
  }
}
