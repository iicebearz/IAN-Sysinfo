package com.ian.sysinfo.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.ian.sysinfo.ui.ShimmerLayout
import com.ian.sysinfo.ui.screens.dashboard.DashboardSectionDef
import com.ian.sysinfo.ui.screens.dashboard.Section
import com.ian.sysinfo.ui.screens.dashboard.SectionSpan
import com.ian.sysinfo.ui.screens.dashboard.buildDashboardSections
import com.ian.sysinfo.util.RootUtil
import com.ian.sysinfo.util.SystemInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun DashboardScreen() {
    var sys by remember { mutableStateOf<SystemInfo?>(null) }
    var loading by remember { mutableStateOf(true) }
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        RootUtil.init()
        sys = withContext(Dispatchers.IO) { SystemInfo(context) }
        loading = false
    }

    if (loading) ShimmerLayout("dashboard")
    else sys?.let { DashboardBento(it) }
}

@Composable
private fun DashboardBento(sys: SystemInfo) {
    val sections = remember(sys) { buildDashboardSections(sys) }
    val rows = remember(sections) { groupIntoBentoRows(sections) }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        items(rows, key = { row -> row.joinToString("+") { it.key } }) { row ->
            if (row.size == 1) {
                val section = row[0]
                Section(label = section.label, icon = section.icon, content = section.content)
            } else {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    row.forEach { section ->
                        Section(
                            label = section.label,
                            icon = section.icon,
                            modifier = Modifier.weight(1f),
                            content = section.content
                        )
                    }
                }
            }
        }
    }
}

/**
 * Packs sections into bento rows: two consecutive Half sections share a row,
 * a Full section (or a lone trailing Half) gets its own row.
 */
private fun groupIntoBentoRows(sections: List<DashboardSectionDef>): List<List<DashboardSectionDef>> {
    val rows = mutableListOf<List<DashboardSectionDef>>()
    var i = 0
    while (i < sections.size) {
        val current = sections[i]
        val next = sections.getOrNull(i + 1)
        if (current.span == SectionSpan.Half && next?.span == SectionSpan.Half) {
            rows.add(listOf(current, next))
            i += 2
        } else {
            rows.add(listOf(current))
            i += 1
        }
    }
    return rows
}
