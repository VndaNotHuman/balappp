package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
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
import com.example.data.BigBikePartType
import com.example.data.BikeCatalog
import com.example.data.BlackMarketCatalog
import com.example.data.BlackMarketCategory
import com.example.data.CustomOrderCatalog
import com.example.data.CustomOrderTune
import com.example.data.CustomWorkshopOrder
import com.example.data.LicenseCatalog
import com.example.data.TransferJockeyCatalog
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
import com.example.ui.theme.RedlineCrimson
import com.example.ui.theme.SodiumAmber
import com.example.ui.theme.TachGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

private val MarketPurple = Color(0xFFA855F7)
private val MarketPurpleDark = Color(0xFF1F1233)

// ─────────────────────────────────────────────────────────────────────────────
// #8 PASAR GELAP SCREEN (30 Barang Gelap + 5 Motor Selundupan + Razia + Tebus)
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun BlackMarketScreen(
    state: MainUiState,
    onBack: () -> Unit,
    onBuyItem: (String) -> Unit,
    onSellItem: (String) -> Unit,
    onBuySmuggledBike: (String) -> Unit,
    onResolveRaid: (Boolean) -> Unit,
    onRedeemImpound: (String) -> Unit,
    onDismissNotice: () -> Unit = {},
) {
    BackHandler { onBack() }
    val bm = state.progress.blackMarket
    var tab by remember { mutableIntStateOf(0) } // 0 = Barang Gelap (30), 1 = Motor Selundupan
    var selectedCat by remember { mutableStateOf<BlackMarketCategory?>(null) }

    val filteredItems = remember(selectedCat) {
        if (selectedCat == null) BlackMarketCatalog.allItems else BlackMarketCatalog.byCategory(selectedCat!!)
    }
    val smuggledBikes = remember {
        BikeCatalog.allBikes.filter { BikeCatalog.isSmuggledFamily(it.id) || it.isBlackMarketOnly }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0A0614), Color(0xFF140B24), NightBg)))
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            CleanTopBar(
                title = "PASAR GELAP MALAM",
                coins = state.progress.coins,
                wins = state.progress.wins,
                losses = state.progress.losses,
                onBack = onBack,
                backTestTag = "black_market_back_button",
            )

            // Active raid urgent prompt
            if (bm.raidActive) {
                Surface(
                    color = Color(0xF02B0B16),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(2.dp, RedlineCrimson),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("RAZIA MENDADAK DI PASAR GELAP!", color = RedlineCrimson, fontWeight = FontWeight.Black, fontSize = 12.sp)
                            Text("Kabur (62% lolos, Rep +4) atau menyerah & kena denda ${formatCoins(bm.raidPendingFine)} Koin.", color = TextPrimary, fontSize = 10.sp)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(
                                onClick = { onResolveRaid(true) },
                                colors = ButtonDefaults.buttonColors(containerColor = TachGreen, contentColor = NightBg),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("bm_raid_escape"),
                            ) { Text("KABUR!", fontWeight = FontWeight.Black, fontSize = 10.sp) }
                            OutlinedButton(
                                onClick = { onResolveRaid(false) },
                                border = BorderStroke(1.dp, RedlineCrimson),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("bm_raid_surrender"),
                            ) { Text("DENDA", color = RedlineCrimson, fontWeight = FontWeight.Bold, fontSize = 10.sp) }
                        }
                    }
                }
            }

            state.noticeMessage?.let { msg ->
                Surface(
                    onClick = onDismissNotice,
                    color = MarketPurple.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, MarketPurple),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
                ) {
                    Text(msg, color = Color(0xFFE9D5FF), fontSize = 10.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                }
            }

            // Impounded bikes redemption banner
            if (bm.impoundedBikeIds.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    bm.impoundedBikeIds.forEach { bId ->
                        val b = BikeCatalog.byId(bId)
                        val fine = if (bId == "smuggle_superbike_1000") 15000 else 3500
                        Surface(
                            color = Color(0xFF2D1119),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, RedlineCrimson),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text("DISITA: ${b.shortName}", color = RedlineCrimson, fontSize = 10.sp, fontWeight = FontWeight.Black)
                                Button(
                                    onClick = { onRedeemImpound(bId) },
                                    colors = ButtonDefaults.buttonColors(containerColor = CoinGold, contentColor = NightBg),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier.heightIn(min = 40.dp).testTag("bm_redeem_$bId"),
                                ) { Text("TEBUS ${formatCoins(fine)}", fontSize = 9.5.sp, fontWeight = FontWeight.Black) }
                            }
                        }
                    }
                }
            }

            // Tabs
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    onClick = { tab = 0 },
                    color = if (tab == 0) MarketPurple else NightSurface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (tab == 0) Color.White else MarketPurple.copy(alpha = 0.5f)),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("bm_tab_items"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            "BARANG GELAP (${bm.ownedItemIds.size}/30)",
                            color = if (tab == 0) Color.White else Color(0xFFD8B4FE),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                        )
                    }
                }
                Surface(
                    onClick = { tab = 1 },
                    color = if (tab == 1) RedlineCrimson else NightSurface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (tab == 1) Color.White else RedlineCrimson.copy(alpha = 0.5f)),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("bm_tab_bikes"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            "MOTOR SELUNDUPAN (${smuggledBikes.size})",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                        )
                    }
                }
            }

            if (tab == 0) {
                // Category filter chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FilterChip(
                        selected = selectedCat == null,
                        onClick = { selectedCat = null },
                        label = { Text("Semua (30)", fontSize = 10.sp) },
                        modifier = Modifier.heightIn(min = 42.dp),
                    )
                    BlackMarketCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCat == cat,
                            onClick = { selectedCat = cat },
                            label = { Text(cat.label, fontSize = 10.sp) },
                            modifier = Modifier.heightIn(min = 42.dp),
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                    contentPadding = PaddingValues(vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(filteredItems, key = { it.id }) { item ->
                        val owned = item.id in bm.ownedItemIds
                        val price = bm.priceOf(item)
                        val sellBack = bm.sellBackPrice(item)
                        val stock = bm.stockOf(item.id)
                        val priceDiffPct = (((bm.priceMultipliers[item.id] ?: 1f) - 1f) * 100f).roundToInt()
                        Surface(
                            color = if (owned) Color(0xFF1D1530) else NightSurface,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (owned) MarketPurple else NightBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Text("#${item.number} ${item.name}", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Black)
                                        V6Badge(item.category.label, MarketPurple)
                                        if (item.bannedInOfficial) V6Badge("ILEGAL RESMI", RedlineCrimson)
                                        if (item.oneRaceOnly) V6Badge("1× BALAP", SodiumAmber)
                                    }
                                    Text("▲ ${item.buffText}", color = TachGreen, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold)
                                    Text("▼ ${item.downsideText}", color = Color(0xFFFF8AA0), fontSize = 9.sp)
                                    Text(
                                        "Stok hari ini: $stock • Harga ${if (priceDiffPct >= 0) "+$priceDiffPct%" else "$priceDiffPct%"} dari normal",
                                        color = if (priceDiffPct < 0) TachGreen else TextMuted,
                                        fontSize = 8.5.sp,
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Button(
                                        onClick = { onBuyItem(item.id) },
                                        enabled = stock > 0 && state.progress.coins >= price,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (stock > 0) MarketPurple else NightSurfaceElevated,
                                            contentColor = Color.White,
                                        ),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("bm_buy_${item.id}"),
                                    ) {
                                        Text(
                                            if (stock <= 0) "HABIS" else "BELI ${formatCoins(price)}",
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Black,
                                        )
                                    }
                                    if (owned) {
                                        OutlinedButton(
                                            onClick = { onSellItem(item.id) },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                            border = BorderStroke(1.dp, SodiumAmber),
                                            modifier = Modifier.heightIn(min = 40.dp).testTag("bm_sell_${item.id}"),
                                        ) {
                                            Text("JUAL +${formatCoins(sellBack)}", color = SodiumAmber, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                    contentPadding = PaddingValues(vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (bm.rivalPurchasedNote.isNotBlank()) {
                        item {
                            Surface(
                                color = Color(0xFF2E1216),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, SodiumAmber),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    bm.rivalPurchasedNote,
                                    color = SodiumAmber,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }
                    }
                    item {
                        Text(
                            "Motor selundupan tanpa surat — lebih murah/brutal, tapi rawan razia polisi & tidak legal di resmi. Raka boleh ikut ke sini!",
                            color = TextSecondary,
                            fontSize = 10.sp,
                        )
                    }
                    items(smuggledBikes, key = { it.id }) { bike ->
                        val owned = bike.id in state.progress.ownedBikeIds
                        val isSuperbike = bike.id == "smuggle_superbike_1000"
                        val availableToday = if (isSuperbike) bm.superbikeAvailableToday else true
                        Surface(
                            color = MarketPurpleDark,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.2.dp, if (isSuperbike) CoinGold else RedlineCrimson.copy(alpha = 0.7f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(Modifier.size(width = 106.dp, height = 60.dp)) {
                                    Canvas(Modifier.fillMaxSize()) {
                                        drawDetailedBike(bike, bike.palette.first(), size.width * 0.5f, size.height * 0.9f, 0.54f, BikePose(showRider = false))
                                    }
                                }
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(bike.name, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Black)
                                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        V6Badge("TANPA SURAT", RedlineCrimson)
                                        V6Badge("${bike.stockCc}cc", NitroCyan)
                                        if (isSuperbike) V6Badge("STOK 1/HARI", CoinGold)
                                    }
                                    Text(
                                        bike.specialNote.ifBlank { bike.tagline },
                                        color = TextSecondary,
                                        fontSize = 9.5.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        if (owned) "PUNYA" else "${formatCoins(bike.price)} Koin",
                                        color = if (owned) TachGreen else CoinGold,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Black,
                                    )
                                    Button(
                                        onClick = { onBuySmuggledBike(bike.id) },
                                        enabled = !owned && availableToday && state.progress.coins >= bike.price,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isSuperbike) CoinGold else RedlineCrimson,
                                            contentColor = if (isSuperbike) NightBg else Color.White,
                                        ),
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("bm_buy_bike_${bike.id}"),
                                    ) {
                                        Text(
                                            when {
                                                owned -> "DIMILIKI"
                                                !availableToday -> if (bm.superbikeBoughtByRival) "DIBORONG" else "KOSONG"
                                                else -> "SELUNDUP"
                                            },
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Black,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// #1 TRANSFER JOKI & RAKA RESERVE ROSTER SECTION (Embedded in Team Screen JOKI tab)
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun JockeyTransferSection(
    state: MainUiState,
    onRecruitSecond: (String) -> Unit,
    onRenewSecond: () -> Unit,
    onReleaseSecond: () -> Unit,
    onRespondOffer: (Boolean) -> Unit,
) {
    val jt = state.progress.jockeyTransfer
    val perm = state.progress.permanentJockey
    val second = jt.secondJockey
    val rookie = state.progress.rookie
    val bl = state.progress.balancing
    val rep = state.progress.rivalWorkshop.playerReputation

    Surface(
        color = Color(0xFF10182B),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.2.dp, NitroCyan.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("BURSA TRANSFER & ROSTER JOKI", color = NitroCyan, fontWeight = FontWeight.Black, fontSize = 12.sp)
                Text("Rep: $rep", color = CoinGold, fontWeight = FontWeight.Black, fontSize = 10.sp)
            }

            if (jt.lastMessage.isNotBlank()) {
                Text(jt.lastMessage, color = TachGreen, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold)
            }

            // Incoming buyout offer
            jt.pendingOffer?.let { offer ->
                Surface(
                    color = Color(0xFF281D0A),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.5.dp, CoinGold),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("TAWARAN TRANSFER: ${offer.buyerTeam}", color = CoinGold, fontWeight = FontWeight.Black, fontSize = 11.sp)
                        Text(
                            "${offer.targetName} ditawar ${formatCoins(offer.offerCoins)} Koin! Tahan (+${offer.keepSalaryRaise} gaji) atau lepas?",
                            color = TextPrimary,
                            fontSize = 10.sp,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(
                                onClick = { onRespondOffer(false) },
                                colors = ButtonDefaults.buttonColors(containerColor = TachGreen, contentColor = NightBg),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("transfer_keep_offer"),
                            ) { Text("TAHAN (+GAJI)", fontSize = 9.5.sp, fontWeight = FontWeight.Black) }
                            Button(
                                onClick = { onRespondOffer(true) },
                                colors = ButtonDefaults.buttonColors(containerColor = RedlineCrimson, contentColor = Color.White),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("transfer_sell_offer"),
                            ) { Text("LEPAS +${formatCoins(offer.offerCoins)}", fontSize = 9.5.sp, fontWeight = FontWeight.Black) }
                        }
                    }
                }
            }

            // Jealousy & Duo Chemistry bars
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("Iri Hati Joki Permanen: ${jt.permJealousy}%", color = if (jt.permJealousy >= 60) RedlineCrimson else TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    LinearProgressIndicator(progress = { jt.permJealousy / 100f }, modifier = Modifier.fillMaxWidth().height(5.dp), color = RedlineCrimson)
                }
                Column(Modifier.weight(1f)) {
                    Text("Chemistry Duo 2v2: ${jt.duoChemistry}%", color = TachGreen, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    LinearProgressIndicator(progress = { jt.duoChemistry / 100f }, modifier = Modifier.fillMaxWidth().height(5.dp), color = TachGreen)
                }
            }

            // Roster status summary
            Surface(color = NightSurface, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        "• Permanen: ${perm?.candidate?.name ?: "Belum rekrut"} (Non-Transferable)",
                        color = if (perm != null) TachGreen else TextMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        "• Joki Kedua: ${second?.let { "${it.name} • ${it.trait.label} • ${it.statusLabel} • Kontrak ${it.contractRacesLeft} balap" } ?: "Slot Kosong"}",
                        color = if (second != null) NitroCyan else TextMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        "• Cadangan (${rookie.name}): ${if (rookie.isGraduated) "Lulus! " else "Murid • "}Menang ${bl.rakaWins}-${bl.rakaLosses} • Capek ${bl.rakaFatigue}% • Skill Mekanik Lv.${bl.rakaMechanicSkill} • Terakhir: ${bl.rakaLastMode}",
                        color = if (rookie.isGraduated) SodiumAmber else TextSecondary,
                        fontSize = 9.5.sp,
                    )
                }
            }

            // Second jockey contract management
            if (second != null) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val renewFee = (if (second.wins >= 3) (second.salaryPerCycle * 1.18f).toInt() else second.salaryPerCycle) * 2
                    Button(
                        onClick = onRenewSecond,
                        colors = ButtonDefaults.buttonColors(containerColor = CoinGold, contentColor = NightBg),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("renew_second_jockey"),
                    ) { Text("PERPANJANG (${formatCoins(renewFee)})", fontSize = 9.5.sp, fontWeight = FontWeight.Black) }
                    OutlinedButton(
                        onClick = onReleaseSecond,
                        border = BorderStroke(1.dp, RedlineCrimson),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("release_second_jockey"),
                    ) { Text("LEPAS", color = RedlineCrimson, fontSize = 9.5.sp, fontWeight = FontWeight.Black) }
                }
            } else {
                Text("KANDIDAT TRANSFER JOKI KEDUA (Cukup balap 2×, tanpa syarat Rep!)", color = SodiumAmber, fontSize = 10.sp, fontWeight = FontWeight.Black)
                TransferJockeyCatalog.all.forEach { cand ->
                    val racesVs = jt.racesVsCandidate[cand.id] ?: 0
                    val rem = (cand.reqRacesAgainst - racesVs).coerceAtLeast(0)
                    val unlocked = racesVs >= cand.reqRacesAgainst
                    val canBuy = unlocked && state.progress.coins >= cand.transferFee
                    Surface(
                        color = NightSurface,
                        shape = RoundedCornerShape(9.dp),
                        border = BorderStroke(1.dp, if (unlocked) TachGreen.copy(alpha = 0.7f) else NightBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(cand.name, color = TextPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Black)
                                    V6Badge(cand.trait.label, NitroCyan)
                                }
                                Text(
                                    "${cand.originTeam} • Skill ${(cand.skillRating * 100).toInt()}% • Gaji ${formatCoins(cand.salaryPerCycle)}/3 balap",
                                    color = TextSecondary,
                                    fontSize = 9.sp,
                                )
                                Text(
                                    if (unlocked) "Siap direkrut! Biaya transfer: ${if (cand.transferFee == 0) "GRATIS" else "${formatCoins(cand.transferFee)} Koin"}"
                                    else "Balap lawan dia $racesVs/${cand.reqRacesAgainst} kali ($rem lagi biar bisa direkrut)",
                                    color = if (unlocked) TachGreen else SodiumAmber,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Button(
                                onClick = { onRecruitSecond(cand.id) },
                                enabled = canBuy,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (canBuy) CoinGold else NightSurfaceElevated,
                                    contentColor = NightBg,
                                ),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("recruit_second_${cand.id}"),
                            ) {
                                Text(
                                    when {
                                        !unlocked -> "KUNCI"
                                        cand.transferFee == 0 -> "GRATIS"
                                        else -> "BELI ${formatCoins(cand.transferFee)}"
                                    },
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// #2 ORDERAN CUSTOM PELANGGAN BENGKEL (Embedded in OwnedWorkshopScreen)
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun CustomOrdersSection(
    orders: List<CustomWorkshopOrder>,
    onSubmitOrder: (String, CustomOrderTune) -> Unit,
    onRejectOrder: (String) -> Unit,
    onToggleHelper: (String, String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            "ORDERAN CUSTOM PELANGGAN (${orders.size})",
            color = CoinGold,
            fontWeight = FontWeight.Black,
            fontSize = 12.sp,
        )
        if (orders.isEmpty()) {
            Surface(
                color = NightSurface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, NightBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    "Belum ada orderan custom. Balap dulu nanti pelanggan baru mampir!",
                    color = TextSecondary,
                    fontSize = 10.5.sp,
                    modifier = Modifier.padding(10.dp),
                )
            }
        } else {
            orders.forEach { order ->
                CustomOrderCard(
                    order = order,
                    onSubmit = { tune -> onSubmitOrder(order.id, tune) },
                    onReject = { onRejectOrder(order.id) },
                    onToggleHelper = { helper -> onToggleHelper(order.id, helper) },
                )
            }
        }
    }
}

@Composable
private fun CustomOrderCard(
    order: CustomWorkshopOrder,
    onSubmit: (CustomOrderTune) -> Unit,
    onReject: () -> Unit,
    onToggleHelper: (String) -> Unit,
) {
    val bike = BikeCatalog.byId(order.bikeId)
    var tune by remember(order.id) { mutableStateOf(CustomOrderTune()) }
    val cost = tune.cost(bike.isBigBike)
    val overBudget = cost > order.budgetCoins
    val (previewScore, _) = CustomOrderCatalog.evaluate(order, tune)

    Surface(
        color = Color(0xFF131C30),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.2.dp, if (order.isDisguisedRival) MarketPurple else SodiumAmber.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("${order.customerName} • ${bike.shortName}", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Black)
                        V6Badge(order.difficulty.label, if (order.isDisguisedRival) MarketPurple else SodiumAmber)
                    }
                    Text("\"${order.goal.requestText}\"", color = NitroCyan, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Budget ${formatCoins(order.budgetCoins)}", color = CoinGold, fontSize = 10.5.sp, fontWeight = FontWeight.Black)
                    Text("Sisa ${order.racesLeft} balap", color = if (order.racesLeft <= 1) RedlineCrimson else TextSecondary, fontSize = 9.sp)
                }
            }

            // Tune controls
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("Gir Belakang: ${tune.gearRear}T", color = TextPrimary, fontSize = 9.5.sp)
                    Slider(
                        value = tune.gearRear.toFloat(),
                        onValueChange = { tune = tune.copy(gearRear = it.roundToInt()) },
                        valueRange = 34f..46f,
                        colors = SliderDefaults.colors(thumbColor = SodiumAmber, activeTrackColor = SodiumAmber),
                        modifier = Modifier.height(26.dp),
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text("Karbu/TB: ${tune.carbSize}mm", color = TextPrimary, fontSize = 9.5.sp)
                    Slider(
                        value = tune.carbSize.toFloat(),
                        onValueChange = { tune = tune.copy(carbSize = it.roundToInt()) },
                        valueRange = 18f..34f,
                        colors = SliderDefaults.colors(thumbColor = NitroCyan, activeTrackColor = NitroCyan),
                        modifier = Modifier.height(26.dp),
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("Pendingin: Lv.${tune.coolingTier}/3", color = TextPrimary, fontSize = 9.5.sp)
                    Slider(
                        value = tune.coolingTier.toFloat(),
                        onValueChange = { tune = tune.copy(coolingTier = it.roundToInt()) },
                        valueRange = 0f..3f,
                        steps = 2,
                        modifier = Modifier.height(26.dp),
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text("Shock: Lv.${tune.shockTier}/2 • Ban ${tune.tirePsi}PSI", color = TextPrimary, fontSize = 9.5.sp)
                    Slider(
                        value = tune.tirePsi.toFloat(),
                        onValueChange = { tune = tune.copy(tirePsi = it.roundToInt()) },
                        valueRange = 22f..36f,
                        modifier = Modifier.height(26.dp),
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Checkbox(
                    checked = tune.useOwnRarePart,
                    onCheckedChange = { tune = tune.copy(useOwnRarePart = it) },
                )
                Text("Izin pakai part langka sendiri (+skor adem/moge)", color = TextSecondary, fontSize = 9.5.sp)
            }

            // Helper chips + cost readout
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    FilterChip(
                        selected = order.helperAssigned == "raka",
                        onClick = { onToggleHelper("raka") },
                        label = { Text("Raka Bantu", fontSize = 9.5.sp) },
                        modifier = Modifier.heightIn(min = 42.dp),
                    )
                    FilterChip(
                        selected = order.helperAssigned == "perm",
                        onClick = { onToggleHelper("perm") },
                        label = { Text("Joki Bantu", fontSize = 9.5.sp) },
                        modifier = Modifier.heightIn(min = 42.dp),
                    )
                }
                Text(
                    "Biaya ${formatCoins(cost)} • Prediksi $previewScore%",
                    color = if (overBudget) RedlineCrimson else TachGreen,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                )
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(
                    onClick = { onSubmit(tune) },
                    enabled = !overBudget,
                    colors = ButtonDefaults.buttonColors(containerColor = TachGreen, contentColor = NightBg),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("co_submit_${order.id}"),
                ) {
                    Text(if (overBudget) "LEWAT BUDGET!" else "SERAHKAN MOTOR", fontWeight = FontWeight.Black, fontSize = 10.sp)
                }
                OutlinedButton(
                    onClick = onReject,
                    border = BorderStroke(1.dp, RedlineCrimson),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("co_reject_${order.id}"),
                ) { Text("TOLAK", color = RedlineCrimson, fontSize = 10.sp, fontWeight = FontWeight.Bold) }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// #7 LICENSE LADDER PANEL & EXCLUSIVE BIG-BIKE PARTS PANEL
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun LicensePanel(
    unlockedLevel: Int,
    reputation: Int,
    tournamentWins: Int = 0,
    raceWins: Int = 0,
    coins: Int = 0,
    onBuyLicense: (Int) -> Unit = {},
) {
    Surface(
        color = NightSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, CoinGold.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("LISENSI BALAP MOGE (Lv.$unlockedLevel/2)", color = CoinGold, fontWeight = FontWeight.Black, fontSize = 11.5.sp)
            Text("Motor 250cc & 400cc langsung kebuka! Di atas 600cc pilih: Reputasi ATAU bayar koin.", color = TextSecondary, fontSize = 9.5.sp)
            LicenseCatalog.all.forEach { lic ->
                val ok = unlockedLevel >= lic.level
                val repLeft = (lic.reqReputation - reputation).coerceAtLeast(0)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(7.dp))
                        .background(if (ok) Color(0xFF0E2920) else NightBg)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(lic.name, color = if (ok) TachGreen else TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Black)
                        Text(
                            if (ok) "Terbuka: ${lic.unlockedClassLabel}"
                            else "Rep kurang $repLeft lagi ATAU bayar ${formatCoins(lic.coinPrice)} Koin",
                            color = TextSecondary,
                            fontSize = 9.sp,
                        )
                    }
                    if (ok) {
                        Text("AKTIF", color = TachGreen, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                    } else if (lic.level > 0) {
                        Button(
                            onClick = { onBuyLicense(lic.level) },
                            enabled = coins >= lic.coinPrice,
                            colors = ButtonDefaults.buttonColors(containerColor = CoinGold, contentColor = NightBg),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) { Text("BELI", fontSize = 9.5.sp, fontWeight = FontWeight.Black) }
                    }
                }
            }
        }
    }
}

@Composable
fun BigBikePartsPanel(
    bikeId: String,
    partLevels: Map<String, Int>,
    coins: Int,
    onUpgradePart: (String, BigBikePartType) -> Unit,
) {
    Surface(
        color = Color(0xFF141B2D),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.2.dp, SodiumAmber.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("PART KHUSUS MOGE (250cc–1000cc)", color = SodiumAmber, fontWeight = FontWeight.Black, fontSize = 11.sp)
            Text("Terpisah dari part motor kecil biar performa moge maksimal.", color = TextSecondary, fontSize = 9.sp)
            BigBikePartType.entries.forEach { part ->
                val lvl = partLevels[part.key] ?: 0
                val isMax = lvl >= 3
                val cost = (part.baseCost * (1f + lvl * 0.65f)).toInt()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(NightBg)
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("${part.label} • Lv.$lvl/3", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Black)
                        Text(part.note, color = TextSecondary, fontSize = 9.sp)
                    }
                    if (isMax) {
                        Text("MAX", color = TachGreen, fontWeight = FontWeight.Black, fontSize = 10.sp)
                    } else {
                        Button(
                            onClick = { onUpgradePart(bikeId, part) },
                            enabled = coins >= cost,
                            colors = ButtonDefaults.buttonColors(containerColor = SodiumAmber, contentColor = NightBg),
                            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 2.dp),
                            modifier = Modifier.heightIn(min = 44.dp).testTag("moge_part_${part.key}"),
                        ) { Text(formatCoins(cost), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black, fontSize = 10.sp) }
                    }
                }
            }
        }
    }
}

@Composable
fun BlackMarketEquipPanel(
    bikeId: String,
    ownedItemIds: Set<String>,
    equippedItemIds: Set<String>,
    onToggleEquip: (String, String) -> Unit,
    onOpenBlackMarket: () -> Unit,
) {
    Surface(
        color = MarketPurpleDark,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MarketPurple.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("BARANG PASAR GELAP (${ownedItemIds.size})", color = Color(0xFFD8B4FE), fontWeight = FontWeight.Black, fontSize = 11.sp)
                OutlinedButton(
                    onClick = onOpenBlackMarket,
                    border = BorderStroke(1.dp, MarketPurple),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.heightIn(min = 40.dp),
                ) { Text("BELANJA", color = Color(0xFFD8B4FE), fontSize = 9.sp, fontWeight = FontWeight.Black) }
            }
            if (ownedItemIds.isEmpty()) {
                Text("Belum punya barang gelap. Mampir ke Pasar Gelap di Keliling Kota!", color = TextSecondary, fontSize = 9.5.sp)
            } else {
                ownedItemIds.mapNotNull { BlackMarketCatalog.byId(it) }.forEach { item ->
                    val eq = item.id in equippedItemIds
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (eq) Color(0xFF281942) else NightBg)
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(item.name, color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Black)
                                V6Badge("GELAP", MarketPurple)
                                if (item.bannedInOfficial) V6Badge("DILARANG RESMI", RedlineCrimson)
                            }
                            Text(item.buffText, color = TachGreen, fontSize = 9.sp)
                        }
                        Button(
                            onClick = { onToggleEquip(bikeId, item.id) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (eq) TachGreen else MarketPurple,
                                contentColor = if (eq) NightBg else Color.White,
                            ),
                            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 2.dp),
                            modifier = Modifier.heightIn(min = 42.dp).testTag("bm_equip_${item.id}"),
                        ) { Text(if (eq) "LEPAS" else "PASANG", fontSize = 9.sp, fontWeight = FontWeight.Black) }
                    }
                }
            }
        }
    }
}

@Composable
private fun V6Badge(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = color.copy(alpha = 0.18f),
        border = BorderStroke(0.7.dp, color.copy(alpha = 0.7f)),
    ) {
        Text(
            text = text,
            color = color,
            fontSize = 7.5.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
        )
    }
}
