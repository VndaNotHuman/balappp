package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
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
import androidx.compose.ui.geometry.CornerRadius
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
import com.example.data.OilServiceHelper
import com.example.data.RaceDistance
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
    onBack: () -> Unit,
    onBikePageChanged: (Int) -> Unit,
    onSelectColor: (BikeDefinition, Int) -> Unit,
    onSelectDistance: (RaceDistance) -> Unit,
    onSelectWeather: (WeatherSelection) -> Unit,
    onRedeemCode: (String) -> Unit,
    onBuyOrEquip: () -> Unit,
    onOpenWorkshop: (Int) -> Unit,
    onOpenDealer: () -> Unit,
    onOpenPhotoMode: () -> Unit,
    onOpenBasecamp: () -> Unit = {},
    onBuyLicense: (Int) -> Unit = {},
    onToggleMute: () -> Unit,
    onClearNotice: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val bikes = BikeCatalog.allBikes
    val pagerState = rememberPagerState(
        initialPage = uiState.browsingBikeIndex.coerceIn(0, bikes.lastIndex),
        pageCount = { bikes.size },
    )
    val scope = rememberCoroutineScope()

    var coinTapCount by remember { mutableIntStateOf(0) }
    var showCodeDialog by remember { mutableStateOf(false) }
    var showLicenseDialog by remember { mutableStateOf(false) }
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
    val oilPct = uiState.oilOf(bike.id)
    val oilLabel = OilServiceHelper.labelFor(oilPct)
    val oilColor = Color(OilServiceHelper.colorHexFor(oilPct))
    val activeFuel = uiState.progress.equippedFuelOf(bike.id)
    val stats = uiState.effectiveStatsOf(bike)
    val selectedDistance = uiState.selectedDistance
    val specLabel = upgrades.displaySpecLabel(engBike)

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
            // Clean focused top bar: Back | BALAP MALAM • GARASI | Win/Loss | Coins | Mute
            Row(
                modifier = Modifier.fillMaxWidth().height(42.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        onClick = onBack,
                        color = NightSurfaceElevated,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .border(1.dp, NightBorder, RoundedCornerShape(10.dp))
                            .testTag("garage_back_button"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("MENU", color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.Black)
                        }
                    }
                    Text("GARASI", color = SodiumAmber, fontWeight = FontWeight.Black, fontSize = 17.sp, letterSpacing = 1.sp)
                    Surface(
                        color = Color(0xFF1E293B),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .border(1.dp, Color(0xFF64748B).copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onOpenPhotoMode() }
                            .testTag("garage_photo_button"),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)) {
                            Icon(Icons.Default.CameraAlt, contentDescription = "Mode Foto", tint = Color.White, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("FOTO", fontSize = 10.sp, fontWeight = FontWeight.Black, color = Color.White)
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        color = NightSurfaceElevated,
                        shape = RoundedCornerShape(99.dp),
                        modifier = Modifier.border(1.dp, NightBorder, RoundedCornerShape(99.dp)),
                    ) {
                        Text(
                            text = "Menang: ${uiState.progress.wins} • Kalah: ${uiState.progress.losses}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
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

            Spacer(Modifier.height(6.dp))

            Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                // LEFT: Larger clean Showroom Showcase (NO team sticker on bike!)
                Box(
                    modifier = Modifier
                        .weight(1.38f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Brush.verticalGradient(listOf(Color(0xFF0C1425), Color(0xFF131D32), Color(0xFF0A0F1A))))
                        .border(1.dp, NightBorder, RoundedCornerShape(16.dp)),
                ) {
                    HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                        val pageBike = bikes[page]
                        val pageOwned = uiState.isOwned(pageBike.id)
                        val pageColor = uiState.colorOf(pageBike)
                        val pageVisuals = uiState.upgradesOf(pageBike.id).visualUpgradesFor(
                            bike = pageBike,
                            custom = uiState.customOf(pageBike.id),
                            teamNameSticker = "",
                            sponsorStickerText = uiState.progress.activeSponsorSticker(),
                            frameMod = uiState.progress.frameModOf(pageBike.id),
                            restorationStage = uiState.progress.restorationStageOf(pageBike.id),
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

                    // Plain UI Bike Name + Team Name + Badges (NO sticker painted on body!)
                    Column(modifier = Modifier.align(Alignment.TopStart).padding(12.dp)) {
                        val displayBikeName = if (donorBike != null) "${bike.shortName} Swap ${donorBike.swapCode}" else bike.name
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(displayBikeName, fontSize = 16.sp, fontWeight = FontWeight.Black, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                            if (BikeCatalog.isSmuggledFamily(bike.id) || bike.isBlackMarketOnly) {
                                Surface(color = Color(0x44EF4444), shape = RoundedCornerShape(6.dp)) {
                                    Text("TANPA SURAT", fontSize = 8.5.sp, fontWeight = FontWeight.Black, color = Color(0xFFFF8AA0), modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp))
                                }
                            }
                            if (bike.isBigBike) {
                                Surface(color = Color(0x44A855F7), shape = RoundedCornerShape(6.dp)) {
                                    Text(bike.classTier.label, fontSize = 8.5.sp, fontWeight = FontWeight.Black, color = Color(0xFFE9D5FF), modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp))
                                }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Tim: ${uiState.progress.teamName.ifBlank { "Tim Malam" }}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = NitroCyan,
                            )
                            Text("•", color = TextSecondary, fontSize = 10.sp)
                            Text(
                                text = bike.transmission.label,
                                fontSize = 10.sp,
                                color = TextSecondary,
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
                        Surface(color = Color(0xAA0F172A), shape = CircleShape, modifier = Modifier.size(34.dp)) {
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
                        Surface(color = Color(0xAA0F172A), shape = CircleShape, modifier = Modifier.size(34.dp)) {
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

                // RIGHT: Focused Specs + Oil Bar + Records + Weather + Equip/Workshop/Dealer buttons
                Surface(
                    color = NightSurface,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(0.98f).fillMaxHeight().border(1.dp, NightBorder, RoundedCornerShape(16.dp)),
                ) {
                    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Column(
                            modifier = Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("$specLabel • ${stats.effectiveCc}cc", color = SodiumAmber, fontWeight = FontWeight.Black, fontSize = 12.sp)
                                Text("Limit ${formatCoins(stats.rpmLimit)}", fontSize = 9.5.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = NitroCyan)
                            }
                            Text(
                                text = "BBM: ${activeFuel.shortLabel} • Knalpot: ${uiState.customOf(bike.id).exhaustBrand.displayName}",
                                fontSize = 9.5.sp,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )

                            StatBarRow("Top Speed", "${stats.topSpeedKmh.toInt()} km/j", ((stats.topSpeedKmh - 80f) / 185f).coerceIn(0.08f, 1f), NitroCyan)
                            StatBarRow("Akselerasi", "${(stats.accelRating * 32).toInt()}", (stats.accelRating / 4.2f).coerceIn(0.08f, 1f), TachGreen)
                            StatBarRow("Tenaga", "${"%.1f".format(stats.powerHp)} HP", (stats.powerHp / 65f).coerceIn(0.08f, 1f), SodiumAmber)

                            // Periodic Oil Condition Bar
                            if (isOwned) {
                                StatBarRow("Oli Mesin ($oilLabel)", "$oilPct%", oilPct / 100f, oilColor)
                            }

                            Text("REKOR JARAK", fontSize = 9.sp, fontWeight = FontWeight.Black, color = TextSecondary, modifier = Modifier.padding(top = 3.dp))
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
                                        Text(dist.label, fontSize = 9.sp, fontWeight = FontWeight.Black, color = if (active) Color(0xFF001C26) else Color.White)
                                        Text(
                                            text = rec?.let { "%.2fs".format(it) } ?: "--",
                                            fontSize = 8.sp,
                                            fontFamily = FontFamily.Monospace,
                                            color = if (active) Color(0xFF001C26) else if (rec != null) TachGreen else TextSecondary,
                                        )
                                    }
                                }
                            }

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

                        Spacer(Modifier.height(8.dp))

                        // Focused Garage Actions ONLY (no race modes crammed in here!)
                        if (!isOwned) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Button(
                                    onClick = onBuyOrEquip,
                                    modifier = Modifier.weight(1.3f).height(46.dp).testTag("buy_bike_button"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (bike.isTournamentReward) Color(0xFF3B2E58) else CoinGold,
                                        contentColor = if (bike.isTournamentReward) CoinGold else Color(0xFF1B1200),
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                ) {
                                    Text(
                                        text = if (bike.isTournamentReward) "TURNAMEN" else "BELI ${formatCoins(bike.price)}",
                                        fontWeight = FontWeight.Black,
                                        fontSize = 11.sp,
                                    )
                                }
                                OutlinedButton(
                                    onClick = onOpenDealer,
                                    modifier = Modifier.weight(0.9f).height(46.dp).testTag("garage_dealer_button"),
                                    shape = RoundedCornerShape(10.dp),
                                ) {
                                    Icon(Icons.Default.Storefront, contentDescription = null, modifier = Modifier.size(14.dp), tint = SodiumAmber)
                                    Spacer(Modifier.width(4.dp))
                                    Text("DEALER", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Black)
                                }
                            }
                        } else {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (!isEquipped) {
                                    Button(
                                        onClick = onBuyOrEquip,
                                        modifier = Modifier.weight(1f).height(46.dp).testTag("equip_bike_button"),
                                        colors = ButtonDefaults.buttonColors(containerColor = TachGreen, contentColor = Color(0xFF002111)),
                                        shape = RoundedCornerShape(10.dp),
                                    ) {
                                        Text("PAKAI MOTOR", fontWeight = FontWeight.Black, fontSize = 11.sp)
                                    }
                                } else {
                                    Surface(
                                        color = Color(0x2200E676),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f).height(46.dp).border(1.dp, TachGreen.copy(alpha = 0.6f), RoundedCornerShape(10.dp)),
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = TachGreen, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("DIPAKAI", color = TachGreen, fontWeight = FontWeight.Black, fontSize = 11.sp)
                                        }
                                    }
                                }
                                OutlinedButton(
                                    onClick = { onOpenWorkshop(pagerState.currentPage) },
                                    modifier = Modifier.weight(1f).height(46.dp).testTag("open_workshop_button"),
                                    shape = RoundedCornerShape(10.dp),
                                ) {
                                    Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(15.dp), tint = NitroCyan)
                                    Spacer(Modifier.width(4.dp))
                                    Text("BENGKEL", color = Color.White, fontWeight = FontWeight.Black, fontSize = 11.sp)
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            OutlinedButton(
                                onClick = onOpenBasecamp,
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("garage_basecamp_button"),
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Text("BASECAMP TONGKRONGAN (${uiState.progress.basecamp.tier.label})", color = CoinGold, fontWeight = FontWeight.Black, fontSize = 11.sp)
                            }
                            Spacer(Modifier.height(4.dp))
                            OutlinedButton(
                                onClick = { showLicenseDialog = true },
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("garage_license_button"),
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Text("LISENSI BALAP MOGE (Lv.${uiState.progress.unlockedLicenseLevel}/2)", color = NitroCyan, fontWeight = FontWeight.Black, fontSize = 10.5.sp)
                            }
                        }
                    }
                }
            }
        }

        // Silent code dialog (NO hint anywhere in UI!)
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

        if (showLicenseDialog) {
            AlertDialog(
                onDismissRequest = { showLicenseDialog = false },
                containerColor = NightSurface,
                title = { Text("Lisensi Balap Motor Gede", color = CoinGold, fontWeight = FontWeight.Black) },
                text = {
                    LicensePanel(
                        unlockedLevel = uiState.progress.unlockedLicenseLevel,
                        reputation = uiState.progress.rivalWorkshop.playerReputation,
                        coins = uiState.progress.coins,
                        onBuyLicense = onBuyLicense,
                    )
                },
                confirmButton = {
                    TextButton(onClick = { showLicenseDialog = false }) { Text("TUTUP", color = NitroCyan) }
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
        val groundY = h * 0.78f
        val scale = (minOf(w / 210f, h / 142f)).coerceIn(0.95f, 2.35f)
        // Overhead soft garage light bars
        drawRoundRect(Color(0x2038BDF8), Offset(w * 0.14f, h * 0.06f), Size(w * 0.28f, 8f), CornerRadius(4f, 4f))
        drawRoundRect(Color(0x20FFB020), Offset(w * 0.58f, h * 0.06f), Size(w * 0.28f, 8f), CornerRadius(4f, 4f))
        drawRect(Brush.radialGradient(listOf(Color(0x36FFB020), Color(0x1600E5FF), Color.Transparent), Offset(w * 0.50f, h * 0.48f), w * 0.48f), size = Size(w, h))
        // Night garage floor + subtle horizon line
        drawRect(Brush.verticalGradient(listOf(Color(0xFF1A2234), Color(0xFF0A0E17)), startY = groundY - 5f, endY = h), topLeft = Offset(0f, groundY - 5f), size = Size(w, h - groundY + 5f))
        drawLine(Color(0xFF334155), Offset(0f, groundY - 5f), Offset(w, groundY - 5f), strokeWidth = 2f)
        // Ground contact shadow + colored glow
        drawOval(Color(0x88000000), Offset(w * 0.18f, groundY - 9f), Size(w * 0.64f, 20f))
        drawOval(colorOption.primaryColor.copy(alpha = if (isLocked) 0.10f else 0.22f), Offset(w * 0.22f, groundY - 12f), Size(w * 0.56f, 22f))
        val bounce = sin(idlePhase * 3f) * 1.2f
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
