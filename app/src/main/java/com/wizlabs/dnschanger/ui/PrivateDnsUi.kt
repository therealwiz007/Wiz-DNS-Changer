package com.wizlabs.dnschanger.ui

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings as SystemSettings
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wizlabs.dnschanger.R
import com.wizlabs.dnschanger.dns.DnsProvider
import com.wizlabs.dnschanger.ui.theme.DnsMono

/** Copies [text] to the clipboard (Android 13+ shows its own confirmation, older versions get a toast). */
fun copyToClipboard(ctx: Context, text: String) {
    ctx.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText(ctx.getString(R.string.pd_clip_label), text))
    if (Build.VERSION.SDK_INT < 33) Toast.makeText(ctx, ctx.getString(R.string.pd_copied, text), Toast.LENGTH_SHORT).show()
}

/**
 * Android has no public intent for the Private DNS dialog. Try the Private DNS action first (some
 * OEMs handle it), then the network settings, then wireless settings, then the main Settings app.
 * Every start is wrapped, so a missing screen never crashes. Returns true if some screen opened.
 */
fun openPrivateDnsSettings(ctx: Context): Boolean {
    val tries = listOf(
        "android.settings.PRIVATE_DNS_SETTINGS",
        "android.settings.NETWORK_AND_INTERNET_SETTINGS",
        SystemSettings.ACTION_WIRELESS_SETTINGS,
        SystemSettings.ACTION_SETTINGS,
    )
    for (action in tries) {
        try {
            ctx.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return true
        } catch (_: ActivityNotFoundException) {
        } catch (_: SecurityException) {
        } catch (_: RuntimeException) {
        }
    }
    return false
}

/** The hostname in mono with Copy and "Open Private DNS settings" buttons. */
@Composable
fun HostnameActions(provider: DnsProvider, modifier: Modifier = Modifier) {
    val p = LocalPal.current
    val ctx = LocalContext.current
    Column(modifier.fillMaxWidth()) {
        Text(provider.dotHost, style = DnsMono.row.copy(fontSize = androidx.compose.ui.unit.TextUnit(17f, androidx.compose.ui.unit.TextUnitType.Sp)), color = p.text)
        Gap(10.dp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PrimaryButton(stringResource(R.string.copy)) { copyToClipboard(ctx, provider.dotHost) }
            GhostButton(stringResource(R.string.pd_open_settings), color = p.accentText) { openPrivateDnsSettings(ctx) }
        }
    }
}

/** The three setup steps. */
@Composable
fun PrivateDnsSteps(modifier: Modifier = Modifier) {
    val p = LocalPal.current
    Column(modifier.fillMaxWidth()) {
        listOf(R.string.pd_step1, R.string.pd_step2, R.string.pd_step3).map { stringResource(it) }.forEachIndexed { i, t ->
            Row(Modifier.padding(vertical = 5.dp)) {
                Box(Modifier.size(24.dp).clip(CircleShape).background(p.cardHi), contentAlignment = Alignment.Center) {
                    Text("${i + 1}", style = MaterialTheme.typography.labelMedium, color = p.accentText)
                }
                Spacer(Modifier.width(10.dp))
                Text(t, style = MaterialTheme.typography.bodyMedium, color = p.text)
            }
        }
    }
}
