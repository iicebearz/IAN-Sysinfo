package com.ian.sysinfo.util.tools

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.NetworkCheck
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

const val TCP_CONGESTION_TITLE = "TCP Congestion"

private const val TCP_CONGESTION_PATH = "/proc/sys/net/ipv4/tcp_congestion_control"
private const val TCP_AVAILABLE_PATH = "/proc/sys/net/ipv4/tcp_available_congestion_control"

fun tcpCongestionTool(deps: ToolDeps): ToolDef = ToolDef(
    icon = Icons.Filled.NetworkCheck,
    title = TCP_CONGESTION_TITLE,
    subtitle = "TCP congestion algorithm selection",
    popupTitle = TCP_CONGESTION_TITLE,
    popupOptions = emptyList(),
)

@Composable
fun TcpCongestionPage(visible: Boolean, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(true) }
    var currentAlgo by remember { mutableStateOf("") }
    var availableAlgos by remember { mutableStateOf(listOf<String>()) }
    var status by remember { mutableStateOf("") }

    fun reload() {
        scope.launch(Dispatchers.IO) {
            loading = true
            currentAlgo = RootUtil.readSysfs(TCP_CONGESTION_PATH)?.trim() ?: "N/A"
            val raw = RootUtil.readSysfs(TCP_AVAILABLE_PATH)?.trim() ?: ""
            availableAlgos = raw.split("\\s+".toRegex()).filter { it.isNotBlank() }
            loading = false
        }
    }

    LaunchedEffect(visible) { if (visible) reload() }

    FullScreenTool(visible = visible, onDismiss = onBack, title = TCP_CONGESTION_TITLE) {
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
                    Column(Modifier.padding(14.dp)) {
                        Text("CURRENT ALGORITHM", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(4.dp))
                        Text(currentAlgo, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                }

                Text("Available algorithms", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

                if (availableAlgos.isEmpty()) {
                    Text("No algorithms found", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    availableAlgos.forEach { algo ->
                        val isSelected = algo == currentAlgo
                        Surface(
                            onClick = {
                                scope.launch(Dispatchers.IO) {
                                    RootUtil.writeSysfs(TCP_CONGESTION_PATH, algo)
                                    status = "Set to $algo"
                                    reload()
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(algo, style = MaterialTheme.typography.bodyMedium, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
                                if (isSelected) Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = status.isNotEmpty(), enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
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
