package com.ian.sysinfo.util.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ian.sysinfo.ui.FullScreenTool
import com.ian.sysinfo.ui.PopupButton
import com.ian.sysinfo.ui.PopupOption
import com.ian.sysinfo.util.RootUtil
import com.ian.sysinfo.util.tools.fps.*

internal const val FPS_OVERLAY_TITLE = "FPS Overlay"

fun fpsOverlayTool(deps: ToolDeps): ToolDef = ToolDef(
    icon = Icons.Filled.Speed,
    title = FPS_OVERLAY_TITLE,
    subtitle = "Real-time FPS & system stats overlay",
    popupTitle = FPS_OVERLAY_TITLE,
    popupOptions = emptyList(),
    titleKey = "fps_overlay_title",
    subtitleKey = "fps_overlay_sub",
)

private val bgColors = listOf(
    Color.Black to "Black",
    Color(0xFF0D1B2A) to "Dark Blue",
    Color(0xFF1C1C1C) to "Dark Gray",
    Color.Transparent to "Transparent"
)

private val textColors = listOf(
    Color.White to "White",
    Color(0xFF4CAF50) to "Accent Green",
    Color(0xFFC0C0C0) to "Silver",
    Color.Unspecified to "Auto"
)

private val borderStyles = listOf(
    Color(0xFF4CAF50) to "Green Border",
    Color.Transparent to "No Border",
    Color.White.copy(alpha = 0.3f) to "White Border"
)

private val textSizes = listOf(
    0 to "Small (12sp)",
    1 to "Medium (14sp)",
    2 to "Large (16sp)"
)

@Composable
fun FpsOverlayConfigPage(visible: Boolean, onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { FpsOverlayPrefs(context) }
    var config by remember { mutableStateOf(prefs.loadConfig()) }
    var isRunning by remember { mutableStateOf(config.isRunning) }

    FullScreenTool(visible = visible, onDismiss = onBack, title = FPS_OVERLAY_TITLE) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Root check
            if (!RootUtil.isRooted) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Root required for FPS overlay",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            // Start/Stop button
            PopupButton(
                text = if (isRunning) "Stop Overlay" else "Start Overlay",
                onClick = {
                    if (isRunning) {
                        FpsOverlayService.stop(context)
                        isRunning = false
                        config = config.copy(isRunning = false)
                        prefs.saveConfig(config)
                    } else {
                        FpsOverlayService.start(context)
                        isRunning = true
                        config = config.copy(isRunning = true)
                        prefs.saveConfig(config)
                    }
                },
                color = if (isRunning) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                enabled = RootUtil.isRooted
            )

            // Overlay Mode
            Text("Overlay Mode", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            OverlayMode.entries.forEach { mode ->
                PopupOption(
                    title = mode.label,
                    selected = config.mode == mode,
                    onClick = {
                        config = config.copy(mode = mode)
                        prefs.saveConfig(config)
                    }
                )
            }

            // Enabled Metrics
            Text("Enabled Metrics", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            MetricType.entries.forEach { metric ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            val newMetrics = if (metric in config.enabledMetrics) {
                                config.enabledMetrics - metric
                            } else {
                                config.enabledMetrics + metric
                            }
                            if (newMetrics.isNotEmpty()) {
                                config = config.copy(enabledMetrics = newMetrics)
                                prefs.saveConfig(config)
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = metric in config.enabledMetrics,
                        onCheckedChange = null
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(metric.label, style = MaterialTheme.typography.bodyMedium)
                }
            }

            // Appearance Settings
            Text("Appearance", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

            // Opacity
            Text("Opacity: ${(config.opacity * 100).toInt()}%", style = MaterialTheme.typography.bodySmall)
            Slider(
                value = config.opacity,
                onValueChange = {
                    config = config.copy(opacity = it)
                    prefs.saveConfig(config)
                },
                valueRange = 0.1f..1.0f,
                steps = 8
            )

            // Text Size
            Text("Text Size", style = MaterialTheme.typography.labelMedium)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                textSizes.forEach { (size, label) ->
                    Surface(
                        onClick = {
                            config = config.copy(textSize = size)
                            prefs.saveConfig(config)
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = if (config.textSize == size) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            label.split(" ").first(),
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(vertical = 8.dp).fillMaxWidth(),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }

            // Background Color
            Text("Background Color", style = MaterialTheme.typography.labelMedium)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                bgColors.forEachIndexed { index, (color, _) ->
                    Box(
                        Modifier
                            .weight(1f)
                            .height(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(color)
                            .then(
                                if (config.bgColorIndex == index) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(8.dp))
                                else Modifier.border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                            )
                            .clickable {
                                config = config.copy(bgColorIndex = index)
                                prefs.saveConfig(config)
                            }
                    )
                }
            }

            // Text Color
            Text("Text Color", style = MaterialTheme.typography.labelMedium)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                textColors.forEachIndexed { index, (color, _) ->
                    Box(
                        Modifier
                            .weight(1f)
                            .height(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (index == 3) Color.Gray else color)
                            .then(
                                if (config.textColorIndex == index) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(8.dp))
                                else Modifier.border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                            )
                            .clickable {
                                config = config.copy(textColorIndex = index)
                                prefs.saveConfig(config)
                            }
                    )
                }
            }

            // Border Style
            Text("Border Style", style = MaterialTheme.typography.labelMedium)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                borderStyles.forEachIndexed { index, (color, _) ->
                    Box(
                        Modifier
                            .weight(1f)
                            .height(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                            .then(
                                if (color != Color.Transparent) Modifier.border(2.dp, color, RoundedCornerShape(8.dp))
                                else Modifier
                            )
                            .then(
                                if (config.borderStyleIndex == index) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(8.dp))
                                else Modifier
                            )
                            .clickable {
                                config = config.copy(borderStyleIndex = index)
                                prefs.saveConfig(config)
                            }
                    )
                }
            }

            // Monospace Font
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        config = config.copy(useMonospace = !config.useMonospace)
                        prefs.saveConfig(config)
                    }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = config.useMonospace,
                    onCheckedChange = null
                )
                Spacer(Modifier.width(8.dp))
                Text("Monospace Font", style = MaterialTheme.typography.bodyMedium)
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}
