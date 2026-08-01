package com.ian.sysinfo

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.*
import androidx.compose.runtime.*
import com.ian.sysinfo.ui.MainScreen
import com.ian.sysinfo.ui.IanTheme
import com.ian.sysinfo.util.StoragePermissionHelper

class MainActivity : ComponentActivity() {

    private var showPermissionDialog by mutableStateOf(false)

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            StoragePermissionHelper.createToolboxDirs()
        }
        StoragePermissionHelper.markRequested(this)
        showPermissionDialog = false
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (StoragePermissionHelper.shouldRequest(this)) {
            showPermissionDialog = true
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
