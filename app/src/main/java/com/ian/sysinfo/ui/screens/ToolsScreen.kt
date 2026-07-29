package com.ian.sysinfo.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ian.sysinfo.ui.FullScreenTool
import com.ian.sysinfo.ui.PopupButton
import com.ian.sysinfo.ui.PopupOption
import com.ian.sysinfo.ui.ShimmerLayout
import com.ian.sysinfo.util.tools.APP_MANAGEMENT_TITLE
import com.ian.sysinfo.util.tools.AppManagementPage
import com.ian.sysinfo.util.tools.EnhancerSheetContent
import com.ian.sysinfo.util.tools.FLUSH_RAM_TITLE
import com.ian.sysinfo.util.tools.MEMORY_MANAGEMENT_TITLE
import com.ian.sysinfo.util.tools.MemoryManagementPage
import com.ian.sysinfo.util.tools.SYSTEM_MODDING_TITLE
import com.ian.sysinfo.util.tools.SystemModdingPage
import com.ian.sysinfo.util.tools.buildToolSections
import com.ian.sysinfo.util.tools.flushModes
import com.ian.sysinfo.util.tools.ToolDeps
import com.ian.sysinfo.util.tools.ToolDef
import com.ian.sysinfo.util.tools.FPSOverlayPage
import com.ian.sysinfo.util.RootUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolsScreen() {
    var loading by remember { mutableStateOf(true) }
    var selectedTool by remember { mutableStateOf<ToolDef?>(null) }
    var flushModeIndex by remember { mutableIntStateOf(0) }
    var flushExecuted by remember { mutableStateOf(false) }
    var flushMessage by remember { mutableStateOf("") }
    var shellResult by remember { mutableStateOf("") }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        RootUtil.init()
        loading = false
    }

    if (loading) {
        ShimmerLayout("default")
        return
    }

    fun runShellAsync(cmd: String) {
        scope.launch(Dispatchers.IO) {
            val result = try {
                val r = RootUtil.exec(cmd)
                if (r.isSuccess) r.out.joinToString("\n").ifEmpty { "OK" } else "Error: ${r.err.joinToString()}"
            } catch (e: Exception) {
                "Error: ${e.message}"
            }
            shellResult = result
        }
    }

    // Wiring for every tool file — this is the only place ToolsScreen touches business logic.
    val deps = remember(context) {
        ToolDeps(
            context = context,
            setResult = { shellResult = it },
            runAsync = ::runShellAsync
        )
    }
    val sections = remember(deps) { buildToolSections(deps) }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        sections.forEach { section ->
            item(key = section.name) {
                ToolSection(section.name) {
                    ToolGroupCard {
                        section.tools.forEachIndexed { i, tool ->
                            ToolRow(
                                icon = tool.icon,
                                title = tool.title,
                                subtitle = tool.subtitle,
                                isLast = i == section.tools.lastIndex,
                                onClick = {
                                    selectedTool = tool
                                    flushExecuted = false
                                    flushMessage = ""
                                    shellResult = ""
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    selectedTool?.let { tool ->
        when (tool.title) {
            FLUSH_RAM_TITLE -> FlushRamPage(visible = true, onBack = { selectedTool = null }, selectedMode = flushModeIndex, onModeChange = { flushModeIndex = it; flushExecuted = false; flushMessage = "" }, executed = flushExecuted, message = flushMessage, onExecute = { flushExecuted = true; scope.launch(Dispatchers.IO) { try { val mode = flushModes[flushModeIndex]; RootUtil.exec(mode.command); flushMessage = "${mode.name} flush completed" } catch (_: Exception) { flushMessage = "Root access required" } } })
            MEMORY_MANAGEMENT_TITLE -> MemoryManagementPage(visible = true, onBack = { selectedTool = null })
            SYSTEM_MODDING_TITLE -> SystemModdingPage(visible = true, onBack = { selectedTool = null })
            APP_MANAGEMENT_TITLE -> AppManagementPage(visible = true, onBack = { selectedTool = null })
            "Android Enhancer" -> { }
            "FPS Overlay" -> FPSOverlayPage(visible = true, onBack = { selectedTool = null })
            else -> FullScreenTool(visible = true, onDismiss = { selectedTool = null }, title = tool.popupTitle) {
                Column(Modifier.fillMaxSize()) {
                    tool.popupOptions.forEach { opt -> PopupOption(opt.label, opt.desc) { opt.action() } }
                    if (shellResult.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), modifier = Modifier.fillMaxWidth()) {
                            Text(shellResult, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(8.dp))
                        PopupButton(text = "Close", onClick = { selectedTool = null })
                    }
                }
            }
        }
    }

    if (selectedTool?.title == "Android Enhancer") {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { selectedTool = null },
            sheetState = sheetState,
        ) {
            EnhancerSheetContent(onBack = { selectedTool = null })
        }
    }
}

// ── Flush RAM popup (kept here: it's UI, the mode list lives in FlushRamTool.kt) ──

@Composable
private fun FlushRamPage(
    visible: Boolean,
    onBack: () -> Unit,
    selectedMode: Int,
    onModeChange: (Int) -> Unit,
    executed: Boolean,
    message: String,
    onExecute: () -> Unit
) {
    FullScreenTool(visible = visible, onDismiss = onBack, title = FLUSH_RAM_TITLE) {
        Column(Modifier.fillMaxSize()) {
            Text(
                "Select flush mode:",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
            flushModes.forEachIndexed { i, mode ->
                PopupOption(
                    title = mode.name, subtitle = mode.desc,
                    selected = i == selectedMode,
                    onClick = { onModeChange(i) }
                )
            }
            Spacer(Modifier.height(12.dp))
            PopupButton(
                text = if (executed) "Done" else "Execute",
                onClick = onExecute,
                enabled = !executed
            )
            if (message.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

// ── Generic list UI (shared by every section/tool, not tool-specific) ──

@Composable
private fun ToolSection(label: String, content: @Composable () -> Unit) {
    Column {
        Text(
            label, style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
        )
        content()
    }
}

@Composable
private fun ToolGroupCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) { Column(Modifier.padding(horizontal = 4.dp), content = content) }
}

@Composable
private fun ToolRow(
    icon: ImageVector, title: String, subtitle: String,
    onClick: () -> Unit, isLast: Boolean = false
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null, onClick = onClick
                )
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon, contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    subtitle, style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1
                )
            }
        }
        if (!isLast) {
            HorizontalDivider(
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f),
                modifier = Modifier.padding(start = 46.dp)
            )
        }
    }
}
