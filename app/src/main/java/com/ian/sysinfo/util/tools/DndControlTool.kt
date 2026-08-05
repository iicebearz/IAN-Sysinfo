package com.ian.sysinfo.util.tools

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DoNotDisturbOn

fun dndControlTool(deps: ToolDeps): ToolDef = ToolDef(
    icon = Icons.Filled.DoNotDisturbOn,
    title = "DND Control",
    subtitle = "Do Not Disturb toggle, schedules, per-app rules",
    popupTitle = "DND Control",
    popupOptions = listOf(
        PopupAction("Toggle DND", "Enable/Disable Do Not Disturb") {
            val nm = notificationManager(deps.context)
            if (!nm.isNotificationPolicyAccessGranted) {
                deps.setResult("DND access not granted.\nOpening settings...")
                val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                deps.context.startActivity(intent)
            } else if (nm.currentInterruptionFilter == NotificationManager.INTERRUPTION_FILTER_ALL) {
                nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
                deps.setResult("DND: ON (Priority mode)")
            } else {
                nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL)
                deps.setResult("DND: OFF")
            }
        },
        PopupAction("DND Schedules", "View/Manage automatic rules") {
            val nm = notificationManager(deps.context)
            // automaticZenRules returns Map<ruleId, AutomaticZenRule> — .values gives the rules
            // themselves (we don't need the id), which is what joinToString needs to see .name.
            val rules = nm.automaticZenRules?.values.orEmpty()
            deps.setResult(
                if (rules.isEmpty()) "No active DND schedules"
                else rules.joinToString("\n") { "${it.name} - ${filterLabel(it.interruptionFilter)}" }
            )
        },
        PopupAction("Per-App DND", "Set DND exceptions per app") {
            deps.setResult("Per-app DND requires system-level access.\nUse Settings > Sound > DND to configure.")
        },
        PopupAction("DND Status", "Current DND state") {
            val nm = notificationManager(deps.context)
            val access = if (nm.isNotificationPolicyAccessGranted) "Granted" else "Not granted"
            deps.setResult("DND Mode: ${filterLabel(nm.currentInterruptionFilter)}\nPolicy access: $access")
        },
    ),
    titleKey = "dnd_title",
    subtitleKey = "dnd_sub",
)

private fun notificationManager(context: Context): NotificationManager =
    context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

private fun filterLabel(filter: Int): String = when (filter) {
    NotificationManager.INTERRUPTION_FILTER_ALL -> "OFF (All allowed)"
    NotificationManager.INTERRUPTION_FILTER_PRIORITY -> "ON (Priority only)"
    NotificationManager.INTERRUPTION_FILTER_NONE -> "ON (Complete silence)"
    NotificationManager.INTERRUPTION_FILTER_ALARMS -> "ON (Alarms only)"
    else -> "UNKNOWN"
}
