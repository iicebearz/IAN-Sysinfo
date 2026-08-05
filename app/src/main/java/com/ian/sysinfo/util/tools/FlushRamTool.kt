package com.ian.sysinfo.util.tools

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CleaningServices

// ponytail: raw commands — libsu already runs in root shell, no su -c wrapper needed.
val flushModes = listOf(
    FlushMode("Safe", "Drop page caches only", "flush"),
    FlushMode("Aggressive", "Drop page caches + dentries + inodes", "flush2"),
    FlushMode("Extreme", "Full cache drop + swap off/on + kill background", "flush3"),
)

/**
 * Flush RAM has no popupOptions — ToolsScreen checks `tool.title == FLUSH_RAM_TITLE`
 * and renders the dedicated FlushRamPopup (mode picker + Execute) instead of the
 * generic BottomPopup used by every other tool.
 */
const val FLUSH_RAM_TITLE = "Flush RAM"

fun flushRamTool(): ToolDef = ToolDef(
    icon = Icons.Filled.CleaningServices,
    title = FLUSH_RAM_TITLE,
    subtitle = "Drop page caches, free RAM",
    popupTitle = FLUSH_RAM_TITLE,
    popupOptions = emptyList(),
    titleKey = "flush_title",
    subtitleKey = "flush_sub",
)
