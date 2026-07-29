package com.ian.sysinfo.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ian.sysinfo.ui.ShimmerLayout
import com.ian.sysinfo.ui.components.HistoryBuffer
import com.ian.sysinfo.ui.components.MonitorLineChart
import com.ian.sysinfo.ui.components.rememberHistoryBuffer
import com.ian.sysinfo.ui.screens.dashboard.BentoCard
import com.ian.sysinfo.ui.screens.dashboard.MiniStat
import com.ian.sysinfo.ui.screens.dashboard.Section
import com.ian.sysinfo.util.RootUtil
import com.ian.sysinfo.util.SystemInfo
import android.content.Context
import android.os.BatteryManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private data class CpuCluster(
    val label: String, val gov: String,
    val curFreq: String, val minFreq: String, val maxFreq: String,
)

private const val CHART_MAX = 60

private fun readCpuUsage(prevIdle: Long, prevTotal: Long): Pair<Float, Pair<Long, Long>> {
    val stat = RootUtil.readSysfs("/proc/stat") ?: return 0f to (prevIdle to prevTotal)
    val parts = stat.lines().firstOrNull { it.startsWith("cpu ") }?.split("\\s+".toRegex()) ?: return 0f to (prevIdle to prevTotal)
    if (parts.size < 5) return 0f to (prevIdle to prevTotal)
    val idle = parts[4].toLongOrNull() ?: prevIdle
    val total = parts.drop(1).sumOf { it.toLongOrNull() ?: 0L }
    val deltaIdle = idle - prevIdle; val deltaTotal = total - prevTotal
    if (deltaTotal == 0L) return 0f to (idle to total)
    return ((1f - deltaIdle.toFloat() / deltaTotal) * 100f).coerceIn(0f, 100f) to (idle to total)
}

private fun readCluster(policy: Int, label: String): CpuCluster? {
    val base = "/sys/devices/system/cpu/cpufreq/policy$policy"
    val gov = RootUtil.readSysfs("$base/scaling_governor")?.trim() ?: return null
    val cur = RootUtil.readSysfs("$base/scaling_cur_freq")?.trim()?.toIntOrNull()?.let { "${it / 1000} MHz" } ?: "N/A"
    val min = RootUtil.readSysfs("$base/scaling_min_freq")?.trim()?.toIntOrNull()?.let { "${it / 1000} MHz" } ?: "N/A"
    val max = RootUtil.readSysfs("$base/scaling_max_freq")?.trim()?.toIntOrNull()?.let { "${it / 1000} MHz" } ?: "N/A"
    return CpuCluster(label, gov, cur, min, max)
}

private fun readCoreFreq(core: Int): String =
    RootUtil.readSysfs("/sys/devices/system/cpu/cpu$core/cpufreq/scaling_cur_freq")?.trim()?.toIntOrNull()
        ?.let { "${it / 1000} MHz" } ?: "offline"

private fun readGpuLoad(): String {
    val raw = RootUtil.readSysfs("/sys/class/kgsl/kgsl-3d0/gpubusy")?.trim() ?: return "N/A"
    val parts = raw.split(" ")
    if (parts.size < 2) return "N/A"
    val busy = parts[0].toLongOrNull() ?: return "N/A"
    val total = parts[1].toLongOrNull() ?: return "N/A"
    return if (total > 0) "${(busy * 100 / total)}%" else "0%"
}

private fun readGpuFreq(): String =
    RootUtil.readSysfs("/sys/class/kgsl/kgsl-3d0/gpuclk")?.trim()?.toIntOrNull()?.let { "${it / 1_000_000} MHz" }
        ?: RootUtil.readSysfs("/sys/class/kgsl/kgsl-3d0/devfreq/cur_freq")?.trim()?.toIntOrNull()?.let { "${it / 1_000_000} MHz" }
        ?: "N/A"

private fun readMemPct(): Float {
    val memInfo = RootUtil.readSysfs("/proc/meminfo") ?: return 0f
    val lines = memInfo.lines()
    val total = lines.firstOrNull { it.startsWith("MemTotal:") }?.replace(Regex("[^0-9]"), "")?.toLongOrNull() ?: 0L
    val avail = lines.firstOrNull { it.startsWith("MemAvailable:") }?.replace(Regex("[^0-9]"), "")?.toLongOrNull() ?: 0L
    return if (total > 0) (total - avail).toFloat() / total * 100f else 0f
}

private fun readBatteryLevel(context: Context): Float {
    val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager ?: return 0f
    return bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).toFloat()
}

private fun readNetworkRxTx(): Pair<Long, Long> {
    val rx = RootUtil.readSysfs("/sys/class/net/wlan0/statistics/rx_bytes")?.trim()?.toLongOrNull() ?: 0L
    val tx = RootUtil.readSysfs("/sys/class/net/wlan0/statistics/tx_bytes")?.trim()?.toLongOrNull() ?: 0L
    return rx to tx
}

