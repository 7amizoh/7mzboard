package com.mzboard

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

fun parseColor(hex: String) = Color(android.graphics.Color.parseColor(hex))
fun on(c: Color) = if (c.luminance() > 0.4f) Color.Black else Color.White

@Composable
fun AppTheme(accent: String, content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    var p = parseColor(accent)
    // keep the accent readable on the current background
    if (dark && p.luminance() < 0.25f) p = lerp(p, Color.White, 0.6f)
    if (!dark && p.luminance() > 0.35f) p = lerp(p, Color.Black, 0.45f)
    val base = if (dark) darkColorScheme() else lightColorScheme()
    val bg = if (dark) Color(0xFF121116) else Color(0xFFF8F7FA)
    val surface = if (dark) Color(0xFF1D1A23) else Color.White
    val variant = if (dark) Color(0xFF302B38) else Color(0xFFEDEAF2)
    MaterialTheme(
        colorScheme = base.copy(
            primary = p, onPrimary = on(p),
            primaryContainer = p, onPrimaryContainer = on(p),
            secondaryContainer = p, onSecondaryContainer = on(p),
            background = bg, surface = surface, surfaceVariant = variant,
            surfaceTint = p
        ),
        content = content
    )
}
