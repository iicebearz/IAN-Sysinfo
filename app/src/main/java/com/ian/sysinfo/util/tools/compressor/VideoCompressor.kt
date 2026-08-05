package com.ian.sysinfo.util.tools.compressor

import android.content.Context
import android.media.MediaCodecList
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import androidx.media3.common.MimeTypes
import androidx.media3.common.audio.SonicAudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.FrameDropEffect
import androidx.media3.effect.Presentation
import androidx.media3.transformer.AudioEncoderSettings
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultDecoderFactory
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import java.io.File

@OptIn(UnstableApi::class)
class VideoCompressor(private val context: Context) {

    data class VideoInfo(
        val width: Int, val height: Int, val bitrate: Int,
        val audioBitrate: Int, val fps: Float, val mime: String?,
        val duration: Long, val size: Long, val name: String?
    )

    private var activeTransformer: Transformer? = null

    fun getSupportedCodecs(): List<String> {
        val codecs = mutableListOf<String>()
        codecs.add(MimeTypes.VIDEO_H264)
        if (hasEncoder(MimeTypes.VIDEO_H265)) codecs.add(MimeTypes.VIDEO_H265)
        if (hasEncoder(MimeTypes.VIDEO_AV1)) codecs.add(MimeTypes.VIDEO_AV1)
        return codecs
    }

    fun extractVideoInfo(uri: Uri): VideoInfo {
        var width = 0; var height = 0; var bitrate = 0
        var audioBitrate = 0; var fps = 30f; var mime: String? = null
        var duration = 0L; var size = 0L; var name: String? = null

        try {
            context.contentResolver.openFileDescriptor(uri, "r")?.use { size = it.statSize }

            val retriever = MediaMetadataRetriever()
            retriever.setDataSource(context, uri)
            width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
            height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
            val rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            if (rotation == 90 || rotation == 270) { val t = width; width = height; height = t }
            bitrate = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toIntOrNull() ?: 0
            duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            fps = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_CAPTURE_FRAMERATE)?.toFloatOrNull() ?: 0f
            if (fps <= 0f) fps = extractTrackFps(uri) ?: 30f
            if (fps <= 0f) fps = 30f
            retriever.release()

            val extractor = MediaExtractor()
            extractor.setDataSource(context, uri, null)
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val m = fmt.getString(MediaFormat.KEY_MIME)
                if (m?.startsWith("video/") == true) {
                    mime = m
                    if (fmt.containsKey(MediaFormat.KEY_BIT_RATE)) {
                        // already have bitrate from retriever
                    }
                }
                if (m?.startsWith("audio/") == true && fmt.containsKey(MediaFormat.KEY_BIT_RATE)) {
                    audioBitrate = fmt.getInteger(MediaFormat.KEY_BIT_RATE)
                }
            }
            extractor.release()

