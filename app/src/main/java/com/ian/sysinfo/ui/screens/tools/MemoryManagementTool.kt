package com.ian.sysinfo.ui.screens.tools

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Memory
import com.ian.sysinfo.util.RootUtil

fun memoryManagementTool(deps: ToolDeps): ToolDef = ToolDef(
    icon = Icons.Filled.Memory,
    title = "Memory Management",
    subtitle = "LMK tweaks, virtual memory, ZRAM, swap",
    popupTitle = "Memory Management",
    popupOptions = listOf(
        PopupAction("LMK Settings", "Low Memory Killer parameters") {
            val minfree = RootUtil.execOrNull("cat /sys/module/lowmemorykiller/parameters/minfree") ?: "N/A"
            val adj = RootUtil.execOrNull("cat /sys/module/lowmemorykiller/parameters/adj") ?: "N/A"
            deps.setResult("minfree: $minfree\nadj: $adj")
        },
        PopupAction("ZRAM Config", "Compressed swap tuning") {
            val size = RootUtil.execOrNull("cat /sys/block/zram0/disksize") ?: "N/A"
            val algo = RootUtil.execOrNull("cat /sys/block/zram0/comp_algorithm") ?: "N/A"
            val sizeLabel = size.toLongOrNull()?.div(1048576)?.let { "${it}MB" } ?: size
            deps.setResult("ZRAM size: $sizeLabel\nAlgorithm: $algo")
        },
        PopupAction("Swap Management", "Swap file/partition control") {
            val swap = RootUtil.execOrNull("swapon --show") ?: RootUtil.execOrNull("cat /proc/swaps") ?: "No swap"
            deps.setResult("Active swap:\n$swap")
        },
    )
)
