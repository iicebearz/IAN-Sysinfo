package com.ian.sysinfo.util.tools.fpsoverlay

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.os.Handler
import com.ian.sysinfo.util.GameDetector
import com.ian.sysinfo.util.RootUtil
import com.ian.sysinfo.util.SystemStats
import com.ian.sysinfo.util.SystemStatsReader
import java.util.LinkedList
import java.util.Locale
import java.util.regex.Pattern

class FPSOverlayService : Service() {

    private lateinit var wm: WindowManager
    private var view: FPSOverlayView? = null
    private var params: WindowManager.LayoutParams? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile private var running = true
    private var currentPkg = ""
    private var currentLayer: String? = null
    private var currentPkgIsGame = false

    private var kernelFpsPath: String? = null
    private var kernelPathChecked = false

    private var layerCacheTime = 0L
    private var cachedFps = -1.0
    private var cachedAt = 0L
    private var staleMisses = 0
    private var emaFps = -1.0
    private var gfxLastFrames = 0L
    private var gfxLastTime = 0L
    private var gfxLastPkg: String? = null

    // -- Extra stats (CPU/GPU/temp/RAM) --
    private lateinit var statsReader: SystemStatsReader
    @Volatile private var latestStats = SystemStats()
    private var statsCounter = 0

    // -- Which rows to display, snapshot from OverlaySettings at start --
    private var showCpu = true
    private var showGpu = true
    private var showTemp = true
    private var showRam = true
    private var showGraph = true
    private var onlyShowInGames = false

