package com.ian.sysinfo.util.tools

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import com.ian.sysinfo.util.RootUtil
import com.ian.sysinfo.util.StoragePermissionHelper

fun kernelFlasherTool(deps: ToolDeps): ToolDef = ToolDef(
    icon = Icons.Filled.Bolt,
    title = "Kernel Flasher",
    subtitle = "Flash kernel, backup/restore boot partition",
    popupTitle = "Kernel Flasher",
    popupOptions = listOf(
        PopupAction("Flash Kernel", "Select and flash a kernel image") {
            deps.setResult("Place kernel image in /sdcard/Download/\nThen use: dd if=<image> of=/dev/block/by-name/boot")
        },
        PopupAction("Backup Boot", "Backup current boot partition") {
            deps.setResult("Backing up boot partition...")
            deps.runAsync(buildBackupCmd("boot"))
        },
        PopupAction("Backup Vendor", "Backup current vendor partition") {
            deps.setResult("Backing up vendor partition...")
            deps.runAsync(buildBackupCmd("vendor"))
        },
        PopupAction("Restore Boot", "Restore from backup") {
            if (!StoragePermissionHelper.hasPermission(deps.context)) {
                deps.setResult("Storage permission not granted.\nCannot access backups.")
            } else {
                val backups = RootUtil.execOrNull("ls ${IanToolbox.KERNEL_FLASHER}/boot_*.img 2>/dev/null | head -5")
                deps.setResult(
                    if (backups != null) "Available backups:\n$backups"
                    else "No backup found in ${IanToolbox.KERNEL_FLASHER}/"
                )
            }
        },
    ),
    titleKey = "kernel_title",
    subtitleKey = "kernel_sub",
)

private fun buildBackupCmd(partition: String): String {
    val ts = java.text.SimpleDateFormat("yyyyMMdd_HHmmss", java.util.Locale.US).format(java.util.Date())
    val dir = IanToolbox.KERNEL_FLASHER
    val filename = "${partition}_${ts}.img"
    val logFile = "$dir/backup.log"

    return """
        |mkdir -p $dir
        |dd if=/dev/block/by-name/$partition of=$dir/$filename
        |echo '---' >> $logFile
        |echo 'Timestamp: $ts' >> $logFile
        |echo 'Partition: $partition' >> $logFile
        |echo 'File: $filename' >> $logFile
        |echo 'Size: $(ls -la $dir/$filename | awk "{print \$5}") bytes' >> $logFile
    """.trimMargin()
}
