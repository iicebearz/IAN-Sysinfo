# Dashboard Redesign Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Replace the current dashboard with a premium glassmorphism Bento Grid layout using new theme colors and reusable components.

**Architecture:** UI restyle only — no architecture changes. Rewrite Theme.kt, DashboardComponents.kt, DashboardScreen.kt, and create 7 new card files. Delete 5 old section files.

**Tech Stack:** Kotlin, Jetpack Compose, Material3, Coroutines

## Global Constraints

- Min SDK 29, Target SDK 34
- Kotlin 2.0.21, Compose BOM 2024.10.01
- No new dependencies
- Dark mode only
- Bottom navigation unchanged (icon-only, no text)
- No ViewModel/Hilt/StateFlow refactor

---

## File Structure

### Files to Modify
- `ui/Theme.kt` — new color scheme
- `ui/SharedComponents.kt` — remove old shimmer/dashboard components
- `ui/screens/dashboard/DashboardComponents.kt` — new reusable composables
- `ui/screens/dashboard/DashboardModels.kt` — update SectionSpan if needed
- `ui/screens/dashboard/DashboardScreen.kt` — new bento layout
- `ui/screens/dashboard/DashboardRegistry.kt` — new section definitions

### Files to Delete
- `ui/screens/dashboard/OverviewSection.kt`
- `ui/screens/dashboard/MemorySection.kt`
- `ui/screens/dashboard/BatterySection.kt`
- `ui/screens/dashboard/ThermalSection.kt`
- `ui/screens/dashboard/CpuGpuSection.kt`

### Files to Create
- `ui/screens/dashboard/OverviewCard.kt`
- `ui/screens/dashboard/MemoryCard.kt`
- `ui/screens/dashboard/StorageCard.kt`
- `ui/screens/dashboard/BatteryCard.kt`
- `ui/screens/dashboard/CpuCard.kt`
- `ui/screens/dashboard/GpuCard.kt`
- `ui/screens/dashboard/ThermalCard.kt`

---

### Task 1: Update Theme Colors

**Files:**
- Modify: `ui/Theme.kt`

**Interfaces:**
- Consumes: None
- Produces: `IanTheme` composable with new color scheme

- [ ] **Step 1: Update color scheme**

```kotlin
package com.ian.sysinfo.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.ian.sysinfo.R

private val Ubuntu = FontFamily(
    Font(R.font.ubuntu_regular, FontWeight.Normal),
    Font(R.font.ubuntu_medium, FontWeight.Medium),
    Font(R.font.ubuntu_bold, FontWeight.Bold),
)

private val Dark = darkColorScheme(
    primary = Color(0xFF39D353),
    onPrimary = Color(0xFF0B0F16),
    secondary = Color(0xFF9AA4AF),
    tertiary = Color(0xFFFFB547),
    error = Color(0xFFFF5A5A),
    background = Color(0xFF0B0F16),
    surface = Color(0xFF1D232D),
    onBackground = Color(0xFFFFFFFF),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF161B22),
    onSurfaceVariant = Color(0xFF9AA4AF),
    outline = Color(0xFF2A2F38),
)

@Composable
fun IanTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = Dark,
        typography = MaterialTheme.typography.copy(
            displayLarge = MaterialTheme.typography.displayLarge.copy(fontFamily = Ubuntu),
            displayMedium = MaterialTheme.typography.displayMedium.copy(fontFamily = Ubuntu),
            displaySmall = MaterialTheme.typography.displaySmall.copy(fontFamily = Ubuntu),
            headlineLarge = MaterialTheme.typography.headlineLarge.copy(fontFamily = Ubuntu),
            headlineMedium = MaterialTheme.typography.headlineMedium.copy(fontFamily = Ubuntu),
            headlineSmall = MaterialTheme.typography.headlineSmall.copy(fontFamily = Ubuntu),
            titleLarge = MaterialTheme.typography.titleLarge.copy(fontFamily = Ubuntu),
            titleMedium = MaterialTheme.typography.titleMedium.copy(fontFamily = Ubuntu),
            titleSmall = MaterialTheme.typography.titleSmall.copy(fontFamily = Ubuntu),
            bodyLarge = MaterialTheme.typography.bodyLarge.copy(fontFamily = Ubuntu),
            bodyMedium = MaterialTheme.typography.bodyMedium.copy(fontFamily = Ubuntu),
            bodySmall = MaterialTheme.typography.bodySmall.copy(fontFamily = Ubuntu),
            labelLarge = MaterialTheme.typography.labelLarge.copy(fontFamily = Ubuntu),
            labelMedium = MaterialTheme.typography.labelMedium.copy(fontFamily = Ubuntu),
            labelSmall = MaterialTheme.typography.labelSmall.copy(fontFamily = Ubuntu),
        ),
        content = content
    )
}
```

