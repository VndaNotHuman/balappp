package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.data.JockeyBusinessType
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
import com.example.data.BikeCondition
import com.example.data.DailyMissionCatalog
import com.example.data.FullTeamMember
import com.example.data.JockeyCatalog
import com.example.data.JockeyRideMode
import com.example.data.MechanicCatalog
import com.example.data.PhotoBackground
import com.example.data.SponsorCatalog
import com.example.data.UsedBikeListing
import com.example.ui.MainUiState
import com.example.ui.canvas.BikePose
import com.example.ui.canvas.drawDetailedBike
import com.example.ui.canvas.drawPhotoBackground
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
import kotlinx.coroutines.delay

@Composable
fun UsedMarketScreen(
    uiState: MainUiState,
    onBack: () -> Unit,
    onBuyListing: (UsedBikeListing) -> Unit,
    onSellBike: (String) -> Unit,
    onRefreshMarket: () -> Unit,
    onClearNotice: () -> Unit,
) {
    BackHandler { onBack() }
    LaunchedEffect(uiState.noticeMessage) {
        if (uiState.noticeMessage != null) { delay(1900); onClearNotice() }
    }

    var tab by remember { mutableIntStateOf(0) } // 0 = Beli Bekas, 1 = Jual Motor
    val ownedList = remember(uiState.progress.ownedBikeIds) {
        BikeCatalog.allBikes.filter { it.id in uiState.progress.ownedBikeIds }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF070A12), Color(0xFF101829), Color(0xFF090D16))))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth().height(42.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("market_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = Color.White)
                    }
                    Icon(Icons.Default.Storefront, contentDescription = null, tint = SodiumAmber, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("PASAR MOTOR BEKAS", color = Color.White, fontWeight = FontWeight.Black, fontSize = 14.sp)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onRefreshMarket,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.height(32.dp).testTag("market_refresh_button"),
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, tint = NitroCyan, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("ACAK", color = NitroCyan, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                    }
                    CoinChip(uiState.progress.coins)
                }
            }

            // Tabs
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MarketTabPill("BELI BEKAS (${uiState.progress.usedMarketListings.size})", tab == 0, Modifier.weight(1f)) { tab = 0 }
                MarketTabPill("JUAL MOTOR (${ownedList.size})", tab == 1, Modifier.weight(1f)) { tab = 1 }
            }

            if (tab == 0) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(uiState.progress.usedMarketListings, key = { it.id }) { listing ->
                        val bike = BikeCatalog.byId(listing.bikeId)
                        val alreadyOwned = bike.id in uiState.progress.ownedBikeIds
                        val condColor = Color(listing.condition.colorHex)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(NightSurface)
                                .border(1.dp, condColor.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(bike.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(condColor.copy(alpha = 0.22f))
                                            .padding(horizontal = 5.dp, vertical = 1.dp),
                                    ) {
                                        Text(listing.condition.label.uppercase(), color = condColor, fontSize = 8.5.sp, fontWeight = FontWeight.Black)
                                    }
                                    if (bike.isSleepEngine) {
                                        Text("REBAH", color = RedlineCrimson, fontSize = 8.5.sp, fontWeight = FontWeight.Black)
                                    }
                                }
                                Text("${bike.stockCc}cc • ${bike.transmission.label} • ${listing.note}", color = TextSecondary, fontSize = 9.5.sp)
                                Text("Harga dealer: ${formatCoins(bike.price)} Koin", color = TextSecondary.copy(alpha = 0.7f), fontSize = 8.5.sp)
                            }
                            if (alreadyOwned) {
                                Text("PUNYA", color = TachGreen, fontSize = 10.sp, fontWeight = FontWeight.Black)
                            } else {
                                Button(
                                    onClick = { onBuyListing(listing) },
                                    enabled = uiState.progress.coins >= listing.askPrice,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CoinGold,
                                        contentColor = Color(0xFF0A0D16),
                                        disabledContainerColor = NightSurfaceElevated,
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                                    modifier = Modifier.height(34.dp).testTag("buy_used_${listing.bikeId}"),
                                ) {
                                    Text("BELI ${formatCoins(listing.askPrice)}", fontSize = 10.sp, fontWeight = FontWeight.Black)
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(ownedList, key = { it.id }) { bike ->
                        val cond = uiState.progress.conditionOf(bike.id)
                        val ups = uiState.upgradesOf(bike.id)
                        val sellVal = BikeCondition.sellValueFor(bike, ups, cond)
                        val isLast = ownedList.size <= 1
                        val condColor = Color(cond.colorHex)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(NightSurface)
                                .border(1.dp, NightBorder, RoundedCornerShape(10.dp))
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Default.Sell, contentDescription = null, tint = CoinGold, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(bike.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("${ups.effectiveCc(bike)}cc • ${ups.displaySpecLabel(bike)}", color = TextSecondary, fontSize = 9.5.sp)
                                    Text("Kondisi: ${cond.label}", color = condColor, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            Button(
                                onClick = { onSellBike(bike.id) },
                                enabled = !isLast,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = RedlineCrimson,
                                    contentColor = Color.White,
                                    disabledContainerColor = NightSurfaceElevated,
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                                modifier = Modifier.height(34.dp).testTag("sell_bike_${bike.id}"),
                            ) {
                                Text(if (isLast) "TERAKHIR" else "JUAL +${formatCoins(sellVal)}", fontSize = 10.sp, fontWeight = FontWeight.Black)
                            }
                        }
                    }
                }
            }
        }

        NoticeToastBanner(uiState.noticeMessage, Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp))
    }
}

