package com.prade.prismbrowser.vpn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import com.prade.prismbrowser.MainActivity
import com.prade.prismbrowser.R
import com.prade.prismbrowser.model.DohProvider
import com.prade.prismbrowser.privacy.TrackerBlocklist
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URL
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Mode 2 Embedded Privacy Shield (Zero-Server Local DNS Filtering):
 * Intercepts DNS packets on 10.111.222.2/32, blocks tracker domains locally, and forwards
 * clean DNS queries over IP-literal DoH (no DNS deadlock) with protected UDP DNS fallback.
 * Note: Keeps your real public IP for full speed; use Tor Onion VPN or WireGuard to change IP.
 */
class PrismLocalDnsVpnService : VpnService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val running = AtomicBoolean(false)
    private var tunInterface: ParcelFileDescriptor? = null
    private var provider: DohProvider = DohProvider.CLOUDFLARE

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopVpn()
            return START_NOT_STICKY
        }

        val providerName = intent?.getStringExtra(EXTRA_DOH_PROVIDER) ?: DohProvider.CLOUDFLARE.name
        provider = runCatching { DohProvider.valueOf(providerName) }.getOrDefault(DohProvider.CLOUDFLARE)
        val browserOnly = intent?.getBooleanExtra(EXTRA_BROWSER_ONLY, true) ?: true

        startForegroundNotification(provider.label)
        startTunnel(browserOnly)
        return START_STICKY
    }

    private fun startTunnel(browserOnly: Boolean) {
        if (running.getAndSet(true)) return

        val builder = Builder()
            .setSession("Prism Local DoH Shield")
            .addAddress(LOCAL_TUN_IP, 32)
            .addRoute(VIRTUAL_DNS_IP, 32)
            .addDnsServer(VIRTUAL_DNS_IP)
            .setMtu(1500)

        if (browserOnly) {
            runCatching { builder.addAllowedApplication(packageName) }
        }

        tunInterface = builder.establish()
        val pfd = tunInterface
        if (pfd == null) {
            running.set(false)
            _isRunning.value = false
            stopSelf()
            return
        }

        _isRunning.value = true
        scope.launch {
            runPacketLoop(pfd)
        }
    }

    private fun runPacketLoop(pfd: ParcelFileDescriptor) {
        val input = FileInputStream(pfd.fileDescriptor)
        val output = FileOutputStream(pfd.fileDescriptor)
        val packet = ByteArray(4096)

        try {
            while (running.get()) {
                val len = input.read(packet)
                if (len <= 0) {
                    if (!running.get()) break
                    continue
                }
                val parsed = DnsPacketCodec.parseIpv4UdpDns(packet, len) ?: continue

                scope.launch {
                    val domain = parsed.queryDomain
                    val isBlocked = domain != null && TrackerBlocklist.matchTracker(domain, null) != null
                    val dnsReply = if (isBlocked) {
                        blockedCounter.incrementAndGet()
                        _blockedQueries.value = blockedCounter.get()
                        DnsPacketCodec.buildNxDomainDnsResponse(parsed.dnsPayload)
                    } else {
                        resolveViaDohIp(parsed.dnsPayload)
                            ?: resolveViaProtectedUdp(parsed.dnsPayload)
                            ?: DnsPacketCodec.buildNxDomainDnsResponse(parsed.dnsPayload)
                    }

                    val ipPacket = DnsPacketCodec.wrapDnsReplyAsIpv4Udp(parsed, dnsReply)
                    synchronized(output) {
                        runCatching { output.write(ipPacket) }
                    }
                }
            }
        } catch (_: Exception) {
            // Expected when TUN descriptor closes
        } finally {
            runCatching { input.close() }
            runCatching { output.close() }
        }
    }

    /**
     * Connects to the DoH provider by IP literal (e.g. https://1.1.1.1/dns-query) so no
     * recursive DNS lookup is ever triggered through the TUN interface.
     */
    private fun resolveViaDohIp(dnsQuery: ByteArray): ByteArray? {
        return runCatching {
            val conn = (URL(provider.endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 3000
                readTimeout = 3000
                setRequestProperty("Content-Type", "application/dns-message")
                setRequestProperty("Accept", "application/dns-message")
            }
            try {
                conn.outputStream.use { it.write(dnsQuery) }
                if (conn.responseCode !in 200..299) return null
                conn.inputStream.use { it.readBytes() }
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }

    /**
     * Fallback using VpnService.protect(DatagramSocket) so UDP DNS bypasses the TUN cleanly
     * if DoH HTTPS over IP is blocked by the carrier/router.
     */
    private fun resolveViaProtectedUdp(dnsQuery: ByteArray): ByteArray? {
        return runCatching {
            DatagramSocket().use { socket ->
                if (!protect(socket)) return null
                socket.soTimeout = 3000
                val addr = InetAddress.getByName(provider.dnsIp)
                val outPacket = DatagramPacket(dnsQuery, dnsQuery.size, addr, 53)
                socket.send(outPacket)

                val respBuf = ByteArray(2048)
                val inPacket = DatagramPacket(respBuf, respBuf.size)
                socket.receive(inPacket)
                respBuf.copyOfRange(0, inPacket.length)
            }
        }.getOrNull()
    }

    private fun startForegroundNotification(providerLabel: String) {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Prism VPN Shield",
                NotificationManager.IMPORTANCE_LOW,
            )
            manager.createNotificationChannel(channel)
        }

        val launchIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("Prism Local DoH Shield Active")
            .setContentText("DNS filtering via $providerLabel")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentIntent(launchIntent)
            .setOngoing(true)
            .build()

        startForeground(NOTIFICATION_ID, notification)
    }

    private fun stopVpn() {
        running.set(false)
        _isRunning.value = false
        runCatching { tunInterface?.close() }
        tunInterface = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onRevoke() {
        stopVpn()
        super.onRevoke()
    }

    override fun onDestroy() {
        running.set(false)
        _isRunning.value = false
        runCatching { tunInterface?.close() }
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.prade.prismbrowser.vpn.LOCAL_DOH_START"
        const val ACTION_STOP = "com.prade.prismbrowser.vpn.LOCAL_DOH_STOP"
        const val EXTRA_DOH_PROVIDER = "doh_provider"
        const val EXTRA_BROWSER_ONLY = "browser_only"

        private const val LOCAL_TUN_IP = "10.111.222.1"
        private const val VIRTUAL_DNS_IP = "10.111.222.2"
        private const val CHANNEL_ID = "prism_vpn_channel"
        private const val NOTIFICATION_ID = 4102

        private val blockedCounter = AtomicLong(0L)
        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        private val _blockedQueries = MutableStateFlow(0L)
        val blockedQueries: StateFlow<Long> = _blockedQueries.asStateFlow()
    }
}
