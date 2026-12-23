package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DirectionsBike
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BikeCatalog
import com.example.data.BikeCondition
import com.example.data.BikeDefinition
import com.example.data.JockeyControlMode
import com.example.data.PermanentJockeyCatalog
import com.example.data.RaceDistance
import com.example.data.RaceMode
import com.example.data.RarePartCatalog
import com.example.data.RentalJockeyCatalog
import com.example.data.StoryRivalCatalog
import com.example.data.StoryRivalDef
import com.example.data.Team2v2Format
import com.example.data.TrackVenue
import com.example.data.UsedBikeListing
import com.example.ui.MainUiState
import com.example.ui.canvas.BikePose
import com.example.ui.canvas.drawDetailedBike
import com.example.ui.formatCoins
import com.example.ui.theme.NightSurfaceElevated
import com.example.ui.theme.NightBg
import com.example.ui.theme.NightSurface
import com.example.ui.theme.CoinGold
import com.example.ui.theme.TachGreen
import com.example.ui.theme.SodiumAmber
import com.example.ui.theme.NitroCyan
import com.example.ui.theme.RedlineCrimson
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary

@Composable
fun CleanTopBar(
    title: String,
    coins: Int,
    wins: Int,
    losses: Int,
    muted: Boolean = false,
    onToggleMute: () -> Unit = {},
    onBack: (() -> Unit)? = null,
    backTestTag: String = "nav_back_button",
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) {
                Surface(
                    onClick = onBack,
                    shape = RoundedCornerShape(10.dp),
                    color = NightSurfaceElevated,
                    border = BorderStroke(1.dp, Color(0xFF334155)),
                    modifier = Modifier.testTag(backTestTag),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = TextPrimary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("KEMBALI", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.width(10.dp))
            }
            Text(
                text = title,
                color = SodiumAmber,
                fontSize = 19.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.SansSerif,
                letterSpacing = 1.2.sp,
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = NightSurfaceElevated,
                border = BorderStroke(1.dp, Color(0xFF334155)),
            ) {
                Text(
                    text = "Menang: $wins  •  Kalah: $losses",
                    color = TextPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF281F0B),
                border = BorderStroke(1.dp, CoinGold.copy(alpha = 0.7f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.MonetizationOn, contentDescription = "Koin", tint = CoinGold, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = formatCoins(coins),
                        color = CoinGold,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace,
                    )
                }
            }
            IconButton(
                onClick = onToggleMute,
                modifier = Modifier.testTag("mute_toggle_button"),
            ) {
                Icon(
                    imageVector = if (muted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = if (muted) "Suara mati" else "Suara nyala",
                    tint = if (muted) TextMuted else NitroCyan,
                )
            }
        }
    }
}

