package com.stepcounter.app

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Charcoal = Color(0xFF121417)
val Panel = Color(0xFF1A1D21)
val PanelRaised = Color(0xFF20242A)
val Line = Color(0xFF2C3138)
val TextMain = Color(0xFFE8EAED)
val TextDim = Color(0xFF9AA1AB)
val Amber = Color(0xFFFFB000)
val OnTime = Color(0xFF33D17A)
val Red = Color(0xFFFF5252)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Amber, onPrimary = Charcoal,
            secondary = OnTime, onSecondary = Charcoal,
            background = Charcoal, onBackground = TextMain,
            surface = Panel, onSurface = TextMain,
            surfaceVariant = PanelRaised, onSurfaceVariant = TextDim,
            outline = Line, error = Red
        ),
        content = content
    )
}
