package com.wizlabs.dnschanger.vpn

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.VpnService
import android.widget.RemoteViews
import com.wizlabs.dnschanger.MainActivity
import com.wizlabs.dnschanger.R

/**
 * Home-screen widget (2x1, plain RemoteViews). A tap does what the Quick Settings tile does:
 * resume when paused, disconnect when on, connect when off (through the app if Android still needs
 * VPN consent). The click target is chosen when the widget is drawn, so no receiver has to start a
 * foreground service from the background.
 */
class DnsWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val views = build(context, VpnState.status.value)
        ids.forEach { manager.updateAppWidget(it, views) }
    }

    companion object {
        fun refresh(context: Context) {
            runCatching {
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(ComponentName(context, DnsWidget::class.java))
                if (ids.isNotEmpty()) manager.updateAppWidget(ids, build(context, VpnState.status.value))
            }
        }

        private const val ACCENT = 0xFFFFC400.toInt()
        private const val GOOD = 0xFF2BD97C.toInt()
        private const val BAD = 0xFFFF5A4E.toInt()
        private const val MUTED = 0xFF8B93A1.toInt()

        private fun build(context: Context, s: VpnStatus): RemoteViews {
            val v = RemoteViews(context.packageName, R.layout.widget_dns)
            val (label, color) = when (s.phase) {
                Phase.CONNECTED -> R.string.state_protected to GOOD
                Phase.CONNECTING -> R.string.state_connecting to ACCENT
                Phase.RECONNECTING -> R.string.state_reconnecting to ACCENT
                Phase.FAILED -> (if (s.tunnelUp) R.string.state_not_responding else R.string.state_failed) to BAD
                Phase.PAUSED -> R.string.state_paused to ACCENT
                Phase.DISCONNECTED -> R.string.state_not_protected to MUTED
            }
            v.setTextViewText(R.id.widget_status, context.getString(label))
            val sub = when {
                s.phase == Phase.PAUSED -> context.getString(R.string.widget_tap_resume)
                s.tunnelUp || s.phase == Phase.CONNECTING -> s.provider?.name ?: context.getString(R.string.app_name)
                else -> context.getString(R.string.widget_tap_on)
            }
            v.setTextViewText(R.id.widget_sub, sub)
            v.setInt(R.id.widget_icon, "setColorFilter", color)
            v.setOnClickPendingIntent(R.id.widget_root, clickIntent(context, s))
            return v
        }

        private fun clickIntent(context: Context, s: VpnStatus): PendingIntent {
            val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            fun service(action: String) = Intent(context, DnsVpnService::class.java).setAction(action)
            return when {
                s.phase == Phase.PAUSED -> PendingIntent.getForegroundService(context, 10, service(DnsVpnService.ACTION_RESUME), flags)
                s.tunnelUp || s.phase == Phase.CONNECTING -> PendingIntent.getService(context, 11, service(DnsVpnService.ACTION_STOP), flags)
                VpnService.prepare(context) == null ->
                    // No provider extra: the service uses the saved choice (built-in or custom).
                    PendingIntent.getForegroundService(context, 12, service(DnsVpnService.ACTION_CONNECT), flags)
                else -> PendingIntent.getActivity(
                    context, 13,
                    Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_CONNECT, true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
                    flags,
                )
            }
        }
    }
}
