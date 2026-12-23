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
    NIGHT_MARKET,
    RARE_TIPS,
    MECHANIC_DUEL_SETUP,
    BLACK_MARKET,
    V7_MODE_HUB,
}

data class MainUiState(
    val screen: AppScreen = AppScreen.MAIN_MENU,
    val progress: SavedProgress = SavedProgress(),
    val browsingBikeIndex: Int = 0,
    val activeV7HubMode: RaceMode = RaceMode.ESTAFET_3,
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
            JockeyControlMode.SECOND -> progress.jockeyTransfer.secondJockey?.let { sj ->
                when (sj.trait) {
                    com.example.data.JockeyTrait.BEBEK_ONLY -> 56
                    com.example.data.JockeyTrait.MOGE_PRO -> 64
                    com.example.data.JockeyTrait.LAUNCH_BEAST -> 58
                    else -> 60
                }
            }
            JockeyControlMode.ROOKIE -> 56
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

    private fun jockeyUnavailableReason(progress: SavedProgress, bikeId: String): String? {
        val pj = progress.permanentJockey ?: return "Belum punya joki permanen (rekrut di menu JOKI)."
        if (progress.jockeyDuel.injuredRacesLeft > 0) return "Joki cedera (${progress.jockeyDuel.injuredRacesLeft} balap lagi)."
        if (progress.jockeyBusiness.busyRefusingRide) return "Joki sibuk ngurus usahanya yang lagi rame!"
        if (progress.restorationStageOf(bikeId) < 3) return "Motor masih dibongkar, belum siap digas joki!"
        if (pj.morale < 22) return "Joki lagi ngambek/capek (morale ${pj.morale}%)."
        return null
    }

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
        customOpponent: com.example.game.OpponentSetup? = null,
        isSpectatorDuel: Boolean = false,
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
        val refusal = jockeyUnavailableReason(state.progress, bike.id)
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
            hasAntiOverheat = state.progress.hasAntiOverheat(bike.id),
            hasOilCooler = state.progress.hasOilCooler(bike.id),
            customOpponent = customOpponent,
            isSpectatorDuel = isSpectatorDuel,
            jockeyCanRun = refusal == null,
            jockeyRefusalReason = refusal,
            secondJockey = state.progress.jockeyTransfer.secondJockey,
            rookieDriver = state.progress.rookie.takeIf { it.isGraduated },
            blackMarketItems = state.progress.equippedBlackMarketOf(bike.id),
            bigBikePartLevels = state.progress.bigBikePartsOf(bike.id),
            manualShiftMode = state.progress.balancing.manualShiftMode,
            driverWinStreak = state.progress.balancing.driverWinStreak,
            driverLoseStreak = state.progress.balancing.driverLoseStreak,
            jockeyAutoSuggestRaka = refusal != null && state.progress.rookie.isGraduated && state.progress.balancing.rakaReady,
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
        } else if (bike.isBlackMarketOnly) {
            soundEngine.playFalseStart()
            _uiState.update { it.copy(noticeMessage = "Motor tanpa surat! Cuma dijual di Pasar Gelap (buka tiap malam).") }
        } else if (bike.requiredLicenseTier > state.progress.unlockedLicenseLevel) {
            val req = LicenseCatalog.byLevel(bike.requiredLicenseTier)
            soundEngine.playFalseStart()
            _uiState.update { it.copy(noticeMessage = "Butuh ${req.name}! Reputasi ≥${req.reqReputation} ATAU bayar ${formatCoins(req.coinPrice)} Koin langsung di Dealer.") }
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

        // Allow AI jockey (Rental / Permanent) across ALL modes!
        val allowsJockey = mode != RaceMode.ROOKIE_DEBUT && mode != RaceMode.JOCKEY_SPAR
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
    fun restartReplay() { _raceSnapshot.update { raceEngine.restartReplay(it) } }
    fun scrubReplay(fraction: Float) { _raceSnapshot.update { raceEngine.scrubReplay(it, fraction) } }
    fun setReplaySpeed(speed: Float) { _raceSnapshot.update { raceEngine.setReplaySpeed(it, speed) } }
    fun toggleReplayPause() { _raceSnapshot.update { raceEngine.toggleReplayPause(it) } }
    fun closeReplay() { _raceSnapshot.update { raceEngine.stopReplay(it) } }
    fun giveJockeyInstruction(instruction: JockeyInstruction) { _raceSnapshot.update { raceEngine.giveJockeyInstruction(it, instruction) } }
    fun shiftDown() { _raceSnapshot.update { raceEngine.shiftDown(it) } }
    fun instructJockeyDownshift() { _raceSnapshot.update { raceEngine.instructJockeyDownshift(it) } }
    fun toggleManualShiftMode() {
        _uiState.update { state ->
            val next = !state.progress.balancing.manualShiftMode
            val updated = state.progress.copy(balancing = state.progress.balancing.copy(manualShiftMode = next))
            storage.save(updated)
            _raceSnapshot.update { it.copy(manualShiftMode = next) }
            state.copy(progress = updated, noticeMessage = if (next) "Transmisi MANUAL aktif (GIGI - / GIGI +)!" else "Transmisi standar aktif.")
        }
    }

    fun setRaceDriverMode(mode: JockeyControlMode) {
        val state = _uiState.value
        val snap = _raceSnapshot.value
        val bike = snap.playerBike
        var reason: String? = null
        when (mode) {
            JockeyControlMode.PERMANENT -> reason = jockeyUnavailableReason(state.progress, bike.id)
            JockeyControlMode.SECOND -> {
                val sj = state.progress.jockeyTransfer.secondJockey
                reason = when {
                    sj == null -> "Belum ada Joki Kedua! Rekrut dulu di menu TIM → JOKI."
                    sj.injuredRacesLeft > 0 -> "${sj.name} lagi cedera (${sj.injuredRacesLeft} balap lagi)."
                    sj.fatigue >= 85 -> "${sj.name} kecapekan (${sj.fatigue}%), istirahatin dulu!"
                    else -> null
                }
            }
            JockeyControlMode.ROOKIE -> {
                val rk = state.progress.rookie
                val bl = state.progress.balancing
                reason = when {
                    !rk.isGraduated -> "${rk.name} belum lulus jadi joki cadangan! Selesaikan latihannya di Basecamp."
                    bl.rakaInjuredRacesLeft > 0 -> "${rk.name} lagi cedera (${bl.rakaInjuredRacesLeft} balap)."
                    bl.rakaFatigue >= 85 -> "${rk.name} kecapekan (${bl.rakaFatigue}%), istirahatin dulu!"
                    else -> null
                }
            }
            else -> reason = null
        }
        if (reason != null) {
            soundEngine.playFalseStart()
            val suggestRaka = mode == JockeyControlMode.PERMANENT && state.progress.rookie.isGraduated && state.progress.balancing.rakaReady
            _uiState.update { it.copy(noticeMessage = reason) }
            _raceSnapshot.update { it.copy(jockeyCanRun = false, jockeyRefusalReason = reason, jockeyAutoSuggestRaka = suggestRaka) }
            return
        }
        val updated = state.progress.copy(jockeyControlModeKey = mode.key)
        storage.save(updated)
        _uiState.update { it.copy(progress = updated, noticeMessage = null) }
        val perm = updated.permanentJockey
        val second = updated.jockeyTransfer.secondJockey
        val rk = updated.rookie
        val isAi = mode != JockeyControlMode.SELF
        _raceSnapshot.update {
            it.copy(
                jockeyControlMode = mode,
                activePermanentJockey = if (mode == JockeyControlMode.PERMANENT) perm else null,
                activeSecondJockey = if (mode == JockeyControlMode.SECOND) second else null,
                activeRookieDriver = if (mode == JockeyControlMode.ROOKIE) rk else null,
                isAiDrivingPlayerBike = isAi,
                jockeyCanRun = true,
                jockeyRefusalReason = null,
                driverTrait = if (mode == JockeyControlMode.SECOND) second?.trait else null,
                driverFatiguePct = if (mode == JockeyControlMode.SECOND) second?.fatigue ?: 0 else if (mode == JockeyControlMode.ROOKIE) updated.balancing.rakaFatigue else 0,
                activeDriverLabel = when {
                    mode == JockeyControlMode.PERMANENT && perm != null -> "Joki: ${perm.candidate.name} (Lv.${perm.level})"
                    mode == JockeyControlMode.SECOND && second != null -> "Joki 2: ${second.name}"
                    mode == JockeyControlMode.ROOKIE -> "Cadangan: ${rk.name} (Lv.${rk.level})"
                    else -> "Kamu"
                },
                activeDriverQuote = when {
                    mode == JockeyControlMode.PERMANENT -> perm?.candidate?.quoteBefore
                    mode == JockeyControlMode.SECOND -> "\"Gas bos, sesuai gaya ${second?.trait?.label ?: "gua"}!\""
                    mode == JockeyControlMode.ROOKIE -> "\"Siap belajar bang, jangan terlalu galak ya!\""
                    else -> null
                },
            )
        }
    }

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
        val snapDone = _raceSnapshot.value
        if (snapDone.isTestRide) {
            _uiState.update { it.copy(noticeMessage = "Test ride ${racedBike.shortName} selesai! Tanpa hadiah & motor aman.") }
            return
        }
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

            // Deduct oil condition after every real race (Oil Cooler cuts wear ~50%!)
            val curOil = state.oilOf(racedBike.id)
            val rawLoss = if (result.engineBlown) 22 else if (!result.raidCaught && !result.falseStart) Random.nextInt(8, 15) else 0
            val oilLoss = if (state.progress.hasOilCooler(racedBike.id)) (rawLoss * 0.5f).roundToInt().coerceAtLeast(1) else rawLoss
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

            // ── Post-race hooks for 10 new rivalry/event features ──
            var nextRw = state.progress.rivalWorkshop
            nextRw = nextRw.copy(
                playerClosedRacesLeft = (nextRw.playerClosedRacesLeft - 1).coerceAtLeast(0),
                rivalClosedRacesLeft = (nextRw.rivalClosedRacesLeft - 1).coerceAtLeast(0),
                duelCooldownRaces = (nextRw.duelCooldownRaces - 1).coerceAtLeast(0),
            )
            if (result.mode == RaceMode.RIVAL_WORKSHOP_DUEL && !result.raidCaught) {
                if (result.won) {
                    nextRw = nextRw.copy(
                        rivalClosedRacesLeft = 3,
                        playerReputation = (nextRw.playerReputation + 14).coerceAtMost(100),
                        rivalReputation = (nextRw.rivalReputation - 14).coerceAtLeast(15),
                        playerWinsVsRival = nextRw.playerWinsVsRival + 1,
                        duelCooldownRaces = 4,
                        lastGossip = "Bengkel Bintang Kilat tutup sementara! Pelanggan pindah ke tempatmu!",
                    )
                    notice = "Menang duel! Bengkel rival tutup 3 balap & reputasi naik!"
                } else {
                    nextRw = nextRw.copy(
                        playerClosedRacesLeft = 2,
                        playerReputation = (nextRw.playerReputation - 10).coerceAtLeast(15),
                        rivalReputation = (nextRw.rivalReputation + 10).coerceAtMost(100),
                        rivalWinsVsPlayer = nextRw.rivalWinsVsPlayer + 1,
                        duelCooldownRaces = 4,
                        lastGossip = "Koh Anton tertawa sombong karena menang duel bengkel...",
                    )
                    notice = "Kalah duel bengkel! Bengkelmu sepi sementara (2 balap)."
                }
            } else {
                if (nextRw.pendingBadOffer == null && Random.nextFloat() < 0.25f) {
                    nextRw = nextRw.copy(pendingBadOffer = RivalWorkshopCatalog.makeBadOffer())
                }
                if (Random.nextFloat() < 0.30f) {
                    nextRw = nextRw.copy(lastGossip = RivalWorkshopCatalog.gossips.random())
                }
            }

            // Rare part tips expiry & occasional new tip
            var nextTips = state.progress.rarePartTips
            val keptTips = nextTips.activeTips.map { it.copy(racesLeft = it.racesLeft - 1) }.filter { it.racesLeft > 0 }
            val spawnedTip = if (keptTips.size < 3 && Random.nextFloat() < 0.35f) {
                keptTips + RarePartTipCatalog.generateTip(RarePartTipSource.entries.random(), state.progress.rookie.dreamBikeId)
            } else keptTips
            nextTips = nextTips.copy(activeTips = spawnedTip)

            // Night Market movement & day/night toggle
            var nextNm = state.progress.nightMarket
            val nextNmDays = nextNm.daysUntilMove - 1
            nextNm = if (nextNmDays <= 0) {
                nextNm.copy(
                    spotIndex = (nextNm.spotIndex + 1) % NightMarketSpot.entries.size,
                    daysUntilMove = 3,
                    isNight = !nextNm.isNight,
                    jockeyAskedSnack = Random.nextFloat() < 0.55f,
                )
            } else {
                nextNm.copy(
                    daysUntilMove = nextNmDays,
                    isNight = if (Random.nextFloat() < 0.35f) !nextNm.isNight else nextNm.isNight,
                    jockeyAskedSnack = nextNm.jockeyAskedSnack || Random.nextFloat() < 0.25f,
                )
            }

            // Rookie progress & neglect check
            var nextRookie = state.progress.rookie
            if (result.mode == RaceMode.ROOKIE_DEBUT && !result.raidCaught) {
                if (result.won) {
                    nextRookie = nextRookie.copy(
                        stageStep = RookieStage.GRADUATED.step,
                        level = (nextRookie.level + 2).coerceAtMost(8),
                        loyalty = 100,
                        morale = 100,
                        neglectedRaces = 0,
                        lastNote = "YESSS! Gua menang debut! Makasih banget udah ngajarin gua, Bang!",
                    )
                    notice = "${nextRookie.name} resmi jadi Joki Tambahan tim!"
                } else {
                    nextRookie = nextRookie.copy(
                        morale = (nextRookie.morale - 10).coerceAtLeast(35),
                        xp = nextRookie.xp + 25,
                        lastNote = "Duh kalah tipis di debut... latihan lagi yuk Bang!",
                    )
                }
            } else if (nextRookie.active && !nextRookie.isGraduated && !nextRookie.joinedRival) {
                val neg = nextRookie.neglectedRaces + 1
                nextRookie = if (neg >= 8 && nextRookie.loyalty < 45) {
                    nextRookie.copy(
                        stageStep = RookieStage.RECRUITED_RIVAL.step,
                        lastNote = "Maaf Bang, gua direkrut Koh Anton karena jarang diajarin...",
                    )
                } else {
                    nextRookie.copy(neglectedRaces = neg)
                }
            }

            // Jockey business profit/loss cycle
            var nextJBiz = state.progress.jockeyBusiness
            if (nextJBiz.isOpen && !result.raidCaught) {
                val rookieBoost = if (nextJBiz.hiredRookie) 180 else 0
                val net = Random.nextInt(-220, 480) + rookieBoost + (if (nextJBiz.type == JockeyBusinessType.BRANCH_WORKSHOP) 120 else 0)
                val playerShare = if (nextJBiz.playerInvestedCoins > 0) (net * 0.35f).roundToInt() else 0
                if (playerShare > 0) coins += playerShare
                val nextCapital = (nextJBiz.capitalCoins + net).coerceAtLeast(0)
                val st = when {
                    nextCapital <= 0 -> JockeyBusinessStatus.BANGKRUT
                    net >= 220 -> JockeyBusinessStatus.UNTUNG
                    net >= 0 -> JockeyBusinessStatus.SEPI
                    else -> JockeyBusinessStatus.RUGI
                }
                nextJBiz = nextJBiz.copy(
                    capitalCoins = nextCapital,
                    lastCycleProfit = net,
                    totalPlayerSharePaid = nextJBiz.totalPlayerSharePaid + playerShare.coerceAtLeast(0),
                    status = st,
                    cyclesRun = nextJBiz.cyclesRun + 1,
                    busyRefusingRide = st == JockeyBusinessStatus.UNTUNG && Random.nextFloat() < 0.25f,
                )
            }

            // Mechanic duel & Jockey duel post-race updates + occasional triggers
            var nextMd = state.progress.mechanicDuel.copy(cooldownRaces = (state.progress.mechanicDuel.cooldownRaces - 1).coerceAtLeast(0))
            if (result.mode == RaceMode.MECHANIC_DUEL && !result.raidCaught) {
                if (result.won) {
                    nextRw = nextRw.copy(playerReputation = (nextRw.playerReputation + 9).coerceAtMost(100))
                    nextMd = nextMd.copy(
                        wins = nextMd.wins + 1,
                        activeOfferPending = false,
                        declineStreak = 0,
                        cooldownRaces = 4,
                        lastResultNote = "Settingan lu ngalahin mekanik rival!",
                        lastJockeyComment = "\"Settingan lu mantap banget bos, enak banget ditarik!\"",
                    )
                } else {
                    nextMd = nextMd.copy(
                        losses = nextMd.losses + 1,
                        activeOfferPending = false,
                        cooldownRaces = 3,
                        lastResultNote = "Kalah tipis dari settingan rival.",
                        lastJockeyComment = "\"Tenaganya agak nahan bos, coba cek AFR / radiator lagi.\"",
                    )
                }
            } else if (!nextMd.activeOfferPending && nextMd.cooldownRaces <= 0 && Random.nextFloat() < 0.25f) {
                nextMd = nextMd.copy(activeOfferPending = true, rivalStyle = MechanicDuelStyle.entries.random(), wagerCoins = 900 + Random.nextInt(800))
            }

            var nextJd = state.progress.jockeyDuel.copy(
                cooldownRaces = (state.progress.jockeyDuel.cooldownRaces - 1).coerceAtLeast(0),
                injuredRacesLeft = (state.progress.jockeyDuel.injuredRacesLeft - 1).coerceAtLeast(0),
            )
            if (result.mode == RaceMode.JOCKEY_DUEL && !result.raidCaught) {
                if (result.won) {
                    nextJd = nextJd.copy(
                        wins = nextJd.wins + 1,
                        pendingChallenge = false,
                        rematchRequested = Random.nextFloat() < 0.45f,
                        lastOpponentName = nextJd.opponentName,
                        cooldownRaces = 4,
                    )
                    if (nextPermJockey != null) nextPermJockey = nextPermJockey.copy(morale = (nextPermJockey.morale + 10).coerceAtMost(100))
                } else {
                    val gotInjured = Random.nextFloat() < 0.28f
                    nextJd = nextJd.copy(
                        losses = nextJd.losses + 1,
                        pendingChallenge = false,
                        injuredRacesLeft = if (gotInjured) 2 else nextJd.injuredRacesLeft,
                        lastOpponentName = nextJd.opponentName,
                        cooldownRaces = 3,
                    )
                }
            } else if (!nextJd.pendingChallenge && nextJd.cooldownRaces <= 0 && nextPermJockey != null && Random.nextFloat() < 0.24f) {
                nextJd = nextJd.copy(
                    pendingChallenge = true,
                    opponentName = listOf("Diki Bintang", "Reno Liar", "Bima Senyap").random(),
                    opponentPersonality = NpcJockeyPersonality.entries.random(),
                    wagerCoins = 800 + Random.nextInt(600),
                )
            }

            // Direct NPC challenge records
            var nextDirectRecs = state.progress.directRecords
            pendingDirectNpcId?.let { npcId ->
                val cur = nextDirectRecs[npcId] ?: DirectChallengeRecord()
                nextDirectRecs = nextDirectRecs + (npcId to if (result.won) cur.copy(wins = cur.wins + 1) else cur.copy(losses = cur.losses + 1))
                pendingDirectNpcId = null
            }

            // Jockey overuse & neglect streak tracking + Tournament jockey fame credit
            val usedPerm = result.usedJockeyMode == JockeyControlMode.PERMANENT
            val nextJStreak = if (usedPerm) state.progress.jockeyRaceStreak + 1 else 0
            val nextUnused = if (usedPerm) 0 else state.progress.jockeyUnusedStreak + 1
            if (nextPermJockey != null && !result.raidCaught) {
                if (usedPerm && result.mode == RaceMode.TOURNAMENT && result.won) {
                    nextPermJockey = nextPermJockey.copy(morale = (nextPermJockey.morale + 12).coerceAtMost(100))
                    nextLj = nextLj.copy(newsLog = (listOf("Nama ${nextPermJockey.candidate.name} bersinar di Turnamen!") + nextLj.newsLog).take(12))
                } else if (nextJStreak >= 4) {
                    nextLj = nextLj.copy(newsLog = (listOf("Gosip: \"Wah, bos lu numpang nama joki terus nih!\"") + nextLj.newsLog).take(12))
                } else if (nextUnused >= 5) {
                    nextPermJockey = nextPermJockey.copy(morale = (nextPermJockey.morale - 6).coerceAtLeast(15))
                }
            }

            // ── Sixth Big Update post-race hooks: Balancing, Transfer, Raka Reserve, Custom Orders ──
            var nextBl = state.progress.balancing.copy(
                driverWinStreak = if (result.won) state.progress.balancing.driverWinStreak + 1 else 0,
                driverLoseStreak = if (!result.won) state.progress.balancing.driverLoseStreak + 1 else 0,
                rakaFatigue = if (result.usedJockeyMode == JockeyControlMode.ROOKIE) (state.progress.balancing.rakaFatigue + 18).coerceAtMost(100) else (state.progress.balancing.rakaFatigue - 12).coerceAtLeast(0),
                rakaInjuredRacesLeft = (state.progress.balancing.rakaInjuredRacesLeft - 1).coerceAtLeast(0),
                rakaWins = state.progress.balancing.rakaWins + (if (result.usedJockeyMode == JockeyControlMode.ROOKIE && result.won) 1 else 0),
                rakaLosses = state.progress.balancing.rakaLosses + (if (result.usedJockeyMode == JockeyControlMode.ROOKIE && !result.won) 1 else 0),
                rakaLastMode = if (result.usedJockeyMode == JockeyControlMode.ROOKIE) result.mode.label else state.progress.balancing.rakaLastMode,
                rakaUnusedStreak = if (result.usedJockeyMode == JockeyControlMode.ROOKIE) 0 else state.progress.balancing.rakaUnusedStreak + 1,
            )
            var nextJt = state.progress.jockeyTransfer
            var nextSecond = nextJt.secondJockey
            if (nextSecond != null) {
                val usedSec = result.usedJockeyMode == JockeyControlMode.SECOND
                val nextLeft = (nextSecond.contractRacesLeft - 1).coerceAtLeast(0)
                val nextFat = if (usedSec) (nextSecond.fatigue + 16).coerceAtMost(100) else (nextSecond.fatigue - 12).coerceAtLeast(0)
                val nextUnused = if (usedSec) 0 else nextSecond.unusedRaces + 1
                var nextLate = nextSecond.lateSalaryCount
                if (nextLeft % 3 == 0) {
                    if (coins >= nextSecond.salaryPerCycle) {
                        coins -= nextSecond.salaryPerCycle
                    } else {
                        nextLate += 1
                    }
                }
                nextSecond = nextSecond.copy(
                    wins = nextSecond.wins + (if (usedSec && result.won) 1 else 0),
                    losses = nextSecond.losses + (if (usedSec && !result.won) 1 else 0),
                    fatigue = nextFat,
                    injuredRacesLeft = (nextSecond.injuredRacesLeft - 1).coerceAtLeast(0),
                    contractRacesLeft = nextLeft,
                    unusedRaces = nextUnused,
                    lateSalaryCount = nextLate,
                    morale = (nextSecond.morale + (if (usedSec && result.won) 6 else if (nextUnused >= 5) -8 else 0)).coerceIn(10, 100),
                )
                if (nextLate >= 2 || nextUnused >= 8) {
                    nextJt = nextJt.copy(
                        secondJockey = null,
                        releasedOrSoldIds = nextJt.releasedOrSoldIds + nextSecond.id,
                        lastMessage = "${nextSecond.name} cabut ke Bengkel Rival karena dicuekin/telat gaji!",
                    )
                } else {
                    val pUse = nextJt.permUsesRecent + (if (usedPerm) 1 else 0)
                    val sUse = nextJt.secondUsesRecent + (if (usedSec) 1 else 0)
                    val jeal = if ((nextPermJockey != null && nextSecond.salaryPerCycle > nextPermJockey.candidate.winSalary) || (sUse - pUse >= 2)) (nextJt.permJealousy + 8).coerceAtMost(100) else (nextJt.permJealousy - 5).coerceAtLeast(0)
                    val duo = if (pUse >= 1 && sUse >= 1 && kotlin.math.abs(pUse - sUse) <= 1) (nextJt.duoChemistry + 6).coerceAtMost(100) else nextJt.duoChemistry
                    nextJt = nextJt.copy(
                        secondJockey = nextSecond,
                        permUsesRecent = pUse,
                        secondUsesRecent = sUse,
                        permJealousy = jeal,
                        duoChemistry = duo,
                    )
                }
            }
            if (nextJt.pendingOffer == null && Random.nextFloat() < 0.14f) {
                if (nextJt.secondJockey != null) {
                    val sj = nextJt.secondJockey!!
                    nextJt = nextJt.copy(
                        pendingOffer = IncomingTransferOffer(sj.id, sj.name, "Bengkel Bintang Kilat", 2200 + (sj.wins * 400), 160),
                    )
                } else if (state.progress.rookie.isGraduated) {
                    nextJt = nextJt.copy(
                        pendingOffer = IncomingTransferOffer("rookie", state.progress.rookie.name, "Tim Sebelah", 1800, 120),
                    )
                }
            }
            // Track races vs transfer candidates — guaranteed progress so player hits 2/2 quickly!
            val nextRvs = nextJt.racesVsCandidate.toMutableMap()
            val pendingCandidates = TransferJockeyCatalog.all.filter { (nextRvs[it.id] ?: 0) < it.reqRacesAgainst }
            if (pendingCandidates.isNotEmpty()) {
                val chosen = pendingCandidates.first()
                nextRvs[chosen.id] = (nextRvs[chosen.id] ?: 0) + 1
                // Also chance to advance a second candidate
                pendingCandidates.getOrNull(1)?.let { c2 ->
                    if (Random.nextFloat() < 0.55f) nextRvs[c2.id] = (nextRvs[c2.id] ?: 0) + 1
                }
            }
            var nextSelfOffer = nextJt.selfOfferCandidateId
            if (nextJt.secondJockey == null && nextSelfOffer == null) {
                val readyOffer = TransferJockeyCatalog.all.firstOrNull {
                    (nextRvs[it.id] ?: 0) >= it.reqRacesAgainst &&
                        it.id !in nextJt.dismissedSelfOfferIds &&
                        it.id !in nextJt.releasedOrSoldIds
                }
                if (readyOffer != null) {
                    nextSelfOffer = readyOffer.id
                    nextJt = nextJt.copy(
                        lastMessage = "${readyOffer.name}: \"Bang, tim lo butuh joki kedua nggak?\"",
                    )
                }
            }
            nextJt = nextJt.copy(racesVsCandidate = nextRvs, selfOfferCandidateId = nextSelfOffer)

            // ── Seventh Big Update post-race records, titles & progression ──
            var nextV7 = state.progress.v7
            val isV7Mode = result.mode in setOf(
                RaceMode.ESTAFET_3, RaceMode.ELIMINATION, RaceMode.TRACK_KING, RaceMode.RANDOM_BIKE,
                RaceMode.HEAVY_RAIN, RaceMode.ENDURANCE_WHEELIE, RaceMode.SPEC_EQUAL, RaceMode.BRACKET_16,
                RaceMode.TOURNAMENT_SPEC, RaceMode.TEAM_3V3, RaceMode.SMUGGLED_CHAOS,
            )
            // Raka big-bike & smuggled experience
            if (snapDone.activeRookieDriver != null && (racedBike.isBigBike || BikeCatalog.isSmuggledFamily(racedBike.id))) {
                val firstDone = nextV7.rakaFirstBigBikeDone
                nextV7 = nextV7.copy(
                    rakaBigBikeExp = nextV7.rakaBigBikeExp + 1,
                    rakaFirstBigBikeDone = true,
                )
                if (!firstDone) {
                    notice = "Raka: \"Dulu aku takut bang, sekarang gas aja!\" • Joki Permanen bangga!"
                }
            }
            if (isV7Mode) {
                val curRec = nextV7.recordOf(result.mode.key)
                val nextWins = curRec.wins + (if (result.won) 1 else 0)
                val nextPlays = curRec.plays + 1
                var bestLbl = curRec.bestLabel
                var bestSc = curRec.bestScore
                val topKmh = snapDone.maxSpeedKmhRecorded
                when (result.mode) {
                    RaceMode.ESTAFET_3 -> {
                        val gap = (snapDone.opponent.finishTimeSec ?: snapDone.raceTimeSec) - (snapDone.player.finishTimeSec ?: snapDone.raceTimeSec)
                        val rel = nextV7.relay
                        val nextCarry = rel.carryGapSec + gap
                        val legDesc = "Leg ${rel.currentLeg + 1}: ${snapDone.activeDriverLabel} (${if (gap >= 0) "+${"%.2f".format(gap)}d" else "${"%.2f".format(gap)}d"})"
                        val nextLeg = rel.currentLeg + 1
                        val bonus = if (nextLeg >= 3 && nextCarry >= 0f) 1100 else if (nextLeg >= 3) 260 else 0
                        coins += bonus
                        nextV7 = nextV7.copy(
                            relay = rel.copy(
                                active = nextLeg < 3,
                                currentLeg = if (nextLeg >= 3) 0 else nextLeg,
                                carryGapSec = if (nextLeg >= 3) 0f else nextCarry,
                                legSummaries = rel.legSummaries + legDesc,
                                totalRewardCoins = rel.totalRewardCoins + bonus,
                            ),
                        )
                        if (nextLeg >= 3 && nextCarry >= 0f && bestSc < 1) { bestSc = 1; bestLbl = "Juara Estafet" }
                    }
                    RaceMode.ELIMINATION -> {
                        val pos = snapDone.eliminationPlayerEliminatedPos ?: if (result.won) 1 else 2
                        val eReward = (13 - pos) * 95
                        coins += eReward
                        val sc = 13 - pos
                        if (sc > bestSc) { bestSc = sc; bestLbl = "Posisi #$pos" }
                    }
                    RaceMode.TRACK_KING -> {
                        val tk = nextV7.trackKing
                        if (result.won) {
                            val nextWave = tk.wave + 1
                            val nextBank = tk.bankedCoins + (tk.currentChallenger?.rewardCoins ?: 450)
                            val uses = tk.holderUsesByDriver.toMutableMap()
                            uses[tk.selectedDriver.label] = (uses[tk.selectedDriver.label] ?: 0) + 1
                            val topHolder = uses.maxByOrNull { it.value }?.key ?: tk.selectedDriver.label
                            if (tk.wave > bestSc) { bestSc = tk.wave; bestLbl = "Wave ${tk.wave}" }
                            val nextCh = V7Catalog.generateTrackKingChallenger(nextWave, racedBike, nextJt.releasedOrSoldIds)
                            nextV7 = nextV7.copy(
                                trackKing = tk.copy(
                                    active = true, wave = nextWave, bankedCoins = nextBank,
                                    bestWave = maxOf(tk.bestWave, tk.wave),
                                    oilCarryPct = (tk.oilCarryPct - 9).coerceAtLeast(35),
                                    driverFatigueCarry = (tk.driverFatigueCarry + 10).coerceAtMost(80),
                                    holderName = topHolder, holderUsesByDriver = uses,
                                    stolenByRival = false, currentChallenger = nextCh,
                                    lastBanner = "Penantang Wave ${tk.wave} tumbang! Lanjut atau tarik ${formatCoins(nextBank)}?",
                                ),
                                unlockedTitles = if (tk.wave >= 4) nextV7.unlockedTitles + "Raja Trek" else nextV7.unlockedTitles,
                            )
                        } else {
                            val consolation = (tk.bankedCoins * 0.45f).toInt()
                            coins += consolation
                            nextV7 = nextV7.copy(
                                trackKing = tk.copy(
                                    active = false, wave = 1, bankedCoins = 0, oilCarryPct = 100,
                                    driverFatigueCarry = 0, currentChallenger = null,
                                    lastBanner = "Kalah! Hadiah kepotong jadi ${formatCoins(consolation)} Koin.",
                                ),
                            )
                        }
                    }
                    RaceMode.ENDURANCE_WHEELIE -> {
                        val wlM = snapDone.endurancePlayerWheelieM.toInt()
                        val bonus = wlM / 3 + (if (snapDone.endurancePitCount == 0) 280 else 0)
                        coins += bonus
                        if (wlM > bestSc) { bestSc = wlM; bestLbl = "${wlM}m Wheelie" }
                    }
                    RaceMode.BRACKET_16 -> {
                        val br = nextV7.bracket
                        if (result.won) {
                            if (br.currentRound >= 3) {
                                coins += 2800
                                nextRw = nextRw.copy(playerReputation = (nextRw.playerReputation + 10).coerceAtMost(100))
                                nextV7 = nextV7.copy(
                                    bracket = br.copy(active = false, championCount = br.championCount + 1, lastGossip = "JUARA BRACKET 16! Tongkrongan heboh!"),
                                    unlockedTitles = nextV7.unlockedTitles + "Juara Bracket",
                                )
                                bestSc = br.championCount + 1; bestLbl = "Juara ${bestSc}×"
                            } else {
                                coins += 450 + br.currentRound * 300
                                val nr = br.currentRound + 1
                                val npcs = br.participants.filterNot { it.isPlayer }.shuffled()
                                val nxtCount = when (nr) { 1 -> 4; 2 -> 2; else -> 1 }
                                val nextMatches = (0 until nxtCount).map { i ->
                                    if (i == 0) BracketMatch(nr, 0, br.participants.first { it.isPlayer }, npcs[i])
                                    else BracketMatch(nr, i, npcs[i * 2], npcs[i * 2 + 1], npcs[i * 2].id)
                                }
                                nextV7 = nextV7.copy(
                                    bracket = br.copy(currentRound = nr, matches = nextMatches, carryFatigue = (br.carryFatigue + 10).coerceAtMost(70), lastGossip = "Lolos ke babak ${if (nr == 1) "8 Besar" else if (nr == 2) "Semifinal" else "FINAL"}!"),
                                )
                            }
                        } else {
                            val elimKey = snapDone.jockeyControlMode.key
                            nextV7 = nextV7.copy(
                                bracket = br.copy(active = false, eliminatedDriverKeys = br.eliminatedDriverKeys + elimKey, lastGossip = "Gugur di babak ${br.currentRound + 1}. Boleh ulang bracket baru!"),
                            )
                        }
                    }
                    RaceMode.TOURNAMENT_SPEC -> {
                        val st = nextV7.specTourney
                        val ptsAdd = if (result.won) 12 else 5
                        val updatedEntries = st.entries.map { e ->
                            if (e.isPlayer) e.copy(points = e.points + ptsAdd)
                            else e.copy(points = e.points + (2 + Random.nextInt(9)))
                        }.sortedByDescending { it.points }
                        if (st.round >= 2) {
                            val wonTourney = updatedEntries.firstOrNull()?.isPlayer == true
                            if (wonTourney) {
                                coins += 3200
                                nextRw = nextRw.copy(playerReputation = (nextRw.playerReputation + 14).coerceAtMost(100))
                                nextV7 = nextV7.copy(
                                    specTourney = st.copy(active = false, entries = updatedEntries, championCount = st.championCount + 1, championBikeIds = st.championBikeIds + st.bikeId, lastSummary = "JUARA TURNAMEN MOTOR SAMA!"),
                                    unlockedTitles = nextV7.unlockedTitles + "Juara Turnamen Motor Sama",
                                )
                                bestSc = st.championCount + 1; bestLbl = "Juara ${bestSc}×"
                            } else {
                                nextV7 = nextV7.copy(specTourney = st.copy(active = false, entries = updatedEntries, lastSummary = "Finish #${updatedEntries.indexOfFirst { it.isPlayer } + 1} di Final!"))
                            }
                        } else {
                            coins += 350
                            nextV7 = nextV7.copy(specTourney = st.copy(round = st.round + 1, entries = updatedEntries, lastSummary = "Lanjut babak ${if (st.round == 0) "Semifinal" else "FINAL"}!"))
                        }
                    }
                    RaceMode.TEAM_3V3 -> {
                        val t3 = nextV7.team3v3
                        val teamWon = snapDone.team3v3ScorePlayer <= snapDone.team3v3ScoreEnemy
                        if (teamWon) {
                            coins += 950
                            val comboKey = t3.slots.joinToString("-") { it.driver.label }
                            val cMap = t3.comboWins.toMutableMap()
                            cMap[comboKey] = (cMap[comboKey] ?: 0) + 1
                            nextV7 = nextV7.copy(team3v3 = t3.copy(comboWins = cMap))
                            if (cMap.values.maxOrNull() ?: 0 > bestSc) { bestSc = cMap.values.maxOrNull() ?: 1; bestLbl = "${bestSc}× Menang 3v3" }
                        }
                    }
                    RaceMode.SMUGGLED_CHAOS -> {
                        val sm = nextV7.smuggled
                        val newWins = sm.wins + (if (result.won) 1 else 0)
                        val newBestSpd = maxOf(sm.bestTopSpeedKmh, topKmh)
                        val raidTriggered = Random.nextFloat() < 0.24f
                        if (result.won) {
                            coins += 4200
                            nextRw = nextRw.copy(playerReputation = (nextRw.playerReputation + 15).coerceAtMost(100))
                        } else {
                            coins += 650
                        }
                        if (newBestSpd > bestSc) { bestSc = newBestSpd; bestLbl = "$newBestSpd km/j" }
                        nextV7 = nextV7.copy(
                            smuggled = sm.copy(
                                wins = newWins,
                                plays = sm.plays + 1,
                                bestTopSpeedKmh = newBestSpd,
                                strongestBeatenName = if (result.won) snapDone.opponentSetup.rivalName else sm.strongestBeatenName,
                                raidPending = raidTriggered,
                                raidBikeId = if (raidTriggered) racedBike.id else null,
                                lastNotice = if (result.won) "Nama tim lo langsung diomongin di warkop!" else "Lawan ga ngotak! Coba lagi nanti.",
                            ),
                            unlockedTitles = if (newWins >= 3) nextV7.unlockedTitles + "Raja Selundupan" else nextV7.unlockedTitles,
                        )
                    }
                    else -> {
                        if (result.won) {
                            coins += if (result.mode == RaceMode.HEAVY_RAIN) 780 else 580
                            nextRw = nextRw.copy(playerReputation = (nextRw.playerReputation + if (result.mode == RaceMode.SPEC_EQUAL) 7 else 4).coerceAtMost(100))
                        }
                        if (topKmh > bestSc) { bestSc = topKmh; bestLbl = "$topKmh km/j" }
                    }
                }
                val newRecs = nextV7.modeRecords.toMutableMap()
                newRecs[result.mode.key] = ModeRecord(nextPlays, nextWins, bestLbl, bestSc)
                nextV7 = nextV7.copy(modeRecords = newRecs)
            }

            // Custom workshop order deadlines & spawning
            var nextOrders = state.progress.customOrders.map { it.copy(racesLeft = it.racesLeft - 1) }
            val expired = nextOrders.filter { it.racesLeft <= 0 }
            if (expired.isNotEmpty()) {
                nextRw = nextRw.copy(playerReputation = (nextRw.playerReputation - expired.size * 5).coerceAtLeast(10))
                nextOrders = nextOrders.filter { it.racesLeft > 0 }
            }
            if (nextOrders.size < 3 && Random.nextFloat() < 0.50f) {
                nextOrders = nextOrders + CustomOrderCatalog.generate(nextRw.playerReputation, state.progress.unlockedLicenseLevel >= 1)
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
                balancing = nextBl,
                v7 = nextV7,
                jockeyTransfer = nextJt,
                customOrders = nextOrders,
                leagueSeason = nextLeague,
                storyMode = nextStory,
                touring = nextTouring,
                livingJockey = nextLj,
                fullTeamMembers = nextTeam,
                basecamp = nextBasecamp,
                rivalWorkshop = nextRw,
                rarePartTips = nextTips,
                nightMarket = nextNm,
                rookie = nextRookie,
                jockeyBusiness = nextJBiz,
                mechanicDuel = nextMd,
                jockeyDuel = nextJd,
                directRecords = nextDirectRecs,
                jockeyRaceStreak = nextJStreak,
                jockeyUnusedStreak = nextUnused,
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
            val rwNow = state.progress.rivalWorkshop
            val usedBadPart = ow.stockParts < job.jobType.stockUsed && rwNow.badPartStock > 0
            val complaint = usedBadPart && Random.nextFloat() < 0.72f
            val nextBadStock = if (usedBadPart && job.progress == 0) (rwNow.badPartStock - 1).coerceAtLeast(0) else rwNow.badPartStock
            val nextRwAfter = if (complaint && nextProg >= job.jobType.workSteps) {
                rwNow.copy(
                    badPartStock = nextBadStock,
                    playerReputation = (rwNow.playerReputation - 8).coerceAtLeast(10),
                    lastGossip = "Pelanggan komplain part murah dari rival jebol!",
                )
            } else rwNow.copy(badPartStock = nextBadStock)
            val finalMsg = if (complaint && nextProg >= job.jobType.workSteps) {
                "Komplain! Part murah rival rusak, reputasi bengkel turun -8!"
            } else msg
            val nextOw = ow.copy(stockParts = (ow.stockParts - stockDeduction).coerceAtLeast(0), activeJobs = nextJobs, totalJobsDone = doneCount, totalEarnedCoins = earned)
            val updated = state.progress.copy(coins = coins, ownedWorkshop = nextOw, rivalWorkshop = nextRwAfter)
            storage.save(updated)
            state.copy(progress = updated, noticeMessage = finalMsg)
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

    // ── New 10 Features: Navigation & Actions ──
    private var pendingDirectNpcId: String? = null

    fun openNightMarket() { _uiState.update { it.copy(screen = AppScreen.NIGHT_MARKET, noticeMessage = null) } }
    fun openRareTips() { _uiState.update { it.copy(screen = AppScreen.RARE_TIPS, noticeMessage = null) } }
    fun openMechanicDuelSetup() { _uiState.update { it.copy(screen = AppScreen.MECHANIC_DUEL_SETUP, noticeMessage = null) } }

    // #1 Bengkel Rival
    fun buyRivalBadPartOffer() {
        _uiState.update { state ->
            val offer = state.progress.rivalWorkshop.pendingBadOffer ?: return@update state
            if (state.progress.coins < offer.price) {
                soundEngine.playFalseStart(); return@update state.copy(noticeMessage = "Koin kurang!")
            }
            soundEngine.playCoin()
            val rw = state.progress.rivalWorkshop.copy(
                badPartStock = state.progress.rivalWorkshop.badPartStock + offer.stockGain,
                pendingBadOffer = null,
            )
            val updated = state.progress.copy(coins = state.progress.coins - offer.price, rivalWorkshop = rw)
            storage.save(updated)
            state.copy(progress = updated, noticeMessage = "Beli ${offer.title} (+${offer.stockGain} stok KW, awas komplain!)")
        }
    }

    fun rejectRivalBadPartOffer() {
        _uiState.update { state ->
            val rw = state.progress.rivalWorkshop.copy(pendingBadOffer = null, lastGossip = "Koh Anton: \"Sok jual mahal lu!\"")
            val updated = state.progress.copy(rivalWorkshop = rw)
            storage.save(updated)
            state.copy(progress = updated, noticeMessage = "Tawaran part murah ditolak.")
        }
    }

    fun startRivalWorkshopDuel() {
        val state = _uiState.value
        val targetId = state.browsingBike.id.takeIf { state.isOwned(it) } ?: state.progress.selectedBikeId
        val oppBike = BikeCatalog.byId("satria_fu")
        val oppUp = BikeUpgradeState(2, BikeCatalog.partsFor(oppBike).associate { it.key to 4 })
        val customOpp = com.example.game.OpponentSetup(
            rivalName = state.progress.rivalWorkshop.ownerName,
            rivalStyle = RivalStyle.BALANCED,
            bike = oppBike,
            color = oppBike.palette.first(),
            upgrades = oppUp,
            stats = BikeCatalog.computeStats(oppBike, oppUp),
            visualUpgrades = oppUp.visualUpgradesFor(oppBike),
            skillMultiplier = 1.03f,
            launchDelaySec = 0.08f,
            launchBonus = 0.12f,
            shiftAccuracy = 0.84f,
            nitroTriggerFraction = 0.45f,
            rewardCoinsWin = 1800,
            rewardCoinsLose = 200,
            rivalMechanicStyle = MechanicDuelStyle.AGRESIF_AWAL,
        )
        _uiState.update { it.copy(screen = AppScreen.RACE, noticeMessage = null) }
        _raceSnapshot.value = buildSnapshot(mode = RaceMode.RIVAL_WORKSHOP_DUEL, bikeId = targetId, distance = RaceDistance.M402, customOpponent = customOpp)
    }

    fun changeOilAtWorkshop(bikeId: String, atRival: Boolean) {
        _uiState.update { state ->
            val cost = if (atRival) 260 else 110
            if (state.progress.coins < cost) {
                soundEngine.playFalseStart(); return@update state.copy(noticeMessage = "Koin kurang (${formatCoins(cost)})!")
            }
            soundEngine.playUpgrade()
            val updated = state.progress.copy(
                coins = state.progress.coins - cost,
                oilConditionByBike = state.progress.oilConditionByBike + (bikeId to 100),
            )
            storage.save(updated)
            state.copy(progress = updated, noticeMessage = if (atRival) "Ganti oli di rival (-$cost, mahal!)" else "Ganti oli di bengkel sendiri (-$cost) -> 100%!")
        }
    }

    fun refreshWarkopGossip() {
        _uiState.update { state ->
            val gossip = RivalWorkshopCatalog.gossips.random()
            val rw = state.progress.rivalWorkshop.copy(lastGossip = gossip)
            val tips = if (state.progress.rarePartTips.activeTips.size < 3 && Random.nextFloat() < 0.65f) {
                val nt = RarePartTipCatalog.generateTip(RarePartTipSource.WARKOP, state.progress.rookie.dreamBikeId)
                state.progress.rarePartTips.copy(activeTips = state.progress.rarePartTips.activeTips + nt, lastMessage = "Dapet bocoran baru dari warkop: ${nt.targetName}!")
            } else state.progress.rarePartTips
            val updated = state.progress.copy(rivalWorkshop = rw, rarePartTips = tips)
            storage.save(updated)
            state.copy(progress = updated, noticeMessage = gossip)
        }
    }

    // #2 Peta Part Langka
    fun buyRarePartTip(tipId: String) {
        _uiState.update { state ->
            val tip = state.progress.rarePartTips.activeTips.firstOrNull { it.id == tipId } ?: return@update state
            if (tip.bought) return@update state
            if (state.progress.coins < tip.tipPrice) {
                soundEngine.playFalseStart(); return@update state.copy(noticeMessage = "Koin kurang (${formatCoins(tip.tipPrice)})!")
            }
            soundEngine.playCoin()
            val list = state.progress.rarePartTips.activeTips.map { if (it.id == tipId) it.copy(bought = true) else it }
            val updated = state.progress.copy(coins = state.progress.coins - tip.tipPrice, rarePartTips = state.progress.rarePartTips.copy(activeTips = list, lastMessage = "Info dibeli! Touring ke ${tip.city.name} buat ngecek!"))
            storage.save(updated)
            state.copy(progress = updated, noticeMessage = "Info dibeli! Gas ke ${tip.city.name} sebelum basi!")
        }
    }

    fun claimRarePartTip(tipId: String) {
        _uiState.update { state ->
            val tip = state.progress.rarePartTips.activeTips.firstOrNull { it.id == tipId } ?: return@update state
            if (!tip.bought) return@update state.copy(noticeMessage = "Beli dulu infonya biar tau lokasi pasti!")
            if (state.progress.touring.currentCityId != tip.cityId) {
                return@update state.copy(noticeMessage = "Kamu harus touring ke ${tip.city.name} dulu buat ambil!")
            }
            val rest = state.progress.rarePartTips.activeTips.filterNot { it.id == tipId }
            if (!tip.isReal) {
                soundEngine.playFalseStart()
                val updated = state.progress.copy(rarePartTips = state.progress.rarePartTips.copy(activeTips = rest, zonkCount = state.progress.rarePartTips.zonkCount + 1, lastMessage = "ZONK! Lokasi kosong / barang palsu!"))
                storage.save(updated)
                return@update state.copy(progress = updated, noticeMessage = "ZONK! Ternyata tipunya bodong!")
            }
            soundEngine.playWin()
            var unlocked = state.progress.unlockedRarePartIds
            var owned = state.progress.ownedBikeIds
            var cond = state.progress.conditionByBike
            val msg = if (tip.rarePartId != null) {
                unlocked = unlocked + tip.rarePartId
                "DAPAT ${tip.targetName} [LANGKA]! Pasang di bengkel."
            } else {
                val jk = tip.junkerBikeId ?: "rx_king"
                owned = owned + jk
                cond = cond + (jk to BikeCondition.RONGSOK)
                "DAPAT ${tip.targetName}! Restorasi di bengkel."
            }
            val updated = state.progress.copy(
                unlockedRarePartIds = unlocked,
                ownedBikeIds = owned,
                conditionByBike = cond,
                rarePartTips = state.progress.rarePartTips.copy(activeTips = rest, foundCount = state.progress.rarePartTips.foundCount + 1, lastMessage = msg),
            )
            storage.save(updated)
            state.copy(progress = updated, noticeMessage = msg)
        }
    }

    // #3 Pasar Malam
    fun toggleDayNight() {
        _uiState.update { state ->
            val nm = state.progress.nightMarket.copy(isNight = !state.progress.nightMarket.isNight)
            val updated = state.progress.copy(nightMarket = nm)
            storage.save(updated)
            state.copy(progress = updated, noticeMessage = if (nm.isNight) "Malam tiba! Pasar Malam BUKA!" else "Siang hari, Pasar Malam tutup dulu.")
        }
    }

    fun buyNightMarketItem(item: NightMarketStallItem, fromRivalStall: Boolean = false) {
        _uiState.update { state ->
            val nm = state.progress.nightMarket
            if (!nm.isNight) return@update state.copy(noticeMessage = "Pasar Malam cuma buka malam hari!")
            val price = if (fromRivalStall) (item.baseCost * nm.rivalStallPriceCut).roundToInt() else item.baseCost
            if (state.progress.coins < price) {
                soundEngine.playFalseStart(); return@update state.copy(noticeMessage = "Koin kurang (${formatCoins(price)})!")
            }
            soundEngine.playUpgrade()
            var nextPj = state.progress.permanentJockey
            var nextLj = state.progress.livingJockey
            if (nextPj != null) {
                val bonusMorale = if (item == NightMarketStallItem.JAJAN_JOKI) 14 else 8
                nextPj = nextPj.copy(morale = (nextPj.morale + bonusMorale).coerceAtMost(100))
            }
            if (item == NightMarketStallItem.MAKANAN_TIM || item == NightMarketStallItem.JAJAN_JOKI) {
                nextLj = nextLj.copy(fatigue = (nextLj.fatigue - 25).coerceAtLeast(0))
            }
            val updated = state.progress.copy(
                coins = state.progress.coins - price,
                permanentJockey = nextPj,
                livingJockey = nextLj,
                nightMarket = nm.copy(
                    unlockedGearIds = nm.unlockedGearIds + item.id,
                    jockeyAskedSnack = if (item == NightMarketStallItem.JAJAN_JOKI) false else nm.jockeyAskedSnack,
                ),
            )
            storage.save(updated)
            state.copy(progress = updated, noticeMessage = "Beli ${item.label}${if (fromRivalStall) " di lapak rival" else ""}!")
        }
    }

    fun buyNightMarketRarePart(rarePartId: String, price: Int) {
        _uiState.update { state ->
            if (!state.progress.nightMarket.isNight) return@update state.copy(noticeMessage = "Pasar Malam tutup siang hari!")
            if (rarePartId in state.progress.unlockedRarePartIds) return@update state.copy(noticeMessage = "Sudah punya part langka ini!")
            if (state.progress.coins < price) {
                soundEngine.playFalseStart(); return@update state.copy(noticeMessage = "Koin kurang (${formatCoins(price)})!")
            }
            soundEngine.playWin()
            val name = RarePartCatalog.byId(rarePartId)?.name ?: "Part Langka"
            val updated = state.progress.copy(
                coins = state.progress.coins - price,
                unlockedRarePartIds = state.progress.unlockedRarePartIds + rarePartId,
            )
            storage.save(updated)
            state.copy(progress = updated, noticeMessage = "Dapat $name dari Pasar Malam!")
        }
    }

    fun playNightMarketMiniGame(gameName: String) {
        _uiState.update { state ->
            if (!state.progress.nightMarket.isNight) return@update state.copy(noticeMessage = "Tunggu malam dulu ya!")
            val fee = 100
            if (state.progress.coins < fee) {
                soundEngine.playFalseStart(); return@update state.copy(noticeMessage = "Butuh 100 koin buat main!")
            }
            val roll = Random.nextInt(100)
            val wonPrize = roll < 52
            val jackpot = roll < 14
            val delta = when {
                jackpot -> 420
                wonPrize -> 210
                else -> 0
            }
            val msg = when {
                jackpot -> "JACKPOT $gameName! +420 Koin!"
                wonPrize -> "Kena sasaran $gameName! +210 Koin!"
                else -> "Meleset di $gameName, coba lagi!"
            }
            if (wonPrize) soundEngine.playWin() else soundEngine.playFalseStart()
            val updated = state.progress.copy(
                coins = state.progress.coins - fee + delta,
                nightMarket = state.progress.nightMarket.copy(lastMiniGameResult = msg),
            )
            storage.save(updated)
            state.copy(progress = updated, noticeMessage = msg)
        }
    }

    // #4 Anak Baru Minta Diajarin
    fun advanceRookieTraining() {
        _uiState.update { state ->
            val rk = state.progress.rookie
            if (rk.joinedRival || rk.isGraduated) return@update state
            val nextStep = (rk.stageStep + 1).coerceAtMost(RookieStage.DEBUT_MATCH.step)
            soundEngine.playUpgrade()
            val msg = when (nextStep) {
                1 -> "Ngajarin ${rk.name} keliling kota & kenalan trek!"
                2 -> "Latihan balap santai NPC bareng ${rk.name}!"
                else -> "${rk.name} siap DEBUT lawan geng sebelah!"
            }
            val updated = state.progress.copy(
                rookie = rk.copy(
                    stageStep = nextStep,
                    level = (rk.level + 1).coerceAtMost(5),
                    xp = rk.xp + 30,
                    loyalty = (rk.loyalty + 14).coerceAtMost(100),
                    morale = (rk.morale + 10).coerceAtMost(100),
                    neglectedRaces = 0,
                    jockeyJealousy = (rk.jockeyJealousy - 8).coerceAtLeast(0),
                    lastNote = msg,
                ),
            )
            storage.save(updated)
            state.copy(progress = updated, noticeMessage = msg)
        }
    }

    fun toggleLoanBikeToRookie(bikeId: String) {
        _uiState.update { state ->
            val rk = state.progress.rookie
            val nextLoan = if (rk.loanedBikeId == bikeId) null else bikeId
            val updated = state.progress.copy(
                rookie = rk.copy(
                    loanedBikeId = nextLoan,
                    morale = if (nextLoan != null) (rk.morale + 12).coerceAtMost(100) else rk.morale,
                    loyalty = if (nextLoan != null) (rk.loyalty + 10).coerceAtMost(100) else rk.loyalty,
                    lastNote = if (nextLoan != null) "Dipinjamin ${BikeCatalog.byId(nextLoan).shortName}! Makin semangat!" else "Motor pinjaman udah dibalikin.",
                ),
            )
            storage.save(updated)
            state.copy(progress = updated, noticeMessage = if (nextLoan != null) "Pinjamkan motor ke ${rk.name} (tetap milikmu)." else "Motor dikembalikan ke garasi.")
        }
    }

    fun startRookieDebutRace() {
        val state = _uiState.value
        val rk = state.progress.rookie
        val bikeId = rk.loanedBikeId ?: rk.bikeId
        val oppBike = BikeCatalog.byId("jupiter_z")
        val oppUp = BikeUpgradeState(1, BikeCatalog.partsFor(oppBike).associate { it.key to 2 })
        val customOpp = com.example.game.OpponentSetup(
            rivalName = "Geng Sebelah",
            rivalStyle = RivalStyle.BALANCED,
            bike = oppBike,
            color = oppBike.palette.first(),
            upgrades = oppUp,
            stats = BikeCatalog.computeStats(oppBike, oppUp),
            visualUpgrades = oppUp.visualUpgradesFor(oppBike),
            skillMultiplier = 0.94f,
            launchDelaySec = 0.14f,
            launchBonus = 0.05f,
            shiftAccuracy = 0.72f,
            nitroTriggerFraction = 0.6f,
            rewardCoinsWin = 850,
            rewardCoinsLose = 120,
        )
        _uiState.update { it.copy(screen = AppScreen.RACE, noticeMessage = null) }
        _raceSnapshot.value = buildSnapshot(mode = RaceMode.ROOKIE_DEBUT, bikeId = bikeId, distance = RaceDistance.M201, customOpponent = customOpp, isSpectatorDuel = true)
    }

    // #5 Joki Permanen Buka Usaha
    fun openJockeyBusiness(type: JockeyBusinessType) {
        _uiState.update { state ->
            val pj = state.progress.permanentJockey ?: return@update state.copy(noticeMessage = "Belum punya joki permanen!")
            val cur = state.progress.jockeyBusiness
            val cost = if (type == JockeyBusinessType.COFFEE_STALL) 1200 else 2800
            if (state.progress.livingJockey.walletCoins < cost && state.progress.coins < cost) {
                soundEngine.playFalseStart(); return@update state.copy(noticeMessage = "Modal kurang (${formatCoins(cost)})!")
            }
            val nextWallet = if (state.progress.livingJockey.walletCoins >= cost) state.progress.livingJockey.walletCoins - cost else state.progress.livingJockey.walletCoins
            val nextCoins = if (state.progress.livingJockey.walletCoins >= cost) state.progress.coins else state.progress.coins - cost
            soundEngine.playWin()
            val jb = cur.copy(
                type = type,
                businessName = if (type == JockeyBusinessType.COFFEE_STALL) "Kopi ${pj.candidate.name}" else "Cabang ${pj.candidate.name}",
                cityId = state.progress.touring.currentCityId,
                capitalCoins = cost,
                status = JockeyBusinessStatus.SEPI,
            )
            val updated = state.progress.copy(
                coins = nextCoins,
                livingJockey = state.progress.livingJockey.copy(walletCoins = nextWallet),
                jockeyBusiness = jb,
            )
            storage.save(updated)
            state.copy(progress = updated, noticeMessage = "${jb.businessName} resmi dibuka!")
        }
    }

    fun investInJockeyBusiness(amount: Int = 500) {
        _uiState.update { state ->
            val jb = state.progress.jockeyBusiness
            if (!jb.isOpen) return@update state
            if (state.progress.coins < amount) {
                soundEngine.playFalseStart(); return@update state.copy(noticeMessage = "Koin kurang!")
            }
            soundEngine.playCoin()
            val updated = state.progress.copy(
                coins = state.progress.coins - amount,
                jockeyBusiness = jb.copy(
                    capitalCoins = jb.capitalCoins + amount,
                    playerInvestedCoins = jb.playerInvestedCoins + amount,
                ),
            )
            storage.save(updated)
            state.copy(progress = updated, noticeMessage = "Investasi +${formatCoins(amount)} ke usaha joki!")
        }
    }

    fun toggleRookieAtJockeyBusiness() {
        _uiState.update { state ->
            val jb = state.progress.jockeyBusiness
            val next = !jb.hiredRookie
            val updated = state.progress.copy(
                jockeyBusiness = jb.copy(hiredRookie = next),
                rookie = state.progress.rookie.copy(workingAtJockeyBiz = next),
            )
            storage.save(updated)
            state.copy(progress = updated, noticeMessage = if (next) "${state.progress.rookie.name} bantu di usaha joki (+profit!)." else "Rookie berhenti bantu usaha joki.")
        }
    }

    // #7 Duel Mekanik
    fun declineMechanicDuel() {
        _uiState.update { state ->
            val md = state.progress.mechanicDuel
            val streak = md.declineStreak + 1
            val repDrop = if (streak >= 2) 6 else 0
            val rw = state.progress.rivalWorkshop.copy(playerReputation = (state.progress.rivalWorkshop.playerReputation - repDrop).coerceAtLeast(10))
            val updated = state.progress.copy(
                mechanicDuel = md.copy(activeOfferPending = false, declineStreak = streak, cooldownRaces = 3),
                rivalWorkshop = rw,
            )
            storage.save(updated)
            state.copy(progress = updated, noticeMessage = if (repDrop > 0) "Terlalu sering nolak duel! Reputasi -$repDrop." else "Duel mekanik ditolak sementara.")
        }
    }

    fun startMechanicDuelRace(tune: MechanicDuelTune) {
        val state = _uiState.value
        val md = state.progress.mechanicDuel
        val bikeId = md.bikeId
        val oppBike = BikeCatalog.byId(bikeId)
        val oppUp = BikeUpgradeState(2, BikeCatalog.partsFor(oppBike).associate { it.key to 3 })
        val customOpp = com.example.game.OpponentSetup(
            rivalName = "Mekanik Rival (${md.rivalStyle.label})",
            rivalStyle = RivalStyle.BALANCED,
            bike = oppBike,
            color = oppBike.palette.last(),
            upgrades = oppUp,
            stats = BikeCatalog.computeStats(oppBike, oppUp),
            visualUpgrades = oppUp.visualUpgradesFor(oppBike),
            skillMultiplier = 1.0f,
            launchDelaySec = 0.08f,
            launchBonus = if (md.rivalStyle == MechanicDuelStyle.AGRESIF_AWAL) 0.14f else 0.08f,
            shiftAccuracy = 0.85f,
            nitroTriggerFraction = 0.48f,
            rewardCoinsWin = md.wagerCoins,
            rewardCoinsLose = 0,
            hasOilCooler = md.rivalStyle == MechanicDuelStyle.DINGIN_AMAN,
            rivalMechanicStyle = md.rivalStyle,
        )
        val tuneScore = ((tune.exhaustLevel - 1) * 0.025f + (tune.boreTier - 1) * 0.045f + (tune.radiatorLevel - 1) * 0.02f + (if (tune.hasOilCooler) 0.02f else 0f)).coerceIn(0f, 0.22f)
        val baseSnap = buildSnapshot(
            mode = RaceMode.MECHANIC_DUEL,
            bikeId = bikeId,
            distance = RaceDistance.M402,
            betCoins = md.wagerCoins.coerceAtMost(state.progress.coins),
            customOpponent = customOpp,
            isSpectatorDuel = true,
        )
        val adjustedStats = baseSnap.playerStats.copy(
            topSpeedKmh = baseSnap.playerStats.topSpeedKmh * (0.98f + tuneScore * 0.65f + (38 - tune.gearRear) * 0.006f),
            accelRating = (baseSnap.playerStats.accelRating * (0.96f + tuneScore * 0.9f + (tune.gearRear - 38) * 0.012f)).coerceIn(0.2f, 4.5f),
            heatProtection = (baseSnap.playerStats.heatProtection + (tune.radiatorLevel - 1) * 0.18f).coerceAtMost(0.95f),
        )
        _uiState.update { it.copy(screen = AppScreen.RACE, noticeMessage = null) }
        _raceSnapshot.value = baseSnap.copy(
            playerStats = adjustedStats,
            playerHasOilCooler = tune.hasOilCooler,
            activeDriverQuote = "\"Sip bos, gua tes settingan baru lu di trek!\"",
        )
    }

    // #8 Duel Joki Permanen
    fun startJockeyDuelRace() {
        val state = _uiState.value
        val jd = state.progress.jockeyDuel
        val bikeId = state.progress.selectedBikeId
        val oppBike = BikeCatalog.byId(jd.opponentBikeId)
        val oppUp = BikeUpgradeState(2, BikeCatalog.partsFor(oppBike).associate { it.key to 4 })
        val customOpp = com.example.game.OpponentSetup(
            rivalName = "${jd.opponentName} (${jd.opponentPersonality.label})",
            rivalStyle = RivalStyle.BALANCED,
            bike = oppBike,
            color = oppBike.palette.first(),
            upgrades = oppUp,
            stats = BikeCatalog.computeStats(oppBike, oppUp),
            visualUpgrades = oppUp.visualUpgradesFor(oppBike),
            skillMultiplier = 1.02f,
            launchDelaySec = 0.08f,
            launchBonus = 0.10f,
            shiftAccuracy = 0.84f,
            nitroTriggerFraction = 0.45f,
            rewardCoinsWin = jd.wagerCoins,
            rewardCoinsLose = 0,
            npcPersonality = jd.opponentPersonality,
        )
        _uiState.update { it.copy(screen = AppScreen.RACE, noticeMessage = null) }
        _raceSnapshot.value = buildSnapshot(
            mode = RaceMode.JOCKEY_DUEL,
            bikeId = bikeId,
            distance = RaceDistance.M402,
            betCoins = jd.wagerCoins.coerceAtMost(state.progress.coins),
            customOpponent = customOpp,
            isSpectatorDuel = true,
        )
    }

    // #9 Direct challenge NPC / Rival Mechanic / Free Sparring vs own Jockey
    fun challengeSpecialNpc(npc: DirectChallengeCatalog.SpecialNpc) {
        val state = _uiState.value
        val refuse = DirectChallengeCatalog.refusalReasonOrNull(npc.id, state.progress.wins + state.progress.losses)
        if (refuse != null) {
            soundEngine.playFalseStart()
            _uiState.update { it.copy(noticeMessage = "${npc.name} nolak: \"$refuse\"") }
            return
        }
        val rec = state.progress.directRecords[npc.id] ?: DirectChallengeRecord()
        val bet = if (rec.wantsHigherBet) (npc.baseBet * 1.8f).roundToInt() else npc.baseBet
        val targetId = state.browsingBike.id.takeIf { state.isOwned(it) } ?: state.progress.selectedBikeId
        val oppBike = if (rec.wantsEqualizedBike) BikeCatalog.byId(targetId) else BikeCatalog.byId(npc.bikeId)
        val oppUp = BikeUpgradeState(if (rec.wantsEqualizedBike) state.upgradesOf(targetId).engineSpecTier else 2, BikeCatalog.partsFor(oppBike).associate { it.key to 3 })
        val customOpp = com.example.game.OpponentSetup(
            rivalName = "${npc.name} • ${if (npc.isRivalMechanic) npc.mechStyle.label else npc.personality.label}",
            rivalStyle = RivalStyle.BALANCED,
            bike = oppBike,
            color = oppBike.palette.random(),
            upgrades = oppUp,
            stats = BikeCatalog.computeStats(oppBike, oppUp),
            visualUpgrades = oppUp.visualUpgradesFor(oppBike),
            skillMultiplier = 1.0f,
            launchDelaySec = 0.09f,
            launchBonus = 0.09f,
            shiftAccuracy = 0.80f,
            nitroTriggerFraction = 0.45f,
            rewardCoinsWin = bet + 250,
            rewardCoinsLose = 80,
            npcPersonality = if (npc.isRivalMechanic) null else npc.personality,
            rivalMechanicStyle = if (npc.isRivalMechanic) npc.mechStyle else null,
        )
        pendingDirectNpcId = npc.id
        _uiState.update { it.copy(screen = AppScreen.RACE, noticeMessage = if (rec.wantsHigherBet) "${npc.name} minta taruhan gede ($bet)!" else null) }
        _raceSnapshot.value = buildSnapshot(mode = RaceMode.DIRECT_NPC_DUEL, bikeId = targetId, distance = RaceDistance.M201, betCoins = bet.coerceAtMost(state.progress.coins), customOpponent = customOpp)
    }

    fun startJockeySpar(equalized: Boolean) {
        val state = _uiState.value
        val pj = state.progress.permanentJockey ?: run {
            _uiState.update { it.copy(noticeMessage = "Rekrut joki permanen dulu buat sparring!") }
            return
        }
        val targetId = state.browsingBike.id.takeIf { state.isOwned(it) } ?: state.progress.selectedBikeId
        val oppBikeId = if (equalized) targetId else (state.progress.livingJockey.bestBikeId(targetId) ?: targetId)
        val oppBike = BikeCatalog.byId(oppBikeId)
        val oppUp = state.upgradesOf(targetId)
        val customOpp = com.example.game.OpponentSetup(
            rivalName = "Sparring: ${pj.candidate.name}",
            rivalStyle = RivalStyle.BALANCED,
            bike = oppBike,
            color = oppBike.palette.first(),
            upgrades = oppUp,
            stats = BikeCatalog.computeStats(oppBike, oppUp),
            visualUpgrades = oppUp.visualUpgradesFor(oppBike),
            skillMultiplier = (0.94f + pj.effectiveSkill * 0.12f).coerceIn(0.92f, 1.08f),
            launchDelaySec = 0.10f,
            launchBonus = 0.08f,
            shiftAccuracy = 0.80f,
            nitroTriggerFraction = 0.50f,
            rewardCoinsWin = 0,
            rewardCoinsLose = 0,
            npcPersonality = NpcJockeyPersonality.STABIL,
        )
        _uiState.update { it.copy(screen = AppScreen.RACE, noticeMessage = "Sparring gratis! ${state.progress.rookie.name} ikut nonton.") }
        _raceSnapshot.value = buildSnapshot(mode = RaceMode.JOCKEY_SPAR, bikeId = targetId, distance = RaceDistance.M201, customOpponent = customOpp)
    }

    // ─────────────────────────────────────────────────────────────────────────
    // ── Sixth Big Update Actions: Pasar Gelap, Big Bike Parts, Transfer, Custom Orders ──
    // ─────────────────────────────────────────────────────────────────────────
    fun openBlackMarket() {
        _uiState.update { state ->
            val refreshed = state.progress.blackMarket.refreshIfNeeded(DailyMissionCatalog.currentDayKey())
            val updated = state.progress.copy(blackMarket = refreshed)
            storage.save(updated)
            state.copy(screen = AppScreen.BLACK_MARKET, progress = updated, noticeMessage = null)
        }
    }

    fun buyBlackMarketItem(itemId: String) {
        val def = BlackMarketCatalog.byId(itemId) ?: return
        _uiState.update { state ->
            val bm = state.progress.blackMarket
            val stock = bm.stockOf(itemId)
            val price = bm.priceOf(def)
            if (stock <= 0) return@update state.copy(noticeMessage = "Stok ${def.name} habis hari ini! Cek besok.")
            if (state.progress.coins < price) {
                soundEngine.playFalseStart()
                return@update state.copy(noticeMessage = "Koin kurang (${formatCoins(price)})!")
            }
            // Occasional raid while shopping (not too frequent!)
            val raided = Random.nextFloat() < 0.14f
            soundEngine.playUpgrade()
            val updatedBm = bm.copy(
                ownedItemIds = bm.ownedItemIds + itemId,
                stockByItem = bm.stockByItem + (itemId to (stock - 1).coerceAtLeast(0)),
                raidActive = raided,
                raidPendingItemId = if (raided) itemId else null,
                raidPendingFine = 1400 + (price / 2),
                lastNotice = if (raided) "RAZIA MENDADAK! Kabur atau kena denda!" else "Beli ${def.name}! Pasang di BENGKEL.",
            )
            val updated = state.progress.copy(coins = state.progress.coins - price, blackMarket = updatedBm)
            storage.save(updated)
            state.copy(progress = updated, noticeMessage = updatedBm.lastNotice)
        }
    }

    fun sellBlackMarketItem(itemId: String) {
        val def = BlackMarketCatalog.byId(itemId) ?: return
        _uiState.update { state ->
            val bm = state.progress.blackMarket
            if (itemId !in bm.ownedItemIds) return@update state
            val sell = bm.sellBackPrice(def)
            soundEngine.playCoin()
            val cleanedEq = bm.equippedItemsByBike.mapValues { (_, s) -> s - itemId }
            val updated = state.progress.copy(
                coins = state.progress.coins + sell,
                blackMarket = bm.copy(ownedItemIds = bm.ownedItemIds - itemId, equippedItemsByBike = cleanedEq),
            )
            storage.save(updated)
            state.copy(progress = updated, noticeMessage = "Jual balik ${def.name}: +${formatCoins(sell)} Koin (harga jatuh).")
        }
    }

    fun toggleEquipBlackMarketItem(bikeId: String, itemId: String) {
        val def = BlackMarketCatalog.byId(itemId) ?: return
        val bike = BikeCatalog.byId(bikeId)
        _uiState.update { state ->
            val bm = state.progress.blackMarket
            if (itemId !in bm.ownedItemIds) return@update state
            if (def.injectionOrBigOnly && !bike.isInjection && !bike.isBigBike) {
                return@update state.copy(noticeMessage = "${def.name} khusus motor injeksi / motor gede!")
            }
            val current = bm.equippedItemsByBike[bikeId].orEmpty()
            val next = if (itemId in current) current - itemId else current + itemId
            soundEngine.playCoin()
            val updated = state.progress.copy(blackMarket = bm.copy(equippedItemsByBike = bm.equippedItemsByBike + (bikeId to next)))
            storage.save(updated)
            state.copy(progress = updated, noticeMessage = if (itemId in next) "${def.name} terpasang di ${bike.shortName}!" else "${def.name} dilepas.")
        }
    }

    fun buySmuggledBike(bikeId: String) {
        val bike = BikeCatalog.byId(bikeId)
        _uiState.update { state ->
            if (bike.id in state.progress.ownedBikeIds) return@update state.copy(noticeMessage = "Sudah punya ${bike.shortName}!")
            val bm = state.progress.blackMarket
            if (bike.id == "smuggle_superbike_1000" && !bm.superbikeAvailableToday) {
                return@update state.copy(noticeMessage = if (bm.superbikeBoughtByRival) "Keduluan Koh Anton! Cek besok lagi." else "Stok Superbike 1000 Gelap kosong hari ini.")
            }
            if (state.progress.coins < bike.price) {
                soundEngine.playFalseStart()
                return@update state.copy(noticeMessage = "Koin kurang (${formatCoins(bike.price)})!")
            }
            val raided = Random.nextFloat() < 0.18f
            soundEngine.playWin()
            val updated = state.progress.copy(
                coins = state.progress.coins - bike.price,
                ownedBikeIds = state.progress.ownedBikeIds + bike.id,
                selectedBikeId = bike.id,
                blackMarket = bm.copy(
                    superbikeAvailableToday = if (bike.id == "smuggle_superbike_1000") false else bm.superbikeAvailableToday,
                    raidActive = raided,
                    raidPendingBikeId = if (raided) bike.id else null,
                    raidPendingFine = if (bike.id == "smuggle_superbike_1000") 18000 else 3200,
                    lastNotice = if (raided) "RAZIA! Kabur bawa ${bike.shortName} atau disita!" else "DAPAT ${bike.shortName} [TANPA SURAT]!",
                ),
            )
            storage.save(updated)
            state.copy(progress = updated, noticeMessage = updated.blackMarket.lastNotice)
        }
    }

    fun resolveBlackMarketRaid(tryEscape: Boolean) {
        _uiState.update { state ->
            val bm = state.progress.blackMarket
            if (!bm.raidActive) return@update state
            if (tryEscape && Random.nextFloat() < 0.62f) {
                soundEngine.playWin()
                val rw = state.progress.rivalWorkshop.copy(playerReputation = (state.progress.rivalWorkshop.playerReputation + 4).coerceAtMost(100))
                val updated = state.progress.copy(rivalWorkshop = rw, blackMarket = bm.copy(raidActive = false, raidPendingBikeId = null, raidPendingItemId = null, lastNotice = "Berhasil kabur dari razia! Reputasi +4!"))
                storage.save(updated)
                state.copy(progress = updated, noticeMessage = "Lolos dari razia! Anak tongkrongan salut!")
            } else {
                soundEngine.playFalseStart()
                val fine = bm.raidPendingFine.coerceAtMost(state.progress.coins)
                val nextImpound = bm.raidPendingBikeId?.let { bm.impoundedBikeIds + it } ?: bm.impoundedBikeIds
                val nextOwnedItems = bm.raidPendingItemId?.let { bm.ownedItemIds - it } ?: bm.ownedItemIds
                val updated = state.progress.copy(
                    coins = state.progress.coins - fine,
                    blackMarket = bm.copy(
                        raidActive = false,
                        raidPendingBikeId = null,
                        raidPendingItemId = null,
                        ownedItemIds = nextOwnedItems,
                        impoundedBikeIds = nextImpound,
                        lastNotice = "KETANGKAP! Denda ${formatCoins(fine)} Koin & barang disita!",
                    ),
                )
                storage.save(updated)
                state.copy(progress = updated, noticeMessage = updated.blackMarket.lastNotice)
            }
        }
    }

    fun redeemImpoundedBike(bikeId: String) {
        val bike = BikeCatalog.byId(bikeId)
        val fine = if (bikeId == "smuggle_superbike_1000") 15000 else 3500
        _uiState.update { state ->
            if (state.progress.coins < fine) return@update state.copy(noticeMessage = "Koin kurang buat nebus (${formatCoins(fine)})!")
            soundEngine.playCoin()
            val updated = state.progress.copy(
                coins = state.progress.coins - fine,
                blackMarket = state.progress.blackMarket.copy(impoundedBikeIds = state.progress.blackMarket.impoundedBikeIds - bikeId),
            )
            storage.save(updated)
            state.copy(progress = updated, noticeMessage = "${bike.shortName} berhasil ditebus!")
        }
    }

    // #7 Exclusive Big-Bike Parts
    fun upgradeBigBikePart(bikeId: String, part: BigBikePartType) {
        val bike = BikeCatalog.byId(bikeId)
        if (!bike.isBigBike) return
        _uiState.update { state ->
            val currentMap = state.progress.bigBikePartsOf(bikeId)
            val lvl = currentMap[part.key] ?: 0
            if (lvl >= 3) return@update state.copy(noticeMessage = "${part.label} sudah mentok Lv.3!")
            val cost = (part.baseCost * (1f + lvl * 0.65f)).toInt()
            if (state.progress.coins < cost) {
                soundEngine.playFalseStart()
                return@update state.copy(noticeMessage = "Koin kurang (${formatCoins(cost)})!")
            }
            soundEngine.playUpgrade()
            val nextMap = currentMap + (part.key to (lvl + 1))
            val updated = state.progress.copy(
                coins = state.progress.coins - cost,
                bigBikePartsByBike = state.progress.bigBikePartsByBike + (bikeId to nextMap),
            )
            storage.save(updated)
            state.copy(progress = updated, noticeMessage = "${part.label} naik ke Lv.${lvl + 1} di ${bike.shortName}!")
        }
    }

    // #1 Transfer Joki Actions
    fun recruitSecondJockey(candidateId: String) {
        val cand = TransferJockeyCatalog.byId(candidateId) ?: return
        _uiState.update { state ->
            val jt = state.progress.jockeyTransfer
            if (jt.secondJockey != null) return@update state.copy(noticeMessage = "Slot Joki Kedua penuh! Lepas dulu kalau mau ganti.")
            val races = jt.racesVsCandidate[cand.id] ?: 0
            val rep = state.progress.rivalWorkshop.playerReputation
            if (races < cand.reqRacesAgainst || rep < cand.reqReputation) {
                return@update state.copy(noticeMessage = "Syarat belum cukup: balap ≥${cand.reqRacesAgainst}× (sekarang $races) & Rep ≥${cand.reqReputation} (sekarang $rep).")
            }
            if (state.progress.coins < cand.transferFee) {
                soundEngine.playFalseStart()
                return@update state.copy(noticeMessage = "Koin kurang buat biaya transfer (${formatCoins(cand.transferFee)})!")
            }
            soundEngine.playWin()
            val hired = ContractedJockey(
                id = cand.id, name = cand.name, skillRating = cand.skillRating, salaryPerCycle = cand.salaryPerCycle,
                contractRacesLeft = 10, trait = cand.trait, maxCcAllowed = cand.maxCcAllowed,
                helmetHex = cand.helmetHex, shirtHex = cand.shirtHex,
            )
            val updated = state.progress.copy(
                coins = state.progress.coins - cand.transferFee,
                jockeyTransfer = jt.copy(secondJockey = hired, releasedOrSoldIds = jt.releasedOrSoldIds - cand.id, lastMessage = "${cand.name} resmi gabung sebagai Joki Kedua!"),
            )
            storage.save(updated)
            state.copy(progress = updated, noticeMessage = "${cand.name} resmi gabung tim!")
        }
    }

    fun renewSecondJockey() {
        _uiState.update { state ->
            val jt = state.progress.jockeyTransfer
            val sj = jt.secondJockey ?: return@update state
            val newSal = if (sj.wins >= 3) (sj.salaryPerCycle * 1.18f).toInt() else sj.salaryPerCycle
            val fee = newSal * 2
            if (state.progress.coins < fee) return@update state.copy(noticeMessage = "Koin kurang buat perpanjang (${formatCoins(fee)})!")
            soundEngine.playUpgrade()
            val updated = state.progress.copy(
                coins = state.progress.coins - fee,
                jockeyTransfer = jt.copy(secondJockey = sj.copy(contractRacesLeft = 10, salaryPerCycle = newSal, lateSalaryCount = 0, morale = (sj.morale + 10).coerceAtMost(100))),
            )
            storage.save(updated)
            state.copy(progress = updated, noticeMessage = "Kontrak ${sj.name} diperpanjang (Gaji ${formatCoins(newSal)})!")
        }
    }

    fun releaseSecondJockey() {
        _uiState.update { state ->
            val jt = state.progress.jockeyTransfer
            val sj = jt.secondJockey ?: return@update state
            val updated = state.progress.copy(
                jockeyControlModeKey = if (state.progress.jockeyControlMode == JockeyControlMode.SECOND) JockeyControlMode.SELF.key else state.progress.jockeyControlModeKey,
                jockeyTransfer = jt.copy(secondJockey = null, releasedOrSoldIds = jt.releasedOrSoldIds + sj.id, lastMessage = "${sj.name} dilepas bebas."),
            )
            storage.save(updated)
            state.copy(progress = updated, noticeMessage = "${sj.name} dilepas!")
        }
    }

    fun respondTransferOffer(acceptSell: Boolean) {
        _uiState.update { state ->
            val jt = state.progress.jockeyTransfer
            val offer = jt.pendingOffer ?: return@update state
            if (acceptSell) {
                soundEngine.playCoin()
                val nextRk = if (offer.targetJockeyId == "rookie") state.progress.rookie.copy(stageStep = RookieStage.RECRUITED_RIVAL.step) else state.progress.rookie
                val nextSec = if (offer.targetJockeyId != "rookie") null else jt.secondJockey
                val updated = state.progress.copy(
                    coins = state.progress.coins + offer.offerCoins,
                    rookie = nextRk,
                    jockeyTransfer = jt.copy(secondJockey = nextSec, pendingOffer = null, releasedOrSoldIds = jt.releasedOrSoldIds + offer.targetJockeyId, lastMessage = "${offer.targetName} dilepas ke ${offer.buyerTeam}! +${formatCoins(offer.offerCoins)} Koin"),
                )
                storage.save(updated)
                state.copy(progress = updated, noticeMessage = updated.jockeyTransfer.lastMessage)
            } else {
                val sj = jt.secondJockey
                val nextSec = if (sj != null && offer.targetJockeyId == sj.id) sj.copy(salaryPerCycle = sj.salaryPerCycle + offer.keepSalaryRaise, morale = (sj.morale + 14).coerceAtMost(100)) else sj
                val updated = state.progress.copy(jockeyTransfer = jt.copy(secondJockey = nextSec, pendingOffer = null, lastMessage = "${offer.targetName} dipertahankan dengan kenaikan gaji!"))
                storage.save(updated)
                state.copy(progress = updated, noticeMessage = updated.jockeyTransfer.lastMessage)
            }
        }
    }

    // #2 Custom Workshop Orders
    fun submitCustomOrder(orderId: String, tune: CustomOrderTune) {
        _uiState.update { state ->
            val order = state.progress.customOrders.firstOrNull { it.id == orderId } ?: return@update state
            val bike = BikeCatalog.byId(order.bikeId)
            val cost = tune.cost(bike.isBigBike)
            if (cost > order.budgetCoins) {
                soundEngine.playFalseStart()
                return@update state.copy(noticeMessage = "Melewati budget pelanggan (${formatCoins(cost)} / ${formatCoins(order.budgetCoins)})!")
            }
            val (score, evalNote) = CustomOrderCatalog.evaluate(order, tune)
            val leftover = (order.budgetCoins - cost).coerceAtLeast(0)
            val payout = when {
                score >= 82 -> (leftover + 750 * order.difficulty.rewardMult).toInt()
                score >= 58 -> (leftover + 350 * order.difficulty.rewardMult).toInt()
                else -> (leftover * 0.25f).toInt()
            }
            val repDelta = if (score >= 82) order.difficulty.repReward else if (score < 58) -order.difficulty.repPenalty else 1
            if (score >= 58) soundEngine.playWin() else soundEngine.playFalseStart()
            val rw = state.progress.rivalWorkshop.copy(playerReputation = (state.progress.rivalWorkshop.playerReputation + repDelta).coerceIn(10, 100))
            val nextBl = if (order.helperAssigned == "raka") state.progress.balancing.copy(rakaMechanicSkill = (state.progress.balancing.rakaMechanicSkill + 1).coerceAtMost(10)) else state.progress.balancing
            val rest = state.progress.customOrders.filterNot { it.id == orderId }
            val updated = state.progress.copy(
                coins = state.progress.coins + payout,
                rivalWorkshop = rw,
                customOrders = rest,
                balancing = nextBl,
            )
            storage.save(updated)
            state.copy(progress = updated, noticeMessage = "Skor $score/100 • +${formatCoins(payout)} Koin! $evalNote")
        }
    }

    fun rejectCustomOrder(orderId: String) {
        _uiState.update { state ->
            val rest = state.progress.customOrders.filterNot { it.id == orderId }
            val streak = state.progress.balancing.rejectedOrdersStreak + 1
            val repDrop = if (streak >= 3) 4 else 0
            val updated = state.progress.copy(
                customOrders = rest,
                balancing = state.progress.balancing.copy(rejectedOrdersStreak = streak),
                rivalWorkshop = state.progress.rivalWorkshop.copy(playerReputation = (state.progress.rivalWorkshop.playerReputation - repDrop).coerceAtLeast(10)),
            )
            storage.save(updated)
            state.copy(progress = updated, noticeMessage = if (repDrop > 0) "Kebanyakan nolak order! Reputasi -$repDrop." else "Orderan ditolak.")
        }
    }

    fun toggleHelperOnCustomOrder(orderId: String, helper: String) {
        _uiState.update { state ->
            val list = state.progress.customOrders.map {
                if (it.id == orderId) it.copy(helperAssigned = if (it.helperAssigned == helper) null else helper, racesLeft = if (it.helperAssigned == null) it.racesLeft + 1 else it.racesLeft)
                else it
            }
            val updated = state.progress.copy(customOrders = list)
            storage.save(updated)
            state.copy(progress = updated, noticeMessage = "Status bantuan tim diperbarui.")
        }
    }

    // ── Seventh Big Update Actions ──
    fun buyLicense(level: Int) {
        val def = LicenseCatalog.byLevel(level)
        if (level <= 0) return
        _uiState.update { state ->
            if (state.progress.unlockedLicenseLevel >= level) {
                return@update state.copy(noticeMessage = "${def.name} sudah terbuka!")
            }
            if (state.progress.coins < def.coinPrice) {
                soundEngine.playFalseStart()
                return@update state.copy(noticeMessage = "Koin kurang buat ${def.name} (${formatCoins(def.coinPrice)} Koin)!")
            }
            soundEngine.playUpgrade()
            val updated = state.progress.copy(
                coins = state.progress.coins - def.coinPrice,
                v7 = state.progress.v7.copy(purchasedLicenseLevel = maxOf(state.progress.v7.purchasedLicenseLevel, level)),
            )
            storage.save(updated)
            state.copy(progress = updated, noticeMessage = "Mantap! ${def.name} resmi aktif!")
        }
    }

    fun startTestRide(bikeId: String) {
        val state = _uiState.value
        val bike = BikeCatalog.byId(bikeId)
        if (bikeId in state.progress.v7.testRiddenBikeIds) {
            _uiState.update { it.copy(noticeMessage = "Test ride ${bike.shortName} cuma boleh 1× ya!") }
            return
        }
        val updated = state.progress.copy(
            v7 = state.progress.v7.copy(testRiddenBikeIds = state.progress.v7.testRiddenBikeIds + bikeId),
        )
        storage.save(updated)
        val snap = raceEngine.newRaceSnapshot(
            mode = RaceMode.QUICK_RACE,
            playerBike = bike,
            playerColor = bike.palette.first(),
            playerUpgrades = BikeUpgradeState(),
            playerTuning = BikeTuning.DEFAULT,
            distance = RaceDistance.M201,
            trackVenue = state.progress.selectedTrackVenue,
            weather = WeatherCondition.CLEAR,
            fuel = FuelType.BENSIN,
            condition = BikeCondition.SEHAT,
            jockey = state.progress.activeJockey,
        ).copy(
            isTestRide = true,
            modeBannerText = "TEST RIDE GRATIS • Tanpa hadiah & tidak merusak motor",
        )
        _raceSnapshot.value = snap
        _uiState.update { it.copy(progress = updated, screen = AppScreen.RACE, noticeMessage = null) }
    }

    fun acceptSecondJockeySelfOffer() {
        val candId = _uiState.value.progress.jockeyTransfer.selfOfferCandidateId ?: return
        _uiState.update { state ->
            val updated = state.progress.copy(jockeyTransfer = state.progress.jockeyTransfer.copy(selfOfferCandidateId = null))
            state.copy(progress = updated)
        }
        recruitSecondJockey(candId)
    }

    fun dismissSecondJockeySelfOffer() {
        _uiState.update { state ->
            val jt = state.progress.jockeyTransfer
            val id = jt.selfOfferCandidateId ?: return@update state
            val updated = state.progress.copy(
                jockeyTransfer = jt.copy(selfOfferCandidateId = null, dismissedSelfOfferIds = jt.dismissedSelfOfferIds + id),
            )
            storage.save(updated)
            state.copy(progress = updated, noticeMessage = "Tawaran ditolak. Bisa rekrut kapan aja di menu TIM → JOKI.")
        }
    }

    fun openV7ModeHub(mode: RaceMode) {
        _uiState.update { state ->
            var v7 = state.progress.v7
            if (mode == RaceMode.RANDOM_BIKE && v7.randomDraw.charTraits.isEmpty()) {
                v7 = v7.copy(randomDraw = V7Catalog.generateRandomDraw())
            }
            if (mode == RaceMode.TRACK_KING && v7.trackKing.currentChallenger == null) {
                val ch = V7Catalog.generateTrackKingChallenger(v7.trackKing.wave, state.selectedBike, state.progress.jockeyTransfer.releasedOrSoldIds)
                v7 = v7.copy(trackKing = v7.trackKing.copy(currentChallenger = ch, selectedBikeId = state.selectedBike.id))
            }
            if (mode == RaceMode.SPEC_EQUAL && v7.specEqualBikeId.isBlank()) {
                v7 = v7.copy(specEqualBikeId = V7Catalog.generateSpecBikeId(v7.specClass))
            }
            val updated = state.progress.copy(v7 = v7)
            _uiState.value.let { }
            state.copy(screen = AppScreen.V7_MODE_HUB, activeV7HubMode = mode, progress = updated, noticeMessage = null)
        }
    }

    fun setRainForecast(forecast: RainForecast) {
        _uiState.update { state ->
            val updated = state.progress.copy(v7 = state.progress.v7.copy(rainForecast = forecast))
            storage.save(updated)
            state.copy(progress = updated)
        }
    }

    fun rerollRandomBike(theme: RandomBikeTheme) {
        _uiState.update { state ->
            val draw = V7Catalog.generateRandomDraw(theme)
            val updated = state.progress.copy(v7 = state.progress.v7.copy(randomDraw = draw))
            state.copy(progress = updated, noticeMessage = "Undian baru: ${BikeCatalog.byId(draw.bikeId).shortName} (${draw.theme.label})!")
        }
    }

    fun fixRandomBikeOneThing() {
        _uiState.update { state ->
            val draw = state.progress.v7.randomDraw
            if (draw.fixedOneThing) return@update state.copy(noticeMessage = "Cuma boleh benerin 1 hal sebelum start!")
            if (state.progress.coins < 150) return@update state.copy(noticeMessage = "Butuh 150 Koin buat benerin 1 hal!")
            soundEngine.playUpgrade()
            val updated = state.progress.copy(
                coins = state.progress.coins - 150,
                v7 = state.progress.v7.copy(randomDraw = draw.copy(fixedOneThing = true, gearOffset = 0, tweakLabel = "Karbu & gir dirapiin")),
            )
            storage.save(updated)
            state.copy(progress = updated, noticeMessage = "1 setelan motor acak udah dirapiin!")
        }
    }

    fun setSpecBikeClass(specClass: SpecBikeClass) {
        _uiState.update { state ->
            val bikeId = V7Catalog.generateSpecBikeId(specClass)
            val updated = state.progress.copy(v7 = state.progress.v7.copy(specClass = specClass, specEqualBikeId = bikeId))
            state.copy(progress = updated)
        }
    }

    fun updateRelayLeg(index: Int, driver: V7DriverSlot, bikeId: String) {
        _uiState.update { state ->
            val rel = state.progress.v7.relay
            val nextLegs = rel.legs.toMutableList()
            if (index in nextLegs.indices) nextLegs[index] = V7SlotAssignment(driver, bikeId)
            val updated = state.progress.copy(v7 = state.progress.v7.copy(relay = rel.copy(legs = nextLegs)))
            state.copy(progress = updated)
        }
    }

    fun toggleRelayBigClass() {
        _uiState.update { state ->
            val rel = state.progress.v7.relay
            val updated = state.progress.copy(v7 = state.progress.v7.copy(relay = rel.copy(isBigClass = !rel.isBigClass)))
            state.copy(progress = updated)
        }
    }

    fun updateTeam3v3Slot(index: Int, driver: V7DriverSlot, bikeId: String) {
        _uiState.update { state ->
            val t3 = state.progress.v7.team3v3
            val nextSlots = t3.slots.toMutableList()
            if (index in nextSlots.indices) nextSlots[index] = V7SlotAssignment(driver, bikeId)
            val updated = state.progress.copy(v7 = state.progress.v7.copy(team3v3 = t3.copy(slots = nextSlots)))
            state.copy(progress = updated)
        }
    }

    fun setTrackKingSelection(driver: V7DriverSlot, bikeId: String) {
        _uiState.update { state ->
            val tk = state.progress.v7.trackKing
            val updated = state.progress.copy(v7 = state.progress.v7.copy(trackKing = tk.copy(selectedDriver = driver, selectedBikeId = bikeId)))
            state.copy(progress = updated)
        }
    }

    fun cashOutTrackKing() {
        _uiState.update { state ->
            val tk = state.progress.v7.trackKing
            if (tk.bankedCoins <= 0) return@update state
            soundEngine.playWin()
            val updated = state.progress.copy(
                coins = state.progress.coins + tk.bankedCoins,
                v7 = state.progress.v7.copy(
                    trackKing = tk.copy(active = false, wave = 1, bankedCoins = 0, oilCarryPct = 100, driverFatigueCarry = 0, currentChallenger = null, lastBanner = "Berhasil tarik ${formatCoins(tk.bankedCoins)} Koin!"),
                ),
            )
            storage.save(updated)
            state.copy(progress = updated, noticeMessage = "Tarik hadiah Raja Trek +${formatCoins(tk.bankedCoins)} Koin!")
        }
    }

    fun startNewBracket16(isSpecEqual: Boolean) {
        _uiState.update { state ->
            val specId = V7Catalog.generateSpecBikeId(SpecBikeClass.RANDOM)
            val br = V7Catalog.generateBracket16(
                playerName = state.progress.teamName.ifBlank { "Kamu" },
                playerBikeId = state.selectedBike.id,
                playerRep = state.progress.rivalWorkshop.playerReputation,
                isSpecEqual = isSpecEqual,
                specBikeId = specId,
                releasedJockeyIds = state.progress.jockeyTransfer.releasedOrSoldIds,
            )
            val updated = state.progress.copy(v7 = state.progress.v7.copy(bracket = br))
            state.copy(progress = updated, noticeMessage = "Bagan 16 joki baru siap dimulai!")
        }
    }

    fun startNewSpecTourney(specClass: SpecBikeClass) {
        _uiState.update { state ->
            val st = V7Catalog.generateSpecTourney(specClass)
            val updated = state.progress.copy(v7 = state.progress.v7.copy(specTourney = st))
            state.copy(progress = updated, noticeMessage = st.lastSummary)
        }
    }

    fun resolveSmuggledRaid(escape: Boolean) {
        _uiState.update { state ->
            val sm = state.progress.v7.smuggled
            if (!sm.raidPending) return@update state
            if (escape) {
                val ok = Random.nextFloat() < 0.65f
                if (ok) {
                    soundEngine.playWin()
                    val updated = state.progress.copy(
                        rivalWorkshop = state.progress.rivalWorkshop.copy(playerReputation = (state.progress.rivalWorkshop.playerReputation + 8).coerceAtMost(100)),
                        v7 = state.progress.v7.copy(smuggled = sm.copy(raidPending = false, raidBikeId = null, lastNotice = "LOLOS RAZIA! Reputasi tongkrongan +8!")),
                    )
                    storage.save(updated)
                    state.copy(progress = updated, noticeMessage = "Berhasil kabur dari razia! Reputasi +8!")
                } else {
                    soundEngine.playFalseStart()
                    val imp = sm.raidBikeId
                    val bm = if (imp != null) state.progress.blackMarket.copy(impoundedBikeIds = state.progress.blackMarket.impoundedBikeIds + imp) else state.progress.blackMarket
                    val updated = state.progress.copy(blackMarket = bm, v7 = state.progress.v7.copy(smuggled = sm.copy(raidPending = false, raidBikeId = null, lastNotice = "Ketangkep! Motor disita sementara — tebus di Pasar Gelap!")))
                    storage.save(updated)
                    state.copy(progress = updated, noticeMessage = "Ketangkep razia! Tebus motor di Pasar Gelap.")
                }
            } else {
                val pay = sm.raidFineCoins.coerceAtMost(state.progress.coins)
                val updated = state.progress.copy(coins = state.progress.coins - pay, v7 = state.progress.v7.copy(smuggled = sm.copy(raidPending = false, raidBikeId = null, lastNotice = "Bayar denda ${formatCoins(pay)} Koin.")))
                storage.save(updated)
                state.copy(progress = updated, noticeMessage = "Bayar denda razia ${formatCoins(pay)} Koin.")
            }
        }
    }

    fun toggleEnduranceJockeyWheelie() { _raceSnapshot.update { raceEngine.toggleEnduranceJockeyWheelie(it) } }
    fun performEndurancePitStop(fullService: Boolean) { _raceSnapshot.update { raceEngine.performEndurancePitStop(it, fullService) } }
    fun setTeamTacticOrder(orderLabel: String) { _raceSnapshot.update { raceEngine.setTeamTacticOrder(it, orderLabel) } }

    fun startV7ModeRace(mode: RaceMode, driverSlot: V7DriverSlot? = null, bikeIdOverride: String? = null) {
        val state = _uiState.value
        val v7 = state.progress.v7
        val chosenDriver = driverSlot ?: when (state.progress.jockeyControlMode) {
            JockeyControlMode.PERMANENT -> V7DriverSlot.PERMANENT
            JockeyControlMode.SECOND -> V7DriverSlot.SECOND
            JockeyControlMode.ROOKIE -> V7DriverSlot.ROOKIE
            else -> V7DriverSlot.SELF
        }
        val controlMode = when (chosenDriver) {
            V7DriverSlot.PERMANENT -> JockeyControlMode.PERMANENT
            V7DriverSlot.SECOND -> JockeyControlMode.SECOND
            V7DriverSlot.ROOKIE -> JockeyControlMode.ROOKIE
            V7DriverSlot.SELF -> JockeyControlMode.SELF
        }
        val bikeId = when (mode) {
            RaceMode.RANDOM_BIKE -> v7.randomDraw.bikeId
            RaceMode.SPEC_EQUAL -> v7.specEqualBikeId
            RaceMode.TOURNAMENT_SPEC -> v7.specTourney.bikeId
            RaceMode.BRACKET_16 -> if (v7.bracket.isSpecEqual) v7.bracket.specBikeId else (bikeIdOverride ?: state.selectedBike.id)
            RaceMode.ESTAFET_3 -> v7.relay.legs.getOrNull(v7.relay.currentLeg)?.bikeId ?: state.selectedBike.id
            RaceMode.TRACK_KING -> v7.trackKing.selectedBikeId
            RaceMode.TEAM_3V3 -> v7.team3v3.slots.firstOrNull()?.bikeId ?: state.selectedBike.id
            else -> bikeIdOverride ?: state.selectedBike.id
        }
        if (mode == RaceMode.SMUGGLED_CHAOS && !BikeCatalog.isSmuggledFamily(bikeId)) {
            _uiState.update { it.copy(noticeMessage = "Wajib pakai motor selundupan! Beli dulu di Pasar Gelap.") }
            return
        }
        val bike = BikeCatalog.byId(bikeId)
        val isSpecLocked = mode == RaceMode.SPEC_EQUAL || mode == RaceMode.TOURNAMENT_SPEC || (mode == RaceMode.BRACKET_16 && v7.bracket.isSpecEqual)
        val upg = if (isSpecLocked || mode == RaceMode.RANDOM_BIKE) BikeUpgradeState() else state.upgradesOf(bike.id)
        val tune = if (isSpecLocked) BikeTuning.DEFAULT else state.tuningOf(bike.id)
        val dist = when (mode) {
            RaceMode.ENDURANCE_WHEELIE -> RaceDistance.M2000
            RaceMode.ELIMINATION -> RaceDistance.M1000
            RaceMode.SMUGGLED_CHAOS -> RaceDistance.M1000
            else -> state.selectedDistance
        }
        val weather = if (mode == RaceMode.HEAVY_RAIN) WeatherCondition.RAIN else WeatherCondition.CLEAR
        val baseSnap = raceEngine.newRaceSnapshot(
            mode = mode,
            playerBike = bike,
            playerColor = state.colorOf(bike),
            playerUpgrades = upg,
            playerTuning = tune,
            distance = dist,
            trackVenue = state.progress.selectedTrackVenue,
            weather = weather,
            swappedEngineBike = if (isSpecLocked) null else state.progress.swappedEngineBikeOf(bike.id),
            fuel = if (isSpecLocked) FuelType.BENSIN else state.progress.equippedFuelOf(bike.id),
            condition = if (isSpecLocked) BikeCondition.SEHAT else state.progress.conditionOf(bike.id),
            jockey = state.progress.activeJockey,
            jockeyControlMode = controlMode,
            permanentJockey = if (controlMode == JockeyControlMode.PERMANENT) state.progress.permanentJockey else null,
            secondJockey = if (controlMode == JockeyControlMode.SECOND) state.progress.jockeyTransfer.secondJockey else null,
            rookieDriver = if (controlMode == JockeyControlMode.ROOKIE) state.progress.rookie else null,
            mechanicHeatReduction = if (isSpecLocked) 0f else state.progress.activeMechanic.heatReductionBonus,
            blackMarketItems = if (isSpecLocked) emptyList() else state.progress.equippedBlackMarketOf(bike.id),
            bigBikePartLevels = if (isSpecLocked) emptyMap() else state.progress.bigBikePartsOf(bike.id),
            manualShiftMode = state.progress.balancing.manualShiftMode,
        )
        // Build extra racers for Elimination (10 extra = 12 total) and 3v3 (4 extra = 6 total)
        val extraList = when (mode) {
            RaceMode.ELIMINATION -> (1..10).map { i ->
                com.example.game.ExtraRacerRenderState(
                    id = "elim_$i",
                    label = "Joki #$i",
                    isTeammate = false,
                    setup = baseSnap.opponentSetup.copy(rivalName = "Joki #$i", skillMultiplier = 0.72f + (i % 5) * 0.065f),
                    state = baseSnap.opponent.copy(),
                    laneFraction = 0.56f + (i % 3) * 0.06f,
                )
            }
            RaceMode.TEAM_3V3 -> listOf(
                com.example.game.ExtraRacerRenderState("m1", "Teman 2", true, baseSnap.opponentSetup.copy(rivalName = "Teman 2", skillMultiplier = 0.90f), baseSnap.opponent.copy(), 0.54f),
                com.example.game.ExtraRacerRenderState("m2", "Teman 3", true, baseSnap.opponentSetup.copy(rivalName = "Teman 3", skillMultiplier = 0.85f), baseSnap.opponent.copy(), 0.70f),
                com.example.game.ExtraRacerRenderState("e2", "Rival 2", false, baseSnap.opponentSetup.copy(rivalName = "Rival 2", skillMultiplier = 0.92f), baseSnap.opponent.copy(), 0.58f),
                com.example.game.ExtraRacerRenderState("e3", "Rival 3", false, baseSnap.opponentSetup.copy(rivalName = "Rival 3", skillMultiplier = 0.86f), baseSnap.opponent.copy(), 0.66f),
            )
            else -> emptyList()
        }
        val tunedOpponent = if (mode == RaceMode.SMUGGLED_CHAOS) {
            baseSnap.opponentSetup.copy(
                rivalName = "Raja Gelap (${listOf("Koh Anton", "Bos Rival", "Hendra Turbo").random()})",
                stats = baseSnap.playerStats.copy(
                    topSpeedKmh = baseSnap.playerStats.topSpeedKmh * 1.18f,
                    accelRating = baseSnap.playerStats.accelRating * 1.12f,
                ),
                skillMultiplier = 1.09f,
            )
        } else baseSnap.opponentSetup

        val banner = when (mode) {
            RaceMode.ESTAFET_3 -> "ESTAFET LEG ${v7.relay.currentLeg + 1}/3 • Selisih: ${"%.2f".format(v7.relay.carryGapSec)}d"
            RaceMode.ELIMINATION -> "ELIMINASI 12 MOTOR • Buncit gugur tiap hitungan!"
            RaceMode.TRACK_KING -> "RAJA TREK WAVE ${v7.trackKing.wave} • Hadiah terkumpul ${formatCoins(v7.trackKing.bankedCoins)}"
            RaceMode.RANDOM_BIKE -> "MOTOR ACAK: ${bike.shortName} (${v7.randomDraw.theme.label})"
            RaceMode.HEAVY_RAIN -> "HUJAN ${v7.rainForecast.label.uppercase()} • Waspada spin!"
            RaceMode.ENDURANCE_WHEELIE -> "ENDURANCE + WHEELIE • Masuk Zona & jaga seimbang!"
            RaceMode.SPEC_EQUAL -> "Motor sama semua, murni skill • ${bike.shortName}"
            RaceMode.BRACKET_16 -> "BRACKET 16 • Babak ${v7.bracket.currentRound + 1}/4"
            RaceMode.TOURNAMENT_SPEC -> "TURNAMEN MOTOR SAMA • ${bike.shortName}"
            RaceMode.TEAM_3V3 -> "3 VS 3 • Jumlah posisi terkecil menang!"
            RaceMode.SMUGGLED_CHAOS -> "MODE SELUNDUPAN • Tanpa batas, top speed ga ngotak!"
            else -> null
        }

        _raceSnapshot.value = baseSnap.copy(
            opponentSetup = tunedOpponent,
            extraRacers = extraList,
            eliminationCountdownSec = if (mode == RaceMode.ELIMINATION) 6.5f else 0f,
            eliminationIntervalSec = 6.5f,
            eliminationTotalAlive = if (mode == RaceMode.ELIMINATION) 12 else 0,
            eliminationDoubleNext = mode == RaceMode.ELIMINATION && Random.nextFloat() < 0.30f,
            rainIntensity = if (mode == RaceMode.HEAVY_RAIN) v7.rainForecast.intensity else 0f,
            isEnduranceWheelie = mode == RaceMode.ENDURANCE_WHEELIE,
            team3v3Active = mode == RaceMode.TEAM_3V3,
            relayLegIndex = v7.relay.currentLeg,
            relayGapBanner = if (mode == RaceMode.ESTAFET_3 && v7.relay.currentLeg > 0) "Carry gap: ${"%.2f".format(v7.relay.carryGapSec)} dtk" else null,
            isSmuggledChaos = mode == RaceMode.SMUGGLED_CHAOS,
            isSpecEqualLocked = isSpecLocked,
            specBikeLabel = if (isSpecLocked) bike.shortName else null,
            modeBannerText = banner,
        )
        _uiState.update { it.copy(screen = AppScreen.RACE, noticeMessage = null) }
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
