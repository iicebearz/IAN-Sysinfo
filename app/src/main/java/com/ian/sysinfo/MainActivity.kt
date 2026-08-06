package com.ian.sysinfo

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.core.app.NotificationCompat
import com.ian.sysinfo.ui.MainScreen
import com.ian.sysinfo.ui.IanTheme
import com.ian.sysinfo.util.StoragePermissionHelper
import com.ian.sysinfo.util.UpdateChecker
import com.ian.sysinfo.util.UpdateResult
import com.ian.sysinfo.util.tools.IanToolbox
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private var showPermissionDialog by mutableStateOf(false)
    private val scope = CoroutineScope(Dispatchers.IO)

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            IanToolbox.ensureDirs()
        }
        StoragePermissionHelper.markRequested(this)
        showPermissionDialog = false
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        createUpdateNotificationChannel()

        if (StoragePermissionHelper.shouldRequest(this)) {
            showPermissionDialog = true
        }

        scope.launch {
            val result = UpdateChecker.check()
            if (result is UpdateResult.Available) {
                showUpdateNotification(result.version)
            }
        }

        setContent {
            IanTheme {
                if (showPermissionDialog) {
                    StoragePermissionDialog(
                        onAllow = {
                            permissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                        },
                        onSkip = {
                            StoragePermissionHelper.markRequested(this@MainActivity)
                            showPermissionDialog = false
                        }
                    )
                }
                MainScreen()
            }
        }
    }

    private fun createUpdateNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                "update_channel",
                "App Updates",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Notifications for app updates"
            }
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    private fun showUpdateNotification(version: String) {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, "update_channel")
            .setSmallIcon(android.R.drawable.ic_menu_manage)
            .setContentTitle("IAN SysInfo update available")
            .setContentText("v$version is ready to install")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()

        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(1001, notification)
    }
}

@Composable
fun StoragePermissionDialog(onAllow: () -> Unit, onSkip: () -> Unit) {
    AlertDialog(
        onDismissRequest = onSkip,
        title = { Text("Storage Access") },
        text = {
            Text("IAN needs storage access to save kernel backups and upscaled images to the IAN-TOOLBOX folder.")
        },
        confirmButton = {
            TextButton(onClick = onAllow) {
                Text("Allow")
            }
        },
        dismissButton = {
            TextButton(onClick = onSkip) {
                Text("Skip")
            }
        }
    )
}
