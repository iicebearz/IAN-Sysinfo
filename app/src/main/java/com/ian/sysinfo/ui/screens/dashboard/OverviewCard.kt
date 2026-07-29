package com.ian.sysinfo.ui.screens.dashboard

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import com.ian.sysinfo.util.RootUtil
import com.ian.sysinfo.util.SystemInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val PREFS_NAME = "ian_overview_prefs"
private const val KEY_CUSTOM_ICON_URI = "custom_icon_uri"

private fun loadSavedIconUri(context: Context): Uri? =
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .getString(KEY_CUSTOM_ICON_URI, null)?.let { Uri.parse(it) }

private fun saveIconUri(context: Context, uri: Uri?) {
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
        if (uri == null) remove(KEY_CUSTOM_ICON_URI) else putString(KEY_CUSTOM_ICON_URI, uri.toString())
    }
}

fun overviewCard(sys: SystemInfo): DashboardSectionDef = DashboardSectionDef(
    key = "overview",
    label = "Overview",
    icon = Icons.Filled.Info,
    span = SectionSpan.Full
) {
    OverviewContent(sys)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun OverviewContent(sys: SystemInfo) {
    val context = LocalContext.current
    var iconUri by remember { mutableStateOf(loadSavedIconUri(context)) }
    var iconBitmap by remember { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(iconUri) {
        iconBitmap = iconUri?.let { uri ->
            withContext(Dispatchers.IO) {
                try {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        BitmapFactory.decodeStream(input, null, options)
                        input.close()

                        options.inSampleSize = calculateInSampleSize(options, 200, 200)
                        options.inJustDecodeBounds = false

                        context.contentResolver.openInputStream(uri)?.use { input2 ->
                            BitmapFactory.decodeStream(input2, null, options)?.asImageBitmap()
                        }
                    }
                } catch (_: Exception) { null }
            }
        }
    }

    val pickImage = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) { }
            saveIconUri(context, uri)
            iconUri = uri
        }
    }

    DashboardCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                    .combinedClickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            pickImage.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onLongClick = {
                            saveIconUri(context, null)
                            iconUri = null
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                val bitmap = iconBitmap
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = "Custom icon",
                        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp)),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Icon(
                        Icons.Filled.Android,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(48.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    sys.model,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                InfoRow("Android", sys.androidVersion)
                InfoRow("API", "Level ${sys.androidVersion.split("(").last().removeSuffix(")")}")
                InfoRow("Device", sys.device)
                InfoRow("Kernel", sys.kernel.take(20) + if (sys.kernel.length > 20) "..." else "")
                InfoRow("Uptime", sys.uptime)
                InfoRow("Deep Sleep", sys.deepSleepTime)
                InfoRow("Root", RootUtil.rootStatus)
            }
        }

        Spacer(Modifier.height(8.dp))
        Text(
            "Tap icon to change \u00b7 long-press to reset",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
        )
    }
}

private fun calculateInSampleSize(options: BitmapFactory.Options, reqWidth: Int, reqHeight: Int): Int {
    val (height, width) = options.outHeight to options.outWidth
    var inSampleSize = 1
    if (height > reqHeight || width > reqWidth) {
        val halfHeight = height / 2
        val halfWidth = width / 2
        while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
            inSampleSize *= 2
        }
    }
    return inSampleSize
}