- [ ] **Step 2: Verify build compiles**

Run: `./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

---

### Task 2: Create Reusable Dashboard Components

**Files:**
- Modify: `ui/screens/dashboard/DashboardComponents.kt`

**Interfaces:**
- Consumes: MaterialTheme colors
- Produces: `DashboardCard`, `CircularUsage`, `UsageBar`, `InfoRow`, `MiniGraph`, `StatItem`, `SectionTitle`

- [ ] **Step 1: Write DashboardCard composable**

```kotlin
package com.ian.sysinfo.ui.screens.dashboard

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun DashboardCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (isPressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMedium),
        label = "cardScale"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(
                if (onClick != null) Modifier.clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                ) else Modifier
            ),
        shape = RoundedCornerShape(24.dp),
        color = Color(0xFF161B22),
        border = BorderStroke(1.dp, Color(0xFF2A2F38)),
        shadowElevation = if (isPressed) 0.dp else 8.dp
    ) {
        Column(Modifier.padding(18.dp), content = content)
    }
}

@Composable
fun SectionTitle(
    title: String,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.padding(bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (icon != null) {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
```

- [ ] **Step 2: Write CircularUsage composable**

```kotlin
@Composable
fun CircularUsage(
    percentage: Float,
    label: String,
    used: String,
    total: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary
) {
    val animatedPercentage = remember { Animatable(0f) }
    LaunchedEffect(percentage) {
        animatedPercentage.animateTo(
            targetValue = percentage,
            animationSpec = tween(900, easing = FastOutSlowInEasing)
        )
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(80.dp)
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val strokeWidth = 8.dp.toPx()
                val radius = (size.minDimension - strokeWidth) / 2
                val startAngle = -90f
                val sweepAngle = 360f * animatedPercentage.value

                // Background circle
                drawCircle(
                    color = color.copy(alpha = 0.15f),
                    radius = radius,
                    style = Stroke(strokeWidth, cap = StrokeCap.Round)
                )

                // Progress arc
                drawArc(
                    color = color,
                    startAngle = startAngle,
                    sweepAngle = sweepAngle,
                    useCenter = false,
                    style = Stroke(strokeWidth, cap = StrokeCap.Round)
                )
            }
            Text(
                "${(animatedPercentage.value * 100).toInt()}%",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = color
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            used,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            "of $total",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
```

- [ ] **Step 3: Write UsageBar composable**

```kotlin
@Composable
fun UsageBar(
    percentage: Float,
    used: String,
    total: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary
) {
    val animatedPercentage = remember { Animatable(0f) }
    LaunchedEffect(percentage) {
        animatedPercentage.animateTo(
            targetValue = percentage,
            animationSpec = tween(900, easing = FastOutSlowInEasing)
        )
    }

    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                used,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                "${(percentage * 100).toInt()}%",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = color
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            total,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(color.copy(alpha = 0.15f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fraction = animatedPercentage.value.coerceIn(0f, 1f))
                    .clip(RoundedCornerShape(4.dp))
                    .background(color)
            )
        }
    }
}
```

- [ ] **Step 4: Write InfoRow composable**

```kotlin
@Composable
fun InfoRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    labelColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = labelColor
        )
        Text(
            value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = valueColor
        )
    }
}
```

- [ ] **Step 5: Write StatItem composable**

```kotlin
@Composable
fun StatItem(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.height(4.dp))
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
```

- [ ] **Step 6: Write MiniGraph composable**

```kotlin
@Composable
fun MiniGraph(
    values: List<Float>,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    maxHeight: Float = 40f
) {
    val animatedValues = values.mapIndexed { index, value ->
        val animatedValue = remember { Animatable(0f) }
        LaunchedEffect(value) {
            animatedValue.animateTo(
                targetValue = value,
                animationSpec = tween(
                    durationMillis = 300,
                    delayMillis = index * 50,
                    easing = FastOutSlowInEasing
                )
            )
        }
        animatedValue.value
    }

    Canvas(modifier = modifier.height(maxHeight.dp)) {
        if (animatedValues.size < 2) return@Canvas

        val width = size.width
        val height = size.height
        val stepX = width / (animatedValues.size - 1)
        val maxValue = animatedValues.maxOrNull()?.coerceAtLeast(1f) ?: 1f

        val path = Path()
        animatedValues.forEachIndexed { index, value ->
            val x = index * stepX
            val y = height - (value / maxValue * height)

            if (index == 0) {
                path.moveTo(x, y)
            } else {
                path.lineTo(x, y)
            }
        }

        drawPath(
            path = path,
            color = color,
            style = Stroke(
                width = 2.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}
```

- [ ] **Step 7: Verify build compiles**

Run: `./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

---

### Task 3: Create OverviewCard

**Files:**
- Create: `ui/screens/dashboard/OverviewCard.kt`

**Interfaces:**
- Consumes: `SystemInfo`, `RootUtil.rootStatus`
- Produces: `overviewCard()` function returning `DashboardSectionDef`

- [ ] **Step 1: Write OverviewCard composable**

```kotlin
package com.ian.sysinfo.ui.screens.dashboard

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ian.sysinfo.util.RootUtil
import com.ian.sysinfo.util.SystemInfo

fun overviewCard(sys: SystemInfo): DashboardSectionDef = DashboardSectionDef(
    key = "overview",
    label = "Overview",
    icon = Icons.Filled.Info,
    span = SectionSpan.Full
) {
    OverviewContent(sys)
}

@Composable
private fun OverviewContent(sys: SystemInfo) {
    DashboardCard(onClick = { /* Navigate to detailed view */ }) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Large device icon
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .background(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                        MaterialTheme.shapes.medium
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.Android,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(48.dp)
                )
            }

            // System info
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    sys.model,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                InfoRow("Android", sys.androidVersion)
                InfoRow("API", "Level ${sys.androidVersion.split("(").last().removeSuffix(")")}")
                InfoRow("Device", sys.device)
                InfoRow("Kernel", sys.kernel.take(20) + if (sys.kernel.length > 20) "..." else "")
                InfoRow("Uptime", sys.uptime)
                InfoRow("Deep Sleep", sys.deepSleepTime)
                InfoRow("Root", RootUtil.rootStatus)
            }
        }
    }
}
```

- [ ] **Step 2: Verify build compiles**

Run: `./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

---

### Task 4: Create MemoryCard

**Files:**
- Create: `ui/screens/dashboard/MemoryCard.kt`

**Interfaces:**
- Consumes: `SystemInfo`
- Produces: `memoryCard()` function returning `DashboardSectionDef`

- [ ] **Step 1: Write MemoryCard composable**

```kotlin
package com.ian.sysinfo.ui.screens.dashboard

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ian.sysinfo.util.SystemInfo

fun memoryCard(sys: SystemInfo): DashboardSectionDef = DashboardSectionDef(
    key = "memory",
    label = "Memory",
    icon = Icons.Filled.Memory,
    span = SectionSpan.Half
) {
    MemoryContent(sys)
}

@Composable
private fun MemoryContent(sys: SystemInfo) {
    var selectedTab by remember { mutableIntStateOf(0) }

    DashboardCard {
        SectionTitle("Memory")

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            CircularUsage(
                percentage = sys.ramPct,
                label = "RAM",
                used = sys.ramUsed,
                total = sys.ramTotal,
                color = MaterialTheme.colorScheme.primary
            )
            CircularUsage(
                percentage = sys.storagePct,
                label = "Internal",
                used = sys.storageUsed,
                total = sys.storageTotal,
                color = MaterialTheme.colorScheme.tertiary
            )
        }

        Spacer(Modifier.height(12.dp))

        // Segmented indicator
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            FilterChip(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                label = { Text("RAM") },
                modifier = Modifier.padding(end = 8.dp)
            )
            FilterChip(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                label = { Text("Internal") }
            )
        }
    }
}
```

- [ ] **Step 2: Verify build compiles**

Run: `./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

---

### Task 5: Create StorageCard

**Files:**
- Create: `ui/screens/dashboard/StorageCard.kt`

**Interfaces:**
- Consumes: `SystemInfo`
- Produces: `storageCard()` function returning `DashboardSectionDef`

- [ ] **Step 1: Write StorageCard composable**

```kotlin
package com.ian.sysinfo.ui.screens.dashboard

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ian.sysinfo.util.SystemInfo

fun storageCard(sys: SystemInfo): DashboardSectionDef = DashboardSectionDef(
    key = "storage",
    label = "Storage",
    icon = Icons.Filled.Storage,
    span = SectionSpan.Half
) {
    StorageContent(sys)
}

@Composable
private fun StorageContent(sys: SystemInfo) {
    DashboardCard {
        SectionTitle("Storage")

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                Icons.Filled.Storage,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
            UsageBar(
                percentage = sys.storagePct,
                used = sys.storageUsed,
                total = sys.storageTotal,
                modifier = Modifier.weight(1f),
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
```

- [ ] **Step 2: Verify build compiles**

Run: `./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

---

### Task 6: Create BatteryCard

**Files:**
- Create: `ui/screens/dashboard/BatteryCard.kt`

**Interfaces:**
- Consumes: `SystemInfo`
- Produces: `batteryCard()` function returning `DashboardSectionDef`

- [ ] **Step 1: Write BatteryCard composable**

```kotlin
package com.ian.sysinfo.ui.screens.dashboard

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Power
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.VoltageKey
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ian.sysinfo.util.SystemInfo

fun batteryCard(sys: SystemInfo): DashboardSectionDef = DashboardSectionDef(
    key = "battery",
    label = "Battery",
    icon = Icons.Filled.BatteryFull,
    span = SectionSpan.Full
) {
    BatteryContent(sys)
}

@Composable
private fun BatteryContent(sys: SystemInfo) {
    val batteryColor = when {
        sys.batteryLevel > 60 -> MaterialTheme.colorScheme.primary
        sys.batteryLevel > 20 -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.error
    }

    DashboardCard {
        SectionTitle("Battery")

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Large circular progress
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(120.dp)
            ) {
                val animatedPercentage = remember { Animatable(0f) }
                LaunchedEffect(sys.batteryLevel) {
                    animatedPercentage.animateTo(
                        targetValue = sys.batteryLevel / 100f,
                        animationSpec = tween(900, easing = FastOutSlowInEasing)
                    )
                }

                Canvas(Modifier.fillMaxSize()) {
                    val strokeWidth = 12.dp.toPx()
                    val radius = (size.minDimension - strokeWidth) / 2
                    val startAngle = -90f
                    val sweepAngle = 360f * animatedPercentage.value

                    drawCircle(
                        color = batteryColor.copy(alpha = 0.15f),
                        radius = radius,
                        style = Stroke(strokeWidth, cap = StrokeCap.Round)
                    )

                    drawArc(
                        color = batteryColor,
                        startAngle = startAngle,
                        sweepAngle = sweepAngle,
                        useCenter = false,
                        style = Stroke(strokeWidth, cap = StrokeCap.Round)
                    )
                }
                Text(
                    "${sys.batteryLevel}%",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = batteryColor
                )
            }

            // Status and Health
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InfoRow("Status", sys.batteryStatus)
                InfoRow("Health", sys.batteryHealth)
            }
        }

        Spacer(Modifier.height(16.dp))

        // Bottom grid
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            StatItem(
                icon = Icons.Filled.Thermostat,
                label = "Temp",
                value = "${sys.batteryTemp}°C"
            )
            StatItem(
                icon = Icons.Filled.VoltageKey,
                label = "Voltage",
                value = "${sys.batteryVoltage}mV"
            )
            StatItem(
                icon = Icons.Filled.Power,
                label = "Plugged",
                value = sys.batteryPlugged
            )
            StatItem(
                icon = Icons.Filled.Bolt,
                label = "Current",
                value = sys.batteryCurrentNow
            )
        }
    }
}
```

- [ ] **Step 2: Verify build compiles**

Run: `./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