            val cursor = context.contentResolver.query(uri, null, null, null, null)
            if (cursor != null && cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (idx != -1) name = cursor.getString(idx)
                cursor.close()
            }
        } catch (_: Exception) {}

        return VideoInfo(width, height, bitrate, audioBitrate, fps, mime, duration, size, name)
    }

    fun compress(
        inputUri: Uri,
        config: CompressionConfig,
        info: VideoInfo,
        onProgress: (Float) -> Unit = {},
        onOutputSize: (Long) -> Unit = {},
        onComplete: (Uri, Long) -> Unit,
        onError: (String) -> Unit
    ) {
        val targetMime = config.videoCodec
        val outputHeight = computeOutputHeight(config, info)
        val outputFps = if (config.targetFps > 0 && info.fps >= config.targetFps) config.targetFps else 0

        val targetBitrate = computeTargetBitrate(config, info)
        val audioBitrate = if (config.audioBitrate > 0) config.audioBitrate
            else if (info.audioBitrate > 0) info.audioBitrate else 128_000

        val outputDir = File(context.cacheDir, "compressed_videos")
        outputDir.mkdirs()
        val baseName = info.name?.substringBeforeLast(".") ?: "Compressed_${System.currentTimeMillis()}"
        val outputFile = File(outputDir, "${baseName}_Compressed.mp4")
        if (outputFile.exists()) outputFile.delete()

        val decoderFactory = DefaultDecoderFactory.Builder(context)
            .setEnableDecoderFallback(true).build()

        val encoderFactory = DefaultEncoderFactory.Builder(context)
            .setEnableFallback(true)
            .setRequestedVideoEncoderSettings(
                VideoEncoderSettings.Builder()
                    .setBitrate(targetBitrate)
                    .setBitrateMode(android.media.MediaCodecInfo.EncoderCapabilities.BITRATE_MODE_CBR)
                    .build()
            )
            .setRequestedAudioEncoderSettings(
                AudioEncoderSettings.Builder().setBitrate(audioBitrate).build()
            ).build()

        val transformer = Transformer.Builder(context)
            .setVideoMimeType(targetMime)
            .setAudioMimeType(MimeTypes.AUDIO_AAC)
            .setAssetLoaderFactory(
                androidx.media3.transformer.DefaultAssetLoaderFactory(
                    context, decoderFactory, androidx.media3.common.util.Clock.DEFAULT
                )
            )
            .setEncoderFactory(encoderFactory)
            .addListener(object : Transformer.Listener {
                override fun onCompleted(comp: Composition, result: ExportResult) {
                    val finalSize = outputFile.length()
                    onComplete(Uri.fromFile(outputFile), finalSize)
                }

                override fun onError(comp: Composition, result: ExportResult, exception: ExportException) {
                    onError(exception.localizedMessage ?: "Compression failed")
                }
            }).build()

        activeTransformer = transformer

        val effects = mutableListOf<androidx.media3.common.Effect>()
        if (outputHeight > 0 && outputHeight != info.height) {
            val aspect = if (info.height > 0) info.width.toFloat() / info.height else 16f / 9f
            var w = (outputHeight * aspect).toInt()
            var h = outputHeight
            if (w % 2 != 0) w -= 1
            if (h % 2 != 0) h -= 1
            if (w > 0 && h > 0) {
                effects.add(Presentation.createForWidthAndHeight(w, h, Presentation.LAYOUT_SCALE_TO_FIT))
            }
        }
        if (outputFps > 0 && outputFps.toFloat() < info.fps) {
            effects.add(FrameDropEffect.createSimpleFrameDropEffect(info.fps, outputFps.toFloat()))
        }

        val audioProcessors = if (!config.removeAudio) listOf(SonicAudioProcessor()) else emptyList()
        val editedItem = EditedMediaItem.Builder(androidx.media3.common.MediaItem.fromUri(inputUri))
            .setEffects(androidx.media3.transformer.Effects(audioProcessors, effects))
            .setRemoveAudio(config.removeAudio)
            .build()

        val composition = Composition.Builder(
            listOf(EditedMediaItemSequence(editedItem))
        ).build()

        transformer.start(composition, outputFile.absolutePath)

        // ponytail: polling progress every 200ms, Transformer has no callback-based progress
        Thread {
            while (true) {
                try {
                    val holder = androidx.media3.transformer.ProgressHolder()
                    val state = transformer.getProgress(holder)
                    if (state != Transformer.PROGRESS_STATE_NOT_STARTED) {
                        val p = holder.progress / 100f
                        onProgress(p)
                        if (outputFile.exists()) onOutputSize(outputFile.length())
                    }
                    if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                        Thread.sleep(200)
                    } else break
                } catch (_: Exception) { break }
            }
        }.start()
    }

    fun cancel() {
        activeTransformer?.cancel()
        activeTransformer = null
    }

    private fun computeOutputHeight(config: CompressionConfig, info: VideoInfo): Int {
        if (config.targetResolutionHeight <= 0) return info.height
        if (info.width <= 0 || info.height <= 0) return info.height
        val isVertical = info.height > info.width
        return if (isVertical) {
            val tw = minOf(config.targetResolutionHeight, info.width)
            (tw.toDouble() * info.height / info.width).toInt()
        } else minOf(config.targetResolutionHeight, info.height)
    }

    private fun computeTargetBitrate(config: CompressionConfig, info: VideoInfo): Int {
        if (config.targetSizeMb <= 0f) return info.bitrate
        val dur = info.duration / 1000f
        if (dur <= 0f) return info.bitrate
        val targetBits = config.targetSizeMb * 8f * 1024f * 1024f
        val audioBits = config.audioBitrate.toFloat() * dur
        return ((targetBits - audioBits) / dur).toInt().coerceAtLeast(50_000)
    }

    private fun hasEncoder(mime: String): Boolean {
        try {
            val list = MediaCodecList(MediaCodecList.ALL_CODECS)
            for (info in list.codecInfos) {
                if (!info.isEncoder) continue
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && info.isSoftwareOnly) continue
                if (info.supportedTypes.any { it.equals(mime, ignoreCase = true) }) return true
            }
        } catch (_: Exception) {}
        return false
    }

    private fun extractTrackFps(uri: Uri): Float? {
        try {
            val ext = MediaExtractor()
            ext.setDataSource(context, uri, null)
            for (i in 0 until ext.trackCount) {
                val fmt = ext.getTrackFormat(i)
                if (fmt.getString(MediaFormat.KEY_MIME)?.startsWith("video/") == true) {
                    if (fmt.containsKey(MediaFormat.KEY_FRAME_RATE)) {
                        return try { fmt.getInteger(MediaFormat.KEY_FRAME_RATE).toFloat() }
                        catch (_: Exception) { try { fmt.getFloat(MediaFormat.KEY_FRAME_RATE) } catch (_: Exception) { null } }
                    }
                }
            }
            ext.release()
        } catch (_: Exception) {}
        return null
    }
}
