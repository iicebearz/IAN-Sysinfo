package com.ian.sysinfo.util.tools.upscale

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.ian.sysinfo.ui.FullScreenTool
import com.ian.sysinfo.ui.PopupButton
import com.ian.sysinfo.util.StoragePermissionHelper
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpscalePage(visible: Boolean, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var mode by remember { mutableStateOf("local") } // "local" or "ai"
    var apiUrl by remember { mutableStateOf("") }
    var apiKey by remember { mutableStateOf("") }
    var apiStatus by remember { mutableStateOf<String?>(null) }
    var checkingApi by remember { mutableStateOf(false) }
    var processing by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf(0f) }
    var resultBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var saved by remember { mutableStateOf(false) }

    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            selectedUri = uri
            resultBitmap = null
            error = null
            saved = false
        }
    }

    FullScreenTool(visible = visible, onDismiss = onBack, title = "Image Upscale") {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Mode selector
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = mode == "local",
                    onClick = { mode = "local" },
                    label = { Text("Local") },
                    modifier = Modifier.weight(1f),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                    )
                )
                FilterChip(
                    selected = mode == "ai",
                    onClick = { mode = "ai" },
                    label = { Text("AI API") },
                    modifier = Modifier.weight(1f),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                    )
                )
            }

            // AI API settings
            if (mode == "ai") {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("API Settings", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        OutlinedTextField(
                            value = apiUrl,
                            onValueChange = { apiUrl = it; apiStatus = null },
                            label = { Text("API URL") },
                            placeholder = { Text("https://api.example.com/upscale") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = apiKey,
                            onValueChange = { apiKey = it; apiStatus = null },
                            label = { Text("API Key") },
                            placeholder = { Text("sk-...") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation()
                        )
                        OutlinedButton(
                            onClick = {
                                if (apiUrl.isBlank()) return@OutlinedButton
                                checkingApi = true
                                scope.launch {
                                    val result = UpscaleProcessor.checkApiKey(apiUrl, apiKey)
                                    apiStatus = result.getOrElse { it.message ?: "Failed" }
                                    checkingApi = false
                                }
                            },
                            enabled = apiUrl.isNotBlank() && !checkingApi,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            if (checkingApi) {
                                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                            }
                            Text("Check API")
                        }
                        if (apiStatus != null) {
                            val isOk = apiStatus!!.contains("valid", ignoreCase = true)
                            Text(
                                apiStatus!!,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isOk) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            // Pick image
            if (selectedUri == null) {
                Box(Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Filled.Image, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(48.dp))
                        Spacer(Modifier.height(12.dp))
                        Text("Select an image to upscale", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = {
                            pickImage.launch(PickVisualMediaRequest.Builder().setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly).build())
                        }) {
                            Icon(Icons.Filled.PhotoLibrary, null); Spacer(Modifier.width(8.dp)); Text("Pick Image")
                        }
                    }
                }
            } else {
                // Preview
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                    Column {
                        AsyncImage(
                            model = if (resultBitmap != null) resultBitmap else selectedUri,
                            contentDescription = null,
                            modifier = Modifier.fillMaxWidth().heightIn(max = 250.dp).clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                if (resultBitmap != null) "Upscaled" else "Original",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(onClick = { selectedUri = null; resultBitmap = null; error = null; saved = false }) {
                                Text("Change")
                            }
                        }
                    }
                }
            }

            // Progress
            AnimatedVisibility(visible = processing) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val animProgress by animateFloatAsState(targetValue = progress, label = "prog")
                    LinearProgressIndicator(
                        progress = { animProgress },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
                    )
                    Text("${(animProgress * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            // Error
            if (error != null) {
                Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f), modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Error, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(error!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            }

            // Saved
            if (saved) {
                Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.CheckCircle, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Saved to Pictures/IAN-TOOLBOX/upscale", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            // Actions
            if (selectedUri != null && !processing) {
                PopupButton(
                    text = if (resultBitmap != null) "Upscale Again" else "Start Upscale",
                    onClick = {
                        if (mode == "ai" && apiUrl.isBlank()) return@PopupButton
                        processing = true
                        progress = 0f
                        error = null
                        resultBitmap = null
                        saved = false
                        scope.launch {
                            try {
                                val result = if (mode == "local") {
                                    UpscaleProcessor.enhanceLocal(context, selectedUri!!, onProgress = { progress = it })
                                } else {
                                    UpscaleProcessor.enhanceWithApi(context, selectedUri!!, apiUrl, apiKey, onProgress = { progress = it })
                                }
                                if (result != null) {
                                    resultBitmap = result
                                } else {
                                    error = "Failed to process image"
                                }
                            } catch (e: Exception) {
                                error = e.message ?: "Unknown error"
                            }
                            processing = false
                        }
                    }
                )
            }

            // Save button
            if (resultBitmap != null && !processing) {
                if (!StoragePermissionHelper.hasPermission(context)) {
                    Text(
                        "Storage permission not granted. Cannot save.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                } else {
                    PopupButton(
                        text = if (saved) "Saved!" else "Save to Gallery",
                        onClick = {
                            scope.launch {
                                saved = UpscaleProcessor.saveToGallery(context, resultBitmap!!)
                            }
                        }
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}
