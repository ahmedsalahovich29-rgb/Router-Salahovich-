package com.example.core.network

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.NetworkCapabilities
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.TimeUnit

data class DiscoveredNetworkInfo(
    val isConnected: Boolean = false,
    val hasInternet: Boolean = false,
    val isWifi: Boolean = false,
    val localIp: String = "",
    val gatewayIp: String = "",
    val dnsServers: List<String> = emptyList(),
    val wifiSsid: String = "",
    val wifiFrequencyMhz: Int = 0,
    val wifiLinkSpeedMbps: Int = 0,
    val wifiRssiDbm: Int = 0,
    val openPorts: List<Int> = emptyList(),
    val serverBanner: String = "",
    val pageTitle: String = "",
    val detectedVendorId: String = "we",
    val detectedProtocol: RouterProtocol = RouterProtocol.HTTP_ADMIN_PROBE,
    val tr064Available: Boolean = false,
    val openWrtAvailable: Boolean = false,
    val locationPermissionGranted: Boolean = false
)

class NetworkDiscoveryModule(private val context: Context) {
    private val probeClient = OkHttpClient.Builder()
        .connectTimeout(2500, TimeUnit.MILLISECONDS)
        .readTimeout(2500, TimeUnit.MILLISECONDS)
        .followRedirects(true)
        .build()

    fun hasLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    suspend fun discoverCurrentNetwork(customGatewayIp: String? = null): DiscoveredNetworkInfo =
        withContext(Dispatchers.IO) {
            val cm = context.getSystemService(ConnectivityManager::class.java)
            val activeNetwork = cm?.activeNetwork
            val caps = activeNetwork?.let { cm.getNetworkCapabilities(it) }
            val linkProps = activeNetwork?.let { cm.getLinkProperties(it) }

            val isConnected = caps != null
            val hasInternet = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            val isWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true

            val localIp = extractLocalIpv4(linkProps)
            val detectedGateway = customGatewayIp?.takeIf { it.isNotBlank() }
                ?: extractGatewayIp(linkProps)
                ?: inferGatewayFromLocalIp(localIp)
            val dns = linkProps?.dnsServers?.mapNotNull { it.hostAddress } ?: emptyList()

            val wifiDetails = readWifiDetails(caps)
            val locationGranted = hasLocationPermission()

            var openPorts: List<Int> = emptyList()
            var banner = ""
            var title = ""
            var tr064 = false
            var openWrt = false

            if (detectedGateway.isNotBlank()) {
                val candidatePorts = listOf(80, 443, 8080, 7547, 49000)
                openPorts = probePorts(detectedGateway, candidatePorts)
                tr064 = openPorts.contains(49000) || probeTr064Description(detectedGateway)
                openWrt = probeOpenWrtUbus(detectedGateway)
                val httpInfo = probeHttpBanner(detectedGateway, useHttps = !openPorts.contains(80) && openPorts.contains(443))
                banner = httpInfo.first
                title = httpInfo.second
            }

            val combinedSignature = "$banner $title ${wifiDetails.ssid}"
            val detectedVendor = RouterCompatibilityEngine.detectFromBanner(combinedSignature, detectedGateway)
            val protocol = when {
                openWrt -> RouterProtocol.OPENWRT_UBUS
                tr064 -> RouterProtocol.TR064
                else -> detectedVendor.primaryProtocol
            }

            DiscoveredNetworkInfo(
                isConnected = isConnected,
                hasInternet = hasInternet,
                isWifi = isWifi,
                localIp = localIp,
                gatewayIp = detectedGateway,
                dnsServers = dns,
                wifiSsid = wifiDetails.ssid,
                wifiFrequencyMhz = wifiDetails.frequencyMhz,
                wifiLinkSpeedMbps = wifiDetails.linkSpeedMbps,
                wifiRssiDbm = wifiDetails.rssiDbm,
                openPorts = openPorts,
                serverBanner = banner,
                pageTitle = title,
                detectedVendorId = detectedVendor.id,
                detectedProtocol = protocol,
                tr064Available = tr064,
                openWrtAvailable = openWrt,
                locationPermissionGranted = locationGranted
            )
        }

