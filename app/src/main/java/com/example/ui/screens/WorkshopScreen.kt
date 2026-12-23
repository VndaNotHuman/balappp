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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.data.EngineSpec
import com.example.data.UpgradePart
import com.example.ui.MainUiState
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

@Composable
fun WorkshopScreen(
    uiState: MainUiState,
    onBack: () -> Unit,
    onUpgradeEngineSpec: (String) -> Unit,
    onUpgradePart: (String, UpgradePart) -> Unit,
    onStartRace: () -> Unit,
    onToggleMute: () -> Unit,
    onClearNotice: () -> Unit,
) {
    BackHandler { onBack() }

    LaunchedEffect(uiState.noticeMessage) {
        if (uiState.noticeMessage != null) {
            delay(1800)
            onClearNotice()
        }
    }

    val bike = uiState.browsingBike
    val color = uiState.colorOf(bike)
    val upgrades = uiState.upgradesOf(bike.id)
    val stats = BikeCatalog.computeStats(bike, upgrades)
    val parts = BikeCatalog.partsFor(bike)

    val idleTransition = rememberInfiniteTransition(label = "workshop_idle")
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
                    listOf(Color(0xFF070A12), Color(0xFF0F1627), Color(0xFF0A0D16))
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("workshop_back_button"),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = Color.White,
                        )
                    }
                    Icon(
                        Icons.Default.Build,
                        contentDescription = null,
                        tint = NitroCyan,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "${stringResource(R.string.title_workshop)} • ${bike.shortName}",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    CoinBadge(coins = uiState.progress.coins)
                    Spacer(Modifier.width(6.dp))
                    IconButton(onClick = onToggleMute, modifier = Modifier.testTag("workshop_mute_button")) {
                        Icon(
                            imageVector = if (uiState.progress.muted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = stringResource(R.string.cd_mute_toggle),
                            tint = if (uiState.progress.muted) TextSecondary else SodiumAmber,
                        )
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // LEFT: Live Bike Preview & Computed Stats
                Surface(
                    color = NightSurface,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(0.86f)
                        .fillMaxHeight()
                        .border(1.dp, NightBorder, RoundedCornerShape(16.dp)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            ShowroomBikeCanvas(
                                bike = bike,
                                colorOption = color,
                                idlePhase = idlePhase,
                                visualUpgrades = upgrades.visualUpgradesFor(bike),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(126.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF0A0F1D)),
                            )
                            Spacer(Modifier.height(7.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${upgrades.displaySpecLabel(bike)} • ${stats.effectiveCc}cc",
                                    color = SodiumAmber,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (bike.isTwoStroke) "2-TAK" else bike.transmission.label,
                                    color = NitroCyan,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Text(
                                text = "Piston ${"%.1f".format(stats.effectiveBoreMm)}mm • Limit ${formatCoins(stats.rpmLimit)} RPM",
                                color = TextSecondary,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(6.dp))
                            StatBarRow(
                                label = "Top Speed",
                                valueText = "${stats.topSpeedKmh.toInt()} km/j",
                                progress = ((stats.topSpeedKmh - 80f) / 130f).coerceIn(0.08f, 1f),
                                barColor = NitroCyan,
                            )
                            Spacer(Modifier.height(5.dp))
                            StatBarRow(
                                label = "Akselerasi",
                                valueText = "${(stats.accelRating * 32).toInt()}",
                                progress = (stats.accelRating / 2.9f).coerceIn(0.08f, 1f),
                                barColor = TachGreen,
                            )
                            Spacer(Modifier.height(5.dp))
                            StatBarRow(
                                label = "Tenaga",
                                valueText = "${"%.1f".format(stats.powerHp)} HP",
                                progress = (stats.powerHp / 42f).coerceIn(0.08f, 1f),
                                barColor = SodiumAmber,
                            )
                        }

                        Button(
                            onClick = onStartRace,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("workshop_race_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SodiumAmber,
                                contentColor = Color(0xFF1A1000),
                            ),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.btn_race),
                                fontWeight = FontWeight.Black,
                                fontSize = 14.sp,
                            )
                        }
                    }
                }

                // RIGHT: Scrollable Engine Spec + Parts Level 1-5
                LazyColumn(
                    modifier = Modifier
                        .weight(1.38f)
                        .fillMaxHeight(),
                    contentPadding = PaddingValues(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Engine Spec Progression Card
                    item(key = "engine_spec") {
                        val currTier = upgrades.engineSpecTier
                        val isMax = currTier >= 5
                        val nextSpec = if (!isMax) EngineSpec.fromTier(currTier + 1) else null
                        val canAfford = nextSpec != null && uiState.progress.coins >= nextSpec.upgradeCost

                        Surface(
                            color = Color(0xFF1A2033),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, SodiumAmber.copy(alpha = 0.5f), RoundedCornerShape(14.dp)),
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "SPEK MESIN (NAIK BERTAHAP)",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = SodiumAmber,
                                            letterSpacing = 0.7.sp,
                                        )
                                        Text(
                                            text = upgrades.engineSpec.displayName,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Black,
                                            color = Color.White,
                                        )
                                        if (nextSpec != null) {
                                            val nextUp = upgrades.copy(engineSpecTier = nextSpec.tier)
                                            val nextCc = nextUp.effectiveCc(bike)
                                            Text(
                                                text = "Berikutnya: ${nextSpec.displayName} → ${nextCc}cc (+${nextSpec.speedBonusKmh.toInt() - upgrades.engineSpec.speedBonusKmh.toInt()} km/j)",
                                                fontSize = 11.sp,
                                                color = TachGreen,
                                            )
                                        } else {
                                            Text(
                                                text = "Sudah mentok spek paling gahar (${stats.effectiveCc}cc)!",
                                                fontSize = 11.sp,
                                                color = TachGreen,
                                            )
                                        }
                                    }

                                    if (isMax) {
                                        MaxBadge()
                                    } else if (nextSpec != null) {
                                        Button(
                                            onClick = { onUpgradeEngineSpec(bike.id) },
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("upgrade_engine_spec_button"),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (canAfford) SodiumAmber else NightSurfaceElevated,
                                                contentColor = if (canAfford) Color(0xFF1A1000) else TextSecondary,
                                            ),
                                            shape = RoundedCornerShape(10.dp),
                                        ) {
                                            Icon(Icons.Default.MonetizationOn, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = formatCoins(nextSpec.upgradeCost),
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.Black,
                                                fontSize = 13.sp,
                                            )
                                        }
                                    }
                                }

                                Spacer(Modifier.height(8.dp))
                                // 6-tier visual pills
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    EngineSpec.entries.forEach { spec ->
                                        val active = spec.tier <= currTier
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(99.dp))
                                                .background(if (active) SodiumAmber else NightBg)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Individual Parts Level 1-5
                    items(parts, key = { it.key }) { part ->
                        val lvl = upgrades.levelOf(part)
                        val isMax = lvl >= 5
                        val cost = part.costForNextLevel(lvl)
                        val canAfford = uiState.progress.coins >= cost
                        val specialTag = when {
                            part.maticOnly -> "KHUSUS MATIC"
                            part.manualOnly -> "KHUSUS MANUAL"
                            else -> null
                        }

                        Surface(
                            color = NightSurface,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, NightBorder, RoundedCornerShape(14.dp)),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = part.titleFor(bike),
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.White,
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "Lv.$lvl/5",
                                            fontSize = 11.sp,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            color = NitroCyan,
                                        )
                                        if (specialTag != null) {
                                            Spacer(Modifier.width(6.dp))
                                            Surface(
                                                color = if (part.maticOnly) Color(0x3300E5FF) else Color(0x33FF3355),
                                                shape = RoundedCornerShape(5.dp),
                                            ) {
                                                Text(
                                                    text = specialTag,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Black,
                                                    color = if (part.maticOnly) NitroCyan else Color(0xFFFF8AA0),
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                                )
                                            }
                                        }
                                    }
                                    val detailText = if (part == UpgradePart.KARBU_ECU) {
                                        val currLim = upgrades.rpmLimit()
                                        if (isMax) {
                                            "Limit RPM: MAX ${formatCoins(currLim)} RPM • Zona hijau naik"
                                        } else {
                                            "Limit RPM: ${formatCoins(currLim)} → ${formatCoins(currLim + 1000)} RPM"
                                        }
                                    } else {
                                        part.description
                                    }
                                    Text(
                                        text = detailText,
                                        fontSize = 11.sp,
                                        color = if (part == UpgradePart.KARBU_ECU) SodiumAmber else TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    // 5-pip level meter
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.fillMaxWidth(0.75f),
                                    ) {
                                        for (pip in 1..5) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(5.dp)
                                                    .clip(RoundedCornerShape(99.dp))
                                                    .background(if (pip <= lvl) TachGreen else NightBg)
                                            )
                                        }
                                    }
                                }

                                Spacer(Modifier.width(10.dp))

                                if (isMax) {
                                    MaxBadge()
                                } else {
                                    Button(
                                        onClick = { onUpgradePart(bike.id, part) },
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("upgrade_part_${part.key}"),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (canAfford) TachGreen else NightSurfaceElevated,
                                            contentColor = if (canAfford) Color(0xFF002111) else TextSecondary,
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                    ) {
                                        Icon(Icons.Default.MonetizationOn, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = formatCoins(cost),
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 12.sp,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = uiState.noticeMessage != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 10.dp),
        ) {
            uiState.noticeMessage?.let { msg ->
                Surface(
                    color = Color(0xEE1A2235),
                    shape = RoundedCornerShape(99.dp),
                    modifier = Modifier.border(1.dp, TachGreen.copy(alpha = 0.7f), RoundedCornerShape(99.dp)),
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
private fun MaxBadge() {
    Surface(
        color = Color(0x2200E676),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .height(40.dp)
            .border(1.dp, TachGreen.copy(alpha = 0.6f), RoundedCornerShape(10.dp)),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp),
        ) {
            Icon(Icons.Default.Check, contentDescription = null, tint = TachGreen, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(text = "MAX", color = TachGreen, fontWeight = FontWeight.Black, fontSize = 12.sp)
        }
    }
}
