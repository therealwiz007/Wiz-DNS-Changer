package com.wizlabs.dnschanger.vpn

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.service.quicksettings.TileService
import android.system.ErrnoException
import android.system.Os
import android.system.OsConstants
import android.system.StructPollfd
import android.util.Log
import androidx.core.content.ContextCompat
import com.wizlabs.dnschanger.BuildConfig
import com.wizlabs.dnschanger.MainActivity
import com.wizlabs.dnschanger.R
import com.wizlabs.dnschanger.data.Settings
import com.wizlabs.dnschanger.dns.DnsError
import com.wizlabs.dnschanger.dns.DnsProvider
import com.wizlabs.dnschanger.dns.DnsWire
import com.wizlabs.dnschanger.dns.DohClient
import com.wizlabs.dnschanger.dns.DohException
import com.wizlabs.dnschanger.dns.Providers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.io.FileDescriptor
import java.io.IOException
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import javax.net.SocketFactory

/**
 * DNS-only local VPN. The tunnel owns two virtual DNS server addresses (one IPv4, one IPv6) and
 * routes nothing else, so all other traffic keeps using the normal network untouched. Every UDP
 * query sent to those addresses is forwarded to the selected provider over DNS-over-HTTPS and the
 * answer is written back as a UDP reply.
 *
 * Loop prevention: upstream sockets are protect()ed (they bypass the tunnel) and the provider
 * hostname is resolved on the underlying network, with bootstrap IPs as a fallback, so the app's
 * own lookups never depend on the tunnel they serve.
 */
class DnsVpnService : VpnService() {

