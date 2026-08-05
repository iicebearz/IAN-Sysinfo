package com.ian.sysinfo.util.tools

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Security
import com.ian.sysinfo.util.tools.playintegrity.PlayIntegrityPage

internal const val PLAY_INTEGRITY_TITLE = "Play Integrity"

fun playIntegrityTool(deps: ToolDeps): ToolDef = ToolDef(
    icon = Icons.Filled.Security,
    title = PLAY_INTEGRITY_TITLE,
    subtitle = "Google Play Integrity API checker",
    popupTitle = PLAY_INTEGRITY_TITLE,
    popupOptions = emptyList()
)
