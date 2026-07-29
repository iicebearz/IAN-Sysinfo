package com.ian.sysinfo.ui.screens.dashboard

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Power
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ian.sysinfo.util.SystemInfo

fun batteryCard(sys: SystemInfo): DashboardSectionDef = DashboardSectionDef(
    key = "battery",
    label = "Battery",
    icon = Icons.Filled.BatteryFull,
    span = SectionSpan.Full,
) {
    BatteryCardContent(sys)
}

@Composable
private fun BatteryCardContent(sys: SystemInfo) {
    val batteryColor = when {
        sys.batteryLevel > 60 -> MaterialTheme.colorScheme.primary
        sys.batteryLevel > 20 -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.error
    }

    DashboardCard {
        SectionTitle("Battery")

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            val animatedPercentage = remember { Animatable(0f) }
            LaunchedEffect(sys.batteryLevel) {
                animatedPercentage.animateTo(
                    targetValue = sys.batteryLevel / 100f,
                    animationSpec = tween(900, easing = FastOutSlowInEasing)
                )
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(120.dp)
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val strokeWidth = 12.dp.toPx()
                    val radius = (size.minDimension - strokeWidth) / 2f
                    val sweepAngle = 360f * animatedPercentage.value

                    drawCircle(
                        color = batteryColor.copy(alpha = 0.15f),
                        radius = radius,
                        style = Stroke(strokeWidth, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = batteryColor,
                        startAngle = -90f,
                        sweepAngle = sweepAngle,
                        useCenter = false,
                        style = Stroke(strokeWidth, cap = StrokeCap.Round)
                    )
                }
                Text(
                    "${sys.batteryLevel}%",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = batteryColor
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InfoRow("Status", sys.batteryStatus)
                InfoRow("Health", sys.batteryHealth)
            }
        }

        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            StatItem(
                icon = Icons.Filled.Thermostat,
                label = "Temp",
                value = "${sys.batteryTemp}\u00B0C"
            )
            StatItem(
                icon = Icons.Filled.ElectricBolt,
                label = "Voltage",
                value = "${sys.batteryVoltage}mV"
            )
            StatItem(
                icon = Icons.Filled.Power,
                label = "Plugged",
                value = sys.batteryPlugged
            )
            StatItem(
                icon = Icons.Filled.Bolt,
                label = "Current",
                value = sys.batteryCurrentNow
            )
        }
    }
}
