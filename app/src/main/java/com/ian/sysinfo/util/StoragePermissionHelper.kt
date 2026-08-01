package com.ian.sysinfo.util

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.ian.sysinfo.util.tools.IanToolbox
import java.io.File

object StoragePermissionHelper {
    private const val PREFS_NAME = "ian_storage"
    private const val KEY_REQUESTED = "storage_requested"

    fun shouldRequest(context: Context): Boolean {
        return !context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_REQUESTED, false)
    }

    fun markRequested(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_REQUESTED, true).apply()
    }

    fun hasPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            true
        } else {
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun createToolboxDirs() {
        listOf(
            IanToolbox.ROOT,
            IanToolbox.KERNEL_FLASHER,
            IanToolbox.UPSCALE
        ).forEach { dir ->
            File(dir).mkdirs()
        }
    }
}
