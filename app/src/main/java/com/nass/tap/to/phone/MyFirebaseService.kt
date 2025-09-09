package com.nass.tap.to.phone

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Context.NOTIFICATION_SERVICE
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.localbroadcastmanager.content.LocalBroadcastManager
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.wizzitdigital.emv.sdk.notifications.EmvNotificationsPlatform
import java.sql.DriverManager.println

class MyFirebaseService : FirebaseMessagingService() {

    private var notifications : EmvNotificationsPlatform = EmvNotificationsPlatform.getInstance()
    private var broadcaster: LocalBroadcastManager? = null

    //GOT THIS WHILE APP WAS RUNNING
    private val messageReceiver: BroadcastReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent) {
            println("CHECKPOINT FB MSG RECEIVED ${intent.extras?.toString()}")
        }
    }

    override fun onCreate() {
        broadcaster = LocalBroadcastManager.getInstance(this)
    }


    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        val outer = this
        println("MyFirebaseService CHECKPOINT FIREBASE MESSAGE RECEIVED messageId:${remoteMessage.messageId} messageType:${remoteMessage.messageType} senderId:${remoteMessage.senderId} rawData:${remoteMessage.rawData.toString()}")
        super.onMessageReceived(remoteMessage)
        Log.d("msg", "onMessageReceived: " + remoteMessage.data["message"])
        val intent = Intent(this, MainActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val pendingIntent = PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_MUTABLE)
        val channelId = "MyData"
        MainActivity.isPushNotification = true
        val builder: NotificationCompat.Builder = NotificationCompat.Builder(this, channelId)
//            .setSmallIcon(com.wizzitdigital.emv.sdk.kenya.R.id.logo_reveal_masks)
            .setContentTitle(remoteMessage.notification!!.title)
            .setContentText(remoteMessage.notification!!.body)
            .setAutoCancel(true).setContentIntent(pendingIntent)
            .setPriority(RemoteMessage.PRIORITY_HIGH)
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Default channel",
                NotificationManager.IMPORTANCE_HIGH
            )
            channel.setShowBadge(false)
            channel.lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
            manager.createNotificationChannel(channel)
        }
        manager.notify(0, builder.build())
    }

    private fun onSubscription(subscribed: Boolean, subscriptionId: String) {
        if (subscribed == true) {
            println("MyFirebaseService CHECKPOINT SUBSCRIBED TO NOTIFICATIONS")
        } else {
            println("MyFirebaseService CHECKPOINT FAILED TO SUBSCRIBE TO NOTIFICATIONS")
        }
    }

    private fun onError(error: Any) {
        println("MyFirebaseService CHECKPOINT ERROR RECEIVED ${error.toString().trim()}")
    }

    private fun onPaymentSession(payment: Any) {
        println("MyFirebaseService CHECKPOINT PAYMENT SESSION RECEIVED ${payment.toString().trim()}")
    }

    companion object {
        var deviceId: String = ""
    }
}