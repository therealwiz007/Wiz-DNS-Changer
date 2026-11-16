package com.wizlabs.dnschanger.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.wizlabs.dnschanger.data.ThemeMode

/** Wiz colour tokens. Dark is the house look (black + yellow); light keeps the same accent. */
@Immutable
data class Pal(
    val dark: Boolean,
    val bg: Color,
    val card: Color,
    val cardHi: Color,
    val line: Color,
    val text: Color,
    val muted: Color,
    val accent: Color,
    /** Accent used for text on [card]: deeper in light mode for contrast. */
    val accentText: Color,
    val onAccent: Color,
    val good: Color,
    val warn: Color,
    val bad: Color,
)

val DarkPal = Pal(
    dark = true,
    bg = Color(0xFF0B0D10), card = Color(0xFF14171C), cardHi = Color(0xFF1F242C), line = Color(0x1FFFFFFF),
    text = Color(0xFFF4F5F7), muted = Color(0xFF8B93A1),
    accent = Color(0xFFFFC400), accentText = Color(0xFFFFC400), onAccent = Color(0xFF0B0D10),
    good = Color(0xFF2BD97C), warn = Color(0xFFFF9F1C), bad = Color(0xFFFF5A4E),
)

val LightPal = Pal(
    dark = false,
    bg = Color(0xFFF4F5F7), card = Color(0xFFFFFFFF), cardHi = Color(0xFFECEEF2), line = Color(0x14000000),
    text = Color(0xFF0B0D10), muted = Color(0xFF5F6774),
    accent = Color(0xFFFFC400), accentText = Color(0xFF8F6A00), onAccent = Color(0xFF0B0D10),
    good = Color(0xFF13A158), warn = Color(0xFFD97A00), bad = Color(0xFFE0433A),
)

val LocalPal = staticCompositionLocalOf { DarkPal }

/** Tabular figures so ms values and the timer don't jitter. */
private const val Tabular = "tnum"

private val type = Typography(
    displaySmall = TextStyle(fontSize = 34.sp, fontWeight = FontWeight.Black, letterSpacing = (-0.5).sp),
    headlineSmall = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold),
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, fontFeatureSettings = Tabular),
    labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp),
)

val NumberStyle = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold, fontFeatureSettings = Tabular)

@Composable
fun WizTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    val dark = when (mode) { ThemeMode.SYSTEM -> isSystemInDarkTheme(); ThemeMode.DARK -> true; ThemeMode.LIGHT -> false }
    val p = if (dark) DarkPal else LightPal
    val scheme = if (dark) darkColorScheme(
        primary = p.accent, onPrimary = p.onAccent, background = p.bg, onBackground = p.text,
        surface = p.card, onSurface = p.text, surfaceVariant = p.cardHi, onSurfaceVariant = p.muted,
        outline = p.line, error = p.bad,
    ) else lightColorScheme(
        primary = p.accent, onPrimary = p.onAccent, background = p.bg, onBackground = p.text,
        surface = p.card, onSurface = p.text, surfaceVariant = p.cardHi, onSurfaceVariant = p.muted,
        outline = p.line, error = p.bad,
    )
    CompositionLocalProvider(LocalPal provides p) {
        MaterialTheme(colorScheme = scheme, typography = type, content = content)
    }
}
