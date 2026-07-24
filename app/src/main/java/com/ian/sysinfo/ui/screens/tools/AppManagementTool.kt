package com.ian.sysinfo.ui.screens.tools

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import com.ian.sysinfo.util.RootUtil

// ponytail: currently a raw `pm`/`dumpsys` text dump. Swap the bodies below for a
// PackageManager-backed app list (icon, label, per-app toggle) later without touching
// any other tool file — that's the whole point of splitting these out.
fun appManagementTool(deps: ToolDeps): ToolDef = ToolDef(
    icon = Icons.Filled.Apps,
    title = "App Management",
    subtitle = "Activity launcher, debloating, disable/enable apps",
    popupTitle = "App Management",
    popupOptions = listOf(
        PopupAction("Debloater", "Remove/disable system apps") {
            val packages = RootUtil.execOrNull("pm list packages -s | head -30") ?: "N/A"
            deps.setResult("System packages (first 30):\n$packages")
        },
        PopupAction("Activity Launcher", "Launch hidden activities") {
            val activities = RootUtil.execOrNull("dumpsys package | grep -A1 'Activity' | head -20") ?: "N/A"
            deps.setResult("Recent activities:\n$activities")
        },
        PopupAction("App Info", "View/manage app details") {
            val packages = RootUtil.execOrNull("pm list packages -3 | head -20") ?: "N/A"
            deps.setResult("User packages (first 20):\n$packages")
        },
    )
)
