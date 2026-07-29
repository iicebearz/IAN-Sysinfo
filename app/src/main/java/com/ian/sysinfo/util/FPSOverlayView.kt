package com.ian.sysinfo.util

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.view.View
import java.util.LinkedList

class FPSOverlayView(c: Context) : View(c) {
    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xBB0A0A0A.toInt() }
    private val fpsPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 46f; isFakeBoldText = true; typeface = Typeface.MONOSPACE
        setShadowLayer(6f, 1f, 2f, 0xDD000000.toInt())
    }
    private val pkgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 17f; color = 0xCCFFFFFF.toInt(); setShadowLayer(4f, 1f, 1f, 0xDD000000.toInt())
    }
    private val graphStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeWidth = 2f; style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
    }
    private val graphFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

    private var fpsText = "-- FPS"
    private var pkgText = ""
    private val history = LinkedList<Double>()
    private val bgRect = RectF()

    private val maxHistory = 60
    private val maxFpsScale = 120f
    private val corner = 14f

    init { setLayerType(LAYER_TYPE_SOFTWARE, null) }

    fun update(fps: Double, pkg: String) {
        fpsText = "%.1f FPS".format(fps)
        pkgText = pkg
        val color = when {
            fps >= 60 -> 0xFF4CAF50.toInt()
            fps >= 30 -> 0xFFFFEB3B.toInt()
            else -> 0xFFF44336.toInt()
        }
        fpsPaint.color = color
        graphStrokePaint.color = color
        graphFillPaint.color = color and 0x00FFFFFF or 0x3D000000
        history.addLast(fps)
        if (history.size > maxHistory) history.removeFirst()
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        bgRect.set(0f, 0f, w, h)
        canvas.drawRoundRect(bgRect, corner, corner, bgPaint)

        if (history.size > 1) {
            val xStep = w / (maxHistory - 1); val gTop = 4f; val gHeight = h - 8f
            val stroke = Path(); val fill = Path()
            for (i in history.indices) {
                val x = i * xStep
                val norm = (history[i] / maxFpsScale.toDouble()).toFloat().coerceIn(0f, 1f)
                val y = (gTop + gHeight - norm * gHeight).coerceIn(gTop + 2f, gTop + gHeight - 2f)
                if (i == 0) { stroke.moveTo(x, y); fill.moveTo(x, gTop + gHeight); fill.lineTo(x, y) }
                else { stroke.lineTo(x, y); fill.lineTo(x, y) }
            }
            val lastX = (history.size - 1) * xStep
            fill.lineTo(lastX, gTop + gHeight); fill.close()
            canvas.drawPath(fill, graphFillPaint); canvas.drawPath(stroke, graphStrokePaint)
        }

        canvas.drawText(fpsText, 12f, h * 0.72f, fpsPaint)

        if (pkgText.isNotEmpty()) {
            var label = pkgText
            if (pkgPaint.measureText(label) > w - 16f) {
                val parts = label.split(".")
                if (parts.size >= 2) label = parts[parts.size - 2] + "." + parts.last()
            }
            canvas.drawText(label, 12f, h * 0.94f, pkgPaint)
        }
    }
}
