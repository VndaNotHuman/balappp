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
    @Volatile private var targetIsSleepEngine: Boolean = false
    @Volatile private var targetEngineCc: Int = 110
    @Volatile private var targetExhaustLevel: Int = 1
    @Volatile private var targetExhaustBassFactor: Float = 1.0f
    @Volatile private var targetExhaustRaspFactor: Float = 0.8f

    private val engineRunning = AtomicBoolean(false)
    private var engineThread: Thread? = null

    private val sampleRate = 22050

    // Pre-synthesized one-shot SFX
    private val beepRed: ShortArray by lazy { generateTone(460.0, 0.16, 0.42, squareMix = 0.25) }
    private val beepYellow: ShortArray by lazy { generateTone(620.0, 0.16, 0.44, squareMix = 0.25) }
    private val beepGreen: ShortArray by lazy { generateGoHorn(0.34, 0.50) }
    private val shiftPop: ShortArray by lazy { generatePop(0.12, 0.52) }
    private val backfirePop: ShortArray by lazy { generatePop(0.16, 0.68, startFreq = 165.0) }
    private val clutchSnap: ShortArray by lazy { generatePop(0.09, 0.56, startFreq = 260.0) }
    private val nitroWhoosh: ShortArray by lazy { generateWhoosh(0.60, 0.48) }
    private val buzzerBad: ShortArray by lazy { generateTone(160.0, 0.38, 0.50, squareMix = 0.72) }
    private val winChord: ShortArray by lazy { generateArpeggio(doubleArrayOf(523.25, 659.25, 783.99, 1046.5), 0.48) }
    private val loseChord: ShortArray by lazy { generateArpeggio(doubleArrayOf(349.23, 311.13, 261.63), 0.45) }
    private val coinPing: ShortArray by lazy { generateTone(1320.0, 0.11, 0.32, squareMix = 0.08) }
    private val upgradeChime: ShortArray by lazy { generateArpeggio(doubleArrayOf(587.33, 880.0), 0.24) }
    private val engineBoom: ShortArray by lazy { generateWhoosh(0.75, 0.68) }
    private val sirenWoop: ShortArray by lazy { generateSiren(0.65, 0.42) }
    private val crowdCheer: ShortArray by lazy { generateWhoosh(0.85, 0.34) }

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
                    val twoStroke = targetIsTwoStroke
                    val sleepBike = targetIsSleepEngine
                    val cc = targetEngineCc.coerceIn(100, 1050).toDouble()
                    val exhaustLvl = targetExhaustLevel.coerceIn(1, 5)
                    val exhaustBass = targetExhaustBassFactor.coerceIn(0.65f, 1.5f).toDouble()
                    val exhaustRasp = targetExhaustRaspFactor.coerceIn(0.65f, 1.5f).toDouble()

                    // Distinct engine sound classes: small (<250), 250 twin, 400, 600 supersport, 650 naked, 750-900, 1000 superbike!
                    val isSuperbike = cc >= 950.0
                    val isSupersport600 = cc in 550.0..625.0
                    val isBigNaked = cc in 626.0..949.0
                    val isTwin250 = cc in 240.0..349.0
                    val ccNorm = ((cc - 110.0) / 890.0).coerceIn(0.0, 1.0)
                    val bassScale = (1.0 - ccNorm * 0.28) * (1.0 - (exhaustBass - 1.0) * 0.14)
                    val roughness = (0.14 + ccNorm * 0.44 + (if (sleepBike) 0.30 else 0.0) + (if (isSuperbike) 0.22 else 0.0) + (exhaustLvl - 1) * 0.06) * exhaustRasp
                    val loudnessBoost = 0.86 + ccNorm * 0.40 + (exhaustLvl - 1) * 0.065 + (if (sleepBike) 0.18 else 0.0) + (if (isSuperbike) 0.22 else 0.0)

                    for (i in 0 until chunkSize) {
                        smoothedRpm += (goalRpm - smoothedRpm) * 0.0028
                        smoothedVol += (goalVol - smoothedVol) * 0.0032

                        if (smoothedVol < 0.002) {
                            buffer[i] = 0
                            continue
                        }

                        // Firing frequency mapped authentically by engine type + CC class!
                        val baseHz = when {
                            twoStroke -> (74.0 + smoothedRpm * 242.0) * (0.94 - ccNorm * 0.10) + (if (nitroOn) 30.0 else 0.0)
                            isSuperbike -> (64.0 + smoothedRpm * 310.0) + (if (nitroOn) 34.0 else 0.0)
                            isBigNaked -> (52.0 + smoothedRpm * 225.0) + (if (nitroOn) 28.0 else 0.0)
                            isSupersport600 -> (68.0 + smoothedRpm * 340.0) + (if (nitroOn) 32.0 else 0.0)
                            isTwin250 -> (48.0 + smoothedRpm * 218.0) + (if (nitroOn) 26.0 else 0.0)
                            sleepBike -> (34.0 + smoothedRpm * 162.0) * bassScale + (if (nitroOn) 26.0 else 0.0)
                            manualBike -> (42.0 + smoothedRpm * 176.0) * bassScale + (if (nitroOn) 24.0 else 0.0)
                            else -> (39.0 + smoothedRpm * 138.0) * bassScale + (if (nitroOn) 20.0 else 0.0)
                        }

                        // Idle "brebet" heavier modulation for big CC / sleep engines
                        val idlePulse = if (smoothedRpm < 0.28 && !gasOn) {
                            val depth = if (sleepBike) 0.46 else 0.26 + ccNorm * 0.16
                            (1.0 - depth) + depth * sin(subPhase * 2.0 * PI)
                        } else 1.0

                        // Hard rev-limiter "BRAK-TAK-TAK" above 0.94 RPM when holding gas/geber!
                        val limiterCut = if (smoothedRpm > 0.94 && gasOn) {
                            val period = if (sleepBike) 1150 else 1320
                            limiterCounter = (limiterCounter + 1) % period
                            when {
                                limiterCounter < 240 -> 0.06
                                limiterCounter in 240..360 -> 1.38 // sharp spark crack pop!
                                else -> 1.0
                            }
                        } else {
                            limiterCounter = 0
                            1.0
                        }

                        phase += baseHz / sampleRate
                        if (phase >= 1.0) phase -= 1.0
                        subPhase += (if (sleepBike) 11.5 else 9.0) / sampleRate
                        if (subPhase >= 1.0) subPhase -= 1.0

                        val pRad = phase * 2.0 * PI
                        val subBass = sin(pRad * 0.5) * (0.28 * ccNorm + (if (sleepBike) 0.26 else 0.0) + (exhaustBass - 0.9).coerceAtLeast(0.0) * 0.32)
                        val fundamental = sin(pRad)
                        val harmonic2 = sin(pRad * 2.0) * (if (twoStroke) 0.56 else 0.42 + ccNorm * 0.12)
                        val harmonic3 = sin(pRad * 3.0) * (if (twoStroke) 0.42 * exhaustRasp else if (gasOn) 0.26 * exhaustRasp else 0.10)
                        val saw = (phase * 2.0 - 1.0) * (if (gasOn) 0.36 + roughness * 0.26 else 0.18)

                        noiseSeed = (noiseSeed * 1103515245L + 12345L) and 0x7fffffffL
                        val rasp = ((noiseSeed.toDouble() / 0x7fffffffL) * 2.0 - 1.0) *
                            (if (nitroOn) 0.34 else if (gasOn) 0.10 + roughness * 0.22 else 0.05)

                        val drive = (if (gasOn) 1.35 + roughness * 0.55 else 0.85)
                        val raw = (subBass + fundamental * 0.65 + harmonic2 + harmonic3 + saw + rasp) * drive
                        val shaped = raw / (1.0 + kotlin.math.abs(raw) * 0.42)

                        val throttleBoost = if (gasOn) 1.0 else 0.46
                        val sample = shaped * smoothedVol * throttleBoost * idlePulse * limiterCut * loudnessBoost * 0.34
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
        isSleepEngine: Boolean = false,
        engineCc: Int = 110,
        exhaustLevel: Int = 1,
        exhaustBassFactor: Float = 1.0f,
        exhaustRaspFactor: Float = 0.8f,
        active: Boolean,
    ) {
        targetRpm = rpmNormalized
        targetGasActive = gasActive
        targetNitroActive = nitroActive
        targetIsManual = isManual
        targetIsTwoStroke = isTwoStroke
        targetIsSleepEngine = isSleepEngine
        targetEngineCc = engineCc
        targetExhaustLevel = exhaustLevel
        targetExhaustBassFactor = exhaustBassFactor
        targetExhaustRaspFactor = exhaustRaspFactor
        targetEngineVolume = if (active && !isMuted) {
            when {
                nitroActive -> 1.0f
                gasActive -> 0.90f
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
    fun playBackfirePop() = playAsync(backfirePop)
    fun playClutchSnap() = playAsync(clutchSnap)
    fun playNitro() = playAsync(nitroWhoosh)
    fun playFalseStart() = playAsync(buzzerBad)
    fun playWin() = playAsync(winChord)
    fun playLose() = playAsync(loseChord)
    fun playCoin() = playAsync(coinPing)
    fun playUpgrade() = playAsync(upgradeChime)
    fun playEngineBoom() = playAsync(engineBoom)
    fun playSiren() = playAsync(sirenWoop)
    fun playCrowdCheer() = playAsync(crowdCheer)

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
