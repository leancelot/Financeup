package com.leancelot.financeup.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.scale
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
import com.leancelot.financeup.ui.theme.LocalFinanceAtmosphere
import kotlin.math.roundToLong

private val FinanceButtonShape = RoundedCornerShape(16.dp)
private val FinanceCardShape = RoundedCornerShape(32.dp)

@Composable
fun FinancePrimaryButton(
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
    shape = FinanceButtonShape,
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
fun FinanceTonalButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  icon: ImageVector? = null,
  enabled: Boolean = true,
  containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
  contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
) {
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
    shape = FinanceButtonShape,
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
fun FinanceOutlinedButton(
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
    label = "outlinedScale",
  )

  OutlinedButton(
    onClick = onClick,
    enabled = enabled,
    interactionSource = interactionSource,
    shape = FinanceButtonShape,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
    colors = ButtonDefaults.outlinedButtonColors(
      containerColor = MaterialTheme.colorScheme.surface,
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

/**
 * Cartão branco da referência: sem borda visível, cantos bem arredondados
 * (32dp) e sombra larga, difusa e de baixa opacidade em tom marinho — é a
 * sombra, e não uma linha, que separa o cartão do fundo em degradê.
 * No tema escuro, cinza-azulado sobre o fundo, nunca preto puro.
 */
@Composable
fun FinanceCard(
  modifier: Modifier = Modifier,
  containerColor: Color? = null,
  borderColor: Color? = null,
  shape: Shape = FinanceCardShape,
  glowAccent: Color? = null,
  content: @Composable () -> Unit,
) {
  val atmosphere = LocalFinanceAtmosphere.current
  // glowAccent era o brilho pastel do tema antigo; no tema profissional o
  // cartão é sólido e o parâmetro é mantido só por compatibilidade.
  @Suppress("UNUSED_EXPRESSION")
  glowAccent

  Surface(
    modifier = modifier.shadow(
      elevation = if (atmosphere.isDark) 12.dp else 18.dp,
      shape = shape,
      clip = false,
      ambientColor = atmosphere.softShadow.copy(alpha = if (atmosphere.isDark) 0.20f else 0.05f),
      spotColor = atmosphere.softShadow.copy(alpha = if (atmosphere.isDark) 0.24f else 0.07f),
    ),
    shape = shape,
    color = containerColor ?: atmosphere.cardSurface,
    contentColor = MaterialTheme.colorScheme.onSurface,
    // Sem borda por padrão, como na referência; só desenha se um chamador
    // pedir explicitamente uma cor de borda.
    border = borderColor?.let { BorderStroke(1.dp, it) },
    shadowElevation = 0.dp,
  ) {
    content()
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
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(50),
    color = containerColor,
    contentColor = contentColor,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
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
fun FinanceEmptyState(
  title: String,
  subtitle: String,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null,
  showIllustration: Boolean = true,
  modifier: Modifier = Modifier,
) {
  FinanceCard(modifier = modifier.fillMaxWidth()) {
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
            .clip(RoundedCornerShape(16.dp)),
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
        FinanceTonalButton(text = actionLabel, onClick = onAction)
      }
    }
  }
}
