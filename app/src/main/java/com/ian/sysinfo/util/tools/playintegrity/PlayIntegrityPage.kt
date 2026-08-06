package com.ian.sysinfo.util.tools.playintegrity

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ian.sysinfo.ui.FullScreenTool
import com.ian.sysinfo.ui.PopupButton
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayIntegrityPage(visible: Boolean, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current

    var result by remember { mutableStateOf<PlayIntegrityResult>(PlayIntegrityResult.Idle) }
    var serverUrl by remember { mutableStateOf(PlayIntegrityPrefs.getServerUrl(context)) }
    var useLocalNonce by remember { mutableStateOf(PlayIntegrityPrefs.getUseLocalNonce(context)) }
    var expandedSection by remember { mutableStateOf<String?>(null) }

    fun runCheck() {
        if (result is PlayIntegrityResult.Loading) return
        result = PlayIntegrityResult.Loading
        scope.launch {
            try {
                val nonce = if (useLocalNonce) {
                    PlayIntegrityApi.generateLocalNonce()
                } else {
                    if (serverUrl.isBlank()) {
                        result = PlayIntegrityResult.Error("Server URL required for server nonce")
                        return@launch
                    }
                    PlayIntegrityApi.getNonceFromServer(serverUrl)
                }

                val token = PlayIntegrityApi.requestToken(context, nonce)

                if (useLocalNonce && serverUrl.isBlank()) {
                    result = PlayIntegrityResult.Error("Server URL required to verify token")
                    return@launch
                }

                val response = PlayIntegrityApi.verifyWithServer(serverUrl, token, nonce)
                result = PlayIntegrityResult.Success(response)
            } catch (e: Exception) {
                result = PlayIntegrityResult.Error(e.message ?: "Unknown error")
            }
        }
    }

    FullScreenTool(visible = visible, onDismiss = onBack, title = "Play Integrity") {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Server URL input
            OutlinedTextField(
                value = serverUrl,
                onValueChange = {
                    serverUrl = it
                    PlayIntegrityPrefs.setServerUrl(context, it)
                },
                label = { Text("Verification Server URL") },
                placeholder = { Text("https://your-server.com") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                )
            )

            // Nonce mode toggle
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = useLocalNonce,
                    onClick = {
                        useLocalNonce = true
                        PlayIntegrityPrefs.setUseLocalNonce(context, true)
                    },
                    label = { Text("Local Nonce") },
                    modifier = Modifier.weight(1f),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                    )
                )
                FilterChip(
                    selected = !useLocalNonce,
                    onClick = {
                        useLocalNonce = false
                        PlayIntegrityPrefs.setUseLocalNonce(context, false)
                    },
                    label = { Text("Server Nonce") },
                    modifier = Modifier.weight(1f),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                    )
                )
            }

            // Run button
            PopupButton(
                text = when (result) {
                    is PlayIntegrityResult.Loading -> "Checking..."
                    else -> "Run Integrity Check"
                },
                onClick = { runCheck() },
                enabled = result !is PlayIntegrityResult.Loading
            )

            if (result is PlayIntegrityResult.Loading) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // Results
            when (val r = result) {
                is PlayIntegrityResult.Success -> {
                    IntegrityResultCard(r.response, expandedSection, { expandedSection = it }, clipboard)
                }
                is PlayIntegrityResult.Error -> {
                    ErrorCard(r.message)
                }
                else -> { }
            }
        }
    }
}

