package com.ian.sysinfo.util.tools.fps

import com.ian.sysinfo.util.RootUtil

data class OverlayMetrics(
    val fps: Int = 0,
    val cpuFreqs: List<String> = emptyList(),
    val gpuFreq: String = "N/A",
    val gpuLoad: String = "N/A",
    val thermalCpu: String = "N/A",
    val thermalGpu: String = "N/A",
    val thermalBattery: String = "N/A",
    val ramUsed: String = "N/A",
    val ramTotal: String = "N/A",
    val networkRx: String = "N/A",
    val networkTx: String = "N/A"
)

object FpsMetricsReader {

    fun readMetrics(): OverlayMetrics = OverlayMetrics(
        fps = readFps(),
        cpuFreqs = readCpuFreqs(),
        gpuFreq = readGpuFreq(),
        gpuLoad = readGpuLoad(),
        thermalCpu = readThermalZone("cpu"),
        thermalGpu = readThermalZone("gpu"),
        thermalBattery = readThermalZone("battery"),
        ramUsed = readMemInfo("MemAvailable"),
        ramTotal = readMemInfo("MemTotal"),
        networkRx = readNetBytes("rx_bytes"),
        networkTx = readNetBytes("tx_bytes")
    )

    // ponytail: SurfaceFlinger 1013 returns frame count, not direct FPS.
    // Full impl would track frames over interval. Stub returns 0.
    private fun readFps(): Int {
        val out = RootUtil.execOrNull("service call SurfaceFlinger 1013") ?: return 0
        // Response format: `Result: data(...)` — extract hex int
        val hex = Regex("data\\(0x([0-9a-fA-F]+)\\)").find(out)?.groupValues?.get(1) ?: return 0
        return hex.toLongOrNull(16)?.toInt() ?: 0
    }

    private fun readCpuFreqs(): List<String> {
        val result = mutableListOf<String>()
        var cpu = 0
        while (true) {
            val freq = RootUtil.execOrNull(
                "cat /sys/devices/system/cpu/cpu${cpu}/cpufreq/scaling_cur_freq"
            ) ?: break
            result.add("${freq} KHz")
            cpu++
        }
        return result
    }

    private fun readGpuFreq(): String {
        val paths = listOf(
            "/sys/class/kgsl/kgsl-3d0/gpuclk",
            "/sys/class/kgsl/kgsl-3d0/gpu_clock",
            "/sys/devices/platform/soc/3d00000.qcom,kgsl-3d0/kgsl/kgsl-3d0/gpuclk"
        )
        for (path in paths) {
            val freq = RootUtil.execOrNull("cat $path")
            if (freq != null) return freq
        }
        return "N/A"
    }

    private fun readGpuLoad(): String {
        val paths = listOf(
            "/sys/class/kgsl/kgsl-3d0/gpu_busy_percentage",
            "/sys/class/kgsl/kgsl-3d0/gpubusy"
        )
        for (path in paths) {
            val load = RootUtil.execOrNull("cat $path")
            if (load != null) return load
        }
        return "N/A"
    }

    // ponytail: linear scan for thermal zones matching name. Fine for a few dozen zones.
    private fun readThermalZone(keyword: String): String {
        for (i in 0..50) {
            val type = RootUtil.execOrNull("cat /sys/class/thermal/thermal_zone$i/type") ?: continue
            if (type.lowercase().contains(keyword)) {
                val temp = RootUtil.execOrNull("cat /sys/class/thermal/thermal_zone$i/temp")
                    ?: continue
                // Convert millidegrees to degrees if needed
                val tempVal = temp.toDoubleOrNull() ?: continue
                return if (tempVal > 1000) "${(tempVal / 1000).toInt()}°C" else "${tempVal.toInt()}°C"
            }
        }
        return "N/A"
    }

    private fun readMemInfo(key: String): String {
        val out = RootUtil.execOrNull("grep '$key' /proc/meminfo") ?: return "N/A"
        // Format: "MemTotal:       16384000 kB"
        val parts = out.split("\\s+".toRegex())
        if (parts.size < 2) return "N/A"
        val kb = parts[1].toLongOrNull() ?: return "N/A"
        return "${kb / 1024} MB"
    }

    private fun readNetBytes(direction: String): String {
        val out = RootUtil.execOrNull("cat /sys/class/net/wlan0/statistics/$direction") ?: return "N/A"
        val bytes = out.toLongOrNull() ?: return "N/A"
        return formatBytes(bytes)
    }

    private fun formatBytes(bytes: Long): String = when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> "${bytes / 1024} KB"
        bytes < 1024 * 1024 * 1024 -> "${bytes / (1024 * 1024)} MB"
        else -> "${"%.2f".format(bytes / (1024.0 * 1024 * 1024))} GB"
    }
}
