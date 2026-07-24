package com.ian.sysinfo.ui.screens.tools

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Construction
import com.ian.sysinfo.util.RootUtil

fun systemModdingTool(deps: ToolDeps): ToolDef = ToolDef(
    icon = Icons.Filled.Construction,
    title = "System Modding",
    subtitle = "Build.prop editor, SetEdit database integration",
    popupTitle = "System Modding",
    popupOptions = listOf(
        PopupAction("Build.prop Editor", "Edit system properties") {
            val props = RootUtil.execOrNull("getprop | head -50") ?: "N/A"
            deps.setResult("System properties (first 50):\n$props")
        },
        PopupAction("Settings Editor", "Modify system settings DB") {
            val settings = RootUtil.execOrNull("settings list system | head -20") ?: "N/A"
            deps.setResult("System settings:\n$settings")
        },
        PopupAction("DPI Changer", "Change display density") {
            val dpi = RootUtil.execOrNull("wm density") ?: "N/A"
            deps.setResult("Current DPI: $dpi\n\nTo change: wm density <dpi>")
        },
    )
)
