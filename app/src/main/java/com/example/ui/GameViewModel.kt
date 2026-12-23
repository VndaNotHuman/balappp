package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.data.ActivePermanentJockey
import com.example.data.BikeCatalog
import com.example.data.BikeColorOption
import com.example.data.BikeCondition
import com.example.data.BikeCustomization
import com.example.data.BikeDefinition
import com.example.data.BikeTuning
import com.example.data.BikeUpgradeState
import com.example.data.CareerCatalog
import com.example.data.CareerStage
import com.example.data.ComputedBikeStats
import com.example.data.DailyMissionCatalog
import com.example.data.EngineSpec
import com.example.data.ExhaustBrand
import com.example.data.FuelType
import com.example.data.GameStorage
import com.example.data.GhostFrame
import com.example.data.JockeyCatalog
import com.example.data.JockeyControlMode
import com.example.data.MechanicCatalog
import com.example.data.OilServiceHelper
import com.example.data.PaintAndRimCatalog
import com.example.data.PermanentJockeyCatalog
import com.example.data.RaceDistance
import com.example.data.RaceMode
import com.example.data.RarePartCatalog
import com.example.data.RentalJockeyCatalog
import com.example.data.RimOverride
import com.example.data.RivalCatalog
import com.example.data.SavedProgress
import com.example.data.SponsorCatalog
import com.example.data.StoryRivalCatalog
import com.example.data.StoryRivalDef
import com.example.data.Team2v2Format
import com.example.data.TeamMatchState
import com.example.data.TireCompound
import com.example.data.TireWidthStyle
import com.example.data.TournamentHelper
import com.example.data.TrackVenue
import com.example.data.UpgradePart
import com.example.data.UsedBikeListing
import com.example.data.UsedMarketGenerator
import com.example.data.WeatherSelection
import com.example.data.*
import com.example.game.RaceEngine
import com.example.game.RaceResult
import com.example.game.RaceSnapshot
import com.example.game.SoundEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.roundToInt
import kotlin.random.Random

enum class AppScreen {
    MAIN_MENU,
    PLAY,
    GARAGE,
    WORKSHOP,
    DEALER,
    CAREER,
    TOURNAMENT,
    MARKET,
    TEAM,
    PHOTO,
    RACE,
    CITY_ROAM,
    OWNED_WORKSHOP,
    LEAGUE,
    STORY,
    WEEKEND_EVENT,
    BASECAMP,
    TOURING,
    PARTS_MARKET,
    SPONSOR,
    FRAME_MOD,
    ECU_MAP,
    RESTORATION,
}

