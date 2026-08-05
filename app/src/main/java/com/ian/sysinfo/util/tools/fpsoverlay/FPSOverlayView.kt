package com.ian.sysinfo.util.tools.fpsoverlay

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.BatteryManager
import android.os.Build
import com.ian.sysinfo.util.SystemStats
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.view.View
import java.text.SimpleDateFormat
import java.util.Date
import java.util.LinkedList
import java.util.Locale

/** Snapshot the view renders each frame. */
data class OverlayDisplayData(
    val fps: Double,
    val pkg: String,
    val isGame: Boolean,
    val stats: SystemStats,
    val showCpu: Boolean,
    val showGpu: Boolean,
    val showTemp: Boolean,
    val showRam: Boolean,
    val showGraph: Boolean
)

/**
 * [activeRows] / [hasGraph] come from OverlaySettings at service start and don't
 * change for the life of the overlay — they're only used to size the window
 * for both display modes (see [sizeFor]).
 */
class FPSOverlayView(
    c: Context,
    private val activeRows: Int,
    private val hasGraph: Boolean
) : View(c) {

    companion object {
        const val WIDTH = 480

        fun compactHeight() = 84

        fun expandedHeight(rows: Int, hasGraph: Boolean): Int {
            val leftCol = 58 + if (hasGraph) 78 else 0
            val rightCol = rows.coerceAtLeast(1) * 46
            return 64 + maxOf(leftCol, rightCol) + 46
        }

        /** Single source of truth for window size — used by the service too. */
        fun sizeFor(expanded: Boolean, rows: Int, hasGraph: Boolean): Pair<Int, Int> =
            WIDTH to if (expanded) expandedHeight(rows, hasGraph) else compactHeight()
    }

    var expanded = true
        private set

    fun toggleExpanded() { expanded = !expanded; invalidate() }
    fun currentSize(): Pair<Int, Int> = sizeFor(expanded, activeRows, hasGraph)
    fun hitTestToggle(x: Float, y: Float) = toggleIconRect.contains(x, y)

    // -- resize handle --
    private val resizeHandleRect = RectF()
    private val resizePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x44FFFFFF.toInt(); strokeWidth = 2f; strokeCap = Paint.Cap.ROUND
    }
    fun hitTestResize(x: Float, y: Float) = resizeHandleRect.contains(x, y)

    // -- static device info, resolved once --
    private val chipModel: String =
        if (Build.VERSION.SDK_INT >= 31 && !Build.SOC_MODEL.isNullOrBlank()) Build.SOC_MODEL
        else Build.HARDWARE.uppercase(Locale.US)
    private val apiName: String =
        if (c.packageManager.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_LEVEL)) "Vulkan" else "OpenGL ES"
    private val timeFmt = SimpleDateFormat("h:mm a", Locale.getDefault())

    private fun batteryPercent(): Int = try {
        val i = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = i?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = i?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        if (level < 0 || scale <= 0) -1 else level * 100 / scale
    } catch (_: Exception) { -1 }

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xCC0A0A0A.toInt() }
    private val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x22FFFFFF.toInt(); strokeWidth = 1.5f }

    private val headerLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 12f; color = 0x88FFFFFF.toInt(); typeface = Typeface.MONOSPACE; isFakeBoldText = true
    }
    private val fpsPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 52f; isFakeBoldText = true; typeface = Typeface.MONOSPACE
        setShadowLayer(6f, 1f, 2f, 0xDD000000.toInt())
    }
    private val pkgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 15f; color = 0xAAFFFFFF.toInt(); setShadowLayer(3f, 1f, 1f, 0xDD000000.toInt())
    }
    private val rowLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 15f; isFakeBoldText = true; typeface = Typeface.MONOSPACE; color = 0xFFEFEFEF.toInt()
    }
    private val accentValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 15f; isFakeBoldText = true; typeface = Typeface.MONOSPACE
    }
    private val scaleLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 11f; color = 0x66FFFFFF.toInt(); typeface = Typeface.MONOSPACE
    }
    private val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 12f; color = 0x99FFFFFF.toInt(); typeface = Typeface.MONOSPACE
    }
    private val togglePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 18f; color = 0xAAFFFFFF.toInt(); isFakeBoldText = true; typeface = Typeface.MONOSPACE
    }
    private val compactLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 11f; color = 0x88FFFFFF.toInt(); typeface = Typeface.MONOSPACE; textAlign = Paint.Align.CENTER
    }
    private val compactValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 20f; isFakeBoldText = true; typeface = Typeface.MONOSPACE; textAlign = Paint.Align.CENTER
    }
    private val graphStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeWidth = 2.2f; style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
    }
    private val graphFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val barBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x22FFFFFF.toInt() }
    private val barFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val gameBadgeBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF4CAF50.toInt() }
    private val gameBadgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 11f; isFakeBoldText = true; color = 0xFF0A0A0A.toInt()
    }

    private var data: OverlayDisplayData? = null
    private val frameTimeHistory = LinkedList<Double>()
    private val maxHistory = 50
    private val bgRect = RectF()
    private val toggleIconRect = RectF()
    private val corner = 16f

    private val accentCpu = 0xFF2196F3.toInt()
    private val accentGpu = 0xFF4CAF50.toInt()
    private val accentRam = 0xFF9C27B0.toInt()

    init { setLayerType(LAYER_TYPE_SOFTWARE, null) }

    fun update(d: OverlayDisplayData) {
        data = d
        val frameTimeMs = if (d.fps > 0) 1000.0 / d.fps else 0.0
        frameTimeHistory.addLast(frameTimeMs)
        if (frameTimeHistory.size > maxHistory) frameTimeHistory.removeFirst()

        val color = fpsColor(d.fps)
        fpsPaint.color = color
        graphStrokePaint.color = color
        graphFillPaint.color = (color and 0x00FFFFFF) or 0x33000000
        invalidate()
    }

    private fun fpsColor(fps: Double) = when {
        fps >= 55 -> 0xFF4CAF50.toInt()
        fps >= 30 -> 0xFFFFC107.toInt()
        else -> 0xFFF44336.toInt()
    }

    private fun tempColor(c: Double) = when {
        c <= 0 -> 0x55FFFFFF.toInt()
        c < 40 -> 0xFF4CAF50.toInt()
        c < 55 -> 0xFFFFC107.toInt()
        else -> 0xFFF44336.toInt()
    }

    private fun tempStatus(c: Double) = when {
        c <= 0 -> "N/A"
        c < 40 -> "NORMAL"
        c < 55 -> "HANGAT"
        else -> "PANAS"
    }

    override fun onDraw(canvas: Canvas) {
        val d = data ?: return
        val w = width.toFloat(); val h = height.toFloat()
        bgRect.set(0f, 0f, w, h)
        canvas.drawRoundRect(bgRect, corner, corner, bgPaint)

        if (expanded) drawExpanded(canvas, d, w, h) else drawCompact(canvas, d, w, h)

        // resize handle indicator (bottom-right, expanded only)
        if (expanded) {
            val hs = 24f
            resizeHandleRect.set(w - hs - 4f, h - hs - 4f, w - 4f, h - 4f)
            canvas.drawLine(w - 8f, h - 8f, w - 20f, h - 20f, resizePaint)
            canvas.drawLine(w - 8f, h - 12f, w - 16f, h - 20f, resizePaint)
            canvas.drawLine(w - 12f, h - 8f, w - 20f, h - 16f, resizePaint)
        }
    }

    /** Draws the collapse/expand chevron and records its tap target. */
    private fun drawToggle(canvas: Canvas, rightEdge: Float, baselineY: Float) {
        val label = if (expanded) "<<" else ">>"
        val tw = togglePaint.measureText(label)
        toggleIconRect.set(rightEdge - tw - 10f, baselineY - 20f, rightEdge + 6f, baselineY + 8f)
        canvas.drawText(label, rightEdge - tw, baselineY, togglePaint)
    }

    private fun drawExpanded(canvas: Canvas, d: OverlayDisplayData, w: Float, h: Float) {
        val padding = 16f
        val leftColW = w * 0.38f

        val headerY = padding + 10f
        canvas.drawText("FPS", padding, headerY, headerLabelPaint)
        drawToggle(canvas, w - padding, headerY + 2f)

        val numberY = headerY + 50f
        canvas.drawText("%.0f".format(d.fps), padding, numberY, fpsPaint)

        var graphBottom = numberY
        if (d.showGraph && frameTimeHistory.size > 1) {
            val gTop = numberY + 14f
            val gBottom = gTop + 60f
            val gRight = leftColW - 34f
            drawFrameTimeGraph(canvas, padding, gTop, gRight, gBottom)
            canvas.drawText("144", gRight + 4f, gTop + 6f, scaleLabelPaint)
            canvas.drawText("60", gRight + 4f, gTop + (gBottom - gTop) * 0.6f, scaleLabelPaint)
            canvas.drawText("0", gRight + 4f, gBottom, scaleLabelPaint)
            graphBottom = gBottom
        }

        val bodyTop = headerY - 4f
        val bodyBottom = h - 46f
        canvas.drawLine(leftColW, bodyTop, leftColW, bodyBottom, dividerPaint)

        // package / game badge sits under the graph, still in the left column
        val pkgY = graphBottom + 20f
        if (d.pkg.isNotEmpty() && pkgY < bodyBottom) {
            canvas.drawText(shortenPkg(d.pkg, leftColW - padding - (if (d.isGame) 50f else 0f)), padding, pkgY, pkgPaint)
            if (d.isGame) drawGameBadge(canvas, leftColW - 10f, pkgY)
        }

        // right column: stat rows, each a label+value line followed by a bar
        val rowX = leftColW + 18f
        val rowW = w - rowX - padding
        var y = headerY + 8f
        if (d.showCpu) {
            drawRow(canvas, rowX, y, rowW, "CPU", d.stats.cpuLoadPercent,
                statText(d.stats.cpuLoadPercent) + freqLabel(d.stats.cpuFreqMhz), accentCpu)
            y += 46f
        }
        if (d.showGpu) {
            drawRow(canvas, rowX, y, rowW, "GPU", d.stats.gpuLoadPercent,
                statText(d.stats.gpuLoadPercent) + freqLabel(d.stats.gpuFreqMhz), accentGpu)
            y += 46f
        }
        if (d.showRam) {
            val used = d.stats.ramUsedMb; val total = d.stats.ramTotalMb
            val pct = if (total > 0) used * 100.0 / total else -1.0
            val txt = if (total > 0) "%.1f/%.1fGB %.0f%%".format(used / 1024.0, total / 1024.0, pct) else "N/A"
            drawRow(canvas, rowX, y, rowW, "RAM", pct, txt, accentRam)
            y += 46f
        }
        if (d.showTemp) {
            val t = d.stats.tempCelsius
            val pct = if (t > 0) (t / 60.0 * 100.0).coerceIn(0.0, 100.0) else -1.0
            val txt = if (t > 0) "%.0f\u00B0C  %s".format(t, tempStatus(t)) else "N/A"
            drawRow(canvas, rowX, y, rowW, "SUHU", pct, txt, tempColor(t))
        }

        // footer: time / battery / chip / graphics api
        val footerY = h - 16f
        canvas.drawLine(padding, footerY - 20f, w - padding, footerY - 20f, dividerPaint)
        val battery = batteryPercent()
        val footerText = buildString {
            append(timeFmt.format(Date())); append("   ")
            if (battery >= 0) { append("Batt ${battery}%"); append("   ") }
            append(chipModel); append("   ")
            append("API ").append(apiName)
        }
        canvas.drawText(footerText, padding, footerY, footerPaint)
    }

    private fun drawCompact(canvas: Canvas, d: OverlayDisplayData, w: Float, h: Float) {
        val padding = 14f
        val toggleW = 40f

        val cols = mutableListOf<Triple<String, String, Int>>()
        cols.add(Triple("FPS", "%.0f".format(d.fps), fpsColor(d.fps)))
        if (d.showCpu) cols.add(Triple("CPU", statText(d.stats.cpuLoadPercent), accentCpu))
        if (d.showGpu) cols.add(Triple("GPU", statText(d.stats.gpuLoadPercent), accentGpu))
        if (d.showRam) {
            val pct = if (d.stats.ramTotalMb > 0) d.stats.ramUsedMb * 100.0 / d.stats.ramTotalMb else -1.0
            cols.add(Triple("RAM", statText(pct), accentRam))
        }
        if (d.showTemp) {
            val t = d.stats.tempCelsius
            cols.add(Triple("TEMP", if (t > 0) "%.0f\u00B0C".format(t) else "N/A", tempColor(t)))
        }

        val availW = w - padding * 2 - toggleW
        val colW = availW / cols.size
        val labelY = h / 2f - 8f
        val valueY = h / 2f + 20f
        cols.forEachIndexed { i, (label, value, color) ->
            val cx = padding + colW * i + colW / 2f
            canvas.drawText(label, cx, labelY, compactLabelPaint)
            compactValuePaint.color = color
            canvas.drawText(value, cx, valueY, compactValuePaint)
        }

        drawToggle(canvas, w - padding, h / 2f + 6f)
    }

    private fun statText(pct: Double) = if (pct >= 0) "%.0f%%".format(pct) else "N/A"

    private fun freqLabel(freqMhz: Int) = when {
        freqMhz <= 0 -> ""
        freqMhz >= 1000 -> " %.1fGHz".format(freqMhz / 1000f)
        else -> " ${freqMhz}MHz"
    }

    /** Shared row renderer for CPU/GPU/RAM/SUHU: label+value line, then a colored bar. */
    private fun drawRow(
        canvas: Canvas, x: Float, y: Float, w: Float,
        label: String, pct: Double, valueText: String, accentColor: Int
    ) {
        canvas.drawText(label, x, y, rowLabelPaint)
        accentValuePaint.color = accentColor
        canvas.drawText(valueText, x + w - accentValuePaint.measureText(valueText), y, accentValuePaint)

        val barTop = y + 8f
        val barBottom = barTop + 10f
        canvas.drawRoundRect(RectF(x, barTop, x + w, barBottom), 5f, 5f, barBgPaint)
        if (pct >= 0) {
            barFillPaint.color = accentColor
            val filledRight = x + w * (pct / 100.0).toFloat().coerceIn(0f, 1f)
            canvas.drawRoundRect(RectF(x, barTop, filledRight, barBottom), 5f, 5f, barFillPaint)
        }
    }

    private fun drawGameBadge(canvas: Canvas, rightEdge: Float, baselineY: Float) {
        val label = "GAME"
        val textW = gameBadgeTextPaint.measureText(label)
        val badgeW = textW + 12f
        val badgeH = 16f
        val top = baselineY - badgeH + 2f
        val rect = RectF(rightEdge - badgeW, top, rightEdge, top + badgeH)
        canvas.drawRoundRect(rect, 8f, 8f, gameBadgeBgPaint)
        canvas.drawText(label, rect.left + 6f, top + badgeH - 4f, gameBadgeTextPaint)
    }

    private fun drawFrameTimeGraph(canvas: Canvas, left: Float, top: Float, right: Float, bottom: Float) {
        val maxMs = 40f // scale ceiling (~25fps); spikes above just clip at the top, showing a stutter
        val xStep = (right - left) / (maxHistory - 1)
        val offset = maxHistory - frameTimeHistory.size
        val stroke = Path(); val fill = Path()
        for (i in frameTimeHistory.indices) {
            val x = left + (i + offset) * xStep
            val norm = (frameTimeHistory[i] / maxMs.toDouble()).toFloat().coerceIn(0f, 1f)
            val y = bottom - norm * (bottom - top)
            if (i == 0) { stroke.moveTo(x, y); fill.moveTo(x, bottom); fill.lineTo(x, y) }
            else { stroke.lineTo(x, y); fill.lineTo(x, y) }
        }
        val lastX = left + (frameTimeHistory.size - 1 + offset) * xStep
        fill.lineTo(lastX, bottom); fill.close()
        canvas.drawPath(fill, graphFillPaint)
        canvas.drawPath(stroke, graphStrokePaint)
    }

    private fun shortenPkg(pkg: String, maxWidth: Float): String {
        if (pkgPaint.measureText(pkg) <= maxWidth) return pkg
        val parts = pkg.split(".")
        return if (parts.size >= 2) parts[parts.size - 2] + "." + parts.last() else pkg
    }
}
