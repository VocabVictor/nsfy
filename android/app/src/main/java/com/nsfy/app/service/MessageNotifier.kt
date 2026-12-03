package com.nsfy.app.service

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.nsfy.app.MainActivity
import com.nsfy.app.R
import com.nsfy.app.data.model.MobilePreferences
import com.nsfy.app.data.model.NotificationMode

internal fun Context.showMessageNotification(
    topic: String,
    title: String,
    body: String,
    priority: Int,
    mode: NotificationMode,
    settings: MobilePreferences,
) {
    if (mode == NotificationMode.Silent) return
    val headsUp = mode == NotificationMode.Temporary || mode == NotificationMode.Persistent
    val channelId = when {
        !settings.soundEnabled && (headsUp || priority >= 5) -> "nsfy_silent_urgent"
        !settings.soundEnabled -> "nsfy_silent"
        headsUp || priority >= 5 -> "nsfy_alerts_v2"
        else -> "nsfy_notifications"
    }
    val openIntent = Intent(this, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or
            Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra("notification_topic", topic)
    }
    val openPendingIntent = PendingIntent.getActivity(
        this,
        System.currentTimeMillis().toInt(),
        openIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    val builder = NotificationCompat.Builder(this, channelId)
        .setSmallIcon(R.drawable.ic_notification)
        .setContentTitle(title.ifEmpty { topic })
        .setContentText(body)
        .setPriority(if (headsUp || priority >= 5) {
            NotificationCompat.PRIORITY_HIGH
        } else {
            NotificationCompat.PRIORITY_DEFAULT
        })
        .setContentIntent(openPendingIntent)
        .setAutoCancel(true)
    if (settings.forceOpenOnNotify) {
        builder
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setFullScreenIntent(openPendingIntent, true)
        if (!NsfyAccessibilityService.openApp(topic)) {
            try {
                startActivity(openIntent)
            } catch (error: RuntimeException) {
                android.util.Log.w("nsfy", "Direct foreground launch blocked; using full-screen notification", error)
            }
        }
    }
    if (mode == NotificationMode.Temporary) builder.setTimeoutAfter(10000)
    if (mode == NotificationMode.Persistent) builder.setOngoing(true)
    getSystemService(android.app.NotificationManager::class.java)
        .notify(System.currentTimeMillis().toInt(), builder.build())
}
