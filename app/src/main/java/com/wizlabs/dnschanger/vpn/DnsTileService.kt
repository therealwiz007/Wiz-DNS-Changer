package com.wizlabs.dnschanger.vpn

import android.app.PendingIntent
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.wizlabs.dnschanger.MainActivity
import com.wizlabs.dnschanger.R
import com.wizlabs.dnschanger.data.Settings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** Quick Settings tile: one tap connects with the selected provider or disconnects. */
class DnsTileService : TileService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var watch: Job? = null

    override fun onStartListening() {
        watch?.cancel()
        watch = scope.launch { VpnState.status.collect { render(it) } }
    }

    override fun onStopListening() {
        watch?.cancel(); watch = null
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    override fun onClick() {
        val s = VpnState.status.value
        if (s.phase == Phase.PAUSED) {
            DnsVpnService.resume(this)
            return
        }
        if (s.tunnelUp || s.phase == Phase.CONNECTING) {
            DnsVpnService.disconnect(this)
            return
        }
        if (VpnService.prepare(this) != null) {
            // Consent is a system dialog that needs an activity: open the app, which asks and connects.
            val i = Intent(this, MainActivity::class.java).putExtra(MainActivity.EXTRA_CONNECT, true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (Build.VERSION.SDK_INT >= 34) {
                startActivityAndCollapse(PendingIntent.getActivity(this, 2, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
            } else {
                @Suppress("DEPRECATION", "StartActivityAndCollapseDeprecated")
                startActivityAndCollapse(i)
            }
            return
        }
        scope.launch { DnsVpnService.connect(this@DnsTileService, Settings.get(this@DnsTileService).current().provider) }
    }

    private fun render(s: VpnStatus) {
        val tile = qsTile ?: return
        tile.state = if (s.tunnelUp || s.phase == Phase.CONNECTING) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = getString(R.string.tile_label)
        if (Build.VERSION.SDK_INT >= 29) {
            tile.subtitle = when (s.phase) {
                Phase.CONNECTED -> s.provider?.name ?: getString(R.string.tile_on)
                Phase.CONNECTING -> getString(R.string.n_connecting)
                Phase.RECONNECTING -> getString(R.string.n_reconnecting)
                Phase.FAILED -> getString(if (s.tunnelUp) R.string.tile_not_responding else R.string.tile_off)
                Phase.DISCONNECTED -> getString(R.string.tile_off)
                Phase.PAUSED -> getString(R.string.tile_paused)
            }
        }
        tile.updateTile()
    }
}
