package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.RaceDistance
import com.example.data.TransmissionType
import com.example.game.FeedbackTone
import com.example.game.RacePhase
import com.example.game.RaceSnapshot
import com.example.ui.canvas.drawRaceWorld
import com.example.ui.formatCoins
import com.example.ui.theme.CoinGold
import com.example.ui.theme.NightBorder
import com.example.ui.theme.NitroCyan
import com.example.ui.theme.RedlineCrimson
import com.example.ui.theme.SodiumAmber
import com.example.ui.theme.TachGreen
import com.example.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun RaceScreen(
    snapshot: RaceSnapshot,
    playerCoins: Int,
    muted: Boolean,
    bestTimeForDistance: Float?,
    onScreenActiveChanged: (Boolean) -> Unit,
    onStepFrame: (Float) -> Unit,
    onSelectDistance: (RaceDistance) -> Unit,
    onSelectBet: (Int) -> Unit,
    onBeginCountdown: () -> Unit,
    onGasHeldChanged: (Boolean) -> Unit,
    onGeberHeldChanged: (Boolean) -> Unit,
    onClutchHeldChanged: (Boolean) -> Unit,
    onShiftGear: () -> Unit,
    onActivateNitro: () -> Unit,
    onRaceAgain: () -> Unit,
    onBackToGarage: () -> Unit,
    onToggleMute: () -> Unit,
) {
    BackHandler { onBackToGarage() }

    // Start/stop live AudioTrack engine sound cleanly with this screen
    DisposableEffect(Unit) {
        onScreenActiveChanged(true)
        onDispose {
            onScreenActiveChanged(false)
        }
    }

    val currentOnStep by rememberUpdatedState(onStepFrame)
    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dt = (frameNanos - lastNanos) / 1_000_000_000f
                    currentOnStep(dt)
                }
                lastNanos = frameNanos
            }
        }
    }

    val isCountdown = snapshot.phase == RacePhase.COUNTDOWN_RED ||
        snapshot.phase == RacePhase.COUNTDOWN_YELLOW_1 ||
        snapshot.phase == RacePhase.COUNTDOWN_YELLOW_2
    val isRacing = snapshot.phase == RacePhase.RACING
    val isEnd = snapshot.phase == RacePhase.FINISHED || snapshot.phase == RacePhase.FALSE_START
    val isManual = snapshot.playerBike.transmission.isManual
    val hasClutch = snapshot.playerBike.transmission == TransmissionType.MANUAL_KOPLING

    Box(modifier = Modifier.fillMaxSize()) {
        // Full-bleed live night drag world
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRaceWorld(snapshot)
        }

        // Ultra-clean drag racing HUD (minimal clutter, big important info)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            // ── TOP BAR: Back | Ultra-slim distance strip | Big Timer | Mute ──
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                IconButton(
                    onClick = onBackToGarage,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0x88090D16))
                        .testTag("race_back_button"),
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = Color.White,
                    )
                }

                // Slim track line with two racer dots (NO heavy card box!)
                MinimalTrackProgress(
                    playerDist = snapshot.player.distanceM,
                    oppDist = snapshot.opponent.distanceM,
                    goalMeters = snapshot.distance.meters,
                    distanceLabel = snapshot.distance.label,
                    oppSpecLabel = snapshot.opponentSetup.specLabel,
                    modifier = Modifier.weight(1f),
                )

                // Crisp big timer directly over sky
                Text(
                    text = "%.3f".format(snapshot.raceTimeSec),
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black,
                    fontSize = 24.sp,
                    color = Color.White,
                    letterSpacing = 0.5.sp,
                    modifier = Modifier
                        .background(Color(0x88090D16), RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                )

                IconButton(
                    onClick = onToggleMute,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0x88090D16))
                        .testTag("race_mute_button"),
                ) {
                    Icon(
                        imageVector = if (muted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = stringResource(R.string.cd_mute_toggle),
                        tint = if (muted) TextSecondary else SodiumAmber,
                    )
                }
            }

            // ── COUNTDOWN DRAG TREE (floating cleanly top-center) ──
            if (isCountdown) {
                val redOn = snapshot.phase == RacePhase.COUNTDOWN_RED
                val y1On = snapshot.phase == RacePhase.COUNTDOWN_YELLOW_1
                val y2On = snapshot.phase == RacePhase.COUNTDOWN_YELLOW_2
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 56.dp)
                        .background(Color(0xCC090D16), RoundedCornerShape(99.dp))
                        .border(1.5.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(99.dp))
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DragLampDot(RedlineCrimson, redOn)
                    DragLampDot(SodiumAmber, y1On)
                    DragLampDot(SodiumAmber, y2On)
                    DragLampDot(TachGreen, false)
                    Text(
                        text = if (redOn) "GEBER!" else "SIAP...",
                        fontWeight = FontWeight.Black,
                        fontSize = 14.sp,
                        color = if (redOn) RedlineCrimson else SodiumAmber,
                    )
                }
            }

            // ── SINGLE CLEAN FEEDBACK PILL ──
            AnimatedVisibility(
                visible = snapshot.feedback != null && !isCountdown && !isEnd && snapshot.phase != RacePhase.INTRO,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 58.dp),
            ) {
                snapshot.feedback?.let { fb ->
                    val fg = when (fb.tone) {
                        FeedbackTone.GOOD -> TachGreen
                        FeedbackTone.WARN -> SodiumAmber
                        FeedbackTone.BAD -> RedlineCrimson
                        FeedbackTone.NITRO -> NitroCyan
                    }
                    Text(
                        text = fb.text,
                        color = fg,
                        fontWeight = FontWeight.Black,
                        fontSize = 16.sp,
                        letterSpacing = 0.6.sp,
                        modifier = Modifier
                            .background(Color(0xCC090D16), RoundedCornerShape(99.dp))
                            .border(1.5.dp, fg, RoundedCornerShape(99.dp))
                            .padding(horizontal = 18.dp, vertical = 6.dp),
                    )
                }
            }

            // ── BOTTOM HUD: Big Arc RPM Gauge + Speed + Gear (Left) | Clean Ergonomic Controls (Right) ──
            if (!isEnd && snapshot.phase != RacePhase.INTRO) {
                // Bottom-Left: Minimalist Real Drag Racing Gauge Cluster
                Row(
                    modifier = Modifier.align(Alignment.BottomStart),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ArcTachometer(
                        rpm = snapshot.player.rpmNormalized,
                        rpmValue = snapshot.currentRpmValue,
                        rpmLimit = snapshot.playerStats.rpmLimit,
                        greenLow = snapshot.greenZoneLow,
                        greenHigh = snapshot.greenZoneHigh,
                        gearText = if (isManual) "${snapshot.player.gear}" else "CVT",
                        isManual = isManual,
                        modifier = Modifier.size(118.dp),
                    )

                    Column(modifier = Modifier.padding(bottom = 8.dp)) {
                        Text(
                            text = "${snapshot.player.speedKmh.toInt()}",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black,
                            fontSize = 44.sp,
                            lineHeight = 42.sp,
                            color = if (snapshot.player.nitroActiveTimer > 0f) NitroCyan else Color.White,
                        )
                        Text(
                            text = "KM/J",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = TextSecondary,
                            letterSpacing = 1.sp,
                        )
                    }
                }

                // Bottom-Right: Thumb-friendly Race Buttons
                Column(
                    modifier = Modifier.align(Alignment.BottomEnd),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // During countdown: show hint / compact NITRO disabled; during race: bold NITRO pill
                    if (isRacing) {
                        val nitroReady = !snapshot.player.nitroUsed
                        val nitroActive = snapshot.player.nitroActiveTimer > 0f
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(
                                    when {
                                        nitroActive -> NitroCyan
                                        nitroReady -> Color(0xDD003B4F)
                                        else -> Color(0x66121826)
                                    }
                                )
                                .border(
                                    width = if (nitroReady || nitroActive) 2.dp else 1.dp,
                                    color = if (nitroReady || nitroActive) NitroCyan else Color.White.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(99.dp),
                                )
                                .clickable(enabled = nitroReady) { onActivateNitro() }
                                .padding(horizontal = 18.dp)
                                .testTag("nitro_button"),
                        ) {
                            Icon(
                                Icons.Default.Bolt,
                                contentDescription = stringResource(R.string.btn_nitro),
                                tint = when {
                                    nitroActive -> Color(0xFF001C26)
                                    nitroReady -> NitroCyan
                                    else -> TextSecondary.copy(alpha = 0.4f)
                                },
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (snapshot.player.nitroUsed && !nitroActive) "NITRO HABIS" else "NITRO",
                                fontWeight = FontWeight.Black,
                                fontSize = 13.sp,
                                color = when {
                                    nitroActive -> Color(0xFF001C26)
                                    nitroReady -> Color.White
                                    else -> TextSecondary.copy(alpha = 0.4f)
                                },
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        if (isCountdown) {
                            // BIG GEBER BUTTON (hold or tap to keep RPM in GREEN before GO!)
                            val geberActive = snapshot.isGeberHeld
                            val inGreen = snapshot.player.rpmNormalized in snapshot.greenZoneLow..snapshot.greenZoneHigh
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(width = 132.dp, height = 84.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(
                                        when {
                                            inGreen -> Brush.verticalGradient(listOf(TachGreen, Color(0xFF00A854)))
                                            geberActive -> Brush.verticalGradient(listOf(SodiumAmber, Color(0xFFD97706)))
                                            else -> Brush.verticalGradient(listOf(Color(0xFF28344E), Color(0xFF171E2E)))
                                        }
                                    )
                                    .border(
                                        width = if (inGreen || geberActive) 3.dp else 2.dp,
                                        color = if (inGreen) Color.White else SodiumAmber,
                                        shape = RoundedCornerShape(20.dp),
                                    )
                                    .pointerInput(Unit) {
                                        awaitEachGesture {
                                            awaitFirstDown(requireUnconsumed = false)
                                            onGeberHeldChanged(true)
                                            waitForUpOrCancellation()
                                            onGeberHeldChanged(false)
                                        }
                                    }
                                    .testTag("geber_button"),
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "GEBER",
                                        fontWeight = FontWeight.Black,
                                        fontSize = 20.sp,
                                        color = if (inGreen || geberActive) Color(0xFF0D1400) else Color.White,
                                        letterSpacing = 1.sp,
                                    )
                                    Text(
                                        text = if (inGreen) "PAS HIJAU!" else "Jaga RPM",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (inGreen || geberActive) Color(0xFF0D1400) else SodiumAmber,
                                    )
                                }
                            }
                        } else if (isRacing) {
                            // Dedicated KOPLING button for Manual Kopling bikes (e.g., MX King)
                            if (hasClutch) {
                                val clutchActive = snapshot.isClutchHeld
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(width = 86.dp, height = 78.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(if (clutchActive) NitroCyan else Color(0xCC182235))
                                        .border(
                                            width = 2.dp,
                                            color = if (clutchActive) Color.White else NitroCyan.copy(alpha = 0.7f),
                                            shape = RoundedCornerShape(18.dp),
                                        )
                                        .pointerInput(Unit) {
                                            awaitEachGesture {
                                                awaitFirstDown(requireUnconsumed = false)
                                                onClutchHeldChanged(true)
                                                waitForUpOrCancellation()
                                                onClutchHeldChanged(false)
                                            }
                                        }
                                        .testTag("clutch_button"),
                                ) {
                                    Text(
                                        text = "KOPLING",
                                        fontWeight = FontWeight.Black,
                                        fontSize = 11.sp,
                                        color = if (clutchActive) Color(0xFF001C26) else NitroCyan,
                                    )
                                }
                            }

                            // BIG OPER GIGI button for all manual bikes
                            if (isManual) {
                                val inGreen = snapshot.player.rpmNormalized in snapshot.greenZoneLow..snapshot.greenZoneHigh
                                val canShift = snapshot.player.gear < 5
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(width = 106.dp, height = 82.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(
                                            when {
                                                inGreen && canShift -> Brush.verticalGradient(listOf(TachGreen, Color(0xFF00A854)))
                                                canShift -> Brush.verticalGradient(listOf(Color(0xFF28344E), Color(0xFF171E2E)))
                                                else -> Brush.verticalGradient(listOf(Color(0x66121826), Color(0x66090D16)))
                                            }
                                        )
                                        .border(
                                            width = if (inGreen && canShift) 3.dp else 2.dp,
                                            color = if (inGreen && canShift) Color.White else if (canShift) SodiumAmber else NightBorder,
                                            shape = RoundedCornerShape(18.dp),
                                        )
                                        .clickable(enabled = canShift) { onShiftGear() }
                                        .testTag("shift_gear_button"),
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = if (canShift) "GIGI +" else "TOP",
                                            fontWeight = FontWeight.Black,
                                            fontSize = 18.sp,
                                            color = if (inGreen && canShift) Color(0xFF002111) else Color.White,
                                        )
                                        Text(
                                            text = if (canShift) "${snapshot.player.gear} → ${snapshot.player.gear + 1}" else "GIGI 5",
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            color = if (inGreen && canShift) Color(0xFF002111) else TextSecondary,
                                        )
                                    }
                                }
                            }
                        }

                        // BIG GAS PEDAL (pressing before GO = FALSE START!)
                        val gasActive = snapshot.isGasHeld
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(width = 132.dp, height = 88.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(
                                    when {
                                        gasActive -> Brush.verticalGradient(listOf(TachGreen, Color(0xFF00A854)))
                                        isCountdown -> Brush.verticalGradient(listOf(Color(0xFF471822), Color(0xFF2B0E15)))
                                        else -> Brush.verticalGradient(listOf(SodiumAmber, Color(0xFFD97706)))
                                    }
                                )
                                .border(
                                    width = if (gasActive) 3.dp else 2.dp,
                                    color = when {
                                        gasActive -> Color.White
                                        isCountdown -> RedlineCrimson
                                        else -> CoinGold
                                    },
                                    shape = RoundedCornerShape(20.dp),
                                )
                                .pointerInput(Unit) {
                                    awaitEachGesture {
                                        awaitFirstDown(requireUnconsumed = false)
                                        onGasHeldChanged(true)
                                        waitForUpOrCancellation()
                                        onGasHeldChanged(false)
                                    }
                                }
                                .testTag("gas_button"),
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "GAS",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 24.sp,
                                    color = if (isCountdown && !gasActive) Color(0xFFFF8AA0) else Color(0xFF141000),
                                    letterSpacing = 1.5.sp,
                                )
                                if (isCountdown) {
                                    Text(
                                        text = "Tunggu GO",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFFF8AA0),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // ── PRE-RACE INTRO CARD (Opponent "XX Free" + Distance + Betting) ──
            if (snapshot.phase == RacePhase.INTRO) {
                Surface(
                    color = Color(0xEC0B101D),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .width(490.dp)
                        .border(1.5.dp, SodiumAmber.copy(alpha = 0.75f), RoundedCornerShape(20.dp)),
                ) {
                    Column(
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "${snapshot.distance.mapName.uppercase()} • ${snapshot.distance.label}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = NitroCyan,
                            letterSpacing = 1.sp,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Lawan: ${snapshot.opponentSetup.labelText}",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(3.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = snapshot.opponentSetup.bike.transmission.label,
                                fontSize = 11.sp,
                                color = TextSecondary,
                                fontWeight = FontWeight.Bold,
                            )
                            Text("•", color = TextSecondary)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.MonetizationOn, contentDescription = null, tint = CoinGold, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = "+${formatCoins(snapshot.opponentSetup.rewardCoinsWin)}",
                                    fontSize = 11.sp,
                                    color = CoinGold,
                                    fontWeight = FontWeight.Black,
                                )
                            }
                            if (bestTimeForDistance != null) {
                                Text("•", color = TextSecondary)
                                Text(
                                    text = "Rekor: ${"%.3f".format(bestTimeForDistance)}s",
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = TachGreen,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }

                        Spacer(Modifier.height(8.dp))

                        // Distance selector chips
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            RaceDistance.entries.forEach { dist ->
                                val active = dist == snapshot.distance
                                Surface(
                                    color = if (active) NitroCyan else Color(0xFF151E30),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(36.dp)
                                        .border(
                                            width = 1.dp,
                                            color = if (active) NitroCyan else NightBorder,
                                            shape = RoundedCornerShape(10.dp),
                                        )
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onSelectDistance(dist) }
                                        .testTag("intro_dist_${dist.key}"),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = dist.label,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 11.sp,
                                            color = if (active) Color(0xFF001C26) else Color.White,
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(8.dp))

                        // Mode Taruhan (0, 1.000, 5.000, 10.000, SEMUA)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "MODE TARUHAN (Menang 2x)",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = SodiumAmber,
                                letterSpacing = 0.6.sp,
                            )
                            Text(
                                text = "Koin: ${formatCoins(playerCoins)}",
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = CoinGold,
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        val betOptions = listOf(
                            0 to "0",
                            1_000 to "1.000",
                            5_000 to "5.000",
                            10_000 to "10.000",
                            playerCoins.coerceAtLeast(0) to "SEMUA",
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            betOptions.forEach { (amount, label) ->
                                val isAllIn = label == "SEMUA"
                                val enabled = if (isAllIn) playerCoins > 0 else amount <= playerCoins
                                val active = if (isAllIn) {
                                    playerCoins > 0 && snapshot.betCoins == playerCoins
                                } else {
                                    snapshot.betCoins == amount
                                }
                                Surface(
                                    color = when {
                                        active -> SodiumAmber
                                        enabled -> Color(0xFF151E30)
                                        else -> Color(0xFF0E1320)
                                    },
                                    shape = RoundedCornerShape(9.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(34.dp)
                                        .border(
                                            width = 1.dp,
                                            color = when {
                                                active -> SodiumAmber
                                                enabled -> NightBorder
                                                else -> NightBorder.copy(alpha = 0.4f)
                                            },
                                            shape = RoundedCornerShape(9.dp),
                                        )
                                        .clip(RoundedCornerShape(9.dp))
                                        .clickable(enabled = enabled) { onSelectBet(amount) }
                                        .testTag("intro_bet_${label.lowercase()}"),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = label,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 11.sp,
                                            color = when {
                                                active -> Color(0xFF1A1000)
                                                enabled -> Color.White
                                                else -> TextSecondary.copy(alpha = 0.4f)
                                            },
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    color = if (snapshot.betCoins > 0) Color(0x28FFB300) else Color(0x18FFFFFF),
                                    shape = RoundedCornerShape(8.dp),
                                )
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Taruhan: ${formatCoins(snapshot.betCoins)} Koin",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                color = if (snapshot.betCoins > 0) CoinGold else TextSecondary,
                            )
                            Text(
                                text = if (snapshot.betCoins > 0) {
                                    "Total Menang: +${formatCoins(snapshot.opponentSetup.rewardCoinsWin + snapshot.betCoins * 2)}"
                                } else {
                                    snapshot.distance.hint
                                },
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (snapshot.betCoins > 0) TachGreen else TextSecondary,
                            )
                        }

                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = onBeginCountdown,
                            modifier = Modifier
                                .height(46.dp)
                                .testTag("begin_countdown_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SodiumAmber,
                                contentColor = Color(0xFF1A1000),
                            ),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "SIAP START!",
                                fontWeight = FontWeight.Black,
                                fontSize = 15.sp,
                                modifier = Modifier.padding(horizontal = 10.dp),
                            )
                        }
                    }
                }
            }

            // ── RESULT OVERLAY ──
            val result = snapshot.result
            if (result != null && isEnd) {
                val accentColor = when {
                    result.falseStart -> RedlineCrimson
                    result.won -> TachGreen
                    else -> RedlineCrimson
                }
                Surface(
                    color = Color(0xF20B101D),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .width(430.dp)
                        .border(2.dp, accentColor, RoundedCornerShape(22.dp)),
                ) {
                    Column(
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 22.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = when {
                                result.falseStart -> stringResource(R.string.label_false_start)
                                result.won -> stringResource(R.string.label_win)
                                else -> stringResource(R.string.label_lose)
                            },
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Black,
                            color = accentColor,
                            letterSpacing = 1.sp,
                        )

                        Text(
                            text = "Jarak ${result.distance.label} • vs ${snapshot.opponentSetup.labelText}",
                            fontSize = 11.sp,
                            color = TextSecondary,
                            fontWeight = FontWeight.SemiBold,
                        )

                        if (result.isNewBestTime && !result.falseStart) {
                            Surface(
                                color = Color(0x33FFD54F),
                                shape = RoundedCornerShape(99.dp),
                                modifier = Modifier.padding(top = 6.dp),
                            ) {
                                Text(
                                    text = "REKOR BARU ${result.distance.label}!",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                    color = CoinGold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        if (result.falseStart) {
                            Text(
                                text = "Pakai tombol GEBER untuk naikin RPM pas lampu merah-kuning. Jangan tekan GAS sebelum hijau!",
                                color = Color.White.copy(alpha = 0.9f),
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center,
                            )
                            if (result.betCoins > 0) {
                                Spacer(Modifier.height(8.dp))
                                ResultStat(
                                    "Taruhan Hangus",
                                    "-${formatCoins(result.betCoins)} Koin",
                                    RedlineCrimson,
                                )
                            }
                        } else {
                            val diffSign = if (result.timeDiffSec <= 0f) "-" else "+"
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                            ) {
                                ResultStat("Waktumu", "${"%.3f".format(result.playerTimeSec)} dtk", Color.White)
                                ResultStat("Lawan", "${"%.3f".format(result.opponentTimeSec)} dtk", TextSecondary)
                                ResultStat(
                                    "Selisih",
                                    "$diffSign${"%.3f".format(abs(result.timeDiffSec))} dtk",
                                    if (result.won) TachGreen else RedlineCrimson,
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                            ) {
                                ResultStat("Top Speed", "${result.maxSpeedKmh.toInt()} km/j", NitroCyan)
                                ResultStat("Hadiah Balap", "+${formatCoins(result.racePrizeCoins)}", CoinGold)
                                if (result.betCoins > 0) {
                                    if (result.won) {
                                        ResultStat(
                                            "Taruhan (2x)",
                                            "+${formatCoins(result.betPayoutDelta)}",
                                            TachGreen,
                                        )
                                    } else {
                                        ResultStat(
                                            "Taruhan Kalah",
                                            "-${formatCoins(result.betCoins)}",
                                            RedlineCrimson,
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedButton(
                                onClick = onBackToGarage,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("result_garage_button"),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.btn_back_garage),
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                            }

                            Button(
                                onClick = onRaceAgain,
                                modifier = Modifier
                                    .weight(1.2f)
                                    .height(48.dp)
                                    .testTag("result_retry_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SodiumAmber,
                                    contentColor = Color(0xFF1A1000),
                                ),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(Icons.Default.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = stringResource(R.string.btn_race_again),
                                    fontWeight = FontWeight.Black,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArcTachometer(
    rpm: Float,
    rpmValue: Int,
    rpmLimit: Int,
    greenLow: Float,
    greenHigh: Float,
    gearText: String,
    isManual: Boolean,
    modifier: Modifier = Modifier,
) {
    val startAngle = 135f
    val sweepTotal = 270f
    val clampedRpm = rpm.coerceIn(0f, 1f)
    val inGreen = clampedRpm in greenLow..greenHigh
    val inRed = clampedRpm > greenHigh

    Box(contentAlignment = Alignment.Center, modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 11.dp.toPx()
            val inset = stroke * 0.6f
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            val topLeft = Offset(inset, inset)

            // Translucent dark dial backing
            drawCircle(
                color = Color(0xCC090D16),
                radius = size.minDimension * 0.5f,
            )

            // Track background
            drawArc(
                color = Color(0x33FFFFFF),
                startAngle = startAngle,
                sweepAngle = sweepTotal,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(stroke, cap = StrokeCap.Round),
            )

            // Green sweet-spot arc
            drawArc(
                color = TachGreen.copy(alpha = 0.55f),
                startAngle = startAngle + sweepTotal * greenLow,
                sweepAngle = sweepTotal * (greenHigh - greenLow),
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(stroke, cap = StrokeCap.Butt),
            )

            // Redline arc
            drawArc(
                color = RedlineCrimson.copy(alpha = 0.65f),
                startAngle = startAngle + sweepTotal * greenHigh,
                sweepAngle = sweepTotal * (1f - greenHigh),
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(stroke, cap = StrokeCap.Round),
            )

            // Live RPM progress arc
            val activeColor = when {
                inRed -> RedlineCrimson
                inGreen -> TachGreen
                else -> SodiumAmber
            }
            drawArc(
                color = activeColor,
                startAngle = startAngle,
                sweepAngle = sweepTotal * clampedRpm,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(stroke * 0.62f, cap = StrokeCap.Round),
            )

            // Crisp needle
            val needleAngleRad = ((startAngle + sweepTotal * clampedRpm) * PI / 180.0).toFloat()
            val c = Offset(size.width * 0.5f, size.height * 0.5f)
            val r = size.minDimension * 0.36f
            drawLine(
                color = Color.White,
                start = c,
                end = Offset(c.x + cos(needleAngleRad) * r, c.y + sin(needleAngleRad) * r),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawCircle(color = activeColor, radius = 5.dp.toPx(), center = c)
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(top = 44.dp),
        ) {
            Text(
                text = gearText,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Black,
                fontSize = if (isManual) 21.sp else 13.sp,
                lineHeight = 20.sp,
                color = when {
                    inRed -> RedlineCrimson
                    inGreen -> TachGreen
                    else -> Color.White
                },
            )
            Text(
                text = "${formatCoins((rpmValue / 100) * 100)}",
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                lineHeight = 11.sp,
                color = SodiumAmber,
            )
            Text(
                text = "/${rpmLimit / 1000}k",
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 9.sp,
                color = TextSecondary,
            )
        }
    }
}

@Composable
private fun MinimalTrackProgress(
    playerDist: Float,
    oppDist: Float,
    goalMeters: Float,
    distanceLabel: String,
    oppSpecLabel: String,
    modifier: Modifier = Modifier,
) {
    val pProg = (playerDist / goalMeters).coerceIn(0f, 1f)
    val oProg = (oppDist / goalMeters).coerceIn(0f, 1f)

    Column(modifier = modifier.padding(horizontal = 4.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp),
        ) {
            val cy = size.height * 0.5f
            drawLine(
                color = Color(0x66FFFFFF),
                start = Offset(0f, cy),
                end = Offset(size.width, cy),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawLine(
                color = TachGreen,
                start = Offset(0f, cy),
                end = Offset(size.width * pProg, cy),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round,
            )
            // Opponent marker (crimson)
            drawCircle(
                color = RedlineCrimson,
                radius = 5.dp.toPx(),
                center = Offset(size.width * oProg, cy - 3.dp.toPx()),
            )
            // Player marker (bright green)
            drawCircle(
                color = TachGreen,
                radius = 5.5.dp.toPx(),
                center = Offset(size.width * pProg, cy + 2.dp.toPx()),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "${playerDist.toInt().coerceAtMost(goalMeters.toInt())}m / $distanceLabel",
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = Color.White.copy(alpha = 0.85f),
            )
            Text(
                text = "vs $oppSpecLabel",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFFF8AA0),
            )
        }
    }
}

@Composable
private fun DragLampDot(color: Color, on: Boolean) {
    Box(
        modifier = Modifier
            .size(18.dp)
            .clip(CircleShape)
            .background(if (on) color else color.copy(alpha = 0.2f))
            .border(
                width = if (on) 2.dp else 0.dp,
                color = if (on) Color.White else Color.Transparent,
                shape = CircleShape,
            ),
    )
}

@Composable
private fun ResultStat(label: String, value: String, valueColor: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, fontSize = 11.sp, color = TextSecondary)
        Text(
            text = value,
            fontSize = 14.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Black,
            color = valueColor,
        )
    }
}
