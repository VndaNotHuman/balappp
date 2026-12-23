package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.BikeCatalog
import com.example.data.BikeColorOption
import com.example.data.BikeDefinition
import com.example.data.BikeVisualUpgrades
import com.example.data.RaceDistance
import com.example.data.RaceMode
import com.example.data.WeatherSelection
import com.example.ui.MainUiState
import com.example.ui.canvas.BikePose
import com.example.ui.canvas.drawDetailedBike
import com.example.ui.formatCoins
import com.example.ui.theme.CoinGold
import com.example.ui.theme.NightBg
import com.example.ui.theme.NightBorder
import com.example.ui.theme.NightSurface
import com.example.ui.theme.NightSurfaceElevated
import com.example.ui.theme.NitroCyan
import com.example.ui.theme.SodiumAmber
import com.example.ui.theme.TachGreen
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.sin

@Composable
fun GarageScreen(
    uiState: MainUiState,
    onBikePageChanged: (Int) -> Unit,
    onSelectColor: (BikeDefinition, Int) -> Unit,
    onSelectDistance: (RaceDistance) -> Unit,
    onSelectWeather: (WeatherSelection) -> Unit,
    onRedeemCode: (String) -> Unit,
    onBuyOrEquip: () -> Unit,
    onOpenWorkshop: (Int) -> Unit,
    onOpenCareer: () -> Unit,
    onOpenTournament: () -> Unit,
    onOpenMarket: () -> Unit,
    onOpenTeam: () -> Unit,
    onOpenPhotoMode: () -> Unit,
    onStartTeam2v2: () -> Unit,
    onStartRace: (RaceMode) -> Unit,
    onToggleMute: () -> Unit,
    onClearNotice: () -> Unit,
) {
    val bikes = BikeCatalog.allBikes
    val pagerState = rememberPagerState(
        initialPage = uiState.browsingBikeIndex.coerceIn(0, bikes.lastIndex),
        pageCount = { bikes.size },
    )
    val scope = rememberCoroutineScope()

    var coinTapCount by remember { mutableIntStateOf(0) }
    var showCodeDialog by remember { mutableStateOf(false) }
    var codeInput by remember { mutableStateOf("") }

    LaunchedEffect(pagerState.currentPage) { onBikePageChanged(pagerState.currentPage) }
    LaunchedEffect(uiState.noticeMessage) {
        if (uiState.noticeMessage != null) { delay(2200); onClearNotice() }
    }

    val bike = uiState.browsingBike
    val isOwned = uiState.isOwned(bike.id)
    val isEquipped = uiState.progress.selectedBikeId == bike.id
    val upgrades = uiState.upgradesOf(bike.id)
    val donorBike = uiState.progress.swappedEngineBikeOf(bike.id)
    val engBike = donorBike ?: bike
    val condition = uiState.progress.conditionOf(bike.id)
    val activeFuel = uiState.progress.equippedFuelOf(bike.id)
    val activeJockey = uiState.progress.activeJockey
    val stats = uiState.effectiveStatsOf(bike)
    val selectedDistance = uiState.selectedDistance
    val hasGhost = uiState.progress.ghostFor(bike.id, selectedDistance) != null
    val specLabel = upgrades.displaySpecLabel(engBike)
    val unclaimedMissions = uiState.unclaimedDailyMissionsCount

    val idleTransition = rememberInfiniteTransition(label = "garage_idle")
    val idlePhase by idleTransition.animateFloat(
        initialValue = 0f, targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "phase",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF070A12), Color(0xFF0E1525), Color(0xFF0A0D16))))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Header
            Row(
                modifier = Modifier.fillMaxWidth().height(40.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                ) {
                    Surface(color = SodiumAmber, shape = RoundedCornerShape(7.dp)) {
                        Text("BALAP MALAM", color = Color(0xFF1A1000), fontWeight = FontWeight.Black, fontSize = 10.5.sp, modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp))
                    }
                    Surface(
                        color = Color(0xFF1F2B44),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .border(1.dp, NitroCyan.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onOpenCareer() }
                            .testTag("garage_career_button"),
                    ) {
                        Text("KARIR", fontSize = 9.5.sp, fontWeight = FontWeight.Black, color = NitroCyan, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                    }
                    Surface(
                        color = Color(0xFF281F3D),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .border(1.dp, CoinGold.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onOpenTournament() }
                            .testTag("garage_tournament_button"),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)) {
                            Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = CoinGold, modifier = Modifier.size(11.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("TURNAMEN", fontSize = 9.5.sp, fontWeight = FontWeight.Black, color = CoinGold)
                        }
                    }
                    // Team & Daily Missions button with unclaimed badge
                    Box {
                        Surface(
                            color = Color(0xFF142A27),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .border(1.dp, TachGreen.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onOpenTeam() }
                                .testTag("garage_team_button"),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)) {
                                Icon(Icons.Default.Groups, contentDescription = null, tint = TachGreen, modifier = Modifier.size(12.dp))
                                Spacer(Modifier.width(3.dp))
                                Text("TIM", fontSize = 9.5.sp, fontWeight = FontWeight.Black, color = TachGreen)
                            }
                        }
                        if (unclaimedMissions > 0) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFFF1744))
                                    .border(1.dp, Color.White, CircleShape),
                            ) {
                                Text(
                                    text = if (unclaimedMissions > 9) "9+" else "$unclaimedMissions",
                                    fontSize = 7.5.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color.White,
                                )
                            }
                        }
                    }
                    Surface(
                        color = Color(0xFF2D2214),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .border(1.dp, SodiumAmber.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onOpenMarket() }
                            .testTag("garage_market_button"),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)) {
                            Icon(Icons.Default.Storefront, contentDescription = null, tint = SodiumAmber, modifier = Modifier.size(12.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("PASAR", fontSize = 9.5.sp, fontWeight = FontWeight.Black, color = SodiumAmber)
                        }
                    }
                    Surface(
                        color = Color(0xFF1E293B),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .border(1.dp, Color(0xFF94A3B8).copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onOpenPhotoMode() }
                            .testTag("garage_photo_button"),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)) {
                            Icon(Icons.Default.CameraAlt, contentDescription = null, tint = Color.White, modifier = Modifier.size(11.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("FOTO", fontSize = 9.5.sp, fontWeight = FontWeight.Black, color = Color.White)
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    CoinBadge(
                        coins = uiState.progress.coins,
                        modifier = Modifier
                            .clickable {
                                coinTapCount++
                                if (coinTapCount >= 7) { coinTapCount = 0; codeInput = ""; showCodeDialog = true }
                            }
                            .testTag("garage_coin_badge"),
                    )
                    IconButton(onClick = onToggleMute, modifier = Modifier.testTag("mute_button")) {
                        Icon(
                            imageVector = if (uiState.progress.muted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = stringResource(R.string.cd_mute_toggle),
                            tint = if (uiState.progress.muted) TextSecondary else SodiumAmber,
                        )
                    }
                }
            }

            Spacer(Modifier.height(5.dp))

            Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                // LEFT: Showroom Showcase with live customization & upgrades
                Box(
                    modifier = Modifier
                        .weight(1.30f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Brush.verticalGradient(listOf(Color(0xFF0E1629), Color(0xFF151E33), Color(0xFF0B0F1A))))
                        .border(1.dp, NightBorder, RoundedCornerShape(16.dp)),
                ) {
                    HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                        val pageBike = bikes[page]
                        val pageOwned = uiState.isOwned(pageBike.id)
                        val pageColor = uiState.colorOf(pageBike)
                        val pageVisuals = uiState.upgradesOf(pageBike.id).visualUpgradesFor(
                            bike = pageBike,
                            custom = uiState.customOf(pageBike.id),
                            teamNameSticker = uiState.progress.teamName,
                        )
                        Box(modifier = Modifier.fillMaxSize()) {
                            ShowroomBikeCanvas(
                                bike = pageBike,
                                colorOption = pageColor,
                                idlePhase = idlePhase,
                                isLocked = !pageOwned,
                                visualUpgrades = pageVisuals,
                                modifier = Modifier.fillMaxSize(),
                            )
                            if (!pageOwned) {
                                Surface(
                                    color = Color(0xCC090D16),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.align(Alignment.TopEnd).padding(10.dp).border(1.dp, CoinGold.copy(alpha = 0.6f), RoundedCornerShape(10.dp)),
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)) {
                                        Icon(Icons.Default.Lock, contentDescription = stringResource(R.string.cd_lock), tint = CoinGold, modifier = Modifier.size(13.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = if (pageBike.isTournamentReward) "HADIAH TURNAMEN" else "${formatCoins(pageBike.price)} Koin",
                                            color = CoinGold,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 10.sp,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Bike name + CC + Swap / 2-TAK / REBAH / LANGKA / Condition badges
                    Column(modifier = Modifier.align(Alignment.TopStart).padding(11.dp)) {
                        val displayBikeName = if (donorBike != null) "${bike.shortName} Swap ${donorBike.swapCode}" else bike.name
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(displayBikeName, fontSize = 15.5.sp, fontWeight = FontWeight.Black, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Surface(color = Color(0x33FFB020), shape = RoundedCornerShape(6.dp)) {
                                Text("${stats.effectiveCc}cc", fontSize = 9.5.sp, fontWeight = FontWeight.Black, color = SodiumAmber, modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp))
                            }
                            if (engBike.isTwoStroke) {
                                Surface(color = Color(0x33A855F7), shape = RoundedCornerShape(6.dp)) {
                                    Text("2-TAK", fontSize = 8.5.sp, fontWeight = FontWeight.Black, color = Color(0xFFE9D5FF), modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp))
                                }
                            }
                            if (bike.isSleepEngine) {
                                Surface(color = Color(0x33FF5252), shape = RoundedCornerShape(6.dp)) {
                                    Text("REBAH • FFA", fontSize = 8.5.sp, fontWeight = FontWeight.Black, color = Color(0xFFFF8AA0), modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp))
                                }
                            }
                            if (bike.isTournamentReward) {
                                Surface(color = Color(0x44FFD54F), shape = RoundedCornerShape(6.dp)) {
                                    Text("LANGKA", fontSize = 8.5.sp, fontWeight = FontWeight.Black, color = CoinGold, modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp))
                                }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(
                                text = "${engBike.transmission.label} • ${bike.tagline}",
                                fontSize = 10.sp,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (isOwned) {
                                val condCol = Color(condition.colorHex)
                                Surface(color = condCol.copy(alpha = 0.2f), shape = RoundedCornerShape(5.dp)) {
                                    Text(condition.label, fontSize = 8.5.sp, fontWeight = FontWeight.Black, color = condCol, modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp))
                                }
                            }
                        }
                    }

                    IconButton(
                        onClick = { if (pagerState.currentPage > 0) scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) } },
                        enabled = pagerState.currentPage > 0,
                        modifier = Modifier.align(Alignment.CenterStart).padding(2.dp).testTag("prev_bike_button"),
                    ) {
                        Surface(color = Color(0xAA0F172A), shape = CircleShape, modifier = Modifier.size(32.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = stringResource(R.string.cd_prev_bike), tint = if (pagerState.currentPage > 0) Color.White else Color.Gray.copy(alpha = 0.4f))
                            }
                        }
                    }

                    IconButton(
                        onClick = { if (pagerState.currentPage < bikes.lastIndex) scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) } },
                        enabled = pagerState.currentPage < bikes.lastIndex,
                        modifier = Modifier.align(Alignment.CenterEnd).padding(2.dp).testTag("next_bike_button"),
                    ) {
                        Surface(color = Color(0xAA0F172A), shape = CircleShape, modifier = Modifier.size(32.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = stringResource(R.string.cd_next_bike), tint = if (pagerState.currentPage < bikes.lastIndex) Color.White else Color.Gray.copy(alpha = 0.4f))
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Warna:", fontSize = 10.sp, color = TextSecondary)
                            Spacer(Modifier.width(4.dp))
                            bike.palette.forEachIndexed { idx, opt ->
                                val selected = idx == uiState.colorIndexOf(bike)
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(opt.primaryColor)
                                        .border(if (selected) 2.5.dp else 1.dp, if (selected) Color.White else Color.White.copy(alpha = 0.28f), CircleShape)
                                        .clickable { onSelectColor(bike, idx) }
                                        .testTag("color_swatch_$idx"),
                                )
                            }
                        }
                        Text("${pagerState.currentPage + 1}/${bikes.size}", fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = SodiumAmber)
                    }
                }

                // RIGHT: Scrollable Stats + All 5 Records + Weather | PINNED Mode & Race Buttons!
                Surface(
                    color = NightSurface,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1.08f).fillMaxHeight().border(1.dp, NightBorder, RoundedCornerShape(16.dp)),
                ) {
                    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 11.dp, vertical = 8.dp)) {
                        Column(
                            modifier = Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("$specLabel • ${stats.effectiveCc}cc", color = SodiumAmber, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
                                Text("Menang: ${uiState.progress.wins} • Kalah: ${uiState.progress.losses}", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
                            }
                            // Compact Team / Jockey / Fuel / RPM strip
                            Surface(
                                color = NightBg,
                                shape = RoundedCornerShape(7.dp),
                                modifier = Modifier.fillMaxWidth().border(1.dp, NightBorder.copy(alpha = 0.7f), RoundedCornerShape(7.dp)),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 7.dp, vertical = 3.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "${uiState.progress.teamName} • ${activeJockey.name} (${activeJockey.weightKg}kg) • ${activeFuel.shortLabel}",
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = NitroCyan,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = "Limit ${formatCoins(stats.rpmLimit)}",
                                        fontSize = 8.5.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        color = TextSecondary,
                                    )
                                }
                            }
                            StatBarRow("Top Speed", "${stats.topSpeedKmh.toInt()} km/j", ((stats.topSpeedKmh - 80f) / 185f).coerceIn(0.08f, 1f), NitroCyan)
                            StatBarRow("Akselerasi", "${(stats.accelRating * 32).toInt()}", (stats.accelRating / 4.2f).coerceIn(0.08f, 1f), TachGreen)
                            StatBarRow("Tenaga", "${"%.1f".format(stats.powerHp)} HP", (stats.powerHp / 65f).coerceIn(0.08f, 1f), SodiumAmber)

                            // Distance Selector + Best Time Records for ALL 5 distances!
                            Text("REKOR & JARAK", fontSize = 9.sp, fontWeight = FontWeight.Black, color = TextSecondary, modifier = Modifier.padding(top = 2.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                RaceDistance.entries.forEach { dist ->
                                    val active = dist == selectedDistance
                                    val rec = uiState.progress.bestTimeFor(bike.id, dist)
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(if (active) NitroCyan else NightBg)
                                            .border(1.dp, if (active) NitroCyan else NightBorder, RoundedCornerShape(7.dp))
                                            .clickable { onSelectDistance(dist) }
                                            .padding(vertical = 4.dp)
                                            .testTag("garage_dist_${dist.key}"),
                                    ) {
                                        Text(dist.label, fontSize = 9.5.sp, fontWeight = FontWeight.Black, color = if (active) Color(0xFF001C26) else Color.White)
                                        Text(
                                            text = rec?.let { "%.2fs".format(it) } ?: "--",
                                            fontSize = 8.sp,
                                            fontFamily = FontFamily.Monospace,
                                            color = if (active) Color(0xFF001C26) else if (rec != null) TachGreen else TextSecondary,
                                        )
                                    }
                                }
                            }

                            // Weather Selector (Acak / Cerah / Hujan / Kabut)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("Cuaca:", fontSize = 9.sp, color = TextSecondary, fontWeight = FontWeight.Bold)
                                WeatherSelection.entries.forEach { w ->
                                    val active = uiState.progress.weatherSelection == w
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(26.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(if (active) Color(0xFF334155) else NightBg)
                                            .border(1.dp, if (active) NitroCyan else NightBorder, RoundedCornerShape(6.dp))
                                            .clickable { onSelectWeather(w) },
                                    ) {
                                        Text(w.label, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = if (active) NitroCyan else TextSecondary)
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(6.dp))

                        // PINNED ALWAYS-VISIBLE ACTION BUTTONS (never clipped!)
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            if (!isOwned) {
                                Button(
                                    onClick = onBuyOrEquip,
                                    modifier = Modifier.fillMaxWidth().height(40.dp).testTag("buy_bike_button"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (bike.isTournamentReward) Color(0xFF3B2E58) else CoinGold,
                                        contentColor = if (bike.isTournamentReward) CoinGold else Color(0xFF1B1200),
                                    ),
                                    shape = RoundedCornerShape(9.dp),
                                ) {
                                    if (!bike.isTournamentReward) {
                                        Icon(Icons.Default.MonetizationOn, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                    }
                                    Text(
                                        text = if (bike.isTournamentReward) "MENANGKAN TURNAMEN" else "BELI ${formatCoins(bike.price)} KOIN",
                                        fontWeight = FontWeight.Black,
                                        fontSize = 11.sp,
                                    )
                                }
                            } else {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    OutlinedButton(
                                        onClick = { onOpenWorkshop(pagerState.currentPage) },
                                        modifier = Modifier.weight(1f).height(40.dp).testTag("open_workshop_button"),
                                        shape = RoundedCornerShape(9.dp),
                                    ) {
                                        Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(13.dp), tint = NitroCyan)
                                        Spacer(Modifier.width(3.dp))
                                        Text("BENGKEL", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 10.sp)
                                    }
                                    if (!isEquipped) {
                                        Button(
                                            onClick = onBuyOrEquip,
                                            modifier = Modifier.weight(0.7f).height(40.dp).testTag("equip_bike_button"),
                                            colors = ButtonDefaults.buttonColors(containerColor = TachGreen, contentColor = Color(0xFF002111)),
                                            shape = RoundedCornerShape(9.dp),
                                        ) {
                                            Text("PAKAI", fontWeight = FontWeight.Black, fontSize = 10.sp)
                                        }
                                    } else {
                                        Surface(
                                            color = Color(0x2200E676),
                                            shape = RoundedCornerShape(9.dp),
                                            modifier = Modifier.weight(0.7f).height(40.dp).border(1.dp, TachGreen.copy(alpha = 0.55f), RoundedCornerShape(9.dp)),
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = TachGreen, modifier = Modifier.size(13.dp))
                                                Spacer(Modifier.width(2.dp))
                                                Text("DIPAKAI", color = TachGreen, fontWeight = FontWeight.ExtraBold, fontSize = 9.5.sp)
                                            }
                                        }
                                    }
                                }
                            }

                            // Mode Quick Launch Strip: Street | Official Drag | FFA | 2v2 | Ghost
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Button(
                                    onClick = { onStartRace(RaceMode.QUICK_RACE) },
                                    contentPadding = PaddingValues(horizontal = 4.dp),
                                    modifier = Modifier.weight(1.22f).height(44.dp).testTag("start_race_button"),
                                    colors = ButtonDefaults.buttonColors(containerColor = SodiumAmber, contentColor = Color(0xFF1A1000)),
                                    shape = RoundedCornerShape(9.dp),
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Text("GAS", fontWeight = FontWeight.Black, fontSize = 10.5.sp, maxLines = 1)
                                }
                                Button(
                                    onClick = { onStartRace(RaceMode.OFFICIAL_DRAG) },
                                    contentPadding = PaddingValues(horizontal = 4.dp),
                                    modifier = Modifier.weight(0.95f).height(44.dp).testTag("start_official_drag_button"),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0EA5E9), contentColor = Color(0xFF001C26)),
                                    shape = RoundedCornerShape(9.dp),
                                ) {
                                    Text("RESMI", fontWeight = FontWeight.Black, fontSize = 9.5.sp, maxLines = 1)
                                }
                                Button(
                                    onClick = { onStartRace(RaceMode.FFA_CLASS) },
                                    contentPadding = PaddingValues(horizontal = 4.dp),
                                    modifier = Modifier.weight(0.8f).height(44.dp).testTag("start_ffa_button"),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEC4899), contentColor = Color.White),
                                    shape = RoundedCornerShape(9.dp),
                                ) {
                                    Text("FFA", fontWeight = FontWeight.Black, fontSize = 9.5.sp, maxLines = 1)
                                }
                                Button(
                                    onClick = onStartTeam2v2,
                                    contentPadding = PaddingValues(horizontal = 4.dp),
                                    modifier = Modifier.weight(0.8f).height(44.dp).testTag("start_team_2v2_button"),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981), contentColor = Color(0xFF002111)),
                                    shape = RoundedCornerShape(9.dp),
                                ) {
                                    Text("2v2", fontWeight = FontWeight.Black, fontSize = 9.5.sp, maxLines = 1)
                                }
                                Button(
                                    onClick = { onStartRace(RaceMode.GHOST) },
                                    contentPadding = PaddingValues(horizontal = 4.dp),
                                    modifier = Modifier.weight(0.92f).height(44.dp).testTag("start_ghost_button"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (hasGhost) Color(0xFF1E3A5F) else NightSurfaceElevated,
                                        contentColor = if (hasGhost) NitroCyan else TextSecondary,
                                    ),
                                    shape = RoundedCornerShape(9.dp),
                                ) {
                                    Text("GHOST", fontWeight = FontWeight.Black, fontSize = 9.sp, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Silent secret code dialog (NO code hint shown anywhere in UI!)
        if (showCodeDialog) {
            AlertDialog(
                onDismissRequest = { showCodeDialog = false },
                title = { Text("Masukkan Kode", fontWeight = FontWeight.Bold) },
                text = {
                    OutlinedTextField(
                        value = codeInput,
                        onValueChange = { codeInput = it },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("secret_code_input"),
                    )
                },
                confirmButton = {
                    Button(
                        onClick = { onRedeemCode(codeInput); showCodeDialog = false; codeInput = "" },
                        modifier = Modifier.testTag("secret_code_submit"),
                    ) { Text("OK") }
                },
                dismissButton = {
                    TextButton(onClick = { showCodeDialog = false }) { Text("Batal") }
                },
            )
        }

        AnimatedVisibility(
            visible = uiState.noticeMessage != null,
            enter = fadeIn(), exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp),
        ) {
            uiState.noticeMessage?.let { msg ->
                Surface(
                    color = Color(0xEE1A2235),
                    shape = RoundedCornerShape(99.dp),
                    modifier = Modifier.border(1.dp, SodiumAmber.copy(alpha = 0.7f), RoundedCornerShape(99.dp)),
                ) {
                    Text(msg, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                }
            }
        }
    }
}

