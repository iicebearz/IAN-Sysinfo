package com.ian.sysinfo.util.tools

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ian.sysinfo.ui.FullScreenTool
import com.ian.sysinfo.util.RootUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

internal const val WIFI_PASSWORD_TITLE = "WiFi Password Viewer"

fun wifiPasswordTool(deps: ToolDeps): ToolDef = ToolDef(
    icon = Icons.Filled.Key,
    title = WIFI_PASSWORD_TITLE,
    subtitle = "View saved WiFi passwords",
    popupTitle = WIFI_PASSWORD_TITLE,
    popupOptions = emptyList(),
    titleKey = "wifi_password_title",
    subtitleKey = "wifi_password_sub",
)

private data class SavedWifi(val ssid: String, val password: String)

@Composable
fun WifiPasswordPage(visible: Boolean, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var networks by remember { mutableStateOf<List<SavedWifi>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var revealedIndex by remember { mutableStateOf<Int?>(null) }

    fun loadNetworks() {
        scope.launch(Dispatchers.IO) {
            loading = true
            try {
                networks = getSavedWifiNetworks()
            } catch (e: Exception) {
                networks = emptyList()
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(visible) {
        if (visible) loadNetworks()
    }

    FullScreenTool(visible = visible, onDismiss = onBack, title = WIFI_PASSWORD_TITLE) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Text(
                "${networks.size} saved networks",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            // Loading
            if (loading) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
            }

            // Root check
            if (!RootUtil.isRooted) {
                Text(
                    "Root required to view saved passwords",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }

            // Empty state
            if (!loading && networks.isEmpty() && RootUtil.isRooted) {
                Text(
                    "No saved networks found",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Network list
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                itemsIndexed(networks) { index, wifi ->
                    WifiNetworkCard(
                        wifi = wifi,
                        isRevealed = revealedIndex == index,
                        onToggleReveal = {
                            revealedIndex = if (revealedIndex == index) null else index
                        },
                        onCopy = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val clip = ClipData.newPlainText("WiFi Password", "SSID: ${wifi.ssid}\nPassword: ${wifi.password}")
                            clipboard.setPrimaryClip(clip)
                        },
                        onShare = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, "SSID: ${wifi.ssid}\nPassword: ${wifi.password}")
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share WiFi Password"))
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun WifiNetworkCard(
    wifi: SavedWifi,
    isRevealed: Boolean,
    onToggleReveal: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            // SSID
            Text(
                wifi.ssid,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(Modifier.height(4.dp))

            // Password row
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (isRevealed) wifi.password else "••••••••",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onToggleReveal() }
                )

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = onCopy, modifier = Modifier.size(28.dp)) {
                        Icon(
                            Icons.Filled.ContentCopy,
                            contentDescription = "Copy",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onShare, modifier = Modifier.size(28.dp)) {
                        Icon(
                            Icons.Filled.Share,
                            contentDescription = "Share",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

// ── Shell functions ──

private fun getSavedWifiNetworks(): List<SavedWifi> {
    // Try cmd wifi first (Android 11+)
    val listResult = RootUtil.execOrNull("cmd wifi list-networks")
    if (!listResult.isNullOrBlank() && !listResult.contains("not found")) {
        return parseCmdWifiOutput(listResult)
    }

    // Fallback to XML (older Android)
    return parseWifiConfigStoreXml()
}

private fun parseCmdWifiOutput(output: String): List<SavedWifi> {
    val networks = mutableListOf<SavedWifi>()
    val lines = output.lines().drop(1) // skip header

    for (line in lines) {
        val parts = line.trim().split("\\s+".toRegex())
        if (parts.size >= 2) {
            val netId = parts[0]
            val ssid = parts[1].removeSurrounding("\"")

            val password = getWifiPassword(netId)
            networks.add(SavedWifi(ssid, password))
        }
    }
    return networks
}

private fun getWifiPassword(netId: String): String {
    val result = RootUtil.execOrNull("cmd wifi show-network $netId") ?: return "Open Network"

    val pskLine = result.lines().firstOrNull {
        it.contains("psk=", ignoreCase = true) || it.contains("password=", ignoreCase = true)
    }

    return pskLine?.substringAfter("=")?.trim()?.removeSurrounding("\"")?.ifEmpty { "Open Network" }
        ?: "Open Network"
}

private fun parseWifiConfigStoreXml(): List<SavedWifi> {
    val networks = mutableListOf<SavedWifi>()
    val xml = RootUtil.execOrNull("cat /data/misc/wifi/WifiConfigStore.xml") ?: return networks

    val ssidPattern = Regex("""SSID="([^"]+)"""")
    val pskPattern = Regex("""(?:psk|password)="([^"]+)"""")

    val ssids = ssidPattern.findAll(xml).map { it.groupValues[1] }.toList()
    val psks = pskPattern.findAll(xml).map { it.groupValues[1] }.toList()

    for (i in ssids.indices) {
        val password = psks.getOrNull(i) ?: "Open Network"
        networks.add(SavedWifi(ssids[i], password))
    }
    return networks
}
