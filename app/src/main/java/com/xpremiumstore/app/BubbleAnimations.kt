package com.xpremiumstore.app
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
val BgDark = Color(0xFF0B0D14)
val CardBg = Color(0xFF141824)
val NavBg = Color(0xFF111521)
val BorderCol = Color(0xFF23293D)
val Gold = Color(0xFFE8C45A)
val Ink = Color(0xFFF5F6FA)
val Muted = Color(0xFF9AA0AD)
val Mint = Color(0xFF22C55E)
val RedErr = Color(0xFFEF4444)
fun fmtPrice(p: Double): String = if (p == p.toLong().toDouble()) "$${p.toLong()}" else "$${String.format("%.2f", p)}"
@Composable fun BubbleTapBox(onClick: () -> Unit, modifier: Modifier = Modifier, shape: Shape = RoundedCornerShape(16.dp), bubbleColor: Color = Gold, delayClickMs: Long = 140L, content: @Composable BoxScope.() -> Unit) {
  val scope = rememberCoroutineScope(); val haptic = LocalHapticFeedback.current
  val interaction = remember { MutableInteractionSource() }; val pressed by interaction.collectIsPressedAsState()
  val scale by animateFloatAsState(if (pressed) 0.94f else 1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium), label = "bScale")
  val burst = remember { Animatable(0f) }
  Box(modifier = modifier.graphicsLayer { scaleX = scale; scaleY = scale }.clip(shape).clickable(interactionSource = interaction, indication = null) {
    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    scope.launch { burst.snapTo(0.01f); burst.animateTo(1f, tween(420, easing = FastOutSlowInEasing)); burst.snapTo(0f) }
    scope.launch { if (delayClickMs > 0L) delay(delayClickMs); onClick() }
  }.drawWithContent {
    drawContent()
    val p = burst.value
    if (p > 0f && p < 1f) {
      val cx = size.width * 0.5f; val cy = size.height * 0.5f
      val maxR = maxOf(size.width, size.height) * 0.62f; val a = 1f - p
      drawCircle(bubbleColor.copy(alpha = a * 0.20f), radius = maxR * p, center = Offset(cx, cy))
      drawCircle(bubbleColor.copy(alpha = a * 0.55f), radius = maxR * p, center = Offset(cx, cy), style = Stroke(width = 3.dp.toPx() * a))
      for (i in 0 until 7) {
        val ang = (i * (2.0 * PI / 7.0)) - 0.35; val dist = 20.dp.toPx() + maxR * 0.45f * p
        val bx = cx + (cos(ang) * dist).toFloat(); val by = cy + (sin(ang) * dist).toFloat()
        val br = ((3.5f + (i % 3) * 2f).dp.toPx() * a).coerceAtLeast(1f)
        drawCircle(bubbleColor.copy(alpha = a * 0.78f), radius = br, center = Offset(bx, by))
      }
    }
  }, content = content)
}
@Composable fun BubbleChip(selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, shape: Shape = RoundedCornerShape(10.dp), selectedBg: Color = Gold.copy(0.16f), unselectedBg: Color = BgDark, content: @Composable BoxScope.() -> Unit) {
  val pop = remember { Animatable(1f) }
  LaunchedEffect(selected) { if (selected) { pop.snapTo(0.88f); pop.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow)) } }
  BubbleTapBox(onClick = onClick, shape = shape, delayClickMs = 0L, modifier = modifier.graphicsLayer { scaleX = pop.value; scaleY = pop.value }) {
    Surface(shape = shape, color = if (selected) selectedBg else unselectedBg, border = BorderStroke(1.dp, if (selected) Gold else BorderCol)) { Box(content = content) }
  }
}