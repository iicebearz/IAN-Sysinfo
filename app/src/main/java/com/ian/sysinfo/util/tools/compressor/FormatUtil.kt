package com.ian.sysinfo.util.tools.compressor

import android.content.Context
import android.text.format.Formatter

// ponytail: use Android stdlib instead of hand-rolled formatter
fun formatSize(context: Context, bytes: Long): String =
    Formatter.formatFileSize(context, bytes)
