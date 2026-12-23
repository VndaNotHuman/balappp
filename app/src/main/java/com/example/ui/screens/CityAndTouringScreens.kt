package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.MainUiState
import com.example.ui.canvas.BikePose
import com.example.ui.canvas.drawDetailedBike
import com.example.ui.formatCoins
import com.example.ui.theme.*
import kotlin.math.hypot

@Composable
fun CityRoamScreen(
    state: MainUiState,
    onBack: () -> Unit,
    onOpenPoi: (CityPoiType) -> Unit,
    onChallengeNpc: (CityNpcRider) -> Unit,
    onToggleJockeyRide: (JockeyRideMode) -> Unit,
    onQuickBuyOil: () -> Unit,
    onOpenNightMarket: () -> Unit = {},
    onOpenRareTips: () -> Unit = {},
    onOpenBlackMarket: () -> Unit = {},
    onChallengeSpecialNpc: (DirectChallengeCatalog.SpecialNpc) -> Unit = {},
) {
    BackHandler { onBack() }
    val city = state.progress.touring.currentCity
    val bike = state.selectedBike
    val up = state.upgradesOf(bike.id)
    val custom = state.customOf(bike.id)
    val lj = state.progress.livingJockey
    val permJ = state.progress.permanentJockey
    val npcs = remember(city.id) { CityMapCatalog.npcsForCity(city.id) }

    var px by remember { mutableFloatStateOf(500f) }
    var py by remember { mutableFloatStateOf(310f) }
    var wheelAngle by remember { mutableFloatStateOf(0f) }
    var chatter by remember { mutableStateOf(CityMapCatalog.jockeyIdleChat.first()) }
    var chatTick by remember { mutableIntStateOf(0) }

    fun move(dx: Float, dy: Float) {
        px = (px + dx).coerceIn(70f, CityMapCatalog.mapWidth - 70f)
        py = (py + dy).coerceIn(70f, CityMapCatalog.mapHeight - 70f)
        wheelAngle += 0.8f
        chatTick++
        if (chatTick % 5 == 0) chatter = CityMapCatalog.jockeyIdleChat.random()
    }

    val nearPoi = CityMapCatalog.pois.minByOrNull { hypot(it.x - px, it.y - py) }?.takeIf { hypot(it.x - px, it.y - py) < 110f }
    val nearNpc = npcs.minByOrNull { hypot(it.x - px, it.y - py) }?.takeIf { hypot(it.x - px, it.y - py) < 95f }

    Column(modifier = Modifier.fillMaxSize().background(NightBg)) {
        CleanTopBar(
            title = "KELILING • ${city.shortName}",
            coins = state.progress.coins,
            wins = state.progress.wins,
            losses = state.progress.losses,
            onBack = onBack,
        )
        Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF0A1020))
                    .border(1.dp, NightBorder, RoundedCornerShape(14.dp)),
            ) {
                val sx = size.width / CityMapCatalog.mapWidth
                val sy = size.height / CityMapCatalog.mapHeight
                // Night city roads grid
                drawRect(Color(0xFF151C2C), Offset(0f, 155f * sy), Size(size.width, 66f * sy))
                drawRect(Color(0xFF151C2C), Offset(0f, 290f * sy), Size(size.width, 66f * sy))
                drawRect(Color(0xFF151C2C), Offset(0f, 445f * sy), Size(size.width, 66f * sy))
                drawRect(Color(0xFF151C2C), Offset(180f * sx, 0f), Size(68f * sx, size.height))
                drawRect(Color(0xFF151C2C), Offset(470f * sx, 0f), Size(74f * sx, size.height))
                drawRect(Color(0xFF151C2C), Offset(765f * sx, 0f), Size(68f * sx, size.height))

                // Road dashed centerlines
                for (rx in 20..980 step 55) {
                    drawLine(Color(0x44FBBF24), Offset(rx * sx, 323f * sy), Offset((rx + 28) * sx, 323f * sy), 2.5f)
                }

                // Draw POIs
                CityMapCatalog.pois.forEach { poi ->
                    val cx = poi.x * sx
                    val cy = poi.y * sy
                    drawCircle(Color(poi.colorHex).copy(alpha = 0.22f), radius = 34f, center = Offset(cx, cy))
                    drawCircle(Color(poi.colorHex), radius = 13f, center = Offset(cx, cy), style = Stroke(3.5f))
                    // Direction indicator line from player if far
                    if (hypot(poi.x - px, poi.y - py) > 130f) {
                        val dx = (poi.x - px)
                        val dy = (poi.y - py)
                        val len = hypot(dx, dy).coerceAtLeast(1f)
                        drawLine(
                            color = Color(poi.colorHex).copy(alpha = 0.55f),
                            start = Offset(px * sx + (dx / len) * 28f, py * sy + (dy / len) * 28f),
                            end = Offset(px * sx + (dx / len) * 46f, py * sy + (dy / len) * 46f),
                            strokeWidth = 3f,
                            cap = StrokeCap.Round,
                        )
                    }
                }

                // Draw NPC challengers
                npcs.forEach { npc ->
                    drawCircle(RedlineCrimson.copy(alpha = 0.28f), radius = 22f, center = Offset(npc.x * sx, npc.y * sy))
                    drawCircle(RedlineCrimson, radius = 8.5f, center = Offset(npc.x * sx, npc.y * sy))
                }

                // Draw Pasar Malam colorful blinking marker (ONLY AT NIGHT!)
                val nm = state.progress.nightMarket
                if (nm.isNight) {
                    val mx = nm.spot.x * sx
                    val my = nm.spot.y * sy
                    drawCircle(CoinGold.copy(alpha = 0.30f), radius = 38f, center = Offset(mx, my))
                    drawCircle(NitroCyan, radius = 14f, center = Offset(mx, my), style = Stroke(3.5f))
                    drawCircle(CoinGold, radius = 7f, center = Offset(mx, my))
                }

                // Draw Special NPC challengers (Mekanik Rival & Joki NPC)
                DirectChallengeCatalog.specialNpcs.forEach { sp ->
                    val col = if (sp.isRivalMechanic) SodiumAmber else NitroCyan
                    drawCircle(col.copy(alpha = 0.28f), radius = 20f, center = Offset(sp.x * sx, sp.y * sy))
                    drawCircle(col, radius = 8f, center = Offset(sp.x * sx, sp.y * sy))
                }

                // Companion jockey bike behind player if OWN_BIKE
                if (permJ != null && lj.rideMode == JockeyRideMode.OWN_BIKE) {
                    val jBike = BikeCatalog.byId(lj.bestBikeId("beat_karbu") ?: "beat_karbu")
                    drawDetailedBike(
                        bike = jBike,
                        colorOption = jBike.palette.first(),
                        centerX = (px - 58f) * sx,
                        groundY = (py + 12f) * sy,
                        scale = 0.34f,
                        pose = BikePose(
                            wheelAngleRad = wheelAngle,
                            showHeadlightBeam = false,
                            visualUpgrades = BikeVisualUpgrades(
                                riderHelmetHex = permJ.candidate.helmetHex,
                                riderShirtHex = permJ.candidate.shirtHex,
                            ),
                        ),
                    )
                }

                // Player bike
                drawDetailedBike(
                    bike = bike,
                    colorOption = state.colorOf(bike),
                    centerX = px * sx,
                    groundY = (py + 10f) * sy,
                    scale = 0.44f,
                    pose = BikePose(
                        wheelAngleRad = wheelAngle,
                        showHeadlightBeam = true,
                        visualUpgrades = up.visualUpgradesFor(
                            bike = bike,
                            custom = custom,
                            sponsorStickerText = state.progress.activeSponsorSticker(),
                            frameMod = state.progress.frameModOf(bike.id),
                            restorationStage = state.progress.restorationStageOf(bike.id),
                            showPillionPassenger = permJ != null && lj.rideMode == JockeyRideMode.PILLION,
                        ).copy(
                            riderHelmetHex = permJ?.candidate?.helmetHex,
                            riderShirtHex = permJ?.candidate?.shirtHex,
                        ),
                    ),
                )
            }

            // POI Labels overlay (compact & clean)
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val mw = maxWidth
                val mh = maxHeight
                CityMapCatalog.pois.forEach { poi ->
                    Surface(
                        color = NightSurface.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, Color(poi.colorHex)),
                        modifier = Modifier
                            .offset(
                                x = (mw * (poi.x / CityMapCatalog.mapWidth) - 38.dp).coerceIn(4.dp, mw - 86.dp),
                                y = (mh * (poi.y / CityMapCatalog.mapHeight) - 42.dp).coerceIn(4.dp, mh - 28.dp),
                            )
                            .clickable {
                                px = poi.x; py = poi.y
                                if (poi.type == CityPoiType.MINIMARKET) onQuickBuyOil() else onOpenPoi(poi.type)
                            },
                    ) {
                        Text(poi.name, color = Color(poi.colorHex), fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                }
                npcs.forEach { npc ->
                    Surface(
                        color = RedlineCrimson.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .offset(
                                x = (mw * (npc.x / CityMapCatalog.mapWidth) - 34.dp).coerceIn(4.dp, mw - 82.dp),
                                y = (mh * (npc.y / CityMapCatalog.mapHeight) + 12.dp).coerceIn(4.dp, mh - 28.dp),
                            )
                            .clickable { onChallengeNpc(npc) },
                    ) {
                        Text(npc.name, color = Color.White, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp))
                    }
                }
                val nmLabel = state.progress.nightMarket
                if (nmLabel.isNight) {
                    Surface(
                        color = Color(0xEE2B1650),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.5.dp, CoinGold),
                        modifier = Modifier
                            .offset(
                                x = (mw * (nmLabel.spot.x / CityMapCatalog.mapWidth) - 44.dp).coerceIn(4.dp, mw - 104.dp),
                                y = (mh * (nmLabel.spot.y / CityMapCatalog.mapHeight) - 38.dp).coerceIn(4.dp, mh - 30.dp),
                            )
                            .clickable { onOpenNightMarket() }
                            .testTag("roam_night_market_marker"),
                    ) {
                        Text("PASAR MALAM", color = CoinGold, fontSize = 9.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp))
                    }
                }
                DirectChallengeCatalog.specialNpcs.forEach { sp ->
                    val col = if (sp.isRivalMechanic) SodiumAmber else NitroCyan
                    Surface(
                        color = NightSurface.copy(alpha = 0.94f),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, col),
                        modifier = Modifier
                            .offset(
                                x = (mw * (sp.x / CityMapCatalog.mapWidth) - 42.dp).coerceIn(4.dp, mw - 98.dp),
                                y = (mh * (sp.y / CityMapCatalog.mapHeight) + 12.dp).coerceIn(4.dp, mh - 28.dp),
                            )
                            .clickable { onChallengeSpecialNpc(sp) }
                            .testTag("roam_special_${sp.id}"),
                    ) {
                        Text(sp.name.take(12), color = col, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp))
                    }
                }
            }

            // Jockey chatter pill
            if (permJ != null && lj.rideMode != JockeyRideMode.HOME) {
                Surface(
                    color = NightSurfaceElevated.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, TachGreen),
                    modifier = Modifier.align(Alignment.TopStart).padding(10.dp),
                ) {
                    Text(
                        "${permJ.candidate.name}: \"$chatter\"",
                        color = TachGreen,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }

            // Top-right quick access for Pasar Malam, Pasar Gelap & Peta Part Langka
            Row(
                modifier = Modifier.align(Alignment.TopEnd).padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Button(
                    onClick = onOpenBlackMarket,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFA855F7), contentColor = Color.White),
                    modifier = Modifier.height(48.dp).testTag("roam_black_market_btn"),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                ) { Text("Pasar Gelap", fontSize = 10.sp, fontWeight = FontWeight.Black) }
                Button(
                    onClick = onOpenRareTips,
                    colors = ButtonDefaults.buttonColors(containerColor = SodiumAmber, contentColor = NightBg),
                    modifier = Modifier.height(48.dp).testTag("roam_rare_tips_btn"),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                ) { Text("Peta Part", fontSize = 10.sp, fontWeight = FontWeight.Black) }
                Button(
                    onClick = onOpenNightMarket,
                    colors = ButtonDefaults.buttonColors(containerColor = if (state.progress.nightMarket.isNight) CoinGold else NightSurfaceElevated, contentColor = if (state.progress.nightMarket.isNight) NightBg else TextSecondary),
                    modifier = Modifier.height(48.dp).testTag("roam_night_market_btn"),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                ) { Text(if (state.progress.nightMarket.isNight) "Pasar Malam" else "Tutup", fontSize = 10.sp, fontWeight = FontWeight.Black) }
            }

            // Bottom contextual action + toggle jockey
            Row(
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                // D-pad controls
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Button(
                        onClick = { move(0f, -45f) },
                        modifier = Modifier.size(48.dp).testTag("roam_up"),
                        contentPadding = PaddingValues(0.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NightSurfaceElevated),
                    ) { Icon(Icons.Default.KeyboardArrowUp, "Atas", tint = TextPrimary) }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Button(
                            onClick = { move(-55f, 0f) },
                            modifier = Modifier.size(48.dp).testTag("roam_left"),
                            contentPadding = PaddingValues(0.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NightSurfaceElevated),
                        ) { Icon(Icons.Default.KeyboardArrowLeft, "Kiri", tint = TextPrimary) }
                        Button(
                            onClick = { move(0f, 45f) },
                            modifier = Modifier.size(48.dp).testTag("roam_down"),
                            contentPadding = PaddingValues(0.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NightSurfaceElevated),
                        ) { Icon(Icons.Default.KeyboardArrowDown, "Bawah", tint = TextPrimary) }
                        Button(
                            onClick = { move(55f, 0f) },
                            modifier = Modifier.size(48.dp).testTag("roam_right"),
                            contentPadding = PaddingValues(0.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NightSurfaceElevated),
                        ) { Icon(Icons.Default.KeyboardArrowRight, "Kanan", tint = TextPrimary) }
                    }
                }

                // Right quick action card
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (permJ != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            JockeyRideMode.entries.forEach { rm ->
                                val active = lj.rideMode == rm
                                FilterChip(
                                    selected = active,
                                    onClick = { onToggleJockeyRide(rm) },
                                    label = { Text(if (rm == JockeyRideMode.HOME) "Sendiri" else rm.label, fontSize = 9.sp) },
                                    modifier = Modifier.heightIn(min = 38.dp),
                                )
                            }
                        }
                    }
                    when {
                        nearNpc != null -> Button(
                            onClick = { onChallengeNpc(nearNpc) },
                            colors = ButtonDefaults.buttonColors(containerColor = RedlineCrimson),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("roam_challenge_npc"),
                        ) {
                            Text("TANTANG ${nearNpc.name.uppercase()} (${formatCoins(nearNpc.betCoins)})", fontWeight = FontWeight.Black, fontSize = 11.sp)
                        }
                        nearPoi != null -> Button(
                            onClick = { if (nearPoi.type == CityPoiType.MINIMARKET) onQuickBuyOil() else onOpenPoi(nearPoi.type) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(nearPoi.colorHex), contentColor = NightBg),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("roam_enter_poi"),
                        ) {
                            Text("MASUK ${nearPoi.name.uppercase()}", fontWeight = FontWeight.Black, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TouringHubScreen(
    state: MainUiState,
    onBack: () -> Unit,
    onTravelCity: (String) -> Unit,
    onReturnHome: () -> Unit,
    onRefuel: (Boolean) -> Unit,
    onChallengeKing: () -> Unit,
    onToggleJockeyRide: (JockeyRideMode) -> Unit,
) {
    BackHandler { onBack() }
    val t = state.progress.touring
    val curCity = t.currentCity
    val lj = state.progress.livingJockey
    val permJ = state.progress.permanentJockey

    Column(modifier = Modifier.fillMaxSize().background(NightBg)) {
        CleanTopBar(
            title = "TOURING • ${curCity.shortName}",
            coins = state.progress.coins,
            wins = state.progress.wins,
            losses = state.progress.losses,
            onBack = onBack,
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 10.dp),
        ) {
            item {
                Surface(
                    color = NightSurface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, NitroCyan),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Lokasi: ${curCity.name} • Bensin: ${t.fuelPercent}%", color = TextPrimary, fontWeight = FontWeight.Black, fontSize = 13.sp)
                            Text(curCity.note, color = TextSecondary, fontSize = 10.5.sp)
                            if (t.eventMessage.isNotBlank()) Text(t.eventMessage, color = TachGreen, fontSize = 10.sp)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(
                                onClick = { onRefuel(t.fuelPercent < 15) },
                                colors = ButtonDefaults.buttonColors(containerColor = SodiumAmber, contentColor = NightBg),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("touring_refuel"),
                            ) { Text(if (t.fuelPercent < 15) "Towing (350)" else "Isi Bensin (140)", fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                            if (curCity.id != "kota_awal") {
                                OutlinedButton(
                                    onClick = onReturnHome,
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("touring_return_home"),
                                ) { Text("BALIK KOTA AWAL", fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                            }
                        }
                    }
                }
            }

            if (permJ != null) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("AJAK JOKI:", color = CoinGold, fontSize = 11.sp, fontWeight = FontWeight.Black)
                        JockeyRideMode.entries.forEach { rm ->
                            FilterChip(
                                selected = lj.rideMode == rm,
                                onClick = { onToggleJockeyRide(rm) },
                                label = { Text(rm.label, fontSize = 10.sp) },
                                modifier = Modifier.heightIn(min = 48.dp),
                            )
                        }
                    }
                }
            }

            items(CityCatalog.all) { city ->
                val unlocked = city.id in t.unlockedCityIds
                val here = city.id == t.currentCityId
                val kingDefeated = city.id in t.defeatedKingCityIds
                Surface(
                    color = if (here) NightSurfaceElevated else NightSurface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.5.dp, if (here) Color(city.colorHex) else NightBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${city.name} ${if (here) "• LOKASI KAMU" else if (!unlocked) "• TERKUNCI" else ""}",
                                color = if (unlocked) Color(city.colorHex) else TextMuted,
                                fontWeight = FontWeight.Black,
                                fontSize = 13.sp,
                            )
                            Text("Jarak ${city.distanceKm}km • Bensin ${city.fuelCost}% • Harga x${city.priceMult}", color = TextSecondary, fontSize = 10.sp)
                            Text("Raja Kota: ${city.streetKingName} (${if (kingDefeated) "Sudah Kalah" else "Hadiah ${formatCoins(city.kingRewardCoins)}"})", color = CoinGold, fontSize = 10.sp)
                        }
                        if (here) {
                            Button(
                                onClick = onChallengeKing,
                                colors = ButtonDefaults.buttonColors(containerColor = RedlineCrimson),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("touring_king_${city.id}"),
                            ) { Text(if (kingDefeated) "REMATCH RAJA" else "TANTANG RAJA", fontWeight = FontWeight.Black, fontSize = 10.sp) }
                        } else if (unlocked) {
                            Button(
                                onClick = { onTravelCity(city.id) },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(city.colorHex), contentColor = NightBg),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("touring_go_${city.id}"),
                            ) { Text("BERANGKAT", fontWeight = FontWeight.Black, fontSize = 10.sp) }
                        } else {
                            Text("Kunci", color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BasecampScreen(
    state: MainUiState,
    onBack: () -> Unit,
    onUpgrade: () -> Unit,
    onCustomize: (Long, String) -> Unit,
    onOpenCityRoam: () -> Unit,
    onOpenTeam: () -> Unit,
    onTrainRookie: () -> Unit = {},
    onToggleLoanRookie: (String) -> Unit = {},
    onStartRookieDebut: () -> Unit = {},
    onStartJockeySpar: () -> Unit = {},
) {
    BackHandler { onBack() }
    val bc = state.progress.basecamp
    val bike = state.selectedBike
    val up = state.upgradesOf(bike.id)
    val custom = state.customOf(bike.id)
    val permJ = state.progress.permanentJockey
    var bannerDraft by remember(bc.bannerText) { mutableStateOf(bc.bannerText) }
    val wallColors = listOf(0xFF1E293B, 0xFF312E81, 0xFF064E3B, 0xFF7C2D12, 0xFF4C1D95)

    Column(modifier = Modifier.fillMaxSize().background(NightBg)) {
        CleanTopBar(
            title = "BASECAMP • ${bc.tier.label.uppercase()}",
            coins = state.progress.coins,
            wins = state.progress.wins,
            losses = state.progress.losses,
            onBack = onBack,
        )
        Row(modifier = Modifier.fillMaxSize().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            // Left visual hangout bay
            Box(
                modifier = Modifier
                    .weight(1.2f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(bc.wallColorHex))
                    .border(1.5.dp, CoinGold.copy(alpha = 0.6f), RoundedCornerShape(14.dp)),
            ) {
                Surface(
                    color = Color(0xCC0F172A),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 12.dp),
                ) {
                    Text(
                        "${bc.bannerText}  •  🏆 ${bc.trophiesCount} Trofi",
                        color = CoinGold,
                        fontWeight = FontWeight.Black,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                }
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Floor
                    drawRect(Color(0xFF0F172A), Offset(0f, size.height * 0.72f), Size(size.width, size.height * 0.28f))
                    // Player parked bike
                    drawDetailedBike(
                        bike = bike,
                        colorOption = state.colorOf(bike),
                        centerX = size.width * 0.34f,
                        groundY = size.height * 0.80f,
                        scale = 0.82f,
                        pose = BikePose(
                            showRider = false,
                            showHeadlightBeam = false,
                            visualUpgrades = up.visualUpgradesFor(
                                bike, custom,
                                sponsorStickerText = state.progress.activeSponsorSticker(),
                                frameMod = state.progress.frameModOf(bike.id),
                                restorationStage = state.progress.restorationStageOf(bike.id),
                            ),
                        ),
                    )
                    // Jockey parked bike if recruited
                    if (permJ != null) {
                        val jBike = BikeCatalog.byId(state.progress.livingJockey.bestBikeId("mio_j") ?: "mio_j")
                        drawDetailedBike(
                            bike = jBike,
                            colorOption = jBike.palette.first(),
                            centerX = size.width * 0.72f,
                            groundY = size.height * 0.80f,
                            scale = 0.74f,
                            pose = BikePose(showRider = false, showHeadlightBeam = false),
                        )
                    }
                }
                Row(
                    modifier = Modifier.align(Alignment.BottomCenter).padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onOpenCityRoam,
                        colors = ButtonDefaults.buttonColors(containerColor = TachGreen, contentColor = NightBg),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("basecamp_roam"),
                    ) { Text("KELILING KOTA", fontWeight = FontWeight.Black, fontSize = 11.sp) }
                    OutlinedButton(
                        onClick = onOpenTeam,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("basecamp_team"),
                    ) { Text("MENU JOKI / TIM", fontWeight = FontWeight.Bold, fontSize = 11.sp) }
                }
            }

            // Right upgrade & decor panel
            LazyColumn(
                modifier = Modifier.weight(0.95f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    Surface(color = NightSurface, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, NightBorder), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Level ${bc.level}/4: ${bc.tier.label}", color = TextPrimary, fontWeight = FontWeight.Black, fontSize = 13.sp)
                            Text("Bonus Morale: +${bc.tier.moraleBonus}% • Sponsor x${bc.tier.sponsorMult}", color = TachGreen, fontSize = 11.sp)
                            if (bc.level < 4) {
                                val next = BasecampTier.fromLevel(bc.level + 1)
                                Button(
                                    onClick = onUpgrade,
                                    colors = ButtonDefaults.buttonColors(containerColor = CoinGold, contentColor = NightBg),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("basecamp_upgrade"),
                                ) { Text("UPGRADE → ${next.label} (${formatCoins(next.upgradeCost)})", fontWeight = FontWeight.Black, fontSize = 11.sp) }
                            } else {
                                Text("Basecamp sudah maksimal HQ Tim Full!", color = CoinGold, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                        }
                    }
                }
                item {
                    Surface(color = NightSurface, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, NightBorder), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Warna Dinding Tongkrongan", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                wallColors.forEach { hex ->
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(Color(hex))
                                            .border(2.dp, if (bc.wallColorHex == hex) CoinGold else NightBorder, CircleShape)
                                            .clickable { onCustomize(hex, bannerDraft) },
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = bannerDraft,
                                onValueChange = { bannerDraft = it.take(18) },
                                label = { Text("Teks Banner Basecamp") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Button(
                                onClick = { onCustomize(bc.wallColorHex, bannerDraft) },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            ) { Text("SIMPAN BANNER", fontWeight = FontWeight.Black) }
                        }
                    }
                }
                item {
                    RookieBasecampPanel(
                        rookie = state.progress.rookie,
                        ownedBikeIds = state.progress.ownedBikeIds,
                        onTrain = onTrainRookie,
                        onToggleLoan = onToggleLoanRookie,
                        onStartDebut = onStartRookieDebut,
                        onStartSpar = onStartJockeySpar,
                    )
                }
            }
        }
    }
}
