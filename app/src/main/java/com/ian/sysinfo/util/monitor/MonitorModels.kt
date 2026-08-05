package com.ian.sysinfo.util.monitor

import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.ui.graphics.vector.ImageVector
import com.ian.sysinfo.util.SystemInfo
import com.ian.sysinfo.util.components.HistoryBuffer

data class MonitorSectionDef(
    val key: String,
    val label: String? = null,
    val icon: ImageVector? = null,
    val content: @Composable ColumnScope.() -> Unit
)

data class MonitorData(
    val sys: SystemInfo,
    val cpuUsage: Float = 0f,
    val cpuUsageH: HistoryBuffer = HistoryBuffer(),
    val cpuTempH: HistoryBuffer = HistoryBuffer(),
    val clusters: List<CpuCluster> = emptyList(),
    val coreFreqs: List<String> = emptyList(),
    val perCore: Boolean = false,
    val gpuLoad: String = "N/A",
    val gpuFreq: String = "N/A",
    val gpuLoadH: HistoryBuffer = HistoryBuffer(),
    val gpuTempH: HistoryBuffer = HistoryBuffer(),
    val memPct: Float = 0f,
    val memH: HistoryBuffer = HistoryBuffer(),
    val battLevel: Float = 0f,
    val battH: HistoryBuffer = HistoryBuffer(),
    val netRxRate: Float = 0f,
    val netTxRate: Float = 0f,
    val netRxH: HistoryBuffer = HistoryBuffer(),
    val netTxH: HistoryBuffer = HistoryBuffer(),
    val onPerCoreChange: (Boolean) -> Unit = {}
)

data class CpuCluster(
    val label: String, val gov: String,
    val curFreq: String, val minFreq: String, val maxFreq: String,
)
