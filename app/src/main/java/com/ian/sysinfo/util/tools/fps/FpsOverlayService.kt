package com.ian.sysinfo.util.tools.fps

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.ComposeView
import androidx.core.app.NotificationCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.ian.sysinfo.MainActivity
import com.ian.sysinfo.R
import kotlinx.coroutines.*

class FpsOverlayService : Service(), LifecycleOwner, SavedStateRegistryOwner {

    private inner class ServiceLifecycleOwner : LifecycleOwner, SavedStateRegistryOwner {
        val lifecycleRegistry = LifecycleRegistry(this)
        val savedStateRegistryController = SavedStateRegistryController.create(this)

        override val lifecycle: Lifecycle get() = lifecycleRegistry
        override val savedStateRegistry: SavedStateRegistry
            get() = savedStateRegistryController.savedStateRegistry

        fun onCreate() {
            savedStateRegistryController.performRestore(null)
            lifecycleRegistry.currentState = Lifecycle.State.CREATED
        }

        fun onStart() {
            lifecycleRegistry.currentState = Lifecycle.State.STARTED
        }

        fun onResume() {
            lifecycleRegistry.currentState = Lifecycle.State.RESUMED
        }

        fun onDestroy() {
            lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
        }
    }

    companion object {
        private const val CHANNEL_ID = "fps_overlay"
        private const val NOTIF_ID = 2001
        private const val ACTION_STOP = "stop_overlay"

        fun start(context: Context) {
            val intent = Intent(context, FpsOverlayService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, FpsOverlayService::class.java))
        }
    }

    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private lateinit var lifecycleOwner: ServiceLifecycleOwner
    private lateinit var windowManager: WindowManager
    private lateinit var prefs: FpsOverlayPrefs

    private var overlayView: ComposeView? = null
    private val metrics = mutableStateOf(FpsMetricsReader.readMetrics())
    private val config = mutableStateOf(OverlayConfig())

    private val layoutParams = WindowManager.LayoutParams().apply {
        width = WindowManager.LayoutParams.WRAP_CONTENT
        height = WindowManager.LayoutParams.WRAP_CONTENT
        type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }
        flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
        format = PixelFormat.TRANSLUCENT
        gravity = Gravity.TOP or Gravity.START
    }

    override val lifecycle: Lifecycle get() = lifecycleOwner.lifecycle
    override val savedStateRegistry: SavedStateRegistry
        get() = lifecycleOwner.savedStateRegistry

    override fun onBind(intent: Intent?): IBinder = Binder()

    override fun onCreate() {
        super.onCreate()
        lifecycleOwner = ServiceLifecycleOwner()
        lifecycleOwner.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        prefs = FpsOverlayPrefs(this)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        startForeground(NOTIF_ID, createNotification())
        lifecycleOwner.onStart()
        config.value = prefs.loadConfig().copy(isRunning = true)
        prefs.saveConfig(config.value)
        showOverlay()
        startMetricsCollection()

        return START_STICKY
    }

    override fun onDestroy() {
        lifecycleOwner.onDestroy()
        hideOverlay()
        scope.cancel()
        config.value = config.value.copy(isRunning = false)
        prefs.saveConfig(config.value)
        super.onDestroy()
    }

    private fun showOverlay() {
        if (overlayView != null) return

        val isLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val (savedX, savedY) = prefs.getPosition(isLandscape)
        layoutParams.x = savedX
        layoutParams.y = savedY

        val composeView = ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@FpsOverlayService)
            setViewTreeSavedStateRegistryOwner(this@FpsOverlayService)
            setContent {
                OverlayContent(
                    config = config.value,
                    metrics = metrics.value
                )
            }
        }

        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f

        composeView.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = layoutParams.x
                    initialY = layoutParams.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    layoutParams.x = initialX + (event.rawX - initialTouchX).toInt()
                    layoutParams.y = initialY + (event.rawY - initialTouchY).toInt()
                    try {
                        windowManager.updateViewLayout(composeView, layoutParams)
                    } catch (_: Exception) {}
                    true
                }
                MotionEvent.ACTION_UP -> {
                    val isLandscape2 = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
                    prefs.savePosition(isLandscape2, layoutParams.x, layoutParams.y)
                    true
                }
                else -> false
            }
        }

        windowManager.addView(composeView, layoutParams)
        overlayView = composeView
        lifecycleOwner.onResume()
    }

    private fun hideOverlay() {
        overlayView?.let {
            try {
                windowManager.removeView(it)
            } catch (_: Exception) {}
        }
        overlayView = null
    }

    private fun startMetricsCollection() {
        scope.launch {
            while (isActive) {
                metrics.value = FpsMetricsReader.readMetrics()
                overlayView?.setContent {
                    OverlayContent(
                        config = config.value,
                        metrics = metrics.value
                    )
                }
                delay(1000)
            }
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "FPS Overlay",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows FPS overlay is running"
            }
            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }
    }

    private fun createNotification(): android.app.Notification {
        val pendingIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this, 0,
            Intent(this, FpsOverlayService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("FPS Overlay Active")
            .setContentText("Monitoring performance metrics")
            .setContentIntent(pendingIntent)
            .addAction(R.mipmap.ic_launcher, "Stop", stopIntent)
            .setOngoing(true)
            .build()
    }
}