@Composable
fun MonitorScreen() {
    var sys by remember { mutableStateOf<SystemInfo?>(null) }
    var loading by remember { mutableStateOf(true) }
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        RootUtil.init()
        sys = withContext(Dispatchers.IO) { SystemInfo(context) }
        loading = false
    }

    if (loading) { ShimmerLayout("default"); return }
    sys?.let { MonitorContent(it, context) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MonitorContent(sys: SystemInfo, context: Context) {
    val tabs = listOf("CPU", "GPU", "Memory", "Battery", "Network")
    var selectedTab by remember { mutableStateOf(0) }
    var perCore by remember { mutableStateOf(false) }

    var prevIdle by remember { mutableLongStateOf(0L) }; var prevTotal by remember { mutableLongStateOf(0L) }
    var cpuUsage by remember { mutableFloatStateOf(0f) }
    var clusters by remember { mutableStateOf(listOf<CpuCluster>()) }
    var coreFreqs by remember { mutableStateOf(listOf<String>()) }
    var gpuLoad by remember { mutableStateOf("N/A") }; var gpuFreq by remember { mutableStateOf("N/A") }
    var memPct by remember { mutableFloatStateOf(0f) }; var battLevel by remember { mutableFloatStateOf(0f) }
    var prevRx by remember { mutableLongStateOf(0L) }; var prevTx by remember { mutableLongStateOf(0L) }
    var netRxRate by remember { mutableFloatStateOf(0f) }; var netTxRate by remember { mutableFloatStateOf(0f) }

    val cpuUsageH = rememberHistoryBuffer(CHART_MAX)
    val cpuTempH = rememberHistoryBuffer(CHART_MAX)
    val gpuLoadH = rememberHistoryBuffer(CHART_MAX)
    val gpuTempH = rememberHistoryBuffer(CHART_MAX)
    val memH = rememberHistoryBuffer(CHART_MAX)
    val battH = rememberHistoryBuffer(CHART_MAX)
    val netRxH = rememberHistoryBuffer(CHART_MAX)
    val netTxH = rememberHistoryBuffer(CHART_MAX)

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            val (_, state) = readCpuUsage(0L, 0L)
            prevIdle = state.first; prevTotal = state.second
            val (rx, tx) = readNetworkRxTx()
            prevRx = rx; prevTx = tx
        }
        var lastNetTime = System.currentTimeMillis()
        while (true) {
            delay(2000)
            withContext(Dispatchers.IO) {
                val (usage, state) = readCpuUsage(prevIdle, prevTotal)
                cpuUsage = usage; prevIdle = state.first; prevTotal = state.second
                cpuUsageH.push(usage)

                val cpuTemp = sys.thermalZones.firstOrNull {
                    it.label.lowercase().let { l -> l.contains("cpu") || l.contains("tsens_tz_sensor") || l.contains("mtktscpu") }
                }?.celsius ?: sys.thermalZones.firstOrNull()?.celsius ?: 0f
                cpuTempH.push(cpuTemp)

                clusters = listOfNotNull(
                    readCluster(0, "Efficiency"),
                    when {
                        RootUtil.testFile("/sys/devices/system/cpu/cpufreq/policy6/scaling_available_frequencies") -> readCluster(6, "Performance")
                        RootUtil.testFile("/sys/devices/system/cpu/cpufreq/policy4/scaling_available_frequencies") -> readCluster(4, "Performance")
                        else -> null
                    },
                    readCluster(7, "Prime"),
                )
                coreFreqs = (0 until sys.cpuCores.coerceAtMost(8)).map { readCoreFreq(it) }

                gpuLoad = readGpuLoad(); gpuFreq = readGpuFreq()
                gpuLoadH.push(gpuLoad.trimEnd('%').toFloatOrNull() ?: 0f)
                if (sys.gpuTemp > 0f) gpuTempH.push(sys.gpuTemp)

                memPct = readMemPct(); memH.push(memPct)
                battLevel = readBatteryLevel(context); battH.push(battLevel)

                val now = System.currentTimeMillis()
                val elapsed = (now - lastNetTime) / 1000f
                if (elapsed >= 4.5f) {
                    val (rxNow, txNow) = readNetworkRxTx()
                    netRxRate = (rxNow - prevRx) / 1024f / elapsed
                    netTxRate = (txNow - prevTx) / 1024f / elapsed
                    prevRx = rxNow; prevTx = txNow
                    netRxH.push(netRxRate); netTxH.push(netTxRate)
                    lastNetTime = now
                }
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab, containerColor = MaterialTheme.colorScheme.background) {
            tabs.forEachIndexed { i, label ->
                Tab(
                    selected = selectedTab == i, onClick = { selectedTab = i },
                    text = { Text(label, fontWeight = if (selectedTab == i) FontWeight.Bold else FontWeight.Normal) }
                )
            }
        }

        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (selectedTab == 0) {
                CpuTab(sys, cpuUsage, clusters, coreFreqs, cpuUsageH, cpuTempH, perCore) { perCore = it }
            } else if (selectedTab == 1) {
                GpuTab(sys, gpuLoad, gpuFreq, gpuLoadH, gpuTempH)
            } else if (selectedTab == 2) {
                MemoryTab(memPct, memH, sys)
            } else if (selectedTab == 3) {
                BatteryTab(battLevel, battH, sys)
            } else if (selectedTab == 4) {
                NetworkTab(netRxRate, netTxRate, netRxH, netTxH)
            }
        }
    }
}