    companion object {
        private const val TAG = "WizDns"
        const val ACTION_CONNECT = "com.wizlabs.dnschanger.CONNECT"
        const val ACTION_STOP = "com.wizlabs.dnschanger.STOP"
        const val ACTION_PAUSE = "com.wizlabs.dnschanger.PAUSE"
        const val ACTION_RESUME = "com.wizlabs.dnschanger.RESUME"
        const val EXTRA_PROVIDER = "provider"
        const val EXTRA_MINUTES = "minutes"
        val PAUSE_MINUTES = intArrayOf(5, 15, 60)

        private const val V4_ADDR = "10.111.222.1"
        private const val V4_DNS = "10.111.222.2"
        private const val V6_ADDR = "fd77:697a:646e::1"
        private const val V6_DNS = "fd77:697a:646e::2"
        private const val MTU = 1500
        private const val MAX_IN_FLIGHT = 256
        private const val FAILS_BEFORE_WARNING = 4
        private const val SPARK_POINTS = 24
        private const val NOTIFICATION_ID = 7
        private const val CHANNEL = "connection"

        private val PROBE_NAMES = listOf("www.google.com", "www.wikipedia.org", "www.cloudflare.com", "example.com")

        /** Connects (or switches) to [provider]. The caller must have VPN consent: see VpnService.prepare(). */
        fun connect(context: Context, provider: DnsProvider) {
            val i = Intent(context, DnsVpnService::class.java).setAction(ACTION_CONNECT).putExtra(EXTRA_PROVIDER, provider.id)
            ContextCompat.startForegroundService(context, i)
        }

        /** Turns protection off for [minutes], then back on by itself. Ignored when not connected or under lockdown. */
        fun pause(context: Context, minutes: Int) {
            val s = VpnState.status.value
            if (!s.tunnelUp || !s.pauseAllowed) return
            ContextCompat.startForegroundService(context, Intent(context, DnsVpnService::class.java).setAction(ACTION_PAUSE).putExtra(EXTRA_MINUTES, minutes))
        }

        /** Ends a pause now (also what the pause alarm sends). */
        fun resume(context: Context) {
            ContextCompat.startForegroundService(context, Intent(context, DnsVpnService::class.java).setAction(ACTION_RESUME))
        }

        fun disconnect(context: Context) {
            if (!VpnState.status.value.tunnelUp && VpnState.status.value.phase == Phase.DISCONNECTED) return
            context.startService(Intent(context, DnsVpnService::class.java).setAction(ACTION_STOP))
        }

        private fun debug(msg: String) { if (BuildConfig.DEBUG) Log.d(TAG, msg) }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val queryDispatcher = Dispatchers.IO.limitedParallelism(32)

    // ---- session state (one active session at most) ----
    private var session: CoroutineScope? = null
    private var tun: ParcelFileDescriptor? = null
    private var reader: Thread? = null
    private var wakeWrite: FileDescriptor? = null
    @Volatile private var client: DohClient? = null
    private var probeJob: Job? = null
    private val writeLock = Any()
    private val inFlight = AtomicInteger()
    private val consecutiveFailures = AtomicInteger()
    private val answered = AtomicLong()
    private val failed = AtomicLong()
    private val lastPublish = AtomicLong()
    private val latency = LatencyWindow()

    private val dnsV4: ByteArray = InetAddress.getByName(V4_DNS).address
    private val dnsV6: ByteArray = InetAddress.getByName(V6_DNS).address

    // ---- network tracking ----
    private val cm by lazy { getSystemService(ConnectivityManager::class.java) }
    private val networks = ConcurrentHashMap<Network, NetworkCapabilities>()
    @Volatile private var underlying: Network? = null
    private var netCallback: ConnectivityManager.NetworkCallback? = null
    private var reevaluateJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
        serviceScope.launch {
            VpnState.status.map { Triple(it.phase, it.provider?.id, it.tunnelUp) }.distinctUntilChanged().collect {
                if (it.third || it.first == Phase.CONNECTING || it.first == Phase.PAUSED) notifyStatus()
                requestTileUpdate()
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            userStop()
            return START_NOT_STICKY
        }
        // Started with startForegroundService(): go foreground right away, before any slow work.
        if (!goForeground()) return START_NOT_STICKY
        when (intent?.action) {
            ACTION_PAUSE -> { pause(intent.getIntExtra(EXTRA_MINUTES, 15)); return START_STICKY }
            ACTION_RESUME -> { serviceScope.launch { resume() }; return START_STICKY }
        }
        val requested = intent?.getStringExtra(EXTRA_PROVIDER)
        serviceScope.launch {
            val settings = Settings.get(this@DnsVpnService)
            if (intent == null || intent.action == SERVICE_INTERFACE) {
                // System restart (START_STICKY) or Always-on VPN: resume only if the user left it on,
                // or the system explicitly asked (Always-on).
                val s = settings.current()
                if (intent == null && !s.wantConnected) { shutdown(null); return@launch }
                settings.setWantConnected(true)
                connectOrSwitch(s.provider)
            } else {
                settings.setWantConnected(true)
                val cur = settings.current()
                connectOrSwitch(if (requested == null) cur.provider else Providers.byId(requested, cur.custom))
            }
        }
        return START_STICKY
    }

    override fun onRevoke() {
        debug("revoked")
        serviceScope.launch { Settings.get(this@DnsVpnService).setWantConnected(false) }
        shutdown(DnsError.REVOKED)
    }

    override fun onDestroy() {
        teardown()
        VpnState.set { if (it.phase == Phase.DISCONNECTED) it else it.copy(phase = Phase.DISCONNECTED, tunnelUp = false, connectedSince = 0) }
        serviceScope.cancel()
        requestTileUpdate()
        super.onDestroy()
    }

    // ------------------------------------------------------------------ lifecycle

    private fun userStop() {
        serviceScope.launch { Settings.get(this@DnsVpnService).setWantConnected(false) }
        shutdown(null)
    }

    /** Ends the session, publishes DISCONNECTED (with [error] if any) and stops the service. */
    private fun shutdown(error: DnsError?) {
        cancelResumeAlarm()
        teardown()
        VpnState.set { VpnStatus(phase = if (error != null && error != DnsError.REVOKED) Phase.FAILED else Phase.DISCONNECTED, provider = it.provider, error = error, net = it.net) }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    /** Pause = tunnel down, service stays in the foreground, an inexact alarm brings protection back. */
    private fun pause(minutes: Int) {
        val s = VpnState.status.value
        if (s.phase == Phase.PAUSED) return
        if (tun == null || !s.pauseAllowed) { if (tun == null) shutdown(null); return }
        val ms = minutes.coerceIn(1, 60) * 60_000L
        val until = SystemClock.elapsedRealtime() + ms
        val provider = s.provider
        teardown()
        VpnState.set { VpnStatus(phase = Phase.PAUSED, provider = provider, net = it.net, pausedUntil = until, pauseAllowed = true) }
        val am = getSystemService(AlarmManager::class.java)
        runCatching { am.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, until, resumeIntent()) }
    }

    private suspend fun resume() {
        cancelResumeAlarm()
        val s = VpnState.status.value
        if (tun != null && s.phase != Phase.PAUSED) return
        val settings = Settings.get(this).current()
        if (s.phase != Phase.PAUSED && !settings.wantConnected) { shutdown(null); return }
        connect(settings.provider)
    }

    private fun resumeIntent(): PendingIntent = PendingIntent.getForegroundService(
        this, 3, Intent(this, DnsVpnService::class.java).setAction(ACTION_RESUME), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun cancelResumeAlarm() {
        runCatching { getSystemService(AlarmManager::class.java).cancel(resumeIntent()) }
    }

    private fun connectOrSwitch(provider: DnsProvider) {
        val s = VpnState.status.value
        if (tun != null) {
            if (s.provider?.id == provider.id && s.phase != Phase.FAILED) return
            switchProvider(provider)
            return
        }
        connect(provider)
    }

    private fun connect(provider: DnsProvider) {
        VpnState.set { VpnStatus(phase = Phase.CONNECTING, provider = provider, net = it.net) }
        if (prepare(this) != null) { shutdown(DnsError.PERMISSION_DENIED); return }
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO).also { session = it }
        startNetworkWatch()
        val pfd = try {
            Builder()
                .setSession("Wiz DNS Changer")
                .setMtu(MTU)
                .addAddress(V4_ADDR, 30).addRoute(V4_DNS, 32).addDnsServer(V4_DNS)
                .addAddress(V6_ADDR, 126).addRoute(V6_DNS, 128).addDnsServer(V6_DNS)
                .setConfigureIntent(openAppIntent())
                .apply { if (Build.VERSION.SDK_INT >= 29) setMetered(false) }
                .establish()
        } catch (e: Exception) {
            debug("establish failed: $e"); null
        }
        if (pfd == null) { shutdown(DnsError.PERMISSION_DENIED); return }
        tun = pfd
        underlying?.let { setUnderlyingNetworks(arrayOf(it)) }
        client = newClient(provider)
        latency.clear(); answered.set(0); failed.set(0); consecutiveFailures.set(0)
        startReader(pfd, scope)
        val lockdown = Build.VERSION.SDK_INT >= 29 && isLockdownEnabled
        VpnState.set { it.copy(tunnelUp = true, pauseAllowed = !lockdown) }
        verify(initial = true)
    }

    private fun switchProvider(provider: DnsProvider) {
        debug("switch to ${provider.id}")
        val old = client
        client = newClient(provider)
        old?.close()
        latency.clear(); consecutiveFailures.set(0)
        VpnState.set { it.copy(phase = Phase.RECONNECTING, provider = provider, error = null, testLatencyMs = null, medianLatencyMs = null) }
        verify(initial = false)
    }

    private fun teardown() {
        probeJob?.cancel(); probeJob = null
        reevaluateJob?.cancel(); reevaluateJob = null
        wakeWrite?.let { fd -> runCatching { Os.write(fd, byteArrayOf(1), 0, 1) } }
        reader?.let { runCatching { it.join(800) } }
        reader = null
        wakeWrite?.let { runCatching { Os.close(it) } }; wakeWrite = null
        tun?.let { runCatching { it.close() } }; tun = null
        client?.close(); client = null
        session?.cancel(); session = null
        netCallback?.let { runCatching { cm.unregisterNetworkCallback(it) } }; netCallback = null
        networks.clear(); underlying = null
        inFlight.set(0)
    }

    /**
     * Real resolver test through the selected provider. A failed first connect tears the tunnel
     * down so a broken provider can never cut the phone off; later failures keep the tunnel and
     * show "DNS not responding" until queries work again or the user acts.
     */
    private fun verify(initial: Boolean) {
        probeJob?.cancel()
        val scope = session ?: return
        probeJob = scope.launch {
            val delays = longArrayOf(0, 1500, 4000)
            var lastError = DnsError.PROVIDER_UNAVAILABLE
            for (d in delays) {
                delay(d)
                if (underlying == null && networks.isEmpty()) {
                    VpnState.set { it.copy(phase = Phase.RECONNECTING, error = DnsError.NO_INTERNET) }
                    return@launch // the network callback calls verify() again when a network appears
                }
                val c = client ?: return@launch
                try {
                    // First query opens the TLS connection; the second one is the real resolver timing.
                    c.query(DnsWire.buildQuery((1..0xFFFF).random(), "example.com", DnsWire.TYPE_A))
                    val start = SystemClock.elapsedRealtime()
                    c.query(DnsWire.buildQuery((1..0xFFFF).random(), PROBE_NAMES.random(), DnsWire.TYPE_A))
                    val ms = SystemClock.elapsedRealtime() - start
                    latency.add(ms)
                    VpnState.set {
                        it.copy(
                            phase = Phase.CONNECTED, error = null, testLatencyMs = ms,
                            connectedSince = if (it.connectedSince == 0L) SystemClock.elapsedRealtime() else it.connectedSince,
                            medianLatencyMs = latency.median(),
                        )
                    }
                    return@launch
                } catch (e: DohException) {
                    lastError = e.kind
                    debug("probe failed: ${e.kind}")
                }
            }
            if (initial) {
                launch(Dispatchers.Main) {
                    Settings.get(this@DnsVpnService).setWantConnected(false)
                    shutdown(lastError)
                }
            } else {
                VpnState.set { it.copy(phase = Phase.FAILED, error = lastError, testLatencyMs = null) }
            }
        }
    }

    // ------------------------------------------------------------------ tunnel I/O

    private fun startReader(pfd: ParcelFileDescriptor, scope: CoroutineScope) {
        val pipe = Os.pipe()
        wakeWrite = pipe[1]
        val wakeRead = pipe[0]
        reader = Thread({
            val fd = pfd.fileDescriptor
            val buf = ByteArray(MTU + 100)
            val tunPoll = StructPollfd().apply { this.fd = fd; events = OsConstants.POLLIN.toShort() }
            val wakePoll = StructPollfd().apply { this.fd = wakeRead; events = OsConstants.POLLIN.toShort() }
            val fds = arrayOf(tunPoll, wakePoll)
            try {
                while (true) {
                    try {
                        Os.poll(fds, -1)
                    } catch (e: ErrnoException) {
                        if (e.errno == OsConstants.EINTR) continue else break
                    }
                    if (wakePoll.revents.toInt() != 0) break
                    val ev = tunPoll.revents.toInt()
                    if (ev and (OsConstants.POLLERR or OsConstants.POLLHUP or OsConstants.POLLNVAL) != 0) break
                    if (ev and OsConstants.POLLIN == 0) continue
                    val n = try {
                        Os.read(fd, buf, 0, buf.size)
                    } catch (e: ErrnoException) {
                        if (e.errno == OsConstants.EAGAIN || e.errno == OsConstants.EINTR) continue else break
                    }
                    if (n <= 0) continue
                    val pkt = IpPacket.parseUdp(buf, n) ?: continue
                    if (pkt.dstPort != 53) continue
                    if (!(pkt.dst.contentEquals(dnsV4) || pkt.dst.contentEquals(dnsV6))) continue
                    if (inFlight.incrementAndGet() > MAX_IN_FLIGHT) { inFlight.decrementAndGet(); continue }
                    scope.launch(queryDispatcher) {
                        try { handle(pkt, fd) } finally { inFlight.decrementAndGet() }
                    }
                }
            } finally {
                runCatching { Os.close(wakeRead) }
            }
            debug("reader stopped")
        }, "wiz-dns-tun").apply { isDaemon = true; start() }
    }

    private suspend fun handle(pkt: UdpPacket, fd: FileDescriptor) {
        val q = pkt.payload
        if (q.size < 12) return
        val answer: ByteArray = if (!DnsWire.isPlainQuery(q)) {
            DnsWire.servfail(q)
        } else {
            val c = client
            if (c == null || (underlying == null && networks.isEmpty())) DnsWire.servfail(q)
            else {
                val start = SystemClock.elapsedRealtime()
                try {
                    c.query(q).also { onAnswered(SystemClock.elapsedRealtime() - start) }
                } catch (e: DohException) {
                    onFailed(e.kind)
                    DnsWire.servfail(q)
                }
            }
        }
        val room = MTU - (if (pkt.ipv6) 48 else 28)
        val fitted = DnsWire.fitToSize(answer, minOf(DnsWire.clientUdpSize(q), room))
        val reply = IpPacket.buildReply(pkt, fitted)
        synchronized(writeLock) {
            try {
                Os.write(fd, reply, 0, reply.size)
            } catch (_: ErrnoException) {
            } catch (_: IOException) {
            }
        }
    }

    private fun onAnswered(ms: Long) {
        latency.add(ms)
        answered.incrementAndGet()
        consecutiveFailures.set(0)
        val s = VpnState.status.value
        if (s.phase == Phase.FAILED && s.tunnelUp) {
            VpnState.set { it.copy(phase = Phase.CONNECTED, error = null, connectedSince = if (it.connectedSince == 0L) SystemClock.elapsedRealtime() else it.connectedSince) }
        }
        publishStats()
    }

    private fun onFailed(kind: DnsError) {
        failed.incrementAndGet()
        val n = consecutiveFailures.incrementAndGet()
        val s = VpnState.status.value
        if (n >= FAILS_BEFORE_WARNING && s.phase == Phase.CONNECTED && underlying != null) {
            VpnState.set { it.copy(phase = Phase.FAILED, error = kind) }
        }
        publishStats()
    }

    /** At most one state update per second, however many queries run. */
    private fun publishStats() {
        val now = SystemClock.elapsedRealtime()
        val last = lastPublish.get()
        if (now - last < 1000 || !lastPublish.compareAndSet(last, now)) return
        VpnState.set { it.copy(medianLatencyMs = latency.median(), answered = answered.get(), failed = failed.get(), recentMs = latency.recent(SPARK_POINTS)) }
    }

    private fun newClient(provider: DnsProvider) = DohClient(
        provider,
        socketFactory = ProtectedSocketFactory(this),
        resolve = { host -> underlying?.getAllByName(host)?.toList().orEmpty() },
    )

    // ------------------------------------------------------------------ networks

    private fun startNetworkWatch() {
        if (netCallback != null) return
        // Default requests carry NOT_VPN, so only real networks (Wi-Fi, mobile, Ethernet) are reported.
        val request = NetworkRequest.Builder().addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET).build()
        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                val old = networks.put(network, caps)
                // Signal-strength updates arrive often; only transport or validation changes matter.
                if (old == null || key(old) != key(caps)) scheduleReevaluate()
            }

