package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

class TacticalAudioEngine {
    private val executor = Executors.newSingleThreadExecutor()
    private val sampleRate = 22050

    @Volatile
    var enabled: Boolean = true

    fun playShot(weaponId: String) {
        if (!enabled) return
        val (freq, durationMs, noiseMix) = when (weaponId) {
            "L96" -> Triple(135.0, 150, 0.72f)
            "MP5" -> Triple(280.0, 58, 0.55f)
            "P226" -> Triple(240.0, 72, 0.60f)
            else -> Triple(200.0, 82, 0.65f)
        }
        playSynthesizedBurst(freq, durationMs, noiseMix, volume = 0.35f)
    }

    fun playHitMarker() {
        if (!enabled) return
        playSynthesizedBurst(1480.0, 42, 0.05f, volume = 0.25f)
    }

    fun playReload() {
        if (!enabled) return
        playSynthesizedBurst(620.0, 65, 0.18f, volume = 0.22f)
    }

    fun playZoneAlert() {
        if (!enabled) return
        playSynthesizedBurst(440.0, 180, 0.0f, volume = 0.20f)
    }

    fun playVehicleIgnition() {
        if (!enabled) return
        playSynthesizedBurst(98.0, 190, 0.25f, volume = 0.28f)
    }

    private fun playSynthesizedBurst(
        baseFreq: Double,
        durationMs: Int,
        noiseMix: Float,
        volume: Float
    ) {
        executor.execute {
            runCatching {
                val count = (sampleRate * durationMs) / 1000
                if (count <= 0) return@execute
                val buffer = ShortArray(count)
                for (i in 0 until count) {
                    val t = i.toDouble() / sampleRate
                    val env = exp(-t * (18.0 / (durationMs / 100.0).coerceAtLeast(0.4)))
                    val tone = sin(2.0 * PI * baseFreq * t)
                    val noise = (Random.nextDouble() * 2.0 - 1.0)
                    val mixed = tone * (1.0 - noiseMix) + noise * noiseMix
                    val sample = (mixed * env * volume * Short.MAX_VALUE).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    buffer[i] = sample.toShort()
                }
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(buffer.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(buffer, 0, buffer.size)
                track.play()
                Thread.sleep((durationMs + 30).toLong())
                track.stop()
                track.release()
            }
        }
    }

    fun release() {
        executor.shutdownNow()
    }
}
