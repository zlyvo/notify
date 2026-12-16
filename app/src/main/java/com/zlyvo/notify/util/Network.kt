package com.zlyvo.notify.util

import java.net.Inet4Address
import java.net.NetworkInterface

object Network {
    fun ipv4Addresses(): List<String> {
        val result = mutableListOf<String>()
        runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return@runCatching
            while (interfaces.hasMoreElements()) {
                val nif = interfaces.nextElement()
                if (!nif.isUp || nif.isLoopback) continue
                val addresses = nif.inetAddresses
                while (addresses.hasMoreElements()) {
                    val addr = addresses.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        addr.hostAddress?.let { result.add(it) }
                    }
                }
            }
        }
        return result.distinct().sortedBy { score(it) }
    }

    private fun score(ip: String): Int = when {
        ip.startsWith("192.168.") -> 0
        ip.startsWith("10.") -> 1
        ip.startsWith("172.") -> 2
        else -> 3
    }

    fun primaryAddress(): String? = ipv4Addresses().firstOrNull()

    fun endpointUrl(ip: String, port: Int, path: String): String =
        "http://$ip:$port${if (path.startsWith("/")) path else "/$path"}"
}
