package com.ian.sysinfo.util.tools.compressor

import androidx.media3.common.MimeTypes

data class CompressionConfig(
    val targetSizeMb: Float = 10f,
    val videoCodec: String = MimeTypes.VIDEO_H265,
    val targetResolutionHeight: Int = 0,
    val targetFps: Int = 0,
    val audioBitrate: Int = 192_000,
    val removeAudio: Boolean = false,
    val audioVolume: Float = 1.0f
)