@Composable
fun TeamAndMissionsScreen(
    uiState: MainUiState,
    onBack: () -> Unit,
    onSetTeamName: (String) -> Unit,
    onSelectMechanic: (String) -> Unit,
    onSelectJockey: (String) -> Unit,
    onSelectSponsor: (String) -> Unit,
    onClaimMission: (String) -> Unit,
    onHireFullMember: (FullTeamMember) -> Unit = {},
    onFireFullMember: (String) -> Unit = {},
    onAssignBikeToJockey: (String?) -> Unit = {},
    onGiftJockeyCoins: () -> Unit = {},
    onRespondJockeyRequest: (String) -> Unit = {},
    onSetJockeyRideMode: (JockeyRideMode) -> Unit = {},
    onSuggestJockeyTune: (Int, Int) -> Unit = { _, _ -> },
    onOpenJockeyBusiness: (JockeyBusinessType) -> Unit = {},
    onInvestJockeyBusiness: () -> Unit = {},
    onToggleRookieAtBiz: () -> Unit = {},
    onStartJockeyDuel: () -> Unit = {},
    onRecruitSecondJockey: (String) -> Unit = {},
    onRenewSecondJockey: () -> Unit = {},
    onReleaseSecondJockey: () -> Unit = {},
    onRespondTransferOffer: (Boolean) -> Unit = {},
    onClearNotice: () -> Unit,
) {
    BackHandler { onBack() }
    LaunchedEffect(uiState.noticeMessage) {
        if (uiState.noticeMessage != null) { delay(1900); onClearNotice() }
    }

    var tab by remember { mutableIntStateOf(0) } // 0=Tim/Mekanik, 1=Joki, 2=Sponsor, 3=Misi
    var draftName by remember(uiState.progress.teamName) { mutableStateOf(uiState.progress.teamName) }
    val today = DailyMissionCatalog.currentDayKey()
    val missions = remember(today) { DailyMissionCatalog.missionsForDay(today) }
    val progMap = if (uiState.progress.dailyMissionDayKey == today) uiState.progress.dailyMissionProgress else emptyMap()
    val claimed = if (uiState.progress.dailyMissionDayKey == today) uiState.progress.dailyMissionClaimedIds else emptySet()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF070A12), Color(0xFF0E1728), Color(0xFF090D16))))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().height(42.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("team_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = Color.White)
                    }
                    Icon(Icons.Default.Groups, contentDescription = null, tint = NitroCyan, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("TIM, JOKI & MISI HARIAN", color = Color.White, fontWeight = FontWeight.Black, fontSize = 14.sp)
                }
                CoinChip(uiState.progress.coins)
            }

            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MarketTabPill("TIM & MEKANIK", tab == 0, Modifier.weight(1f)) { tab = 0 }
                MarketTabPill("JOKI (${uiState.progress.activeJockey.weightKg}kg)", tab == 1, Modifier.weight(1f)) { tab = 1 }
                MarketTabPill("SPONSOR", tab == 2, Modifier.weight(1f)) { tab = 2 }
                val ready = uiState.unclaimedDailyMissionsCount
                MarketTabPill(if (ready > 0) "MISI ($ready!)" else "MISI", tab == 3, Modifier.weight(1f)) { tab = 3 }
            }

            when (tab) {
                0 -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(NightSurface)
                                .border(1.dp, NitroCyan.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedTextField(
                                value = draftName,
                                onValueChange = { draftName = it.take(16) },
                                singleLine = true,
                                label = { Text("Nama Tim (stiker di bodi motor)", fontSize = 10.sp) },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedBorderColor = NitroCyan,
                                    unfocusedBorderColor = NightBorder,
                                ),
                                modifier = Modifier.weight(1f).testTag("team_name_input"),
                            )
                            Button(
                                onClick = { onSetTeamName(draftName) },
                                colors = ButtonDefaults.buttonColors(containerColor = NitroCyan, contentColor = Color(0xFF061118)),
                                modifier = Modifier.height(48.dp).testTag("save_team_name_button"),
                            ) {
                                Text("SIMPAN", fontWeight = FontWeight.Black, fontSize = 10.sp)
                            }
                        }
                    }
                    items(MechanicCatalog.all, key = { it.id }) { m ->
                        val owned = m.id in uiState.progress.ownedMechanicIds
                        val active = uiState.progress.selectedMechanicId == m.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) Color(0xFF0D2834) else NightSurface)
                                .border(1.dp, if (active) NitroCyan else NightBorder, RoundedCornerShape(10.dp))
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Default.Person, contentDescription = null, tint = if (active) NitroCyan else SodiumAmber, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${m.name} • ${m.title}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Text(
                                    "Diskon bengkel -${(m.discountFraction * 100).toInt()}% • Pendinginan +${(m.heatReductionBonus * 100).toInt()}%",
                                    color = TextSecondary,
                                    fontSize = 9.5.sp,
                                )
                            }
                            Button(
                                onClick = { onSelectMechanic(m.id) },
                                enabled = owned || uiState.progress.coins >= m.hireCost,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (active) TachGreen else if (owned) NitroCyan else CoinGold,
                                    contentColor = Color(0xFF0A0D16),
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                modifier = Modifier.height(34.dp),
                            ) {
                                Text(
                                    if (active) "AKTIF" else if (owned) "PAKAI" else "REKRUT ${formatCoins(m.hireCost)}",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Black,
                                )
                            }
                        }
                    }
                }
                1 -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    item {
                        JockeyTransferSection(
                            state = uiState,
                            onRecruitSecond = onRecruitSecondJockey,
                            onRenewSecond = onRenewSecondJockey,
                            onReleaseSecond = onReleaseSecondJockey,
                            onRespondOffer = onRespondTransferOffer,
                        )
                    }
                    item {
                        JockeyBusinessCard(
                            biz = uiState.progress.jockeyBusiness,
                            jockeyWallet = uiState.progress.livingJockey.walletCoins,
                            onOpen = onOpenJockeyBusiness,
                            onInvest = onInvestJockeyBusiness,
                            onToggleRookie = onToggleRookieAtBiz,
                        )
                    }
                    item {
                        JockeyDuelCard(
                            jd = uiState.progress.jockeyDuel,
                            onStartDuel = onStartJockeyDuel,
                        )
                    }
                    items(JockeyCatalog.all, key = { it.id }) { j ->
                        val owned = j.id in uiState.progress.ownedJockeyIds
                        val active = uiState.progress.selectedJockeyId == j.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) Color(0xFF0E2B22) else NightSurface)
                                .border(1.dp, if (active) TachGreen else NightBorder, RoundedCornerShape(10.dp))
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(j.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    Text("${j.weightKg} kg", color = NitroCyan, fontSize = 10.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace)
                                    Text("Lv.${j.skillLevel}", color = SodiumAmber, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                                }
                                Text(j.tagline, color = TextSecondary, fontSize = 9.5.sp)
                                val accelTxt = "${if (j.accelBonus >= 0) "+" else ""}${(j.accelBonus * 100).toInt()}% Aksel"
                                val stabTxt = "${(j.wheelieDamping * 100).toInt()}% Anti-Wheelie"
                                Text("$accelTxt • $stabTxt", color = TachGreen, fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = { onSelectJockey(j.id) },
                                enabled = owned || uiState.progress.coins >= j.hireCost,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (active) TachGreen else if (owned) NitroCyan else CoinGold,
                                    contentColor = Color(0xFF0A0D16),
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                modifier = Modifier.height(34.dp).testTag("select_jockey_${j.id}"),
                            ) {
                                Text(
                                    if (active) "AKTIF" else if (owned) "PILIH" else formatCoins(j.hireCost),
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Black,
                                )
                            }
                        }
                    }
                    item {
                        FullTeamAndLivingJockeyPanel(
                            state = uiState,
                            onHireMember = onHireFullMember,
                            onFireMember = onFireFullMember,
                            onAssignBike = onAssignBikeToJockey,
                            onGiftJockey = onGiftJockeyCoins,
                            onRespondRequest = onRespondJockeyRequest,
                            onSetRideMode = onSetJockeyRideMode,
                            onSuggestTune = onSuggestJockeyTune,
                        )
                    }
                }
                2 -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(SponsorCatalog.all, key = { it.id }) { sp ->
                        val unlocked = uiState.progress.wins >= sp.minWins && uiState.progress.tournamentWins >= sp.minTournamentWins
                        val active = uiState.progress.selectedSponsorId == sp.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) Color(0xFF28200E) else NightSurface)
                                .border(1.dp, if (active) CoinGold else NightBorder, RoundedCornerShape(10.dp))
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                if (unlocked) Icons.Default.EmojiEvents else Icons.Default.Lock,
                                contentDescription = null,
                                tint = if (active) CoinGold else TextSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(sp.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Text("Bonus +${formatCoins(sp.bonusPerWin)} Koin / menang • ${sp.tagline}", color = TextSecondary, fontSize = 9.5.sp)
                            }
                            Button(
                                onClick = { onSelectSponsor(sp.id) },
                                enabled = unlocked,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (active) TachGreen else CoinGold,
                                    contentColor = Color(0xFF0A0D16),
                                    disabledContainerColor = NightSurfaceElevated,
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                modifier = Modifier.height(34.dp),
                            ) {
                                Text(if (active) "AKTIF" else if (unlocked) "KONTRAK" else "TERKUNCI", fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                            }
                        }
                    }
                }
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(missions, key = { it.id }) { m ->
                        val prog = (progMap[m.id] ?: 0).coerceAtMost(m.goal)
                        val isClaimed = m.id in claimed
                        val isReady = !isClaimed && prog >= m.goal
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isReady) Color(0xFF102A20) else NightSurface)
                                .border(1.dp, if (isReady) TachGreen else NightBorder, RoundedCornerShape(10.dp))
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                if (isClaimed) Icons.Default.CheckCircle else Icons.Default.EmojiEvents,
                                contentDescription = null,
                                tint = if (isClaimed) TachGreen else if (isReady) CoinGold else TextSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(m.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                                val bonusFuel = m.bonusFuelPack?.let { " + 2× ${it.shortLabel}" } ?: ""
                                Text(
                                    "Progres: $prog / ${m.goal} • Hadiah: ${formatCoins(m.rewardCoins)} Koin$bonusFuel",
                                    color = if (isReady) TachGreen else TextSecondary,
                                    fontSize = 9.5.sp,
                                )
                            }
                            if (isClaimed) {
                                Text("SELESAI", color = TachGreen, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                            } else {
                                Button(
                                    onClick = { onClaimMission(m.id) },
                                    enabled = isReady,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = TachGreen,
                                        contentColor = Color(0xFF06110A),
                                        disabledContainerColor = NightSurfaceElevated,
                                    ),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                    modifier = Modifier.height(34.dp).testTag("claim_mission_${m.id}"),
                                ) {
                                    Text(if (isReady) "AMBIL!" else "$prog/${m.goal}", fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                                }
                            }
                        }
                    }
                }
            }
        }

        NoticeToastBanner(uiState.noticeMessage, Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp))
    }
}

