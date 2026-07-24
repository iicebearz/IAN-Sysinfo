package com.ian.sysinfo.ui.screens.tools

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Insights
import com.ian.sysinfo.util.RootUtil

fun realtimeMonitorTool(deps: ToolDeps): ToolDef = ToolDef(
    icon = Icons.Filled.Insights,
    title = "Real-time Monitor",
    subtitle = "FPS counter, process and system load tracking",
    popupTitle = "Real-time Monitor",
    popupOptions = listOf(
        PopupAction("FPS Counter", "On-screen frame rate monitor") {
            deps.runAsync("dumpsys SurfaceFlinger --latency | head -5")
        },
        PopupAction("CPU Monitor", "Per-core usage and frequency") {
            deps.runAsync("top -bn1 | head -15")
        },
        PopupAction("Network Monitor", "Real-time network traffic") {
            val rx = RootUtil.execOrNull("cat /sys/class/net/wlan0/statistics/rx_bytes") ?: "0"
            val tx = RootUtil.execOrNull("cat /sys/class/net/wlan0/statistics/tx_bytes") ?: "0"
            val rxMb = rx.toLongOrNull()?.div(1048576) ?: 0
            val txMb = tx.toLongOrNull()?.div(1048576) ?: 0
            deps.setResult("Network traffic:\nRX: ${rxMb}MB\nTX: ${txMb}MB")
        },
    )
)
