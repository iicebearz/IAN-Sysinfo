package com.ian.sysinfo.util.tools

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.wifi.WifiManager
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.ian.sysinfo.ui.FullScreenTool
import com.ian.sysinfo.util.tools.wifi.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import sangiorgi.wps.lib.ConnectionUpdateCallback
import sangiorgi.wps.lib.WpsConnectionManager
import sangiorgi.wps.lib.models.NetworkToTest

internal const val WIFI_WPS_TITLE = "WiFi WPS Tester"

fun wifiWpsTool(deps: ToolDeps): ToolDef = ToolDef(
    icon = Icons.Filled.Wifi,
    title = WIFI_WPS_TITLE,
    subtitle = "Scan networks & test WPS PINs",
    popupTitle = WIFI_WPS_TITLE,
    popupOptions = emptyList()
)

@Composable
fun WifiWpsPage(visible: Boolean, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Load PIN database on first composition
    LaunchedEffect(Unit) { WpsPinGenerator.loadDatabase(context) }

    val wifiManager = remember { context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager }
    var wifiEnabled by remember { mutableStateOf(wifiManager.isWifiEnabled) }
    var networks by remember { mutableStateOf<List<WifiNet>>(emptyList()) }
    var scanning by remember { mutableStateOf(false) }

    var connStatus by remember { mutableStateOf(ConnStatus.IDLE) }
    var selectedNetwork by remember { mutableStateOf<WifiNet?>(null) }
    var showPinDialog by remember { mutableStateOf(false) }
    var connLogs by remember { mutableStateOf<List<ConnLog>>(emptyList()) }
    var currentPin by remember { mutableStateOf("") }
    var successPin by remember { mutableStateOf<String?>(null) }
    var successPass by remember { mutableStateOf<String?>(null) }

    val wpsManager = remember { WpsConnectionManager(context) }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    val callback = remember {
        object : ConnectionUpdateCallback {
            override fun create(title: String, message: String, progress: Int) {
                mainHandler.post { connLogs = connLogs + ConnLog(message, LogType.INFO) }
            }
            override fun updateMessage(message: String) {
                mainHandler.post {
                    connLogs = connLogs + ConnLog(message, LogType.INFO)
                    val pinMatch = Regex("""PIN[:\s]*(\d{8})""", RegexOption.IGNORE_CASE).find(message)
                        ?: Regex("""\b(\d{8})\b""").find(message)
                    if (pinMatch != null) currentPin = pinMatch.groupValues[1]
                }
            }
            override fun updateCount(increment: Int) {}
            override fun error(message: String, type: Int) {
                val logType = when (type) {
                    ConnectionUpdateCallback.TYPE_LOCKED -> LogType.ERROR
                    ConnectionUpdateCallback.TYPE_SELINUX -> LogType.ERROR
                    ConnectionUpdateCallback.TYPE_PIXIE_DUST_NOT_COMPATIBLE -> LogType.WARN
                    else -> LogType.ERROR
                }
                mainHandler.post {
                    connLogs = connLogs + ConnLog(message, logType)
                    connStatus = ConnStatus.FAILED
                }
            }
            override fun success(networkToTest: NetworkToTest, isRoot: Boolean) {
                mainHandler.post {
                    val pin = currentPin.ifEmpty { "Found" }
                    val pass = networkToTest.password
                    successPin = pin
                    successPass = pass
                    connLogs = connLogs + ConnLog("SUCCESS! PIN: $pin", LogType.SUCCESS)
                    if (!pass.isNullOrEmpty()) connLogs = connLogs + ConnLog("Password: $pass", LogType.SUCCESS)
                    connStatus = ConnStatus.SUCCESS
                }
            }
            override fun onPixieDustSuccess(pin: String, password: String?) {
                mainHandler.post {
                    successPin = pin
                    successPass = password
                    connLogs = connLogs + ConnLog("Pixie Dust SUCCESS! PIN: $pin", LogType.SUCCESS)
                    if (!password.isNullOrEmpty()) connLogs = connLogs + ConnLog("Password: $password", LogType.SUCCESS)
                    connStatus = ConnStatus.SUCCESS
                }
            }
            override fun onPixieDustFailure(error: String) {
                mainHandler.post {
                    connLogs = connLogs + ConnLog("Pixie Dust failed: $error", LogType.ERROR)
                    connStatus = ConnStatus.FAILED
                }
            }
        }
    }

    val scanReceiver = remember {
        object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                @Suppress("DEPRECATION")
                val results = wifiManager.scanResults ?: emptyList()
                networks = results.map { it.toWifiNet() }
                    .sortedByDescending { it.signalLevel }
                scanning = false
            }
        }
    }

    DisposableEffect(Unit) {
        val filter = IntentFilter(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION)
        context.registerReceiver(scanReceiver, filter)
        onDispose {
            try { context.unregisterReceiver(scanReceiver) } catch (_: Exception) {}
        }
    }

    fun doScan() {
        if (!wifiManager.isWifiEnabled) { wifiEnabled = false; return }
        scanning = true
        wifiEnabled = true
        @Suppress("DEPRECATION")
        wifiManager.startScan()
    }

    val locationPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> if (granted) doScan() }

    fun doScanWithPerm() {
        if (androidx.core.content.ContextCompat.checkSelfPermission(
                context, Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            locationPermLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
            return
        }
        doScan()
    }

    fun startWps(net: WifiNet, method: String, pin: String? = null) {
        if (wifiManager.isWifiEnabled) {
            connLogs = connLogs + ConnLog("Disable WiFi first — system wpa_supplicant holds wlan0", LogType.WARN)
            connStatus = ConnStatus.WIFI_OFF
            return
        }
        selectedNetwork = net
        connStatus = ConnStatus.CONNECTING
        connLogs = emptyList()
        currentPin = ""
        successPin = null
        successPass = null

        scope.launch(Dispatchers.IO) {
            connLogs = connLogs + ConnLog("Starting WPS: ${net.ssid}", LogType.INFO)
            connLogs = connLogs + ConnLog("BSSID: ${net.bssid}", LogType.INFO)
            connLogs = connLogs + ConnLog("Method: $method", LogType.INFO)

            when (method) {
                "pixie_dust" -> wpsManager.pixieDust(net.bssid, net.ssid, callback)
                "brute_force" -> wpsManager.bruteForce(net.bssid, net.ssid, 1000, callback)
                "default_pin" -> wpsManager.testPins(net.bssid, net.ssid, arrayOf("12345670"), callback)
                "algo_pins" -> {
                    // Generate PINs from algorithms + known DB, then test each
                    val generatedPins = WpsPinGenerator.generateAllPins(net.bssid)
                    connLogs = connLogs + ConnLog("Generated ${generatedPins.size} candidate PINs", LogType.INFO)
                    wpsManager.testPins(net.bssid, net.ssid, generatedPins.toTypedArray(), callback)
                }
                "custom_pin" -> {
                    if (pin != null) wpsManager.testPins(net.bssid, net.ssid, arrayOf(pin), callback)
                }
            }
        }
    }

    fun cancelConn() {
        connStatus = ConnStatus.CANCELLED
        scope.launch(Dispatchers.IO) {
            try { wpsManager.cancel(); wpsManager.cleanup() } catch (_: Exception) {}
        }
    }

    FullScreenTool(visible = visible, onDismiss = onBack, title = WIFI_WPS_TITLE) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Scan bar
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(10.dp),
                    color = if (wifiEnabled) androidx.compose.ui.graphics.Color(0xFF4CAF50).copy(alpha = 0.12f)
                    else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            if (wifiEnabled) Icons.Filled.Wifi else Icons.Filled.WifiOff,
                            null, Modifier.size(16.dp),
                            tint = if (wifiEnabled) androidx.compose.ui.graphics.Color(0xFF4CAF50) else MaterialTheme.colorScheme.error
                        )
                        Text(
                            if (wifiEnabled) "WiFi ON" else "WiFi OFF",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (wifiEnabled) androidx.compose.ui.graphics.Color(0xFF4CAF50) else MaterialTheme.colorScheme.error
                        )
                    }
                }
                FilledTonalButton(
                    onClick = { doScanWithPerm() },
                    enabled = wifiEnabled && !scanning,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    if (scanning) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                    else Icon(Icons.Filled.Refresh, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Scan", style = MaterialTheme.typography.labelMedium)
                }
            }

            if (networks.isNotEmpty()) {
                Text(
                    "${networks.size} networks found · ${networks.count { it.hasWps }} with WPS",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (networks.isEmpty()) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            if (scanning) Icons.Filled.Wifi else Icons.Filled.WifiOff,
                            null, Modifier.size(48.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            if (scanning) "Scanning..." else "Tap Scan to find networks",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(bottom = 8.dp)
                ) {
                    items(networks, key = { it.bssid }) { net ->
                        NetworkCard(net) {
                            if (net.hasWps) { selectedNetwork = net; showPinDialog = true }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = connStatus != ConnStatus.IDLE,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                ConnectionPanel(
                    network = selectedNetwork, status = connStatus, logs = connLogs,
                    currentPin = currentPin, successPin = successPin, successPass = successPass,
                    onCancel = { cancelConn() },
                    onDone = { connStatus = ConnStatus.IDLE; selectedNetwork = null; connLogs = emptyList() },
                    onRetry = { selectedNetwork?.let { net -> startWps(net, "default_pin") } }
                )
            }

            Text(
                "For authorized testing only. WPS attacks require WiFi to be disabled.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            )
        }
    }

    if (showPinDialog && selectedNetwork != null) {
        PinMethodDialog(
            network = selectedNetwork!!,
            onDismiss = { showPinDialog = false },
            onSelect = { method, pin -> showPinDialog = false; startWps(selectedNetwork!!, method, pin) }
        )
    }
}
