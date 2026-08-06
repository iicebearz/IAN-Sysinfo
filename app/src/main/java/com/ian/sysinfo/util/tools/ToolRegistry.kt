package com.ian.sysinfo.util.tools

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
            androidEnhancerTool(deps),
            memoryManagementTool(deps),
            flushRamTool(),
            dndControlTool(deps),
            tcpCongestionTool(deps),
            kernelParamsTool(deps),
            uclampTool(deps),
            wireGuardTool(deps),
        ),
        nameKey = "section_performance",
    ),
    ToolSectionDef(
        "Advanced System Utilities",
        listOf(
            kernelFlasherTool(deps),
            dex2oatTool(deps),
            compressorTool(deps),
            upscaleTool(deps),
            ksuWebUiTool(deps),
            systemModdingTool(deps),
            appManagementTool(deps),
        ),
        nameKey = "section_advanced",
    ),
    ToolSectionDef(
        "Network & Security",
        listOf(
            networkCheckerTool(deps),
            wifiWpsTool(deps),
            wifiPasswordTool(deps),
            playIntegrityTool(deps),
            dnsChangerTool(deps),
        ),
        nameKey = "section_network",
    ),
    ToolSectionDef(
        "Root Management",
        listOf(
            rootManagementTool(deps),
            scriptRunnerTool(deps),
        ),
        nameKey = "section_root",
    ),
    ToolSectionDef(
        "Monitoring",
        listOf(
            fpsOverlayTool(deps),
        ),
        nameKey = "section_monitoring",
    ),
)
