package com.ian.sysinfo.ui.screens.dashboard

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ian.sysinfo.util.SystemInfo

fun memoryCard(sys: SystemInfo): DashboardSectionDef = DashboardSectionDef(
    key = "memory",
    label = "Memory",
    icon = Icons.Filled.Memory,
    span = SectionSpan.Half
) {
    MemoryContent(sys)
}

@Composable
private fun MemoryContent(sys: SystemInfo) {
    DashboardCard {
        SectionTitle("Memory")

        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            CircularUsage(
                percentage = sys.ramPct,
                label = "RAM",
                used = sys.ramUsed,
                total = sys.ramTotal,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
