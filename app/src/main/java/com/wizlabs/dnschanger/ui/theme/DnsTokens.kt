package com.wizlabs.dnschanger.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Typography
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wizlabs.dnschanger.R

/** "Cobalt Shield" colour tokens (handoff section 10). Dark is the default look. */
object DnsColors {
    // dark
    val bgD = Color(0xFF070B14); val surfaceD = Color(0xFF0E1524); val surfaceHiD = Color(0xFF16203A); val lineD = Color(0xFF1F2A44)
    val primaryD = Color(0xFF3D7BFF); val signalD = Color(0xFF22D3EE); val textD = Color(0xFFEAF0FF); val mutedD = Color(0xFF8A97B8)
    val goodD = Color(0xFF34D399); val warnD = Color(0xFFFBBF24); val badD = Color(0xFFF87171)
    // light
    val bgL = Color(0xFFF5F7FC); val surfaceL = Color(0xFFFFFFFF); val surfaceHiL = Color(0xFFEBEFF8); val lineL = Color(0xFFDCE2EF)
    val primaryL = Color(0xFF2457E6); val signalL = Color(0xFF0E7490); val textL = Color(0xFF0B1220); val mutedL = Color(0xFF5B6785)
    val goodL = Color(0xFF0B7F58); val warnL = Color(0xFF8F5D12); val badL = Color(0xFFC42B2B)
}

object DnsShapes {
    val small = RoundedCornerShape(10.dp)
    val medium = RoundedCornerShape(16.dp)
    val large = RoundedCornerShape(24.dp)
    val card = RoundedCornerShape(20.dp)
}

/** Space Grotesk (display) and JetBrains Mono (numbers) are bundled variable fonts (OFL). Body uses system sans. */
@OptIn(ExperimentalTextApi::class)
object DnsFonts {
    private fun grotesk(w: Int) = Font(R.font.space_grotesk, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))
    private fun mono(w: Int) = Font(R.font.jetbrains_mono, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))
    val display = FontFamily(grotesk(500), grotesk(600), grotesk(700))
    val mono = FontFamily(mono(400), mono(500))
}

/** Type scale (handoff section 11). */
val DnsTypography = Typography(
    displaySmall = TextStyle(fontFamily = DnsFonts.display, fontSize = 34.sp, lineHeight = 40.sp, fontWeight = FontWeight.Bold),
    headlineSmall = TextStyle(fontFamily = DnsFonts.display, fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold),
    titleLarge = TextStyle(fontFamily = DnsFonts.display, fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontFamily = DnsFonts.display, fontSize = 17.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 15.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum"),
    labelSmall = TextStyle(fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp),
)

/** Mono value styles for stats, IPs, hostnames and ms values. */
object DnsMono {
    val stat = TextStyle(fontFamily = DnsFonts.mono, fontSize = 20.sp, lineHeight = 24.sp, fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum")
    val row = TextStyle(fontFamily = DnsFonts.mono, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum")
}
