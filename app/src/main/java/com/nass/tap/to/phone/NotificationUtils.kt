package com.nass.tap.to.phone

//class NotificationUtils {
//}
//
//package your.package.name

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build

fun updateNotificationImportance(context: Context, channelId: String, importance: Int) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val notificationManager = context.getSystemService(NotificationManager::class.java)
        val channel = notificationManager.getNotificationChannel(channelId)

        if (channel != null && channel.importance != importance) {
            val newChannel = NotificationChannel(channelId, channel.name, importance).apply {
                description = channel.description
            }
            notificationManager.createNotificationChannel(newChannel)
        }
    }
}