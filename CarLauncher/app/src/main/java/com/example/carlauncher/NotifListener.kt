package com.example.carlauncher

import android.graphics.Bitmap
import android.service.notification.NotificationListenerService
import androidx.core.graphics.drawable.toBitmap

class NavInfo(val title: String, val text: String, val sub: String, val icon: Bitmap?)

/** Grants access to media sessions (now playing) and the Google Maps navigation notification. */
class NotifListener : NotificationListenerService() {
    override fun onListenerConnected() { instance = this }
    override fun onListenerDisconnected() { instance = null }

    companion object {
        @Volatile var instance: NotifListener? = null

        fun navInfo(): NavInfo? = runCatching {
            val svc = instance ?: return null
            val n = svc.activeNotifications.firstOrNull { it.packageName == "com.google.android.apps.maps" && it.isOngoing } ?: return null
            val x = n.notification.extras
            val icon = runCatching { n.notification.getLargeIcon()?.loadDrawable(svc)?.toBitmap(128, 128) }.getOrNull()
            NavInfo(
                x.getCharSequence("android.title")?.toString().orEmpty(),
                x.getCharSequence("android.text")?.toString().orEmpty(),
                x.getCharSequence("android.subText")?.toString().orEmpty(),
                icon,
            )
        }.getOrNull()
    }
}