// ── CPU Tab ──

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CpuTab(
    sys: SystemInfo, cpuUsage: Float, clusters: List<CpuCluster>, coreFreqs: List<String>,
    usageH: HistoryBuffer, tempH: HistoryBuffer, perCore: Boolean, setPerCore: (Boolean) -> Unit,
) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        SegmentedButton(
            selected = !perCore, onClick = { setPerCore(false) },
            shape = SegmentedButtonDefaults.itemShape(0, 2)
        ) { Text("Per cluster") }
        SegmentedButton(
            selected = perCore, onClick = { setPerCore(true) },
            shape = SegmentedButtonDefaults.itemShape(1, 2)
        ) { Text("Per core") }
    }

    BentoCard(Modifier.fillMaxWidth()) {
        MonitorLineChart("CPU Usage", "${cpuUsage.toInt()}%", usageH.values, 0f, 100f)
    }

    BentoCard(Modifier.fillMaxWidth()) {
        val t = tempH.values.lastOrNull() ?: 0f
        MonitorLineChart("CPU Temperature", "${t.toInt()}°C", tempH.values, 30f, 85f,
            criticalThreshold = 80f, unitSuffix = "°C", lineColor = MaterialTheme.colorScheme.error)
    }

    BentoCard(Modifier.fillMaxWidth()) {
        Text("Cores", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        if (perCore) {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                coreFreqs.forEachIndexed { i, freq ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("C$i", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(freq.filter { it.isDigit() || it == ' ' }.substringBefore(" "), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        } else {
            clusters.forEach { c ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(c.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
                    Text(c.curFreq, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                }
                Text("${c.gov}  ${c.minFreq} / ${c.maxFreq}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
            }
        }
    }
}

// ── GPU Tab ──

@Composable
private fun GpuTab(sys: SystemInfo, gpuLoad: String, gpuFreq: String, loadH: HistoryBuffer, tempH: HistoryBuffer) {
    BentoCard(Modifier.fillMaxWidth()) {
        MonitorLineChart("GPU Load", gpuLoad, loadH.values, 0f, 100f, lineColor = MaterialTheme.colorScheme.tertiary)
    }
    BentoCard(Modifier.fillMaxWidth()) {
        val t = if (sys.gpuTemp > 0f) sys.gpuTemp else tempH.values.lastOrNull() ?: 0f
        MonitorLineChart("GPU Temperature", "${t.toInt()}°C", tempH.values, 30f, 85f,
            criticalThreshold = 80f, unitSuffix = "°C", lineColor = MaterialTheme.colorScheme.error)
    }
    BentoCard(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            MiniStat("Model", sys.gpuModel.take(14))
            MiniStat("Freq", gpuFreq)
            MiniStat("Load", gpuLoad)
        }
    }
}

// ── Memory Tab ──

@Composable
private fun MemoryTab(memPct: Float, memH: HistoryBuffer, sys: SystemInfo) {
    BentoCard(Modifier.fillMaxWidth()) {
        MonitorLineChart("RAM Usage", "${memPct.toInt()}%", memH.values, 0f, 100f)
    }
    BentoCard(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            MiniStat("RAM", "${sys.ramUsed} / ${sys.ramTotal}")
            MiniStat("Internal", "${sys.storageUsed} / ${sys.storageTotal}")
            if (sys.sdCardAvailable) MiniStat("SD Card", "${sys.sdCardUsed} / ${sys.sdCardTotal}")
        }
    }
}

// ── Battery Tab ──

@Composable
private fun BatteryTab(battLevel: Float, battH: HistoryBuffer, sys: SystemInfo) {
    BentoCard(Modifier.fillMaxWidth()) {
        MonitorLineChart("Battery Level", "${battLevel.toInt()}%", battH.values, 0f, 100f)
    }
    BentoCard(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            MiniStat("Level", "${sys.batteryLevel}%")
            MiniStat("Status", sys.batteryStatus)
            MiniStat("Temp", "${sys.batteryTemp}°C")
            MiniStat("Voltage", "${sys.batteryVoltage} mV")
        }
    }
}

// ── Network Tab ──

@Composable
private fun NetworkTab(netRxRate: Float, netTxRate: Float, rxH: HistoryBuffer, txH: HistoryBuffer) {
    BentoCard(Modifier.fillMaxWidth()) {
        val r = rxH.values.lastOrNull() ?: 0f
        MonitorLineChart("Download (RX)", "${"%.1f".format(r)} KB/s", rxH.values, 0f, rxH.values.maxOrNull()?.coerceAtLeast(1f)?.times(1.2f) ?: 100f)
    }
    BentoCard(Modifier.fillMaxWidth()) {
        val t = txH.values.lastOrNull() ?: 0f
        MonitorLineChart("Upload (TX)", "${"%.1f".format(t)} KB/s", txH.values, 0f, txH.values.maxOrNull()?.coerceAtLeast(1f)?.times(1.2f) ?: 100f)
    }
}
