package com.ian.sysinfo.util.tools

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Dns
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

internal const val DNS_CHANGER_TITLE = "DNS Changer"

fun dnsChangerTool(deps: ToolDeps): ToolDef = ToolDef(
    icon = Icons.Filled.Dns,
    title = DNS_CHANGER_TITLE,
    subtitle = "Quick DNS switching",
    popupTitle = DNS_CHANGER_TITLE,
    popupOptions = emptyList(),
    titleKey = "dns_title",
    subtitleKey = "dns_sub",
)

private data class DnsProvider(
    val name: String,
    val primary: String,
    val secondary: String,
    val description: String
)

private val dnsProviders = listOf(
    DnsProvider("Cloudflare", "1.1.1.1", "1.0.0.1", "Fast, privacy-focused"),
    DnsProvider("Google", "8.8.8.8", "8.8.4.4", "Reliable, widely used"),
    DnsProvider("Quad9", "9.9.9.9", "149.112.112.112", "Security-focused, blocks malware"),
    DnsProvider("OpenDNS", "208.67.222.222", "208.67.220.220", "Cisco, content filtering"),
    DnsProvider("AdGuard", "94.140.14.14", "94.140.15.15", "Ad blocking"),
    DnsProvider("NextDNS", "45.90.28.0", "45.90.30.0", "Customizable blocking"),
    DnsProvider("Custom", "", "", "Enter your own DNS servers")
)

@Composable
fun DnsChangerPage(visible: Boolean, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var currentDns by remember { mutableStateOf("") }
    var selectedProvider by remember { mutableStateOf<Int?>(null) }
    var customPrimary by remember { mutableStateOf("") }
    var customSecondary by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }

    fun loadCurrentDns() {
        scope.launch(Dispatchers.IO) {
            loading = true
            try {
                currentDns = getCurrentDns()
            } catch (e: Exception) {
                status = "Error loading DNS: ${e.message}"
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(visible) {
        if (visible) loadCurrentDns()
    }

    FullScreenTool(visible = visible, onDismiss = onBack, title = DNS_CHANGER_TITLE) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Current DNS
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text("Current DNS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (loading) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Text(
                            currentDns.ifEmpty { "System default" },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Provider list
            Text("Select DNS Provider", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

            dnsProviders.forEachIndexed { index, provider ->
                DnsProviderCard(
                    provider = provider,
                    isSelected = selectedProvider == index,
                    onClick = { selectedProvider = index }
                )
            }

            // Custom DNS inputs
            if (selectedProvider == dnsProviders.lastIndex) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = customPrimary,
                        onValueChange = { customPrimary = it },
                        modifier = Modifier.weight(1f),
                        label = { Text("Primary DNS") },
                        placeholder = { Text("8.8.8.8") }
                    )
                    OutlinedTextField(
                        value = customSecondary,
                        onValueChange = { customSecondary = it },
                        modifier = Modifier.weight(1f),
                        label = { Text("Secondary DNS") },
                        placeholder = { Text("8.8.4.4") }
                    )
                }
            }

            // Apply button
            PopupButton(
                text = "Apply DNS",
                onClick = {
                    if (selectedProvider != null) {
                        val provider = dnsProviders[selectedProvider!!]
                        val primary = if (selectedProvider == dnsProviders.lastIndex) customPrimary else provider.primary
                        val secondary = if (selectedProvider == dnsProviders.lastIndex) customSecondary else provider.secondary

                        if (primary.isBlank()) {
                            status = "Please enter a DNS server"
                            return@PopupButton
                        }

                        scope.launch(Dispatchers.IO) {
                            val result = setDns(primary, secondary)
                            status = result
                            loadCurrentDns()
                        }
                    }
                },
                color = MaterialTheme.colorScheme.tertiary
            )

            // Reset button
            PopupButton(
                text = "Reset to System Default",
                onClick = {
                    scope.launch(Dispatchers.IO) {
                        val result = resetDns()
                        status = result
                        loadCurrentDns()
                    }
                },
                color = MaterialTheme.colorScheme.error
            )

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
private fun DnsProviderCard(
    provider: DnsProvider,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(provider.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                if (provider.primary.isNotEmpty()) {
                    Text("${provider.primary} • ${provider.secondary}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(provider.description, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
            }
            if (isSelected) {
                Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            }
        }
    }
}

// ── Shell functions ──

private fun isValidIpAddress(ip: String): Boolean {
    if (ip.isBlank()) return false
    val parts = ip.split(".")
    if (parts.size != 4) return false
    return parts.all { part ->
        part.toIntOrNull()?.let { it in 0..255 } == true
    }
}

private fun getCurrentDns(): String {
    // Try to read from net.dns1
    val dns1 = RootUtil.execOrNull("getprop net.dns1")
    val dns2 = RootUtil.execOrNull("getprop net.dns2")

    return when {
        !dns1.isNullOrBlank() && !dns2.isNullOrBlank() -> "$dns1, $dns2"
        !dns1.isNullOrBlank() -> dns1
        else -> ""
    }
}

private fun setDns(primary: String, secondary: String): String {
    if (!isValidIpAddress(primary)) return "Invalid primary DNS IP: $primary"
    if (secondary.isNotBlank() && !isValidIpAddress(secondary)) return "Invalid secondary DNS IP: $secondary"

    // Set DNS properties
    RootUtil.exec("setprop net.dns1 $primary")
    if (secondary.isNotBlank()) {
        RootUtil.exec("setprop net.dns2 $secondary")
    }

    // Try to update via settings if available
    RootUtil.exec("settings put global private_dns_mode hostname")
    RootUtil.exec("settings put global private_dns_specifier $primary")

    return "DNS set to $primary, $secondary"
}

private fun resetDns(): String {
    RootUtil.exec("setprop net.dns1 ''")
    RootUtil.exec("setprop net.dns2 ''")
    RootUtil.exec("settings put global private_dns_mode off")
    return "DNS reset to system default"
}
