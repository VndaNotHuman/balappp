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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import com.example.data.BigBikePartType
import com.example.data.BikeCatalog
import com.example.data.BikeCustomization
import com.example.data.BikeTuning
import com.example.data.CarbFuelCalculator
import com.example.data.DecalStyle
import com.example.data.EngineSpec
import com.example.data.ExhaustBrand
import com.example.data.ExhaustModelOverride
import com.example.data.FuelType
import com.example.data.PaintAndRimCatalog
import com.example.data.RarePartCatalog
import com.example.data.RimOverride
import com.example.data.SeatColorOption
import com.example.data.SparkPlugStatus
import com.example.data.TireCompound
import com.example.data.TireWidthStyle
import com.example.data.UpgradePart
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
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun WorkshopScreen(
    uiState: MainUiState,
    onBack: () -> Unit,
    onUpgradeEngineSpec: (String) -> Unit,
    onUpgradePart: (String, UpgradePart) -> Unit,
    onUpdateTuning: (String, BikeTuning) -> Unit,
    onResetTuning: (String) -> Unit,
    onUpdateCustom: (String, BikeCustomization) -> Unit,
    onSelectTireCompound: (String, TireCompound) -> Unit,
    onSwapEngine: (chassisBikeId: String, donorBikeId: String) -> Unit,
    onRestoreStockEngine: (chassisBikeId: String) -> Unit,
    onSelectFuel: (String, FuelType) -> Unit,
    onBuyFuelPack: (FuelType) -> Unit,
    onRepairCondition: (String) -> Unit,
    onApplyCustomPaint: (String, Long?) -> Unit,
    onApplyCustomRimColor: (String, Long?) -> Unit,
    onApplyRimStyle: (String, RimOverride) -> Unit,
    onApplyTireWidthStyle: (String, TireWidthStyle) -> Unit,
    onSelectExhaustBrand: (String, ExhaustBrand) -> Unit,
    onOilService: (String) -> Unit,
    onToggleRarePart: (String, String) -> Unit,
    onTrainPermJockey: () -> Unit,
    onFirePermJockey: () -> Unit,
    onOpenOwnedWorkshop: () -> Unit = {},
    onOpenFrameMod: () -> Unit = {},
    onOpenEcuMap: () -> Unit = {},
    onOpenPartsMarket: () -> Unit = {},
    onOpenRestoration: () -> Unit = {},
    onOpenSponsorContracts: () -> Unit = {},
    onUpgradeBigBikePart: (String, BigBikePartType) -> Unit = { _, _ -> },
    onToggleBlackMarketItem: (String, String) -> Unit = { _, _ -> },
    onOpenBlackMarket: () -> Unit = {},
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

    var activeTab by remember { mutableIntStateOf(0) } // 0=Upgrade, 1=Tuning, 2=Swap, 3=Dyno, 4=BBM, 5=Kustom

    val bike = uiState.browsingBike
    val donorBike = uiState.progress.swappedEngineBikeOf(bike.id)
    val engBike = donorBike ?: bike
    val condition = uiState.progress.conditionOf(bike.id)
    val fuel = uiState.progress.equippedFuelOf(bike.id)
    val color = uiState.colorOf(bike)
    val upgrades = uiState.upgradesOf(bike.id)
    val tuning = uiState.tuningOf(bike.id)
    val custom = uiState.customOf(bike.id)
    val stats = uiState.effectiveStatsOf(bike)
    val parts = BikeCatalog.partsFor(bike)
    val hasWetTire = uiState.progress.hasWetTire(bike.id)
    val equippedTire = uiState.progress.equippedTireOf(bike.id)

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
            .background(Brush.verticalGradient(listOf(Color(0xFF070A12), Color(0xFF0F1627), Color(0xFF0A0D16))))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth().height(42.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("workshop_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = Color.White)
                    }
                    Icon(Icons.Default.Build, contentDescription = null, tint = NitroCyan, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "${stringResource(R.string.title_workshop)} • ${bike.shortName}",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    CoinBadge(coins = uiState.progress.coins)
                    Spacer(Modifier.width(4.dp))
                    IconButton(onClick = onToggleMute, modifier = Modifier.testTag("workshop_mute_button")) {
                        Icon(
                            imageVector = if (uiState.progress.muted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = stringResource(R.string.cd_mute_toggle),
                            tint = if (uiState.progress.muted) TextSecondary else SodiumAmber,
                        )
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // LEFT: Live Bike Preview (shows live Upgrade + Custom changes!) + Stats + Heat Risk
                Surface(
                    color = NightSurface,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(0.88f).fillMaxHeight().border(1.dp, NightBorder, RoundedCornerShape(16.dp)),
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(10.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                            ShowroomBikeCanvas(
                                bike = bike,
                                colorOption = color,
                                idlePhase = idlePhase,
                                visualUpgrades = upgrades.visualUpgradesFor(
                                    bike, custom, teamNameSticker = "",
                                    sponsorStickerText = uiState.progress.activeSponsorSticker(),
                                    frameMod = uiState.progress.frameModOf(bike.id),
                                    restorationStage = uiState.progress.restorationStageOf(bike.id),
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(114.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF0A0F1D)),
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${upgrades.displaySpecLabel(engBike)} • ${stats.effectiveCc}cc",
                                    color = SodiumAmber,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = stats.heatRiskLabel,
                                    color = when (stats.heatRiskLabel) {
                                        "RAWAN JEBOL!", "Panas!" -> RedlineCrimson
                                        "Waspada" -> SodiumAmber
                                        else -> TachGreen
                                    },
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black,
                                )
                            }
                            Text(
                                text = "Piston ${"%.1f".format(stats.effectiveBoreMm)}mm • ${formatCoins(stats.rpmLimit)} RPM",
                                color = TextSecondary,
                                fontSize = 9.5.sp,
                                fontFamily = FontFamily.Monospace,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = condition.label.uppercase(),
                                    color = Color(condition.colorHex),
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Black,
                                )
                                Text("•", color = TextSecondary, fontSize = 8.5.sp)
                                Text(fuel.shortLabel, color = NitroCyan, fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
                                if (donorBike != null) {
                                    Text("• Swap ${donorBike.swapCode}", color = CoinGold, fontSize = 8.5.sp, fontWeight = FontWeight.Black)
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            StatBarRow("Top Speed", "${stats.topSpeedKmh.toInt()} km/j", ((stats.topSpeedKmh - 80f) / 145f).coerceIn(0.08f, 1f), NitroCyan)
                            Spacer(Modifier.height(3.dp))
                            StatBarRow("Akselerasi", "${(stats.accelRating * 32).toInt()}", (stats.accelRating / 3.2f).coerceIn(0.08f, 1f), TachGreen)
                            Spacer(Modifier.height(3.dp))
                            StatBarRow("Tenaga", "${"%.1f".format(stats.powerHp)} HP", (stats.powerHp / 46f).coerceIn(0.08f, 1f), SodiumAmber)
                        }

                        Spacer(Modifier.height(6.dp))
                        Button(
                            onClick = onStartRace,
                            modifier = Modifier.fillMaxWidth().height(44.dp).testTag("workshop_race_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = SodiumAmber, contentColor = Color(0xFF1A1000)),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(text = stringResource(R.string.btn_race), fontWeight = FontWeight.Black, fontSize = 13.sp)
                        }
                    }
                }

                // RIGHT: Quick Workshop extras + 6-Tab Panel (Upgrade | Tuning | Swap | Dyno | BBM | Kustom)
                Column(modifier = Modifier.weight(1.42f).fillMaxHeight()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(bottom = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        val extras = listOf(
                            Triple("BENGKELKU", CoinGold, onOpenOwnedWorkshop),
                            Triple("RANGKA", SodiumAmber, onOpenFrameMod),
                            Triple("ECU MAP", NitroCyan, onOpenEcuMap),
                            Triple("PASAR PART", TachGreen, onOpenPartsMarket),
                            Triple("RESTORASI", Color(0xFFFB923C), onOpenRestoration),
                            Triple("KONTRAK", Color(0xFFA78BFA), onOpenSponsorContracts),
                        )
                        extras.forEach { (label, accent, action) ->
                            Surface(
                                color = accent.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .clickable { action() }
                                    .height(32.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 9.dp)) {
                                    Text(label, color = accent, fontWeight = FontWeight.Black, fontSize = 8.5.sp, maxLines = 1)
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().height(34.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        val tabs = listOf("UPGRADE", "TUNING", "SWAP", "DYNO", "BBM", "KUSTOM")
                        tabs.forEachIndexed { idx, label ->
                            val active = activeTab == idx
                            Surface(
                                color = if (active) NitroCyan else NightSurface,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .border(1.dp, if (active) NitroCyan else NightBorder, RoundedCornerShape(8.dp))
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { activeTab = idx }
                                    .testTag("workshop_tab_$idx"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = label,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 9.sp,
                                        maxLines = 1,
                                        color = if (active) Color(0xFF001C26) else Color.White,
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    when (activeTab) {
                        0 -> UpgradeTabContent(
                            bike = engBike,
                            chassisBike = bike,
                            upgrades = upgrades,
                            stats = stats,
                            parts = parts,
                            coins = uiState.progress.coins,
                            hasWetTire = hasWetTire,
                            equippedTire = equippedTire,
                            unlockedRarePartIds = uiState.progress.unlockedRarePartIds,
                            equippedRarePartIds = uiState.progress.equippedRarePartsByBike[bike.id].orEmpty(),
                            bigBikePartLevels = uiState.progress.bigBikePartsOf(bike.id),
                            ownedBlackMarketIds = uiState.progress.blackMarket.ownedItemIds,
                            equippedBlackMarketIds = uiState.progress.blackMarket.equippedItemsByBike[bike.id].orEmpty(),
                            onUpgradeEngineSpec = { onUpgradeEngineSpec(bike.id) },
                            onUpgradePart = { onUpgradePart(bike.id, it) },
                            onSelectTire = { onSelectTireCompound(bike.id, it) },
                            onToggleRarePart = { onToggleRarePart(bike.id, it) },
                            onUpgradeBigBikePart = { onUpgradeBigBikePart(bike.id, it) },
                            onToggleBlackMarketItem = { onToggleBlackMarketItem(bike.id, it) },
                            onOpenBlackMarket = onOpenBlackMarket,
                            modifier = Modifier.weight(1f),
                        )

                        1 -> TuningTabContent(
                            bike = engBike,
                            upgrades = upgrades,
                            fuel = fuel,
                            stats = stats,
                            tuning = tuning,
                            unlockedRpmLimit = stats.unlockedRpmLimit,
                            onChange = { onUpdateTuning(bike.id, it) },
                            onReset = { onResetTuning(bike.id) },
                            modifier = Modifier.weight(1f),
                        )

                        2 -> Box(modifier = Modifier.weight(1f)) {
                            SwapEngineTabContent(
                                uiState = uiState,
                                bike = bike,
                                onSwapEngine = onSwapEngine,
                                onRestoreStock = onRestoreStockEngine,
                            )
                        }

                        3 -> Box(modifier = Modifier.weight(1f)) {
                            DynoTabContent(
                                uiState = uiState,
                                bike = bike,
                                idlePhase = idlePhase,
                            )
                        }

                        4 -> Box(modifier = Modifier.weight(1f)) {
                            FuelTabContent(
                                uiState = uiState,
                                bike = bike,
                                onSelectFuel = onSelectFuel,
                                onBuyFuelPack = onBuyFuelPack,
                                onRepairCondition = onRepairCondition,
                                onOilService = onOilService,
                                onTrainPermJockey = onTrainPermJockey,
                                onFirePermJockey = onFirePermJockey,
                            )
                        }

                        else -> CustomTabContent(
                            uiState = uiState,
                            bikeId = bike.id,
                            custom = custom,
                            ownedExhaustBrands = uiState.progress.ownedExhaustBrands,
                            onChange = { onUpdateCustom(bike.id, it) },
                            onApplyCustomPaint = { onApplyCustomPaint(bike.id, it) },
                            onApplyCustomRimColor = { onApplyCustomRimColor(bike.id, it) },
                            onApplyRimStyle = { onApplyRimStyle(bike.id, it) },
                            onApplyTireWidthStyle = { onApplyTireWidthStyle(bike.id, it) },
                            onSelectExhaustBrand = { onSelectExhaustBrand(bike.id, it) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = uiState.noticeMessage != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp),
        ) {
            uiState.noticeMessage?.let { msg ->
                Surface(
                    color = Color(0xEE1A2235),
                    shape = RoundedCornerShape(99.dp),
                    modifier = Modifier.border(1.dp, TachGreen.copy(alpha = 0.7f), RoundedCornerShape(99.dp)),
                ) {
                    Text(msg, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp))
                }
            }
        }
    }
}

@Composable
private fun UpgradeTabContent(
    bike: com.example.data.BikeDefinition,
    chassisBike: com.example.data.BikeDefinition,
    upgrades: com.example.data.BikeUpgradeState,
    stats: com.example.data.ComputedBikeStats,
    parts: List<UpgradePart>,
    coins: Int,
    hasWetTire: Boolean,
    equippedTire: TireCompound,
    unlockedRarePartIds: Set<String>,
    equippedRarePartIds: Set<String>,
    bigBikePartLevels: Map<String, Int>,
    ownedBlackMarketIds: Set<String>,
    equippedBlackMarketIds: Set<String>,
    onUpgradeEngineSpec: () -> Unit,
    onUpgradePart: (UpgradePart) -> Unit,
    onSelectTire: (TireCompound) -> Unit,
    onToggleRarePart: (String) -> Unit,
    onUpgradeBigBikePart: (BigBikePartType) -> Unit,
    onToggleBlackMarketItem: (String) -> Unit,
    onOpenBlackMarket: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        // Tire Compound Selector (Ban Kering / Ban Basah for rain!)
        item(key = "tire_compound") {
            Surface(
                color = NightSurface,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, NitroCyan.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("JENIS BAN (CUACA)", fontSize = 10.sp, fontWeight = FontWeight.Black, color = NitroCyan)
                        Text(
                            text = if (equippedTire == TireCompound.WET) "Ban Basah: grip mantap pas hujan!" else "Ban Kering: top speed optimal.",
                            fontSize = 10.sp,
                            color = TextSecondary,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TireCompound.entries.forEach { comp ->
                            val selected = equippedTire == comp
                            val needBuy = comp == TireCompound.WET && !hasWetTire
                            Surface(
                                color = if (selected) NitroCyan else NightBg,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .border(1.dp, if (selected) NitroCyan else NightBorder, RoundedCornerShape(8.dp))
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onSelectTire(comp) },
                            ) {
                                Text(
                                    text = if (needBuy) "Basah (${comp.cost})" else comp.label.replace("Ban ", ""),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                    color = if (selected) Color(0xFF001C26) else Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Engine Spec Progression Card
        item(key = "engine_spec") {
            val currTier = upgrades.engineSpecTier
            val isMax = currTier >= 5
            val nextSpec = if (!isMax) EngineSpec.fromTier(currTier + 1) else null
            val canAfford = nextSpec != null && coins >= nextSpec.upgradeCost

            Surface(
                color = Color(0xFF1A2033),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, SodiumAmber.copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("SPEK MESIN (BORE UP)", fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold, color = SodiumAmber)
                            Text(upgrades.engineSpec.displayName, fontSize = 15.sp, fontWeight = FontWeight.Black, color = Color.White)
                            if (nextSpec != null) {
                                val nextCc = upgrades.copy(engineSpecTier = nextSpec.tier).effectiveCc(bike)
                                Text("→ ${nextSpec.displayName} (${nextCc}cc) • Awas suhu naik!", fontSize = 10.sp, color = TachGreen)
                            } else {
                                Text("Mentok spek paling gahar (${stats.effectiveCc}cc)!", fontSize = 10.sp, color = TachGreen)
                            }
                        }
                        if (isMax) MaxBadge() else if (nextSpec != null) {
                            Button(
                                onClick = onUpgradeEngineSpec,
                                modifier = Modifier.height(44.dp).testTag("upgrade_engine_spec_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (canAfford) SodiumAmber else NightSurfaceElevated,
                                    contentColor = if (canAfford) Color(0xFF1A1000) else TextSecondary,
                                ),
                                shape = RoundedCornerShape(9.dp),
                            ) {
                                Icon(Icons.Default.MonetizationOn, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(3.dp))
                                Text(formatCoins(nextSpec.upgradeCost), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black, fontSize = 12.sp)
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        EngineSpec.entries.forEach { spec ->
                            Box(
                                modifier = Modifier.weight(1f).height(5.dp).clip(RoundedCornerShape(99.dp))
                                    .background(if (spec.tier <= currTier) SodiumAmber else NightBg)
                            )
                        }
                    }
                }
            }
        }

        // Individual Upgrade Parts + New Anti-Overheat Support Parts
        items(parts, key = { it.key }) { part ->
            val lvl = upgrades.levelOf(part)
            val isMax = lvl >= 5
            val cost = part.costForNextLevel(lvl)
            val canAfford = coins >= cost
            val tag = when {
                part.isSupportPart -> "ANTI JEBOL"
                part.maticOnly -> "MATIC"
                part.manualOnly -> "MANUAL"
                else -> null
            }

            Surface(
                color = NightSurface,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, if (part.isSupportPart) Color(0x4438BDF8) else NightBorder, RoundedCornerShape(12.dp)),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(part.titleFor(bike), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                            Spacer(Modifier.width(5.dp))
                            Text("Lv.$lvl/5", fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = NitroCyan)
                            if (tag != null) {
                                Spacer(Modifier.width(5.dp))
                                Surface(color = if (part.isSupportPart) Color(0x3338BDF8) else Color(0x33FFB020), shape = RoundedCornerShape(4.dp)) {
                                    Text(tag, fontSize = 8.sp, fontWeight = FontWeight.Black, color = if (part.isSupportPart) Color(0xFF7DD3FC) else SodiumAmber, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
                                }
                            }
                        }
                        val detail = if (part == UpgradePart.KARBU_ECU) {
                            val lim = upgrades.rpmLimit()
                            if (isMax) "Limit RPM: MAX ${formatCoins(lim)} RPM" else "Limit RPM: ${formatCoins(lim)} → ${formatCoins(lim + 1000)} RPM"
                        } else part.description
                        Text(detail, fontSize = 10.sp, color = if (part == UpgradePart.KARBU_ECU) SodiumAmber else TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.fillMaxWidth(0.7f)) {
                            for (pip in 1..5) {
                                Box(modifier = Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(99.dp)).background(if (pip <= lvl) TachGreen else NightBg))
                            }
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    if (isMax) MaxBadge() else {
                        Button(
                            onClick = { onUpgradePart(part) },
                            modifier = Modifier.height(44.dp).testTag("upgrade_part_${part.key}"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (canAfford) TachGreen else NightSurfaceElevated,
                                contentColor = if (canAfford) Color(0xFF002111) else TextSecondary,
                            ),
                            shape = RoundedCornerShape(9.dp),
                        ) {
                            Icon(Icons.Default.MonetizationOn, contentDescription = null, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(3.dp))
                            Text(formatCoins(cost), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black, fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        // Rare Parts section (reward-only drops with gold LANGKA badge!)
        item(key = "rare_parts_header") {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("PART LANGKA (HADIAH)", fontSize = 10.sp, fontWeight = FontWeight.Black, color = CoinGold)
                Text("${unlockedRarePartIds.size}/${RarePartCatalog.all.size} Terbuka", fontSize = 9.sp, color = TextSecondary)
            }
        }
        items(RarePartCatalog.all, key = { it.id }) { rp ->
            val unlocked = rp.id in unlockedRarePartIds
            val equipped = rp.id in equippedRarePartIds
            Surface(
                color = if (equipped) Color(0xFF28200A) else NightSurface,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        if (equipped) CoinGold else if (unlocked) CoinGold.copy(alpha = 0.45f) else NightBorder,
                        RoundedCornerShape(12.dp),
                    ),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(rp.name, fontSize = 12.sp, fontWeight = FontWeight.Black, color = if (unlocked) Color.White else TextSecondary)
                            Surface(color = CoinGold.copy(alpha = 0.2f), shape = RoundedCornerShape(4.dp)) {
                                Text("LANGKA", fontSize = 7.5.sp, fontWeight = FontWeight.Black, color = CoinGold, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
                            }
                        }
                        Text(
                            text = "${rp.slot.label} • +${rp.speedBonusKmh.toInt()} km/j • +${"%.1f".format(rp.powerBonusHp)} HP" +
                                if (unlocked) "" else " • ${rp.sourceHint}",
                            fontSize = 9.sp,
                            color = TextSecondary,
                        )
                    }
                    if (unlocked) {
                        Button(
                            onClick = { onToggleRarePart(rp.id) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (equipped) TachGreen else CoinGold,
                                contentColor = Color(0xFF1A1000),
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            modifier = Modifier.height(34.dp).testTag("rare_part_${rp.id}"),
                        ) {
                            Text(if (equipped) "TERPASANG" else "PASANG", fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                        }
                    } else {
                        Text("TERKUNCI", fontSize = 9.sp, fontWeight = FontWeight.Black, color = TextSecondary)
                    }
                }
            }
        }

        if (chassisBike.isBigBike) {
            item(key = "big_bike_parts_panel") {
                Spacer(Modifier.height(4.dp))
                BigBikePartsPanel(
                    bikeId = chassisBike.id,
                    partLevels = bigBikePartLevels,
                    coins = coins,
                    onUpgradePart = { _, part -> onUpgradeBigBikePart(part) },
                )
            }
        }

        item(key = "black_market_equip_panel") {
            Spacer(Modifier.height(4.dp))
            BlackMarketEquipPanel(
                bikeId = chassisBike.id,
                ownedItemIds = ownedBlackMarketIds,
                equippedItemIds = equippedBlackMarketIds,
                onToggleEquip = { _, itemId -> onToggleBlackMarketItem(itemId) },
                onOpenBlackMarket = onOpenBlackMarket,
            )
        }
    }
}

@Composable
private fun TuningTabContent(
    bike: com.example.data.BikeDefinition,
    upgrades: com.example.data.BikeUpgradeState,
    fuel: FuelType,
    stats: com.example.data.ComputedBikeStats,
    tuning: BikeTuning,
    unlockedRpmLimit: Int,
    onChange: (BikeTuning) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val carbEval = CarbFuelCalculator.evaluate(
        setting = tuning.carbAfrSetting,
        engineSpecTier = upgrades.engineSpecTier,
        effectiveCc = stats.effectiveCc,
        fuel = fuel,
    )
    val ratio = tuning.rearSprocket.toFloat() / tuning.frontSprocket.coerceAtLeast(1).toFloat()
    val ratioDelta = ratio - (39f / 15f)
    val estTopSpeed = (stats.topSpeedKmh - ratioDelta * 18f).coerceAtLeast(70f)
    val est201m = (9.6f - ((stats.accelRating - 1f) * 1.15f) - ratioDelta * 0.48f).coerceIn(5.2f, 14.5f)
    val distHint = when {
        ratio >= 2.85f -> "Cocok buat 201m (start galak banget!)"
        ratio >= 2.40f -> "Cocok buat 201m - 402m (seimbang)"
        else -> "Cocok buat 800m - 1000m (top speed panjang)"
    }

    Surface(
        color = NightSurface,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.fillMaxWidth().border(1.dp, NightBorder, RoundedCornerShape(14.dp)),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("SETTINGAN / TUNING", fontSize = 12.sp, fontWeight = FontWeight.Black, color = SodiumAmber)
                OutlinedButton(onClick = onReset, modifier = Modifier.height(34.dp).testTag("tuning_reset_button"), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp), tint = NitroCyan)
                    Spacer(Modifier.width(3.dp))
                    Text("Reset Standar", fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }

            // EASY 1-SLIDER CARB / INJECTION AFR WITH SPARK PLUG COLOR VISUAL!
            val plugCol = Color(carbEval.status.plugColorHex)
            Surface(
                color = NightBg,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, plugCol.copy(alpha = 0.65f), RoundedCornerShape(12.dp)),
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "SETTING ${if (bike.isInjection) "INJEKSI / AFR" else "KARBU / SPUYER"}",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Black,
                                color = SodiumAmber,
                            )
                            Text(
                                text = "Status Busi: ${carbEval.status.label} (${carbEval.status.desc})",
                                fontSize = 9.sp,
                                color = when (carbEval.status) {
                                    SparkPlugStatus.PAS -> TachGreen
                                    SparkPlugStatus.KERING -> SodiumAmber
                                    SparkPlugStatus.BASAH -> RedlineCrimson
                                },
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        // Spark plug tip visual
                        Box(
                            modifier = Modifier
                                .size(width = 36.dp, height = 46.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF1E293B))
                                .border(1.dp, Color(0xFF475569), RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val cx = size.width * 0.5f
                                // Ceramic insulator
                                drawRoundRect(Color(0xFFE2E8F0), Offset(cx - 6f, 6f), Size(12f, 16f), CornerRadius(3f, 3f))
                                // Metal hex nut
                                drawRect(Color(0xFF64748B), Offset(cx - 10f, 20f), Size(20f, 8f))
                                // Threaded body
                                drawRect(Color(0xFF94A3B8), Offset(cx - 7f, 28f), Size(14f, 6f))
                                // Live colored tip based on Kering/Pas/Basah!
                                drawCircle(plugCol, radius = 6.5f, center = Offset(cx, 37f))
                                drawCircle(Color(0x66000000), radius = 6.5f, center = Offset(cx, 37f), style = androidx.compose.ui.graphics.drawscope.Stroke(1.2f))
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("KERING", fontSize = 8.5.sp, fontWeight = FontWeight.Black, color = Color.White)
                        Text("PAS (~${carbEval.optimalValue})", fontSize = 8.5.sp, fontWeight = FontWeight.Black, color = TachGreen)
                        Text("BASAH", fontSize = 8.5.sp, fontWeight = FontWeight.Black, color = Color(0xFF94A3B8))
                    }
                    Slider(
                        value = tuning.carbAfrSetting.toFloat(),
                        onValueChange = { onChange(tuning.copy(carbAfrSetting = it.roundToInt().coerceIn(0, 100))) },
                        valueRange = 0f..100f,
                        colors = SliderDefaults.colors(
                            thumbColor = plugCol,
                            activeTrackColor = NitroCyan,
                            inactiveTrackColor = Color(0xFF1E293B),
                        ),
                        modifier = Modifier.height(26.dp).testTag("carb_afr_slider"),
                    )
                    Text(
                        text = "\"${carbEval.mechanicComment}\"",
                        fontSize = 9.5.sp,
                        color = Color.White.copy(alpha = 0.9f),
                    )
                }
            }

            if (!bike.transmission.isManual) {
                TuningSliderRow(
                    title = "Berat Roller",
                    valueText = "${tuning.rollerWeightG.roundToInt()}g",
                    hint = "Ringan = akselerasi galak • Berat = top speed tinggi",
                    value = tuning.rollerWeightG,
                    range = 7f..15f,
                    onValueChange = { onChange(tuning.copy(rollerWeightG = it.roundToInt().toFloat())) },
                )
                TuningSliderRow(
                    title = "Per CVT",
                    valueText = "${tuning.cvtSpringRpm} RPM",
                    hint = "Keras = tarikan bawah responsif",
                    value = tuning.cvtSpringRpm.toFloat(),
                    range = 1000f..2000f,
                    onValueChange = { onChange(tuning.copy(cvtSpringRpm = ((it / 100f).roundToInt() * 100).coerceIn(1000, 2000))) },
                )
            }

            // ALL BIKES can now tune Front & Rear Sprockets (final gear ratio)!
            Surface(
                color = NightBg,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, NitroCyan.copy(alpha = 0.35f), RoundedCornerShape(10.dp)),
            ) {
                Column(modifier = Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("GIR DEPAN & BELAKANG", fontSize = 10.sp, fontWeight = FontWeight.Black, color = NitroCyan)
                        Text("Rasio ${"%.2f".format(ratio)}", fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black, color = CoinGold)
                    }
                    TuningSliderRow(
                        title = "Gir Depan",
                        valueText = "${tuning.frontSprocket}T",
                        hint = "Kecil = start galak • Besar = napas panjang",
                        value = tuning.frontSprocket.toFloat(),
                        range = 13f..17f,
                        onValueChange = { onChange(tuning.copy(frontSprocket = it.roundToInt())) },
                    )
                    TuningSliderRow(
                        title = "Gir Belakang",
                        valueText = "${tuning.rearSprocket}T",
                        hint = "Besar = akselerasi galak • Kecil = top speed naik",
                        value = tuning.rearSprocket.toFloat(),
                        range = 34f..46f,
                        onValueChange = { onChange(tuning.copy(rearSprocket = it.roundToInt())) },
                    )
                    Text(
                        text = "Est. Top ${estTopSpeed.toInt()} km/j • 201m ~${"%.2f".format(est201m)}s • $distHint",
                        fontSize = 9.sp,
                        color = TachGreen,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            TuningSliderRow(
                title = "Tekanan Ban",
                valueText = "${tuning.tirePsi} PSI",
                hint = "Rendah = grip start kuat • Tinggi = laju ringan",
                value = tuning.tirePsi.toFloat(),
                range = 22f..36f,
                onValueChange = { onChange(tuning.copy(tirePsi = it.roundToInt())) },
            )

            if (unlockedRpmLimit > 9000) {
                TuningSliderRow(
                    title = "Limit RPM (${if (bike.isInjection) "ECU" else "CDI"})",
                    valueText = "${formatCoins(tuning.targetRpmLimit.coerceIn(9000, unlockedRpmLimit))} RPM",
                    hint = "Atur batas teriakan mesin (maks ${formatCoins(unlockedRpmLimit)} RPM)",
                    value = tuning.targetRpmLimit.coerceIn(9000, unlockedRpmLimit).toFloat(),
                    range = 9000f..unlockedRpmLimit.toFloat(),
                    onValueChange = { onChange(tuning.copy(targetRpmLimit = ((it / 500f).roundToInt() * 500).coerceIn(9000, unlockedRpmLimit))) },
                )
            } else {
                Text("Upgrade ECU / CDI minimal Lv.2 untuk mengatur Limit RPM.", fontSize = 10.sp, color = TextSecondary)
            }
        }
    }
}

@Composable
private fun TuningSliderRow(
    title: String,
    valueText: String,
    hint: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(title, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Text(valueText, fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black, color = NitroCyan)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = SodiumAmber, activeTrackColor = NitroCyan, inactiveTrackColor = NightBg),
            modifier = Modifier.height(26.dp),
        )
        Text(hint, fontSize = 9.sp, color = TextSecondary)
    }
}

@Composable
private fun CustomTabContent(
    uiState: MainUiState,
    bikeId: String,
    custom: BikeCustomization,
    ownedExhaustBrands: Set<String>,
    onChange: (BikeCustomization) -> Unit,
    onApplyCustomPaint: (Long?) -> Unit,
    onApplyCustomRimColor: (Long?) -> Unit,
    onApplyRimStyle: (RimOverride) -> Unit,
    onApplyTireWidthStyle: (TireWidthStyle) -> Unit,
    onSelectExhaustBrand: (ExhaustBrand) -> Unit,
    modifier: Modifier = Modifier,
) {
    val paintCost = uiState.discountedCost(PaintAndRimCatalog.PAINT_COST)
    val rimColCost = uiState.discountedCost(PaintAndRimCatalog.RIM_COLOR_COST)
    val rimStyleCost = uiState.discountedCost(PaintAndRimCatalog.RIM_STYLE_COST)

    Surface(
        color = NightSurface,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.fillMaxWidth().border(1.dp, NightBorder, RoundedCornerShape(14.dp)),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Custom Body Paint Swatch Picker
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Cat Bodi Bebas (${formatCoins(paintCost)} Koin)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    if (custom.customPaintHex != null) {
                        Text(
                            "Reset Bawaan",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = NitroCyan,
                            modifier = Modifier.clickable { onApplyCustomPaint(null) },
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    PaintAndRimCatalog.bodyColors.forEach { preset ->
                        val selected = custom.customPaintHex == preset.hex
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(preset.color)
                                .border(if (selected) 2.5.dp else 1.dp, if (selected) CoinGold else Color.White.copy(alpha = 0.3f), CircleShape)
                                .clickable { onApplyCustomPaint(preset.hex) }
                                .testTag("custom_paint_${preset.key}"),
                        )
                    }
                }
            }

            // Custom Rim Color Swatch Picker
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Warna Velg (${formatCoins(rimColCost)} Koin)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    if (custom.customRimColorHex != null) {
                        Text(
                            "Reset Bawaan",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = NitroCyan,
                            modifier = Modifier.clickable { onApplyCustomRimColor(null) },
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    PaintAndRimCatalog.rimColors.forEach { preset ->
                        val selected = custom.customRimColorHex == preset.hex
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(preset.color)
                                .border(if (selected) 2.5.dp else 1.dp, if (selected) CoinGold else Color.White.copy(alpha = 0.3f), CircleShape)
                                .clickable { onApplyCustomRimColor(preset.hex) }
                                .testTag("custom_rim_${preset.key}"),
                        )
                    }
                }
            }

            // Paid Rim Style & Ban Cacing
            CustomChipRow("Model Velg (${formatCoins(rimStyleCost)} Koin)", RimOverride.entries, custom.rimOverride, { it.label }) {
                onApplyRimStyle(it)
            }
            CustomChipRow("Ukuran Ban / Ban Cacing", TireWidthStyle.entries, custom.tireWidthStyle, {
                if (it == TireWidthStyle.NORMAL) it.label else "${it.label} (${formatCoins(it.cost)})"
            }) {
                onApplyTireWidthStyle(it)
            }

            // Branded Aftermarket Exhaust Shop
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("KNALPOT BRAND (Suara & Tenaga Berbeda)", fontSize = 11.sp, fontWeight = FontWeight.Black, color = SodiumAmber)
                ExhaustBrand.entries.forEach { brand ->
                    val owned = brand == ExhaustBrand.STANDAR || brand.key in ownedExhaustBrands
                    val equipped = custom.exhaustBrand == brand
                    val discCost = uiState.discountedCost(brand.cost)
                    Surface(
                        color = if (equipped) Color(0xFF1A293A) else NightBg,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                if (equipped) NitroCyan else if (brand.isRare) CoinGold.copy(alpha = 0.7f) else NightBorder,
                                RoundedCornerShape(10.dp),
                            ),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text(brand.displayName, fontSize = 11.5.sp, fontWeight = FontWeight.Black, color = Color.White)
                                    Surface(color = Color(brand.tipTintHex).copy(alpha = 0.2f), shape = RoundedCornerShape(4.dp)) {
                                        Text(brand.soundTag, fontSize = 7.5.sp, fontWeight = FontWeight.Black, color = Color(brand.tipTintHex), modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
                                    }
                                    if (brand.isRare) {
                                        Surface(color = CoinGold.copy(alpha = 0.22f), shape = RoundedCornerShape(4.dp)) {
                                            Text("LANGKA", fontSize = 7.5.sp, fontWeight = FontWeight.Black, color = CoinGold, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
                                        }
                                    }
                                }
                                Text("${brand.charLabel} • Top +${brand.topSpeedBonusKmh} km/j", fontSize = 9.sp, color = TextSecondary)
                            }
                            Button(
                                onClick = { onSelectExhaustBrand(brand) },
                                enabled = !equipped && (owned || (!brand.isRare && uiState.progress.coins >= discCost)),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = when {
                                        equipped -> TachGreen
                                        owned -> NitroCyan
                                        else -> CoinGold
                                    },
                                    contentColor = Color(0xFF0A0F1A),
                                ),
                                contentPadding = PaddingValues(horizontal = 9.dp, vertical = 2.dp),
                                modifier = Modifier.height(30.dp).testTag("exhaust_brand_${brand.key}"),
                            ) {
                                Text(
                                    text = when {
                                        equipped -> "DIPAKAI"
                                        owned -> "PASANG"
                                        brand.isRare -> "HADIAH"
                                        else -> formatCoins(discCost)
                                    },
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black,
                                )
                            }
                        }
                    }
                }
            }

            CustomChipRow("Stiker / Striping", DecalStyle.entries, custom.decal, { it.label }) {
                onChange(custom.copy(decal = it))
            }
            CustomChipRow("Warna Jok", SeatColorOption.entries, custom.seatColor, { it.label }) {
                onChange(custom.copy(seatColor = it))
            }
            CustomChipRow("Model Knalpot (Visual)", ExhaustModelOverride.entries, custom.exhaustOverride, { it.label }) {
                onChange(custom.copy(exhaustOverride = it))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Spion", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(true to "Pasang", false to "Copot").forEach { (show, label) ->
                        val active = custom.showMirrors == show
                        Surface(
                            color = if (active) SodiumAmber else NightBg,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .border(1.dp, if (active) SodiumAmber else NightBorder, RoundedCornerShape(8.dp))
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onChange(custom.copy(showMirrors = show)) },
                        ) {
                            Text(label, fontSize = 10.sp, fontWeight = FontWeight.Black, color = if (active) Color(0xFF1A1000) else Color.White, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun <T> CustomChipRow(
    title: String,
    options: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            options.forEach { opt ->
                val active = opt == selected
                Surface(
                    color = if (active) NitroCyan else NightBg,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(32.dp)
                        .border(1.dp, if (active) NitroCyan else NightBorder, RoundedCornerShape(8.dp))
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onSelect(opt) },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(labelOf(opt), fontSize = 9.5.sp, fontWeight = FontWeight.Black, color = if (active) Color(0xFF001C26) else Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun MaxBadge() {
    Surface(
        color = Color(0x2200E676),
        shape = RoundedCornerShape(9.dp),
        modifier = Modifier.height(38.dp).border(1.dp, TachGreen.copy(alpha = 0.6f), RoundedCornerShape(9.dp)),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 10.dp)) {
            Icon(Icons.Default.Check, contentDescription = null, tint = TachGreen, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(3.dp))
            Text("MAX", color = TachGreen, fontWeight = FontWeight.Black, fontSize = 11.sp)
        }
    }
}
