package com.mypomodoro.notifications

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.mypomodoro.MainActivity
import com.mypomodoro.R

class FocusNotifications(private val context: Context) {
    private val manager = context.getSystemService(NotificationManager::class.java)
    private val contentIntent = PendingIntent.getActivity(context, 0,
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

    init {
        manager.createNotificationChannel(NotificationChannel("completion", "Hoàn thành phiên", NotificationManager.IMPORTANCE_DEFAULT))
        manager.createNotificationChannel(NotificationChannel("meditation", "Kết thúc thiền", NotificationManager.IMPORTANCE_LOW))
        manager.createNotificationChannel(NotificationChannel("goal", "Mục tiêu mỗi ngày", NotificationManager.IMPORTANCE_LOW))
    }

    fun completion(id: String, minutes: Int, meditation: Boolean): Boolean =
        send(id, if (meditation) "meditation" else "completion", "🎉 Chúc mừng bạn!", "Bạn đã hoàn thành $minutes phút ${if (meditation) "thiền" else "tập trung"}.")

    fun goal(day: String, chain: Int) {
        val message = if (chain > 1) {
            "🔥 Chúc mừng! Bạn đã đạt mục tiêu và duy trì chuỗi $chain ngày liên tiếp."
        } else {
            "🔥 Chúc mừng! Bạn đã đạt mục tiêu hôm nay."
        }
        send(day, "goal", "My Pomodoro", message)
    }

    private fun send(tag: String, channel: String, title: String, message: String): Boolean {
        if (!manager.areNotificationsEnabled() ||
            manager.getNotificationChannel(channel).importance == NotificationManager.IMPORTANCE_NONE) return false
        val notification = Notification.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(Notification.BigTextStyle().bigText(message))
            .setContentIntent(contentIntent)
            .setOnlyAlertOnce(true)
            .setAutoCancel(true)
            .build()
        return runCatching { manager.notify(tag, 1, notification) }.isSuccess
    }
}