    companion object {
        var instance: FPSOverlayService? = null
            private set
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        val notification = android.app.Notification.Builder(this, "fps_channel")
            .setContentTitle("FPS Overlay")
            .setContentText("Monitoring frame rate")
            .setSmallIcon(android.R.drawable.ic_menu_manage)
            .build()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(1, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(1, notification)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (instance != null && instance != this) instance!!.removeOverlayOnly()
        instance = this; running = true
        wm = getSystemService(WINDOW_SERVICE) as WindowManager

        showCpu = OverlaySettings.showCpu(this)
        showGpu = OverlaySettings.showGpu(this)
        showTemp = OverlaySettings.showTemp(this)
        showRam = OverlaySettings.showRam(this)
        showGraph = OverlaySettings.showGraph(this)
        onlyShowInGames = OverlaySettings.onlyShowInGames(this)
        statsReader = SystemStatsReader(this)
        GameDetector.clearCache()

        if (view == null) {
            val rows = listOf(showCpu, showGpu, showTemp, showRam).count { it }
            view = FPSOverlayView(this, rows, showGraph)
            val (initW, initH) = FPSOverlayView.sizeFor(expanded = true, rows = rows, hasGraph = showGraph)
            params = WindowManager.LayoutParams(
                initW, initH,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            ).apply { gravity = Gravity.TOP or Gravity.START; x = 100; y = 100 }
            try { wm.addView(view, params); setupDrag() }
            catch (_: Exception) { stopSelf(); return START_NOT_STICKY }
        }
        startLoop()
        return START_STICKY
    }

    override fun onDestroy() {
        running = false; currentLayer = null; removeOverlayOnly(); instance = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    // -- Main loop: FPS every 200ms, heavier stats every ~1s --
    private fun startLoop() {
        Thread {
            while (running) {
                try {
                    val pkg = foregroundPackage
                    if (pkg != null && pkg.isNotEmpty() && pkg != currentPkg) {
                        currentPkg = pkg; currentLayer = null; layerCacheTime = 0
                        cachedFps = -1.0; cachedAt = 0; staleMisses = 0; emaFps = -1.0
                        gfxLastFrames = 0; gfxLastTime = 0; gfxLastPkg = null
                        currentPkgIsGame = GameDetector.isGame(this, currentPkg)
                        updateVisibility()
                    }
                    val raw = measureFps(currentPkg)
                    val smoothed = when {
                        raw >= 0 -> { emaFps = if (emaFps < 0) raw else 0.3 * raw + 0.7 * emaFps; emaFps }
                        emaFps >= 0 -> emaFps
                        else -> 0.0
                    }
                    val displayFps = smoothed.coerceAtMost(999.9)
                    val displayPkg = currentPkg
                    val displayIsGame = currentPkgIsGame

                    statsCounter++
                    if (statsCounter >= 5) { // ~5 * 200ms = 1s
                        statsCounter = 0
                        if (showCpu || showGpu || showTemp || showRam) {
                            latestStats = statsReader.read()
                        }
                    }

                    if (view != null && running && (!onlyShowInGames || displayIsGame)) {
                        val snapshot = OverlayDisplayData(
                            fps = displayFps,
                            pkg = displayPkg,
                            isGame = displayIsGame,
                            stats = latestStats,
                            showCpu = showCpu,
                            showGpu = showGpu,
                            showTemp = showTemp,
                            showRam = showRam,
                            showGraph = showGraph
                        )
                        mainHandler.post {
                            if (view != null && view!!.isAttachedToWindow) view!!.update(snapshot)
                        }
                    }
                    Thread.sleep(200)
                } catch (_: InterruptedException) { break }
                catch (_: Exception) { }
            }
        }.start()
    }

    /** Show/hide the overlay window when "only show in games" is on and detection changes. */
    private fun updateVisibility() {
        if (!onlyShowInGames) return
        mainHandler.post {
            view?.visibility = if (currentPkgIsGame) View.VISIBLE else View.GONE
        }
    }

    // -- 3-tier FPS measurement --
    private fun measureFps(pkg: String): Double {
        val kfps = readKernelFps()
        if (kfps >= 0) { staleMisses = 0; return kfps }
        if (pkg.isEmpty()) return -1.0

        val now = System.currentTimeMillis()
        if (cachedFps >= 0 && now - cachedAt < 180) return cachedFps

        val layer = resolveLayer(pkg)
        if (layer != null) {
            // A dedicated SurfaceView compositor layer is strong evidence this is a game engine surface,
            // even if the package isn't tagged CATEGORY_GAME. Confirming this improves detection accuracy
            // for indie/sideloaded titles, and (when "only show in games" is on) avoids false negatives.
            if (layer.lowercase(Locale.US).startsWith("surfaceview") && !currentPkgIsGame) {
                GameDetector.markAsActiveRenderer(pkg)
                currentPkgIsGame = true
                updateVisibility()
            }
            val fps = readSurfaceFlingerLatency(layer)
            if (fps >= 0) { cachedFps = fps; cachedAt = System.currentTimeMillis(); staleMisses = 0; return fps }
            else { staleMisses++; if (staleMisses >= 5) { currentLayer = null; layerCacheTime = 0; staleMisses = 0 } }
        }
        val gfps = readGfxInfo(pkg)
        if (gfps >= 0) { cachedFps = gfps; cachedAt = System.currentTimeMillis(); return gfps }
        return if (cachedFps >= 0) cachedFps else -1.0
    }

    // -- Tier 1: kernel sysfs --
    private fun readKernelFps(): Double {
        if (!kernelPathChecked) { kernelPathChecked = true; kernelFpsPath = detectKernelFpsPath() }
        val path = kernelFpsPath ?: return -1.0
        return try {
            val r = RootUtil.execOrNull("cat $path") ?: return -1.0
            val line = r.trim()
            if (line.isBlank()) return -1.0
            val v = if (line.startsWith("fps:")) line.split("\\s+".toRegex())[1].toDouble() else line.toDouble()
            if (v >= 0) v else -1.0
        } catch (_: Exception) { -1.0 }
    }

    private fun detectKernelFpsPath(): String? {
        for (path in listOf(
            "/sys/devices/virtual/graphics/fb0/measured_fps",
            "/sys/class/drm/sde-crtc-0/measured_fps",
            "/sys/class/drm/sde-crtc-1/measured_fps"
        )) {
            try {
                val out = RootUtil.execOrNull("[ -r $path ] && cat $path") ?: continue
                if (out.isNotBlank()) return path
            } catch (_: Exception) { }
        }
        return null
    }

    // -- Tier 2: SurfaceFlinger --latency --
    private fun readSurfaceFlingerLatency(layer: String): Double {
        return try {
            val output = RootUtil.execOrNull("dumpsys SurfaceFlinger --latency \"$layer\"") ?: return -1.0
            val lines = output.lines()
            val all = LinkedList<Long>()
            var maxTs = 0L
            for (i in 1 until lines.size) {
                val line = lines[i].trim(); if (line.isEmpty()) continue
                val c = line.split("\\s+".toRegex()); if (c.size < 3) continue
                try {
                    val ts = c[2].toLong()
                    if (ts > 0 && ts != Long.MAX_VALUE) { all.add(ts); if (ts > maxTs) maxTs = ts }
                } catch (_: NumberFormatException) { }
            }
            if (all.size < 2) return -1.0

            val cutoff = maxTs - 1_000_000_000L
            val recent = mutableListOf<Long>()
            var minTs = Long.MAX_VALUE
            for (ts in all) if (ts >= cutoff) { recent.add(ts); if (ts < minTs) minTs = ts }

            val count: Int
            val min: Long
            val max: Long
            if (recent.size >= 4) {
                var m = maxTs; for (ts in recent) if (ts < m) m = ts
                min = m; max = maxTs; count = recent.size
            } else {
                val sorted = all.sorted()
                val mn = sorted.first(); val mx = sorted.last()
                if (mx - mn > 3_000_000_000L) return -1.0
                min = mn; max = mx; count = all.size
            }

            val duration = max - min
            if (duration <= 0) return -1.0
            (count - 1) * 1_000_000_000.0 / duration.toDouble()
        } catch (_: Exception) { -1.0 }
    }

    // -- Tier 3: gfxinfo framestats --
    private val patTotalFrames = Pattern.compile("Total frames rendered:\\s*(\\d+)")

    private fun readGfxInfo(pkg: String): Double {
        return try {
            val output = RootUtil.execOrNull("dumpsys gfxinfo $pkg framestats") ?: return -1.0
            val total = output.lines().firstNotNullOfOrNull { l ->
                val m = patTotalFrames.matcher(l); if (m.find()) m.group(1)!!.toLong() else null
            } ?: return -1.0

            val now = System.currentTimeMillis()
            if (gfxLastPkg != pkg) { gfxLastFrames = total; gfxLastTime = now; gfxLastPkg = pkg; return -1.0 }
            val df = total - gfxLastFrames; val dt = now - gfxLastTime
            gfxLastFrames = total; gfxLastTime = now
            if (dt < 250 || df <= 0 || dt <= 0) return if (cachedFps >= 0) cachedFps else -1.0
            df * 1000.0 / dt
        } catch (_: Exception) { -1.0 }
    }

    // -- Foreground package --
    private val patActivityRecord = Pattern.compile("ActivityRecord\\{[^}]*\\s([a-zA-Z0-9._]+)/")
    private val patPkgSlash = Pattern.compile("\\s([a-zA-Z][a-zA-Z0-9._]*)/[a-zA-Z]")
    private val patWindow = Pattern.compile("Window\\{[^}]*\\s([a-zA-Z0-9._]+)/")

    private val foregroundPackage: String?
        get() {
            extractFromCommand("dumpsys activity activities | grep -E 'mResumedActivity|topResumedActivity|ResumedActivity|mFocusedActivity'", patActivityRecord, patPkgSlash)?.let { return it }
            extractFromCommand("dumpsys window | grep -E 'mCurrentFocus|mFocusedApp|mFocusedWindow'", patActivityRecord, patPkgSlash)?.let { return it }
            return extractFromCommand("dumpsys window windows | grep -A 2 'mCurrentFocus\\|mFocusedWindow'", patWindow, patPkgSlash)
        }

    private fun extractFromCommand(cmd: String, primary: Pattern, fallback: Pattern): String? {
        return try {
            val output = RootUtil.execOrNull(cmd) ?: return null
            for (line in output.lines()) {
                val m1 = primary.matcher(line); if (m1.find()) return m1.group(1)
                val m2 = fallback.matcher(line); if (m2.find()) return m2.group(1)
            }
            null
        } catch (_: Exception) { null }
    }

    // -- Layer resolution --
    private val patLayerId = Pattern.compile("#(\\d+)")

    private fun resolveLayer(pkg: String): String? {
        val now = System.currentTimeMillis()
        if (currentLayer != null && now - layerCacheTime < 3000) return currentLayer
        currentLayer = null
        return try {
            val output = RootUtil.execOrNull("dumpsys SurfaceFlinger --list") ?: return null
            val pkgL = pkg.lowercase(Locale.US)
            val best = arrayOfNulls<String>(3); val bestId = intArrayOf(-1, -1, -1)

            for (l in output.lines()) {
                if (l.isBlank()) continue
                val ll = l.lowercase(Locale.US)
                if (!ll.contains(pkgL) || isSystemLayer(ll)) continue
                val name = l.trim()
                var id = 0; val m = patLayerId.matcher(name); if (m.find()) try { id = m.group(1)!!.toInt() } catch (_: Exception) { }

                val isSV = ll.startsWith("surfaceview") || ll.contains("surfaceview -")
                val hasSlash = name.contains("/")
                if (isSV && id > bestId[0]) { best[0] = name; bestId[0] = id }
                if (!isSV && hasSlash && id > bestId[1]) { best[1] = name; bestId[1] = id }
                if (id > bestId[2]) { best[2] = name; bestId[2] = id }
            }
            val chosen = best[0] ?: best[1] ?: best[2]
            currentLayer = chosen; layerCacheTime = System.currentTimeMillis(); chosen
        } catch (_: Exception) { null }
    }

    private fun isSystemLayer(n: String) = n.contains("statusbar") || n.contains("navigationbar")
            || n.contains("wallpaper") || n.contains("screenshotlayer")
            || n.contains("dim layer") || n.contains("inputmethod")

    // -- Overlay lifecycle --
    private fun removeOverlayOnly() {
        if (view != null && ::wm.isInitialized) {
            try { if (view!!.isAttachedToWindow) wm.removeViewImmediate(view) } catch (_: Exception) { }
        }
        view = null
    }

    private fun setupDrag() {
        view?.setOnTouchListener(object : View.OnTouchListener {
            private var startX = 0; private var startY = 0
            private var touchX = 0f; private var touchY = 0f
            private var downLocalX = 0f; private var downLocalY = 0f
            private var lastTap = 0L
            private var dragged = false
            private var resizing = false
            private var resizeStartX = 0f; private var resizeStartY = 0f
            private var resizeStartW = 0; private var resizeStartH = 0

            override fun onTouch(v: View, e: MotionEvent): Boolean {
                if (view == null || !view!!.isAttachedToWindow) return false
                when (e.action) {
                    MotionEvent.ACTION_DOWN -> {
                        val now = System.currentTimeMillis()
                        if (now - lastTap < 300) { stopSelf(); return true }
                        lastTap = now

                        // check resize handle first (expanded mode only)
                        if (view!!.expanded && view!!.hitTestResize(e.x, e.y)) {
                            resizing = true
                            resizeStartX = e.rawX; resizeStartY = e.rawY
                            resizeStartW = params!!.width; resizeStartH = params!!.height
                            return true
                        }

                        startX = params!!.x; startY = params!!.y
                        touchX = e.rawX; touchY = e.rawY
                        downLocalX = e.x; downLocalY = e.y
                        dragged = false
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        if (resizing) {
                            val dw = (e.rawX - resizeStartX).toInt()
                            val dh = (e.rawY - resizeStartY).toInt()
                            params!!.width = (resizeStartW + dw).coerceIn(200, 800)
                            params!!.height = (resizeStartH + dh).coerceIn(150, 600)
                            try { wm.updateViewLayout(view, params) } catch (_: Exception) { }
                            return true
                        }
                        if (kotlin.math.abs(e.rawX - touchX) > 8f || kotlin.math.abs(e.rawY - touchY) > 8f) dragged = true
                        params!!.x = startX + (e.rawX - touchX).toInt()
                        params!!.y = startY + (e.rawY - touchY).toInt()
                        try { wm.updateViewLayout(view, params) } catch (_: Exception) { }
                        return true
                    }
                    MotionEvent.ACTION_UP -> {
                        if (resizing) { resizing = false; return true }
                        // Not a drag and landed on the chevron -> flip expanded/compact and resize the window.
                        if (!dragged && view!!.hitTestToggle(downLocalX, downLocalY)) {
                            view!!.toggleExpanded()
                            val (w, h) = view!!.currentSize()
                            params!!.width = w; params!!.height = h
                            try { wm.updateViewLayout(view, params) } catch (_: Exception) { }
                        }
                        return true
                    }
                }
                return false
            }
        })
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel("fps_channel", "FPS Overlay", NotificationManager.IMPORTANCE_LOW)
            (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(ch)
        }
    }
}
