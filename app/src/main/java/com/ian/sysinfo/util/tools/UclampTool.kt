package com.ian.sysinfo.util.tools

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ian.sysinfo.ui.FullScreenTool
import com.ian.sysinfo.util.RootUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

const val UCLAMP_TITLE = "Uclamp"

private const val UCLAMP_MIN = "/proc/sys/kernel/sched_util_clamp_min"
private const val UCLAMP_MAX = "/proc/sys/kernel/sched_util_clamp_max"
private const val UCLAMP_MIN_RT = "/proc/sys/kernel/sched_util_clamp_min_rt_default"

fun uclampTool(deps: ToolDeps): ToolDef = ToolDef(
    icon = Icons.Filled.Speed,
    title = UCLAMP_TITLE,
    subtitle = "CPU utilization clamping (min/max/RT)",
    popupTitle = UCLAMP_TITLE,
    popupOptions = emptyList(),
)

@Composable
fun UclampPage(visible: Boolean, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(true) }
    var status by remember { mutableStateOf("") }

    var clampMin by remember { mutableStateOf("") }
    var clampMax by remember { mutableStateOf("") }
    var clampMinRt by remember { mutableStateOf("") }

    var hasMin by remember { mutableStateOf(false) }
    var hasMax by remember { mutableStateOf(false) }
    var hasRt by remember { mutableStateOf(false) }

    fun reload() {
        scope.launch(Dispatchers.IO) {
            loading = true
            clampMin = RootUtil.readSysfs(UCLAMP_MIN)?.trim() ?: ""
            hasMin = clampMin.isNotEmpty()
            clampMax = RootUtil.readSysfs(UCLAMP_MAX)?.trim() ?: ""
            hasMax = clampMax.isNotEmpty()
            clampMinRt = RootUtil.readSysfs(UCLAMP_MIN_RT)?.trim() ?: ""
            hasRt = clampMinRt.isNotEmpty()
            loading = false
        }
    }

    LaunchedEffect(visible) { if (visible) reload() }

    FullScreenTool(visible = visible, onDismiss = onBack, title = UCLAMP_TITLE) {
        if (loading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("UTILIZATION CLAMPING", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Force CPU frequency scaling within bounds. Values 0-1024.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
                    }
                }

                if (hasMin) {
                    ClampSlider(
                        label = "Min",
                        description = "Minimum utilization floor — forces CPU to at least this performance level",
                        value = clampMin,
                        range = 0f..1024f,
                        onValueChange = { clampMin = it },
                        onApply = {
                            scope.launch(Dispatchers.IO) {
                                RootUtil.writeSysfs(UCLAMP_MIN, clampMin)
                                status = "uclamp_min set to $clampMin"
                            }
                        },
                    )
                }

                if (hasMax) {
                    ClampSlider(
                        label = "Max",
                        description = "Maximum utilization ceiling — caps CPU at this performance level",
                        value = clampMax,
                        range = 0f..1024f,
                        onValueChange = { clampMax = it },
                        onApply = {
                            scope.launch(Dispatchers.IO) {
                                RootUtil.writeSysfs(UCLAMP_MAX, clampMax)
                                status = "uclamp_max set to $clampMax"
                            }
                        },
                    )
                }

                if (hasRt) {
                    ClampSlider(
                        label = "RT Min",
                        description = "Minimum utilization for real-time tasks",
                        value = clampMinRt,
                        range = 0f..1024f,
                        onValueChange = { clampMinRt = it },
                        onApply = {
                            scope.launch(Dispatchers.IO) {
                                RootUtil.writeSysfs(UCLAMP_MIN_RT, clampMinRt)
                                status = "uclamp_min_rt_default set to $clampMinRt"
                            }
                        },
                    )
                }

                if (!hasMin && !hasMax && !hasRt) {
                    Text("Uclamp not available on this kernel", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                AnimatedVisibility(visible = status.isNotEmpty(), enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
                OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth().height(44.dp), shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant)) {
                    Text("Close", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun ClampSlider(
    label: String,
    description: String,
    value: String,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (String) -> Unit,
    onApply: () -> Unit,
) {
    var appliedValue by remember(label) { mutableStateOf(value) }
    val isDirty = value != appliedValue

    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                Column {
                    Text(label.uppercase(), style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp), color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Medium)
                    Text(description, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
                }
                Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }

            Slider(
                value = (value.toIntOrNull() ?: range.start.toInt()).toFloat().coerceIn(range.start, range.endInclusive),
                onValueChange = { onValueChange(it.toInt().toString()) },
                valueRange = range,
                modifier = Modifier.fillMaxWidth(),
            )

            AnimatedVisibility(visible = isDirty, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = { onApply(); appliedValue = value }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Apply", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
