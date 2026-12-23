package com.example.game

import com.example.data.BikeColorOption
import com.example.data.BikeDefinition
import com.example.data.BikeUpgradeState
import com.example.data.ComputedBikeStats
import com.example.data.RaceDistance

enum class RacePhase {
    INTRO,
    COUNTDOWN_RED,
    COUNTDOWN_YELLOW_1,
    COUNTDOWN_YELLOW_2,
    RACING,
    FALSE_START,
    FINISHED,
}

enum class FeedbackTone {
    GOOD,
    WARN,
    BAD,
    NITRO,
}

data class RaceFeedback(
    val text: String,
    val tone: FeedbackTone,
    val ttl: Float = 1.0f,
)

enum class ParticleType {
    SMOKE,
    FLAME,
    NITRO_FLAME,
    SPARK,
}

data class RaceParticle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val size: Float,
    val life: Float,
    val maxLife: Float,
    val type: ParticleType,
    val isPlayer: Boolean,
)

data class OpponentSetup(
    val bike: BikeDefinition,
    val color: BikeColorOption,
    val upgrades: BikeUpgradeState,
    val stats: ComputedBikeStats,
    val skillMultiplier: Float,
    val launchDelaySec: Float,
    val launchBonus: Float,
    val shiftAccuracy: Float, // probability AI hits green zone shift
    val nitroTriggerFraction: Float, // 0..1 of race distance where AI fires nitro
    val rewardCoinsWin: Int,
    val rewardCoinsLose: Int,
) {
    val specLabel: String
        get() = upgrades.displaySpecLabel(bike)

    val labelText: String
        get() = "${bike.shortName} (${bike.ccLabel}) • $specLabel"
}

data class RacerState(
    val distanceM: Float = 0f,
    val speedMs: Float = 0f,
    val rpmNormalized: Float = 0.14f,
    val gear: Int = 1,
    val wheelAngleRad: Float = 0f,
    val wheelieAngleDeg: Float = 0f,
    val exhaustFlameTimer: Float = 0f,
    val nitroActiveTimer: Float = 0f,
    val nitroUsed: Boolean = false,
    val overRevTimer: Float = 0f,
    val boostTimer: Float = 0f,
    val finishTimeSec: Float? = null,
    val maxSpeedKmh: Float = 0f,
    val launchQualityBonus: Float = 0f,
    val perfectShiftStreak: Int = 0,
) {
    val speedKmh: Float get() = speedMs * 3.6f
}

data class RaceResult(
    val won: Boolean,
    val falseStart: Boolean,
    val distance: RaceDistance,
    val playerTimeSec: Float,
    val opponentTimeSec: Float,
    val timeDiffSec: Float,
    val maxSpeedKmh: Float,
    val coinsEarned: Int,
    val isNewBestTime: Boolean,
)

data class RaceSnapshot(
    val distance: RaceDistance = RaceDistance.M201,
    val phase: RacePhase = RacePhase.INTRO,
    val countdownTimer: Float = 0f,
    val raceTimeSec: Float = 0f,
    val player: RacerState = RacerState(),
    val opponent: RacerState = RacerState(),
    val opponentSetup: OpponentSetup,
    val playerBike: BikeDefinition,
    val playerColor: BikeColorOption,
    val playerStats: ComputedBikeStats,
    val playerSpecLabel: String = "Standar",
    val isGasHeld: Boolean = false,
    val isGeberHeld: Boolean = false,
    val isClutchHeld: Boolean = false,
    val screenShake: Float = 0f,
    val cameraDistanceM: Float = 0f,
    val feedback: RaceFeedback? = null,
    val particles: List<RaceParticle> = emptyList(),
    val result: RaceResult? = null,
    val greenZoneLow: Float = 0.62f,
    val greenZoneHigh: Float = 0.85f,
)
