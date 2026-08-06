package com.ian.sysinfo.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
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
import com.ian.sysinfo.util.RootUtil
import com.ian.sysinfo.util.i18n.str
import com.ian.sysinfo.util.tools.APP_MANAGEMENT_TITLE
import com.ian.sysinfo.util.tools.AppManagementPage
import com.ian.sysinfo.util.tools.CompressorPage
import com.ian.sysinfo.util.tools.EnhancerSheetContent
import com.ian.sysinfo.util.tools.FLUSH_RAM_TITLE
import com.ian.sysinfo.util.tools.MEMORY_MANAGEMENT_TITLE
import com.ian.sysinfo.util.tools.MemoryManagementPage
import com.ian.sysinfo.util.tools.NETWORK_CHECKER_TITLE
import com.ian.sysinfo.util.tools.NetworkCheckerPage
import com.ian.sysinfo.util.tools.PLAY_INTEGRITY_TITLE
import com.ian.sysinfo.util.tools.playintegrity.PlayIntegrityPage
import com.ian.sysinfo.util.tools.UPSCALE_TITLE
import com.ian.sysinfo.util.tools.upscale.UpscalePage
import com.ian.sysinfo.util.tools.TCP_CONGESTION_TITLE
import com.ian.sysinfo.util.tools.TcpCongestionPage
import com.ian.sysinfo.util.tools.KERNEL_PARAMS_TITLE
import com.ian.sysinfo.util.tools.KernelParamsPage
import com.ian.sysinfo.util.tools.UCLAMP_TITLE
import com.ian.sysinfo.util.tools.UclampPage
import com.ian.sysinfo.util.tools.WIREGUARD_TITLE
import com.ian.sysinfo.util.tools.WireGuardPage
import com.ian.sysinfo.util.tools.ROOT_MANAGEMENT_TITLE
import com.ian.sysinfo.util.tools.RootManagementPage
import com.ian.sysinfo.util.tools.SCRIPT_RUNNER_TITLE
import com.ian.sysinfo.util.tools.ScriptRunnerPage
import com.ian.sysinfo.util.tools.DNS_CHANGER_TITLE
import com.ian.sysinfo.util.tools.DnsChangerPage
import com.ian.sysinfo.util.tools.FPS_OVERLAY_TITLE
import com.ian.sysinfo.util.tools.FpsOverlayConfigPage
import com.ian.sysinfo.util.tools.SYSTEM_MODDING_TITLE
import com.ian.sysinfo.util.tools.SystemModdingPage
import com.ian.sysinfo.util.tools.WIFI_PASSWORD_TITLE
import com.ian.sysinfo.util.tools.WifiPasswordPage
import com.ian.sysinfo.util.tools.WIFI_WPS_TITLE
import com.ian.sysinfo.util.tools.WifiWpsPage
import com.ian.sysinfo.util.tools.buildToolSections
import com.ian.sysinfo.util.tools.flushModes
import com.ian.sysinfo.util.tools.ToolDeps
import com.ian.sysinfo.util.tools.ToolDef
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
                val label = if (section.nameKey.isNotEmpty()) str(section.nameKey) else section.name
                ToolSection(label) {
                    ToolGroupCard {
                        section.tools.forEachIndexed { i, tool ->
                            val locTitle = if (tool.titleKey.isNotEmpty()) str(tool.titleKey) else tool.title
                            val locSub = if (tool.subtitleKey.isNotEmpty()) str(tool.subtitleKey) else tool.subtitle
                            ToolRow(
                                icon = tool.icon,
                                title = locTitle,
                                subtitle = locSub,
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

    // ── Bottom sheets for Flush RAM / DND / Kernel ──

    if (selectedTool?.title == FLUSH_RAM_TITLE) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { selectedTool = null },
            sheetState = sheetState,
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    IconButton(onClick = { selectedTool = null }) {
                        Icon(Icons.Filled.Close, "Close", modifier = Modifier.size(20.dp))
                    }
                }
                flushModes.forEachIndexed { i, mode ->
                    PopupOption(
                        title = mode.name, subtitle = mode.desc,
                        selected = i == flushModeIndex,
                        onClick = { flushModeIndex = i; flushExecuted = false; flushMessage = "" }
                    )
                }
                Spacer(Modifier.height(4.dp))
                val rootReq = str("root_required")
                PopupButton(
                    text = if (flushExecuted) str("btn_done") else str("btn_execute"),
                    onClick = {
                        if (flushExecuted) { selectedTool = null }
                        else {
                            flushExecuted = true
                            scope.launch(Dispatchers.IO) {
                                try {
                                    val mode = flushModes[flushModeIndex]
                                    RootUtil.exec(mode.command)
                                    flushMessage = "${mode.name} completed"
                                } catch (_: Exception) {
                                    flushMessage = rootReq
                                }
                            }
                        }
                    },
                    enabled = !flushExecuted
                )
                if (flushMessage.isNotEmpty()) {
                    Text(flushMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (selectedTool?.title == "DND Control" || selectedTool?.title == "Kernel Flasher" || selectedTool?.title == "Dex2oat Compiler") {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { selectedTool = null },
            sheetState = sheetState,
        ) {
            val tool = selectedTool!!
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    IconButton(onClick = { selectedTool = null }) {
                        Icon(Icons.Filled.Close, "Close", modifier = Modifier.size(20.dp))
                    }
                }
                tool.popupOptions.forEach { opt ->
                    PopupOption(title = opt.label, subtitle = opt.desc) { scope.launch(Dispatchers.IO) { opt.action() } }
                }
                if (shellResult.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), modifier = Modifier.fillMaxWidth()) {
                        Text(shellResult, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    // ── Full-screen tools ──

    selectedTool?.let { tool ->
        when (tool.title) {
            FLUSH_RAM_TITLE, "DND Control", "Kernel Flasher", "Dex2oat Compiler" -> { }
            MEMORY_MANAGEMENT_TITLE -> MemoryManagementPage(visible = true, onBack = { selectedTool = null })
            SYSTEM_MODDING_TITLE -> SystemModdingPage(visible = true, onBack = { selectedTool = null })
            APP_MANAGEMENT_TITLE -> AppManagementPage(visible = true, onBack = { selectedTool = null })
            "Android Enhancer" -> { }
            "Compressor" -> CompressorPage(visible = true, onBack = { selectedTool = null })
            NETWORK_CHECKER_TITLE -> NetworkCheckerPage(visible = true, onBack = { selectedTool = null })
            WIFI_WPS_TITLE -> WifiWpsPage(visible = true, onBack = { selectedTool = null })
            WIFI_PASSWORD_TITLE -> WifiPasswordPage(visible = true, onBack = { selectedTool = null })
            PLAY_INTEGRITY_TITLE -> PlayIntegrityPage(visible = true, onBack = { selectedTool = null })
            UPSCALE_TITLE -> UpscalePage(visible = true, onBack = { selectedTool = null })
            TCP_CONGESTION_TITLE -> TcpCongestionPage(visible = true, onBack = { selectedTool = null })
            KERNEL_PARAMS_TITLE -> KernelParamsPage(visible = true, onBack = { selectedTool = null })
            UCLAMP_TITLE -> UclampPage(visible = true, onBack = { selectedTool = null })
            WIREGUARD_TITLE -> WireGuardPage(visible = true, onBack = { selectedTool = null })
            ROOT_MANAGEMENT_TITLE -> RootManagementPage(visible = true, onBack = { selectedTool = null })
            SCRIPT_RUNNER_TITLE -> ScriptRunnerPage(visible = true, onBack = { selectedTool = null })
            DNS_CHANGER_TITLE -> DnsChangerPage(visible = true, onBack = { selectedTool = null })
            FPS_OVERLAY_TITLE -> FpsOverlayConfigPage(visible = true, onBack = { selectedTool = null })
            else -> FullScreenTool(visible = true, onDismiss = { selectedTool = null }, title = tool.popupTitle) {
                Column(Modifier.fillMaxSize()) {
                    tool.popupOptions.forEach { opt -> PopupOption(opt.label, opt.desc) { opt.action() } }
                    if (shellResult.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), modifier = Modifier.fillMaxWidth()) {
                            Text(shellResult, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(8.dp))
                        PopupButton(text = str("btn_close"), onClick = { selectedTool = null })
                    }
                }
            }
        }
    }

    // ── Android Enhancer ──
    if (selectedTool?.title == "Android Enhancer") {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { selectedTool = null },
            sheetState = sheetState,
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    IconButton(onClick = { selectedTool = null }) {
                        Icon(Icons.Filled.Close, "Close", modifier = Modifier.size(20.dp))
                    }
                }
                EnhancerSheetContent(onBack = { selectedTool = null })
            }
        }
    }
}

// ── Generic list UI ──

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