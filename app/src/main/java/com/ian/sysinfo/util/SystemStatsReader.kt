package com.ian.sysinfo.util

import android.app.ActivityManager
import android.content.Context
import android.content.IntentFilter
import android.os.BatteryManager

data class SystemStats(
    val cpuLoadPercent: Double = -1.0,
    val cpuFreqMhz: Int = -1,
    val gpuLoadPercent: Double = -1.0,
    val gpuFreqMhz: Int = -1,
    val tempCelsius: Double = -1.0,
    val ramUsedMb: Long = -1L,
    val ramTotalMb: Long = -1L
)

/**
 * Reads lightweight system stats for the overlay.
 * - RAM & temperature use plain Android APIs (no root required).
 * - CPU & GPU read from sysfs via RootUtil, since those paths are
 *   normally locked down and this app already runs with root access.
 * Intended to be polled roughly once per second (heavier than FPS sampling).
 */
class SystemStatsReader(private val context: Context) {

    private var lastCpuTotal = 0L
    private var lastCpuIdle = 0L

    fun read(): SystemStats {
        val mem = memInfo()
        return SystemStats(
            cpuLoadPercent = readCpuLoad(),
            cpuFreqMhz = readCpuFreq(),
            gpuLoadPercent = readGpuLoad(),
            gpuFreqMhz = readGpuFreq(),
            tempCelsius = readTemperature(),
            ramUsedMb = mem?.let { (it.totalMem - it.availMem) / (1024 * 1024) } ?: -1L,
            ramTotalMb = mem?.let { it.totalMem / (1024 * 1024) } ?: -1L
        )
    }

    private fun exec(cmd: String): String? {
        val r = RootUtil.exec(cmd)
        return if (r.isSuccess) r.out.joinToString("\n") else null
    }

    // -- CPU load: delta of /proc/stat aggregate line between polls --
    private fun readCpuLoad(): Double {
        return try {
            val line = exec("cat /proc/stat")
                ?.lineSequence()
                ?.firstOrNull { it.startsWith("cpu ") } ?: return -1.0
            val parts = line.trim().split("\\s+".toRegex()).drop(1).mapNotNull { it.toLongOrNull() }
            if (parts.size < 4) return -1.0
            val idle = parts[3] + parts.getOrElse(4) { 0L }
            val total = parts.sum()
            if (lastCpuTotal == 0L) {
                lastCpuTotal = total; lastCpuIdle = idle
                return -1.0
            }
            val dTotal = total - lastCpuTotal
            val dIdle = idle - lastCpuIdle
            lastCpuTotal = total; lastCpuIdle = idle
            if (dTotal <= 0) return -1.0
            ((dTotal - dIdle).toDouble() / dTotal.toDouble() * 100.0).coerceIn(0.0, 100.0)
        } catch (_: Exception) { -1.0 }
    }

    // -- CPU freq: highest current clock across online cores --
    private fun readCpuFreq(): Int {
        return try {
            var maxKhz = -1
            for (i in 0..11) {
                val out = exec("cat /sys/devices/system/cpu/cpu$i/cpufreq/scaling_cur_freq") ?: continue
                val khz = out.trim().toIntOrNull() ?: continue
                if (khz > maxKhz) maxKhz = khz
            }
            if (maxKhz > 0) maxKhz / 1000 else -1
        } catch (_: Exception) { -1 }
    }

    // -- GPU load: Adreno kgsl busy counter ("busy_cycles total_cycles") --
    private fun readGpuLoad(): Double {
        return try {
            val out = exec("cat /sys/class/kgsl/kgsl-3d0/gpubusy") ?: return -1.0
            val nums = out.trim().split("\\s+".toRegex()).mapNotNull { it.toDoubleOrNull() }
            if (nums.size < 2 || nums[1] <= 0.0) return -1.0
            (nums[0] / nums[1] * 100.0).coerceIn(0.0, 100.0)
        } catch (_: Exception) { -1.0 }
    }

    // -- GPU freq: Adreno devfreq current frequency (Hz -> MHz) --
    private fun readGpuFreq(): Int {
        return try {
            val out = exec("cat /sys/class/kgsl/kgsl-3d0/devfreq/cur_freq") ?: return -1
            val hz = out.trim().toLongOrNull() ?: return -1
            (hz / 1_000_000).toInt()
        } catch (_: Exception) { -1 }
    }

    // -- Temperature: battery temp via Android API (tenths of a degree) --
    private fun readTemperature(): Double {
        return try {
            val sticky = context.registerReceiver(null, IntentFilter("android.intent.action.BATTERY_CHANGED"))
            val tenths = sticky?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1
            if (tenths > 0) tenths / 10.0 else -1.0
        } catch (_: Exception) { -1.0 }
    }

    // -- RAM: ActivityManager.MemoryInfo, no root needed --
    private fun memInfo(): ActivityManager.MemoryInfo? = try {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)
        info
    } catch (_: Exception) { null }
}
