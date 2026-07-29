package com.ian.sysinfo.util

import android.content.Context
import com.ian.sysinfo.util.RootUtil
import java.io.File

// ponytail: extract assets, return shell commands, parse build.prop
object BuildPropRunner {

    private const val ASSETS_DIR = "buildprop"

    /** One line in build.prop — property, comment, or blank. */
    data class PropLine(
        val key: String,
        val value: String,
        val raw: String,
        val isComment: Boolean = false,
        val isBlank: Boolean = false,
    )

    /** Read and parse /system/build.prop into structured lines. */
    fun read(context: Context): List<PropLine> {
        val script = extractScript(context, "read.sh") ?: return emptyList()
        val result = RootUtil.exec("sh $script")
        if (!result.isSuccess) return emptyList()
        return result.out.joinToString("\n").lines().map { line ->
            when {
                line.isBlank() -> PropLine("", "", line, isBlank = true)
                line.startsWith("#") -> PropLine("", "", line, isComment = true)
                line.contains("=") -> {
                    val idx = line.indexOf('=')
                    PropLine(line.substring(0, idx), line.substring(idx + 1), line)
                }
                else -> PropLine("", "", line, isComment = true)
            }
        }
    }

    /** Write modified props to /system/build.prop via temp file. */
    fun writeCommand(context: Context, lines: List<PropLine>): String {
        val script = extractScript(context, "write.sh") ?: return "echo 'Script not found'"
        // Write content to a temp file in cache, pass path to shell script
        val tmpFile = File(context.cacheDir, "buildprop_new.tmp")
        tmpFile.writeText(lines.joinToString("\n") { it.raw })
        return "sh $script ${tmpFile.absolutePath}"
    }

    /** Backup command. */
    fun backupCommand(context: Context, dest: String): String {
        val script = extractScript(context, "backup.sh") ?: return "echo 'Script not found'"
        return "sh $script $dest"
    }

    /** Restore command. */
    fun restoreCommand(context: Context, src: String): String {
        val script = extractScript(context, "restore.sh") ?: return "echo 'Script not found'"
        return "sh $script $src"
    }

    /** Check if backup exists. */
    fun backupExists(): Boolean {
        val result = RootUtil.exec("test -f /sdcard/IAN/BuildProp/backup.prop && echo yes || echo no")
        return result.isSuccess && result.out.firstOrNull()?.trim() == "yes"
    }

    private fun extractScript(context: Context, name: String): String? {
        val dir = File(context.cacheDir, "buildprop")
        val out = File(dir, name)
        if (out.exists()) return out.absolutePath
        return try {
            dir.mkdirs()
            context.assets.open("$ASSETS_DIR/$name").use { input ->
                out.outputStream().use { output -> input.copyTo(output) }
            }
            out.setExecutable(true)
            out.absolutePath
        } catch (_: Exception) {
            null
        }
    }
}
