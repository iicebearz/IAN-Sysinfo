package com.ian.sysinfo.util.tools.compressor

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Binder
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.ian.sysinfo.MainActivity
import com.ian.sysinfo.R
import java.io.File
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class CompressionService : Service() {

    companion object {
        private const val CHANNEL_PROGRESS = "compression_progress"
        private const val CHANNEL_RESULT = "compression_result"
        private const val NOTIF_ID_PROGRESS = 1001
        private const val NOTIF_ID_COMPLETE = 1002
        private const val NOTIF_ID_ERROR = 1003

        private val _state = MutableStateFlow(CompressionServiceState())
        val state: StateFlow<CompressionServiceState> = _state.asStateFlow()

        fun startVideoCompression(context: Context, inputUri: Uri, config: CompressionConfig, info: VideoCompressor.VideoInfo) {
            val intent = Intent(context, CompressionService::class.java).apply {
                action = ACTION_COMPRESS_VIDEO
                putExtra(EXTRA_INPUT_URI, inputUri.toString())
                putExtra(EXTRA_CONFIG_CODEC, config.videoCodec)
                putExtra(EXTRA_CONFIG_SIZE, config.targetSizeMb)
                putExtra(EXTRA_CONFIG_HEIGHT, config.targetResolutionHeight)
                putExtra(EXTRA_CONFIG_FPS, config.targetFps)
                putExtra(EXTRA_CONFIG_AUDIO_BITRATE, config.audioBitrate)
                putExtra(EXTRA_CONFIG_REMOVE_AUDIO, config.removeAudio)
                putExtra(EXTRA_CONFIG_AUDIO_VOLUME, config.audioVolume)
                putExtra(EXTRA_INFO_WIDTH, info.width)
                putExtra(EXTRA_INFO_HEIGHT, info.height)
                putExtra(EXTRA_INFO_BITRATE, info.bitrate)
                putExtra(EXTRA_INFO_AUDIO_BITRATE, info.audioBitrate)
                putExtra(EXTRA_INFO_FPS, info.fps)
                putExtra(EXTRA_INFO_MIME, info.mime)
                putExtra(EXTRA_INFO_DURATION, info.duration)
                putExtra(EXTRA_INFO_SIZE, info.size)
                putExtra(EXTRA_INFO_NAME, info.name)
            }
            startService(intent, context)
        }

        fun startImageCompression(context: Context, inputUri: Uri, config: ImageCompressor.ImageConfig, info: ImageCompressor.ImageInfo) {
            val intent = Intent(context, CompressionService::class.java).apply {
                action = ACTION_COMPRESS_IMAGE
                putExtra(EXTRA_INPUT_URI, inputUri.toString())
                putExtra(EXTRA_IMG_QUALITY, config.quality)
                putExtra(EXTRA_IMG_MAX_WIDTH, config.maxWidth)
                putExtra(EXTRA_IMG_MAX_HEIGHT, config.maxHeight)
                putExtra(EXTRA_IMG_WIDTH, info.width)
                putExtra(EXTRA_IMG_HEIGHT, info.height)
                putExtra(EXTRA_IMG_SIZE, info.size)
                putExtra(EXTRA_IMG_NAME, info.name)
                putExtra(EXTRA_IMG_MIME, info.mime)
            }
            startService(intent, context)
        }

        fun cancelCompression(context: Context) {
            context.stopService(Intent(context, CompressionService::class.java))
            _state.value = CompressionServiceState()
        }

        private fun startService(intent: Intent, context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var videoCompressor: VideoCompressor? = null
    private var imageCompressor: ImageCompressor? = null

    override fun onBind(intent: Intent?): IBinder = Binder()

    override fun onCreate() {
        super.onCreate()
        videoCompressor = VideoCompressor(this)
        imageCompressor = ImageCompressor(this)
        createNotificationChannels()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_COMPRESS_VIDEO -> handleVideoCompress(intent)
            ACTION_COMPRESS_IMAGE -> handleImageCompress(intent)
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        videoCompressor?.cancel()
        scope.cancel()
        listOf("compressed_videos", "compressed_images").forEach { dir ->
            File(cacheDir, dir).deleteRecursively()
        }
    }

    // ── Video compression ──

    private fun handleVideoCompress(intent: Intent) {
        val inputUri = Uri.parse(intent.getStringExtra(EXTRA_INPUT_URI))
        val config = CompressionConfig(
            videoCodec = intent.getStringExtra(EXTRA_CONFIG_CODEC) ?: "video/hevc",
            targetSizeMb = intent.getDoubleExtra(EXTRA_CONFIG_SIZE, 10.0).toFloat(),
            targetResolutionHeight = intent.getIntExtra(EXTRA_CONFIG_HEIGHT, 0),
            targetFps = intent.getIntExtra(EXTRA_CONFIG_FPS, 0),
            audioBitrate = intent.getIntExtra(EXTRA_CONFIG_AUDIO_BITRATE, 192_000),
            removeAudio = intent.getBooleanExtra(EXTRA_CONFIG_REMOVE_AUDIO, false),
            audioVolume = intent.getFloatExtra(EXTRA_CONFIG_AUDIO_VOLUME, 1f)
        )
        val info = VideoCompressor.VideoInfo(
            width = intent.getIntExtra(EXTRA_INFO_WIDTH, 0),
            height = intent.getIntExtra(EXTRA_INFO_HEIGHT, 0),
            bitrate = intent.getIntExtra(EXTRA_INFO_BITRATE, 0),
            audioBitrate = intent.getIntExtra(EXTRA_INFO_AUDIO_BITRATE, 0),
            fps = intent.getFloatExtra(EXTRA_INFO_FPS, 30f),
            mime = intent.getStringExtra(EXTRA_INFO_MIME),
            duration = intent.getLongExtra(EXTRA_INFO_DURATION, 0),
            size = intent.getLongExtra(EXTRA_INFO_SIZE, 0),
            name = intent.getStringExtra(EXTRA_INFO_NAME)
        )

        startForeground(NOTIF_ID_PROGRESS, buildProgressNotification(0f, info.name, TYPE_VIDEO))
        _state.value = CompressionServiceState(isCompressing = true, inputName = info.name, inputSize = info.size, type = TYPE_VIDEO)

        videoCompressor?.compress(
            inputUri = inputUri, config = config, info = info,
            onProgress = { p ->
                _state.value = _state.value.copy(progress = p)
                updateProgressNotification(p, _state.value.inputName, TYPE_VIDEO)
            },
            onOutputSize = { s -> _state.value = _state.value.copy(currentOutputSize = s) },
            onComplete = { uri, size ->
                val pct = if (info.size > 0) ((info.size - size) * 100 / info.size).toInt() else 0
                _state.value = _state.value.copy(isCompressing = false, progress = 1f, compressedUri = uri, compressedSize = size, savedPercent = pct)
                showCompleteNotification(info.name, info.size, size, pct, TYPE_VIDEO)
                stopForeground(STOP_FOREGROUND_DETACH)
                stopSelf()
            },
            onError = { err ->
                _state.value = _state.value.copy(isCompressing = false, error = err)
                showErrorNotification(err, TYPE_VIDEO)
                stopForeground(STOP_FOREGROUND_DETACH)
                stopSelf()
            }
        )
    }

    // ── Image compression ──

    private fun handleImageCompress(intent: Intent) {
        val inputUri = Uri.parse(intent.getStringExtra(EXTRA_INPUT_URI))
        val config = ImageCompressor.ImageConfig(
            quality = intent.getIntExtra(EXTRA_IMG_QUALITY, 80),
            maxWidth = intent.getIntExtra(EXTRA_IMG_MAX_WIDTH, 1920),
            maxHeight = intent.getIntExtra(EXTRA_IMG_MAX_HEIGHT, 1920)
        )
        val info = ImageCompressor.ImageInfo(
            width = intent.getIntExtra(EXTRA_IMG_WIDTH, 0),
            height = intent.getIntExtra(EXTRA_IMG_HEIGHT, 0),
            size = intent.getLongExtra(EXTRA_IMG_SIZE, 0),
            mime = intent.getStringExtra(EXTRA_IMG_MIME),
            name = intent.getStringExtra(EXTRA_IMG_NAME)
        )

        startForeground(NOTIF_ID_PROGRESS, buildProgressNotification(0f, info.name, TYPE_IMAGE))
        _state.value = CompressionServiceState(isCompressing = true, inputName = info.name, inputSize = info.size, type = TYPE_IMAGE)

        scope.launch(Dispatchers.IO) {
            imageCompressor?.compress(
                uri = inputUri, config = config,
                onComplete = { uri, size ->
                    val pct = if (info.size > 0) ((info.size - size) * 100 / info.size).toInt() else 0
                    _state.value = _state.value.copy(isCompressing = false, progress = 1f, compressedUri = uri, compressedSize = size, savedPercent = pct)
                    showCompleteNotification(info.name, info.size, size, pct, TYPE_IMAGE)
                    stopForeground(STOP_FOREGROUND_DETACH)
                    stopSelf()
                },
                onError = { err ->
                    _state.value = _state.value.copy(isCompressing = false, error = err)
                    showErrorNotification(err, TYPE_IMAGE)
                    stopForeground(STOP_FOREGROUND_DETACH)
                    stopSelf()
                }
            )
        }
    }

    // ── Notifications ──

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_PROGRESS, "Compression Progress", NotificationManager.IMPORTANCE_LOW)
                    .apply { description = "Shows compression progress" }
            )
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_RESULT, "Compression Result", NotificationManager.IMPORTANCE_HIGH)
                    .apply { description = "Shows compression completion or failure" }
            )
        }
    }

    private fun buildProgressNotification(progress: Float, name: String?, type: String): android.app.Notification {
        val title = if (type == TYPE_IMAGE) "Compressing image..." else "Compressing video..."
        val pendingIntent = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        return NotificationCompat.Builder(this, CHANNEL_PROGRESS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(name ?: "Processing")
            .setProgress(100, (progress * 100).toInt(), false)
            .setOngoing(true)
            .setContentIntent(pendingIntent)
            .build()
    }

    private fun updateProgressNotification(progress: Float, name: String?, type: String) {
        getSystemService(NotificationManager::class.java).notify(NOTIF_ID_PROGRESS, buildProgressNotification(progress, name, type))
    }

    private fun showCompleteNotification(name: String?, originalSize: Long, compressedSize: Long, savedPercent: Int, type: String) {
        val label = if (type == TYPE_IMAGE) "Image" else "Video"
        val pendingIntent = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notif = NotificationCompat.Builder(this, CHANNEL_RESULT)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("$label compression complete")
            .setContentText("${formatSize(this, originalSize)} → ${formatSize(this, compressedSize)} ($savedPercent% saved)")
            .setStyle(NotificationCompat.BigTextStyle().bigText(
                "${name ?: label}\n${formatSize(this, originalSize)} → ${formatSize(this, compressedSize)}\nSaved: ${formatSize(this, originalSize - compressedSize)} ($savedPercent%)"
            ))
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()
        getSystemService(NotificationManager::class.java).notify(NOTIF_ID_COMPLETE, notif)
    }

    private fun showErrorNotification(error: String, type: String) {
        val label = if (type == TYPE_IMAGE) "Image" else "Video"
        val pendingIntent = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notif = NotificationCompat.Builder(this, CHANNEL_RESULT)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("$label compression failed")
            .setContentText(error)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()
        getSystemService(NotificationManager::class.java).notify(NOTIF_ID_ERROR, notif)
    }


}

