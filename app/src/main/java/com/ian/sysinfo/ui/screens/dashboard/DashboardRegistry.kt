package com.ian.sysinfo.ui.screens.dashboard

import com.ian.sysinfo.util.SystemInfo

fun buildDashboardSections(sys: SystemInfo): List<DashboardSectionDef> = listOf(
    overviewCard(sys),   // Full
    memoryCard(sys),     // Half
    storageCard(sys),    // Half
    batteryCard(sys),    // Full
    cpuCard(sys),        // Half
    gpuCard(sys),        // Half
    thermalCard(sys),    // Full
)
