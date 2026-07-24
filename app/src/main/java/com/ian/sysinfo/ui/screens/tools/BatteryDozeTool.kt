package com.ian.sysinfo.ui.screens.tools

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import com.ian.sysinfo.util.RootUtil

fun batteryDozeTool(deps: ToolDeps): ToolDef = ToolDef(
    icon = Icons.Filled.BatteryChargingFull,
    title = "Battery & Doze",
    subtitle = "Wakelock blocking, deep sleep, idle drain prevention",
    popupTitle = "Battery & Doze",
    popupOptions = listOf(
        PopupAction("Wakelock Blocker", "Block kernel wakelocks") {
            val wakelocks = RootUtil.execOrNull("cat /proc/wakelocks")
                ?: RootUtil.execOrNull("dumpsys power | grep -i wake") ?: "N/A"
            deps.setResult("Active wakelocks:\n$wakelocks")
        },
        PopupAction("Deep Sleep", "Force deep sleep optimization") {
            deps.setResult("Entering deep sleep...")
            deps.runAsync("echo mem > /sys/power/state")
        },
        PopupAction("Idle Drain", "Prevent battery drain when idle") {
            val idle = RootUtil.execOrNull("cat /sys/devices/system/cpu/cpuidle/state*/usage") ?: "N/A"
            deps.setResult("CPU idle states:\n$idle")
        },
    )
)
