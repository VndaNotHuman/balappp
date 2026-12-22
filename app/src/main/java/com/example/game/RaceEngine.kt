package com.example.game

import com.example.data.BikeCatalog
import com.example.data.BikeColorOption
import com.example.data.BikeDefinition
import com.example.data.BikeUpgradeState
import com.example.data.ComputedBikeStats
import com.example.data.EngineSpec
import com.example.data.UpgradePart
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

class RaceEngine(
    private val soundEngine: SoundEngine,
    private val onRaceComplete: (RaceResult, BikeDefinition) -> Unit,
) {
    private var gasHeld = false
    private var smokeSpawnAccum = 0f
    private var opponentSmokeAccum = 0f
    private var pendingFinishHandled = false
    private var currentBestTimeSec: Float? = null

    fun createOpponent(
        playerBike: BikeDefinition,
        playerUpgrades: BikeUpgradeState,
    ): OpponentSetup {
        val randomBike = BikeCatalog.allBikes.random()
        val randomColor = BikeCatalog.opponentRandomColors.random()

        // Keep race competitive around player's engine spec (±1 tier)
        val delta = when (Random.nextInt(100)) {
            in 0..24 -> -1
            in 25..68 -> 0
            else -> 1
        }
        val oppTier = (playerUpgrades.engineSpecTier + delta).coerceIn(0, 5)
        val oppSpec = EngineSpec.fromTier(oppTier)

        // Approximate part levels near player's average
        val playerParts = BikeCatalog.partsFor(playerBike)
        val avgLvl = if (playerParts.isNotEmpty()) {
            playerParts.map { playerUpgrades.levelOf(it) }.average().toInt()
        } else 1

        val oppParts = mutableMapOf<String, Int>()
        for (part in BikeCatalog.partsFor(randomBike)) {
            val variance = Random.nextInt(-1, 2)
            oppParts[part.key] = (avgLvl + variance).coerceIn(1, 5)
        }
        val oppUpgrades = BikeUpgradeState(engineSpecTier = oppTier, partLevels = oppParts)
        val oppStats = BikeCatalog.computeStats(randomBike, oppUpgrades)

        // Fair skill multiplier so player with good launch/shifting beats close opponents
        val skillMult = Random.nextFloat() * 0.12f + 0.92f // 0.92 .. 1.04

        // Higher opponent spec = higher coin reward!
        val rewardWin = 220 + oppTier * 190 + (oppStats.topSpeedKmh.toInt() - 95).coerceAtLeast(0) * 3
        val rewardLose = 55 + oppTier * 28

        return OpponentSetup(
            bike = randomBike,
            color = randomColor,
            upgrades = oppUpgrades,
            stats = oppStats,
            skillMultiplier = skillMult,
            rewardCoinsWin = rewardWin,
            rewardCoinsLose = rewardLose,
        )
    }

    fun newRaceSnapshot(
        playerBike: BikeDefinition,
        playerColor: BikeColorOption,
        playerUpgrades: BikeUpgradeState,
        bestTimeForBike: Float?,
    ): RaceSnapshot {
        gasHeld = false
        smokeSpawnAccum = 0f
        opponentSmokeAccum = 0f
        pendingFinishHandled = false
        currentBestTimeSec = bestTimeForBike

        val playerStats = BikeCatalog.computeStats(playerBike, playerUpgrades)
        val opponent = createOpponent(playerBike, playerUpgrades)

        val bonus = playerStats.shiftWindowBonus.coerceAtMost(0.06f)
        val greenLow = if (playerBike.transmission.isManual) 0.70f - bonus else 0.62f - bonus
        val greenHigh = if (playerBike.transmission.isManual) 0.89f else 0.84f

        return RaceSnapshot(
            phase = RacePhase.INTRO,
            countdownTimer = 0f,
            opponentSetup = opponent,
            playerBike = playerBike,
            playerColor = playerColor,
            playerStats = playerStats,
            greenZoneLow = greenLow,
            greenZoneHigh = greenHigh,
        )
    }

    fun startCountdown(current: RaceSnapshot): RaceSnapshot {
        if (current.phase != RacePhase.INTRO) return current
        soundEngine.playCountdownBeep()
        return current.copy(
            phase = RacePhase.COUNTDOWN_RED,
            countdownTimer = 0f,
            feedback = RaceFeedback("SIAP! Jangan gas dulu...", FeedbackTone.WARN, 0.9f),
        )
    }

    fun setGasHeld(held: Boolean, current: RaceSnapshot): RaceSnapshot {
        val wasHeld = gasHeld
        gasHeld = held

        // Pressing gas before green during countdown = FALSE START!
        if (held && !wasHeld && isCountdownPhase(current.phase)) {
            soundEngine.playFalseStart()
            val result = RaceResult(
                won = false,
                falseStart = true,
                playerTimeSec = 0f,
                opponentTimeSec = 0f,
                timeDiffSec = 0f,
                maxSpeedKmh = 0f,
                coinsEarned = 0,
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

        // First green-moment gas launch bonus for matic or manual!
        var updated = current.copy(isGasHeld = held)
        if (held && !wasHeld && current.phase == RacePhase.RACING && current.player.distanceM < 2.0f) {
            val rpm = current.player.rpmNormalized
            if (rpm in current.greenZoneLow..current.greenZoneHigh) {
                soundEngine.playShiftPop()
                updated = updated.copy(
                    player = updated.player.copy(
                        launchQualityBonus = 0.25f,
                        boostTimer = 0.65f,
                        exhaustFlameTimer = 0.35f,
                    ),
                    screenShake = max(updated.screenShake, 0.55f),
                    feedback = RaceFeedback("LAUNCH SEMPURNA! +BOOST", FeedbackTone.GOOD, 1.2f),
                )
            } else if (rpm > current.greenZoneHigh) {
                updated = updated.copy(
                    player = updated.player.copy(
                        wheelieAngleDeg = if (!current.playerBike.transmission.isManual) 18f else 11f,
                        launchQualityBonus = -0.10f,
                    ),
                    screenShake = max(updated.screenShake, 0.45f),
                    feedback = RaceFeedback("WHEELIE! GAS KEBABLASAN", FeedbackTone.WARN, 1.2f),
                )
            }
        }
        return updated
    }

    fun shiftGear(current: RaceSnapshot): RaceSnapshot {
        if (current.phase != RacePhase.RACING) return current
        if (!current.playerBike.transmission.isManual) return current
        if (current.player.gear >= 5) return current

        val p = current.player
        val nextGear = p.gear + 1
        val inGreen = p.rpmNormalized in current.greenZoneLow..current.greenZoneHigh
        val tooEarly = p.rpmNormalized < current.greenZoneLow - 0.14f
        val tooLate = p.rpmNormalized > 0.91f

        val rpmDrop = (0.48f - (nextGear * 0.03f)).coerceAtLeast(0.32f)
        val newRpm = (p.rpmNormalized - rpmDrop).coerceIn(0.30f, 0.68f)

        val (boostTime, speedBump, shake, feedbackText, tone) = when {
            inGreen -> ShiftOutcome(
                boost = 0.68f,
                speedDelta = 2.6f,
                shake = 0.50f,
                text = "OPER PAS! +BOOST",
                tone = FeedbackTone.GOOD,
            )
            tooLate -> ShiftOutcome(
                boost = 0f,
                speedDelta = -0.7f,
                shake = 0.25f,
                text = "TELAT OPER!",
                tone = FeedbackTone.BAD,
            )
            tooEarly -> ShiftOutcome(
                boost = 0f,
                speedDelta = -0.35f,
                shake = 0.12f,
                text = "KECEPATAN OPER",
                tone = FeedbackTone.WARN,
            )
            else -> ShiftOutcome(
                boost = 0.22f,
                speedDelta = 0.8f,
                shake = 0.22f,
                text = "GIGI $nextGear",
                tone = FeedbackTone.GOOD,
            )
        }

        soundEngine.playShiftPop()

        val flameBurst = buildList {
            for (i in 0..7) {
                add(
                    RaceParticle(
                        x = p.distanceM - 0.8f,
                        y = 22f + Random.nextFloat() * 6f,
                        vx = -8f - Random.nextFloat() * 14f,
                        vy = (Random.nextFloat() - 0.5f) * 28f,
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
                exhaustFlameTimer = if (inGreen) 0.36f else 0.20f,
                boostTimer = max(p.boostTimer, boostTime),
                overRevTimer = 0f,
                wheelieAngleDeg = if (inGreen && nextGear <= 3) max(p.wheelieAngleDeg, 8f) else p.wheelieAngleDeg,
            ),
            screenShake = max(current.screenShake, shake),
            feedback = RaceFeedback(feedbackText, tone, 0.9f),
            particles = (current.particles + flameBurst).takeLast(90),
        )
    }

    fun activateNitro(current: RaceSnapshot): RaceSnapshot {
        if (current.phase != RacePhase.RACING) return current
        if (current.player.nitroUsed) return current

        soundEngine.playNitro()
        val p = current.player
        val nitroSparks = buildList {
            for (i in 0..11) {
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

        return current.copy(
            player = p.copy(
                nitroUsed = true,
                nitroActiveTimer = 2.15f,
                exhaustFlameTimer = 0.5f,
                wheelieAngleDeg = max(p.wheelieAngleDeg, 9f),
            ),
            screenShake = 0.85f,
            feedback = RaceFeedback("NITRO ON! NGEBUT!", FeedbackTone.NITRO, 1.2f),
            particles = (current.particles + nitroSparks).takeLast(110),
        )
    }

    fun tick(current: RaceSnapshot, rawDt: Float): RaceSnapshot {
        val dt = rawDt.coerceIn(0f, 0.05f)
        if (dt <= 0f) return current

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

        // Update particles
        val particles = current.particles.mapNotNull { pt ->
            val life = pt.life + dt
            if (life >= pt.maxLife) null
            else pt.copy(
                x = pt.x + pt.vx * dt * 0.06f,
                y = pt.y + pt.vy * dt,
                life = life,
                size = if (pt.type == ParticleType.SMOKE) pt.size + dt * 16f else pt.size * (1f - dt * 1.4f),
            )
        }.toMutableList()

        // Countdown progression
        if (isCountdownPhase(current.phase)) {
            nextCountdown += dt
            val next = when {
                current.phase == RacePhase.COUNTDOWN_RED && nextCountdown >= 0.85f -> {
                    soundEngine.playCountdownBeep()
                    RacePhase.COUNTDOWN_YELLOW_1
                }
                current.phase == RacePhase.COUNTDOWN_YELLOW_1 && nextCountdown >= 1.70f -> {
                    soundEngine.playCountdownBeep()
                    RacePhase.COUNTDOWN_YELLOW_2
                }
                current.phase == RacePhase.COUNTDOWN_YELLOW_2 && nextCountdown >= 2.55f -> {
                    soundEngine.playGreenGo()
                    screenShake = max(screenShake, 0.35f)
                    feedback = RaceFeedback("GO! GAS POL!", FeedbackTone.GOOD, 0.9f)
                    RacePhase.RACING
                }
                else -> current.phase
            }
            nextPhase = next

            // Idle subtle smoke puffs while staging
            smokeSpawnAccum += dt
            if (smokeSpawnAccum >= 0.16f) {
                smokeSpawnAccum = 0f
                particles.add(smokeParticle(current.player.distanceM, isPlayer = true, intense = false))
                particles.add(smokeParticle(current.opponent.distanceM, isPlayer = false, intense = false))
            }

            return current.copy(
                phase = nextPhase,
                countdownTimer = nextCountdown,
                screenShake = screenShake,
                feedback = feedback,
                particles = particles.takeLast(110),
                player = current.player.copy(
                    rpmNormalized = 0.15f + (kotlin.math.sin(nextCountdown * 18.0).toFloat() * 0.025f),
                ),
                opponent = current.opponent.copy(
                    rpmNormalized = 0.16f + (kotlin.math.cos(nextCountdown * 15.0).toFloat() * 0.025f),
                ),
            )
        }

        if (current.phase == RacePhase.INTRO || current.phase == RacePhase.FALSE_START || current.phase == RacePhase.FINISHED) {
            // Subtle idle smoke
            smokeSpawnAccum += dt
            if (smokeSpawnAccum >= 0.28f) {
                smokeSpawnAccum = 0f
                particles.add(smokeParticle(current.player.distanceM, isPlayer = true, intense = false))
                if (current.phase == RacePhase.INTRO) {
                    particles.add(smokeParticle(current.opponent.distanceM, isPlayer = false, intense = false))
                }
            }
            val settledPlayer = current.player.copy(
                wheelieAngleDeg = max(0f, current.player.wheelieAngleDeg - dt * 28f),
                exhaustFlameTimer = max(0f, current.player.exhaustFlameTimer - dt),
            )
            return current.copy(
                player = settledPlayer,
                screenShake = screenShake,
                feedback = feedback,
                particles = particles.takeLast(100),
            )
        }

        // RACING simulation
        nextRaceTime += dt

        val (updatedPlayer, playerFeedback) = stepPlayer(current, dt)
        if (playerFeedback != null && (feedback == null || playerFeedback.tone != FeedbackTone.WARN || feedback.tone != FeedbackTone.GOOD)) {
            feedback = playerFeedback
        }

        val updatedOpponent = stepOpponent(current.opponent, current.opponentSetup, dt, nextRaceTime)

        // Check finish times
        val playerWithFinish = if (updatedPlayer.finishTimeSec == null && updatedPlayer.distanceM >= RACE_DISTANCE_METERS) {
            updatedPlayer.copy(finishTimeSec = nextRaceTime)
        } else updatedPlayer

        val opponentWithFinish = if (updatedOpponent.finishTimeSec == null && updatedOpponent.distanceM >= RACE_DISTANCE_METERS) {
            updatedOpponent.copy(finishTimeSec = nextRaceTime)
        } else updatedOpponent

        // Spawn exhaust smoke & nitro flames
        smokeSpawnAccum += dt
        val smokeRate = if (playerWithFinish.nitroActiveTimer > 0f) 0.03f else if (gasHeld) 0.07f else 0.16f
        if (smokeSpawnAccum >= smokeRate) {
            smokeSpawnAccum = 0f
            if (playerWithFinish.nitroActiveTimer > 0f) {
                particles.add(
                    RaceParticle(
                        x = playerWithFinish.distanceM - 0.85f,
                        y = 21f + Random.nextFloat() * 5f,
                        vx = -15f - Random.nextFloat() * 14f,
                        vy = (Random.nextFloat() - 0.5f) * 18f,
                        size = 7f + Random.nextFloat() * 6f,
                        life = 0f,
                        maxLife = 0.24f,
                        type = ParticleType.NITRO_FLAME,
                        isPlayer = true,
                    )
                )
            } else {
                particles.add(smokeParticle(playerWithFinish.distanceM, isPlayer = true, intense = gasHeld))
            }
        }

        opponentSmokeAccum += dt
        if (opponentSmokeAccum >= 0.09f) {
            opponentSmokeAccum = 0f
            particles.add(smokeParticle(opponentWithFinish.distanceM, isPlayer = false, intense = true))
        }

        // Slight continuous camera shake while nitro active
        if (playerWithFinish.nitroActiveTimer > 0f) {
            screenShake = max(screenShake, 0.24f)
        }

        // Smooth camera follows player slightly ahead
        val targetCam = if (playerWithFinish.finishTimeSec != null) {
            min(playerWithFinish.distanceM, RACE_DISTANCE_METERS + 12f)
        } else {
            playerWithFinish.distanceM
        }
        val camDist = current.cameraDistanceM + (targetCam - current.cameraDistanceM) * min(1f, dt * 8f)

        var result = current.result
        if (!pendingFinishHandled && playerWithFinish.finishTimeSec != null) {
            // Wait up to instant calculate remaining opponent time if they haven't crossed yet
            val pTime = playerWithFinish.finishTimeSec
            val oTime = opponentWithFinish.finishTimeSec ?: estimateRemainingTime(opponentWithFinish, nextRaceTime)
            val won = pTime <= oTime
            val diff = pTime - oTime
            val coins = if (won) current.opponentSetup.rewardCoinsWin else current.opponentSetup.rewardCoinsLose
            val isNewBest = currentBestTimeSec == null || pTime < (currentBestTimeSec ?: Float.MAX_VALUE)

            result = RaceResult(
                won = won,
                falseStart = false,
                playerTimeSec = pTime,
                opponentTimeSec = oTime,
                timeDiffSec = diff,
                maxSpeedKmh = playerWithFinish.maxSpeedKmh,
                coinsEarned = coins,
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
            particles = particles.takeLast(115),
            result = result,
        )
    }

    private fun stepPlayer(snapshot: RaceSnapshot, dt: Float): Pair<RacerState, RaceFeedback?> {
        val p = snapshot.player
        val bike = snapshot.playerBike
        val stats = snapshot.playerStats
        var feedback: RaceFeedback? = null

        val topSpeedMs = (stats.topSpeedKmh / 3.6f) * (if (p.nitroActiveTimer > 0f) 1.24f else 1.0f)
        val baseAccelMs2 = 4.6f + stats.accelRating * 3.1f + stats.gripBonus * 3.2f

        var rpm = p.rpmNormalized
        var wheelie = p.wheelieAngleDeg
        var overRev = p.overRevTimer

        val nitroMult = if (p.nitroActiveTimer > 0f) 1.55f else 1.0f
        val boostMult = if (p.boostTimer > 0f) 1.26f else 1.0f
        val launchMult = (1f + p.launchQualityBonus).coerceIn(0.85f, 1.30f)

        val accel = if (gasHeld) {
            if (!bike.transmission.isManual) {
                // Matic: smooth CVT acceleration, green zone RPM launch boost, over-rev causes wheelie!
                val targetRpm = if (p.speedMs < 9f) {
                    0.70f + (stats.accelRating * 0.065f)
                } else {
                    0.74f + (p.speedMs / topSpeedMs) * 0.24f
                }
                rpm += (targetRpm.coerceAtMost(0.99f) - rpm) * min(1f, dt * 4.5f)

                val wheeliePenalty = if (wheelie > 11f) 0.82f else 1.0f
                val cvtSpeedRatio = (1f - (p.speedMs / (topSpeedMs * 1.08f))).coerceIn(0.08f, 1.0f)

                val overRevLaunch = p.distanceM < 28f && rpm > snapshot.greenZoneHigh
                if (overRevLaunch) {
                    if (wheelie < 10f && feedback == null && p.distanceM > 3f) {
                        feedback = RaceFeedback("WHEELIE! RPM KEBABLASAN", FeedbackTone.WARN, 0.7f)
                    }
                    wheelie = min(19f, wheelie + dt * 26f)
                } else {
                    wheelie = max(0f, wheelie - dt * (if (p.nitroActiveTimer > 0f) 4f else 14f))
                }
                baseAccelMs2 * (0.48f + 0.56f * cvtSpeedRatio) * nitroMult * boostMult * launchMult * wheeliePenalty
            } else {
                // Manual: 5-speed gearbox; green zone shifting boosts; staying in redline bogs!
                val gearRatio = when (p.gear) {
                    1 -> 1.38f
                    2 -> 1.15f
                    3 -> 0.96f
                    4 -> 0.81f
                    else -> 0.69f
                }
                val gearCapMs = topSpeedMs * when (p.gear) {
                    1 -> 0.29f
                    2 -> 0.48f
                    3 -> 0.67f
                    4 -> 0.85f
                    else -> 1.02f
                }

                val rpmGainRate = (0.62f + stats.accelRating * 0.09f) * gearRatio * (if (p.nitroActiveTimer > 0f) 1.25f else 1f)
                rpm = min(1.0f, rpm + rpmGainRate * dt)

                val isOverRevving = rpm > 0.94f && p.gear < 5
                val overRevPenalty = if (isOverRevving) {
                    overRev += dt
                    if (overRev > 0.25f && feedback == null) {
                        feedback = RaceFeedback("MESIN MERAUNG! OPER GIGI!", FeedbackTone.BAD, 0.45f)
                    }
                    0.26f
                } else {
                    overRev = max(0f, overRev - dt * 2f)
                    1.0f
                }

                val speedFactor = if (p.speedMs > gearCapMs && p.gear < 5) 0.12f else (1f - (p.speedMs / (topSpeedMs * 1.12f))).coerceIn(0.10f, 1.0f)
                wheelie = max(0f, wheelie - dt * 16f)
                baseAccelMs2 * gearRatio * (0.50f + 0.55f * speedFactor) * nitroMult * boostMult * launchMult * overRevPenalty
            }
        } else {
            // Engine braking / coasting
            rpm = max(0.14f, rpm - dt * 1.4f)
            wheelie = max(0f, wheelie - dt * 26f)
            -max(1.8f, p.speedMs * 0.22f)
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
            launchQualityBonus = if (newDist > 42f) p.launchQualityBonus * 0.96f else p.launchQualityBonus,
        ) to feedback
    }

    private fun stepOpponent(
        o: RacerState,
        setup: OpponentSetup,
        dt: Float,
        raceTime: Float,
    ): RacerState {
        // AI has subtle realistic launch delay
        if (raceTime < 0.14f) return o

        val topSpeedMs = (setup.stats.topSpeedKmh / 3.6f) * setup.skillMultiplier
        val baseAccel = (4.5f + setup.stats.accelRating * 2.95f) * setup.skillMultiplier
        val ratio = (1f - (o.speedMs / (topSpeedMs * 1.06f))).coerceIn(0.10f, 1.0f)

        // Small realistic manual shift dip for manual opponent bikes
        val isShifting = setup.bike.transmission.isManual &&
            ((raceTime in 1.6..1.72) || (raceTime in 3.2..3.32) || (raceTime in 4.9..5.02))

        val accel = if (isShifting) baseAccel * 0.35f else baseAccel * (0.48f + 0.56f * ratio)
        val newSpeed = (o.speedMs + accel * dt).coerceIn(0f, topSpeedMs)
        val newDist = o.distanceM + ((o.speedMs + newSpeed) * 0.5f) * dt
        val newWheelAngle = o.wheelAngleRad + (newSpeed * dt / 0.28f)

        return o.copy(
            distanceM = newDist,
            speedMs = newSpeed,
            rpmNormalized = (0.45f + (newSpeed / topSpeedMs) * 0.45f).coerceIn(0.2f, 0.95f),
            wheelAngleRad = newWheelAngle,
            exhaustFlameTimer = if (isShifting) 0.2f else max(0f, o.exhaustFlameTimer - dt),
            maxSpeedKmh = max(o.maxSpeedKmh, newSpeed * 3.6f),
        )
    }

    private fun estimateRemainingTime(o: RacerState, currentTime: Float): Float {
        val rem = (RACE_DISTANCE_METERS - o.distanceM).coerceAtLeast(0.2f)
        val projSpeed = max(o.speedMs, 16f)
        return currentTime + (rem / projSpeed)
    }

    private fun isCountdownPhase(phase: RacePhase): Boolean =
        phase == RacePhase.COUNTDOWN_RED ||
            phase == RacePhase.COUNTDOWN_YELLOW_1 ||
            phase == RacePhase.COUNTDOWN_YELLOW_2

    private fun smokeParticle(worldX: Float, isPlayer: Boolean, intense: Boolean): RaceParticle {
        return RaceParticle(
            x = worldX - 0.78f,
            y = 18f + Random.nextFloat() * 5f,
            vx = if (intense) -6f - Random.nextFloat() * 8f else -2f - Random.nextFloat() * 3f,
            vy = -12f - Random.nextFloat() * 14f,
            size = if (intense) 5f + Random.nextFloat() * 5f else 3.5f + Random.nextFloat() * 3f,
            life = 0f,
            maxLife = 0.42f + Random.nextFloat() * 0.25f,
            type = ParticleType.SMOKE,
            isPlayer = isPlayer,
        )
    }

    private data class ShiftOutcome(
        val boost: Float,
        val speedDelta: Float,
        val shake: Float,
        val text: String,
        val tone: FeedbackTone,
    )
}
