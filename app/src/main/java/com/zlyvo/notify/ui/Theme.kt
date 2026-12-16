package com.zlyvo.notify.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

data class AccentOption(
    val id: String,
    val label: String,
    val color: Color,
    val hex: String
)

val accentOptions = listOf(
    AccentOption("blue", "Blue", Color(0xFF3B82F6), "#3B82F6"),
    AccentOption("indigo", "Indigo", Color(0xFF6366F1), "#6366F1"),
    AccentOption("violet", "Violet", Color(0xFF8B5CF6), "#8B5CF6"),
    AccentOption("pink", "Pink", Color(0xFFEC4899), "#EC4899"),
    AccentOption("red", "Red", Color(0xFFEF4444), "#EF4444"),
    AccentOption("orange", "Orange", Color(0xFFF97316), "#F97316"),
    AccentOption("green", "Green", Color(0xFF22C55E), "#22C55E"),
    AccentOption("teal", "Teal", Color(0xFF14B8A6), "#14B8A6"),
    AccentOption("slate", "Slate", Color(0xFF64748B), "#64748B")
)

fun accentColor(id: String): Color =
    accentOptions.firstOrNull { it.id == id }?.color ?: accentOptions.first().color

@Composable
fun NotifyTheme(mode: String, accent: String, content: @Composable () -> Unit) {
    val dark = when (mode) {
        "light" -> false
        "dark" -> true
        else -> isSystemInDarkTheme()
    }
    val primary = accentColor(accent)
    val scheme = if (dark) {
        darkColorScheme(
            primary = primary,
            onPrimary = Color.White,
            primaryContainer = primary.copy(alpha = 0.22f),
            onPrimaryContainer = Color.White,
            secondary = primary,
            onSecondary = Color.White,
            background = Color(0xFF0B1220),
            onBackground = Color(0xFFE5E7EB),
            surface = Color(0xFF111A2B),
            onSurface = Color(0xFFE5E7EB),
            surfaceVariant = Color(0xFF1B2638),
            onSurfaceVariant = Color(0xFF9CA3AF),
            outline = Color(0xFF334155)
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = Color.White,
            primaryContainer = primary.copy(alpha = 0.12f),
            onPrimaryContainer = Color(0xFF0F172A),
            secondary = primary,
            onSecondary = Color.White,
            background = Color(0xFFF6F8FB),
            onBackground = Color(0xFF0F172A),
            surface = Color.White,
            onSurface = Color(0xFF0F172A),
            surfaceVariant = Color(0xFFEEF2F7),
            onSurfaceVariant = Color(0xFF475569),
            outline = Color(0xFFCBD5E1)
        )
    }
    MaterialTheme(colorScheme = scheme, content = content)
}
