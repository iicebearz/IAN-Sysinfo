package com.ian.sysinfo.util.tools

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ian.sysinfo.ui.FullScreenTool
import com.ian.sysinfo.ui.PopupButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URL

internal const val NETWORK_CHECKER_TITLE = "Network Checker"

fun networkCheckerTool(deps: ToolDeps): ToolDef = ToolDef(
    icon = Icons.Filled.Wifi,
    title = NETWORK_CHECKER_TITLE,
    subtitle = "DNS, connectivity & IP diagnostics",
    popupTitle = NETWORK_CHECKER_TITLE,
    popupOptions = emptyList()
)

// ── Diagnostic result models ──

private data class DiagResult(
    val name: String,
    val success: Boolean,
    val message: String,
    val latencyMs: Long? = null,
    val details: String = ""
)

// ── Core diagnostic functions (port from Flutter internet_diagnostics_service.dart) ──

private suspend fun checkDnsResolution(): DiagResult = withContext(Dispatchers.IO) {
    val targets = listOf("one.one.one.one" to "Cloudflare", "dns.google" to "Google")
    val details = StringBuilder()
    var ok = false
    val start = System.currentTimeMillis()

    for ((host, label) in targets) {
        try {
            val addrs = InetAddress.getAllByName(host)
            val ips = addrs.map { it.hostAddress ?: "?" }.joinToString(", ")
            val ms = System.currentTimeMillis() - start
            details.appendLine("✓ $label ($host) — $ips (${ms}ms)")
            ok = true
        } catch (e: Exception) {
            details.appendLine("✗ $label ($host) — ${e.message?.take(60)}")
        }
    }
    val total = System.currentTimeMillis() - start
    DiagResult("DNS Resolution", ok, if (ok) "OK" else "FAILED", total, details.toString().trimEnd())
}

private suspend fun checkIPv4(): DiagResult = withContext(Dispatchers.IO) {
    data class Target(val name: String, val ip: String, val port: Int)
    val targets = listOf(
        Target("Cloudflare DNS", "1.1.1.1", 53),
        Target("Google DNS", "8.8.8.8", 53),
        Target("Quad9 DNS", "9.9.9.9", 53)
    )
    val details = StringBuilder()
    var ok = false
    val start = System.currentTimeMillis()

    for (t in targets) {
        try {
            Socket().use { s ->
                s.connect(InetSocketAddress(t.ip, t.port), 3000)
                val ms = System.currentTimeMillis() - start
                details.appendLine("✓ ${t.name} (${t.ip}:${t.port}) — ${ms}ms")
                ok = true
            }
        } catch (e: Exception) {
            details.appendLine("✗ ${t.name} (${t.ip}:${t.port}) — ${e.message?.take(50)}")
        }
    }
    DiagResult("IPv4 Connectivity", ok, if (ok) "Available" else "Unavailable", System.currentTimeMillis() - start, details.toString().trimEnd())
}

private suspend fun checkIPv6(): DiagResult = withContext(Dispatchers.IO) {
    data class Target(val name: String, val ip: String)
    val targets = listOf(
        Target("Cloudflare IPv6", "2606:4700:4700::1111"),
        Target("Google IPv6", "2001:4860:4860::8888"),
        Target("Quad9 IPv6", "2620:fe::fe")
    )
    val details = StringBuilder()
    var ok = false
    val start = System.currentTimeMillis()

    for (t in targets) {
        try {
            Socket().use { s ->
                s.connect(InetSocketAddress(InetAddress.getByName(t.ip), 53), 3000)
                val ms = System.currentTimeMillis() - start
                details.appendLine("✓ ${t.name} — ${ms}ms")
                ok = true
            }
        } catch (e: Exception) {
            details.appendLine("✗ ${t.name} — ${e.message?.take(50)}")
        }
    }
    DiagResult("IPv6 Connectivity", ok, if (ok) "Available" else "Unavailable", System.currentTimeMillis() - start, details.toString().trimEnd())
}

private suspend fun checkHttps(): DiagResult = withContext(Dispatchers.IO) {
    val urls = listOf("https://www.cloudflare.com", "https://www.google.com")
    val details = StringBuilder()
    var ok = false
    val start = System.currentTimeMillis()

    for (url in urls) {
        try {
            val conn = URL(url).openConnection() as HttpURLConnection
            conn.requestMethod = "HEAD"
            conn.connectTimeout = 4000
            conn.readTimeout = 4000
            conn.instanceFollowRedirects = false
            val code = conn.responseCode
            val ms = System.currentTimeMillis() - start
            val success = code in 200..399
            details.appendLine("${if (success) "✓" else "✗"} $url — HTTP $code (${ms}ms)")
            if (success) ok = true
            conn.disconnect()
        } catch (e: Exception) {
            details.appendLine("✗ $url — ${e.message?.take(50)}")
        }
    }
    DiagResult("HTTPS Traffic", ok, if (ok) "Available" else "Failed", System.currentTimeMillis() - start, details.toString().trimEnd())
}

private suspend fun fetchPublicIp(): DiagResult = withContext(Dispatchers.IO) {
    val apis = listOf(
        "https://api.ipify.org" to "ipify",
        "https://icanhazip.com" to "icanhazip",
        "https://ifconfig.me/ip" to "ifconfig.me"
    )
    val start = System.currentTimeMillis()

    for ((url, name) in apis) {
        try {
            val conn = URL(url).openConnection() as HttpURLConnection
            conn.connectTimeout = 5000
            conn.readTimeout = 5000
            val ip = conn.inputStream.bufferedReader().readText().trim()
            conn.disconnect()
            if (ip.isNotEmpty() && ip.contains(".")) {
                val ms = System.currentTimeMillis() - start
                // GeoIP lookup
                val geo = fetchGeoIp(ip)
                val detail = buildString {
                    append("IP: $ip (via $name)")
                    if (geo != null) append("\n$geo")
                }
                return@withContext DiagResult("Public IP", true, ip, ms, detail)
            }
        } catch (_: Exception) { }
    }
    DiagResult("Public IP", false, "Failed to retrieve", System.currentTimeMillis() - start)
}

