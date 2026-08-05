package com.ian.sysinfo.util.monitor

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ian.sysinfo.util.dashboard.BentoCard
import com.ian.sysinfo.util.dashboard.MiniStat
import com.ian.sysinfo.util.components.MonitorLineChart

fun cpuMonitorCard(data: MonitorData): MonitorSectionDef = MonitorSectionDef(
    key = "cpu",
    label = "CPU",
    icon = null
) {
    CpuMonitorContent(data)
}

@Composable
private fun CpuMonitorContent(data: MonitorData) {
    BentoCard(Modifier.fillMaxWidth()) {
        MonitorLineChart("CPU Usage", "${data.cpuUsage.toInt()}%", data.cpuUsageH.values, 0f, 100f)
    }
    Spacer(Modifier.height(12.dp))
    BentoCard(Modifier.fillMaxWidth()) {
        val t = data.cpuTempH.values.lastOrNull() ?: 0f
        MonitorLineChart("CPU Temperature", "${t.toInt()}°C", data.cpuTempH.values, 30f, 85f,
            criticalThreshold = 80f, unitSuffix = "°C", lineColor = MaterialTheme.colorScheme.error)
    }
    Spacer(Modifier.height(12.dp))
    BentoCard(Modifier.fillMaxWidth()) {
        Text("Cores", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        if (data.perCore) {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                data.coreFreqs.forEachIndexed { i, freq ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("C$i", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(freq.filter { it.isDigit() || it == ' ' }.substringBefore(" "), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        } else {
            data.clusters.forEach { c ->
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
