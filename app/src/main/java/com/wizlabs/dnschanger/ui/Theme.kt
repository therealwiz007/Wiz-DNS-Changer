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
import com.wizlabs.dnschanger.ui.theme.DnsColors
import com.wizlabs.dnschanger.ui.theme.DnsMono
import com.wizlabs.dnschanger.ui.theme.DnsTypography

/**
 * App palette adapter over the Cobalt Shield tokens ([DnsColors]). [accent] is the primary (cobalt);
 * [signal] is the cyan live accent. Field names are kept so every screen reads one palette.
 */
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
    /** Primary used for text on [card]. */
    val accentText: Color,
    val onAccent: Color,
    val good: Color,
    val warn: Color,
    val bad: Color,
    val signal: Color,
    val scrim: Color,
)

val DarkPal = Pal(
    dark = true,
    bg = DnsColors.bgD, card = DnsColors.surfaceD, cardHi = DnsColors.surfaceHiD, line = DnsColors.lineD,
    text = DnsColors.textD, muted = DnsColors.mutedD,
    accent = DnsColors.primaryD, accentText = DnsColors.primaryD, onAccent = DnsColors.bgD,
    good = DnsColors.goodD, warn = DnsColors.warnD, bad = DnsColors.badD, signal = DnsColors.signalD, scrim = Color(0xCC070B14),
)

val LightPal = Pal(
    dark = false,
    bg = DnsColors.bgL, card = DnsColors.surfaceL, cardHi = DnsColors.surfaceHiL, line = DnsColors.lineL,
    text = DnsColors.textL, muted = DnsColors.mutedL,
    accent = DnsColors.primaryL, accentText = DnsColors.primaryL, onAccent = Color.White,
    good = DnsColors.goodL, warn = DnsColors.warnL, bad = DnsColors.badL, signal = DnsColors.signalL, scrim = Color(0xCCF5F7FC),
)

val LocalPal = staticCompositionLocalOf { DarkPal }

val NumberStyle get() = DnsMono.stat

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
        MaterialTheme(colorScheme = scheme, typography = DnsTypography, content = content)
    }
}
