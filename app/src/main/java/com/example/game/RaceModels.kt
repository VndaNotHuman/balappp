package com.example.game

import com.example.data.BikeColorOption
import com.example.data.BikeCondition
import com.example.data.BikeDefinition
import com.example.data.BikeUpgradeState
import com.example.data.BikeVisualUpgrades
import com.example.data.CarbEvalResult
import com.example.data.CareerStage
import com.example.data.ComputedBikeStats
import com.example.data.ContractedJockey
import com.example.data.ExhaustBrand
import com.example.data.FuelType
import com.example.data.GhostRecording
import com.example.data.JockeyControlMode
import com.example.data.JockeyInstruction
import com.example.data.JockeyProfile
import com.example.data.JockeyTrait
import com.example.data.MechanicDuelStyle
import com.example.data.NpcJockeyPersonality
import com.example.data.OpponentThreatLevel
import com.example.data.RaceDistance
import com.example.data.RaceMode
import com.example.data.RentalJockeyDef
import com.example.data.RivalStyle
import com.example.data.RookieState
import com.example.data.StoryRivalDef
import com.example.data.TeamMatchState
import com.example.data.TireCompound
import com.example.data.TrackVenue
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
    FLIPPED_CRASH,
    FINISHED,
}

data class ExtraRacerRenderState(
    val id: String,
    val label: String,
    val isTeammate: Boolean,
    val setup: OpponentSetup,
    val state: RacerState = RacerState(),
    val laneFraction: Float = 0.62f,
    val flipped: Boolean = false,
)

data class ExtraReplayFrame(
    val id: String,
    val distM: Float,
    val wheelie: Float,
    val speedKmh: Float,
    val flame: Boolean,
    val nitro: Boolean,
    val flipped: Boolean = false,
)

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
    val playerFlipped: Boolean = false,
    val oppFlipped: Boolean = false,
    val extras: List<ExtraReplayFrame> = emptyList(),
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
    val raidCancelsRace: Boolean = false,
    val escapeTapProgress: Float = 0.35f,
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
    val hasAntiOverheat: Boolean = false,
    val hasOilCooler: Boolean = false,
    val npcPersonality: NpcJockeyPersonality? = null,
    val rivalMechanicStyle: MechanicDuelStyle? = null,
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
    val flippedCrash: Boolean = false,
    val opponentFalseStarted: Boolean = false,
    val distance: RaceDistance,
    val venue: TrackVenue = TrackVenue.JALAN_TOL,
    val weather: WeatherCondition = WeatherCondition.CLEAR,
    val playerTimeSec: Float,
    val opponentTimeSec: Float,
    val reactionTimeSec: Float? = null,
    val timeDiffSec: Float,
    val maxSpeedKmh: Float,
    val racePrizeCoins: Int,
    val betCoins: Int,
    val betPayoutDelta: Int,
    val wheelieBonusCoins: Int = 0,
    val coinsCreditedAtFinish: Int,
    val isNewBestTime: Boolean,
    val careerStageId: String? = null,
    val tournamentRoundIndex: Int? = null,
    val storyRivalId: String? = null,
    val policeTriggeredAfterFinish: Boolean = false,
    val raidCaught: Boolean = false,
    val pinkSlipBet: Boolean = false,
    val pinkSlipWonBikeId: String? = null,
    val pinkSlipLostBikeId: String? = null,
    val rarePartAwardedId: String? = null,
    val jockeySalaryPaid: Int = 0,
    val usedJockeyMode: JockeyControlMode = JockeyControlMode.SELF,
    val teamMatchState: TeamMatchState? = null,
    val hasReplay: Boolean = false,
    val replayAutoSlow: Boolean = false,
)

