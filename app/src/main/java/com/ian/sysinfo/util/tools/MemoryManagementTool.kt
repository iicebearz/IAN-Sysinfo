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
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ian.sysinfo.ui.FullScreenTool
import com.ian.sysinfo.ui.PopupButton
import com.ian.sysinfo.util.components.PickerScreen
import com.ian.sysinfo.util.components.RowDivider
import com.ian.sysinfo.util.components.SectionHeader
import com.ian.sysinfo.util.components.SettingsCard
import com.ian.sysinfo.util.components.StatRow
import com.ian.sysinfo.util.RootUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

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
    subtitle = "ZRAM, swap, LMK & virtual memory tuning",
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
    var pickerTitle by remember { mutableStateOf("") }
    var pickerOptions by remember { mutableStateOf(listOf<String>()) }
    var pickerSelected by remember { mutableStateOf("") }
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
        pickerTitle = "ZRAM Size"
        pickerOptions = zramSizes.map { it.second }
        pickerSelected = currentZram
        pickerAction = { s ->
            val size = zramSizes.find { it.second == s }?.first
            if (size != null) {
                scope.launch(Dispatchers.IO) { resizeZram(size); status = "ZRAM resized to $s"; reload() }
                pickerActive = false
            }
        }
        pickerActive = true
    }

    fun pickCompAlgo() {
        pickerTitle = "Compression Algorithm"
        pickerOptions = availCompAlgos
        pickerSelected = currentCompAlgo
        pickerAction = { algo ->
            scope.launch(Dispatchers.IO) { resizeZram(RootUtil.readSysfs(ZRAM_SIZE) ?: "1G"); status = "Algo set to $algo"; reload() }
            pickerActive = false
        }
        pickerActive = true
    }

    FullScreenTool(visible = visible, onDismiss = { if (pickerActive) pickerActive = false else onBack() }, title = if (pickerActive) pickerTitle else MEMORY_MANAGEMENT_TITLE) {
        if (pickerActive) {
            PickerScreen(
                title = pickerTitle,
                options = pickerOptions,
                selected = pickerSelected,
                onSelect = { pickerAction?.invoke(it) },
                onCancel = { pickerActive = false },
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
                    .padding(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                SectionHeader(icon = Icons.Filled.Storage, title = "ZRAM", subtitle = "Compressed swap in RAM")

                SettingsCard {
                    StatRow(
                        label = "Size",
                        value = currentZram,
                        icon = Icons.Filled.Memory,
                        onClick = { pickSize() },
                    )
                    RowDivider()
                    StatRow(
                        label = "Compression",
                        value = currentCompAlgo,
                        icon = Icons.Filled.Compress,
                        onClick = { pickCompAlgo() },
                    )
                }

                PopupButton(
                    "Resize ZRAM + Change Compressor",
                    color = MaterialTheme.colorScheme.tertiary,
                    onClick = { pickSize() },
                )

                SectionHeader(icon = Icons.Filled.Speed, title = "Virtual Memory", subtitle = "Kernel VM tuning")

                SettingsCard {
                    SliderSetting(
                        label = "Swappiness",
                        description = "How aggressively the kernel swaps memory to disk/ZRAM. Lower = keep more in RAM.",
                        value = swappiness,
                        range = 0f..200f,
                        onValueChange = { swappiness = it },
                        onApply = {
                            scope.launch(Dispatchers.IO) {
                                RootUtil.writeSysfs(SWAPPINESS, swappiness)
                                status = "Swappiness set to $swappiness"
                            }
                        },
                    )
                    RowDivider()
                    SliderSetting(
                        label = "Dirty Ratio",
                        description = "Max % of RAM that can hold unwritten data before it's forced to disk.",
                        value = dirtyRatio,
                        range = 0f..100f,
                        onValueChange = { dirtyRatio = it },
                        onApply = {
                            scope.launch(Dispatchers.IO) {
                                RootUtil.writeSysfs(DIRTY_RATIO, dirtyRatio)
                                status = "Dirty ratio set to $dirtyRatio"
                            }
                        },
                    )
                }

                AnimatedVisibility(visible = status.isNotEmpty(), enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
                OutlinedButton(
                    onClick = onBack,
                    modifier = Modifier.fillMaxWidth().height(44.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant)
                ) {
                    Text("Close", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun SliderSetting(
    label: String,
    description: String,
    value: String,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (String) -> Unit,
    onApply: () -> Unit,
) {
    var appliedValue by remember(label) { mutableStateOf(value) }
    val isDirty = value != appliedValue

    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
            Column {
                Text(
                    label.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium,
                )
                Text(description, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
            }
            Text(
                value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        Spacer(Modifier.height(10.dp))

        Slider(
            value = (value.toIntOrNull() ?: range.start.toInt()).toFloat().coerceIn(range.start, range.endInclusive),
            onValueChange = { onValueChange(it.roundToInt().toString()) },
            valueRange = range,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(2.dp))

        AnimatedVisibility(visible = isDirty, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(
                    onClick = { onApply(); appliedValue = value },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Apply", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
