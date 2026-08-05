package com.ian.sysinfo.util.monitor

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ian.sysinfo.util.dashboard.BentoCard
import com.ian.sysinfo.util.dashboard.MiniStat
import com.ian.sysinfo.util.components.MonitorLineChart

fun batteryMonitorCard(data: MonitorData): MonitorSectionDef = MonitorSectionDef(
    key = "battery",
    label = "Battery",
    icon = null
) {
    BatteryMonitorContent(data)
}

@Composable
private fun BatteryMonitorContent(data: MonitorData) {
    BentoCard(Modifier.fillMaxWidth()) {
        MonitorLineChart("Battery Level", "${data.battLevel.toInt()}%", data.battH.values, 0f, 100f)
    }
    Spacer(Modifier.height(12.dp))
    BentoCard(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            MiniStat("Level", "${data.sys.batteryLevel}%")
            MiniStat("Status", data.sys.batteryStatus)
            MiniStat("Temp", "${data.sys.batteryTemp}°C")
            MiniStat("Voltage", "${data.sys.batteryVoltage} mV")
        }
    }
}
