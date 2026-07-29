package com.ian.sysinfo.util

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.SystemClock
import java.io.BufferedReader
import java.io.File
import java.io.FileReader

// ponytail: BatteryManager API for basic battery info (no root).
// Sysfs fallback for current_now, cycle_count (root required).

data class ThermalZone(val label: String, val celsius: Float)

class SystemInfo(context: Context) {
    val device: String = Build.DEVICE
    val model: String = "${Build.MANUFACTURER} ${Build.MODEL}"
    val androidVersion: String = "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
    val kernel: String = readProc("/proc/version")?.substringBefore(" (")?.trim() ?: Build.VERSION.RELEASE
    val uptime: String = run {
        val sec = (SystemClock.elapsedRealtime() / 1000).toInt()
        "%dd %dh %dm".format(sec / 86400, (sec % 86400) / 3600, (sec % 3600) / 60)
    }
    val deepSleepTime: String = run {
        val sec = ((SystemClock.elapsedRealtime() - SystemClock.uptimeMillis()) / 1000)
            .coerceAtLeast(0L).toInt()
        "%dd %dh %dm".format(sec / 86400, (sec % 86400) / 3600, (sec % 3600) / 60)
    }
    val cpuArch: String = Build.SUPPORTED_ABIS[0]
    val cpuCores: Int = Runtime.getRuntime().availableProcessors()
    val cpuGov: String = readProc("/sys/devices/system/cpu/cpu0/cpufreq/scaling_governor")?.trim() ?: "N/A"
    val cpuFreqMax: String = run {
        val cores = Runtime.getRuntime().availableProcessors()
        val freqs = (0 until cores).mapNotNull { i ->
            readProc("/sys/devices/system/cpu/cpu$i/cpufreq/scaling_max_freq")?.trim()?.toIntOrNull()
        }
        if (freqs.isNotEmpty()) "${freqs.max() / 1000}MHz" else "N/A"
    }

    val ramTotal: String = run {
        val memInfo = readProc("/proc/meminfo") ?: ""
        val total = memInfo.lines().firstOrNull { it.startsWith("MemTotal:") }
            ?.replace(Regex("[^0-9]"), "")?.toLongOrNull() ?: 0L
        "%.1f GB".format(total / 1_048_576.0)
    }
    val ramUsed: String = run {
        val memInfo = readProc("/proc/meminfo") ?: ""
        val lines = memInfo.lines()
        val total = lines.firstOrNull { it.startsWith("MemTotal:") }?.replace(Regex("[^0-9]"), "")?.toLongOrNull() ?: 0L
        val avail = lines.firstOrNull { it.startsWith("MemAvailable:") }?.replace(Regex("[^0-9]"), "")?.toLongOrNull() ?: 0L
        val used = total - avail
        "%.1f GB".format(used / 1_048_576.0)
    }
    val ramPct: Float = run {
        val memInfo = readProc("/proc/meminfo") ?: return@run 0f
        val lines = memInfo.lines()
        val total = lines.firstOrNull { it.startsWith("MemTotal:") }?.replace(Regex("[^0-9]"), "")?.toLongOrNull() ?: 0L
        val avail = lines.firstOrNull { it.startsWith("MemAvailable:") }?.replace(Regex("[^0-9]"), "")?.toLongOrNull() ?: 0L
        if (total == 0L) 0f else (total - avail).toFloat() / total
    }

    val storageTotal: String = run {
        val stat = StatFs(Environment.getDataDirectory().path)
        "%.1f GB".format(stat.totalBytes / 1_073_741_824.0)
    }
    val storageUsed: String = run {
        val stat = StatFs(Environment.getDataDirectory().path)
        val free = stat.availableBytes
        val total = stat.totalBytes
        "%.1f GB".format((total - free) / 1_073_741_824.0)
    }
    val storagePct: Float = run {
        val stat = StatFs(Environment.getDataDirectory().path)
        (stat.totalBytes - stat.availableBytes).toFloat() / stat.totalBytes
    }

    // ponytail: SD card / external storage — mounted + accessible.
    val sdCardAvailable: Boolean = run {
        val external = context.getExternalFilesDirs(null)
        external.size > 1 && external[1] != null && external[1]!!.canWrite()
    }
    val sdCardTotal: String = run {
        if (!sdCardAvailable) return@run "N/A"
        val dir = context.getExternalFilesDirs(null).getOrNull(1) ?: return@run "N/A"
        val stat = StatFs(dir.path)
        "%.1f GB".format(stat.totalBytes / 1_073_741_824.0)
    }
    val sdCardUsed: String = run {
        if (!sdCardAvailable) return@run "N/A"
        val dir = context.getExternalFilesDirs(null).getOrNull(1) ?: return@run "N/A"
        val stat = StatFs(dir.path)
        val free = stat.availableBytes
        val total = stat.totalBytes
        "%.1f GB".format((total - free) / 1_073_741_824.0)
    }
    val sdCardPct: Float = run {
        if (!sdCardAvailable) return@run 0f
        val dir = context.getExternalFilesDirs(null).getOrNull(1) ?: return@run 0f
        val stat = StatFs(dir.path)
        (stat.totalBytes - stat.availableBytes).toFloat() / stat.totalBytes
    }

