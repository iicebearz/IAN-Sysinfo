package com.ian.sysinfo.util.tools

import java.io.File

/**
 * Manages /sdcard/IAN-TOOLBOX/ directory structure.
 * ponytail: single entry point for all toolbox paths.
 */
object IanToolbox {
    const val ROOT = "/sdcard/IAN-TOOLBOX"
    const val KERNEL_FLASHER = "$ROOT/kernel-flasher"
    const val COMPRESSION = "$ROOT/compression"
    const val UPSCALE = "$ROOT/upscale"

    fun ensureDirs() {
        listOf(ROOT, KERNEL_FLASHER, COMPRESSION, UPSCALE).forEach { dir ->
            File(dir).mkdirs()
        }
    }
}
