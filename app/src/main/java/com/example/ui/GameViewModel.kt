package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.data.BikeCatalog
import com.example.data.BikeColorOption
import com.example.data.BikeDefinition
import com.example.data.BikeUpgradeState
import com.example.data.EngineSpec
import com.example.data.GameStorage
import com.example.data.RaceDistance
import com.example.data.SavedProgress
import com.example.data.UpgradePart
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

    private val raceEngine = RaceEngine(soundEngine) { result, racedBike ->
        handleRaceCompleted(result, racedBike)
    }

    private val _raceSnapshot = MutableStateFlow(
        raceEngine.newRaceSnapshot(
            playerBike = BikeCatalog.byId(initialProgress.selectedBikeId),
            playerColor = _uiState.value.colorOf(BikeCatalog.byId(initialProgress.selectedBikeId)),
            playerUpgrades = _uiState.value.upgradesOf(initialProgress.selectedBikeId),
            distance = initialProgress.selectedDistance,
            bestTimeForBikeAndDist = initialProgress.bestTimeFor(
                initialProgress.selectedBikeId,
                initialProgress.selectedDistance,
            ),
        )
    )
    val raceSnapshot: StateFlow<RaceSnapshot> = _raceSnapshot.asStateFlow()

    fun setBrowsingBikeIndex(index: Int) {
        val clamped = index.coerceIn(0, BikeCatalog.allBikes.lastIndex)
        _uiState.update { it.copy(browsingBikeIndex = clamped, noticeMessage = null) }
    }

    fun clearNotice() {
        _uiState.update { it.copy(noticeMessage = null) }
    }

    /**
     * Secret coin redeem handler. Never exposes or hints at the code on failure.
     */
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

    fun selectDistance(distance: RaceDistance) {
        _uiState.update { state ->
            val updated = state.progress.copy(selectedDistanceKey = distance.key)
            storage.save(updated)
            state.copy(progress = updated)
        }
        if (_uiState.value.screen == AppScreen.RACE) {
            val bike = _raceSnapshot.value.playerBike
            val state = _uiState.value
            val prevBet = _raceSnapshot.value.betCoins.coerceAtMost(state.progress.coins)
            _raceSnapshot.value = raceEngine.newRaceSnapshot(
                playerBike = bike,
                playerColor = state.colorOf(bike),
                playerUpgrades = state.upgradesOf(bike.id),
                distance = distance,
                bestTimeForBikeAndDist = state.progress.bestTimeFor(bike.id, distance),
                betCoins = prevBet,
            )
        }
    }

    fun setRaceBet(amount: Int) {
        val maxCoins = _uiState.value.progress.coins
        val clamped = amount.coerceIn(0, maxCoins)
        _raceSnapshot.update { it.copy(betCoins = clamped) }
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

    fun buyOrEquipBrowsingBike() {
        val state = _uiState.value
        val bike = state.browsingBike
        if (state.isOwned(bike.id)) {
            soundEngine.playCoin()
            val updated = state.progress.copy(selectedBikeId = bike.id)
            storage.save(updated)
            _uiState.update {
                it.copy(progress = updated, noticeMessage = "${bike.shortName} siap dipake!")
            }
        } else {
            if (state.progress.coins < bike.price) {
                soundEngine.playFalseStart()
                _uiState.update {
                    it.copy(noticeMessage = "Koin kurang! Butuh ${formatCoins(bike.price)} Koin.")
                }
                return
            }
            soundEngine.playUpgrade()
            val updated = state.progress.copy(
                coins = state.progress.coins - bike.price,
                ownedBikeIds = state.progress.ownedBikeIds + bike.id,
                selectedBikeId = bike.id,
            )
            storage.save(updated)
            _uiState.update {
                it.copy(progress = updated, noticeMessage = "Mantap! ${bike.shortName} resmi jadi milikmu!")
            }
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
            it.copy(
                screen = AppScreen.WORKSHOP,
                browsingBikeIndex = bikeIndex,
                progress = updated,
                noticeMessage = null,
            )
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
            _uiState.update {
                it.copy(noticeMessage = "Koin kurang buat naik ke ${nextSpec.displayName}!")
            }
            return
        }
        soundEngine.playUpgrade()
        val bike = BikeCatalog.byId(bikeId)
        val updatedUp = currentUp.withEngineTier(nextTier)
        val newCc = updatedUp.effectiveCc(bike)
        val updatedProgress = state.progress.copy(
            coins = state.progress.coins - nextSpec.upgradeCost,
            upgradesByBike = state.progress.upgradesByBike + (bikeId to updatedUp),
        )
        storage.save(updatedProgress)
        _uiState.update {
            it.copy(
                progress = updatedProgress,
                noticeMessage = "${updatedUp.displaySpecLabel(bike)} (${newCc}cc)!",
            )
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
            _uiState.update {
                it.copy(noticeMessage = "Koin kurang buat upgrade ${part.titleFor(bike)}!")
            }
            return
        }
        soundEngine.playUpgrade()
        val updatedUp = currentUp.withPartLevel(part, currentLvl + 1)
        val updatedProgress = state.progress.copy(
            coins = state.progress.coins - cost,
            upgradesByBike = state.progress.upgradesByBike + (bikeId to updatedUp),
        )
        storage.save(updatedProgress)
        val extraMsg = if (part == UpgradePart.KARBU_ECU) {
            " • Limit ${formatCoins(updatedUp.rpmLimit())} RPM"
        } else ""
        _uiState.update {
            it.copy(
                progress = updatedProgress,
                noticeMessage = "${part.titleFor(bike)} naik ke Lv.${currentLvl + 1}$extraMsg!",
            )
        }
    }

    fun startNewRace(forBikeId: String? = null) {
        val state = _uiState.value
        val targetId = forBikeId ?: state.browsingBike.id.takeIf { state.isOwned(it) } ?: state.progress.selectedBikeId
        val bike = BikeCatalog.byId(targetId)
        val color = state.colorOf(bike)
        val upgrades = state.upgradesOf(bike.id)
        val distance = state.selectedDistance
        val bestTime = state.progress.bestTimeFor(bike.id, distance)

        val updatedProgress = if (state.progress.selectedBikeId != bike.id) {
            state.progress.copy(selectedBikeId = bike.id).also { storage.save(it) }
        } else state.progress

        _raceSnapshot.value = raceEngine.newRaceSnapshot(bike, color, upgrades, distance, bestTime, betCoins = 0)
        _uiState.update {
            it.copy(
                screen = AppScreen.RACE,
                progress = updatedProgress,
                noticeMessage = null,
            )
        }
    }

    fun goBackToGarage() {
        soundEngine.stopEngineLoop()
        _uiState.update { it.copy(screen = AppScreen.GARAGE, noticeMessage = null) }
    }

    fun onRaceScreenActive(active: Boolean) {
        if (active) {
            soundEngine.startEngineLoop()
        } else {
            soundEngine.stopEngineLoop()
        }
    }

    fun onAppPaused() {
        soundEngine.stopEngineLoop()
    }

    fun onAppResumed() {
        if (_uiState.value.screen == AppScreen.RACE) {
            soundEngine.startEngineLoop()
        }
    }

    fun beginCountdown() {
        val state = _uiState.value
        val stake = _raceSnapshot.value.betCoins.coerceIn(0, state.progress.coins)
        // Deduct bet stake cleanly when race begins; win returns prize + stake*2!
        if (stake > 0) {
            val deducted = state.progress.copy(coins = (state.progress.coins - stake).coerceAtLeast(0))
            storage.save(deducted)
            _uiState.update { it.copy(progress = deducted) }
        }
        soundEngine.startEngineLoop()
        _raceSnapshot.update { raceEngine.startCountdown(it, stake) }
    }

    fun setGasHeld(held: Boolean) {
        _raceSnapshot.update { raceEngine.setGasHeld(held, it) }
    }

    fun setGeberHeld(held: Boolean) {
        _raceSnapshot.update { raceEngine.setGeberHeld(held, it) }
    }

    fun setClutchHeld(held: Boolean) {
        _raceSnapshot.update { raceEngine.setClutchHeld(held, it) }
    }

    fun shiftGear() {
        _raceSnapshot.update { raceEngine.shiftGear(it) }
    }

    fun activateNitro() {
        _raceSnapshot.update { raceEngine.activateNitro(it) }
    }

    fun stepRaceFrame(dt: Float) {
        _raceSnapshot.update { raceEngine.tick(it, dt) }
    }

    private fun handleRaceCompleted(result: RaceResult, racedBike: BikeDefinition) {
        _uiState.update { state ->
            var updated = state.progress.copy(
                coins = (state.progress.coins + result.coinsCreditedAtFinish).coerceAtLeast(0),
                wins = state.progress.wins + if (result.won) 1 else 0,
                losses = state.progress.losses + if (!result.won) 1 else 0,
            )
            if (!result.falseStart) {
                updated = updated.withBestTime(racedBike.id, result.distance, result.playerTimeSec)
            }
            storage.save(updated)
            state.copy(progress = updated)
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