@Composable
fun PhotoModeScreen(
    uiState: MainUiState,
    onBack: () -> Unit,
    onSetTeamName: (String) -> Unit,
) {
    BackHandler { onBack() }

    val bike = uiState.browsingBike
    val color = uiState.colorOf(bike)
    val upgrades = uiState.upgradesOf(bike.id)
    val visual = upgrades.visualUpgradesFor(
        bike = bike,
        custom = uiState.customOf(bike.id),
        teamNameSticker = uiState.progress.teamName,
    )

    var bg by remember { mutableStateOf(PhotoBackground.NIGHT_STREET) }
    var wheelieDeg by remember { mutableFloatStateOf(0f) }
    var showRider by remember { mutableStateOf(false) }
    var showFlame by remember { mutableStateOf(true) }
    var hideControls by remember { mutableStateOf(false) }
    var teamDraft by remember(uiState.progress.teamName) { mutableStateOf(uiState.progress.teamName) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable { if (hideControls) hideControls = false },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawPhotoBackground(bg, size.width, size.height)
            drawDetailedBike(
                bike = bike,
                colorOption = color,
                centerX = size.width * 0.50f,
                groundY = size.height * 0.78f,
                scale = (size.height / 215f).coerceIn(1.3f, 2.5f),
                pose = BikePose(
                    wheelieAngleDeg = wheelieDeg,
                    exhaustFlameIntensity = if (showFlame) 0.9f else 0f,
                    showHeadlightBeam = true,
                    showRider = showRider,
                    visualUpgrades = visual,
                ),
            )
        }

        // Team title watermark for clean photo shot
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(14.dp),
        ) {
            Text(
                uiState.progress.teamName.uppercase(),
                color = Color.White.copy(alpha = 0.9f),
                fontWeight = FontWeight.Black,
                fontSize = 18.sp,
                letterSpacing = 2.sp,
            )
            Text(
                "${bike.name} • ${upgrades.effectiveCc(bike)}cc",
                color = NitroCyan.copy(alpha = 0.9f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
            )
        }

        if (!hideControls) {
            // Back + Hide UI controls
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { hideControls = true },
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = Color(0xAA0A0D16)),
                    modifier = Modifier.height(36.dp).testTag("photo_hide_ui_button"),
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null, tint = NitroCyan, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("POSE BERSIH", color = NitroCyan, fontSize = 10.sp, fontWeight = FontWeight.Black)
                }
                Button(
                    onClick = onBack,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xCC0F172A)),
                    modifier = Modifier.height(36.dp).testTag("photo_back_button"),
                ) {
                    Text("TUTUP", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Black)
                }
            }

            // Compact bottom control bar
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xD90A0E18))
                    .border(1.dp, NightBorder, RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Background chips
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    PhotoBackground.entries.forEach { option ->
                        val active = option == bg
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (active) NitroCyan else NightSurfaceElevated)
                                .clickable { bg = option }
                                .padding(horizontal = 7.dp, vertical = 6.dp),
                        ) {
                            Text(
                                option.label,
                                color = if (active) Color(0xFF061118) else Color.White,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                            )
                        }
                    }
                }
                // Wheelie slider
                Column(modifier = Modifier.weight(1f)) {
                    Text("WHEELIE ${wheelieDeg.toInt()}°", color = TextSecondary, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    Slider(
                        value = wheelieDeg,
                        onValueChange = { wheelieDeg = it },
                        valueRange = 0f..26f,
                        colors = SliderDefaults.colors(thumbColor = SodiumAmber, activeTrackColor = SodiumAmber),
                        modifier = Modifier.height(22.dp),
                    )
                }
                // Toggles
                ToggleSmallPill("API", showFlame) { showFlame = !showFlame }
                ToggleSmallPill("JOKI", showRider) { showRider = !showRider }
                // Team sticker input + quick save
                OutlinedTextField(
                    value = teamDraft,
                    onValueChange = {
                        teamDraft = it.take(12)
                        onSetTeamName(teamDraft)
                    },
                    singleLine = true,
                    placeholder = { Text("Stiker tim", fontSize = 9.sp) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = NitroCyan,
                        unfocusedBorderColor = NightBorder,
                    ),
                    modifier = Modifier.width(120.dp).height(48.dp),
                )
            }
        }
    }
}

@Composable
private fun MarketTabPill(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) NitroCyan else NightSurface)
            .border(1.dp, if (selected) NitroCyan else NightBorder, RoundedCornerShape(8.dp))
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = if (selected) Color(0xFF061118) else Color.White,
            fontSize = 10.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ToggleSmallPill(label: String, active: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (active) TachGreen else NightSurfaceElevated)
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 6.dp),
    ) {
        Text(label, color = if (active) Color(0xFF06110A) else Color.White, fontSize = 9.sp, fontWeight = FontWeight.Black)
    }
}

@Composable
private fun CoinChip(coins: Int) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(NightSurface)
            .border(1.dp, CoinGold.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Default.MonetizationOn, contentDescription = null, tint = CoinGold, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(4.dp))
        Text(formatCoins(coins), color = CoinGold, fontWeight = FontWeight.Black, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
    }
}

@Composable
private fun NoticeToastBanner(message: String?, modifier: Modifier = Modifier) {
    if (message.isNullOrBlank()) return
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xEE101829))
            .border(1.dp, NitroCyan, RoundedCornerShape(10.dp))
            .padding(horizontal = 14.dp, vertical = 7.dp),
    ) {
        Text(message, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}
