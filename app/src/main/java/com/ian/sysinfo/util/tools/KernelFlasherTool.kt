package com.ian.sysinfo.util.tools

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import com.ian.sysinfo.util.RootUtil

private const val BACKUP_DIR = "/sdcard/IAN/Kernel/Backup"

// ponytail: timestamp generated at call time, not file load time.
private fun backupBootCmd(): String {
    val ts = java.lang.System.currentTimeMillis() / 1000
    return "mkdir -p $BACKUP_DIR && " +
        "dd if=/dev/block/by-name/boot of=$BACKUP_DIR/boot_${ts}.img && " +
        "echo 'Boot partition backup completed' > $BACKUP_DIR/backup.log && " +
        "echo 'File: boot_${ts}.img' >> $BACKUP_DIR/backup.log && " +
        "echo 'Date: $(date)' >> $BACKUP_DIR/backup.log && " +
        "echo 'Partition: boot' >> $BACKUP_DIR/backup.log"
}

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
            deps.setResult("Backing up boot partition to $BACKUP_DIR/...")
            deps.runAsync(backupBootCmd())
        },
        PopupAction("Restore Boot", "Restore from backup") {
            val backups = RootUtil.execOrNull("ls $BACKUP_DIR/boot_*.img 2>/dev/null | head -5")
            deps.setResult(
                if (backups != null) "Available backups in $BACKUP_DIR/:\n$backups"
                else "No backup found in $BACKUP_DIR/"
            )
        },
    )
)
