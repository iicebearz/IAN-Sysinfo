package com.ian.sysinfo.ui.screens.dashboard

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeviceThermostat
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ian.sysinfo.util.SystemInfo

fun thermalCard(sys: SystemInfo): DashboardSectionDef = DashboardSectionDef(
    key = "thermal",
    label = "Thermal",
    icon = Icons.Filled.DeviceThermostat,
    span = SectionSpan.Full
) {
    ThermalContent(sys)
}

@Composable
private fun ThermalContent(sys: SystemInfo) {
    val cpuTemp = remember(sys) {
        sys.thermalZones.firstOrNull { it.label.lowercase().let { l ->
            l.contains("cpu") || l.contains("tsens_tz_sensor") || l.contains("mtktscpu")
        }}?.celsius ?: sys.thermalZones.firstOrNull()?.celsius ?: 0f
    }
    val gpuTemp = remember(sys) { sys.gpuTemp }
    val batteryTemp = remember(sys) { sys.batteryTemp.toFloatOrNull() ?: 0f }

    DashboardCard {
        SectionTitle("Thermal")

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            ThermalMiniCard("CPU", cpuTemp)
            ThermalMiniCard("GPU", gpuTemp)
            ThermalMiniCard("Battery", batteryTemp)
        }
    }
}

@Composable
private fun ThermalMiniCard(label: String, celsius: Float) {
    val color = thermalColor(celsius)

    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                Icons.Filled.DeviceThermostat,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "${celsius.toInt()}°C",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = color
            )
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun thermalColor(celsius: Float): Color = when {
    celsius >= 65f -> MaterialTheme.colorScheme.error
    celsius >= 50f -> MaterialTheme.colorScheme.tertiary
    else -> MaterialTheme.colorScheme.primary
}