    // ponytail: BatteryManager API — no root needed, works on all devices.
    private val batteryIntent: Intent? = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))

    val batteryLevel: Int = batteryIntent?.let {
        val level = it.getIntExtra(BatteryManager.EXTRA_LEVEL, 0)
        val scale = it.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
        if (scale > 0) (level * 100) / scale else 0
    } ?: 0

    val batteryHealth: String = batteryIntent?.let {
        when (it.getIntExtra(BatteryManager.EXTRA_HEALTH, 0)) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Dead"
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over Voltage"
            BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
            else -> "Unknown"
        }
    } ?: "Unknown"

    val batteryTech: String = batteryIntent?.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY) ?: "Unknown"

    val batteryTemp: String = batteryIntent?.let {
        val temp = it.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0)
        "%.1f".format(temp / 10f)
    } ?: "0"

    val batteryVoltage: String = batteryIntent?.let {
        it.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0).toString()
    } ?: "0"

    val batteryStatus: String = batteryIntent?.let {
        when (it.getIntExtra(BatteryManager.EXTRA_STATUS, 0)) {
            BatteryManager.BATTERY_STATUS_CHARGING -> "Charging"
            BatteryManager.BATTERY_STATUS_DISCHARGING -> "Discharging"
            BatteryManager.BATTERY_STATUS_FULL -> "Full"
            BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "Not Charging"
            else -> "Unknown"
        }
    } ?: "Unknown"

    val batteryPlugged: String = batteryIntent?.let {
        when (it.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)) {
            BatteryManager.BATTERY_PLUGGED_AC -> "AC"
            BatteryManager.BATTERY_PLUGGED_USB -> "USB"
            BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless"
            else -> "None"
        }
    } ?: "None"

    // ponytail: current_now from sysfs — requires root, falls back to N/A.
    val batteryCurrentNow: String = RootUtil.execOrNull(
        "cat /sys/class/power_supply/battery/current_now 2>/dev/null"
    )?.trim()?.let { raw ->
        val mA = raw.toIntOrNull()?.div(1000) // uA to mA
        if (mA != null) "${kotlin.math.abs(mA)} mA" else null
    } ?: "N/A"

    val socVendor: String = run {
        val cpuInfo = readProc("/proc/cpuinfo")?.lowercase() ?: ""
        when {
            "qualcomm" in cpuInfo || "qcom" in cpuInfo -> "Qualcomm Snapdragon"
            "mediatek" in cpuInfo || cpuInfo.contains(": mt") -> "MediaTek"
            "exynos" in cpuInfo || "universal" in cpuInfo -> "Exynos"
            "kirin" in cpuInfo || "hisilicon" in cpuInfo -> "Kirin"
            "google" in cpuInfo || "tensor" in cpuInfo -> "Google Tensor"
            else -> "Unknown"
        }
    }

    val thermalZones: List<ThermalZone> = run {
        val dir = File("/sys/class/thermal")
        val zones = dir.listFiles { f -> f.name.startsWith("thermal_zone") }?.sortedBy { it.name } ?: emptyList()
        zones.mapNotNull { zone ->
            val type = try { File(zone, "type").readText().trim() } catch (_: Exception) { return@mapNotNull null }
            val temp = try { File(zone, "temp").readText().trim().toFloat() } catch (_: Exception) { return@mapNotNull null }
            ThermalZone(type.replaceFirstChar { it.uppercase() }, temp / 1000f)
        }
    }

    val gpuModel: String = readProc("/sys/class/kgsl/kgsl-3d0/gpu_model")
        ?: readProc("/d/kgsl/kgsl-3d0/gpu_model")
        ?: readProc("/proc/gpu")?.lines()?.firstOrNull { it.contains("model", true) }?.substringAfter(":")
            ?.trim()
        ?: readProc("/sys/kernel/gpu/gpu_model")?.trim()
        ?: "N/A"
    val gpuFreq: String = readProc("/sys/class/kgsl/kgsl-3d0/gpuclk")?.trim()?.let {
        "${it.toInt() / 1_000_000}MHz"
    } ?: readProc("/sys/class/kgsl/kgsl-3d0/devfreq/cur_freq")?.trim()?.let {
        "${it.toInt() / 1_000_000}MHz"
    } ?: readProc("/sys/class/kgsl/kgsl-3d0/devfreq/available_frequencies")?.trim()?.let {
        val mhz = it.split(" ").mapNotNull { v -> v.toIntOrNull() }.maxOrNull()
        if (mhz != null) "${mhz / 1_000_000}MHz" else null
    } ?: "N/A"
    val gpuUsage: String = readProc("/sys/class/kgsl/kgsl-3d0/gpubusy")?.trim()?.let {
        val parts = it.split(" ")
        if (parts.size >= 2) {
            val busy = parts[0].toLongOrNull() ?: 0L
            val total = parts[1].toLongOrNull() ?: 1L
            if (total > 0) "${(busy * 100 / total)}%" else "0%"
        } else null
    } ?: "N/A"

    // ponytail: GPU temp from thermal zones (type contains "gpu") or kgsl sysfs.
    val gpuTemp: Float = run {
        // Try thermal zones first — most reliable on Qualcomm/MediaTek
        val gpuZone = thermalZones.firstOrNull { it.label.lowercase().contains("gpu") }
        if (gpuZone != null) return@run gpuZone.celsius

        // Adreno kgsl path
        readProc("/sys/class/kgsl/kgsl-3d0/temp")?.trim()?.toFloatOrNull()?.let { return@run it / 1000f }

        // MediaTek thermal
        readProc("/sys/class/thermal/thermal_zone1/temp")?.trim()?.toFloatOrNull()?.let { return@run it / 1000f }

        0f
    }

    private fun readProc(path: String): String? = try {
        BufferedReader(FileReader(path)).use { it.readText().trim() }
    } catch (_: Exception) { null }
}
