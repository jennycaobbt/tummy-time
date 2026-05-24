package com.babycare.tummytime.data

import com.google.firebase.firestore.DocumentId
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class Caretaker(
    @DocumentId val id: String = "",
    val name: String = "",
    val photoBase64: String? = null,
    val color: Long = 0xFFFFB6C1,
    val createdAt: Long = System.currentTimeMillis()
)

data class Quota(
    val sessionMinutes: Int = 5,
    val sessionsPerDay: Int = 5,
    val updatedAt: Long = System.currentTimeMillis()
)

data class Session(
    @DocumentId val id: String = "",
    val caretakerId: String = "",
    val caretakerName: String = "",
    val date: String = "",
    val startedAt: Long = 0L,
    val endedAt: Long = 0L,
    val durationSeconds: Int = 0,
    val targetSeconds: Int = 0,
    val completed: Boolean = false
)

object DateUtil {
    private val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = TimeZone.getDefault()
    }
    private val pretty = SimpleDateFormat("EEE, MMM d", Locale.US).apply {
        timeZone = TimeZone.getDefault()
    }

    fun today(): String = fmt.format(Date())
    fun key(ts: Long): String = fmt.format(Date(ts))
    fun pretty(dateKey: String): String {
        return try {
            pretty.format(fmt.parse(dateKey) ?: Date())
        } catch (e: Exception) {
            dateKey
        }
    }
}
