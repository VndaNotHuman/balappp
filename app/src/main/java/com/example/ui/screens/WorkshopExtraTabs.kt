package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BikeCatalog
import com.example.data.BikeCondition
import com.example.data.BikeDefinition
import com.example.data.DynoCalculator
import com.example.data.FuelType
import com.example.data.OilServiceHelper
import com.example.ui.MainUiState
import com.example.ui.formatCoins
import com.example.ui.theme.CoinGold
import com.example.ui.theme.NightBorder
import com.example.ui.theme.NightSurface
import com.example.ui.theme.NightSurfaceElevated
import com.example.ui.theme.NitroCyan
import com.example.ui.theme.RedlineCrimson
import com.example.ui.theme.SodiumAmber
import com.example.ui.theme.TachGreen
import com.example.ui.theme.TextSecondary
import com.example.ui.canvas.BikePose
import com.example.ui.canvas.drawDetailedBike
import kotlinx.coroutines.launch

@Composable
fun SwapEngineTabContent(
    uiState: MainUiState,
    bike: BikeDefinition,
    onSwapEngine: (chassisBikeId: String, donorBikeId: String) -> Unit,
    onRestoreStock: (chassisBikeId: String) -> Unit,
) {
    val activeDonor = uiState.progress.swappedEngineBikeOf(bike.id)
    val candidates = remember(bike.id) {
        BikeCatalog.allBikes.filter { it.id != bike.id }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(NightSurface)
                    .border(1.dp, if (activeDonor != null) NitroCyan.copy(alpha = 0.6f) else NightBorder, RoundedCornerShape(10.dp))
                    .padding(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (activeDonor != null) "MESIN SWAP AKTIF: ${activeDonor.shortName}" else "MESIN STANDAR: ${bike.shortName}",
                            color = if (activeDonor != null) NitroCyan else Color.White,
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp,
                        )
                        Text(
                            text = "Bodi tetap ${bike.shortName}, tenaga/CC/suara/transmisi ikut mesin donor.",
                            color = TextSecondary,
                            fontSize = 9.5.sp,
                        )
                    }
                    if (activeDonor != null) {
                        OutlinedButton(
                            onClick = { onRestoreStock(bike.id) },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.height(34.dp).testTag("restore_stock_engine_button"),
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, tint = SodiumAmber, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("STANDAR", color = SodiumAmber, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        items(candidates, key = { it.id }) { donor ->
            val isEquipped = activeDonor?.id == donor.id
            val rawCost = BikeCatalog.swapEngineCost(donor)
            val cost = uiState.discountedCost(rawCost)
            val canAfford = uiState.progress.coins >= cost
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isEquipped) Color(0xFF0E2A38) else NightSurface)
                    .border(
                        1.dp,
                        if (isEquipped) NitroCyan else if (donor.isSleepEngine) RedlineCrimson.copy(alpha = 0.45f) else NightBorder,
                        RoundedCornerShape(10.dp),
                    )
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Default.SwapHoriz,
                    contentDescription = null,
                    tint = if (isEquipped) NitroCyan else SodiumAmber,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            text = "${donor.shortName} (${donor.stockCc}cc)",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (donor.isSleepEngine) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(RedlineCrimson.copy(alpha = 0.25f))
                                    .padding(horizontal = 4.dp, vertical = 1.dp),
                            ) {
                                Text("REBAH", color = RedlineCrimson, fontSize = 8.sp, fontWeight = FontWeight.Black)
                            }
                        } else if (donor.isTwoStroke) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(NitroCyan.copy(alpha = 0.2f))
                                    .padding(horizontal = 4.dp, vertical = 1.dp),
                            ) {
                                Text("2T", color = NitroCyan, fontSize = 8.sp, fontWeight = FontWeight.Black)
                            }
                        }
                    }
                    Text(
                        text = "${donor.transmission.label} • ${donor.baseTopSpeedKmh.toInt()} km/j dasar • ${donor.swapCode}",
                        color = TextSecondary,
                        fontSize = 9.5.sp,
                    )
                }
                if (isEquipped) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Check, contentDescription = null, tint = TachGreen, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("TERPASANG", color = TachGreen, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                    }
                } else {
                    Button(
                        onClick = { onSwapEngine(bike.id, donor.id) },
                        enabled = canAfford,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SodiumAmber,
                            contentColor = Color(0xFF0A0D16),
                            disabledContainerColor = NightSurfaceElevated,
                            disabledContentColor = TextSecondary,
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        modifier = Modifier.height(34.dp).testTag("swap_engine_${donor.id}"),
                    ) {
                        Text(formatCoins(cost), fontSize = 10.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace)
                    }
                }
            }
        }
    }
}

