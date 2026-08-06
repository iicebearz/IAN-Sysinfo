package com.ian.sysinfo.util.tools

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.HighQuality

internal const val UPSCALE_TITLE = "Image Upscale"

fun upscaleTool(): ToolDef = ToolDef(
    icon = Icons.Filled.HighQuality,
    title = UPSCALE_TITLE,
    subtitle = "Local & AI-powered image upscaling",
    popupTitle = UPSCALE_TITLE,
    popupOptions = emptyList()
)
