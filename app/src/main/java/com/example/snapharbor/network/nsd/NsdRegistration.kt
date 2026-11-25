package com.example.snapharbor.network.nsd

import android.net.nsd.NsdServiceInfo

fun registerService(port: Int) {
    val serviceInfo = NsdServiceInfo().apply {
        serviceName = "NsdChat"
        serviceType = "_nsdchat._tcp"
        setPort(port)
    }
}