private const val ACTION_COMPRESS_VIDEO = "compress_video"
private const val ACTION_COMPRESS_IMAGE = "compress_image"
private const val TYPE_VIDEO = "video"
private const val TYPE_IMAGE = "image"

private const val EXTRA_INPUT_URI = "input_uri"
private const val EXTRA_CONFIG_CODEC = "config_codec"
private const val EXTRA_CONFIG_SIZE = "config_size"
private const val EXTRA_CONFIG_HEIGHT = "config_height"
private const val EXTRA_CONFIG_FPS = "config_fps"
private const val EXTRA_CONFIG_AUDIO_BITRATE = "config_audio_bitrate"
private const val EXTRA_CONFIG_REMOVE_AUDIO = "config_remove_audio"
private const val EXTRA_CONFIG_AUDIO_VOLUME = "config_audio_volume"
private const val EXTRA_INFO_WIDTH = "info_width"
private const val EXTRA_INFO_HEIGHT = "info_height"
private const val EXTRA_INFO_BITRATE = "info_bitrate"
private const val EXTRA_INFO_AUDIO_BITRATE = "info_audio_bitrate"
private const val EXTRA_INFO_FPS = "info_fps"
private const val EXTRA_INFO_MIME = "info_mime"
private const val EXTRA_INFO_DURATION = "info_duration"
private const val EXTRA_INFO_SIZE = "info_size"
private const val EXTRA_INFO_NAME = "info_name"

private const val EXTRA_IMG_QUALITY = "img_quality"
private const val EXTRA_IMG_MAX_WIDTH = "img_max_width"
private const val EXTRA_IMG_MAX_HEIGHT = "img_max_height"
private const val EXTRA_IMG_WIDTH = "img_width"
private const val EXTRA_IMG_HEIGHT = "img_height"
private const val EXTRA_IMG_SIZE = "img_size"
private const val EXTRA_IMG_NAME = "img_name"
private const val EXTRA_IMG_MIME = "img_mime"

data class CompressionServiceState(
    val isCompressing: Boolean = false,
    val type: String = TYPE_VIDEO,
    val progress: Float = 0f,
    val currentOutputSize: Long = 0L,
    val compressedUri: Uri? = null,
    val compressedSize: Long = 0L,
    val savedPercent: Int = 0,
    val error: String? = null,
    val inputName: String? = null,
    val inputSize: Long = 0L
)
