package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BikeCatalog
import com.example.data.RaceMode
import com.example.data.RainForecast
import com.example.data.RandomBikeTheme
import com.example.data.SpecBikeClass
import com.example.data.TransferJockeyCatalog
import com.example.data.V7Catalog
import com.example.data.V7DriverSlot
import com.example.ui.MainUiState
import com.example.ui.formatCoins
import com.example.ui.theme.CoinGold
import com.example.ui.theme.NightBg
import com.example.ui.theme.NightBorder
import com.example.ui.theme.NightSurface
import com.example.ui.theme.NightSurfaceElevated
import com.example.ui.theme.NitroCyan
import com.example.ui.theme.RedlineCrimson
import com.example.ui.theme.SodiumAmber
import com.example.ui.theme.TachGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SecondJockeySelfOfferBanner(
    state: MainUiState,
    onAccept: () -> Unit,
    onDismiss: () -> Unit,
) {
    val offerId = state.progress.jockeyTransfer.selfOfferCandidateId ?: return
    val cand = TransferJockeyCatalog.byId(offerId) ?: return
    Surface(
        color = Color(0xF212261F),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(2.dp, TachGreen),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .testTag("jockey_self_offer_banner"),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("CHAT TONGKRONGAN • ${cand.name.uppercase()}", color = TachGreen, fontSize = 10.sp, fontWeight = FontWeight.Black)
                Text(
                    "\"Bang, tim lo butuh joki kedua nggak?\"",
                    color = TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "${cand.trait.label} • Transfer: ${if (cand.transferFee == 0) "GRATIS" else formatCoins(cand.transferFee)} • Gaji: ${formatCoins(cand.salaryPerCycle)}",
                    color = CoinGold,
                    fontSize = 9.5.sp,
                )
            }
            Button(
                onClick = onAccept,
                colors = ButtonDefaults.buttonColors(containerColor = TachGreen, contentColor = NightBg),
                modifier = Modifier.heightIn(min = 48.dp).testTag("self_offer_accept"),
            ) {
                Text("TERIMA", fontWeight = FontWeight.Black, fontSize = 10.5.sp)
            }
            OutlinedButton(
                onClick = onDismiss,
                border = BorderStroke(1.dp, TextMuted),
                modifier = Modifier.heightIn(min = 48.dp).testTag("self_offer_reject"),
            ) {
                Text("TOLAK", color = TextSecondary, fontWeight = FontWeight.Bold, fontSize = 10.sp)
            }
        }
    }
}