---

### Task 7: Create CpuCard

**Files:**
- Create: `ui/screens/dashboard/CpuCard.kt`

**Interfaces:**
- Consumes: `SystemInfo`
- Produces: `cpuCard()` function returning `DashboardSectionDef`

- [ ] **Step 1: Write CpuCard composable**

```kotlin
package com.ian.sysinfo.ui.screens.dashboard

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ian.sysinfo.util.SystemInfo

fun cpuCard(sys: SystemInfo): DashboardSectionDef = DashboardSectionDef(
    key = "cpu",
    label = "CPU",
    icon = Icons.Filled.Memory,
    span = SectionSpan.Half
) {
    CpuContent(sys)
}

@Composable
private fun CpuContent(sys: SystemInfo) {
    DashboardCard {
        SectionTitle("CPU")

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                Icons.Filled.Memory,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    sys.cpuArch,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    sys.cpuFreqMax,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // Usage bar placeholder (would need real-time data)
        UsageBar(
            percentage = 0.5f, // Placeholder
            used = "${sys.cpuCores} Cores",
            total = sys.cpuGov,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(Modifier.height(12.dp))

        // Core mini cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            repeat(minOf(sys.cpuCores, 4)) { core ->
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp)),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "C$core",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        MiniGraph(
                            values = listOf(0.3f, 0.5f, 0.4f, 0.6f, 0.5f), // Placeholder
                            color = MaterialTheme.colorScheme.primary,
                            maxHeight = 20f
                        )
                        Text(
                            "${(0.5f * 100).toInt()}%", // Placeholder
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}
```

