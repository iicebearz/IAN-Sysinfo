package com.ian.sysinfo.util.monitor

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ian.sysinfo.util.dashboard.BentoCard
import com.ian.sysinfo.util.components.MonitorLineChart

fun networkMonitorCard(data: MonitorData): MonitorSectionDef = MonitorSectionDef(
    key = "network",
    label = "Network",
    icon = null
) {
    NetworkMonitorContent(data)
}

@Composable
private fun NetworkMonitorContent(data: MonitorData) {
    BentoCard(Modifier.fillMaxWidth()) {
        val r = data.netRxH.values.lastOrNull() ?: 0f
        MonitorLineChart("Download (RX)", "${"%.1f".format(r)} KB/s", data.netRxH.values, 0f, data.netRxH.values.maxOrNull()?.coerceAtLeast(1f)?.times(1.2f) ?: 100f)
    }
    Spacer(Modifier.height(12.dp))
    BentoCard(Modifier.fillMaxWidth()) {
        val t = data.netTxH.values.lastOrNull() ?: 0f
        MonitorLineChart("Upload (TX)", "${"%.1f".format(t)} KB/s", data.netTxH.values, 0f, data.netTxH.values.maxOrNull()?.coerceAtLeast(1f)?.times(1.2f) ?: 100f)
    }
}