@Composable
fun V7ModeHubScreen(
    state: MainUiState,
    onBack: () -> Unit,
    onOpenBlackMarket: () -> Unit,
    onStartRace: (RaceMode, V7DriverSlot?, String?) -> Unit,
    onSetRainForecast: (RainForecast) -> Unit,
    onRerollRandomBike: (RandomBikeTheme) -> Unit,
    onFixRandomBike: () -> Unit,
    onSetSpecClass: (SpecBikeClass) -> Unit,
    onUpdateRelayLeg: (Int, V7DriverSlot, String) -> Unit,
    onToggleRelayBigClass: () -> Unit,
    onUpdateTeam3v3Slot: (Int, V7DriverSlot, String) -> Unit,
    onSetTrackKingSelection: (V7DriverSlot, String) -> Unit,
    onCashOutTrackKing: () -> Unit,
    onStartNewBracket: (Boolean) -> Unit,
    onStartNewSpecTourney: (SpecBikeClass) -> Unit,
    onResolveSmuggledRaid: (Boolean) -> Unit,
    onDismissNotice: () -> Unit,
) {
    BackHandler { onBack() }
    val mode = state.activeV7HubMode
    val v7 = state.progress.v7
    val rec = v7.recordOf(mode.key)
    val ownedBikes = remember(state.progress.ownedBikeIds) {
        state.progress.ownedBikeIds.map { BikeCatalog.byId(it) }.ifEmpty { listOf(state.selectedBike) }
    }
    val smuggledOwned = remember(ownedBikes) {
        ownedBikes.filter { BikeCatalog.isSmuggledFamily(it.id) }
    }
    var pickedDriver by remember(mode) { mutableStateOf(V7DriverSlot.SELF) }
    var pickedBikeId by remember(mode, smuggledOwned) {
        mutableStateOf(
            if (mode == RaceMode.SMUGGLED_CHAOS) smuggledOwned.firstOrNull()?.id ?: ""
            else state.selectedBike.id,
        )
    }
    var smuggledConfirmed by remember(mode) { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    if (mode == RaceMode.SMUGGLED_CHAOS) listOf(Color(0xFF1A0710), Color(0xFF0E0618), NightBg)
                    else listOf(Color(0xFF0B1220), Color(0xFF0F1A2E), NightBg),
                ),
            )
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Column(Modifier.fillMaxSize()) {
            CleanTopBar(
                title = mode.label.uppercase(),
                coins = state.progress.coins,
                wins = state.progress.wins,
                losses = state.progress.losses,
                onBack = onBack,
                backTestTag = "v7_hub_back_button",
            )

            // Post-race raid urgent prompt for Mode Selundupan
            if (v7.smuggled.raidPending) {
                Surface(
                    color = Color(0xF02B0B16),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(2.dp, RedlineCrimson),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("POLISI DATANG SESUDAH FINISH!", color = RedlineCrimson, fontWeight = FontWeight.Black, fontSize = 11.5.sp)
                            Text("Kabur (65% lolos, Rep +8) atau bayar denda ${formatCoins(v7.smuggled.raidFineCoins)} Koin.", color = TextPrimary, fontSize = 10.sp)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(
                                onClick = { onResolveSmuggledRaid(true) },
                                colors = ButtonDefaults.buttonColors(containerColor = TachGreen, contentColor = NightBg),
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) { Text("KABUR!", fontWeight = FontWeight.Black, fontSize = 10.sp) }
                            OutlinedButton(
                                onClick = { onResolveSmuggledRaid(false) },
                                border = BorderStroke(1.dp, RedlineCrimson),
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) { Text("DENDA", color = RedlineCrimson, fontWeight = FontWeight.Bold, fontSize = 10.sp) }
                        }
                    }
                }
            }

            state.noticeMessage?.let { msg ->
                Surface(
                    onClick = onDismissNotice,
                    color = NitroCyan.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, NitroCyan),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
                ) {
                    Text(msg, color = TextPrimary, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp),
                contentPadding = PaddingValues(vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    Surface(
                        color = NightSurface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, NightBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("REKOR MODE: ${rec.shortText()}", color = CoinGold, fontSize = 10.5.sp, fontWeight = FontWeight.Black)
                            Text(v7.rakaBigBikeStatus(), color = NitroCyan, fontSize = 9.5.sp)
                            if (v7.unlockedTitles.isNotEmpty()) {
                                Text("Gelar: ${v7.unlockedTitles.joinToString(" • ")}", color = TachGreen, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Mode-specific interactive configuration panels
                when (mode) {
                    RaceMode.ESTAFET_3 -> {
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                FilterChip(
                                    selected = !v7.relay.isBigClass,
                                    onClick = { if (v7.relay.isBigClass) onToggleRelayBigClass() },
                                    label = { Text("Estafet Motor Kecil", fontSize = 10.sp) },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                )
                                FilterChip(
                                    selected = v7.relay.isBigClass,
                                    onClick = { if (!v7.relay.isBigClass) onToggleRelayBigClass() },
                                    label = { Text("Estafet Motor Gede", fontSize = 10.sp) },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                )
                            }
                        }
                        item {
                            Text("Leg aktif: ${v7.relay.currentLeg + 1}/3 • Carry gap: ${"%.2f".format(v7.relay.carryGapSec)} dtk", color = SodiumAmber, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        items(v7.relay.legs.indices.toList()) { idx ->
                            val leg = v7.relay.legs[idx]
                            val b = BikeCatalog.byId(leg.bikeId)
                            val sum = V7Catalog.bikeSetupSummary(b, state.progress.upgradesByBike[b.id] ?: com.example.data.BikeUpgradeState(), state.progress.tuningByBike[b.id] ?: com.example.data.BikeTuning())
                            Surface(
                                color = if (idx == v7.relay.currentLeg) Color(0xFF14243D) else NightSurface,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (idx == v7.relay.currentLeg) NitroCyan else NightBorder),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("LEG ${idx + 1}: ${leg.driver.label} • ${b.shortName} ($sum)", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Black)
                                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        V7DriverSlot.entries.forEach { d ->
                                            val avail = d != V7DriverSlot.SECOND || state.progress.jockeyTransfer.secondJockey != null
                                            FilterChip(
                                                selected = leg.driver == d,
                                                onClick = { if (avail) onUpdateRelayLeg(idx, d, leg.bikeId) },
                                                label = { Text(if (avail) d.label else "${d.label} (Kamu)", fontSize = 9.5.sp) },
                                                modifier = Modifier.heightIn(min = 48.dp),
                                            )
                                        }
                                    }
                                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        ownedBikes.forEach { ob ->
                                            FilterChip(
                                                selected = leg.bikeId == ob.id,
                                                onClick = { onUpdateRelayLeg(idx, leg.driver, ob.id) },
                                                label = { Text(ob.shortName, fontSize = 9.5.sp) },
                                                modifier = Modifier.heightIn(min = 48.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    RaceMode.TRACK_KING -> {
                        val tk = v7.trackKing
                        item {
                            Surface(color = Color(0xFF1B1F30), shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, CoinGold), modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("WAVE ${tk.wave} • Hadiah Terkumpul: ${formatCoins(tk.bankedCoins)} Koin", color = CoinGold, fontWeight = FontWeight.Black, fontSize = 12.sp)
                                    Text("Pemegang Gelar: ${tk.holderName} • Rekor Wave: ${tk.bestWave}", color = NitroCyan, fontSize = 10.sp)
                                    Text("Oli tersisa: ${tk.oilCarryPct}% • Capek joki: ${tk.driverFatigueCarry}%", color = TextSecondary, fontSize = 10.sp)
                                    tk.currentChallenger?.let { ch ->
                                        val cb = BikeCatalog.byId(ch.bikeId)
                                        Text("Penantang: ${ch.name} (${ch.origin}) • ${cb.shortName} • [${ch.threatLabel}]", color = TachGreen, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                    if (tk.bankedCoins > 0) {
                                        Button(
                                            onClick = onCashOutTrackKing,
                                            colors = ButtonDefaults.buttonColors(containerColor = CoinGold, contentColor = NightBg),
                                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("tk_cashout"),
                                        ) {
                                            Text("BERHENTI & TARIK ${formatCoins(tk.bankedCoins)} KOIN", fontWeight = FontWeight.Black, fontSize = 10.5.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    RaceMode.RANDOM_BIKE -> {
                        val draw = v7.randomDraw
                        val db = BikeCatalog.byId(draw.bikeId)
                        item {
                            Surface(color = NightSurface, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, NitroCyan), modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text("UNDIAN MOTOR: ${db.name} (${db.stockCc}cc)", color = CoinGold, fontWeight = FontWeight.Black, fontSize = 13.sp)
                                    Text("Tema: ${draw.theme.label} • Status: ${if (draw.isUnderdog) "DIREMEHIN (+Hadiah!)" else "DIUNGGULKAN"}", color = if (draw.isUnderdog) TachGreen else NitroCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    Text("Karakter: ${draw.charTraits.joinToString(" • ")}", color = TextPrimary, fontSize = 10.sp)
                                    Text("Setelan ngaco: Gir ${if (draw.gearOffset >= 0) "+${draw.gearOffset}" else "${draw.gearOffset}"}T ${if (draw.fixedOneThing) "(SUDAH DIRAPIIN)" else ""}", color = SodiumAmber, fontSize = 9.5.sp)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                        RandomBikeTheme.entries.forEach { th ->
                                            OutlinedButton(onClick = { onRerollRandomBike(th) }, modifier = Modifier.heightIn(min = 48.dp)) {
                                                Text("Undi: ${th.label}", fontSize = 9.5.sp, color = NitroCyan)
                                            }
                                        }
                                    }
                                    Button(
                                        onClick = onFixRandomBike,
                                        enabled = !draw.fixedOneThing && state.progress.coins >= 150,
                                        colors = ButtonDefaults.buttonColors(containerColor = SodiumAmber, contentColor = NightBg),
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                    ) {
                                        Text(if (draw.fixedOneThing) "1 HAL SUDAH DIRAPIIN" else "BENERIN 1 HAL (150 Koin)", fontWeight = FontWeight.Black, fontSize = 10.sp)
                                    }
                                }
                            }
                        }
                    }

                    RaceMode.HEAVY_RAIN -> {
                        item {
                            Text("PILIH PRAKIRAAN HUJAN (Boleh tolak tanpa penalti):", color = NitroCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                RainForecast.entries.forEach { rf ->
                                    FilterChip(
                                        selected = v7.rainForecast == rf,
                                        onClick = { onSetRainForecast(rf) },
                                        label = { Text("${rf.label} (${(rf.rewardMult * 100).toInt()}%)", fontSize = 10.sp) },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                    )
                                }
                            }
                        }
                    }

                    RaceMode.SPEC_EQUAL -> {
                        item {
                            val sb = BikeCatalog.byId(v7.specEqualBikeId)
                            Surface(color = NightSurface, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, TachGreen), modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text("Motor sama semua, murni skill!", color = TachGreen, fontWeight = FontWeight.Black, fontSize = 12.sp)
                                    Text("Motor dikunci: ${sb.name} (${sb.stockCc}cc) • Settingan standar pabrik.", color = TextPrimary, fontSize = 10.5.sp)
                                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        SpecBikeClass.entries.forEach { sc ->
                                            FilterChip(
                                                selected = v7.specClass == sc,
                                                onClick = { onSetSpecClass(sc) },
                                                label = { Text(sc.label, fontSize = 10.sp) },
                                                modifier = Modifier.heightIn(min = 48.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    RaceMode.BRACKET_16 -> {
                        val br = v7.bracket
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { onStartNewBracket(false) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                    Text("Bagan Bebas", fontSize = 10.sp, fontWeight = FontWeight.Black)
                                }
                                Button(onClick = { onStartNewBracket(true) }, colors = ButtonDefaults.buttonColors(containerColor = CoinGold, contentColor = NightBg), modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                    Text("Bagan Motor Sama", fontSize = 10.sp, fontWeight = FontWeight.Black)
                                }
                            }
                        }
                        if (br.active) {
                            item {
                                Text("Babak ${br.currentRound + 1}/4 • Juara: ${br.championCount}× • ${br.lastGossip}", color = CoinGold, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                            }
                            items(br.matches) { m ->
                                Surface(color = if (m.p1.isPlayer || m.p2.isPlayer) Color(0xFF13253A) else NightSurface, shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, NightBorder), modifier = Modifier.fillMaxWidth()) {
                                    Row(Modifier.padding(8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("#${m.p1.seed} ${m.p1.name} (${BikeCatalog.byId(m.p1.bikeId).shortName})", color = if (m.p1.isPlayer) TachGreen else TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        Text("VS", color = SodiumAmber, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                                        Text("#${m.p2.seed} ${m.p2.name}", color = if (m.p2.isPlayer) TachGreen else TextSecondary, fontSize = 10.sp)
                                    }
                                }
                            }
                        }
                    }

                    RaceMode.TOURNAMENT_SPEC -> {
                        val st = v7.specTourney
                        item {
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                SpecBikeClass.entries.forEach { sc ->
                                    Button(onClick = { onStartNewSpecTourney(sc) }, modifier = Modifier.heightIn(min = 48.dp)) {
                                        Text("Baru: ${sc.label}", fontSize = 9.5.sp)
                                    }
                                }
                            }
                        }
                        if (st.active) {
                            item {
                                Text(
                                    "Turnamen: ${BikeCatalog.byId(st.bikeId).shortName} • Babak ${st.round + 1}/3 • Finish 6 besar lolos!",
                                    color = CoinGold, fontSize = 10.5.sp, fontWeight = FontWeight.Bold,
                                )
                            }
                            items(st.entries.take(8)) { e ->
                                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${e.name} (${e.team})", color = if (e.isPlayer) TachGreen else TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    Text("${e.points} poin", color = CoinGold, fontSize = 10.sp, fontWeight = FontWeight.Black)
                                }
                            }
                        }
                    }

                    RaceMode.TEAM_3V3 -> {
                        items(v7.team3v3.slots.indices.toList()) { idx ->
                            val sl = v7.team3v3.slots[idx]
                            val b = BikeCatalog.byId(sl.bikeId)
                            Surface(color = NightSurface, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, NightBorder), modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("SLOT TIM ${idx + 1}: ${sl.driver.label} • ${b.shortName}", color = TextPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.Black)
                                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        V7DriverSlot.entries.forEach { d ->
                                            val avail = d != V7DriverSlot.SECOND || state.progress.jockeyTransfer.secondJockey != null
                                            FilterChip(
                                                selected = sl.driver == d,
                                                onClick = { if (avail) onUpdateTeam3v3Slot(idx, d, sl.bikeId) },
                                                label = { Text(if (avail) d.label else "${d.label} (Kamu)", fontSize = 9.5.sp) },
                                                modifier = Modifier.heightIn(min = 48.dp),
                                            )
                                        }
                                    }
                                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        ownedBikes.forEach { ob ->
                                            FilterChip(
                                                selected = sl.bikeId == ob.id,
                                                onClick = { onUpdateTeam3v3Slot(idx, sl.driver, ob.id) },
                                                label = { Text(ob.shortName, fontSize = 9.5.sp) },
                                                modifier = Modifier.heightIn(min = 48.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    RaceMode.SMUGGLED_CHAOS -> {
                        item {
                            Surface(
                                color = Color(0xFF2B0A18),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(2.dp, RedlineCrimson),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("⚠ MODE SELUNDUPAN — LAWAN DI ATAS SPEK LO!", color = RedlineCrimson, fontWeight = FontWeight.Black, fontSize = 12.sp)
                                    Text("Top speed musuh ga ngotak, barang gelap bebas tanpa scrutineering, mesin cepat panas! Menang 3× buka gelar RAJA SELUNDUPAN.", color = TextPrimary, fontSize = 10.sp)
                                    Text("Rekor: ${v7.smuggled.wins} menang • Top ${v7.smuggled.bestTopSpeedKmh} km/j • Terkuat: ${v7.smuggled.strongestBeatenName}", color = CoinGold, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                                    if (smuggledOwned.isEmpty()) {
                                        Text("Kamu belum punya motor selundupan! Beli dulu di Pasar Gelap.", color = SodiumAmber, fontWeight = FontWeight.Black, fontSize = 10.5.sp)
                                        Button(
                                            onClick = onOpenBlackMarket,
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFA855F7), contentColor = Color.White),
                                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                        ) { Text("BUKA PASAR GELAP", fontWeight = FontWeight.Black, fontSize = 11.sp) }
                                    }
                                }
                            }
                        }
                    }

                    else -> Unit
                }

                // Common Driver + Bike Picker (for modes where player picks 1 driver & bike)
                if (mode !in setOf(RaceMode.ESTAFET_3, RaceMode.TEAM_3V3)) {
                    item {
                        Surface(color = NightSurfaceElevated, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, NightBorder), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("PILIH YANG TURUN:", color = NitroCyan, fontSize = 10.sp, fontWeight = FontWeight.Black)
                                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    V7DriverSlot.entries.forEach { slot ->
                                        val ok = slot != V7DriverSlot.SECOND || state.progress.jockeyTransfer.secondJockey != null
                                        FilterChip(
                                            selected = pickedDriver == slot,
                                            onClick = {
                                                if (ok) {
                                                    pickedDriver = slot
                                                    if (mode == RaceMode.TRACK_KING) onSetTrackKingSelection(slot, pickedBikeId)
                                                }
                                            },
                                            label = { Text(if (ok) slot.label else "Joki 2 (Kosong)", fontSize = 10.sp) },
                                            modifier = Modifier.heightIn(min = 48.dp),
                                        )
                                    }
                                }
                                if (pickedDriver == V7DriverSlot.ROOKIE && mode == RaceMode.SMUGGLED_CHAOS) {
                                    Text("Catatan: Raka udah berani motor selundupan & 1000cc, tapi di mode ini bakal kewalahan! Siapin TAHAN/AMAN.", color = SodiumAmber, fontSize = 9.5.sp)
                                }
                                val selectableBikes = if (mode == RaceMode.SMUGGLED_CHAOS) smuggledOwned else ownedBikes
                                if (mode !in setOf(RaceMode.RANDOM_BIKE, RaceMode.SPEC_EQUAL, RaceMode.TOURNAMENT_SPEC) && selectableBikes.isNotEmpty()) {
                                    Text("PILIH MOTOR (pakai settinganmu):", color = NitroCyan, fontSize = 10.sp, fontWeight = FontWeight.Black)
                                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        selectableBikes.forEach { b ->
                                            val sum = V7Catalog.bikeSetupSummary(b, state.progress.upgradesByBike[b.id] ?: com.example.data.BikeUpgradeState(), state.progress.tuningByBike[b.id] ?: com.example.data.BikeTuning())
                                            FilterChip(
                                                selected = pickedBikeId == b.id,
                                                onClick = {
                                                    pickedBikeId = b.id
                                                    if (mode == RaceMode.TRACK_KING) onSetTrackKingSelection(pickedDriver, b.id)
                                                },
                                                label = { Text("${b.shortName} • $sum", fontSize = 9.5.sp) },
                                                modifier = Modifier.heightIn(min = 48.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Start Action
            val canStart = when (mode) {
                RaceMode.SMUGGLED_CHAOS -> smuggledOwned.isNotEmpty()
                RaceMode.BRACKET_16 -> v7.bracket.active
                RaceMode.TOURNAMENT_SPEC -> v7.specTourney.active
                else -> true
            }
            Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                if (mode == RaceMode.SMUGGLED_CHAOS && smuggledOwned.isNotEmpty() && !smuggledConfirmed) {
                    Button(
                        onClick = { smuggledConfirmed = true },
                        colors = ButtonDefaults.buttonColors(containerColor = RedlineCrimson, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("v7_smuggled_confirm"),
                    ) {
                        Text("YAKIN MASUK? TOP SPEED MUSUH GA NGOTAK!", fontWeight = FontWeight.Black, fontSize = 12.sp)
                    }
                } else {
                    Button(
                        onClick = { onStartRace(mode, pickedDriver, pickedBikeId.takeIf { it.isNotBlank() }) },
                        enabled = canStart,
                        colors = ButtonDefaults.buttonColors(containerColor = if (mode == RaceMode.SMUGGLED_CHAOS) RedlineCrimson else TachGreen, contentColor = if (mode == RaceMode.SMUGGLED_CHAOS) Color.White else NightBg),
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("v7_start_race_button"),
                    ) {
                        Text(
                            if (canStart) "MULAI ${mode.label.uppercase()}!" else "MULAI / BUAT SESI BARU DULU DI ATAS",
                            fontWeight = FontWeight.Black,
                            fontSize = 13.sp,
                        )
                    }
                }
            }
        }
    }
}
