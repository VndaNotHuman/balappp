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
import com.example.data.CityPoiType
import com.example.game.RacePhase
import com.example.ui.AppScreen
import com.example.ui.GameViewModel
import com.example.ui.screens.BasecampScreen
import com.example.ui.screens.BlackMarketScreen
import com.example.ui.screens.CareerScreen
import com.example.ui.screens.CityRoamScreen
import com.example.ui.screens.DealerScreen
import com.example.ui.screens.EcuMapScreen
import com.example.ui.screens.FrameModScreen
import com.example.ui.screens.GarageScreen
import com.example.ui.screens.LeagueSeasonScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.MechanicDuelSetupScreen
import com.example.ui.screens.NightMarketScreen
import com.example.ui.screens.OwnedWorkshopScreen
import com.example.ui.screens.PartsMarketScreen
import com.example.ui.screens.PhotoModeScreen
import com.example.ui.screens.PlayHubScreen
import com.example.ui.screens.RaceScreen
import com.example.ui.screens.RarePartTipsScreen
import com.example.ui.screens.RestorationScreen
import com.example.ui.screens.SponsorContractScreen
import com.example.ui.screens.StoryModeScreen
import com.example.ui.screens.TeamAndMissionsScreen
import com.example.ui.screens.TournamentScreen
import com.example.ui.screens.TouringHubScreen
import com.example.ui.screens.UsedMarketScreen
import com.example.ui.screens.V7ModeHubScreen
import com.example.ui.screens.WeekendEventScreen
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
                    AppScreen.MAIN_MENU -> MainMenuScreen(
                        state = uiState,
                        onPlay = viewModel::openPlayHub,
                        onGarage = viewModel::openGarage,
                        onWorkshop = { viewModel.openWorkshop(uiState.browsingBikeIndex) },
                        onDealer = viewModel::openDealer,
                        onToggleMute = viewModel::toggleMute,
                        onOpenTeam = viewModel::openTeam,
                        onDismissNotice = viewModel::clearNotice,
                    )

                    AppScreen.PLAY -> PlayHubScreen(
                        state = uiState,
                        onBack = viewModel::openMainMenu,
                        onToggleMute = viewModel::toggleMute,
                        onSelectDistance = viewModel::selectDistance,
                        onSelectVenue = viewModel::selectTrackVenue,
                        onStartMode = { mode -> viewModel.startNewRace(mode = mode) },
                        onStartStoryRival = viewModel::startStoryRival,
                        onStartTeam2v2 = viewModel::startTeam2v2,
                        onOpenCareer = viewModel::openCareer,
                        onOpenTournament = viewModel::openTournament,
                        onOpenTeam = viewModel::openTeam,
                        onSetJockeyMode = viewModel::setJockeyControlMode,
                        onSelectRentalJockey = viewModel::selectRentalJockey,
                        onRecruitPermJockey = viewModel::recruitPermanentJockey,
                        onFirePermJockey = viewModel::firePermanentJockey,
                        onOpenCityRoam = viewModel::openCityRoam,
                        onOpenLeague = viewModel::openLeague,
                        onOpenStory = viewModel::openStory,
                        onOpenWeekendEvent = viewModel::openWeekendEvent,
                        onOpenTouring = viewModel::openTouring,
                        onOpenV7Mode = viewModel::openV7ModeHub,
                        onAcceptSelfOffer = viewModel::acceptSecondJockeySelfOffer,
                        onDismissSelfOffer = viewModel::dismissSecondJockeySelfOffer,
                        onDismissNotice = viewModel::clearNotice,
                    )

                    AppScreen.V7_MODE_HUB -> V7ModeHubScreen(
                        state = uiState,
                        onBack = viewModel::openPlayHub,
                        onOpenBlackMarket = viewModel::openBlackMarket,
                        onStartRace = viewModel::startV7ModeRace,
                        onSetRainForecast = viewModel::setRainForecast,
                        onRerollRandomBike = viewModel::rerollRandomBike,
                        onFixRandomBike = viewModel::fixRandomBikeOneThing,
                        onSetSpecClass = viewModel::setSpecBikeClass,
                        onUpdateRelayLeg = viewModel::updateRelayLeg,
                        onToggleRelayBigClass = viewModel::toggleRelayBigClass,
                        onUpdateTeam3v3Slot = viewModel::updateTeam3v3Slot,
                        onSetTrackKingSelection = viewModel::setTrackKingSelection,
                        onCashOutTrackKing = viewModel::cashOutTrackKing,
                        onStartNewBracket = viewModel::startNewBracket16,
                        onStartNewSpecTourney = viewModel::startNewSpecTourney,
                        onResolveSmuggledRaid = viewModel::resolveSmuggledRaid,
                        onDismissNotice = viewModel::clearNotice,
                    )

                    AppScreen.DEALER -> DealerScreen(
                        state = uiState,
                        onBack = viewModel::openMainMenu,
                        onToggleMute = viewModel::toggleMute,
                        onBuyNewBike = { idx ->
                            viewModel.setBrowsingBikeIndex(idx)
                            viewModel.buyOrEquipBrowsingBike()
                        },
                        onBuyUsedBike = viewModel::buyUsedBike,
                        onSellBike = viewModel::sellOwnedBike,
                        onRefreshUsed = viewModel::refreshUsedMarket,
                        onBuyLicense = viewModel::buyLicense,
                        onTestRide = viewModel::startTestRide,
                        onDismissNotice = viewModel::clearNotice,
                    )

                    AppScreen.GARAGE -> GarageScreen(
                        uiState = uiState,
                        onBack = viewModel::openMainMenu,
                        onBikePageChanged = viewModel::setBrowsingBikeIndex,
                        onSelectColor = viewModel::selectBikeColor,
                        onSelectDistance = viewModel::selectDistance,
                        onSelectWeather = viewModel::selectWeather,
                        onRedeemCode = viewModel::redeemSecretCode,
                        onBuyOrEquip = viewModel::buyOrEquipBrowsingBike,
                        onOpenWorkshop = viewModel::openWorkshop,
                        onOpenDealer = viewModel::openDealer,
                        onOpenPhotoMode = viewModel::openPhotoMode,
                        onOpenBasecamp = viewModel::openBasecamp,
                        onBuyLicense = viewModel::buyLicense,
                        onToggleMute = viewModel::toggleMute,
                        onClearNotice = viewModel::clearNotice,
                    )

                    AppScreen.WORKSHOP -> WorkshopScreen(
                        uiState = uiState,
                        onBack = viewModel::openMainMenu,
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
                        onApplyCustomPaint = viewModel::applyCustomPaint,
                        onApplyCustomRimColor = viewModel::applyCustomRimColor,
                        onApplyRimStyle = viewModel::applyRimStyle,
                        onApplyTireWidthStyle = viewModel::applyTireWidthStyle,
                        onSelectExhaustBrand = viewModel::selectOrBuyExhaustBrand,
                        onOilService = viewModel::performOilAndService,
                        onToggleRarePart = viewModel::toggleEquipRarePart,
                        onTrainPermJockey = viewModel::trainPermanentJockey,
                        onFirePermJockey = viewModel::firePermanentJockey,
                        onOpenOwnedWorkshop = viewModel::openOwnedWorkshop,
                        onOpenFrameMod = viewModel::openFrameMod,
                        onOpenEcuMap = viewModel::openEcuMap,
                        onOpenPartsMarket = viewModel::openPartsMarket,
                        onOpenRestoration = viewModel::openRestoration,
                        onOpenSponsorContracts = viewModel::openSponsorContracts,
                        onUpgradeBigBikePart = viewModel::upgradeBigBikePart,
                        onToggleBlackMarketItem = viewModel::toggleEquipBlackMarketItem,
                        onOpenBlackMarket = viewModel::openBlackMarket,
                        onStartRace = { viewModel.startNewRace(forBikeId = uiState.browsingBike.id) },
                        onToggleMute = viewModel::toggleMute,
                        onClearNotice = viewModel::clearNotice,
                    )

                    AppScreen.CAREER -> CareerScreen(
                        uiState = uiState,
                        onBack = viewModel::openPlayHub,
                        onStartStage = viewModel::startCareerStage,
                    )

                    AppScreen.TOURNAMENT -> TournamentScreen(
                        uiState = uiState,
                        onBack = viewModel::openPlayHub,
                        onPlayMatch = viewModel::startTournamentMatch,
                        onNewTournament = viewModel::resetTournament,
                    )

                    AppScreen.MARKET -> UsedMarketScreen(
                        uiState = uiState,
                        onBack = viewModel::openMainMenu,
                        onBuyListing = viewModel::buyUsedBike,
                        onSellBike = viewModel::sellOwnedBike,
                        onRefreshMarket = viewModel::refreshUsedMarket,
                        onClearNotice = viewModel::clearNotice,
                    )

                    AppScreen.TEAM -> TeamAndMissionsScreen(
                        uiState = uiState,
                        onBack = viewModel::openPlayHub,
                        onSetTeamName = viewModel::setTeamName,
                        onSelectMechanic = viewModel::hireOrSelectMechanic,
                        onSelectJockey = viewModel::hireOrSelectJockey,
                        onSelectSponsor = viewModel::selectSponsor,
                        onClaimMission = viewModel::claimDailyMission,
                        onHireFullMember = viewModel::hireFullTeamMember,
                        onFireFullMember = viewModel::fireFullTeamMember,
                        onAssignBikeToJockey = viewModel::assignBikeToJockey,
                        onGiftJockeyCoins = { viewModel.giftJockeyCoins(300) },
                        onRespondJockeyRequest = viewModel::respondJockeyRequest,
                        onSetJockeyRideMode = viewModel::setJockeyRideMode,
                        onSuggestJockeyTune = viewModel::suggestJockeyTune,
                        onOpenJockeyBusiness = viewModel::openJockeyBusiness,
                        onInvestJockeyBusiness = { viewModel.investInJockeyBusiness(500) },
                        onToggleRookieAtBiz = viewModel::toggleRookieAtJockeyBusiness,
                        onStartJockeyDuel = viewModel::startJockeyDuelRace,
                        onRecruitSecondJockey = viewModel::recruitSecondJockey,
                        onRenewSecondJockey = viewModel::renewSecondJockey,
                        onReleaseSecondJockey = viewModel::releaseSecondJockey,
                        onRespondTransferOffer = viewModel::respondTransferOffer,
                        onClearNotice = viewModel::clearNotice,
                    )

                    AppScreen.PHOTO -> PhotoModeScreen(
                        uiState = uiState,
                        onBack = viewModel::goBackToGarage,
                        onSetTeamName = viewModel::setTeamName,
                    )

                    AppScreen.CITY_ROAM -> CityRoamScreen(
                        state = uiState,
                        onBack = viewModel::openPlayHub,
                        onOpenPoi = { poi ->
                            when (poi) {
                                CityPoiType.BENGKEL -> viewModel.openWorkshop(uiState.browsingBikeIndex)
                                CityPoiType.DEALER -> viewModel.openDealer()
                                CityPoiType.BASECAMP -> viewModel.openBasecamp()
                                CityPoiType.START_STRIP -> viewModel.openPlayHub()
                                CityPoiType.MINIMARKET -> viewModel.performOilAndService(uiState.selectedBike.id)
                                CityPoiType.PASAR_GELAP -> viewModel.openBlackMarket()
                            }
                        },
                        onChallengeNpc = viewModel::startCityNpcDuel,
                        onToggleJockeyRide = viewModel::setJockeyRideMode,
                        onQuickBuyOil = { viewModel.performOilAndService(uiState.selectedBike.id) },
                        onOpenNightMarket = viewModel::openNightMarket,
                        onOpenRareTips = viewModel::openRareTips,
                        onOpenBlackMarket = viewModel::openBlackMarket,
                        onChallengeSpecialNpc = viewModel::challengeSpecialNpc,
                    )

                    AppScreen.BLACK_MARKET -> BlackMarketScreen(
                        state = uiState,
                        onBack = viewModel::openCityRoam,
                        onBuyItem = viewModel::buyBlackMarketItem,
                        onSellItem = viewModel::sellBlackMarketItem,
                        onBuySmuggledBike = viewModel::buySmuggledBike,
                        onResolveRaid = viewModel::resolveBlackMarketRaid,
                        onRedeemImpound = viewModel::redeemImpoundedBike,
                        onDismissNotice = viewModel::clearNotice,
                    )

                    AppScreen.OWNED_WORKSHOP -> OwnedWorkshopScreen(
                        state = uiState,
                        onBack = { viewModel.openWorkshop(uiState.browsingBikeIndex) },
                        onWorkJob = viewModel::workOnWorkshopJob,
                        onRestock = viewModel::restockWorkshopParts,
                        onUpgradeWorkshop = viewModel::upgradeOwnedWorkshop,
                        onHireStaff = viewModel::hireWorkshopStaff,
                        onToggleJockeyHelp = viewModel::toggleJockeyHelpWorkshop,
                        onAcceptBadOffer = viewModel::buyRivalBadPartOffer,
                        onRejectBadOffer = viewModel::rejectRivalBadPartOffer,
                        onStartRivalDuel = viewModel::startRivalWorkshopDuel,
                        onChangeOilCheap = { viewModel.changeOilAtWorkshop(uiState.selectedBike.id, false) },
                        onChangeOilRival = { viewModel.changeOilAtWorkshop(uiState.selectedBike.id, true) },
                        onOpenMechanicDuel = viewModel::openMechanicDuelSetup,
                        onOpenRareTips = viewModel::openRareTips,
                        onOpenNightMarket = viewModel::openNightMarket,
                        onSubmitCustomOrder = viewModel::submitCustomOrder,
                        onRejectCustomOrder = viewModel::rejectCustomOrder,
                        onToggleCustomOrderHelper = viewModel::toggleHelperOnCustomOrder,
                    )

                    AppScreen.LEAGUE -> LeagueSeasonScreen(
                        state = uiState,
                        onBack = viewModel::openPlayHub,
                        onStartRound = viewModel::startLeagueRoundRace,
                    )

                    AppScreen.STORY -> StoryModeScreen(
                        state = uiState,
                        onBack = viewModel::openPlayHub,
                        onChooseBranch = viewModel::chooseStoryBranch,
                        onStartChapter = viewModel::startStoryChapterRace,
                    )

                    AppScreen.WEEKEND_EVENT -> WeekendEventScreen(
                        state = uiState,
                        onBack = viewModel::openPlayHub,
                        onStartEvent = viewModel::startWeekendEventRace,
                        onSkipToSaturday = viewModel::advanceToWeekendDay,
                    )

                    AppScreen.BASECAMP -> BasecampScreen(
                        state = uiState,
                        onBack = viewModel::openGarage,
                        onUpgrade = viewModel::upgradeBasecamp,
                        onCustomize = viewModel::customizeBasecamp,
                        onOpenCityRoam = viewModel::openCityRoam,
                        onOpenTeam = viewModel::openTeam,
                        onTrainRookie = viewModel::advanceRookieTraining,
                        onToggleLoanRookie = viewModel::toggleLoanBikeToRookie,
                        onStartRookieDebut = viewModel::startRookieDebutRace,
                        onStartJockeySpar = { viewModel.startJockeySpar(true) },
                    )

                    AppScreen.TOURING -> TouringHubScreen(
                        state = uiState,
                        onBack = viewModel::openPlayHub,
                        onTravelCity = viewModel::travelToCity,
                        onReturnHome = viewModel::returnToHomeCity,
                        onRefuel = viewModel::refuelTouring,
                        onChallengeKing = viewModel::challengeCurrentCityKing,
                        onToggleJockeyRide = viewModel::setJockeyRideMode,
                    )

                    AppScreen.PARTS_MARKET -> PartsMarketScreen(
                        state = uiState,
                        onBack = { viewModel.openWorkshop(uiState.browsingBikeIndex) },
                        onBuy = viewModel::buyMarketPart,
                        onSell = viewModel::sellMarketPart,
                        onHaggle = viewModel::haggleRareOffer,
                    )

                    AppScreen.SPONSOR -> SponsorContractScreen(
                        state = uiState,
                        onBack = { viewModel.openWorkshop(uiState.browsingBikeIndex) },
                        onAccept = viewModel::acceptSponsorContract,
                        onDrop = viewModel::dropSponsorContract,
                    )

                    AppScreen.FRAME_MOD -> FrameModScreen(
                        state = uiState,
                        onBack = { viewModel.openWorkshop(uiState.browsingBikeIndex) },
                        onApply = viewModel::saveFrameMod,
                        onReset = viewModel::resetFrameMod,
                        onRepairCrack = viewModel::repairCrackedFrame,
                    )

                    AppScreen.ECU_MAP -> EcuMapScreen(
                        state = uiState,
                        onBack = { viewModel.openWorkshop(uiState.browsingBikeIndex) },
                        onSelectSlot = viewModel::selectEcuSlot,
                        onSaveCurve = viewModel::saveEcuCurve,
                    )

                    AppScreen.RESTORATION -> RestorationScreen(
                        state = uiState,
                        onBack = { viewModel.openWorkshop(uiState.browsingBikeIndex) },
                        onBuyJunker = viewModel::buyJunkerBike,
                        onAdvanceStage = viewModel::advanceRestoration,
                    )

                    AppScreen.NIGHT_MARKET -> NightMarketScreen(
                        state = uiState,
                        onBack = viewModel::openCityRoam,
                        onToggleDayNight = viewModel::toggleDayNight,
                        onBuyItem = viewModel::buyNightMarketItem,
                        onBuyRarePart = viewModel::buyNightMarketRarePart,
                        onPlayMiniGame = viewModel::playNightMarketMiniGame,
                    )

                    AppScreen.RARE_TIPS -> RarePartTipsScreen(
                        state = uiState,
                        onBack = viewModel::openCityRoam,
                        onBuyTip = viewModel::buyRarePartTip,
                        onClaimTip = viewModel::claimRarePartTip,
                        onRefreshWarkop = viewModel::refreshWarkopGossip,
                        onGoTouring = viewModel::openTouring,
                    )

                    AppScreen.MECHANIC_DUEL_SETUP -> MechanicDuelSetupScreen(
                        state = uiState,
                        onBack = viewModel::openOwnedWorkshop,
                        onStartDuel = viewModel::startMechanicDuelRace,
                        onDecline = {
                            viewModel.declineMechanicDuel()
                            viewModel.openOwnedWorkshop()
                        },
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
                        canPinkSlip = uiState.progress.ownedBikeIds.size > 1,
                        onScreenActiveChanged = viewModel::onRaceScreenActive,
                        onStepFrame = viewModel::stepRaceFrame,
                        onSelectDistance = viewModel::selectDistance,
                        onSelectVenue = viewModel::selectTrackVenue,
                        onSelectWeather = viewModel::selectWeather,
                        onSelectBet = viewModel::setRaceBet,
                        onSelectPinkSlip = viewModel::setPinkSlipBet,
                        onBeginCountdown = viewModel::beginCountdown,
                        onGasHeldChanged = viewModel::setGasHeld,
                        onGeberHeldChanged = viewModel::setGeberHeld,
                        onClutchHeldChanged = viewModel::setClutchHeld,
                        onWheelieHeldChanged = viewModel::setWheelieHeld,
                        onTapPoliceEscape = viewModel::tapPoliceEscape,
                        onShiftGear = viewModel::shiftGear,
                        onShiftDown = viewModel::shiftDown,
                        onActivateNitro = viewModel::activateNitro,
                        onTriggerPoliceChase = viewModel::triggerPoliceChaseIfPending,
                        onSwitchPoliceLane = viewModel::switchPoliceLane,
                        onStartReplay = viewModel::startReplay,
                        onSetReplaySpeed = viewModel::setReplaySpeed,
                        onToggleReplayPause = viewModel::toggleReplayPause,
                        onCloseReplay = viewModel::closeReplay,
                        onRestartReplay = viewModel::restartReplay,
                        onScrubReplay = viewModel::scrubReplay,
                        onGiveJockeyInstruction = viewModel::giveJockeyInstruction,
                        onInstructJockeyDownshift = viewModel::instructJockeyDownshift,
                        onToggleManualShift = viewModel::toggleManualShiftMode,
                        onToggleEnduranceWheelie = viewModel::toggleEnduranceJockeyWheelie,
                        onEndurancePitStop = viewModel::performEndurancePitStop,
                        onSetTeamTacticOrder = viewModel::setTeamTacticOrder,
                        onSelectDriverMode = viewModel::setRaceDriverMode,
                        onRaceAgain = viewModel::raceAgainFromCurrentSnapshot,
                        onBackToGarage = {
                            viewModel.onRaceScreenActive(false)
                            viewModel.openPlayHub()
                        },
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