- [ ] **Step 2: Verify build compiles**

Run: `./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

---

### Task 8: Create GpuCard

**Files:**
- Create: `ui/screens/dashboard/GpuCard.kt`

**Interfaces:**
- Consumes: `SystemInfo`
- Produces: `gpuCard()` function returning `DashboardSectionDef`

- [ ] **Step 1: Write GpuCard composable**

```kotlin
package com.ian.sysinfo.ui.screens.dashboard

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ian.sysinfo.util.SystemInfo

fun gpuCard(sys: SystemInfo): DashboardSectionDef = DashboardSectionDef(
    key = "gpu",
    label = "GPU",
    icon = Icons.Filled.Speed,
    span = SectionSpan.Half
) {
    GpuContent(sys)
}

@Composable
private fun GpuContent(sys: SystemInfo) {
    DashboardCard {
        SectionTitle("GPU")

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                Icons.Filled.Speed,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    sys.gpuModel,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            InfoRow("Usage", sys.gpuUsage)
            InfoRow("Clock", sys.gpuFreq)
        }
    }
}
```

- [ ] **Step 2: Verify build compiles**

Run: `./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

---

### Task 9: Create ThermalCard

**Files:**
- Create: `ui/screens/dashboard/ThermalCard.kt`

**Interfaces:**
- Consumes: `SystemInfo`
- Produces: `thermalCard()` function returning `DashboardSectionDef`

