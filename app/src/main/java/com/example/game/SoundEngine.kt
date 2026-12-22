package com.example.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * 100% offline procedural SFX generator using Android AudioTrack PCM buffers.
 * No external sound assets or internet connections required.
 */
class SoundEngine {
    @Volatile
    var isMuted: Boolean = false

    private val sampleRate = 22050

    private val beepRed: ShortArray by lazy { generateTone(440.0, 0.14, 0.35, squareMix = 0.2) }
    private val beepGreen: ShortArray by lazy { generateTone(880.0, 0.26, 0.42, squareMix = 0.25) }
    private val shiftPop: ShortArray by lazy { generatePop(0.11, 0.42) }
    private val nitroWhoosh: ShortArray by lazy { generateWhoosh(0.55, 0.4) }
    private val buzzerBad: ShortArray by lazy { generateTone(165.0, 0.35, 0.45, squareMix = 0.65) }
    private val winChord: ShortArray by lazy { generateArpeggio(doubleArrayOf(523.25, 659.25, 783.99, 1046.5), 0.45) }
    private val loseChord: ShortArray by lazy { generateArpeggio(doubleArrayOf(349.23, 311.13, 261.63), 0.42) }
    private val coinPing: ShortArray by lazy { generateTone(1320.0, 0.12, 0.3, squareMix = 0.08) }
    private val upgradeChime: ShortArray by lazy { generateArpeggio(doubleArrayOf(587.33, 880.0), 0.22) }

    fun playCountdownBeep() = playAsync(beepRed)
    fun playGreenGo() = playAsync(beepGreen)
    fun playShiftPop() = playAsync(shiftPop)
    fun playNitro() = playAsync(nitroWhoosh)
    fun playFalseStart() = playAsync(buzzerBad)
    fun playWin() = playAsync(winChord)
    fun playLose() = playAsync(loseChord)
    fun playCoin() = playAsync(coinPing)
    fun playUpgrade() = playAsync(upgradeChime)

    private fun playAsync(pcm: ShortArray) {
        if (isMuted) return
        Thread {
            runCatching {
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
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.play()
                Thread.sleep((pcm.size * 1000L / sampleRate) + 40L)
                track.release()
            }
        }.start()
    }

    private fun generateTone(freq: Double, durationSec: Double, volume: Double, squareMix: Double): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        val data = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 6.0 / durationSec)
            val s = sin(2.0 * PI * freq * t)
            val sq = if (s >= 0.0) 1.0 else -1.0
            val sample = ((1.0 - squareMix) * s + squareMix * sq) * env * volume
            data[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return data
    }

    private fun generatePop(durationSec: Double, volume: Double): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        val data = ShortArray(count)
        var seed = 1337L
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 24.0)
            seed = (seed * 1103515245L + 12345L) and 0x7fffffffL
            val noise = ((seed.toDouble() / 0x7fffffffL) * 2.0 - 1.0)
            val thump = sin(2.0 * PI * (180.0 - 95.0 * (t / durationSec)) * t)
            val sample = (noise * 0.45 + thump * 0.55) * env * volume
            data[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return data
    }

    private fun generateWhoosh(durationSec: Double, volume: Double): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        val data = ShortArray(count)
        var seed = 9001L
        var lp = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val p = t / durationSec
            val env = sin(PI * p).coerceAtLeast(0.0)
            seed = (seed * 1103515245L + 12345L) and 0x7fffffffL
            val noise = ((seed.toDouble() / 0x7fffffffL) * 2.0 - 1.0)
            lp = lp * 0.8 + noise * 0.2
            val sweep = sin(2.0 * PI * (240.0 + 480.0 * p) * t)
            val sample = (lp * 0.72 + sweep * 0.28) * env * volume
            data[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return data
    }

    private fun generateArpeggio(freqs: DoubleArray, durationSec: Double): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        val data = ShortArray(count)
        val noteLen = count / freqs.size
        for (i in 0 until count) {
            val idx = (i / noteLen).coerceAtMost(freqs.lastIndex)
            val localT = (i % noteLen).toDouble() / sampleRate
            val localEnv = exp(-localT * 9.0)
            val s = sin(2.0 * PI * freqs[idx] * localT) * localEnv * 0.34
            data[i] = (s * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return data
    }
}
