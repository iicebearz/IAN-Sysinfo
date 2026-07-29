package com.ian.sysinfo.util.tools

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ian.sysinfo.ui.FullScreenTool
import com.ian.sysinfo.ui.PopupButton
import com.ian.sysinfo.ui.PopupOption
import com.ian.sysinfo.util.RootUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

const val MEMORY_MANAGEMENT_TITLE = "Memory Management"

private const val ZRAM_SIZE = "/sys/block/zram0/disksize"
private const val ZRAM_COMP = "/sys/block/zram0/comp_algorithm"
private const val ZRAM_RESET = "/sys/block/zram0/reset"
private const val ZRAM_DEV = "/dev/block/zram0"
private const val SWAPPINESS = "/proc/sys/vm/swappiness"
private const val DIRTY_RATIO = "/proc/sys/vm/dirty_ratio"

// ponytail: ZRAM resize requires swapoff -> reset -> write -> mkswap -> swapon sequence.
private fun resizeZram(sizeBytes: String) {
    RootUtil.exec("swapoff $ZRAM_DEV")
    RootUtil.writeSysfs(ZRAM_RESET, 1)
    RootUtil.writeSysfs(ZRAM_SIZE, sizeBytes)
    RootUtil.exec("mkswap $ZRAM_DEV")
    RootUtil.exec("swapon $ZRAM_DEV")
}

private val zramSizes = listOf("512M" to "512 MB", "1G" to "1 GB", "2G" to "2 GB", "3G" to "3 GB", "4G" to "4 GB", "6G" to "6 GB", "8G" to "8 GB")

fun memoryManagementTool(deps: ToolDeps): ToolDef = ToolDef(
    icon = Icons.Filled.Memory,
    title = MEMORY_MANAGEMENT_TITLE,
    subtitle = "LMK tweaks, virtual memory, ZRAM, swap",
    popupTitle = MEMORY_MANAGEMENT_TITLE,
    popupOptions = emptyList(),
)

@Composable
fun MemoryManagementPage(visible: Boolean, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(true) }
    var status by remember { mutableStateOf("") }

    var currentZram by remember { mutableStateOf("") }
    var currentCompAlgo by remember { mutableStateOf("") }
    var availCompAlgos by remember { mutableStateOf(listOf<String>()) }
    var swappiness by remember { mutableStateOf("") }
    var dirtyRatio by remember { mutableStateOf("") }

    var pickerActive by remember { mutableStateOf(false) }
    var pickerTitle by remember { mutableStateOf("") }; var pickerOptions by remember { mutableStateOf(listOf<String>()) }
    var pickerAction by remember { mutableStateOf<((String) -> Unit)?>(null) }

    fun readZramSize(): String {
        val bytes = RootUtil.readSysfs(ZRAM_SIZE)?.toLongOrNull() ?: return "N/A"
        return when {
            bytes >= 1_073_741_824 -> "${bytes / 1_073_741_824} GB"
            bytes >= 1_048_576 -> "${bytes / 1_048_576} MB"
            else -> "$bytes B"
        }
    }

    fun readCompAlgo(): String {
        val raw = RootUtil.readSysfs(ZRAM_COMP) ?: return "N/A"
        val match = Regex("\\[([^\\]]+)\\]").find(raw)
        return match?.groupValues?.get(1) ?: raw.split(" ").firstOrNull() ?: "N/A"
    }

    fun readAvailCompAlgos(): List<String> {
        val raw = RootUtil.readSysfs(ZRAM_COMP) ?: return emptyList()
        return raw.replace("[", "").replace("]", "").split(" ").filter { it.isNotBlank() }
    }

    fun reload() {
        scope.launch(Dispatchers.IO) {
            loading = true
            currentZram = readZramSize()
            currentCompAlgo = readCompAlgo()
            availCompAlgos = readAvailCompAlgos()
            swappiness = RootUtil.readSysfs(SWAPPINESS) ?: "N/A"
            dirtyRatio = RootUtil.readSysfs(DIRTY_RATIO) ?: "N/A"
            loading = false
        }
    }

    LaunchedEffect(visible) { if (visible) reload() }

    fun pickSize() {
        pickerTitle = "ZRAM Size"; pickerOptions = zramSizes.map { it.second }
        pickerAction = { s ->
            val size = zramSizes.find { it.second == s }?.first
            if (size != null) { scope.launch(Dispatchers.IO) { resizeZram(size); status = "ZRAM resized to $s"; reload() }; pickerActive = false }
        }
        pickerActive = true
    }

    fun pickCompAlgo() {
        pickerTitle = "Compression Algorithm"; pickerOptions = availCompAlgos
        pickerAction = { algo ->
            scope.launch(Dispatchers.IO) { resizeZram(RootUtil.readSysfs(ZRAM_SIZE) ?: "1G"); status = "Algo set to $algo"; reload() }; pickerActive = false
        }
        pickerActive = true
    }

    FullScreenTool(visible = visible, onDismiss = { if (pickerActive) pickerActive = false else onBack() }, title = if (pickerActive) pickerTitle else MEMORY_MANAGEMENT_TITLE) {
        if (pickerActive) {
            Column(Modifier.fillMaxSize()) {
                Text("Select ${pickerTitle.lowercase()}:", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (pickerOptions.isEmpty()) {
                        Text("No options available", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        pickerOptions.forEach { opt -> PopupOption(title = opt) { pickerAction?.invoke(opt) } }
                    }
                }
                PopupButton("Cancel") { pickerActive = false }
            }
        } else if (loading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("ZRAM", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        ClickableInfoRow("Size", currentZram) { pickSize() }
                        ClickableInfoRow("Compression", currentCompAlgo) { pickCompAlgo() }
                    }
                }
                Spacer(Modifier.height(4.dp))
                PopupButton("Resize ZRAM + Change Compressor", color = MaterialTheme.colorScheme.tertiary, onClick = { pickSize() })

                Spacer(Modifier.height(8.dp))
                Text("Virtual Memory", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Swappiness", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(swappiness, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        }
                        Slider(value = (swappiness.toIntOrNull() ?: 60).toFloat().coerceIn(0f, 200f), onValueChange = { swappiness = it.toInt().toString() }, valueRange = 0f..200f, steps = 199, modifier = Modifier.fillMaxWidth())
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PopupButton("Set Swappiness", onClick = { scope.launch(Dispatchers.IO) { RootUtil.writeSysfs(SWAPPINESS, swappiness); status = "Swappiness set to $swappiness" } }, modifier = Modifier.weight(1f))
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Dirty Ratio", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(dirtyRatio, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                if (status.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
                PopupButton("Close", onClick = onBack)
            }
        }
    }
}

@Composable
private fun ClickableInfoRow(label: String, value: String, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
        }
    }
}
