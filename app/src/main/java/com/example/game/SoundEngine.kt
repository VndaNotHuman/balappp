package com.example.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * 100% offline procedural audio engine:
 * - Real-time streaming AudioTrack motorcycle exhaust synth whose pitch, harmonic grit,
 *   idle pulse, and rev-limiter cut follow live RPM, throttle (GAS/GEBER), and Nitro!
 * - Crisp one-shot SFX for countdown lights, green GO, shift pop, clutch snap, nitro, win/lose.
 */
class SoundEngine {
    @Volatile
    var isMuted: Boolean = false
        set(value) {
            field = value
            if (value) {
                targetEngineVolume = 0f
            }
        }

    // Real-time engine parameters updated from the race loop
    @Volatile private var targetRpm: Float = 0.14f
    @Volatile private var targetGasActive: Boolean = false
    @Volatile private var targetNitroActive: Boolean = false
    @Volatile private var targetEngineVolume: Float = 0f
    @Volatile private var targetIsManual: Boolean = false
    @Volatile private var targetIsTwoStroke: Boolean = false

    private val engineRunning = AtomicBoolean(false)
    private var engineThread: Thread? = null

    private val sampleRate = 22050

    // Pre-synthesized one-shot SFX
    private val beepRed: ShortArray by lazy { generateTone(460.0, 0.16, 0.42, squareMix = 0.25) }
    private val beepYellow: ShortArray by lazy { generateTone(620.0, 0.16, 0.44, squareMix = 0.25) }
    private val beepGreen: ShortArray by lazy { generateGoHorn(0.34, 0.50) }
    private val shiftPop: ShortArray by lazy { generatePop(0.12, 0.50) }
    private val clutchSnap: ShortArray by lazy { generatePop(0.09, 0.56, startFreq = 260.0) }
    private val nitroWhoosh: ShortArray by lazy { generateWhoosh(0.60, 0.48) }
    private val buzzerBad: ShortArray by lazy { generateTone(160.0, 0.38, 0.50, squareMix = 0.72) }
    private val winChord: ShortArray by lazy { generateArpeggio(doubleArrayOf(523.25, 659.25, 783.99, 1046.5), 0.48) }
    private val loseChord: ShortArray by lazy { generateArpeggio(doubleArrayOf(349.23, 311.13, 261.63), 0.45) }
    private val coinPing: ShortArray by lazy { generateTone(1320.0, 0.11, 0.32, squareMix = 0.08) }
    private val upgradeChime: ShortArray by lazy { generateArpeggio(doubleArrayOf(587.33, 880.0), 0.24) }
    private val engineBoom: ShortArray by lazy { generateWhoosh(0.75, 0.68) }
    private val sirenWoop: ShortArray by lazy { generateSiren(0.65, 0.42) }

    fun startEngineLoop() {
        if (engineRunning.getAndSet(true)) return
        engineThread = Thread({
            var track: AudioTrack? = null
            try {
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                ).coerceAtLeast(2048)

                track = AudioTrack.Builder()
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
                    .setBufferSizeInBytes(minBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                track.play()

                val chunkSize = 512
                val buffer = ShortArray(chunkSize)
                var phase = 0.0
                var subPhase = 0.0
                var smoothedRpm = 0.14
                var smoothedVol = 0.0
                var limiterCounter = 0
                var noiseSeed = 4242L

                while (engineRunning.get()) {
                    val goalRpm = targetRpm.coerceIn(0.10f, 1.0f).toDouble()
                    val goalVol = if (isMuted) 0.0 else targetEngineVolume.coerceIn(0f, 1f).toDouble()
                    val gasOn = targetGasActive
                    val nitroOn = targetNitroActive
                    val manualBike = targetIsManual

                    for (i in 0 until chunkSize) {
                        smoothedRpm += (goalRpm - smoothedRpm) * 0.0028
                        smoothedVol += (goalVol - smoothedVol) * 0.0032

                        if (smoothedVol < 0.002) {
                            buffer[i] = 0
                            continue
                        }

                        val twoStroke = targetIsTwoStroke
                        // Firing frequency mapped to authentic 4-stroke or sharper 2-stroke motorcycle sound
                        val baseHz = when {
                            twoStroke -> 68.0 + smoothedRpm * 215.0 + (if (nitroOn) 28.0 else 0.0)
                            manualBike -> 42.0 + smoothedRpm * 168.0 + (if (nitroOn) 24.0 else 0.0)
                            else -> 38.0 + smoothedRpm * 135.0 + (if (nitroOn) 20.0 else 0.0)
                        }

                        // Idle "brebet" subtle modulation at low RPM
                        val idlePulse = if (smoothedRpm < 0.25 && !gasOn) {
                            0.72 + 0.28 * sin(subPhase * 2.0 * PI)
                        } else 1.0

                        // Over-rev limiter "rat-tat-tat" cut above 0.94 RPM!
                        val limiterCut = if (smoothedRpm > 0.94 && gasOn) {
                            limiterCounter = (limiterCounter + 1) % 1400
                            if (limiterCounter < 380) 0.18 else 1.0
                        } else {
                            limiterCounter = 0
                            1.0
                        }

                        phase += baseHz / sampleRate
                        if (phase >= 1.0) phase -= 1.0
                        subPhase += 9.5 / sampleRate
                        if (subPhase >= 1.0) subPhase -= 1.0

                        // Blend fundamental sine, 2nd harmonic, sawtooth bite, and exhaust rasp noise
                        val pRad = phase * 2.0 * PI
                        val fundamental = sin(pRad)
                        val harmonic2 = sin(pRad * 2.0) * 0.42
                        val harmonic3 = sin(pRad * 3.0) * (if (gasOn) 0.24 else 0.10)
                        val saw = (phase * 2.0 - 1.0) * (if (gasOn) 0.35 else 0.18)

                        noiseSeed = (noiseSeed * 1103515245L + 12345L) and 0x7fffffffL
                        val rasp = ((noiseSeed.toDouble() / 0x7fffffffL) * 2.0 - 1.0) *
                            (if (nitroOn) 0.30 else if (gasOn) 0.13 else 0.05)

                        // Soft clip distortion for authentic knalpot racing character
                        val raw = (fundamental * 0.65 + harmonic2 + harmonic3 + saw + rasp) *
                            (if (gasOn) 1.35 else 0.85)
                        val shaped = raw / (1.0 + kotlin.math.abs(raw) * 0.45)

                        val throttleBoost = if (gasOn) 1.0 else 0.48
                        val sample = shaped * smoothedVol * throttleBoost * idlePulse * limiterCut * 0.36
                        buffer[i] = (sample * Short.MAX_VALUE)
                            .toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                            .toShort()
                    }
                    track.write(buffer, 0, chunkSize)
                }
            } catch (_: Throwable) {
                // Gracefully degrade if device audio hardware is busy
            } finally {
                runCatching {
                    track?.pause()
                    track?.flush()
                    track?.release()
                }
            }
        }, "BalapMalam-EngineAudio").apply {
            isDaemon = true
            priority = Thread.MAX_PRIORITY - 1
            start()
        }
    }

