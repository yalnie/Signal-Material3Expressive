package org.thoughtcrime.securesms.qr

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp

/**
 * Four-corner crosshair overlay used to frame the QR scan target in camera viewfinders.
 * The crosshair is sized to 60% of the smaller dimension of its layout.
 *
 * Drawn with individual lines instead of an [android.graphics.Path]: Android 8.0 EMUI's
 * Path finalizer can crash when paths are disposed, and this overlay is drawn continuously.
 */
@Composable
fun QrCrosshair(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    val crosshairWidth = size.minDimension * 0.6f
    val crosshairLineLength = crosshairWidth * 0.125f
    val strokeWidth = 3.dp.toPx()

    val topLeft = center - Offset(crosshairWidth / 2, crosshairWidth / 2)
    val topRight = center + Offset(crosshairWidth / 2, -crosshairWidth / 2)
    val bottomRight = center + Offset(crosshairWidth / 2, crosshairWidth / 2)
    val bottomLeft = center + Offset(-crosshairWidth / 2, crosshairWidth / 2)

    drawLine(Color.White, Offset(topLeft.x, topLeft.y + crosshairLineLength), topLeft, strokeWidth, StrokeCap.Round)
    drawLine(Color.White, topLeft, Offset(topLeft.x + crosshairLineLength, topLeft.y), strokeWidth, StrokeCap.Round)

    drawLine(Color.White, Offset(topRight.x - crosshairLineLength, topRight.y), topRight, strokeWidth, StrokeCap.Round)
    drawLine(Color.White, topRight, Offset(topRight.x, topRight.y + crosshairLineLength), strokeWidth, StrokeCap.Round)

    drawLine(Color.White, Offset(bottomRight.x, bottomRight.y - crosshairLineLength), bottomRight, strokeWidth, StrokeCap.Round)
    drawLine(Color.White, bottomRight, Offset(bottomRight.x - crosshairLineLength, bottomRight.y), strokeWidth, StrokeCap.Round)

    drawLine(Color.White, Offset(bottomLeft.x + crosshairLineLength, bottomLeft.y), bottomLeft, strokeWidth, StrokeCap.Round)
    drawLine(Color.White, bottomLeft, Offset(bottomLeft.x, bottomLeft.y - crosshairLineLength), strokeWidth, StrokeCap.Round)
  }
}