@Composable
fun ShowroomBikeCanvas(
    bike: BikeDefinition,
    colorOption: BikeColorOption,
    idlePhase: Float,
    isLocked: Boolean = false,
    visualUpgrades: BikeVisualUpgrades = BikeVisualUpgrades(),
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val groundY = h * 0.76f
        val scale = (h / 178f).coerceIn(0.95f, 1.85f)
        drawRect(Brush.radialGradient(listOf(Color(0x33FFB020), Color(0x1100E5FF), Color.Transparent), Offset(w * 0.50f, h * 0.42f), w * 0.46f), size = Size(w, h))
        drawRect(Brush.verticalGradient(listOf(Color(0xFF1A2234), Color(0xFF0C101A)), startY = groundY - 4f, endY = h), topLeft = Offset(0f, groundY - 4f), size = Size(w, h - groundY + 4f))
        drawOval(colorOption.primaryColor.copy(alpha = if (isLocked) 0.12f else 0.25f), Offset(w * 0.20f, groundY - 12f), Size(w * 0.60f, 24f))
        val bounce = sin(idlePhase * 3f) * 1.4f
        drawDetailedBike(
            bike = bike, colorOption = colorOption, centerX = w * 0.50f, groundY = groundY + bounce, scale = scale,
            pose = BikePose(wheelAngleRad = 0f, wheelieAngleDeg = 0f, riderLean = 0.15f, showHeadlightBeam = !isLocked, showRider = false, visualUpgrades = visualUpgrades),
        )
    }
}

@Composable
fun CoinBadge(coins: Int, modifier: Modifier = Modifier) {
    Surface(
        color = Color(0xFF2B1F04),
        shape = RoundedCornerShape(99.dp),
        modifier = modifier.border(1.dp, CoinGold.copy(alpha = 0.65f), RoundedCornerShape(99.dp)),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) {
            Icon(Icons.Default.MonetizationOn, contentDescription = stringResource(R.string.cd_coin), tint = CoinGold, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text(formatCoins(coins), color = CoinGold, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black, fontSize = 11.sp)
        }
    }
}

@Composable
fun StatBarRow(label: String, valueText: String, progress: Float, barColor: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, fontSize = 10.sp, color = TextSecondary, fontWeight = FontWeight.SemiBold)
            Text(valueText, fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.ExtraBold, color = Color.White)
        }
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            color = barColor, trackColor = NightBg,
            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(99.dp)),
        )
    }
}
