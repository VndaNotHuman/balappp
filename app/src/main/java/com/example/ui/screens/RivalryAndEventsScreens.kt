package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.MainUiState
import com.example.ui.formatCoins
import com.example.ui.theme.*
import kotlin.math.roundToInt

@Composable
fun NightMarketScreen(
    state: MainUiState,
    onBack: () -> Unit,
    onToggleDayNight: () -> Unit,
    onBuyItem: (NightMarketStallItem, Boolean) -> Unit,
    onBuyRarePart: (String, Int) -> Unit,
    onPlayMiniGame: (String) -> Unit,
) {
    BackHandler { onBack() }
    val nm = state.progress.nightMarket
    Column(modifier = Modifier.fillMaxSize().background(NightBg)) {
        CleanTopBar(
            title = "PASAR MALAM • ${nm.spot.label}",
            coins = state.progress.coins,
            wins = state.progress.wins,
            losses = state.progress.losses,
            onBack = onBack,
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Surface(
                    color = if (nm.isNight) Color(0xFF1A1430) else Color(0xFF282018),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, if (nm.isNight) CoinGold else SodiumAmber),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (nm.isNight) "BUKA • Pindah lokasi ${nm.daysUntilMove} hari lagi" else "TUTUP (Siang Hari)",
                                color = if (nm.isNight) CoinGold else SodiumAmber,
                                fontWeight = FontWeight.Black,
                                fontSize = 13.sp,
                            )
                            Text(
                                text = if (nm.jockeyAskedSnack) "Joki permanen: \"Bang, mampir beli kopi & martabak dong!\"" else "Ada lapak aksesoris, makanan tim, part langka & lapak rival!",
                                color = TextSecondary,
                                fontSize = 10.5.sp,
                            )
                        }
                        Button(
                            onClick = onToggleDayNight,
                            modifier = Modifier.height(48.dp).testTag("nm_toggle_time"),
                            colors = ButtonDefaults.buttonColors(containerColor = if (nm.isNight) NightSurfaceElevated else SodiumAmber),
                        ) {
                            Text(if (nm.isNight) "Ke Siang" else "Ke Malam", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            item {
                Surface(
                    color = NightSurface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, NitroCyan),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Mini-Game Pasar Malam (100 Koin / main)", color = NitroCyan, fontWeight = FontWeight.Black, fontSize = 12.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onPlayMiniGame("Lempar Gelang") },
                                enabled = nm.isNight,
                                modifier = Modifier.weight(1f).height(48.dp).testTag("nm_ring_toss"),
                            ) { Text("Lempar Gelang", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                            Button(
                                onClick = { onPlayMiniGame("Tembak Kaleng") },
                                enabled = nm.isNight,
                                modifier = Modifier.weight(1f).height(48.dp).testTag("nm_can_shoot"),
                                colors = ButtonDefaults.buttonColors(containerColor = SodiumAmber, contentColor = Color(0xFF1A1000)),
                            ) { Text("Tembak Kaleng", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                        }
                        if (nm.lastMiniGameResult.isNotBlank()) {
                            Text(nm.lastMiniGameResult, color = CoinGold, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            item {
                Surface(
                    color = NightSurface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, TachGreen),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Lapak Part Langka Anti Overheat & Oil Cooler", color = TachGreen, fontWeight = FontWeight.Black, fontSize = 12.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val hasAnti = "rare_anti_overheat" in state.progress.unlockedRarePartIds
                            val hasCool = "rare_oil_cooler" in state.progress.unlockedRarePartIds
                            Button(
                                onClick = { onBuyRarePart("rare_anti_overheat", 4200) },
                                enabled = nm.isNight && !hasAnti,
                                modifier = Modifier.weight(1f).height(48.dp).testTag("nm_buy_anti_overheat"),
                            ) { Text(if (hasAnti) "Anti Overheat ✓" else "Anti Overheat 4.200", fontSize = 10.sp) }
                            Button(
                                onClick = { onBuyRarePart("rare_oil_cooler", 2600) },
                                enabled = nm.isNight && !hasCool,
                                modifier = Modifier.weight(1f).height(48.dp).testTag("nm_buy_oil_cooler"),
                                colors = ButtonDefaults.buttonColors(containerColor = NitroCyan, contentColor = Color(0xFF001C26)),
                            ) { Text(if (hasCool) "Oil Cooler ✓" else "Oil Cooler 2.600", fontSize = 10.sp) }
                        }
                    }
                }
            }

            items(NightMarketStallItem.entries) { item ->
                val rivalPrice = (item.baseCost * nm.rivalStallPriceCut).roundToInt()
                Surface(
                    color = NightSurface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, NightBorder),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${item.label} • ${item.category}", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text(item.note, color = TextSecondary, fontSize = 10.sp)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(
                                onClick = { onBuyItem(item, false) },
                                enabled = nm.isNight,
                                modifier = Modifier.height(48.dp).testTag("nm_buy_${item.id}"),
                            ) { Text(formatCoins(item.baseCost), fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                            OutlinedButton(
                                onClick = { onBuyItem(item, true) },
                                enabled = nm.isNight,
                                modifier = Modifier.height(48.dp).testTag("nm_rival_${item.id}"),
                            ) { Text("Rival ${formatCoins(rivalPrice)}", fontSize = 9.5.sp, color = RedlineCrimson) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RarePartTipsScreen(
    state: MainUiState,
    onBack: () -> Unit,
    onBuyTip: (String) -> Unit,
    onClaimTip: (String) -> Unit,
    onRefreshWarkop: () -> Unit,
    onGoTouring: () -> Unit,
) {
    BackHandler { onBack() }
    val tips = state.progress.rarePartTips
    Column(modifier = Modifier.fillMaxSize().background(NightBg)) {
        CleanTopBar(
            title = "PETA PART LANGKA",
            coins = state.progress.coins,
            wins = state.progress.wins,
            losses = state.progress.losses,
            onBack = onBack,
        )
        Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Asli: ${tips.foundCount} • Zonk: ${tips.zonkCount} • Kota sekarang: ${state.progress.touring.currentCity.shortName}", color = TextSecondary, fontSize = 11.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = onRefreshWarkop, modifier = Modifier.height(48.dp).testTag("tips_warkop_btn")) {
                        Text("Cari Gosip Warkop", fontSize = 10.sp, color = CoinGold)
                    }
                    Button(onClick = onGoTouring, modifier = Modifier.height(48.dp).testTag("tips_touring_btn")) {
                        Text("Touring", fontSize = 10.sp)
                    }
                }
            }
            if (tips.lastMessage.isNotBlank()) {
                Text(tips.lastMessage, color = TachGreen, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (tips.activeTips.isEmpty()) {
                    item {
                        Surface(color = NightSurface, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Text("Belum ada info part langka aktif. Mampir ke warkop atau selesaiin beberapa balap!", color = TextSecondary, fontSize = 12.sp, modifier = Modifier.padding(16.dp))
                        }
                    }
                }
                items(tips.activeTips, key = { it.id }) { tip ->
                    Surface(
                        color = NightSurface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (tip.bought) NitroCyan else NightBorder),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${tip.targetName} • ${tip.city.name}", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                Text("Sumber: ${tip.source.label} • Keyakinan ${tip.reliabilityPercent}% • Sisa ${tip.racesLeft} balap", color = TextSecondary, fontSize = 10.sp)
                                if (tip.jockeyWantsIt) {
                                    Text("Joki permanen: \"Bos, barang ini cocok banget buat motor impianku!\"", color = CoinGold, fontSize = 9.5.sp)
                                }
                            }
                            if (!tip.bought) {
                                Button(
                                    onClick = { onBuyTip(tip.id) },
                                    modifier = Modifier.height(48.dp).testTag("tip_buy_${tip.id}"),
                                    colors = ButtonDefaults.buttonColors(containerColor = SodiumAmber, contentColor = Color(0xFF1A1000)),
                                ) { Text("Beli ${formatCoins(tip.tipPrice)}", fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                            } else {
                                Button(
                                    onClick = { onClaimTip(tip.id) },
                                    modifier = Modifier.height(48.dp).testTag("tip_claim_${tip.id}"),
                                    colors = ButtonDefaults.buttonColors(containerColor = TachGreen, contentColor = Color(0xFF00210D)),
                                ) { Text("Cek Lokasi", fontSize = 10.sp, fontWeight = FontWeight.Black) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MechanicDuelSetupScreen(
    state: MainUiState,
    onBack: () -> Unit,
    onStartDuel: (MechanicDuelTune) -> Unit,
    onDecline: () -> Unit,
) {
    BackHandler { onBack() }
    val md = state.progress.mechanicDuel
    var gearRear by remember { mutableIntStateOf(40) }
    var exhaustLvl by remember { mutableIntStateOf(1) }
    var boreTier by remember { mutableIntStateOf(1) }
    var radLvl by remember { mutableIntStateOf(1) }
    var oilCooler by remember { mutableStateOf(false) }

    val tune = MechanicDuelTune(gearRear = gearRear, exhaustLevel = exhaustLvl, boreTier = boreTier, radiatorLevel = radLvl, hasOilCooler = oilCooler)
    val cost = tune.cost()
    val overBudget = cost > md.budgetCoins

    Column(modifier = Modifier.fillMaxSize().background(NightBg)) {
        CleanTopBar(
            title = "DUEL MEKANIK • TARUHAN ${formatCoins(md.wagerCoins)}",
            coins = state.progress.coins,
            wins = state.progress.wins,
            losses = state.progress.losses,
            onBack = onBack,
        )
        LazyColumn(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                Surface(color = NightSurface, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, if (overBudget) RedlineCrimson else NitroCyan)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Motor Duel Sementara: ${BikeCatalog.byId(md.bikeId).shortName} (Motor milikmu aman)", color = NitroCyan, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text("Budget: ${formatCoins(cost)} / ${formatCoins(md.budgetCoins)} Koin • Menang ${md.wins} / Kalah ${md.losses}", color = if (overBudget) RedlineCrimson else CoinGold, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        if (md.lastJockeyComment.isNotBlank()) Text("Joki: ${md.lastJockeyComment}", color = TachGreen, fontSize = 10.sp)
                    }
                }
            }
            item {
                Surface(color = NightSurface, shape = RoundedCornerShape(12.dp)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Gear Belakang: $gearRear (Besar = Akselerasi, Kecil = Top Speed)", color = TextPrimary, fontSize = 11.sp)
                        Slider(value = gearRear.toFloat(), onValueChange = { gearRear = it.roundToInt() }, valueRange = 34f..46f)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { boreTier = (boreTier % 3) + 1 }, modifier = Modifier.weight(1f).height(48.dp)) { Text("Bore T$boreTier", fontSize = 11.sp) }
                            Button(onClick = { exhaustLvl = (exhaustLvl % 3) + 1 }, modifier = Modifier.weight(1f).height(48.dp)) { Text("Knalpot L$exhaustLvl", fontSize = 11.sp) }
                            Button(onClick = { radLvl = (radLvl % 3) + 1 }, modifier = Modifier.weight(1f).height(48.dp)) { Text("Radiator L$radLvl", fontSize = 11.sp) }
                            OutlinedButton(onClick = { oilCooler = !oilCooler }, modifier = Modifier.weight(1f).height(48.dp)) {
                                Text(if (oilCooler) "Oil Cooler ✓" else "+Oil Cooler", fontSize = 10.sp, color = if (oilCooler) TachGreen else TextPrimary)
                            }
                        }
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onDecline, modifier = Modifier.weight(0.4f).height(48.dp).testTag("mech_duel_decline")) {
                        Text("Tolak", color = RedlineCrimson, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { onStartDuel(tune) },
                        enabled = !overBudget,
                        modifier = Modifier.weight(0.6f).height(48.dp).testTag("mech_duel_start"),
                        colors = ButtonDefaults.buttonColors(containerColor = TachGreen, contentColor = Color(0xFF00210D)),
                    ) { Text("GAS DUEL! (Joki yang Bawa)", fontWeight = FontWeight.Black) }
                }
            }
        }
    }
}

@Composable
fun RivalWorkshopCard(
    rw: RivalWorkshopState,
    onAcceptBadOffer: () -> Unit,
    onRejectBadOffer: () -> Unit,
    onStartDecisiveRace: () -> Unit,
    onChangeOilCheap: () -> Unit,
    onChangeOilRival: () -> Unit,
) {
    Surface(
        color = NightSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, RedlineCrimson.copy(alpha = 0.7f)),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${rw.workshopName} (${rw.ownerName})", color = RedlineCrimson, fontWeight = FontWeight.Black, fontSize = 12.sp)
                Text("Rep Kamu ${rw.playerReputation} vs ${rw.rivalReputation}", color = CoinGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            if (rw.lastGossip.isNotBlank()) Text(rw.lastGossip, color = TextSecondary, fontSize = 10.sp)
            if (rw.isRivalClosed) Text("Bengkel rival TUTUP sementara (${rw.rivalClosedRacesLeft} balap).", color = TachGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            if (rw.isPlayerClosed) Text("Bengkelmu sepi sementara (${rw.playerClosedRacesLeft} balap).", color = RedlineCrimson, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            rw.pendingBadOffer?.let { offer ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${offer.title} (${offer.price} Koin, rawan KW!)", color = SodiumAmber, fontSize = 10.sp, modifier = Modifier.weight(1f))
                    Button(onClick = onAcceptBadOffer, modifier = Modifier.height(48.dp)) { Text("Ambil", fontSize = 10.sp) }
                    OutlinedButton(onClick = onRejectBadOffer, modifier = Modifier.height(48.dp)) { Text("Tolak", fontSize = 10.sp) }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(onClick = onChangeOilCheap, modifier = Modifier.weight(1f).height(48.dp)) { Text("Ganti Oli (110)", fontSize = 10.sp) }
                OutlinedButton(onClick = onChangeOilRival, modifier = Modifier.weight(1f).height(48.dp)) { Text("Oli Rival (260)", fontSize = 9.5.sp, color = RedlineCrimson) }
                if (rw.canTriggerDecisiveRace) {
                    Button(
                        onClick = onStartDecisiveRace,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("rival_workshop_duel_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = RedlineCrimson),
                    ) { Text("Duel Penentu!", fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

@Composable
fun RookieBasecampPanel(
    rookie: RookieState,
    ownedBikeIds: Set<String>,
    onTrain: () -> Unit,
    onToggleLoan: (String) -> Unit,
    onStartDebut: () -> Unit,
    onStartSpar: () -> Unit,
) {
    Surface(
        color = NightSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (rookie.joinedRival) RedlineCrimson else TachGreen),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Anak Baru: ${rookie.name} • Lv.${rookie.level} (${rookie.stage.label})", color = TachGreen, fontWeight = FontWeight.Black, fontSize = 12.sp)
            Text(rookie.lastNote, color = TextSecondary, fontSize = 10.sp)
            Text("Sifat: ${rookie.trait} • Loyalitas ${rookie.loyalty}% • Cemburu joki ${rookie.jockeyJealousy}%", color = CoinGold, fontSize = 9.5.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (!rookie.joinedRival && !rookie.isGraduated) {
                    Button(onClick = onTrain, modifier = Modifier.weight(1f).height(48.dp).testTag("rookie_train_btn")) {
                        Text(if (rookie.stage == RookieStage.DEBUT_MATCH) "Latih Lagi" else "Ajarin!", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    if (rookie.stageStep >= RookieStage.EASY_RACE.step) {
                        Button(
                            onClick = onStartDebut,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("rookie_debut_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = SodiumAmber, contentColor = Color(0xFF1A1000)),
                        ) { Text("Debut Geng", fontSize = 10.sp, fontWeight = FontWeight.Black) }
                    }
                }
                val firstOwned = ownedBikeIds.firstOrNull()
                if (firstOwned != null && !rookie.joinedRival) {
                    OutlinedButton(onClick = { onToggleLoan(firstOwned) }, modifier = Modifier.weight(1f).height(48.dp)) {
                        Text(if (rookie.loanedBikeId != null) "Tarik Motor" else "Pinjami Motor", fontSize = 9.5.sp)
                    }
                }
                OutlinedButton(onClick = onStartSpar, modifier = Modifier.weight(1f).height(48.dp).testTag("jockey_spar_btn")) {
                    Text("Sparring Joki", fontSize = 9.5.sp, color = NitroCyan)
                }
            }
        }
    }
}

@Composable
fun JockeyBusinessCard(
    biz: JockeyBusinessState,
    jockeyWallet: Int,
    onOpen: (JockeyBusinessType) -> Unit,
    onInvest: () -> Unit,
    onToggleRookie: () -> Unit,
) {
    Surface(
        color = NightSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (biz.isOpen) CoinGold else NightBorder),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = if (biz.isOpen) "${biz.businessName} • ${biz.status.label}" else "Usaha Joki Permanen (Dompet Joki: ${formatCoins(jockeyWallet)})",
                color = CoinGold,
                fontWeight = FontWeight.Black,
                fontSize = 12.sp,
            )
            if (biz.isOpen) {
                Text("Modal: ${formatCoins(biz.capitalCoins)} • Profit siklus terakhir: ${biz.lastCycleProfit} • Bagi hasilmu: ${formatCoins(biz.totalPlayerSharePaid)}", color = TextSecondary, fontSize = 10.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(onClick = onInvest, modifier = Modifier.weight(1f).height(48.dp)) { Text("Invest +500", fontSize = 10.sp) }
                    OutlinedButton(onClick = onToggleRookie, modifier = Modifier.weight(1f).height(48.dp)) {
                        Text(if (biz.hiredRookie) "Rookie Bantu ✓" else "Ajak Rookie", fontSize = 10.sp)
                    }
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(onClick = { onOpen(JockeyBusinessType.COFFEE_STALL) }, modifier = Modifier.weight(1f).height(48.dp)) { Text("Kopi (1.200)", fontSize = 10.sp) }
                    Button(onClick = { onOpen(JockeyBusinessType.BRANCH_WORKSHOP) }, modifier = Modifier.weight(1f).height(48.dp)) { Text("Cabang (2.800)", fontSize = 10.sp) }
                }
            }
        }
    }
}

@Composable
fun JockeyDuelCard(
    jd: JockeyDuelState,
    onStartDuel: () -> Unit,
) {
    Surface(
        color = NightSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (jd.pendingChallenge) NitroCyan else NightBorder),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Duel Joki 1v1 • Menang ${jd.wins} / Kalah ${jd.losses}", color = NitroCyan, fontWeight = FontWeight.Black, fontSize = 12.sp)
            Text("Lawan: ${jd.opponentName} (${jd.opponentPersonality.label}) • Taruhan ${formatCoins(jd.wagerCoins)}", color = TextSecondary, fontSize = 10.sp)
            if (jd.injuredRacesLeft > 0) Text("Joki lagi cedera (${jd.injuredRacesLeft} balap).", color = RedlineCrimson, fontSize = 10.sp)
            Button(
                onClick = onStartDuel,
                enabled = jd.injuredRacesLeft <= 0,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("jockey_duel_start_btn"),
            ) { Text("Terima Duel Joki! (Kasih Instruksi Live)", fontSize = 10.5.sp, fontWeight = FontWeight.Black) }
        }
    }
}
