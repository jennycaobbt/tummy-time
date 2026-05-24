package com.babycare.tummytime.sound

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class AlarmPlayer {

    private val sampleRate = 44100
    private var track: AudioTrack? = null
    private var job: Job? = null

    fun playCheerfulMelody(repeat: Int = 3) {
        stop()
        job = CoroutineScope(Dispatchers.Default).launch {
            try {
                val melody = buildMelodyBuffer()
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
                val format = AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()

                val t = AudioTrack(
                    attrs,
                    format,
                    melody.size * 2,
                    AudioTrack.MODE_STATIC,
                    AudioManager.AUDIO_SESSION_ID_GENERATE
                )
                track = t
                t.write(melody, 0, melody.size)
                repeat(repeat) {
                    t.stop()
                    t.reloadStaticData()
                    t.play()
                    val durationMs = (melody.size.toLong() * 1000L) / sampleRate
                    kotlinx.coroutines.delay(durationMs + 150)
                }
            } catch (_: Exception) {
            }
        }
    }

    fun stop() {
        job?.cancel()
        job = null
        try {
            track?.stop()
            track?.release()
        } catch (_: Exception) {
        }
        track = null
    }

    // Cheerful ascending major arpeggio: C5 E5 G5 C6 E6 — like a little "yay!"
    private fun buildMelodyBuffer(): ShortArray {
        val notes = listOf(
            // freq in Hz, duration in seconds
            523.25 to 0.18,
            659.25 to 0.18,
            783.99 to 0.18,
            1046.50 to 0.28,
            // little flourish
            783.99 to 0.14,
            1046.50 to 0.14,
            1318.51 to 0.40
        )
        val gapSamples = (sampleRate * 0.02).toInt()
        val totalSamples = notes.sumOf { (sampleRate * it.second).toInt() } + gapSamples * notes.size
        val buf = ShortArray(totalSamples)
        var idx = 0
        for ((freq, dur) in notes) {
            val n = (sampleRate * dur).toInt()
            for (i in 0 until n) {
                val t = i.toDouble() / sampleRate
                // attack-decay envelope so it sounds like a chime, not a beep
                val env = when {
                    i < n * 0.05 -> i / (n * 0.05)
                    else -> exp(-3.0 * (i - n * 0.05) / n)
                }
                // fundamental + a soft fifth harmonic to sweeten it
                val sample = (
                    sin(2 * PI * freq * t) * 0.7 +
                    sin(2 * PI * freq * 2 * t) * 0.15 +
                    sin(2 * PI * freq * 3 * t) * 0.08
                ) * env * 0.55
                buf[idx++] = (sample * Short.MAX_VALUE).toInt().toShort()
            }
            // small silence between notes
            repeat(gapSamples) { if (idx < buf.size) buf[idx++] = 0 }
        }
        return buf
    }
}
