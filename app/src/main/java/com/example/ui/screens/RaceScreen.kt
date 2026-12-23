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
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocalPolice
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbCloudy
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.BikeCatalog
import com.example.data.JockeyControlMode
import com.example.data.JockeyInstruction
import com.example.data.RaceDistance
import com.example.data.RaceMode
import com.example.data.RarePartCatalog
import com.example.data.TournamentHelper
import com.example.data.TrackVenue
import com.example.data.TransmissionType
import com.example.data.WeatherCondition
import com.example.data.WeatherSelection
import com.example.game.FeedbackTone
import com.example.game.PoliceChaseState
import com.example.game.RacePhase
import com.example.game.RaceSnapshot
import com.example.ui.canvas.drawRaceWorld
import com.example.ui.formatCoins
import com.example.ui.theme.CoinGold
import com.example.ui.theme.NightBg
import com.example.ui.theme.NightBorder
import com.example.ui.theme.NightSurface
import com.example.ui.theme.NitroCyan
import com.example.ui.theme.RedlineCrimson
import com.example.ui.theme.SodiumAmber
import com.example.ui.theme.TachGreen
import com.example.ui.theme.TextPrimary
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
    weatherSelection: WeatherSelection,
    bestTimeForDistance: Float?,
    canPinkSlip: Boolean,
    onScreenActiveChanged: (Boolean) -> Unit,
    onStepFrame: (Float) -> Unit,
    onSelectDistance: (RaceDistance) -> Unit,
    onSelectVenue: (TrackVenue) -> Unit,
    onSelectWeather: (WeatherSelection) -> Unit,
    onSelectBet: (Int) -> Unit,
    onSelectPinkSlip: (Boolean) -> Unit,
    onBeginCountdown: () -> Unit,
    onGasHeldChanged: (Boolean) -> Unit,
    onGeberHeldChanged: (Boolean) -> Unit,
    onClutchHeldChanged: (Boolean) -> Unit,
    onWheelieHeldChanged: (Boolean) -> Unit,
    onTapPoliceEscape: () -> Unit,
    onShiftGear: () -> Unit,
    onActivateNitro: () -> Unit,
    onTriggerPoliceChase: () -> Unit,
    onSwitchPoliceLane: (Int) -> Unit,
    onStartReplay: () -> Unit,
    onSetReplaySpeed: (Float) -> Unit,
    onToggleReplayPause: () -> Unit,
    onCloseReplay: () -> Unit,
    onRaceAgain: () -> Unit,
    onBackToGarage: () -> Unit,
    onToggleMute: () -> Unit,
    onRestartReplay: () -> Unit = {},
    onScrubReplay: (Float) -> Unit = {},
    onGiveJockeyInstruction: (JockeyInstruction) -> Unit = {},
    onSelectDriverMode: (JockeyControlMode) -> Unit = {},
    onShiftDown: () -> Unit = {},
    onInstructJockeyDownshift: () -> Unit = {},
    onToggleManualShift: () -> Unit = {},
    onToggleEnduranceWheelie: () -> Unit = {},
    onEndurancePitStop: (Boolean) -> Unit = {},
    onSetTeamTacticOrder: (String) -> Unit = {},
) {
    var showPinkSlipConfirm by remember { mutableStateOf(false) }
    var showTacticHelp by remember { mutableStateOf(false) }
    BackHandler {
        if (snapshot.phase == RacePhase.REPLAY) {
            onCloseReplay()
        } else {
            onBackToGarage()
        }
    }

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

    val isCountdown = snapshot.phase == RacePhase.COUNTDOWN_PRE ||
        snapshot.phase == RacePhase.COUNTDOWN_RED ||
        snapshot.phase == RacePhase.COUNTDOWN_YELLOW_1 ||
        snapshot.phase == RacePhase.COUNTDOWN_YELLOW_2
    val isRacing = snapshot.phase == RacePhase.RACING
    val isPoliceChase = snapshot.phase == RacePhase.POLICE_CHASE
    val isReplay = snapshot.phase == RacePhase.REPLAY
    val isEnd = snapshot.phase == RacePhase.FINISHED ||
        snapshot.phase == RacePhase.FALSE_START ||
        snapshot.phase == RacePhase.ENGINE_BLOWN ||
        snapshot.phase == RacePhase.FLIPPED_CRASH
    val isManual = snapshot.playerBike.transmission.isManual
    val hasClutch = snapshot.playerBike.transmission == TransmissionType.MANUAL_KOPLING
    val policeChase = snapshot.policeChase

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
            // ── TOP BAR: Back | Track progress OR Police siren bar | Weather & Temp | Timer | Mute ──
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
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

                if (isPoliceChase && policeChase != null) {
                    PoliceChaseTopBar(
                        chase = policeChase,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    MinimalTrackProgress(
                        playerDist = snapshot.player.distanceM,
                        oppDist = snapshot.opponent.distanceM,
                        goalMeters = snapshot.distance.meters,
                        distanceLabel = snapshot.distance.label,
                        oppSpecLabel = snapshot.opponentSetup.specLabel,
                        modifier = Modifier.weight(1f),
                    )
                }

                // Compact Weather & Engine Temp indicators during active race/countdown
                if (!isPoliceChase && !isReplay && snapshot.phase != RacePhase.INTRO) {
                    WeatherChip(weather = snapshot.weather)
                    EngineTempChip(tempC = snapshot.player.engineTempC)
                }
                if (isReplay) {
                    Surface(
                        color = NitroCyan.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.border(1.dp, NitroCyan, RoundedCornerShape(8.dp)),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            Icon(Icons.Default.SlowMotionVideo, contentDescription = null, tint = NitroCyan, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "REPLAY ${snapshot.replaySpeed}x",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                color = NitroCyan,
                            )
                        }
                    }
                }

                // Crisp big timer directly over sky
                Text(
                    text = when {
                        isPoliceChase && policeChase != null -> "%.1fs".format(policeChase.timeRemainingSec.coerceAtLeast(0f))
                        isReplay -> "%.2fs".format(snapshot.replayTimeSec.coerceAtLeast(0f))
                        else -> "%.3f".format(snapshot.raceTimeSec)
                    },
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black,
                    fontSize = 22.sp,
                    color = when {
                        isPoliceChase -> SodiumAmber
                        isReplay -> NitroCyan
                        else -> Color.White
                    },
                    letterSpacing = 0.5.sp,
                    modifier = Modifier
                        .background(Color(0x88090D16), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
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
                val preStage = snapshot.phase == RacePhase.COUNTDOWN_PRE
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
                    DragLampDot(RedlineCrimson, redOn || preStage)
                    DragLampDot(SodiumAmber, y1On)
                    DragLampDot(SodiumAmber, y2On)
                    DragLampDot(TachGreen, false)
                    Text(
                        text = when {
                            preStage -> if (snapshot.mode == RaceMode.OFFICIAL_DRAG) "PRE-STAGE" else "BERSIAP"
                            redOn -> "GEBER!"
                            y1On -> "SIAP..."
                            else -> "TUNGGU HIJAU"
                        },
                        fontWeight = FontWeight.Black,
                        fontSize = 13.sp,
                        color = when {
                            preStage -> Color.White
                            redOn -> RedlineCrimson
                            else -> SodiumAmber
                        },
                    )
                }
            }

            // ── SPECTATOR / AI DRIVER BANNER + CROWD CHEER / WHEELIE PILLS ──
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 56.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (snapshot.isAiDrivingPlayerBike && (isCountdown || isRacing)) {
                    Surface(
                        color = Color(0xDD0B1528),
                        shape = RoundedCornerShape(99.dp),
                        modifier = Modifier.border(1.5.dp, NitroCyan, RoundedCornerShape(99.dp)),
                    ) {
                        Text(
                            text = "NONTON AI: ${snapshot.activeDriverLabel} • GIGI ${snapshot.player.gear}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            color = NitroCyan,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        )
                    }
                }
                // V7 live mode banners & HUD overlays
                snapshot.modeBannerText?.takeIf { isCountdown || isRacing }?.let { mb ->
                    Surface(
                        color = if (snapshot.isSmuggledChaos) Color(0xEE3A0817) else Color(0xCC0D1828),
                        shape = RoundedCornerShape(99.dp),
                        modifier = Modifier.border(1.dp, if (snapshot.isSmuggledChaos) RedlineCrimson else CoinGold, RoundedCornerShape(99.dp)),
                    ) {
                        Text(mb, fontSize = 9.5.sp, fontWeight = FontWeight.Black, color = if (snapshot.isSmuggledChaos) Color(0xFFFFB4C2) else CoinGold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp))
                    }
                }
                if (snapshot.mode == RaceMode.ELIMINATION && isRacing) {
                    val sec = kotlin.math.ceil(snapshot.eliminationCountdownSec.toDouble()).toInt().coerceAtLeast(1)
                    Surface(
                        color = if (sec <= 3) Color(0xEE450A14) else Color(0xDD1A1120),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.border(1.5.dp, RedlineCrimson, RoundedCornerShape(10.dp)),
                    ) {
                        Text(
                            text = "ELIMINASI dalam $sec... • Sisa ${snapshot.eliminationTotalAlive} motor${if (snapshot.eliminationDoubleNext) " (2 GUGUR!)" else ""}",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
                snapshot.rainEventText?.takeIf { isRacing }?.let { re ->
                    Surface(color = Color(0xDD0B243B), shape = RoundedCornerShape(8.dp), modifier = Modifier.border(1.dp, NitroCyan, RoundedCornerShape(8.dp))) {
                        Text(re, color = NitroCyan, fontSize = 10.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp))
                    }
                }
                if (snapshot.team3v3Active && isRacing) {
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(color = Color(0xDD10241F), shape = RoundedCornerShape(8.dp), modifier = Modifier.border(1.dp, TachGreen, RoundedCornerShape(8.dp))) {
                            Text("3v3: TIM ${snapshot.team3v3ScorePlayer} vs RIVAL ${snapshot.team3v3ScoreEnemy}", color = CoinGold, fontSize = 10.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                        }
                        listOf("JAGA POS", "BUKA JALAN", "PEPET ACE", "NO SALIP").forEach { ord ->
                            val sel = snapshot.team3v3OrderLabel == ord
                            Surface(
                                color = if (sel) NitroCyan else Color(0xDD111A2C),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier
                                    .height(34.dp)
                                    .clickable { onSetTeamTacticOrder(ord) }
                                    .padding(horizontal = 2.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                                    Text(ord, color = if (sel) NightBg else TextPrimary, fontSize = 8.5.sp, fontWeight = FontWeight.Black)
                                }
                            }
                        }
                    }
                }
                if (snapshot.isEnduranceWheelie && isRacing) {
                    val absB = kotlin.math.abs(snapshot.enduranceBalance)
                    val balColor = when { absB >= 0.80f -> RedlineCrimson; absB >= 0.50f -> SodiumAmber; else -> TachGreen }
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Surface(color = Color(0xDD141B2D), shape = RoundedCornerShape(8.dp), modifier = Modifier.border(1.dp, if (snapshot.enduranceZoneActive) TachGreen else NightBorder, RoundedCornerShape(8.dp))) {
                            Row(Modifier.padding(horizontal = 8.dp, vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    if (snapshot.enduranceZoneActive) "ZONA WHEELIE!" else "Endurance",
                                    color = if (snapshot.enduranceZoneActive) TachGreen else TextSecondary,
                                    fontSize = 9.5.sp, fontWeight = FontWeight.Black,
                                )
                                Text("WL ${snapshot.endurancePlayerWheelieM.toInt()}m / Lawan ${snapshot.enduranceOppWheelieM.toInt()}m", color = CoinGold, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                Text("Ban ${snapshot.enduranceTirePct.toInt()}% • Bensin ${snapshot.enduranceFuelPct.toInt()}% • Oli ${snapshot.enduranceOilPct.toInt()}%", color = TextPrimary, fontSize = 8.5.sp)
                                Text("●", color = balColor, fontSize = 12.sp)
                            }
                        }
                        snapshot.enduranceWarningText?.let { w ->
                            Text(w, color = RedlineCrimson, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                color = if (snapshot.enduranceJockeyWheelieOn) TachGreen else Color(0xDD1B263B),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.height(36.dp).clickable { onToggleEnduranceWheelie() },
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                    Text(if (snapshot.enduranceJockeyWheelieOn) "TURUNIN BAN" else "WHEELIE", color = if (snapshot.enduranceJockeyWheelieOn) NightBg else TachGreen, fontSize = 9.sp, fontWeight = FontWeight.Black)
                                }
                            }
                            Surface(
                                color = Color(0xDD2E1B08),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.height(36.dp).clickable { onEndurancePitStop(false) },
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                    Text("PIT CEPAT", color = SodiumAmber, fontSize = 9.sp, fontWeight = FontWeight.Black)
                                }
                            }
                            Surface(
                                color = Color(0xDD15283C),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.height(36.dp).clickable { onEndurancePitStop(true) },
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                    Text("PIT LENGKAP", color = NitroCyan, fontSize = 9.sp, fontWeight = FontWeight.Black)
                                }
                            }
                        }
                    }
                }
                AnimatedVisibility(
                    visible = snapshot.feedback != null && !isCountdown && !isEnd && !isReplay && snapshot.phase != RacePhase.INTRO,
                    enter = fadeIn(),
                    exit = fadeOut(),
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
                if (isRacing && snapshot.wheelieStyleText != null) {
                    Text(
                        text = "${snapshot.wheelieStyleText} (+${snapshot.wheelieBonusCoins} Koin)",
                        color = CoinGold,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier
                            .background(Color(0xCC241902), RoundedCornerShape(99.dp))
                            .border(1.dp, CoinGold, RoundedCornerShape(99.dp))
                            .padding(horizontal = 12.dp, vertical = 3.dp),
                    )
                }
                if (isRacing && snapshot.crowdCheerText != null) {
                    Text(
                        text = snapshot.crowdCheerText,
                        color = Color(0xFFFFD54F),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier
                            .background(Color(0xAA090D16), RoundedCornerShape(99.dp))
                            .padding(horizontal = 12.dp, vertical = 3.dp),
                    )
                }
            }

            // ── POLICE CHASE / STREET RAID CONTROLS & OUTCOME ──
            if (isPoliceChase && policeChase != null) {
                if (policeChase.escaped == null && policeChase.raidCancelsRace) {
                    // Street Raid Rapid-Tap Escape Overlay!
                    Surface(
                        color = Color(0xEB1B0A14),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .width(380.dp)
                            .border(2.dp, RedlineCrimson, RoundedCornerShape(20.dp)),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.LocalPolice, contentDescription = null, tint = RedlineCrimson, modifier = Modifier.size(28.dp))
                                Text("RAZIA POLISI!", fontSize = 22.sp, fontWeight = FontWeight.Black, color = RedlineCrimson)
                            }
                            Text(
                                text = "TAP CEPAT tombol KABUR sebelum waktu habis biar balap lanjut!",
                                fontSize = 11.5.sp,
                                color = Color.White,
                                textAlign = TextAlign.Center,
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(14.dp)
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(Color(0xFF0F172A))
                                    .border(1.dp, Color(0xFF334155), RoundedCornerShape(99.dp)),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(policeChase.escapeTapProgress.coerceIn(0f, 1f))
                                        .height(14.dp)
                                        .background(if (policeChase.escapeTapProgress > 0.65f) TachGreen else SodiumAmber),
                                )
                            }
                            Button(
                                onClick = onTapPoliceEscape,
                                colors = ButtonDefaults.buttonColors(containerColor = SodiumAmber, contentColor = Color(0xFF1A1000)),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(64.dp)
                                    .testTag("raid_escape_tap_button"),
                            ) {
                                Text("KABUR! (TAP CEPAT)", fontSize = 18.sp, fontWeight = FontWeight.Black)
                            }
                        }
                    }
                } else if (policeChase.escaped == null) {
                    // Bottom-Left: Lane Dodge buttons + speed
                    Row(
                        modifier = Modifier.align(Alignment.BottomStart),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            val topActive = policeChase.playerLane == 0
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(width = 112.dp, height = 56.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (topActive) NitroCyan else Color(0xCC182235))
                                    .border(
                                        width = if (topActive) 2.5.dp else 1.5.dp,
                                        color = if (topActive) Color.White else NitroCyan.copy(alpha = 0.6f),
                                        shape = RoundedCornerShape(14.dp),
                                    )
                                    .clickable { onSwitchPoliceLane(0) }
                                    .testTag("police_lane_up"),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.KeyboardArrowUp,
                                        contentDescription = "Jalur Atas",
                                        tint = if (topActive) Color(0xFF001C26) else Color.White,
                                    )
                                    Text(
                                        text = "ATAS",
                                        fontWeight = FontWeight.Black,
                                        fontSize = 14.sp,
                                        color = if (topActive) Color(0xFF001C26) else Color.White,
                                    )
                                }
                            }

                            val botActive = policeChase.playerLane == 1
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(width = 112.dp, height = 56.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (botActive) NitroCyan else Color(0xCC182235))
                                    .border(
                                        width = if (botActive) 2.5.dp else 1.5.dp,
                                        color = if (botActive) Color.White else NitroCyan.copy(alpha = 0.6f),
                                        shape = RoundedCornerShape(14.dp),
                                    )
                                    .clickable { onSwitchPoliceLane(1) }
                                    .testTag("police_lane_down"),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.KeyboardArrowDown,
                                        contentDescription = "Jalur Bawah",
                                        tint = if (botActive) Color(0xFF001C26) else Color.White,
                                    )
                                    Text(
                                        text = "BAWAH",
                                        fontWeight = FontWeight.Black,
                                        fontSize = 14.sp,
                                        color = if (botActive) Color(0xFF001C26) else Color.White,
                                    )
                                }
                            }
                        }

                        Column(modifier = Modifier.padding(bottom = 8.dp)) {
                            Text(
                                text = "${snapshot.player.speedKmh.toInt()}",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Black,
                                fontSize = 38.sp,
                                lineHeight = 36.sp,
                                color = Color.White,
                            )
                            Text(
                                text = "KM/J",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = TextSecondary,
                            )
                        }
                    }

                    // Bottom-Right: Hold GAS to outrun police
                    val gasActive = snapshot.isGasHeld
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(width = 142.dp, height = 92.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                if (gasActive) Brush.verticalGradient(listOf(TachGreen, Color(0xFF00A854)))
                                else Brush.verticalGradient(listOf(SodiumAmber, Color(0xFFD97706)))
                            )
                            .border(
                                width = if (gasActive) 3.dp else 2.dp,
                                color = if (gasActive) Color.White else CoinGold,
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
                            .testTag("police_gas_button"),
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "GAS POL",
                                fontWeight = FontWeight.Black,
                                fontSize = 20.sp,
                                color = Color(0xFF141000),
                                letterSpacing = 1.sp,
                            )
                            Text(
                                text = "Hindari cone!",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF2E2200),
                            )
                        }
                    }
                } else {
                    // Police chase result modal
                    val escaped = policeChase.escaped == true
                    val accent = if (escaped) TachGreen else RedlineCrimson
                    Surface(
                        color = Color(0xF20B101D),
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .width(410.dp)
                            .border(2.dp, accent, RoundedCornerShape(22.dp)),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 22.dp, vertical = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(
                                Icons.Default.LocalPolice,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(34.dp),
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = if (escaped) "LOLOS DARI POLISI!" else "TERTANGKAP! KENA TILANG",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Black,
                                color = accent,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = if (escaped) {
                                    "Mantap, kamu berhasil kabur dari kejaran patroli!"
                                } else {
                                    "Motor ketahan patroli sebentar dan kena denda tilang."
                                },
                                fontSize = 12.sp,
                                color = Color.White.copy(alpha = 0.85f),
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(10.dp))
                            ResultStat(
                                label = if (escaped) "Bonus Kabur" else "Denda Tilang",
                                value = if (escaped) {
                                    "+${formatCoins(abs(policeChase.coinsDelta))} Koin"
                                } else {
                                    "-${formatCoins(abs(policeChase.coinsDelta))} Koin"
                                },
                                valueColor = if (escaped) CoinGold else RedlineCrimson,
                            )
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
                                        .testTag("police_result_garage"),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Text(stringResource(R.string.btn_back_garage), color = Color.White, fontWeight = FontWeight.ExtraBold)
                                }
                                Button(
                                    onClick = onRaceAgain,
                                    modifier = Modifier
                                        .weight(1.2f)
                                        .height(48.dp)
                                        .testTag("police_result_continue"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = SodiumAmber,
                                        contentColor = Color(0xFF1A1000),
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Text(
                                        text = if (snapshot.mode == RaceMode.TOURNAMENT) "KE BRACKET" else "LANJUT",
                                        fontWeight = FontWeight.Black,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // ── REPLAY SLIM BOTTOM CONTROL BAR (does NOT cover road/bikes!) ──
            val replayRec = snapshot.replayRecording
            if (isReplay && replayRec != null) {
                if (replayRec.autoSlowFinish) {
                    Surface(
                        color = Color(0xDD1A1000),
                        shape = RoundedCornerShape(99.dp),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 52.dp)
                            .border(1.5.dp, CoinGold, RoundedCornerShape(99.dp)),
                    ) {
                        Text(
                            text = "PHOTO FINISH! Δ %.3f dtk".format(replayRec.marginSec),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            color = CoinGold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        )
                    }
                }

                val progress = if (replayRec.durationSec > 0f) {
                    (snapshot.replayTimeSec / replayRec.durationSec).coerceIn(0f, 1f)
                } else 0f

                Surface(
                    color = Color(0xDD0B101D),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth(0.98f)
                        .height(54.dp)
                        .border(1.2.dp, NitroCyan.copy(alpha = 0.65f), RoundedCornerShape(14.dp)),
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        IconButton(
                            onClick = onToggleReplayPause,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(NitroCyan)
                                .testTag("replay_pause_button"),
                        ) {
                            Icon(
                                imageVector = if (snapshot.replayPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                                contentDescription = if (snapshot.replayPaused) "Lanjut" else "Jeda",
                                tint = Color(0xFF001C26),
                            )
                        }

                        IconButton(
                            onClick = onRestartReplay,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color(0xFF182235))
                                .testTag("replay_restart_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Replay,
                                contentDescription = "Ulang",
                                tint = SodiumAmber,
                            )
                        }

                        Text(
                            text = "%.1fs".format(snapshot.replayTimeSec.coerceAtLeast(0f)),
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = NitroCyan,
                        )
                        Slider(
                            value = progress,
                            onValueChange = { onScrubReplay(it) },
                            modifier = Modifier.weight(1f).testTag("replay_scrubber"),
                            colors = SliderDefaults.colors(
                                thumbColor = NitroCyan,
                                activeTrackColor = NitroCyan,
                                inactiveTrackColor = Color(0xFF1E293B),
                            ),
                        )
                        Text(
                            text = "%.1fs".format(replayRec.durationSec.coerceAtLeast(0f)),
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = TextSecondary,
                        )

                        listOf(0.35f to "0.35×", 0.5f to "0.5×", 1f to "1×").forEach { (spd, label) ->
                            val active = abs(snapshot.replaySpeed - spd) < 0.05f
                            Surface(
                                color = if (active) SodiumAmber else Color(0xFF182235),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .height(36.dp)
                                    .border(1.dp, if (active) SodiumAmber else NightBorder, RoundedCornerShape(8.dp))
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onSetReplaySpeed(spd) }
                                    .testTag("replay_speed_$label"),
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                    Text(label, fontSize = 10.sp, fontWeight = FontWeight.Black, color = if (active) Color(0xFF1A1000) else Color.White)
                                }
                            }
                        }

                        Button(
                            onClick = onCloseReplay,
                            modifier = Modifier.height(38.dp).testTag("replay_close_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = RedlineCrimson, contentColor = Color.White),
                            shape = RoundedCornerShape(9.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp),
                        ) {
                            Text("TUTUP", fontWeight = FontWeight.Black, fontSize = 10.sp)
                        }
                    }
                }
            }

            // ── BOTTOM HUD: Big Arc RPM Gauge + Speed + Gear (Left) | Clean Ergonomic Controls (Right) ──
            if (!isEnd && !isPoliceChase && !isReplay && snapshot.phase != RacePhase.INTRO) {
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

                Column(
                    modifier = Modifier.align(Alignment.BottomEnd),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (isRacing && !snapshot.isAiDrivingPlayerBike) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            // WHEELIE Hold Button
                            val wheelieActive = snapshot.isWheelieHeld
                            val wheelieAngle = snapshot.player.wheelieAngleDeg.toInt()
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(
                                        when {
                                            wheelieAngle >= 28 -> RedlineCrimson
                                            wheelieActive -> SodiumAmber
                                            else -> Color(0xCC2A1E0A)
                                        }
                                    )
                                    .border(
                                        width = if (wheelieActive) 2.dp else 1.2.dp,
                                        color = if (wheelieAngle >= 28) Color.White else SodiumAmber,
                                        shape = RoundedCornerShape(99.dp),
                                    )
                                    .pointerInput(Unit) {
                                        awaitEachGesture {
                                            awaitFirstDown(requireUnconsumed = false)
                                            onWheelieHeldChanged(true)
                                            waitForUpOrCancellation()
                                            onWheelieHeldChanged(false)
                                        }
                                    }
                                    .padding(horizontal = 16.dp)
                                    .testTag("wheelie_button"),
                            ) {
                                Text(
                                    text = if (wheelieAngle > 2) "WHEELIE ${wheelieAngle}°" else "WHEELIE",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 12.sp,
                                    color = if (wheelieActive || wheelieAngle >= 28) Color(0xFF1A1000) else SodiumAmber,
                                )
                            }

                            val nitroReady = snapshot.nitroChargesLeft > 0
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
                                    text = when {
                                        !nitroReady && !nitroActive -> "NITRO HABIS"
                                        snapshot.nitroChargesLeft > 1 -> "NITRO ×${snapshot.nitroChargesLeft}"
                                        else -> "NITRO"
                                    },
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
                    }

                    // Live 5 tactical instructions + extra TURUN GIGI/KICKDOWN when AI Jockey drives!
                    if (isRacing && snapshot.isAiDrivingPlayerBike && snapshot.mode != RaceMode.ROOKIE_DEBUT) {
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (showTacticHelp) {
                                Surface(
                                    color = Color(0xEE0A1020),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .border(1.dp, NitroCyan.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                        JockeyInstruction.entries.forEach { instr ->
                                            Text(
                                                "${instr.shortLabel}: ${instr.helpText}",
                                                color = Color.White,
                                                fontSize = 8.5.sp,
                                            )
                                        }
                                    }
                                }
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                snapshot.jockeyLiveComment?.let { cmt ->
                                    Text(
                                        text = cmt,
                                        color = TachGreen,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .background(Color(0xCC090D16), RoundedCornerShape(8.dp))
                                            .padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                                if (snapshot.instructionCooldownSec > 0f) {
                                    Text(
                                        "CD ${"%.1f".format(snapshot.instructionCooldownSec)}s",
                                        color = SodiumAmber,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Black,
                                        modifier = Modifier
                                            .background(Color(0xCC090D16), RoundedCornerShape(6.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                                Surface(
                                    color = if (showTacticHelp) NitroCyan else Color(0xCC151E30),
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .border(1.dp, NitroCyan, CircleShape)
                                        .clip(CircleShape)
                                        .clickable { showTacticHelp = !showTacticHelp }
                                        .testTag("jockey_tactic_help_btn"),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text("?", color = if (showTacticHelp) Color(0xFF001C26) else NitroCyan, fontWeight = FontWeight.Black, fontSize = 13.sp)
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                // #14 Extra GIGI KE 1 button (gradual step-down 6->5->4->3->2->1) or Kickdown CVT for matic!
                                val dsReady = snapshot.downshiftCooldownSec <= 0f && !snapshot.jockeyDownshiftToOneActive
                                Surface(
                                    color = if (snapshot.jockeyDownshiftToOneActive) Color(0xEE5C2800) else if (dsReady) Color(0xDD2E1B08) else Color(0x66151E30),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .border(1.5.dp, if (dsReady || snapshot.jockeyDownshiftToOneActive) SodiumAmber else NightBorder, RoundedCornerShape(8.dp))
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(enabled = dsReady) { onInstructJockeyDownshift() }
                                        .testTag("jockey_downshift_btn"),
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                        Text(
                                            text = when {
                                                snapshot.jockeyDownshiftToOneActive -> "TURUN\nG${snapshot.player.gear}..."
                                                !dsReady -> "${"%.1f".format(snapshot.downshiftCooldownSec)}d"
                                                isManual -> "GIGI\nKE 1"
                                                else -> "KICK\nDOWN"
                                            },
                                            fontSize = 8.sp,
                                            lineHeight = 9.sp,
                                            fontWeight = FontWeight.Black,
                                            textAlign = TextAlign.Center,
                                            color = if (dsReady || snapshot.jockeyDownshiftToOneActive) SodiumAmber else TextSecondary,
                                        )
                                    }
                                }

                                val cdReady = snapshot.instructionCooldownSec <= 0f
                                JockeyInstruction.entries.forEach { instr ->
                                    val selected = snapshot.jockeyInstruction == instr
                                    val isMomentum = instr == JockeyInstruction.MOMENTUM
                                    val glowMom = isMomentum && snapshot.momentumWindowOpen && snapshot.momentumUsesLeft > 0
                                    val momExhausted = isMomentum && snapshot.momentumUsesLeft <= 0
                                    val enabled = cdReady && !momExhausted
                                    Surface(
                                        color = when {
                                            glowMom -> Color(0xEE3B2C04)
                                            selected -> NitroCyan
                                            enabled -> Color(0xDD111A2C)
                                            else -> Color(0x66111A2C)
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .border(
                                                width = if (glowMom) 2.5.dp else 1.dp,
                                                color = when {
                                                    glowMom -> CoinGold
                                                    selected -> Color.White
                                                    enabled -> NitroCyan
                                                    else -> NightBorder
                                                },
                                                shape = RoundedCornerShape(8.dp),
                                            )
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable(enabled = enabled) { onGiveJockeyInstruction(instr) }
                                            .testTag("jockey_instr_${instr.key}"),
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center,
                                            modifier = Modifier.padding(horizontal = 7.dp),
                                        ) {
                                            Text(
                                                text = instr.shortLabel,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Black,
                                                color = when {
                                                    glowMom -> CoinGold
                                                    selected -> Color(0xFF001C26)
                                                    enabled -> Color.White
                                                    else -> TextSecondary
                                                },
                                            )
                                            if (isMomentum) {
                                                Text(
                                                    text = if (glowMom) "TARIK! (${snapshot.momentumUsesLeft})" else "×${snapshot.momentumUsesLeft}",
                                                    fontSize = 7.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (glowMom) Color.White else SodiumAmber,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (!snapshot.isAiDrivingPlayerBike) Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        if (isCountdown) {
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

                            if (isManual) {
                                // Manual downshift button + shift up button
                                val canDown = snapshot.player.gear > 1 && snapshot.downshiftCooldownSec <= 0f
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(width = 76.dp, height = 74.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(if (canDown) Color(0xDD2E1B08) else Color(0x55121826))
                                        .border(1.5.dp, if (canDown) SodiumAmber else NightBorder, RoundedCornerShape(16.dp))
                                        .clickable(enabled = canDown) { onShiftDown() }
                                        .testTag("shift_down_button"),
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("GIGI -", fontWeight = FontWeight.Black, fontSize = 13.sp, color = if (canDown) SodiumAmber else TextSecondary)
                                        Text("${snapshot.player.gear} → ${(snapshot.player.gear - 1).coerceAtLeast(1)}", fontSize = 9.sp, color = TextSecondary)
                                    }
                                }

                                val inGreen = snapshot.player.rpmNormalized in snapshot.greenZoneLow..snapshot.greenZoneHigh
                                val canShift = snapshot.player.gear < 5
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(width = 104.dp, height = 82.dp)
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
                            } else {
                                // Matic CVT Kickdown button
                                val canKick = snapshot.downshiftCooldownSec <= 0f
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(width = 88.dp, height = 74.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(if (canKick) Color(0xDD2E1B08) else Color(0x55121826))
                                        .border(1.5.dp, if (canKick) SodiumAmber else NightBorder, RoundedCornerShape(16.dp))
                                        .clickable(enabled = canKick) { onShiftDown() }
                                        .testTag("kickdown_button"),
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("KICKDOWN", fontWeight = FontWeight.Black, fontSize = 11.sp, color = if (canKick) SodiumAmber else TextSecondary)
                                        Text("CVT Boost", fontSize = 8.5.sp, color = TextSecondary)
                                    }
                                }
                            }
                        }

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

            // ── PRE-RACE INTRO CARD (Mode, Rival Character, Career Dialog, Weather, Distance, Betting) ──
            if (snapshot.phase == RacePhase.INTRO) {
                val canChangeDistance = snapshot.mode == RaceMode.QUICK_RACE ||
                    snapshot.mode == RaceMode.OFFICIAL_DRAG ||
                    snapshot.mode == RaceMode.FFA_CLASS ||
                    snapshot.mode == RaceMode.GHOST
                val canBet = snapshot.mode == RaceMode.QUICK_RACE || snapshot.mode == RaceMode.OFFICIAL_DRAG
                val canPickWeather = snapshot.mode != RaceMode.CAREER

                Surface(
                    color = Color(0xEC0B101D),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .width(510.dp)
                        .border(1.5.dp, SodiumAmber.copy(alpha = 0.75f), RoundedCornerShape(20.dp)),
                ) {
                    Column(
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val modeTag = when (snapshot.mode) {
                                RaceMode.QUICK_RACE -> "BALAP LIAR"
                                RaceMode.OFFICIAL_DRAG -> "DRAG RESMI • RT"
                                RaceMode.CAREER -> "KARIR BAB ${snapshot.careerStage?.chapter ?: 1}"
                                RaceMode.TOURNAMENT -> TournamentHelper.roundNames.getOrElse(snapshot.tournamentRoundIndex ?: 0) { "TURNAMEN" }.uppercase()
                                RaceMode.GHOST -> "LAWAN GHOST"
                                RaceMode.FFA_CLASS -> "KELAS FFA • BEBAS"
                                RaceMode.STORY_RIVAL -> "RIVAL TETAP #${snapshot.storyRival?.order ?: 1}"
                                RaceMode.TEAM_2V2 -> "2v2 • 4 MOTOR BARENG"
                                RaceMode.TEAM_2V2_RELAY -> "2v2 GANTIAN • RACE ${(snapshot.teamMatchState?.currentRaceIndex ?: 0) + 1}/2"
                                RaceMode.LEAGUE -> "LIGA MUSIM"
                                RaceMode.STORY -> "MODE CERITA"
                                RaceMode.WEEKEND_EVENT -> "EVENT MALAM MINGGU"
                                RaceMode.CITY_DUEL -> "TANTANG JALANAN"
                                RaceMode.TOURING_KING -> "RAJA KOTA"
                                RaceMode.RIVAL_WORKSHOP_DUEL -> "DUEL BENGKEL RIVAL"
                                RaceMode.MECHANIC_DUEL -> "DUEL MEKANIK"
                                RaceMode.JOCKEY_DUEL -> "DUEL JOKI 1v1"
                                RaceMode.ROOKIE_DEBUT -> "DEBUT ANAK BARU"
                                RaceMode.DIRECT_NPC_DUEL -> "TANTANG LANGSUNG"
                                RaceMode.JOCKEY_SPAR -> "SPARRING JOKI"
                                RaceMode.ESTAFET_3 -> "ESTAFET TIM 3 LEG"
                                RaceMode.ELIMINATION -> "ELIMINASI 12 MOTOR"
                                RaceMode.TRACK_KING -> "RAJA TREK"
                                RaceMode.RANDOM_BIKE -> "MOTOR ACAK"
                                RaceMode.HEAVY_RAIN -> "HUJAN DERAS"
                                RaceMode.ENDURANCE_WHEELIE -> "ENDURANCE WHEELIE"
                                RaceMode.SPEC_EQUAL -> "MOTOR SAMA"
                                RaceMode.BRACKET_16 -> "BRACKET 16 JOKI"
                                RaceMode.TOURNAMENT_SPEC -> "TURNAMEN MOTOR SAMA"
                                RaceMode.TEAM_3V3 -> "TIM 3 VS 3"
                                RaceMode.SMUGGLED_CHAOS -> "MODE SELUNDUPAN"
                            }
                            Surface(
                                color = NitroCyan.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(6.dp),
                            ) {
                                Text(
                                    text = modeTag,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black,
                                    color = NitroCyan,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                )
                            }
                            Text(
                                text = "${snapshot.trackVenue.label.uppercase()} • ${snapshot.distance.label}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White.copy(alpha = 0.85f),
                                letterSpacing = 0.8.sp,
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (snapshot.opponentSetup.isGhost) {
                                snapshot.opponentSetup.labelText
                            } else {
                                "Lawan: ${snapshot.opponentSetup.rivalName}"
                            },
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                        )
                        if (!snapshot.opponentSetup.isGhost) {
                            Text(
                                text = "${snapshot.opponentSetup.bike.shortName} (${snapshot.opponentSetup.stats.effectiveCc}cc) • ${snapshot.opponentSetup.specLabel}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = SodiumAmber,
                                textAlign = TextAlign.Center,
                            )
                        }
                        // Player loadout summary (swap / fuel / condition / jockey)
                        val pSwap = snapshot.swappedEngineBike
                        val pName = if (pSwap != null) "${snapshot.playerBike.shortName} Swap ${pSwap.swapCode}" else snapshot.playerBike.shortName
                        val pJockey = snapshot.activeJockey
                        Text(
                            text = "Kamu: $pName • ${snapshot.fuelType.shortLabel} • ${snapshot.playerCondition.label}" +
                                (if (pJockey != null) " • ${pJockey.name} (${pJockey.weightKg}kg)" else ""),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = NitroCyan,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(3.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (!snapshot.opponentSetup.isGhost) {
                                Surface(
                                    color = RedlineCrimson.copy(alpha = 0.22f),
                                    shape = RoundedCornerShape(99.dp),
                                ) {
                                    Text(
                                        text = snapshot.opponentSetup.rivalStyle.label,
                                        fontSize = 10.sp,
                                        color = Color(0xFFFF8AA0),
                                        fontWeight = FontWeight.Black,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                                val threatCol = when (snapshot.opponentThreat.stars) {
                                    1 -> TachGreen
                                    2 -> NitroCyan
                                    3 -> SodiumAmber
                                    else -> RedlineCrimson
                                }
                                Surface(
                                    color = threatCol.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(99.dp),
                                ) {
                                    Text(
                                        text = "Ancaman: ${snapshot.opponentThreat.label}",
                                        fontSize = 9.5.sp,
                                        color = threatCol,
                                        fontWeight = FontWeight.Black,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                            }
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

                        // Career or Story Rival taunt dialog
                        (snapshot.storyRival?.tauntBefore ?: snapshot.careerStage?.dialog)?.let { quote ->
                            Spacer(Modifier.height(5.dp))
                            Text(
                                text = "\"$quote\"",
                                fontSize = 11.sp,
                                fontStyle = FontStyle.Italic,
                                color = Color.White.copy(alpha = 0.88f),
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        // AI Driver banner (Jockey or Relay Race 2 Teammate)
                        if (snapshot.isAiDrivingPlayerBike) {
                            Spacer(Modifier.height(4.dp))
                            Surface(
                                color = Color(0xFF0E2538),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.border(1.dp, NitroCyan.copy(alpha = 0.6f), RoundedCornerShape(8.dp)),
                            ) {
                                Text(
                                    text = "Driver: ${snapshot.activeDriverLabel}" +
                                        (snapshot.activeDriverQuote?.let { " — \"$it\"" } ?: ""),
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = NitroCyan,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }

                        // Quick Venue Selector for Quick / Official Drag
                        if (canBet) {
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("TREK:", fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, color = TextSecondary)
                                TrackVenue.entries.forEach { venue ->
                                    val active = snapshot.trackVenue == venue
                                    Surface(
                                        color = if (active) SodiumAmber else Color(0xFF151E30),
                                        shape = RoundedCornerShape(7.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(28.dp)
                                            .border(1.dp, if (active) SodiumAmber else NightBorder, RoundedCornerShape(7.dp))
                                            .clip(RoundedCornerShape(7.dp))
                                            .clickable { onSelectVenue(venue) },
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = venue.label.replace("Depan ", ""),
                                                fontSize = 8.5.sp,
                                                fontWeight = FontWeight.Black,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                color = if (active) Color(0xFF1A1000) else Color.White,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Weather selector (hidden/locked in Career)
                        Spacer(Modifier.height(7.dp))
                        if (canPickWeather) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("CUACA:", fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, color = TextSecondary)
                                WeatherSelection.entries.forEach { ws ->
                                    val active = weatherSelection == ws
                                    Surface(
                                        color = if (active) NitroCyan else Color(0xFF151E30),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(34.dp)
                                            .border(
                                                width = 1.dp,
                                                color = if (active) NitroCyan else NightBorder,
                                                shape = RoundedCornerShape(8.dp),
                                            )
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { onSelectWeather(ws) }
                                            .testTag("intro_weather_${ws.key}"),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = ws.label,
                                                fontWeight = FontWeight.Black,
                                                fontSize = 10.sp,
                                                color = if (active) Color(0xFF001C26) else Color.White,
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            WeatherChip(weather = snapshot.weather)
                        }

                        if (canChangeDistance) {
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                RaceDistance.entries.forEach { dist ->
                                    val active = dist == snapshot.distance
                                    Surface(
                                        color = if (active) NitroCyan else Color(0xFF151E30),
                                        shape = RoundedCornerShape(9.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(34.dp)
                                            .border(
                                                width = 1.dp,
                                                color = if (active) NitroCyan else NightBorder,
                                                shape = RoundedCornerShape(9.dp),
                                            )
                                            .clip(RoundedCornerShape(9.dp))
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
                        }

                        if (canBet) {
                            Spacer(Modifier.height(7.dp))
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
                            Spacer(Modifier.height(5.dp))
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
                                        "Ban: ${snapshot.playerTire.label}"
                                    },
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (snapshot.betCoins > 0) TachGreen else TextSecondary,
                                )
                            }

                            // Pink Slip (Taruhan Motor) Toggle with warning confirmation dialog!
                            Spacer(Modifier.height(5.dp))
                            Surface(
                                color = if (snapshot.pinkSlipBet) RedlineCrimson.copy(alpha = 0.25f) else Color(0xFF1A1220),
                                shape = RoundedCornerShape(9.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.2.dp, if (snapshot.pinkSlipBet) RedlineCrimson else NightBorder, RoundedCornerShape(9.dp))
                                    .clip(RoundedCornerShape(9.dp))
                                    .clickable(enabled = canPinkSlip) {
                                        if (snapshot.pinkSlipBet) onSelectPinkSlip(false) else showPinkSlipConfirm = true
                                    }
                                    .testTag("pink_slip_toggle"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = when {
                                            snapshot.pinkSlipBet -> "TARUHAN MOTOR (PINK SLIP): AKTIF!"
                                            canPinkSlip -> "Taruhan Motor (Pink Slip)"
                                            else -> "Pink Slip (Min. punya 2 motor)"
                                        },
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black,
                                        color = if (snapshot.pinkSlipBet) RedlineCrimson else if (canPinkSlip) CoinGold else TextSecondary,
                                    )
                                    Text(
                                        text = if (snapshot.pinkSlipBet) "BATAL" else "PILIH",
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Black,
                                        color = if (canPinkSlip) Color.White else TextSecondary,
                                    )
                                }
                            }
                        }

                        // Engine heat risk warning (or Anti Overheat badge!)
                        if (snapshot.playerHasAntiOverheat) {
                            Spacer(Modifier.height(5.dp))
                            Text(
                                text = "🛡 Anti Overheat AKTIF — aman gaspol sampai 300°C!",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = TachGreen,
                                textAlign = TextAlign.Center,
                            )
                        } else if (snapshot.playerHeatLoad > 0.72f) {
                            Spacer(Modifier.height(5.dp))
                            Text(
                                text = "⚠ Mesin rawan overheat! Tambah Radiator / Oil Cooler / Anti Overheat.",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = RedlineCrimson,
                                textAlign = TextAlign.Center,
                            )
                        }

                        // Scrutineering warning if any
                        snapshot.scrutineeringNote?.let { note ->
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Scrutineering: $note",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (snapshot.scrutineeringDisqualifiedOpp) TachGreen else RedlineCrimson,
                                textAlign = TextAlign.Center,
                            )
                        }

                        // Pre-race Driver Toggle on ALL modes (Kamu / Joki Permanen / Joki Kedua / Raka)
                        if (snapshot.mode != RaceMode.ROOKIE_DEBUT && snapshot.mode != RaceMode.JOCKEY_SPAR && !snapshot.isSpectatorDuel) {
                            Spacer(Modifier.height(6.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                val driverOpts = listOf(
                                    JockeyControlMode.SELF to "Kamu",
                                    JockeyControlMode.PERMANENT to "Permanen",
                                    JockeyControlMode.SECOND to "Joki 2",
                                    JockeyControlMode.ROOKIE to "Raka",
                                )
                                driverOpts.forEach { (dm, label) ->
                                    val sel = snapshot.jockeyControlMode == dm
                                    val bg = when {
                                        sel && dm == JockeyControlMode.SELF -> SodiumAmber
                                        sel && dm == JockeyControlMode.PERMANENT -> NitroCyan
                                        sel && dm == JockeyControlMode.SECOND -> Color(0xFFA855F7)
                                        sel && dm == JockeyControlMode.ROOKIE -> TachGreen
                                        else -> Color(0xFF162033)
                                    }
                                    Surface(
                                        color = bg,
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { onSelectDriverMode(dm) }
                                            .testTag("driver_mode_${dm.key}"),
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                            Text(label, fontSize = 10.sp, fontWeight = FontWeight.Black, color = if (sel && dm != JockeyControlMode.SECOND) Color(0xFF0A0D16) else Color.White)
                                        }
                                    }
                                }
                            }
                            if (isManual && !snapshot.isAiDrivingPlayerBike) {
                                Spacer(Modifier.height(4.dp))
                                Surface(
                                    color = if (snapshot.manualShiftMode) SodiumAmber.copy(alpha = 0.25f) else Color(0xFF162033),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .height(40.dp)
                                        .border(1.dp, if (snapshot.manualShiftMode) SodiumAmber else NightBorder, RoundedCornerShape(8.dp))
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onToggleManualShift() }
                                        .testTag("toggle_manual_shift"),
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                        Text(
                                            text = if (snapshot.manualShiftMode) "Mode Gigi: MANUAL (Naik & Turun)" else "Mode Gigi: STANDAR",
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (snapshot.manualShiftMode) SodiumAmber else TextSecondary,
                                        )
                                    }
                                }
                            }
                            if (snapshot.jockeyAutoSuggestRaka) {
                                Text(
                                    text = "Saran: Joki permanen sibuk/cedera, Raka siap turun sebagai cadangan!",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TachGreen,
                                    textAlign = TextAlign.Center,
                                )
                            }
                            if (!snapshot.jockeyCanRun && snapshot.jockeyRefusalReason != null) {
                                Text(
                                    text = snapshot.jockeyRefusalReason,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SodiumAmber,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))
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
                                text = "SIAP START!",
                                fontWeight = FontWeight.Black,
                                fontSize = 15.sp,
                                modifier = Modifier.padding(horizontal = 12.dp),
                            )
                        }
                    }
                }
            }

            // ── RESULT OVERLAY (Finished / False Start / Engine Blown / Rival False Start) ──
            val result = snapshot.result
            if (result != null && isEnd) {
                val accentColor = when {
                    result.engineBlown -> RedlineCrimson
                    result.flippedCrash -> RedlineCrimson
                    result.raidCaught -> RedlineCrimson
                    result.falseStart -> RedlineCrimson
                    result.won -> TachGreen
                    else -> RedlineCrimson
                }
                Surface(
                    color = Color(0xF20B101D),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .width(455.dp)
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
                                result.raidCaught -> "TERTANGKAP RAZIA!"
                                result.flippedCrash -> "KEJUNGKAL WHEELIE!"
                                result.engineBlown -> "MESIN JEBOL!"
                                result.falseStart -> stringResource(R.string.label_false_start)
                                result.opponentFalseStarted -> "LAWAN FALSE START!"
                                result.won -> stringResource(R.string.label_win)
                                else -> stringResource(R.string.label_lose)
                            },
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Black,
                            color = accentColor,
                            letterSpacing = 0.8.sp,
                            textAlign = TextAlign.Center,
                        )

                        Text(
                            text = "${result.distance.label} • ${result.weather.label} • vs ${snapshot.opponentSetup.labelText}",
                            fontSize = 11.sp,
                            color = TextSecondary,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                        )

                        if (result.isNewBestTime && !result.falseStart && !result.engineBlown && !result.opponentFalseStarted) {
                            Surface(
                                color = Color(0x33FFD54F),
                                shape = RoundedCornerShape(99.dp),
                                modifier = Modifier.padding(top = 6.dp),
                            ) {
                                Text(
                                    text = "REKOR & GHOST BARU ${result.distance.label}!",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                    color = CoinGold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        when {
                            result.engineBlown -> {
                                Text(
                                    text = "Suhu mesin tembus batas maksimal dan jebol di tengah trek! Upgrade Radiator, Oli Racing, Kruk As, dan Klep di Bengkel supaya mesin kuat di jarak jauh.",
                                    color = Color.White.copy(alpha = 0.92f),
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                ) {
                                    ResultStat("Suhu Akhir", "${snapshot.player.engineTempC.toInt()}°C", RedlineCrimson)
                                    ResultStat("Hadiah Hiburan", "+${formatCoins(result.racePrizeCoins)}", CoinGold)
                                    if (result.betCoins > 0) {
                                        ResultStat("Taruhan Hangus", "-${formatCoins(result.betCoins)}", RedlineCrimson)
                                    }
                                }
                            }
                            result.falseStart -> {
                                Text(
                                    text = "Pakai tombol GEBER untuk naikin RPM pas lampu merah-kuning. Jangan tekan GAS sebelum lampu HIJAU menyala!",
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
                            }
                            else -> {
                                val diffSign = if (result.timeDiffSec <= 0f) "-" else "+"
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                ) {
                                    ResultStat("Waktumu", "${"%.3f".format(result.playerTimeSec)} dtk", Color.White)
                                    if (result.reactionTimeSec != null) {
                                        ResultStat(
                                            "Reaksi (RT)",
                                            "${"%.3f".format(result.reactionTimeSec)} dtk",
                                            if (result.reactionTimeSec < 0.25f) TachGreen else SodiumAmber,
                                        )
                                    } else {
                                        ResultStat("Lawan", "${"%.3f".format(result.opponentTimeSec)} dtk", TextSecondary)
                                    }
                                    ResultStat(
                                        "Selisih",
                                        if (result.opponentFalseStarted) "MENANG WO" else "$diffSign${"%.3f".format(abs(result.timeDiffSec))} dtk",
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
                        }

                        // Bonus & Rare Reward Badges (Wheelie, Pink Slip, Rare Part, Jockey Salary)
                        if (result.wheelieBonusCoins > 0 || result.rarePartAwardedId != null || result.pinkSlipWonBikeId != null || result.pinkSlipLostBikeId != null || result.jockeySalaryPaid > 0) {
                            Spacer(Modifier.height(8.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                if (result.wheelieBonusCoins > 0) {
                                    Text("Bonus Wheelie: +${formatCoins(result.wheelieBonusCoins)} Koin", fontSize = 11.sp, fontWeight = FontWeight.Black, color = CoinGold)
                                }
                                result.rarePartAwardedId?.let { rpId ->
                                    val rp = RarePartCatalog.byId(rpId)
                                    Surface(color = Color(0x33FFD54F), shape = RoundedCornerShape(99.dp), modifier = Modifier.border(1.dp, CoinGold, RoundedCornerShape(99.dp))) {
                                        Text("DROP LANGKA: ${rp?.name ?: rpId}", fontSize = 10.5.sp, fontWeight = FontWeight.Black, color = CoinGold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp))
                                    }
                                }
                                result.pinkSlipWonBikeId?.let { bId ->
                                    Text("PINK SLIP MENANG! Dapat ${BikeCatalog.byId(bId).shortName}!", fontSize = 11.sp, fontWeight = FontWeight.Black, color = TachGreen)
                                }
                                result.pinkSlipLostBikeId?.let { bId ->
                                    Text("PINK SLIP KALAH! Kehilangan ${BikeCatalog.byId(bId).shortName}.", fontSize = 11.sp, fontWeight = FontWeight.Black, color = RedlineCrimson)
                                }
                                if (result.jockeySalaryPaid > 0) {
                                    Text("Gaji Joki Permanen: -${formatCoins(result.jockeySalaryPaid)} Koin", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = SodiumAmber)
                                }
                            }
                        }

                        // 2v2 Team Match Standings card
                        val teamMatch = result.teamMatchState
                        if (teamMatch != null) {
                            Spacer(Modifier.height(10.dp))
                            Surface(
                                color = Color(0xFF101B2E),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, NitroCyan.copy(alpha = 0.6f), RoundedCornerShape(12.dp)),
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "KLASEMEN TIM 2v2",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Black,
                                            color = NitroCyan,
                                        )
                                        Text(
                                            text = "${teamMatch.playerTeamScore} - ${teamMatch.enemyTeamScore}",
                                            fontSize = 13.sp,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Black,
                                            color = if (teamMatch.playerTeamWon) TachGreen else RedlineCrimson,
                                        )
                                    }
                                    teamMatch.legs.forEach { leg ->
                                        Text(
                                            text = "Race ${leg.raceNumber}: Kamu P${leg.playerPos} & ${teamMatch.teammateName} P${leg.teammatePos} (${leg.playerTeamPts} pts) vs Lawan (${leg.enemyTeamPts} pts)",
                                            fontSize = 9.5.sp,
                                            color = Color.White.copy(alpha = 0.88f),
                                        )
                                    }
                                    if (teamMatch.isSeriesFinished) {
                                        Text(
                                            text = if (teamMatch.playerTeamWon) "TIM KAMU JUARA SERI! (+1.800 Koin)" else "TIM KAMU KALAH SERI",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Black,
                                            color = if (teamMatch.playerTeamWon) CoinGold else RedlineCrimson,
                                        )
                                    }
                                }
                            }
                        }

                        if (result.policeTriggeredAfterFinish) {
                            Spacer(Modifier.height(10.dp))
                            Surface(
                                color = Color(0x33FF1744),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, RedlineCrimson, RoundedCornerShape(10.dp)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Icon(Icons.Default.LocalPolice, contentDescription = null, tint = Color(0xFFFF8AA0), modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "WASPADA! Sirene polisi terdengar mengejar di belakang!",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Black,
                                        color = Color(0xFFFFB4C2),
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        if (result.policeTriggeredAfterFinish) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                OutlinedButton(
                                    onClick = onBackToGarage,
                                    modifier = Modifier
                                        .weight(0.8f)
                                        .height(48.dp)
                                        .testTag("result_garage_button"),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Text(
                                        text = "LEWATI",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                Button(
                                    onClick = onTriggerPoliceChase,
                                    modifier = Modifier
                                        .weight(1.4f)
                                        .height(48.dp)
                                        .testTag("start_police_chase_button"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = RedlineCrimson,
                                        contentColor = Color.White,
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Icon(Icons.Default.LocalPolice, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "KABUR DARI POLISI!",
                                        fontWeight = FontWeight.Black,
                                    )
                                }
                            }
                        } else {
                            if (result.hasReplay) {
                                OutlinedButton(
                                    onClick = onStartReplay,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(42.dp)
                                        .testTag("result_replay_button"),
                                    shape = RoundedCornerShape(10.dp),
                                ) {
                                    Icon(Icons.Default.SlowMotionVideo, contentDescription = null, tint = NitroCyan, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = if (result.replayAutoSlow) "NONTON REPLAY (PHOTO FINISH!)" else "NONTON REPLAY",
                                        color = NitroCyan,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 11.sp,
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                            }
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

                                val nextTeamLegPending = result.teamMatchState?.isSeriesFinished == false
                                Button(
                                    onClick = onRaceAgain,
                                    modifier = Modifier
                                        .weight(1.2f)
                                        .height(48.dp)
                                        .testTag("result_retry_button"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (nextTeamLegPending) TachGreen else SodiumAmber,
                                        contentColor = Color(0xFF1A1000),
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Icon(Icons.Default.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = when {
                                            nextTeamLegPending && snapshot.mode == RaceMode.TEAM_2V2_RELAY -> "RACE 2 (AI)"
                                            nextTeamLegPending -> "RACE 2"
                                            snapshot.mode == RaceMode.TOURNAMENT -> "KE BRACKET"
                                            else -> stringResource(R.string.btn_race_again)
                                        },
                                        fontWeight = FontWeight.Black,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showPinkSlipConfirm) {
            AlertDialog(
                onDismissRequest = { showPinkSlipConfirm = false },
                containerColor = NightSurface,
                title = { Text("Aktifkan Taruhan Motor?", color = RedlineCrimson, fontWeight = FontWeight.Black) },
                text = {
                    Text(
                        text = "PERINGATAN PINK SLIP:\n\nKalau MENANG, kamu dapat motor lawan (atau nilai uangnya kalau sudah punya).\nKalau KALAH, motor ${snapshot.playerBike.name} bakal HILANG permanen!",
                        color = Color.White,
                        fontSize = 12.sp,
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showPinkSlipConfirm = false
                            onSelectPinkSlip(true)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RedlineCrimson),
                    ) { Text("SIAP, TARUHAN!") }
                },
                dismissButton = {
                    TextButton(onClick = { showPinkSlipConfirm = false }) { Text("BATAL", color = TextSecondary) }
                },
            )
        }
    }
}

@Composable
private fun WeatherChip(weather: WeatherCondition) {
    val (icon, tint) = when (weather) {
        WeatherCondition.CLEAR -> Icons.Default.WbSunny to SodiumAmber
        WeatherCondition.RAIN -> Icons.Default.WaterDrop to NitroCyan
        WeatherCondition.FOG -> Icons.Default.WbCloudy to Color(0xFFCBD5E1)
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .background(Color(0x99090D16), RoundedCornerShape(8.dp))
            .border(1.dp, tint.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
            .padding(horizontal = 7.dp, vertical = 4.dp),
    ) {
        Icon(icon, contentDescription = weather.label, tint = tint, modifier = Modifier.size(13.dp))
        Spacer(Modifier.width(3.dp))
        Text(
            text = weather.label,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = tint,
        )
    }
}

@Composable
private fun EngineTempChip(tempC: Float) {
    val tempInt = tempC.toInt()
    val tint = when {
        tempInt >= 120 -> RedlineCrimson
        tempInt >= 105 -> SodiumAmber
        else -> TachGreen
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .background(
                color = if (tempInt >= 120) Color(0xCC4A0E1B) else Color(0x99090D16),
                shape = RoundedCornerShape(8.dp),
            )
            .border(1.dp, tint.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
            .padding(horizontal = 7.dp, vertical = 4.dp),
    ) {
        Icon(Icons.Default.Thermostat, contentDescription = "Suhu Mesin", tint = tint, modifier = Modifier.size(13.dp))
        Text(
            text = "${tempInt}°C",
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            fontWeight = FontWeight.Black,
            color = tint,
        )
    }
}

@Composable
private fun PoliceChaseTopBar(
    chase: PoliceChaseState,
    modifier: Modifier = Modifier,
) {
    val flashRed = sin(chase.sirenPhase * 12f) >= 0f
    val borderCol = if (flashRed) RedlineCrimson else Color(0xFF38BDF8)
    val gapProgress = (chase.policeGapMeters / 10f).coerceIn(0f, 1f)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .background(Color(0xDD090D16), RoundedCornerShape(10.dp))
            .border(1.5.dp, borderCol, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp),
    ) {
        Icon(Icons.Default.LocalPolice, contentDescription = null, tint = borderCol, modifier = Modifier.size(18.dp))
        Text(
            text = "RAZIA POLISI!",
            fontSize = 11.sp,
            fontWeight = FontWeight.Black,
            color = borderCol,
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(Color(0xFF1E293B)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(gapProgress)
                    .height(8.dp)
                    .background(if (gapProgress > 0.45f) TachGreen else RedlineCrimson),
            )
        }
        Text(
            text = "Jarak ${"%.1f".format(chase.policeGapMeters.coerceAtLeast(0f))}m",
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
        )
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