- [ ] **Step 1: Write ThermalCard composable**

```kotlin
package com.ian.sysinfo.ui.screens.dashboard

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeviceThermostat
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ian.sysinfo.util.SystemInfo

fun thermalCard(sys: SystemInfo): DashboardSectionDef = DashboardSectionDef(
    key = "thermal",
    label = "Thermal",
    icon = Icons.Filled.DeviceThermostat,
    span = SectionSpan.Full
) {
    ThermalContent(sys)
}

@Composable
private fun ThermalContent(sys: SystemInfo) {
    val cpuTemp = remember(sys) {
        sys.thermalZones.firstOrNull { it.label.lowercase().let { l ->
            l.contains("cpu") || l.contains("tsens_tz_sensor") || l.contains("mtktscpu")
        }}?.celsius ?: sys.thermalZones.firstOrNull()?.celsius ?: 0f
    }
    val gpuTemp = remember(sys) { sys.gpuTemp }
    val batteryTemp = remember(sys) { sys.batteryTemp.toFloatOrNull() ?: 0f }

    DashboardCard {
        SectionTitle("Thermal")

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            ThermalMiniCard("CPU", cpuTemp)
            ThermalMiniCard("GPU", gpuTemp)
            ThermalMiniCard("Battery", batteryTemp)
        }
    }
}

@Composable
private fun ThermalMiniCard(label: String, celsius: Float) {
    val color = thermalColor(celsius)

    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                Icons.Filled.DeviceThermostat,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "${celsius.toInt()}°C",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = color
            )
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun thermalColor(celsius: Float): Color = when {
    celsius >= 65f -> MaterialTheme.colorScheme.error
    celsius >= 50f -> MaterialTheme.colorScheme.tertiary
    else -> MaterialTheme.colorScheme.primary
}
```

