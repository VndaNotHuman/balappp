package com.example.game

import com.example.data.BikeCatalog
import com.example.data.BikeColorOption
import com.example.data.BikeCondition
import com.example.data.BikeCustomization
import com.example.data.BikeDefinition
import com.example.data.BikeTuning
import com.example.data.BikeUpgradeState
import com.example.data.CareerStage
import com.example.data.FuelType
import com.example.data.GhostFrame
import com.example.data.GhostRecording
import com.example.data.JockeyProfile
import com.example.data.RaceDistance
import com.example.data.RaceMode
import com.example.data.RivalCatalog
import com.example.data.RivalStyle
import com.example.data.TeamMatchState
import com.example.data.TeamRaceLegSummary
import com.example.data.TireCompound
import com.example.data.TournamentHelper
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
    private var smokeSpawnAccum = 0f
    private var opponentSmokeAccum = 0f
    private var ghostSampleAccum = 0f
    private var replaySampleAccum = 0f
    private var pendingFinishHandled = false
    private var currentBestTimeSec: Float? = null
    private var nextAiShiftRpm = 0.80f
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
    ): OpponentSetup {
        val profile = RivalCatalog.sleepProfiles.random()
        val bike = BikeCatalog.byId(profile.bikeId)
        val color = BikeCatalog.opponentRandomColors.random()
        val oppTier = (playerUpgrades.engineSpecTier + Random.nextInt(-1, 2)).coerceIn(1, 5)
        val oppParts = BikeCatalog.partsFor(bike).associate { it.key to Random.nextInt(3, 6) }
        val oppUpgrades = BikeUpgradeState(oppTier, oppParts)
        val oppStats = BikeCatalog.computeStats(bike, oppUpgrades)
        val rewardWin = ((950 + oppTier * 360) * distance.coinMultiplier).toInt()
        val rewardLose = (220 * distance.coinMultiplier).toInt()

        return OpponentSetup(
            rivalName = "${profile.name} [FFA]",
            rivalStyle = profile.style,
            bike = bike,
            color = color,
            upgrades = oppUpgrades,
            stats = oppStats,
            visualUpgrades = oppUpgrades.visualUpgradesFor(bike),
            skillMultiplier = (0.97f + Random.nextFloat() * 0.11f + profile.style.topEndBias).coerceIn(0.92f, 1.14f),
            launchDelaySec = (0.06f + profile.style.launchDelayBias + Random.nextFloat() * 0.05f).coerceIn(0.02f, 0.22f),
            launchBonus = (0.10f + profile.style.launchBonusBias).coerceIn(0.0f, 0.30f),
            shiftAccuracy = (0.78f + profile.style.shiftAccBias).coerceIn(0.55f, 0.96f),
            nitroTriggerFraction = 0.38f + Random.nextFloat() * 0.26f,
            willFalseStart = false,
            rewardCoinsWin = rewardWin,
            rewardCoinsLose = rewardLose,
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

    fun newRaceSnapshot(
        mode: RaceMode = RaceMode.QUICK_RACE,
        playerBike: BikeDefinition,
        playerColor: BikeColorOption,
        playerUpgrades: BikeUpgradeState,
        playerTuning: BikeTuning = BikeTuning.DEFAULT,
        playerCustom: BikeCustomization = BikeCustomization(),
        playerTire: TireCompound = TireCompound.DRY,
        distance: RaceDistance,
        weather: WeatherCondition = WeatherCondition.CLEAR,
        bestTimeForBikeAndDist: Float? = null,
        ghostRecording: GhostRecording? = null,
        careerStage: CareerStage? = null,
        tournamentRoundIndex: Int? = null,
        tournamentRivalId: String? = null,
        betCoins: Int = 0,
        swappedEngineBike: BikeDefinition? = null,
        fuel: FuelType = FuelType.BENSIN,
        condition: BikeCondition = BikeCondition.SEHAT,
        jockey: JockeyProfile? = null,
        mechanicHeatReduction: Float = 0f,
        teamName: String = "",
        teamMatchState: TeamMatchState? = null,
    ): RaceSnapshot {
        gasHeld = false
        geberHeld = false
        clutchHeld = false
        smokeSpawnAccum = 0f
        opponentSmokeAccum = 0f
        ghostSampleAccum = 0f
        replaySampleAccum = 0f
        pendingFinishHandled = false
        currentBestTimeSec = bestTimeForBikeAndDist
        nextAiShiftRpm = 0.76f + Random.nextFloat() * 0.14f
        recordedFrames = mutableListOf(GhostFrame(0f, 0f, 0f, 1))
        replayFrames = mutableListOf()

        val playerStats = BikeCatalog.computeStats(
            bike = playerBike,
            upgrades = playerUpgrades,
            tuning = playerTuning,
            swappedEngineBike = swappedEngineBike,
            fuel = fuel,
            condition = condition,
            jockey = jockey,
            mechanicHeatReduction = mechanicHeatReduction,
        )
        val playerVisuals = playerUpgrades.visualUpgradesFor(
            bike = playerBike,
            custom = playerCustom,
            teamNameSticker = teamName,
        )
        val engBike = swappedEngineBike ?: playerBike

        val opponent = when {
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
            mode == RaceMode.CAREER && careerStage != null -> createCareerOpponent(careerStage)
            mode == RaceMode.TOURNAMENT && tournamentRoundIndex != null && tournamentRivalId != null ->
                createTournamentOpponent(tournamentRivalId, tournamentRoundIndex)
            mode == RaceMode.FFA_CLASS -> createFfaOpponent(playerUpgrades, distance)
            mode == RaceMode.TEAM_2V2 && teamMatchState != null -> {
                val leg = teamMatchState.currentRaceIndex
                val rivalName = if (leg == 0) teamMatchState.enemy1Name else teamMatchState.enemy2Name
                val rivalBike = if (leg == 0) {
                    RivalCatalog.profiles.firstOrNull { it.name == rivalName }?.bikeId ?: "vario_gen2"
                } else teamMatchState.enemy2BikeId
                createTeamOpponent(rivalName, rivalBike, playerUpgrades, distance, leg)
            }
            else -> createRandomOpponent(playerBike, playerUpgrades, distance)
        }

        val rpmLimitBonus = ((playerStats.rpmLimit - 9000) / 6000f) * 0.055f
        val jockeyBonus = jockey?.greenZoneBonus ?: 0f
        val bonus = (playerStats.shiftWindowBonus + jockeyBonus).coerceAtMost(0.11f)
        val greenLow = (if (engBike.transmission.isManual) 0.68f else 0.62f) - bonus + rpmLimitBonus * 0.55f
        val greenHigh = (if (engBike.transmission.isManual) 0.89f else 0.85f) + rpmLimitBonus * 0.65f + jockeyBonus * 0.35f

        val highRpmHeat = ((playerStats.rpmLimit - 11500).coerceAtLeast(0) / 3500f) * 0.16f
        val sleepHeat = if (playerBike.isSleepEngine || engBike.isSleepEngine) 0.18f else 0f
        val baseHeat = (playerUpgrades.engineSpec.heatLoad + highRpmHeat + sleepHeat) * fuel.heatMult

        return RaceSnapshot(
            mode = mode,
            distance = distance,
            weather = weather,
            playerTire = playerTire,
            fuelType = fuel,
            playerCondition = condition,
            playerTeamName = teamName,
            swappedEngineBike = swappedEngineBike,
            activeJockey = jockey,
            teamMatchState = teamMatchState,
            phase = RacePhase.INTRO,
            betCoins = betCoins.coerceAtLeast(0),
            opponentSetup = opponent,
            ghostRecording = ghostRecording,
            careerStage = careerStage,
            tournamentRoundIndex = tournamentRoundIndex,
            playerBike = playerBike,
            playerColor = playerColor,
            playerStats = playerStats,
            playerVisualUpgrades = playerVisuals,
            playerSpecLabel = playerUpgrades.displaySpecLabel(engBike),
            playerHeatLoad = baseHeat,
            greenZoneLow = greenLow.coerceIn(0.50f, 0.78f),
            greenZoneHigh = greenHigh.coerceIn(0.80f, 0.95f),
        )
    }

    fun startCountdown(current: RaceSnapshot, confirmedBetCoins: Int): RaceSnapshot {
        if (current.phase != RacePhase.INTRO) return current
        soundEngine.playCountdownRed()
        return current.copy(
            betCoins = confirmedBetCoins.coerceAtLeast(0),
            phase = RacePhase.COUNTDOWN_RED,
            countdownTimer = 0f,
            reactionTimeSec = null,
            greenStartTimestampSec = null,
            feedback = RaceFeedback("Tahan GEBER ke Hijau! Jangan GAS dulu!", FeedbackTone.WARN, 1.5f),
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
        val engBike = current.swappedEngineBike ?: current.playerBike
        if (!held && wasHeld && current.phase == RacePhase.RACING && engBike.transmission.isManual) {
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

        if (held && !wasHeld && isCountdownPhase(current.phase)) {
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
        val engBike = current.swappedEngineBike ?: current.playerBike
        if (!engBike.transmission.isManual) return current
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

    fun activateNitro(current: RaceSnapshot): RaceSnapshot {
        if (current.phase != RacePhase.RACING) return current
        if (current.player.nitroUsed) return current

        soundEngine.playNitro()
        val p = current.player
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
                nitroUsed = true,
                nitroActiveTimer = nitroDuration,
                exhaustFlameTimer = 0.55f,
                wheelieAngleDeg = max(p.wheelieAngleDeg, 9f),
            ),
            screenShake = 0.85f,
            feedback = RaceFeedback("NITRO ON! NGEBUT!", FeedbackTone.NITRO, 1.2f),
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
            !(current.phase == RacePhase.REPLAY && current.replayPaused)
        val pitchScaleRpm = (current.player.rpmNormalized * (current.playerStats.rpmLimit / 12000f)).coerceIn(0.12f, 1.05f)
        soundEngine.updateEngineState(
            rpmNormalized = pitchScaleRpm,
            gasActive = gasHeld || geberHeld || (current.phase == RacePhase.REPLAY && !current.replayPaused),
            nitroActive = current.player.nitroActiveTimer > 0f,
            isManual = engBike.transmission.isManual,
            isTwoStroke = engBike.isTwoStroke,
            active = engineAudible,
            isSleepEngine = engBike.isSleepEngine || current.playerBike.isSleepEngine,
            engineCc = current.playerStats.effectiveCc,
            exhaustLevel = current.playerVisualUpgrades.exhaustLevel,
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

                    when {
                        stagedRpm in current.greenZoneLow..current.greenZoneHigh -> {
                            feedback = RaceFeedback("GO! PERFECT START! +BOOST", FeedbackTone.GOOD, 1.35f)
                            playerState = playerState.copy(rpmNormalized = stagedRpm, launchQualityBonus = 0.28f, boostTimer = 0.72f, exhaustFlameTimer = 0.42f, speedMs = 2.6f)
                        }
                        stagedRpm > current.greenZoneHigh -> {
                            feedback = RaceFeedback("GO! RPM KEBABLASAN / WHEELIE!", FeedbackTone.WARN, 1.35f)
                            playerState = playerState.copy(rpmNormalized = stagedRpm, launchQualityBonus = -0.14f, wheelieAngleDeg = if (!current.playerBike.transmission.isManual) 19f else 13f, speedMs = 0.8f)
                        }
                        else -> {
                            feedback = RaceFeedback("GO! GAS POL!", FeedbackTone.WARN, 1.0f)
                            playerState = playerState.copy(rpmNormalized = stagedRpm, launchQualityBonus = -0.06f)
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

        if (current.phase == RacePhase.INTRO || current.phase == RacePhase.FALSE_START || current.phase == RacePhase.ENGINE_BLOWN || current.phase == RacePhase.FINISHED) {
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

        val (updatedPlayer, playerFeedback) = stepPlayer(current, dt)
        if (playerFeedback != null && (feedback == null || playerFeedback.tone == FeedbackTone.BAD)) {
            feedback = playerFeedback
        }

        // Check ENGINE BLOWN (OVERHEAT JEBOL!)
        val heatRisk = (current.playerHeatLoad - current.playerStats.heatProtection).coerceAtLeast(0f)
        if (updatedPlayer.engineTempC >= 126f && heatRisk > 0.12f && updatedPlayer.overheatTimer >= (2.1f - heatRisk * 1.4f).coerceAtLeast(0.55f)) {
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
            stepOpponent(current.opponent, current.opponentSetup, current.distance, current.weather, dt, nextRaceTime)
        }

        // Sample Replay frame every 0.05s for smooth slow-motion playback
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
                val baseAvg = (pTime + oTime) * 0.5f
                val mateTime = baseAvg + (Random.nextFloat() - 0.52f) * 0.68f
                val enemy2Time = baseAvg + (Random.nextFloat() - 0.48f) * 0.72f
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
                    raceNumber = current.teamMatchState.currentRaceIndex + 1,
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
            }

            val racePrize = if (won) current.opponentSetup.rewardCoinsWin else current.opponentSetup.rewardCoinsLose
            val bet = current.betCoins
            val betPayoutDelta = if (won) bet * 2 else -bet
            val creditedAtFinish = if (won) racePrize + (bet * 2) else racePrize
            val isNewBest = currentBestTimeSec == null || pTime < (currentBestTimeSec ?: Float.MAX_VALUE)

            val shouldTriggerPolice = current.mode.allowPoliceChase &&
                (current.careerStage?.chapter ?: 1) <= 3 &&
                Random.nextFloat() < 0.42f

            recordedFrames.add(GhostFrame(pTime, goalMeters, playerWithFinish.wheelieAngleDeg, playerWithFinish.gear))

            result = RaceResult(
                mode = current.mode,
                won = won,
                falseStart = false,
                distance = current.distance,
                weather = current.weather,
                playerTimeSec = pTime,
                opponentTimeSec = oTime,
                reactionTimeSec = current.reactionTimeSec,
                timeDiffSec = diff,
                maxSpeedKmh = playerWithFinish.maxSpeedKmh,
                racePrizeCoins = racePrize,
                betCoins = bet,
                betPayoutDelta = betPayoutDelta,
                coinsCreditedAtFinish = creditedAtFinish,
                isNewBestTime = isNewBest,
                careerStageId = current.careerStage?.id,
                tournamentRoundIndex = current.tournamentRoundIndex,
                policeTriggeredAfterFinish = shouldTriggerPolice,
                teamMatchState = nextTeamState,
                hasReplay = replayRec.frames.size >= 3,
                replayAutoSlow = autoSlow,
            )
            pendingFinishHandled = true
            nextPhase = RacePhase.FINISHED
            if (won) soundEngine.playWin() else soundEngine.playLose()
            onRaceComplete(result, current.playerBike, recordedFrames.toList())
        }

        return current.copy(
            phase = nextPhase,
            raceTimeSec = nextRaceTime,
            player = playerWithFinish,
            opponent = opponentWithFinish,
            screenShake = screenShake,
            cameraDistanceM = camDist,
            feedback = feedback,
            particles = particles.takeLast(125),
            result = result,
            replayRecording = replayRec,
            teamMatchState = nextTeamState,
        )
    }

    fun startReplay(current: RaceSnapshot): RaceSnapshot {
        val rec = current.replayRecording ?: return current
        if (rec.frames.size < 2) return current
        val first = rec.frames.first()
        return current.copy(
            phase = RacePhase.REPLAY,
            replayTimeSec = 0f,
            replaySpeed = 0.5f,
            replayPaused = false,
            cameraDistanceM = first.playerDistM,
            feedback = RaceFeedback(
                if (rec.autoSlowFinish) "PHOTO FINISH! Δ ${"%.3f".format(rec.marginSec)} dtk" else "REPLAY SLOW MOTION",
                FeedbackTone.NITRO,
                2.0f,
            ),
        )
    }

    fun setReplaySpeed(current: RaceSnapshot, speed: Float): RaceSnapshot =
        current.copy(replaySpeed = speed.coerceIn(0.25f, 1.5f))

    fun toggleReplayPause(current: RaceSnapshot): RaceSnapshot =
        current.copy(replayPaused = !current.replayPaused)

    fun stopReplay(current: RaceSnapshot): RaceSnapshot =
        current.copy(phase = RacePhase.FINISHED, replayPaused = false)

    private fun tickReplay(current: RaceSnapshot, dt: Float): RaceSnapshot {
        val rec = current.replayRecording ?: return current.copy(phase = RacePhase.FINISHED)
        if (rec.frames.size < 2) return current.copy(phase = RacePhase.FINISHED)

        val autoSlowZone = rec.autoSlowFinish && current.replayTimeSec >= rec.durationSec - 0.85f
        val effSpeed = when {
            current.replayPaused -> 0f
            autoSlowZone && current.replaySpeed > 0.35f -> 0.35f
            else -> current.replaySpeed
        }
        val nextT = (current.replayTimeSec + dt * effSpeed).coerceIn(0f, rec.durationSec)

        val frames = rec.frames
        val idx = frames.indexOfFirst { it.t >= nextT }.coerceAtLeast(1)
        val a = frames[idx - 1]
        val b = frames[idx]
        val span = (b.t - a.t).coerceAtLeast(0.001f)
        val frac = ((nextT - a.t) / span).coerceIn(0f, 1f)

        val pDist = a.playerDistM + (b.playerDistM - a.playerDistM) * frac
        val pSpdKmh = a.playerSpeedKmh + (b.playerSpeedKmh - a.playerSpeedKmh) * frac
        val oDist = a.oppDistM + (b.oppDistM - a.oppDistM) * frac
        val oSpdKmh = a.oppSpeedKmh + (b.oppSpeedKmh - a.oppSpeedKmh) * frac

        val feedback = if (autoSlowZone) {
            RaceFeedback("AUTO SLOW-MO! SELISIH ${"%.3f".format(rec.marginSec)} dtk", FeedbackTone.GOOD, 0.3f)
        } else current.feedback?.let { if (it.ttl - dt > 0f) it.copy(ttl = it.ttl - dt) else null }

        return current.copy(
            replayTimeSec = nextT,
            replayPaused = current.replayPaused || nextT >= rec.durationSec,
            cameraDistanceM = pDist,
            feedback = feedback,
            player = current.player.copy(
                distanceM = pDist,
                speedMs = pSpdKmh / 3.6f,
                wheelieAngleDeg = a.playerWheelie + (b.playerWheelie - a.playerWheelie) * frac,
                rpmNormalized = a.playerRpm + (b.playerRpm - a.playerRpm) * frac,
                gear = a.playerGear,
                wheelAngleRad = current.player.wheelAngleRad + (pSpdKmh / 3.6f) * dt * effSpeed / 0.28f,
                exhaustFlameTimer = if (a.playerFlame) 0.2f else 0f,
                nitroActiveTimer = if (a.playerNitro) 0.2f else 0f,
            ),
            opponent = current.opponent.copy(
                distanceM = oDist,
                speedMs = oSpdKmh / 3.6f,
                wheelieAngleDeg = a.oppWheelie + (b.oppWheelie - a.oppWheelie) * frac,
                wheelAngleRad = current.opponent.wheelAngleRad + (oSpdKmh / 3.6f) * dt * effSpeed / 0.28f,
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

        val resolved = remTime <= 0f || gap <= 0f
        if (resolved) {
            val escaped = gap > 0f
            val delta = if (escaped) chase.bonusCoinsIfEscaped else -chase.fineCoinsIfCaught
            if (escaped) soundEngine.playWin() else soundEngine.playLose()
            onPoliceResolved(escaped, delta)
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

        val isManual = bike.transmission.isManual
        val rpmLimitFactor = stats.rpmLimit / 9000f
        val manualTopEndBonus = if (isManual) 1.045f + (p.perfectShiftStreak * 0.014f) else 1.0f
        val topSpeedMs = (stats.topSpeedKmh / 3.6f) * manualTopEndBonus * weatherTopMult * (if (p.nitroActiveTimer > 0f) 1.19f else 1.0f)
        val baseAccelMs2 = (4.2f + stats.accelRating * 2.85f + stats.gripBonus * 2.9f) * weatherGrip

        var rpm = p.rpmNormalized
        var wheelie = p.wheelieAngleDeg
        var overRev = p.overRevTimer

        // Live Engine Temperature Model (bore up + fuel + high RPM + sleep engine vs support parts + mechanic)
        val highRpmExtra = if (rpm > 0.85f && stats.rpmLimit > 11500) 1.24f else 1.0f
        val heatExcess = (snapshot.playerHeatLoad - stats.heatProtection * 0.85f).coerceAtLeast(0.06f)
        val heatRate = (if (gasHeld) 3.4f else -2.2f) *
            (0.65f + heatExcess * 2.15f) *
            highRpmExtra *
            (if (p.nitroActiveTimer > 0f) 1.48f else 1f) *
            (if (overRev > 0.1f) 1.4f else 1f) *
            (if (snapshot.weather == WeatherCondition.RAIN) 0.84f else 1f)
        val newTemp = (p.engineTempC + heatRate * dt).coerceIn(72f, 145f)
        val newOverheatTimer = if (newTemp >= 124f) p.overheatTimer + dt else max(0f, p.overheatTimer - dt * 0.7f)
        if (newTemp >= 118f && p.engineTempC < 118f && feedback == null) {
            feedback = RaceFeedback("SUHU TINGGI! AWAS OVERHEAT!", FeedbackTone.BAD, 1.3f)
        }

        val jockeyDamp = (1f - (snapshot.activeJockey?.wheelieDamping ?: 0f)).coerceIn(0.62f, 1.15f)
        val nitroMult = if (p.nitroActiveTimer > 0f) 1.48f else 1.0f
        val boostMult = if (p.boostTimer > 0f) 1.32f else 1.0f
        val launchMult = (1f + p.launchQualityBonus).coerceIn(0.84f, 1.32f)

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
                } else {
                    wheelie = max(0f, wheelie - dt * (if (p.nitroActiveTimer > 0f) 4f else 14f))
                }
                baseAccelMs2 * maticHoleShot * (0.45f + 0.58f * cvtTaper) * nitroMult * boostMult * launchMult * wheeliePenalty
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
                } else {
                    wheelie = max(0f, wheelie - dt * 16f)
                }
                baseAccelMs2 * manualHoleShot * streakBonus * gearRatio * (0.48f + 0.56f * speedFactor) * nitroMult * boostMult * launchMult * overRevPenalty
            }
        } else {
            rpm = max(0.14f, rpm - dt * 1.45f)
            wheelie = max(0f, wheelie - dt * 26f)
            if (clutchHeld) -max(0.8f, p.speedMs * 0.08f) else -max(1.8f, p.speedMs * 0.22f)
        }

        val newSpeed = (p.speedMs + accel * dt).coerceIn(0f, topSpeedMs)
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

    private fun stepOpponent(
        o: RacerState,
        setup: OpponentSetup,
        distance: RaceDistance,
        weather: WeatherCondition,
        dt: Float,
        raceTime: Float,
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
        val isManual = setup.bike.transmission.isManual
        val manualTopEnd = if (isManual) 1.04f + streak * 0.012f else 1.0f
        val topSpeedMs = (setup.stats.topSpeedKmh / 3.6f) * setup.skillMultiplier * manualTopEnd * (if (nitroActive > 0f) 1.18f else 1.0f)
        val baseAccel = (4.25f + setup.stats.accelRating * 2.82f) * setup.skillMultiplier * rainFactor
        val nitroMult = if (nitroActive > 0f) 1.46f else 1.0f
        val boostMult = if (boostTimer > 0f) 1.28f else 1.0f
        val launchMult = (1f + setup.launchBonus).coerceIn(0.88f, 1.26f)

        val accel = if (!isManual) {
            val holeShot = if (o.distanceM < 45f) 1.13f else 0.92f
            val cvtTaper = (1f - (o.speedMs / (topSpeedMs * 1.03f))).coerceIn(0.06f, 1.0f)
            rpm = (0.58f + (o.speedMs / topSpeedMs) * 0.36f).coerceIn(0.25f, 0.96f)
            baseAccel * holeShot * (0.45f + 0.58f * cvtTaper) * nitroMult * boostMult * launchMult
        } else {
            val gearRatio = when (gear) { 1 -> 1.40f; 2 -> 1.20f; 3 -> 1.03f; 4 -> 0.88f; else -> 0.77f }
            rpm = min(0.99f, rpm + (0.55f + setup.stats.accelRating * 0.08f) * gearRatio * dt)
            if (gear < 5 && rpm >= nextAiShiftRpm) {
                gear++
                if (Random.nextFloat() < setup.shiftAccuracy) {
                    boostTimer = 0.70f; streak = (streak + 1).coerceAtMost(4); flameTimer = 0.36f
                } else streak = 0
                rpm = (rpm - 0.38f).coerceIn(0.32f, 0.66f)
                nextAiShiftRpm = if (Random.nextFloat() < setup.shiftAccuracy) 0.74f + Random.nextFloat() * 0.13f else 0.92f + Random.nextFloat() * 0.06f
            }
            val holeShot = if (o.distanceM < 32f) 0.96f else 1.10f
            val factor = (1f - (o.speedMs / (topSpeedMs * 1.08f))).coerceIn(0.10f, 1.0f)
            baseAccel * holeShot * (1f + streak * 0.038f) * gearRatio * (0.47f + 0.55f * factor) * nitroMult * boostMult * launchMult
        }

        val newSpeed = (o.speedMs + accel * dt).coerceIn(0f, topSpeedMs)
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
