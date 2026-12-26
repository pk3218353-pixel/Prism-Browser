package com.prade.prismbrowser.vpn

import android.content.Context
import com.prade.prismbrowser.model.VpnConnectionState
import com.prade.prismbrowser.model.VpnProfile
import com.wireguard.android.backend.GoBackend
import com.wireguard.android.backend.Tunnel
import com.wireguard.config.Config
import com.wireguard.crypto.KeyPair
import java.io.ByteArrayInputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Mode 2 Embedded VPN:
 * Wraps the official WireGuard GoBackend tunnel library so users can connect Prism Browser
 * (or the entire device) to their own WireGuard exit server using standard .conf profiles.
 */
class WireGuardTunnelManager(private val context: Context) {

    private val backend: GoBackend by lazy { GoBackend(context.applicationContext) }

    private var stateListener: ((VpnConnectionState) -> Unit)? = null

    private val tunnel = object : Tunnel {
        override fun getName(): String = "prism_wg0"

        override fun onStateChange(newState: Tunnel.State) {
            val mapped = when (newState) {
                Tunnel.State.UP -> VpnConnectionState.CONNECTED
                Tunnel.State.DOWN -> VpnConnectionState.DISCONNECTED
                Tunnel.State.TOGGLE -> VpnConnectionState.CONNECTING
            }
            stateListener?.invoke(mapped)
        }
    }

    fun setStateListener(listener: (VpnConnectionState) -> Unit) {
        stateListener = listener
    }

    suspend fun connect(profile: VpnProfile, browserOnlySplitTunnel: Boolean): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val preparedConfigText = applySplitTunnelConfig(
                    rawConfig = profile.wireguardConfig,
                    packageName = context.packageName,
                    browserOnly = browserOnlySplitTunnel,
                )
                val parsed = Config.parse(ByteArrayInputStream(preparedConfigText.toByteArray()))
                backend.setState(tunnel, Tunnel.State.UP, parsed)
                Unit
            }
        }

    suspend fun disconnect(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            backend.setState(tunnel, Tunnel.State.DOWN, null)
            Unit
        }
    }

    fun getTrafficStats(): Pair<Long, Long> {
        return runCatching {
            val stats = backend.getStatistics(tunnel)
            stats.totalRx() to stats.totalTx()
        }.getOrDefault(0L to 0L)
    }

    fun generateClientKeyPair(): Pair<String, String> {
        val kp = KeyPair()
        return kp.privateKey.toBase64() to kp.publicKey.toBase64()
    }

    companion object {
        /**
         * Injects `IncludedApplications = <packageName>` under [Interface] when Browser-Only
         * split tunneling is enabled, stripping conflicting app include/exclude directives.
         */
        fun applySplitTunnelConfig(
            rawConfig: String,
            packageName: String,
            browserOnly: Boolean,
        ): String {
            val lines = rawConfig.lines()
                .filterNot {
                    val trimmed = it.trim().lowercase()
                    trimmed.startsWith("includedapplications") ||
                        trimmed.startsWith("excludedapplications")
                }
            if (!browserOnly) return lines.joinToString("\n")

            val out = mutableListOf<String>()
            var inserted = false
            for (line in lines) {
                out += line
                if (!inserted && line.trim().equals("[Interface]", ignoreCase = true)) {
                    out += "IncludedApplications = $packageName"
                    inserted = true
                }
            }
            return out.joinToString("\n")
        }

        fun extractEndpointHost(rawConfig: String): String {
            val endpointLine = rawConfig.lines()
                .firstOrNull { it.trim().startsWith("Endpoint", ignoreCase = true) }
                ?: return ""
            return endpointLine.substringAfter('=').trim().substringBefore(':')
        }

        fun isValidWireGuardConfig(rawConfig: String): Boolean {
            val lower = rawConfig.lowercase()
            return lower.contains("[interface]") &&
                lower.contains("privatekey") &&
                lower.contains("[peer]") &&
                lower.contains("publickey") &&
                lower.contains("endpoint")
        }
    }
}
