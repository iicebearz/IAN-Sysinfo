package com.ian.sysinfo.ui.screens

import android.content.Context
import android.os.BatteryManager
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ian.sysinfo.ui.ShimmerLayout
import com.ian.sysinfo.util.RootUtil
import com.ian.sysinfo.util.SystemInfo
import com.ian.sysinfo.util.components.rememberHistoryBuffer
import com.ian.sysinfo.util.dashboard.Section
import com.ian.sysinfo.util.monitor.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val CHART_MAX = 60
private val SECTIONS = listOf("CPU", "GPU", "Memory", "Battery", "Network")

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
    val total = RootUtil.readSysfs("/proc/meminfo")?.lines()
        ?.firstOrNull { it.startsWith("MemTotal:") }?.replace(Regex("[^0-9]"), "")?.toLongOrNull() ?: 0L
    val avail = RootUtil.readSysfs("/proc/meminfo")?.lines()
        ?.firstOrNull { it.startsWith("MemAvailable:") }?.replace(Regex("[^0-9]"), "")?.toLongOrNull() ?: 0L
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
    sys?.let { MonitorPager(it, context) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MonitorPager(sys: SystemInfo, context: Context) {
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

    val data = MonitorData(
        sys = sys,
        cpuUsage = cpuUsage, cpuUsageH = cpuUsageH, cpuTempH = cpuTempH,
        clusters = clusters, coreFreqs = coreFreqs, perCore = perCore,
        gpuLoad = gpuLoad, gpuFreq = gpuFreq, gpuLoadH = gpuLoadH, gpuTempH = gpuTempH,
        memPct = memPct, memH = memH,
        battLevel = battLevel, battH = battH,
        netRxRate = netRxRate, netTxRate = netTxRate, netRxH = netRxH, netTxH = netTxH,
        onPerCoreChange = { perCore = it }
    )

    val pagerState = rememberPagerState(pageCount = { SECTIONS.size })
    val scope = rememberCoroutineScope()

    Column(Modifier.fillMaxSize()) {
        // Section indicator chips
        ScrollableTabRow(
            selectedTabIndex = pagerState.currentPage,
            containerColor = MaterialTheme.colorScheme.background,
            edgePadding = 16.dp,
            divider = {}
        ) {
            SECTIONS.forEachIndexed { i, label ->
                Tab(
                    selected = pagerState.currentPage == i,
                    onClick = { scope.launch { pagerState.animateScrollToPage(i) } },
                    text = {
                        Text(
                            label,
                            fontWeight = if (pagerState.currentPage == i) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                )
            }
        }

        // Swipeable pages
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val section = when (page) {
                0 -> cpuMonitorCard(data)
                1 -> gpuMonitorCard(data)
                2 -> memoryMonitorCard(data)
                3 -> batteryMonitorCard(data)
                4 -> networkMonitorCard(data)
                else -> cpuMonitorCard(data)
            }
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Section(label = section.label, icon = section.icon, content = section.content)
            }
        }
    }
}
