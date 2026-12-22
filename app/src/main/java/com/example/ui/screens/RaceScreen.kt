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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.FeedbackTone
import com.example.game.RACE_DISTANCE_METERS
import com.example.game.RacePhase
import com.example.game.RaceSnapshot
import com.example.ui.canvas.drawRaceWorld
import com.example.ui.formatCoins
import com.example.ui.theme.CoinGold
import com.example.ui.theme.NightBg
import com.example.ui.theme.NightBorder
import com.example.ui.theme.NightSurface
import com.example.ui.theme.NitroBlue
import com.example.ui.theme.NitroCyan
import com.example.ui.theme.RedlineCrimson
import com.example.ui.theme.SodiumAmber
import com.example.ui.theme.TachGreen
import com.example.ui.theme.TextSecondary

@Composable
fun RaceScreen(
    snapshot: RaceSnapshot,
    muted: Boolean,
    onStepFrame: (Float) -> Unit,
    onBeginCountdown: () -> Unit,
    onGasHeldChanged: (Boolean) -> Unit,
    onShiftGear: () -> Unit,
    onActivateNitro: () -> Unit,
    onRaceAgain: () -> Unit,
    onBackToGarage: () -> Unit,
    onToggleMute: () -> Unit,
) {
    BackHandler { onBackToGarage() }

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

    Box(modifier = Modifier.fillMaxSize()) {
        // Full-bleed live Canvas drag race world!
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRaceWorld(snapshot)
        }

        // Overlay HUD with safe area insets
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            // TOP HUD: Back | 201m Distance Bar | Timer | Mute
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    color = Color(0xB8090D16),
                    shape = CircleShape,
                ) {
                    IconButton(
                        onClick = onBackToGarage,
                        modifier = Modifier.testTag("race_back_button"),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = Color.White,
                        )
                    }
                }

                // 201m Progress Strip
                DistanceProgressBar(
                    playerDist = snapshot.player.distanceM,
                    oppDist = snapshot.opponent.distanceM,
                    playerLabel = snapshot.playerBike.shortName,
                    oppLabel = snapshot.opponentSetup.bike.shortName,
                    modifier = Modifier.weight(1f),
                )

                // Live Timer
                Surface(
                    color = Color(0xCC090D16),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.border(1.dp, NightBorder, RoundedCornerShape(10.dp)),
                ) {
                    Text(
                        text = "${"%.3f".format(snapshot.raceTimeSec)} dtk",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black,
                        fontSize = 14.sp,
                        color = SodiumAmber,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                    )
                }

                Surface(
                    color = Color(0xB8090D16),
                    shape = CircleShape,
                ) {
                    IconButton(onClick = onToggleMute, modifier = Modifier.testTag("race_mute_button")) {
                        Icon(
                            imageVector = if (muted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = stringResource(R.string.cd_mute_toggle),
                            tint = if (muted) TextSecondary else SodiumAmber,
                        )
                    }
                }
            }

            // High-visibility drag light strip during countdown
            val isCountdown = snapshot.phase == RacePhase.COUNTDOWN_RED ||
                snapshot.phase == RacePhase.COUNTDOWN_YELLOW_1 ||
                snapshot.phase == RacePhase.COUNTDOWN_YELLOW_2
            if (isCountdown) {
                Surface(
                    color = Color(0xDD090D16),
                    shape = RoundedCornerShape(99.dp),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 56.dp)
                        .border(1.dp, NightBorder, RoundedCornerShape(99.dp)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val redOn = snapshot.phase == RacePhase.COUNTDOWN_RED
                        val y1On = snapshot.phase == RacePhase.COUNTDOWN_YELLOW_1
                        val y2On = snapshot.phase == RacePhase.COUNTDOWN_YELLOW_2
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(if (redOn) RedlineCrimson else RedlineCrimson.copy(alpha = 0.2f)),
                        )
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(if (y1On) SodiumAmber else SodiumAmber.copy(alpha = 0.2f)),
                        )
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(if (y2On) SodiumAmber else SodiumAmber.copy(alpha = 0.2f)),
                        )
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(TachGreen.copy(alpha = 0.2f)),
                        )
                        Text(
                            text = if (redOn) "TAHAN!" else "SIAP...",
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp,
                            color = if (redOn) RedlineCrimson else SodiumAmber,
                        )
                    }
                }
            }

            // Center Floating Feedback Pill (Launch, Shift Boost, Wheelie, Over-rev)
            AnimatedVisibility(
                visible = snapshot.feedback != null &&
                    !isCountdown &&
                    snapshot.phase != RacePhase.INTRO &&
                    snapshot.phase != RacePhase.FINISHED &&
                    snapshot.phase != RacePhase.FALSE_START,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 56.dp),
            ) {
                snapshot.feedback?.let { fb ->
                    val bg = when (fb.tone) {
                        FeedbackTone.GOOD -> Color(0xDD00331A)
                        FeedbackTone.WARN -> Color(0xDD3D2800)
                        FeedbackTone.BAD -> Color(0xDD440916)
                        FeedbackTone.NITRO -> Color(0xDD002D3D)
                    }
                    val borderC = when (fb.tone) {
                        FeedbackTone.GOOD -> TachGreen
                        FeedbackTone.WARN -> SodiumAmber
                        FeedbackTone.BAD -> RedlineCrimson
                        FeedbackTone.NITRO -> NitroCyan
                    }
                    Surface(
                        color = bg,
                        shape = RoundedCornerShape(99.dp),
                        modifier = Modifier.border(1.5.dp, borderC, RoundedCornerShape(99.dp)),
                    ) {
                        Text(
                            text = fb.text,
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            fontSize = 14.sp,
                            letterSpacing = 0.6.sp,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 7.dp),
                        )
                    }
                }
            }

            // BOTTOM HUD: Speedometer + RPM Bar (Left) | Big Touch Controls (Right)
            if (snapshot.phase != RacePhase.FINISHED && snapshot.phase != RacePhase.FALSE_START) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    // Left Cluster: Speedometer + RPM with clear Green Zone + Gear
                    Surface(
                        color = Color(0xD4090D16),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .width(268.dp)
                            .border(1.dp, NightBorder, RoundedCornerShape(16.dp)),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom,
                            ) {
                                Row(verticalAlignment = Alignment.Bottom) {
                                    Text(
                                        text = "${snapshot.player.speedKmh.toInt()}",
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 28.sp,
                                        color = if (snapshot.player.nitroActiveTimer > 0f) NitroCyan else Color.White,
                                        lineHeight = 28.sp,
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "km/j",
                                        fontSize = 11.sp,
                                        color = TextSecondary,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(bottom = 3.dp),
                                    )
                                }

                                Surface(
                                    color = if (snapshot.playerBike.transmission.isManual) Color(0x33FF3355) else Color(0x3300E5FF),
                                    shape = RoundedCornerShape(8.dp),
                                ) {
                                    Text(
                                        text = if (snapshot.playerBike.transmission.isManual) "GIGI ${snapshot.player.gear}" else "MATIC CVT",
                                        fontSize = 12.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Black,
                                        color = if (snapshot.playerBike.transmission.isManual) Color(0xFFFF8AA0) else NitroCyan,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }

                            RpmBar(
                                rpm = snapshot.player.rpmNormalized,
                                greenLow = snapshot.greenZoneLow,
                                greenHigh = snapshot.greenZoneHigh,
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = if (snapshot.playerBike.transmission.isManual) "Oper di zona hijau!" else "Jaga RPM hijau saat GO!",
                                    fontSize = 10.sp,
                                    color = TachGreen,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = "${snapshot.player.distanceM.toInt().coerceAtMost(201)}/201m",
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = TextSecondary,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }

                    // Right Cluster: Big Touch Controls (NITRO, OPER GIGI for manual, GAS!)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        // NITRO button (one-time per race)
                        val nitroReady = !snapshot.player.nitroUsed && snapshot.phase == RacePhase.RACING
                        val nitroActive = snapshot.player.nitroActiveTimer > 0f
                        Surface(
                            color = when {
                                nitroActive -> NitroCyan
                                nitroReady -> Color(0xEE003D52)
                                else -> Color(0x99121826)
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .size(width = 82.dp, height = 74.dp)
                                .border(
                                    width = 2.dp,
                                    color = if (nitroReady || nitroActive) NitroCyan else NightBorder,
                                    shape = RoundedCornerShape(16.dp),
                                )
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(enabled = nitroReady) { onActivateNitro() }
                                .testTag("nitro_button"),
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    Icons.Default.Bolt,
                                    contentDescription = stringResource(R.string.btn_nitro),
                                    tint = when {
                                        nitroActive -> Color(0xFF001C26)
                                        nitroReady -> NitroCyan
                                        else -> TextSecondary.copy(alpha = 0.4f)
                                    },
                                    modifier = Modifier.size(26.dp),
                                )
                                Text(
                                    text = if (snapshot.player.nitroUsed && !nitroActive) "HABIS" else stringResource(R.string.btn_nitro),
                                    fontWeight = FontWeight.Black,
                                    fontSize = 11.sp,
                                    color = when {
                                        nitroActive -> Color(0xFF001C26)
                                        nitroReady -> Color.White
                                        else -> TextSecondary.copy(alpha = 0.4f)
                                    },
                                )
                            }
                        }

                        // OPER GIGI button (Manual bikes only)
                        if (snapshot.playerBike.transmission.isManual) {
                            val inGreen = snapshot.player.rpmNormalized in snapshot.greenZoneLow..snapshot.greenZoneHigh
                            val canShift = snapshot.phase == RacePhase.RACING && snapshot.player.gear < 5
                            Surface(
                                color = when {
                                    inGreen && canShift -> TachGreen
                                    canShift -> Color(0xEE1E293B)
                                    else -> Color(0x99121826)
                                },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .size(width = 98.dp, height = 74.dp)
                                    .border(
                                        width = 2.dp,
                                        color = if (inGreen && canShift) Color.White else if (canShift) SodiumAmber else NightBorder,
                                        shape = RoundedCornerShape(16.dp),
                                    )
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable(enabled = canShift) { onShiftGear() }
                                    .testTag("shift_gear_button"),
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    Text(
                                        text = stringResource(R.string.btn_shift),
                                        fontWeight = FontWeight.Black,
                                        fontSize = 13.sp,
                                        color = if (inGreen && canShift) Color(0xFF002111) else Color.White,
                                        textAlign = TextAlign.Center,
                                    )
                                    Text(
                                        text = "${snapshot.player.gear} -> ${(snapshot.player.gear + 1).coerceAtMost(5)}",
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = if (inGreen && canShift) Color(0xFF002111) else TextSecondary,
                                    )
                                }
                            }
                        }

                        // Big HOLD GAS pedal! Uses pointerInput for simultaneous multi-touch!
                        val gasActive = snapshot.isGasHeld
                        val gasEnabled = snapshot.phase != RacePhase.INTRO
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(width = 128.dp, height = 84.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    if (gasActive) {
                                        Brush.verticalGradient(listOf(TachGreen, Color(0xFF00A854)))
                                    } else {
                                        Brush.verticalGradient(listOf(SodiumAmber, Color(0xFFD97706)))
                                    }
                                )
                                .border(
                                    width = if (gasActive) 3.dp else 2.dp,
                                    color = if (gasActive) Color.White else CoinGold,
                                    shape = RoundedCornerShape(18.dp),
                                )
                                .pointerInput(gasEnabled) {
                                    if (!gasEnabled) return@pointerInput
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
                                Icon(
                                    Icons.Default.Speed,
                                    contentDescription = stringResource(R.string.btn_gas),
                                    tint = Color(0xFF141000),
                                    modifier = Modifier.size(26.dp),
                                )
                                Text(
                                    text = stringResource(R.string.btn_gas),
                                    fontWeight = FontWeight.Black,
                                    fontSize = 20.sp,
                                    color = Color(0xFF141000),
                                    letterSpacing = 1.sp,
                                )
                            }
                        }
                    }
                }
            }

            // PRE-RACE OPPONENT BANNER ("Lawan: Vario LED Old, Bore Up 58")
            if (snapshot.phase == RacePhase.INTRO) {
                Surface(
                    color = Color(0xEB0B101D),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .border(1.5.dp, SodiumAmber.copy(alpha = 0.8f), RoundedCornerShape(20.dp)),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "BALAP 201 METER",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = SodiumAmber,
                            letterSpacing = 1.4.sp,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Lawan: ${snapshot.opponentSetup.labelText}",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = snapshot.opponentSetup.bike.transmission.label,
                                fontSize = 12.sp,
                                color = NitroCyan,
                                fontWeight = FontWeight.Bold,
                            )
                            Text("•", color = TextSecondary)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.MonetizationOn, contentDescription = null, tint = CoinGold, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = "Menang: +${formatCoins(snapshot.opponentSetup.rewardCoinsWin)}",
                                    fontSize = 12.sp,
                                    color = CoinGold,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = onBeginCountdown,
                            modifier = Modifier
                                .height(48.dp)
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
                                text = "MULAI BALAP!",
                                fontWeight = FontWeight.Black,
                                fontSize = 15.sp,
                                modifier = Modifier.padding(horizontal = 8.dp),
                            )
                        }
                    }
                }
            }

            // RESULT OVERLAY (WIN / LOSE / FALSE START)
            val result = snapshot.result
            if (result != null && (snapshot.phase == RacePhase.FINISHED || snapshot.phase == RacePhase.FALSE_START)) {
                val accentColor = when {
                    result.falseStart -> RedlineCrimson
                    result.won -> TachGreen
                    else -> RedlineCrimson
                }
                Surface(
                    color = Color(0xF00B101D),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .width(420.dp)
                        .border(2.dp, accentColor, RoundedCornerShape(22.dp)),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 16.dp),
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

                        if (result.isNewBestTime && !result.falseStart) {
                            Surface(
                                color = Color(0x33FFD54F),
                                shape = RoundedCornerShape(99.dp),
                                modifier = Modifier.padding(top = 4.dp),
                            ) {
                                Text(
                                    text = "REKOR BARU 201m!",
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
                                text = stringResource(R.string.label_false_start_desc),
                                color = Color.White.copy(alpha = 0.9f),
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center,
                            )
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
                                    "$diffSign${"%.3f".format(kotlin.math.abs(result.timeDiffSec))} dtk",
                                    if (result.won) TachGreen else RedlineCrimson,
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                            ) {
                                ResultStat("Top Speed", "${result.maxSpeedKmh.toInt()} km/j", NitroCyan)
                                ResultStat("Hadiah Koin", "+${formatCoins(result.coinsEarned)}", CoinGold)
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

@Composable
private fun DistanceProgressBar(
    playerDist: Float,
    oppDist: Float,
    playerLabel: String,
    oppLabel: String,
    modifier: Modifier = Modifier,
) {
    val pProg = (playerDist / RACE_DISTANCE_METERS).coerceIn(0f, 1f)
    val oProg = (oppDist / RACE_DISTANCE_METERS).coerceIn(0f, 1f)

    Surface(
        color = Color(0xCC090D16),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.border(1.dp, NightBorder, RoundedCornerShape(12.dp)),
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("0m", fontSize = 9.sp, fontFamily = FontFamily.Monospace, color = TextSecondary)
                Text(
                    text = "$playerLabel vs $oppLabel",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )
                Text("201m", fontSize = 9.sp, fontFamily = FontFamily.Monospace, color = SodiumAmber, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(3.dp))
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp),
            ) {
                val trackH = 4.dp.toPx()
                val cy = size.height * 0.5f
                // Base track
                drawRect(
                    color = NightBg,
                    topLeft = Offset(0f, cy - trackH * 0.5f),
                    size = Size(size.width, trackH),
                )
                // Opponent marker (rose dot)
                drawCircle(
                    color = RedlineCrimson,
                    radius = 5.dp.toPx(),
                    center = Offset(size.width * oProg, cy - 2.dp.toPx()),
                )
                // Player marker (cyan/amber dot)
                drawCircle(
                    color = TachGreen,
                    radius = 5.5.dp.toPx(),
                    center = Offset(size.width * pProg, cy + 2.dp.toPx()),
                )
            }
        }
    }
}

@Composable
private fun RpmBar(
    rpm: Float,
    greenLow: Float,
    greenHigh: Float,
) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(14.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF0A0D16)),
    ) {
        val w = size.width
        val h = size.height

        // Zone background indicators
        drawRect(
            color = Color(0x3300E676),
            topLeft = Offset(w * greenLow, 0f),
            size = Size(w * (greenHigh - greenLow), h),
        )
        drawRect(
            color = Color(0x33FF3355),
            topLeft = Offset(w * greenHigh, 0f),
            size = Size(w * (1f - greenHigh), h),
        )

        // Active filled RPM bar
        val fillColor = when {
            rpm >= greenHigh -> RedlineCrimson
            rpm >= greenLow -> TachGreen
            else -> SodiumAmber
        }
        drawRect(
            color = fillColor,
            topLeft = Offset(0f, 2f),
            size = Size(w * rpm.coerceIn(0f, 1f), h - 4f),
        )

        // Sharp green zone boundary ticks
        drawLine(TachGreen, Offset(w * greenLow, 0f), Offset(w * greenLow, h), strokeWidth = 2.5f)
        drawLine(RedlineCrimson, Offset(w * greenHigh, 0f), Offset(w * greenHigh, h), strokeWidth = 2.5f)
    }
}