@Composable
fun DynoTabContent(
    uiState: MainUiState,
    bike: BikeDefinition,
    idlePhase: Float,
) {
    val upgrades = uiState.upgradesOf(bike.id)
    val donor = uiState.progress.swappedEngineBikeOf(bike.id)
    val engBike = donor ?: bike
    val fuel = uiState.progress.equippedFuelOf(bike.id)
    val condition = uiState.progress.conditionOf(bike.id)
    val stats = uiState.effectiveStatsOf(bike)
    val dyno = remember(bike.id, donor?.id, upgrades, fuel, condition, stats) {
        DynoCalculator.runDyno(engBike, upgrades, stats, condition, fuel)
    }
    val visualUpgrades = upgrades.visualUpgradesFor(
        bike = bike,
        custom = uiState.customOf(bike.id),
        teamNameSticker = "",
    )

    val sweepProgress = remember { Animatable(1f) }
    var isRunning by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Dyno mini preview with spinning rear wheel & drum roller
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(108.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF090F1D), Color(0xFF141E30))))
                .border(1.dp, NightBorder, RoundedCornerShape(10.dp)),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val drumY = h * 0.86f
                // Dyno drum rollers under rear tire
                drawCircle(Color(0xFF334155), radius = 14f, center = Offset(w * 0.43f, drumY))
                drawCircle(Color(0xFF64748B), radius = 6f, center = Offset(w * 0.43f, drumY))
                drawLine(Color(0xFF475569), Offset(0f, drumY - 6f), Offset(w, drumY - 6f), strokeWidth = 3f)

                val wheelSpin = if (isRunning) sweepProgress.value * 45f else idlePhase * 2f
                drawDetailedBike(
                    bike = bike,
                    colorOption = uiState.colorOf(bike),
                    centerX = w * 0.50f,
                    groundY = drumY - 8f,
                    scale = (h / 118f).coerceIn(0.62f, 0.96f),
                    pose = BikePose(
                        wheelAngleRad = wheelSpin,
                        exhaustFlameIntensity = if (isRunning && sweepProgress.value > 0.55f) 0.85f else 0f,
                        showHeadlightBeam = false,
                        showRider = true,
                        visualUpgrades = visualUpgrades,
                    ),
                )
            }
            Button(
                onClick = {
                    scope.launch {
                        isRunning = true
                        sweepProgress.snapTo(0.05f)
                        sweepProgress.animateTo(1f, animationSpec = tween(1350, easing = FastOutSlowInEasing))
                        isRunning = false
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = TachGreen, contentColor = Color(0xFF06110A)),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .height(32.dp)
                    .testTag("run_dyno_button"),
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(3.dp))
                Text(if (isRunning) "GASPOL..." else "TEST DYNO", fontSize = 9.5.sp, fontWeight = FontWeight.Black)
            }
            Text(
                text = "LIMIT ${formatCoins(dyno.rpmLimit)} RPM",
                color = NitroCyan,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
            )
        }

        // Peak HP & Torque badges
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(NightSurface)
                    .border(1.dp, NitroCyan.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                    .padding(8.dp),
            ) {
                Text("TENAGA MAKS (HP)", color = TextSecondary, fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = "${"%.1f".format(dyno.peakHp)} HP",
                    color = NitroCyan,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                )
                Text("@ ${formatCoins(dyno.peakHpRpm)} RPM", color = TextSecondary, fontSize = 9.sp)
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(NightSurface)
                    .border(1.dp, SodiumAmber.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                    .padding(8.dp),
            ) {
                Text("TORSI MAKS (Nm)", color = TextSecondary, fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = "${"%.1f".format(dyno.peakTorqueNm)} Nm",
                    color = SodiumAmber,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                )
                Text("@ ${formatCoins(dyno.peakTorqueRpm)} RPM", color = TextSecondary, fontSize = 9.sp)
            }
        }

        // HP & Torque Canvas Graph
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(112.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF0A0F1B))
                .border(1.dp, NightBorder, RoundedCornerShape(10.dp))
                .padding(8.dp),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height - 10f
                val maxHp = (dyno.peakHp * 1.18f).coerceAtLeast(10f)
                val maxTq = (dyno.peakTorqueNm * 1.18f).coerceAtLeast(10f)

                // Grid lines
                for (i in 0..4) {
                    val y = h * i / 4f
                    drawLine(Color(0x2294A3B8), Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                }
                for (i in 0..4) {
                    val x = w * i / 4f
                    drawLine(Color(0x2294A3B8), Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
                }

                val pts = dyno.points
                val drawCount = (pts.size * sweepProgress.value).toInt().coerceIn(2, pts.size)
                val hpPath = Path()
                val tqPath = Path()
                for (i in 0 until drawCount) {
                    val px = w * i / (pts.lastIndex.coerceAtLeast(1)).toFloat()
                    val hpY = h - (pts[i].hp / maxHp) * h
                    val tqY = h - (pts[i].torqueNm / maxTq) * h
                    if (i == 0) {
                        hpPath.moveTo(px, hpY)
                        tqPath.moveTo(px, tqY)
                    } else {
                        hpPath.lineTo(px, hpY)
                        tqPath.lineTo(px, tqY)
                    }
                }
                drawPath(tqPath, SodiumAmber, style = Stroke(width = 3.0f, cap = StrokeCap.Round))
                drawPath(hpPath, NitroCyan, style = Stroke(width = 3.4f, cap = StrokeCap.Round))
            }
            Row(
                modifier = Modifier.align(Alignment.TopEnd),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("● HP", color = NitroCyan, fontSize = 8.5.sp, fontWeight = FontWeight.Black)
                Text("● Torsi", color = SodiumAmber, fontSize = 8.5.sp, fontWeight = FontWeight.Black)
            }
        }

        // Mechanic commentary box
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(NightSurfaceElevated)
                .border(1.dp, CoinGold.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Default.Speed, contentDescription = null, tint = CoinGold, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(7.dp))
            Column {
                Text("Komentar ${uiState.progress.activeMechanic.name}:", color = CoinGold, fontSize = 8.5.sp, fontWeight = FontWeight.Black)
                Text(dyno.mechanicComment, color = Color.White, fontSize = 10.sp)
            }
        }
    }
}

