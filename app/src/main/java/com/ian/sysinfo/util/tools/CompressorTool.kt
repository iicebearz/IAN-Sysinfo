package com.ian.sysinfo.util.tools

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.VideoFile

fun compressorTool(deps: ToolDeps): ToolDef = ToolDef(
    icon = Icons.Filled.VideoFile,
    title = "Compressor",
    subtitle = "Compress videos and images",
    popupTitle = "Compressor",
    popupOptions = emptyList()
)
