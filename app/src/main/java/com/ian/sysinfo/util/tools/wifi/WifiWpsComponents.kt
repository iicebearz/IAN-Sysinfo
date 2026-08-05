package com.ian.sysinfo.util.tools.wifi

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable
fun NetworkCard(net: WifiNet, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (net.hasWps) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
        else MaterialTheme.colorScheme.surface,
        tonalElevation = if (net.hasWps) 1.dp else 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (net.hasWps) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Row(
            Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(36.dp)) {
                Icon(
                    Icons.Filled.Wifi, null,
                    tint = when (signalBars(net.signalLevel)) {
                        4 -> Color(0xFF4CAF50)
                        3 -> Color(0xFF8BC34A)
                        2 -> Color(0xFFFFC107)
                        else -> Color(0xFFFF5722)
                    },
                    modifier = Modifier.size(20.dp)
                )
                Text("${net.signalLevel}", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Spacer(Modifier.width(10.dp))

            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        net.ssid.ifEmpty { "*Hidden*" },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, false)
                    )
                    if (net.hasWps) {
                        Spacer(Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Text("WPS", Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(net.bssid, style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Ch ${net.channel}", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    SecurityChip(net.security)
                    Text(net.band, style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun SecurityChip(security: String) {
    val color = when (security) {
        "OPEN" -> Color(0xFFFF5722)
        "WEP" -> Color(0xFFFF9800)
        "WPA" -> Color(0xFFFFC107)
        "WPA2" -> Color(0xFF4CAF50)
        "WPA3" -> Color(0xFF2196F3)
        else -> MaterialTheme.colorScheme.secondaryContainer
    }
    Surface(shape = RoundedCornerShape(4.dp), color = color.copy(alpha = 0.15f)) {
        Text(security, Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
            style = MaterialTheme.typography.labelSmall, color = color)
    }
}

@Composable
fun PinMethodDialog(
    network: WifiNet,
    onDismiss: () -> Unit,
    onSelect: (method: String, pin: String?) -> Unit
) {
    var customPin by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("WPS Attack: ${network.ssid}", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Select attack method:", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)

                MethodOption("Pixie Dust", "Fast offline PIN extraction (root)") {
                    onSelect("pixie_dust", null)
                }
                MethodOption("Algorithm PINs", "Generate PINs from MAC + known DB (root)") {
                    onSelect("algo_pins", null)
                }
                MethodOption("Default PIN", "Test common PIN 12345670 (root)") {
                    onSelect("default_pin", null)
                }
                MethodOption("Brute Force", "Try all 11,000 PIN combinations (root, slow)") {
                    onSelect("brute_force", null)
                }

                HorizontalDivider()

                Text("Custom PIN:", style = MaterialTheme.typography.labelMedium)
                OutlinedTextField(
                    value = customPin,
                    onValueChange = { if (it.length <= 8 && it.all { c -> c.isDigit() }) customPin = it },
                    placeholder = { Text("8 digits") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace)
                )
                Button(
                    onClick = { onSelect("custom_pin", customPin) },
                    enabled = customPin.length == 8,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Test PIN: $customPin")
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun MethodOption(title: String, desc: String, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(desc, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun ConnectionPanel(
    network: WifiNet?,
    status: ConnStatus,
    logs: List<ConnLog>,
    currentPin: String,
    successPin: String?,
    successPass: String?,
    onCancel: () -> Unit,
    onDone: () -> Unit,
    onRetry: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = when (status) {
            ConnStatus.SUCCESS -> Color(0xFF4CAF50).copy(alpha = 0.08f)
            ConnStatus.FAILED -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f)
            else -> MaterialTheme.colorScheme.surface
        },
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    when (status) {
                        ConnStatus.CONNECTING -> CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                        ConnStatus.SUCCESS -> Icon(Icons.Filled.CheckCircle, null, tint = Color(0xFF4CAF50), modifier = Modifier.size(18.dp))
                        ConnStatus.FAILED -> Icon(Icons.Filled.Error, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        ConnStatus.CANCELLED -> Icon(Icons.Filled.Cancel, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                        ConnStatus.WIFI_OFF -> Icon(Icons.Filled.WifiOff, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        else -> {}
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        when (status) {
                            ConnStatus.CONNECTING -> "Testing PIN: $currentPin"
                            ConnStatus.SUCCESS -> "PIN Found!"
                            ConnStatus.FAILED -> "Failed"
                            ConnStatus.CANCELLED -> "Cancelled"
                            ConnStatus.WIFI_OFF -> "Disable WiFi first"
                            ConnStatus.IDLE -> ""
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (status == ConnStatus.SUCCESS && successPin != null) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF4CAF50).copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("PIN: $successPin",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            color = Color(0xFF4CAF50))
                        if (successPass != null) {
                            Text("Password: $successPass",
                                style = MaterialTheme.typography.bodyMedium,
                                fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }

            if (logs.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier.fillMaxWidth().heightIn(max = 150.dp)
                ) {
                    LazyColumn(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        items(logs.takeLast(30)) { log ->
                            Text(
                                log.msg,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = when (log.type) {
                                    LogType.SUCCESS -> Color(0xFF4CAF50)
                                    LogType.ERROR -> MaterialTheme.colorScheme.error
                                    LogType.WARN -> Color(0xFFFFC107)
                                    LogType.INFO -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }

            if (status == ConnStatus.CONNECTING) {
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = onCancel,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Icon(Icons.Filled.Stop, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Stop")
                }
            }
            if (status == ConnStatus.SUCCESS || status == ConnStatus.FAILED || status == ConnStatus.CANCELLED) {
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onDone, modifier = Modifier.weight(1f)) { Text("Done") }
                    Button(onClick = onRetry, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.Refresh, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Retry")
                    }
                }
            }
        }
    }
}
