package com.prade.prismbrowser.vpn

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.ServiceConnection
import android.os.IBinder
import androidx.core.content.ContextCompat
import androidx.webkit.ProxyConfig
import androidx.webkit.ProxyController
import androidx.webkit.WebViewFeature
import com.prade.prismbrowser.model.VpnConnectionState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.torproject.jni.TorService

/**
 * Tor Browser-style embedded Tor daemon controller.
 * Runs Guardian Project's TorService (libtor.so) locally and routes all WebView traffic
 * (including DNS via SOCKS5) through the 3-hop Tor onion network via AndroidX ProxyController,
 * genuinely changing your public exit IP & country without any custom server.
 */
class TorProxyManager(private val context: Context) {

    data class TorState(
        val connectionState: VpnConnectionState = VpnConnectionState.DISCONNECTED,
        val socksPort: Int = 0,
        val bootstrapMessage: String = "",
        val errorMessage: String? = null,
    )

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(TorState())
    val state: StateFlow<TorState> = _state.asStateFlow()

    private var torService: TorService? = null
    private var isBound = false
    private var receiverRegistered = false
    private var monitorJob: Job? = null

    private val statusReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (intent == null) return
            when (intent.action) {
                TorService.ACTION_STATUS -> {
                    val status = intent.getStringExtra(TorService.EXTRA_STATUS).orEmpty()
                    handleTorStatus(status)
                }
                TorService.ACTION_ERROR -> {
                    val err = intent.getStringExtra(Intent.EXTRA_TEXT) ?: "Tor bootstrap error"
                    _state.value = TorState(
                        connectionState = VpnConnectionState.ERROR,
                        socksPort = 0,
                        errorMessage = err,
                    )
                }
            }
        }
    }

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as? TorService.LocalBinder ?: return
            torService = binder.service
            isBound = true
            startBootstrapMonitor()
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            torService = null
            isBound = false
        }
    }

    fun start() {
        if (_state.value.connectionState == VpnConnectionState.CONNECTING ||
            _state.value.connectionState == VpnConnectionState.CONNECTED
        ) {
            return
        }

        if (!WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)) {
            _state.value = TorState(
                connectionState = VpnConnectionState.ERROR,
                errorMessage = "Device WebView does not support PROXY_OVERRIDE",
            )
            return
        }

        _state.value = TorState(
            connectionState = VpnConnectionState.CONNECTING,
            bootstrapMessage = "Starting Tor onion daemon…",
        )

        registerReceiverIfNeeded()

        val intent = Intent(appContext, TorService::class.java).apply {
            action = TorService.ACTION_START
        }
        runCatching {
            appContext.startService(intent)
            appContext.bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
        }.onFailure { err ->
            _state.value = TorState(
                connectionState = VpnConnectionState.ERROR,
                errorMessage = err.message ?: "Failed to start TorService",
            )
        }
    }

    fun stop() {
        monitorJob?.cancel()
        monitorJob = null
        clearWebViewProxy()

        if (isBound) {
            runCatching { appContext.unbindService(serviceConnection) }
            isBound = false
        }
        torService = null

        runCatching {
            appContext.stopService(Intent(appContext, TorService::class.java))
        }

        if (receiverRegistered) {
            runCatching { appContext.unregisterReceiver(statusReceiver) }
            receiverRegistered = false
        }

        _state.value = TorState(connectionState = VpnConnectionState.DISCONNECTED)
    }

    suspend fun requestNewIdentity(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val conn = torService?.torControlConnection
                ?: error("Tor control connection not ready")
            conn.signal("NEWNYM")
        }
    }

    private fun startBootstrapMonitor() {
        monitorJob?.cancel()
        monitorJob = scope.launch {
            while (isActive) {
                val svc = torService ?: break
                val socks = withContext(Dispatchers.IO) { runCatching { svc.socksPort }.getOrDefault(-1) }
                val bootstrapInfo = withContext(Dispatchers.IO) {
                    runCatching { svc.getInfo("status/bootstrap-phase") }.getOrNull().orEmpty()
                }
                val progressPct = Regex("PROGRESS=(\\d+)").find(bootstrapInfo)?.groupValues?.get(1)?.toIntOrNull()
                val summary = Regex("SUMMARY=\"([^\"]+)\"").find(bootstrapInfo)?.groupValues?.get(1)

                if (socks > 0 && (progressPct == null || progressPct >= 100)) {
                    applyWebViewProxy(socks)
                    _state.value = TorState(
                        connectionState = VpnConnectionState.CONNECTED,
                        socksPort = socks,
                        bootstrapMessage = "Tor circuit established (SOCKS5 :$socks)",
                    )
                    break
                } else {
                    val msg = when {
                        progressPct != null && summary != null -> "Bootstrapping Tor $progressPct% ($summary)…"
                        progressPct != null -> "Bootstrapping Tor $progressPct%…"
                        else -> "Connecting to Tor relays…"
                    }
                    _state.value = _state.value.copy(
                        connectionState = VpnConnectionState.CONNECTING,
                        bootstrapMessage = msg,
                    )
                }
                delay(750)
            }
        }
    }

    private fun handleTorStatus(status: String) {
        when (status) {
            TorService.STATUS_ON -> {
                val port = torService?.socksPort ?: 0
                if (port > 0) {
                    applyWebViewProxy(port)
                    _state.value = TorState(
                        connectionState = VpnConnectionState.CONNECTED,
                        socksPort = port,
                        bootstrapMessage = "Tor circuit established (SOCKS5 :$port)",
                    )
                }
            }
            TorService.STATUS_STARTING -> {
                _state.value = _state.value.copy(
                    connectionState = VpnConnectionState.CONNECTING,
                    bootstrapMessage = "Bootstrapping Tor circuit…",
                )
            }
            TorService.STATUS_OFF -> {
                clearWebViewProxy()
                _state.value = TorState(connectionState = VpnConnectionState.DISCONNECTED)
            }
        }
    }

    private fun applyWebViewProxy(socksPort: Int) {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)) return
        val config = ProxyConfig.Builder()
            .addProxyRule("socks5://127.0.0.1:$socksPort")
            .build()
        ProxyController.getInstance().setProxyOverride(
            config,
            ContextCompat.getMainExecutor(appContext),
            {},
        )
    }

    private fun clearWebViewProxy() {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)) return
        runCatching {
            ProxyController.getInstance().clearProxyOverride(
                ContextCompat.getMainExecutor(appContext),
                {},
            )
        }
    }

    private fun registerReceiverIfNeeded() {
        if (receiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(TorService.ACTION_STATUS)
            addAction(TorService.ACTION_ERROR)
        }
        ContextCompat.registerReceiver(
            appContext,
            statusReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        receiverRegistered = true
    }
}
