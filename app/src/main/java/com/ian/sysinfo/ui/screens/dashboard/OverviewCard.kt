package com.ian.sysinfo.ui.screens.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ian.sysinfo.util.RootUtil
import com.ian.sysinfo.util.SystemInfo

fun overviewCard(sys: SystemInfo): DashboardSectionDef = DashboardSectionDef(
    key = "overview",
    label = "Overview",
    icon = Icons.Filled.Info,
    span = SectionSpan.Full
) {
    OverviewContent(sys)
}

@Composable
private fun OverviewContent(sys: SystemInfo) {
    DashboardCard(onClick = { /* Navigate to detailed view */ }) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .background(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                        MaterialTheme.shapes.medium
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.Android,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(48.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    sys.model,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                InfoRow("Android", sys.androidVersion)
                InfoRow("API", "Level ${sys.androidVersion.split("(").last().removeSuffix(")")}")
                InfoRow("Device", sys.device)
                InfoRow("Kernel", sys.kernel.take(20) + if (sys.kernel.length > 20) "..." else "")
                InfoRow("Uptime", sys.uptime)
                InfoRow("Deep Sleep", sys.deepSleepTime)
                InfoRow("Root", RootUtil.rootStatus)
            }
        }
    }
}