    /**
     * Performs a fast real TCP reachability scan on the local /24 subnet to discover responsive hosts.
     */
    suspend fun scanLocalSubnetHosts(gatewayIp: String): List<String> = withContext(Dispatchers.IO) {
        val parts = gatewayIp.split(".")
        if (parts.size != 4) return@withContext emptyList()
        val prefix = "${parts[0]}.${parts[1]}.${parts[2]}"
        val targets = (1..254).map { "$prefix.$it" }

        // Scan in bounded chunks so we don't exhaust socket descriptors on Android
        val discovered = mutableListOf<String>()
        targets.chunked(32).forEach { chunk ->
            val hits = coroutineScope {
                chunk.map { ip ->
                    async {
                        val reachable = probeAnyPort(ip, intArrayOf(80, 443, 8080, 53, 554, 8008), 180)
                        if (reachable) ip else null
                    }
                }.awaitAll().filterNotNull()
            }
            discovered.addAll(hits)
        }
        discovered
    }

    private fun extractLocalIpv4(linkProps: LinkProperties?): String {
        val addr = linkProps?.linkAddresses
            ?.mapNotNull { it.address as? Inet4Address }
            ?.firstOrNull { !it.isLoopbackAddress }
        return addr?.hostAddress.orEmpty()
    }

    private fun extractGatewayIp(linkProps: LinkProperties?): String? {
        return linkProps?.routes
            ?.firstOrNull { it.isDefaultRoute && it.gateway is Inet4Address }
            ?.gateway
            ?.hostAddress
    }

    private fun inferGatewayFromLocalIp(localIp: String): String {
        val parts = localIp.split(".")
        return if (parts.size == 4) "${parts[0]}.${parts[1]}.${parts[2]}.1" else "192.168.1.1"
    }

    private data class WifiDetails(
        val ssid: String = "",
        val frequencyMhz: Int = 0,
        val linkSpeedMbps: Int = 0,
        val rssiDbm: Int = 0
    )

    @Suppress("DEPRECATION")
    private fun readWifiDetails(caps: NetworkCapabilities?): WifiDetails {
        val transportInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            caps?.transportInfo as? WifiInfo
        } else null

        val wifiInfo = transportInfo ?: runCatching {
            val wm = context.applicationContext.getSystemService(WifiManager::class.java)
            wm?.connectionInfo
        }.getOrNull() ?: return WifiDetails()

        val rawSsid = wifiInfo.ssid?.removeSurrounding("\"").orEmpty()
        val cleanSsid = if (rawSsid.equals("<unknown ssid>", ignoreCase = true)) "" else rawSsid
        return WifiDetails(
            ssid = cleanSsid,
            frequencyMhz = wifiInfo.frequency,
            linkSpeedMbps = wifiInfo.linkSpeed,
            rssiDbm = wifiInfo.rssi
        )
    }

    private suspend fun probePorts(host: String, ports: List<Int>): List<Int> = coroutineScope {
        ports.map { port ->
            async {
                val ok = runCatching {
                    Socket().use { socket ->
                        socket.connect(InetSocketAddress(host, port), 350)
                    }
                    true
                }.getOrDefault(false)
                if (ok) port else null
            }
        }.awaitAll().filterNotNull()
    }

    private fun probeAnyPort(host: String, ports: IntArray, timeoutMs: Int): Boolean {
        for (port in ports) {
            val ok = runCatching {
                Socket().use { socket ->
                    socket.connect(InetSocketAddress(host, port), timeoutMs)
                }
                true
            }.getOrDefault(false)
            if (ok) return true
        }
        return false
    }

    private fun probeHttpBanner(host: String, useHttps: Boolean): Pair<String, String> {
        val scheme = if (useHttps) "https" else "http"
        return runCatching {
            val req = Request.Builder()
                .url("$scheme://$host/")
                .header("User-Agent", "RouterSalahovich/1.0")
                .build()
            probeClient.newCall(req).execute().use { res ->
                val server = res.header("Server").orEmpty()
                val bodySnippet = res.body?.string()?.take(4096).orEmpty()
                val titleMatch = Regex("<title>(.*?)</title>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
                    .find(bodySnippet)
                val title = titleMatch?.groupValues?.getOrNull(1)?.trim()?.take(120).orEmpty()
                server to title
            }
        }.getOrDefault("" to "")
    }

    private fun probeTr064Description(host: String): Boolean {
        return runCatching {
            val req = Request.Builder()
                .url("http://$host:49000/tr64desc.xml")
                .build()
            probeClient.newCall(req).execute().use { it.isSuccessful }
        }.getOrDefault(false)
    }

    private fun probeOpenWrtUbus(host: String): Boolean {
        return runCatching {
            val req = Request.Builder()
                .url("http://$host/ubus")
                .build()
            probeClient.newCall(req).execute().use { res ->
                res.code in listOf(200, 400, 405) &&
                    (res.header("Server")?.contains("uhttpd", ignoreCase = true) == true ||
                        res.body?.string()?.contains("jsonrpc", ignoreCase = true) == true)
            }
        }.getOrDefault(false)
    }
}
