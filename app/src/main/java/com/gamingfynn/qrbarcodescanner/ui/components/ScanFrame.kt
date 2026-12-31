package com.gamingfynn.qrbarcodescanner.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.gamingfynn.qrbarcodescanner.ui.theme.NeonCyan
import com.gamingfynn.qrbarcodescanner.ui.theme.NeonViolet

@Composable
fun ScanFrame(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "scanner_reticle")
    val pulse by transition.animateFloat(
        initialValue = 0.82f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "reticle_pulse"
    )
    val linePosition by transition.animateFloat(
        initialValue = 0.08f, targetValue = 0.92f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Reverse),
        label = "laser_position"
    )
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Canvas(
            Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        ) {
            val frameSize = minOf(size.width * 0.78f, size.height * 0.52f)
            val left = (size.width - frameSize) / 2f
            val top = (size.height - frameSize) / 2f
            val frame = Size(frameSize, frameSize)
            drawRect(Color(0x99050A11))
            drawRoundRect(Color.Transparent, Offset(left, top), frame, CornerRadius(28.dp.toPx()), blendMode = androidx.compose.ui.graphics.BlendMode.Clear)

            val corner = 54.dp.toPx()
            val stroke = 5.dp.toPx()
            val brush = Brush.linearGradient(listOf(NeonCyan, NeonViolet, NeonCyan))
            val glow = Brush.linearGradient(listOf(NeonCyan.copy(alpha = 0.20f), NeonViolet.copy(alpha = 0.10f)))
            drawRoundRect(glow, Offset(left - 8.dp.toPx(), top - 8.dp.toPx()), Size(frameSize + 16.dp.toPx(), frameSize + 16.dp.toPx()), CornerRadius(34.dp.toPx()), style = Stroke(16.dp.toPx() * pulse))
            drawLine(brush, Offset(left, top), Offset(left + corner, top), stroke)
            drawLine(brush, Offset(left, top), Offset(left, top + corner), stroke)
            drawLine(brush, Offset(left + frameSize, top), Offset(left + frameSize - corner, top), stroke)
            drawLine(brush, Offset(left + frameSize, top), Offset(left + frameSize, top + corner), stroke)
            drawLine(brush, Offset(left, top + frameSize), Offset(left + corner, top + frameSize), stroke)
            drawLine(brush, Offset(left, top + frameSize), Offset(left, top + frameSize - corner), stroke)
            drawLine(brush, Offset(left + frameSize, top + frameSize), Offset(left + frameSize - corner, top + frameSize), stroke)
            drawLine(brush, Offset(left + frameSize, top + frameSize), Offset(left + frameSize, top + frameSize - corner), stroke)
            val laserY = top + frameSize * linePosition
            drawLine(brush, Offset(left + 20.dp.toPx(), laserY), Offset(left + frameSize - 20.dp.toPx(), laserY), 3.dp.toPx())
        }
    }
}