@Composable
fun FuelTabContent(
    uiState: MainUiState,
    bike: BikeDefinition,
    onSelectFuel: (String, FuelType) -> Unit,
    onBuyFuelPack: (FuelType) -> Unit,
    onRepairCondition: (String) -> Unit,
    onOilService: (String) -> Unit,
    onTrainPermJockey: () -> Unit,
    onFirePermJockey: () -> Unit,
) {
    val equippedFuel = uiState.progress.equippedFuelOf(bike.id)
    val condition = uiState.progress.conditionOf(bike.id)
    val rawRepair = BikeCondition.repairCostFor(bike, condition)
    val repairCost = uiState.discountedCost(rawRepair)
    val oilPct = uiState.oilOf(bike.id)
    val oilLabel = OilServiceHelper.labelFor(oilPct)
    val oilColor = Color(OilServiceHelper.colorHexFor(oilPct))
    val oilCost = uiState.discountedCost(OilServiceHelper.serviceCostFor(bike, oilPct))
    val permJockey = uiState.progress.permanentJockey

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // Periodic Oil Change & Service Card
        item(key = "oil_service_card") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(NightSurface)
                    .border(1.dp, oilColor.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "OLI MESIN: ${oilLabel.uppercase()} ($oilPct%)",
                            color = oilColor,
                            fontWeight = FontWeight.Black,
                            fontSize = 11.5.sp,
                        )
                        Text(
                            text = when {
                                oilPct >= 70 -> "Oli masih bening, mesin adem & tenaga penuh."
                                oilPct >= 35 -> "Mulai kental! Tenaga -6% & mesin lebih cepat panas."
                                else -> "Oli hitam parah! Tenaga -15% & rawan jebol!"
                            },
                            color = TextSecondary,
                            fontSize = 9.5.sp,
                        )
                    }
                    Button(
                        onClick = { onOilService(bike.id) },
                        enabled = oilPct < 98 && uiState.progress.coins >= oilCost,
                        colors = ButtonDefaults.buttonColors(containerColor = SodiumAmber, contentColor = Color(0xFF1A1000)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        modifier = Modifier.height(34.dp).testTag("oil_service_button"),
                    ) {
                        Text(
                            text = if (oilPct >= 98) "BARU" else "GANTI ${formatCoins(oilCost)}",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Black,
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(Color(0xFF0A0F1A)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((oilPct / 100f).coerceIn(0.02f, 1f))
                            .height(6.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(oilColor),
                    )
                }
            }
        }

        // Permanent Jockey Training Card
        if (permJockey != null) {
            item(key = "perm_jockey_train_card") {
                val c = permJockey.candidate
                val canTrain = uiState.progress.coins >= permJockey.trainCost
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(NightSurface)
                        .border(1.dp, NitroCyan.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "LATIH JOKI: ${c.name} (Lv.${permJockey.level})",
                                color = NitroCyan,
                                fontWeight = FontWeight.Black,
                                fontSize = 11.5.sp,
                            )
                            Text(
                                text = "Berat ${permJockey.weightKg}kg • Skill ${(permJockey.effectiveSkill * 100).toInt()}% • Moral: ${permJockey.moraleLabel}",
                                color = Color.White,
                                fontSize = 9.5.sp,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Button(
                                onClick = onTrainPermJockey,
                                enabled = canTrain,
                                colors = ButtonDefaults.buttonColors(containerColor = TachGreen, contentColor = Color(0xFF06110A)),
                                contentPadding = PaddingValues(horizontal = 9.dp, vertical = 2.dp),
                                modifier = Modifier.height(34.dp).testTag("train_perm_jockey_button"),
                            ) {
                                Text("LATIH ${formatCoins(permJockey.trainCost)}", fontSize = 9.sp, fontWeight = FontWeight.Black)
                            }
                            OutlinedButton(
                                onClick = onFirePermJockey,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.height(34.dp),
                            ) {
                                Text("PECAT", color = RedlineCrimson, fontSize = 9.sp, fontWeight = FontWeight.Black)
                            }
                        }
                    }
                    Text(
                        text = "Latihan naikin skill oper gigi, turunin berat badan, & ningkatin moral joki.",
                        color = TextSecondary,
                        fontSize = 9.sp,
                    )
                }
            }
        }

        // Bike Condition & Repair card
        item {
            val condColor = Color(condition.colorHex)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(NightSurface)
                    .border(1.dp, condColor.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Default.Build, contentDescription = null, tint = condColor, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("KONDISI: ${condition.label.uppercase()}", color = condColor, fontWeight = FontWeight.Black, fontSize = 11.5.sp)
                    Text(
                        text = if (condition == BikeCondition.SEHAT) "Performa mesin 100% prima."
                        else "Tenaga turun ${(100 - (condition.statMult * 100).toInt())}%! Servis biar balik normal.",
                        color = TextSecondary,
                        fontSize = 9.5.sp,
                    )
                }
                if (condition != BikeCondition.SEHAT) {
                    Button(
                        onClick = { onRepairCondition(bike.id) },
                        enabled = uiState.progress.coins >= repairCost,
                        colors = ButtonDefaults.buttonColors(containerColor = TachGreen, contentColor = Color(0xFF07110A)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        modifier = Modifier.height(34.dp).testTag("repair_bike_button"),
                    ) {
                        Text("SERVIS ${formatCoins(repairCost)}", fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                    }
                }
            }
        }

        // Fuel options
        items(FuelType.entries, key = { it.key }) { fuel ->
            val stock = uiState.progress.fuelStockOf(fuel)
            val isEquipped = equippedFuel == fuel
            val hpPct = ((fuel.powerMult - 1f) * 100).toInt()
            val heatPct = ((fuel.heatMult - 1f) * 100).toInt()

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isEquipped) Color(0xFF102A24) else NightSurface)
                    .border(
                        1.dp,
                        if (isEquipped) TachGreen else if (fuel == FuelType.METANOL) RedlineCrimson.copy(alpha = 0.45f) else NightBorder,
                        RoundedCornerShape(10.dp),
                    )
                    .clickable { onSelectFuel(bike.id, fuel) }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Default.LocalGasStation,
                    contentDescription = null,
                    tint = if (fuel == FuelType.METANOL) RedlineCrimson else if (fuel == FuelType.BENSOL) SodiumAmber else TachGreen,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(fuel.label, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                        if (hpPct > 0) {
                            Text("+$hpPct% HP", color = NitroCyan, fontSize = 9.sp, fontWeight = FontWeight.Black)
                        }
                        if (heatPct > 0) {
                            Text("+$heatPct% Panas", color = RedlineCrimson, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Text(
                        text = if (fuel.isFree) fuel.note else "${fuel.note} • Sisa: ${stock}× balap",
                        color = TextSecondary,
                        fontSize = 9.5.sp,
                    )
                }
                if (fuel.isFree) {
                    Text(
                        text = if (isEquipped) "DIPAKAI" else "PAKAI",
                        color = if (isEquipped) TachGreen else Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                    )
                } else {
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (stock > 0) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(if (isEquipped) TachGreen else NightSurfaceElevated)
                                    .clickable { onSelectFuel(bike.id, fuel) }
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                            ) {
                                Text(
                                    text = if (isEquipped) "DIPAKAI" else "PAKAI",
                                    color = if (isEquipped) Color(0xFF06110A) else Color.White,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black,
                                )
                            }
                        }
                        Button(
                            onClick = { onBuyFuelPack(fuel) },
                            enabled = uiState.progress.coins >= fuel.packCost,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CoinGold,
                                contentColor = Color(0xFF0B0E17),
                                disabledContainerColor = NightSurfaceElevated,
                            ),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 1.dp),
                            modifier = Modifier.height(26.dp).testTag("buy_fuel_${fuel.key}"),
                        ) {
                            Text("+${fuel.packRaces}× ${formatCoins(fuel.packCost)}", fontSize = 8.5.sp, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
        }
    }
}
