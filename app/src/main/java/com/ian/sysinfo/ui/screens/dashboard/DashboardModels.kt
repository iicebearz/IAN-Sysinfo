package com.ian.sysinfo.ui.screens.dashboard

import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.ui.graphics.vector.ImageVector

/** How much horizontal room a section takes in the bento grid. */
enum class SectionSpan { Full, Half }

data class DashboardSectionDef(
    val key: String,
    val label: String? = null,
    val icon: ImageVector? = null,
    val span: SectionSpan = SectionSpan.Full,
    val content: @Composable ColumnScope.() -> Unit
)
