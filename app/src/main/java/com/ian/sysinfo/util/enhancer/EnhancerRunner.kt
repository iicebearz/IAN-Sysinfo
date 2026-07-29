package com.ian.sysinfo.util.enhancer

import android.content.Context
import java.io.File

// ponytail: extract asset to cache, return shell command for root exec
object EnhancerRunner {

    private const val ASSET = "enhancer/apply.sh"
    private const val SCRIPT_NAME = "enhancer_apply.sh"

    /** Mode name → intensity (0.0–1.0). Matches Android Enhancer's Rust core. */
    fun intensityOf(mode: String): Double = when (mode) {
        "Powersaver" -> 0.0
        "Balanced", "Auto" -> 0.35
        "Performance" -> 0.75
        "Gaming" -> 1.0
        else -> 0.35
    }

    /**
     * Extract script to cache, return shell command string.
     * Caller runs it via RootUtil.exec() or deps.runAsync().
     */
    fun command(context: Context, mode: String, skipCpu: Boolean = false, skipGpu: Boolean = false, skipVm: Boolean = false): String {
        val script = extractScript(context) ?: return "echo 'Failed to extract enhancer script'"
        val intensity = intensityOf(mode)
        val flags = buildString {
            if (skipCpu) append("SKIP_CPU=1 ")
            if (skipGpu) append("SKIP_GPU=1 ")
            if (skipVm) append("SKIP_VM=1 ")
        }
        return "${flags}sh $script $intensity"
    }

    private fun extractScript(context: Context): String? {
        val dir = File(context.cacheDir, "enhancer")
        val out = File(dir, SCRIPT_NAME)
        if (out.exists()) return out.absolutePath
        return try {
            dir.mkdirs()
            context.assets.open(ASSET).use { input ->
                out.outputStream().use { output -> input.copyTo(output) }
            }
            out.setExecutable(true)
            out.absolutePath
        } catch (_: Exception) {
            null
        }
    }
}
