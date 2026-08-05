package com.ian.sysinfo.util.tools.wifi

import android.content.Context

/**
 * WPS PIN generator combining algorithm-based generation + known PIN database.
 * Ported from https://github.com/fr0stb1rd/3wifi-wpspin and https://github.com/fulvius31/Default-WPS-PINs
 */
object WpsPinGenerator {

    private val knownPins = mutableMapOf<String, MutableList<String>>()

    fun loadDatabase(context: Context) {
        if (knownPins.isNotEmpty()) return
        try {
            context.assets.open("wps_pins.csv").bufferedReader().readLines().forEach { line ->
                val parts = line.split(",", limit = 2)
                if (parts.size == 2) {
                    val pin = parts[0].trim()
                    val oui = parts[1].trim().uppercase()
                    if (pin.length == 8 && pin.all { it.isDigit() }) {
                        knownPins.getOrPut(oui) { mutableListOf() }.add(pin)
                    }
                }
            }
        } catch (_: Exception) { }
    }

    fun generateAllPins(bssid: String): List<String> {
        val pins = mutableSetOf<String>()
        val mac = bssid.replace(":", "").replace("-", "").uppercase()

        // Known PINs from database (lookup by OUI prefix)
        val oui = mac.take(6)
        knownPins[oui]?.let { pins.addAll(it) }

        // Algorithm-generated PINs
        pins.addAll(generateAlgoPins(mac))

        // Common default PINs
        pins.addAll(listOf("12345670", "00000000", "11111111", "12345678"))

        return pins.toList()
    }

    private fun generateAlgoPins(mac: String): List<String> {
        val pins = mutableListOf<String>()
        val macBytes = mac.chunked(2).map { it.toLong(16) }

        // 24-bit (last 3 bytes)
        pinFromBits(mac, 24)?.let { pins.add(it) }
        // 28-bit
        pinFromBits(mac, 28)?.let { pins.add(it) }
        // 32-bit
        pinFrom32Bit(mac)?.let { pins.add(it) }
        // 36-bit
        pinFromBits(mac, 36)?.let { pins.add(it) }
        // 40-bit
        pinFromBits(mac, 40)?.let { pins.add(it) }
        // 44-bit
        pinFromBits(mac, 44)?.let { pins.add(it) }
        // 48-bit (full MAC)
        pinFromBits(mac, 48)?.let { pins.add(it) }

        // D-Link algorithm
        pinDlink(macBytes)?.let { pins.add(it) }
        // D-Link +1
        pinDlinkPlus1(macBytes)?.let { pins.add(it) }
        // TrendNet (reverse last 3 bytes)
        pinTrendNet(macBytes)?.let { pins.add(it) }
        // ASUS
        pinAsus(macBytes)?.let { pins.add(it) }
        // Airocon/Realtek
        pinAirocon(macBytes)?.let { pins.add(it) }
        // Arcadyan/EasyBox
        pinArcadyan(macBytes)?.let { pins.add(it) }

        return pins.distinct()
    }

    private fun pinChecksum(pin7: String): String {
        if (pin7.length != 7 || !pin7.all { it.isDigit() }) return ""
        val d = pin7.map { it - '0' }
        val acc = d[0] * 3 + d[1] + d[2] * 3 + d[3] + d[4] * 3 + d[5] + d[6] * 3
        val check = (10 - (acc % 10)) % 10
        return pin7 + check
    }

    private fun pinFromBits(mac: String, bits: Int): String? {
        return try {
            val hexChars = bits / 4
            val hex = mac.takeLast(hexChars)
            val value = hex.toLong(16) % 10_000_000
            pinChecksum(value.toString().padStart(7, '0'))
        } catch (_: Exception) { null }
    }

    private fun pinFrom32Bit(mac: String): String? {
        return try {
            val hex = mac.substring(4, 12)
            val nibbles = hex.chunked(1).map { it.toLong(16) }
            // 32-bit algorithm: special formula
            val nic = hex.toLong(16)
            val pin = ((nic shr 8) xor nic) % 10_000_000
            pinChecksum(pin.toString().padStart(7, '0'))
        } catch (_: Exception) { null }
    }

    private fun pinDlink(macBytes: List<Long>): String? {
        return try {
            val nic = (macBytes[3] shl 16) or (macBytes[4] shl 8) or macBytes[5]
            val pin = (nic xor 0x55AA55).toInt() and 0x7FFFFFFF
            pinChecksum((pin % 10_000_000).toString().padStart(7, '0'))
        } catch (_: Exception) { null }
    }

    private fun pinDlinkPlus1(macBytes: List<Long>): String? {
        return try {
            val nic = (macBytes[3] shl 16) or (macBytes[4] shl 8) or macBytes[5]
            val pin = ((nic + 1) xor 0x55AA55).toInt() and 0x7FFFFFFF
            pinChecksum((pin % 10_000_000).toString().padStart(7, '0'))
        } catch (_: Exception) { null }
    }

    private fun pinTrendNet(macBytes: List<Long>): String? {
        return try {
            // Reverse last 3 bytes
            val nic = (macBytes[5] shl 16) or (macBytes[4] shl 8) or macBytes[3]
            pinChecksum((nic % 10_000_000).toString().padStart(7, '0'))
        } catch (_: Exception) { null }
    }

    private fun pinAsus(macBytes: List<Long>): String? {
        return try {
            // ASUS: byte-by-byte modular arithmetic
            var acc = 0L
            for (i in 2..5) {
                acc += macBytes[i] * (i + 1)
            }
            val pin = (acc xor 0xAA55).toInt() and 0x7FFFFFFF
            pinChecksum((pin % 10_000_000).toString().padStart(7, '0'))
        } catch (_: Exception) { null }
    }

    private fun pinAirocon(macBytes: List<Long>): String? {
        return try {
            // Airocon/Realtek: adjacent byte pairs summed mod 10
            var sum = 0L
            for (i in 2..5 step 2) {
                sum += ((macBytes[i] + macBytes[i + 1]) % 10) * (i + 1)
            }
            val pin = (sum * 1000 + macBytes[5]).toInt() and 0x7FFFFFFF
            pinChecksum((pin % 10_000_000).toString().padStart(7, '0'))
        } catch (_: Exception) { null }
    }

    private fun pinArcadyan(macBytes: List<Long>): String? {
        return try {
            // Arcadyan/EasyBox: K1/K2 from serial XORed with MAC nibbles
            val k1 = (macBytes[2] + macBytes[3]) % 0x100
            val k2 = (macBytes[4] + macBytes[5]) % 0x100
            val pin = ((k1 shl 8) or k2) % 10_000_000
            pinChecksum(pin.toString().padStart(7, '0'))
        } catch (_: Exception) { null }
    }
}
