package com.ian.sysinfo.ui.screens.tools

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import com.ian.sysinfo.util.RootUtil

fun kernelFlasherTool(deps: ToolDeps): ToolDef = ToolDef(
    icon = Icons.Filled.Bolt,
    title = "Kernel Flasher",
    subtitle = "Horizon Logic & Capntrips, A/B partition support",
    popupTitle = "Kernel Flasher",
    popupOptions = listOf(
        PopupAction("Flash Kernel", "Select and flash a kernel image") {
            deps.setResult("Place kernel image in /sdcard/Download/\nThen use: dd if=<image> of=/dev/block/by-name/boot")
        },
        PopupAction("Backup Boot", "Backup current boot partition") {
            deps.setResult("Backing up boot partition...")
            deps.runAsync("dd if=/dev/block/by-name/boot of=/sdcard/boot_backup.img")
        },
        PopupAction("Restore Boot", "Restore from backup") {
            val exists = RootUtil.execOrNull("ls /sdcard/boot_backup.img")
            deps.setResult(
                if (exists != null) "Backup found: /sdcard/boot_backup.img\nUse: dd if=/sdcard/boot_backup.img of=/dev/block/by-name/boot"
                else "No backup found at /sdcard/boot_backup.img"
            )
        },
    )
)