- [ ] **Step 2: Verify build compiles**

Run: `./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

---

### Task 10: Update DashboardScreen and Registry

**Files:**
- Modify: `ui/screens/dashboard/DashboardScreen.kt`
- Modify: `ui/screens/dashboard/DashboardRegistry.kt`

**Interfaces:**
- Consumes: New card composables
- Produces: Updated dashboard layout

- [ ] **Step 1: Update DashboardRegistry.kt**

```kotlin
package com.ian.sysinfo.ui.screens.dashboard

import com.ian.sysinfo.util.SystemInfo

fun buildDashboardSections(sys: SystemInfo): List<DashboardSectionDef> = listOf(
    overviewCard(sys),   // Full
    memoryCard(sys),     // Half
    storageCard(sys),    // Half
    batteryCard(sys),    // Full
    cpuCard(sys),        // Half
    gpuCard(sys),        // Half
    thermalCard(sys),    // Full
)
```

- [ ] **Step 2: Verify build compiles**

Run: `./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

---

### Task 11: Delete Old Section Files

**Files:**
- Delete: `ui/screens/dashboard/OverviewSection.kt`
- Delete: `ui/screens/dashboard/MemorySection.kt`
- Delete: `ui/screens/dashboard/BatterySection.kt`
- Delete: `ui/screens/dashboard/ThermalSection.kt`
- Delete: `ui/screens/dashboard/CpuGpuSection.kt`

- [ ] **Step 1: Delete old files**

```bash
rm app/src/main/java/com/ian/sysinfo/ui/screens/dashboard/OverviewSection.kt
rm app/src/main/java/com/ian/sysinfo/ui/screens/dashboard/MemorySection.kt
rm app/src/main/java/com/ian/sysinfo/ui/screens/dashboard/BatterySection.kt
rm app/src/main/java/com/ian/sysinfo/ui/screens/dashboard/ThermalSection.kt
rm app/src/main/java/com/ian/sysinfo/ui/screens/dashboard/CpuGpuSection.kt
```

- [ ] **Step 2: Verify build compiles**

Run: `./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

---

### Task 12: Final Verification

- [ ] **Step 1: Run full build**

Run: `./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 2: Visual verification**

Install on device/emulator and verify:
- All 7 cards render correctly
- Animations work (circular progress, progress bars, scale on click)
- Theme colors match spec
- Bento grid layout is correct
- Bottom navigation unchanged

- [ ] **Step 3: Commit changes**

```bash
git add -A
git commit -m "feat: redesign dashboard with glassmorphism bento grid layout"
```
