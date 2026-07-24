package com.ian.sysinfo.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.DeviceThermostat
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import com.ian.sysinfo.ui.ShimmerLayout
import com.ian.sysinfo.util.RootUtil
import com.ian.sysinfo.util.SystemInfo
import com.ian.sysinfo.util.ThermalZone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun DashboardScreen() {
    var sys by remember { mutableStateOf<SystemInfo?>(null) }
    var loading by remember { mutableStateOf(true) }
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        RootUtil.init()
        sys = withContext(Dispatchers.IO) { SystemInfo(context) }
        loading = false
    }

    if (loading) ShimmerLayout("dashboard")
    else sys?.let { DashboardBento(it) }
}

// ── Bento Dashboard (minimalist) ───────────────────────────────

@Composable
private fun DashboardBento(sys: SystemInfo) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "overview") {
            Section("Overview", icon = Icons.Filled.Info) {
                NeofetchOverviewCard(sys)
            }
        }

        item(key = "memory") {
            Section("Memory") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    DonutBentoCard("RAM", sys.ramPct, sys.ramUsed, sys.ramTotal, Modifier.weight(1f))
                    DonutBentoCard("Storage", sys.storagePct, sys.storageUsed, sys.storageTotal, Modifier.weight(1f))
                }
            }
        }

        item(key = "battery") {
            Section("Battery", icon = Icons.Filled.BatteryFull) {
                BentoCard(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val batteryColor = when {
                            sys.batteryLevel > 60 -> MaterialTheme.colorScheme.primary
                            sys.batteryLevel > 20 -> MaterialTheme.colorScheme.tertiary
                            else -> MaterialTheme.colorScheme.error
                        }
                        Box(contentAlignment = Alignment.Center) {
                            DonutRing(progress = sys.batteryLevel / 100f, size = 64.dp, stroke = 6.dp, color = batteryColor)
                            Text(
                                "${sys.batteryLevel}%",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = batteryColor
                            )
                        }
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                                MiniStat("Status", sys.batteryStatus)
                                MiniStat("Health", sys.batteryHealth)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                                MiniStat("Temp", "${sys.batteryTemp}°C")
                                MiniStat("Volt", "${sys.batteryVoltage}mV")
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                                MiniStat("Plugged", sys.batteryPlugged)
                                MiniStat("Current", sys.batteryCurrentNow)
                            }
                        }
                    }
                }
            }
        }

        item(key = "thermal") {
            Section("Thermal", icon = Icons.Filled.DeviceThermostat) {
                ThermalCard(sys)
            }
        }

        item(key = "cpu-gpu") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Section("CPU", icon = Icons.Filled.Memory, modifier = Modifier.weight(1f)) {
                    ChipInfoCard(
                        title = "${sys.cpuCores} Cores",
                        tags = listOf(sys.cpuArch, sys.cpuGov),
                        footnote = sys.cpuFreqMax
                    )
                }
                Section("GPU", icon = Icons.Filled.Speed, modifier = Modifier.weight(1f)) {
                    ChipInfoCard(
                        title = sys.gpuModel,
                        titleMaxLines = 2,
                        tags = listOfNotNull(
                            sys.gpuFreq.takeIf { it != "N/A" },
                            "Usage ${sys.gpuUsage}"
                        )
                    )
                }
            }
        }
    }
}

// ── Neofetch-style overview ─────────────────────────────────────

private const val PREFS_NAME = "ian_dashboard_prefs"
private const val KEY_AVATAR_URI = "avatar_uri"

private fun loadSavedAvatarUri(context: Context): Uri? =
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .getString(KEY_AVATAR_URI, null)?.let { Uri.parse(it) }

private fun saveAvatarUri(context: Context, uri: Uri?) {
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
        if (uri == null) remove(KEY_AVATAR_URI) else putString(KEY_AVATAR_URI, uri.toString())
    }
}

