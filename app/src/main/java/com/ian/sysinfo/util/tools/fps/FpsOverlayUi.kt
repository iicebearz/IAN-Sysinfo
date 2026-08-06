package com.ian.sysinfo.util.tools.fps

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val bgColors = listOf(
    Color.Black,
    Color(0xFF0D1B2A),
    Color(0xFF1C1C1C),
    Color.Transparent
)

private val borderColors = listOf(
    Color(0xFF4CAF50), // Accent green
    Color.Transparent,
    Color.White.copy(alpha = 0.3f)
)

private val textColors = listOf(
    Color.White,
    Color(0xFF4CAF50), // Accent
    Color(0xFFC0C0C0), // Silver
    Color.Unspecified // Auto
)

private fun autoFpsColor(fps: Int): Color = when {
    fps >= 55 -> Color(0xFF4CAF50) // Green
    fps >= 30 -> Color(0xFFFFC107) // Yellow
    else -> Color(0xFFF44336) // Red
}

@Composable
fun OverlayContent(
    config: OverlayConfig,
    metrics: OverlayMetrics,
    modifier: Modifier = Modifier
) {
    val bgColor = bgColors[config.bgColorIndex].copy(alpha = config.opacity)
    val borderColor = borderColors[config.borderStyleIndex]
    val textColor = if (config.textColorIndex == 3) {
        autoFpsColor(metrics.fps)
    } else {
        textColors[config.textColorIndex]
    }
    val fontFamily = if (config.useMonospace) FontFamily.Monospace else FontFamily.Default
    val textSize = (12 + config.textSize * 2).sp

    val contentModifier = modifier
        .background(bgColor)
        .then(if (borderColor != Color.Transparent) Modifier.border(1.dp, borderColor) else Modifier)
        .padding(8.dp)

    when (config.mode) {
        OverlayMode.MINIMAL -> MinimalContent(
            config = config,
            metrics = metrics,
            textColor = textColor,
            fontFamily = fontFamily,
            textSize = textSize,
            modifier = contentModifier
        )
        OverlayMode.COMPACT -> CompactContent(
            config = config,
            metrics = metrics,
            textColor = textColor,
            fontFamily = fontFamily,
            textSize = textSize,
            modifier = contentModifier
        )
        OverlayMode.EXPANDED -> ExpandedContent(
            config = config,
            metrics = metrics,
            textColor = textColor,
            fontFamily = fontFamily,
            textSize = textSize,
            modifier = contentModifier
        )
    }
}

@Composable
private fun MinimalContent(
    config: OverlayConfig,
    metrics: OverlayMetrics,
    textColor: Color,
    fontFamily: FontFamily,
    textSize: androidx.compose.ui.unit.TextUnit,
    modifier: Modifier = Modifier
) {
    val firstMetric = config.metricOrder.firstOrNull { it in config.enabledMetrics } ?: MetricType.FPS
    val value = getMetricValue(firstMetric, metrics)

    Text(
        text = value,
        color = textColor,
        fontSize = textSize,
        fontFamily = fontFamily,
        modifier = modifier
    )
}

@Composable
private fun CompactContent(
    config: OverlayConfig,
    metrics: OverlayMetrics,
    textColor: Color,
    fontFamily: FontFamily,
    textSize: androidx.compose.ui.unit.TextUnit,
    modifier: Modifier = Modifier
) {
    val enabledMetrics = config.metricOrder.filter { it in config.enabledMetrics }.take(3)

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        enabledMetrics.forEach { metricType ->
            Column {
                Text(
                    text = getMetricLabel(metricType, metrics),
                    color = textColor.copy(alpha = 0.7f),
                    fontSize = (textSize.value - 2).sp,
                    fontFamily = fontFamily
                )
                Text(
                    text = getMetricValue(metricType, metrics),
                    color = textColor,
                    fontSize = textSize,
                    fontFamily = fontFamily
                )
            }
        }
    }
}

@Composable
private fun ExpandedContent(
    config: OverlayConfig,
    metrics: OverlayMetrics,
    textColor: Color,
    fontFamily: FontFamily,
    textSize: androidx.compose.ui.unit.TextUnit,
    modifier: Modifier = Modifier
) {
    val enabledMetrics = config.metricOrder.filter { it in config.enabledMetrics }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        enabledMetrics.forEach { metricType ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = getMetricLabel(metricType, metrics),
                    color = textColor.copy(alpha = 0.7f),
                    fontSize = (textSize.value - 2).sp,
                    fontFamily = fontFamily
                )
                Text(
                    text = getMetricValue(metricType, metrics),
                    color = textColor,
                    fontSize = textSize,
                    fontFamily = fontFamily
                )
            }
        }
    }
}

private fun getMetricValue(type: MetricType, metrics: OverlayMetrics): String = when (type) {
    MetricType.FPS -> "${metrics.fps} FPS"
    MetricType.CPU_FREQ -> metrics.cpuFreqs.firstOrNull() ?: "N/A"
    MetricType.GPU -> "${metrics.gpuFreq} / ${metrics.gpuLoad}"
    MetricType.THERMAL -> "CPU: ${metrics.thermalCpu} GPU: ${metrics.thermalGpu}"
    MetricType.RAM -> "${metrics.ramUsed} / ${metrics.ramTotal}"
    MetricType.NETWORK -> "↓${metrics.networkRx} ↑${metrics.networkTx}"
}

private fun getMetricLabel(type: MetricType, metrics: OverlayMetrics): String = when (type) {
    MetricType.FPS -> "FPS"
    MetricType.CPU_FREQ -> "CPU"
    MetricType.GPU -> "GPU"
    MetricType.THERMAL -> "Thermal"
    MetricType.RAM -> "RAM"
    MetricType.NETWORK -> "Net"
}
