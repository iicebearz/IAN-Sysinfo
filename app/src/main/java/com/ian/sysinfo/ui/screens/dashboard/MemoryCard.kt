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
    var selectedTab by remember { mutableIntStateOf(0) }

    DashboardCard {
        SectionTitle("Memory")

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            CircularUsage(
                percentage = sys.ramPct,
                label = "RAM",
                used = sys.ramUsed,
                total = sys.ramTotal,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(end = 8.dp)
            )
            CircularUsage(
                percentage = sys.storagePct,
                label = "ROM",
                used = sys.storageUsed,
                total = sys.storageTotal,
                color = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.padding(start = 8.dp)
            )
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            FilterChip(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                label = { Text("RAM") },
                modifier = Modifier.padding(end = 8.dp)
            )
            FilterChip(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                label = { Text("ROM") }
            )
        }
    }
}
