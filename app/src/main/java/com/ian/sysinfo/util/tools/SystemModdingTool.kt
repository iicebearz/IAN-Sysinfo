package com.ian.sysinfo.util.tools

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Construction
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.ian.sysinfo.ui.FullScreenTool
import com.ian.sysinfo.ui.PopupButton
import com.ian.sysinfo.util.BuildPropRunner
import com.ian.sysinfo.util.RootUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

const val SYSTEM_MODDING_TITLE = "System Modding"

fun systemModdingTool(deps: ToolDeps): ToolDef = ToolDef(
    icon = Icons.Filled.Construction,
    title = SYSTEM_MODDING_TITLE,
    subtitle = "Resolution, DPI, build.prop, settings editor",
    popupTitle = SYSTEM_MODDING_TITLE,
    popupOptions = emptyList(),
)

@Composable
fun SystemModdingPage(visible: Boolean, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(true) }
    var status by remember { mutableStateOf("") }

    var currentWidth by remember { mutableStateOf("") }
    var currentHeight by remember { mutableStateOf("") }
    var currentDpi by remember { mutableStateOf("") }
    var widthInput by remember { mutableStateOf("") }
    var heightInput by remember { mutableStateOf("") }
    var dpiInput by remember { mutableStateOf("") }

    var tab by remember { mutableIntStateOf(0) }

    val scales = listOf(0.5, 0.75, 1.0, 1.25, 1.5)

    fun reloadRes() {
        scope.launch(Dispatchers.IO) {
            loading = true
            val sizeRaw = RootUtil.execOrNull("wm size")
            if (sizeRaw != null) {
                val parts = sizeRaw.substringAfter("Physical size: ").trim().split("x")
                if (parts.size == 2) {
                    currentWidth = parts[0]; currentHeight = parts[1]
                    widthInput = currentWidth; heightInput = currentHeight
                }
            }
            currentDpi = RootUtil.execOrNull("wm density")?.substringAfter("Physical density: ")?.trim() ?: "N/A"
            dpiInput = currentDpi
            loading = false
        }
    }

    fun applyRes() {
        scope.launch(Dispatchers.IO) {
            RootUtil.exec("wm size ${widthInput}x$heightInput")
            RootUtil.exec("wm density $dpiInput")
            status = "Applied ${widthInput}x$heightInput @ ${dpiInput}dpi"
            currentWidth = widthInput; currentHeight = heightInput; currentDpi = dpiInput
        }
    }

    fun resetRes() {
        scope.launch(Dispatchers.IO) {
            RootUtil.exec("wm size reset")
            RootUtil.exec("wm density reset")
            status = "Reset to default"
            reloadRes()
        }
    }

    LaunchedEffect(visible) { if (visible) reloadRes() }

    val context = androidx.compose.ui.platform.LocalContext.current
    var settingsOutput by remember { mutableStateOf("") }

    // ── Build.prop state ─────────────────────────────────────────────
    var props by remember { mutableStateOf(listOf<BuildPropRunner.PropLine>()) }
    var propSearch by remember { mutableStateOf("") }
    var propLoading by remember { mutableStateOf(false) }
    var propStatus by remember { mutableStateOf("") }

    // Edit dialog state
    var editDialogOpen by remember { mutableStateOf(false) }
    var editIndex by remember { mutableIntStateOf(-1) }
    var editKey by remember { mutableStateOf("") }
    var editValue by remember { mutableStateOf("") }
    var editIsNew by remember { mutableStateOf(false) }

    fun loadProps() {
        scope.launch(Dispatchers.IO) {
            propLoading = true
            props = BuildPropRunner.read(context)
            propLoading = false
        }
    }

    fun saveProps() {
        scope.launch(Dispatchers.IO) {
            propStatus = "Saving..."
            val cmd = BuildPropRunner.writeCommand(context, props)
            val r = RootUtil.exec(cmd)
            propStatus = if (r.isSuccess && r.out.any { it.contains("OK") }) "Saved. Reboot to apply."
            else "Error: ${r.err.joinToString()}"
        }
    }

    fun backupProps() {
        scope.launch(Dispatchers.IO) {
            propStatus = "Backing up..."
            val r = RootUtil.exec(BuildPropRunner.backupCommand(context, "/sdcard/IAN/BuildProp/backup.prop"))
            propStatus = if (r.isSuccess) r.out.firstOrNull() ?: "Backup done" else "Error"
        }
    }

    fun restoreProps() {
        scope.launch(Dispatchers.IO) {
            propStatus = "Restoring..."
            val r = RootUtil.exec(BuildPropRunner.restoreCommand(context, "/sdcard/IAN/BuildProp/backup.prop"))
            propStatus = if (r.isSuccess) r.out.firstOrNull() ?: "Restored" else "Error: backup not found"
            if (r.isSuccess) loadProps()
        }
    }

    LaunchedEffect(visible) { if (visible && tab == 1) loadProps() }

    val filteredProps = remember(props, propSearch) {
        if (propSearch.isBlank()) props
        else props.filter {
            !it.isBlank && !it.isComment &&
                (it.key.contains(propSearch, ignoreCase = true) || it.value.contains(propSearch, ignoreCase = true))
        }
    }

    FullScreenTool(visible = visible, onDismiss = onBack, title = SYSTEM_MODDING_TITLE) {
        Column(Modifier.fillMaxSize()) {
            TabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Resolution") })
                Tab(selected = tab == 1, onClick = { tab = 1; loadProps() }, text = { Text("Build.prop") })
                Tab(selected = tab == 2, onClick = { tab = 2; scope.launch(Dispatchers.IO) { settingsOutput = RootUtil.execOrNull("settings list system | head -50") ?: "N/A" } }, text = { Text("Settings") })
            }
            Spacer(Modifier.height(12.dp))
            when (tab) {
                // ── Resolution tab ────────────────────────────────────
                0 -> {
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (loading) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                        } else {
                            Text("Display Resolution", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = widthInput, onValueChange = { widthInput = it }, label = { Text("Width") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                                OutlinedTextField(value = heightInput, onValueChange = { heightInput = it }, label = { Text("Height") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                            }
                            Text("DPI", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            OutlinedTextField(value = dpiInput, onValueChange = { dpiInput = it }, label = { Text("DPI Value") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                            Text("Presets", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                scales.forEach { scale ->
                                    FilterChip(selected = false, onClick = {
                                        val w = (currentWidth.toIntOrNull() ?: 1080).toFloat()
                                        val h = (currentHeight.toIntOrNull() ?: 2400).toFloat()
                                        val d = (currentDpi.toIntOrNull() ?: 420).toFloat()
                                        widthInput = (w * scale).roundToInt().toString()
                                        heightInput = (h * scale).roundToInt().toString()
                                        dpiInput = (d * scale).roundToInt().toString()
                                    }, label = { Text("${scale}x") }, modifier = Modifier.weight(1f))
                                }
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PopupButton("Apply", onClick = { applyRes() }, modifier = Modifier.weight(1f))
                                PopupButton("Reset", onClick = { resetRes() }, color = MaterialTheme.colorScheme.error, modifier = Modifier.weight(1f))
                            }
                            if (status.isNotEmpty()) Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                // ── Build.prop tab ────────────────────────────────────
                1 -> {
                    Column(Modifier.fillMaxSize()) {
                        // Search bar
                        OutlinedTextField(
                            value = propSearch, onValueChange = { propSearch = it },
                            placeholder = { Text("Search properties...") },
                            leadingIcon = { Icon(Icons.Filled.Search, null) },
                            singleLine = true, modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                        Spacer(Modifier.height(8.dp))

                        // Action buttons
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(onClick = {
                                editIndex = -1; editKey = ""; editValue = ""; editIsNew = true; editDialogOpen = true
                            }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp)) {
                                Icon(Icons.Filled.Add, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Add", style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedButton(onClick = { backupProps() }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp)) {
                                Text("Backup", style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedButton(onClick = { restoreProps() }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp)) {
                                Text("Restore", style = MaterialTheme.typography.labelSmall)
                            }
                            Button(onClick = { saveProps() }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp)) {
                                Text("Apply", style = MaterialTheme.typography.labelSmall)
                            }
                        }

                        if (propStatus.isNotEmpty()) {
                            Spacer(Modifier.height(4.dp))
                            Text(propStatus, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }

                        Spacer(Modifier.height(8.dp))

                        // Property list
                        if (propLoading) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                        } else {
                            Text("${filteredProps.size} properties", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(4.dp))
                            LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                itemsIndexed(filteredProps) { index, prop ->
                                    if (prop.isComment) {
                                        Text(prop.raw, style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp))
                                    } else if (!prop.isBlank) {
                                        Surface(
                                            onClick = {
                                                editIndex = props.indexOf(prop)
                                                editKey = prop.key; editValue = prop.value; editIsNew = false
                                                editDialogOpen = true
                                            },
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Column(Modifier.weight(1f)) {
                                                    Text(prop.key, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                                    Text(prop.value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                                }
                                                IconButton(onClick = {
                                                    val idx = props.indexOf(prop)
                                                    props = props.toMutableList().apply { removeAt(idx) }
                                                }, modifier = Modifier.size(28.dp)) {
                                                    Icon(Icons.Filled.Delete, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                // ── Settings tab ──────────────────────────────────────
                2 -> {
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                        Text(settingsOutput, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }

    // ── Edit/Add Property Dialog ──────────────────────────────────────
    if (editDialogOpen) {
        AlertDialog(
            onDismissRequest = { editDialogOpen = false },
            title = { Text(if (editIsNew) "Add Property" else "Edit Property") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = editKey, onValueChange = { editKey = it },
                        label = { Text("Key") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                        enabled = editIsNew)
                    OutlinedTextField(value = editValue, onValueChange = { editValue = it },
                        label = { Text("Value") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (editKey.isNotBlank()) {
                        val newLine = BuildPropRunner.PropLine(editKey, editValue, "$editKey=$editValue")
                        props = if (editIsNew) {
                            props + newLine
                        } else {
                            props.toMutableList().apply { set(editIndex, newLine) }
                        }
                        editDialogOpen = false
                    }
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editDialogOpen = false }) { Text("Cancel") }
            }
        )
    }
}
