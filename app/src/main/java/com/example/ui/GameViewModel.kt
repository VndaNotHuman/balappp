package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.data.BikeCatalog
import com.example.data.BikeColorOption
import com.example.data.BikeCustomization
import com.example.data.BikeDefinition
import com.example.data.BikeTuning
import com.example.data.BikeUpgradeState
import com.example.data.CareerCatalog
import com.example.data.CareerStage
import com.example.data.EngineSpec
import com.example.data.GameStorage
import com.example.data.GhostFrame
import com.example.data.RaceDistance
import com.example.data.RaceMode
import com.example.data.SavedProgress
import com.example.data.TireCompound
import com.example.data.TournamentHelper
import com.example.data.UpgradePart
import com.example.data.WeatherSelection
import com.example.game.RaceEngine
import com.example.game.RaceResult
import com.example.game.RaceSnapshot
import com.example.game.SoundEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class AppScreen {
    GARAGE,
    WORKSHOP,
    CAREER,
    TOURNAMENT,
    RACE,
}

data class MainUiState(
    val screen: AppScreen = AppScreen.GARAGE,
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
}

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val storage = GameStorage(application.applicationContext)
    val soundEngine = SoundEngine()

    private val initialProgress = storage.load().also {
        soundEngine.isMuted = it.muted
    }
    private val initialIndex = BikeCatalog.allBikes
        .indexOfFirst { it.id == initialProgress.selectedBikeId }
        .coerceAtLeast(0)

    private val _uiState = MutableStateFlow(
        MainUiState(
            screen = AppScreen.GARAGE,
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
        betCoins: Int = 0,
    ): RaceSnapshot {
        val state = _uiState.value
        val bike = BikeCatalog.byId(bikeId)
        val weather = careerStage?.weather ?: state.progress.weatherSelection.resolve()
        return raceEngine.newRaceSnapshot(
            mode = mode,
            playerBike = bike,
            playerColor = state.colorOf(bike),
            playerUpgrades = state.upgradesOf(bike.id),
            playerTuning = state.tuningOf(bike.id),
            playerCustom = state.customOf(bike.id),
            playerTire = state.progress.equippedTireOf(bike.id),
            distance = distance,
            weather = weather,
            bestTimeForBikeAndDist = state.progress.bestTimeFor(bike.id, distance),
            ghostRecording = state.progress.ghostFor(bike.id, distance),
            careerStage = careerStage,
            tournamentRoundIndex = tournamentRoundIndex,
            tournamentRivalId = tournamentRivalId,
            betCoins = betCoins,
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

    fun setRaceBet(amount: Int) {
        val maxCoins = _uiState.value.progress.coins
        _raceSnapshot.update { it.copy(betCoins = amount.coerceIn(0, maxCoins)) }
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

    fun upgradeEngineSpec(bikeId: String) {
        val state = _uiState.value
        if (!state.isOwned(bikeId)) return
        val currentUp = state.upgradesOf(bikeId)
        val nextTier = currentUp.engineSpecTier + 1
        if (nextTier > 5) return
        val nextSpec = EngineSpec.fromTier(nextTier)
        if (state.progress.coins < nextSpec.upgradeCost) {
            soundEngine.playFalseStart()
            _uiState.update { it.copy(noticeMessage = "Koin kurang buat naik ke ${nextSpec.displayName}!") }
            return
        }
        soundEngine.playUpgrade()
        val bike = BikeCatalog.byId(bikeId)
        val updatedUp = currentUp.withEngineTier(nextTier)
        val updatedProgress = state.progress.copy(
            coins = state.progress.coins - nextSpec.upgradeCost,
            upgradesByBike = state.progress.upgradesByBike + (bikeId to updatedUp),
        )
        storage.save(updatedProgress)
        _uiState.update {
            it.copy(progress = updatedProgress, noticeMessage = "${updatedUp.displaySpecLabel(bike)} (${updatedUp.effectiveCc(bike)}cc)!")
        }
    }

    fun upgradePart(bikeId: String, part: UpgradePart) {
        val state = _uiState.value
        if (!state.isOwned(bikeId)) return
        val bike = BikeCatalog.byId(bikeId)
        val currentUp = state.upgradesOf(bikeId)
        val currentLvl = currentUp.levelOf(part)
        if (currentLvl >= 5) return
        val cost = part.costForNextLevel(currentLvl)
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
        val distance = state.selectedDistance

        if (mode == RaceMode.GHOST && state.progress.ghostFor(targetId, distance) == null) {
            soundEngine.playFalseStart()
            _uiState.update {
                it.copy(noticeMessage = "Belum ada rekor ghost di ${distance.label} untuk motor ini!")
            }
            return
        }

        val updatedProgress = if (state.progress.selectedBikeId != targetId) {
            state.progress.copy(selectedBikeId = targetId).also { storage.save(it) }
        } else state.progress

        _uiState.update { it.copy(progress = updatedProgress, screen = AppScreen.RACE, noticeMessage = null) }
        _raceSnapshot.value = buildSnapshot(mode = mode, bikeId = targetId, distance = distance)
    }

    fun startCareerStage(stage: CareerStage) {
        val state = _uiState.value
        val bikeId = state.browsingBike.id.takeIf { state.isOwned(it) } ?: state.progress.selectedBikeId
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
            RaceMode.CAREER -> snap.careerStage?.let { startCareerStage(it) } ?: goBackToGarage()
            RaceMode.TOURNAMENT -> openTournament()
            else -> startNewRace(snap.mode, snap.playerBike.id)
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
            var unlockedCh = state.progress.careerUnlockedChapter
            var cleared = state.progress.careerClearedStageIds
            var tourWins = state.progress.tournamentWins
            var tourState = state.progress.activeTournament
            var notice: String? = null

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

            // Tournament knockout progression & champion reward bike
            if (result.tournamentRoundIndex != null && tourState != null) {
                if (result.won) {
                    if (tourState.roundIndex >= 3) {
                        tourWins += 1
                        coins += TournamentHelper.CHAMPION_COIN_BONUS
                        val gotRare = TournamentHelper.RARE_REWARD_BIKE_ID !in owned
                        owned = owned + TournamentHelper.RARE_REWARD_BIKE_ID
                        tourState = tourState.copy(wonChampionships = tourWins, isChampion = true)
                        notice = if (gotRare) {
                            "JUARA! +25.000 Koin & NSR 150 SP LANGKA GRATIS!"
                        } else {
                            "JUARA TURNAMEN! +25.000 Koin Bonus!"
                        }
                    } else {
                        tourState = tourState.copy(roundIndex = tourState.roundIndex + 1)
                    }
                } else {
                    tourState = tourState.copy(isEliminated = true)
                }
            }

            var updated = state.progress.copy(
                coins = coins,
                ownedBikeIds = owned,
                careerUnlockedChapter = unlockedCh,
                careerClearedStageIds = cleared,
                tournamentWins = tourWins,
                activeTournament = tourState,
                wins = state.progress.wins + if (result.won) 1 else 0,
                losses = state.progress.losses + if (!result.won) 1 else 0,
            )
            if (!result.falseStart && !result.engineBlown && !result.opponentFalseStarted && frames.size >= 3) {
                updated = updated.withBestTimeAndGhost(racedBike.id, result.distance, result.playerTimeSec, frames)
            }
            storage.save(updated)
            state.copy(progress = updated, noticeMessage = notice)
        }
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
