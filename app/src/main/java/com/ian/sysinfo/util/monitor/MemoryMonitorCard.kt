package com.ian.sysinfo.util.monitor

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ian.sysinfo.util.dashboard.BentoCard
import com.ian.sysinfo.util.dashboard.MiniStat
import com.ian.sysinfo.util.components.MonitorLineChart

fun memoryMonitorCard(data: MonitorData): MonitorSectionDef = MonitorSectionDef(
    key = "memory",
    label = "Memory",
    icon = null
) {
    MemoryMonitorContent(data)
}

@Composable
private fun MemoryMonitorContent(data: MonitorData) {
    BentoCard(Modifier.fillMaxWidth()) {
        MonitorLineChart("RAM Usage", "${data.memPct.toInt()}%", data.memH.values, 0f, 100f)
    }
    Spacer(Modifier.height(12.dp))
    BentoCard(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            MiniStat("RAM", "${data.sys.ramUsed} / ${data.sys.ramTotal}")
            MiniStat("Internal", "${data.sys.storageUsed} / ${data.sys.storageTotal}")
            if (data.sys.sdCardAvailable) MiniStat("SD Card", "${data.sys.sdCardUsed} / ${data.sys.sdCardTotal}")
        }
    }
}