// Simple original ASCII placeholder — swapped for a real photo once the user picks one.
private val DefaultAsciiArt = """
     .-----.
    /  o o  \
   |    ^    |
   |  '---'  |
    \_______/
    /|     |\
   ' |     | '
     '-----'
""".trimIndent()

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NeofetchOverviewCard(sys: SystemInfo) {
    val context = LocalContext.current
    var avatarUri by remember { mutableStateOf(loadSavedAvatarUri(context)) }
    var avatarBitmap by remember { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(avatarUri) {
        avatarBitmap = avatarUri?.let { uri ->
            withContext(Dispatchers.IO) {
                try {
                    // ponytail: downsample to 200px — avatar renders in 100dp circle, no need for full-res.
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        val options = BitmapFactory.Options().apply {
                            inJustDecodeBounds = true
                        }
                        BitmapFactory.decodeStream(input, null, options)
                        input.close()

                        options.inSampleSize = calculateInSampleSize(options, 200, 200)
                        options.inJustDecodeBounds = false

                        context.contentResolver.openInputStream(uri)?.use { input2 ->
                            BitmapFactory.decodeStream(input2, null, options)?.asImageBitmap()
                        }
                    }
                } catch (_: Exception) {
                    null
                }
            }
        }
    }

    val pickImage = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
                // Some picker URIs don't support persistable grants — safe to ignore,
                // the bitmap just won't survive a fresh process restart.
            }
            saveAvatarUri(context, uri)
            avatarUri = uri
        }
    }

    BentoCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
                    .combinedClickable(
                        onClick = {
                            pickImage.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onLongClick = {
                            saveAvatarUri(context, null)
                            avatarUri = null
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                val bitmap = avatarBitmap
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = "Custom avatar",
                        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp)),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Text(
                        DefaultAsciiArt,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 6.5.sp,
                        lineHeight = 7.5.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    sys.model,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Spacer(Modifier.height(6.dp))
                NeofetchLine("OS", "Android ${sys.androidVersion}")
                NeofetchLine("Kernel", sys.kernel)
                NeofetchLine("Chipset", sys.socVendor)
                NeofetchLine("Uptime", sys.uptime)
                NeofetchLine("Deep Sleep", sys.deepSleepTime)
                NeofetchLine("Root", RootUtil.rootStatus)
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            "Tap avatar to change · long-press to reset",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
        )
    }
}

@Composable
private fun NeofetchLine(label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.width(84.dp)
        )
        Text(
            value,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

// ── Bento parts (flat / minimal) ────────────────────────────────

@Composable
private fun Section(
    label: String? = null,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier) {
        if (label != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(start = 2.dp, bottom = 8.dp)
            ) {
                if (icon != null) {
                    Icon(
                        icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium
                )
            }
        }
        content()
    }
}

// Flat card: thin outline instead of tonal/shadow elevation — quieter, more minimal.
@Composable
private fun BentoCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(
            1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)
        )
    ) { Column(Modifier.padding(16.dp), content = content) }
}

