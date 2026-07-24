package com.ian.sysinfo.ui.screens.tools

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Speed
import com.ian.sysinfo.util.RootUtil

fun cpuGpuTuningTool(deps: ToolDeps): ToolDef = ToolDef(
    icon = Icons.Filled.Speed,
    title = "CPU/GPU Tuning",
    subtitle = "Governor control, frequency management, boost profiles",
    popupTitle = "CPU/GPU Tuning",
    popupOptions = listOf(
        PopupAction("Governor Control", "Set CPU governor & scheduling") {
            val gov = RootUtil.execOrNull("cat /sys/devices/system/cpu/cpu0/cpufreq/scaling_governor") ?: "unknown"
            val available = RootUtil.execOrNull("cat /sys/devices/system/cpu/cpu0/cpufreq/scaling_available_governors") ?: "N/A"
            deps.setResult("Current governor: $gov\n\nAvailable:\n$available")
        },
        PopupAction("Frequency Limits", "Min/max frequency per cluster") {
            val cores = Runtime.getRuntime().availableProcessors()
            val info = (0 until cores).joinToString("\n") { i ->
                val min = RootUtil.execOrNull("cat /sys/devices/system/cpu/cpu$i/cpufreq/scaling_min_freq") ?: "?"
                val max = RootUtil.execOrNull("cat /sys/devices/system/cpu/cpu$i/cpufreq/scaling_max_freq") ?: "?"
                "CPU$i: ${min.toIntOrNull()?.div(1000) ?: "?"}-${max.toIntOrNull()?.div(1000) ?: "?"}MHz"
            }
            deps.setResult(info)
        },
        PopupAction("Boost Profiles", "Gaming, balanced, power-save presets") {
            deps.setResult(
                "Profiles:\n" +
                    "• Gaming: performance governor, max freq\n" +
                    "• Balanced: schedutil, auto freq\n" +
                    "• Power-save: powersave, min freq"
            )
        },
    )
)
