package com.nass.tap.to.phone

import com.google.firebase.messaging.RemoteMessage

interface FirebaseListener {
    fun onNewToken(token: String)
    fun onMessageReceived(message: RemoteMessage)
}