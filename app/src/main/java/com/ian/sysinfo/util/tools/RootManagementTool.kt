package com.ian.sysinfo.util.tools

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ian.sysinfo.ui.FullScreenTool
import com.ian.sysinfo.ui.PopupButton
import com.ian.sysinfo.util.RootUtil
import com.ian.sysinfo.util.i18n.str
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal const val ROOT_MANAGEMENT_TITLE = "Root Management"

fun rootManagementTool(deps: ToolDeps): ToolDef = ToolDef(
    icon = Icons.Filled.Security,
    title = ROOT_MANAGEMENT_TITLE,
    subtitle = "Module manager, app backup/restore",
    popupTitle = ROOT_MANAGEMENT_TITLE,
    popupOptions = emptyList(),
    titleKey = "root_mgmt_title",
    subtitleKey = "root_mgmt_sub",
)

private data class ModuleInfo(
    val name: String,
    val version: String,
    val enabled: Boolean,
    val path: String
)

private data class BackupInfo(
    val packageName: String,
    val timestamp: String,
    val size: String
)

@Composable
fun RootManagementPage(visible: Boolean, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableIntStateOf(0) }
    var modules by remember { mutableStateOf<List<ModuleInfo>>(emptyList()) }
    var backups by remember { mutableStateOf<List<BackupInfo>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var status by remember { mutableStateOf("") }

    fun loadModules() {
        scope.launch(Dispatchers.IO) {
            loading = true
            modules = listModules()
            loading = false
        }
    }

    fun loadBackups() {
        scope.launch(Dispatchers.IO) {
            loading = true
            backups = listBackups()
            loading = false
        }
    }

    LaunchedEffect(visible) {
        if (visible) {
            loadModules()
        }
    }

    FullScreenTool(visible = visible, onDismiss = onBack, title = ROOT_MANAGEMENT_TITLE) {
        Column(Modifier.fillMaxSize()) {
            // Tab row
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0; loadModules() },
                    text = { Text("Modules") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1; loadBackups() },
                    text = { Text("Backup") }
                )
            }

            Spacer(Modifier.height(8.dp))

            when (selectedTab) {
                0 -> ModulesTab(modules, loading, status, scope) { status = it; loadModules() }
                1 -> BackupTab(backups, loading, status, scope) { status = it; loadBackups() }
            }
        }
    }
}

