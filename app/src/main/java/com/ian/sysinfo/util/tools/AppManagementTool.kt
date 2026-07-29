package com.ian.sysinfo.util.tools

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ian.sysinfo.ui.FullScreenTool
import com.ian.sysinfo.ui.PopupButton
import com.ian.sysinfo.util.RootUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class PkgInfo(val name: String, val isSystem: Boolean)

private const val CAT_SYSTEM = "System Apps"
private const val CAT_USER = "User Apps"

const val APP_MANAGEMENT_TITLE = "App Management"

fun appManagementTool(deps: ToolDeps): ToolDef = ToolDef(
    icon = Icons.Filled.Apps,
    title = APP_MANAGEMENT_TITLE,
    subtitle = "Debloater, disable/enable/restore system apps",
    popupTitle = "App Management",
    popupOptions = emptyList(),
)

@Composable
fun AppManagementPage(visible: Boolean, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(true) }
    var packages by remember { mutableStateOf(listOf<PkgInfo>()) }
    var selected by remember { mutableStateOf(setOf<String>()) }
    var searchQuery by remember { mutableStateOf("") }
    var statusMsg by remember { mutableStateOf("") }

    // ponytail: lazy load — fetch all packages once, filter client-side
    fun loadPackages() {
        scope.launch(Dispatchers.IO) {
            loading = true
            val sysRaw = RootUtil.execOrNull("pm list packages -s") ?: ""
            val userRaw = RootUtil.execOrNull("pm list packages -3") ?: ""
            val sys = sysRaw.lines().mapNotNull { it.removePrefix("package:").trim().ifEmpty { null } }
            val user = userRaw.lines().mapNotNull { it.removePrefix("package:").trim().ifEmpty { null } }
            packages = sys.map { PkgInfo(it, true) } + user.filter { it !in sys }.map { PkgInfo(it, false) }
            withContext(Dispatchers.Main) { loading = false }
        }
    }

    LaunchedEffect(visible) { if (visible) loadPackages() }

    fun togglePkg(pkg: String) {
        selected = if (pkg in selected) selected - pkg else selected + pkg
    }

    fun action(cmd: String, label: String) {
        scope.launch(Dispatchers.IO) {
            selected.forEach { RootUtil.exec("$cmd $it") }
            withContext(Dispatchers.Main) {
                statusMsg = "$label: ${selected.size} apps processed"
                selected = emptySet()
                loadPackages()
            }
        }
    }

    val filtered = packages.filter {
        searchQuery.isBlank() || it.name.contains(searchQuery, ignoreCase = true)
    }

    FullScreenTool(visible = visible, onDismiss = onBack, title = "App Management") {
        Column(Modifier.fillMaxSize()) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search packages") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))

            if (loading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    items(filtered, key = { it.name }) { pkg ->
                        val checked = pkg.name in selected
                        Surface(
                            onClick = { togglePkg(pkg.name) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (checked) MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                                    else MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(checked = checked, onCheckedChange = { togglePkg(pkg.name) })
                                Column(Modifier.weight(1f)) {
                                    Text(pkg.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    Text(
                                        if (pkg.isSystem) "System" else "User",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
                if (statusMsg.isNotEmpty()) {
                    Text(statusMsg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(4.dp))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PopupButton("Uninstall (${selected.size})", onClick = { action("pm uninstall -k --user 0", "Uninstalled") }, enabled = selected.isNotEmpty(), modifier = Modifier.weight(1f))
                    PopupButton("Disable", onClick = { action("pm disable", "Disabled") }, enabled = selected.isNotEmpty(), modifier = Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PopupButton("Enable", onClick = { action("pm enable", "Enabled") }, enabled = selected.isNotEmpty(), modifier = Modifier.weight(1f))
                    PopupButton("Restore", onClick = { action("pm install-existing", "Restored") }, enabled = selected.isNotEmpty(), modifier = Modifier.weight(1f))
                }
            }
        }
    }
}
