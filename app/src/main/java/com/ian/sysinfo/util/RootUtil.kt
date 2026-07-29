package com.ian.sysinfo.util

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.topjohnwu.superuser.Shell

// ponytail: Compose-backed state so Dashboard recomposes when root check completes.
object RootUtil {
    var isRooted by mutableStateOf(false)
        private set

    var rootStatus by mutableStateOf("Checking...")
        private set

    fun init() {
        Shell.getShell { shell ->
            isRooted = shell.isRoot
            rootStatus = if (isRooted) "Rooted" else "No Root"
        }
    }

    fun exec(cmd: String): Shell.Result = Shell.cmd(cmd).exec()

    fun execOrNull(cmd: String): String? {
        val result = Shell.cmd(cmd).exec()
        return if (result.isSuccess) result.out.joinToString("\n").trim().ifEmpty { null } else null
    }

    fun writeSysfs(path: String, value: Any): Boolean {
        val result = Shell.cmd("echo '$value' > '$path'").exec()
        return result.isSuccess
    }

    fun readSysfs(path: String): String? {
        val result = Shell.cmd("cat $path").exec()
        return if (result.isSuccess) result.out.joinToString("\n").trim().ifEmpty { null } else null
    }

    fun testFile(path: String): Boolean {
        val result = Shell.cmd("test -f $path && echo exists || echo no").exec()
        return result.isSuccess && result.out.firstOrNull()?.trim() == "exists"
    }
}
