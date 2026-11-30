package com.waka.launcher.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.darkColorScheme

val BgColor = Color(0xFF07080D)
val SurfaceColor = Color(0xFF161722)
val TextPrimary = Color(0xFFF5F5FA)
val TextSecondary = Color(0xFF9A9BB0)

@Composable
fun LauncherTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Color(0xFF7C4DFF),
            background = BgColor,
            surface = SurfaceColor,
            onSurface = TextPrimary,
            onBackground = TextPrimary,
        ),
        content = content,
    )
}
