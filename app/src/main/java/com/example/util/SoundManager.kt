package com.example.util

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.exp
import kotlin.math.sin

/**
 * Generates soft, peaceful, warm ambient chimes using pure harmonic synthesis.
 * Non-intrusive, calming, and soothing without requiring external audio assets.
 */
object SoundManager {

    private const val SAMPLE_RATE = 44100

    /**
     * Plays a gentle, peaceful, joyful welcome chime chord (warm harmonic frequencies: Love, Peace, and Joy).
     */
    suspend fun playPeacefulWelcomeChime(volume: Float = 0.45f) = withContext(Dispatchers.IO) {
        try {
            val durationSeconds = 1.8
            val numSamples = (SAMPLE_RATE * durationSeconds).toInt()
            val sample = ShortArray(numSamples)

            // Warm joyful frequencies: 528Hz (Love/Harmony), 659.25Hz (E5 - warmth), 792Hz (Airy shimmer), 1056Hz (Bright smile)
            val f1 = 528.0
            val f2 = 659.25
            val f3 = 792.0
            val f4 = 1056.0

            for (i in 0 until numSamples) {
                val t = i.toDouble() / SAMPLE_RATE
                // Smooth exponential decay envelope with warm 80ms attack
                val attack = if (t < 0.08) (t / 0.08) else 1.0
                val decay = exp(-t * 2.2)
                val envelope = attack * decay

                // Gentle ascending harmonic shimmer
                val wave1 = sin(2.0 * Math.PI * f1 * t) * 0.50
                val wave2 = sin(2.0 * Math.PI * f2 * t) * 0.30
                val wave3 = sin(2.0 * Math.PI * f3 * t) * 0.15
                val wave4 = sin(2.0 * Math.PI * f4 * t) * 0.05

                val mixed = (wave1 + wave2 + wave3 + wave4) * envelope * volume
                sample[i] = (mixed * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }

            val bufferSize = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )

            val audioTrack = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(sample.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            audioTrack.write(sample, 0, sample.size)
            audioTrack.play()

            // Release after playback
            kotlinx.coroutines.delay(1600)
            try {
                audioTrack.stop()
                audioTrack.release()
            } catch (_: Exception) {}
        } catch (_: Exception) {
            // Fails silently if device audio is restricted
        }
    }

    /**
     * Plays a subtle, soft tap confirmation chime.
     */
    suspend fun playSoftInteractionChime(volume: Float = 0.25f) = withContext(Dispatchers.IO) {
        try {
            val durationSeconds = 0.35
            val numSamples = (SAMPLE_RATE * durationSeconds).toInt()
            val sample = ShortArray(numSamples)
            val f = 660.0

            for (i in 0 until numSamples) {
                val t = i.toDouble() / SAMPLE_RATE
                val attack = if (t < 0.02) t / 0.02 else 1.0
                val decay = exp(-t * 8.0)
                val envelope = attack * decay
                val wave = sin(2.0 * Math.PI * f * t) * envelope * volume
                sample[i] = (wave * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }

            val audioTrack = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(sample.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            audioTrack.write(sample, 0, sample.size)
            audioTrack.play()

            kotlinx.coroutines.delay(400)
            try {
                audioTrack.stop()
                audioTrack.release()
            } catch (_: Exception) {}
        } catch (_: Exception) {}
    }
}
