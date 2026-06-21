package com.test.vanajagratha.notification

import android.util.Log
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class VanajagrathaMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d("FCM_TOKEN", "New token: $token")
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)

        Log.d("FCM_MSG", "From: ${message.from}")
        Log.d("FCM_MSG", "Title: ${message.notification?.title}")
        Log.d("FCM_MSG", "Body: ${message.notification?.body}")
        Log.d("FCM_MSG", "Data: ${message.data}")
    }
}