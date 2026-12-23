package com.example.game

import com.example.data.BikeCatalog
import com.example.data.BikeColorOption
import com.example.data.BikeDefinition
import com.example.data.BikeUpgradeState
import com.example.data.RaceDistance
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

class RaceEngine(
    private val soundEngine: SoundEngine,
    private val onRaceComplete: (RaceResult, BikeDefinition) -> Unit,
) {
    private var gasHeld = false
    private var geberHeld = false
    private var clutchHeld = false
    private var smokeSpawnAccum = 0f
    private var opponentSmokeAccum = 0f
    private var pendingFinishHandled = false
    private var currentBestTimeSec: Float? = null
    private var nextAiShiftRpm = 0.80f

    fun createOpponent(
        playerBike: BikeDefinition,
        playerUpgrades: BikeUpgradeState,
        distance: RaceDistance,
    ): OpponentSetup {
        val randomBike = BikeCatalog.allBikes.random()
        val randomColor = BikeCatalog.opponentRandomColors.random()

        val tierRoll = Random.nextInt(100)
        val delta = when {
            playerUpgrades.engineSpecTier == 0 -> if (tierRoll < 68) 0 else 1
            tierRoll < 20 -> -1
            tierRoll < 68 -> 0
            else -> 1
        }
        val oppTier = (playerUpgrades.engineSpecTier + delta).coerceIn(0, 5)

        val playerParts = BikeCatalog.partsFor(playerBike)
        val avgLvl = if (playerParts.isNotEmpty()) {
            playerParts.map { playerUpgrades.levelOf(it) }.average().toFloat()
        } else 1f

        val spawnFreeSpec = (avgLvl >= 3.2f && Random.nextFloat() < 0.62f) ||
            (oppTier >= 2 && Random.nextFloat() < 0.42f) ||
            (oppTier >= 4 && Random.nextFloat() < 0.68f)

        val oppParts = mutableMapOf<String, Int>()
        for (part in BikeCatalog.partsFor(randomBike)) {
            oppParts[part.key] = if (spawnFreeSpec) {
                5
            } else {
                val base = avgLvl.toInt() + Random.nextInt(-1, 2)
                base.coerceIn(1, 5)
            }
        }
        val oppUpgrades = BikeUpgradeState(engineSpecTier = oppTier, partLevels = oppParts)
        val oppStats = BikeCatalog.computeStats(randomBike, oppUpgrades)
        val oppVisuals = oppUpgrades.visualUpgradesFor(randomBike)

        val aiPersona = Random.nextInt(100)
        val (skillMult, launchDelay, launchBonus, shiftAcc) = when {
            aiPersona < 28 -> AiPersona(0.95f, 0.19f, -0.04f, 0.58f)
            aiPersona < 72 -> AiPersona(1.01f, 0.09f, 0.11f, 0.78f)
            else -> AiPersona(1.06f, 0.04f, 0.22f, 0.88f)
        }

        val nitroTrigger = when {
            distance == RaceDistance.M201 && oppTier < 2 -> 1.2f
            else -> 0.42f + Random.nextFloat() * 0.28f
        }

        // Generous buffed race reward economy (especially on 800m, 1km, 2km!)
        val freeBonusCoins = if (spawnFreeSpec) 220 else 0
        val baseWin = 290 + oppTier * 230 + freeBonusCoins + (oppStats.topSpeedKmh.toInt() - 95).coerceAtLeast(0) * 4
        val rewardWin = (baseWin * distance.coinMultiplier).toInt()
        val rewardLose = ((75 + oppTier * 35) * (0.75f + distance.coinMultiplier * 0.28f)).toInt()

        return OpponentSetup(
            bike = randomBike,
            color = randomColor,
            upgrades = oppUpgrades,
            stats = oppStats,
            visualUpgrades = oppVisuals,
            skillMultiplier = skillMult,
            launchDelaySec = launchDelay,
            launchBonus = launchBonus,
            shiftAccuracy = shiftAcc,
            nitroTriggerFraction = nitroTrigger,
            rewardCoinsWin = rewardWin,
            rewardCoinsLose = rewardLose,
        )
    }

    fun newRaceSnapshot(
        playerBike: BikeDefinition,
        playerColor: BikeColorOption,
        playerUpgrades: BikeUpgradeState,
        distance: RaceDistance,
        bestTimeForBikeAndDist: Float?,
        betCoins: Int = 0,
    ): RaceSnapshot {
        gasHeld = false
        geberHeld = false
        clutchHeld = false
        smokeSpawnAccum = 0f
        opponentSmokeAccum = 0f
        pendingFinishHandled = false
        currentBestTimeSec = bestTimeForBikeAndDist
        nextAiShiftRpm = 0.76f + Random.nextFloat() * 0.14f

        val playerStats = BikeCatalog.computeStats(playerBike, playerUpgrades)
        val playerVisuals = playerUpgrades.visualUpgradesFor(playerBike)
        val opponent = createOpponent(playerBike, playerUpgrades, distance)

        // Green zone shifts cleanly with upgraded ECU/CDI RPM limit!
        val rpmLimitBonus = ((playerStats.rpmLimit - 9000) / 4000f) * 0.045f
        val bonus = playerStats.shiftWindowBonus.coerceAtMost(0.055f)
        val greenLow = (if (playerBike.transmission.isManual) 0.68f else 0.62f) - bonus + rpmLimitBonus * 0.6f
        val greenHigh = (if (playerBike.transmission.isManual) 0.89f else 0.85f) + rpmLimitBonus * 0.7f

        return RaceSnapshot(
            distance = distance,
            phase = RacePhase.INTRO,
            countdownTimer = 0f,
            betCoins = betCoins.coerceAtLeast(0),
            opponentSetup = opponent,
            playerBike = playerBike,
            playerColor = playerColor,
            playerStats = playerStats,
            playerVisualUpgrades = playerVisuals,
            playerSpecLabel = playerUpgrades.displaySpecLabel(playerBike),
            greenZoneLow = greenLow.coerceIn(0.55f, 0.80f),
            greenZoneHigh = greenHigh.coerceIn(0.80f, 0.94f),
        )
    }

    fun startCountdown(current: RaceSnapshot, confirmedBetCoins: Int): RaceSnapshot {
        if (current.phase != RacePhase.INTRO) return current
        soundEngine.playCountdownRed()
        return current.copy(
            betCoins = confirmedBetCoins.coerceAtLeast(0),
            phase = RacePhase.COUNTDOWN_RED,
            countdownTimer = 0f,
            feedback = RaceFeedback("Tahan/Tap GEBER ke Zona Hijau!", FeedbackTone.WARN, 1.5f),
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

    fun setGasHeld(held: Boolean, current: RaceSnapshot): RaceSnapshot {
        val wasHeld = gasHeld
        gasHeld = held

        if (held && !wasHeld && isCountdownPhase(current.phase)) {
            soundEngine.playFalseStart()
            val betLost = current.betCoins
            val result = RaceResult(
                won = false,
                falseStart = true,
                distance = current.distance,
                playerTimeSec = 0f,
                opponentTimeSec = 0f,
                timeDiffSec = 0f,
                maxSpeedKmh = 0f,
                racePrizeCoins = 0,
                betCoins = betLost,
                betPayoutDelta = -betLost,
                coinsCreditedAtFinish = 0,
                isNewBestTime = false,
            )
            pendingFinishHandled = true
            onRaceComplete(result, current.playerBike)
            return current.copy(
                phase = RacePhase.FALSE_START,
                isGasHeld = true,
                screenShake = 1.0f,
                feedback = RaceFeedback("FALSE START! GAS KEPAGIAN!", FeedbackTone.BAD, 2.2f),
                result = result,
            )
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
            inGreen && usedClutch -> ShiftOutcome(
                boost = 0.96f,
                speedDelta = 3.8f,
                shake = 0.58f,
                text = "KOPLING + OPER PAS! ++BOOST",
                tone = FeedbackTone.GOOD,
                streak = (p.perfectShiftStreak + 1).coerceAtMost(4),
            )
            inGreen -> ShiftOutcome(
                boost = 0.80f,
                speedDelta = 3.1f,
                shake = 0.48f,
                text = "PERFECT SHIFT! +BOOST",
                tone = FeedbackTone.GOOD,
                streak = (p.perfectShiftStreak + 1).coerceAtMost(4),
            )
            tooLate -> ShiftOutcome(
                boost = 0f,
                speedDelta = -0.6f,
                shake = 0.28f,
                text = "TELAT OPER!",
                tone = FeedbackTone.BAD,
                streak = 0,
            )
            tooEarly -> ShiftOutcome(
                boost = 0f,
                speedDelta = -0.2f,
                shake = 0.12f,
                text = "KECEPATAN OPER",
                tone = FeedbackTone.WARN,
                streak = p.perfectShiftStreak,
            )
            else -> ShiftOutcome(
                boost = 0.32f,
                speedDelta = 1.2f,
                shake = 0.22f,
                text = "GIGI $nextGear",
                tone = FeedbackTone.GOOD,
                streak = p.perfectShiftStreak,
            )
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
            particles = (current.particles + flameBurst).takeLast(95),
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
            RaceDistance.M401 -> 2.3f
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
            particles = (current.particles + nitroSparks).takeLast(115),
        )
    }

    fun tick(current: RaceSnapshot, rawDt: Float): RaceSnapshot {
        val dt = rawDt.coerceIn(0f, 0.05f)
        if (dt <= 0f) return current

        val engineAudible = current.phase != RacePhase.FINISHED && current.phase != RacePhase.FALSE_START
        val pitchScaleRpm = (current.player.rpmNormalized * (current.playerStats.rpmLimit / 11000f)).coerceIn(0.12f, 1.05f)
        soundEngine.updateEngineState(
            rpmNormalized = pitchScaleRpm,
            gasActive = gasHeld || geberHeld,
            nitroActive = current.player.nitroActiveTimer > 0f,
            isManual = current.playerBike.transmission.isManual,
            isTwoStroke = current.playerBike.isTwoStroke,
            active = engineAudible,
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
                size = if (pt.type == ParticleType.SMOKE || pt.type == ParticleType.TWO_STROKE_SMOKE) pt.size + dt * 16f else pt.size * (1f - dt * 1.4f),
            )
        }.toMutableList()

        if (isCountdownPhase(current.phase)) {
            nextCountdown += dt

            val stagedRpm = if (geberHeld) {
                min(0.99f, playerState.rpmNormalized + dt * 1.12f)
            } else {
                max(0.14f, playerState.rpmNormalized - dt * 0.62f)
            }
            screenShake = if (geberHeld) max(screenShake, 0.10f + stagedRpm * 0.08f) else screenShake

            val oppTargetRpm = 0.72f + (sin(nextCountdown * 7.0).toFloat() * 0.11f)
            val oppStagedRpm = oppState.rpmNormalized + (oppTargetRpm - oppState.rpmNormalized) * min(1f, dt * 4f)

            val next = when {
                current.phase == RacePhase.COUNTDOWN_RED && nextCountdown >= 0.95f -> {
                    soundEngine.playCountdownYellow()
                    RacePhase.COUNTDOWN_YELLOW_1
                }
                current.phase == RacePhase.COUNTDOWN_YELLOW_1 && nextCountdown >= 1.90f -> {
                    soundEngine.playCountdownYellow()
                    RacePhase.COUNTDOWN_YELLOW_2
                }
                current.phase == RacePhase.COUNTDOWN_YELLOW_2 && nextCountdown >= 2.85f -> {
                    soundEngine.playGreenGo()
                    screenShake = max(screenShake, 0.42f)
                    when {
                        stagedRpm in current.greenZoneLow..current.greenZoneHigh -> {
                            feedback = RaceFeedback("GO! PERFECT START! +BOOST", FeedbackTone.GOOD, 1.35f)
                            playerState = playerState.copy(
                                rpmNormalized = stagedRpm,
                                launchQualityBonus = 0.28f,
                                boostTimer = 0.72f,
                                exhaustFlameTimer = 0.42f,
                                speedMs = 2.6f,
                            )
                        }
                        stagedRpm > current.greenZoneHigh -> {
                            feedback = RaceFeedback("GO! RPM KEBABLASAN / WHEELIE!", FeedbackTone.WARN, 1.35f)
                            playerState = playerState.copy(
                                rpmNormalized = stagedRpm,
                                launchQualityBonus = -0.14f,
                                wheelieAngleDeg = if (!current.playerBike.transmission.isManual) 19f else 13f,
                                speedMs = 0.8f,
                            )
                        }
                        else -> {
                            feedback = RaceFeedback("GO! GAS POL!", FeedbackTone.WARN, 1.0f)
                            playerState = playerState.copy(
                                rpmNormalized = stagedRpm,
                                launchQualityBonus = -0.06f,
                            )
                        }
                    }
                    geberHeld = false
                    RacePhase.RACING
                }
                else -> current.phase
            }
            nextPhase = next

            smokeSpawnAccum += dt
            val rate = if (geberHeld) 0.055f else 0.16f
            if (smokeSpawnAccum >= rate) {
                smokeSpawnAccum = 0f
                particles.add(smokeParticle(playerState.distanceM, isPlayer = true, intense = geberHeld, twoStroke = current.playerBike.isTwoStroke))
                particles.add(smokeParticle(oppState.distanceM, isPlayer = false, intense = oppStagedRpm > 0.6f, twoStroke = current.opponentSetup.bike.isTwoStroke))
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

        if (current.phase == RacePhase.INTRO || current.phase == RacePhase.FALSE_START || current.phase == RacePhase.FINISHED) {
            smokeSpawnAccum += dt
            if (smokeSpawnAccum >= 0.28f) {
                smokeSpawnAccum = 0f
                particles.add(smokeParticle(playerState.distanceM, isPlayer = true, intense = false, twoStroke = current.playerBike.isTwoStroke))
                if (current.phase == RacePhase.INTRO) {
                    particles.add(smokeParticle(oppState.distanceM, isPlayer = false, intense = false, twoStroke = current.opponentSetup.bike.isTwoStroke))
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
                particles = particles.takeLast(100),
            )
        }

        // === RACING SIMULATION ===
        nextRaceTime += dt
        val goalMeters = current.distance.meters

        val (updatedPlayer, playerFeedback) = stepPlayer(current, dt)
        if (playerFeedback != null && (feedback == null || playerFeedback.tone == FeedbackTone.BAD)) {
            feedback = playerFeedback
        }

        val updatedOpponent = stepOpponent(current.opponent, current.opponentSetup, current.distance, dt, nextRaceTime)

        val playerWithFinish = if (updatedPlayer.finishTimeSec == null && updatedPlayer.distanceM >= goalMeters) {
            updatedPlayer.copy(finishTimeSec = nextRaceTime)
        } else updatedPlayer

        val opponentWithFinish = if (updatedOpponent.finishTimeSec == null && updatedOpponent.distanceM >= goalMeters) {
            updatedOpponent.copy(finishTimeSec = nextRaceTime)
        } else updatedOpponent

        smokeSpawnAccum += dt
        val smokeRate = if (playerWithFinish.nitroActiveTimer > 0f) 0.03f else if (gasHeld) 0.06f else 0.16f
        if (smokeSpawnAccum >= smokeRate) {
            smokeSpawnAccum = 0f
            if (playerWithFinish.nitroActiveTimer > 0f) {
                particles.add(
                    RaceParticle(
                        x = playerWithFinish.distanceM - 0.85f,
                        y = 21f + Random.nextFloat() * 5f,
                        vx = -16f - Random.nextFloat() * 14f,
                        vy = (Random.nextFloat() - 0.5f) * 18f,
                        size = 7f + Random.nextFloat() * 6f,
                        life = 0f,
                        maxLife = 0.24f,
                        type = ParticleType.NITRO_FLAME,
                        isPlayer = true,
                    )
                )
            } else {
                particles.add(smokeParticle(playerWithFinish.distanceM, isPlayer = true, intense = gasHeld, twoStroke = current.playerBike.isTwoStroke))
            }
        }

        opponentSmokeAccum += dt
        if (opponentSmokeAccum >= 0.08f) {
            opponentSmokeAccum = 0f
            if (opponentWithFinish.nitroActiveTimer > 0f) {
                particles.add(
                    RaceParticle(
                        x = opponentWithFinish.distanceM - 0.85f,
                        y = 20f + Random.nextFloat() * 4f,
                        vx = -14f - Random.nextFloat() * 12f,
                        vy = (Random.nextFloat() - 0.5f) * 16f,
                        size = 6f + Random.nextFloat() * 5f,
                        life = 0f,
                        maxLife = 0.22f,
                        type = ParticleType.NITRO_FLAME,
                        isPlayer = false,
                    )
                )
            } else {
                particles.add(smokeParticle(opponentWithFinish.distanceM, isPlayer = false, intense = true, twoStroke = current.opponentSetup.bike.isTwoStroke))
            }
        }

        if (playerWithFinish.nitroActiveTimer > 0f) {
            screenShake = max(screenShake, 0.24f)
        }

        val targetCam = if (playerWithFinish.finishTimeSec != null) {
            min(playerWithFinish.distanceM, goalMeters + 14f)
        } else {
            playerWithFinish.distanceM
        }
        val camDist = current.cameraDistanceM + (targetCam - current.cameraDistanceM) * min(1f, dt * 8.5f)

        var result = current.result
        if (!pendingFinishHandled && playerWithFinish.finishTimeSec != null) {
            val pTime = playerWithFinish.finishTimeSec
            val oTime = opponentWithFinish.finishTimeSec ?: estimateRemainingTime(opponentWithFinish, goalMeters, nextRaceTime)
            val won = pTime <= oTime
            val diff = pTime - oTime
            val racePrize = if (won) current.opponentSetup.rewardCoinsWin else current.opponentSetup.rewardCoinsLose
            val bet = current.betCoins
            // Bet was deducted at countdown start: WIN returns bet * 2 + prize; LOSE keeps bet lost!
            val betPayoutDelta = if (won) bet * 2 else -bet
            val creditedAtFinish = if (won) racePrize + (bet * 2) else racePrize
            val isNewBest = currentBestTimeSec == null || pTime < (currentBestTimeSec ?: Float.MAX_VALUE)

            result = RaceResult(
                won = won,
                falseStart = false,
                distance = current.distance,
                playerTimeSec = pTime,
                opponentTimeSec = oTime,
                timeDiffSec = diff,
                maxSpeedKmh = playerWithFinish.maxSpeedKmh,
                racePrizeCoins = racePrize,
                betCoins = bet,
                betPayoutDelta = betPayoutDelta,
                coinsCreditedAtFinish = creditedAtFinish,
                isNewBestTime = isNewBest,
            )
            pendingFinishHandled = true
            nextPhase = RacePhase.FINISHED
            if (won) soundEngine.playWin() else soundEngine.playLose()
            onRaceComplete(result, current.playerBike)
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
        )
    }

    private fun stepPlayer(snapshot: RaceSnapshot, dt: Float): Pair<RacerState, RaceFeedback?> {
        val p = snapshot.player
        val bike = snapshot.playerBike
        val stats = snapshot.playerStats
        var feedback: RaceFeedback? = null

        val isManual = bike.transmission.isManual
        // Higher ECU/CDI RPM limit genuinely extends rev headroom & top speed per gear!
        val rpmLimitFactor = stats.rpmLimit / 9000f // 1.00 .. 1.444
        val manualTopEndBonus = if (isManual) 1.045f + (p.perfectShiftStreak * 0.014f) else 1.0f
        val topSpeedMs = (stats.topSpeedKmh / 3.6f) * manualTopEndBonus * (if (p.nitroActiveTimer > 0f) 1.19f else 1.0f)
        val baseAccelMs2 = 4.2f + stats.accelRating * 2.85f + stats.gripBonus * 2.9f

        var rpm = p.rpmNormalized
        var wheelie = p.wheelieAngleDeg
        var overRev = p.overRevTimer

        val nitroMult = if (p.nitroActiveTimer > 0f) 1.48f else 1.0f
        val boostMult = if (p.boostTimer > 0f) 1.32f else 1.0f
        val launchMult = (1f + p.launchQualityBonus).coerceIn(0.84f, 1.32f)

        val accel = if (gasHeld) {
            if (!isManual) {
                val targetRpm = if (p.speedMs < 9f) {
                    0.70f + (stats.accelRating * 0.048f)
                } else {
                    0.74f + (p.speedMs / topSpeedMs) * 0.24f
                }
                rpm += (targetRpm.coerceAtMost(0.99f) - rpm) * min(1f, dt * 4.5f)

                val wheeliePenalty = if (wheelie > 11f) 0.80f else 1.0f
                val maticHoleShot = if (p.distanceM < 45f) 1.14f else 0.91f
                val cvtTaper = (1f - (p.speedMs / (topSpeedMs * 1.03f))).coerceIn(0.06f, 1.0f)

                val overRevLaunch = p.distanceM < 26f && rpm > snapshot.greenZoneHigh
                if (overRevLaunch) {
                    if (wheelie < 10f && feedback == null && p.distanceM > 3f) {
                        feedback = RaceFeedback("WHEELIE! RPM TINGGI", FeedbackTone.WARN, 0.7f)
                    }
                    wheelie = min(19f, wheelie + dt * 26f)
                } else {
                    wheelie = max(0f, wheelie - dt * (if (p.nitroActiveTimer > 0f) 4f else 14f))
                }
                baseAccelMs2 * maticHoleShot * (0.45f + 0.58f * cvtTaper) * nitroMult * boostMult * launchMult * wheeliePenalty
            } else {
                val gearRatio = when (p.gear) {
                    1 -> 1.42f
                    2 -> 1.22f
                    3 -> 1.04f
                    4 -> 0.89f
                    else -> 0.78f
                }
                // Gear speed cap stretches proportionally with ECU/CDI RPM limit!
                val baseGearFrac = when (p.gear) {
                    1 -> 0.24f
                    2 -> 0.42f
                    3 -> 0.61f
                    4 -> 0.79f
                    else -> 1.03f
                }
                val gearCapMs = topSpeedMs * (baseGearFrac * (0.94f + (rpmLimitFactor - 1f) * 0.22f)).coerceAtMost(1.04f)

                // Higher limit RPM takes slightly longer to hit redline (more usable gear band!)
                val revRateScale = 1f / (0.94f + (rpmLimitFactor - 1f) * 0.45f)
                val rpmGainRate = (0.58f + stats.accelRating * 0.085f) * gearRatio * revRateScale * (if (p.nitroActiveTimer > 0f) 1.25f else 1f)
                val clutchFreeRev = if (clutchHeld) 1.4f else 1.0f
                rpm = min(1.0f, rpm + rpmGainRate * clutchFreeRev * dt)

                val isOverRevving = rpm > 0.95f && p.gear < 5
                val overRevPenalty = if (isOverRevving) {
                    overRev += dt
                    if (overRev > 0.24f && feedback == null) {
                        feedback = RaceFeedback("MERAUNG! OPER GIGI!", FeedbackTone.BAD, 0.45f)
                    }
                    0.28f
                } else {
                    overRev = max(0f, overRev - dt * 2f)
                    1.0f
                }

                val manualHoleShot = if (p.distanceM < 32f) 0.96f else 1.12f
                val streakBonus = 1f + p.perfectShiftStreak * 0.045f
                val speedFactor = if (p.speedMs > gearCapMs && p.gear < 5) 0.14f else (1f - (p.speedMs / (topSpeedMs * 1.10f))).coerceIn(0.10f, 1.0f)
                wheelie = max(0f, wheelie - dt * 16f)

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
            maxSpeedKmh = newMaxKmh,
            launchQualityBonus = if (newDist > 52f) p.launchQualityBonus * 0.96f else p.launchQualityBonus,
        ) to feedback
    }

    private fun stepOpponent(
        o: RacerState,
        setup: OpponentSetup,
        distance: RaceDistance,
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
            nitroUsed = true
            nitroActive = 2.0f
            flameTimer = 0.5f
            wheelie = max(wheelie, 8f)
        }

        val isManual = setup.bike.transmission.isManual
        val manualTopEnd = if (isManual) 1.04f + streak * 0.012f else 1.0f
        val topSpeedMs = (setup.stats.topSpeedKmh / 3.6f) * setup.skillMultiplier * manualTopEnd * (if (nitroActive > 0f) 1.18f else 1.0f)
        val baseAccel = (4.25f + setup.stats.accelRating * 2.82f) * setup.skillMultiplier

        val nitroMult = if (nitroActive > 0f) 1.46f else 1.0f
        val boostMult = if (boostTimer > 0f) 1.28f else 1.0f
        val launchMult = (1f + setup.launchBonus).coerceIn(0.88f, 1.26f)

        val accel = if (!isManual) {
            val holeShot = if (o.distanceM < 45f) 1.13f else 0.92f
            val cvtTaper = (1f - (o.speedMs / (topSpeedMs * 1.03f))).coerceIn(0.06f, 1.0f)
            rpm = (0.58f + (o.speedMs / topSpeedMs) * 0.36f).coerceIn(0.25f, 0.96f)
            baseAccel * holeShot * (0.45f + 0.58f * cvtTaper) * nitroMult * boostMult * launchMult
        } else {
            val gearRatio = when (gear) {
                1 -> 1.40f
                2 -> 1.20f
                3 -> 1.03f
                4 -> 0.88f
                else -> 0.77f
            }
            val rpmGain = (0.55f + setup.stats.accelRating * 0.08f) * gearRatio
            rpm = min(0.99f, rpm + rpmGain * dt)

            if (gear < 5 && rpm >= nextAiShiftRpm) {
                gear++
                val nailedIt = Random.nextFloat() < setup.shiftAccuracy
                if (nailedIt) {
                    boostTimer = 0.70f
                    streak = (streak + 1).coerceAtMost(4)
                    flameTimer = 0.36f
                } else {
                    streak = 0
                }
                rpm = (rpm - 0.38f).coerceIn(0.32f, 0.66f)
                nextAiShiftRpm = if (Random.nextFloat() < setup.shiftAccuracy) {
                    0.74f + Random.nextFloat() * 0.13f
                } else {
                    0.92f + Random.nextFloat() * 0.06f
                }
            }
            val holeShot = if (o.distanceM < 32f) 0.96f else 1.10f
            val factor = (1f - (o.speedMs / (topSpeedMs * 1.08f))).coerceIn(0.10f, 1.0f)
            baseAccel * holeShot * (1f + streak * 0.038f) * gearRatio * (0.47f + 0.55f * factor) * nitroMult * boostMult * launchMult
        }

        val newSpeed = (o.speedMs + accel * dt).coerceIn(0f, topSpeedMs)
        val newDist = o.distanceM + ((o.speedMs + newSpeed) * 0.5f) * dt
        val newWheelAngle = o.wheelAngleRad + (newSpeed * dt / 0.28f)

        return o.copy(
            distanceM = newDist,
            speedMs = newSpeed,
            gear = gear,
            rpmNormalized = rpm,
            wheelAngleRad = newWheelAngle,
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
        val projSpeed = max(o.speedMs, 16f)
        return currentTime + (rem / projSpeed)
    }

    private fun isCountdownPhase(phase: RacePhase): Boolean =
        phase == RacePhase.COUNTDOWN_RED ||
            phase == RacePhase.COUNTDOWN_YELLOW_1 ||
            phase == RacePhase.COUNTDOWN_YELLOW_2

    private fun smokeParticle(worldX: Float, isPlayer: Boolean, intense: Boolean, twoStroke: Boolean): RaceParticle {
        return RaceParticle(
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
    }

    private data class ShiftOutcome(
        val boost: Float,
        val speedDelta: Float,
        val shake: Float,
        val text: String,
        val tone: FeedbackTone,
        val streak: Int,
    )

    private data class AiPersona(
        val skillMult: Float,
        val launchDelay: Float,
        val launchBonus: Float,
        val shiftAcc: Float,
    )
}