private fun fetchGeoIp(ip: String): String? = try {
    val conn = URL("https://freeipapi.com/api/json/$ip").openConnection() as HttpURLConnection
    conn.connectTimeout = 3000
    conn.readTimeout = 3000
    val body = conn.inputStream.bufferedReader().readText()
    conn.disconnect()
    val json = org.json.JSONObject(body)
    val country = json.optString("countryName", "") ?: return null
    val city = json.optString("cityName", "") ?: ""
    val isp = json.optString("ispName", "") ?: ""
    buildString {
        if (country.isNotEmpty()) append("Location: $country")
        if (city.isNotEmpty()) append(", $city")
        if (isp.isNotEmpty()) append("\nISP: $isp")
    }.ifEmpty { null }
} catch (_: Exception) { null }

private suspend fun checkDnsLatency(): DiagResult = withContext(Dispatchers.IO) {
    data class Provider(val name: String, val ip: String)
    val providers = listOf(
        Provider("Google DNS", "8.8.8.8"),
        Provider("Cloudflare DNS", "1.1.1.1"),
        Provider("Quad9 DNS", "9.9.9.9"),
        Provider("OpenDNS", "208.67.222.222"),
        Provider("AdGuard DNS", "94.140.14.14"),
        Provider("NextDNS", "45.90.28.0"),
        Provider("Yandex DNS", "77.88.8.8"),
        Provider("Comodo DNS", "8.26.56.26")
    )
    // DNS query for google.com A record
    val query = byteArrayOf(
        0xAB.toByte(), 0xCD.toByte(), // Transaction ID
        0x01, 0x00, // Flags: standard query, RD
        0x00, 0x01, // Questions: 1
        0x00, 0x00, 0x00, 0x00, 0x00, 0x00, // Answer/Authority/Additional: 0
        0x06, 0x67, 0x6f, 0x6f, 0x67, 0x6c, 0x65, // "google"
        0x03, 0x63, 0x6f, 0x6d, // "com"
        0x00, // End
        0x00, 0x01, // Type: A
        0x00, 0x01  // Class: IN
    )

    val details = StringBuilder()
    var successCount = 0
    val latencies = mutableListOf<Long>()
    val start = System.currentTimeMillis()

    for (p in providers) {
        try {
            val ip = InetAddress.getByName(p.ip)
            val socket = DatagramSocket()
            socket.soTimeout = 2000
            val packet = DatagramPacket(query, query.size, ip, 53)
            val t0 = System.currentTimeMillis()
            socket.send(packet)
            val buf = ByteArray(512)
            val resp = DatagramPacket(buf, buf.size)
            socket.receive(resp)
            val ms = System.currentTimeMillis() - t0
            socket.close()
            if (resp.length > 2 && buf[0] == 0xAB.toByte() && buf[1] == 0xCD.toByte()) {
                details.appendLine("✓ ${p.name} (${p.ip}) — ${ms}ms")
                successCount++
                latencies.add(ms)
            } else {
                details.appendLine("✗ ${p.name} (${p.ip}) — bad response")
            }
        } catch (e: Exception) {
            details.appendLine("✗ ${p.name} (${p.ip}) — ${e.message?.take(40)}")
        }
    }
    val avg = if (latencies.isNotEmpty()) latencies.average().toLong() else 0L
    val summary = "$successCount/${providers.size} providers responded, avg ${avg}ms"
    DiagResult("DNS Latency", successCount > 0, summary, System.currentTimeMillis() - start, details.toString().trimEnd())
}

@Composable
fun NetworkCheckerPage(visible: Boolean, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var running by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<List<DiagResult>>(emptyList()) }
    var currentStep by remember { mutableStateOf("") }

    fun runAll() {
        if (running) return
        running = true
        results = emptyList()
        scope.launch {
            val steps = listOf(
                "DNS Resolution" to ::checkDnsResolution,
                "IPv4 Connectivity" to ::checkIPv4,
                "IPv6 Connectivity" to ::checkIPv6,
                "HTTPS Traffic" to ::checkHttps,
                "Public IP" to ::fetchPublicIp,
                "DNS Latency" to ::checkDnsLatency
            )
            for ((name, fn) in steps) {
                currentStep = name
                val r = fn()
                results = results + r
            }
            currentStep = ""
            running = false
        }
    }

    FullScreenTool(visible = visible, onDismiss = onBack, title = NETWORK_CHECKER_TITLE) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "Internet diagnostics: DNS resolution, IPv4/IPv6 connectivity, HTTPS handshake, public IP discovery, and DNS provider latency.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            PopupButton(
                text = if (running) "Running: $currentStep..." else if (results.isEmpty()) "Run Diagnostics" else "Run Again",
                onClick = { runAll() },
                enabled = !running
            )

            if (running) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            results.forEach { r ->
                DiagCard(r)
            }
        }
    }
}

@Composable
private fun DiagCard(r: DiagResult) {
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
                Text(r.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (r.success) Color(0xFF4CAF50).copy(alpha = 0.15f)
                    else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f)
                ) {
                    Text(
                        if (r.success) "PASS" else "FAIL",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (r.success) Color(0xFF4CAF50) else MaterialTheme.colorScheme.error
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(r.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (r.latencyMs != null) {
                Text("${r.latencyMs}ms", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (r.details.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        r.details,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        modifier = Modifier.padding(8.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