@Composable
private fun DonutBentoCard(label: String, pct: Float, used: String, total: String, modifier: Modifier = Modifier) {
    BentoCard(modifier) {
        Box(contentAlignment = Alignment.Center) {
            DonutRing(pct, 56.dp, 6.dp)
            Text(
                "${(pct * 100).toInt()}%",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(used, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Text("of $total", style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(2.dp))
        Text(label, style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun DonutRing(progress: Float, size: Dp, stroke: Dp, color: Color = MaterialTheme.colorScheme.primary) {
    val animatedProgress = remember { Animatable(0f) }
    LaunchedEffect(progress) { animatedProgress.animateTo(progress, tween(900, easing = FastOutSlowInEasing)) }
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val r = (size.toPx() - stroke.toPx()) / 2f
            drawCircle(color.copy(alpha = 0.10f), radius = r,
                style = Stroke(stroke.toPx(), cap = StrokeCap.Round))
            drawArc(color, -90f, 360f * animatedProgress.value.coerceIn(0f, 1f), false,
                style = Stroke(stroke.toPx(), cap = StrokeCap.Round))
        }
    }
}

@Composable
private fun ChipInfoCard(
    title: String,
    titleMaxLines: Int = 1,
    tags: List<String>,
    footnote: String? = null
) {
    BentoCard(Modifier.fillMaxWidth()) {
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = titleMaxLines)
        if (tags.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                tags.forEach { Tag(it) }
            }
        }
        if (footnote != null) {
            Spacer(Modifier.height(6.dp))
            Text(footnote, style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun MiniStat(label: String, value: String) {
    Column {
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Tag(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontWeight = FontWeight.Medium,
        maxLines = 1
    )
}

// ── Thermal ──────────────────────────────────────────────────

@Composable
private fun ThermalCard(sys: SystemInfo) {
    var expanded by remember { mutableStateOf(false) }

    val allReadings = remember(sys) {
        (sys.thermalZones + ThermalZone("Battery", sys.batteryTemp.toFloatOrNull() ?: 0f))
            .sortedByDescending { it.celsius }
    }
    val peak = allReadings.firstOrNull()
    val previewCount = 2
    val collapsedExtra = allReadings.drop(1).take(previewCount)
    val remainingCount = (allReadings.size - 1 - collapsedExtra.size).coerceAtLeast(0)

    val chevronRotation by animateFloatAsState(if (expanded) 180f else 0f, label = "chevronRotation")

    BentoCard(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickableSimple { expanded = !expanded },
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (peak != null) {
                val peakColor = thermalColor(peak.celsius)
                Column(Modifier.weight(1f)) {
                    Text(
                        "${peak.celsius.toInt()}°C",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = peakColor
                    )
                    Text(
                        "Peak · ${peak.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Text(
                    "No thermal zones detected",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
            }
            if (allReadings.size > 1) {
                Icon(
                    Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp).rotate(chevronRotation)
                )
            }
        }

        androidx.compose.animation.AnimatedVisibility(visible = !expanded && collapsedExtra.isNotEmpty()) {
            Column {
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    collapsedExtra.forEach { zone ->
                        Text(
                            "${zone.label} ${zone.celsius.toInt()}°",
                            style = MaterialTheme.typography.labelSmall,
                            color = thermalColor(zone.celsius),
                            fontWeight = FontWeight.Medium
                        )
                    }
                    if (remainingCount > 0) {
                        Text(
                            "+$remainingCount more",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        androidx.compose.animation.AnimatedVisibility(
            visible = expanded,
            enter = androidx.compose.animation.expandVertically(tween(200)) + androidx.compose.animation.fadeIn(tween(200)),
            exit = androidx.compose.animation.shrinkVertically(tween(200)) + androidx.compose.animation.fadeOut(tween(150))
        ) {
            Column {
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                Spacer(Modifier.height(2.dp))
                allReadings.forEachIndexed { index, zone ->
                    ThermalRow(zone.label, zone.celsius, isLast = index == allReadings.lastIndex)
                }
            }
        }
    }
}

@Composable
private fun ThermalRow(label: String, celsius: Float, isLast: Boolean = false) {
    val color = thermalColor(celsius)
    Column {
        Row(
            Modifier.fillMaxWidth().padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("${celsius.toInt()}°C", style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold, color = color)
        }
        if (!isLast) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
        }
    }
}

@Composable
private fun thermalColor(celsius: Float): Color = when {
    celsius >= 65f -> MaterialTheme.colorScheme.error
    celsius >= 50f -> MaterialTheme.colorScheme.tertiary
    else -> MaterialTheme.colorScheme.primary
}

// Small helper so the thermal header click target doesn't show a ripple (matches ToolsScreen style).
@Composable
private fun Modifier.combinedClickableSimple(onClick: () -> Unit): Modifier {
    val interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    return this.clickable(
        interactionSource = interactionSource,
        indication = null,
        onClick = onClick
    )
}

// ponytail: compute largest inSampleSize power of 2 that keeps both dimensions >= requested.
private fun calculateInSampleSize(options: BitmapFactory.Options, reqWidth: Int, reqHeight: Int): Int {
    val (height, width) = options.outHeight to options.outWidth
    var inSampleSize = 1
    if (height > reqHeight || width > reqWidth) {
        val halfHeight = height / 2
        val halfWidth = width / 2
        while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
            inSampleSize *= 2
        }
    }
    return inSampleSize
}