@Composable
fun MainMenuScreen(
    state: MainUiState,
    onPlay: () -> Unit,
    onGarage: () -> Unit,
    onWorkshop: () -> Unit,
    onDealer: () -> Unit,
    onToggleMute: () -> Unit,
    onOpenTeam: () -> Unit,
    onDismissNotice: () -> Unit,
) {
    val activeBike = state.selectedBike
    val activeColor = state.colorOf(activeBike)
    val activeUp = state.upgradesOf(activeBike.id)
    val activeCustom = state.customOf(activeBike.id)
    val activeStats = state.effectiveStatsOf(activeBike)
    val visualUp = activeUp.visualUpgradesFor(activeBike, custom = activeCustom)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Color(0xFF070A14), Color(0xFF10172A), Color(0xFF090C15)))
            )
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            CleanTopBar(
                title = "BALAP MALAM - ${state.progress.touring.currentCity.shortName}",
                coins = state.progress.coins,
                wins = state.progress.wins,
                losses = state.progress.losses,
                muted = state.progress.muted,
                onToggleMute = onToggleMute,
            )

            state.noticeMessage?.let { msg ->
                Surface(
                    onClick = onDismissNotice,
                    color = SodiumAmber.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, SodiumAmber),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.dp),
                ) {
                    Text(msg, color = SodiumAmber, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp))
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // LEFT: Featured active bike hero showcase on night workshop floor
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFF0D1424),
                    border = BorderStroke(1.dp, Color(0xFF26334D)),
                    modifier = Modifier
                        .weight(1.22f)
                        .fillMaxHeight(),
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            // Subtle workshop ceiling lights
                            drawRoundRect(Color(0x2838BDF8), Offset(w * 0.16f, h * 0.08f), Size(w * 0.28f, 10f), CornerRadius(5f, 5f))
                            drawRoundRect(Color(0x28FFB020), Offset(w * 0.56f, h * 0.08f), Size(w * 0.28f, 10f), CornerRadius(5f, 5f))
                            // Spotlight pool
                            drawOval(
                                brush = Brush.radialGradient(listOf(Color(0x4438BDF8), Color.Transparent)),
                                topLeft = Offset(w * 0.12f, h * 0.56f),
                                size = Size(w * 0.76f, h * 0.36f),
                            )
                            // Polished floor
                            val groundY = h * 0.80f
                            drawRect(
                                brush = Brush.verticalGradient(listOf(Color(0xFF1A2234), Color(0xFF0B0F19))),
                                topLeft = Offset(0f, groundY - 8f),
                                size = Size(w, h - groundY + 8f),
                            )
                            drawLine(Color(0xFF334155), Offset(0f, groundY - 8f), Offset(w, groundY - 8f), strokeWidth = 2f)
                            val bikeScale = (minOf(w / 225f, h / 145f)).coerceIn(1.1f, 2.55f)
                            drawDetailedBike(
                                bike = activeBike,
                                colorOption = activeColor,
                                centerX = w * 0.50f,
                                groundY = groundY,
                                scale = bikeScale,
                                pose = BikePose(showHeadlightBeam = true, visualUpgrades = visualUp),
                            )
                        }

                        // Plain UI team name & bike summary top-left (NO sticker on bike!)
                        Column(modifier = Modifier.align(Alignment.TopStart).padding(12.dp)) {
                            Text(
                                text = state.progress.teamName.ifBlank { "Tim Malam" },
                                color = NitroCyan,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = activeBike.name,
                                color = TextPrimary,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Black,
                            )
                            Text(
                                text = "${activeStats.effectiveCc}cc • ${activeUp.displaySpecLabel(state.progress.swappedEngineBikeOf(activeBike.id) ?: activeBike)} • ${activeStats.topSpeedKmh.toInt()} km/j",
                                color = TextMuted,
                                fontSize = 11.sp,
                            )
                        }

                        if (state.unclaimedDailyMissionsCount > 0) {
                            Surface(
                                onClick = onOpenTeam,
                                shape = RoundedCornerShape(14.dp),
                                color = TachGreen.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, TachGreen),
                                modifier = Modifier.align(Alignment.TopEnd).padding(10.dp),
                            ) {
                                Text(
                                    "MISI (${state.unclaimedDailyMissionsCount})",
                                    color = TachGreen,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }

                // RIGHT: 4 BIG MAIN MENU BUTTONS
                Column(
                    modifier = Modifier
                        .weight(0.95f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        BigMenuCard(
                            title = "PLAY",
                            subtitle = "Semua mode balap",
                            icon = Icons.Filled.PlayArrow,
                            accent = TachGreen,
                            testTag = "menu_play_button",
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            onClick = onPlay,
                        )
                        BigMenuCard(
                            title = "GARAGE",
                            subtitle = "Ganti motor & spek",
                            icon = Icons.Filled.DirectionsBike,
                            accent = NitroCyan,
                            testTag = "menu_garage_button",
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            onClick = onGarage,
                        )
                    }
                    Row(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        BigMenuCard(
                            title = "BENGKEL",
                            subtitle = "Upgrade, tuning & cat",
                            icon = Icons.Filled.Build,
                            accent = SodiumAmber,
                            testTag = "menu_workshop_button",
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            onClick = onWorkshop,
                        )
                        BigMenuCard(
                            title = "DEALER",
                            subtitle = "Baru, bekas & jual",
                            icon = Icons.Filled.Storefront,
                            accent = Color(0xFFF472B6),
                            testTag = "menu_dealer_button",
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            onClick = onDealer,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BigMenuCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = NightSurfaceElevated,
        border = BorderStroke(1.8.dp, accent.copy(alpha = 0.72f)),
        modifier = modifier.testTag(testTag),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(accent.copy(alpha = 0.22f), Color.Transparent)))
                .padding(14.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accent,
                modifier = Modifier
                    .size(40.dp)
                    .align(Alignment.TopEnd),
            )
            Column(modifier = Modifier.align(Alignment.BottomStart)) {
                Text(
                    text = title,
                    color = TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp,
                )
                Text(
                    text = subtitle,
                    color = TextMuted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun PlayHubScreen(
    state: MainUiState,
    onBack: () -> Unit,
    onToggleMute: () -> Unit,
    onSelectDistance: (RaceDistance) -> Unit,
    onSelectVenue: (TrackVenue) -> Unit,
    onStartMode: (RaceMode) -> Unit,
    onStartStoryRival: (StoryRivalDef) -> Unit,
    onStartTeam2v2: (Team2v2Format) -> Unit,
    onOpenCareer: () -> Unit,
    onOpenTournament: () -> Unit,
    onOpenTeam: () -> Unit,
    onSetJockeyMode: (JockeyControlMode) -> Unit,
    onSelectRentalJockey: (String) -> Unit,
    onRecruitPermJockey: (String) -> Unit,
    onFirePermJockey: () -> Unit,
    onOpenCityRoam: () -> Unit = {},
    onOpenLeague: () -> Unit = {},
    onOpenStory: () -> Unit = {},
    onOpenWeekendEvent: () -> Unit = {},
    onOpenTouring: () -> Unit = {},
    onOpenV7Mode: (RaceMode) -> Unit = {},
    onAcceptSelfOffer: () -> Unit = {},
    onDismissSelfOffer: () -> Unit = {},
    onDismissNotice: () -> Unit,
) {
    BackHandler(onBack = onBack)
    var showRecruitDialog by remember { mutableStateOf(false) }
    var showFireConfirm by remember { mutableStateOf(false) }

    val nextRival = StoryRivalCatalog.nextUndefeated(state.progress.defeatedRivalIds)
    val activeBike = state.selectedBike
    val permJockey = state.progress.permanentJockey

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NightBg)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            CleanTopBar(
                title = "PILIH MODE BALAP",
                coins = state.progress.coins,
                wins = state.progress.wins,
                losses = state.progress.losses,
                muted = state.progress.muted,
                onToggleMute = onToggleMute,
                onBack = onBack,
            )

            state.noticeMessage?.let { msg ->
                Surface(
                    onClick = onDismissNotice,
                    color = SodiumAmber.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, SodiumAmber),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.dp),
                ) {
                    Text(msg, color = SodiumAmber, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // LEFT: Distance + Venue + Mode grid
                LazyColumn(
                    modifier = Modifier.weight(1.42f).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 14.dp),
                ) {
                    item {
                        // Distance & Venue quick selectors
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = NightSurface,
                            border = BorderStroke(1.dp, Color(0xFF28344B)),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text("JARAK:", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.CenterVertically))
                                    RaceDistance.entries.forEach { d ->
                                        val sel = d == state.selectedDistance
                                        Surface(
                                            onClick = { onSelectDistance(d) },
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (sel) SodiumAmber.copy(alpha = 0.25f) else NightSurfaceElevated,
                                            border = BorderStroke(1.dp, if (sel) SodiumAmber else Color(0xFF334155)),
                                        ) {
                                            Text(d.label, color = if (sel) SodiumAmber else TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                                        }
                                    }
                                }
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text("TREK:", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.CenterVertically))
                                    TrackVenue.entries.forEach { v ->
                                        val sel = v == state.progress.selectedTrackVenue
                                        Surface(
                                            onClick = { onSelectVenue(v) },
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (sel) NitroCyan.copy(alpha = 0.22f) else NightSurfaceElevated,
                                            border = BorderStroke(1.dp, if (sel) NitroCyan else Color(0xFF334155)),
                                        ) {
                                            Text(v.label, color = if (sel) NitroCyan else TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            ModeTile("BALAP LIAR", "Razia polisi & taruhan", TachGreen, Icons.Filled.PlayArrow, Modifier.weight(1f), "play_balap_liar") {
                                onStartMode(RaceMode.QUICK_RACE)
                            }
                            ModeTile("DRAG RESMI", "Lampu start & reaksi", SodiumAmber, Icons.Filled.Flag, Modifier.weight(1f), "play_drag_resmi") {
                                onStartMode(RaceMode.OFFICIAL_DRAG)
                            }
                        }
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            ModeTile("GHOST", "Lawan rekor sendiri", NitroCyan, Icons.Filled.Speed, Modifier.weight(1f), "play_ghost") {
                                onStartMode(RaceMode.GHOST)
                            }
                            ModeTile("KELAS FFA", "Khusus Rangka Rebah", Color(0xFFF43F5E), Icons.Filled.LocalGasStation, Modifier.weight(1f), "play_ffa") {
                                onStartMode(RaceMode.FFA_CLASS)
                            }
                        }
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            ModeTile("KARIR", "Bab 1-4 & Bos (${state.progress.careerClearedStageIds.size})", Color(0xFF60A5FA), Icons.Filled.Star, Modifier.weight(1f), "play_career") {
                                onOpenCareer()
                            }
                            ModeTile("TURNAMEN", "16 peserta • Part langka", CoinGold, Icons.Filled.EmojiEvents, Modifier.weight(1f), "play_tournament") {
                                onOpenTournament()
                            }
                        }
                    }

                    item {
                        // Separate 2v2 formats clearly!
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            ModeTile("2v2 4 MOTOR", "4 motor bareng di 1 trek!", Color(0xFF38BDF8), Icons.Filled.Group, Modifier.weight(1f), "play_2v2_4pack") {
                                onStartTeam2v2(Team2v2Format.FOUR_PACK)
                            }
                            ModeTile("2v2 GANTIAN", "R1 kamu, R2 nonton AI!", Color(0xFFA78BFA), Icons.Filled.Group, Modifier.weight(1f), "play_2v2_relay") {
                                onStartTeam2v2(Team2v2Format.RELAY)
                            }
                        }
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            ModeTile("KELILING KOTA", "Jalan malam & tantang NPC", TachGreen, Icons.Filled.DirectionsBike, Modifier.weight(1f), "play_city_roam") {
                                onOpenCityRoam()
                            }
                            ModeTile("LIGA MUSIM", "10 ronde • Klasemen & trofi", CoinGold, Icons.Filled.EmojiEvents, Modifier.weight(1f), "play_league") {
                                onOpenLeague()
                            }
                        }
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            ModeTile("CERITA", "Bab bercabang & bos", NitroCyan, Icons.Filled.Star, Modifier.weight(1f), "play_story") {
                                onOpenStory()
                            }
                            ModeTile(
                                "MALAM MINGGU",
                                if (state.progress.weekendEvent.isActive) "EVENT AKTIF! Bonus gede" else "Hari: ${state.progress.weekendEvent.dayName}",
                                SodiumAmber,
                                Icons.Filled.Flag,
                                Modifier.weight(1f),
                                "play_weekend_event",
                            ) {
                                onOpenWeekendEvent()
                            }
                        }
                    }

                    item {
                        ModeTile(
                            "TOURING ANTAR KOTA (${state.progress.touring.currentCity.shortName})",
                            "Peta kota, Raja Kota, bensin & balik kota awal",
                            Color(0xFFEC4899),
                            Icons.Filled.LocalGasStation,
                            Modifier.fillMaxWidth(),
                            "play_touring",
                        ) {
                            onOpenTouring()
                        }
                    }

                    // ── Seventh Big Update: Chat self-offer + 11 New Modes inside PLAY ──
                    item {
                        SecondJockeySelfOfferBanner(
                            state = state,
                            onAccept = onAcceptSelfOffer,
                            onDismiss = onDismissSelfOffer,
                        )
                    }
                    item {
                        Text(
                            "MODE SPESIAL & TIM (11 BARU)",
                            color = CoinGold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    val v7Modes = listOf(
                        Triple(RaceMode.ESTAFET_3, "ESTAFET 3 LEG", Color(0xFF38BDF8)),
                        Triple(RaceMode.ELIMINATION, "ELIMINASI 12", RedlineCrimson),
                        Triple(RaceMode.TRACK_KING, "RAJA TREK", CoinGold),
                        Triple(RaceMode.RANDOM_BIKE, "MOTOR ACAK", NitroCyan),
                        Triple(RaceMode.HEAVY_RAIN, "HUJAN DERAS", Color(0xFF60A5FA)),
                        Triple(RaceMode.ENDURANCE_WHEELIE, "ENDURANCE WHEELIE", SodiumAmber),
                        Triple(RaceMode.SPEC_EQUAL, "MOTOR SAMA", TachGreen),
                        Triple(RaceMode.BRACKET_16, "BRACKET 16 JOKI", Color(0xFFA78BFA)),
                        Triple(RaceMode.TOURNAMENT_SPEC, "TUR. MOTOR SAMA", Color(0xFF2DD4BF)),
                        Triple(RaceMode.TEAM_3V3, "BALAP 3 VS 3", Color(0xFFF472B6)),
                        Triple(RaceMode.SMUGGLED_CHAOS, "MODE SELUNDUPAN", Color(0xFFE11D48)),
                    )
                    v7Modes.chunked(2).forEach { pair ->
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                pair.forEach { (m, label, tint) ->
                                    val rec = state.progress.v7.recordOf(m.key)
                                    ModeTile(
                                        label,
                                        rec.shortText(),
                                        tint,
                                        Icons.Filled.EmojiEvents,
                                        Modifier.weight(1f),
                                        "play_v7_${m.key}",
                                    ) {
                                        onOpenV7Mode(m)
                                    }
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }

                    // Persistent Story Rival Card
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = NightSurfaceElevated,
                            border = BorderStroke(1.5.dp, if (nextRival != null) CoinGold.copy(alpha = 0.8f) else TachGreen),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        "RIVAL TETAP (${state.progress.defeatedRivalIds.size}/${StoryRivalCatalog.rivals.size})",
                                        color = CoinGold,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Black,
                                    )
                                    Text("HADIAH PART LANGKA", color = SodiumAmber, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                }
                                if (nextRival != null) {
                                    val rBike = BikeCatalog.byId(nextRival.bikeId)
                                    val rPart = RarePartCatalog.byId(nextRival.rewardRarePartId)
                                    Text("${nextRival.order}. ${nextRival.name} (${rBike.shortName}) • ${nextRival.venue.label} ${nextRival.distance.label}", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Text("\"${nextRival.tauntBefore}\"", color = TextMuted, fontSize = 10.sp)
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("+${formatCoins(nextRival.rewardCoins)} Koin • ${rPart?.name ?: "Part"}", color = TachGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        Button(
                                            onClick = { onStartStoryRival(nextRival) },
                                            colors = ButtonDefaults.buttonColors(containerColor = CoinGold, contentColor = NightBg),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                            modifier = Modifier.testTag("play_next_rival_button"),
                                        ) {
                                            Text("TANTANG", fontSize = 11.sp, fontWeight = FontWeight.Black)
                                        }
                                    }
                                } else {
                                    Text("Semua 6 Rival Tetap & Bos FFA sudah dikalahkan!", color = TachGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // RIGHT: Jockey Control Mode panel (Sendiri / Sewa / Permanen) + Active bike summary
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = NightSurface,
                    border = BorderStroke(1.dp, Color(0xFF28344B)),
                    modifier = Modifier.weight(0.88f).fillMaxHeight(),
                ) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        item {
                            Text("MOTOR DIPAKAI: ${activeBike.shortName}", color = NitroCyan, fontSize = 11.sp, fontWeight = FontWeight.Black)
                            Text("MODE JOKI", color = SodiumAmber, fontSize = 13.sp, fontWeight = FontWeight.Black)
                            Text("Joki bisa dipakai di Balap Liar, Drag Resmi & Turnamen.", color = TextMuted, fontSize = 9.5.sp)
                        }

                        item {
                            Row(
                                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                JockeyControlMode.entries.forEach { m ->
                                    val sel = state.progress.jockeyControlMode == m
                                    val locked = (m == JockeyControlMode.PERMANENT && permJockey == null) ||
                                        (m == JockeyControlMode.SECOND && state.progress.jockeyTransfer.secondJockey == null) ||
                                        (m == JockeyControlMode.ROOKIE && !state.progress.rookie.isGraduated)
                                    Surface(
                                        onClick = { onSetJockeyMode(m) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (sel) TachGreen.copy(alpha = 0.22f) else NightSurfaceElevated,
                                        border = BorderStroke(1.dp, if (sel) TachGreen else Color(0xFF334155)),
                                    ) {
                                        Text(
                                            when (m) {
                                                JockeyControlMode.SECOND -> "Joki 2"
                                                JockeyControlMode.ROOKIE -> state.progress.rookie.name
                                                else -> m.label.replace("Joki ", "")
                                            },
                                            color = if (locked) TextMuted else if (sel) TachGreen else TextPrimary,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp),
                                        )
                                    }
                                }
                            }
                        }

                        when (state.progress.jockeyControlMode) {
                            JockeyControlMode.SELF -> {
                                item {
                                    Surface(shape = RoundedCornerShape(10.dp), color = NightSurfaceElevated, modifier = Modifier.fillMaxWidth()) {
                                        Text(
                                            "Kamu bawa motor sendiri!\nFull kontrol GAS, GEBER, KOPLING, OPER GIGI, NITRO & WHEELIE.",
                                            color = TextPrimary,
                                            fontSize = 11.sp,
                                            modifier = Modifier.padding(10.dp),
                                        )
                                    }
                                }
                            }
                            JockeyControlMode.RENTAL -> {
                                items(RentalJockeyCatalog.all, key = { it.id }) { rj ->
                                    val sel = state.progress.selectedRentalJockeyId == rj.id
                                    val canAfford = state.progress.coins >= rj.rentCost
                                    Surface(
                                        onClick = { if (canAfford) onSelectRentalJockey(rj.id) },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (sel) SodiumAmber.copy(alpha = 0.16f) else NightSurfaceElevated,
                                        border = BorderStroke(1.2.dp, if (sel) SodiumAmber else Color(0xFF334155)),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("${rj.name} (${rj.tierLabel})", color = if (canAfford) TextPrimary else TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                Text("${rj.weightKg}kg • Skill ${(rj.skillRating * 100).toInt()}% • ${rj.note}", color = TextMuted, fontSize = 9.5.sp)
                                            }
                                            Text(
                                                "${formatCoins(rj.rentCost)}",
                                                color = if (canAfford) CoinGold else RedlineCrimson,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Black,
                                            )
                                        }
                                    }
                                }
                            }
                            JockeyControlMode.PERMANENT -> {
                                item {
                                    if (permJockey != null) {
                                        val c = permJockey.candidate
                                        Surface(shape = RoundedCornerShape(10.dp), color = NightSurfaceElevated, border = BorderStroke(1.dp, TachGreen), modifier = Modifier.fillMaxWidth()) {
                                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Text("${c.name} • Lv.${permJockey.level}", color = TachGreen, fontSize = 13.sp, fontWeight = FontWeight.Black)
                                                Text("Berat ${permJockey.weightKg}kg • Skill ${(permJockey.effectiveSkill * 100).toInt()}% • Menang ${permJockey.wins}", color = TextPrimary, fontSize = 10.sp)
                                                Text("Moral: ${permJockey.moraleLabel} • Gaji menang: ${c.winSalary}", color = SodiumAmber, fontSize = 10.sp)
                                                Text("\"${c.quoteBefore}\"", color = TextMuted, fontSize = 9.5.sp)
                                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 4.dp)) {
                                                    Text("Latih joki di menu Bengkel.", color = NitroCyan, fontSize = 9.5.sp, modifier = Modifier.weight(1f).align(Alignment.CenterVertically))
                                                    TextButton(onClick = { showFireConfirm = true }) {
                                                        Text("PECAT", color = RedlineCrimson, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            JockeyControlMode.SECOND -> {
                                item {
                                    val sj = state.progress.jockeyTransfer.secondJockey
                                    Surface(shape = RoundedCornerShape(10.dp), color = NightSurfaceElevated, border = BorderStroke(1.dp, NitroCyan), modifier = Modifier.fillMaxWidth()) {
                                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            if (sj != null) {
                                                Text("${sj.name} • ${sj.trait.label}", color = NitroCyan, fontSize = 12.sp, fontWeight = FontWeight.Black)
                                                Text("Skill ${(sj.effectiveSkill * 100).toInt()}% • Max ${sj.maxCcAllowed}cc • ${sj.statusLabel}", color = TextPrimary, fontSize = 10.sp)
                                                Text("Kontrak sisa ${sj.contractRacesLeft} balap • Gaji ${formatCoins(sj.salaryPerCycle)}/3 balap", color = SodiumAmber, fontSize = 9.5.sp)
                                            } else {
                                                Text("Belum ada Joki Kedua. Rekrut lewat bursa transfer di menu TIM & MISI.", color = TextMuted, fontSize = 10.sp)
                                            }
                                        }
                                    }
                                }
                            }
                            JockeyControlMode.ROOKIE -> {
                                item {
                                    val rk = state.progress.rookie
                                    val bl = state.progress.balancing
                                    Surface(shape = RoundedCornerShape(10.dp), color = NightSurfaceElevated, border = BorderStroke(1.dp, SodiumAmber), modifier = Modifier.fillMaxWidth()) {
                                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Text("${rk.name} (Joki Cadangan)", color = SodiumAmber, fontSize = 12.sp, fontWeight = FontWeight.Black)
                                            Text(
                                                if (rk.isGraduated) "Siap turun (nolak 600cc+, Superbike 1000 & FU Selundupan)."
                                                else "Belum lulus debut — latih dulu di Basecamp!",
                                                color = TextPrimary,
                                                fontSize = 10.sp,
                                            )
                                            Text("Rekor ${bl.rakaWins}-${bl.rakaLosses} • Capek ${bl.rakaFatigue}%", color = TextMuted, fontSize = 9.5.sp)
                                        }
                                    }
                                }
                            }
                        }

                        if (permJockey == null) {
                            item {
                                OutlinedButton(
                                    onClick = { showRecruitDialog = true },
                                    modifier = Modifier.fillMaxWidth().testTag("recruit_perm_jockey_button"),
                                    border = BorderStroke(1.dp, NitroCyan),
                                ) {
                                    Icon(Icons.Filled.Person, contentDescription = null, tint = NitroCyan, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("REKRUT JOKI PERMANEN", color = NitroCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        item {
                            OutlinedButton(
                                onClick = onOpenTeam,
                                modifier = Modifier.fillMaxWidth(),
                                border = BorderStroke(1.dp, Color(0xFF475569)),
                            ) {
                                Text("TIM, SPONSOR & MISI HARIAN", color = TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRecruitDialog) {
        AlertDialog(
            onDismissRequest = { showRecruitDialog = false },
            containerColor = NightSurface,
            title = { Text("Rekrut Joki Permanen", color = SodiumAmber, fontWeight = FontWeight.Black) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PermanentJockeyCatalog.all.forEach { c ->
                        Surface(
                            onClick = {
                                showRecruitDialog = false
                                onRecruitPermJockey(c.id)
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = NightSurfaceElevated,
                            border = BorderStroke(1.dp, Color(0xFF334155)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(Modifier.padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(c.name, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    Text("${c.baseWeightKg}kg • Skill ${(c.baseSkill * 100).toInt()}% • Gaji ${c.winSalary}/menang", color = TextMuted, fontSize = 10.sp)
                                }
                                Text("${formatCoins(c.recruitCost)}", color = CoinGold, fontWeight = FontWeight.Black, fontSize = 12.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showRecruitDialog = false }) { Text("TUTUP", color = TextMuted) } },
        )
    }

    if (showFireConfirm) {
        AlertDialog(
            onDismissRequest = { showFireConfirm = false },
            containerColor = NightSurface,
            title = { Text("Pecat Joki Permanen?", color = RedlineCrimson, fontWeight = FontWeight.Black) },
            text = { Text("Level & latihan joki permanenmu bakal hilang kalau dipecat.", color = TextPrimary) },
            confirmButton = {
                Button(
                    onClick = { showFireConfirm = false; onFirePermJockey() },
                    colors = ButtonDefaults.buttonColors(containerColor = RedlineCrimson),
                ) { Text("PECAT") }
            },
            dismissButton = { TextButton(onClick = { showFireConfirm = false }) { Text("BATAL", color = TextMuted) } },
        )
    }
}

@Composable
private fun ModeTile(
    title: String,
    subtitle: String,
    accent: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = NightSurfaceElevated,
        border = BorderStroke(1.3.dp, accent.copy(alpha = 0.65f)),
        modifier = modifier.height(64.dp).testTag(testTag),
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(20.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(title, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Black, maxLines = 1)
                Text(subtitle, color = TextMuted, fontSize = 9.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
fun DealerScreen(
    state: MainUiState,
    onBack: () -> Unit,
    onToggleMute: () -> Unit,
    onBuyNewBike: (Int) -> Unit,
    onBuyUsedBike: (UsedBikeListing) -> Unit,
    onSellBike: (String) -> Unit,
    onRefreshUsed: () -> Unit,
    onBuyLicense: (Int) -> Unit = {},
    onTestRide: (String) -> Unit = {},
    onDismissNotice: () -> Unit,
) {
    BackHandler(onBack = onBack)
    var tab by remember { mutableIntStateOf(0) } // 0 = Baru, 1 = Bekas, 2 = Jual

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NightBg)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            CleanTopBar(
                title = "DEALER MOTOR",
                coins = state.progress.coins,
                wins = state.progress.wins,
                losses = state.progress.losses,
                muted = state.progress.muted,
                onToggleMute = onToggleMute,
                onBack = onBack,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                listOf("MOTOR BARU", "MOTOR BEKAS", "JUAL MOTOR").forEachIndexed { idx, label ->
                    val sel = tab == idx
                    Surface(
                        onClick = { tab = idx },
                        shape = RoundedCornerShape(10.dp),
                        color = if (sel) SodiumAmber.copy(alpha = 0.22f) else NightSurfaceElevated,
                        border = BorderStroke(1.dp, if (sel) SodiumAmber else Color(0xFF334155)),
                        modifier = Modifier.testTag("dealer_tab_$idx"),
                    ) {
                        Text(label, color = if (sel) SodiumAmber else TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
                    }
                }
                if (tab == 1) {
                    Spacer(Modifier.weight(1f))
                    Surface(
                        onClick = onRefreshUsed,
                        shape = RoundedCornerShape(10.dp),
                        color = NightSurfaceElevated,
                        border = BorderStroke(1.dp, NitroCyan),
                    ) {
                        Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Refresh, contentDescription = "Refresh", tint = NitroCyan, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("ACAK ULANG", color = NitroCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            state.noticeMessage?.let { msg ->
                Surface(
                    onClick = onDismissNotice,
                    color = SodiumAmber.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, SodiumAmber),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
                ) {
                    Text(msg, color = SodiumAmber, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                }
            }

            when (tab) {
                0 -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 14.dp),
                    ) {
                        items(BikeCatalog.allBikes.indices.toList(), key = { BikeCatalog.allBikes[it].id }) { idx ->
                            val bike = BikeCatalog.allBikes[idx]
                            val owned = state.isOwned(bike.id)
                            val canAfford = state.progress.coins >= bike.price
                            DealerNewBikeRow(
                                bike = bike,
                                owned = owned,
                                canAfford = canAfford,
                                state = state,
                                onBuy = { onBuyNewBike(idx) },
                                onBuyLicense = onBuyLicense,
                                onTestRide = { onTestRide(bike.id) },
                            )
                        }
                    }
                }
                1 -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 14.dp),
                    ) {
                        items(state.progress.usedMarketListings, key = { it.id }) { listing ->
                            val bike = BikeCatalog.byId(listing.bikeId)
                            val colorOpt = bike.palette.getOrElse(listing.colorIndex) { bike.palette.first() }
                            val owned = listing.bikeId in state.progress.ownedBikeIds
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = NightSurfaceElevated,
                                border = BorderStroke(1.dp, Color(listing.condition.colorHex).copy(alpha = 0.65f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Box(Modifier.size(width = 112.dp, height = 64.dp)) {
                                        Canvas(Modifier.fillMaxSize()) {
                                            drawDetailedBike(bike, colorOpt, size.width * 0.5f, size.height * 0.90f, 0.58f, BikePose(showRider = false))
                                        }
                                    }
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(bike.name, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Black)
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            BadgeChip(listing.condition.label, Color(listing.condition.colorHex))
                                            BadgeChip("${bike.stockCc}cc", NitroCyan)
                                            if (bike.isSleepEngine) BadgeChip("REBAH FFA", Color(0xFFF43F5E))
                                        }
                                        Text("Harga baru: ${formatCoins(bike.price)} Koin", color = TextMuted, fontSize = 10.sp)
                                    }
                                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("${formatCoins(listing.askPrice)} Koin", color = CoinGold, fontSize = 13.sp, fontWeight = FontWeight.Black)
                                        Button(
                                            onClick = { onBuyUsedBike(listing) },
                                            enabled = !owned && state.progress.coins >= listing.askPrice,
                                            colors = ButtonDefaults.buttonColors(containerColor = TachGreen, contentColor = NightBg),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                        ) {
                                            Text(if (owned) "PUNYA" else "BELI", fontSize = 10.sp, fontWeight = FontWeight.Black)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    val ownedBikes = BikeCatalog.allBikes.filter { state.isOwned(it.id) }
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 14.dp),
                    ) {
                        items(ownedBikes, key = { it.id }) { bike ->
                            val cond = state.progress.conditionOf(bike.id)
                            val sellPrice = BikeCondition.sellValueFor(bike, state.upgradesOf(bike.id), cond)
                            val canSell = ownedBikes.size > 1
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = NightSurfaceElevated,
                                border = BorderStroke(1.dp, Color(0xFF334155)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Box(Modifier.size(width = 112.dp, height = 64.dp)) {
                                        Canvas(Modifier.fillMaxSize()) {
                                            drawDetailedBike(
                                                bike, state.colorOf(bike),
                                                size.width * 0.5f, size.height * 0.90f, 0.58f,
                                                BikePose(showRider = false, visualUpgrades = state.upgradesOf(bike.id).visualUpgradesFor(bike, custom = state.customOf(bike.id))),
                                            )
                                        }
                                    }
                                    Column(Modifier.weight(1f)) {
                                        Text(bike.name, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Black)
                                        Text("Kondisi: ${cond.label} • Oli: ${state.oilOf(bike.id)}%", color = TextMuted, fontSize = 10.sp)
                                    }
                                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("+${formatCoins(sellPrice)} Koin", color = CoinGold, fontSize = 13.sp, fontWeight = FontWeight.Black)
                                        Button(
                                            onClick = { onSellBike(bike.id) },
                                            enabled = canSell,
                                            colors = ButtonDefaults.buttonColors(containerColor = RedlineCrimson),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                        ) {
                                            Text(if (canSell) "JUAL" else "TERAKHIR", fontSize = 10.sp, fontWeight = FontWeight.Black)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DealerNewBikeRow(
    bike: BikeDefinition,
    owned: Boolean,
    canAfford: Boolean,
    state: MainUiState,
    onBuy: () -> Unit,
    onBuyLicense: (Int) -> Unit = {},
    onTestRide: () -> Unit = {},
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = NightSurfaceElevated,
        border = BorderStroke(1.dp, if (owned) TachGreen.copy(alpha = 0.6f) else Color(0xFF334155)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        // Dedicated clean layout: bike preview left | name + non-overlapping badges middle | price + button right!
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(Modifier.size(width = 112.dp, height = 64.dp)) {
                Canvas(Modifier.fillMaxSize()) {
                    drawDetailedBike(
                        bike = bike,
                        colorOption = state.colorOf(bike),
                        centerX = size.width * 0.5f,
                        groundY = size.height * 0.90f,
                        scale = 0.58f,
                        pose = BikePose(showRider = false),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = bike.name,
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    BadgeChip("${bike.stockCc}cc", NitroCyan)
                    BadgeChip(bike.transmission.label, Color(0xFF94A3B8))
                    if (bike.isSleepEngine) {
                        BadgeChip("REBAH FFA", Color(0xFFF43F5E))
                    }
                    if (bike.isTournamentReward) {
                        BadgeChip("HADIAH TURNAMEN", CoinGold)
                    }
                    if (bike.isBlackMarketOnly) {
                        BadgeChip("PASAR GELAP", Color(0xFFA855F7))
                    } else if (bike.requiredLicenseTier > 0) {
                        val unlocked = state.progress.unlockedLicenseLevel >= bike.requiredLicenseTier || owned
                        val req = com.example.data.LicenseCatalog.byLevel(bike.requiredLicenseTier)
                        BadgeChip(if (unlocked) "LISENSI OK" else req.name.take(18), if (unlocked) TachGreen else RedlineCrimson)
                    }
                }
                val licLockedText = if (!owned && !bike.isBlackMarketOnly && bike.requiredLicenseTier > 0 && state.progress.unlockedLicenseLevel < bike.requiredLicenseTier) {
                    val req = com.example.data.LicenseCatalog.byLevel(bike.requiredLicenseTier)
                    val repLeft = (req.reqReputation - state.progress.rivalWorkshop.playerReputation).coerceAtLeast(0)
                    "Butuh ${req.name} (bayar ${formatCoins(req.coinPrice)} ATAU Rep -$repLeft lagi)"
                } else {
                    "Top ${bike.baseTopSpeedKmh.toInt()} km/j • ${bike.tagline}"
                }
                Text(
                    text = licLockedText,
                    color = if (!owned && bike.requiredLicenseTier > state.progress.unlockedLicenseLevel) SodiumAmber else TextMuted,
                    fontSize = 9.5.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            // Right column strictly separated from badges -> ZERO overlap!
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.width(126.dp),
            ) {
                val licLocked = !owned && !bike.isBlackMarketOnly && state.progress.unlockedLicenseLevel < bike.requiredLicenseTier
                val riddenOnce = bike.id in state.progress.v7.testRiddenBikeIds
                Text(
                    text = when {
                        owned -> "DIMILIKI"
                        bike.isBlackMarketOnly -> "PASAR GELAP"
                        bike.isTournamentReward -> "TURNAMEN"
                        bike.price == 0 -> "GRATIS"
                        else -> "${formatCoins(bike.price)} Koin"
                    },
                    color = if (owned) TachGreen else if (bike.isBlackMarketOnly) Color(0xFFD8B4FE) else CoinGold,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                )
                if (licLocked) {
                    val req = com.example.data.LicenseCatalog.byLevel(bike.requiredLicenseTier)
                    Button(
                        onClick = { onBuyLicense(bike.requiredLicenseTier) },
                        enabled = state.progress.coins >= req.coinPrice,
                        colors = ButtonDefaults.buttonColors(containerColor = CoinGold, contentColor = NightBg),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("dealer_buy_lic_${bike.id}"),
                    ) { Text("BELI LISENSI", fontSize = 9.sp, fontWeight = FontWeight.Black) }
                    if (!riddenOnce) {
                        OutlinedButton(
                            onClick = onTestRide,
                            border = BorderStroke(1.dp, NitroCyan),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("dealer_testride_${bike.id}"),
                        ) { Text("TEST RIDE 1×", fontSize = 9.sp, color = NitroCyan, fontWeight = FontWeight.Bold) }
                    }
                } else {
                    Button(
                        onClick = onBuy,
                        enabled = owned || (!bike.isTournamentReward && !bike.isBlackMarketOnly && canAfford),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (owned) Color(0xFF1E293B) else TachGreen,
                            contentColor = if (owned) TachGreen else NightBg,
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(
                            text = when {
                                owned -> "PAKAI"
                                bike.isBlackMarketOnly -> "GELAP"
                                bike.isTournamentReward -> "TERKUNCI"
                                else -> "BELI"
                            },
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BadgeChip(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(5.dp),
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(0.8.dp, color.copy(alpha = 0.7f)),
    ) {
        Text(
            text = text,
            color = color,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
        )
    }
}
