package com.ian.sysinfo.util.tools

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ian.sysinfo.util.tools.compressor.CompressionConfig
import com.ian.sysinfo.util.tools.compressor.CompressionService
import com.ian.sysinfo.util.tools.compressor.formatSize
import com.ian.sysinfo.util.tools.compressor.ImageCompressor
import com.ian.sysinfo.util.tools.compressor.QualityPreset
import com.ian.sysinfo.util.tools.compressor.VideoCompressor

enum class CompressMode { VIDEO, IMAGE }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompressorPage(visible: Boolean, onBack: () -> Unit) {
    if (!visible) return

    val context = LocalContext.current
    var localState by remember { mutableStateOf(CompressorLocalState()) }
    val videoCompressor = remember { VideoCompressor(context) }
    val imageCompressor = remember { ImageCompressor(context) }
    val serviceState by CompressionService.state.collectAsState()

    LaunchedEffect(Unit) {
        localState = localState.copy(supportedCodecs = videoCompressor.getSupportedCodecs())
    }

    // Video picker
    val pickVideo = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            val info = videoCompressor.extractVideoInfo(uri)
            localState = localState.copy(
                selectedUri = uri, mode = CompressMode.VIDEO,
                originalSize = info.size, originalWidth = info.width, originalHeight = info.height,
                originalBitrate = info.bitrate,
                durationMs = info.duration, originalName = info.name, videoInfo = info,
                imageInfo = null, imageConfig = null
            )
        }
    }

    // Image picker
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            val info = imageCompressor.getInfo(uri)
            localState = localState.copy(
                selectedUri = uri, mode = CompressMode.IMAGE,
                originalSize = info.size, originalWidth = info.width, originalHeight = info.height,
                originalName = info.name, imageInfo = info,
                videoInfo = null, originalBitrate = 0, durationMs = 0L,
                imageConfig = ImageCompressor.ImageConfig()
            )
        }
    }

    // Service state
    val isCompressing = serviceState.isCompressing
    val progress = serviceState.progress
    val currentOutputSize = serviceState.currentOutputSize
    val compressedUri = serviceState.compressedUri
    val compressedSize = serviceState.compressedSize
    val savedPercent = serviceState.savedPercent
    val error = serviceState.error

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Compressor") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                },
                actions = {
                    if (compressedUri != null) {
                        IconButton(onClick = {
                            val type = if (localState.mode == CompressMode.IMAGE) "image/*" else "video/mp4"
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                this.type = type
                                putExtra(Intent.EXTRA_STREAM, compressedUri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(intent, "Share"))
                        }) {
                            Icon(Icons.Filled.Share, "Share")
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Mode toggle
            if (localState.selectedUri == null && !isCompressing) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = localState.mode == CompressMode.VIDEO,
                        onClick = { localState = localState.copy(mode = CompressMode.VIDEO) },
                        label = { Text("Video") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = localState.mode == CompressMode.IMAGE,
                        onClick = { localState = localState.copy(mode = CompressMode.IMAGE) },
                        label = { Text("Image") },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // File info card
            if (localState.selectedUri != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                localState.mode.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        Text(localState.originalName ?: "File", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                        Text(
                            "${formatSize(context, localState.originalSize)} · ${localState.originalWidth}x${localState.originalHeight}",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (localState.mode == CompressMode.VIDEO && localState.originalBitrate > 0) {
                            Text("Bitrate: ${localState.originalBitrate / 1000}kbps", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            // Pick file button
            if (localState.selectedUri == null && !isCompressing) {
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        val label = if (localState.mode == CompressMode.VIDEO) "Select a video" else "Select an image"
                        Text(label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(16.dp))
                        Button(onClick = {
                            val req = PickVisualMediaRequest.Builder()
                                .setMediaType(
                                    if (localState.mode == CompressMode.VIDEO) ActivityResultContracts.PickVisualMedia.VideoOnly
                                    else ActivityResultContracts.PickVisualMedia.ImageOnly
                                ).build()
                            if (localState.mode == CompressMode.VIDEO) pickVideo.launch(req) else pickImage.launch(req)
                        }) {
                            Text("Pick ${localState.mode.name}")
                        }
                    }
                }
            } else {
                // Video settings
                if (localState.mode == CompressMode.VIDEO && localState.videoInfo != null) {
                    Text("Quality Preset", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(QualityPreset.HIGH to "High", QualityPreset.MEDIUM to "Medium", QualityPreset.LOW to "Low").forEach { (preset, label) ->
                            FilterChip(
                                selected = localState.activePreset == preset,
                                onClick = {
                                    if (isCompressing) return@FilterChip
                                    val cfg = when (preset) {
                                        QualityPreset.HIGH -> CompressionConfig(targetSizeMb = localState.originalSize * 0.7f / 1024f / 1024f, audioBitrate = 320_000)
                                        QualityPreset.MEDIUM -> CompressionConfig(targetSizeMb = localState.originalSize * 0.4f / 1024f / 1024f, audioBitrate = 192_000)
                                        QualityPreset.LOW -> CompressionConfig(targetSizeMb = localState.originalSize * 0.2f / 1024f / 1024f, audioBitrate = 128_000)
                                        else -> localState.config
                                    }
                                    localState = localState.copy(config = cfg, activePreset = preset)
                                },
                                label = { Text(label) }, enabled = !isCompressing
                            )
                        }
                    }

                    if (localState.supportedCodecs.size > 1) {
                        Text("Codec", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            localState.supportedCodecs.forEach { codec ->
                                val label = when (codec) { "video/avc" -> "H.264"; "video/hevc" -> "H.265"; "video/av01" -> "AV1"; else -> codec }
                                FilterChip(
                                    selected = localState.config.videoCodec == codec,
                                    onClick = { if (!isCompressing) localState = localState.copy(config = localState.config.copy(videoCodec = codec), activePreset = QualityPreset.CUSTOM) },
                                    label = { Text(label) }, enabled = !isCompressing
                                )
                            }
                        }
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Remove audio", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = localState.config.removeAudio,
                            onCheckedChange = { if (!isCompressing) localState = localState.copy(config = localState.config.copy(removeAudio = it), activePreset = QualityPreset.CUSTOM) },
                            enabled = !isCompressing
                        )
                    }
                }

                // Image settings
                if (localState.mode == CompressMode.IMAGE && localState.imageInfo != null) {
                    val imgCfg = localState.imageConfig ?: ImageCompressor.ImageConfig()
                    Text("Quality", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(60 to "Low", 80 to "Medium", 95 to "High").forEach { (q, label) ->
                            FilterChip(
                                selected = imgCfg.quality == q,
                                onClick = { if (!isCompressing) localState = localState.copy(imageConfig = imgCfg.copy(quality = q)) },
                                label = { Text(label) }, enabled = !isCompressing
                            )
                        }
                    }

                    Text("Max Resolution", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1280 to "720p", 1920 to "1080p", 2560 to "1440p").forEach { (size, label) ->
                            FilterChip(
                                selected = imgCfg.maxWidth == size,
                                onClick = { if (!isCompressing) localState = localState.copy(imageConfig = imgCfg.copy(maxWidth = size, maxHeight = size)) },
                                label = { Text(label) }, enabled = !isCompressing
                            )
                        }
                    }
                }

                Spacer(Modifier.weight(1f))

                // Progress
                AnimatedVisibility(visible = isCompressing) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val animatedProgress by animateFloatAsState(targetValue = progress, label = "progress")
                        LinearProgressIndicator(progress = { animatedProgress }, modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)))
                        Text("${(animatedProgress * 100).toInt()}% · ${formatSize(context, currentOutputSize)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                // Error
                if (error != null) {
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.errorContainer, modifier = Modifier.fillMaxWidth()) {
                        Text(error, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(12.dp))
                    }
                }

                // Result
                if (compressedUri != null) {
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Compression complete", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text("${formatSize(context, localState.originalSize)} → ${formatSize(context, compressedSize)} ($savedPercent% saved)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                // Action buttons
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (localState.selectedUri != null && !isCompressing && compressedUri == null) {
                        Button(
                            onClick = {
                                val uri = localState.selectedUri ?: return@Button
                                if (localState.mode == CompressMode.VIDEO) {
                                    val info = localState.videoInfo ?: return@Button
                                    CompressionService.startVideoCompression(context, uri, localState.config, info)
                                } else {
                                    val info = localState.imageInfo ?: return@Button
                                    val cfg = localState.imageConfig ?: ImageCompressor.ImageConfig()
                                    CompressionService.startImageCompression(context, uri, cfg, info)
                                }
                            },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Filled.PlayArrow, null); Spacer(Modifier.width(8.dp)); Text("Compress")
                        }
                    }
                    if (isCompressing) {
                        OutlinedButton(onClick = { CompressionService.cancelCompression(context) }, modifier = Modifier.weight(1f).height(48.dp)) {
                            Icon(Icons.Filled.Close, null); Spacer(Modifier.width(8.dp)); Text("Cancel")
                        }
                    }
                    if (compressedUri != null) {
                        OutlinedButton(onClick = { localState = CompressorLocalState(supportedCodecs = localState.supportedCodecs) }, modifier = Modifier.weight(1f).height(48.dp)) {
                            Text("New File")
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

data class CompressorLocalState(
    val selectedUri: Uri? = null,
    val mode: CompressMode = CompressMode.VIDEO,
    val originalSize: Long = 0L,
    val originalWidth: Int = 0,
    val originalHeight: Int = 0,
    val originalBitrate: Int = 0,
    val durationMs: Long = 0L,
    val originalName: String? = null,
    val videoInfo: VideoCompressor.VideoInfo? = null,
    val imageInfo: ImageCompressor.ImageInfo? = null,
    val config: CompressionConfig = CompressionConfig(),
    val imageConfig: ImageCompressor.ImageConfig? = null,
    val activePreset: QualityPreset = QualityPreset.MEDIUM,
    val supportedCodecs: List<String> = emptyList()
)