    fun updateEngineState(
        rpmNormalized: Float,
        gasActive: Boolean,
        nitroActive: Boolean,
        isManual: Boolean,
        isTwoStroke: Boolean = false,
        active: Boolean,
    ) {
        targetRpm = rpmNormalized
        targetGasActive = gasActive
        targetNitroActive = nitroActive
        targetIsManual = isManual
        targetIsTwoStroke = isTwoStroke
        targetEngineVolume = if (active && !isMuted) {
            when {
                nitroActive -> 1.0f
                gasActive -> 0.88f
                else -> 0.44f
            }
        } else 0f
    }

    fun stopEngineLoop() {
        engineRunning.set(false)
        targetEngineVolume = 0f
        engineThread?.interrupt()
        engineThread = null
    }

    fun playCountdownRed() = playAsync(beepRed)
    fun playCountdownYellow() = playAsync(beepYellow)
    fun playGreenGo() = playAsync(beepGreen)
    fun playShiftPop() = playAsync(shiftPop)
    fun playClutchSnap() = playAsync(clutchSnap)
    fun playNitro() = playAsync(nitroWhoosh)
    fun playFalseStart() = playAsync(buzzerBad)
    fun playWin() = playAsync(winChord)
    fun playLose() = playAsync(loseChord)
    fun playCoin() = playAsync(coinPing)
    fun playUpgrade() = playAsync(upgradeChime)
    fun playEngineBoom() = playAsync(engineBoom)
    fun playSiren() = playAsync(sirenWoop)

    private fun playAsync(pcm: ShortArray) {
        if (isMuted) return
        Thread {
            var track: AudioTrack? = null
            runCatching {
                track = AudioTrack.Builder()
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
                track?.write(pcm, 0, pcm.size)
                track?.play()
                Thread.sleep((pcm.size * 1000L / sampleRate) + 45L)
            }
            runCatching { track?.release() }
        }.start()
    }

    private fun generateTone(freq: Double, durationSec: Double, volume: Double, squareMix: Double): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        val data = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 5.2 / durationSec)
            val s = sin(2.0 * PI * freq * t)
            val sq = if (s >= 0.0) 1.0 else -1.0
            val sample = ((1.0 - squareMix) * s + squareMix * sq) * env * volume
            data[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return data
    }

    private fun generateGoHorn(durationSec: Double, volume: Double): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        val data = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 3.8 / durationSec)
            val f1 = sin(2.0 * PI * 880.0 * t)
            val f2 = sin(2.0 * PI * 1108.7 * t) * 0.5
            val sample = (f1 * 0.65 + f2 * 0.35) * env * volume
            data[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return data
    }

    private fun generatePop(durationSec: Double, volume: Double, startFreq: Double = 200.0): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        val data = ShortArray(count)
        var seed = 1337L
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 22.0)
            seed = (seed * 1103515245L + 12345L) and 0x7fffffffL
            val noise = ((seed.toDouble() / 0x7fffffffL) * 2.0 - 1.0)
            val thump = sin(2.0 * PI * (startFreq - 110.0 * (t / durationSec)) * t)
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
            val sweep = sin(2.0 * PI * (240.0 + 540.0 * p) * t)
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
            val localEnv = exp(-localT * 8.5)
            val s = sin(2.0 * PI * freqs[idx] * localT) * localEnv * 0.38
            data[i] = (s * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return data
    }

    private fun generateSiren(durationSec: Double, volume: Double): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        val data = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val freq = 620.0 + sin(t * 2.0 * PI * 3.0) * 260.0
            phase += freq / sampleRate
            val s = sin(phase * 2.0 * PI) * 0.72 + (if (sin(phase * 2.0 * PI) >= 0.0) 0.28 else -0.28)
            val env = sin(PI * (t / durationSec)).coerceAtLeast(0.0)
            data[i] = (s * env * volume * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return data
    }
}
