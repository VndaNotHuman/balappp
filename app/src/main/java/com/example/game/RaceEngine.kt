package com.example.game

import com.example.data.ActivePermanentJockey
import com.example.data.BikeCatalog
import com.example.data.BikeClassTier
import com.example.data.BikeColorOption
import com.example.data.BikeCondition
import com.example.data.BikeCustomization
import com.example.data.BikeDefinition
import com.example.data.BikeFrameMod
import com.example.data.BikeTuning
import com.example.data.BikeUpgradeState
import com.example.data.BlackMarketItemDef
import com.example.data.CarbEvalResult
import com.example.data.CarbFuelCalculator
import com.example.data.CareerStage
import com.example.data.ContractedJockey
import com.example.data.EcuMapEval
import com.example.data.ExhaustBrand
import com.example.data.FuelType
import com.example.data.GhostFrame
import com.example.data.GhostRecording
import com.example.data.JockeyControlMode
import com.example.data.JockeyInstruction
import com.example.data.JockeyProfile
import com.example.data.JockeyTrait
import com.example.data.MechanicDuelStyle
import com.example.data.NpcJockeyPersonality
import com.example.data.OilServiceHelper
import com.example.data.OpponentThreatLevel
import com.example.data.RaceDistance
import com.example.data.RaceMode
import com.example.data.RarePartDef
import com.example.data.RentalJockeyDef
import com.example.data.RivalCatalog
import com.example.data.RivalStyle
import com.example.data.RookieState
import com.example.data.StoryRivalDef
import com.example.data.Team2v2Format
import com.example.data.TeamMatchState
import com.example.data.TeamRaceLegSummary
import com.example.data.TireCompound
import com.example.data.TournamentHelper
import com.example.data.TrackVenue
import com.example.data.WeatherCondition
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

