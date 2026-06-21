package com.test.vanajagratha

import android.app.Application
import com.google.firebase.firestore.FirebaseFirestore
import com.test.vanajagratha.alert.AlertScheduler
import com.test.vanajagratha.notification.NotificationHelper

class App : Application() {

    override fun onCreate() {
        super.onCreate()

        NotificationHelper.createChannels(this)

        val firestore = FirebaseFirestore.getInstance()
        firestore.firestoreSettings =
            com.google.firebase.firestore.firestoreSettings {
                isPersistenceEnabled = true
            }

        AlertScheduler.schedule(this)
    }
}