@Composable
private fun IntegrityResultCard(
    response: PlayIntegrityResponse,
    expandedSection: String?,
    onToggleSection: (String) -> Unit,
    clipboard: androidx.compose.ui.platform.ClipboardManager,
) {
    // Device Integrity
    val deviceVerdicts = response.deviceIntegrity?.deviceRecognitionVerdict ?: emptyList()
    val hasStrong = deviceVerdicts.any { it.contains("STRONG") }
    val hasBasic = deviceVerdicts.any { it.contains("BASIC") }
    val hasVirtual = deviceVerdicts.any { it.contains("VIRTUAL") }
    val deviceLevel = when {
        hasStrong -> "Strong"
        hasBasic -> "Basic"
        hasVirtual -> "Virtual"
        deviceVerdicts.isNotEmpty() -> "Partial"
        else -> "None"
    }
    val deviceColor = when {
        hasStrong -> Color(0xFF39D353)
        hasBasic -> Color(0xFFFFB547)
        hasVirtual -> Color(0xFF5AC8FA)
        else -> Color(0xFFFF5A5A)
    }

    // App Integrity
    val appVerdict = response.appIntegrity?.appRecognitionVerdict ?: "N/A"
    val appPassed = appVerdict.contains("PLAY_RECOGNIZED")

    // Play Protect
    val playProtect = response.environmentDetails?.playProtectVerdict ?: "N/A"
    val playProtectOk = playProtect.contains("VERIFIED")

    // Account Licensing
    val licensing = response.accountDetails?.appLicensingVerdict ?: "N/A"
    val licensingOk = licensing.contains("LICENSED")

    // Overall verdict
    val overallPassed = hasBasic && appPassed
    val overallColor = if (overallPassed) Color(0xFF39D353) else Color(0xFFFF5A5A)

    // Summary card
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.Shield,
                        contentDescription = null,
                        tint = overallColor,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "Overall Verdict",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = overallColor.copy(alpha = 0.15f)
                ) {
                    Text(
                        if (overallPassed) "PASSED" else "FAILED",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = overallColor
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Verdict chips
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VerdictChip("Device", deviceLevel, deviceColor, Modifier.weight(1f))
                VerdictChip("App", if (appPassed) "Recognized" else "Failed",
                    if (appPassed) Color(0xFF39D353) else Color(0xFFFF5A5A), Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VerdictChip("Play Protect", if (playProtectOk) "Verified" else playProtect,
                    if (playProtectOk) Color(0xFF39D353) else Color(0xFFFFB547), Modifier.weight(1f))
                VerdictChip("Licensing", if (licensingOk) "Licensed" else licensing,
                    if (licensingOk) Color(0xFF39D353) else Color(0xFFFFB547), Modifier.weight(1f))
            }
        }
    }

    // Expandable details
    DetailSection("Device Integrity", expandedSection == "device", { onToggleSection("device") }) {
        if (deviceVerdicts.isEmpty()) {
            Text("No verdicts", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            deviceVerdicts.forEach { verdict ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
                    Icon(
                        when {
                            verdict.contains("STRONG") -> Icons.Outlined.CheckCircle
                            verdict.contains("BASIC") -> Icons.Outlined.Info
                            verdict.contains("VIRTUAL") -> Icons.Outlined.PhoneAndroid
                            else -> Icons.Outlined.Cancel
                        },
                        contentDescription = null,
                        tint = when {
                            verdict.contains("STRONG") -> Color(0xFF39D353)
                            verdict.contains("BASIC") -> Color(0xFFFFB547)
                            verdict.contains("VIRTUAL") -> Color(0xFF5AC8FA)
                            else -> Color(0xFFFF5A5A)
                        },
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(verdict, style = MaterialTheme.typography.bodySmall)
                }
            }
            response.deviceIntegrity?.recentDeviceActivity?.let { activity ->
                Spacer(Modifier.height(8.dp))
                Text("Recent Activity: ${activity.deviceActivityLevel ?: "N/A"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    DetailSection("App Integrity", expandedSection == "app", { onToggleSection("app") }) {
        response.appIntegrity?.let { app ->
            DetailRow("Package", app.packageName ?: "N/A")
            DetailRow("Verdict", app.appRecognitionVerdict ?: "N/A")
            DetailRow("Version", app.versionCode ?: "N/A")
            if (app.certificateSha256Digest.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text("Certificates", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                app.certificateSha256Digest.forEach { digest ->
                    Text(digest, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    DetailSection("Account Details", expandedSection == "account", { onToggleSection("account") }) {
        response.accountDetails?.let { account ->
            DetailRow("Licensing", account.appLicensingVerdict ?: "N/A")
        } ?: Text("No account details", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }

    DetailSection("Environment", expandedSection == "environment", { onToggleSection("environment") }) {
        response.environmentDetails?.let { env ->
            DetailRow("Play Protect", env.playProtectVerdict ?: "N/A")
        } ?: Text("No environment details", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }

    DetailSection("Request Details", expandedSection == "request", { onToggleSection("request") }) {
        response.requestDetails?.let { req ->
            DetailRow("Package", req.requestPackageName ?: "N/A")
            DetailRow("Timestamp", req.timestampMillis?.let { "${it}ms" } ?: "N/A")
            DetailRow("Nonce", req.nonce?.take(40) ?: "N/A")
        }
    }

    DetailSection("Raw JSON", expandedSection == "raw", { onToggleSection("raw") }) {
        val json = try {
            com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(response)
        } catch (_: Exception) { response.toString() }

        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    clipboard.setText(AnnotatedString(json))
                }
        ) {
            Text(
                json,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                modifier = Modifier.padding(8.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text("Tap to copy", style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun VerdictChip(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = color.copy(alpha = 0.1f),
        modifier = modifier
    ) {
        Column(Modifier.padding(10.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = color)
        }
    }
}

@Composable
private fun DetailSection(title: String, expanded: Boolean, onToggle: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
    ) {
        Column {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Icon(
                    if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (expanded) {
                Column(Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp)) {
                    content()
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ErrorCard(message: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Outlined.Error,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
    }
}