class RaceEngine(
    private val soundEngine: SoundEngine,
    private val onRaceComplete: (RaceResult, BikeDefinition, List<GhostFrame>) -> Unit,
    private val onPoliceResolved: (escaped: Boolean, coinsDelta: Int) -> Unit = { _, _ -> },
) {
    private var gasHeld = false
    private var geberHeld = false
    private var clutchHeld = false
    private var wheelieHeld = false
    private var smokeSpawnAccum = 0f
    private var opponentSmokeAccum = 0f
    private var ghostSampleAccum = 0f
    private var replaySampleAccum = 0f
    private var pendingFinishHandled = false
    private var currentBestTimeSec: Float? = null
    private var nextAiShiftRpm = 0.80f
    private var nextPlayerAiShiftRpm = 0.78f
    private var nextExtraShiftRpms = mutableMapOf<String, Float>()
    private var lastWheelieBonusStep = 0
    private var raidCheckedThisRace = false
    private var recordedFrames = mutableListOf<GhostFrame>()
    private var replayFrames = mutableListOf<ReplayFrame>()

    fun createRandomOpponent(
        playerBike: BikeDefinition,
        playerUpgrades: BikeUpgradeState,
        distance: RaceDistance,
    ): OpponentSetup {
        val profile = RivalCatalog.profiles.random()
        val bike = BikeCatalog.byId(profile.bikeId)
        val color = BikeCatalog.opponentRandomColors.random()

        val tierRoll = Random.nextInt(100)
        val delta = when {
            playerUpgrades.engineSpecTier == 0 -> if (tierRoll < 68) 0 else 1
            tierRoll < 20 -> -1
            tierRoll < 68 -> 0
            else -> 1
        }
        val oppTier = (playerUpgrades.engineSpecTier + delta).coerceIn(0, 5)
        val playerParts = BikeCatalog.partsFor(playerBike).filter { !it.isSupportPart }
        val avgLvl = if (playerParts.isNotEmpty()) {
            playerParts.map { playerUpgrades.levelOf(it) }.average().toFloat()
        } else 1f

        val spawnFreeSpec = (avgLvl >= 3.2f && Random.nextFloat() < 0.62f) ||
            (oppTier >= 2 && Random.nextFloat() < 0.42f) ||
            (oppTier >= 4 && Random.nextFloat() < 0.68f)

        val oppParts = mutableMapOf<String, Int>()
        for (part in BikeCatalog.partsFor(bike)) {
            oppParts[part.key] = if (spawnFreeSpec) 5 else (avgLvl.toInt() + Random.nextInt(-1, 2)).coerceIn(1, 5)
        }
        val oppUpgrades = BikeUpgradeState(engineSpecTier = oppTier, partLevels = oppParts)
        val oppStats = BikeCatalog.computeStats(bike, oppUpgrades)
        val style = if (bike.isTwoStroke && Random.nextFloat() < 0.6f) RivalStyle.TWO_STROKE_BEAST else profile.style

        val aiPersona = Random.nextInt(100)
        val baseSkill = when {
            aiPersona < 28 -> 0.95f
            aiPersona < 72 -> 1.01f
            else -> 1.05f
        } + style.topEndBias

        val willFalse = Random.nextFloat() < style.falseStartChance
        val freeBonusCoins = if (spawnFreeSpec) 220 else 0
        val baseWin = 290 + oppTier * 230 + freeBonusCoins + (oppStats.topSpeedKmh.toInt() - 95).coerceAtLeast(0) * 4
        val rewardWin = (baseWin * distance.coinMultiplier).toInt()
        val rewardLose = ((75 + oppTier * 35) * (0.75f + distance.coinMultiplier * 0.28f)).toInt()

        return OpponentSetup(
            rivalName = profile.name,
            rivalStyle = style,
            bike = bike,
            color = color,
            upgrades = oppUpgrades,
            stats = oppStats,
            visualUpgrades = oppUpgrades.visualUpgradesFor(bike),
            skillMultiplier = baseSkill.coerceIn(0.88f, 1.12f),
            launchDelaySec = (0.09f + style.launchDelayBias + Random.nextFloat() * 0.06f).coerceIn(0.02f, 0.26f),
            launchBonus = (0.08f + style.launchBonusBias).coerceIn(-0.08f, 0.30f),
            shiftAccuracy = (0.75f + style.shiftAccBias).coerceIn(0.48f, 0.94f),
            nitroTriggerFraction = if (distance == RaceDistance.M201 && oppTier < 2) 1.2f else 0.42f + Random.nextFloat() * 0.28f,
            willFalseStart = willFalse,
            rewardCoinsWin = rewardWin,
            rewardCoinsLose = rewardLose,
        )
    }

    fun createCareerOpponent(stage: CareerStage): OpponentSetup {
        val bike = BikeCatalog.byId(stage.bikeId)
        val color = bike.palette.random()
        val oppParts = BikeCatalog.partsFor(bike).associate { it.key to stage.partLevel.coerceIn(1, 5) }
        val oppUpgrades = BikeUpgradeState(stage.engineTier, oppParts)
        val oppStats = BikeCatalog.computeStats(bike, oppUpgrades)
        val style = stage.rivalStyle
        val skill = (if (stage.isBoss) 1.04f else 0.96f) + style.topEndBias

        return OpponentSetup(
            rivalName = stage.rivalName,
            rivalStyle = style,
            bike = bike,
            color = color,
            upgrades = oppUpgrades,
            stats = oppStats,
            visualUpgrades = oppUpgrades.visualUpgradesFor(bike),
            skillMultiplier = skill.coerceIn(0.90f, 1.12f),
            launchDelaySec = (0.08f + style.launchDelayBias).coerceIn(0.02f, 0.22f),
            launchBonus = (0.10f + style.launchBonusBias).coerceIn(-0.05f, 0.30f),
            shiftAccuracy = if (stage.isBoss) 0.88f else 0.72f,
            nitroTriggerFraction = 0.40f + Random.nextFloat() * 0.25f,
            willFalseStart = false,
            rewardCoinsWin = stage.rewardCoins,
            rewardCoinsLose = (stage.rewardCoins * 0.18f).toInt().coerceAtLeast(100),
        )
    }

    fun createTournamentOpponent(rivalId: String, roundIndex: Int): OpponentSetup {
        val profile = RivalCatalog.byId(rivalId)
        val bike = BikeCatalog.byId(profile.bikeId)
        val color = bike.palette.getOrElse(profile.colorIndex) { bike.palette.first() }
        val tier = (roundIndex + 1).coerceIn(1, 5)
        val partLvl = (roundIndex + 2).coerceIn(2, 5)
        val oppParts = BikeCatalog.partsFor(bike).associate { it.key to partLvl }
        val oppUpgrades = BikeUpgradeState(tier, oppParts)
        val oppStats = BikeCatalog.computeStats(bike, oppUpgrades)
        val prize = TournamentHelper.roundPrize(roundIndex)

        return OpponentSetup(
            rivalName = "${profile.name} (${TournamentHelper.roundLabel(roundIndex)})",
            rivalStyle = profile.style,
            bike = bike,
            color = color,
            upgrades = oppUpgrades,
            stats = oppStats,
            visualUpgrades = oppUpgrades.visualUpgradesFor(bike),
            skillMultiplier = (0.94f + roundIndex * 0.042f + profile.style.topEndBias).coerceIn(0.90f, 1.14f),
            launchDelaySec = (0.11f - roundIndex * 0.02f + profile.style.launchDelayBias).coerceIn(0.02f, 0.24f),
            launchBonus = (0.06f + roundIndex * 0.04f + profile.style.launchBonusBias).coerceIn(-0.04f, 0.30f),
            shiftAccuracy = (0.68f + roundIndex * 0.08f + profile.style.shiftAccBias).coerceIn(0.50f, 0.96f),
            nitroTriggerFraction = 0.45f,
            willFalseStart = roundIndex == 0 && Random.nextFloat() < profile.style.falseStartChance * 0.5f,
            rewardCoinsWin = prize,
            rewardCoinsLose = 150,
        )
    }

    fun createFfaOpponent(
        playerUpgrades: BikeUpgradeState,
        distance: RaceDistance,
        referenceBike: BikeDefinition? = null,
        isContender: Boolean = false,
        winStreak: Int = 0,
        loseStreak: Int = 0,
    ): OpponentSetup {
        val profile = RivalCatalog.sleepProfiles.random()
        // Fun FFA mixes ALL bike families (bebek, matic selundupan, 2-tak, big bike 250-1000cc!) while matching tier fairly
        val pool = when {
            referenceBike != null && referenceBike.classTier.tier >= 5 -> BikeCatalog.allBikes.filter { it.classTier.tier >= 3 || it.isSmuggled }
            referenceBike != null && referenceBike.isBigBike -> BikeCatalog.allBikes.filter { it.isBigBike || it.isSmuggled }
            referenceBike != null && referenceBike.isSleepEngine -> BikeCatalog.allBikes.filter { it.isSleepEngine || it.isSmuggled || it.classTier == BikeClassTier.CC_250 }
            else -> BikeCatalog.allBikes.filter { !it.isBigBike || it.classTier == BikeClassTier.CC_250 }
        }.ifEmpty { BikeCatalog.allBikes }
        val bike = pool.random()
        val color = BikeCatalog.opponentRandomColors.random()
        val oppTier = (playerUpgrades.engineSpecTier + (if (isContender) 0 else -1) + Random.nextInt(0, 2)).coerceIn(1, 5)
        val oppParts = BikeCatalog.partsFor(bike).associate { it.key to Random.nextInt(3, 6) }
        val oppUpgrades = BikeUpgradeState(oppTier, oppParts)
        val oppStats = BikeCatalog.computeStats(bike, oppUpgrades)
        val streakBias = (winStreak.coerceAtMost(6) * 0.014f) - (loseStreak.coerceAtMost(4) * 0.015f)
        val contenderBias = if (isContender) 0.045f else -0.025f
        val rewardWin = ((950 + oppTier * 360 + (if (bike.isBigBike) 1400 else 0)) * distance.coinMultiplier).toInt()
        val rewardLose = (220 * distance.coinMultiplier).toInt()

        return OpponentSetup(
            rivalName = "${profile.name} [FFA]",
            rivalStyle = profile.style,
            bike = bike,
            color = color,
            upgrades = oppUpgrades,
            stats = oppStats,
            visualUpgrades = oppUpgrades.visualUpgradesFor(bike),
            skillMultiplier = (0.95f + contenderBias + streakBias + Random.nextFloat() * 0.08f + profile.style.topEndBias).coerceIn(0.88f, 1.18f),
            launchDelaySec = (0.06f + profile.style.launchDelayBias + Random.nextFloat() * 0.05f - (if (isContender) 0.02f else 0f)).coerceIn(0.02f, 0.22f),
            launchBonus = (0.10f + profile.style.launchBonusBias + (if (isContender) 0.04f else 0f)).coerceIn(0.0f, 0.32f),
            shiftAccuracy = (0.78f + profile.style.shiftAccBias + (if (isContender) 0.06f else 0f)).coerceIn(0.55f, 0.96f),
            nitroTriggerFraction = 0.38f + Random.nextFloat() * 0.26f,
            willFalseStart = false,
            rewardCoinsWin = rewardWin,
            rewardCoinsLose = rewardLose,
            hasOilCooler = Random.nextFloat() < 0.45f,
            hasAntiOverheat = isContender && Random.nextFloat() < 0.35f,
        )
    }

    fun createTeamOpponent(
        rivalName: String,
        bikeId: String,
        playerUpgrades: BikeUpgradeState,
        distance: RaceDistance,
        legIndex: Int,
    ): OpponentSetup {
        val bike = BikeCatalog.byId(bikeId)
        val color = BikeCatalog.opponentRandomColors.random()
        val oppTier = (playerUpgrades.engineSpecTier + if (legIndex == 0) 0 else Random.nextInt(0, 2)).coerceIn(0, 5)
        val partLvl = (playerUpgrades.partLevels.values.average().takeIf { !it.isNaN() }?.toInt() ?: 2).coerceIn(1, 5)
        val oppParts = BikeCatalog.partsFor(bike).associate { it.key to partLvl }
        val oppUpgrades = BikeUpgradeState(oppTier, oppParts)
        val oppStats = BikeCatalog.computeStats(bike, oppUpgrades)
        val winPrize = ((450 + oppTier * 200) * distance.coinMultiplier).toInt()
        return OpponentSetup(
            rivalName = "$rivalName [TIM]",
            rivalStyle = if (bike.isTwoStroke) RivalStyle.TWO_STROKE_BEAST else RivalStyle.BALANCED,
            bike = bike,
            color = color,
            upgrades = oppUpgrades,
            stats = oppStats,
            visualUpgrades = oppUpgrades.visualUpgradesFor(bike),
            skillMultiplier = (0.95f + legIndex * 0.03f + Random.nextFloat() * 0.08f).coerceIn(0.90f, 1.12f),
            launchDelaySec = (0.08f + Random.nextFloat() * 0.06f).coerceIn(0.03f, 0.20f),
            launchBonus = 0.08f + Random.nextFloat() * 0.08f,
            shiftAccuracy = 0.78f,
            nitroTriggerFraction = 0.45f,
            willFalseStart = false,
            rewardCoinsWin = winPrize,
            rewardCoinsLose = (winPrize * 0.3f).toInt().coerceAtLeast(100),
        )
    }

    fun createStoryRivalOpponent(rival: StoryRivalDef): OpponentSetup {
        val bike = BikeCatalog.byId(rival.bikeId)
        val color = bike.palette.random()
        val oppParts = BikeCatalog.partsFor(bike).associate { it.key to rival.partLevel.coerceIn(1, 5) }
        val oppUpgrades = BikeUpgradeState(rival.engineTier.coerceIn(0, 5), oppParts)
        val oppStats = BikeCatalog.computeStats(bike, oppUpgrades)
        val style = rival.style
        val skill = (0.98f + rival.order * 0.022f + style.topEndBias).coerceIn(0.92f, 1.15f)
        return OpponentSetup(
            rivalName = "${rival.name}",
            rivalStyle = style,
            bike = bike,
            color = color,
            upgrades = oppUpgrades,
            stats = oppStats,
            visualUpgrades = oppUpgrades.visualUpgradesFor(bike),
            skillMultiplier = skill,
            launchDelaySec = (0.07f + style.launchDelayBias).coerceIn(0.02f, 0.20f),
            launchBonus = (0.10f + style.launchBonusBias).coerceIn(0.0f, 0.30f),
            shiftAccuracy = (0.76f + rival.order * 0.03f).coerceIn(0.72f, 0.95f),
            nitroTriggerFraction = 0.42f + Random.nextFloat() * 0.20f,
            willFalseStart = false,
            rewardCoinsWin = rival.rewardCoins,
            rewardCoinsLose = (rival.rewardCoins * 0.16f).toInt().coerceAtLeast(150),
        )
    }

    fun newRaceSnapshot(
        mode: RaceMode = RaceMode.QUICK_RACE,
        playerBike: BikeDefinition,
        playerColor: BikeColorOption,
        playerUpgrades: BikeUpgradeState,
        playerTuning: BikeTuning = BikeTuning.DEFAULT,
        playerCustom: BikeCustomization = BikeCustomization(),
        playerTire: TireCompound = TireCompound.DRY,
        distance: RaceDistance,
        trackVenue: TrackVenue = TrackVenue.JALAN_TOL,
        weather: WeatherCondition = WeatherCondition.CLEAR,
        bestTimeForBikeAndDist: Float? = null,
        ghostRecording: GhostRecording? = null,
        careerStage: CareerStage? = null,
        tournamentRoundIndex: Int? = null,
        tournamentRivalId: String? = null,
        storyRival: StoryRivalDef? = null,
        betCoins: Int = 0,
        pinkSlipBet: Boolean = false,
        swappedEngineBike: BikeDefinition? = null,
        fuel: FuelType = FuelType.BENSIN,
        oilPercent: Int = 100,
        rareParts: List<RarePartDef> = emptyList(),
        condition: BikeCondition = BikeCondition.SEHAT,
        jockey: JockeyProfile? = null,
        jockeyControlMode: JockeyControlMode = JockeyControlMode.SELF,
        rentalJockey: RentalJockeyDef? = null,
        permanentJockey: ActivePermanentJockey? = null,
        mechanicHeatReduction: Float = 0f,
        teamName: String = "",
        teamMatchState: TeamMatchState? = null,
        teammateName: String = "Rekan Tim",
        teammateBikeId: String? = null,
        frameMod: BikeFrameMod = BikeFrameMod.STOCK,
        ecuEval: EcuMapEval? = null,
        sponsorStickerText: String = "",
        restorationStage: Int = 5,
        hasPillionPassenger: Boolean = false,
        policeChanceBoost: Float = 0f,
        hasAntiOverheat: Boolean = false,
        hasOilCooler: Boolean = false,
        customOpponent: OpponentSetup? = null,
        isSpectatorDuel: Boolean = false,
        jockeyCanRun: Boolean = true,
        jockeyRefusalReason: String? = null,
        secondJockey: ContractedJockey? = null,
        rookieDriver: RookieState? = null,
        blackMarketItems: List<BlackMarketItemDef> = emptyList(),
        bigBikePartLevels: Map<String, Int> = emptyMap(),
        manualShiftMode: Boolean = false,
        driverWinStreak: Int = 0,
        driverLoseStreak: Int = 0,
        jockeyAutoSuggestRaka: Boolean = false,
    ): RaceSnapshot {
        gasHeld = false
        geberHeld = false
        clutchHeld = false
        wheelieHeld = false
        smokeSpawnAccum = 0f
        opponentSmokeAccum = 0f
        ghostSampleAccum = 0f
        replaySampleAccum = 0f
        pendingFinishHandled = false
        currentBestTimeSec = bestTimeForBikeAndDist
        nextAiShiftRpm = 0.76f + Random.nextFloat() * 0.14f
        nextPlayerAiShiftRpm = 0.76f + Random.nextFloat() * 0.12f
        nextExtraShiftRpms = mutableMapOf()
        lastWheelieBonusStep = 0
        raidCheckedThisRace = false
        recordedFrames = mutableListOf(GhostFrame(0f, 0f, 0f, 1))
        replayFrames = mutableListOf()

        val isRelayRace2 = mode == RaceMode.TEAM_2V2_RELAY && (teamMatchState?.currentRaceIndex ?: 0) == 1
        val allowsAiJockey = mode != RaceMode.ROOKIE_DEBUT && mode != RaceMode.JOCKEY_SPAR && !isRelayRace2
        val effectiveJockeyMode = when {
            isRelayRace2 -> JockeyControlMode.SELF
            mode == RaceMode.MECHANIC_DUEL || mode == RaceMode.JOCKEY_DUEL -> JockeyControlMode.PERMANENT
            !allowsAiJockey -> JockeyControlMode.SELF
            jockeyControlMode == JockeyControlMode.RENTAL && rentalJockey != null -> JockeyControlMode.RENTAL
            jockeyControlMode == JockeyControlMode.PERMANENT && permanentJockey != null && jockeyCanRun -> JockeyControlMode.PERMANENT
            jockeyControlMode == JockeyControlMode.SECOND && secondJockey != null && jockeyCanRun -> JockeyControlMode.SECOND
            jockeyControlMode == JockeyControlMode.ROOKIE && rookieDriver != null && jockeyCanRun -> JockeyControlMode.ROOKIE
            else -> JockeyControlMode.SELF
        }
        val activeRental = if (effectiveJockeyMode == JockeyControlMode.RENTAL) rentalJockey else null
        val activePerm = if (effectiveJockeyMode == JockeyControlMode.PERMANENT) permanentJockey else null
        val activeSecond = if (effectiveJockeyMode == JockeyControlMode.SECOND) secondJockey else null
        val activeRookie = if (effectiveJockeyMode == JockeyControlMode.ROOKIE) rookieDriver else null
        val isAiDriving = isRelayRace2 || isSpectatorDuel || mode == RaceMode.MECHANIC_DUEL || mode == RaceMode.JOCKEY_DUEL || effectiveJockeyMode != JockeyControlMode.SELF

        // If Relay Race 2, AI teammate rides teammate's bike in player lane!
        val riderBike = if (isRelayRace2 && !teammateBikeId.isNullOrBlank()) BikeCatalog.byId(teammateBikeId) else playerBike
        val riderSwapBike = if (isRelayRace2) null else swappedEngineBike
        val riderColor = if (isRelayRace2) riderBike.palette.first() else playerColor
        val riderUpgrades = if (isRelayRace2) {
            BikeUpgradeState(
                engineSpecTier = playerUpgrades.engineSpecTier,
                partLevels = BikeCatalog.partsFor(riderBike).associate { it.key to 3.coerceAtLeast(playerUpgrades.partLevels.values.average().takeIf { !it.isNaN() }?.toInt() ?: 2).coerceAtMost(5) },
            )
        } else playerUpgrades

        val jockeyWeightOverride = when {
            activeRental != null -> activeRental.weightKg
            activePerm != null -> activePerm.weightKg
            else -> null
        }

        val effectiveExhaust = if (isRelayRace2) ExhaustBrand.PROLINER else playerCustom.exhaustBrand
        val effectiveRareParts = if (isRelayRace2) emptyList() else rareParts
        val effectiveOil = if (isRelayRace2) 92 else oilPercent

        val playerStats = BikeCatalog.computeStats(
            bike = riderBike,
            upgrades = riderUpgrades,
            tuning = if (isRelayRace2) BikeTuning.DEFAULT else playerTuning,
            swappedEngineBike = riderSwapBike,
            fuel = fuel,
            condition = condition,
            jockey = jockey,
            mechanicHeatReduction = mechanicHeatReduction,
            oilPercent = effectiveOil,
            exhaustBrand = effectiveExhaust,
            rareParts = effectiveRareParts,
            jockeyWeightOverrideKg = jockeyWeightOverride,
            tireWidthStyle = if (isRelayRace2) com.example.data.TireWidthStyle.NORMAL else playerCustom.tireWidthStyle,
            frameMod = if (isRelayRace2) BikeFrameMod.STOCK else frameMod,
            ecuEval = if (isRelayRace2) null else ecuEval,
            hasPillionPassenger = if (isRelayRace2) false else hasPillionPassenger,
            blackMarketItems = if (isRelayRace2) emptyList() else blackMarketItems,
            bigBikePartLevels = if (isRelayRace2) emptyMap() else bigBikePartLevels,
        )

        val helmetHex = when {
            activeRental != null -> activeRental.helmetHex
            activePerm != null -> activePerm.candidate.helmetHex
            isRelayRace2 -> 0xFF38BDF8L
            else -> null
        }
        val shirtHex = when {
            activeRental != null -> activeRental.shirtHex
            activePerm != null -> activePerm.candidate.shirtHex
            isRelayRace2 -> 0xFF0284C7L
            else -> null
        }
        val playerVisuals = riderUpgrades.visualUpgradesFor(
            bike = riderBike,
            custom = if (isRelayRace2) BikeCustomization(exhaustBrand = ExhaustBrand.PROLINER) else playerCustom,
            teamNameSticker = "",
            sponsorStickerText = if (isRelayRace2) "" else sponsorStickerText,
            frameMod = if (isRelayRace2) BikeFrameMod.STOCK else frameMod,
            restorationStage = if (isRelayRace2) 5 else restorationStage,
            showPillionPassenger = if (isRelayRace2) false else hasPillionPassenger,
        ).copy(riderHelmetHex = helmetHex, riderShirtHex = shirtHex)

        val engBike = riderSwapBike ?: riderBike
        val carbEval = CarbFuelCalculator.evaluate(
            setting = if (isRelayRace2) CarbFuelCalculator.optimalFor(riderUpgrades.engineSpecTier, playerStats.effectiveCc, fuel) else playerTuning.carbAfrSetting,
            engineSpecTier = riderUpgrades.engineSpecTier,
            effectiveCc = playerStats.effectiveCc,
            fuel = fuel,
        )

        val opponent = when {
            customOpponent != null -> customOpponent
            mode == RaceMode.GHOST -> OpponentSetup(
                rivalName = "Ghost Rekor",
                rivalStyle = RivalStyle.BALANCED,
                bike = playerBike,
                color = playerColor,
                upgrades = playerUpgrades,
                stats = playerStats,
                visualUpgrades = playerVisuals,
                skillMultiplier = 1f,
                launchDelaySec = 0f,
                launchBonus = 0f,
                shiftAccuracy = 1f,
                nitroTriggerFraction = 2f,
                rewardCoinsWin = (240 * distance.coinMultiplier).toInt(),
                rewardCoinsLose = 60,
                isGhost = true,
            )
            mode == RaceMode.STORY_RIVAL && storyRival != null -> createStoryRivalOpponent(storyRival)
            mode == RaceMode.CAREER && careerStage != null -> createCareerOpponent(careerStage)
            mode == RaceMode.TOURNAMENT && tournamentRoundIndex != null && tournamentRivalId != null ->
                createTournamentOpponent(tournamentRivalId, tournamentRoundIndex)
            mode == RaceMode.FFA_CLASS -> createFfaOpponent(playerUpgrades, distance)
            (mode == RaceMode.TEAM_2V2 || mode == RaceMode.TEAM_2V2_RELAY) && teamMatchState != null -> {
                val leg = teamMatchState.currentRaceIndex
                val rivalName = if (leg == 0) teamMatchState.enemy1Name else teamMatchState.enemy2Name
                val rivalBike = if (leg == 0) teamMatchState.enemy1BikeId else teamMatchState.enemy2BikeId
                createTeamOpponent(rivalName, rivalBike, playerUpgrades, distance, leg)
            }
            else -> createRandomOpponent(playerBike, playerUpgrades, distance)
        }

        // Build extra visible racers for 2v2 4-Motor-Bareng & Fun FFA 4-motor pack!
        val extraRacers = when {
            mode == RaceMode.TEAM_2V2 && teamMatchState != null -> {
                val mateSetup = createTeamOpponent(
                    rivalName = teamMatchState.teammateName,
                    bikeId = teamMatchState.teammateBikeId,
                    playerUpgrades = playerUpgrades,
                    distance = distance,
                    legIndex = 0,
                ).copy(rivalName = teamMatchState.teammateName)
                val enemy2Setup = createTeamOpponent(
                    rivalName = teamMatchState.enemy2Name,
                    bikeId = teamMatchState.enemy2BikeId,
                    playerUpgrades = playerUpgrades,
                    distance = distance,
                    legIndex = 1,
                ).copy(rivalName = teamMatchState.enemy2Name)
                nextExtraShiftRpms["mate"] = 0.78f
                nextExtraShiftRpms["enemy2"] = 0.79f
                listOf(
                    ExtraRacerRenderState("enemy2", teamMatchState.enemy2Name, false, enemy2Setup, laneFraction = 0.61f),
                    ExtraRacerRenderState("mate", teamMatchState.teammateName, true, mateSetup, laneFraction = 0.785f),
                )
            }
            mode == RaceMode.FFA_CLASS -> {
                // Always 2-3 close contenders near player skill + mixed bike pack!
                val f2 = createFfaOpponent(playerUpgrades, distance, riderBike, isContender = true, driverWinStreak, driverLoseStreak)
                val f3 = createFfaOpponent(playerUpgrades, distance, riderBike, isContender = false, driverWinStreak, driverLoseStreak)
                nextExtraShiftRpms["ffa2"] = 0.77f
                nextExtraShiftRpms["ffa3"] = 0.81f
                listOf(
                    ExtraRacerRenderState("ffa2", f2.rivalName.replace(" [FFA]", ""), false, f2, laneFraction = 0.61f),
                    ExtraRacerRenderState("ffa3", f3.rivalName.replace(" [FFA]", ""), false, f3, laneFraction = 0.785f),
                )
            }
            else -> emptyList()
        }

        val rpmLimitBonus = ((playerStats.rpmLimit - 9000) / 6000f) * 0.055f
        val gearShiftBias = ((playerTuning.gearRatio - 1f) * 0.03f)
        val jockeyBonus = jockey?.greenZoneBonus ?: 0f
        val bonus = (playerStats.shiftWindowBonus + jockeyBonus).coerceAtMost(0.11f)
        val greenLow = (if (riderBike.transmission.isManual) 0.68f else 0.62f) - bonus + rpmLimitBonus * 0.55f + gearShiftBias
        val greenHigh = (if (riderBike.transmission.isManual) 0.89f else 0.85f) + rpmLimitBonus * 0.65f + jockeyBonus * 0.35f + gearShiftBias * 0.5f

        val highRpmHeat = ((playerStats.rpmLimit - 11500).coerceAtLeast(0) / 3500f) * 0.16f
        val sleepHeat = if (riderBike.isSleepEngine || engBike.isSleepEngine) 0.18f else 0f
        val baseHeat = (riderUpgrades.engineSpec.heatLoad + highRpmHeat + sleepHeat) *
            fuel.heatMult *
            carbEval.heatMult *
            (ecuEval?.heatMult ?: 1f) *
            OilServiceHelper.heatMultFor(effectiveOil) *
            (activeRental?.overheatRiskMult ?: 1f)

        val driverLabel = when {
            isRelayRace2 -> "AI Teman: ${teamMatchState?.teammateName ?: teammateName}"
            activeRental != null -> "Joki Sewa: ${activeRental.name}"
            activePerm != null -> "Joki: ${activePerm.candidate.name} (Lv.${activePerm.level})"
            activeSecond != null -> "Joki 2: ${activeSecond.name} (${activeSecond.trait.label})"
            activeRookie != null -> "Cadangan: ${activeRookie.name} (Lv.${activeRookie.level})"
            else -> "Kamu"
        }
        val driverQuote = when {
            isRelayRace2 -> "Santai bro, giliran gua yang sikat Race 2!"
            activePerm != null -> activePerm.candidate.quoteBefore
            activeSecond != null -> "\"Siap bos, gua gas sesuai gaya gua!\""
            activeRookie != null -> "\"Deg-degan dikit bang, tapi gua siap belajar!\""
            activeRental != null -> "Siap bos, gua gas motor lu! (${activeRental.weightKg}kg)"
            else -> null
        }

        val effectiveVenue = storyRival?.venue ?: trackVenue
        val allowPinkSlip = pinkSlipBet && mode != RaceMode.GHOST && mode != RaceMode.CAREER && mode != RaceMode.TEAM_2V2 && mode != RaceMode.TEAM_2V2_RELAY

        return RaceSnapshot(
            mode = mode,
            distance = distance,
            trackVenue = effectiveVenue,
            weather = weather,
            playerTire = playerTire,
            fuelType = fuel,
            exhaustBrand = effectiveExhaust,
            carbEval = carbEval,
            oilPercent = effectiveOil,
            playerCondition = condition,
            playerTeamName = teamName,
            swappedEngineBike = riderSwapBike,
            activeJockey = jockey,
            jockeyControlMode = effectiveJockeyMode,
            activeRentalJockey = activeRental,
            activePermanentJockey = activePerm,
            isAiDrivingPlayerBike = isAiDriving,
            activeDriverLabel = driverLabel,
            activeDriverQuote = driverQuote,
            teamMatchState = teamMatchState,
            extraRacers = extraRacers,
            storyRival = storyRival,
            pinkSlipBet = allowPinkSlip,
            phase = RacePhase.INTRO,
            betCoins = if (allowPinkSlip) 0 else betCoins.coerceAtLeast(0),
            opponentSetup = opponent,
            ghostRecording = ghostRecording,
            careerStage = careerStage,
            tournamentRoundIndex = tournamentRoundIndex,
            playerBike = riderBike,
            playerColor = riderColor,
            playerStats = playerStats,
            playerVisualUpgrades = playerVisuals,
            playerSpecLabel = riderUpgrades.displaySpecLabel(engBike),
            playerHeatLoad = baseHeat,
            playerHasAntiOverheat = hasAntiOverheat,
            playerHasOilCooler = hasOilCooler,
            jockeyCanRun = jockeyCanRun,
            jockeyRefusalReason = jockeyRefusalReason,
            isSpectatorDuel = isSpectatorDuel,
            activeSecondJockey = activeSecond,
            activeRookieDriver = activeRookie,
            manualShiftMode = manualShiftMode,
            nitroChargesLeft = 1 + blackMarketItems.sumOf { it.extraNitroCharges },
            nitroPowerMult = blackMarketItems.fold(1.0f) { acc, bm -> acc * bm.nitroPowerMult }.coerceAtMost(1.45f),
            driverFatiguePct = activeSecond?.fatigue ?: 0,
            driverTrait = activeSecond?.trait,
            opponentThreat = run {
                val pScore = playerStats.topSpeedKmh * 0.45f + playerStats.accelRating * 42f
                val oScore = opponent.stats.topSpeedKmh * 0.45f + opponent.stats.accelRating * 42f * opponent.skillMultiplier
                val ratio = oScore / pScore.coerceAtLeast(10f)
                when {
                    ratio < 0.90f -> OpponentThreatLevel.LIGHT
                    ratio < 1.04f -> OpponentThreatLevel.BALANCED
                    ratio < 1.16f -> OpponentThreatLevel.HEAVY
                    else -> OpponentThreatLevel.ELITE
                }
            },
            playerBannedParts = blackMarketItems.any { it.bannedInOfficial } || riderBike.isSmuggled,
            opponentBannedParts = opponent.bike.isSmuggled,
            scrutineeringDisqualifiedOpp = mode == RaceMode.TOURNAMENT && opponent.bike.isSmuggled && Random.nextFloat() < 0.35f,
            scrutineeringNote = if (mode == RaceMode.TOURNAMENT) {
                if (blackMarketItems.any { it.bannedInOfficial } || riderBike.isSmuggled) "⚠ Scrutineering: barang gelap terlarang terdeteksi!"
                else if (opponent.bike.isSmuggled) "Scrutineering resmi memeriksa semua peserta!"
                else null
            } else null,
            jockeyAutoSuggestRaka = jockeyAutoSuggestRaka,
            greenZoneLow = greenLow.coerceIn(0.50f, 0.78f),
            greenZoneHigh = greenHigh.coerceIn(0.80f, 0.95f),
        )
    }

    fun startCountdown(current: RaceSnapshot, confirmedBetCoins: Int): RaceSnapshot {
        if (current.phase != RacePhase.INTRO) return current
        // Occasional random street police raid in Balap Liar / Malam Minggu / Tantang Jalanan!
        val raidChance = when (current.mode) {
            RaceMode.WEEKEND_EVENT -> 0.42f
            RaceMode.CITY_DUEL -> 0.25f
            RaceMode.QUICK_RACE -> 0.22f
            else -> 0f
        }
        if (!raidCheckedThisRace && raidChance > 0f && !current.pinkSlipBet && !current.isAiDrivingPlayerBike && Random.nextFloat() < raidChance) {
            raidCheckedThisRace = true
            soundEngine.playSiren()
            val startX = current.player.distanceM
            val obsList = buildList {
                var x = startX + 34f
                var id = 1
                while (x < startX + 420f) {
                    add(PoliceObstacle(id++, x, Random.nextInt(2), Random.nextInt(3)))
                    x += 28f + Random.nextFloat() * 18f
                }
            }
            return current.copy(
                phase = RacePhase.POLICE_CHASE,
                betCoins = confirmedBetCoins.coerceAtLeast(0),
                feedback = RaceFeedback("RAZIA POLISI! TAP KABUR CEPAT!", FeedbackTone.BAD, 2.2f),
                policeChase = PoliceChaseState(
                    active = true,
                    timeRemainingSec = 7.5f,
                    playerLane = 1,
                    policeGapMeters = 4.0f,
                    obstacles = obsList,
                    bonusCoinsIfEscaped = 450,
                    fineCoinsIfCaught = 300 + (current.playerStats.effectiveCc * 2),
                    sirenPhase = 0f,
                    raidCancelsRace = true,
                    escapeTapProgress = 0.35f,
                ),
            )
        }
        soundEngine.playCountdownRed()
        return current.copy(
            betCoins = if (current.pinkSlipBet) 0 else confirmedBetCoins.coerceAtLeast(0),
            phase = RacePhase.COUNTDOWN_RED,
            countdownTimer = 0f,
            reactionTimeSec = null,
            greenStartTimestampSec = null,
            feedback = RaceFeedback(
                if (current.isAiDrivingPlayerBike) "${current.activeDriverLabel} siap start!" else "Tahan GEBER pas di Hijau (Launch Control)!",
                FeedbackTone.WARN,
                1.6f,
            ),
        )
    }

    fun setWheelieHeld(held: Boolean, current: RaceSnapshot): RaceSnapshot {
        if (current.isAiDrivingPlayerBike || current.phase != RacePhase.RACING) {
            wheelieHeld = false
            return current.copy(isWheelieHeld = false)
        }
        wheelieHeld = held
        return current.copy(isWheelieHeld = held)
    }

    fun tapPoliceEscape(current: RaceSnapshot): RaceSnapshot {
        if (current.phase != RacePhase.POLICE_CHASE) return current
        val chase = current.policeChase ?: return current
        if (!chase.active) return current
        soundEngine.playShiftPop()
        val nextProg = (chase.escapeTapProgress + 0.14f).coerceIn(0f, 1.1f)
        val nextGap = (chase.policeGapMeters + 0.72f).coerceIn(0f, 12f)
        return current.copy(
            screenShake = max(current.screenShake, 0.28f),
            policeChase = chase.copy(escapeTapProgress = nextProg, policeGapMeters = nextGap),
        )
    }

    fun setGeberHeld(held: Boolean, current: RaceSnapshot): RaceSnapshot {
        geberHeld = held
        if (held && isCountdownPhase(current.phase)) {
            if (!current.isGeberHeld && current.player.rpmNormalized < 0.88f) {
                soundEngine.playShiftPop()
            }
        }
        return current.copy(isGeberHeld = held)
    }

    fun setClutchHeld(held: Boolean, current: RaceSnapshot): RaceSnapshot {
        val wasHeld = clutchHeld
        clutchHeld = held
        var updated = current.copy(isClutchHeld = held)
        if (!held && wasHeld && current.phase == RacePhase.RACING && current.playerBike.transmission.isManual) {
            if (current.player.rpmNormalized in current.greenZoneLow..current.greenZoneHigh && current.player.distanceM < 25f) {
                soundEngine.playClutchSnap()
                updated = updated.copy(
                    player = updated.player.copy(
                        boostTimer = max(updated.player.boostTimer, 0.72f),
                        exhaustFlameTimer = 0.35f,
                    ),
                    screenShake = max(updated.screenShake, 0.45f),
                    feedback = RaceFeedback("LEPAS KOPLING MANTAP! +BOOST", FeedbackTone.GOOD, 1.0f),
                )
            }
        }
        return updated
    }

    fun switchPoliceLane(targetLane: Int, current: RaceSnapshot): RaceSnapshot {
        if (current.phase != RacePhase.POLICE_CHASE) return current
        val chase = current.policeChase ?: return current
        if (!chase.active) return current
        val clamped = targetLane.coerceIn(0, 1)
        if (clamped != chase.playerLane) soundEngine.playShiftPop()
        return current.copy(policeChase = chase.copy(playerLane = clamped))
    }

    fun setGasHeld(held: Boolean, current: RaceSnapshot): RaceSnapshot {
        val wasHeld = gasHeld
        gasHeld = held

        if (held && !wasHeld && isCountdownPhase(current.phase) && !current.isAiDrivingPlayerBike) {
            soundEngine.playFalseStart()
            val betLost = current.betCoins
            val result = RaceResult(
                mode = current.mode,
                won = false,
                falseStart = true,
                distance = current.distance,
                weather = current.weather,
                playerTimeSec = 0f,
                opponentTimeSec = 0f,
                timeDiffSec = 0f,
                maxSpeedKmh = 0f,
                racePrizeCoins = 0,
                betCoins = betLost,
                betPayoutDelta = -betLost,
                coinsCreditedAtFinish = 0,
                isNewBestTime = false,
                careerStageId = current.careerStage?.id,
                tournamentRoundIndex = current.tournamentRoundIndex,
                storyRivalId = current.storyRival?.id,
                pinkSlipBet = current.pinkSlipBet,
                pinkSlipLostBikeId = if (current.pinkSlipBet) current.playerBike.id else null,
                usedJockeyMode = current.jockeyControlMode,
            )
            pendingFinishHandled = true
            onRaceComplete(result, current.playerBike, emptyList())
            return current.copy(
                phase = RacePhase.FALSE_START,
                isGasHeld = true,
                screenShake = 1.0f,
                feedback = RaceFeedback("FALSE START! GAS KEPAGIAN!", FeedbackTone.BAD, 2.2f),
                result = result,
            )
        }

        // Backfire pop on throttle release with racing exhaust!
        if (!held && wasHeld && (current.phase == RacePhase.RACING || isCountdownPhase(current.phase))) {
            if (current.playerVisualUpgrades.exhaustLevel >= 3 && current.player.rpmNormalized > 0.62f) {
                soundEngine.playBackfirePop()
            }
        }

        // Capture exact Reaction Time on first gas press right after GREEN!
        if (held && !wasHeld && current.phase == RacePhase.RACING && current.reactionTimeSec == null) {
            val jBonus = current.activeJockey?.reactionBonusSec ?: 0f
            val rt = (current.raceTimeSec - jBonus).coerceAtLeast(0.012f)
            return current.copy(isGasHeld = true, reactionTimeSec = rt)
        }

        return current.copy(isGasHeld = held)
    }

    fun shiftGear(current: RaceSnapshot): RaceSnapshot {
        if (current.phase != RacePhase.RACING) return current
        if (!current.playerBike.transmission.isManual) return current
        if (current.player.gear >= 5) return current

        val p = current.player
        val nextGear = p.gear + 1
        val inGreen = p.rpmNormalized in current.greenZoneLow..current.greenZoneHigh
        val tooEarly = p.rpmNormalized < current.greenZoneLow - 0.14f
        val tooLate = p.rpmNormalized > current.greenZoneHigh + 0.04f
        val usedClutch = clutchHeld

        val rpmDrop = (0.44f - (nextGear * 0.028f)).coerceAtLeast(0.28f)
        val newRpm = (p.rpmNormalized - rpmDrop).coerceIn(0.32f, 0.70f)

        val (boostTime, speedBump, shake, feedbackText, tone, nextStreak) = when {
            inGreen && usedClutch -> ShiftOutcome(0.96f, 3.8f, 0.58f, "KOPLING + OPER PAS! ++BOOST", FeedbackTone.GOOD, (p.perfectShiftStreak + 1).coerceAtMost(4))
            inGreen -> ShiftOutcome(0.80f, 3.1f, 0.48f, "PERFECT SHIFT! +BOOST", FeedbackTone.GOOD, (p.perfectShiftStreak + 1).coerceAtMost(4))
            tooLate -> ShiftOutcome(0f, -0.6f, 0.28f, "TELAT OPER!", FeedbackTone.BAD, 0)
            tooEarly -> ShiftOutcome(0f, -0.2f, 0.12f, "KECEPATAN OPER", FeedbackTone.WARN, p.perfectShiftStreak)
            else -> ShiftOutcome(0.32f, 1.2f, 0.22f, "GIGI $nextGear", FeedbackTone.GOOD, p.perfectShiftStreak)
        }

        if (usedClutch && inGreen) soundEngine.playClutchSnap() else soundEngine.playShiftPop()

        val flameBurst = buildList {
            for (i in 0..8) {
                add(
                    RaceParticle(
                        x = p.distanceM - 0.8f,
                        y = 22f + Random.nextFloat() * 6f,
                        vx = -9f - Random.nextFloat() * 14f,
                        vy = (Random.nextFloat() - 0.5f) * 26f,
                        size = 5f + Random.nextFloat() * 6f,
                        life = 0f,
                        maxLife = 0.22f + Random.nextFloat() * 0.16f,
                        type = if (inGreen) ParticleType.FLAME else ParticleType.SPARK,
                        isPlayer = true,
                    )
                )
            }
        }

        return current.copy(
            player = p.copy(
                gear = nextGear,
                rpmNormalized = newRpm,
                speedMs = max(0f, p.speedMs + speedBump),
                exhaustFlameTimer = if (inGreen) 0.42f else 0.20f,
                boostTimer = max(p.boostTimer, boostTime),
                overRevTimer = 0f,
                perfectShiftStreak = nextStreak,
                wheelieAngleDeg = if (inGreen && nextGear <= 3) max(p.wheelieAngleDeg, 9f) else p.wheelieAngleDeg,
            ),
            screenShake = max(current.screenShake, shake),
            feedback = RaceFeedback(feedbackText, tone, 0.95f),
            particles = (current.particles + flameBurst).takeLast(110),
        )
    }

    /** #6 Downshift for manual/bebek/sport OR Kickdown CVT for matic! */
    fun shiftDown(current: RaceSnapshot): RaceSnapshot {
        if (current.phase != RacePhase.RACING) return current
        if (current.downshiftCooldownSec > 0f) return current
        val p = current.player
        if (!current.playerBike.transmission.isManual) {
            // Matic CVT Kickdown: spikes RPM & snap pull!
            soundEngine.playClutchSnap()
            val kickHeat = if (current.playerHasAntiOverheat) 1.5f else 5.5f
            return current.copy(
                player = p.copy(
                    rpmNormalized = (p.rpmNormalized + 0.22f).coerceAtMost(0.95f),
                    boostTimer = max(p.boostTimer, 0.58f),
                    speedMs = p.speedMs + 1.8f,
                    engineTempC = (p.engineTempC + kickHeat).coerceAtMost(if (current.playerHasAntiOverheat) 300f else 145f),
                    exhaustFlameTimer = 0.28f,
                ),
                downshiftCooldownSec = 1.15f,
                postDownshiftGeberTimer = 2.0f,
                screenShake = max(current.screenShake, 0.30f),
                feedback = RaceFeedback("KICKDOWN CVT! NYENTAK", FeedbackTone.GOOD, 0.85f),
            )
        }
        if (p.gear <= 1) return current
        val nextGear = p.gear - 1
        val topRatio = p.speedMs / (current.playerStats.topSpeedKmh / 3.6f).coerceAtLeast(10f)
        val tooFastForGear = (nextGear == 1 && topRatio > 0.42f) || (nextGear == 2 && topRatio > 0.64f) || (nextGear == 3 && topRatio > 0.84f) || (nextGear == 4 && topRatio > 0.96f)
        val isBig = current.playerBike.isBigBike
        soundEngine.playShiftPop()
        return if (tooFastForGear) {
            val heatSpike = (if (isBig) 12f else 8f) * (if (current.playerHasAntiOverheat) 0.3f else 1f)
            val newTemp = (p.engineTempC + heatSpike).coerceAtMost(if (current.playerHasAntiOverheat) 300f else 148f)
            current.copy(
                player = p.copy(
                    gear = nextGear,
                    rpmNormalized = 0.98f,
                    overRevTimer = 0.85f,
                    speedMs = max(0f, p.speedMs * 0.94f), // brief wheel lock slip!
                    engineTempC = newTemp,
                    perfectShiftStreak = 0,
                ),
                downshiftCooldownSec = 0.42f,
                postDownshiftGeberTimer = 1.6f,
                screenShake = max(current.screenShake, 0.50f),
                feedback = RaceFeedback("OVER-REV! BAN SELIP", FeedbackTone.BAD, 1.0f),
            )
        } else {
            current.copy(
                player = p.copy(
                    gear = nextGear,
                    rpmNormalized = (p.rpmNormalized + 0.24f).coerceIn(0.45f, 0.86f),
                    boostTimer = max(p.boostTimer, 0.64f),
                    exhaustFlameTimer = 0.30f,
                ),
                downshiftCooldownSec = 0.36f,
                postDownshiftGeberTimer = 2.2f,
                screenShake = max(current.screenShake, 0.25f),
                feedback = RaceFeedback("TURUN GIGI $nextGear! SIAP GEBER", FeedbackTone.GOOD, 0.85f),
            )
        }
    }

    /** #14 GIGI KE 1: gradually downshift AI jockey one gear at a time down to gear 1 (matic stays Kickdown CVT). */
    fun instructJockeyDownshift(current: RaceSnapshot): RaceSnapshot {
        if (!current.isAiDrivingPlayerBike || current.phase != RacePhase.RACING) return current
        if (current.downshiftCooldownSec > 0f || current.jockeyDownshiftToOneActive) return current
        val isManual = current.playerBike.transmission.isManual
        val p = current.player
        if (isManual && p.gear <= 1) return current
        val morale = current.activePermanentJockey?.morale ?: current.activeSecondJockey?.morale ?: current.activeRookieDriver?.morale ?: 78
        val highSpeed = p.speedKmh > 135f
        val refuseChance = if (highSpeed && morale < 65) 0.45f else (0.18f - morale * 0.0014f).coerceAtLeast(0.03f)
        if (Random.nextFloat() < refuseChance) {
            return current.copy(
                downshiftCooldownSec = 2.6f,
                jockeyLiveComment = if (highSpeed) "\"Nggak, jebol ini mesin!\"" else "\"Nggak dulu bos, gigi sekarang masih enak!\"",
                feedback = RaceFeedback("JOKI NGEYEL! (GIGI KE 1 DITOLAK)", FeedbackTone.WARN, 1.3f),
            )
        }
        soundEngine.playShiftPop()
        if (!isManual) {
            return current.copy(
                player = p.copy(boostTimer = max(p.boostTimer, 0.85f), exhaustFlameTimer = 0.35f, rpmNormalized = (p.rpmNormalized + 0.22f).coerceAtMost(0.92f)),
                downshiftCooldownSec = 2.2f,
                postDownshiftGeberTimer = 2.4f,
                jockeyLiveComment = "\"Kickdown CVT gas!\"",
                feedback = RaceFeedback("JOKI KICKDOWN CVT!", FeedbackTone.GOOD, 1.1f),
            )
        }
        return current.copy(
            jockeyDownshiftToOneActive = true,
            jockeyDownshiftStepTimer = 0.05f,
            downshiftCooldownSec = 4.0f,
            jockeyLiveComment = "\"Siap bos, turun bertahap ke gigi 1!\"",
            feedback = RaceFeedback("TURUN GIGI KE 1...", FeedbackTone.WARN, 1.2f),
        )
    }

    /** #8 Endurance Wheelie: toggle AI jockey wheelie on/off. */
    fun toggleEnduranceJockeyWheelie(current: RaceSnapshot): RaceSnapshot {
        if (!current.isEnduranceWheelie || current.phase != RacePhase.RACING) return current
        val nextOn = !current.enduranceJockeyWheelieOn
        val morale = current.activePermanentJockey?.morale ?: current.activeSecondJockey?.morale ?: current.activeRookieDriver?.morale ?: 80
        if (nextOn && Random.nextFloat() < (0.28f - morale * 0.002f).coerceAtLeast(0.02f)) {
            return current.copy(
                jockeyLiveComment = "\"Goyang bos, takut kebalik!\"",
                feedback = RaceFeedback("JOKI RAGU WHEELIE!", FeedbackTone.WARN, 1.0f),
            )
        }
        return current.copy(
            enduranceJockeyWheelieOn = nextOn,
            jockeyLiveComment = if (nextOn) "\"Ban depan naik bos! Jaga keseimbangan!\"" else "\"Oke ban depan turun.\"",
            feedback = RaceFeedback(if (nextOn) "WHEELIE ON!" else "WHEELIE OFF", FeedbackTone.GOOD, 0.9f),
        )
    }

    /** #8 Endurance Wheelie: Pit stop (quick = tire+cool, full = tire+oil+fuel+cool). */
    fun performEndurancePitStop(current: RaceSnapshot, fullService: Boolean): RaceSnapshot {
        if (!current.isEnduranceWheelie || current.phase != RacePhase.RACING) return current
        if (current.endurancePitCooldownSec > 0f) return current
        soundEngine.playUpgrade()
        val timePenalty = if (fullService) 2.2f else 1.1f
        val p = current.player
        return current.copy(
            player = p.copy(
                speedMs = max(0f, p.speedMs * (if (fullService) 0.25f else 0.45f)),
                engineTempC = if (fullService) 72f else max(76f, p.engineTempC - 26f),
            ),
            endurancePitCount = current.endurancePitCount + 1,
            enduranceTirePct = 100f,
            enduranceFuelPct = if (fullService) 100f else (current.enduranceFuelPct + 35f).coerceAtMost(100f),
            enduranceOilPct = if (fullService) 100f else current.enduranceOilPct,
            endurancePitCooldownSec = timePenalty + 3.5f,
            enduranceWarningText = null,
            feedback = RaceFeedback(if (fullService) "PIT LENGKAP! MOTOR SEGAR" else "PIT CEPAT! BAN BARU", FeedbackTone.GOOD, 1.5f),
            jockeyLiveComment = if (fullService) "\"Mantap tim pit cepat banget!\"" else "\"Lanjut gaspol bos!\"",
        )
    }

    /** #12 Team 3 vs 3 special team tactic order. */
    fun setTeamTacticOrder(current: RaceSnapshot, orderLabel: String): RaceSnapshot {
        if (!current.team3v3Active || current.phase != RacePhase.RACING) return current
        return current.copy(
            team3v3OrderLabel = orderLabel,
            jockeyLiveComment = "\"Siap instruksi tim: $orderLabel!\"",
            feedback = RaceFeedback("TAKTIk TIM: $orderLabel", FeedbackTone.NITRO, 1.2f),
        )
    }

    fun activateNitro(current: RaceSnapshot): RaceSnapshot {
        if (current.phase != RacePhase.RACING) return current
        if (current.nitroChargesLeft <= 0 && current.player.nitroUsed) return current

        soundEngine.playNitro()
        val p = current.player
        val nextCharges = (current.nitroChargesLeft - 1).coerceAtLeast(0)
        val nitroSparks = buildList {
            for (i in 0..12) {
                add(
                    RaceParticle(
                        x = p.distanceM - 0.9f,
                        y = 20f + Random.nextFloat() * 8f,
                        vx = -18f - Random.nextFloat() * 18f,
                        vy = (Random.nextFloat() - 0.5f) * 32f,
                        size = 6f + Random.nextFloat() * 7f,
                        life = 0f,
                        maxLife = 0.28f + Random.nextFloat() * 0.18f,
                        type = ParticleType.NITRO_FLAME,
                        isPlayer = true,
                    )
                )
            }
        }

        val nitroDuration = when (current.distance) {
            RaceDistance.M201 -> 2.0f
            RaceDistance.M402 -> 2.3f
            else -> 2.6f
        }

        return current.copy(
            player = p.copy(
                nitroUsed = nextCharges <= 0,
                nitroActiveTimer = nitroDuration,
                exhaustFlameTimer = 0.55f,
                wheelieAngleDeg = max(p.wheelieAngleDeg, 9f),
            ),
            nitroChargesLeft = nextCharges,
            screenShake = 0.85f,
            feedback = RaceFeedback(if (nextCharges > 0) "NITRO ON! (Sisa ${nextCharges}×)" else "NITRO ON! NGEBUT!", FeedbackTone.NITRO, 1.2f),
            particles = (current.particles + nitroSparks).takeLast(125),
        )
    }

    fun startPoliceChase(current: RaceSnapshot): RaceSnapshot {
        soundEngine.playSiren()
        val startX = current.player.distanceM
        val obsList = buildList {
            var x = startX + 34f
            var id = 1
            while (x < startX + 520f) {
                add(PoliceObstacle(id++, x, Random.nextInt(2), Random.nextInt(3)))
                x += 26f + Random.nextFloat() * 18f
            }
        }
        return current.copy(
            phase = RacePhase.POLICE_CHASE,
            feedback = RaceFeedback("RAZIA POLISI! GAS & HINDAR!", FeedbackTone.BAD, 2.0f),
            policeChase = PoliceChaseState(
                active = true,
                timeRemainingSec = 10.5f,
                playerLane = 1,
                policeGapMeters = 4.6f,
                obstacles = obsList,
                bonusCoinsIfEscaped = 550 + (current.distance.meters.toInt() / 5),
                fineCoinsIfCaught = 350 + (current.playerStats.effectiveCc * 2),
                sirenPhase = 0f,
            ),
        )
    }

    fun tick(current: RaceSnapshot, rawDt: Float): RaceSnapshot {
        val dt = rawDt.coerceIn(0f, 0.05f)
        if (dt <= 0f) return current

        val engBike = current.swappedEngineBike ?: current.playerBike
        val engineAudible = current.phase != RacePhase.FINISHED &&
            current.phase != RacePhase.FALSE_START &&
            current.phase != RacePhase.ENGINE_BLOWN &&
            current.phase != RacePhase.FLIPPED_CRASH &&
            !(current.phase == RacePhase.REPLAY && current.replayPaused)
        val pitchScaleRpm = (current.player.rpmNormalized * (current.playerStats.rpmLimit / 12000f)).coerceIn(0.12f, 1.05f)
        soundEngine.updateEngineState(
            rpmNormalized = pitchScaleRpm,
            gasActive = gasHeld || geberHeld || (current.isAiDrivingPlayerBike && current.phase == RacePhase.RACING) || (current.phase == RacePhase.REPLAY && !current.replayPaused),
            nitroActive = current.player.nitroActiveTimer > 0f,
            isManual = current.playerBike.transmission.isManual,
            isTwoStroke = engBike.isTwoStroke,
            active = engineAudible,
            isSleepEngine = engBike.isSleepEngine || current.playerBike.isSleepEngine,
            engineCc = current.playerStats.effectiveCc,
            exhaustLevel = current.playerVisualUpgrades.exhaustLevel,
            exhaustBassFactor = current.exhaustBrand.bassFactor,
            exhaustRaspFactor = current.exhaustBrand.raspFactor,
        )

        val newShake = max(0f, current.screenShake - dt * 2.4f)
        val newFeedback = current.feedback?.let {
            val rem = it.ttl - dt
            if (rem > 0f) it.copy(ttl = rem) else null
        }

        var nextPhase = current.phase
        var nextCountdown = current.countdownTimer
        var nextRaceTime = current.raceTimeSec
        var feedback = newFeedback
        var screenShake = newShake
        var playerState = current.player
        var oppState = current.opponent

        val particles = current.particles.mapNotNull { pt ->
            val life = pt.life + dt
            if (life >= pt.maxLife) null
            else pt.copy(
                x = pt.x + pt.vx * dt * 0.06f,
                y = pt.y + pt.vy * dt,
                life = life,
                size = if (pt.type == ParticleType.SMOKE || pt.type == ParticleType.TWO_STROKE_SMOKE || pt.type == ParticleType.BLOW_SMOKE) pt.size + dt * 18f else pt.size * (1f - dt * 1.3f),
            )
        }.toMutableList()

        // === REPLAY SLOW-MOTION PLAYBACK ===
        if (current.phase == RacePhase.REPLAY) {
            return tickReplay(current, dt)
        }

        // === POLICE CHASE MINI-GAME ===
        if (current.phase == RacePhase.POLICE_CHASE) {
            return tickPoliceChase(current, dt, particles, screenShake, feedback)
        }

        // === COUNTDOWN TREE (Official drag sequential amber -> green!) ===
        if (isCountdownPhase(current.phase)) {
            nextCountdown += dt
            val step = if (current.mode == RaceMode.OFFICIAL_DRAG) 0.58f else 0.85f

            val stagedRpm = if (geberHeld) {
                min(0.99f, playerState.rpmNormalized + dt * 1.12f)
            } else {
                max(0.14f, playerState.rpmNormalized - dt * 0.62f)
            }
            screenShake = if (geberHeld) max(screenShake, 0.10f + stagedRpm * 0.08f) else screenShake

            val oppTargetRpm = 0.72f + (sin(nextCountdown * 7.0).toFloat() * 0.11f)
            val oppStagedRpm = oppState.rpmNormalized + (oppTargetRpm - oppState.rpmNormalized) * min(1f, dt * 4f)

            val next = when {
                current.phase == RacePhase.COUNTDOWN_RED && nextCountdown >= step -> {
                    soundEngine.playCountdownYellow()
                    RacePhase.COUNTDOWN_YELLOW_1
                }
                current.phase == RacePhase.COUNTDOWN_YELLOW_1 && nextCountdown >= step * 2f -> {
                    soundEngine.playCountdownYellow()
                    RacePhase.COUNTDOWN_YELLOW_2
                }
                current.phase == RacePhase.COUNTDOWN_YELLOW_2 && nextCountdown >= step * 3f -> {
                    soundEngine.playGreenGo()
                    screenShake = max(screenShake, 0.42f)

                    // Check if reckless AI opponent jumped the light!
                    if (current.opponentSetup.willFalseStart && !current.opponentSetup.isGhost) {
                        val racePrize = current.opponentSetup.rewardCoinsWin
                        val bet = current.betCoins
                        val result = RaceResult(
                            mode = current.mode,
                            won = true,
                            falseStart = false,
                            opponentFalseStarted = true,
                            distance = current.distance,
                            weather = current.weather,
                            playerTimeSec = 0f,
                            opponentTimeSec = 0f,
                            timeDiffSec = 0f,
                            maxSpeedKmh = 0f,
                            racePrizeCoins = racePrize,
                            betCoins = bet,
                            betPayoutDelta = if (bet > 0) bet * 2 else 0,
                            coinsCreditedAtFinish = racePrize + bet * 2,
                            isNewBestTime = false,
                            careerStageId = current.careerStage?.id,
                            tournamentRoundIndex = current.tournamentRoundIndex,
                        )
                        pendingFinishHandled = true
                        soundEngine.playWin()
                        onRaceComplete(result, current.playerBike, emptyList())
                        return current.copy(
                            phase = RacePhase.FINISHED,
                            feedback = RaceFeedback("LAWAN FALSE START! KAMU MENANG!", FeedbackTone.GOOD, 2.2f),
                            result = result,
                        )
                    }

                    val evalRpm = if (current.isAiDrivingPlayerBike) {
                        val skill = current.activePermanentJockey?.effectiveSkill ?: current.activeRentalJockey?.skillRating ?: 0.76f
                        if (Random.nextFloat() < skill) (current.greenZoneLow + current.greenZoneHigh) * 0.5f else 0.56f
                    } else stagedRpm

                    when {
                        evalRpm in current.greenZoneLow..current.greenZoneHigh -> {
                            feedback = RaceFeedback("ROCKET LAUNCH! START SEMPURNA!", FeedbackTone.GOOD, 1.35f)
                            playerState = playerState.copy(rpmNormalized = evalRpm, launchQualityBonus = 0.31f, boostTimer = 0.80f, exhaustFlameTimer = 0.45f, speedMs = 2.9f)
                        }
                        evalRpm > current.greenZoneHigh -> {
                            feedback = RaceFeedback("WHEELSPIN! RPM KEBABLASAN!", FeedbackTone.WARN, 1.35f)
                            playerState = playerState.copy(rpmNormalized = evalRpm, launchQualityBonus = -0.15f, wheelieAngleDeg = if (!current.playerBike.transmission.isManual) 20f else 14f, speedMs = 0.7f)
                            particles.add(smokeParticle(playerState.distanceM, true, intense = true, twoStroke = false))
                            particles.add(smokeParticle(playerState.distanceM - 0.3f, true, intense = true, twoStroke = false))
                        }
                        else -> {
                            feedback = RaceFeedback("NGEDROP! RPM KURANG TINGGI", FeedbackTone.WARN, 1.0f)
                            playerState = playerState.copy(rpmNormalized = evalRpm, launchQualityBonus = -0.10f)
                        }
                    }
                    geberHeld = false
                    RacePhase.RACING
                }
                else -> current.phase
            }
            nextPhase = next

            smokeSpawnAccum += dt
            if (smokeSpawnAccum >= if (geberHeld) 0.055f else 0.16f) {
                smokeSpawnAccum = 0f
                particles.add(smokeParticle(playerState.distanceM, isPlayer = true, intense = geberHeld, twoStroke = current.playerBike.isTwoStroke))
                if (!current.opponentSetup.isGhost) {
                    particles.add(smokeParticle(oppState.distanceM, isPlayer = false, intense = oppStagedRpm > 0.6f, twoStroke = current.opponentSetup.bike.isTwoStroke))
                }
            }

            return current.copy(
                phase = nextPhase,
                countdownTimer = nextCountdown,
                isGeberHeld = geberHeld,
                screenShake = screenShake,
                feedback = feedback,
                particles = particles.takeLast(115),
                player = if (nextPhase == RacePhase.RACING) playerState else playerState.copy(rpmNormalized = stagedRpm),
                opponent = oppState.copy(rpmNormalized = oppStagedRpm),
            )
        }

        if (current.phase == RacePhase.INTRO || current.phase == RacePhase.FALSE_START || current.phase == RacePhase.ENGINE_BLOWN || current.phase == RacePhase.FLIPPED_CRASH || current.phase == RacePhase.FINISHED) {
            smokeSpawnAccum += dt
            if (smokeSpawnAccum >= if (current.phase == RacePhase.ENGINE_BLOWN) 0.08f else 0.28f) {
                smokeSpawnAccum = 0f
                if (current.phase == RacePhase.ENGINE_BLOWN) {
                    particles.add(
                        RaceParticle(playerState.distanceM, 26f, -3f, -24f, 12f, 0f, 0.9f, ParticleType.BLOW_SMOKE, true)
                    )
                } else {
                    particles.add(smokeParticle(playerState.distanceM, isPlayer = true, intense = false, twoStroke = current.playerBike.isTwoStroke))
                }
            }
            val idleRpm = 0.15f + (sin(System.nanoTime() / 1.5e8).toFloat() * 0.025f)
            return current.copy(
                player = playerState.copy(
                    rpmNormalized = if (current.phase == RacePhase.INTRO) idleRpm else playerState.rpmNormalized,
                    wheelieAngleDeg = max(0f, playerState.wheelieAngleDeg - dt * 28f),
                    exhaustFlameTimer = max(0f, playerState.exhaustFlameTimer - dt),
                ),
                screenShake = screenShake,
                feedback = feedback,
                particles = particles.takeLast(110),
            )
        }

        // === RACING SIMULATION ===
        nextRaceTime += dt
        val goalMeters = current.distance.meters

        val (updatedPlayer, playerFeedback) = if (current.isAiDrivingPlayerBike) {
            stepAiPlayerBike(current, dt)
        } else {
            stepPlayer(current, dt)
        }
        if (playerFeedback != null && (feedback == null || playerFeedback.tone == FeedbackTone.BAD)) {
            feedback = playerFeedback
        }

        // Wheelie progression, crowd cheer, style bonus coins, & flip crash!
        var nextWheelieAccum = current.wheelieHoldAccumSec
        var nextWheelieBonus = current.wheelieBonusCoins
        var nextWheelieStyle = current.wheelieStyleText
        var nextCheerIntensity = max(0f, current.crowdCheerIntensity - dt * 0.55f)
        var nextCheerText = if (nextCheerIntensity > 0.08f) current.crowdCheerText else null

        if (!current.isAiDrivingPlayerBike && wheelieHeld && updatedPlayer.speedMs > 5f) {
            nextWheelieAccum += dt
            val step = (nextWheelieAccum / 0.55f).toInt()
            if (step > lastWheelieBonusStep) {
                lastWheelieBonusStep = step
                val reward = 45 + step * 25
                nextWheelieBonus += reward
                nextWheelieStyle = when {
                    step >= 4 -> "WHEELIE DEWA!! +$reward"
                    step >= 2 -> "WHEELIE GILA! +$reward"
                    else -> "WHEELIE KEREN! +$reward"
                }
                nextCheerIntensity = 0.92f
                nextCheerText = if (step >= 2) "GILA!" else "WOOO!"
                soundEngine.playCrowdCheer()
                feedback = RaceFeedback(nextWheelieStyle, FeedbackTone.NITRO, 0.95f)
            }
            if (updatedPlayer.wheelieAngleDeg >= 36.5f) {
                soundEngine.playEngineBoom()
                val betLost = current.betCoins
                val flipResult = RaceResult(
                    mode = current.mode,
                    won = false,
                    falseStart = false,
                    flippedCrash = true,
                    distance = current.distance,
                    venue = current.trackVenue,
                    weather = current.weather,
                    playerTimeSec = nextRaceTime,
                    opponentTimeSec = 0f,
                    reactionTimeSec = current.reactionTimeSec,
                    timeDiffSec = 0f,
                    maxSpeedKmh = updatedPlayer.maxSpeedKmh,
                    racePrizeCoins = 0,
                    betCoins = betLost,
                    betPayoutDelta = -betLost,
                    wheelieBonusCoins = nextWheelieBonus,
                    coinsCreditedAtFinish = 0,
                    isNewBestTime = false,
                    careerStageId = current.careerStage?.id,
                    tournamentRoundIndex = current.tournamentRoundIndex,
                    storyRivalId = current.storyRival?.id,
                    pinkSlipBet = current.pinkSlipBet,
                    pinkSlipLostBikeId = if (current.pinkSlipBet) current.playerBike.id else null,
                    usedJockeyMode = current.jockeyControlMode,
                )
                pendingFinishHandled = true
                wheelieHeld = false
                replayFrames.add(
                    ReplayFrame(
                        t = nextRaceTime,
                        playerDistM = updatedPlayer.distanceM,
                        playerWheelie = 42f,
                        playerSpeedKmh = updatedPlayer.speedKmh,
                        playerRpm = updatedPlayer.rpmNormalized,
                        playerGear = updatedPlayer.gear,
                        playerFlame = false,
                        playerNitro = false,
                        oppDistM = current.opponent.distanceM,
                        oppWheelie = current.opponent.wheelieAngleDeg,
                        oppSpeedKmh = current.opponent.speedKmh,
                        oppFlame = false,
                        oppNitro = false,
                        playerFlipped = true,
                        extras = current.extraRacers.map {
                            ExtraReplayFrame(it.id, it.state.distanceM, it.state.wheelieAngleDeg, it.state.speedKmh, it.state.exhaustFlameTimer > 0f, it.state.nitroActiveTimer > 0f, it.flipped)
                        },
                    )
                )
                val flipReplay = ReplayRecording(
                    frames = replayFrames.toList(),
                    durationSec = nextRaceTime.coerceAtLeast(0.5f),
                    playerWon = false,
                    marginSec = 0f,
                    autoSlowFinish = false,
                )
                onRaceComplete(flipResult, current.playerBike, emptyList())
                return current.copy(
                    phase = RacePhase.FLIPPED_CRASH,
                    raceTimeSec = nextRaceTime,
                    player = updatedPlayer.copy(wheelieAngleDeg = 42f),
                    isWheelieHeld = false,
                    wheelieFlipped = true,
                    screenShake = 1.4f,
                    feedback = RaceFeedback("KEBALIK! WHEELIE KEBABLASAN!", FeedbackTone.BAD, 2.5f),
                    result = flipResult,
                    replayRecording = flipReplay,
                )
            }
        } else if (!wheelieHeld) {
            lastWheelieBonusStep = 0
            nextWheelieAccum = 0f
            if (updatedPlayer.wheelieAngleDeg < 4f) nextWheelieStyle = null
        }

        // Check ENGINE BLOWN (OVERHEAT JEBOL!) - skipped when Part Anti Overheat is installed!
        val heatRisk = if (current.playerHasAntiOverheat) 0f else (current.playerHeatLoad - current.playerStats.heatProtection).coerceAtLeast(0f)
        if (!current.playerHasAntiOverheat && updatedPlayer.engineTempC >= 126f && heatRisk > 0.12f && updatedPlayer.overheatTimer >= (2.1f - heatRisk * 1.4f).coerceAtLeast(0.55f)) {
            soundEngine.playEngineBoom()
            val blowBurst = List(16) {
                RaceParticle(
                    x = updatedPlayer.distanceM + (Random.nextFloat() - 0.5f) * 1.5f,
                    y = 22f + Random.nextFloat() * 14f,
                    vx = -6f - Random.nextFloat() * 14f,
                    vy = -18f - Random.nextFloat() * 28f,
                    size = 10f + Random.nextFloat() * 8f,
                    life = 0f,
                    maxLife = 0.85f + Random.nextFloat() * 0.4f,
                    type = if (it < 5) ParticleType.FLAME else ParticleType.BLOW_SMOKE,
                    isPlayer = true,
                )
            }
            val betLost = current.betCoins
            val blowResult = RaceResult(
                mode = current.mode,
                won = false,
                falseStart = false,
                engineBlown = true,
                distance = current.distance,
                weather = current.weather,
                playerTimeSec = nextRaceTime,
                opponentTimeSec = 0f,
                reactionTimeSec = current.reactionTimeSec,
                timeDiffSec = 0f,
                maxSpeedKmh = updatedPlayer.maxSpeedKmh,
                racePrizeCoins = 0,
                betCoins = betLost,
                betPayoutDelta = -betLost,
                coinsCreditedAtFinish = 0,
                isNewBestTime = false,
                careerStageId = current.careerStage?.id,
                tournamentRoundIndex = current.tournamentRoundIndex,
            )
            pendingFinishHandled = true
            onRaceComplete(blowResult, current.playerBike, emptyList())
            return current.copy(
                phase = RacePhase.ENGINE_BLOWN,
                raceTimeSec = nextRaceTime,
                player = updatedPlayer,
                screenShake = 1.2f,
                feedback = RaceFeedback("MESIN JEBOL! OVERHEAT!", FeedbackTone.BAD, 2.5f),
                particles = (particles + blowBurst).takeLast(130),
                result = blowResult,
            )
        }

        // Sample Ghost recording every 0.10s
        ghostSampleAccum += dt
        if (ghostSampleAccum >= 0.10f) {
            ghostSampleAccum = 0f
            recordedFrames.add(GhostFrame(nextRaceTime, updatedPlayer.distanceM, updatedPlayer.wheelieAngleDeg, updatedPlayer.gear))
        }

        val updatedOpponent = if (current.opponentSetup.isGhost && current.ghostRecording != null) {
            sampleGhostState(current.ghostRecording, nextRaceTime, current.opponent)
        } else {
            stepOpponent(current.opponent, current.opponentSetup, current.distance, current.weather, dt, nextRaceTime, current.trackVenue)
        }

        // Update extra visible racers for 2v2 4-Motor-Bareng!
        val updatedExtras = if (current.extraRacers.isNotEmpty()) {
            current.extraRacers.map { extra ->
                val nextSt = stepOpponent(
                    o = extra.state,
                    setup = extra.setup,
                    distance = current.distance,
                    weather = current.weather,
                    dt = dt,
                    raceTime = nextRaceTime,
                    venue = current.trackVenue,
                    shiftKey = extra.id,
                )
                val withFin = if (nextSt.finishTimeSec == null && nextSt.distanceM >= goalMeters) nextSt.copy(finishTimeSec = nextRaceTime) else nextSt
                extra.copy(state = withFin)
            }
        } else emptyList()

        // Sample Replay frame every 0.05s for smooth slow-motion playback across ALL bikes
        replaySampleAccum += dt
        if (replaySampleAccum >= 0.05f || replayFrames.isEmpty()) {
            replaySampleAccum = 0f
            replayFrames.add(
                ReplayFrame(
                    t = nextRaceTime,
                    playerDistM = updatedPlayer.distanceM,
                    playerWheelie = updatedPlayer.wheelieAngleDeg,
                    playerSpeedKmh = updatedPlayer.speedKmh,
                    playerRpm = updatedPlayer.rpmNormalized,
                    playerGear = updatedPlayer.gear,
                    playerFlame = updatedPlayer.exhaustFlameTimer > 0f,
                    playerNitro = updatedPlayer.nitroActiveTimer > 0f,
                    oppDistM = updatedOpponent.distanceM,
                    oppWheelie = updatedOpponent.wheelieAngleDeg,
                    oppSpeedKmh = updatedOpponent.speedKmh,
                    oppFlame = updatedOpponent.exhaustFlameTimer > 0f,
                    oppNitro = updatedOpponent.nitroActiveTimer > 0f,
                    playerFlipped = current.wheelieFlipped,
                    extras = updatedExtras.map {
                        ExtraReplayFrame(
                            id = it.id,
                            distM = it.state.distanceM,
                            wheelie = it.state.wheelieAngleDeg,
                            speedKmh = it.state.speedKmh,
                            flame = it.state.exhaustFlameTimer > 0f,
                            nitro = it.state.nitroActiveTimer > 0f,
                            flipped = it.flipped,
                        )
                    },
                )
            )
        }

        val playerWithFinish = if (updatedPlayer.finishTimeSec == null && updatedPlayer.distanceM >= goalMeters) {
            updatedPlayer.copy(finishTimeSec = nextRaceTime)
        } else updatedPlayer

        val opponentWithFinish = if (updatedOpponent.finishTimeSec == null && updatedOpponent.distanceM >= goalMeters) {
            if (current.opponentSetup.isGhost && current.ghostRecording != null) {
                updatedOpponent.copy(finishTimeSec = current.ghostRecording.timeSec)
            } else {
                updatedOpponent.copy(finishTimeSec = nextRaceTime)
            }
        } else updatedOpponent

        smokeSpawnAccum += dt
        val smokeRate = if (playerWithFinish.nitroActiveTimer > 0f) 0.03f else if (gasHeld) 0.06f else 0.16f
        if (smokeSpawnAccum >= smokeRate) {
            smokeSpawnAccum = 0f
            if (playerWithFinish.nitroActiveTimer > 0f) {
                particles.add(RaceParticle(playerWithFinish.distanceM - 0.85f, 21f + Random.nextFloat() * 5f, -16f - Random.nextFloat() * 14f, (Random.nextFloat() - 0.5f) * 18f, 7f + Random.nextFloat() * 6f, 0f, 0.24f, ParticleType.NITRO_FLAME, true))
            } else if (current.weather == WeatherCondition.RAIN && playerWithFinish.speedMs > 5f) {
                particles.add(RaceParticle(playerWithFinish.distanceM - 0.7f, 6f + Random.nextFloat() * 8f, -14f - Random.nextFloat() * 10f, -8f - Random.nextFloat() * 12f, 5f + Random.nextFloat() * 4f, 0f, 0.30f, ParticleType.WATER_SPRAY, true))
            } else if (playerWithFinish.engineTempC > 118f) {
                particles.add(RaceParticle(playerWithFinish.distanceM - 0.3f, 26f, -8f, -18f, 8f, 0f, 0.48f, ParticleType.BLOW_SMOKE, true))
            } else {
                particles.add(smokeParticle(playerWithFinish.distanceM, isPlayer = true, intense = gasHeld, twoStroke = (current.swappedEngineBike ?: current.playerBike).isTwoStroke))
            }
        }

        if (!current.opponentSetup.isGhost) {
            opponentSmokeAccum += dt
            if (opponentSmokeAccum >= 0.08f) {
                opponentSmokeAccum = 0f
                particles.add(smokeParticle(opponentWithFinish.distanceM, isPlayer = false, intense = true, twoStroke = current.opponentSetup.bike.isTwoStroke))
            }
        }

        if (playerWithFinish.nitroActiveTimer > 0f) screenShake = max(screenShake, 0.24f)

        val targetCam = if (playerWithFinish.finishTimeSec != null) min(playerWithFinish.distanceM, goalMeters + 14f) else playerWithFinish.distanceM
        val camDist = current.cameraDistanceM + (targetCam - current.cameraDistanceM) * min(1f, dt * 8.5f)

        var result = current.result
        var replayRec = current.replayRecording
        var nextTeamState = current.teamMatchState
        if (!pendingFinishHandled && playerWithFinish.finishTimeSec != null) {
            val pTime = playerWithFinish.finishTimeSec
            val oTime = if (current.opponentSetup.isGhost && current.ghostRecording != null) {
                current.ghostRecording.timeSec
            } else {
                opponentWithFinish.finishTimeSec ?: estimateRemainingTime(opponentWithFinish, goalMeters, nextRaceTime)
            }
            val won = pTime <= oTime
            val diff = pTime - oTime
            val margin = abs(diff)
            val autoSlow = margin < 0.12f

            replayFrames.add(
                ReplayFrame(
                    t = pTime,
                    playerDistM = playerWithFinish.distanceM,
                    playerWheelie = playerWithFinish.wheelieAngleDeg,
                    playerSpeedKmh = playerWithFinish.speedKmh,
                    playerRpm = playerWithFinish.rpmNormalized,
                    playerGear = playerWithFinish.gear,
                    playerFlame = playerWithFinish.exhaustFlameTimer > 0f,
                    playerNitro = playerWithFinish.nitroActiveTimer > 0f,
                    oppDistM = opponentWithFinish.distanceM,
                    oppWheelie = opponentWithFinish.wheelieAngleDeg,
                    oppSpeedKmh = opponentWithFinish.speedKmh,
                    oppFlame = opponentWithFinish.exhaustFlameTimer > 0f,
                    oppNitro = opponentWithFinish.nitroActiveTimer > 0f,
                    playerFlipped = current.wheelieFlipped,
                    extras = updatedExtras.map {
                        ExtraReplayFrame(
                            id = it.id,
                            distM = it.state.distanceM,
                            wheelie = it.state.wheelieAngleDeg,
                            speedKmh = it.state.speedKmh,
                            flame = it.state.exhaustFlameTimer > 0f,
                            nitro = it.state.nitroActiveTimer > 0f,
                            flipped = it.flipped,
                        )
                    },
                )
            )
            replayRec = ReplayRecording(
                frames = replayFrames.toList(),
                durationSec = pTime.coerceAtLeast(0.5f),
                playerWon = won,
                marginSec = margin,
                autoSlowFinish = autoSlow,
            )

            // 2v2 Team match leg scoring (1st=5, 2nd=3, 3rd=2, 4th=1)
            if (current.mode == RaceMode.TEAM_2V2 && current.teamMatchState != null) {
                val mateExtra = updatedExtras.firstOrNull { it.isTeammate }
                val e2Extra = updatedExtras.firstOrNull { !it.isTeammate }
                val mateTime = mateExtra?.state?.finishTimeSec ?: estimateRemainingTime(mateExtra?.state ?: updatedOpponent, goalMeters, nextRaceTime)
                val enemy2Time = e2Extra?.state?.finishTimeSec ?: estimateRemainingTime(e2Extra?.state ?: updatedOpponent, goalMeters, nextRaceTime)
                val ranked = listOf(
                    "player" to pTime,
                    "mate" to mateTime,
                    "e1" to oTime,
                    "e2" to enemy2Time,
                ).sortedBy { it.second }
                val ptsTable = listOf(5, 3, 2, 1)
                val posMap = ranked.mapIndexed { idx, pair -> pair.first to (idx + 1) }.toMap()
                val ptsMap = ranked.mapIndexed { idx, pair -> pair.first to ptsTable[idx] }.toMap()
                val pTeamPts = (ptsMap["player"] ?: 1) + (ptsMap["mate"] ?: 1)
                val eTeamPts = (ptsMap["e1"] ?: 1) + (ptsMap["e2"] ?: 1)
                val legSummary = TeamRaceLegSummary(
                    raceNumber = 1,
                    playerPos = posMap["player"] ?: 2,
                    teammatePos = posMap["mate"] ?: 3,
                    enemy1Pos = posMap["e1"] ?: 1,
                    enemy2Pos = posMap["e2"] ?: 4,
                    playerTeamPts = pTeamPts,
                    enemyTeamPts = eTeamPts,
                )
                val prev = current.teamMatchState
                nextTeamState = prev.copy(
                    currentRaceIndex = prev.currentRaceIndex + 1,
                    playerTeamScore = prev.playerTeamScore + pTeamPts,
                    enemyTeamScore = prev.enemyTeamScore + eTeamPts,
                    legs = prev.legs + legSummary,
                )
            } else if (current.mode == RaceMode.TEAM_2V2_RELAY && current.teamMatchState != null) {
                val prev = current.teamMatchState
                if (prev.currentRaceIndex == 0) {
                    // Race 1 done! Save real finish times & proceed to live Race 2 spectator!
                    nextTeamState = prev.copy(
                        currentRaceIndex = 1,
                        race1PlayerTime = pTime,
                        race1Enemy1Time = oTime,
                    )
                } else {
                    // Race 2 done! Combine REAL Race 1 + Race 2 times into final P1..P4 team points!
                    val r1Player = prev.race1PlayerTime ?: (pTime + 0.1f)
                    val r1Enemy1 = prev.race1Enemy1Time ?: (oTime + 0.1f)
                    val ranked = listOf(
                        "player" to r1Player,
                        "mate" to pTime,
                        "e1" to r1Enemy1,
                        "e2" to oTime,
                    ).sortedBy { it.second }
                    val ptsTable = listOf(5, 3, 2, 1)
                    val posMap = ranked.mapIndexed { idx, pair -> pair.first to (idx + 1) }.toMap()
                    val ptsMap = ranked.mapIndexed { idx, pair -> pair.first to ptsTable[idx] }.toMap()
                    val pTeamPts = (ptsMap["player"] ?: 1) + (ptsMap["mate"] ?: 1)
                    val eTeamPts = (ptsMap["e1"] ?: 1) + (ptsMap["e2"] ?: 1)
                    val legSummary = TeamRaceLegSummary(
                        raceNumber = 2,
                        playerPos = posMap["player"] ?: 2,
                        teammatePos = posMap["mate"] ?: 3,
                        enemy1Pos = posMap["e1"] ?: 1,
                        enemy2Pos = posMap["e2"] ?: 4,
                        playerTeamPts = pTeamPts,
                        enemyTeamPts = eTeamPts,
                    )
                    nextTeamState = prev.copy(
                        currentRaceIndex = 2,
                        playerTeamScore = pTeamPts,
                        enemyTeamScore = eTeamPts,
                        legs = listOf(legSummary),
                    )
                }
            }

            if (autoSlow || won) {
                nextCheerIntensity = 1.0f
                nextCheerText = if (autoSlow) "TIPIS!!" else "WOOO!"
                soundEngine.playCrowdCheer()
            }

            val racePrize = if (won) current.opponentSetup.rewardCoinsWin else current.opponentSetup.rewardCoinsLose
            val bet = current.betCoins
            val betPayoutDelta = if (won) bet * 2 else -bet
            val creditedAtFinish = (if (won) racePrize + (bet * 2) else racePrize) + nextWheelieBonus
            val isNewBest = currentBestTimeSec == null || pTime < (currentBestTimeSec ?: Float.MAX_VALUE)

            val shouldTriggerPolice = current.mode.allowPoliceChase &&
                (current.careerStage?.chapter ?: 1) <= 3 &&
                !current.pinkSlipBet &&
                Random.nextFloat() < 0.30f

            recordedFrames.add(GhostFrame(pTime, goalMeters, playerWithFinish.wheelieAngleDeg, playerWithFinish.gear))

            result = RaceResult(
                mode = current.mode,
                won = won,
                falseStart = false,
                distance = current.distance,
                venue = current.trackVenue,
                weather = current.weather,
                playerTimeSec = pTime,
                opponentTimeSec = oTime,
                reactionTimeSec = current.reactionTimeSec,
                timeDiffSec = diff,
                maxSpeedKmh = playerWithFinish.maxSpeedKmh,
                racePrizeCoins = racePrize,
                betCoins = bet,
                betPayoutDelta = betPayoutDelta,
                wheelieBonusCoins = nextWheelieBonus,
                coinsCreditedAtFinish = creditedAtFinish,
                isNewBestTime = isNewBest,
                careerStageId = current.careerStage?.id,
                tournamentRoundIndex = current.tournamentRoundIndex,
                storyRivalId = current.storyRival?.id,
                policeTriggeredAfterFinish = shouldTriggerPolice,
                pinkSlipBet = current.pinkSlipBet,
                pinkSlipWonBikeId = if (current.pinkSlipBet && won) current.opponentSetup.bike.id else null,
                pinkSlipLostBikeId = if (current.pinkSlipBet && !won) current.playerBike.id else null,
                usedJockeyMode = current.jockeyControlMode,
                teamMatchState = nextTeamState,
                hasReplay = replayRec.frames.size >= 3,
                replayAutoSlow = autoSlow,
            )
            pendingFinishHandled = true
            nextPhase = RacePhase.FINISHED
            if (won) soundEngine.playWin() else soundEngine.playLose()
            onRaceComplete(result, current.playerBike, recordedFrames.toList())
        }

        val prog = (playerWithFinish.distanceM / current.distance.meters.coerceAtLeast(1f)).coerceIn(0f, 1f)
        val gap = opponentWithFinish.distanceM - playerWithFinish.distanceM
        val skill = current.activePermanentJockey?.effectiveSkill ?: current.activeSecondJockey?.effectiveSkill ?: current.activeRookieDriver?.skillRating ?: 0.7f
        val startWinWidth = 0.08f + skill * 0.14f
        val slipWinOpen = !current.momentumMidUsed && prog >= 0.34f && prog <= 0.88f && ((gap in -8f..28f) || opponentWithFinish.overheatTimer > 0f || opponentWithFinish.overRevTimer > 0f)
        val startWinOpen = !current.momentumStartUsed && prog <= startWinWidth
        val momentumOpen = current.momentumUsesLeft > 0 && (startWinOpen || slipWinOpen)

        // ── Seventh Big Update Live Mechanics Tick ──
        var v7Player = playerWithFinish
        var v7Feedback = feedback
        var v7Comment = current.jockeyLiveComment
        var v7DownActive = current.jockeyDownshiftToOneActive
        var v7DownTimer = current.jockeyDownshiftStepTimer
        var v7PostGeber = max(0f, current.postDownshiftGeberTimer - dt)
        var v7Shake = screenShake

        // #14 Gradual GIGI KE 1 step-down (6->5->4->3->2->1)
        if (v7DownActive && current.isAiDrivingPlayerBike && nextPhase == RacePhase.RACING) {
            v7DownTimer -= dt
            if (v7DownTimer <= 0f) {
                val curG = v7Player.gear
                if (curG > 1) {
                    val ng = curG - 1
                    val overRev = v7Player.speedKmh > 130f
                    val isRookie = current.activeRookieDriver != null
                    val heatAdd = if (current.isSmuggledChaos) 9f else if (overRev) 7f else 3f
                    val slipFactor = if (overRev && (isRookie || current.isSmuggledChaos)) 0.90f else 0.96f
                    soundEngine.playShiftPop()
                    v7Player = v7Player.copy(
                        gear = ng,
                        rpmNormalized = (v7Player.rpmNormalized + 0.16f).coerceAtMost(if (current.isSmuggledChaos) 1.0f else 0.96f),
                        speedMs = max(0f, v7Player.speedMs * slipFactor),
                        engineTempC = v7Player.engineTempC + heatAdd,
                        exhaustFlameTimer = 0.25f,
                    )
                    v7Shake = max(v7Shake, if (overRev) 0.35f else 0.15f)
                    v7DownTimer = 0.24f
                    if (ng == 1) {
                        v7DownActive = false
                        v7PostGeber = 2.8f
                        v7Comment = "\"Udah di GIGI 1! Pencet GEBER buat nyentak!\""
                        v7Feedback = RaceFeedback("GIGI 1 SIAP! GEBER!", FeedbackTone.GOOD, 1.3f)
                    } else {
                        v7Comment = "\"Turun gigi $ng...\""
                        v7Feedback = RaceFeedback("GIGI $ng...", FeedbackTone.WARN, 0.4f)
                    }
                } else {
                    v7DownActive = false
                }
            }
        }

        // #4 Elimination 12-motor countdown & knockout
        var elimCd = current.eliminationCountdownSec
        var elimAlive = current.eliminationTotalAlive
        var elimLast = current.eliminationLastText
        var elimPlayerPos = current.eliminationPlayerEliminatedPos
        var elimNames = current.eliminatedRacerNames
        if (current.mode == RaceMode.ELIMINATION && nextPhase == RacePhase.RACING && elimAlive > 2) {
            elimCd -= dt
            if (elimCd <= 0f) {
                val aliveList = buildList {
                    add("player" to v7Player.distanceM)
                    val oppLabel = current.opponentSetup.rivalName
                    if (oppLabel !in elimNames) add(oppLabel to opponentWithFinish.distanceM)
                    updatedExtras.forEach { ex -> if (ex.label !in elimNames) add(ex.label to ex.state.distanceM) }
                }.sortedBy { it.second }
                val dropCount = if (current.eliminationDoubleNext && aliveList.size >= 4) 2 else 1
                val dropped = aliveList.take(dropCount)
                val newSet = elimNames.toMutableSet()
                dropped.forEach { (n, _) ->
                    if (n == "player" && elimPlayerPos == null) {
                        elimPlayerPos = aliveList.size
                        elimLast = "KAMU GUGUR DI POSISI #$elimPlayerPos!"
                        v7Feedback = RaceFeedback(elimLast, FeedbackTone.BAD, 2.0f)
                    } else {
                        newSet.add(n)
                        elimLast = "${n} GUGUR! (Sisa ${(aliveList.size - dropCount).coerceAtLeast(2)})"
                        v7Feedback = RaceFeedback(elimLast, FeedbackTone.WARN, 1.3f)
                    }
                }
                elimNames = newSet
                elimAlive = (elimAlive - dropCount).coerceAtLeast(2)
                elimCd = (current.eliminationIntervalSec - (12 - elimAlive) * 0.25f).coerceAtLeast(2.6f)
            }
        }

        // #7 Heavy rain mid-race intensity change
        var rainInt = current.rainIntensity
        var rainEvt = current.rainEventText
        var rainChanged = current.rainChangedOnce
        if ((current.mode == RaceMode.HEAVY_RAIN || current.weather == WeatherCondition.RAIN) && nextPhase == RacePhase.RACING) {
            if (!rainChanged && (v7Player.distanceM / goalMeters) > 0.45f) {
                rainChanged = true
                if (Random.nextFloat() < 0.55f) {
                    rainInt = (rainInt + 0.22f).coerceAtMost(1.0f)
                    rainEvt = "Hujan makin deras! Waspada spin!"
                } else {
                    rainInt = (rainInt - 0.25f).coerceAtLeast(0.20f)
                    rainEvt = "Hujan reda, trek mulai kering!"
                }
                v7Feedback = RaceFeedback(rainEvt, FeedbackTone.WARN, 1.8f)
            }
            // Engine cools slightly faster in rain
            v7Player = v7Player.copy(engineTempC = max(65f, v7Player.engineTempC - dt * 2.2f * rainInt))
        }

        // #8 Endurance Wheelie zones, balance, wear & scoring
        var wlZone = current.enduranceZoneActive
        var wlBal = current.enduranceBalance
        var wlPlayerM = current.endurancePlayerWheelieM
        var wlBestM = current.enduranceBestWheelieM
        var wlOppM = current.enduranceOppWheelieM
        var wlTire = current.enduranceTirePct
        var wlFuel = current.enduranceFuelPct
        var wlOil = current.enduranceOilPct
        var wlWarn = current.enduranceWarningText
        var wlJockeyOn = current.enduranceJockeyWheelieOn
        if (current.isEnduranceWheelie && nextPhase == RacePhase.RACING) {
            val prog = (v7Player.distanceM / goalMeters.coerceAtLeast(1f)).coerceIn(0f, 1f)
            wlZone = (prog in 0.16f..0.34f) || (prog in 0.52f..0.72f) || (prog in 0.82f..0.94f)
            val drainMult = if (current.isSmuggledChaos) 1.5f else 1.0f
            wlTire = max(0f, wlTire - dt * (if (wlJockeyOn || current.isWheelieHeld) 2.8f else 1.3f) * drainMult)
            wlFuel = max(0f, wlFuel - dt * (if (gasHeld || current.isAiDrivingPlayerBike) 1.7f else 0.7f))
            wlOil = max(0f, wlOil - dt * 0.9f)
            val lifting = if (current.isAiDrivingPlayerBike) wlJockeyOn else current.isWheelieHeld
            if (lifting && v7Player.speedMs > 8f) {
                val gainM = v7Player.speedMs * dt * (if (wlZone) 1.5f else 0.7f) * (if (current.weather == WeatherCondition.RAIN) 1.5f else 1.0f)
                wlPlayerM += gainM
                if (gainM * 12f > wlBestM) wlBestM = max(wlBestM, wlPlayerM * 0.35f)
                val drift = (if (current.driverTrait == JockeyTrait.WHEELIE_PRO) 0.18f else 0.38f) * (if (v7Player.nitroActiveTimer > 0f) 1.6f else 1.0f)
                wlBal = (wlBal + (Random.nextFloat() - 0.38f) * drift * dt * 3.5f).coerceIn(-1f, 1f)
                if (current.jockeyInstruction == JockeyInstruction.TAHAN || current.jockeyInstruction == JockeyInstruction.AMAN) {
                    wlBal *= 0.80f
                }
                if (kotlin.math.abs(wlBal) >= 0.98f) {
                    wlBal = 0f
                    wlJockeyOn = false
                    v7Player = v7Player.copy(speedMs = v7Player.speedMs * 0.45f, wheelieAngleDeg = 0f)
                    wlTire = max(0f, wlTire - 12f)
                    v7Feedback = RaceFeedback("KEBALIK! POIN ZONA HANGUS!", FeedbackTone.BAD, 1.5f)
                }
            } else {
                wlBal *= 0.88f
            }
            wlOppM += updatedOpponent.speedMs * dt * (if (wlZone) 0.85f else 0.25f)
            wlWarn = when {
                wlFuel < 20f -> "BENSIN MAU HABIS! MASUK PIT!"
                wlTire < 25f -> "BAN BOTAK! MASUK PIT!"
                wlOil < 25f -> "OLI TUA! MESIN RAWAN JEBOL!"
                else -> null
            }
        }

        // #15 Smuggled chaos: hotter engines, wilder smoke, higher top speed tracking
        if (current.isSmuggledChaos && nextPhase == RacePhase.RACING) {
            v7Player = v7Player.copy(engineTempC = v7Player.engineTempC + dt * 2.4f)
            if (Random.nextFloat() < dt * 8f) {
                particles.add(smokeParticle(v7Player.distanceM, isPlayer = true, intense = true, twoStroke = true))
            }
        }

        // #12 Team 3 vs 3 live position scoring (sum of finish positions, lower wins!)
        var t3PlayerScore = current.team3v3ScorePlayer
        var t3EnemyScore = current.team3v3ScoreEnemy
        if (current.team3v3Active && updatedExtras.size >= 4) {
            val ranked = buildList {
                add(true to v7Player.distanceM)
                add(false to opponentWithFinish.distanceM)
                updatedExtras.forEach { ex -> add(ex.isTeammate to ex.state.distanceM) }
            }.sortedByDescending { it.second }
            var pSum = 0
            var eSum = 0
            ranked.forEachIndexed { idx, (isMine, _) ->
                if (isMine) pSum += idx + 1 else eSum += idx + 1
            }
            t3PlayerScore = pSum
            t3EnemyScore = eSum
        }

        val nextMaxSpeed = max(current.maxSpeedKmhRecorded, v7Player.speedKmh.toInt())

        return current.copy(
            phase = nextPhase,
            raceTimeSec = nextRaceTime,
            player = v7Player,
            opponent = opponentWithFinish,
            extraRacers = updatedExtras,
            wheelieHoldAccumSec = nextWheelieAccum,
            wheelieBonusCoins = nextWheelieBonus,
            wheelieStyleText = nextWheelieStyle,
            crowdCheerIntensity = nextCheerIntensity,
            crowdCheerText = nextCheerText,
            screenShake = v7Shake,
            cameraDistanceM = camDist,
            cameraZoom = 1f,
            instructionCooldownSec = max(0f, current.instructionCooldownSec - dt),
            downshiftCooldownSec = max(0f, current.downshiftCooldownSec - dt),
            postDownshiftGeberTimer = v7PostGeber,
            jockeyDownshiftToOneActive = v7DownActive,
            jockeyDownshiftStepTimer = v7DownTimer,
            jockeyLiveComment = v7Comment,
            momentumActiveTimer = max(0f, current.momentumActiveTimer - dt),
            momentumWindowOpen = momentumOpen,
            eliminationCountdownSec = elimCd,
            eliminationTotalAlive = elimAlive,
            eliminationLastText = elimLast,
            eliminationPlayerEliminatedPos = elimPlayerPos,
            eliminatedRacerNames = elimNames,
            rainIntensity = rainInt,
            rainEventText = rainEvt,
            rainChangedOnce = rainChanged,
            enduranceZoneActive = wlZone,
            enduranceBalance = wlBal,
            enduranceJockeyWheelieOn = wlJockeyOn,
            endurancePlayerWheelieM = wlPlayerM,
            enduranceBestWheelieM = wlBestM,
            enduranceOppWheelieM = wlOppM,
            endurancePitCount = current.endurancePitCount,
            enduranceTirePct = wlTire,
            enduranceFuelPct = wlFuel,
            enduranceOilPct = wlOil,
            endurancePitCooldownSec = max(0f, current.endurancePitCooldownSec - dt),
            enduranceWarningText = wlWarn,
            team3v3ScorePlayer = t3PlayerScore,
            team3v3ScoreEnemy = t3EnemyScore,
            maxSpeedKmhRecorded = nextMaxSpeed,
            feedback = v7Feedback,
            particles = particles.takeLast(125),
            result = result,
            replayRecording = replayRec,
            teamMatchState = nextTeamState,
        )
    }

    fun giveJockeyInstruction(current: RaceSnapshot, instruction: JockeyInstruction): RaceSnapshot {
        if (!current.isAiDrivingPlayerBike || current.phase != RacePhase.RACING) return current
        if (current.instructionCooldownSec > 0f) return current
        val perm = current.activePermanentJockey
        val second = current.activeSecondJockey
        val rookie = current.activeRookieDriver
        val morale = perm?.morale ?: second?.morale ?: rookie?.morale ?: 80
        val obeyChance = when {
            rookie != null -> (0.82f + morale * 0.0016f).coerceIn(0.75f, 0.98f)
            instruction == JockeyInstruction.AMAN -> (0.62f + morale * 0.0040f).coerceIn(0.55f, 0.98f)
            else -> (0.48f + morale * 0.0046f).coerceIn(0.40f, 0.95f)
        }
        val obeyed = Random.nextFloat() < obeyChance
        if (!obeyed) {
            return current.copy(
                instructionCooldownSec = 3.5f,
                jockeyLiveComment = "\"Nggak, lagi enak ini — gua ikut feeling gua dulu!\"",
                feedback = RaceFeedback("JOKI NGEYEL! (Morale $morale%)", FeedbackTone.WARN, 1.4f),
            )
        }
        if (instruction == JockeyInstruction.MOMENTUM) {
            val hit = current.momentumWindowOpen && current.momentumUsesLeft > 0
            val prog = current.player.distanceM / current.distance.meters.coerceAtLeast(1f)
            val isStart = prog < 0.28f
            val comment = if (hit) "\"PAS MOMENNYA! TARIK +10%!!\"" else "\"Momennya meleset bos, tanggung banget!\""
            return current.copy(
                jockeyInstruction = instruction,
                instructionCooldownSec = 6.5f,
                momentumUsesLeft = if (hit) (current.momentumUsesLeft - 1).coerceAtLeast(0) else current.momentumUsesLeft,
                momentumStartUsed = current.momentumStartUsed || (hit && isStart),
                momentumMidUsed = current.momentumMidUsed || (hit && !isStart),
                momentumActiveTimer = if (hit) 3.0f else 0.0f,
                jockeyLiveComment = comment,
                feedback = RaceFeedback(
                    if (hit) "MOMENTUM +10% (3 DETIK)!" else "MOMENTUM MELESET!",
                    if (hit) FeedbackTone.NITRO else FeedbackTone.WARN,
                    1.5f,
                ),
            )
        }
        val cancelDownshift = instruction == JockeyInstruction.TAHAN || instruction == JockeyInstruction.AMAN
        val comment = when (instruction) {
            JockeyInstruction.FOKUS -> "\"Siap bos, FOKUS gaspol top speed!\""
            JockeyInstruction.GEBER -> if (current.postDownshiftGeberTimer > 0f) "\"HABIS TURUN GIGI 1 LANGSUNG GEBER! NYENTAK!\"" else "\"Gua geber jaga RPM!\""
            JockeyInstruction.TAHAN -> if (current.jockeyDownshiftToOneActive) "\"Siap, batal turun gigi! Tahan di gigi ${current.player.gear}!\"" else "\"Oke, ban depan gua tahan napak aspal!\""
            JockeyInstruction.AMAN -> if (current.jockeyDownshiftToOneActive) "\"Aman bos, berhenti turun di gigi ${current.player.gear}!\"" else "\"Siap bos, main aman jaga suhu!\""
            JockeyInstruction.MOMENTUM -> "\"Siap cari celah!\""
        }
        return current.copy(
            jockeyInstruction = instruction,
            instructionCooldownSec = 3.5f,
            jockeyDownshiftToOneActive = if (cancelDownshift) false else current.jockeyDownshiftToOneActive,
            jockeyLiveComment = comment,
            feedback = RaceFeedback("INSTRUKSI: ${instruction.shortLabel}", FeedbackTone.GOOD, 1.3f),
        )
    }

    fun startReplay(current: RaceSnapshot): RaceSnapshot {
        val rec = current.replayRecording ?: return current
        if (rec.frames.size < 2) return current
        return applyReplayAtTime(
            current.copy(
                phase = RacePhase.REPLAY,
                replaySpeed = 0.5f,
                replayPaused = false,
                feedback = RaceFeedback(
                    if (rec.autoSlowFinish) "PHOTO FINISH! Δ ${"%.3f".format(rec.marginSec)} dtk" else "REPLAY • GESER TIMELINE",
                    FeedbackTone.NITRO,
                    1.8f,
                ),
            ),
            rec,
            targetT = 0f,
            dt = 0f,
            effSpeed = 0f,
        )
    }

    fun restartReplay(current: RaceSnapshot): RaceSnapshot {
        val rec = current.replayRecording ?: return current
        return applyReplayAtTime(
            current.copy(replayPaused = false, phase = RacePhase.REPLAY),
            rec,
            targetT = 0f,
            dt = 0f,
            effSpeed = 0f,
        )
    }

    fun scrubReplay(current: RaceSnapshot, fraction: Float): RaceSnapshot {
        val rec = current.replayRecording ?: return current
        if (rec.frames.size < 2) return current
        val targetT = (fraction.coerceIn(0f, 1f)) * rec.durationSec
        return applyReplayAtTime(
            current.copy(phase = RacePhase.REPLAY),
            rec,
            targetT = targetT,
            dt = 0f,
            effSpeed = 0f,
        )
    }

    fun setReplaySpeed(current: RaceSnapshot, speed: Float): RaceSnapshot =
        current.copy(replaySpeed = speed.coerceIn(0.25f, 1.5f))

    fun toggleReplayPause(current: RaceSnapshot): RaceSnapshot {
        val rec = current.replayRecording ?: return current
        return if (current.replayPaused && current.replayTimeSec >= rec.durationSec - 0.01f) {
            restartReplay(current)
        } else {
            current.copy(replayPaused = !current.replayPaused)
        }
    }

    fun stopReplay(current: RaceSnapshot): RaceSnapshot =
        current.copy(phase = RacePhase.FINISHED, replayPaused = false, cameraZoom = 1f)

    private fun tickReplay(current: RaceSnapshot, dt: Float): RaceSnapshot {
        val rec = current.replayRecording ?: return current.copy(phase = RacePhase.FINISHED, cameraZoom = 1f)
        if (rec.frames.size < 2) return current.copy(phase = RacePhase.FINISHED, cameraZoom = 1f)

        val autoSlowZone = rec.autoSlowFinish && current.replayTimeSec >= rec.durationSec - 0.85f
        val effSpeed = when {
            current.replayPaused -> 0f
            autoSlowZone && current.replaySpeed > 0.35f -> 0.35f
            else -> current.replaySpeed
        }
        val nextT = (current.replayTimeSec + dt * effSpeed).coerceIn(0f, rec.durationSec)
        val pausedAtEnd = current.replayPaused || nextT >= rec.durationSec
        val feedback = if (autoSlowZone) {
            RaceFeedback("AUTO SLOW-MO! SELISIH ${"%.3f".format(rec.marginSec)} dtk", FeedbackTone.GOOD, 0.3f)
        } else current.feedback?.let { if (it.ttl - dt > 0f) it.copy(ttl = it.ttl - dt) else null }

        return applyReplayAtTime(
            current.copy(replayPaused = pausedAtEnd, feedback = feedback),
            rec,
            targetT = nextT,
            dt = dt,
            effSpeed = effSpeed,
        )
    }

    private fun applyReplayAtTime(
        current: RaceSnapshot,
        rec: ReplayRecording,
        targetT: Float,
        dt: Float,
        effSpeed: Float,
    ): RaceSnapshot {
        val frames = rec.frames
        val idx = frames.indexOfFirst { it.t >= targetT }.coerceAtLeast(1).coerceAtMost(frames.lastIndex)
        val a = frames[idx - 1]
        val b = frames[idx]
        val span = (b.t - a.t).coerceAtLeast(0.001f)
        val frac = ((targetT - a.t) / span).coerceIn(0f, 1f)

        val pDist = a.playerDistM + (b.playerDistM - a.playerDistM) * frac
        val pSpdKmh = a.playerSpeedKmh + (b.playerSpeedKmh - a.playerSpeedKmh) * frac
        val oDist = a.oppDistM + (b.oppDistM - a.oppDistM) * frac
        val oSpdKmh = a.oppSpeedKmh + (b.oppSpeedKmh - a.oppSpeedKmh) * frac

        val updatedExtras = current.extraRacers.map { extra ->
            val ea = a.extras.firstOrNull { it.id == extra.id }
            val eb = b.extras.firstOrNull { it.id == extra.id }
            if (ea != null && eb != null) {
                val ed = ea.distM + (eb.distM - ea.distM) * frac
                val es = ea.speedKmh + (eb.speedKmh - ea.speedKmh) * frac
                extra.copy(
                    flipped = ea.flipped,
                    state = extra.state.copy(
                        distanceM = ed,
                        speedMs = es / 3.6f,
                        wheelieAngleDeg = ea.wheelie + (eb.wheelie - ea.wheelie) * frac,
                        wheelAngleRad = if (dt > 0f) extra.state.wheelAngleRad + (es / 3.6f) * dt * effSpeed / 0.28f else ed / 0.28f,
                        exhaustFlameTimer = if (ea.flame) 0.2f else 0f,
                        nitroActiveTimer = if (ea.nitro) 0.2f else 0f,
                    ),
                )
            } else extra
        }

        // Smart framing camera: keep ALL bikes (player, opp, extra 2v2/FFA) inside the viewport!
        val allDists = buildList {
            add(pDist)
            add(oDist)
            updatedExtras.forEach { add(it.state.distanceM) }
        }
        val minDist = allDists.minOrNull() ?: pDist
        val maxDist = allDists.maxOrNull() ?: pDist
        val midDist = (minDist + maxDist) * 0.5f
        val gapM = (maxDist - minDist).coerceAtLeast(0f)
        val zoom = when {
            gapM <= 6f -> 1.0f
            gapM <= 14f -> 1.0f - (gapM - 6f) * 0.042f
            else -> (10.5f / gapM).coerceIn(0.36f, 0.72f)
        }

        return current.copy(
            replayTimeSec = targetT,
            cameraDistanceM = midDist,
            cameraZoom = zoom,
            wheelieFlipped = a.playerFlipped,
            extraRacers = updatedExtras,
            player = current.player.copy(
                distanceM = pDist,
                speedMs = pSpdKmh / 3.6f,
                wheelieAngleDeg = a.playerWheelie + (b.playerWheelie - a.playerWheelie) * frac,
                rpmNormalized = a.playerRpm + (b.playerRpm - a.playerRpm) * frac,
                gear = a.playerGear,
                wheelAngleRad = if (dt > 0f) current.player.wheelAngleRad + (pSpdKmh / 3.6f) * dt * effSpeed / 0.28f else pDist / 0.28f,
                exhaustFlameTimer = if (a.playerFlame) 0.2f else 0f,
                nitroActiveTimer = if (a.playerNitro) 0.2f else 0f,
            ),
            opponent = current.opponent.copy(
                distanceM = oDist,
                speedMs = oSpdKmh / 3.6f,
                wheelieAngleDeg = a.oppWheelie + (b.oppWheelie - a.oppWheelie) * frac,
                wheelAngleRad = if (dt > 0f) current.opponent.wheelAngleRad + (oSpdKmh / 3.6f) * dt * effSpeed / 0.28f else oDist / 0.28f,
                exhaustFlameTimer = if (a.oppFlame) 0.2f else 0f,
                nitroActiveTimer = if (a.oppNitro) 0.2f else 0f,
            ),
        )
    }

    private fun tickPoliceChase(
        current: RaceSnapshot,
        dt: Float,
        particles: MutableList<RaceParticle>,
        screenShakeInit: Float,
        feedbackInit: RaceFeedback?,
    ): RaceSnapshot {
        val chase = current.policeChase ?: return current
        if (!chase.active) return current

        var feedback = feedbackInit
        var shake = screenShakeInit
        var p = current.player
        var gap = chase.policeGapMeters
        val newSiren = chase.sirenPhase + dt
        var hitFlash = max(0f, chase.hitFlashTimer - dt * 2.5f)
        val remTime = max(0f, chase.timeRemainingSec - dt)

        val targetSpeed = if (gasHeld) 36f + (current.playerStats.topSpeedKmh / 24f) else 19f
        val newSpeed = p.speedMs + (targetSpeed - p.speedMs) * min(1f, dt * 3.8f)
        val newDist = p.distanceM + newSpeed * dt

        // Holding gas widens gap; releasing gas lets police close in!
        gap += (if (gasHeld) 0.55f else -1.85f) * dt

        var hitAny = false
        val updatedObs = chase.obstacles.map { obs ->
            if (!obs.hit && obs.lane == chase.playerLane && kotlin.math.abs(obs.xMeters - newDist) < 1.85f) {
                hitAny = true
                obs.copy(hit = true)
            } else obs
        }
        if (hitAny) {
            soundEngine.playFalseStart()
            gap -= 2.2f
            hitFlash = 1f
            shake = 0.9f
            feedback = RaceFeedback("NABRAK! POLISI MAKIN DEKET!", FeedbackTone.BAD, 0.9f)
        }

        val resolved = remTime <= 0f || gap <= 0f || (chase.raidCancelsRace && chase.escapeTapProgress >= 1.0f)
        if (resolved) {
            val escaped = gap > 0f && (!chase.raidCancelsRace || chase.escapeTapProgress >= 0.75f || remTime <= 0f)
            val delta = if (escaped) chase.bonusCoinsIfEscaped else -chase.fineCoinsIfCaught
            if (escaped) soundEngine.playWin() else soundEngine.playLose()
            onPoliceResolved(escaped, delta)

            // Pre-race street raid: escaped continues to race countdown; caught cancels race!
            if (chase.raidCancelsRace) {
                if (escaped) {
                    soundEngine.playCountdownRed()
                    return current.copy(
                        phase = RacePhase.COUNTDOWN_RED,
                        countdownTimer = 0f,
                        player = p.copy(distanceM = 0f, speedMs = 0f),
                        cameraDistanceM = 0f,
                        policeChase = null,
                        feedback = RaceFeedback("LOLOS RAZIA! +${chase.bonusCoinsIfEscaped} • LANJUT BALAP!", FeedbackTone.GOOD, 2.0f),
                    )
                } else {
                    val cancelResult = RaceResult(
                        mode = current.mode,
                        won = false,
                        falseStart = false,
                        raidCaught = true,
                        distance = current.distance,
                        venue = current.trackVenue,
                        weather = current.weather,
                        playerTimeSec = 0f,
                        opponentTimeSec = 0f,
                        timeDiffSec = 0f,
                        maxSpeedKmh = 0f,
                        racePrizeCoins = 0,
                        betCoins = 0,
                        betPayoutDelta = -chase.fineCoinsIfCaught,
                        coinsCreditedAtFinish = 0,
                        isNewBestTime = false,
                    )
                    return current.copy(
                        phase = RacePhase.FINISHED,
                        policeChase = chase.copy(active = false, escaped = false, coinsDelta = delta),
                        result = cancelResult,
                        feedback = RaceFeedback("KETANGKEP RAZIA! DENDA -${chase.fineCoinsIfCaught} & BATAL", FeedbackTone.BAD, 2.5f),
                    )
                }
            }

            return current.copy(
                player = p.copy(distanceM = newDist, speedMs = newSpeed, wheelAngleRad = p.wheelAngleRad + newSpeed * dt / 0.28f),
                cameraDistanceM = newDist,
                screenShake = shake,
                feedback = RaceFeedback(
                    if (escaped) "LOLOS DARI POLISI! +${chase.bonusCoinsIfEscaped}" else "KETANGKEP! TILANG -${chase.fineCoinsIfCaught}",
                    if (escaped) FeedbackTone.GOOD else FeedbackTone.BAD,
                    2.5f,
                ),
                particles = particles,
                policeChase = chase.copy(
                    active = false,
                    timeRemainingSec = remTime,
                    policeGapMeters = gap.coerceIn(0f, 12f),
                    obstacles = updatedObs,
                    sirenPhase = newSiren,
                    escaped = escaped,
                    coinsDelta = delta,
                    hitFlashTimer = hitFlash,
                ),
            )
        }

        return current.copy(
            player = p.copy(
                distanceM = newDist,
                speedMs = newSpeed,
                rpmNormalized = (newSpeed / 44f).coerceIn(0.32f, 0.95f),
                wheelAngleRad = p.wheelAngleRad + newSpeed * dt / 0.28f,
            ),
            cameraDistanceM = newDist,
            screenShake = shake,
            feedback = feedback,
            particles = particles,
            policeChase = chase.copy(
                timeRemainingSec = remTime,
                policeGapMeters = gap.coerceIn(0f, 12f),
                obstacles = updatedObs,
                sirenPhase = newSiren,
                hitFlashTimer = hitFlash,
            ),
        )
    }

    private fun sampleGhostState(ghost: GhostRecording, timeSec: Float, prev: RacerState): RacerState {
        val frames = ghost.frames
        if (frames.isEmpty()) return prev
        if (timeSec >= ghost.timeSec) {
            val last = frames.last()
            return prev.copy(distanceM = last.d, wheelieAngleDeg = last.wheelie, gear = last.gear, finishTimeSec = ghost.timeSec)
        }
        val idx = frames.indexOfFirst { it.t >= timeSec }.coerceAtLeast(1)
        val a = frames[idx - 1]
        val b = frames[idx]
        val span = (b.t - a.t).coerceAtLeast(0.001f)
        val frac = ((timeSec - a.t) / span).coerceIn(0f, 1f)
        val d = a.d + (b.d - a.d) * frac
        val spd = ((b.d - a.d) / span).coerceAtLeast(0f)
        return prev.copy(
            distanceM = d,
            speedMs = spd,
            wheelieAngleDeg = a.wheelie + (b.wheelie - a.wheelie) * frac,
            wheelAngleRad = prev.wheelAngleRad + spd * 0.016f / 0.28f,
            gear = a.gear,
        )
    }

    private fun stepPlayer(snapshot: RaceSnapshot, dt: Float): Pair<RacerState, RaceFeedback?> {
        val p = snapshot.player
        val bike = snapshot.swappedEngineBike ?: snapshot.playerBike
        val isSleep = snapshot.playerBike.isSleepEngine || bike.isSleepEngine
        val stats = snapshot.playerStats
        var feedback: RaceFeedback? = null

        val isRain = snapshot.weather == WeatherCondition.RAIN
        val hasWetTire = snapshot.playerTire == TireCompound.WET
        val weatherGrip = when {
            isRain && hasWetTire -> 0.99f
            isRain -> 0.78f
            hasWetTire -> 0.96f
            else -> 1.0f
        }
        val weatherTopMult = if (!isRain && hasWetTire) 0.97f else 1.0f
        val venueGrip = snapshot.trackVenue.gripMult

        val isManual = snapshot.playerBike.transmission.isManual
        val rpmLimitFactor = stats.rpmLimit / 9000f
        val manualTopEndBonus = if (isManual) 1.045f + (p.perfectShiftStreak * 0.014f) else 1.0f
        val topSpeedMs = (stats.topSpeedKmh / 3.6f) * manualTopEndBonus * weatherTopMult * (if (p.nitroActiveTimer > 0f) 1.19f else 1.0f)
        val baseAccelMs2 = (4.2f + stats.accelRating * 2.85f + stats.gripBonus * 2.9f) * weatherGrip * venueGrip

        var rpm = p.rpmNormalized
        var wheelie = p.wheelieAngleDeg
        var overRev = p.overRevTimer

        // Live Engine Temperature Model (Anti Overheat = safe up to 300C, Oil Cooler = ~38% slower heat rise)
        val highRpmExtra = if (rpm > 0.85f && stats.rpmLimit > 11500) 1.24f else 1.0f
        val heatExcess = (snapshot.playerHeatLoad - stats.heatProtection * 0.85f).coerceAtLeast(0.06f)
        val oilCoolerMult = if (snapshot.playerHasOilCooler) 0.62f else 1.0f
        val heatRate = (if (gasHeld) 3.4f else -2.2f) *
            (0.65f + heatExcess * 2.15f) *
            highRpmExtra *
            oilCoolerMult *
            (if (p.nitroActiveTimer > 0f) 1.48f else 1f) *
            (if (overRev > 0.1f) 1.4f else 1f) *
            (if (snapshot.weather == WeatherCondition.RAIN) 0.84f else 1f)
        val maxTempCap = if (snapshot.playerHasAntiOverheat) 300f else 145f
        val newTemp = (p.engineTempC + heatRate * dt).coerceIn(72f, maxTempCap)
        val newOverheatTimer = if (!snapshot.playerHasAntiOverheat && newTemp >= 124f) p.overheatTimer + dt else max(0f, p.overheatTimer - dt * 0.7f)
        val overheatPowerMult = when {
            snapshot.playerHasAntiOverheat -> 1.0f
            newTemp >= 122f -> 0.80f
            newTemp >= 112f -> 0.91f
            else -> 1.0f
        }
        if (!snapshot.playerHasAntiOverheat && newTemp >= 118f && p.engineTempC < 118f && feedback == null) {
            feedback = RaceFeedback("OVERHEAT! TENAGA DROP!", FeedbackTone.BAD, 1.3f)
        }

        // Carb/Injection sputtering when Basah!
        val sputterMult = if (snapshot.carbEval?.isSputtering == true) {
            if (sin(snapshot.raceTimeSec * 22.0) > 0.55) {
                if (feedback == null) feedback = RaceFeedback("BREBET! KARBU KEBASAHAN!", FeedbackTone.WARN, 0.45f)
                0.76f
            } else 0.94f
        } else 1.0f

        // Exhaust brand RPM curve multiplier!
        val exBrand = snapshot.exhaustBrand
        val exhaustCurveMult = if (rpm < 0.62f) 1f + exBrand.lowRpmBonus * 0.45f else 1f + exBrand.highRpmBonus * 0.45f

        val jockeyDamp = (1f - (snapshot.activeJockey?.wheelieDamping ?: 0f)).coerceIn(0.62f, 1.15f)
        val nitroMult = if (p.nitroActiveTimer > 0f) 1.48f else 1.0f
        val boostMult = if (p.boostTimer > 0f) 1.32f else 1.0f
        val launchMult = (1f + p.launchQualityBonus).coerceIn(0.84f, 1.34f)
        val manualWheelieDrag = if (wheelieHeld && p.speedMs > 4f) 0.90f else 1.0f

        if (wheelieHeld && p.speedMs > 4f) {
            wheelie = min(40f, wheelie + dt * 32f * jockeyDamp)
        }

        val accel = if (gasHeld) {
            if (isRain && !hasWetTire && p.distanceM < 32f && feedback == null && p.distanceM > 3f) {
                feedback = RaceFeedback("LICIN! PAKAI BAN BASAH", FeedbackTone.WARN, 0.9f)
            }
            if (!isManual) {
                val targetRpm = if (p.speedMs < 9f) 0.70f + (stats.accelRating * 0.048f) else 0.74f + (p.speedMs / topSpeedMs) * 0.24f
                rpm += (targetRpm.coerceAtMost(0.99f) - rpm) * min(1f, dt * 4.5f)
                val wheeliePenalty = if (wheelie > 11f) 0.80f else 1.0f
                val maticHoleShot = if (p.distanceM < 45f) 1.14f else 0.91f
                val cvtTaper = (1f - (p.speedMs / (topSpeedMs * 1.03f))).coerceIn(0.06f, 1.0f)
                if (p.distanceM < (if (isSleep) 42f else 26f) && rpm > (if (isSleep) 0.76f else snapshot.greenZoneHigh)) {
                    wheelie = min(22f, wheelie + dt * (if (isSleep) 30f else 26f) * jockeyDamp)
                    if (isSleep && wheelie > 13f && feedback == null) {
                        feedback = RaceFeedback("REBAH SPIN! STABILKAN!", FeedbackTone.WARN, 0.7f)
                    }
                } else if (!wheelieHeld) {
                    wheelie = max(0f, wheelie - dt * (if (p.nitroActiveTimer > 0f) 4f else 14f))
                }
                baseAccelMs2 * maticHoleShot * (0.45f + 0.58f * cvtTaper) * nitroMult * boostMult * launchMult * wheeliePenalty * sputterMult * exhaustCurveMult * manualWheelieDrag
            } else {
                val gearRatio = when (p.gear) { 1 -> 1.42f; 2 -> 1.22f; 3 -> 1.04f; 4 -> 0.89f; else -> 0.78f }
                val baseGearFrac = when (p.gear) { 1 -> 0.24f; 2 -> 0.42f; 3 -> 0.61f; 4 -> 0.79f; else -> 1.03f }
                val gearCapMs = topSpeedMs * (baseGearFrac * (0.94f + (rpmLimitFactor - 1f) * 0.22f)).coerceAtMost(1.04f)
                val revRateScale = 1f / (0.94f + (rpmLimitFactor - 1f) * 0.45f)
                val rpmGainRate = (0.58f + stats.accelRating * 0.085f) * gearRatio * revRateScale * (if (p.nitroActiveTimer > 0f) 1.25f else 1f)
                rpm = min(1.0f, rpm + rpmGainRate * (if (clutchHeld) 1.4f else 1.0f) * dt)

                val isOverRevving = rpm > 0.95f && p.gear < 5
                val overRevPenalty = if (isOverRevving) {
                    overRev += dt
                    if (overRev > 0.24f && feedback == null) feedback = RaceFeedback("MERAUNG! OPER GIGI!", FeedbackTone.BAD, 0.45f)
                    0.28f
                } else {
                    overRev = max(0f, overRev - dt * 2f)
                    1.0f
                }
                val manualHoleShot = if (p.distanceM < 32f) 0.96f else 1.12f
                val streakBonus = 1f + p.perfectShiftStreak * 0.045f
                val speedFactor = if (p.speedMs > gearCapMs && p.gear < 5) 0.14f else (1f - (p.speedMs / (topSpeedMs * 1.10f))).coerceIn(0.10f, 1.0f)
                if (isSleep && p.distanceM < 38f && p.gear <= 2 && rpm > 0.80f) {
                    wheelie = min(20f, wheelie + dt * 24f * jockeyDamp)
                } else if (!wheelieHeld) {
                    wheelie = max(0f, wheelie - dt * 16f)
                }
                baseAccelMs2 * manualHoleShot * streakBonus * gearRatio * (0.48f + 0.56f * speedFactor) * nitroMult * boostMult * launchMult * overRevPenalty * sputterMult * exhaustCurveMult * manualWheelieDrag
            }
        } else {
            rpm = max(0.14f, rpm - dt * 1.45f)
            wheelie = max(0f, wheelie - dt * 26f)
            if (clutchHeld) -max(0.8f, p.speedMs * 0.08f) else -max(1.8f, p.speedMs * 0.22f)
        }

        val newSpeed = (p.speedMs + accel * overheatPowerMult * dt).coerceIn(0f, topSpeedMs * overheatPowerMult)
        val newDist = p.distanceM + ((p.speedMs + newSpeed) * 0.5f) * dt
        val newMaxKmh = max(p.maxSpeedKmh, newSpeed * 3.6f)
        val newWheelAngle = p.wheelAngleRad + (newSpeed * dt / 0.28f)

        return p.copy(
            distanceM = newDist,
            speedMs = newSpeed,
            rpmNormalized = rpm.coerceIn(0.12f, 1.0f),
            wheelAngleRad = newWheelAngle,
            wheelieAngleDeg = wheelie,
            exhaustFlameTimer = max(0f, p.exhaustFlameTimer - dt),
            nitroActiveTimer = max(0f, p.nitroActiveTimer - dt),
            boostTimer = max(0f, p.boostTimer - dt),
            overRevTimer = overRev,
            engineTempC = newTemp,
            overheatTimer = newOverheatTimer,
            maxSpeedKmh = newMaxKmh,
            launchQualityBonus = if (newDist > 52f) p.launchQualityBonus * 0.96f else p.launchQualityBonus,
        ) to feedback
    }

    private fun stepAiPlayerBike(snapshot: RaceSnapshot, dt: Float): Pair<RacerState, RaceFeedback?> {
        val p = snapshot.player
        val bike = snapshot.swappedEngineBike ?: snapshot.playerBike
        val stats = snapshot.playerStats
        val rental = snapshot.activeRentalJockey
        val perm = snapshot.activePermanentJockey
        val second = snapshot.activeSecondJockey
        val rookie = snapshot.activeRookieDriver
        val rawSkill = when {
            perm != null -> perm.effectiveSkill
            second != null -> second.effectiveSkill
            rookie != null -> rookie.skillRating
            rental != null -> rental.skillRating
            snapshot.mode == RaceMode.TEAM_2V2_RELAY -> 0.78f
            else -> 0.78f
        }
        // Apply jockey trait fit & fatigue human errors!
        val trait = snapshot.driverTrait
        val traitMult = when {
            trait == JockeyTrait.RAIN_MASTER && snapshot.weather == WeatherCondition.RAIN -> 1.07f
            trait == JockeyTrait.BEBEK_ONLY && snapshot.playerBike.isBigBike -> 0.86f
            trait == JockeyTrait.MOGE_PRO && snapshot.playerBike.isBigBike -> 1.06f
            trait == JockeyTrait.LAUNCH_BEAST && p.distanceM < 180f -> 1.06f
            trait == JockeyTrait.LATE_CLOSER && p.distanceM >= snapshot.distance.meters * 0.45f -> 1.06f
            else -> 1.0f
        }
        val fatiguePenalty = (snapshot.driverFatiguePct / 100f) * 0.14f
        val skill = (rawSkill - fatiguePenalty).coerceIn(0.30f, 0.96f)
        val launchDelay = when {
            rookie != null -> (0.28f - rookie.skillRating * 0.10f).coerceIn(0.14f, 0.28f)
            perm != null -> (0.20f - skill * 0.14f).coerceIn(0.05f, 0.24f)
            second != null -> (0.22f - skill * 0.13f).coerceIn(0.07f, 0.25f)
            rental != null -> rental.launchDelaySec
            else -> 0.09f
        }
        val shiftAcc = when {
            rookie != null -> (0.48f + rookie.skillRating * 0.35f).coerceIn(0.45f, 0.80f)
            perm != null || second != null -> (0.56f + skill * 0.36f).coerceIn(0.50f, 0.94f)
            rental != null -> rental.shiftAccuracy
            else -> 0.80f
        }
        if (snapshot.raceTimeSec < launchDelay) return p to null

        var gear = p.gear
        var rpm = p.rpmNormalized
        var boostTimer = max(0f, p.boostTimer - dt)
        var nitroActive = max(0f, p.nitroActiveTimer - dt)
        var nitroUsed = p.nitroUsed
        var flameTimer = max(0f, p.exhaustFlameTimer - dt)
        var wheelie = max(0f, p.wheelieAngleDeg - dt * 16f)
        var streak = p.perfectShiftStreak
        var fb: RaceFeedback? = null

        if (!nitroUsed && p.distanceM >= snapshot.distance.meters * 0.45f) {
            nitroUsed = true; nitroActive = 2.0f; flameTimer = 0.5f; wheelie = max(wheelie, 8f)
            soundEngine.playNitro()
            fb = RaceFeedback("${snapshot.activeDriverLabel}: NITRO ON!", FeedbackTone.NITRO, 1.0f)
        }

        val rainFactor = when {
            snapshot.weather != WeatherCondition.RAIN -> 1.0f
            trait == JockeyTrait.RAIN_MASTER -> 0.97f
            snapshot.playerTire == TireCompound.WET -> 0.96f
            else -> 0.84f
        }
        val venueGrip = snapshot.trackVenue.gripMult
        val isManual = snapshot.playerBike.transmission.isManual
        val manualTopEnd = if (isManual) 1.045f + streak * 0.012f else 1.0f
        val instr = snapshot.jockeyInstruction
        val fokusTopMult = if (instr == JockeyInstruction.FOKUS) 1.085f else if (instr == JockeyInstruction.TAHAN) 0.98f else if (instr == JockeyInstruction.AMAN) 0.94f else 1.0f
        val momentumMult = if (snapshot.momentumActiveTimer > 0f) 1.10f else 1.0f
        val topSpeedMs = (stats.topSpeedKmh / 3.6f) * (0.94f + skill * 0.11f) * manualTopEnd * fokusTopMult * momentumMult * traitMult * (if (nitroActive > 0f) 1.19f * snapshot.nitroPowerMult else 1.0f)
        val baseAccel = (4.25f + stats.accelRating * 2.85f + stats.gripBonus * 2.6f) * (0.90f + skill * 0.15f) * rainFactor * venueGrip * traitMult
        val nitroMult = if (nitroActive > 0f) 1.46f * snapshot.nitroPowerMult else 1.0f
        val boostMult = if (boostTimer > 0f) 1.28f else 1.0f
        val launchMult = (1f + p.launchQualityBonus).coerceIn(0.88f, 1.30f)

        val accel = if (!isManual) {
            val holeShot = if (p.distanceM < 45f) 1.13f else 0.92f
            val cvtTaper = (1f - (p.speedMs / (topSpeedMs * 1.03f))).coerceIn(0.06f, 1.0f)
            rpm = (0.58f + (p.speedMs / topSpeedMs) * 0.36f).coerceIn(0.25f, 0.96f)
            baseAccel * holeShot * (0.45f + 0.58f * cvtTaper) * nitroMult * boostMult * launchMult
        } else {
            val gearRatio = when (gear) { 1 -> 1.40f; 2 -> 1.20f; 3 -> 1.03f; 4 -> 0.88f; else -> 0.77f }
            rpm = min(0.99f, rpm + (0.56f + stats.accelRating * 0.08f) * gearRatio * dt)
            if (gear < 5 && rpm >= nextPlayerAiShiftRpm) {
                gear++
                if (Random.nextFloat() < shiftAcc) {
                    boostTimer = 0.76f; streak = (streak + 1).coerceAtMost(4); flameTimer = 0.36f
                    soundEngine.playShiftPop()
                    fb = RaceFeedback("${snapshot.activeDriverLabel}: OPER PAS!", FeedbackTone.GOOD, 0.75f)
                } else streak = 0
                rpm = (rpm - 0.38f).coerceIn(0.32f, 0.66f)
                nextPlayerAiShiftRpm = if (Random.nextFloat() < shiftAcc) 0.74f + Random.nextFloat() * 0.13f else 0.92f + Random.nextFloat() * 0.06f
            }
            val holeShot = if (p.distanceM < 32f) 0.96f else 1.11f
            val factor = (1f - (p.speedMs / (topSpeedMs * 1.08f))).coerceIn(0.10f, 1.0f)
            baseAccel * holeShot * (1f + streak * 0.04f) * gearRatio * (0.47f + 0.55f * factor) * nitroMult * boostMult * launchMult
        }

        // New 5 Tactics multipliers: FOKUS, GEBER, TAHAN, AMAN, MOMENTUM!
        val instrAccelMult = when (instr) {
            JockeyInstruction.FOKUS -> 0.99f
            JockeyInstruction.GEBER -> if (snapshot.postDownshiftGeberTimer > 0f) 1.14f else if (rookie != null && Random.nextFloat() < 0.25f) 0.92f else 1.07f
            JockeyInstruction.TAHAN -> 0.96f
            JockeyInstruction.AMAN -> 0.93f
            JockeyInstruction.MOMENTUM -> 1.0f
            null -> 1.0f
        }
        val instrHeatMult = when (instr) {
            JockeyInstruction.AMAN -> 0.66f
            JockeyInstruction.FOKUS -> 1.24f
            JockeyInstruction.GEBER -> if (snapshot.postDownshiftGeberTimer > 0f) 1.44f else 1.28f
            JockeyInstruction.TAHAN -> 0.95f
            else -> 1.0f
        }
        val oilCoolMult = if (snapshot.playerHasOilCooler) 0.62f else 1.0f
        val nextAiTemp = (p.engineTempC + dt * 2.4f * instrHeatMult * oilCoolMult * (if (nitroActive > 0f) 1.35f else 1f)).coerceIn(72f, if (snapshot.playerHasAntiOverheat) 300f else 142f)
        val aiOverheatMult = when {
            snapshot.playerHasAntiOverheat -> 1.0f
            nextAiTemp >= 122f -> 0.80f
            nextAiTemp >= 112f -> 0.91f
            else -> 1.0f
        }
        // Oil wear & fatigue human-like mistakes (no random teleport crashes!)
        val oilMult = if (snapshot.oilPercent < 35) 0.90f else 1.0f
        if (instr == JockeyInstruction.TAHAN) {
            wheelie = max(0f, wheelie - dt * 36f)
        } else if (snapshot.playerBike.isBigBike && (instr == JockeyInstruction.FOKUS || instr == JockeyInstruction.GEBER)) {
            wheelie = min(38f, wheelie + dt * 7f)
        }
        val newSpeed = (p.speedMs + accel * instrAccelMult * momentumMult * oilMult * aiOverheatMult * dt).coerceIn(0f, topSpeedMs * aiOverheatMult)
        val newDist = p.distanceM + ((p.speedMs + newSpeed) * 0.5f) * dt
        return p.copy(
            distanceM = newDist,
            speedMs = newSpeed,
            gear = gear,
            rpmNormalized = rpm,
            wheelAngleRad = p.wheelAngleRad + (newSpeed * dt / 0.28f),
            wheelieAngleDeg = wheelie,
            exhaustFlameTimer = flameTimer,
            nitroActiveTimer = nitroActive,
            nitroUsed = nitroUsed,
            boostTimer = boostTimer,
            perfectShiftStreak = streak,
            maxSpeedKmh = max(p.maxSpeedKmh, newSpeed * 3.6f),
            engineTempC = nextAiTemp,
        ) to fb
    }

    private fun stepOpponent(
        o: RacerState,
        setup: OpponentSetup,
        distance: RaceDistance,
        weather: WeatherCondition,
        dt: Float,
        raceTime: Float,
        venue: TrackVenue = TrackVenue.JALAN_TOL,
        shiftKey: String = "opp",
    ): RacerState {
        if (raceTime < setup.launchDelaySec) return o

        var gear = o.gear
        var rpm = o.rpmNormalized
        var boostTimer = max(0f, o.boostTimer - dt)
        var nitroActive = max(0f, o.nitroActiveTimer - dt)
        var nitroUsed = o.nitroUsed
        var flameTimer = max(0f, o.exhaustFlameTimer - dt)
        var wheelie = max(0f, o.wheelieAngleDeg - dt * 15f)
        var streak = o.perfectShiftStreak

        if (!nitroUsed && o.distanceM >= distance.meters * setup.nitroTriggerFraction) {
            nitroUsed = true; nitroActive = 2.0f; flameTimer = 0.5f; wheelie = max(wheelie, 8f)
        }

        val rainFactor = if (weather == WeatherCondition.RAIN) 0.90f else 1.0f
        val venueFactor = 0.96f + venue.gripMult * 0.04f
        val isManual = setup.bike.transmission.isManual
        val manualTopEnd = if (isManual) 1.04f + streak * 0.012f else 1.0f

        // NPC jockey personality & rival mechanic tuning style effects!
        val progress = (o.distanceM / distance.meters).coerceIn(0f, 1f)
        val personalityMult = when (setup.npcPersonality) {
            NpcJockeyPersonality.GALAK_START -> if (progress < 0.45f) 1.07f else 0.96f
            NpcJockeyPersonality.SABAR_AKHIR -> if (progress < 0.45f) 0.94f else 1.08f
            NpcJockeyPersonality.GAMPANG_PANIK -> if (progress > 0.55f && sin(raceTime * 11f) > 0.65f) 0.90f else 1.02f
            NpcJockeyPersonality.STABIL -> 1.02f
            null -> 1.0f
        }
        val mechStyleMult = when (setup.rivalMechanicStyle) {
            MechanicDuelStyle.AGRESIF_AWAL -> if (progress < 0.48f) 1.09f else 0.93f
            MechanicDuelStyle.TOP_SPEED -> if (progress < 0.40f) 0.93f else 1.08f
            MechanicDuelStyle.DINGIN_AMAN -> 0.99f
            MechanicDuelStyle.SEIMBANG -> 1.01f
            null -> 1.0f
        }
        val mechHeatRate = when (setup.rivalMechanicStyle) {
            MechanicDuelStyle.AGRESIF_AWAL -> 1.48f
            MechanicDuelStyle.DINGIN_AMAN -> 0.65f
            else -> 1.0f
        }
        val oppCoolMult = if (setup.hasOilCooler) 0.62f else 1.0f
        val oppHeatBase = (0.7f + setup.upgrades.engineSpecTier * 0.34f) * mechHeatRate * oppCoolMult
        val oppMaxTemp = if (setup.hasAntiOverheat) 300f else 140f
        val nextOppTemp = (o.engineTempC + dt * 2.5f * oppHeatBase * (if (nitroActive > 0f) 1.38f else 1f)).coerceIn(72f, oppMaxTemp)
        val oppOverheatMult = when {
            setup.hasAntiOverheat -> 1.0f
            nextOppTemp >= 122f -> 0.80f
            nextOppTemp >= 112f -> 0.91f
            else -> 1.0f
        }

        val topSpeedMs = (setup.stats.topSpeedKmh / 3.6f) * setup.skillMultiplier * manualTopEnd * (if (nitroActive > 0f) 1.18f else 1.0f) * oppOverheatMult
        val baseAccel = (4.25f + setup.stats.accelRating * 2.82f) * setup.skillMultiplier * rainFactor * venueFactor * personalityMult * mechStyleMult
        val nitroMult = if (nitroActive > 0f) 1.46f else 1.0f
        val boostMult = if (boostTimer > 0f) 1.28f else 1.0f
        val launchMult = (1f + setup.launchBonus).coerceIn(0.88f, 1.26f)

        val targetShiftRpm = if (shiftKey == "opp") nextAiShiftRpm else (nextExtraShiftRpms[shiftKey] ?: 0.78f)
        val accel = if (!isManual) {
            val holeShot = if (o.distanceM < 45f) 1.13f else 0.92f
            val cvtTaper = (1f - (o.speedMs / (topSpeedMs * 1.03f))).coerceIn(0.06f, 1.0f)
            rpm = (0.58f + (o.speedMs / topSpeedMs) * 0.36f).coerceIn(0.25f, 0.96f)
            baseAccel * holeShot * (0.45f + 0.58f * cvtTaper) * nitroMult * boostMult * launchMult
        } else {
            val gearRatio = when (gear) { 1 -> 1.40f; 2 -> 1.20f; 3 -> 1.03f; 4 -> 0.88f; else -> 0.77f }
            rpm = min(0.99f, rpm + (0.55f + setup.stats.accelRating * 0.08f) * gearRatio * dt)
            if (gear < 5 && rpm >= targetShiftRpm) {
                gear++
                if (Random.nextFloat() < setup.shiftAccuracy) {
                    boostTimer = 0.70f; streak = (streak + 1).coerceAtMost(4); flameTimer = 0.36f
                } else streak = 0
                rpm = (rpm - 0.38f).coerceIn(0.32f, 0.66f)
                val nextShift = if (Random.nextFloat() < setup.shiftAccuracy) 0.74f + Random.nextFloat() * 0.13f else 0.92f + Random.nextFloat() * 0.06f
                if (shiftKey == "opp") nextAiShiftRpm = nextShift else nextExtraShiftRpms[shiftKey] = nextShift
            }
            val holeShot = if (o.distanceM < 32f) 0.96f else 1.10f
            val factor = (1f - (o.speedMs / (topSpeedMs * 1.08f))).coerceIn(0.10f, 1.0f)
            baseAccel * holeShot * (1f + streak * 0.038f) * gearRatio * (0.47f + 0.55f * factor) * nitroMult * boostMult * launchMult
        }

        val newSpeed = (o.speedMs + accel * oppOverheatMult * dt).coerceIn(0f, topSpeedMs)
        val newDist = o.distanceM + ((o.speedMs + newSpeed) * 0.5f) * dt
        return o.copy(
            distanceM = newDist,
            speedMs = newSpeed,
            gear = gear,
            rpmNormalized = rpm,
            wheelAngleRad = o.wheelAngleRad + (newSpeed * dt / 0.28f),
            wheelieAngleDeg = wheelie,
            exhaustFlameTimer = flameTimer,
            nitroActiveTimer = nitroActive,
            nitroUsed = nitroUsed,
            boostTimer = boostTimer,
            perfectShiftStreak = streak,
            maxSpeedKmh = max(o.maxSpeedKmh, newSpeed * 3.6f),
            engineTempC = nextOppTemp,
        )
    }

    private fun estimateRemainingTime(o: RacerState, goalMeters: Float, currentTime: Float): Float {
        val rem = (goalMeters - o.distanceM).coerceAtLeast(0.2f)
        return currentTime + (rem / max(o.speedMs, 16f))
    }

    private fun isCountdownPhase(phase: RacePhase): Boolean =
        phase == RacePhase.COUNTDOWN_PRE ||
            phase == RacePhase.COUNTDOWN_RED ||
            phase == RacePhase.COUNTDOWN_YELLOW_1 ||
            phase == RacePhase.COUNTDOWN_YELLOW_2

    private fun smokeParticle(worldX: Float, isPlayer: Boolean, intense: Boolean, twoStroke: Boolean): RaceParticle =
        RaceParticle(
            x = worldX - 0.78f,
            y = 18f + Random.nextFloat() * 5f,
            vx = if (intense) -6f - Random.nextFloat() * 8f else -2f - Random.nextFloat() * 3f,
            vy = -12f - Random.nextFloat() * 14f,
            size = if (twoStroke) (if (intense) 7f else 5f) + Random.nextFloat() * 5f else if (intense) 5f + Random.nextFloat() * 5f else 3.5f + Random.nextFloat() * 3f,
            life = 0f,
            maxLife = if (twoStroke) 0.55f + Random.nextFloat() * 0.25f else 0.42f + Random.nextFloat() * 0.25f,
            type = if (twoStroke) ParticleType.TWO_STROKE_SMOKE else ParticleType.SMOKE,
            isPlayer = isPlayer,
        )

    private data class ShiftOutcome(
        val boost: Float,
        val speedDelta: Float,
        val shake: Float,
        val text: String,
        val tone: FeedbackTone,
        val streak: Int,
    )
}
