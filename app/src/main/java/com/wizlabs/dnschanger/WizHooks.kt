package com.wizlabs.dnschanger

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import androidx.compose.ui.graphics.toArgb
import com.wizlabs.ads.AdUnits
import com.wizlabs.ads.AdsConfig
import com.wizlabs.ads.WizAds
import com.wizlabs.dnschanger.ui.DarkPal
import com.wizlabs.dnschanger.ui.LightPal
import com.wizlabs.update.UpdatePalette
import com.wizlabs.update.WizReview
import com.wizlabs.update.WizUpdate

/** UI state read outside Compose (set from the app composable). */
internal object DnsUi {
    /** True while a dialog, onboarding or the speed test is on screen: no update popup then. */
    @Volatile var busy = false
    @Volatile var dark = true
}

internal fun createWizUpdate(activity: Activity): WizUpdate = WizUpdate(activity, object : WizUpdate.Host {
    override fun palette(): UpdatePalette {
        val night = activity.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        val p = if (DnsUi.dark || night == Configuration.UI_MODE_NIGHT_YES) DarkPal else LightPal
        return UpdatePalette(p.card.toArgb(), p.line.toArgb(), p.text.toArgb(), p.muted.toArgb(), p.accent.toArgb(), p.onAccent.toArgb(), 20)
    }
    override fun mayPromptNow() = !DnsUi.busy
    override fun appName() = "Wiz DNS Changer"
    override fun restartNote(): String? = activity.getString(R.string.update_restart_note)
}, BuildConfig.DEBUG)

/** Review card: 5 successful connects on 3 or more active days, never in the same process as the update popup. */
internal fun askForReview(activity: Activity) = WizReview.maybeAsk(activity, 5, 3, WizUpdate.wasShownThisProcess())

internal fun reviewEvent(context: Context, key: String) = WizReview.event(context, key)

/**
 * Ads (WIZ_ADS_PLAN.md): one bottom banner on Home and Providers only; none on the speed test,
 * health, settings or while connecting. Switched off in this release (BuildConfig.WIZ_ADS_ENABLED
 * = false), so no consent form, no SDK init and no ad request ever happen.
 */
internal fun installAds(context: Context) = WizAds.install(
    context,
    AdsConfig(
        enabled = BuildConfig.WIZ_ADS_ENABLED,
        units = AdUnits(banner = BuildConfig.AD_BANNER.ifEmpty { null }),
        adScreens = setOf("home", "providers"),
        noAdScreens = setOf("speed", "settings", "health", "privatedns", "privacy", "about", "onboarding"),
        admobAppId = BuildConfig.ADMOB_APP_ID,
        debug = BuildConfig.DEBUG,
    ),
)
