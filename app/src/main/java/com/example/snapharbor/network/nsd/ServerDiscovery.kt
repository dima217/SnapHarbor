package com.example.snapharbor.network.nsd

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.util.Log
import android.os.Build
import java.net.Inet4Address
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.annotation.RequiresExtension
import androidx.core.content.ContextCompat
import com.example.snapharbor.network.nsd.legacy.LegacyNsdResolver
import kotlinx.serialization.Serializable
import java.net.InetAddress

@Serializable
data class ServerInfo(
    val name: String,
    val host: String,
    val port: Int
)

class ServerDiscovery(private val context: Context) {
    companion object {
        private const val TAG = "ServerDiscovery"
        private const val SERVICE_TYPE = "_snapharbor._tcp."
    }

    private val nsdManager =
        context.getSystemService(Context.NSD_SERVICE) as NsdManager

    private val serviceCallbacks =
        mutableMapOf<String, NsdManager.ServiceInfoCallback>()

    private var discoveryListener: NsdManager.DiscoveryListener? = null

    private val discoveredServers =
        mutableMapOf<String, ServerInfo>()

    private var onServersChanged: ((List<ServerInfo>) -> Unit)? = null

    private val legacyNsdResolver = LegacyNsdResolver(nsdManager) { resolvedInfo ->

        val host = selectHostAddress(
            listOfNotNull(resolvedInfo.host)
        )

        if (host == null) {
            Log.e(TAG, "No usable IPv4 address: ${resolvedInfo.serviceName}")
            return@LegacyNsdResolver
        }

        val server = ServerInfo(
            name = resolvedInfo.serviceName,
            host = host,
            port = resolvedInfo.port
        )

        discoveredServers[server.name] = server

        onServersChanged?.invoke(discoveredServers.values.toList())
    }

    private fun selectHostAddress(addresses: List<InetAddress>): String? {
        val connectivityManager =
            context.getSystemService(Context.CONNECTIVITY_SERVICE)
                    as ConnectivityManager

        val ipv4Addresses = addresses.filterIsInstance<Inet4Address>()

        val network = connectivityManager.activeNetwork ?: return null

        val capabilities =
            connectivityManager.getNetworkCapabilities(network)

        if (capabilities?.hasTransport(
                NetworkCapabilities.TRANSPORT_WIFI
            ) != true
        ) {
            Log.e("ServerDiscovery", "Active network is not Wi-Fi")
            return null
        }

        val linkAddresses =
            connectivityManager.getLinkProperties(network)
                ?.linkAddresses ?: return null

            for (linkAddress in linkAddresses) {

                val phoneAddress =
                    linkAddress.address as? Inet4Address ?: continue

                val matchingAddress = ipv4Addresses.firstOrNull {
                    isSameSubnet(
                        it,
                        phoneAddress,
                        linkAddress.prefixLength
                    )
                }

                if (matchingAddress != null) {
                    return matchingAddress.hostAddress
                }
            }

        Log.e("ServerDiscovery", "No matching Wi-Fi address found")
        return null
    }

    private fun isSameSubnet(
        first: InetAddress,
        second: InetAddress,
        prefixLength: Int
    ): Boolean {
        val a = first.address
        val b = second.address

        if (a.size != 4 || b.size != 4) return false

        for (i in 0 until 4) {
            val bits = (prefixLength - i * 8).coerceIn(0, 8)

            if (bits == 0) continue

            val mask = (0xFF shl (8 - bits)) and 0xFF

            if ((a[i].toInt() and 0xFF and mask) !=
                (b[i].toInt() and 0xFF and mask)
            ) {
                return false
            }
        }

        return true
    }

    private fun notifyServersChanged() {
        onServersChanged?.invoke(
            discoveredServers.values.toList()
        )
    }

    private fun removeServer(serviceName: String) {
        discoveredServers.remove(serviceName)

        serviceCallbacks.remove(serviceName)?.let { callback ->
            if (NsdCompatibility.supportsServiceInfoCallback()) {
                try {
                    nsdManager.unregisterServiceInfoCallback(callback)
                } catch (e: IllegalArgumentException) {
                    Log.w(TAG, "Callback already unregistered: $serviceName")
                }
            }
        }

        legacyNsdResolver.cancel(serviceName)

        notifyServersChanged()
    }