            override fun onLost(network: Network) {
                networks.remove(network)
                scheduleReevaluate()
            }
        }
        netCallback = cb
        runCatching { cm.registerNetworkCallback(request, cb) }
        // Seed with what is there now so the first connect doesn't wait for a callback.
        cm.allNetworks.forEach { n ->
            val caps = cm.getNetworkCapabilities(n) ?: return@forEach
            if (!caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) networks[n] = caps
        }
        applyBest(pickBest())
    }

    private fun key(c: NetworkCapabilities) = Pair(transportOf(c), c.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED))

    private fun scheduleReevaluate() {
        reevaluateJob?.cancel()
        reevaluateJob = serviceScope.launch {
            delay(400) // debounce bursts (Wi-Fi hand-over fires several callbacks)
            applyBest(pickBest())
        }
    }

    private fun pickBest(): Network? = networks.entries.maxByOrNull { (_, c) ->
        val validated = if (c.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)) 10 else 0
        val transport = when (transportOf(c)) { NetType.ETHERNET -> 3; NetType.WIFI -> 2; NetType.MOBILE -> 1; else -> 0 }
        validated + transport
    }?.key

    private fun applyBest(best: Network?) {
        val previous = underlying
        underlying = best
        val caps = best?.let { networks[it] }
        val type = caps?.let(::transportOf) ?: NetType.NONE
        val privateDns = best != null && Build.VERSION.SDK_INT >= 28 &&
            cm.getLinkProperties(best)?.let { it.isPrivateDnsActive && it.privateDnsServerName != null } == true
        VpnState.set { it.copy(net = type, privateDnsOverride = privateDns) }
        if (tun == null) return
        setUnderlyingNetworks(best?.let { arrayOf(it) })
        when {
            best == null -> VpnState.set { it.copy(phase = Phase.RECONNECTING, error = DnsError.NO_INTERNET) }
            previous != best -> {
                debug("network changed -> $type")
                client?.resetConnections()
                if (VpnState.status.value.phase != Phase.CONNECTING) VpnState.set { it.copy(phase = Phase.RECONNECTING, error = null) }
                verify(initial = VpnState.status.value.connectedSince == 0L && VpnState.status.value.phase == Phase.CONNECTING)
            }
        }
    }

    private fun transportOf(c: NetworkCapabilities) = when {
        c.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> NetType.WIFI
        c.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> NetType.MOBILE
        c.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> NetType.ETHERNET
        else -> NetType.OTHER
    }

    // ------------------------------------------------------------------ notification + tile

    private fun createChannel() {
        val nm = getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CHANNEL) == null) {
            nm.createNotificationChannel(NotificationChannel(CHANNEL, getString(R.string.channel_name), NotificationManager.IMPORTANCE_LOW).apply {
                description = getString(R.string.channel_desc)
                setShowBadge(false)
            })
        }
    }

    private fun openAppIntent(): PendingIntent = PendingIntent.getActivity(
        this, 0, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun buildNotification(): Notification {
        val s = VpnState.status.value
        val name = s.provider?.name ?: "Wiz DNS"
        val text = when (s.phase) {
            Phase.CONNECTED -> getString(R.string.n_connected)
            Phase.CONNECTING -> getString(R.string.n_connecting)
            Phase.RECONNECTING -> getString(if (s.error == DnsError.NO_INTERNET) R.string.n_waiting else R.string.n_reconnecting)
            Phase.FAILED -> getString(R.string.n_failed)
            Phase.DISCONNECTED -> getString(R.string.n_disconnected)
            Phase.PAUSED -> {
                val back = System.currentTimeMillis() + (s.pausedUntil - SystemClock.elapsedRealtime()).coerceAtLeast(0)
                getString(R.string.n_paused, java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT).format(java.util.Date(back)))
            }
        }
        val stop = PendingIntent.getService(
            this, 1, Intent(this, DnsVpnService::class.java).setAction(ACTION_STOP), PendingIntent.FLAG_IMMUTABLE,
        )
        val b = Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_dns)
            .setContentTitle(getString(R.string.n_title, name))
            .setContentText(text)
            .setContentIntent(openAppIntent())
            .setOngoing(true)
            .setShowWhen(false)
            .setCategory(Notification.CATEGORY_SERVICE)
        if (s.phase == Phase.PAUSED) {
            b.addAction(Notification.Action.Builder(null, getString(R.string.resume), resumeIntent()).build())
        } else if (s.phase == Phase.CONNECTED && s.pauseAllowed) {
            val pause = PendingIntent.getService(
                this, 4, Intent(this, DnsVpnService::class.java).setAction(ACTION_PAUSE).putExtra(EXTRA_MINUTES, 15), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            b.addAction(Notification.Action.Builder(null, getString(R.string.pause_15), pause).build())
        }
        return b.addAction(Notification.Action.Builder(null, getString(R.string.disconnect), stop).build()).build()
    }

    /** True when the service is in the foreground. VPN apps qualify for the systemExempted type. */
    private fun goForeground(): Boolean = try {
        if (Build.VERSION.SDK_INT >= 34) startForeground(NOTIFICATION_ID, buildNotification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_SYSTEM_EXEMPTED)
        else startForeground(NOTIFICATION_ID, buildNotification())
        true
    } catch (e: Exception) {
        debug("startForeground failed: $e")
        VpnState.set { it.copy(phase = Phase.FAILED, error = DnsError.PERMISSION_DENIED, tunnelUp = false) }
        stopSelf()
        false
    }

    private fun notifyStatus() {
        if (tun == null && VpnState.status.value.phase.let { it != Phase.CONNECTING && it != Phase.PAUSED }) return
        runCatching { getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, buildNotification()) }
    }

    private fun requestTileUpdate() {
        runCatching { TileService.requestListeningState(this, ComponentName(this, DnsTileService::class.java)) }
        DnsWidget.refresh(this)
    }
}

/**
 * Sockets that bypass the tunnel. Reading a socket option first forces the platform to create the
 * file descriptor, which protect() needs before connect() (same trick as Network.bindSocket()).
 */
internal class ProtectedSocketFactory(private val vpn: VpnService) : SocketFactory() {
    override fun createSocket(): Socket = Socket().also {
        it.reuseAddress
        if (!vpn.protect(it)) { it.close(); throw IOException("protect failed") }
    }

    override fun createSocket(host: String, port: Int): Socket = createSocket().apply { connect(InetSocketAddress(host, port)) }
    override fun createSocket(host: String, port: Int, localHost: InetAddress?, localPort: Int): Socket =
        createSocket().apply { bind(InetSocketAddress(localHost, localPort)); connect(InetSocketAddress(host, port)) }
    override fun createSocket(host: InetAddress, port: Int): Socket = createSocket().apply { connect(InetSocketAddress(host, port)) }
    override fun createSocket(address: InetAddress, port: Int, localAddress: InetAddress?, localPort: Int): Socket =
        createSocket().apply { bind(InetSocketAddress(localAddress, localPort)); connect(InetSocketAddress(address, port)) }
}
