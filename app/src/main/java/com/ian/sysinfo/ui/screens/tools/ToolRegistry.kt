package com.ian.sysinfo.ui.screens.tools

/**
 * Single source of truth for what appears on the Tools screen, in what order.
 *
 * To add a new tool:
 *   1. Create NewToolNameTool.kt in this package, following the pattern of any file here.
 *   2. Add `newToolNameTool(deps)` to the relevant section below.
 * That's it — ToolsScreen.kt doesn't need to change.
 */
fun buildToolSections(deps: ToolDeps): List<ToolSectionDef> = listOf(
    ToolSectionDef(
        "Performance & Kernel Control",
        listOf(
            cpuGpuTuningTool(deps),
            memoryManagementTool(deps),
            flushRamTool(),
            batteryDozeTool(deps),
            dndControlTool(deps),
        )
    ),
    ToolSectionDef(
        "Advanced System Utilities",
        listOf(
            kernelFlasherTool(deps),
            dex2oatTool(deps),
            ksuWebUiTool(deps),
            systemModdingTool(deps),
            appManagementTool(deps),
            realtimeMonitorTool(deps),
        )
    ),
)
