package com.ian.sysinfo.util.tools.fpsoverlay

import android.content.Context

/**
 * Simple persisted toggles for what the FPS overlay shows.
 * Read once when the overlay service starts (changing a toggle while
 * running triggers a stop/start from the control page, so it applies immediately).
 */
object OverlaySettings {
    private const val PREFS = "fps_overlay_settings"
    private const val KEY_CPU = "show_cpu"
    private const val KEY_GPU = "show_gpu"
    private const val KEY_TEMP = "show_temp"
    private const val KEY_RAM = "show_ram"
    private const val KEY_GRAPH = "show_graph"
    private const val KEY_ONLY_GAMES = "only_show_in_games"

    fun showCpu(c: Context) = prefs(c).getBoolean(KEY_CPU, true)
    fun showGpu(c: Context) = prefs(c).getBoolean(KEY_GPU, true)
    fun showTemp(c: Context) = prefs(c).getBoolean(KEY_TEMP, true)
    fun showRam(c: Context) = prefs(c).getBoolean(KEY_RAM, true)
    fun showGraph(c: Context) = prefs(c).getBoolean(KEY_GRAPH, true)
    fun onlyShowInGames(c: Context) = prefs(c).getBoolean(KEY_ONLY_GAMES, false)

    fun setShowCpu(c: Context, v: Boolean) = prefs(c).edit().putBoolean(KEY_CPU, v).apply()
    fun setShowGpu(c: Context, v: Boolean) = prefs(c).edit().putBoolean(KEY_GPU, v).apply()
    fun setShowTemp(c: Context, v: Boolean) = prefs(c).edit().putBoolean(KEY_TEMP, v).apply()
    fun setShowRam(c: Context, v: Boolean) = prefs(c).edit().putBoolean(KEY_RAM, v).apply()
    fun setShowGraph(c: Context, v: Boolean) = prefs(c).edit().putBoolean(KEY_GRAPH, v).apply()
    fun setOnlyShowInGames(c: Context, v: Boolean) = prefs(c).edit().putBoolean(KEY_ONLY_GAMES, v).apply()

    private fun prefs(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
