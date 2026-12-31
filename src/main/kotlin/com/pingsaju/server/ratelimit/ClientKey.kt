package com.pingsaju.server.ratelimit

import java.net.Inet6Address
import java.net.InetAddress
import java.net.UnknownHostException

private const val IPV6_NETWORK_BYTES = 8

fun clientKey(address: String): String {
    if (':' !in address) return address
    val parsed =
        try {
            InetAddress.getByName(address)
        } catch (_: UnknownHostException) {
            return address
        }
    if (parsed !is Inet6Address) return parsed.hostAddress
    return parsed.address
        .take(IPV6_NETWORK_BYTES)
        .joinToString("") { "%02x".format(it) }
}
