package com.rexb.barcodelookup.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.rexb.barcodelookup.ui.theme.ScannerGreen

/**
 * Camera preview overlay with animated scan line and viewfinder frame.
 * Draws a semi-transparent dark overlay with a clear rectangle in the center.
 */
@Composable
fun BarcodeOverlay(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "scanLine")
    val scanLineProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scanLineProgress"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val canvasWidth = size.width
        val canvasHeight = size.height

        // Viewfinder dimensions (centered, 80% width, aspect ratio for barcode)
        val viewfinderWidth = canvasWidth * 0.80f
        val viewfinderHeight = viewfinderWidth * 0.45f  // Wider aspect for barcodes
        val viewfinderLeft = (canvasWidth - viewfinderWidth) / 2
        val viewfinderTop = (canvasHeight - viewfinderHeight) / 2

        // Draw dark overlay (4 rectangles around the viewfinder)
        val overlayColor = Color.Black.copy(alpha = 0.55f)

        // Top
        drawRect(overlayColor, Offset.Zero, Size(canvasWidth, viewfinderTop))
        // Bottom
        drawRect(
            overlayColor,
            Offset(0f, viewfinderTop + viewfinderHeight),
            Size(canvasWidth, canvasHeight - viewfinderTop - viewfinderHeight)
        )
        // Left
        drawRect(
            overlayColor,
            Offset(0f, viewfinderTop),
            Size(viewfinderLeft, viewfinderHeight)
        )
        // Right
        drawRect(
            overlayColor,
            Offset(viewfinderLeft + viewfinderWidth, viewfinderTop),
            Size(canvasWidth - viewfinderLeft - viewfinderWidth, viewfinderHeight)
        )

        // Draw viewfinder border
        drawRoundRect(
            color = ScannerGreen,
            topLeft = Offset(viewfinderLeft, viewfinderTop),
            size = Size(viewfinderWidth, viewfinderHeight),
            cornerRadius = CornerRadius(16f, 16f),
            style = Stroke(width = 3f)
        )

        // Draw corner accents
        drawCornerAccents(
            viewfinderLeft, viewfinderTop,
            viewfinderWidth, viewfinderHeight,
            ScannerGreen
        )

        // Draw animated scan line
        val scanLineY = viewfinderTop + (viewfinderHeight * scanLineProgress)
        drawLine(
            color = ScannerGreen.copy(alpha = 0.7f),
            start = Offset(viewfinderLeft + 12f, scanLineY),
            end = Offset(viewfinderLeft + viewfinderWidth - 12f, scanLineY),
            strokeWidth = 2f
        )
    }
}

private fun DrawScope.drawCornerAccents(
    left: Float, top: Float,
    width: Float, height: Float,
    color: Color
) {
    val cornerLength = 30f
    val strokeWidth = 5f

    // Top-left
    drawLine(color, Offset(left, top + cornerLength), Offset(left, top), strokeWidth)
    drawLine(color, Offset(left, top), Offset(left + cornerLength, top), strokeWidth)

    // Top-right
    drawLine(color, Offset(left + width, top + cornerLength), Offset(left + width, top), strokeWidth)
    drawLine(color, Offset(left + width, top), Offset(left + width - cornerLength, top), strokeWidth)

    // Bottom-left
    drawLine(color, Offset(left, top + height - cornerLength), Offset(left, top + height), strokeWidth)
    drawLine(color, Offset(left, top + height), Offset(left + cornerLength, top + height), strokeWidth)

    // Bottom-right
    drawLine(color, Offset(left + width, top + height - cornerLength), Offset(left + width, top + height), strokeWidth)
    drawLine(color, Offset(left + width, top + height), Offset(left + width - cornerLength, top + height), strokeWidth)
}
