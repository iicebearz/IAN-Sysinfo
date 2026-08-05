package com.ian.sysinfo.util.tools.wifi

import android.net.wifi.ScanResult
import android.os.Build

data class WifiNet(
    val ssid: String,
    val bssid: String,
    val signalLevel: Int,
    val frequency: Int,
    val capabilities: String,
    val channel: Int = freqToChannel(frequency),
    val hasWps: Boolean = capabilities.contains("WPS", ignoreCase = true),
    val security: String = parseSecurity(capabilities),
    val band: String = when {
        frequency in 2412..2484 -> "2.4G"
        frequency in 5170..5825 -> "5G"
        frequency in 5925..7125 -> "6G"
        else -> "?"
    }
)

enum class ConnStatus { IDLE, CONNECTING, SUCCESS, FAILED, CANCELLED, WIFI_OFF }

data class ConnLog(val msg: String, val type: LogType)

enum class LogType { INFO, SUCCESS, ERROR, WARN }

fun freqToChannel(freq: Int): Int = when {
    freq in 2412..2484 -> (freq - 2412) / 5 + 1
    freq in 5170..5825 -> (freq - 5170) / 5 + 34
    freq in 5925..7125 -> (freq - 5925) / 5 + 1
    else -> -1
}

fun parseSecurity(cap: String): String = when {
    cap.contains("WPA3") -> "WPA3"
    cap.contains("WPA2") && cap.contains("WPA") -> "WPA/WPA2"
    cap.contains("WPA2") -> "WPA2"
    cap.contains("WPA") -> "WPA"
    cap.contains("WEP") -> "WEP"
    cap.contains("OWE") -> "OWE"
    else -> "OPEN"
}

fun signalBars(dbm: Int): Int = when {
    dbm >= -50 -> 4
    dbm >= -60 -> 3
    dbm >= -70 -> 2
    else -> 1
}

fun ScanResult.toWifiNet(): WifiNet {
    val ssid = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        wifiSsid?.toString() ?: ""
    } else {
        @Suppress("DEPRECATION") SSID
    }
    return WifiNet(
        ssid = ssid,
        bssid = BSSID,
        signalLevel = level,
        frequency = frequency,
        capabilities = capabilities
    )
}
