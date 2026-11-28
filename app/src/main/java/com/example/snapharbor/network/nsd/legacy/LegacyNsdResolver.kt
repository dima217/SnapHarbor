package com.example.snapharbor.network.nsd.legacy

import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.util.Log

class LegacyNsdResolver(
    private val nsdManager: NsdManager,
    private val onResolved: (NsdServiceInfo) -> Unit
) {

    companion object {
        private const val TAG = "LegacyNsdResolver"
    }

    private val resolveListeners =
        mutableMapOf<String, NsdManager.ResolveListener>()

    fun resolve(serviceInfo: NsdServiceInfo) {
        val serviceName = serviceInfo.serviceName

        if (resolveListeners.containsKey(serviceName)) {
            Log.d(TAG, "Already resolving: $serviceName")
            return
        }

        val listener = object : NsdManager.ResolveListener {

            override fun onResolveFailed(
                serviceInfo: NsdServiceInfo,
                errorCode: Int
            ) {
                Log.e(
                    TAG,
                    "Resolve failed: ${serviceInfo.serviceName}, error=$errorCode"
                )

                resolveListeners.remove(serviceName)
            }

            override fun onServiceResolved(
                resolvedInfo: NsdServiceInfo
            ) {
                Log.d(TAG, "Service resolved: ${resolvedInfo.serviceName}")

                resolveListeners.remove(serviceName)

                onResolved(resolvedInfo)
            }
        }

        resolveListeners[serviceName] = listener

        try {
            @Suppress("DEPRECATION")
            nsdManager.resolveService(serviceInfo, listener)
        } catch (e: Exception) {
            resolveListeners.remove(serviceName)

            Log.e(TAG, "Could not resolve service: $serviceName", e)
        }
    }

    fun cancel(serviceName: String) {
        resolveListeners.remove(serviceName)
    }

    fun stop() {
        resolveListeners.clear()
    }
}