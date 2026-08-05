package com.ian.sysinfo.util.monitor

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ian.sysinfo.util.dashboard.BentoCard
import com.ian.sysinfo.util.dashboard.MiniStat
import com.ian.sysinfo.util.components.MonitorLineChart

fun gpuMonitorCard(data: MonitorData): MonitorSectionDef = MonitorSectionDef(
    key = "gpu",
    label = "GPU",
    icon = null
) {
    GpuMonitorContent(data)
}

@Composable
private fun GpuMonitorContent(data: MonitorData) {
    BentoCard(Modifier.fillMaxWidth()) {
        MonitorLineChart("GPU Load", data.gpuLoad, data.gpuLoadH.values, 0f, 100f, lineColor = MaterialTheme.colorScheme.tertiary)
    }
    Spacer(Modifier.height(12.dp))
    BentoCard(Modifier.fillMaxWidth()) {
        val t = if (data.sys.gpuTemp > 0f) data.sys.gpuTemp else data.gpuTempH.values.lastOrNull() ?: 0f
        MonitorLineChart("GPU Temperature", "${t.toInt()}°C", data.gpuTempH.values, 30f, 85f,
            criticalThreshold = 80f, unitSuffix = "°C", lineColor = MaterialTheme.colorScheme.error)
    }
    Spacer(Modifier.height(12.dp))
    BentoCard(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            MiniStat("Model", data.sys.gpuModel.take(14))
            MiniStat("Freq", data.gpuFreq)
            MiniStat("Load", data.gpuLoad)
        }
    }
}
