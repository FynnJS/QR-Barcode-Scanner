package com.gamingfynn.qrbarcodescanner.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

@Composable
fun ScanFrame(
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "scanLine")
    val linePosition by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "linePosition"
    )

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val frameSize = size.width * 0.7f
            val left = (size.width - frameSize) / 2
            val top = (size.height - frameSize) / 2
            
            // Draw overlay
            drawRect(
                color = Color.Black.copy(alpha = 0.5f),
                size = size
            )

            // Punch out the frame
            drawRoundRect(
                color = Color.Transparent,
                topLeft = Offset(left, top),
                size = Size(frameSize, frameSize),
                cornerRadius = CornerRadius(16.dp.toPx()),
                blendMode = BlendMode.Clear
            )

            // Draw corners
            val cornerLength = 40.dp.toPx()
            val strokeWidth = 4.dp.toPx()
            val cornerColor = Color(0xFF4FD8EB)

            // Top-Left
            drawLine(cornerColor, Offset(left, top), Offset(left + cornerLength, top), strokeWidth)
            drawLine(cornerColor, Offset(left, top), Offset(left, top + cornerLength), strokeWidth)

            // Top-Right
            drawLine(cornerColor, Offset(left + frameSize, top), Offset(left + frameSize - cornerLength, top), strokeWidth)
            drawLine(cornerColor, Offset(left + frameSize, top), Offset(left + frameSize, top + cornerLength), strokeWidth)

            // Bottom-Left
            drawLine(cornerColor, Offset(left, top + frameSize), Offset(left + cornerLength, top + frameSize), strokeWidth)
            drawLine(cornerColor, Offset(left, top + frameSize), Offset(left, top + frameSize - cornerLength), strokeWidth)

            // Bottom-Right
            drawLine(cornerColor, Offset(left + frameSize, top + frameSize), Offset(left + frameSize - cornerLength, top + frameSize), strokeWidth)
            drawLine(cornerColor, Offset(left + frameSize, top + frameSize), Offset(left + frameSize, top + frameSize - cornerLength), strokeWidth)

            // Laser line
            val lineY = top + (frameSize * linePosition)
            drawLine(
                color = cornerColor,
                start = Offset(left + 10.dp.toPx(), lineY),
                end = Offset(left + frameSize - 10.dp.toPx(), lineY),
                strokeWidth = 2.dp.toPx()
            )
        }
    }
}
