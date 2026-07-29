package com.ian.sysinfo.util.tools

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ian.sysinfo.ui.FullScreenTool
import com.ian.sysinfo.ui.PopupButton
import com.ian.sysinfo.util.FPSOverlayService

fun fpsOverlayTool(deps: ToolDeps): ToolDef = ToolDef(
    icon = Icons.Filled.Speed,
    title = "FPS Overlay",
    subtitle = "On-screen frame rate monitor",
    popupTitle = "FPS Overlay",
    popupOptions = emptyList()
)

@Composable
fun FPSOverlayPage(visible: Boolean, onBack: () -> Unit) {
    val context = LocalContext.current
    var isRunning by remember { mutableStateOf(FPSOverlayService.instance != null) }
    var hasOverlayPerm by remember { mutableStateOf(Settings.canDrawOverlays(context)) }

    DisposableEffect(Unit) {
        val conn = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, service: IBinder?) {}
            override fun onServiceDisconnected(name: ComponentName?) { isRunning = false }
        }
        context.bindService(Intent(context, FPSOverlayService::class.java), conn, Context.BIND_AUTO_CREATE)
        onDispose { context.unbindService(conn) }
    }

    FullScreenTool(visible = visible, onDismiss = onBack, title = "FPS Overlay") {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("On-screen frame rate monitor overlay.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

            if (!hasOverlayPerm) {
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text("Overlay permission required", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.height(4.dp))
                        Text("Grant 'Display over other apps' to show FPS overlay.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(8.dp))
                        PopupButton("Grant Permission") {
                            context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION).apply {
                                data = android.net.Uri.parse("package:${context.packageName}")
                            })
                        }
                    }
                }
            }

            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(12.dp)) {
                Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Status", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(if (isRunning) "Running" else "Stopped", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = if (isRunning) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PopupButton(
                    text = if (isRunning) "Stop Overlay" else "Start Overlay",
                    onClick = {
                        if (isRunning) {
                            context.stopService(Intent(context, FPSOverlayService::class.java))
                            isRunning = false
                        } else if (hasOverlayPerm) {
                            context.startForegroundService(Intent(context, FPSOverlayService::class.java))
                            isRunning = true
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            if (!isRunning && hasOverlayPerm) {
                Text("Tap Start to begin. Double-tap the overlay to close it. Drag to reposition.",
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            PopupButton("Close", onClick = onBack)
        }
    }
}