    @RequiresExtension(extension = Build.VERSION_CODES.TIRAMISU, version = 7)
    private fun registerModernServiceCallback(
        serviceInfo: NsdServiceInfo
    ) {
        val serviceName = serviceInfo.serviceName

        if (serviceCallbacks.containsKey(serviceName)) {
            Log.d(TAG, "Service already tracked: $serviceName")
            return
        }

        val callback = object : NsdManager.ServiceInfoCallback {

            override fun onServiceInfoCallbackRegistrationFailed(
                errorCode: Int
            ) {
                serviceCallbacks.remove(serviceName)
                Log.e(TAG, "Registration failed for $serviceName: $errorCode")
            }

            override fun onServiceUpdated(
                updatedServiceInfo: NsdServiceInfo
            ) {
                val host = selectHostAddress(
                    updatedServiceInfo.hostAddresses
                ) ?: return

                val server = ServerInfo(
                    name = updatedServiceInfo.serviceName,
                    host = host,
                    port = updatedServiceInfo.port
                )

                discoveredServers[server.name] = server

                Log.d(TAG, "Service updated: ${server.name}, host=${server.host}")

                notifyServersChanged()
            }

            override fun onServiceLost() {
                Log.d(TAG, "Service info lost: $serviceName")

                discoveredServers.remove(serviceName)
                notifyServersChanged()
            }

            override fun onServiceInfoCallbackUnregistered() {
                serviceCallbacks.remove(serviceName)
                Log.d(TAG, "Callback unregistered: $serviceName")
            }
        }

        serviceCallbacks[serviceName] = callback

        try {
            nsdManager.registerServiceInfoCallback(
                serviceInfo,
                ContextCompat.getMainExecutor(context),
                callback
            )
        } catch (e: Exception) {
            serviceCallbacks.remove(serviceName)
            Log.e(TAG, "Could not register service callback: $serviceName", e)
        }
    }


    fun startDiscovery(
        onServersChanged: (List<ServerInfo>) -> Unit
    ) {
        this.onServersChanged = onServersChanged
        if (discoveryListener != null) {
            Log.w(TAG, "Discovery is already running")
            return
        }

        val listener = object : NsdManager.DiscoveryListener {

            override fun onDiscoveryStarted(serviceType: String) {
                Log.d(TAG, "Discovery started: $serviceType")
            }

            override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                val serviceName = serviceInfo.serviceName

                Log.d(
                    TAG,
                    "Service found: name=$serviceName, type=${serviceInfo.serviceType}"
                )

                if (serviceInfo.serviceType != SERVICE_TYPE) {
                    return
                }

                if (NsdCompatibility.supportsServiceInfoCallback()) {
                    registerModernServiceCallback(serviceInfo)
                } else {
                    Log.d(TAG, "Using legacy resolver for: $serviceName")
                    legacyNsdResolver.resolve(serviceInfo)
                }
            }

            override fun onServiceLost(serviceInfo: NsdServiceInfo) {
                val serviceName = serviceInfo.serviceName

                removeServer(serviceName)

                Log.d(TAG, "Server removed: $serviceName")
            }

            override fun onDiscoveryStopped(serviceType: String) {
                Log.d(TAG, "Discovery stopped")
            }

            override fun onStartDiscoveryFailed(
                serviceType: String,
                errorCode: Int
            ) {
                Log.e(TAG, "Start discovery failed: $errorCode")
                stopDiscovery()
            }

            override fun onStopDiscoveryFailed(
                serviceType: String,
                errorCode: Int
            ) {
                Log.e(TAG, "Stop discovery failed: $errorCode")
                discoveryListener?.let {
                    nsdManager.stopServiceDiscovery(it)
                }
                discoveryListener = null
            }
        }

        discoveryListener = listener

        nsdManager.discoverServices(
            SERVICE_TYPE,
            NsdManager.PROTOCOL_DNS_SD,
            listener
        )
    }

    fun stopDiscovery() {
        discoveryListener?.let { listener ->
            try {
                nsdManager.stopServiceDiscovery(listener)
            } catch (e: IllegalArgumentException) {
                Log.w(TAG, "Discovery was already stopped")
            }
        }

        discoveryListener = null

        if (NsdCompatibility.supportsServiceInfoCallback()) {
            serviceCallbacks.values.toList().forEach { callback ->
                try {
                    nsdManager.unregisterServiceInfoCallback(callback)
                } catch (e: IllegalArgumentException) {
                    Log.w(TAG, "Callback was already unregistered")
                }
            }
        }

        serviceCallbacks.clear()
        legacyNsdResolver.stop()
        discoveredServers.clear()

        onServersChanged?.invoke(emptyList())
        onServersChanged = null
    }
}
