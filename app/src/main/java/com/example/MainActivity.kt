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
import com.example.ui.AppScreen
import com.example.ui.GameViewModel
import com.example.ui.screens.GarageScreen
import com.example.ui.screens.RaceScreen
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
                        onBuyOrEquip = viewModel::buyOrEquipBrowsingBike,
                        onOpenWorkshop = viewModel::openWorkshop,
                        onStartRace = { viewModel.startNewRace() },
                        onToggleMute = viewModel::toggleMute,
                        onClearNotice = viewModel::clearNotice,
                    )

                    AppScreen.WORKSHOP -> WorkshopScreen(
                        uiState = uiState,
                        onBack = viewModel::goBackToGarage,
                        onUpgradeEngineSpec = viewModel::upgradeEngineSpec,
                        onUpgradePart = viewModel::upgradePart,
                        onStartRace = { viewModel.startNewRace(uiState.browsingBike.id) },
                        onToggleMute = viewModel::toggleMute,
                        onClearNotice = viewModel::clearNotice,
                    )

                    AppScreen.RACE -> RaceScreen(
                        snapshot = raceSnapshot,
                        muted = uiState.progress.muted,
                        onStepFrame = viewModel::stepRaceFrame,
                        onBeginCountdown = viewModel::beginCountdown,
                        onGasHeldChanged = viewModel::setGasHeld,
                        onShiftGear = viewModel::shiftGear,
                        onActivateNitro = viewModel::activateNitro,
                        onRaceAgain = { viewModel.startNewRace(raceSnapshot.playerBike.id) },
                        onBackToGarage = viewModel::goBackToGarage,
                        onToggleMute = viewModel::toggleMute,
                    )
                }
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (viewModel.uiState.value.screen == AppScreen.RACE && event?.repeatCount == 0) {
            when (keyCode) {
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
                    viewModel.shiftGear()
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
            when (keyCode) {
                KeyEvent.KEYCODE_SPACE,
                KeyEvent.KEYCODE_W,
                KeyEvent.KEYCODE_DPAD_UP,
                KeyEvent.KEYCODE_DPAD_RIGHT -> {
                    viewModel.setGasHeld(false)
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
