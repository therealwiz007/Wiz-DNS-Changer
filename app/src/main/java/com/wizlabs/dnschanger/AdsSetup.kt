package com.wizlabs.dnschanger

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.wizlabs.ads.AdPalette
import com.wizlabs.ads.AdUnits
import com.wizlabs.ads.AdsConfig
import com.wizlabs.ads.compose.WizBannerAd
import com.wizlabs.ads.compose.WizNativeAdCard
import com.wizlabs.dnschanger.ui.LocalPal
import androidx.compose.ui.graphics.toArgb

/**
 * Ads-ready, ad-SDK-free (house rule 7). The slots below exist and take zero height; [ENABLED] is false and
 * wiz-ads is the 0.3 --no-sdk copy, so nothing loads. Ads by Google AdMob may come in a later release.
 */
object AdsSetup {
    const val ENABLED = false

    data class Slot(val name: String, val format: String, val screen: String)

    val slots = listOf(
        Slot("home", "native", "home"),
        Slot("speed", "native", "speed"),
        Slot("settings", "banner", "settings"),
        Slot("adfree", "rewarded", "settings"),
    )

    /** Screens where a slot may appear at all. */
    val screens = setOf("home", "speed", "settings")

    /** Never any ad here (handoff section 16A). Providers has no slot; its custom editor is a no-ad area. */
    val noAdScreens = setOf("onboarding", "consent", "providers", "health", "privatedns", "privacy", "about", "dialog")

    fun config() = AdsConfig(
        enabled = ENABLED,
        units = AdUnits(),
        adScreens = screens,
        noAdScreens = noAdScreens,
        debug = BuildConfig.DEBUG,
    )

    /** Debug guard: a slot on a no-ad screen is a programming error. */
    fun check(screen: String) {
        if (BuildConfig.DEBUG) check(screen !in noAdScreens) { "Ad slot placed on no-ad screen: $screen" }
    }
}

@Composable
fun HomeAdSlot(modifier: Modifier = Modifier) {
    AdsSetup.check("home")
    val p = LocalPal.current
    WizNativeAdCard("home", AdPalette(p.card.toArgb(), p.line.toArgb(), p.text.toArgb(), p.muted.toArgb(), p.accent.toArgb(), p.onAccent.toArgb()), modifier)
}

@Composable
fun SpeedAdSlot(modifier: Modifier = Modifier) {
    AdsSetup.check("speed")
    val p = LocalPal.current
    WizNativeAdCard("speed", AdPalette(p.card.toArgb(), p.line.toArgb(), p.text.toArgb(), p.muted.toArgb(), p.accent.toArgb(), p.onAccent.toArgb()), modifier)
}

@Composable
fun SettingsAdSlot(modifier: Modifier = Modifier) {
    AdsSetup.check("settings")
    WizBannerAd("settings", modifier)
}
