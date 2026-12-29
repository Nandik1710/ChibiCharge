package com.nandik.chibicharge.ui.theme

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@Composable
fun ChibiChargeTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = darkColorScheme(
        primary = Blue, onPrimary = Color.Black, secondary = Mint,
        background = Color.Black, surface = Panel, onSurface = Color.White,
        surfaceVariant = Color(0xFF252A34), onSurfaceVariant = Muted,
        secondaryContainer = Color(0xFF18365B), onSecondaryContainer = Blue
    ), content = content)
}
