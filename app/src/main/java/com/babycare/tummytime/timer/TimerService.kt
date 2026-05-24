package com.babycare.tummytime.timer

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.babycare.tummytime.R
import com.babycare.tummytime.sound.AlarmPlayer
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class TimerServiceState(
    val isRunning: Boolean = false,
    val startedAt: Long = 0L,
    val targetSec: Int = 0,
    val elapsedSec: Int = 0,
    val finished: Boolean = false,
    val caretakerName: String = ""
)

class TimerService : Service() {

    companion object {
        private val _state = MutableStateFlow(TimerServiceState())
        val state: StateFlow<TimerServiceState> = _state.asStateFlow()

        const val EXTRA_TARGET_SEC = "targetSec"
        const val EXTRA_STARTED_AT = "startedAt"
        const val EXTRA_CARETAKER_NAME = "caretakerName"
        const val CHANNEL_ID = "tummy_timer_channel"
        const val NOTIFICATION_ID = 9001
    }

    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private var alarmPlayer: AlarmPlayer? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val targetSec = intent?.getIntExtra(EXTRA_TARGET_SEC, 300) ?: 300
        val startedAt = intent?.getLongExtra(EXTRA_STARTED_AT, System.currentTimeMillis())
            ?: System.currentTimeMillis()
        val caretakerName = intent?.getStringExtra(EXTRA_CARETAKER_NAME) ?: ""

        alarmPlayer = AlarmPlayer()
        _state.value = TimerServiceState(
            isRunning = true,
            startedAt = startedAt,
            targetSec = targetSec,
            caretakerName = caretakerName
        )

        val initText = if (caretakerName.isNotBlank()) "With $caretakerName · starting…" else "Starting…"
        showForeground(buildNotification(initText))

        scope.launch {
            var alarmPlayed = false
            while (true) {
                delay(500L)
                val elapsed = ((System.currentTimeMillis() - startedAt) / 1000L).toInt()
                val done = elapsed >= targetSec
                _state.update { it.copy(elapsedSec = elapsed, finished = done) }

                if (done && !alarmPlayed) {
                    alarmPlayed = true
                    alarmPlayer?.playCheerfulMelody()
                }

                val text = if (done) {
                    val bonus = (elapsed - targetSec).coerceAtLeast(0)
                    "Goal reached! +${mmSs(bonus)} bonus · Total: ${mmSs(elapsed)}"
                } else {
                    val remain = (targetSec - elapsed).coerceAtLeast(0)
                    if (caretakerName.isNotBlank()) "With $caretakerName · ${mmSs(remain)} left"
                    else "${mmSs(remain)} remaining"
                }
                (getSystemService(NOTIFICATION_SERVICE) as NotificationManager)
                    .notify(NOTIFICATION_ID, buildNotification(text))
            }
        }

        return START_NOT_STICKY
    }

    override fun onDestroy() {
        scope.cancel()
        alarmPlayer?.stop()
        alarmPlayer = null
        _state.value = TimerServiceState()   // reset — isRunning = false
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    @Suppress("NewApi")
    private fun showForeground(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun buildNotification(text: String): Notification {
        val tapIntent = packageManager.getLaunchIntentForPackage(packageName)?.let {
            it.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
            PendingIntent.getActivity(
                this, 0, it,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Tummy Time 🍼")
            .setContentText(text)
            .setContentIntent(tapIntent)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun mmSs(sec: Int): String {
        val m = sec / 60; val s = sec % 60
        return "%d:%02d".format(m, s)
    }
}
