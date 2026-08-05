package com.ian.sysinfo.util.tools

import android.content.Context
import androidx.compose.ui.graphics.vector.ImageVector

/** One entry in the Tools list (e.g. "CPU/GPU Tuning"). Tapped -> opens a BottomPopup. */
data class ToolDef(
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val popupTitle: String,
    val popupOptions: List<PopupAction> = emptyList(),
    val titleKey: String = "",
    val subtitleKey: String = "",
)

/** One row inside a tool's popup (e.g. "Governor Control"). */
data class PopupAction(
    val label: String,
    val desc: String = "",
    val action: () -> Unit = {}
)

/** A group of tools rendered under one header, e.g. "Performance & Kernel Control". */
data class ToolSectionDef(val name: String, val tools: List<ToolDef>, val nameKey: String = "")

data class FlushMode(val name: String, val desc: String, val command: String)

/**
 * Dependencies every tool-definition file needs, injected from ToolsScreen so each
 * tool file stays a pure function: (ToolDeps) -> ToolDef. No Compose state lives here.
 *
 * - setResult: pushes text into the shared shellResult box shown at the bottom of a popup.
 * - runAsync: same, but off the main thread — use for anything that isn't instant
 *   (compiling apps, dd backups, top/dumpsys snapshots, etc).
 */
class ToolDeps(
    val context: Context,
    val setResult: (String) -> Unit,
    val runAsync: (cmd: String) -> Unit
)
