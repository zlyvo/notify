package com.zlyvo.notify.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zlyvo.notify.R

data class AccentOption(
    val id: String,
    val label: String,
    val color: Color,
    val hex: String
)

val accentOptions = listOf(
    AccentOption("mono", "Mono", Color(0xFFFFFFFF), "#FFFFFF"),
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

private val SpaceGrotesk = FontFamily(
    Font(R.font.space_grotesk_regular, FontWeight.Normal),
    Font(R.font.space_grotesk_medium, FontWeight.Medium),
    Font(R.font.space_grotesk_semibold, FontWeight.SemiBold),
    Font(R.font.space_grotesk_bold, FontWeight.Bold)
)

private val StackSansNotch = FontFamily(
    Font(R.font.stack_sans_notch_regular, FontWeight.Normal),
    Font(R.font.stack_sans_notch_medium, FontWeight.Medium),
    Font(R.font.stack_sans_notch_semibold, FontWeight.SemiBold),
    Font(R.font.stack_sans_notch_bold, FontWeight.Bold)
)

val NotifyFontFamily = SpaceGrotesk
val NotifyDisplayFontFamily = StackSansNotch

private fun notifyTypography(): Typography {
    val base = Typography()
    fun TextStyle.display() = copy(fontFamily = StackSansNotch, letterSpacing = 0.2.sp)
    fun TextStyle.body() = copy(fontFamily = SpaceGrotesk)
    fun TextStyle.label() = copy(fontFamily = StackSansNotch, fontWeight = FontWeight.SemiBold, letterSpacing = 0.3.sp)

    return Typography(
        displayLarge = base.displayLarge.display(),
        displayMedium = base.displayMedium.display(),
        displaySmall = base.displaySmall.display(),
        headlineLarge = base.headlineLarge.display(),
        headlineMedium = base.headlineMedium.display(),
        headlineSmall = base.headlineSmall.display(),
        titleLarge = base.titleLarge.display().copy(fontWeight = FontWeight.Bold),
        titleMedium = base.titleMedium.display().copy(fontWeight = FontWeight.SemiBold),
        titleSmall = base.titleSmall.display().copy(fontWeight = FontWeight.SemiBold),
        bodyLarge = base.bodyLarge.body(),
        bodyMedium = base.bodyMedium.body(),
        bodySmall = base.bodySmall.body(),
        labelLarge = base.labelLarge.label(),
        labelMedium = base.labelMedium.body().copy(fontWeight = FontWeight.Medium),
        labelSmall = base.labelSmall.body().copy(letterSpacing = 0.3.sp)
    )
}

private val NotifyShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(10.dp),
    extraLarge = RoundedCornerShape(14.dp)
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
    val mono = accent.isBlank() || accent == "mono"
    val primary = when {
        mono -> if (dark) Color(0xFFFFFFFF) else Color(0xFF222222)
        else -> accentColor(accent)
    }
    val onPrimary = when {
        mono -> if (dark) Color(0xFF101010) else Color(0xFFFFFFFF)
        else -> Color.White
    }

    val scheme = if (dark) {
        darkColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primary.copy(alpha = 0.16f),
            onPrimaryContainer = Color(0xFFFFFFFF),
            secondary = primary,
            onSecondary = onPrimary,
            secondaryContainer = primary.copy(alpha = 0.16f),
            onSecondaryContainer = if (mono) Color(0xFFFFFFFF) else primary,
            tertiary = primary,
            onTertiary = onPrimary,
            background = Color(0xFF101010),
            onBackground = Color(0xFFFFFFFF),
            surface = Color(0xFF1C1C1E),
            onSurface = Color(0xFFFFFFFF),
            surfaceVariant = Color(0xFF101010),
            onSurfaceVariant = Color(0xFF8A8A8E),
            surfaceTint = Color.Transparent,
            surfaceContainerLowest = Color(0xFF101010),
            surfaceContainerLow = Color(0xFF1C1C1E),
            surfaceContainer = Color(0xFF1C1C1E),
            surfaceContainerHigh = Color(0xFF1C1C1E),
            surfaceContainerHighest = Color(0xFF202022),
            outline = Color(0xFF2D2D2F),
            outlineVariant = Color(0xFF2D2D2F),
            error = Color(0xFFE3828C),
            onError = Color(0xFF101010)
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primary.copy(alpha = 0.12f),
            onPrimaryContainer = Color(0xFF111111),
            secondary = primary,
            onSecondary = onPrimary,
            secondaryContainer = primary.copy(alpha = 0.12f),
            onSecondaryContainer = if (mono) Color(0xFF111111) else Color(0xFF111111),
            tertiary = primary,
            onTertiary = onPrimary,
            background = Color(0xFFF0F2F5),
            onBackground = Color(0xFF212529),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF212529),
            surfaceVariant = Color(0xFFF0F2F5),
            onSurfaceVariant = Color(0xFF6C757D),
            surfaceTint = Color.Transparent,
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFFFFFFF),
            surfaceContainer = Color(0xFFFFFFFF),
            surfaceContainerHigh = Color(0xFFFFFFFF),
            surfaceContainerHighest = Color(0xFFF8F9FA),
            outline = Color(0xFFDEE2E6),
            outlineVariant = Color(0xFFDEE2E6),
            error = Color(0xFFB02A37),
            onError = Color(0xFFFFFFFF)
        )
    }
    val typography = remember { notifyTypography() }
    MaterialTheme(
        colorScheme = scheme,
        typography = typography,
        shapes = NotifyShapes,
        content = content
    )
}
