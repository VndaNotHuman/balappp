package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BikeCatalog
import com.example.data.CareerCatalog
import com.example.data.CareerStage
import com.example.data.RivalCatalog
import com.example.data.TournamentHelper
import com.example.ui.MainUiState
import com.example.ui.formatCoins
import com.example.ui.theme.CoinGold
import com.example.ui.theme.NightBg
import com.example.ui.theme.NightBorder
import com.example.ui.theme.NightSurface
import com.example.ui.theme.NitroCyan
import com.example.ui.theme.RedlineCrimson
import com.example.ui.theme.SodiumAmber
import com.example.ui.theme.TachGreen
import com.example.ui.theme.TextSecondary

@Composable
fun CareerScreen(
    uiState: MainUiState,
    onBack: () -> Unit,
    onStartStage: (CareerStage) -> Unit,
) {
    BackHandler { onBack() }
    var selectedChapter by remember { mutableIntStateOf(uiState.progress.careerUnlockedChapter.coerceIn(1, 4)) }
    val chapter = CareerCatalog.chapters.first { it.number == selectedChapter }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF070A12), Color(0xFF101829), Color(0xFF090C14))))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().height(42.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("career_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = Color.White)
                    }
                    Text("MODE KARIR & CERITA", fontSize = 16.sp, fontWeight = FontWeight.Black, color = SodiumAmber)
                }
                CoinBadge(coins = uiState.progress.coins)
            }

            Spacer(Modifier.height(6.dp))

            Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                // LEFT: 4 Chapter Cards
                Column(
                    modifier = Modifier.weight(0.95f).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CareerCatalog.chapters.forEach { ch ->
                        val unlocked = ch.number <= uiState.progress.careerUnlockedChapter
                        val selected = ch.number == selectedChapter
                        val clearedCount = ch.stages.count { it.id in uiState.progress.careerClearedStageIds }
                        Surface(
                            color = when {
                                selected -> Color(0xFF1F2B44)
                                unlocked -> NightSurface
                                else -> Color(0xFF0C101A)
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) SodiumAmber else NightBorder,
                                    shape = RoundedCornerShape(12.dp),
                                )
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = unlocked) { selectedChapter = ch.number }
                                .testTag("career_chapter_${ch.number}"),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = ch.title,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Black,
                                        color = if (unlocked) Color.White else TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = ch.subtitle,
                                        fontSize = 10.sp,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (!unlocked) {
                                    Icon(Icons.Default.Lock, contentDescription = "Terkunci", tint = TextSecondary, modifier = Modifier.size(18.dp))
                                } else {
                                    Text(
                                        text = "$clearedCount/${ch.stages.size}",
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 12.sp,
                                        color = if (clearedCount == ch.stages.size) TachGreen else NitroCyan,
                                    )
                                }
                            }
                        }
                    }
                }

                // RIGHT: Stages in Selected Chapter
                LazyColumn(
                    modifier = Modifier.weight(1.45f).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 8.dp),
                ) {
                    items(chapter.stages, key = { it.id }) { stage ->
                        val cleared = stage.id in uiState.progress.careerClearedStageIds
                        val bike = BikeCatalog.byId(stage.bikeId)
                        Surface(
                            color = if (stage.isBoss) Color(0xFF281822) else NightSurface,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    width = if (stage.isBoss) 1.5.dp else 1.dp,
                                    color = if (stage.isBoss) RedlineCrimson else if (cleared) TachGreen.copy(alpha = 0.6f) else NightBorder,
                                    shape = RoundedCornerShape(14.dp),
                                ),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (stage.isBoss) {
                                            Surface(color = RedlineCrimson, shape = RoundedCornerShape(4.dp)) {
                                                Text("BOS", fontSize = 9.sp, fontWeight = FontWeight.Black, color = Color.White, modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp))
                                            }
                                        }
                                        Text(
                                            text = stage.rivalName,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Black,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (cleared) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = "Selesai", tint = TachGreen, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    Text(
                                        text = "${bike.shortName} • ${stage.rivalStyle.label} • ${stage.distance.label} • ${stage.weather.label}",
                                        fontSize = 10.sp,
                                        color = NitroCyan,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = "\"${stage.dialog}\"",
                                        fontSize = 10.sp,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Button(
                                    onClick = { onStartStage(stage) },
                                    modifier = Modifier.height(44.dp).testTag("career_stage_${stage.id}"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (stage.isBoss) RedlineCrimson else SodiumAmber,
                                        contentColor = if (stage.isBoss) Color.White else Color(0xFF1A1000),
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                ) {
                                    Text("+${formatCoins(stage.rewardCoins)}", fontSize = 11.sp, fontWeight = FontWeight.Black)
                                    Spacer(Modifier.width(3.dp))
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TournamentScreen(
    uiState: MainUiState,
    onBack: () -> Unit,
    onPlayMatch: () -> Unit,
    onNewTournament: () -> Unit,
) {
    BackHandler { onBack() }
    val tour = uiState.progress.activeTournament ?: TournamentHelper.createNewBracket(uiState.progress.tournamentWins)
    val currRound = tour.roundIndex.coerceIn(0, 3)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0A0914), Color(0xFF1A142D), Color(0xFF090C14))))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().height(42.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("tournament_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = Color.White)
                    }
                    Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = CoinGold, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("TURNAMEN 16 PESERTA", fontSize = 16.sp, fontWeight = FontWeight.Black, color = CoinGold)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Juara: ${uiState.progress.tournamentWins}x", color = TachGreen, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    CoinBadge(coins = uiState.progress.coins)
                }
            }

            Spacer(Modifier.height(8.dp))

            // 4-Round Knockout Ladder
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TournamentHelper.roundNames.forEachIndexed { idx, name ->
                    val status = when {
                        tour.isChampion -> "MENANG"
                        idx < currRound -> "LOLOS"
                        idx == currRound && tour.isEliminated -> "GUGUR"
                        idx == currRound -> "AKTIF"
                        else -> "MENUNGGU"
                    }
                    val rivalId = tour.activeRivalIds.getOrNull(idx)
                    val rival = rivalId?.let { RivalCatalog.byId(it) }
                    val bike = rival?.let { BikeCatalog.byId(it.bikeId) }
                    val dist = TournamentHelper.roundDistances.getOrElse(idx) { TournamentHelper.roundDistances.last() }

                    Surface(
                        color = when {
                            status == "AKTIF" -> Color(0xFF281F3D)
                            status == "MENANG" || status == "LOLOS" -> Color(0xFF122820)
                            status == "GUGUR" -> Color(0xFF2C1318)
                            else -> NightSurface
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .border(
                                width = if (status == "AKTIF") 2.dp else 1.dp,
                                color = when {
                                    status == "AKTIF" -> CoinGold
                                    status == "MENANG" || status == "LOLOS" -> TachGreen
                                    status == "GUGUR" -> RedlineCrimson
                                    else -> NightBorder
                                },
                                shape = RoundedCornerShape(14.dp),
                            ),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(10.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text(name.uppercase(), fontSize = 11.sp, fontWeight = FontWeight.Black, color = CoinGold)
                                Text(dist.label, fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = NitroCyan)
                                Spacer(Modifier.height(8.dp))
                                if (rival != null && bike != null) {
                                    Text(rival.name, fontSize = 13.sp, fontWeight = FontWeight.Black, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(bike.shortName, fontSize = 11.sp, color = SodiumAmber, fontWeight = FontWeight.Bold)
                                    Text(rival.style.label, fontSize = 10.sp, color = TextSecondary)
                                }
                            }
                            Column {
                                Text("Hadiah +${formatCoins(TournamentHelper.roundPrize(idx))}", fontSize = 10.sp, color = CoinGold, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(4.dp))
                                Surface(
                                    color = NightBg,
                                    shape = RoundedCornerShape(6.dp),
                                ) {
                                    Text(
                                        text = status,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black,
                                        color = when (status) {
                                            "MENANG", "LOLOS" -> TachGreen
                                            "GUGUR" -> RedlineCrimson
                                            "AKTIF" -> CoinGold
                                            else -> TextSecondary
                                        },
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Hadiah Juara: +25.000 Koin + Honda NSR 150 SP (2-Tak Langka!)",
                    fontSize = 11.sp,
                    color = CoinGold,
                    fontWeight = FontWeight.Bold,
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (tour.isEliminated || tour.isChampion) {
                        Button(
                            onClick = onNewTournament,
                            colors = ButtonDefaults.buttonColors(containerColor = NitroCyan, contentColor = Color(0xFF001C26)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(46.dp).testTag("tournament_new_button"),
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("TURNAMEN BARU", fontWeight = FontWeight.Black)
                        }
                    } else {
                        Button(
                            onClick = onPlayMatch,
                            colors = ButtonDefaults.buttonColors(containerColor = SodiumAmber, contentColor = Color(0xFF1A1000)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(46.dp).testTag("tournament_play_button"),
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("MAIN ${TournamentHelper.roundLabel(currRound).uppercase()}!", fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
        }
    }
}
