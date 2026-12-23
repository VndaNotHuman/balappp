package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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

@Composable
fun LeagueSeasonScreen(
    state: MainUiState,
    onBack: () -> Unit,
    onStartRound: () -> Unit,
) {
    BackHandler { onBack() }
    val ls = state.progress.leagueSeason
    val standings = ls.sortedStandings()
    val roundDef = LeagueCatalog.rounds.getOrNull(ls.currentRound - 1)

    Column(modifier = Modifier.fillMaxSize().background(NightBg)) {
        CleanTopBar("LIGA MUSIM ${ls.seasonNumber} • 🏆 ${ls.trophiesWon}", state.progress.coins, state.progress.wins, state.progress.losses, onBack = onBack)
        Row(modifier = Modifier.fillMaxSize().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(color = NightSurface, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, CoinGold), modifier = Modifier.weight(0.9f).fillMaxHeight()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(if (ls.isSeasonFinished) "MUSIM SELESAI!" else "Ronde ${ls.currentRound} / 10", color = CoinGold, fontWeight = FontWeight.Black, fontSize = 16.sp)
                        if (roundDef != null) {
                            Text(roundDef.venueName, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("Jarak: ${roundDef.distance.label} • Hadiah: ${formatCoins(roundDef.rewardCoins)}", color = TachGreen, fontSize = 11.sp)
                        }
                        if (ls.lastSummary.isNotBlank()) Text(ls.lastSummary, color = TextSecondary, fontSize = 10.5.sp)
                        Text("Hadiah Juara Musim: +4.500 Koin & Trofi Basecamp!", color = SodiumAmber, fontSize = 10.sp)
                    }
                    Button(
                        onClick = onStartRound,
                        colors = ButtonDefaults.buttonColors(containerColor = TachGreen, contentColor = NightBg),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("league_start_round"),
                    ) { Text(if (ls.isSeasonFinished) "MULAI MUSIM BARU" else "GAS RONDE ${ls.currentRound}", fontWeight = FontWeight.Black, fontSize = 13.sp) }
                }
            }
            LazyColumn(modifier = Modifier.weight(1.1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                item { Text("KLASEMEN POIN", color = NitroCyan, fontWeight = FontWeight.Black, fontSize = 11.sp) }
                items(standings.indices.toList()) { idx ->
                    val e = standings[idx]
                    Surface(
                        color = when { e.isPlayer -> Color(0xFF143124); e.isJockey -> Color(0xFF1E293B); else -> NightSurface },
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (e.isPlayer) TachGreen else NightBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("#${idx + 1} ${e.name}", color = if (e.isPlayer) TachGreen else TextPrimary, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                            Text("${e.points} pts", color = CoinGold, fontWeight = FontWeight.Black, fontSize = 11.5.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StoryModeScreen(
    state: MainUiState,
    onBack: () -> Unit,
    onChooseBranch: (Int, StoryChoice) -> Unit,
    onStartChapter: (StoryChapterDef) -> Unit,
) {
    BackHandler { onBack() }
    val sm = state.progress.storyMode

    Column(modifier = Modifier.fillMaxSize().background(NightBg)) {
        CleanTopBar("MODE CERITA", state.progress.coins, state.progress.wins, state.progress.losses, onBack = onBack)
        LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(vertical = 10.dp)) {
            items(StoryCatalog.chapters) { ch ->
                val unlocked = ch.number <= sm.unlockedChapter
                val cleared = ch.number in sm.clearedChapters
                val chosenId = sm.chosenBranchByChapter[ch.number]
                Surface(
                    color = NightSurface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.2.dp, when { cleared -> TachGreen; unlocked -> CoinGold; else -> NightBorder }),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${ch.title} ${if (cleared) "✓ SELESAI" else if (!unlocked) "🔒" else ""}", color = if (unlocked) TextPrimary else TextMuted, fontWeight = FontWeight.Black, fontSize = 13.sp)
                            Text("Hadiah ${formatCoins(ch.rewardCoins)}", color = CoinGold, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                        if (unlocked) {
                            Text(ch.introDialog, color = TextSecondary, fontSize = 11.sp)
                            Text("Joki: \"${ch.jockeyLine}\"", color = NitroCyan, fontSize = 10.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                ch.choices.forEach { opt ->
                                    val picked = chosenId == opt.id
                                    OutlinedButton(
                                        onClick = { onChooseBranch(ch.number, opt) },
                                        enabled = chosenId == null,
                                        border = BorderStroke(1.dp, if (picked) TachGreen else NightBorder),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    ) { Text(opt.text, fontSize = 9.5.sp) }
                                }
                            }
                            Button(
                                onClick = { onStartChapter(ch) },
                                colors = ButtonDefaults.buttonColors(containerColor = RedlineCrimson),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("story_race_${ch.number}"),
                            ) { Text(if (cleared) "MAIN LAGI LAWAN ${ch.rivalName.uppercase()}" else "BALAP PENENTUAN • ${ch.rivalName.uppercase()}", fontWeight = FontWeight.Black, fontSize = 11.sp) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WeekendEventScreen(
    state: MainUiState,
    onBack: () -> Unit,
    onStartEvent: () -> Unit,
    onSkipToSaturday: () -> Unit,
) {
    BackHandler { onBack() }
    val we = state.progress.weekendEvent
    Column(modifier = Modifier.fillMaxSize().background(NightBg)) {
        CleanTopBar("EVENT MALAM MINGGU • ${we.dayName.uppercase()}", state.progress.coins, state.progress.wins, state.progress.losses, onBack = onBack)
        Box(modifier = Modifier.fillMaxSize().padding(18.dp), contentAlignment = Alignment.Center) {
            Surface(
                color = NightSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(2.dp, if (we.isActive) CoinGold else NightBorder),
                modifier = Modifier.fillMaxWidth(0.78f),
            ) {
                Column(modifier = Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        when {
                            we.isActive -> "🔥 MALAM MINGGU AKTIF! 🔥"
                            we.isAnnouncedSoon -> "BESOK MALAM MINGGU! Siapin motor lu!"
                            else -> "Hari ini: ${we.dayName} (Sepi)"
                        },
                        color = if (we.isActive) CoinGold else TextPrimary,
                        fontWeight = FontWeight.Black,
                        fontSize = 18.sp,
                    )
                    Text(
                        "Hadiah bonus +950 koin per kemenangan • Peluang drop langka naik • Awas razia polisi jauh lebih sering!",
                        color = TextSecondary, fontSize = 11.5.sp,
                    )
                    Text("Total Menang Event: ${we.eventWins}", color = TachGreen, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    if (we.isActive) {
                        Button(
                            onClick = onStartEvent,
                            colors = ButtonDefaults.buttonColors(containerColor = CoinGold, contentColor = NightBg),
                            modifier = Modifier.fillMaxWidth(0.75f).heightIn(min = 52.dp).testTag("weekend_start"),
                        ) { Text("TURUN KE EVENT MALAM MINGGU!", fontWeight = FontWeight.Black, fontSize = 13.sp) }
                    } else {
                        Button(
                            onClick = onSkipToSaturday,
                            colors = ButtonDefaults.buttonColors(containerColor = SodiumAmber, contentColor = NightBg),
                            modifier = Modifier.fillMaxWidth(0.75f).heightIn(min = 48.dp),
                        ) { Text("TUNGGU SAMPAI MALAM MINGGU", fontWeight = FontWeight.Black, fontSize = 11.sp) }
                    }
                }
            }
        }
    }
}

/**
 * Embedded Living Jockey + Full Race Team panel placed cleanly inside the existing JOKI/TEAM menu.
 */
@Composable
fun FullTeamAndLivingJockeyPanel(
    state: MainUiState,
    onHireMember: (FullTeamMember) -> Unit,
    onFireMember: (String) -> Unit,
    onAssignBike: (String?) -> Unit,
    onGiftJockey: () -> Unit,
    onRespondRequest: (String) -> Unit,
    onSetRideMode: (JockeyRideMode) -> Unit,
    onSuggestTune: (Int, Int) -> Unit,
) {
    val lj = state.progress.livingJockey
    val pj = state.progress.permanentJockey
    val ownedList = state.progress.ownedBikeIds.toList()
    val team = state.progress.fullTeamMembers

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Living Permanent Jockey Card
        if (pj != null) {
            Surface(color = Color(0xFF14212C), shape = RoundedCornerShape(12.dp), border = BorderStroke(1.2.dp, TachGreen), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("HIDUP JOKI: ${pj.candidate.name} • Dompet: ${formatCoins(lj.walletCoins)} Koin", color = TachGreen, fontWeight = FontWeight.Black, fontSize = 12.sp)
                    Text("Target Tabungan: ${formatCoins(lj.savingsGoalCoins)} • Motor Milik Joki: ${lj.ownedBikeIds.joinToString { BikeCatalog.byId(it).shortName }.ifBlank { "Belum ada" }}", color = TextSecondary, fontSize = 10.sp)
                    Text("Gaya Setting: ${lj.tuningStyle.name} (AFR ${lj.tuningStyle.carbAfr}, Gear ${lj.tuningStyle.frontSprocket}/${lj.tuningStyle.rearSprocket})", color = NitroCyan, fontSize = 10.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(onClick = onGiftJockey, modifier = Modifier.heightIn(min = 48.dp), colors = ButtonDefaults.buttonColors(containerColor = CoinGold, contentColor = NightBg)) {
                            Text("Kasih Bonus +300", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(onClick = { onSuggestTune(58, 42) }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("Saranin Setting", fontSize = 10.sp)
                        }
                        OutlinedButton(onClick = { onSetRideMode(if (lj.rideMode == JockeyRideMode.HOME) JockeyRideMode.OWN_BIKE else JockeyRideMode.HOME) }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text(if (lj.rideMode == JockeyRideMode.HOME) "AJAK JOKI" else "PULANGIN", fontSize = 10.sp)
                        }
                    }
                    // Assign dedicated player bike to jockey (blocks selling it in Dealer!)
                    Text("Motor Pinjaman untuk Joki (terkunci dari jual):", color = TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        FilterChip(selected = lj.assignedPlayerBikeId == null, onClick = { onAssignBike(null) }, label = { Text("Lepas", fontSize = 9.sp) }, modifier = Modifier.heightIn(min = 40.dp))
                        ownedList.take(3).forEach { bid ->
                            FilterChip(selected = lj.assignedPlayerBikeId == bid, onClick = { onAssignBike(bid) }, label = { Text(BikeCatalog.byId(bid).shortName, fontSize = 9.sp) }, modifier = Modifier.heightIn(min = 40.dp))
                        }
                    }
                    // Active Request
                    lj.activeRequest?.let { req ->
                        Surface(color = Color(0xFF2B1F14), shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, SodiumAmber), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Minta: ${req.title} (${formatCoins(req.costCoins)})", color = SodiumAmber, fontWeight = FontWeight.Bold, fontSize = 10.5.sp)
                                Text(req.detail, color = TextSecondary, fontSize = 9.5.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Button(onClick = { onRespondRequest("give") }, modifier = Modifier.heightIn(min = 40.dp), colors = ButtonDefaults.buttonColors(containerColor = TachGreen, contentColor = NightBg)) { Text("Kasih", fontSize = 9.5.sp) }
                                    OutlinedButton(onClick = { onRespondRequest("later") }, modifier = Modifier.heightIn(min = 40.dp)) { Text("Nanti Dulu", fontSize = 9.5.sp) }
                                    OutlinedButton(onClick = { onRespondRequest("reject") }, modifier = Modifier.heightIn(min = 40.dp)) { Text("Tolak", fontSize = 9.5.sp) }
                                }
                            }
                        }
                    }
                    // Recent solo news
                    lj.newsLog.take(3).forEach { line ->
                        Text("• $line", color = TextMuted, fontSize = 9.5.sp)
                    }
                }
            }
        }

        // Full Team Roster (up to 3 jockeys, 1 mechanic, 1 manager)
        Surface(color = NightSurface, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, NightBorder), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("TIM BALAP FULL (Joki ${team.count { it.role == FullTeamRole.JOCKEY }}/3 • Mekanik ${team.count { it.role == FullTeamRole.MECHANIC }}/1 • Manajer ${team.count { it.role == FullTeamRole.MANAGER }}/1)", color = CoinGold, fontWeight = FontWeight.Black, fontSize = 11.sp)
                team.forEach { m ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("${m.name} (${m.role.label}) • Gaji ${m.salaryPerRace} • Morale ${m.morale}%", color = TextPrimary, fontSize = 10.sp)
                        if (!m.isPermanentOriginal) {
                            TextButton(onClick = { onFireMember(m.id) }) { Text("Lepas", color = RedlineCrimson, fontSize = 9.5.sp) }
                        }
                    }
                }
                FullTeamCatalog.marketMembers.filter { mm -> team.none { it.id == mm.id } }.forEach { mm ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${mm.name} (${mm.role.label})", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 10.5.sp)
                            Text("${mm.trait} • Gaji ${mm.salaryPerRace}/race", color = TextSecondary, fontSize = 9.5.sp)
                        }
                        Button(onClick = { onHireMember(mm) }, modifier = Modifier.heightIn(min = 42.dp)) {
                            Text("Rekrut ${formatCoins(mm.hireCost)}", fontSize = 9.5.sp)
                        }
                    }
                }
            }
        }
    }
}
