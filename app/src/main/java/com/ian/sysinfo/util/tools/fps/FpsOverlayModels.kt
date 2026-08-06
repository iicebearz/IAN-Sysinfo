package com.ian.sysinfo.util.tools.fps

import android.content.Context
import android.content.SharedPreferences

enum class OverlayMode(val label: String) {
    MINIMAL("Minimal"),
    COMPACT("Compact"),
    EXPANDED("Expanded")
}

enum class MetricType(val label: String, val key: String) {
    FPS("FPS", "fps"),
    CPU_FREQ("CPU Frequency", "cpu_freq"),
    GPU("GPU", "gpu"),
    THERMAL("Thermal", "thermal"),
    RAM("RAM", "ram"),
    NETWORK("Network Speed", "network")
}

data class OverlayConfig(
    val mode: OverlayMode = OverlayMode.COMPACT,
    val enabledMetrics: Set<MetricType> = setOf(MetricType.FPS),
    val metricOrder: List<MetricType> = MetricType.entries.toList(),
    val opacity: Float = 0.75f,
    val textSize: Int = 1,
    val bgColorIndex: Int = 0,
    val textColorIndex: Int = 0,
    val borderStyleIndex: Int = 0,
    val useMonospace: Boolean = false,
    val isRunning: Boolean = false
)

class FpsOverlayPrefs(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("fps_overlay_config", Context.MODE_PRIVATE)

    fun saveConfig(config: OverlayConfig) {
        prefs.edit()
            .putString(PREF_MODE, config.mode.name)
            .putStringSet(PREF_ENABLED_METRICS, config.enabledMetrics.map { it.key }.toSet())
            .putString(PREF_METRIC_ORDER, config.metricOrder.joinToString(",") { it.key })
            .putFloat(PREF_OPACITY, config.opacity)
            .putInt(PREF_TEXT_SIZE, config.textSize)
            .putInt(PREF_BG_COLOR, config.bgColorIndex)
            .putInt(PREF_TEXT_COLOR, config.textColorIndex)
            .putInt(PREF_BORDER_STYLE, config.borderStyleIndex)
            .putBoolean(PREF_MONOSPACE, config.useMonospace)
            .apply()
    }

    fun loadConfig(): OverlayConfig {
        val modeName = prefs.getString(PREF_MODE, null)
        val mode = if (modeName != null) {
            OverlayMode.entries.find { it.name == modeName } ?: OverlayMode.COMPACT
        } else OverlayMode.COMPACT

        val enabledKeys = prefs.getStringSet(PREF_ENABLED_METRICS, setOf("fps")) ?: setOf("fps")
        val enabled = enabledKeys.mapNotNull { key -> MetricType.entries.find { it.key == key } }.toSet()

        val orderStr = prefs.getString(PREF_METRIC_ORDER, null)
        val order = if (orderStr != null) {
            orderStr.split(",").mapNotNull { key -> MetricType.entries.find { it.key == key } }
        } else MetricType.entries.toList()

        return OverlayConfig(
            mode = mode,
            enabledMetrics = enabled.ifEmpty { setOf(MetricType.FPS) },
            metricOrder = order.ifEmpty { MetricType.entries.toList() },
            opacity = prefs.getFloat(PREF_OPACITY, 0.75f),
            textSize = prefs.getInt(PREF_TEXT_SIZE, 1),
            bgColorIndex = prefs.getInt(PREF_BG_COLOR, 0),
            textColorIndex = prefs.getInt(PREF_TEXT_COLOR, 0),
            borderStyleIndex = prefs.getInt(PREF_BORDER_STYLE, 0),
            useMonospace = prefs.getBoolean(PREF_MONOSPACE, false)
        )
    }

    fun savePosition(isLandscape: Boolean, x: Int, y: Int) {
        val key = if (isLandscape) PREF_POS_LANDSCAPE else PREF_POS_PORTRAIT
        prefs.edit().putString(key, "$x,$y").apply()
    }

    fun getPosition(isLandscape: Boolean): Pair<Int, Int> {
        val key = if (isLandscape) PREF_POS_LANDSCAPE else PREF_POS_PORTRAIT
        val raw = prefs.getString(key, null) ?: return DEFAULT_X to DEFAULT_Y
        val parts = raw.split(",")
        return if (parts.size == 2) {
            val x = parts[0].toIntOrNull() ?: DEFAULT_X
            val y = parts[1].toIntOrNull() ?: DEFAULT_Y
            x to y
        } else DEFAULT_X to DEFAULT_Y
    }

    companion object {
        private const val PREF_MODE = "overlay_mode"
        private const val PREF_ENABLED_METRICS = "enabled_metrics"
        private const val PREF_METRIC_ORDER = "metric_order"
        private const val PREF_OPACITY = "opacity"
        private const val PREF_TEXT_SIZE = "text_size"
        private const val PREF_BG_COLOR = "bg_color_index"
        private const val PREF_TEXT_COLOR = "text_color_index"
        private const val PREF_BORDER_STYLE = "border_style_index"
        private const val PREF_MONOSPACE = "use_monospace"
        private const val PREF_POS_LANDSCAPE = "position_landscape"
        private const val PREF_POS_PORTRAIT = "position_portrait"
        private const val DEFAULT_X = 100
        private const val DEFAULT_Y = 100
    }
}
