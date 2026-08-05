package com.ian.sysinfo.util

import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Build

/**
 * Best-effort detection of whether the current foreground package is a game.
 *
 * Two signals are combined:
 * 1. Official Play/OS metadata: ApplicationInfo.category == CATEGORY_GAME (API 26+),
 *    plus the legacy FLAG_IS_GAME for older apps that still set it.
 * 2. Renderer confirmation: many indie / sideloaded games never set that metadata
 *    correctly. When the SurfaceFlinger layer resolver (root, in FPSOverlayService)
 *    finds a dedicated "SurfaceView" compositor layer owned by the package — which
 *    is how virtually every game engine (Unity, Unreal, native GL/Vulkan) presents
 *    frames — that's treated as strong evidence it's a game, even without proper tags.
 *
 * Results are cached per package so this never runs PackageManager lookups on every frame.
 */
object GameDetector {

    private val cache = mutableMapOf<String, Boolean>()

    // Common system/launcher/utility prefixes that should never be flagged as games
    // even if a stray SurfaceView briefly resolves for them.
    private val nonGamePrefixes = listOf(
        "com.android.", "com.google.android.", "com.sec.android.", "com.miui.",
        "com.oppo.", "com.oplus.", "com.vivo.", "com.huawei.", "com.samsung.android.",
        "com.coloros.", "com.ian.sysinfo"
    )

    fun isGame(context: Context, pkg: String): Boolean {
        if (pkg.isEmpty()) return false
        cache[pkg]?.let { return it }

        val byMetadata = try {
            val info = context.packageManager.getApplicationInfo(pkg, 0)
            val byCategory = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                    info.category == ApplicationInfo.CATEGORY_GAME
            @Suppress("DEPRECATION")
            val byLegacyFlag = (info.flags and ApplicationInfo.FLAG_IS_GAME) != 0
            byCategory || byLegacyFlag
        } catch (_: Exception) { false }

        val result = when {
            byMetadata -> true
            nonGamePrefixes.any { pkg.startsWith(it) } -> false
            else -> false // unknown apps stay "not a game" until the renderer confirms otherwise
        }
        cache[pkg] = result
        return result
    }

    /** Called from FPSOverlayService when a root-resolved SurfaceView layer confirms active game-style rendering. */
    fun markAsActiveRenderer(pkg: String) {
        if (pkg.isNotEmpty() && cache[pkg] != true) cache[pkg] = true
    }

    fun clearCache() = cache.clear()
}
