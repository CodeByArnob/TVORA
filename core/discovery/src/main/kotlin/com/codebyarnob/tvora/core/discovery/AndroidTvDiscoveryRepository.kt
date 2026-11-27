package com.codebyarnob.tvora.core.discovery

import android.content.Context
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import com.codebyarnob.tvora.core.model.DiscoveredTvDevice
import com.codebyarnob.tvora.core.model.NetworkStatus
import com.codebyarnob.tvora.core.model.TvDiscoveryRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Android NSD/mDNS TV discovery & LAN connectivity monitor.
 * Scans ADB TCP, Wireless Debugging TLS connect/pairing, Android TV Remote, and Cast services,
 * merging entries on the same TV host to prevent duplicates.
 */
@Singleton
class AndroidTvDiscoveryRepository @Inject constructor(
    @ApplicationContext private val context: Context
) : TvDiscoveryRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val nsdManager = context.getSystemService(Context.NSD_SERVICE) as NsdManager
    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private val wifiManager =
        context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager

    private val scanMutex = Mutex()
    private val resolveMutex = Mutex()
    private val networkCounter = AtomicLong(0L)

    private val _discoveredDevices = MutableStateFlow<List<DiscoveredTvDevice>>(emptyList())
    override val discoveredDevices: Flow<List<DiscoveredTvDevice>> = _discoveredDevices.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    override val isScanning: Flow<Boolean> = _isScanning.asStateFlow()

    private val _networkStatus = MutableStateFlow(readCurrentNetworkStatus())
    override val networkStatus: Flow<NetworkStatus> = _networkStatus.asStateFlow()

    private val activeListeners = mutableListOf<NsdManager.DiscoveryListener>()
    private val devicesByHost = ConcurrentHashMap<String, DiscoveredTvDevice>()
    private var multicastLock: WifiManager.MulticastLock? = null

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            updateNetworkState(clearStaleDevices = true)
        }

        override fun onCapabilitiesChanged(
            network: Network,
            networkCapabilities: NetworkCapabilities
        ) {
            updateNetworkState(clearStaleDevices = false)
        }

        override fun onLinkPropertiesChanged(network: Network, linkProperties: LinkProperties) {
            updateNetworkState(clearStaleDevices = false)
        }

        override fun onLost(network: Network) {
            updateNetworkState(clearStaleDevices = true)
        }
    }

    init {
        val req = NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            .addTransportType(NetworkCapabilities.TRANSPORT_ETHERNET)
            .addTransportType(NetworkCapabilities.TRANSPORT_VPN)
            .build()
        runCatching { connectivityManager.registerNetworkCallback(req, networkCallback) }
    }

    override suspend fun startDiscovery() {
        scanMutex.withLock {
            if (_isScanning.value) return
            devicesByHost.clear()
            _discoveredDevices.value = emptyList()
            acquireMulticastLock()
            _isScanning.value = true

            for (serviceType in DISCOVERY_SERVICES) {
                val listener = createDiscoveryListener(serviceType)
                val started = runCatching {
                    nsdManager.discoverServices(
                        serviceType,
                        NsdManager.PROTOCOL_DNS_SD,
                        listener
                    )
                    activeListeners.add(listener)
                    true
                }.getOrDefault(false)
                if (!started) {
                    runCatching { nsdManager.stopServiceDiscovery(listener) }
                }
            }
        }
    }

    override suspend fun stopDiscovery() {
        scanMutex.withLock {
            if (!_isScanning.value && activeListeners.isEmpty()) return
            for (listener in activeListeners) {
                runCatching { nsdManager.stopServiceDiscovery(listener) }
            }
            activeListeners.clear()
            releaseMulticastLock()
            _isScanning.value = false
        }
    }

    override suspend fun probeAddress(host: String, port: Int, timeoutMs: Long): Boolean =
        withContext(Dispatchers.IO) {
            if (host.isBlank() || port !in 1..65535) return@withContext false
            Socket().use { socket ->
                runCatching {
                    socket.connect(InetSocketAddress(host.trim(), port), timeoutMs.toInt())
                    true
                }.getOrDefault(false)
            }
        }

    private fun createDiscoveryListener(serviceType: String): NsdManager.DiscoveryListener =
        object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(regType: String) {}

            override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                scope.launch {
                    resolveServiceSafe(serviceInfo, serviceType)
                }
            }

            override fun onServiceLost(serviceInfo: NsdServiceInfo) {}

            override fun onDiscoveryStopped(serviceType: String) {}

            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {}

            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {}
        }

    @Suppress("DEPRECATION")
    private suspend fun resolveServiceSafe(serviceInfo: NsdServiceInfo, serviceType: String) {
        resolveMutex.withLock {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    val callback = object : NsdManager.ServiceInfoCallback {
                        override fun onServiceInfoCallbackRegistrationFailed(errorCode: Int) {}
                        override fun onServiceUpdated(resolved: NsdServiceInfo) {
                            ingestResolvedService(resolved, serviceType)
                            runCatching { nsdManager.unregisterServiceInfoCallback(this) }
                        }

                        override fun onServiceLost() {}
                        override fun onServiceInfoCallbackUnregistered() {}
                    }
                    nsdManager.registerServiceInfoCallback(
                        serviceInfo,
                        Runnable::run,
                        callback
                    )
                } else {
                    nsdManager.resolveService(
                        serviceInfo,
                        object : NsdManager.ResolveListener {
                            override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) {}
                            override fun onServiceResolved(resolved: NsdServiceInfo) {
                                ingestResolvedService(resolved, serviceType)
                            }
                        }
                    )
                }
            } catch (_: Throwable) {
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun ingestResolvedService(resolved: NsdServiceInfo, serviceType: String) {
        val addresses = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            resolved.hostAddresses
        } else {
            listOfNotNull(resolved.host)
        }
        val ipv4 = addresses.firstOrNull { it is Inet4Address }?.hostAddress
            ?: addresses.firstOrNull()?.hostAddress
            ?: return

        val port = resolved.port.takeIf { it > 0 }
        val friendlyName = extractFriendlyName(resolved)
        val now = System.currentTimeMillis()

        devicesByHost.compute(ipv4) { _, existing ->
            mergeDiscoveredDevice(
                existing = existing,
                host = ipv4,
                serviceName = friendlyName,
                serviceType = serviceType,
                port = port,
                nowMillis = now
            )
        }
        _discoveredDevices.value = devicesByHost.values.sortedByDescending { it.lastSeenMillis }
    }

    private fun extractFriendlyName(info: NsdServiceInfo): String {
        val fnAttr = info.attributes["fn"]?.toString(Charsets.UTF_8)?.trim()
        val mdAttr = info.attributes["md"]?.toString(Charsets.UTF_8)?.trim()
        return when {
            !fnAttr.isNullOrBlank() -> fnAttr
            !mdAttr.isNullOrBlank() -> mdAttr
            else -> info.serviceName.orEmpty().ifBlank { "Android TV Device" }
        }
    }

    private fun updateNetworkState(clearStaleDevices: Boolean) {
        if (clearStaleDevices) {
            devicesByHost.clear()
            _discoveredDevices.value = emptyList()
        }
        _networkStatus.value = readCurrentNetworkStatus()
    }

    private fun readCurrentNetworkStatus(): NetworkStatus {
        val activeNetwork = connectivityManager.activeNetwork
        val caps = activeNetwork?.let { connectivityManager.getNetworkCapabilities(it) }
        val linkProps = activeNetwork?.let { connectivityManager.getLinkProperties(it) }

        val isWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true ||
            caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true

        // Check all networks for an active VPN interface
        val isVpn = connectivityManager.allNetworks.any { net ->
            connectivityManager.getNetworkCapabilities(net)
                ?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
        }

        val localIp = linkProps?.linkAddresses
            ?.mapNotNull { it.address as? Inet4Address }
            ?.firstOrNull { !it.isLoopbackAddress }
            ?.hostAddress

        val label = when {
            caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true -> "Local Ethernet"
            caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true -> "Local Wi-Fi"
            else -> "No Local Network"
        }

        return NetworkStatus(
            isWifiConnected = isWifi,
            isVpnActive = isVpn,
            localIpAddress = localIp,
            networkLabel = label,
            changeToken = networkCounter.incrementAndGet()
        )
    }

    private fun acquireMulticastLock() {
        runCatching {
            if (multicastLock == null) {
                multicastLock = wifiManager.createMulticastLock("tvora_nsd_discovery").apply {
                    setReferenceCounted(false)
                }
            }
            if (multicastLock?.isHeld == false) {
                multicastLock?.acquire()
            }
        }
    }

    private fun releaseMulticastLock() {
        runCatching {
            if (multicastLock?.isHeld == true) {
                multicastLock?.release()
            }
        }
    }

    companion object {
        const val SERVICE_ADB_TCP = "_adb._tcp."
        const val SERVICE_ADB_TLS_CONNECT = "_adb-tls-connect._tcp."
        const val SERVICE_ADB_TLS_PAIRING = "_adb-tls-pairing._tcp."
        const val SERVICE_ATV_REMOTE = "_androidtvremote2._tcp."
        const val SERVICE_GOOGLE_CAST = "_googlecast._tcp."

        val DISCOVERY_SERVICES = listOf(
            SERVICE_ADB_TCP,
            SERVICE_ADB_TLS_CONNECT,
            SERVICE_ADB_TLS_PAIRING,
            SERVICE_ATV_REMOTE,
            SERVICE_GOOGLE_CAST
        )

        fun mergeDiscoveredDevice(
            existing: DiscoveredTvDevice?,
            host: String,
            serviceName: String,
            serviceType: String,
            port: Int?,
            nowMillis: Long
        ): DiscoveredTvDevice {
            val normalizedType = serviceType.trimEnd('.')
            val updatedServices = (existing?.serviceTypes ?: emptySet()) + normalizedType

            val newAdbPort = when {
                normalizedType == SERVICE_ADB_TLS_CONNECT.trimEnd('.') && port != null -> port
                normalizedType == SERVICE_ADB_TCP.trimEnd('.') && port != null && existing?.adbPort == null -> port
                else -> existing?.adbPort
            }
            val newPairingPort = if (normalizedType == SERVICE_ADB_TLS_PAIRING.trimEnd('.') && port != null) {
                port
            } else {
                existing?.pairingPort
            }
            val betterName = when {
                existing == null -> serviceName
                serviceName.isNotBlank() &&
                    !serviceName.startsWith("adb-", ignoreCase = true) &&
                    existing.displayName.startsWith("adb-", ignoreCase = true) -> serviceName
                else -> existing.displayName
            }
            val requiresPairing = updatedServices.contains(SERVICE_ADB_TLS_PAIRING.trimEnd('.')) &&
                !updatedServices.contains(SERVICE_ADB_TLS_CONNECT.trimEnd('.')) &&
                !updatedServices.contains(SERVICE_ADB_TCP.trimEnd('.'))

            val sourceLabel = when {
                updatedServices.contains(SERVICE_ADB_TLS_CONNECT.trimEnd('.')) -> "Wireless Debugging (TLS)"
                updatedServices.contains(SERVICE_ADB_TCP.trimEnd('.')) -> "Network ADB (TCP)"
                updatedServices.contains(SERVICE_ADB_TLS_PAIRING.trimEnd('.')) -> "Wireless Pairing Ready"
                updatedServices.contains(SERVICE_GOOGLE_CAST.trimEnd('.')) ||
                    updatedServices.contains(SERVICE_ATV_REMOTE.trimEnd('.')) -> "TV Detected (Enable ADB)"
                else -> "Local mDNS"
            }

            return DiscoveredTvDevice(
                id = host,
                displayName = betterName,
                host = host,
                adbPort = newAdbPort,
                pairingPort = newPairingPort,
                serviceTypes = updatedServices,
                requiresPairing = requiresPairing,
                discoverySource = sourceLabel,
                lastSeenMillis = nowMillis
            )
        }
    }
}
