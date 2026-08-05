package com.ian.sysinfo.util.tools

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ian.sysinfo.ui.FullScreenTool
import com.ian.sysinfo.util.RootUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

const val WIREGUARD_TITLE = "WireGuard"

private const val WIREGUARD_VERSION_PATH = "/sys/module/wireguard/version"
private const val WIREGUARD_MODULE_PATH = "/sys/module/wireguard"

fun wireGuardTool(deps: ToolDeps): ToolDef = ToolDef(
    icon = Icons.Filled.VpnKey,
    title = WIREGUARD_TITLE,
    subtitle = "WireGuard kernel module status",
    popupTitle = WIREGUARD_TITLE,
    popupOptions = emptyList(),
)

@Composable
fun WireGuardPage(visible: Boolean, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(true) }
    var moduleLoaded by remember { mutableStateOf(false) }
    var version by remember { mutableStateOf("") }

    fun reload() {
        scope.launch(Dispatchers.IO) {
            loading = true
            moduleLoaded = RootUtil.testFile(WIREGUARD_MODULE_PATH)
            version = if (moduleLoaded) RootUtil.readSysfs(WIREGUARD_VERSION_PATH)?.trim() ?: "Unknown" else ""
            loading = false
        }
    }

    LaunchedEffect(visible) { if (visible) reload() }

    FullScreenTool(visible = visible, onDismiss = onBack, title = WIREGUARD_TITLE) {
        if (loading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(shape = RoundedCornerShape(10.dp), color = if (moduleLoaded) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else MaterialTheme.colorScheme.error.copy(alpha = 0.15f)) {
                            Text(
                                if (moduleLoaded) "LOADED" else "NOT LOADED",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (moduleLoaded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                        Column {
                            Text("Kernel Module", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            if (moduleLoaded && version.isNotEmpty()) {
                                Text("Version $version", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                if (!moduleLoaded) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("WireGuard module not detected", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text("This kernel may not include WireGuard support. Check your kernel configuration or flash a kernel with WireGuard built-in.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
                OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth().height(44.dp), shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant)) {
                    Text("Close", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
