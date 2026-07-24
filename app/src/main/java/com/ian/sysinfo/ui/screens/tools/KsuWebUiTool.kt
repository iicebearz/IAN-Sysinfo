package com.ian.sysinfo.ui.screens.tools

import android.content.Intent
import android.net.Uri
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Public
import com.ian.sysinfo.util.RootUtil

fun ksuWebUiTool(deps: ToolDeps): ToolDef = ToolDef(
    icon = Icons.Filled.Public,
    title = "KsuWebUI",
    subtitle = "Embedded WebUI for KernelSU module management",
    popupTitle = "KsuWebUI",
    popupOptions = listOf(
        PopupAction("Launch WebUI", "Open KernelSU WebUI interface") {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("http://localhost:8080"))
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try {
                deps.context.startActivity(intent)
            } catch (_: Exception) {
                deps.setResult("KernelSU WebUI not available.\nRequires KernelSU manager installed.")
            }
        },
        PopupAction("Module Manager", "Manage installed modules") {
            val modules = RootUtil.execOrNull("ls /data/adb/modules") ?: "No modules found"
            deps.setResult("Installed modules:\n$modules")
        },
    )
)
