package com.ian.sysinfo.util.tools.playintegrity

import android.content.Context
import android.content.SharedPreferences

object PlayIntegrityPrefs {
    private const val PREFS_NAME = "play_integrity_prefs"
    private const val KEY_SERVER_URL = "server_url"
    private const val KEY_USE_LOCAL_NONCE = "use_local_nonce"

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getServerUrl(context: Context): String =
        prefs(context).getString(KEY_SERVER_URL, "") ?: ""

    fun setServerUrl(context: Context, url: String) {
        prefs(context).edit().putString(KEY_SERVER_URL, url).apply()
    }

    fun getUseLocalNonce(context: Context): Boolean =
        prefs(context).getBoolean(KEY_USE_LOCAL_NONCE, true)

    fun setUseLocalNonce(context: Context, useLocal: Boolean) {
        prefs(context).edit().putBoolean(KEY_USE_LOCAL_NONCE, useLocal).apply()
    }
}
