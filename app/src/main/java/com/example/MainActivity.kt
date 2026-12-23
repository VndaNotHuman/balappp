package com.example

import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.RacePhase
import com.example.ui.AppScreen
import com.example.ui.GameViewModel
import com.example.ui.screens.CareerScreen
import com.example.ui.screens.GarageScreen
import com.example.ui.screens.PhotoModeScreen
import com.example.ui.screens.RaceScreen
import com.example.ui.screens.TeamAndMissionsScreen
import com.example.ui.screens.TournamentScreen
import com.example.ui.screens.UsedMarketScreen
import com.example.ui.screens.WorkshopScreen
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    private val viewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        hideSystemBars()

        setContent {
            MyApplicationTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                val raceSnapshot by viewModel.raceSnapshot.collectAsStateWithLifecycle()

                when (uiState.screen) {
                    AppScreen.GARAGE -> GarageScreen(
                        uiState = uiState,
                        onBikePageChanged = viewModel::setBrowsingBikeIndex,
                        onSelectColor = viewModel::selectBikeColor,
                        onSelectDistance = viewModel::selectDistance,
                        onSelectWeather = viewModel::selectWeather,
                        onRedeemCode = viewModel::redeemSecretCode,
                        onBuyOrEquip = viewModel::buyOrEquipBrowsingBike,
                        onOpenWorkshop = viewModel::openWorkshop,
                        onOpenCareer = viewModel::openCareer,
                        onOpenTournament = viewModel::openTournament,
                        onOpenMarket = viewModel::openMarket,
                        onOpenTeam = viewModel::openTeam,
                        onOpenPhotoMode = viewModel::openPhotoMode,
                        onStartTeam2v2 = viewModel::startTeam2v2,
                        onStartRace = { mode -> viewModel.startNewRace(mode = mode) },
                        onToggleMute = viewModel::toggleMute,
                        onClearNotice = viewModel::clearNotice,
                    )

                    AppScreen.WORKSHOP -> WorkshopScreen(
                        uiState = uiState,
                        onBack = viewModel::goBackToGarage,
                        onUpgradeEngineSpec = viewModel::upgradeEngineSpec,
                        onUpgradePart = viewModel::upgradePart,
                        onUpdateTuning = viewModel::updateBikeTuning,
                        onResetTuning = viewModel::resetBikeTuning,
                        onUpdateCustom = viewModel::updateBikeCustomization,
                        onSelectTireCompound = viewModel::buyOrSelectTireCompound,
                        onSwapEngine = viewModel::swapEngine,
                        onRestoreStockEngine = viewModel::restoreStockEngine,
                        onSelectFuel = viewModel::selectFuel,
                        onBuyFuelPack = viewModel::buyFuelPack,
                        onRepairCondition = viewModel::repairBikeCondition,
                        onStartRace = { viewModel.startNewRace(forBikeId = uiState.browsingBike.id) },
                        onToggleMute = viewModel::toggleMute,
                        onClearNotice = viewModel::clearNotice,
                    )

                    AppScreen.CAREER -> CareerScreen(
                        uiState = uiState,
                        onBack = viewModel::goBackToGarage,
                        onStartStage = viewModel::startCareerStage,
                    )

                    AppScreen.TOURNAMENT -> TournamentScreen(
                        uiState = uiState,
                        onBack = viewModel::goBackToGarage,
                        onPlayMatch = viewModel::startTournamentMatch,
                        onNewTournament = viewModel::resetTournament,
                    )

                    AppScreen.MARKET -> UsedMarketScreen(
                        uiState = uiState,
                        onBack = viewModel::goBackToGarage,
                        onBuyListing = viewModel::buyUsedBike,
                        onSellBike = viewModel::sellOwnedBike,
                        onRefreshMarket = viewModel::refreshUsedMarket,
                        onClearNotice = viewModel::clearNotice,
                    )

                    AppScreen.TEAM -> TeamAndMissionsScreen(
                        uiState = uiState,
                        onBack = viewModel::goBackToGarage,
                        onSetTeamName = viewModel::setTeamName,
                        onSelectMechanic = viewModel::hireOrSelectMechanic,
                        onSelectJockey = viewModel::hireOrSelectJockey,
                        onSelectSponsor = viewModel::selectSponsor,
                        onClaimMission = viewModel::claimDailyMission,
                        onClearNotice = viewModel::clearNotice,
                    )

                    AppScreen.PHOTO -> PhotoModeScreen(
                        uiState = uiState,
                        onBack = viewModel::goBackToGarage,
                        onSetTeamName = viewModel::setTeamName,
                    )

                    AppScreen.RACE -> RaceScreen(
                        snapshot = raceSnapshot,
                        playerCoins = uiState.progress.coins,
                        muted = uiState.progress.muted,
                        weatherSelection = uiState.progress.weatherSelection,
                        bestTimeForDistance = uiState.progress.bestTimeFor(
                            raceSnapshot.playerBike.id,
                            raceSnapshot.distance,
                        ),
                        onScreenActiveChanged = viewModel::onRaceScreenActive,
                        onStepFrame = viewModel::stepRaceFrame,
                        onSelectDistance = viewModel::selectDistance,
                        onSelectWeather = viewModel::selectWeather,
                        onSelectBet = viewModel::setRaceBet,
                        onBeginCountdown = viewModel::beginCountdown,
                        onGasHeldChanged = viewModel::setGasHeld,
                        onGeberHeldChanged = viewModel::setGeberHeld,
                        onClutchHeldChanged = viewModel::setClutchHeld,
                        onShiftGear = viewModel::shiftGear,
                        onActivateNitro = viewModel::activateNitro,
                        onTriggerPoliceChase = viewModel::triggerPoliceChaseIfPending,
                        onSwitchPoliceLane = viewModel::switchPoliceLane,
                        onStartReplay = viewModel::startReplay,
                        onSetReplaySpeed = viewModel::setReplaySpeed,
                        onToggleReplayPause = viewModel::toggleReplayPause,
                        onCloseReplay = viewModel::closeReplay,
                        onRaceAgain = viewModel::raceAgainFromCurrentSnapshot,
                        onBackToGarage = viewModel::goBackToGarage,
                        onToggleMute = viewModel::toggleMute,
                    )
                }
            }
        }
    }

    override fun onPause() {
        viewModel.onAppPaused()
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        viewModel.onAppResumed()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (viewModel.uiState.value.screen == AppScreen.RACE && event?.repeatCount == 0) {
            val phase = viewModel.raceSnapshot.value.phase
            val isCountdown = phase == RacePhase.COUNTDOWN_PRE ||
                phase == RacePhase.COUNTDOWN_RED ||
                phase == RacePhase.COUNTDOWN_YELLOW_1 ||
                phase == RacePhase.COUNTDOWN_YELLOW_2

            if (phase == RacePhase.POLICE_CHASE) {
                when (keyCode) {
                    KeyEvent.KEYCODE_W,
                    KeyEvent.KEYCODE_DPAD_UP -> {
                        viewModel.switchPoliceLane(0)
                        return true
                    }
                    KeyEvent.KEYCODE_S,
                    KeyEvent.KEYCODE_DPAD_DOWN -> {
                        viewModel.switchPoliceLane(1)
                        return true
                    }
                    KeyEvent.KEYCODE_SPACE,
                    KeyEvent.KEYCODE_DPAD_RIGHT -> {
                        viewModel.setGasHeld(true)
                        return true
                    }
                }
            }

            when (keyCode) {
                KeyEvent.KEYCODE_G,
                KeyEvent.KEYCODE_F -> {
                    viewModel.setGeberHeld(true)
                    return true
                }
                KeyEvent.KEYCODE_C -> {
                    viewModel.setClutchHeld(true)
                    return true
                }
                KeyEvent.KEYCODE_SPACE,
                KeyEvent.KEYCODE_W,
                KeyEvent.KEYCODE_DPAD_UP,
                KeyEvent.KEYCODE_DPAD_RIGHT -> {
                    viewModel.setGasHeld(true)
                    return true
                }
                KeyEvent.KEYCODE_SHIFT_LEFT,
                KeyEvent.KEYCODE_SHIFT_RIGHT,
                KeyEvent.KEYCODE_E,
                KeyEvent.KEYCODE_K,
                KeyEvent.KEYCODE_ENTER -> {
                    if (isCountdown) {
                        viewModel.setGeberHeld(true)
                    } else {
                        viewModel.shiftGear()
                    }
                    return true
                }
                KeyEvent.KEYCODE_N,
                KeyEvent.KEYCODE_Q,
                KeyEvent.KEYCODE_L -> {
                    viewModel.activateNitro()
                    return true
                }
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        if (viewModel.uiState.value.screen == AppScreen.RACE) {
            val phase = viewModel.raceSnapshot.value.phase
            when (keyCode) {
                KeyEvent.KEYCODE_G,
                KeyEvent.KEYCODE_F,
                KeyEvent.KEYCODE_SHIFT_LEFT,
                KeyEvent.KEYCODE_SHIFT_RIGHT -> {
                    viewModel.setGeberHeld(false)
                    return true
                }
                KeyEvent.KEYCODE_C -> {
                    viewModel.setClutchHeld(false)
                    return true
                }
                KeyEvent.KEYCODE_SPACE,
                KeyEvent.KEYCODE_DPAD_RIGHT -> {
                    viewModel.setGasHeld(false)
                    return true
                }
                KeyEvent.KEYCODE_W,
                KeyEvent.KEYCODE_DPAD_UP -> {
                    if (phase != RacePhase.POLICE_CHASE) {
                        viewModel.setGasHeld(false)
                    }
                    return true
                }
            }
        }
        return super.onKeyUp(keyCode, event)
    }

    private fun hideSystemBars() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }
}
