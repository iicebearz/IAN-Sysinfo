package com.ian.sysinfo.util.dashboard

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.DeviceThermostat
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
            ThermalMiniCard("CPU", cpuTemp, Icons.Filled.Memory)
            ThermalMiniCard("GPU", gpuTemp, Icons.Filled.Speed)
            ThermalMiniCard("Battery", batteryTemp, Icons.Filled.BatteryFull)
        }
    }
}

/**
 * A single thermal reading rendered as a progress ring (consistent with the
 * Memory doughnut used elsewhere on the dashboard) so the three sensors read
 * as a cohesive group instead of three flat icon+number stacks.
 *
 * Readings <= 0°C are treated as "sensor unavailable" and shown as N/A in a
 * neutral color, rather than a misleading "0°C".
 */
@Composable
private fun ThermalMiniCard(label: String, celsius: Float, icon: ImageVector) {
    val available = celsius > 0f
    val color = if (available) thermalColor(celsius) else MaterialTheme.colorScheme.outline
    // Scale against a 100°C ceiling so the ring fills at a realistic "hot" reading.
    val progress = if (available) (celsius / 100f).coerceIn(0f, 1f) else 0f

    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier
                .padding(vertical = 14.dp, horizontal = 10.dp)
                .width(96.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.size(56.dp),
                    color = color,
                    trackColor = color.copy(alpha = 0.15f),
                    strokeWidth = 5.dp
                )
                Icon(
                    icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(Modifier.height(8.dp))

            Text(
                if (available) "${celsius.toInt()}°C" else "N/A",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = color
            )
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                thermalStatusLabel(celsius, available),
                style = MaterialTheme.typography.labelSmall,
                color = color.copy(alpha = 0.85f)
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

private fun thermalStatusLabel(celsius: Float, available: Boolean): String = when {
    !available -> "No sensor"
    celsius >= 65f -> "Hot"
    celsius >= 50f -> "Warm"
    celsius >= 35f -> "Normal"
    else -> "Cool"
}
