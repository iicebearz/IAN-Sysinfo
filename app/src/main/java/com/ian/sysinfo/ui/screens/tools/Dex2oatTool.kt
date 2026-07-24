package com.ian.sysinfo.ui.screens.tools

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code

fun dex2oatTool(deps: ToolDeps): ToolDef = ToolDef(
    icon = Icons.Filled.Code,
    title = "Dex2oat Compiler",
    subtitle = "On-device APK optimization for runtime performance",
    popupTitle = "Dex2oat Compiler",
    popupOptions = listOf(
        PopupAction("Compile All", "Re-optimize all installed apps") {
            deps.setResult("Compiling all apps...\nThis may take several minutes.")
            deps.runAsync("cmd package compile -a -f speed")
        },
        PopupAction("Compile System", "System apps only") {
            deps.setResult("Compiling system apps...")
            deps.runAsync("cmd package compile -s -f speed")
        },
        PopupAction("Speed Profile", "Profile-guided compilation") {
            deps.setResult("Running speed-profile compilation...")
            deps.runAsync("cmd package compile -m speed-profile -f")
        },
    )
)
