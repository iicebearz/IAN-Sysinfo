package com.ian.sysinfo.ui.screens.dashboard

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ian.sysinfo.util.SystemInfo

fun storageCard(sys: SystemInfo): DashboardSectionDef = DashboardSectionDef(
    key = "storage",
    label = "Storage",
    icon = Icons.Filled.Storage,
    span = SectionSpan.Half
) {
    StorageContent(sys)
}

@Composable
private fun StorageContent(sys: SystemInfo) {
    DashboardCard {
        SectionTitle("Storage")

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                Icons.Filled.Storage,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
            UsageBar(
                percentage = sys.storagePct,
                used = sys.storageUsed,
                total = sys.storageTotal,
                modifier = Modifier.weight(1f),
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
