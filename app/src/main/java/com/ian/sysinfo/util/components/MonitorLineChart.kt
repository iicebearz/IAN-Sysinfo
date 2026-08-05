package com.ian.sysinfo.util.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/**
 * Rolling buffer riwayat data. Simpel: List<Float> yang otomatis
 * dipotong (cap) ke [maxSize] sampel paling baru.
 *
 * Contoh: val cpuTempHistory = rememberHistoryBuffer(40)
 *         cpuTempHistory.push(currentTemp)
 */
class HistoryBuffer(private val maxSize: Int = 40) {
    private val _values = mutableStateListOf<Float>()
    val values: List<Float> get() = _values

    fun push(value: Float) {
        _values.add(value)
        // ponytail: O(n) removeAt(0) on ArrayList. Fine for 60 samples. Switch to ArrayDeque if profiling shows hot path.
        if (_values.size > maxSize) _values.removeAt(0)
    }
}

@Composable
fun rememberHistoryBuffer(maxSize: Int = 40): HistoryBuffer =
    remember { HistoryBuffer(maxSize) }

/**
 * Line chart ala "System Monitor": judul + nilai sekarang di kanan atas,
 * grid horizontal dengan label sumbu Y, garis data, opsional garis
 * putus-putus untuk batas kritis (mis. 80°C).
 */
@Composable
fun MonitorLineChart(
    title: String,
    currentValueLabel: String,
    history: List<Float>,
    minAxis: Float,
    maxAxis: Float,
    axisSteps: Int = 4,
    lineColor: Color = MaterialTheme.colorScheme.primary,
    criticalThreshold: Float? = null,
    unitSuffix: String = "",
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                currentValueLabel,
                style = MaterialTheme.typography.titleSmall,
                color = lineColor
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth().height(140.dp)) {
            // label sumbu Y
            Column(
                Modifier.width(40.dp).fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                for (i in axisSteps downTo 0) {
                    val v = minAxis + (maxAxis - minAxis) * i / axisSteps
                    Text(
                        "${v.toInt()}$unitSuffix",
                        style = MaterialTheme.typography.labelSmall,
                        textAlign = TextAlign.End,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            Spacer(Modifier.width(4.dp))
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // grid horizontal
                for (i in 0..axisSteps) {
                    val y = h * i / axisSteps
                    drawLine(
                        color = Color.White.copy(alpha = 0.08f),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1f
                    )
                }

                // garis putus-putus untuk batas kritis (mis. 80°C)
                if (criticalThreshold != null && criticalThreshold in minAxis..maxAxis) {
                    val ty = h - (criticalThreshold - minAxis) / (maxAxis - minAxis) * h
                    drawLine(
                        color = Color(0xFFFFA726),
                        start = Offset(0f, ty),
                        end = Offset(w, ty),
                        strokeWidth = 2f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
                    )
                }

                if (history.size >= 2) {
                    val stepX = w / (history.size - 1).coerceAtLeast(1)
                    val points = history.mapIndexed { i, v ->
                        val clamped = v.coerceIn(minAxis, maxAxis)
                        Offset(
                            x = i * stepX,
                            y = h - (clamped - minAxis) / (maxAxis - minAxis) * h
                        )
                    }
                    for (i in 0 until points.size - 1) {
                        drawLine(
                            color = lineColor,
                            start = points[i],
                            end = points[i + 1],
                            strokeWidth = 4f
                        )
                    }
                    // fill tipis di bawah garis, biar mirip screenshot
                    val fillPath = Path().apply {
                        moveTo(points.first().x, h)
                        points.forEach { lineTo(it.x, it.y) }
                        lineTo(points.last().x, h)
                        close()
                    }
                    drawPath(fillPath, color = lineColor.copy(alpha = 0.15f))
                }
            }
        }
    }
}
