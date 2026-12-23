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
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
    onRedeemCode: (String) -> Unit,
    onBuyOrEquip: () -> Unit,
    onOpenWorkshop: (Int) -> Unit,
    onStartRace: () -> Unit,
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

    LaunchedEffect(pagerState.currentPage) {
        onBikePageChanged(pagerState.currentPage)
    }

    LaunchedEffect(uiState.noticeMessage) {
        if (uiState.noticeMessage != null) {
            delay(2100)
            onClearNotice()
        }
    }

    val bike = uiState.browsingBike
    val isOwned = uiState.isOwned(bike.id)
    val isEquipped = uiState.progress.selectedBikeId == bike.id
    val upgrades = uiState.upgradesOf(bike.id)
    val stats = BikeCatalog.computeStats(bike, upgrades)
    val visualUpgrades = upgrades.visualUpgradesFor(bike)
    val selectedDistance = uiState.selectedDistance
    val bestTime = uiState.progress.bestTimeFor(bike.id, selectedDistance)
    val specLabel = upgrades.displaySpecLabel(bike)

    val idleTransition = rememberInfiniteTransition(label = "garage_idle")
    val idlePhase by idleTransition.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "phase",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF070A12), Color(0xFF0E1525), Color(0xFF0A0D16))
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Compact Top Header Bar with clear "Menang: X • Kalah: Y" & secret 7-tap coin trigger
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = SodiumAmber,
                        shape = RoundedCornerShape(7.dp),
                    ) {
                        Text(
                            text = "BALAP MALAM",
                            color = Color(0xFF1A1000),
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp,
                            letterSpacing = 0.8.sp,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.title_garage),
                        style = MaterialTheme.typography.titleMedium,
                        fontSize = 13.sp,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                    Spacer(Modifier.width(10.dp))
                    Surface(
                        color = NightSurfaceElevated,
                        shape = RoundedCornerShape(99.dp),
                    ) {
                        Text(
                            text = "Menang: ${uiState.progress.wins}  •  Kalah: ${uiState.progress.losses}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextSecondary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    CoinBadge(
                        coins = uiState.progress.coins,
                        modifier = Modifier
                            .clickable {
                                coinTapCount++
                                if (coinTapCount >= 7) {
                                    coinTapCount = 0
                                    codeInput = ""
                                    showCodeDialog = true
                                }
                            }
                            .testTag("garage_coin_badge"),
                    )
                    Spacer(Modifier.width(4.dp))
                    IconButton(
                        onClick = onToggleMute,
                        modifier = Modifier.testTag("mute_button"),
                    ) {
                        Icon(
                            imageVector = if (uiState.progress.muted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = stringResource(R.string.cd_mute_toggle),
                            tint = if (uiState.progress.muted) TextSecondary else SodiumAmber,
                        )
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            // Main Split Area (Left: Showroom, Right: Compact Stats + PINNED bottom action buttons!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // LEFT: Showroom Showcase with HorizontalPager
                Box(
                    modifier = Modifier
                        .weight(1.36f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF0E1629), Color(0xFF151E33), Color(0xFF0B0F1A))
                            )
                        )
                        .border(1.dp, NightBorder, RoundedCornerShape(16.dp)),
                ) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize(),
                    ) { page ->
                        val pageBike = bikes[page]
                        val pageOwned = uiState.isOwned(pageBike.id)
                        val pageColor = uiState.colorOf(pageBike)
                        val pageVisuals = uiState.upgradesOf(pageBike.id).visualUpgradesFor(pageBike)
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
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(10.dp)
                                        .border(1.dp, CoinGold.copy(alpha = 0.6f), RoundedCornerShape(10.dp)),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                    ) {
                                        Icon(
                                            Icons.Default.Lock,
                                            contentDescription = stringResource(R.string.cd_lock),
                                            tint = CoinGold,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "${formatCoins(pageBike.price)} Koin",
                                            color = CoinGold,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 11.sp,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Bike name + live CC after bore up + transmission + 2-tak tag
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(12.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = bike.name,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.width(6.dp))
                            Surface(color = Color(0x33FFB020), shape = RoundedCornerShape(6.dp)) {
                                Text(
                                    text = "${stats.effectiveCc}cc",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                    color = SodiumAmber,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                            if (bike.isTwoStroke) {
                                Spacer(Modifier.width(4.dp))
                                Surface(color = Color(0x33A855F7), shape = RoundedCornerShape(6.dp)) {
                                    Text(
                                        text = "2-TAK",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Black,
                                        color = Color(0xFFE9D5FF),
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                        Text(
                            text = "${bike.transmission.label} • ${bike.tagline}",
                            fontSize = 11.sp,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    // Left / Right Arrows
                    IconButton(
                        onClick = {
                            if (pagerState.currentPage > 0) {
                                scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                            }
                        },
                        enabled = pagerState.currentPage > 0,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(2.dp)
                            .testTag("prev_bike_button"),
                    ) {
                        Surface(color = Color(0xAA0F172A), shape = CircleShape, modifier = Modifier.size(34.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = stringResource(R.string.cd_prev_bike),
                                    tint = if (pagerState.currentPage > 0) Color.White else Color.Gray.copy(alpha = 0.4f),
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = {
                            if (pagerState.currentPage < bikes.lastIndex) {
                                scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                            }
                        },
                        enabled = pagerState.currentPage < bikes.lastIndex,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(2.dp)
                            .testTag("next_bike_button"),
                    ) {
                        Surface(color = Color(0xAA0F172A), shape = CircleShape, modifier = Modifier.size(34.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = stringResource(R.string.cd_next_bike),
                                    tint = if (pagerState.currentPage < bikes.lastIndex) Color.White else Color.Gray.copy(alpha = 0.4f),
                                )
                            }
                        }
                    }

                    // Bottom swatches + compact count
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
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
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(opt.primaryColor)
                                        .border(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) Color.White else Color.White.copy(alpha = 0.28f),
                                            shape = CircleShape,
                                        )
                                        .clickable { onSelectColor(bike, idx) }
                                        .testTag("color_swatch_$idx"),
                                )
                            }
                        }

                        Text(
                            text = "${pagerState.currentPage + 1}/${bikes.size}",
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = SodiumAmber,
                        )
                    }
                }

                // RIGHT: Scrollable compact upper stats + PINNED ALWAYS-VISIBLE BOTTOM BUTTONS!
                Surface(
                    color = NightSurface,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1.02f)
                        .fillMaxHeight()
                        .border(1.dp, NightBorder, RoundedCornerShape(16.dp)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        // Scrollable upper stats area (shrinks gracefully on tiny phones!)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "$specLabel • ${stats.effectiveCc}cc",
                                    color = SodiumAmber,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = if (bestTime != null) {
                                        "${selectedDistance.label}: ${"%.3f".format(bestTime)}s"
                                    } else {
                                        "Limit ${formatCoins(stats.rpmLimit)} RPM"
                                    },
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = if (bestTime != null) TachGreen else TextSecondary,
                                    fontWeight = FontWeight.Bold,
                                )
                            }

                            StatBarRow(
                                label = stringResource(R.string.label_top_speed),
                                valueText = "${stats.topSpeedKmh.toInt()} km/j",
                                progress = ((stats.topSpeedKmh - 80f) / 130f).coerceIn(0.08f, 1f),
                                barColor = NitroCyan,
                            )
                            StatBarRow(
                                label = stringResource(R.string.label_accel),
                                valueText = "${(stats.accelRating * 32).toInt()}",
                                progress = (stats.accelRating / 2.9f).coerceIn(0.08f, 1f),
                                barColor = TachGreen,
                            )
                            StatBarRow(
                                label = stringResource(R.string.label_power),
                                valueText = "${"%.1f".format(stats.powerHp)} HP",
                                progress = (stats.powerHp / 42f).coerceIn(0.08f, 1f),
                                barColor = SodiumAmber,
                            )

                            Spacer(Modifier.height(2.dp))

                            // Compact distance selector (201m..2km)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                RaceDistance.entries.forEach { dist ->
                                    val active = dist == selectedDistance
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(30.dp)
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(if (active) NitroCyan else NightBg)
                                            .border(
                                                width = 1.dp,
                                                color = if (active) NitroCyan else NightBorder,
                                                shape = RoundedCornerShape(7.dp),
                                            )
                                            .clickable { onSelectDistance(dist) }
                                            .testTag("garage_dist_${dist.key}"),
                                    ) {
                                        Text(
                                            text = dist.label,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Black,
                                            color = if (active) Color(0xFF001C26) else TextSecondary,
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(8.dp))

                        // PINNED ALWAYS-VISIBLE BOTTOM ACTION BUTTONS (never clipped!)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (!isOwned) {
                                Button(
                                    onClick = onBuyOrEquip,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(42.dp)
                                        .testTag("buy_bike_button"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CoinGold,
                                        contentColor = Color(0xFF1B1200),
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                ) {
                                    Icon(Icons.Default.MonetizationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = "BELI ${formatCoins(bike.price)} KOIN",
                                        fontWeight = FontWeight.Black,
                                        fontSize = 12.sp,
                                    )
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    OutlinedButton(
                                        onClick = { onOpenWorkshop(pagerState.currentPage) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(42.dp)
                                            .testTag("open_workshop_button"),
                                        shape = RoundedCornerShape(10.dp),
                                    ) {
                                        Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(14.dp), tint = NitroCyan)
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = stringResource(R.string.btn_upgrade),
                                            color = Color.White,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 11.sp,
                                        )
                                    }

                                    if (!isEquipped) {
                                        Button(
                                            onClick = onBuyOrEquip,
                                            modifier = Modifier
                                                .weight(0.9f)
                                                .height(42.dp)
                                                .testTag("equip_bike_button"),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = TachGreen,
                                                contentColor = Color(0xFF002111),
                                            ),
                                            shape = RoundedCornerShape(10.dp),
                                        ) {
                                            Text(
                                                text = stringResource(R.string.btn_use),
                                                fontWeight = FontWeight.Black,
                                                fontSize = 11.sp,
                                            )
                                        }
                                    } else {
                                        Surface(
                                            color = Color(0x2200E676),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .weight(0.9f)
                                                .height(42.dp)
                                                .border(1.dp, TachGreen.copy(alpha = 0.55f), RoundedCornerShape(10.dp)),
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center,
                                            ) {
                                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = TachGreen, modifier = Modifier.size(14.dp))
                                                Spacer(Modifier.width(3.dp))
                                                Text(
                                                    text = stringResource(R.string.btn_equipped),
                                                    color = TachGreen,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 10.sp,
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Button(
                                onClick = onStartRace,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                                    .testTag("start_race_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SodiumAmber,
                                    contentColor = Color(0xFF1A1000),
                                ),
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (isOwned) stringResource(R.string.btn_race) else "BALAP (${uiState.selectedBike.shortName})",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Silent secret code dialog (triggered after tapping coin icon 7 times; NO hints displayed!)
        if (showCodeDialog) {
            AlertDialog(
                onDismissRequest = { showCodeDialog = false },
                title = { Text("Masukkan Kode", fontWeight = FontWeight.Bold) },
                text = {
                    OutlinedTextField(
                        value = codeInput,
                        onValueChange = { codeInput = it },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("secret_code_input"),
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            onRedeemCode(codeInput)
                            showCodeDialog = false
                            codeInput = ""
                        },
                        modifier = Modifier.testTag("secret_code_submit"),
                    ) {
                        Text("OK")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showCodeDialog = false }) {
                        Text("Batal")
                    }
                },
            )
        }

        AnimatedVisibility(
            visible = uiState.noticeMessage != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp),
        ) {
            uiState.noticeMessage?.let { msg ->
                Surface(
                    color = Color(0xEE1A2235),
                    shape = RoundedCornerShape(99.dp),
                    modifier = Modifier.border(1.dp, SodiumAmber.copy(alpha = 0.7f), RoundedCornerShape(99.dp)),
                ) {
                    Text(
                        text = msg,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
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

        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x33FFB020), Color(0x1100E5FF), Color.Transparent),
                center = Offset(w * 0.50f, h * 0.42f),
                radius = w * 0.46f,
            ),
            size = Size(w, h),
        )

        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color(0xFF1A2234), Color(0xFF0C101A)),
                startY = groundY - 4f,
                endY = h,
            ),
            topLeft = Offset(0f, groundY - 4f),
            size = Size(w, h - groundY + 4f),
        )
        drawOval(
            color = colorOption.primaryColor.copy(alpha = if (isLocked) 0.12f else 0.25f),
            topLeft = Offset(w * 0.20f, groundY - 12f),
            size = Size(w * 0.60f, 24f),
        )

        val bounce = sin(idlePhase * 3f) * 1.4f
        drawDetailedBike(
            bike = bike,
            colorOption = colorOption,
            centerX = w * 0.50f,
            groundY = groundY + bounce,
            scale = scale,
            pose = BikePose(
                wheelAngleRad = 0f,
                wheelieAngleDeg = 0f,
                riderLean = 0.15f,
                exhaustFlameIntensity = 0f,
                nitroActive = false,
                showHeadlightBeam = !isLocked,
                showRider = false,
                isOpponent = false,
                visualUpgrades = visualUpgrades,
            ),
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
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        ) {
            Icon(
                Icons.Default.MonetizationOn,
                contentDescription = stringResource(R.string.cd_coin),
                tint = CoinGold,
                modifier = Modifier.size(15.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = formatCoins(coins),
                color = CoinGold,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Black,
                fontSize = 12.sp,
            )
        }
    }
}

@Composable
fun StatBarRow(
    label: String,
    valueText: String,
    progress: Float,
    barColor: Color,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(text = label, fontSize = 11.sp, color = TextSecondary, fontWeight = FontWeight.SemiBold)
            Text(
                text = valueText,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
            )
        }
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            color = barColor,
            trackColor = NightBg,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(99.dp)),
        )
    }
}