data class RaceSnapshot(
    val mode: RaceMode = RaceMode.QUICK_RACE,
    val distance: RaceDistance = RaceDistance.M201,
    val trackVenue: TrackVenue = TrackVenue.JALAN_TOL,
    val weather: WeatherCondition = WeatherCondition.CLEAR,
    val playerTire: TireCompound = TireCompound.DRY,
    val fuelType: FuelType = FuelType.BENSIN,
    val exhaustBrand: ExhaustBrand = ExhaustBrand.STANDAR,
    val carbEval: CarbEvalResult? = null,
    val oilPercent: Int = 100,
    val playerCondition: BikeCondition = BikeCondition.SEHAT,
    val playerTeamName: String = "",
    val swappedEngineBike: BikeDefinition? = null,
    val activeJockey: JockeyProfile? = null,
    val jockeyControlMode: JockeyControlMode = JockeyControlMode.SELF,
    val activeRentalJockey: RentalJockeyDef? = null,
    val activePermanentJockey: com.example.data.ActivePermanentJockey? = null,
    val isAiDrivingPlayerBike: Boolean = false,
    val activeDriverLabel: String = "Kamu",
    val activeDriverQuote: String? = null,
    val teamMatchState: TeamMatchState? = null,
    val extraRacers: List<ExtraRacerRenderState> = emptyList(),
    val storyRival: StoryRivalDef? = null,
    val pinkSlipBet: Boolean = false,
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
    val isWheelieHeld: Boolean = false,
    val wheelieHoldAccumSec: Float = 0f,
    val wheelieBonusCoins: Int = 0,
    val wheelieStyleText: String? = null,
    val wheelieFlipped: Boolean = false,
    val crowdCheerIntensity: Float = 0f,
    val crowdCheerText: String? = null,
    val launchControlResult: String? = null,
    val screenShake: Float = 0f,
    val cameraDistanceM: Float = 0f,
    val cameraZoom: Float = 1f,
    val playerHasAntiOverheat: Boolean = false,
    val playerHasOilCooler: Boolean = false,
    val jockeyCanRun: Boolean = true,
    val jockeyRefusalReason: String? = null,
    val jockeyInstruction: JockeyInstruction? = null,
    val instructionCooldownSec: Float = 0f,
    val jockeyLiveComment: String? = null,
    val isSpectatorDuel: Boolean = false,
    // ── Sixth Big Update fields ──
    val activeSecondJockey: ContractedJockey? = null,
    val activeRookieDriver: RookieState? = null,
    val manualShiftMode: Boolean = false,
    val downshiftCooldownSec: Float = 0f,
    val postDownshiftGeberTimer: Float = 0f,
    val momentumUsesLeft: Int = 2,
    val momentumStartUsed: Boolean = false,
    val momentumMidUsed: Boolean = false,
    val momentumActiveTimer: Float = 0f,
    val momentumWindowOpen: Boolean = false,
    val nitroChargesLeft: Int = 1,
    val nitroPowerMult: Float = 1.0f,
    val driverFatiguePct: Int = 0,
    val driverTrait: JockeyTrait? = null,
    val opponentThreat: OpponentThreatLevel = OpponentThreatLevel.BALANCED,
    val opponentBannedParts: Boolean = false,
    val playerBannedParts: Boolean = false,
    val scrutineeringDisqualifiedOpp: Boolean = false,
    val scrutineeringNote: String? = null,
    val jockeyAutoSuggestRaka: Boolean = false,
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
    // ── Seventh Big Update fields ──
    val isTestRide: Boolean = false,
    val jockeyDownshiftToOneActive: Boolean = false,
    val jockeyDownshiftStepTimer: Float = 0f,
    val eliminationCountdownSec: Float = 0f,
    val eliminationIntervalSec: Float = 6.5f,
    val eliminationTotalAlive: Int = 0,
    val eliminationDoubleNext: Boolean = false,
    val eliminationPlayerEliminatedPos: Int? = null,
    val eliminationLastText: String? = null,
    val eliminatedRacerNames: Set<String> = emptySet(),
    val rainIntensity: Float = 0f,
    val rainEventText: String? = null,
    val rainChangedOnce: Boolean = false,
    val isEnduranceWheelie: Boolean = false,
    val enduranceZoneActive: Boolean = false,
    val enduranceBalance: Float = 0.0f, // -1..+1 (0 safe green, ±0.55 yellow, ±0.82 red, >=1 flip!)
    val enduranceJockeyWheelieOn: Boolean = false,
    val endurancePlayerWheelieM: Float = 0f,
    val enduranceBestWheelieM: Float = 0f,
    val enduranceOppWheelieM: Float = 0f,
    val endurancePitCount: Int = 0,
    val enduranceTirePct: Float = 100f,
    val enduranceFuelPct: Float = 100f,
    val enduranceOilPct: Float = 100f,
    val endurancePitCooldownSec: Float = 0f,
    val enduranceWarningText: String? = null,
    val team3v3Active: Boolean = false,
    val team3v3ScorePlayer: Int = 0,
    val team3v3ScoreEnemy: Int = 0,
    val team3v3OrderLabel: String = "Bebas",
    val relayLegIndex: Int = 0,
    val relayGapBanner: String? = null,
    val isSmuggledChaos: Boolean = false,
    val isSpecEqualLocked: Boolean = false,
    val specBikeLabel: String? = null,
    val modeBannerText: String? = null,
    val maxSpeedKmhRecorded: Int = 0,
    val v7SummaryLines: List<String> = emptyList(),
) {
    val currentRpmValue: Int
        get() = (player.rpmNormalized * playerStats.rpmLimit).toInt()
}
