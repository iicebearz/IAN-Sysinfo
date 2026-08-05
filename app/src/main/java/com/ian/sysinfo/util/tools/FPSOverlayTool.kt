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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ian.sysinfo.ui.FullScreenTool
import com.ian.sysinfo.ui.PopupButton
import com.ian.sysinfo.util.components.InfoCard
import com.ian.sysinfo.util.components.StatusDot
import com.ian.sysinfo.util.components.ToggleRow
import com.ian.sysinfo.util.tools.fpsoverlay.FPSOverlayService
import com.ian.sysinfo.util.tools.fpsoverlay.OverlaySettings

fun fpsOverlayTool(deps: ToolDeps): ToolDef = ToolDef(
    icon = Icons.Filled.Speed,
    title = "FPS Overlay",
    subtitle = "FPS, CPU, GPU, temp & RAM overlay",
    popupTitle = "FPS Overlay",
    popupOptions = emptyList()
)

@Composable
fun FPSOverlayPage(visible: Boolean, onBack: () -> Unit) {
    val context = LocalContext.current
    var isRunning by remember { mutableStateOf(FPSOverlayService.instance != null) }
    var hasOverlayPerm by remember { mutableStateOf(Settings.canDrawOverlays(context)) }

    var showCpu by remember { mutableStateOf(OverlaySettings.showCpu(context)) }
    var showGpu by remember { mutableStateOf(OverlaySettings.showGpu(context)) }
    var showTemp by remember { mutableStateOf(OverlaySettings.showTemp(context)) }
    var showRam by remember { mutableStateOf(OverlaySettings.showRam(context)) }
    var showGraph by remember { mutableStateOf(OverlaySettings.showGraph(context)) }
    var onlyInGames by remember { mutableStateOf(OverlaySettings.onlyShowInGames(context)) }

    DisposableEffect(Unit) {
        val conn = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
                isRunning = true
            }
            override fun onServiceDisconnected(name: ComponentName?) {
                isRunning = false
            }
        }
        context.bindService(Intent(context, FPSOverlayService::class.java), conn, Context.BIND_AUTO_CREATE)
        onDispose { context.unbindService(conn) }
    }

    val restartOverlayIfRunning = remember(isRunning) {
        {
            if (isRunning) {
                context.stopService(Intent(context, FPSOverlayService::class.java))
                context.startForegroundService(Intent(context, FPSOverlayService::class.java))
            }
        }
    }

    FullScreenTool(visible = visible, onDismiss = onBack, title = "FPS Overlay") {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 4.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                "Overlay ringan untuk memantau performa game: FPS, kestabilan frame time, beban CPU/GPU, suhu perangkat, dan penggunaan RAM. Semua pembacaan menggunakan akses root agar hasil FPS akurat langsung dari compositor sistem, bukan estimasi.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (!hasOverlayPerm) {
                InfoCard(
                    title = "Izin overlay diperlukan",
                    body = "Aktifkan 'Tampil di atas aplikasi lain' agar overlay FPS bisa muncul.",
                    isError = true
                ) {
                    PopupButton("Grant Permission") {
                        context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION).apply {
                            data = android.net.Uri.parse("package:${context.packageName}")
                        })
                    }
                }
            }

            // -- Status card --
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("Status", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                if (isRunning) "Aktif" else "Tidak aktif",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isRunning) Color(0xFF4CAF50) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusDot(isRunning)
                    }
                    Spacer(Modifier.height(12.dp))
                    PopupButton(
                        text = if (isRunning) "Stop Overlay" else "Start Overlay",
                        onClick = {
                            if (isRunning) {
                                context.stopService(Intent(context, FPSOverlayService::class.java))
                            } else if (hasOverlayPerm) {
                                context.startForegroundService(Intent(context, FPSOverlayService::class.java))
                                isRunning = true
                            }
                        }
                    )
                }
            }

            // -- Game detection card --
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(horizontal = 12.dp)) {
                    Text(
                        "Deteksi Game",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 12.dp, start = 4.dp, bottom = 4.dp)
                    )
                    ToggleRow(
                        "Hanya Tampil Saat Main Game",
                        "Overlay otomatis sembunyi di luar game (home, chat, dll) dan muncul begitu game terdeteksi",
                        onlyInGames,
                        isLast = true
                    ) {
                        onlyInGames = it; OverlaySettings.setOnlyShowInGames(context, it); restartOverlayIfRunning()
                    }
                    Text(
                        "Deteksi memakai kategori resmi aplikasi (Game di Play Store) dan dikonfirmasi ulang lewat lapisan render SurfaceView milik aplikasi tersebut — jadi game indie/sideload yang tidak diberi label 'Game' pun tetap terdeteksi begitu mulai merender frame.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 12.dp, top = 2.dp)
                    )
                }
            }

            // -- Display options card --
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                    Text(
                        "Tampilkan di overlay",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 12.dp, start = 4.dp, bottom = 4.dp)
                    )
                    ToggleRow("Grafik Frame Time", "Kestabilan jeda antar bingkai", showGraph) {
                        showGraph = it; OverlaySettings.setShowGraph(context, it); restartOverlayIfRunning()
                    }
                    ToggleRow("CPU", "Beban & clock speed prosesor", showCpu) {
                        showCpu = it; OverlaySettings.setShowCpu(context, it); restartOverlayIfRunning()
                    }
                    ToggleRow("GPU", "Beban & clock speed pengolah grafis", showGpu) {
                        showGpu = it; OverlaySettings.setShowGpu(context, it); restartOverlayIfRunning()
                    }
                    ToggleRow("Suhu Perangkat", "Temperatur baterai saat ini", showTemp) {
                        showTemp = it; OverlaySettings.setShowTemp(context, it); restartOverlayIfRunning()
                    }
                    ToggleRow("RAM", "Memori terpakai / total", showRam, isLast = true) {
                        showRam = it; OverlaySettings.setShowRam(context, it); restartOverlayIfRunning()
                    }
                }
            }

            Text(
                "Tips: Tap dua kali pada overlay untuk menutupnya. Seret untuk memindahkan posisi.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
