package com.babycare.tummytime

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.babycare.tummytime.timer.TimerService
import com.google.firebase.FirebaseApp

class TummyTimeApp : Application() {
    override fun onCreate() {
        super.onCreate()
        FirebaseApp.initializeApp(this)
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                TimerService.CHANNEL_ID,
                "Tummy Time Timer",
                NotificationManager.IMPORTANCE_LOW   // silent — no sound or vibration
            ).apply {
                description = "Shows tummy time progress while a session is active"
            }
            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }
    }
}
