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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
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
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Header Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = SodiumAmber,
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            text = "BALAP MALAM",
                            color = Color(0xFF1A1000),
                            fontWeight = FontWeight.Black,
                            fontSize = 14.sp,
                            letterSpacing = 1.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.title_garage),
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                    Spacer(Modifier.width(12.dp))
                    Surface(
                        color = NightSurfaceElevated,
                        shape = RoundedCornerShape(99.dp),
                    ) {
                        Text(
                            text = "M:${uiState.progress.wins}  K:${uiState.progress.losses}",
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = TextSecondary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    CoinBadge(coins = uiState.progress.coins)
                    Spacer(Modifier.width(6.dp))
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

            Spacer(Modifier.height(8.dp))

            // Main Split Area (Left: Swipeable Bike Showcase, Right: Stats & CTA)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // LEFT: Showroom Showcase with HorizontalPager
                Box(
                    modifier = Modifier
                        .weight(1.42f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF0E1629), Color(0xFF151E33), Color(0xFF0B0F1A))
                            )
                        )
                        .border(1.dp, NightBorder, RoundedCornerShape(18.dp)),
                ) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize(),
                    ) { page ->
                        val pageBike = bikes[page]
                        val pageOwned = uiState.isOwned(pageBike.id)
                        val pageColor = uiState.colorOf(pageBike)
                        Box(modifier = Modifier.fillMaxSize()) {
                            ShowroomBikeCanvas(
                                bike = pageBike,
                                colorOption = pageColor,
                                idlePhase = idlePhase,
                                isLocked = !pageOwned,
                                modifier = Modifier.fillMaxSize(),
                            )

                            // Lock badge centered high if locked
                            if (!pageOwned) {
                                Surface(
                                    color = Color(0xCC090D16),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(12.dp)
                                        .border(1.dp, CoinGold.copy(alpha = 0.6f), RoundedCornerShape(12.dp)),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    ) {
                                        Icon(
                                            Icons.Default.Lock,
                                            contentDescription = stringResource(R.string.cd_lock),
                                            tint = CoinGold,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = "${formatCoins(pageBike.price)} Koin",
                                            color = CoinGold,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 12.sp,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Bike name + tagline header overlay (Top-Left)
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(14.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = bike.name,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.width(6.dp))
                            Surface(
                                color = Color(0x33FFB020),
                                shape = RoundedCornerShape(6.dp),
                            ) {
                                Text(
                                    text = bike.ccLabel,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                    color = SodiumAmber,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                )
                            }
                            Spacer(Modifier.width(5.dp))
                            Surface(
                                color = if (bike.transmission.isManual) Color(0x33FF3355) else Color(0x3300E5FF),
                                shape = RoundedCornerShape(6.dp),
                            ) {
                                Text(
                                    text = bike.transmission.label,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (bike.transmission.isManual) Color(0xFFFF8AA0) else NitroCyan,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                )
                            }
                        }
                        Text(
                            text = bike.tagline,
                            fontSize = 12.sp,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    // Left / Right Swipe Buttons (48dp touch target)
                    IconButton(
                        onClick = {
                            if (pagerState.currentPage > 0) {
                                scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                            }
                        },
                        enabled = pagerState.currentPage > 0,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(4.dp)
                            .testTag("prev_bike_button"),
                    ) {
                        Surface(
                            color = Color(0xAA0F172A),
                            shape = CircleShape,
                            modifier = Modifier.size(36.dp),
                        ) {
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
                            .padding(4.dp)
                            .testTag("next_bike_button"),
                    ) {
                        Surface(
                            color = Color(0xAA0F172A),
                            shape = CircleShape,
                            modifier = Modifier.size(36.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = stringResource(R.string.cd_next_bike),
                                    tint = if (pagerState.currentPage < bikes.lastIndex) Color.White else Color.Gray.copy(alpha = 0.4f),
                                )
                            }
                        }
                    }

                    // Bottom bar: Color Swatches + Page dots
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Color swatches
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Warna:", fontSize = 11.sp, color = TextSecondary)
                            Spacer(Modifier.width(4.dp))
                            bike.palette.forEachIndexed { idx, opt ->
                                val selected = idx == uiState.colorIndexOf(bike)
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(28.dp)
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

                        // Bike index dots
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${pagerState.currentPage + 1}/${bikes.size}",
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                color = TextSecondary,
                            )
                            bikes.forEachIndexed { i, b ->
                                val active = i == pagerState.currentPage
                                Box(
                                    modifier = Modifier
                                        .size(width = if (active) 14.dp else 6.dp, height = 6.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                active -> SodiumAmber
                                                uiState.isOwned(b.id) -> TachGreen.copy(alpha = 0.65f)
                                                else -> Color.White.copy(alpha = 0.2f)
                                            }
                                        )
                                )
                            }
                        }
                    }
                }

                // RIGHT: Stats Panel & Action Buttons
                Surface(
                    color = NightSurface,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .border(1.dp, NightBorder, RoundedCornerShape(18.dp)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "$specLabel • ${bike.ccLabel}",
                                    color = SodiumAmber,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.sp,
                                )
                                if (bestTime != null) {
                                    Text(
                                        text = "${selectedDistance.label}: ${"%.3f".format(bestTime)} dtk",
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = TachGreen,
                                        fontWeight = FontWeight.Bold,
                                    )
                                } else {
                                    Text(
                                        text = "201m est: ${"%.2f".format(stats.estimated201mSec)} dtk",
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = TextSecondary,
                                    )
                                }
                            }

                            StatBarRow(
                                label = stringResource(R.string.label_top_speed),
                                valueText = "${stats.topSpeedKmh.toInt()} km/j",
                                progress = ((stats.topSpeedKmh - 80f) / 118f).coerceIn(0.08f, 1f),
                                barColor = NitroCyan,
                            )
                            StatBarRow(
                                label = stringResource(R.string.label_accel),
                                valueText = "${(stats.accelRating * 32).toInt()}",
                                progress = (stats.accelRating / 2.8f).coerceIn(0.08f, 1f),
                                barColor = TachGreen,
                            )
                            StatBarRow(
                                label = stringResource(R.string.label_power),
                                valueText = "${"%.1f".format(stats.powerHp)} HP",
                                progress = (stats.powerHp / 39f).coerceIn(0.08f, 1f),
                                barColor = SodiumAmber,
                            )

                            // Compact distance selector (201m / 401m / 800m / 1km / 2km)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                RaceDistance.entries.forEach { dist ->
                                    val active = dist == selectedDistance
                                    Surface(
                                        color = if (active) NitroCyan else NightBg,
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
                                            .clickable { onSelectDistance(dist) }
                                            .testTag("garage_dist_${dist.key}"),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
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
                        }

                        // Action Buttons
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (!isOwned) {
                                Button(
                                    onClick = onBuyOrEquip,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("buy_bike_button"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CoinGold,
                                        contentColor = Color(0xFF1B1200),
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Icon(Icons.Default.MonetizationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "BELI ${formatCoins(bike.price)} KOIN",
                                        fontWeight = FontWeight.Black,
                                        fontSize = 14.sp,
                                    )
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    OutlinedButton(
                                        onClick = { onOpenWorkshop(pagerState.currentPage) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("open_workshop_button"),
                                        shape = RoundedCornerShape(12.dp),
                                    ) {
                                        Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(16.dp), tint = NitroCyan)
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = stringResource(R.string.btn_upgrade),
                                            color = Color.White,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 12.sp,
                                        )
                                    }

                                    if (!isEquipped) {
                                        Button(
                                            onClick = onBuyOrEquip,
                                            modifier = Modifier
                                                .weight(0.95f)
                                                .height(48.dp)
                                                .testTag("equip_bike_button"),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = TachGreen,
                                                contentColor = Color(0xFF002111),
                                            ),
                                            shape = RoundedCornerShape(12.dp),
                                        ) {
                                            Text(
                                                text = stringResource(R.string.btn_use),
                                                fontWeight = FontWeight.Black,
                                                fontSize = 12.sp,
                                            )
                                        }
                                    } else {
                                        Surface(
                                            color = Color(0x2200E676),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(0.95f)
                                                .height(48.dp)
                                                .border(1.dp, TachGreen.copy(alpha = 0.55f), RoundedCornerShape(12.dp)),
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center,
                                            ) {
                                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = TachGreen, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    text = stringResource(R.string.btn_equipped),
                                                    color = TachGreen,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 11.sp,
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
                                    .height(50.dp)
                                    .testTag("start_race_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SodiumAmber,
                                    contentColor = Color(0xFF1A1000),
                                ),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (isOwned) stringResource(R.string.btn_race) else "BALAP (${uiState.selectedBike.shortName})",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Transient notice toast pill
        AnimatedVisibility(
            visible = uiState.noticeMessage != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 14.dp),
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
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp),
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
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val groundY = h * 0.74f
        val scale = (h / 185f).coerceIn(1.0f, 1.9f)

        // Overhead warm spotlight cone
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x33FFB020), Color(0x1100E5FF), Color.Transparent),
                center = Offset(w * 0.50f, h * 0.42f),
                radius = w * 0.46f,
            ),
            size = Size(w, h),
        )

        // Reflective garage floor platform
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

        // Subtle idle bounce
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
                showRider = false, // Show clean bike silhouette in showroom!
                isOpponent = false,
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
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
        ) {
            Icon(
                Icons.Default.MonetizationOn,
                contentDescription = stringResource(R.string.cd_coin),
                tint = CoinGold,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = formatCoins(coins),
                color = CoinGold,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Black,
                fontSize = 13.sp,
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
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(text = label, fontSize = 12.sp, color = TextSecondary, fontWeight = FontWeight.SemiBold)
            Text(
                text = valueText,
                fontSize = 12.sp,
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
                .height(8.dp)
                .clip(RoundedCornerShape(99.dp)),
        )
    }
}
