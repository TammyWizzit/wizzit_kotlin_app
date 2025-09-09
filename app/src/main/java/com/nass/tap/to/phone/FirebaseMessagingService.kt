package com.nass.tap.to.phone

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class MyFirebaseMessagingService : FirebaseMessagingService() {
    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        // Handle the message here
        println("CHECKPOINT FIREBASE MESSAGING SERVICE")
        if (remoteMessage.data.isNotEmpty()) {
            // Process data payload
        }
        remoteMessage.notification?.let {
            // Process notification payload
        }
    }
}