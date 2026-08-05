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
import androidx.compose.material.icons.filled.Tune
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

const val KERNEL_PARAMS_TITLE = "Kernel Parameters"

private const val PRINTK = "/proc/sys/kernel/printk"
private const val SCHED_AUTOGROUP = "/proc/sys/kernel/sched_autogroup_enabled"
private const val DMESG_RESTRICT = "/proc/sys/kernel/dmesg_restrict"
private const val SCHED_LIB_NAME = "/proc/sys/kernel/sched_lib_name"

fun kernelParamsTool(deps: ToolDeps): ToolDef = ToolDef(
    icon = Icons.Filled.Tune,
    title = KERNEL_PARAMS_TITLE,
    subtitle = "Printk, sched_autogroup, dmesg_restrict",
    popupTitle = KERNEL_PARAMS_TITLE,
    popupOptions = emptyList(),
)

@Composable
fun KernelParamsPage(visible: Boolean, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(true) }
    var status by remember { mutableStateOf("") }

    var printk by remember { mutableStateOf("") }
    var schedAutogroup by remember { mutableStateOf("") }
    var dmesgRestrict by remember { mutableStateOf("") }
    var schedLibName by remember { mutableStateOf("") }

    var hasPrintk by remember { mutableStateOf(false) }
    var hasAutogroup by remember { mutableStateOf(false) }
    var hasDmesg by remember { mutableStateOf(false) }
    var hasLibName by remember { mutableStateOf(false) }

    fun reload() {
        scope.launch(Dispatchers.IO) {
            loading = true
            printk = RootUtil.readSysfs(PRINTK)?.trim() ?: ""
            hasPrintk = printk.isNotEmpty()
            schedAutogroup = RootUtil.readSysfs(SCHED_AUTOGROUP)?.trim() ?: ""
            hasAutogroup = schedAutogroup.isNotEmpty()
            dmesgRestrict = RootUtil.readSysfs(DMESG_RESTRICT)?.trim() ?: ""
            hasDmesg = dmesgRestrict.isNotEmpty()
            schedLibName = RootUtil.readSysfs(SCHED_LIB_NAME)?.trim() ?: ""
            hasLibName = schedLibName.isNotEmpty()
            loading = false
        }
    }

    LaunchedEffect(visible) { if (visible) reload() }

    FullScreenTool(visible = visible, onDismiss = onBack, title = KERNEL_PARAMS_TITLE) {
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
                if (hasPrintk) {
                    ParamSection(title = "Printk", subtitle = "Kernel log verbosity level")
                    ParamTextField(
                        value = printk,
                        onValueChange = { printk = it },
                        onApply = {
                            scope.launch(Dispatchers.IO) {
                                RootUtil.writeSysfs(PRINTK, printk)
                                status = "Printk set to $printk"
                            }
                        },
                    )
                }

                if (hasAutogroup) {
                    ParamSection(title = "Sched Autogroup", subtitle = "Automatic process group scheduling for desktop responsiveness")
                    ParamToggle(
                        label = "Enabled",
                        checked = schedAutogroup == "1",
                        onToggle = { enabled ->
                            val v = if (enabled) "1" else "0"
                            schedAutogroup = v
                            scope.launch(Dispatchers.IO) {
                                RootUtil.writeSysfs(SCHED_AUTOGROUP, v)
                                status = if (enabled) "Autogroup enabled" else "Autogroup disabled"
                            }
                        },
                    )
                }

                if (hasDmesg) {
                    ParamSection(title = "Dmesg Restrict", subtitle = "Restrict dmesg access to root only")
                    ParamToggle(
                        label = "Restricted",
                        checked = dmesgRestrict == "1",
                        onToggle = { enabled ->
                            val v = if (enabled) "1" else "0"
                            dmesgRestrict = v
                            scope.launch(Dispatchers.IO) {
                                RootUtil.writeSysfs(DMESG_RESTRICT, v)
                                status = if (enabled) "dmesg restricted" else "dmesg unrestricted"
                            }
                        },
                    )
                }

                if (hasLibName) {
                    ParamSection(title = "Sched Lib Name", subtitle = "Scheduler library name override")
                    ParamTextField(
                        value = schedLibName,
                        onValueChange = { schedLibName = it },
                        onApply = {
                            scope.launch(Dispatchers.IO) {
                                RootUtil.writeSysfs(SCHED_LIB_NAME, schedLibName)
                                status = "sched_lib_name set"
                            }
                        },
                    )
                }

                if (!hasPrintk && !hasAutogroup && !hasDmesg && !hasLibName) {
                    Text("No kernel parameters found on this device", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
private fun ParamSection(title: String, subtitle: String) {
    Column {
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ParamTextField(value: String, onValueChange: (String) -> Unit, onApply: () -> Unit) {
    var appliedValue by remember(value) { mutableStateOf(value) }
    val isDirty = value != appliedValue

    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                textStyle = MaterialTheme.typography.bodyMedium,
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

@Composable
private fun ParamToggle(label: String, checked: Boolean, onToggle: (Boolean) -> Unit) {
    Surface(
        onClick = { onToggle(!checked) },
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Switch(checked = checked, onCheckedChange = onToggle)
        }
    }
}