@Composable
private fun ModulesTab(
    modules: List<ModuleInfo>,
    loading: Boolean,
    status: String,
    scope: kotlinx.coroutines.CoroutineScope,
    onStatusChange: (String) -> Unit
) {
    if (loading) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
    } else if (modules.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    Icons.Filled.Security,
                    contentDescription = null,
                    modifier = Modifier.size(48.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "No modules installed",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "Install modules via Magisk/KernelSU",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    } else {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            modules.forEach { module ->
                ModuleCard(module, scope, onStatusChange)
            }

            if (status.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

@Composable
private fun ModuleCard(
    module: ModuleInfo,
    scope: kotlinx.coroutines.CoroutineScope,
    onStatusChange: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(module.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("v${module.version}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Toggle switch
                    Switch(
                        checked = module.enabled,
                        onCheckedChange = { enabled ->
                            scope.launch(Dispatchers.IO) {
                                val result = toggleModule(module.name, enabled)
                                onStatusChange(result)
                            }
                        }
                    )
                    // Delete button
                    IconButton(
                        onClick = {
                            scope.launch(Dispatchers.IO) {
                                val result = removeModule(module.name)
                                onStatusChange(result)
                            }
                        }
                    ) {
                        Icon(
                            Icons.Filled.Delete,
                            contentDescription = "Remove",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            Text(
                module.path,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
            )
        }
    }
}

@Composable
private fun BackupTab(
    backups: List<BackupInfo>,
    loading: Boolean,
    status: String,
    scope: kotlinx.coroutines.CoroutineScope,
    onStatusChange: (String) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 4.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "Backup and restore app data. Requires root access.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PopupButton(
                text = "Backup All Apps",
                onClick = {
                    scope.launch(Dispatchers.IO) {
                        onStatusChange("Backing up apps...")
                        val result = backupAllApps()
                        onStatusChange(result)
                    }
                },
                modifier = Modifier.weight(1f)
            )
            PopupButton(
                text = "Refresh",
                onClick = { onStatusChange("") },
                modifier = Modifier.weight(1f),
                color = MaterialTheme.colorScheme.secondary
            )
        }

        if (loading) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (backups.isEmpty()) {
            Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Filled.Folder,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "No backups found",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            backups.forEach { backup ->
                BackupCard(backup, scope, onStatusChange)
            }
        }

        if (status.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                    Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
private fun BackupCard(
    backup: BackupInfo,
    scope: kotlinx.coroutines.CoroutineScope,
    onStatusChange: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(backup.packageName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Text("${backup.timestamp} • ${backup.size}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(
                    onClick = {
                        scope.launch(Dispatchers.IO) {
                            val result = restoreBackup(backup.packageName)
                            onStatusChange(result)
                        }
                    }
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Restore", modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

// ── Shell functions ──

private fun listModules(): List<ModuleInfo> {
    val result = RootUtil.exec("ls /data/adb/modules/ 2>/dev/null")
    if (!result.isSuccess) return emptyList()

    return result.out.filter { it.isNotBlank() }.mapNotNull { dir ->
        val name = dir.trim()
        val moduleProp = RootUtil.execOrNull("cat /data/adb/modules/$name/module.prop 2>/dev/null") ?: return@mapNotNull null
        val version = Regex("version=(.+)").find(moduleProp)?.groupValues?.get(1) ?: "unknown"
        val disableFile = RootUtil.testFile("/data/adb/modules/$name/disable")
        ModuleInfo(
            name = name,
            version = version,
            enabled = !disableFile,
            path = "/data/adb/modules/$name"
        )
    }
}

private fun toggleModule(name: String, enable: Boolean): String {
    return if (enable) {
        RootUtil.exec("rm -f /data/adb/modules/$name/disable")
        "Enabled: $name (reboot to apply)"
    } else {
        RootUtil.exec("touch /data/adb/modules/$name/disable")
        "Disabled: $name (reboot to apply)"
    }
}

private fun removeModule(name: String): String {
    RootUtil.exec("rm -rf /data/adb/modules/$name")
    return "Removed: $name (reboot to apply)"
}

private fun listBackups(): List<BackupInfo> {
    val backupDir = "/sdcard/IAN-TOOLBOX/backups"
    val result = RootUtil.exec("ls -la $backupDir/*.tar.gz 2>/dev/null")
    if (!result.isSuccess) return emptyList()

    return result.out.filter { it.contains(".tar.gz") }.mapNotNull { line ->
        val parts = line.trim().split("\\s+".toRegex())
        if (parts.size < 9) return@mapNotNull null
        val filename = parts.last()
        val size = formatSize(parts[4].toLongOrNull() ?: 0)
        val packageName = filename.removeSuffix(".tar.gz").substringBeforeLast("_")
        val timestamp = filename.substringAfterLast("_").removeSuffix(".tar.gz")
        BackupInfo(packageName, timestamp, size)
    }
}

private fun formatSize(bytes: Long): String {
    return when {
        bytes >= 1_073_741_824 -> "${bytes / 1_073_741_824} GB"
        bytes >= 1_048_576 -> "${bytes / 1_048_576} MB"
        bytes >= 1024 -> "${bytes / 1024} KB"
        else -> "$bytes B"
    }
}

private fun backupAllApps(): String {
    val backupDir = "/sdcard/IAN-TOOLBOX/backups"
    RootUtil.exec("mkdir -p $backupDir")

    val result = RootUtil.exec("pm list packages -3")
    if (!result.isSuccess) return "Failed to list packages"

    val packages = result.out.filter { it.startsWith("package:") }.map { it.removePrefix("package:") }
    var successCount = 0
    var failCount = 0

    for (pkg in packages) {
        val ts = java.text.SimpleDateFormat("yyyyMMdd_HHmmss", java.util.Locale.US).format(java.util.Date())
        val filename = "${pkg}_${ts}.tar.gz"
        val backupResult = RootUtil.exec("tar -czf $backupDir/$filename -C /data/data/$pkg . 2>/dev/null")
        if (backupResult.isSuccess) successCount++ else failCount++
    }

    return "Backed up $successCount apps ($failCount failed)\nLocation: $backupDir"
}

private fun restoreBackup(packageName: String): String {
    val backupDir = "/sdcard/IAN-TOOLBOX/backups"
    val result = RootUtil.exec("ls $backupDir/${packageName}_*.tar.gz 2>/dev/null | tail -1")
    val backupFile = result.out.firstOrNull()?.trim()

    if (backupFile.isNullOrBlank()) return "No backup found for $packageName"

    RootUtil.exec("rm -rf /data/data/$packageName/*")
    val restoreResult = RootUtil.exec("tar -xzf $backupFile -C /data/data/$packageName 2>/dev/null")
    RootUtil.exec("chown -R $(stat -c '%u:%g' /data/data/$packageName) /data/data/$packageName")

    return if (restoreResult.isSuccess) "Restored: $packageName" else "Failed to restore $packageName"
}
