package com.example.game

import com.example.data.BikeColorOption
import com.example.data.BikeCondition
import com.example.data.BikeDefinition
import com.example.data.BikeUpgradeState
import com.example.data.BikeVisualUpgrades
import com.example.data.CareerStage
import com.example.data.ComputedBikeStats
import com.example.data.FuelType
import com.example.data.GhostRecording
import com.example.data.JockeyProfile
import com.example.data.RaceDistance
import com.example.data.RaceMode
import com.example.data.RivalStyle
import com.example.data.TeamMatchState
import com.example.data.TireCompound
import com.example.data.WeatherCondition

enum class RacePhase {
    INTRO,
    COUNTDOWN_PRE,
    COUNTDOWN_RED,
    COUNTDOWN_YELLOW_1,
    COUNTDOWN_YELLOW_2,
    RACING,
    POLICE_CHASE,
    REPLAY,
    FALSE_START,
    ENGINE_BLOWN,
    FINISHED,
}

data class ReplayFrame(
    val t: Float,
    val playerDistM: Float,
    val playerWheelie: Float,
    val playerSpeedKmh: Float,
    val playerRpm: Float,
    val playerGear: Int,
    val playerFlame: Boolean,
    val playerNitro: Boolean,
    val oppDistM: Float,
    val oppWheelie: Float,
    val oppSpeedKmh: Float,
    val oppFlame: Boolean,
    val oppNitro: Boolean,
)

data class ReplayRecording(
    val frames: List<ReplayFrame>,
    val durationSec: Float,
    val playerWon: Boolean,
    val marginSec: Float,
    val autoSlowFinish: Boolean,
)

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
    TWO_STROKE_SMOKE,
    FLAME,
    NITRO_FLAME,
    SPARK,
    WATER_SPRAY,
    BLOW_SMOKE,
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

data class PoliceObstacle(
    val id: Int,
    val xMeters: Float,
    val lane: Int, // 0 = atas, 1 = bawah
    val kind: Int, // 0 = cone, 1 = barikade, 2 = lubang
    val hit: Boolean = false,
)

data class PoliceChaseState(
    val active: Boolean = false,
    val timeRemainingSec: Float = 10.5f,
    val playerLane: Int = 1, // 0 = atas, 1 = bawah
    val policeGapMeters: Float = 4.2f,
    val obstacles: List<PoliceObstacle> = emptyList(),
    val bonusCoinsIfEscaped: Int = 550,
    val fineCoinsIfCaught: Int = 350,
    val sirenPhase: Float = 0f,
    val escaped: Boolean? = null,
    val coinsDelta: Int = 0,
    val hitFlashTimer: Float = 0f,
)

data class OpponentSetup(
    val rivalName: String = "Lawan Acak",
    val rivalStyle: RivalStyle = RivalStyle.BALANCED,
    val bike: BikeDefinition,
    val color: BikeColorOption,
    val upgrades: BikeUpgradeState,
    val stats: ComputedBikeStats,
    val visualUpgrades: BikeVisualUpgrades,
    val skillMultiplier: Float,
    val launchDelaySec: Float,
    val launchBonus: Float,
    val shiftAccuracy: Float,
    val nitroTriggerFraction: Float,
    val willFalseStart: Boolean = false,
    val rewardCoinsWin: Int,
    val rewardCoinsLose: Int,
    val isGhost: Boolean = false,
) {
    val specLabel: String
        get() = if (isGhost) "BAYANGAN REKOR" else upgrades.displaySpecLabel(bike)

    val labelText: String
        get() = if (isGhost) {
            "GHOST: ${bike.shortName} (${stats.effectiveCc}cc)"
        } else {
            "$rivalName • ${bike.shortName} (${stats.effectiveCc}cc) • $specLabel"
        }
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
    val engineTempC: Float = 74f,
    val overheatTimer: Float = 0f,
    val finishTimeSec: Float? = null,
    val maxSpeedKmh: Float = 0f,
    val launchQualityBonus: Float = 0f,
    val perfectShiftStreak: Int = 0,
) {
    val speedKmh: Float get() = speedMs * 3.6f
}

data class RaceResult(
    val mode: RaceMode,
    val won: Boolean,
    val falseStart: Boolean,
    val engineBlown: Boolean = false,
    val opponentFalseStarted: Boolean = false,
    val distance: RaceDistance,
    val weather: WeatherCondition = WeatherCondition.CLEAR,
    val playerTimeSec: Float,
    val opponentTimeSec: Float,
    val reactionTimeSec: Float? = null,
    val timeDiffSec: Float,
    val maxSpeedKmh: Float,
    val racePrizeCoins: Int,
    val betCoins: Int,
    val betPayoutDelta: Int,
    val coinsCreditedAtFinish: Int,
    val isNewBestTime: Boolean,
    val careerStageId: String? = null,
    val tournamentRoundIndex: Int? = null,
    val policeTriggeredAfterFinish: Boolean = false,
    val teamMatchState: TeamMatchState? = null,
    val hasReplay: Boolean = false,
    val replayAutoSlow: Boolean = false,
)

data class RaceSnapshot(
    val mode: RaceMode = RaceMode.QUICK_RACE,
    val distance: RaceDistance = RaceDistance.M201,
    val weather: WeatherCondition = WeatherCondition.CLEAR,
    val playerTire: TireCompound = TireCompound.DRY,
    val fuelType: FuelType = FuelType.BENSIN,
    val playerCondition: BikeCondition = BikeCondition.SEHAT,
    val playerTeamName: String = "",
    val swappedEngineBike: BikeDefinition? = null,
    val activeJockey: JockeyProfile? = null,
    val teamMatchState: TeamMatchState? = null,
    val phase: RacePhase = RacePhase.INTRO,
    val countdownTimer: Float = 0f,
    val raceTimeSec: Float = 0f,
    val reactionTimeSec: Float? = null,
    val greenStartTimestampSec: Float? = null,
    val betCoins: Int = 0,
    val player: RacerState = RacerState(),
    val opponent: RacerState = RacerState(),
    val opponentSetup: OpponentSetup,
    val ghostRecording: GhostRecording? = null,
    val careerStage: CareerStage? = null,
    val tournamentRoundIndex: Int? = null,
    val playerBike: BikeDefinition,
    val playerColor: BikeColorOption,
    val playerStats: ComputedBikeStats,
    val playerVisualUpgrades: BikeVisualUpgrades = BikeVisualUpgrades(),
    val playerSpecLabel: String = "Standar",
    val playerHeatLoad: Float = 0f,
    val isGasHeld: Boolean = false,
    val isGeberHeld: Boolean = false,
    val isClutchHeld: Boolean = false,
    val screenShake: Float = 0f,
    val cameraDistanceM: Float = 0f,
    val feedback: RaceFeedback? = null,
    val particles: List<RaceParticle> = emptyList(),
    val policeChase: PoliceChaseState? = null,
    val result: RaceResult? = null,
    val replayRecording: ReplayRecording? = null,
    val replayTimeSec: Float = 0f,
    val replaySpeed: Float = 1f,
    val replayPaused: Boolean = false,
    val greenZoneLow: Float = 0.62f,
    val greenZoneHigh: Float = 0.85f,
) {
    val currentRpmValue: Int
        get() = (player.rpmNormalized * playerStats.rpmLimit).toInt()
}
