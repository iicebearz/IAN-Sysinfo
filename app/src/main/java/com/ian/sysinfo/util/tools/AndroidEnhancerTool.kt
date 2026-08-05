package com.ian.sysinfo.util.tools

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ian.sysinfo.ui.PopupButton
import com.ian.sysinfo.util.RootUtil
import com.ian.sysinfo.util.enhancer.EnhancerRunner
import com.ian.sysinfo.util.i18n.str
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val MODES = listOf(
    "Powersaver" to "Saving battery",
    "Auto" to "Adapting to what you do",
    "Balanced" to "Balanced speed and battery",
    "Performance" to "Maximum speed",
    "Gaming" to "Extreme gaming performance",
)

private val ENCORE_MODULE = "/data/adb/modules/encore"

fun androidEnhancerTool(deps: ToolDeps): ToolDef = ToolDef(
    icon = Icons.Filled.PhoneAndroid,
    title = "Android Enhancer",
    subtitle = "CPU/GPU/IO kernel tuning profiles",
    popupTitle = "Android Enhancer",
    popupOptions = emptyList(),
    titleKey = "enhancer_title",
    subtitleKey = "enhancer_sub",
)

@Composable
fun EnhancerSheetContent(onBack: () -> Unit) {
    var activeMode by remember { mutableIntStateOf(2) }
    var skipCpu by remember { mutableStateOf(false) }
    var skipGpu by remember { mutableStateOf(false) }
    var skipVm by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf("") }
    var running by remember { mutableStateOf(false) }
    var hasEncore by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        hasEncore = withContext(Dispatchers.IO) { RootUtil.testFile(ENCORE_MODULE) }
    }

    Column(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        MODES.forEachIndexed { idx, (name, desc) ->
            val selected = idx == activeMode
            Surface(
                onClick = { activeMode = idx },
                shape = RoundedCornerShape(12.dp),
                color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        if (name == "Gaming" && hasEncore) {
                            Text("Encore", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))

        Text("Skip sections:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        SkipToggle(str("skip_cpu"), str("skip_cpu_desc"), skipCpu) { skipCpu = it }
        SkipToggle(str("skip_gpu"), str("skip_gpu_desc"), skipGpu) { skipGpu = it }
        SkipToggle(str("skip_vm"), str("skip_vm_desc"), skipVm) { skipVm = it }

        Spacer(Modifier.height(4.dp))

        PopupButton("Apply ${MODES[activeMode].first}", enabled = !running) {
            running = true
            result = "Applying ${MODES[activeMode].first}..."
            scope.launch(Dispatchers.IO) {
                val cmd = buildCommand(context, MODES[activeMode].first, hasEncore, skipCpu, skipGpu, skipVm)
                val r = RootUtil.exec(cmd)
                result = if (r.isSuccess) r.out.joinToString("\n").ifEmpty { "OK" } else "Error: ${r.err.joinToString()}"
                running = false
            }
        }

        if (result.isNotEmpty()) {
            Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f), modifier = Modifier.fillMaxWidth()) {
                Text(result, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(12.dp))
            }
        }

        Spacer(Modifier.height(16.dp))
    }
}

private fun buildCommand(context: android.content.Context, mode: String, hasEncore: Boolean, skipCpu: Boolean, skipGpu: Boolean, skipVm: Boolean): String {
    if (mode == "Gaming" && hasEncore) {
        return "sh $ENCORE_MODULE/scripts/encore_profiler.sh performance"
    }
    return EnhancerRunner.command(context, mode, skipCpu, skipGpu, skipVm)
}

@Composable
private fun SkipToggle(label: String, description: String = "", checked: Boolean, onToggle: (Boolean) -> Unit) {
    Surface(
        onClick = { onToggle(!checked) },
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text(label, style = MaterialTheme.typography.bodySmall)
                if (description.isNotEmpty()) {
                    Text(description, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Switch(checked = checked, onCheckedChange = onToggle)
        }
    }
}
