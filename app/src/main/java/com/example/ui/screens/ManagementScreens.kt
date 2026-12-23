package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.MainUiState
import com.example.ui.canvas.BikePose
import com.example.ui.canvas.drawDetailedBike
import com.example.ui.formatCoins
import com.example.ui.theme.*
import kotlin.math.roundToInt

@Composable
fun OwnedWorkshopScreen(
    state: MainUiState,
    onBack: () -> Unit,
    onWorkJob: (String) -> Unit,
    onRestock: () -> Unit,
    onUpgradeWorkshop: () -> Unit,
    onHireStaff: (String) -> Unit,
    onToggleJockeyHelp: () -> Unit,
    onAcceptBadOffer: () -> Unit = {},
    onRejectBadOffer: () -> Unit = {},
    onStartRivalDuel: () -> Unit = {},
    onChangeOilCheap: () -> Unit = {},
    onChangeOilRival: () -> Unit = {},
    onOpenMechanicDuel: () -> Unit = {},
    onOpenRareTips: () -> Unit = {},
    onOpenNightMarket: () -> Unit = {},
    onSubmitCustomOrder: (String, CustomOrderTune) -> Unit = { _, _ -> },
    onRejectCustomOrder: (String) -> Unit = {},
    onToggleCustomOrderHelper: (String, String) -> Unit = { _, _ -> },
) {
    BackHandler { onBack() }
    val ow = state.progress.ownedWorkshop
    Column(modifier = Modifier.fillMaxSize().background(NightBg)) {
        CleanTopBar("BENGKEL SENDIRI • LV.${ow.level}", state.progress.coins, state.progress.wins, state.progress.losses, onBack = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 10.dp),
        ) {
            item {
                Surface(color = NightSurface, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, NitroCyan), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("Stok Part: ${ow.stockParts} • Selesai: ${ow.totalJobsDone} motor", color = TextPrimary, fontWeight = FontWeight.Black, fontSize = 12.sp)
                            Text("Total Pendapatan: ${formatCoins(ow.totalEarnedCoins)} Koin", color = CoinGold, fontSize = 10.5.sp)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(onClick = onRestock, modifier = Modifier.heightIn(min = 48.dp).testTag("ow_restock"), colors = ButtonDefaults.buttonColors(containerColor = SodiumAmber, contentColor = NightBg)) {
                                Text("Kulakan +10 (${ow.restockCost})", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                            if (ow.level < 5) {
                                Button(onClick = onUpgradeWorkshop, modifier = Modifier.heightIn(min = 48.dp).testTag("ow_upgrade"), colors = ButtonDefaults.buttonColors(containerColor = CoinGold, contentColor = NightBg)) {
                                    Text("Upgrade Lv.${ow.level + 1} (${formatCoins(ow.upgradeCost)})", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
            item {
                RivalWorkshopCard(
                    rw = state.progress.rivalWorkshop,
                    onAcceptBadOffer = onAcceptBadOffer,
                    onRejectBadOffer = onRejectBadOffer,
                    onStartDecisiveRace = onStartRivalDuel,
                    onChangeOilCheap = onChangeOilCheap,
                    onChangeOilRival = onChangeOilRival,
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onOpenMechanicDuel, modifier = Modifier.weight(1f).height(48.dp).testTag("ow_mech_duel_btn")) {
                        Text("Duel Mekanik", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(onClick = onOpenRareTips, modifier = Modifier.weight(1f).height(48.dp).testTag("ow_rare_tips_btn")) {
                        Text("Peta Part Langka", fontSize = 10.sp, color = CoinGold)
                    }
                    OutlinedButton(onClick = onOpenNightMarket, modifier = Modifier.weight(1f).height(48.dp).testTag("ow_night_market_btn")) {
                        Text("Pasar Malam", fontSize = 10.sp, color = NitroCyan)
                    }
                }
            }
            item {
                CustomOrdersSection(
                    orders = state.progress.customOrders,
                    onSubmitOrder = onSubmitCustomOrder,
                    onRejectOrder = onRejectCustomOrder,
                    onToggleHelper = onToggleCustomOrderHelper,
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Mekanik:", color = TextSecondary, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    WorkshopCatalog.staffPool.forEach { st ->
                        val hired = st.id in ow.hiredStaffIds
                        OutlinedButton(
                            onClick = { onHireStaff(st.id) },
                            enabled = !hired,
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) { Text(if (hired) "${st.name} ✓" else "${st.name} (${formatCoins(st.hireCost)})", fontSize = 9.5.sp) }
                    }
                    FilterChip(
                        selected = ow.jockeyHelping,
                        onClick = onToggleJockeyHelp,
                        label = { Text("Joki Bantu", fontSize = 10.sp) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
            items(ow.activeJobs) { job ->
                val b = BikeCatalog.byId(job.bikeId)
                Surface(color = NightSurface, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, NightBorder), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${job.customerName} • ${b.shortName} (${job.jobType.label})", color = TextPrimary, fontWeight = FontWeight.Black, fontSize = 12.sp)
                            Text("\"${job.note}\" • Stok: ${job.jobType.stockUsed} • Bayaran: ${formatCoins(job.payoutCoins)}", color = TextSecondary, fontSize = 10.sp)
                            LinearProgressIndicator(
                                progress = { (job.progress.toFloat() / job.jobType.workSteps.coerceAtLeast(1)).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth(0.75f).padding(top = 6.dp).height(6.dp),
                                color = TachGreen,
                            )
                        }
                        Button(
                            onClick = { onWorkJob(job.id) },
                            colors = ButtonDefaults.buttonColors(containerColor = TachGreen, contentColor = NightBg),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("ow_work_${job.id}"),
                        ) { Text("KERJAKAN (${job.progress}/${job.jobType.workSteps})", fontWeight = FontWeight.Black, fontSize = 10.sp) }
                    }
                }
            }
        }
    }
}

@Composable
fun PartsMarketScreen(
    state: MainUiState,
    onBack: () -> Unit,
    onBuy: (String) -> Unit,
    onSell: (String) -> Unit,
    onHaggle: (Int) -> Unit,
) {
    BackHandler { onBack() }
    val pm = state.progress.partsMarket
    val mult = state.progress.touring.currentCity.priceMult
    var haggleDraft by remember(pm.rareOffer?.id) { mutableIntStateOf(((pm.rareOffer?.askPrice ?: 2000) * 0.8f).roundToInt()) }

    Column(modifier = Modifier.fillMaxSize().background(NightBg)) {
        CleanTopBar("PASAR PART • ${state.progress.touring.currentCity.shortName}", state.progress.coins, state.progress.wins, state.progress.losses, onBack = onBack)
        LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 10.dp)) {
            pm.rareOffer?.let { offer ->
                val rp = RarePartCatalog.byId(offer.rarePartId)
                item {
                    Surface(color = Color(0xFF1F1633), shape = RoundedCornerShape(12.dp), border = BorderStroke(1.5.dp, CoinGold), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("🔥 PART LANGKA BEKAS: ${rp?.name ?: "Part Langka"}", color = CoinGold, fontWeight = FontWeight.Black, fontSize = 13.sp)
                            Text("Minta: ${formatCoins(offer.askPrice)} • Emosi Penjual: ${offer.sellerAnger}/3 • ${offer.note}", color = TextSecondary, fontSize = 10.sp)
                            Slider(
                                value = haggleDraft.toFloat(),
                                onValueChange = { haggleDraft = it.roundToInt() },
                                valueRange = (offer.askPrice * 0.55f)..offer.askPrice.toFloat(),
                            )
                            Button(
                                onClick = { onHaggle(haggleDraft) },
                                enabled = offer.sellerAnger < 3,
                                colors = ButtonDefaults.buttonColors(containerColor = CoinGold, contentColor = NightBg),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("pm_haggle"),
                            ) { Text("TAWAR ${formatCoins(haggleDraft)} KOIN", fontWeight = FontWeight.Black) }
                        }
                    }
                }
            }
            items(PartsMarketCatalog.parts) { part ->
                val todayRaw = pm.todayPrices[part.id] ?: part.basePrice
                val yestRaw = pm.yesterdayPrices[part.id] ?: part.basePrice
                val price = (todayRaw * mult).roundToInt()
                val diff = todayRaw - yestRaw
                val qty = pm.inventory[part.id] ?: 0
                Surface(color = NightSurface, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, NightBorder), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${part.name} (Stokmu: $qty)", color = TextPrimary, fontWeight = FontWeight.Black, fontSize = 12.sp)
                            Text(
                                "Hari ini: ${formatCoins(price)} • ${if (diff >= 0) "▲ +$diff" else "▼ $diff"} dr kemarin",
                                color = if (diff >= 0) TachGreen else RedlineCrimson,
                                fontSize = 10.sp,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(onClick = { onBuy(part.id) }, modifier = Modifier.heightIn(min = 48.dp), colors = ButtonDefaults.buttonColors(containerColor = NitroCyan, contentColor = NightBg)) {
                                Text("BELI", fontWeight = FontWeight.Black, fontSize = 10.sp)
                            }
                            OutlinedButton(onClick = { onSell(part.id) }, enabled = qty > 0, modifier = Modifier.heightIn(min = 48.dp)) {
                                Text("JUAL", fontWeight = FontWeight.Bold, fontSize = 10.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SponsorContractScreen(
    state: MainUiState,
    onBack: () -> Unit,
    onAccept: (String) -> Unit,
    onDrop: () -> Unit,
) {
    BackHandler { onBack() }
    val active = state.progress.activeSponsorContract
    Column(modifier = Modifier.fillMaxSize().background(NightBg)) {
        CleanTopBar("SPONSOR & KONTRAK", state.progress.coins, state.progress.wins, state.progress.losses, onBack = onBack)
        LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 10.dp)) {
            if (active != null) {
                val def = active.def
                item {
                    Surface(color = NightSurfaceElevated, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.5.dp, TachGreen), modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("KONTRAK AKTIF: ${def.brandName} (Lv.${active.level})", color = TachGreen, fontWeight = FontWeight.Black, fontSize = 13.sp)
                                Text("Target: ${def.goalType.label} ${active.progress}/${def.targetCount} • Sisa ${def.raceLimit - active.racesUsed} balap", color = TextPrimary, fontSize = 11.sp)
                                Text("Bonus Menang +${formatCoins(active.effectiveWinBonus)} • Bonus Target +${formatCoins(active.effectiveCompletionBonus)} • Stiker: [${def.stickerText}]", color = CoinGold, fontSize = 10.sp)
                            }
                            OutlinedButton(onClick = onDrop, modifier = Modifier.heightIn(min = 48.dp)) { Text("Putus", fontSize = 10.sp) }
                        }
                    }
                }
            }
            items(SponsorContractCatalog.offers) { offer ->
                val isCur = active?.contractId == offer.id
                Surface(color = NightSurface, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, if (isCur) CoinGold else NightBorder), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${offer.brandName} • Stiker [${offer.stickerText}]", color = TextPrimary, fontWeight = FontWeight.Black, fontSize = 12.sp)
                            Text("Target: ${offer.targetCount} ${offer.goalType.label} dlm ${offer.raceLimit} balap", color = TextSecondary, fontSize = 10.sp)
                            Text("Menang +${formatCoins(offer.winBonusCoins)} • Selesai +${formatCoins(offer.completionBonus)}", color = CoinGold, fontSize = 10.sp)
                        }
                        Button(
                            onClick = { onAccept(offer.id) },
                            enabled = !isCur,
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) { Text(if (isCur) "AKTIF" else "AMBIL", fontWeight = FontWeight.Black, fontSize = 10.sp) }
                    }
                }
            }
        }
    }
}

@Composable
fun FrameModScreen(
    state: MainUiState,
    onBack: () -> Unit,
    onApply: (String, BikeFrameMod) -> Unit,
    onReset: (String) -> Unit,
    onRepairCrack: (String) -> Unit,
) {
    BackHandler { onBack() }
    val bike = state.selectedBike
    val saved = state.progress.frameModOf(bike.id)
    var cut by remember(bike.id, saved) { mutableFloatStateOf(saved.frameCut) }
    var arm by remember(bike.id, saved) { mutableFloatStateOf(saved.swingArmStretch) }
    var fork by remember(bike.id, saved) { mutableFloatStateOf(saved.forkAngleDeg) }
    var seat by remember(bike.id, saved) { mutableFloatStateOf(saved.seatOffsetY) }
    var bar by remember(bike.id, saved) { mutableFloatStateOf(saved.handleOffsetY) }
    val previewMod = BikeFrameMod(cut, arm, fork, seat, bar, saved.isCracked)

    Column(modifier = Modifier.fillMaxSize().background(NightBg)) {
        CleanTopBar("MODIF RANGKA BEBAS • ${bike.shortName.uppercase()}", state.progress.coins, state.progress.wins, state.progress.losses, onBack = onBack)
        Row(modifier = Modifier.fillMaxSize().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                modifier = Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(14.dp)).background(NightSurface).border(1.dp, NightBorder, RoundedCornerShape(14.dp)),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawDetailedBike(
                        bike = bike,
                        colorOption = state.colorOf(bike),
                        centerX = size.width * 0.5f,
                        groundY = size.height * 0.78f,
                        scale = 1.05f,
                        pose = BikePose(
                            showRider = false,
                            showHeadlightBeam = false,
                            visualUpgrades = state.upgradesOf(bike.id).visualUpgradesFor(
                                bike, state.customOf(bike.id),
                                sponsorStickerText = state.progress.activeSponsorSticker(),
                                frameMod = previewMod,
                                restorationStage = state.progress.restorationStageOf(bike.id),
                            ),
                        ),
                    )
                }
                Text(
                    "Top Speed: ${if (previewMod.topSpeedBonusKmh >= 0) "+" else ""}${"%.1f".format(previewMod.topSpeedBonusKmh)} • Anti-Wheelie: ${"%.0f".format((1f - previewMod.wheelieFactor) * 100)}%",
                    color = if (saved.isCracked) RedlineCrimson else TachGreen,
                    fontSize = 11.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.TopCenter).padding(10.dp),
                )
                if (saved.isCracked) {
                    Button(
                        onClick = { onRepairCrack(bike.id) },
                        colors = ButtonDefaults.buttonColors(containerColor = RedlineCrimson),
                        modifier = Modifier.align(Alignment.BottomCenter).padding(10.dp).heightIn(min = 48.dp),
                    ) { Text("LAS RANGKA RETAK (${saved.repairCost})", fontWeight = FontWeight.Black) }
                }
            }
            LazyColumn(modifier = Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                item { Text("Potong Rangka / Ceper: ${(cut * 100).roundToInt()}%", color = TextPrimary, fontSize = 11.sp); Slider(cut, { cut = it }, valueRange = 0f..1f) }
                item { Text("Panjang Swing Arm: ${(arm * 100).roundToInt()}%", color = TextPrimary, fontSize = 11.sp); Slider(arm, { arm = it }, valueRange = 0f..1f) }
                item { Text("Sudut Fork Depan: ${fork.roundToInt()}°", color = TextPrimary, fontSize = 11.sp); Slider(fork, { fork = it }, valueRange = -10f..22f) }
                item { Text("Posisi Jok Y: ${seat.roundToInt()}", color = TextPrimary, fontSize = 11.sp); Slider(seat, { seat = it }, valueRange = -8f..12f) }
                item { Text("Posisi Stang Y: ${bar.roundToInt()}", color = TextPrimary, fontSize = 11.sp); Slider(bar, { bar = it }, valueRange = -10f..14f) }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                        Button(onClick = { onApply(bike.id, previewMod) }, colors = ButtonDefaults.buttonColors(containerColor = TachGreen, contentColor = NightBg), modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Text("TERAPKAN (${BikeFrameMod.APPLY_COST})", fontWeight = FontWeight.Black, fontSize = 11.sp)
                        }
                        OutlinedButton(onClick = { onReset(bike.id) }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("STANDAR", fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EcuMapScreen(
    state: MainUiState,
    onBack: () -> Unit,
    onSelectSlot: (EcuMapSlot) -> Unit,
    onSaveCurve: (EcuMapSlot, EcuMapCurve) -> Unit,
) {
    BackHandler { onBack() }
    val slot = state.progress.activeEcuMapSlot
    val saved = state.progress.ecuCurveOf(slot)
    var fl by remember(slot, saved) { mutableIntStateOf(saved.fuelLow) }
    var fm by remember(slot, saved) { mutableIntStateOf(saved.fuelMid) }
    var fh by remember(slot, saved) { mutableIntStateOf(saved.fuelHigh) }
    var il by remember(slot, saved) { mutableIntStateOf(saved.ignLow) }
    var im by remember(slot, saved) { mutableIntStateOf(saved.ignMid) }
    var ih by remember(slot, saved) { mutableIntStateOf(saved.ignHigh) }
    val curCurve = EcuMapCurve(fl, fm, fh, il, im, ih)
    val eval = EcuMapEvaluator.evaluate(curCurve, state.upgradesOf(state.selectedBike.id).engineSpecTier, state.progress.equippedFuelOf(state.selectedBike.id))

    Column(modifier = Modifier.fillMaxSize().background(NightBg)) {
        CleanTopBar("ECU MAPPING • PRESET ${slot.label.uppercase()}", state.progress.coins, state.progress.wins, state.progress.losses, onBack = onBack)
        Row(modifier = Modifier.fillMaxSize().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    EcuMapSlot.entries.forEach { s ->
                        FilterChip(selected = s == slot, onClick = { onSelectSlot(s) }, label = { Text(s.label, fontSize = 11.sp) }, modifier = Modifier.heightIn(min = 48.dp))
                    }
                }
                Canvas(modifier = Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(12.dp)).background(NightSurface).border(1.dp, NightBorder, RoundedCornerShape(12.dp))) {
                    val midY = size.height * 0.5f
                    drawLine(NightBorder, Offset(0f, midY), Offset(size.width, midY), 1.5f)
                    val fuelPath = Path().apply {
                        moveTo(size.width * 0.1f, midY - fl * (size.height * 0.018f))
                        lineTo(size.width * 0.5f, midY - fm * (size.height * 0.018f))
                        lineTo(size.width * 0.9f, midY - fh * (size.height * 0.018f))
                    }
                    val ignPath = Path().apply {
                        moveTo(size.width * 0.1f, midY - il * (size.height * 0.022f))
                        lineTo(size.width * 0.5f, midY - im * (size.height * 0.022f))
                        lineTo(size.width * 0.9f, midY - ih * (size.height * 0.022f))
                    }
                    drawPath(fuelPath, NitroCyan, style = Stroke(5f))
                    drawPath(ignPath, SodiumAmber, style = Stroke(5f))
                }
                Surface(color = NightSurface, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("Skor Map: ${eval.scorePercent}% • Power x${"%.2f".format(eval.powerMult)} • Panas x${"%.2f".format(eval.heatMult)}", color = if (eval.scorePercent >= 78) TachGreen else SodiumAmber, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        Text(eval.comment, color = TextSecondary, fontSize = 10.sp)
                    }
                }
            }
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                item { Text("Fuel Low: $fl", color = NitroCyan, fontSize = 10.5.sp); Slider(fl.toFloat(), { fl = it.roundToInt() }, valueRange = -20f..20f) }
                item { Text("Fuel Mid: $fm", color = NitroCyan, fontSize = 10.5.sp); Slider(fm.toFloat(), { fm = it.roundToInt() }, valueRange = -20f..20f) }
                item { Text("Fuel High: $fh", color = NitroCyan, fontSize = 10.5.sp); Slider(fh.toFloat(), { fh = it.roundToInt() }, valueRange = -20f..20f) }
                item { Text("Ignition Low: $il°", color = SodiumAmber, fontSize = 10.5.sp); Slider(il.toFloat(), { il = it.roundToInt() }, valueRange = -15f..15f) }
                item { Text("Ignition Mid: $im°", color = SodiumAmber, fontSize = 10.5.sp); Slider(im.toFloat(), { im = it.roundToInt() }, valueRange = -15f..15f) }
                item { Text("Ignition High: $ih°", color = SodiumAmber, fontSize = 10.5.sp); Slider(ih.toFloat(), { ih = it.roundToInt() }, valueRange = -15f..15f) }
                item {
                    Button(onClick = { onSaveCurve(slot, curCurve) }, colors = ButtonDefaults.buttonColors(containerColor = TachGreen, contentColor = NightBg), modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Text("SIMPAN MAP ${slot.label.uppercase()}", fontWeight = FontWeight.Black)
                    }
                }
            }
        }
    }
}

@Composable
fun RestorationScreen(
    state: MainUiState,
    onBack: () -> Unit,
    onBuyJunker: (JunkerOffer) -> Unit,
    onAdvanceStage: (String) -> Unit,
) {
    BackHandler { onBack() }
    val bike = state.selectedBike
    val stage = state.progress.restorationStageOf(bike.id)
    val nextCost = RestorationCatalog.costForNextStage(bike, stage)
    val ownedProjects = state.progress.ownedBikeIds.filter { state.progress.restorationStageOf(it) < 5 }

    Column(modifier = Modifier.fillMaxSize().background(NightBg)) {
        CleanTopBar("RESTORASI MOTOR RONGSOK", state.progress.coins, state.progress.wins, state.progress.losses, onBack = onBack)
        LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 10.dp)) {
            if (ownedProjects.isNotEmpty() || stage < 5) {
                item {
                    Surface(color = NightSurfaceElevated, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.5.dp, SodiumAmber), modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Proyek Aktif: ${bike.shortName}", color = TextPrimary, fontWeight = FontWeight.Black, fontSize = 13.sp)
                                Text("Tahap $stage/5: ${RestorationStage.fromStep(stage).label}", color = SodiumAmber, fontSize = 11.sp)
                                LinearProgressIndicator(progress = { stage / 5f }, modifier = Modifier.fillMaxWidth(0.8f).padding(top = 6.dp).height(6.dp), color = CoinGold)
                            }
                            if (stage < 5) {
                                Button(onClick = { onAdvanceStage(bike.id) }, colors = ButtonDefaults.buttonColors(containerColor = TachGreen, contentColor = NightBg), modifier = Modifier.heightIn(min = 48.dp)) {
                                    Text("LANJUT (${formatCoins(nextCost)})", fontWeight = FontWeight.Black, fontSize = 10.sp)
                                }
                            } else {
                                Text("SELESAI! ✓", color = TachGreen, fontWeight = FontWeight.Black)
                            }
                        }
                    }
                }
            }
            item { Text("Bahan Rongsok Langka", color = CoinGold, fontWeight = FontWeight.Black, fontSize = 12.sp) }
            items(RestorationCatalog.rareJunkers) { offer ->
                val owned = offer.bikeId in state.progress.ownedBikeIds
                Surface(color = NightSurface, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, NightBorder), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(offer.hintLabel, color = TextPrimary, fontWeight = FontWeight.Black, fontSize = 12.sp)
                            Text("Harga rongsok super murah: ${formatCoins(offer.askPrice)} Koin", color = CoinGold, fontSize = 10.sp)
                        }
                        Button(onClick = { onBuyJunker(offer) }, enabled = !owned, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text(if (owned) "PUNYA" else "BELI RONGSOK", fontWeight = FontWeight.Black, fontSize = 10.sp)
                        }
                    }
                }
            }
        }
    }
}
