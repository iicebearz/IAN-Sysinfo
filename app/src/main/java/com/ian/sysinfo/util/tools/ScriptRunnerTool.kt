package com.ian.sysinfo.util.tools

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ian.sysinfo.ui.FullScreenTool
import com.ian.sysinfo.ui.PopupButton
import com.ian.sysinfo.util.RootUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

internal const val SCRIPT_RUNNER_TITLE = "Script Runner"

fun scriptRunnerTool(deps: ToolDeps): ToolDef = ToolDef(
    icon = Icons.Filled.Code,
    title = SCRIPT_RUNNER_TITLE,
    subtitle = "Execute shell scripts from /sdcard",
    popupTitle = SCRIPT_RUNNER_TITLE,
    popupOptions = emptyList(),
    titleKey = "script_title",
    subtitleKey = "script_sub",
)

private data class ScriptFile(
    val name: String,
    val path: String,
    val size: String,
    val lastModified: String
)

@Composable
fun ScriptRunnerPage(visible: Boolean, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var scripts by remember { mutableStateOf<List<ScriptFile>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var selectedScript by remember { mutableStateOf<ScriptFile?>(null) }
    var scriptContent by remember { mutableStateOf("") }
    var output by remember { mutableStateOf("") }
    var isRunning by remember { mutableStateOf(false) }
    var showEditor by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }

    fun loadScripts() {
        scope.launch(Dispatchers.IO) {
            loading = true
            try {
                scripts = listScripts()
            } catch (e: Exception) {
                status = "Error loading scripts: ${e.message}"
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(visible) {
        if (visible) loadScripts()
    }

    FullScreenTool(visible = visible, onDismiss = onBack, title = SCRIPT_RUNNER_TITLE) {
        if (showEditor) {
            ScriptEditor(
                initialContent = scriptContent,
                onRun = { code ->
                    showEditor = false
                    isRunning = true
                    output = ""
                    scope.launch(Dispatchers.IO) {
                        val result = executeScript(code)
                        output = result
                        isRunning = false
                    }
                },
                onClose = { showEditor = false }
            )
        } else if (loading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "Execute shell scripts from /sdcard/scripts/. Scripts run with root access.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PopupButton(
                        text = "New Script",
                        onClick = {
                            scriptContent = "#!/system/bin/sh\n"
                            showEditor = true
                        },
                        modifier = Modifier.weight(1f)
                    )
                    PopupButton(
                        text = "Refresh",
                        onClick = { loadScripts() },
                        modifier = Modifier.weight(1f),
                        color = MaterialTheme.colorScheme.secondary
                    )
                }

                if (scripts.isEmpty()) {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Filled.Code,
                                contentDescription = null,
                                modifier = Modifier.size(48.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "No scripts found",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "Place .sh files in /sdcard/scripts/",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    scripts.forEach { script ->
                        ScriptCard(
                            script = script,
                            onRun = {
                                selectedScript = script
                                isRunning = true
                                output = ""
                                scope.launch(Dispatchers.IO) {
                                    val result = runScriptFile(script.path)
                                    output = result
                                    isRunning = false
                                }
                            },
                            onEdit = {
                                selectedScript = script
                                scope.launch(Dispatchers.IO) {
                                    scriptContent = RootUtil.execOrNull("cat ${script.path}") ?: ""
                                    showEditor = true
                                }
                            }
                        )
                    }
                }

                if (isRunning) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Text("Running...", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
                        }
                    }
                }

                if (output.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text("Output:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                output,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                modifier = Modifier.verticalScroll(rememberScrollState())
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScriptCard(
    script: ScriptFile,
    onRun: () -> Unit,
    onEdit: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(script.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Text("${script.size} • ${script.lastModified}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Filled.Code, contentDescription = "Edit", modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = onRun) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = "Run", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun ScriptEditor(
    initialContent: String,
    onRun: (String) -> Unit,
    onClose: () -> Unit
) {
    var content by remember { mutableStateOf(initialContent) }

    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = content,
            onValueChange = { content = it },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            label = { Text("Script") },
            textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace)
        )

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PopupButton(
                text = "Run Script",
                onClick = { onRun(content) },
                modifier = Modifier.weight(1f)
            )
            PopupButton(
                text = "Cancel",
                onClick = onClose,
                modifier = Modifier.weight(1f),
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}

// ── Shell functions ──

private fun listScripts(): List<ScriptFile> {
    val scriptDir = "/sdcard/scripts"
    RootUtil.exec("mkdir -p $scriptDir")

    val result = RootUtil.exec("ls -la $scriptDir/*.sh 2>/dev/null")
    if (!result.isSuccess) return emptyList()

    return result.out.filter { it.endsWith(".sh") }.mapNotNull { line ->
        val parts = line.trim().split("\\s+".toRegex())
        if (parts.size < 9) return@mapNotNull null
        val filename = parts.last()
        val size = formatSize(parts[4].toLongOrNull() ?: 0)
        val lastModified = "${parts[5]} ${parts[6]}"
        ScriptFile(
            name = filename,
            path = "$scriptDir/$filename",
            size = size,
            lastModified = lastModified
        )
    }
}

private fun runScriptFile(path: String): String {
    RootUtil.exec("chmod +x $path")
    val result = RootUtil.exec("sh $path 2>&1")
    return if (result.isSuccess) {
        val output = result.out.joinToString("\n").trim()
        if (output.isEmpty()) "Script completed successfully" else output
    } else {
        "Error: ${result.err.joinToString("\n")}"
    }
}

private fun executeScript(code: String): String {
    val scriptFile = "/sdcard/scripts/tmp_script.sh"
    // Write via heredoc to avoid shell injection through echo
    RootUtil.exec("cat > $scriptFile << 'IANEOF'\n$code\nIANEOF")
    RootUtil.exec("chmod +x $scriptFile")
    val result = RootUtil.exec("sh $scriptFile 2>&1")
    RootUtil.exec("rm -f $scriptFile")
    return if (result.isSuccess) {
        val output = result.out.joinToString("\n").trim()
        if (output.isEmpty()) "Script completed successfully" else output
    } else {
        "Error: ${result.err.joinToString("\n")}"
    }
}