data class MainUiState(
    val screen: AppScreen = AppScreen.MAIN_MENU,
    val progress: SavedProgress = SavedProgress(),
    val browsingBikeIndex: Int = 0,
    val noticeMessage: String? = null,
) {
    val browsingBike: BikeDefinition
        get() = BikeCatalog.allBikes.getOrElse(browsingBikeIndex) { BikeCatalog.allBikes.first() }

    val selectedBike: BikeDefinition
        get() = BikeCatalog.byId(progress.selectedBikeId)

    val selectedDistance: RaceDistance
        get() = progress.selectedDistance

    fun isOwned(bikeId: String): Boolean = bikeId in progress.ownedBikeIds

    fun upgradesOf(bikeId: String): BikeUpgradeState =
        progress.upgradesByBike[bikeId] ?: BikeUpgradeState()

    fun tuningOf(bikeId: String): BikeTuning = progress.tuningOf(bikeId)

    fun customOf(bikeId: String): BikeCustomization = progress.customOf(bikeId)

    fun colorOf(bike: BikeDefinition): BikeColorOption {
        val idx = (progress.selectedColorByBike[bike.id] ?: bike.defaultColorIndex)
            .coerceIn(0, bike.palette.lastIndex)
        return bike.palette[idx]
    }

    fun colorIndexOf(bike: BikeDefinition): Int =
        (progress.selectedColorByBike[bike.id] ?: bike.defaultColorIndex)
            .coerceIn(0, bike.palette.lastIndex)

    fun discountedCost(rawCost: Int): Int {
        val disc = progress.activeMechanic.discountFraction.coerceIn(0f, 0.45f)
        return (rawCost * (1f - disc)).roundToInt().coerceAtLeast(0)
    }

    fun effectiveStatsOf(bike: BikeDefinition): ComputedBikeStats {
        val custom = customOf(bike.id)
        val rareIds = progress.equippedRarePartsByBike[bike.id].orEmpty()
        val rareDefs = rareIds.mapNotNull { RarePartCatalog.byId(it) }
        val oil = progress.oilConditionByBike[bike.id] ?: 100
        val jWeight = when (progress.jockeyControlMode) {
            JockeyControlMode.RENTAL -> RentalJockeyCatalog.byId(progress.selectedRentalJockeyId).weightKg
            JockeyControlMode.PERMANENT -> progress.permanentJockey?.weightKg
            JockeyControlMode.SELF -> null
        }
        val frameMod = progress.frameModOf(bike.id)
        val ecuEval = EcuMapEvaluator.evaluate(progress.ecuCurveOf(), upgradesOf(bike.id).engineSpecTier, progress.equippedFuelOf(bike.id))
        val hasPillion = progress.livingJockey.rideMode == JockeyRideMode.PILLION
        return BikeCatalog.computeStats(
            bike = bike,
            upgrades = upgradesOf(bike.id),
            tuning = tuningOf(bike.id),
            swappedEngineBike = progress.swappedEngineBikeOf(bike.id),
            fuel = progress.equippedFuelOf(bike.id),
            condition = progress.conditionOf(bike.id),
            jockey = progress.activeJockey,
            mechanicHeatReduction = progress.activeMechanic.heatReductionBonus,
            oilPercent = oil,
            exhaustBrand = custom.exhaustBrand,
            rareParts = rareDefs,
            jockeyWeightOverrideKg = jWeight,
            tireWidthStyle = custom.tireWidthStyle,
            frameMod = frameMod,
            ecuEval = ecuEval,
            hasPillionPassenger = hasPillion,
        )
    }

    fun oilOf(bikeId: String): Int = progress.oilConditionByBike[bikeId] ?: 100

    val unclaimedDailyMissionsCount: Int
        get() {
            val today = DailyMissionCatalog.currentDayKey()
            val missions = DailyMissionCatalog.missionsForDay(today)
            val progMap = if (progress.dailyMissionDayKey == today) progress.dailyMissionProgress else emptyMap()
            val claimed = if (progress.dailyMissionDayKey == today) progress.dailyMissionClaimedIds else emptySet()
            return missions.count { m -> m.id !in claimed && (progMap[m.id] ?: 0) >= m.goal }
        }
}

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val storage = GameStorage(application.applicationContext)
    val soundEngine = SoundEngine()

    private val initialProgress = run {
        var loaded = storage.load()
        val today = DailyMissionCatalog.currentDayKey()
        if (loaded.dailyMissionDayKey != today) {
            loaded = loaded.copy(
                dailyMissionDayKey = today,
                dailyMissionProgress = emptyMap(),
                dailyMissionClaimedIds = emptySet(),
            )
            storage.save(loaded)
        }
        if (loaded.usedMarketListings.isEmpty()) {
            loaded = loaded.copy(usedMarketListings = UsedMarketGenerator.generateListings(6))
            storage.save(loaded)
        }
        soundEngine.isMuted = loaded.muted
        loaded
    }
    private val initialIndex = BikeCatalog.allBikes
        .indexOfFirst { it.id == initialProgress.selectedBikeId }
        .coerceAtLeast(0)

    private val _uiState = MutableStateFlow(
        MainUiState(
            screen = AppScreen.MAIN_MENU,
            progress = initialProgress,
            browsingBikeIndex = initialIndex,
        )
    )
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val raceEngine = RaceEngine(
        soundEngine = soundEngine,
        onRaceComplete = { result, racedBike, frames ->
            handleRaceCompleted(result, racedBike, frames)
        },
        onPoliceResolved = { _, delta ->
            handlePoliceResolved(delta)
        },
    )

    private val _raceSnapshot = MutableStateFlow(
        buildSnapshot(
            mode = RaceMode.QUICK_RACE,
            bikeId = initialProgress.selectedBikeId,
            distance = initialProgress.selectedDistance,
        )
    )
    val raceSnapshot: StateFlow<RaceSnapshot> = _raceSnapshot.asStateFlow()

    private fun buildSnapshot(
        mode: RaceMode,
        bikeId: String,
        distance: RaceDistance,
        careerStage: CareerStage? = null,
        tournamentRoundIndex: Int? = null,
        tournamentRivalId: String? = null,
        storyRival: StoryRivalDef? = null,
        betCoins: Int = 0,
        pinkSlipBet: Boolean = false,
        teamMatchState: TeamMatchState? = null,
    ): RaceSnapshot {
        val state = _uiState.value
        val bike = BikeCatalog.byId(bikeId)
        val weather = careerStage?.weather ?: state.progress.weatherSelection.resolve()
        val venue = storyRival?.venue ?: state.progress.selectedTrackVenue
        val rareIds = state.progress.equippedRarePartsByBike[bike.id].orEmpty()
        val rareDefs = rareIds.mapNotNull { RarePartCatalog.byId(it) }
        val rentalJockey = if (state.progress.jockeyControlMode == JockeyControlMode.RENTAL) {
            RentalJockeyCatalog.byId(state.progress.selectedRentalJockeyId)
        } else null
        return raceEngine.newRaceSnapshot(
            mode = mode,
            playerBike = bike,
            playerColor = state.colorOf(bike),
            playerUpgrades = state.upgradesOf(bike.id),
            playerTuning = state.tuningOf(bike.id),
            playerCustom = state.customOf(bike.id),
            playerTire = state.progress.equippedTireOf(bike.id),
            distance = distance,
            trackVenue = venue,
            weather = weather,
            bestTimeForBikeAndDist = state.progress.bestTimeFor(bike.id, distance),
            ghostRecording = state.progress.ghostFor(bike.id, distance),
            careerStage = careerStage,
            tournamentRoundIndex = tournamentRoundIndex,
            tournamentRivalId = tournamentRivalId,
            storyRival = storyRival,
            betCoins = betCoins,
            pinkSlipBet = pinkSlipBet,
            swappedEngineBike = state.progress.swappedEngineBikeOf(bike.id),
            fuel = state.progress.equippedFuelOf(bike.id),
            oilPercent = state.oilOf(bike.id),
            rareParts = rareDefs,
            condition = state.progress.conditionOf(bike.id),
            jockey = state.progress.activeJockey,
            jockeyControlMode = state.progress.jockeyControlMode,
            rentalJockey = rentalJockey,
            permanentJockey = state.progress.permanentJockey,
            mechanicHeatReduction = state.progress.activeMechanic.heatReductionBonus,
            teamName = state.progress.teamName,
            teamMatchState = teamMatchState,
            teammateName = teamMatchState?.teammateName ?: "Rekan Tim",
            teammateBikeId = teamMatchState?.teammateBikeId,
            frameMod = state.progress.frameModOf(bike.id),
            ecuEval = EcuMapEvaluator.evaluate(state.progress.ecuCurveOf(), state.upgradesOf(bike.id).engineSpecTier, state.progress.equippedFuelOf(bike.id)),
            sponsorStickerText = state.progress.activeSponsorSticker(),
            restorationStage = state.progress.restorationStageOf(bike.id),
            hasPillionPassenger = state.progress.livingJockey.rideMode == JockeyRideMode.PILLION && mode == RaceMode.CITY_DUEL,
        )
    }

    fun setBrowsingBikeIndex(index: Int) {
        val clamped = index.coerceIn(0, BikeCatalog.allBikes.lastIndex)
        _uiState.update { it.copy(browsingBikeIndex = clamped, noticeMessage = null) }
    }

    fun clearNotice() {
        _uiState.update { it.copy(noticeMessage = null) }
    }

    fun redeemSecretCode(code: String) {
        if (code.trim().equals("BALAPKAYA", ignoreCase = true)) {
            soundEngine.playUpgrade()
            _uiState.update { state ->
                val updated = state.progress.copy(coins = state.progress.coins + 100_000)
                storage.save(updated)
                state.copy(progress = updated, noticeMessage = "+100.000 Koin diterima!")
            }
        }
    }

    fun selectWeather(selection: WeatherSelection) {
        _uiState.update { state ->
            val updated = state.progress.copy(weatherSelectionKey = selection.key)
            storage.save(updated)
            state.copy(progress = updated)
        }
        if (_uiState.value.screen == AppScreen.RACE && _raceSnapshot.value.mode != RaceMode.CAREER) {
            _raceSnapshot.update { it.copy(weather = selection.resolve()) }
        }
    }

    fun selectDistance(distance: RaceDistance) {
        _uiState.update { state ->
            val updated = state.progress.copy(selectedDistanceKey = distance.key)
            storage.save(updated)
            state.copy(progress = updated)
        }
        if (_uiState.value.screen == AppScreen.RACE) {
            val snap = _raceSnapshot.value
            val prevBet = snap.betCoins.coerceAtMost(_uiState.value.progress.coins)
            _raceSnapshot.value = buildSnapshot(
                mode = snap.mode,
                bikeId = snap.playerBike.id,
                distance = distance,
                betCoins = prevBet,
            )
        }
    }

    fun selectTrackVenue(venue: TrackVenue) {
        _uiState.update { state ->
            val updated = state.progress.copy(selectedTrackVenueKey = venue.key)
            storage.save(updated)
            state.copy(progress = updated)
        }
        if (_uiState.value.screen == AppScreen.RACE && _raceSnapshot.value.mode != RaceMode.STORY_RIVAL) {
            _raceSnapshot.update { it.copy(trackVenue = venue) }
        }
    }

    fun setRaceBet(amount: Int) {
        val maxCoins = _uiState.value.progress.coins
        _raceSnapshot.update { it.copy(betCoins = amount.coerceIn(0, maxCoins), pinkSlipBet = false) }
    }

    fun setPinkSlipBet(enabled: Boolean) {
        val state = _uiState.value
        if (enabled && state.progress.ownedBikeIds.size <= 1) {
            soundEngine.playFalseStart()
            _uiState.update { it.copy(noticeMessage = "Tidak bisa taruhan motor terakhir di garasi!") }
            return
        }
        _raceSnapshot.update { it.copy(pinkSlipBet = enabled, betCoins = if (enabled) 0 else it.betCoins) }
    }

    fun toggleMute() {
        _uiState.update { state ->
            val newMuted = !state.progress.muted
            soundEngine.isMuted = newMuted
            val updated = state.progress.copy(muted = newMuted)
            storage.save(updated)
            state.copy(progress = updated)
        }
    }

    fun selectBikeColor(bike: BikeDefinition, colorIndex: Int) {
        _uiState.update { state ->
            val clamped = colorIndex.coerceIn(0, bike.palette.lastIndex)
            val updated = state.progress.copy(
                selectedColorByBike = state.progress.selectedColorByBike + (bike.id to clamped)
            )
            storage.save(updated)
            state.copy(progress = updated)
        }
    }

    fun updateBikeTuning(bikeId: String, tuning: BikeTuning) {
        _uiState.update { state ->
            val updated = state.progress.copy(
                tuningByBike = state.progress.tuningByBike + (bikeId to tuning)
            )
            storage.save(updated)
            state.copy(progress = updated)
        }
    }

    fun resetBikeTuning(bikeId: String) {
        soundEngine.playCoin()
        updateBikeTuning(bikeId, BikeTuning.DEFAULT)
        _uiState.update { it.copy(noticeMessage = "Settingan di-reset ke standar!") }
    }

    fun updateBikeCustomization(bikeId: String, custom: BikeCustomization) {
        _uiState.update { state ->
            val updated = state.progress.copy(
                customByBike = state.progress.customByBike + (bikeId to custom)
            )
            storage.save(updated)
            state.copy(progress = updated)
        }
    }

    fun buyOrSelectTireCompound(bikeId: String, compound: TireCompound) {
        val state = _uiState.value
        if (compound == TireCompound.WET && !state.progress.hasWetTire(bikeId)) {
            if (state.progress.coins < compound.cost) {
                soundEngine.playFalseStart()
                _uiState.update { it.copy(noticeMessage = "Koin kurang! Butuh ${formatCoins(compound.cost)} Koin.") }
                return
            }
            soundEngine.playUpgrade()
            val updated = state.progress.copy(
                coins = state.progress.coins - compound.cost,
                unlockedWetTireBikes = state.progress.unlockedWetTireBikes + bikeId,
                equippedTireByBike = state.progress.equippedTireByBike + (bikeId to TireCompound.WET),
            )
            storage.save(updated)
            _uiState.update { it.copy(progress = updated, noticeMessage = "Ban Basah terpasang! Mantap saat hujan.") }
        } else {
            soundEngine.playCoin()
            val updated = state.progress.copy(
                equippedTireByBike = state.progress.equippedTireByBike + (bikeId to compound)
            )
            storage.save(updated)
            _uiState.update { it.copy(progress = updated, noticeMessage = "${compound.label} dipasang.") }
        }
    }

    fun buyOrEquipBrowsingBike() {
        val state = _uiState.value
        val bike = state.browsingBike
        if (state.isOwned(bike.id)) {
            soundEngine.playCoin()
            val updated = state.progress.copy(selectedBikeId = bike.id)
            storage.save(updated)
            _uiState.update { it.copy(progress = updated, noticeMessage = "${bike.shortName} siap dipake!") }
        } else if (bike.isTournamentReward) {
            soundEngine.playFalseStart()
            _uiState.update { it.copy(noticeMessage = "Menangkan Turnamen 16 Peserta untuk membuka motor ini!") }
        } else {
            if (state.progress.coins < bike.price) {
                soundEngine.playFalseStart()
                _uiState.update { it.copy(noticeMessage = "Koin kurang! Butuh ${formatCoins(bike.price)} Koin.") }
                return
            }
            soundEngine.playUpgrade()
            val updated = state.progress.copy(
                coins = state.progress.coins - bike.price,
                ownedBikeIds = state.progress.ownedBikeIds + bike.id,
                selectedBikeId = bike.id,
            )
            storage.save(updated)
            _uiState.update { it.copy(progress = updated, noticeMessage = "Mantap! ${bike.shortName} resmi jadi milikmu!") }
        }
    }

    fun openWorkshop(bikeIndex: Int = _uiState.value.browsingBikeIndex) {
        val bike = BikeCatalog.allBikes.getOrElse(bikeIndex) { BikeCatalog.allBikes.first() }
        if (!_uiState.value.isOwned(bike.id)) {
            _uiState.update { it.copy(noticeMessage = "Beli dulu ${bike.shortName} sebelum masuk bengkel!") }
            return
        }
        val updated = _uiState.value.progress.copy(selectedBikeId = bike.id)
        storage.save(updated)
        _uiState.update {
            it.copy(screen = AppScreen.WORKSHOP, browsingBikeIndex = bikeIndex, progress = updated, noticeMessage = null)
        }
    }

    fun openCareer() {
        _uiState.update { it.copy(screen = AppScreen.CAREER, noticeMessage = null) }
    }

    fun openTournament() {
        _uiState.update { state ->
            val t = state.progress.activeTournament ?: TournamentHelper.createNewBracket(state.progress.tournamentWins)
            val updated = state.progress.copy(activeTournament = t)
            storage.save(updated)
            state.copy(screen = AppScreen.TOURNAMENT, progress = updated, noticeMessage = null)
        }
    }

    fun resetTournament() {
        soundEngine.playCoin()
        _uiState.update { state ->
            val updated = state.progress.copy(
                activeTournament = TournamentHelper.createNewBracket(state.progress.tournamentWins)
            )
            storage.save(updated)
            state.copy(progress = updated, noticeMessage = "Bracket baru 16 peserta siap!")
        }
    }

    fun openMarket() {
        _uiState.update { state ->
            val p = if (state.progress.usedMarketListings.isEmpty()) {
                state.progress.copy(usedMarketListings = UsedMarketGenerator.generateListings(6)).also { storage.save(it) }
            } else state.progress
            state.copy(screen = AppScreen.MARKET, progress = p, noticeMessage = null)
        }
    }

    fun openMainMenu() {
        soundEngine.stopEngineLoop()
        _uiState.update { it.copy(screen = AppScreen.MAIN_MENU, noticeMessage = null) }
    }

    fun openPlayHub() {
        soundEngine.stopEngineLoop()
        _uiState.update { it.copy(screen = AppScreen.PLAY, noticeMessage = null) }
    }

    fun openGarage() {
        soundEngine.stopEngineLoop()
        _uiState.update { it.copy(screen = AppScreen.GARAGE, noticeMessage = null) }
    }

    fun openDealer() {
        _uiState.update { state ->
            val p = if (state.progress.usedMarketListings.isEmpty()) {
                state.progress.copy(usedMarketListings = UsedMarketGenerator.generateListings(6)).also { storage.save(it) }
            } else state.progress
            state.copy(screen = AppScreen.DEALER, progress = p, noticeMessage = null)
        }
    }

    fun openTeam() {
        _uiState.update { it.copy(screen = AppScreen.TEAM, noticeMessage = null) }
    }

    // === NEW CUSTOMIZATION / OIL / EXHAUST / RARE PARTS / JOCKEY ACTIONS ===
    fun applyCustomPaint(bikeId: String, hex: Long?) {
        val state = _uiState.value
        val cur = state.customOf(bikeId)
        if (hex == null || cur.customPaintHex == hex) {
            updateBikeCustomization(bikeId, cur.copy(customPaintHex = hex))
            _uiState.update { it.copy(noticeMessage = if (hex == null) "Cat kembali ke warna pabrik." else "Warna cat dipakai.") }
            return
        }
        val cost = state.discountedCost(PaintAndRimCatalog.PAINT_COST)
        if (state.progress.coins < cost) {
            soundEngine.playFalseStart()
            _uiState.update { it.copy(noticeMessage = "Koin kurang! Butuh ${formatCoins(cost)} Koin buat cat.") }
            return
        }
        soundEngine.playUpgrade()
        val updated = state.progress.copy(
            coins = state.progress.coins - cost,
            customByBike = state.progress.customByBike + (bikeId to cur.copy(customPaintHex = hex)),
        )
        storage.save(updated)
        _uiState.update { it.copy(progress = updated, noticeMessage = "Cat bodi baru selesai!") }
    }

    fun applyCustomRimColor(bikeId: String, hex: Long?) {
        val state = _uiState.value
        val cur = state.customOf(bikeId)
        if (hex == null || cur.customRimColorHex == hex) {
            updateBikeCustomization(bikeId, cur.copy(customRimColorHex = hex))
            return
        }
        val cost = state.discountedCost(PaintAndRimCatalog.RIM_COLOR_COST)
        if (state.progress.coins < cost) {
            soundEngine.playFalseStart()
            _uiState.update { it.copy(noticeMessage = "Koin kurang! Butuh ${formatCoins(cost)} Koin buat cat velg.") }
            return
        }
        soundEngine.playUpgrade()
        val updated = state.progress.copy(
            coins = state.progress.coins - cost,
            customByBike = state.progress.customByBike + (bikeId to cur.copy(customRimColorHex = hex)),
        )
        storage.save(updated)
        _uiState.update { it.copy(progress = updated, noticeMessage = "Warna velg terpasang!") }
    }

    fun applyRimStyle(bikeId: String, style: RimOverride) {
        val state = _uiState.value
        val cur = state.customOf(bikeId)
        if (style == cur.rimOverride) return
        val cost = if (style == RimOverride.DEFAULT) 0 else state.discountedCost(PaintAndRimCatalog.RIM_STYLE_COST)
        if (state.progress.coins < cost) {
            soundEngine.playFalseStart()
            _uiState.update { it.copy(noticeMessage = "Koin kurang! Butuh ${formatCoins(cost)} Koin buat velg.") }
            return
        }
        soundEngine.playUpgrade()
        val updated = state.progress.copy(
            coins = state.progress.coins - cost,
            customByBike = state.progress.customByBike + (bikeId to cur.copy(rimOverride = style)),
        )
        storage.save(updated)
        _uiState.update { it.copy(progress = updated, noticeMessage = "Model velg diganti: ${style.label}!") }
    }

    fun applyTireWidthStyle(bikeId: String, style: TireWidthStyle) {
        val state = _uiState.value
        val cur = state.customOf(bikeId)
        if (style == cur.tireWidthStyle) return
        val cost = if (style == TireWidthStyle.NORMAL) 0 else state.discountedCost(style.cost)
        if (state.progress.coins < cost) {
            soundEngine.playFalseStart()
            _uiState.update { it.copy(noticeMessage = "Koin kurang! Butuh ${formatCoins(cost)} Koin buat Ban Cacing.") }
            return
        }
        soundEngine.playUpgrade()
        val updated = state.progress.copy(
            coins = state.progress.coins - cost,
            customByBike = state.progress.customByBike + (bikeId to cur.copy(tireWidthStyle = style)),
        )
        storage.save(updated)
        _uiState.update { it.copy(progress = updated, noticeMessage = "${style.label} terpasang!") }
    }

    fun selectOrBuyExhaustBrand(bikeId: String, brand: ExhaustBrand) {
        val state = _uiState.value
        val cur = state.customOf(bikeId)
        if (brand.isRare && brand.key !in state.progress.ownedExhaustBrands) {
            soundEngine.playFalseStart()
            _uiState.update { it.copy(noticeMessage = "Knalpot LANGKA! Dapatkan dari Rival / Turnamen.") }
            return
        }
        if (brand == ExhaustBrand.STANDAR || brand.key in state.progress.ownedExhaustBrands) {
            soundEngine.playCoin()
            updateBikeCustomization(bikeId, cur.copy(exhaustBrand = brand))
            _uiState.update { it.copy(noticeMessage = "Knalpot diganti ke ${brand.displayName}.") }
            return
        }
        val cost = state.discountedCost(brand.cost)
        if (state.progress.coins < cost) {
            soundEngine.playFalseStart()
            _uiState.update { it.copy(noticeMessage = "Koin kurang! Butuh ${formatCoins(cost)} Koin.") }
            return
        }
        soundEngine.playUpgrade()
        val updated = state.progress.copy(
            coins = state.progress.coins - cost,
            ownedExhaustBrands = state.progress.ownedExhaustBrands + brand.key,
            customByBike = state.progress.customByBike + (bikeId to cur.copy(exhaustBrand = brand)),
        )
        storage.save(updated)
        _uiState.update { it.copy(progress = updated, noticeMessage = "${brand.displayName} terpasang! (${brand.soundTag})") }
    }

    fun performOilAndService(bikeId: String) {
        val state = _uiState.value
        val bike = BikeCatalog.byId(bikeId)
        val oil = state.oilOf(bikeId)
        if (oil >= 98) {
            _uiState.update { it.copy(noticeMessage = "Oli masih seger 100%, belum perlu ganti.") }
            return
        }
        val cost = state.discountedCost(OilServiceHelper.serviceCostFor(bike, oil))
        if (state.progress.coins < cost) {
            soundEngine.playFalseStart()
            _uiState.update { it.copy(noticeMessage = "Koin kurang! Butuh ${formatCoins(cost)} Koin buat ganti oli.") }
            return
        }
        soundEngine.playUpgrade()
        val updated = state.progress.copy(
            coins = state.progress.coins - cost,
            oilConditionByBike = state.progress.oilConditionByBike + (bikeId to 100),
            conditionByBike = state.progress.conditionByBike + (bikeId to BikeCondition.SEHAT),
        )
        storage.save(updated)
        _uiState.update { it.copy(progress = updated, noticeMessage = "Ganti oli & servis selesai! Mesin kembali fit 100%.") }
    }

    fun toggleEquipRarePart(bikeId: String, partId: String) {
        val state = _uiState.value
        if (partId !in state.progress.unlockedRarePartIds) return
        val part = RarePartCatalog.byId(partId) ?: return
        val current = state.progress.equippedRarePartsByBike[bikeId].orEmpty().toMutableSet()
        if (partId in current) {
            current.remove(partId)
            _uiState.update { it.copy(noticeMessage = "${part.name} dilepas.") }
        } else {
            // Only 1 rare part per slot
            current.removeAll { RarePartCatalog.byId(it)?.slot == part.slot }
            current.add(partId)
            _uiState.update { it.copy(noticeMessage = "${part.name} [LANGKA] dipasang!") }
        }
        soundEngine.playUpgrade()
        val updated = state.progress.copy(
            equippedRarePartsByBike = state.progress.equippedRarePartsByBike + (bikeId to current),
        )
        storage.save(updated)
        _uiState.update { it.copy(progress = updated) }
    }

    fun setJockeyControlMode(mode: JockeyControlMode) {
        val state = _uiState.value
        if (mode == JockeyControlMode.PERMANENT && state.progress.permanentJockey == null) {
            _uiState.update { it.copy(noticeMessage = "Rekrut dulu joki permanen sebelum dipilih!") }
            return
        }
        soundEngine.playCoin()
        val updated = state.progress.copy(jockeyControlModeKey = mode.key)
        storage.save(updated)
        _uiState.update { it.copy(progress = updated) }
    }

    fun selectRentalJockey(jockeyId: String) {
        soundEngine.playCoin()
        val updated = _uiState.value.progress.copy(
            selectedRentalJockeyId = jockeyId,
            jockeyControlModeKey = JockeyControlMode.RENTAL.key,
        )
        storage.save(updated)
        _uiState.update { it.copy(progress = updated) }
    }

    fun recruitPermanentJockey(candidateId: String) {
        val state = _uiState.value
        val cand = PermanentJockeyCatalog.byId(candidateId) ?: return
        if (state.progress.coins < cand.recruitCost) {
            soundEngine.playFalseStart()
            _uiState.update { it.copy(noticeMessage = "Koin kurang! Butuh ${formatCoins(cand.recruitCost)} Koin.") }
            return
        }
        soundEngine.playUpgrade()
        val active = ActivePermanentJockey(
            candidateId = cand.id,
            level = 1,
            wins = 0,
            morale = 80,
            weightKg = cand.baseWeightKg,
            trainedBonus = 0f,
        )
        val updated = state.progress.copy(
            coins = state.progress.coins - cand.recruitCost,
            permanentJockey = active,
            jockeyControlModeKey = JockeyControlMode.PERMANENT.key,
        )
        storage.save(updated)
        _uiState.update { it.copy(progress = updated, noticeMessage = "${cand.name} resmi jadi Joki Permanen timmu!") }
    }

    fun firePermanentJockey() {
        soundEngine.playCoin()
        val updated = _uiState.value.progress.copy(
            permanentJockey = null,
            jockeyControlModeKey = JockeyControlMode.SELF.key,
        )
        storage.save(updated)
        _uiState.update { it.copy(progress = updated, noticeMessage = "Joki permanen dilepas dari tim.") }
    }

    fun trainPermanentJockey() {
        val state = _uiState.value
        val pj = state.progress.permanentJockey ?: return
        val cost = pj.trainCost
        if (state.progress.coins < cost) {
            soundEngine.playFalseStart()
            _uiState.update { it.copy(noticeMessage = "Koin kurang! Butuh ${formatCoins(cost)} Koin buat latihan joki.") }
            return
        }
        soundEngine.playUpgrade()
        val next = pj.copy(
            trainedBonus = (pj.trainedBonus + 0.035f).coerceAtMost(0.24f),
            weightKg = (pj.weightKg - 1).coerceAtLeast(43),
            morale = (pj.morale + 10).coerceAtMost(100),
        )
        val updated = state.progress.copy(
            coins = state.progress.coins - cost,
            permanentJockey = next,
        )
        storage.save(updated)
        _uiState.update {
            it.copy(progress = updated, noticeMessage = "Latihan sukses! Skill naik & berat ${next.weightKg}kg.")
        }
    }

    fun openPhotoMode() {
        val state = _uiState.value
        val bike = state.browsingBike
        if (!state.isOwned(bike.id)) {
            _uiState.update { it.copy(noticeMessage = "Beli dulu ${bike.shortName} untuk Foto Mode!") }
            return
        }
        _uiState.update { it.copy(screen = AppScreen.PHOTO, noticeMessage = null) }
    }

    fun swapEngine(chassisBikeId: String, donorBikeId: String) {
        val state = _uiState.value
        if (!state.isOwned(chassisBikeId)) return
        val chassis = BikeCatalog.byId(chassisBikeId)
        val donor = BikeCatalog.byId(donorBikeId)
        if (chassis.id == donor.id) return
        val cost = state.discountedCost(BikeCatalog.swapEngineCost(donor))
        if (state.progress.coins < cost) {
            soundEngine.playFalseStart()
            _uiState.update { it.copy(noticeMessage = "Koin kurang! Butuh ${formatCoins(cost)} Koin buat swap.") }
            return
        }
        soundEngine.playUpgrade()
        val updated = state.progress.copy(
            coins = state.progress.coins - cost,
            swappedEngineByBike = state.progress.swappedEngineByBike + (chassisBikeId to donorBikeId),
        )
        storage.save(updated)
        _uiState.update {
            it.copy(progress = updated, noticeMessage = "Swap berhasil! ${chassis.shortName} Swap ${donor.swapCode}")
        }
    }

    fun restoreStockEngine(chassisBikeId: String) {
        val state = _uiState.value
        val updated = state.progress.copy(
            swappedEngineByBike = state.progress.swappedEngineByBike - chassisBikeId,
        )
        soundEngine.playCoin()
        storage.save(updated)
        _uiState.update { it.copy(progress = updated, noticeMessage = "Mesin dikembalikan ke standar!") }
    }

    fun buyFuelPack(fuel: FuelType) {
        if (fuel.isFree) return
        val state = _uiState.value
        if (state.progress.coins < fuel.packCost) {
            soundEngine.playFalseStart()
            _uiState.update { it.copy(noticeMessage = "Koin kurang! Butuh ${formatCoins(fuel.packCost)} Koin.") }
            return
        }
        soundEngine.playUpgrade()
        val cur = state.progress.fuelStockOf(fuel)
        val updated = state.progress.copy(
            coins = state.progress.coins - fuel.packCost,
            fuelRacesRemaining = state.progress.fuelRacesRemaining + (fuel.key to (cur + fuel.packRaces)),
        )
        storage.save(updated)
        _uiState.update {
            it.copy(progress = updated, noticeMessage = "+${fuel.packRaces}× balap ${fuel.label} dibeli!")
        }
    }

    fun selectFuel(bikeId: String, fuel: FuelType) {
        val state = _uiState.value
        if (!fuel.isFree && state.progress.fuelStockOf(fuel) <= 0) {
            buyFuelPack(fuel)
            return
        }
        soundEngine.playCoin()
        val updated = state.progress.copy(
            equippedFuelByBike = state.progress.equippedFuelByBike + (bikeId to fuel),
        )
        storage.save(updated)
        _uiState.update { it.copy(progress = updated, noticeMessage = "BBM diganti ke ${fuel.label}.") }
    }

    fun repairBikeCondition(bikeId: String) {
        val state = _uiState.value
        val bike = BikeCatalog.byId(bikeId)
        val cond = state.progress.conditionOf(bikeId)
        if (cond == BikeCondition.SEHAT) return
        val rawCost = BikeCondition.repairCostFor(bike, cond)
        val cost = state.discountedCost(rawCost)
        if (state.progress.coins < cost) {
            soundEngine.playFalseStart()
            _uiState.update { it.copy(noticeMessage = "Koin kurang! Butuh ${formatCoins(cost)} Koin buat servis.") }
            return
        }
        soundEngine.playUpgrade()
        val updated = state.progress.copy(
            coins = state.progress.coins - cost,
            conditionByBike = state.progress.conditionByBike + (bikeId to BikeCondition.SEHAT),
        )
        storage.save(updated)
        _uiState.update { it.copy(progress = updated, noticeMessage = "${bike.shortName} kembali SEHAT 100%!") }
    }

    fun buyUsedBike(listing: UsedBikeListing) {
        val state = _uiState.value
        val bike = BikeCatalog.byId(listing.bikeId)
        if (listing.bikeId in state.progress.ownedBikeIds) {
            _uiState.update { it.copy(noticeMessage = "${bike.shortName} sudah ada di garasimu!") }
            return
        }
        if (state.progress.coins < listing.askPrice) {
            soundEngine.playFalseStart()
            _uiState.update { it.copy(noticeMessage = "Koin kurang! Butuh ${formatCoins(listing.askPrice)} Koin.") }
            return
        }
        soundEngine.playUpgrade()
        val updated = state.progress.copy(
            coins = state.progress.coins - listing.askPrice,
            ownedBikeIds = state.progress.ownedBikeIds + listing.bikeId,
            selectedBikeId = listing.bikeId,
            selectedColorByBike = state.progress.selectedColorByBike + (listing.bikeId to listing.colorIndex),
            conditionByBike = state.progress.conditionByBike + (listing.bikeId to listing.condition),
            usedMarketListings = state.progress.usedMarketListings.filterNot { it.id == listing.id },
        )
        storage.save(updated)
        val idx = BikeCatalog.allBikes.indexOfFirst { it.id == listing.bikeId }.coerceAtLeast(0)
        _uiState.update {
            it.copy(
                progress = updated,
                browsingBikeIndex = idx,
                noticeMessage = "Terbeli! ${bike.shortName} (${listing.condition.label}).",
            )
        }
    }

    fun sellOwnedBike(bikeId: String) {
        val state = _uiState.value
        if (state.progress.ownedBikeIds.size <= 1) {
            soundEngine.playFalseStart()
            _uiState.update { it.copy(noticeMessage = "Nggak bisa jual motor terakhir di garasi!") }
            return
        }
        if (bikeId !in state.progress.ownedBikeIds) return
        if (state.progress.isBikeLockedByJockey(bikeId)) {
            soundEngine.playFalseStart()
            _uiState.update { it.copy(noticeMessage = "Motor ini lagi dipakai / milik joki permanen! Lepas dulu di menu JOKI.") }
            return
        }
        val bike = BikeCatalog.byId(bikeId)
        val sellPrice = BikeCondition.sellValueFor(bike, state.upgradesOf(bikeId), state.progress.conditionOf(bikeId))
        val remainingOwned = state.progress.ownedBikeIds - bikeId
        val nextSelected = if (state.progress.selectedBikeId == bikeId) remainingOwned.first() else state.progress.selectedBikeId
        val nextIdx = BikeCatalog.allBikes.indexOfFirst { it.id == nextSelected }.coerceAtLeast(0)
        soundEngine.playCoin()
        val updated = state.progress.copy(
            coins = state.progress.coins + sellPrice,
            ownedBikeIds = remainingOwned,
            selectedBikeId = nextSelected,
            swappedEngineByBike = state.progress.swappedEngineByBike - bikeId,
            conditionByBike = state.progress.conditionByBike - bikeId,
        )
        storage.save(updated)
        _uiState.update {
            it.copy(
                progress = updated,
                browsingBikeIndex = nextIdx,
                noticeMessage = "${bike.shortName} terjual +${formatCoins(sellPrice)} Koin!",
            )
        }
    }

    fun refreshUsedMarket() {
        val updated = _uiState.value.progress.copy(usedMarketListings = UsedMarketGenerator.generateListings(6))
        storage.save(updated)
        _uiState.update { it.copy(progress = updated, noticeMessage = "Daftar motor bekas diperbarui!") }
    }

    fun setTeamName(rawName: String) {
        val clean = rawName.trim().take(16).ifEmpty { "Tim Malam" }
        val updated = _uiState.value.progress.copy(teamName = clean)
        storage.save(updated)
        _uiState.update { it.copy(progress = updated, noticeMessage = "Nama tim disimpan: $clean") }
    }

    fun hireOrSelectMechanic(mechanicId: String) {
        val state = _uiState.value
        val mech = MechanicCatalog.byId(mechanicId)
        if (mech.id in state.progress.ownedMechanicIds) {
            soundEngine.playCoin()
            val updated = state.progress.copy(selectedMechanicId = mech.id)
            storage.save(updated)
            _uiState.update { it.copy(progress = updated, noticeMessage = "${mech.name} aktif di bengkel!") }
            return
        }
        if (state.progress.coins < mech.hireCost) {
            soundEngine.playFalseStart()
            _uiState.update { it.copy(noticeMessage = "Koin kurang! Butuh ${formatCoins(mech.hireCost)} Koin.") }
            return
        }
        soundEngine.playUpgrade()
        val updated = state.progress.copy(
            coins = state.progress.coins - mech.hireCost,
            ownedMechanicIds = state.progress.ownedMechanicIds + mech.id,
            selectedMechanicId = mech.id,
        )
        storage.save(updated)
        _uiState.update { it.copy(progress = updated, noticeMessage = "${mech.name} direkrut! Diskon bengkel -${(mech.discountFraction * 100).toInt()}%") }
    }

    fun hireOrSelectJockey(jockeyId: String) {
        val state = _uiState.value
        val j = JockeyCatalog.byId(jockeyId)
        if (j.id in state.progress.ownedJockeyIds) {
            soundEngine.playCoin()
            val updated = state.progress.copy(selectedJockeyId = j.id)
            storage.save(updated)
            _uiState.update { it.copy(progress = updated, noticeMessage = "Joki aktif: ${j.name} (${j.weightKg}kg)") }
            return
        }
        if (state.progress.coins < j.hireCost) {
            soundEngine.playFalseStart()
            _uiState.update { it.copy(noticeMessage = "Koin kurang! Butuh ${formatCoins(j.hireCost)} Koin.") }
            return
        }
        soundEngine.playUpgrade()
        val updated = state.progress.copy(
            coins = state.progress.coins - j.hireCost,
            ownedJockeyIds = state.progress.ownedJockeyIds + j.id,
            selectedJockeyId = j.id,
        )
        storage.save(updated)
        _uiState.update { it.copy(progress = updated, noticeMessage = "${j.name} (${j.weightKg}kg) gabung tim!") }
    }

    fun selectSponsor(sponsorId: String) {
        val state = _uiState.value
        val sp = SponsorCatalog.byId(sponsorId)
        if (state.progress.wins < sp.minWins || state.progress.tournamentWins < sp.minTournamentWins) {
            soundEngine.playFalseStart()
            _uiState.update { it.copy(noticeMessage = "Belum memenuhi syarat: ${sp.tagline}") }
            return
        }
        soundEngine.playUpgrade()
        val updated = state.progress.copy(selectedSponsorId = sp.id)
        storage.save(updated)
        _uiState.update { it.copy(progress = updated, noticeMessage = "Sponsor aktif: ${sp.name} (+${formatCoins(sp.bonusPerWin)}/menang)") }
    }

    fun claimDailyMission(missionId: String) {
        val state = _uiState.value
        val today = DailyMissionCatalog.currentDayKey()
        val mission = DailyMissionCatalog.missionsForDay(today).firstOrNull { it.id == missionId } ?: return
        val prog = if (state.progress.dailyMissionDayKey == today) state.progress.dailyMissionProgress[missionId] ?: 0 else 0
        val claimed = if (state.progress.dailyMissionDayKey == today) state.progress.dailyMissionClaimedIds else emptySet()
        if (missionId in claimed || prog < mission.goal) return

        soundEngine.playWin()
        var fuelMap = state.progress.fuelRacesRemaining
        val bonusMsg = mission.bonusFuelPack?.let { f ->
            fuelMap = fuelMap + (f.key to ((fuelMap[f.key] ?: 0) + 2))
            " + 2× ${f.shortLabel}"
        } ?: ""
        var unlockedRare = state.progress.unlockedRarePartIds
        var ownedExhausts = state.progress.ownedExhaustBrands
        var rareMsg = ""
        val lockedRare = RarePartCatalog.all.filter { it.id !in unlockedRare }
        if (lockedRare.isNotEmpty() && (missionId in listOf("sub8_201", "win_team", "win_official") || Random.nextFloat() < 0.35f)) {
            val drop = lockedRare.random()
            unlockedRare = unlockedRare + drop.id
            if (drop.id == "rare_knalpot_akra") ownedExhausts = ownedExhausts + ExhaustBrand.AKRA_RARE.key
            rareMsg = " + ${drop.name} [LANGKA]!"
        }
        val updated = state.progress.copy(
            coins = state.progress.coins + mission.rewardCoins,
            fuelRacesRemaining = fuelMap,
            unlockedRarePartIds = unlockedRare,
            ownedExhaustBrands = ownedExhausts,
            dailyMissionDayKey = today,
            dailyMissionClaimedIds = claimed + missionId,
        )
        storage.save(updated)
        _uiState.update {
            it.copy(progress = updated, noticeMessage = "Misi selesai! +${formatCoins(mission.rewardCoins)} Koin$bonusMsg$rareMsg")
        }
    }

    fun upgradeEngineSpec(bikeId: String) {
        val state = _uiState.value
        if (!state.isOwned(bikeId)) return
        val currentUp = state.upgradesOf(bikeId)
        val nextTier = currentUp.engineSpecTier + 1
        if (nextTier > 5) return
        val nextSpec = EngineSpec.fromTier(nextTier)
        val cost = state.discountedCost(nextSpec.upgradeCost)
        if (state.progress.coins < cost) {
            soundEngine.playFalseStart()
            _uiState.update { it.copy(noticeMessage = "Koin kurang buat naik ke ${nextSpec.displayName}!") }
            return
        }
        soundEngine.playUpgrade()
        val bike = BikeCatalog.byId(bikeId)
        val engBike = state.progress.swappedEngineBikeOf(bikeId) ?: bike
        val updatedUp = currentUp.withEngineTier(nextTier)
        val updatedProgress = state.progress.copy(
            coins = state.progress.coins - cost,
            upgradesByBike = state.progress.upgradesByBike + (bikeId to updatedUp),
        )
        storage.save(updatedProgress)
        _uiState.update {
            it.copy(progress = updatedProgress, noticeMessage = "${updatedUp.displaySpecLabel(engBike)} (${updatedUp.effectiveCc(engBike)}cc)!")
        }
    }

    fun upgradePart(bikeId: String, part: UpgradePart) {
        val state = _uiState.value
        if (!state.isOwned(bikeId)) return
        val bike = BikeCatalog.byId(bikeId)
        val currentUp = state.upgradesOf(bikeId)
        val currentLvl = currentUp.levelOf(part)
        if (currentLvl >= 5) return
        val cost = state.discountedCost(part.costForNextLevel(currentLvl))
        if (state.progress.coins < cost) {
            soundEngine.playFalseStart()
            _uiState.update { it.copy(noticeMessage = "Koin kurang buat upgrade ${part.titleFor(bike)}!") }
            return
        }
        soundEngine.playUpgrade()
        val updatedUp = currentUp.withPartLevel(part, currentLvl + 1)
        val updatedProgress = state.progress.copy(
            coins = state.progress.coins - cost,
            upgradesByBike = state.progress.upgradesByBike + (bikeId to updatedUp),
        )
        storage.save(updatedProgress)
        val extraMsg = if (part == UpgradePart.KARBU_ECU) " • Limit ${formatCoins(updatedUp.rpmLimit())} RPM" else ""
        _uiState.update {
            it.copy(progress = updatedProgress, noticeMessage = "${part.titleFor(bike)} naik ke Lv.${currentLvl + 1}$extraMsg!")
        }
    }

    fun startNewRace(
        mode: RaceMode = RaceMode.QUICK_RACE,
        forBikeId: String? = null,
    ) {
        val state = _uiState.value
        val targetId = forBikeId ?: state.browsingBike.id.takeIf { state.isOwned(it) } ?: state.progress.selectedBikeId
        val bike = BikeCatalog.byId(targetId)
        val distance = state.selectedDistance

        // Sleep engine class restriction: only OFFICIAL_DRAG, TOURNAMENT, FFA_CLASS, GHOST, STORY_RIVAL!
        if (bike.isSleepEngine && mode != RaceMode.OFFICIAL_DRAG && mode != RaceMode.TOURNAMENT && mode != RaceMode.FFA_CLASS && mode != RaceMode.GHOST && mode != RaceMode.STORY_RIVAL) {
            soundEngine.playFalseStart()
            _uiState.update {
                it.copy(noticeMessage = "Motor Rangka Rebah khusus Drag Resmi, Turnamen, Rival, atau Kelas FFA!")
            }
            return
        }

        if (mode == RaceMode.GHOST && state.progress.ghostFor(targetId, distance) == null) {
            soundEngine.playFalseStart()
            _uiState.update {
                it.copy(noticeMessage = "Belum ada rekor ghost di ${distance.label} untuk motor ini!")
            }
            return
        }

        // Charge rental jockey fee upfront when allowed!
        val allowsJockey = mode == RaceMode.QUICK_RACE || mode == RaceMode.OFFICIAL_DRAG || mode == RaceMode.TOURNAMENT
        var nextCoins = state.progress.coins
        if (allowsJockey && state.progress.jockeyControlMode == JockeyControlMode.RENTAL) {
            val rj = RentalJockeyCatalog.byId(state.progress.selectedRentalJockeyId)
            if (nextCoins < rj.rentCost) {
                soundEngine.playFalseStart()
                _uiState.update { it.copy(noticeMessage = "Koin kurang buat sewa ${rj.name} (${formatCoins(rj.rentCost)})!") }
                return
            }
            nextCoins -= rj.rentCost
        }

        val updatedProgress = state.progress.copy(selectedBikeId = targetId, coins = nextCoins)
        storage.save(updatedProgress)

        _uiState.update { it.copy(progress = updatedProgress, screen = AppScreen.RACE, noticeMessage = null) }
        _raceSnapshot.value = buildSnapshot(mode = mode, bikeId = targetId, distance = distance)
    }

    fun startStoryRival(rival: StoryRivalDef) {
        val state = _uiState.value
        val targetId = state.browsingBike.id.takeIf { state.isOwned(it) } ?: state.progress.selectedBikeId
        val updatedProgress = state.progress.copy(selectedBikeId = targetId).also { storage.save(it) }
        _uiState.update { it.copy(progress = updatedProgress, screen = AppScreen.RACE, noticeMessage = null) }
        _raceSnapshot.value = buildSnapshot(
            mode = RaceMode.STORY_RIVAL,
            bikeId = targetId,
            distance = rival.distance,
            storyRival = rival,
        )
    }

    fun startTeam2v2(format: Team2v2Format = Team2v2Format.FOUR_PACK) {
        val state = _uiState.value
        val targetId = state.browsingBike.id.takeIf { state.isOwned(it) } ?: state.progress.selectedBikeId
        val bike = BikeCatalog.byId(targetId)
        if (bike.isSleepEngine) {
            soundEngine.playFalseStart()
            _uiState.update { it.copy(noticeMessage = "Rangka Rebah nggak boleh ikut Balap Tim 2v2! Pilih motor harian/sport.") }
            return
        }
        val pool = RivalCatalog.profiles.shuffled()
        val permJ = state.progress.permanentJockey
        val mateName = permJ?.candidate?.name ?: pool.getOrElse(0) { RivalCatalog.profiles.first() }.name
        val mateBikeId = if (permJ != null) {
            state.progress.livingJockey.bestBikeId(pool.getOrElse(0) { RivalCatalog.profiles.first() }.bikeId) ?: "beat_karbu"
        } else pool.getOrElse(0) { RivalCatalog.profiles.first() }.bikeId
        val e1 = pool.getOrElse(1) { RivalCatalog.profiles.last() }
        val e2 = pool.getOrElse(2) { RivalCatalog.profiles.first() }
        val match = TeamMatchState(
            teammateName = mateName,
            teammateBikeId = mateBikeId,
            enemy1Name = e1.name,
            enemy1BikeId = e1.bikeId,
            enemy2Name = e2.name,
            enemy2BikeId = e2.bikeId,
            format = format,
            currentRaceIndex = 0,
        )
        val raceMode = if (format == Team2v2Format.RELAY) RaceMode.TEAM_2V2_RELAY else RaceMode.TEAM_2V2
        _uiState.update { it.copy(screen = AppScreen.RACE, noticeMessage = null) }
        _raceSnapshot.value = buildSnapshot(
            mode = raceMode,
            bikeId = targetId,
            distance = state.selectedDistance,
            teamMatchState = match,
        )
    }

    fun startNextTeamLeg() {
        val snap = _raceSnapshot.value
        val match = snap.teamMatchState ?: return openPlayHub()
        if (match.isSeriesFinished) return startTeam2v2(match.format)
        val raceMode = if (match.format == Team2v2Format.RELAY) RaceMode.TEAM_2V2_RELAY else RaceMode.TEAM_2V2
        _raceSnapshot.value = buildSnapshot(
            mode = raceMode,
            bikeId = snap.playerBike.id,
            distance = snap.distance,
            teamMatchState = match,
        )
    }

    fun startCareerStage(stage: CareerStage) {
        val state = _uiState.value
        val bikeId = state.browsingBike.id.takeIf { state.isOwned(it) } ?: state.progress.selectedBikeId
        if (BikeCatalog.byId(bikeId).isSleepEngine) {
            soundEngine.playFalseStart()
            _uiState.update { it.copy(noticeMessage = "Mode Karir nggak boleh pakai Rangka Rebah! Pilih motor jalanan.") }
            return
        }
        _uiState.update { it.copy(screen = AppScreen.RACE, noticeMessage = null) }
        _raceSnapshot.value = buildSnapshot(
            mode = RaceMode.CAREER,
            bikeId = bikeId,
            distance = stage.distance,
            careerStage = stage,
        )
    }

    fun startTournamentMatch() {
        val state = _uiState.value
        val tour = state.progress.activeTournament ?: return
        if (tour.isEliminated || tour.isChampion) return
        val bikeId = state.browsingBike.id.takeIf { state.isOwned(it) } ?: state.progress.selectedBikeId
        val round = tour.roundIndex.coerceIn(0, 3)
        val rivalId = tour.activeRivalIds.getOrNull(round) ?: tour.activeRivalIds.firstOrNull() ?: return
        val dist = TournamentHelper.roundDistances.getOrElse(round) { RaceDistance.M1000 }

        _uiState.update { it.copy(screen = AppScreen.RACE, noticeMessage = null) }
        _raceSnapshot.value = buildSnapshot(
            mode = RaceMode.TOURNAMENT,
            bikeId = bikeId,
            distance = dist,
            tournamentRoundIndex = round,
            tournamentRivalId = rivalId,
        )
    }

    fun raceAgainFromCurrentSnapshot() {
        val snap = _raceSnapshot.value
        when (snap.mode) {
            RaceMode.CAREER -> snap.careerStage?.let { startCareerStage(it) } ?: openPlayHub()
            RaceMode.TOURNAMENT -> openTournament()
            RaceMode.STORY_RIVAL -> snap.storyRival?.let { startStoryRival(it) } ?: openPlayHub()
            RaceMode.TEAM_2V2 -> startTeam2v2(Team2v2Format.FOUR_PACK)
            RaceMode.TEAM_2V2_RELAY -> if (snap.teamMatchState?.isSeriesFinished == false) startNextTeamLeg() else startTeam2v2(Team2v2Format.RELAY)
            else -> startNewRace(snap.mode, snap.playerBike.id)
        }
    }

    fun startReplay() { _raceSnapshot.update { raceEngine.startReplay(it) } }
    fun setReplaySpeed(speed: Float) { _raceSnapshot.update { raceEngine.setReplaySpeed(it, speed) } }
    fun toggleReplayPause() { _raceSnapshot.update { raceEngine.toggleReplayPause(it) } }
    fun closeReplay() { _raceSnapshot.update { raceEngine.stopReplay(it) } }

    fun triggerPoliceChaseIfPending() {
        _raceSnapshot.update { snap ->
            if (snap.result?.policeTriggeredAfterFinish == true) {
                raceEngine.startPoliceChase(snap)
            } else snap
        }
    }

    fun switchPoliceLane(lane: Int) {
        _raceSnapshot.update { raceEngine.switchPoliceLane(lane, it) }
    }

    fun goBackToGarage() {
        soundEngine.stopEngineLoop()
        _uiState.update { it.copy(screen = AppScreen.GARAGE, noticeMessage = null) }
    }

    fun onRaceScreenActive(active: Boolean) {
        if (active) soundEngine.startEngineLoop() else soundEngine.stopEngineLoop()
    }

    fun onAppPaused() { soundEngine.stopEngineLoop() }

    fun onAppResumed() {
        if (_uiState.value.screen == AppScreen.RACE) soundEngine.startEngineLoop()
    }

    fun beginCountdown() {
        val state = _uiState.value
        val stake = _raceSnapshot.value.betCoins.coerceIn(0, state.progress.coins)
        if (stake > 0) {
            val deducted = state.progress.copy(coins = (state.progress.coins - stake).coerceAtLeast(0))
            storage.save(deducted)
            _uiState.update { it.copy(progress = deducted) }
        }
        soundEngine.startEngineLoop()
        _raceSnapshot.update { raceEngine.startCountdown(it, stake) }
    }

    fun setGasHeld(held: Boolean) { _raceSnapshot.update { raceEngine.setGasHeld(held, it) } }
    fun setGeberHeld(held: Boolean) { _raceSnapshot.update { raceEngine.setGeberHeld(held, it) } }
    fun setClutchHeld(held: Boolean) { _raceSnapshot.update { raceEngine.setClutchHeld(held, it) } }
    fun setWheelieHeld(held: Boolean) { _raceSnapshot.update { raceEngine.setWheelieHeld(held, it) } }
    fun tapPoliceEscape() { _raceSnapshot.update { raceEngine.tapPoliceEscape(it) } }
    fun shiftGear() { _raceSnapshot.update { raceEngine.shiftGear(it) } }
    fun activateNitro() { _raceSnapshot.update { raceEngine.activateNitro(it) } }
    fun stepRaceFrame(dt: Float) { _raceSnapshot.update { raceEngine.tick(it, dt) } }

    private fun handlePoliceResolved(coinsDelta: Int) {
        _uiState.update { state ->
            val updated = state.progress.copy(coins = (state.progress.coins + coinsDelta).coerceAtLeast(0))
            storage.save(updated)
            state.copy(progress = updated)
        }
    }

    private fun handleRaceCompleted(result: RaceResult, racedBike: BikeDefinition, frames: List<GhostFrame>) {
        _uiState.update { state ->
            var coins = (state.progress.coins + result.coinsCreditedAtFinish).coerceAtLeast(0)
            var owned = state.progress.ownedBikeIds
            var selectedId = state.progress.selectedBikeId
            var unlockedCh = state.progress.careerUnlockedChapter
            var cleared = state.progress.careerClearedStageIds
            var tourWins = state.progress.tournamentWins
            var tourState = state.progress.activeTournament
            var defeatedRivals = state.progress.defeatedRivalIds
            var unlockedRare = state.progress.unlockedRarePartIds
            var ownedExhausts = state.progress.ownedExhaustBrands
            var nextPermJockey = state.progress.permanentJockey
            var notice: String? = null

            // Story Rival defeated -> big coins + Rare Part drop!
            if (result.won && result.storyRivalId != null) {
                val rv = StoryRivalCatalog.byId(result.storyRivalId)
                if (rv != null) {
                    val firstBeat = rv.id !in defeatedRivals
                    defeatedRivals = defeatedRivals + rv.id
                    if (firstBeat && rv.rewardRarePartId.isNotBlank()) {
                        unlockedRare = unlockedRare + rv.rewardRarePartId
                        if (rv.rewardRarePartId == "rare_knalpot_akra") ownedExhausts = ownedExhausts + ExhaustBrand.AKRA_RARE.key
                        val rpName = RarePartCatalog.byId(rv.rewardRarePartId)?.name ?: "Part Langka"
                        notice = "${rv.name} kalah! Dapat $rpName [LANGKA]!"
                    }
                }
            }

            // Career progression & Boss unlock rewards
            if (result.won && result.careerStageId != null) {
                val stage = CareerCatalog.stageById(result.careerStageId)
                if (stage != null) {
                    val firstClear = stage.id !in cleared
                    cleared = cleared + stage.id
                    if (stage.isBoss && firstClear) {
                        val chapterBonus = CareerCatalog.chapters.firstOrNull { it.number == stage.chapter }?.bossRewardBonus ?: 0
                        coins += chapterBonus
                        if (stage.chapter >= unlockedCh && stage.chapter < 4) {
                            unlockedCh = stage.chapter + 1
                            notice = "Bab $unlockedCh terbuka! +${formatCoins(chapterBonus)} Koin Bos!"
                        } else {
                            notice = "Bos dikalahkan! +${formatCoins(chapterBonus)} Koin Bonus!"
                        }
                    }
                }
            }

            // Tournament knockout progression & champion reward bike + Rare Part drop!
            if (result.tournamentRoundIndex != null && tourState != null) {
                if (result.won) {
                    if (tourState.roundIndex >= 3) {
                        tourWins += 1
                        coins += TournamentHelper.CHAMPION_COIN_BONUS
                        val gotRare = TournamentHelper.RARE_REWARD_BIKE_ID !in owned
                        owned = owned + TournamentHelper.RARE_REWARD_BIKE_ID
                        val lockedRare = RarePartCatalog.all.filter { it.id !in unlockedRare }
                        val dropMsg = if (lockedRare.isNotEmpty()) {
                            val drop = lockedRare.random()
                            unlockedRare = unlockedRare + drop.id
                            if (drop.id == "rare_knalpot_akra") ownedExhausts = ownedExhausts + ExhaustBrand.AKRA_RARE.key
                            " + ${drop.name} [LANGKA]!"
                        } else ""
                        tourState = tourState.copy(wonChampionships = tourWins, isChampion = true)
                        notice = if (gotRare) {
                            "JUARA! +25.000 Koin & NSR 150 SP$dropMsg"
                        } else {
                            "JUARA TURNAMEN! +25.000 Koin$dropMsg"
                        }
                    } else {
                        tourState = tourState.copy(roundIndex = tourState.roundIndex + 1)
                    }
                } else {
                    tourState = tourState.copy(isEliminated = true)
                }
            }

            // Pink Slip (Taruhan Motor) transfer & protection!
            if (result.pinkSlipBet) {
                if (result.won && result.pinkSlipWonBikeId != null) {
                    val wonBike = BikeCatalog.byId(result.pinkSlipWonBikeId)
                    if (wonBike.id !in owned) {
                        owned = owned + wonBike.id
                        notice = "TARUHAN MOTOR MENANG! ${wonBike.shortName} masuk garasimu!"
                    } else {
                        val cashEq = (wonBike.price * 0.55f).roundToInt().coerceAtLeast(1500)
                        coins += cashEq
                        notice = "TARUHAN MENANG! Kamu sudah punya ${wonBike.shortName}, dapat +${formatCoins(cashEq)}!"
                    }
                } else if (!result.won && result.pinkSlipLostBikeId != null && owned.size > 1) {
                    val lostBike = BikeCatalog.byId(result.pinkSlipLostBikeId)
                    owned = owned - lostBike.id
                    if (selectedId == lostBike.id) selectedId = owned.first()
                    notice = "KALAH TARUHAN! ${lostBike.shortName} diambil lawan..."
                }
            }

            // Sponsor bonus per win
            if (result.won && !result.raidCaught) {
                coins += state.progress.activeSponsor.bonusPerWin
            }

            // Permanent Jockey win salary, level up, and morale shift!
            if (result.usedJockeyMode == JockeyControlMode.PERMANENT && nextPermJockey != null && !result.raidCaught) {
                if (result.won) {
                    val salary = nextPermJockey.candidate.winSalary.coerceAtMost(coins)
                    coins = (coins - salary).coerceAtLeast(0)
                    val newWins = nextPermJockey.wins + 1
                    val newLevel = (1 + newWins / 3).coerceAtMost(10)
                    nextPermJockey = nextPermJockey.copy(
                        wins = newWins,
                        level = newLevel,
                        morale = (nextPermJockey.morale + 8).coerceAtMost(100),
                    )
                } else {
                    val drop = if (result.engineBlown) 18 else 9
                    nextPermJockey = nextPermJockey.copy(morale = (nextPermJockey.morale - drop).coerceAtLeast(15))
                }
            }

            // 2v2 Team Match (both 4-Pack & Relay) completion reward!
            val teamState = result.teamMatchState
            if ((result.mode == RaceMode.TEAM_2V2 || result.mode == RaceMode.TEAM_2V2_RELAY) && teamState != null && teamState.isSeriesFinished) {
                if (teamState.playerTeamWon) {
                    coins += 1800
                    notice = "TIM MENANG ${teamState.playerTeamScore}-${teamState.enemyTeamScore}! +1.800 Koin!"
                } else {
                    notice = "TIM KALAH ${teamState.playerTeamScore}-${teamState.enemyTeamScore}."
                }
            }

            // Deduct oil condition after every real race (-8..-14%)!
            val curOil = state.oilOf(racedBike.id)
            val oilLoss = if (result.engineBlown) 22 else if (!result.raidCaught && !result.falseStart) Random.nextInt(8, 15) else 0
            val nextOilMap = state.progress.oilConditionByBike + (racedBike.id to (curOil - oilLoss).coerceAtLeast(0))

            // Deduct 1 race from paid fuel pack if equipped
            val usedFuel = state.progress.equippedFuelOf(racedBike.id)
            var nextFuelStock = state.progress.fuelRacesRemaining
            var nextEquippedFuel = state.progress.equippedFuelByBike
            if (!usedFuel.isFree && !result.raidCaught) {
                val left = (state.progress.fuelStockOf(usedFuel) - 1).coerceAtLeast(0)
                nextFuelStock = nextFuelStock + (usedFuel.key to left)
                if (left <= 0) {
                    nextEquippedFuel = nextEquippedFuel + (racedBike.id to FuelType.BENSIN)
                }
            }

            // Daily mission progress tracking
            val today = DailyMissionCatalog.currentDayKey()
            val prevProg = if (state.progress.dailyMissionDayKey == today) state.progress.dailyMissionProgress.toMutableMap() else mutableMapOf()
            val prevClaimed = if (state.progress.dailyMissionDayKey == today) state.progress.dailyMissionClaimedIds else emptySet()
            val engBike = state.progress.swappedEngineBikeOf(racedBike.id) ?: racedBike
            fun bump(id: String) { prevProg[id] = (prevProg[id] ?: 0) + 1 }
            if (result.won) bump("win_any")
            if (result.won && racedBike.isBebek) bump("win_bebek")
            if (!result.falseStart && !result.engineBlown && !result.raidCaught && result.distance == RaceDistance.M201 && result.playerTimeSec in 0.1f..7.99f) bump("sub8_201")
            if (result.won && result.betCoins > 0) bump("win_bet")
            if (engBike.isTwoStroke || racedBike.isTwoStroke) bump("race_2t")
            if (result.won && result.mode == RaceMode.OFFICIAL_DRAG) bump("win_official")
            if (teamState != null && teamState.isSeriesFinished && teamState.playerTeamWon) bump("win_team")
            if (racedBike.isSleepEngine) bump("race_sleep")

            // Rotate Used Market listings after every race!
            val newListings = UsedMarketGenerator.generateListings(6)

            // ── Post-race hooks for 15 new features ──
            var nextSponsor = state.progress.activeSponsorContract
            if (nextSponsor != null && !result.raidCaught) {
                val def = nextSponsor.def
                val goalHit = when (def.goalType) {
                    ContractGoalType.WINS -> if (result.won) 1 else 0
                    ContractGoalType.WHEELIES -> if (!result.falseStart && !result.flippedCrash && result.maxSpeedKmh > 60f) 1 else 0
                    ContractGoalType.TOURNAMENT -> if (result.won && result.mode == RaceMode.TOURNAMENT && result.tournamentRoundIndex == 3) 1 else 0
                }
                if (result.won) {
                    coins += nextSponsor.effectiveWinBonus
                }
                val newProg = nextSponsor.progress + goalHit
                val newUsed = nextSponsor.racesUsed + 1
                nextSponsor = when {
                    newProg >= def.targetCount -> {
                        coins += nextSponsor.effectiveCompletionBonus
                        notice = "Kontrak ${def.brandName} BERHASIL! +${formatCoins(nextSponsor.effectiveCompletionBonus)} & naik level!"
                        nextSponsor.copy(progress = 0, racesUsed = 0, level = nextSponsor.level + 1)
                    }
                    newUsed >= def.raceLimit -> {
                        notice = "Kontrak ${def.brandName} berakhir (target belum tercapai)."
                        null
                    }
                    else -> nextSponsor.copy(progress = newProg, racesUsed = newUsed)
                }
            }

            // Advance in-game day (for Weekend Event Malam Minggu!)
            var nextWeekend = state.progress.weekendEvent
            val nextDay = if (nextWeekend.inGameDay >= 7) 1 else nextWeekend.inGameDay + 1
            if (result.mode == RaceMode.WEEKEND_EVENT && result.won && !result.raidCaught) {
                coins += 950
                nextWeekend = nextWeekend.copy(inGameDay = nextDay, eventWins = nextWeekend.eventWins + 1, lastRewardNote = "Menang Event Malam Minggu +950 Koin!")
                notice = "Malam Minggu GASPOL! Bonus +950 Koin!"
            } else {
                nextWeekend = nextWeekend.copy(inGameDay = nextDay)
            }

            // Frame crack risk on extreme frame mods when crashing/flipping
            var nextFrameMods = state.progress.frameModByBike
            val curFm = state.progress.frameModOf(racedBike.id)
            if (result.flippedCrash && curFm.frameCut > 0.25f && !curFm.isCracked && Random.nextFloat() < (0.35f * curFm.crackRiskMult)) {
                nextFrameMods = nextFrameMods + (racedBike.id to curFm.copy(isCracked = true))
                notice = "RANGKA RETAK karena modif ekstrem & crash! Perbaiki di Bengkel."
            }

            // League Season progression
            var nextLeague = state.progress.leagueSeason
            var nextBasecamp = state.progress.basecamp
            if (result.mode == RaceMode.LEAGUE && !nextLeague.isSeasonFinished && !result.raidCaught) {
                val pPos = if (result.won) 1 else Random.nextInt(2, 5)
                val roundDef = LeagueCatalog.rounds.getOrNull(nextLeague.currentRound - 1)
                if (roundDef != null && result.won) coins += roundDef.rewardCoins
                val updatedEntries = nextLeague.entries.map { e ->
                    val add = when {
                        e.isPlayer -> LeagueCatalog.pointsForPos(pPos)
                        e.isJockey -> LeagueCatalog.pointsForPos(Random.nextInt(1, 5))
                        else -> LeagueCatalog.pointsForPos(Random.nextInt(2, 8))
                    }
                    e.copy(points = e.points + add)
                }
                val newRound = nextLeague.currentRound + 1
                var trophies = nextLeague.trophiesWon
                var sumMsg = "Ronde ${nextLeague.currentRound}: Posisi #$pPos (+${LeagueCatalog.pointsForPos(pPos)} poin)"
                if (newRound > 10) {
                    val champ = updatedEntries.maxByOrNull { it.points }
                    if (champ?.isPlayer == true) {
                        trophies += 1
                        coins += 4500
                        nextBasecamp = nextBasecamp.copy(trophiesCount = nextBasecamp.trophiesCount + 1)
                        sumMsg = "JUARA LIGA MUSIM ${nextLeague.seasonNumber}! +4.500 Koin & Trofi!"
                        notice = sumMsg
                    } else {
                        sumMsg = "Musim ${nextLeague.seasonNumber} selesai! Juara: ${champ?.name ?: "Rival"}"
                    }
                }
                nextLeague = nextLeague.copy(currentRound = newRound, entries = updatedEntries, trophiesWon = trophies, lastSummary = sumMsg)
            }

            // Story Mode chapter clear
            var nextStory = state.progress.storyMode
            if (result.mode == RaceMode.STORY && result.won && !result.raidCaught) {
                val chNum = pendingStoryChapter
                if (chNum != null) {
                    val ch = StoryCatalog.chapters.firstOrNull { it.number == chNum }
                    if (ch != null) {
                        coins += ch.rewardCoins
                        nextStory = nextStory.copy(
                            unlockedChapter = maxOf(nextStory.unlockedChapter, (chNum + 1).coerceAtMost(4)),
                            clearedChapters = nextStory.clearedChapters + chNum,
                        )
                        notice = "${ch.title} SELESAI! +${formatCoins(ch.rewardCoins)} Koin!"
                    }
                    pendingStoryChapter = null
                }
            }

            // Touring Street King unlock next city
            var nextTouring = state.progress.touring
            if (result.mode == RaceMode.TOURING_KING && result.won && !result.raidCaught) {
                val city = nextTouring.currentCity
                coins += city.kingRewardCoins
                val nextCity = CityCatalog.nextCityAfter(city.id)
                val unlockedSet = nextTouring.unlockedCityIds + listOfNotNull(nextCity?.id)
                nextTouring = nextTouring.copy(
                    unlockedCityIds = unlockedSet,
                    defeatedKingCityIds = nextTouring.defeatedKingCityIds + city.id,
                    eventMessage = if (nextCity != null) "Raja ${city.name} kalah! ${nextCity.name} TERBUKA!" else "Semua Raja Kota telah ditaklukkan!",
                )
                notice = nextTouring.eventMessage
            }

            // Living Jockey solo news simulation + wallet + occasional requests
            var nextLj = state.progress.livingJockey
            if (nextPermJockey != null) {
                val soloWin = Random.nextFloat() < nextPermJockey.effectiveSkill
                val delta = if (soloWin) Random.nextInt(120, 320) else -Random.nextInt(40, 120)
                val newWallet = (nextLj.walletCoins + delta).coerceAtLeast(0)
                val shareBack = if (soloWin && Random.nextFloat() < 0.35f) 90 else 0
                if (shareBack > 0) coins += shareBack
                val logLine = if (soloWin) {
                    "${nextPermJockey.candidate.name} menang balap sampingan (+${delta})" + (if (shareBack > 0) " • bagi +$shareBack ke kamu!" else "")
                } else {
                    "${nextPermJockey.candidate.name} kalah tipis di trek kampung (${delta})."
                }
                var ownedJ = nextLj.ownedBikeIds
                var walletAfterBuy = newWallet
                var extraLog: String? = null
                if (walletAfterBuy >= nextLj.savingsGoalCoins && ownedJ.size < 2) {
                    val boughtId = if ("mio_j" !in ownedJ) "mio_j" else "vario_old"
                    walletAfterBuy -= nextLj.savingsGoalCoins
                    ownedJ = ownedJ + boughtId
                    extraLog = "${nextPermJockey.candidate.name} nabung & beli ${BikeCatalog.byId(boughtId).shortName} sendiri!"
                }
                var nextReq = nextLj.activeRequest
                if (nextReq == null && Random.nextFloat() < 0.4f) {
                    nextReq = LivingJockeySim.generateRequest(nextPermJockey.level, ownedJ)
                } else if (nextReq != null) {
                    nextReq = nextReq.copy(ageRaces = nextReq.ageRaces + 1)
                }
                val newLogs = (listOfNotNull(extraLog, logLine) + nextLj.newsLog).take(12)
                nextLj = nextLj.copy(walletCoins = walletAfterBuy, ownedBikeIds = ownedJ, newsLog = newLogs, activeRequest = nextReq, fatigue = (nextLj.fatigue + 6).coerceAtMost(100))
            }

            // Deduct team salaries gently when racing
            val totalSalary = state.progress.fullTeamMembers.sumOf { it.salaryPerRace }
            var nextTeam = state.progress.fullTeamMembers
            if (totalSalary > 0 && !result.raidCaught) {
                if (coins >= totalSalary) {
                    coins -= totalSalary
                } else {
                    nextTeam = nextTeam.map { it.copy(morale = (it.morale - 12).coerceAtLeast(10)) }.filter { it.isPermanentOriginal || it.morale > 18 }
                }
            }

            var updated = state.progress.copy(
                coins = coins,
                ownedBikeIds = owned,
                selectedBikeId = selectedId,
                careerUnlockedChapter = unlockedCh,
                careerClearedStageIds = cleared,
                tournamentWins = tourWins,
                activeTournament = tourState,
                defeatedRivalIds = defeatedRivals,
                unlockedRarePartIds = unlockedRare,
                ownedExhaustBrands = ownedExhausts,
                oilConditionByBike = nextOilMap,
                permanentJockey = nextPermJockey,
                fuelRacesRemaining = nextFuelStock,
                equippedFuelByBike = nextEquippedFuel,
                usedMarketListings = newListings,
                dailyMissionDayKey = today,
                dailyMissionProgress = prevProg,
                dailyMissionClaimedIds = prevClaimed,
                activeSponsorContract = nextSponsor,
                weekendEvent = nextWeekend,
                frameModByBike = nextFrameMods,
                leagueSeason = nextLeague,
                storyMode = nextStory,
                touring = nextTouring,
                livingJockey = nextLj,
                fullTeamMembers = nextTeam,
                basecamp = nextBasecamp,
                wins = state.progress.wins + if (result.won && !result.raidCaught) 1 else 0,
                losses = state.progress.losses + if (!result.won && !result.raidCaught) 1 else 0,
            )
            if (!result.falseStart && !result.engineBlown && !result.flippedCrash && !result.raidCaught && !result.opponentFalseStarted && frames.size >= 3) {
                updated = updated.withBestTimeAndGhost(racedBike.id, result.distance, result.playerTimeSec, frames)
            }
            storage.save(updated)
            state.copy(progress = updated, noticeMessage = notice)
        }
    }

    private var pendingStoryChapter: Int? = null

    // ── Navigation helpers for new screens ──
    fun openCityRoam() { _uiState.update { it.copy(screen = AppScreen.CITY_ROAM, noticeMessage = null) } }
    fun openOwnedWorkshop() { _uiState.update { it.copy(screen = AppScreen.OWNED_WORKSHOP, noticeMessage = null) } }
    fun openLeague() { _uiState.update { it.copy(screen = AppScreen.LEAGUE, noticeMessage = null) } }
    fun openStory() { _uiState.update { it.copy(screen = AppScreen.STORY, noticeMessage = null) } }
    fun openWeekendEvent() { _uiState.update { it.copy(screen = AppScreen.WEEKEND_EVENT, noticeMessage = null) } }
    fun openBasecamp() { _uiState.update { it.copy(screen = AppScreen.BASECAMP, noticeMessage = null) } }
    fun openTouring() { _uiState.update { it.copy(screen = AppScreen.TOURING, noticeMessage = null) } }
    fun openPartsMarket() { _uiState.update { it.copy(screen = AppScreen.PARTS_MARKET, noticeMessage = null) } }
    fun openSponsorContracts() { _uiState.update { it.copy(screen = AppScreen.SPONSOR, noticeMessage = null) } }
    fun openFrameMod() { _uiState.update { it.copy(screen = AppScreen.FRAME_MOD, noticeMessage = null) } }
    fun openEcuMap() { _uiState.update { it.copy(screen = AppScreen.ECU_MAP, noticeMessage = null) } }
    fun openRestoration() { _uiState.update { it.copy(screen = AppScreen.RESTORATION, noticeMessage = null) } }

    // ── Owned Workshop actions ──
    fun workOnWorkshopJob(jobId: String) {
        _uiState.update { state ->
            val ow = state.progress.ownedWorkshop
            val job = ow.activeJobs.firstOrNull { it.id == jobId } ?: return@update state
            if (ow.stockParts < job.jobType.stockUsed && job.progress == 0) {
                soundEngine.playFalseStart()
                return@update state.copy(noticeMessage = "Stok part habis! Kulakan dulu pakai koin.")
            }
            val speed = 1 + ow.hiredStaffIds.sumOf { sid -> WorkshopCatalog.staffPool.firstOrNull { it.id == sid }?.speedBonus ?: 0 } + (if (ow.jockeyHelping) 1 else 0)
            val stockDeduction = if (job.progress == 0) job.jobType.stockUsed else 0
            val nextProg = (job.progress + speed).coerceAtMost(job.jobType.workSteps)
            var coins = state.progress.coins
            var doneCount = ow.totalJobsDone
            var earned = ow.totalEarnedCoins
            val msg: String
            val nextJobs = if (nextProg >= job.jobType.workSteps) {
                coins += job.payoutCoins; doneCount += 1; earned += job.payoutCoins
                soundEngine.playCoin()
                msg = "Selesai garap ${job.customerName}! +${formatCoins(job.payoutCoins)} Koin"
                ow.activeJobs.filterNot { it.id == jobId } + WorkshopCatalog.generateJob(ow.level, doneCount)
            } else {
                soundEngine.playUpgrade()
                msg = "Progress ${job.jobType.label}: $nextProg/${job.jobType.workSteps}"
                ow.activeJobs.map { if (it.id == jobId) it.copy(progress = nextProg) else it }
            }
            val nextOw = ow.copy(stockParts = (ow.stockParts - stockDeduction).coerceAtLeast(0), activeJobs = nextJobs, totalJobsDone = doneCount, totalEarnedCoins = earned)
            val updated = state.progress.copy(coins = coins, ownedWorkshop = nextOw)
            storage.save(updated)
            state.copy(progress = updated, noticeMessage = msg)
        }
    }

    fun restockWorkshopParts() {
        _uiState.update { state ->
            val ow = state.progress.ownedWorkshop
            if (state.progress.coins < ow.restockCost) {
                soundEngine.playFalseStart(); return@update state.copy(noticeMessage = "Koin kurang untuk kulakan part!")
            }
            soundEngine.playUpgrade()
            val updated = state.progress.copy(coins = state.progress.coins - ow.restockCost, ownedWorkshop = ow.copy(stockParts = ow.stockParts + 10))
            storage.save(updated)
            state.copy(progress = updated, noticeMessage = "Kulakan +10 stok part berhasil!")
        }
    }

    fun upgradeOwnedWorkshop() {
        _uiState.update { state ->
            val ow = state.progress.ownedWorkshop
            if (ow.level >= 5) return@update state
            if (state.progress.coins < ow.upgradeCost) {
                soundEngine.playFalseStart(); return@update state.copy(noticeMessage = "Koin kurang untuk upgrade bengkel!")
            }
            soundEngine.playUpgrade()
            val newLvl = ow.level + 1
            val extraJob = WorkshopCatalog.generateJob(newLvl, ow.activeJobs.size)
            val updated = state.progress.copy(coins = state.progress.coins - ow.upgradeCost, ownedWorkshop = ow.copy(level = newLvl, activeJobs = ow.activeJobs + extraJob))
            storage.save(updated)
            state.copy(progress = updated, noticeMessage = "Bengkel naik ke Lv.$newLvl! Pelanggan makin rame & bayaran naik!")
        }
    }

    fun hireWorkshopStaff(staffId: String) {
        _uiState.update { state ->
            val staff = WorkshopCatalog.staffPool.firstOrNull { it.id == staffId } ?: return@update state
            val ow = state.progress.ownedWorkshop
            if (staffId in ow.hiredStaffIds) return@update state
            if (state.progress.coins < staff.hireCost) {
                soundEngine.playFalseStart(); return@update state.copy(noticeMessage = "Koin kurang buat rekrut ${staff.name}!")
            }
            soundEngine.playUpgrade()
            val updated = state.progress.copy(coins = state.progress.coins - staff.hireCost, ownedWorkshop = ow.copy(hiredStaffIds = ow.hiredStaffIds + staffId))
            storage.save(updated)
            state.copy(progress = updated, noticeMessage = "${staff.name} resmi jadi mekanik bengkel!")
        }
    }

    fun toggleJockeyHelpWorkshop() {
        _uiState.update { state ->
            if (state.progress.permanentJockey == null) return@update state.copy(noticeMessage = "Rekrut joki permanen dulu di menu JOKI!")
            val ow = state.progress.ownedWorkshop
            val updated = state.progress.copy(ownedWorkshop = ow.copy(jockeyHelping = !ow.jockeyHelping))
            storage.save(updated)
            state.copy(progress = updated, noticeMessage = if (!ow.jockeyHelping) "Joki bantu kerja di bengkel (+1 cepat)!" else "Joki balik istirahat.")
        }
    }

    // ── League Season actions ──
    fun startLeagueRoundRace() {
        val state = _uiState.value
        val ls = state.progress.leagueSeason
        if (ls.isSeasonFinished) {
            val nextEntries = LeagueCatalog.defaultEntries(state.progress.permanentJockey?.candidate?.name, state.progress.livingJockey.bestBikeId("beat_karbu"))
            val updated = state.progress.copy(leagueSeason = ls.copy(seasonNumber = ls.seasonNumber + 1, currentRound = 1, entries = nextEntries, lastSummary = "Musim baru dimulai!"))
            storage.save(updated)
            _uiState.update { it.copy(progress = updated, noticeMessage = "Musim ${ls.seasonNumber + 1} dimulai!") }
            return
        }
        val roundDef = LeagueCatalog.rounds.getOrElse(ls.currentRound - 1) { LeagueCatalog.rounds.first() }
        val targetId = state.browsingBike.id.takeIf { state.isOwned(it) } ?: state.progress.selectedBikeId
        _uiState.update { it.copy(screen = AppScreen.RACE, noticeMessage = null) }
        _raceSnapshot.value = buildSnapshot(mode = RaceMode.LEAGUE, bikeId = targetId, distance = roundDef.distance)
    }

    // ── Sponsor Contract actions ──
    fun acceptSponsorContract(contractId: String) {
        _uiState.update { state ->
            val def = SponsorContractCatalog.byId(contractId)
            val updated = state.progress.copy(activeSponsorContract = ActiveSponsorContract(contractId = def.id, progress = 0, racesUsed = 0, level = 1))
            storage.save(updated)
            soundEngine.playUpgrade()
            state.copy(progress = updated, noticeMessage = "Kontrak ${def.brandName} aktif! Stiker terpasang di motor.")
        }
    }

    fun dropSponsorContract() {
        _uiState.update { state ->
            val updated = state.progress.copy(activeSponsorContract = null)
            storage.save(updated)
            state.copy(progress = updated, noticeMessage = "Kontrak sponsor dihentikan.")
        }
    }

    // ── Story Mode actions ──
    fun chooseStoryBranch(chapterNum: Int, choice: StoryChoice) {
        _uiState.update { state ->
            if (state.progress.storyMode.chosenBranchByChapter.containsKey(chapterNum)) return@update state
            val nextPj = state.progress.permanentJockey?.let { it.copy(morale = (it.morale + choice.moraleDelta).coerceIn(0, 100)) }
            val updated = state.progress.copy(
                coins = state.progress.coins + choice.bonusCoins,
                permanentJockey = nextPj,
                storyMode = state.progress.storyMode.copy(chosenBranchByChapter = state.progress.storyMode.chosenBranchByChapter + (chapterNum to choice.id)),
            )
            storage.save(updated)
            soundEngine.playCoin()
            state.copy(progress = updated, noticeMessage = "${choice.replyDialog} (+${formatCoins(choice.bonusCoins)} Koin)")
        }
    }

    fun startStoryChapterRace(chapter: StoryChapterDef) {
        val state = _uiState.value
        pendingStoryChapter = chapter.number
        val targetId = state.browsingBike.id.takeIf { state.isOwned(it) } ?: state.progress.selectedBikeId
        _uiState.update { it.copy(screen = AppScreen.RACE, noticeMessage = null) }
        _raceSnapshot.value = buildSnapshot(mode = RaceMode.STORY, bikeId = targetId, distance = chapter.distance)
    }

    // ── Frame Mod actions ──
    fun saveFrameMod(bikeId: String, mod: BikeFrameMod) {
        _uiState.update { state ->
            if (state.progress.coins < BikeFrameMod.APPLY_COST) {
                soundEngine.playFalseStart(); return@update state.copy(noticeMessage = "Koin kurang buat modif rangka (${formatCoins(BikeFrameMod.APPLY_COST)})!")
            }
            val updated = state.progress.copy(coins = state.progress.coins - BikeFrameMod.APPLY_COST, frameModByBike = state.progress.frameModByBike + (bikeId to mod.copy(isCracked = state.progress.frameModOf(bikeId).isCracked)))
            storage.save(updated)
            soundEngine.playUpgrade()
            state.copy(progress = updated, noticeMessage = "Modif rangka diterapkan & langsung kelihatan di motor!")
        }
    }

    fun resetFrameMod(bikeId: String) {
        _uiState.update { state ->
            val updated = state.progress.copy(frameModByBike = state.progress.frameModByBike + (bikeId to BikeFrameMod.STOCK))
            storage.save(updated)
            state.copy(progress = updated, noticeMessage = "Rangka balik ke standar.")
        }
    }

    fun repairCrackedFrame(bikeId: String) {
        _uiState.update { state ->
            val fm = state.progress.frameModOf(bikeId)
            if (!fm.isCracked) return@update state
            if (state.progress.coins < fm.repairCost) {
                soundEngine.playFalseStart(); return@update state.copy(noticeMessage = "Koin kurang buat las rangka!")
            }
            val updated = state.progress.copy(coins = state.progress.coins - fm.repairCost, frameModByBike = state.progress.frameModByBike + (bikeId to fm.copy(isCracked = false)))
            storage.save(updated)
            soundEngine.playUpgrade()
            state.copy(progress = updated, noticeMessage = "Rangka selesai dilas & kuat lagi!")
        }
    }

    // ── ECU Mapping actions ──
    fun selectEcuSlot(slot: EcuMapSlot) {
        _uiState.update { state ->
            val updated = state.progress.copy(activeEcuMapSlotKey = slot.key)
            storage.save(updated)
            state.copy(progress = updated, noticeMessage = "Map ECU aktif: ${slot.label}")
        }
    }

    fun saveEcuCurve(slot: EcuMapSlot, curve: EcuMapCurve) {
        _uiState.update { state ->
            val updated = state.progress.copy(ecuMapsBySlot = state.progress.ecuMapsBySlot + (slot.key to curve), activeEcuMapSlotKey = slot.key)
            storage.save(updated)
            soundEngine.playUpgrade()
            state.copy(progress = updated, noticeMessage = "Map ${slot.label} disimpan!")
        }
    }

    // ── Parts Market actions ──
    fun buyMarketPart(partId: String) {
        _uiState.update { state ->
            val pm = state.progress.partsMarket
            val price = ((pm.todayPrices[partId] ?: 300) * state.progress.touring.currentCity.priceMult).roundToInt()
            if (state.progress.coins < price) {
                soundEngine.playFalseStart(); return@update state.copy(noticeMessage = "Koin kurang buat beli part!")
            }
            val newInv = pm.inventory + (partId to ((pm.inventory[partId] ?: 0) + 1))
            val updated = state.progress.copy(coins = state.progress.coins - price, partsMarket = pm.copy(inventory = newInv))
            storage.save(updated)
            soundEngine.playUpgrade()
            state.copy(progress = updated, noticeMessage = "Part terbeli (${formatCoins(price)})!")
        }
    }

    fun sellMarketPart(partId: String) {
        _uiState.update { state ->
            val pm = state.progress.partsMarket
            val ownedQty = pm.inventory[partId] ?: 0
            if (ownedQty <= 0) return@update state
            val price = ((pm.todayPrices[partId] ?: 300) * state.progress.touring.currentCity.priceMult * 0.94f).roundToInt()
            val newInv = pm.inventory + (partId to (ownedQty - 1))
            val updated = state.progress.copy(coins = state.progress.coins + price, partsMarket = pm.copy(inventory = newInv))
            storage.save(updated)
            soundEngine.playCoin()
            state.copy(progress = updated, noticeMessage = "Part terjual +${formatCoins(price)} Koin!")
        }
    }

    fun haggleRareOffer(offerPrice: Int) {
        _uiState.update { state ->
            val pm = state.progress.partsMarket
            val offer = pm.rareOffer ?: return@update state
            if (offer.sellerAnger >= 3) return@update state.copy(noticeMessage = "Penjual udah ngambek, besok lagi ya!")
            if (offerPrice >= offer.minAcceptPrice) {
                if (state.progress.coins < offerPrice) {
                    soundEngine.playFalseStart(); return@update state.copy(noticeMessage = "Koin kurang buat bayar hasil tawar!")
                }
                val rp = RarePartCatalog.byId(offer.rarePartId)
                val updated = state.progress.copy(
                    coins = state.progress.coins - offerPrice,
                    unlockedRarePartIds = state.progress.unlockedRarePartIds + offer.rarePartId,
                    partsMarket = pm.copy(rareOffer = null),
                )
                storage.save(updated)
                soundEngine.playCoin()
                state.copy(progress = updated, noticeMessage = "DEAL! Dapat ${rp?.name ?: "Part Langka"} seharga ${formatCoins(offerPrice)}!")
            } else {
                val nextAnger = offer.sellerAnger + 1
                val updated = state.progress.copy(partsMarket = pm.copy(rareOffer = offer.copy(sellerAnger = nextAnger)))
                storage.save(updated)
                soundEngine.playFalseStart()
                state.copy(progress = updated, noticeMessage = if (nextAnger >= 3) "Terlalu murah! Penjual marah & batal jual." else "Kurang bos, naikkan lagi! (Emosi penjual $nextAnger/3)")
            }
        }
    }

    // ── Weekend Event actions ──
    fun startWeekendEventRace() {
        val state = _uiState.value
        val targetId = state.browsingBike.id.takeIf { state.isOwned(it) } ?: state.progress.selectedBikeId
        _uiState.update { it.copy(screen = AppScreen.RACE, noticeMessage = null) }
        _raceSnapshot.value = buildSnapshot(mode = RaceMode.WEEKEND_EVENT, bikeId = targetId, distance = state.selectedDistance)
    }

    fun advanceToWeekendDay() {
        _uiState.update { state ->
            val updated = state.progress.copy(weekendEvent = state.progress.weekendEvent.copy(inGameDay = 6))
            storage.save(updated)
            state.copy(progress = updated, noticeMessage = "Sekarang sudah Malam Minggu! Event aktif!")
        }
    }

    // ── City Roam duel ──
    fun startCityNpcDuel(npc: CityNpcRider) {
        val state = _uiState.value
        val targetId = state.browsingBike.id.takeIf { state.isOwned(it) } ?: state.progress.selectedBikeId
        _uiState.update { it.copy(screen = AppScreen.RACE, noticeMessage = null) }
        _raceSnapshot.value = buildSnapshot(mode = RaceMode.CITY_DUEL, bikeId = targetId, distance = RaceDistance.M201, betCoins = npc.betCoins)
    }

    // ── Full Team & Living Jockey actions ──
    fun hireFullTeamMember(member: FullTeamMember) {
        _uiState.update { state ->
            val list = state.progress.fullTeamMembers
            if (list.any { it.id == member.id }) return@update state
            val countRole = list.count { it.role == member.role }
            val limit = if (member.role == FullTeamRole.JOCKEY) 3 else 1
            if (countRole >= limit) {
                return@update state.copy(noticeMessage = "Slot ${member.role.label} sudah penuh (max $limit)!")
            }
            if (state.progress.coins < member.hireCost) {
                soundEngine.playFalseStart(); return@update state.copy(noticeMessage = "Koin kurang buat rekrut ${member.name}!")
            }
            soundEngine.playUpgrade()
            val updated = state.progress.copy(coins = state.progress.coins - member.hireCost, fullTeamMembers = list + member)
            storage.save(updated)
            state.copy(progress = updated, noticeMessage = "${member.name} bergabung ke tim!")
        }
    }

    fun fireFullTeamMember(memberId: String) {
        _uiState.update { state ->
            val next = state.progress.fullTeamMembers.filterNot { it.id == memberId && !it.isPermanentOriginal }
            val updated = state.progress.copy(fullTeamMembers = next)
            storage.save(updated)
            state.copy(progress = updated, noticeMessage = "Anggota tim dilepas.")
        }
    }

    fun assignBikeToJockey(bikeId: String?) {
        _uiState.update { state ->
            val updated = state.progress.copy(livingJockey = state.progress.livingJockey.copy(assignedPlayerBikeId = bikeId))
            storage.save(updated)
            state.copy(progress = updated, noticeMessage = if (bikeId != null) "${BikeCatalog.byId(bikeId).shortName} diserahkan ke joki permanen!" else "Motor dikembalikan ke garasi pemain.")
        }
    }

    fun giftJockeyCoins(amount: Int = 300) {
        _uiState.update { state ->
            if (state.progress.coins < amount) {
                soundEngine.playFalseStart(); return@update state.copy(noticeMessage = "Koin kurang buat kasih bonus joki!")
            }
            val lj = state.progress.livingJockey
            val pj = state.progress.permanentJockey?.let { it.copy(morale = (it.morale + 10).coerceAtMost(100)) }
            val updated = state.progress.copy(
                coins = state.progress.coins - amount,
                permanentJockey = pj,
                livingJockey = lj.copy(walletCoins = lj.walletCoins + amount, newsLog = (listOf("Kamu kasih bonus +${formatCoins(amount)} ke joki!") + lj.newsLog).take(12)),
            )
            storage.save(updated)
            soundEngine.playCoin()
            state.copy(progress = updated, noticeMessage = "Bonus terkirim, morale joki naik!")
        }
    }

    fun respondJockeyRequest(action: String) {
        _uiState.update { state ->
            val lj = state.progress.livingJockey
            val req = lj.activeRequest ?: return@update state
            var coins = state.progress.coins
            var pj = state.progress.permanentJockey
            var ownedJ = lj.ownedBikeIds
            var refusals = lj.refusalCount
            val msg: String
            var nextReq: JockeyRequest? = null
            when (action) {
                "give" -> {
                    if (coins < req.costCoins) {
                        soundEngine.playFalseStart(); return@update state.copy(noticeMessage = "Koin kurang buat turutin permintaan joki!")
                    }
                    coins -= req.costCoins
                    pj = pj?.copy(morale = (pj.morale + req.rewardMorale).coerceAtMost(100))
                    if (req.targetBikeId != null) ownedJ = (ownedJ + req.targetBikeId).distinct()
                    msg = "Permintaan dipenuhi! Morale joki +${req.rewardMorale}%."
                    soundEngine.playUpgrade()
                }
                "later" -> {
                    nextReq = req
                    msg = "Joki oke nunggu sebentar."
                }
                else -> {
                    refusals += 1
                    pj = pj?.copy(morale = (pj.morale - 14).coerceAtLeast(10))
                    msg = "Ditolak! Morale joki turun."
                }
            }
            val updated = state.progress.copy(
                coins = coins,
                permanentJockey = pj,
                livingJockey = lj.copy(ownedBikeIds = ownedJ, activeRequest = nextReq, refusalCount = refusals, newsLog = (listOf(msg) + lj.newsLog).take(12)),
            )
            storage.save(updated)
            state.copy(progress = updated, noticeMessage = msg)
        }
    }

    fun setJockeyRideMode(mode: JockeyRideMode) {
        _uiState.update { state ->
            val lj = state.progress.livingJockey
            val pj = state.progress.permanentJockey
            if (mode != JockeyRideMode.HOME && pj == null) {
                return@update state.copy(noticeMessage = "Rekrut joki permanen dulu di menu JOKI!")
            }
            if (mode != JockeyRideMode.HOME && (pj?.morale ?: 0) < 28) {
                return@update state.copy(noticeMessage = "Joki lagi drop morale / capek, kasih bonus atau istirahat dulu!")
            }
            val updated = state.progress.copy(livingJockey = lj.copy(rideMode = mode))
            storage.save(updated)
            state.copy(progress = updated, noticeMessage = "Mode joki: ${mode.label}")
        }
    }

    fun suggestJockeyTune(afr: Int, rearSprocket: Int) {
        _uiState.update { state ->
            val lj = state.progress.livingJockey
            val accepts = Random.nextFloat() < 0.72f
            val nextTune = if (accepts) lj.tuningStyle.copy(carbAfr = afr, rearSprocket = rearSprocket) else lj.tuningStyle
            val msg = if (accepts) "Joki setuju nyoba settingan AFR $afr / gear $rearSprocket!" else "Joki bilang: \"Enakan gaya lama gua dulu bos!\""
            val updated = state.progress.copy(livingJockey = lj.copy(tuningStyle = nextTune, newsLog = (listOf(msg) + lj.newsLog).take(12)))
            storage.save(updated)
            state.copy(progress = updated, noticeMessage = msg)
        }
    }

    // ── Junker Restoration actions ──
    fun buyJunkerBike(offer: JunkerOffer) {
        _uiState.update { state ->
            if (offer.bikeId in state.progress.ownedBikeIds) {
                return@update state.copy(noticeMessage = "Kamu sudah punya motor ini!")
            }
            if (state.progress.coins < offer.askPrice) {
                soundEngine.playFalseStart(); return@update state.copy(noticeMessage = "Koin kurang buat beli rongsok!")
            }
            val updated = state.progress.copy(
                coins = state.progress.coins - offer.askPrice,
                ownedBikeIds = state.progress.ownedBikeIds + offer.bikeId,
                conditionByBike = state.progress.conditionByBike + (offer.bikeId to BikeCondition.RONGSOK),
                restorationStageByBike = state.progress.restorationStageByBike + (offer.bikeId to 0),
                selectedBikeId = offer.bikeId,
            )
            storage.save(updated)
            soundEngine.playUpgrade()
            state.copy(progress = updated, noticeMessage = "Bahan restorasi terbeli! Lanjutkan di Bengkel → Restorasi.")
        }
    }

    fun advanceRestoration(bikeId: String) {
        _uiState.update { state ->
            val bike = BikeCatalog.byId(bikeId)
            val cur = state.progress.restorationStageOf(bikeId)
            if (cur >= 5) return@update state
            val cost = RestorationCatalog.costForNextStage(bike, cur)
            if (state.progress.coins < cost) {
                soundEngine.playFalseStart(); return@update state.copy(noticeMessage = "Koin kurang (${formatCoins(cost)})!")
            }
            val next = cur + 1
            val cond = if (next >= 5) BikeCondition.SEHAT else if (next >= 3) BikeCondition.LUMAYAN else BikeCondition.RONGSOK
            val updated = state.progress.copy(
                coins = state.progress.coins - cost,
                restorationStageByBike = state.progress.restorationStageByBike + (bikeId to next),
                conditionByBike = state.progress.conditionByBike + (bikeId to cond),
            )
            storage.save(updated)
            soundEngine.playUpgrade()
            state.copy(progress = updated, noticeMessage = "${bike.shortName}: ${RestorationStage.fromStep(next).label}!")
        }
    }

    // ── Basecamp actions ──
    fun upgradeBasecamp() {
        _uiState.update { state ->
            val bc = state.progress.basecamp
            if (bc.level >= 4) return@update state
            val nextTier = BasecampTier.fromLevel(bc.level + 1)
            if (state.progress.coins < nextTier.upgradeCost) {
                soundEngine.playFalseStart(); return@update state.copy(noticeMessage = "Koin kurang (${formatCoins(nextTier.upgradeCost)})!")
            }
            val updated = state.progress.copy(coins = state.progress.coins - nextTier.upgradeCost, basecamp = bc.copy(level = nextTier.level))
            storage.save(updated)
            soundEngine.playUpgrade()
            state.copy(progress = updated, noticeMessage = "Basecamp naik ke ${nextTier.label}!")
        }
    }

    fun customizeBasecamp(wallHex: Long, bannerText: String) {
        _uiState.update { state ->
            val updated = state.progress.copy(basecamp = state.progress.basecamp.copy(wallColorHex = wallHex, bannerText = bannerText.ifBlank { "BALAP MALAM" }.take(18)))
            storage.save(updated)
            state.copy(progress = updated, noticeMessage = "Tampilan Basecamp diperbarui!")
        }
    }

    // ── Touring actions ──
    fun travelToCity(cityId: String) {
        _uiState.update { state ->
            val t = state.progress.touring
            val target = CityCatalog.byId(cityId)
            if (cityId !in t.unlockedCityIds) return@update state.copy(noticeMessage = "Kota masih terkunci! Kalahkan Raja Kota sebelumnya.")
            if (cityId == t.currentCityId) return@update state
            val fuelNeed = target.fuelCost.coerceAtLeast(15)
            if (t.fuelPercent < fuelNeed) {
                return@update state.copy(noticeMessage = "Bensin kurang ($fuelNeed% dibutuhkan)! Isi bensin dulu atau panggil bantuan.")
            }
            val nextFuel = (t.fuelPercent - fuelNeed).coerceAtLeast(0)
            val msg = if (state.progress.livingJockey.rideMode != JockeyRideMode.HOME) {
                "Sampai di ${target.name} bareng joki! (-$fuelNeed% bensin)"
            } else "Sampai di ${target.name}! (-$fuelNeed% bensin)"
            val updated = state.progress.copy(touring = t.copy(currentCityId = target.id, fuelPercent = nextFuel, eventMessage = msg))
            storage.save(updated)
            soundEngine.playShiftPop()
            state.copy(progress = updated, noticeMessage = msg)
        }
    }

    fun returnToHomeCity() {
        travelToCity("kota_awal")
    }

    fun refuelTouring(rescue: Boolean = false) {
        _uiState.update { state ->
            val cost = if (rescue) 350 else 140
            if (state.progress.coins < cost) {
                soundEngine.playFalseStart(); return@update state.copy(noticeMessage = "Koin kurang (${formatCoins(cost)})!")
            }
            val updated = state.progress.copy(coins = state.progress.coins - cost, touring = state.progress.touring.copy(fuelPercent = 100, eventMessage = if (rescue) "Dibantu mobil towing & isi penuh!" else "Bensin terisi penuh 100%!"))
            storage.save(updated)
            soundEngine.playUpgrade()
            state.copy(progress = updated, noticeMessage = "Bensin penuh 100%!")
        }
    }

    fun challengeCurrentCityKing() {
        val state = _uiState.value
        val city = state.progress.touring.currentCity
        val targetId = state.browsingBike.id.takeIf { state.isOwned(it) } ?: state.progress.selectedBikeId
        _uiState.update { it.copy(screen = AppScreen.RACE, noticeMessage = null) }
        _raceSnapshot.value = buildSnapshot(mode = RaceMode.TOURING_KING, bikeId = targetId, distance = RaceDistance.M402)
    }

    override fun onCleared() {
        soundEngine.stopEngineLoop()
        super.onCleared()
    }
}

fun formatCoins(value: Int): String {
    val s = value.toString()
    val sb = StringBuilder()
    var count = 0
    for (i in s.length - 1 downTo 0) {
        if (count > 0 && count % 3 == 0) sb.append('.')
        sb.append(s[i])
        count++
    }
    return sb.reverse().toString()
}
