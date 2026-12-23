package com.example.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class GhostFrame(
    val t: Float,
    val d: Float,
    val wheelie: Float,
    val gear: Int,
)

data class GhostRecording(
    val bikeId: String,
    val distanceKey: String,
    val timeSec: Float,
    val frames: List<GhostFrame>,
)

data class SavedTournamentState(
    /** 0 = 16 Besar, 1 = 8 Besar, 2 = Semifinal, 3 = Final */
    val roundIndex: Int = 0,
    val activeRivalIds: List<String> = emptyList(),
    val wonChampionships: Int = 0,
    val isEliminated: Boolean = false,
    val isChampion: Boolean = false,
)

data class SavedProgress(
    val coins: Int = 1500,
    val ownedBikeIds: Set<String> = setOf("beat_karbu"),
    val selectedBikeId: String = "beat_karbu",
    val selectedDistanceKey: String = RaceDistance.M201.key,
    val selectedColorByBike: Map<String, Int> = emptyMap(),
    val upgradesByBike: Map<String, BikeUpgradeState> = emptyMap(),
    val tuningByBike: Map<String, BikeTuning> = emptyMap(),
    val customByBike: Map<String, BikeCustomization> = emptyMap(),
    val unlockedWetTireBikes: Set<String> = emptySet(),
    val equippedTireByBike: Map<String, TireCompound> = emptyMap(),
    val weatherSelectionKey: String = WeatherSelection.RANDOM.key,
    /** Key format: "${bikeId}|${distanceKey}" -> best time in seconds */
    val bestTimesByBikeAndDistance: Map<String, Float> = emptyMap(),
    /** Key format: "${bikeId}|${distanceKey}" -> best GhostRecording */
    val ghostByBikeAndDistance: Map<String, GhostRecording> = emptyMap(),
    /** Swap engine mapping: chassisBikeId -> donorBikeId */
    val swappedEngineByBike: Map<String, String> = emptyMap(),
    /** Condition mapping: bikeId -> SEHAT / LUMAYAN / RONGSOK */
    val conditionByBike: Map<String, BikeCondition> = emptyMap(),
    /** Fuel equipped per bike */
    val equippedFuelByBike: Map<String, FuelType> = emptyMap(),
    /** Remaining race packs per paid FuelType key */
    val fuelRacesRemaining: Map<String, Int> = emptyMap(),
    /** Dynamic used market listings (refreshed after every race) */
    val usedMarketListings: List<UsedBikeListing> = emptyList(),
    /** Team & staff */
    val teamName: String = "Tim Malam",
    val ownedMechanicIds: Set<String> = setOf("mech_default"),
    val selectedMechanicId: String = "mech_default",
    val ownedJockeyIds: Set<String> = setOf("j_default"),
    val selectedJockeyId: String = "j_default",
    val selectedSponsorId: String = "sp_warkop",
    /** Daily missions */
    val dailyMissionDayKey: Int = 0,
    val dailyMissionProgress: Map<String, Int> = emptyMap(),
    val dailyMissionClaimedIds: Set<String> = emptySet(),
    /** Career progression: highest unlocked chapter (1..4) and cleared stage IDs */
    val careerUnlockedChapter: Int = 1,
    val careerClearedStageIds: Set<String> = emptySet(),
    /** Tournament bracket save */
    val tournamentWins: Int = 0,
    val activeTournament: SavedTournamentState? = null,
    /** Selected track venue for Balap Liar & Drag Resmi */
    val selectedTrackVenueKey: String = TrackVenue.JALAN_TOL.key,
    /** Oil condition per bike (0..100, default 100 = Bagus) */
    val oilConditionByBike: Map<String, Int> = emptyMap(),
    /** Owned branded exhaust keys */
    val ownedExhaustBrands: Set<String> = setOf(ExhaustBrand.STANDAR.key),
    /** Unlocked rare non-shop part IDs */
    val unlockedRarePartIds: Set<String> = emptySet(),
    /** Equipped rare part IDs per bike */
    val equippedRarePartsByBike: Map<String, Set<String>> = emptyMap(),
    /** Persistent defeated Story Rival IDs */
    val defeatedRivalIds: Set<String> = emptySet(),
    /** Permanent team jockey (1 active at a time) */
    val permanentJockey: ActivePermanentJockey? = null,
    /** Selected jockey control mode inside PLAY menu */
    val jockeyControlModeKey: String = JockeyControlMode.SELF.key,
    /** Selected rental jockey ID */
    val selectedRentalJockeyId: String = "rj_tengah",
    // ── Fourth Big Update: 15 new features (backward-compatible defaults) ──
    val ownedWorkshop: OwnedWorkshopState = OwnedWorkshopState(),
    val leagueSeason: LeagueSeasonState = LeagueSeasonState(),
    val activeSponsorContract: ActiveSponsorContract? = null,
    val storyMode: StoryModeState = StoryModeState(),
    val frameModByBike: Map<String, BikeFrameMod> = emptyMap(),
    val ecuMapsBySlot: Map<String, EcuMapCurve> = mapOf(
        EcuMapSlot.HARIAN.key to EcuMapCurve.DEFAULT_HARIAN,
        EcuMapSlot.DRAG.key to EcuMapCurve.DEFAULT_DRAG,
        EcuMapSlot.FFA.key to EcuMapCurve.DEFAULT_FFA,
    ),
    val activeEcuMapSlotKey: String = EcuMapSlot.HARIAN.key,
    val partsMarket: PartsMarketState = PartsMarketState(),
    val weekendEvent: WeekendEventState = WeekendEventState(),
    val fullTeamMembers: List<FullTeamMember> = emptyList(),
    val livingJockey: LivingJockeyState = LivingJockeyState(),
    val restorationStageByBike: Map<String, Int> = emptyMap(),
    val basecamp: BasecampState = BasecampState(),
    val touring: TouringState = TouringState(),
    // ── Fifth Big Update: 10 new features + Replay/Heat/Jockey ──
    val rivalWorkshop: RivalWorkshopState = RivalWorkshopState(),
    val rarePartTips: RarePartTipsState = RarePartTipsState(),
    val nightMarket: NightMarketState = NightMarketState(),
    val rookie: RookieState = RookieState(),
    val jockeyBusiness: JockeyBusinessState = JockeyBusinessState(),
    val mechanicDuel: MechanicDuelState = MechanicDuelState(),
    val jockeyDuel: JockeyDuelState = JockeyDuelState(),
    val directRecords: Map<String, DirectChallengeRecord> = emptyMap(),
    val jockeyRaceStreak: Int = 0,
    val jockeyUnusedStreak: Int = 0,
    // ── Sixth Big Update: 8 new features (backward-compatible defaults) ──
    val blackMarket: BlackMarketState = BlackMarketState(),
    val bigBikePartsByBike: Map<String, Map<String, Int>> = emptyMap(),
    val jockeyTransfer: JockeyTransferState = JockeyTransferState(),
    val customOrders: List<CustomWorkshopOrder> = emptyList(),
    val balancing: BalancingState = BalancingState(),
    // ── Seventh Big Update: 11 new modes, simplified license, Raka moge exp ──
    val v7: ExpansionV7State = ExpansionV7State(),
    val wins: Int = 0,
    val losses: Int = 0,
    val muted: Boolean = false,
) {
    val selectedDistance: RaceDistance
        get() = RaceDistance.fromKey(selectedDistanceKey)

    val weatherSelection: WeatherSelection
        get() = WeatherSelection.fromKey(weatherSelectionKey)

    val selectedTrackVenue: TrackVenue
        get() = TrackVenue.fromKey(selectedTrackVenueKey)

    val jockeyControlMode: JockeyControlMode
        get() = JockeyControlMode.entries.firstOrNull { it.key == jockeyControlModeKey } ?: JockeyControlMode.SELF

    fun oilOf(bikeId: String): Int = (oilConditionByBike[bikeId] ?: 100).coerceIn(0, 100)

    fun equippedRarePartsOf(bikeId: String): List<RarePartDef> =
        (equippedRarePartsByBike[bikeId] ?: emptySet())
            .filter { it in unlockedRarePartIds }
            .mapNotNull { RarePartCatalog.byId(it) }

    fun tuningOf(bikeId: String): BikeTuning = tuningByBike[bikeId] ?: BikeTuning.DEFAULT

    fun customOf(bikeId: String): BikeCustomization = customByBike[bikeId] ?: BikeCustomization()

    fun frameModOf(bikeId: String): BikeFrameMod = frameModByBike[bikeId] ?: BikeFrameMod.STOCK

    fun restorationStageOf(bikeId: String): Int = (restorationStageByBike[bikeId] ?: 5).coerceIn(0, 5)

    val activeEcuMapSlot: EcuMapSlot
        get() = EcuMapSlot.entries.firstOrNull { it.key == activeEcuMapSlotKey } ?: EcuMapSlot.HARIAN

    fun ecuCurveOf(slot: EcuMapSlot = activeEcuMapSlot): EcuMapCurve =
        ecuMapsBySlot[slot.key] ?: when (slot) {
            EcuMapSlot.HARIAN -> EcuMapCurve.DEFAULT_HARIAN
            EcuMapSlot.DRAG -> EcuMapCurve.DEFAULT_DRAG
            EcuMapSlot.FFA -> EcuMapCurve.DEFAULT_FFA
        }

    fun activeSponsorSticker(): String =
        activeSponsorContract?.def?.stickerText ?: ""

    fun isBikeLockedByJockey(bikeId: String): Boolean =
        livingJockey.assignedPlayerBikeId == bikeId || bikeId in livingJockey.ownedBikeIds || rookie.loanedBikeId == bikeId

    fun hasAntiOverheat(bikeId: String): Boolean =
        ("rare_anti_overheat" in (equippedRarePartsByBike[bikeId].orEmpty()) && "rare_anti_overheat" in unlockedRarePartIds) ||
            ((bigBikePartsByBike[bikeId]?.get(BigBikePartType.MOGE_ANTI_OVERHEAT.key) ?: 0) > 0)

    fun hasOilCooler(bikeId: String): Boolean =
        ("rare_oil_cooler" in (equippedRarePartsByBike[bikeId].orEmpty()) && "rare_oil_cooler" in unlockedRarePartIds) ||
            ((bigBikePartsByBike[bikeId]?.get(BigBikePartType.MOGE_OIL_COOLER.key) ?: 0) > 0) ||
            ("bm_oilcool" in blackMarket.equippedItemsByBike[bikeId].orEmpty())

    fun equippedBlackMarketOf(bikeId: String): List<BlackMarketItemDef> =
        blackMarket.equippedOn(bikeId)

    fun bigBikePartsOf(bikeId: String): Map<String, Int> =
        bigBikePartsByBike[bikeId].orEmpty()

    val unlockedLicenseLevel: Int
        get() = LicenseCatalog.unlockedLevel(rivalWorkshop.playerReputation, v7.purchasedLicenseLevel)

    fun hasBannedDarkPartOn(bikeId: String): Boolean =
        blackMarket.hasBannedItemOn(bikeId)

    fun swappedEngineIdOf(bikeId: String): String? =
        swappedEngineByBike[bikeId]?.takeIf { it.isNotBlank() && it != bikeId }

    fun swappedEngineBikeOf(bikeId: String): BikeDefinition? =
        swappedEngineIdOf(bikeId)?.let { BikeCatalog.byId(it) }

    fun conditionOf(bikeId: String): BikeCondition =
        conditionByBike[bikeId] ?: BikeCondition.SEHAT

    fun fuelStockOf(fuel: FuelType): Int =
        if (fuel.isFree) 999 else (fuelRacesRemaining[fuel.key] ?: 0).coerceAtLeast(0)

    fun equippedFuelOf(bikeId: String): FuelType {
        val chosen = equippedFuelByBike[bikeId] ?: FuelType.BENSIN
        return if (chosen.isFree || fuelStockOf(chosen) > 0) chosen else FuelType.BENSIN
    }

    val activeMechanic: MechanicProfile
        get() = MechanicCatalog.byId(selectedMechanicId)

    val activeJockey: JockeyProfile
        get() = JockeyCatalog.byId(selectedJockeyId)

    val activeSponsor: SponsorProfile
        get() = SponsorCatalog.byId(selectedSponsorId)

    fun hasWetTire(bikeId: String): Boolean = bikeId in unlockedWetTireBikes

    fun equippedTireOf(bikeId: String): TireCompound =
        equippedTireByBike[bikeId]?.takeIf { it == TireCompound.DRY || hasWetTire(bikeId) } ?: TireCompound.DRY

    fun bestTimeFor(bikeId: String, distance: RaceDistance): Float? =
        bestTimesByBikeAndDistance[recordKey(bikeId, distance)]

    fun ghostFor(bikeId: String, distance: RaceDistance): GhostRecording? =
        ghostByBikeAndDistance[recordKey(bikeId, distance)]

    fun withBestTimeAndGhost(
        bikeId: String,
        distance: RaceDistance,
        timeSec: Float,
        frames: List<GhostFrame>,
    ): SavedProgress {
        val key = recordKey(bikeId, distance)
        val prev = bestTimesByBikeAndDistance[key]
        return if (prev == null || timeSec < prev) {
            val newGhosts = if (frames.size >= 3) {
                ghostByBikeAndDistance + (key to GhostRecording(bikeId, distance.key, timeSec, frames))
            } else {
                ghostByBikeAndDistance
            }
            copy(
                bestTimesByBikeAndDistance = bestTimesByBikeAndDistance + (key to timeSec),
                ghostByBikeAndDistance = newGhosts,
            )
        } else this
    }

    companion object {
        fun recordKey(bikeId: String, distance: RaceDistance): String = "$bikeId|${distance.key}"
    }
}

class GameStorage(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): SavedProgress {
        val raw = prefs.getString(KEY_SAVE, null) ?: return freshDefault()
        return runCatching {
            val json = JSONObject(raw)
            val owned = mutableSetOf<String>()
            val ownedArr = json.optJSONArray("ownedBikeIds") ?: JSONArray()
            for (i in 0 until ownedArr.length()) {
                owned.add(ownedArr.getString(i))
            }
            if (owned.isEmpty()) owned.add("beat_karbu")

            val colors = mutableMapOf<String, Int>()
            json.optJSONObject("selectedColorByBike")?.let { obj ->
                for (key in obj.keys()) colors[key] = obj.optInt(key, 0)
            }

            val upgrades = mutableMapOf<String, BikeUpgradeState>()
            json.optJSONObject("upgradesByBike")?.let { obj ->
                for (bikeId in obj.keys()) {
                    val bikeUp = obj.getJSONObject(bikeId)
                    val tier = bikeUp.optInt("engineSpecTier", 0).coerceIn(0, 5)
                    val partsMap = mutableMapOf<String, Int>()
                    bikeUp.optJSONObject("parts")?.let { partsObj ->
                        for (partKey in partsObj.keys()) {
                            partsMap[partKey] = partsObj.optInt(partKey, 1).coerceIn(1, 5)
                        }
                    }
                    upgrades[bikeId] = BikeUpgradeState(tier, partsMap)
                }
            }

            val tuning = mutableMapOf<String, BikeTuning>()
            json.optJSONObject("tuningByBike")?.let { obj ->
                for (bikeId in obj.keys()) {
                    val t = obj.optJSONObject(bikeId) ?: continue
                    tuning[bikeId] = BikeTuning(
                        rollerWeightG = t.optDouble("roller", 11.0).toFloat().coerceIn(7f, 15f),
                        cvtSpringRpm = t.optInt("spring", 1200).coerceIn(1000, 2000),
                        frontSprocket = t.optInt("front", 15).coerceIn(13, 17),
                        rearSprocket = t.optInt("rear", 39).coerceIn(34, 46),
                        tirePsi = t.optInt("psi", 29).coerceIn(22, 36),
                        targetRpmLimit = t.optInt("rpmLimit", 15000).coerceIn(9000, 15000),
                        carbAfrSetting = t.optInt("carbAfr", 50).coerceIn(0, 100),
                    )
                }
            }

            val customs = mutableMapOf<String, BikeCustomization>()
            json.optJSONObject("customByBike")?.let { obj ->
                for (bikeId in obj.keys()) {
                    val c = obj.optJSONObject(bikeId) ?: continue
                    val paintRaw = if (c.has("customPaintHex") && !c.isNull("customPaintHex")) c.optLong("customPaintHex") else null
                    val rimHexRaw = if (c.has("customRimColorHex") && !c.isNull("customRimColorHex")) c.optLong("customRimColorHex") else null
                    customs[bikeId] = BikeCustomization(
                        decal = DecalStyle.fromKey(c.optString("decal", "racing")),
                        seatColor = SeatColorOption.fromKey(c.optString("seat", "black")),
                        showMirrors = c.optBoolean("mirrors", true),
                        rimOverride = RimOverride.fromKey(c.optString("rim", "default")),
                        exhaustOverride = ExhaustModelOverride.fromKey(c.optString("exhaust", "default")),
                        customPaintHex = paintRaw,
                        customRimColorHex = rimHexRaw,
                        tireWidthStyle = TireWidthStyle.fromKey(c.optString("tireWidth", "normal")),
                        exhaustBrand = ExhaustBrand.fromKey(c.optString("exhaustBrand", "std")),
                    )
                }
            }

            val wetUnlocked = mutableSetOf<String>()
            json.optJSONArray("unlockedWetTireBikes")?.let { arr ->
                for (i in 0 until arr.length()) wetUnlocked.add(arr.getString(i))
            }

            val equippedTire = mutableMapOf<String, TireCompound>()
            json.optJSONObject("equippedTireByBike")?.let { obj ->
                for (bikeId in obj.keys()) {
                    equippedTire[bikeId] = TireCompound.fromKey(obj.optString(bikeId, "dry"))
                }
            }

            val swapped = mutableMapOf<String, String>()
            json.optJSONObject("swappedEngineByBike")?.let { obj ->
                for (bikeId in obj.keys()) {
                    val donor = obj.optString(bikeId, "")
                    if (donor.isNotBlank()) swapped[bikeId] = donor
                }
            }

            val conditions = mutableMapOf<String, BikeCondition>()
            json.optJSONObject("conditionByBike")?.let { obj ->
                for (bikeId in obj.keys()) {
                    conditions[bikeId] = BikeCondition.fromKey(obj.optString(bikeId, "sehat"))
                }
            }

            val equippedFuel = mutableMapOf<String, FuelType>()
            json.optJSONObject("equippedFuelByBike")?.let { obj ->
                for (bikeId in obj.keys()) {
                    equippedFuel[bikeId] = FuelType.fromKey(obj.optString(bikeId, "bensin"))
                }
            }

            val fuelStock = mutableMapOf<String, Int>()
            json.optJSONObject("fuelRacesRemaining")?.let { obj ->
                for (fk in obj.keys()) fuelStock[fk] = obj.optInt(fk, 0).coerceAtLeast(0)
            }

            val marketList = mutableListOf<UsedBikeListing>()
            json.optJSONArray("usedMarketListings")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val m = arr.optJSONObject(i) ?: continue
                    val bId = m.optString("bikeId", "")
                    if (bId.isNotBlank()) {
                        marketList.add(
                            UsedBikeListing(
                                id = m.optString("id", "used_$i"),
                                bikeId = bId,
                                condition = BikeCondition.fromKey(m.optString("condition", "lumayan")),
                                colorIndex = m.optInt("colorIndex", 0),
                                askPrice = m.optInt("askPrice", 800),
                                note = m.optString("note", "Motor bekas pilihan"),
                            )
                        )
                    }
                }
            }
            if (marketList.isEmpty()) marketList.addAll(UsedMarketGenerator.generateListings())

            val ownedMechs = mutableSetOf("mech_default")
            json.optJSONArray("ownedMechanicIds")?.let { arr ->
                for (i in 0 until arr.length()) ownedMechs.add(arr.getString(i))
            }

            val ownedJockeys = mutableSetOf("j_default")
            json.optJSONArray("ownedJockeyIds")?.let { arr ->
                for (i in 0 until arr.length()) ownedJockeys.add(arr.getString(i))
            }

            val todayKey = DailyMissionCatalog.currentDayKey()
            val savedDay = json.optInt("dailyMissionDayKey", 0)
            val missionProgress = mutableMapOf<String, Int>()
            val missionClaimed = mutableSetOf<String>()
            if (savedDay == todayKey) {
                json.optJSONObject("dailyMissionProgress")?.let { obj ->
                    for (mk in obj.keys()) missionProgress[mk] = obj.optInt(mk, 0).coerceAtLeast(0)
                }
                json.optJSONArray("dailyMissionClaimedIds")?.let { arr ->
                    for (i in 0 until arr.length()) missionClaimed.add(arr.getString(i))
                }
            }

            val bestTimes = mutableMapOf<String, Float>()
            json.optJSONObject("bestTimesByBike")?.let { obj ->
                for (bikeId in obj.keys()) {
                    val t = obj.optDouble(bikeId, -1.0).toFloat()
                    if (t > 0f) bestTimes[SavedProgress.recordKey(bikeId, RaceDistance.M201)] = t
                }
            }
            json.optJSONObject("bestTimesByBikeAndDistance")?.let { obj ->
                for (k in obj.keys()) {
                    val t = obj.optDouble(k, -1.0).toFloat()
                    if (t > 0f) {
                        val migratedKey = k.replace("|401m", "|402m")
                        val existing = bestTimes[migratedKey]
                        if (existing == null || t < existing) {
                            bestTimes[migratedKey] = t
                        }
                    }
                }
            }

            val ghosts = mutableMapOf<String, GhostRecording>()
            json.optJSONObject("ghostByBikeAndDistance")?.let { obj ->
                for (k in obj.keys()) {
                    val gObj = obj.optJSONObject(k) ?: continue
                    val bikeId = gObj.optString("bikeId", "")
                    val distKey = RaceDistance.fromKey(gObj.optString("distanceKey", "201m")).key
                    val timeSec = gObj.optDouble("timeSec", -1.0).toFloat()
                    val arr = gObj.optJSONArray("frames") ?: continue
                    val frames = mutableListOf<GhostFrame>()
                    for (i in 0 until arr.length()) {
                        val f = arr.optJSONObject(i) ?: continue
                        frames.add(
                            GhostFrame(
                                t = f.optDouble("t", 0.0).toFloat(),
                                d = f.optDouble("d", 0.0).toFloat(),
                                wheelie = f.optDouble("w", 0.0).toFloat(),
                                gear = f.optInt("g", 1),
                            )
                        )
                    }
                    if (timeSec > 0f && frames.size >= 3) {
                        val mk = k.replace("|401m", "|402m")
                        ghosts[mk] = GhostRecording(bikeId, distKey, timeSec, frames)
                    }
                }
            }

            val careerCleared = mutableSetOf<String>()
            json.optJSONArray("careerClearedStageIds")?.let { arr ->
                for (i in 0 until arr.length()) careerCleared.add(arr.getString(i))
            }

            val savedTour = json.optJSONObject("activeTournament")?.let { obj ->
                val rivals = mutableListOf<String>()
                obj.optJSONArray("rivals")?.let { arr ->
                    for (i in 0 until arr.length()) rivals.add(arr.getString(i))
                }
                SavedTournamentState(
                    roundIndex = obj.optInt("round", 0).coerceIn(0, 3),
                    activeRivalIds = rivals,
                    wonChampionships = obj.optInt("wonChamps", 0),
                    isEliminated = obj.optBoolean("eliminated", false),
                    isChampion = obj.optBoolean("champion", false),
                )
            }

            val selectedId = json.optString("selectedBikeId", "beat_karbu").let {
                if (it in owned) it else owned.first()
            }
            val selectedDist = RaceDistance.fromKey(json.optString("selectedDistanceKey", RaceDistance.M201.key)).key
            val weatherSel = WeatherSelection.fromKey(json.optString("weatherSelectionKey", WeatherSelection.RANDOM.key)).key

            val oilMap = mutableMapOf<String, Int>()
            json.optJSONObject("oilConditionByBike")?.let { obj ->
                for (k in obj.keys()) oilMap[k] = obj.optInt(k, 100).coerceIn(0, 100)
            }

            val ownedBrands = mutableSetOf(ExhaustBrand.STANDAR.key)
            json.optJSONArray("ownedExhaustBrands")?.let { arr ->
                for (i in 0 until arr.length()) ownedBrands.add(arr.getString(i))
            }

            val unlockedRare = mutableSetOf<String>()
            json.optJSONArray("unlockedRarePartIds")?.let { arr ->
                for (i in 0 until arr.length()) unlockedRare.add(arr.getString(i))
            }

            val equippedRare = mutableMapOf<String, Set<String>>()
            json.optJSONObject("equippedRarePartsByBike")?.let { obj ->
                for (bikeId in obj.keys()) {
                    val set = mutableSetOf<String>()
                    obj.optJSONArray(bikeId)?.let { arr ->
                        for (i in 0 until arr.length()) set.add(arr.getString(i))
                    }
                    equippedRare[bikeId] = set
                }
            }

            val defeatedRivals = mutableSetOf<String>()
            json.optJSONArray("defeatedRivalIds")?.let { arr ->
                for (i in 0 until arr.length()) defeatedRivals.add(arr.getString(i))
            }

            val permJockey = json.optJSONObject("permanentJockey")?.let { obj ->
                val cid = obj.optString("id", "")
                if (cid.isNotBlank() && PermanentJockeyCatalog.byId(cid) != null) {
                    ActivePermanentJockey(
                        candidateId = cid,
                        level = obj.optInt("level", 1).coerceAtLeast(1),
                        wins = obj.optInt("wins", 0).coerceAtLeast(0),
                        morale = obj.optInt("morale", 75).coerceIn(0, 100),
                        weightKg = obj.optInt("weightKg", 54).coerceIn(44, 70),
                        trainedBonus = obj.optDouble("trainedBonus", 0.0).toFloat().coerceIn(0f, 0.35f),
                    )
                } else null
            }

            val owState = json.optJSONObject("ownedWorkshop")?.let { obj ->
                val jobs = mutableListOf<WorkshopCustomerJob>()
                obj.optJSONArray("jobs")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val jo = arr.optJSONObject(i) ?: continue
                        val jt = WorkshopJobType.entries.firstOrNull { it.name == jo.optString("type") } ?: WorkshopJobType.SERVIS_RINGAN
                        jobs.add(WorkshopCustomerJob(jo.optString("id", "wj_$i"), jo.optString("cust", "Pelanggan"), jo.optString("bikeId", "beat_karbu"), jt, jo.optInt("pay", jt.basePayout), jo.optInt("prog", 0), jo.optString("note", "")))
                    }
                }
                val staff = mutableSetOf<String>()
                obj.optJSONArray("staff")?.let { arr -> for (i in 0 until arr.length()) staff.add(arr.getString(i)) }
                OwnedWorkshopState(
                    level = obj.optInt("level", 1).coerceIn(1, 5),
                    stockParts = obj.optInt("stock", 10).coerceAtLeast(0),
                    hiredStaffIds = staff,
                    activeJobs = jobs.ifEmpty { WorkshopCatalog.initialJobs(obj.optInt("level", 1)) },
                    totalJobsDone = obj.optInt("done", 0),
                    totalEarnedCoins = obj.optInt("earned", 0),
                    jockeyHelping = obj.optBoolean("jockeyHelp", false),
                )
            } ?: OwnedWorkshopState(activeJobs = WorkshopCatalog.initialJobs(1))

            val leagueState = json.optJSONObject("leagueSeason")?.let { obj ->
                val entries = mutableListOf<LeagueEntry>()
                obj.optJSONArray("entries")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val eo = arr.optJSONObject(i) ?: continue
                        entries.add(LeagueEntry(eo.optString("id"), eo.optString("name"), eo.optString("bikeId", "beat_karbu"), eo.optInt("pts", 0), eo.optBoolean("isP", false), eo.optBoolean("isJ", false)))
                    }
                }
                LeagueSeasonState(
                    seasonNumber = obj.optInt("season", 1).coerceAtLeast(1),
                    currentRound = obj.optInt("round", 1).coerceIn(1, 11),
                    entries = entries.ifEmpty { LeagueCatalog.defaultEntries(permJockey?.candidate?.name, permJockey?.candidateId) },
                    trophiesWon = obj.optInt("trophies", 0),
                    lastSummary = obj.optString("lastSum", ""),
                )
            } ?: LeagueSeasonState(entries = LeagueCatalog.defaultEntries(permJockey?.candidate?.name, null))

            val activeContract = json.optJSONObject("activeSponsorContract")?.let { obj ->
                val cid = obj.optString("id", "")
                if (cid.isNotBlank()) ActiveSponsorContract(cid, obj.optInt("prog", 0), obj.optInt("used", 0), obj.optInt("lvl", 1)) else null
            }

            val storyState = json.optJSONObject("storyMode")?.let { obj ->
                val cleared = mutableSetOf<Int>()
                obj.optJSONArray("cleared")?.let { arr -> for (i in 0 until arr.length()) cleared.add(arr.getInt(i)) }
                val branches = mutableMapOf<Int, String>()
                obj.optJSONObject("branches")?.let { bo -> for (k in bo.keys()) k.toIntOrNull()?.let { branches[it] = bo.optString(k) } }
                StoryModeState(obj.optInt("unlocked", 1).coerceIn(1, 4), cleared, branches)
            } ?: StoryModeState()

            val frameMods = mutableMapOf<String, BikeFrameMod>()
            json.optJSONObject("frameModByBike")?.let { obj ->
                for (bikeId in obj.keys()) {
                    val fo = obj.optJSONObject(bikeId) ?: continue
                    frameMods[bikeId] = BikeFrameMod(
                        frameCut = fo.optDouble("cut", 0.0).toFloat().coerceIn(0f, 1f),
                        swingArmStretch = fo.optDouble("arm", 0.0).toFloat().coerceIn(0f, 1f),
                        forkAngleDeg = fo.optDouble("fork", 0.0).toFloat().coerceIn(-10f, 22f),
                        seatOffsetY = fo.optDouble("seat", 0.0).toFloat().coerceIn(-8f, 12f),
                        handleOffsetY = fo.optDouble("bar", 0.0).toFloat().coerceIn(-10f, 14f),
                        isCracked = fo.optBoolean("cracked", false),
                    )
                }
            }

            val ecuMaps = mutableMapOf(
                EcuMapSlot.HARIAN.key to EcuMapCurve.DEFAULT_HARIAN,
                EcuMapSlot.DRAG.key to EcuMapCurve.DEFAULT_DRAG,
                EcuMapSlot.FFA.key to EcuMapCurve.DEFAULT_FFA,
            )
            json.optJSONObject("ecuMapsBySlot")?.let { obj ->
                for (k in obj.keys()) {
                    val eo = obj.optJSONObject(k) ?: continue
                    ecuMaps[k] = EcuMapCurve(
                        eo.optInt("fl", 0), eo.optInt("fm", 0), eo.optInt("fh", 0),
                        eo.optInt("il", 0), eo.optInt("im", 0), eo.optInt("ih", 0),
                    )
                }
            }

            val pmState = json.optJSONObject("partsMarket")?.let { obj ->
                val tp = mutableMapOf<String, Int>()
                obj.optJSONObject("today")?.let { o -> for (k in o.keys()) tp[k] = o.optInt(k, 250) }
                val yp = mutableMapOf<String, Int>()
                obj.optJSONObject("yesterday")?.let { o -> for (k in o.keys()) yp[k] = o.optInt(k, 250) }
                val inv = mutableMapOf<String, Int>()
                obj.optJSONObject("inv")?.let { o -> for (k in o.keys()) inv[k] = o.optInt(k, 0) }
                val ro = obj.optJSONObject("rare")?.let { r ->
                    RareUsedPartOffer(r.optString("id"), r.optString("rpId"), r.optInt("ask", 2000), r.optInt("min", 1500), r.optInt("anger", 0), r.optString("note", ""))
                }
                val savedDayKey = obj.optInt("day", 0)
                val loaded = PartsMarketState(savedDayKey, tp, yp, inv, ro)
                if (savedDayKey != todayKey || tp.isEmpty()) PartsMarketCatalog.refreshForDay(todayKey, loaded) else loaded
            } ?: PartsMarketCatalog.refreshForDay(todayKey, null)

            val weekendState = json.optJSONObject("weekendEvent")?.let { obj ->
                WeekendEventState(obj.optInt("day", 5).coerceIn(1, 7), obj.optInt("wins", 0), obj.optString("note", ""))
            } ?: WeekendEventState()

            val teamList = mutableListOf<FullTeamMember>()
            json.optJSONArray("fullTeamMembers")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val mo = arr.optJSONObject(i) ?: continue
                    val role = FullTeamRole.entries.firstOrNull { it.name == mo.optString("role") } ?: FullTeamRole.JOCKEY
                    teamList.add(FullTeamMember(mo.optString("id"), mo.optString("name"), role, mo.optString("trait"), mo.optDouble("skill", 0.7).toFloat(), mo.optInt("sal", 80), mo.optInt("morale", 80), mo.optInt("cost", 0), mo.optInt("lvl", 1), mo.optBoolean("permOrig", false)))
                }
            }
            // Auto-migrate existing permanentJockey into fullTeamMembers without losing level/progress!
            if (permJockey != null && teamList.none { it.isPermanentOriginal || it.id == permJockey.candidateId }) {
                teamList.add(0, FullTeamMember(permJockey.candidateId, permJockey.candidate.name, FullTeamRole.JOCKEY, "Joki Utama Tim", permJockey.effectiveSkill, permJockey.candidate.winSalary, permJockey.morale, 0, permJockey.level, isPermanentOriginal = true))
            }

            val ljState = json.optJSONObject("livingJockey")?.let { obj ->
                val ownedB = mutableListOf<String>()
                obj.optJSONArray("ownedBikes")?.let { arr -> for (i in 0 until arr.length()) ownedB.add(arr.getString(i)) }
                val logs = mutableListOf<String>()
                obj.optJSONArray("logs")?.let { arr -> for (i in 0 until arr.length()) logs.add(arr.getString(i)) }
                val req = obj.optJSONObject("req")?.let { r ->
                    JockeyRequest(r.optString("id"), r.optString("title"), r.optString("detail"), r.optInt("cost", 300), r.optInt("morale", 10), r.optString("bikeId").takeIf { it.isNotBlank() }, r.optInt("age", 0))
                }
                val ts = obj.optJSONObject("tune")?.let { t ->
                    JockeyTuningStyle(t.optString("name", "Agresif Start"), t.optInt("afr", 52), t.optInt("fr", 15), t.optInt("rr", 40), t.optLong("paint", 0xFF22C55E), t.optLong("rim", 0xFFF59E0B))
                } ?: JockeyTuningStyle()
                val rm = JockeyRideMode.entries.firstOrNull { it.key == obj.optString("ride", "home") } ?: JockeyRideMode.HOME
                LivingJockeyState(obj.optInt("wallet", 350), obj.optString("assigned").takeIf { it.isNotBlank() }, ownedB, obj.optInt("goal", 1800), logs.ifEmpty { listOf("Joki siap ngegas bareng tim!") }, req, obj.optInt("refusals", 0), rm, obj.optInt("fatigue", 0), ts)
            } ?: LivingJockeyState()

            val restMap = mutableMapOf<String, Int>()
            json.optJSONObject("restorationStageByBike")?.let { obj ->
                for (k in obj.keys()) restMap[k] = obj.optInt(k, 5).coerceIn(0, 5)
            }

            val bcState = json.optJSONObject("basecamp")?.let { obj ->
                BasecampState(obj.optInt("level", 1).coerceIn(1, 4), obj.optLong("wall", 0xFF1E293B), obj.optString("banner", "BALAP MALAM"), obj.optInt("trophies", 0))
            } ?: BasecampState()

            val tourState = json.optJSONObject("touring")?.let { obj ->
                val ul = mutableSetOf("kota_awal")
                obj.optJSONArray("unlocked")?.let { arr -> for (i in 0 until arr.length()) ul.add(arr.getString(i)) }
                val dk = mutableSetOf<String>()
                obj.optJSONArray("kings")?.let { arr -> for (i in 0 until arr.length()) dk.add(arr.getString(i)) }
                TouringState(obj.optString("city", "kota_awal"), ul, dk, obj.optInt("fuel", 100).coerceIn(0, 100), null, 0f, obj.optString("msg", ""))
            } ?: TouringState()

            val rwState = json.optJSONObject("rivalWorkshop")?.let { o ->
                val bad = o.optJSONObject("badOffer")?.let { b ->
                    RivalBadPartOffer(b.optString("id"), b.optString("title"), b.optInt("price", 150), b.optInt("stock", 5), b.optDouble("risk", 0.72).toFloat())
                }
                RivalWorkshopState(
                    ownerName = o.optString("owner", "Koh Anton Arogan"),
                    workshopName = o.optString("name", "Bengkel Bintang Kilat"),
                    playerReputation = o.optInt("pRep", 55).coerceIn(0, 100),
                    rivalReputation = o.optInt("rRep", 62).coerceIn(0, 100),
                    playerClosedRacesLeft = o.optInt("pClosed", 0),
                    rivalClosedRacesLeft = o.optInt("rClosed", 0),
                    badPartStock = o.optInt("badStock", 0),
                    pendingBadOffer = bad,
                    lastGossip = o.optString("gossip", ""),
                    duelCooldownRaces = o.optInt("cd", 1),
                    playerWinsVsRival = o.optInt("pw", 0),
                    rivalWinsVsPlayer = o.optInt("rw", 0),
                )
            } ?: RivalWorkshopState()

            val tipsState = json.optJSONObject("rarePartTips")?.let { o ->
                val list = mutableListOf<RarePartTip>()
                o.optJSONArray("tips")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val t = arr.getJSONObject(i)
                        val src = RarePartTipSource.entries.firstOrNull { it.name == t.optString("src") } ?: RarePartTipSource.WARKOP
                        list.add(
                            RarePartTip(
                                id = t.optString("id"),
                                source = src,
                                cityId = t.optString("city", "kota_sebelah"),
                                targetName = t.optString("target", "Part Langka"),
                                rarePartId = t.optString("rpId").takeIf { it.isNotBlank() },
                                junkerBikeId = t.optString("jkId").takeIf { it.isNotBlank() },
                                tipPrice = t.optInt("price", 400),
                                reliabilityPercent = t.optInt("rel", 60),
                                isReal = t.optBoolean("real", true),
                                bought = t.optBoolean("bought", false),
                                racesLeft = t.optInt("left", 3),
                                jockeyWantsIt = t.optBoolean("jw", false),
                            )
                        )
                    }
                }
                RarePartTipsState(list, o.optString("msg", ""), o.optInt("found", 0), o.optInt("zonk", 0))
            } ?: RarePartTipsState(activeTips = listOf(RarePartTipCatalog.generateTip(RarePartTipSource.WARKOP, "satria_fu")))

            val nmState = json.optJSONObject("nightMarket")?.let { o ->
                val gear = mutableSetOf<String>()
                o.optJSONArray("gear")?.let { arr -> for (i in 0 until arr.length()) gear.add(arr.getString(i)) }
                NightMarketState(
                    spotIndex = o.optInt("spot", 0),
                    daysUntilMove = o.optInt("move", 3),
                    isNight = o.optBoolean("night", true),
                    rivalStallPriceCut = o.optDouble("cut", 0.78).toFloat(),
                    jockeyAskedSnack = o.optBoolean("snack", false),
                    lastMiniGameResult = o.optString("mini", ""),
                    unlockedGearIds = gear,
                )
            } ?: NightMarketState()

            val rookieState = json.optJSONObject("rookie")?.let { o ->
                RookieState(
                    active = o.optBoolean("active", true),
                    name = o.optString("name", "Rafa Kecil"),
                    trait = o.optString("trait", "Gugup di start tapi tekun belajar"),
                    bikeId = o.optString("bike", "vega_r"),
                    dreamBikeId = o.optString("dream", "satria_fu"),
                    level = o.optInt("lvl", 1),
                    xp = o.optInt("xp", 0),
                    morale = o.optInt("morale", 70),
                    loyalty = o.optInt("loyalty", 60),
                    stageStep = o.optInt("stage", 0),
                    loanedBikeId = o.optString("loan").takeIf { it.isNotBlank() },
                    neglectedRaces = o.optInt("neglect", 0),
                    workingAtWorkshop = o.optBoolean("ws", false),
                    workingAtJockeyBiz = o.optBoolean("jbiz", false),
                    jockeyJealousy = o.optInt("jealous", 35),
                    lastNote = o.optString("note", "Bang, ajarin gua balap dong!"),
                )
            } ?: RookieState()

            val jBizState = json.optJSONObject("jockeyBusiness")?.let { o ->
                val type = JockeyBusinessType.entries.firstOrNull { it.key == o.optString("type", "none") } ?: JockeyBusinessType.NONE
                val status = JockeyBusinessStatus.entries.firstOrNull { it.key == o.optString("status", "sepi") } ?: JockeyBusinessStatus.SEPI
                JockeyBusinessState(
                    type = type,
                    businessName = o.optString("name", ""),
                    cityId = o.optString("city", "kota_awal"),
                    capitalCoins = o.optInt("cap", 0),
                    playerInvestedCoins = o.optInt("inv", 0),
                    lastCycleProfit = o.optInt("profit", 0),
                    totalPlayerSharePaid = o.optInt("share", 0),
                    status = status,
                    cyclesRun = o.optInt("cycles", 0),
                    busyRefusingRide = o.optBoolean("busy", false),
                    hiredRookie = o.optBoolean("rookie", false),
                )
            } ?: JockeyBusinessState()

            val mdState = json.optJSONObject("mechanicDuel")?.let { o ->
                val style = MechanicDuelStyle.entries.firstOrNull { it.key == o.optString("style", "aggro") } ?: MechanicDuelStyle.AGRESIF_AWAL
                MechanicDuelState(
                    activeOfferPending = o.optBoolean("pending", false),
                    wagerCoins = o.optInt("wager", 1200),
                    rivalStyle = style,
                    bikeId = o.optString("bike", "jupiter_z"),
                    budgetCoins = o.optInt("budget", 1800),
                    wins = o.optInt("wins", 0),
                    losses = o.optInt("losses", 0),
                    declineStreak = o.optInt("declines", 0),
                    lastResultNote = o.optString("last", ""),
                    lastJockeyComment = o.optString("jComment", ""),
                    cooldownRaces = o.optInt("cd", 2),
                )
            } ?: MechanicDuelState()

            val jdState = json.optJSONObject("jockeyDuel")?.let { o ->
                val pers = NpcJockeyPersonality.entries.firstOrNull { it.key == o.optString("pers", "galak") } ?: NpcJockeyPersonality.GALAK_START
                JockeyDuelState(
                    pendingChallenge = o.optBoolean("pending", false),
                    opponentName = o.optString("opp", "Diki Bintang"),
                    opponentBikeId = o.optString("bike", "satria_fu"),
                    opponentPersonality = pers,
                    wagerCoins = o.optInt("wager", 900),
                    wins = o.optInt("wins", 0),
                    losses = o.optInt("losses", 0),
                    lastOpponentName = o.optString("lastOpp", "Belum ada"),
                    injuredRacesLeft = o.optInt("inj", 0),
                    rematchRequested = o.optBoolean("rematch", false),
                    triggerSource = o.optString("src", "Bengkel Rival"),
                    cooldownRaces = o.optInt("cd", 2),
                )
            } ?: JockeyDuelState()

            val directRecMap = mutableMapOf<String, DirectChallengeRecord>()
            json.optJSONObject("directRecords")?.let { o ->
                for (k in o.keys()) {
                    val r = o.optJSONObject(k) ?: continue
                    directRecMap[k] = DirectChallengeRecord(r.optInt("w", 0), r.optInt("l", 0))
                }
            }

            SavedProgress(
                coins = json.optInt("coins", 1500).coerceAtLeast(0),
                ownedBikeIds = owned,
                selectedBikeId = selectedId,
                selectedDistanceKey = selectedDist,
                selectedColorByBike = colors,
                upgradesByBike = upgrades,
                tuningByBike = tuning,
                customByBike = customs,
                unlockedWetTireBikes = wetUnlocked,
                equippedTireByBike = equippedTire,
                weatherSelectionKey = weatherSel,
                bestTimesByBikeAndDistance = bestTimes,
                ghostByBikeAndDistance = ghosts,
                swappedEngineByBike = swapped,
                conditionByBike = conditions,
                equippedFuelByBike = equippedFuel,
                fuelRacesRemaining = fuelStock,
                usedMarketListings = marketList,
                teamName = json.optString("teamName", "Tim Malam").ifBlank { "Tim Malam" }.take(16),
                ownedMechanicIds = ownedMechs,
                selectedMechanicId = json.optString("selectedMechanicId", "mech_default").let { if (it in ownedMechs) it else "mech_default" },
                ownedJockeyIds = ownedJockeys,
                selectedJockeyId = json.optString("selectedJockeyId", "j_default").let { if (it in ownedJockeys) it else "j_default" },
                selectedSponsorId = json.optString("selectedSponsorId", "sp_warkop").ifBlank { "sp_warkop" },
                dailyMissionDayKey = todayKey,
                dailyMissionProgress = missionProgress,
                dailyMissionClaimedIds = missionClaimed,
                careerUnlockedChapter = json.optInt("careerUnlockedChapter", 1).coerceIn(1, 4),
                careerClearedStageIds = careerCleared,
                tournamentWins = json.optInt("tournamentWins", 0).coerceAtLeast(0),
                activeTournament = savedTour,
                selectedTrackVenueKey = TrackVenue.fromKey(json.optString("selectedTrackVenueKey", "tol")).key,
                oilConditionByBike = oilMap,
                ownedExhaustBrands = ownedBrands,
                unlockedRarePartIds = unlockedRare,
                equippedRarePartsByBike = equippedRare,
                defeatedRivalIds = defeatedRivals,
                permanentJockey = permJockey,
                jockeyControlModeKey = json.optString("jockeyControlModeKey", JockeyControlMode.SELF.key),
                selectedRentalJockeyId = json.optString("selectedRentalJockeyId", "rj_tengah"),
                ownedWorkshop = owState,
                leagueSeason = leagueState,
                activeSponsorContract = activeContract,
                storyMode = storyState,
                frameModByBike = frameMods,
                ecuMapsBySlot = ecuMaps,
                activeEcuMapSlotKey = json.optString("activeEcuMapSlotKey", EcuMapSlot.HARIAN.key),
                partsMarket = pmState,
                weekendEvent = weekendState,
                fullTeamMembers = teamList,
                livingJockey = ljState,
                restorationStageByBike = restMap,
                basecamp = bcState,
                touring = tourState,
                rivalWorkshop = rwState,
                rarePartTips = tipsState,
                nightMarket = nmState,
                rookie = rookieState,
                jockeyBusiness = jBizState,
                blackMarket = json.optJSONObject("blackMarket")?.let { o ->
                    val prices = mutableMapOf<String, Float>()
                    o.optJSONObject("prices")?.let { po -> po.keys().forEach { k -> prices[k] = po.optDouble(k, 1.0).toFloat() } }
                    val stock = mutableMapOf<String, Int>()
                    o.optJSONObject("stock")?.let { so -> so.keys().forEach { k -> stock[k] = so.optInt(k, 1) } }
                    val ownedBm = mutableSetOf<String>()
                    o.optJSONArray("owned")?.let { arr -> for (i in 0 until arr.length()) arr.optString(i).takeIf { it.isNotBlank() }?.let { ownedBm.add(it) } }
                    val eqMap = mutableMapOf<String, Set<String>>()
                    o.optJSONObject("eq")?.let { eo ->
                        eo.keys().forEach { bk ->
                            val s = mutableSetOf<String>()
                            eo.optJSONArray(bk)?.let { arr -> for (i in 0 until arr.length()) s.add(arr.optString(i)) }
                            eqMap[bk] = s
                        }
                    }
                    val boosters = mutableMapOf<String, Int>()
                    o.optJSONObject("boosters")?.let { bo -> bo.keys().forEach { k -> boosters[k] = bo.optInt(k, 0) } }
                    val imp = mutableSetOf<String>()
                    o.optJSONArray("impound")?.let { arr -> for (i in 0 until arr.length()) imp.add(arr.optString(i)) }
                    BlackMarketState(
                        dayKey = o.optInt("day", 0),
                        priceMultipliers = prices,
                        stockByItem = stock,
                        ownedItemIds = ownedBm,
                        equippedItemsByBike = eqMap,
                        oneRaceBoosterIds = boosters,
                        superbikeAvailableToday = o.optBoolean("sbAvail", false),
                        superbikeBoughtByRival = o.optBoolean("sbRival", false),
                        rivalPurchasedNote = o.optString("rivalNote", ""),
                        impoundedBikeIds = imp,
                        lastNotice = o.optString("notice", ""),
                    )
                }?.refreshIfNeeded(DailyMissionCatalog.currentDayKey()) ?: BlackMarketState().refreshIfNeeded(DailyMissionCatalog.currentDayKey()),
                bigBikePartsByBike = buildMap {
                    json.optJSONObject("bigBikeParts")?.let { o ->
                        o.keys().forEach { bk ->
                            val pm = mutableMapOf<String, Int>()
                            o.optJSONObject(bk)?.let { po -> po.keys().forEach { pk -> pm[pk] = po.optInt(pk, 0) } }
                            put(bk, pm)
                        }
                    }
                },
                jockeyTransfer = json.optJSONObject("jockeyTransfer")?.let { o ->
                    val sec = o.optJSONObject("second")?.let { so ->
                        ContractedJockey(
                            id = so.optString("id"),
                            name = so.optString("name"),
                            skillRating = so.optDouble("skill", 0.6).toFloat(),
                            salaryPerCycle = so.optInt("sal", 250),
                            contractRacesLeft = so.optInt("left", 10),
                            trait = JockeyTrait.entries.firstOrNull { it.key == so.optString("trait") } ?: JockeyTrait.BEBEK_ONLY,
                            maxCcAllowed = so.optInt("maxCc", 1000),
                            wins = so.optInt("w", 0),
                            losses = so.optInt("l", 0),
                            morale = so.optInt("mor", 75),
                            fatigue = so.optInt("fat", 0),
                            injuredRacesLeft = so.optInt("inj", 0),
                            unusedRaces = so.optInt("unused", 0),
                            lateSalaryCount = so.optInt("late", 0),
                            duoBond = so.optInt("bond", 20),
                            helmetHex = so.optLong("hHex", 0xFF38BDF8),
                            shirtHex = so.optLong("sHex", 0xFF0284C7),
                        )
                    }
                    val rel = mutableSetOf<String>()
                    o.optJSONArray("released")?.let { arr -> for (i in 0 until arr.length()) rel.add(arr.optString(i)) }
                    val rvs = mutableMapOf<String, Int>()
                    o.optJSONObject("rvs")?.let { ro -> ro.keys().forEach { k -> rvs[k] = ro.optInt(k, 0) } }
                    val offer = o.optJSONObject("offer")?.let { oo ->
                        IncomingTransferOffer(oo.optString("tid"), oo.optString("name"), oo.optString("team"), oo.optInt("coins", 2000), oo.optInt("raise", 150))
                    }
                    val dism = mutableSetOf<String>()
                    o.optJSONArray("dismSelf")?.let { arr -> for (i in 0 until arr.length()) dism.add(arr.optString(i)) }
                    JockeyTransferState(
                        secondJockey = sec,
                        releasedOrSoldIds = rel,
                        racesVsCandidate = rvs,
                        pendingOffer = offer,
                        selfOfferCandidateId = o.optString("selfOffer", "").takeIf { it.isNotBlank() },
                        dismissedSelfOfferIds = dism,
                        permJealousy = o.optInt("jeal", 0),
                        duoChemistry = o.optInt("duo", 15),
                        permUsesRecent = o.optInt("pUse", 0),
                        secondUsesRecent = o.optInt("sUse", 0),
                        lastMessage = o.optString("msg", ""),
                    )
                } ?: JockeyTransferState(),
                customOrders = buildList {
                    json.optJSONArray("customOrders")?.let { arr ->
                        for (i in 0 until arr.length()) {
                            arr.optJSONObject(i)?.let { co ->
                                add(
                                    CustomWorkshopOrder(
                                        id = co.optString("id"),
                                        customerName = co.optString("cust", "Pelanggan"),
                                        bikeId = co.optString("bike", "beat_karbu"),
                                        goal = CustomOrderGoal.entries.firstOrNull { it.key == co.optString("goal") } ?: CustomOrderGoal.SNAPPY_ECONOMY,
                                        difficulty = CustomOrderDifficulty.entries.firstOrNull { it.name == co.optString("diff") } ?: CustomOrderDifficulty.BIASA,
                                        budgetCoins = co.optInt("budget", 1200),
                                        racesLeft = co.optInt("left", 2),
                                        isDisguisedRival = co.optBoolean("rival", false),
                                        isRegularCustomer = co.optBoolean("reg", false),
                                        helperAssigned = co.optString("helper", "").takeIf { it.isNotBlank() },
                                        lastFeedback = co.optString("fb", ""),
                                    )
                                )
                            }
                        }
                    }
                },
                balancing = json.optJSONObject("balancing")?.let { o ->
                    val rMem = mutableMapOf<String, RivalMemoryEntry>()
                    o.optJSONObject("rmem")?.let { mo ->
                        mo.keys().forEach { k ->
                            mo.optJSONObject(k)?.let { e ->
                                rMem[k] = RivalMemoryEntry(e.optInt("w", 0), e.optInt("l", 0), e.optString("cnt", "balanced"), e.optInt("gr", 0), e.optString("fx", ""))
                            }
                        }
                    }
                    BalancingState(
                        driverWinStreak = o.optInt("ws", 0),
                        driverLoseStreak = o.optInt("ls", 0),
                        rivalMemory = rMem,
                        newcomerPendingName = o.optString("newName", "").takeIf { it.isNotBlank() },
                        newcomerPendingBikeId = o.optString("newBike", "").takeIf { it.isNotBlank() },
                        rejectedOrdersStreak = o.optInt("rejOrd", 0),
                        rakaMechanicSkill = o.optInt("rMech", 1),
                        rakaWins = o.optInt("rWin", 0),
                        rakaLosses = o.optInt("rLoss", 0),
                        rakaFatigue = o.optInt("rFat", 0),
                        rakaInjuredRacesLeft = o.optInt("rInj", 0),
                        rakaLastMode = o.optString("rMode", "-"),
                        rakaUnusedStreak = o.optInt("rUn", 0),
                        manualShiftMode = o.optBoolean("manShift", false),
                    )
                } ?: BalancingState(),
                v7 = json.optJSONObject("v7")?.let { vo ->
                    val mRec = mutableMapOf<String, ModeRecord>()
                    vo.optJSONObject("recs")?.let { ro ->
                        ro.keys().forEach { k ->
                            ro.optJSONObject(k)?.let { mo ->
                                mRec[k] = ModeRecord(mo.optInt("p", 0), mo.optInt("w", 0), mo.optString("b", "-"), mo.optInt("s", 0))
                            }
                        }
                    }
                    val titles = mutableSetOf<String>()
                    vo.optJSONArray("titles")?.let { arr -> for (i in 0 until arr.length()) titles.add(arr.optString(i)) }
                    val ridden = mutableSetOf<String>()
                    vo.optJSONArray("ridden")?.let { arr -> for (i in 0 until arr.length()) ridden.add(arr.optString(i)) }
                    val smObj = vo.optJSONObject("sm")
                    val tkObj = vo.optJSONObject("tk")
                    val brObj = vo.optJSONObject("br")
                    val stObj = vo.optJSONObject("st")
                    val t3Obj = vo.optJSONObject("t3")
                    val comboWins = mutableMapOf<String, Int>()
                    t3Obj?.optJSONObject("combos")?.let { co -> co.keys().forEach { k -> comboWins[k] = co.optInt(k, 0) } }
                    val topFin = mutableMapOf<String, Int>()
                    t3Obj?.optJSONObject("tops")?.let { co -> co.keys().forEach { k -> topFin[k] = co.optInt(k, 0) } }
                    val champBikes = mutableSetOf<String>()
                    stObj?.optJSONArray("bikes")?.let { arr -> for (i in 0 until arr.length()) champBikes.add(arr.optString(i)) }
                    ExpansionV7State(
                        purchasedLicenseLevel = vo.optInt("lic", 0),
                        testRiddenBikeIds = ridden,
                        rakaBigBikeExp = vo.optInt("rakaExp", 0),
                        rakaFirstBigBikeDone = vo.optBoolean("rakaFirst", false),
                        modeRecords = mRec,
                        unlockedTitles = titles,
                        trackKing = TrackKingState(
                            bestWave = tkObj?.optInt("best", 0) ?: 0,
                            holderName = tkObj?.optString("holder", "Belum Ada") ?: "Belum Ada",
                            stolenByRival = tkObj?.optBoolean("stolen", false) ?: false,
                        ),
                        bracket = Bracket16State(
                            championCount = brObj?.optInt("champs", 0) ?: 0,
                        ),
                        specTourney = SpecTourneyState(
                            championCount = stObj?.optInt("champs", 0) ?: 0,
                            championBikeIds = champBikes,
                        ),
                        team3v3 = Team3v3Config(
                            comboWins = comboWins,
                            topFinisherCounts = topFin,
                        ),
                        smuggled = SmuggledChaosState(
                            wins = smObj?.optInt("w", 0) ?: 0,
                            plays = smObj?.optInt("p", 0) ?: 0,
                            bestTopSpeedKmh = smObj?.optInt("top", 0) ?: 0,
                            strongestBeatenName = smObj?.optString("best", "-") ?: "-",
                        ),
                    )
                } ?: ExpansionV7State(),
                mechanicDuel = mdState,
                jockeyDuel = jdState,
                directRecords = directRecMap,
                jockeyRaceStreak = json.optInt("jockeyRaceStreak", 0),
                jockeyUnusedStreak = json.optInt("jockeyUnusedStreak", 0),
                wins = json.optInt("wins", 0).coerceAtLeast(0),
                losses = json.optInt("losses", 0).coerceAtLeast(0),
                muted = json.optBoolean("muted", false),
            )
        }.getOrDefault(freshDefault())
    }

    private fun freshDefault(): SavedProgress {
        val today = DailyMissionCatalog.currentDayKey()
        return SavedProgress(
            usedMarketListings = UsedMarketGenerator.generateListings(),
            dailyMissionDayKey = today,
            ownedWorkshop = OwnedWorkshopState(activeJobs = WorkshopCatalog.initialJobs(1)),
            partsMarket = PartsMarketCatalog.refreshForDay(today, null),
        )
    }

    fun save(progress: SavedProgress) {
        val json = JSONObject()
        json.put("coins", progress.coins)
        json.put("selectedBikeId", progress.selectedBikeId)
        json.put("selectedDistanceKey", progress.selectedDistanceKey)
        json.put("weatherSelectionKey", progress.weatherSelectionKey)
        json.put("teamName", progress.teamName)
        json.put("selectedMechanicId", progress.selectedMechanicId)
        json.put("selectedJockeyId", progress.selectedJockeyId)
        json.put("selectedSponsorId", progress.selectedSponsorId)
        json.put("dailyMissionDayKey", progress.dailyMissionDayKey)
        json.put("careerUnlockedChapter", progress.careerUnlockedChapter)
        json.put("tournamentWins", progress.tournamentWins)
        json.put("wins", progress.wins)
        json.put("losses", progress.losses)
        json.put("muted", progress.muted)

        json.put("ownedBikeIds", JSONArray().apply { progress.ownedBikeIds.forEach { put(it) } })
        json.put("unlockedWetTireBikes", JSONArray().apply { progress.unlockedWetTireBikes.forEach { put(it) } })
        json.put("careerClearedStageIds", JSONArray().apply { progress.careerClearedStageIds.forEach { put(it) } })
        json.put("ownedMechanicIds", JSONArray().apply { progress.ownedMechanicIds.forEach { put(it) } })
        json.put("ownedJockeyIds", JSONArray().apply { progress.ownedJockeyIds.forEach { put(it) } })
        json.put("dailyMissionClaimedIds", JSONArray().apply { progress.dailyMissionClaimedIds.forEach { put(it) } })

        json.put("selectedColorByBike", JSONObject().apply {
            progress.selectedColorByBike.forEach { (k, v) -> put(k, v) }
        })
        json.put("equippedTireByBike", JSONObject().apply {
            progress.equippedTireByBike.forEach { (k, v) -> put(k, v.key) }
        })
        json.put("swappedEngineByBike", JSONObject().apply {
            progress.swappedEngineByBike.forEach { (k, v) -> put(k, v) }
        })
        json.put("conditionByBike", JSONObject().apply {
            progress.conditionByBike.forEach { (k, v) -> put(k, v.key) }
        })
        json.put("equippedFuelByBike", JSONObject().apply {
            progress.equippedFuelByBike.forEach { (k, v) -> put(k, v.key) }
        })
        json.put("fuelRacesRemaining", JSONObject().apply {
            progress.fuelRacesRemaining.forEach { (k, v) -> put(k, v) }
        })
        json.put("dailyMissionProgress", JSONObject().apply {
            progress.dailyMissionProgress.forEach { (k, v) -> put(k, v) }
        })

        json.put("usedMarketListings", JSONArray().apply {
            progress.usedMarketListings.forEach { item ->
                put(JSONObject().apply {
                    put("id", item.id)
                    put("bikeId", item.bikeId)
                    put("condition", item.condition.key)
                    put("colorIndex", item.colorIndex)
                    put("askPrice", item.askPrice)
                    put("note", item.note)
                })
            }
        })

        json.put("upgradesByBike", JSONObject().apply {
            progress.upgradesByBike.forEach { (bikeId, up) ->
                put(bikeId, JSONObject().apply {
                    put("engineSpecTier", up.engineSpecTier)
                    put("parts", JSONObject().apply {
                        up.partLevels.forEach { (pk, lvl) -> put(pk, lvl) }
                    })
                })
            }
        })

        json.put("tuningByBike", JSONObject().apply {
            progress.tuningByBike.forEach { (bikeId, t) ->
                put(bikeId, JSONObject().apply {
                    put("roller", t.rollerWeightG.toDouble())
                    put("spring", t.cvtSpringRpm)
                    put("front", t.frontSprocket)
                    put("rear", t.rearSprocket)
                    put("psi", t.tirePsi)
                    put("rpmLimit", t.targetRpmLimit)
                    put("carbAfr", t.carbAfrSetting)
                })
            }
        })

        json.put("customByBike", JSONObject().apply {
            progress.customByBike.forEach { (bikeId, c) ->
                put(bikeId, JSONObject().apply {
                    put("decal", c.decal.key)
                    put("seat", c.seatColor.key)
                    put("mirrors", c.showMirrors)
                    put("rim", c.rimOverride.key)
                    put("exhaust", c.exhaustOverride.key)
                    if (c.customPaintHex != null) put("customPaintHex", c.customPaintHex)
                    if (c.customRimColorHex != null) put("customRimColorHex", c.customRimColorHex)
                    put("tireWidth", c.tireWidthStyle.key)
                    put("exhaustBrand", c.exhaustBrand.key)
                })
            }
        })

        json.put("selectedTrackVenueKey", progress.selectedTrackVenueKey)
        json.put("jockeyControlModeKey", progress.jockeyControlModeKey)
        json.put("selectedRentalJockeyId", progress.selectedRentalJockeyId)
        json.put("oilConditionByBike", JSONObject().apply {
            progress.oilConditionByBike.forEach { (k, v) -> put(k, v) }
        })
        json.put("ownedExhaustBrands", JSONArray().apply {
            progress.ownedExhaustBrands.forEach { put(it) }
        })
        json.put("unlockedRarePartIds", JSONArray().apply {
            progress.unlockedRarePartIds.forEach { put(it) }
        })
        json.put("equippedRarePartsByBike", JSONObject().apply {
            progress.equippedRarePartsByBike.forEach { (bikeId, set) ->
                put(bikeId, JSONArray().apply { set.forEach { put(it) } })
            }
        })
        json.put("defeatedRivalIds", JSONArray().apply {
            progress.defeatedRivalIds.forEach { put(it) }
        })
        progress.permanentJockey?.let { pj ->
            json.put("permanentJockey", JSONObject().apply {
                put("id", pj.candidateId)
                put("level", pj.level)
                put("wins", pj.wins)
                put("morale", pj.morale)
                put("weightKg", pj.weightKg)
                put("trainedBonus", pj.trainedBonus.toDouble())
            })
        }

        json.put("bestTimesByBikeAndDistance", JSONObject().apply {
            progress.bestTimesByBikeAndDistance.forEach { (k, v) -> put(k, v.toDouble()) }
        })

        json.put("ghostByBikeAndDistance", JSONObject().apply {
            progress.ghostByBikeAndDistance.forEach { (k, g) ->
                put(k, JSONObject().apply {
                    put("bikeId", g.bikeId)
                    put("distanceKey", g.distanceKey)
                    put("timeSec", g.timeSec.toDouble())
                    put("frames", JSONArray().apply {
                        g.frames.forEach { f ->
                            put(JSONObject().apply {
                                put("t", f.t.toDouble())
                                put("d", f.d.toDouble())
                                put("w", f.wheelie.toDouble())
                                put("g", f.gear)
                            })
                        }
                    })
                })
            }
        })

        progress.activeTournament?.let { tour ->
            json.put("activeTournament", JSONObject().apply {
                put("round", tour.roundIndex)
                put("wonChamps", tour.wonChampionships)
                put("eliminated", tour.isEliminated)
                put("champion", tour.isChampion)
                put("rivals", JSONArray().apply { tour.activeRivalIds.forEach { put(it) } })
            })
        }

        // Save all 15 new features
        json.put("ownedWorkshop", JSONObject().apply {
            val ow = progress.ownedWorkshop
            put("level", ow.level)
            put("stock", ow.stockParts)
            put("done", ow.totalJobsDone)
            put("earned", ow.totalEarnedCoins)
            put("jockeyHelp", ow.jockeyHelping)
            put("staff", JSONArray().apply { ow.hiredStaffIds.forEach { put(it) } })
            put("jobs", JSONArray().apply {
                ow.activeJobs.forEach { j ->
                    put(JSONObject().apply {
                        put("id", j.id); put("cust", j.customerName); put("bikeId", j.bikeId)
                        put("type", j.jobType.name); put("pay", j.payoutCoins); put("prog", j.progress); put("note", j.note)
                    })
                }
            })
        })
        json.put("leagueSeason", JSONObject().apply {
            val ls = progress.leagueSeason
            put("season", ls.seasonNumber); put("round", ls.currentRound); put("trophies", ls.trophiesWon); put("lastSum", ls.lastSummary)
            put("entries", JSONArray().apply {
                ls.entries.forEach { e ->
                    put(JSONObject().apply {
                        put("id", e.id); put("name", e.name); put("bikeId", e.bikeId)
                        put("pts", e.points); put("isP", e.isPlayer); put("isJ", e.isJockey)
                    })
                }
            })
        })
        progress.activeSponsorContract?.let { sc ->
            json.put("activeSponsorContract", JSONObject().apply {
                put("id", sc.contractId); put("prog", sc.progress); put("used", sc.racesUsed); put("lvl", sc.level)
            })
        }
        json.put("storyMode", JSONObject().apply {
            put("unlocked", progress.storyMode.unlockedChapter)
            put("cleared", JSONArray().apply { progress.storyMode.clearedChapters.forEach { put(it) } })
            put("branches", JSONObject().apply { progress.storyMode.chosenBranchByChapter.forEach { (k, v) -> put(k.toString(), v) } })
        })
        json.put("frameModByBike", JSONObject().apply {
            progress.frameModByBike.forEach { (bikeId, f) ->
                put(bikeId, JSONObject().apply {
                    put("cut", f.frameCut.toDouble()); put("arm", f.swingArmStretch.toDouble())
                    put("fork", f.forkAngleDeg.toDouble()); put("seat", f.seatOffsetY.toDouble())
                    put("bar", f.handleOffsetY.toDouble()); put("cracked", f.isCracked)
                })
            }
        })
        json.put("ecuMapsBySlot", JSONObject().apply {
            progress.ecuMapsBySlot.forEach { (slot, c) ->
                put(slot, JSONObject().apply {
                    put("fl", c.fuelLow); put("fm", c.fuelMid); put("fh", c.fuelHigh)
                    put("il", c.ignLow); put("im", c.ignMid); put("ih", c.ignHigh)
                })
            }
        })
        json.put("activeEcuMapSlotKey", progress.activeEcuMapSlotKey)
        json.put("partsMarket", JSONObject().apply {
            val pm = progress.partsMarket
            put("day", pm.dayKey)
            put("today", JSONObject().apply { pm.todayPrices.forEach { (k, v) -> put(k, v) } })
            put("yesterday", JSONObject().apply { pm.yesterdayPrices.forEach { (k, v) -> put(k, v) } })
            put("inv", JSONObject().apply { pm.inventory.forEach { (k, v) -> put(k, v) } })
            pm.rareOffer?.let { r ->
                put("rare", JSONObject().apply {
                    put("id", r.id); put("rpId", r.rarePartId); put("ask", r.askPrice)
                    put("min", r.minAcceptPrice); put("anger", r.sellerAnger); put("note", r.note)
                })
            }
        })
        json.put("weekendEvent", JSONObject().apply {
            put("day", progress.weekendEvent.inGameDay)
            put("wins", progress.weekendEvent.eventWins)
            put("note", progress.weekendEvent.lastRewardNote)
        })
        json.put("fullTeamMembers", JSONArray().apply {
            progress.fullTeamMembers.forEach { m ->
                put(JSONObject().apply {
                    put("id", m.id); put("name", m.name); put("role", m.role.name); put("trait", m.trait)
                    put("skill", m.skill.toDouble()); put("sal", m.salaryPerRace); put("morale", m.morale)
                    put("cost", m.hireCost); put("lvl", m.level); put("permOrig", m.isPermanentOriginal)
                })
            }
        })
        json.put("livingJockey", JSONObject().apply {
            val lj = progress.livingJockey
            put("wallet", lj.walletCoins)
            if (lj.assignedPlayerBikeId != null) put("assigned", lj.assignedPlayerBikeId)
            put("ownedBikes", JSONArray().apply { lj.ownedBikeIds.forEach { put(it) } })
            put("goal", lj.savingsGoalCoins)
            put("logs", JSONArray().apply { lj.newsLog.take(12).forEach { put(it) } })
            put("refusals", lj.refusalCount)
            put("ride", lj.rideMode.key)
            put("fatigue", lj.fatigue)
            lj.activeRequest?.let { r ->
                put("req", JSONObject().apply {
                    put("id", r.id); put("title", r.title); put("detail", r.detail)
                    put("cost", r.costCoins); put("morale", r.rewardMorale)
                    if (r.targetBikeId != null) put("bikeId", r.targetBikeId)
                    put("age", r.ageRaces)
                })
            }
            put("tune", JSONObject().apply {
                put("name", lj.tuningStyle.name); put("afr", lj.tuningStyle.carbAfr)
                put("fr", lj.tuningStyle.frontSprocket); put("rr", lj.tuningStyle.rearSprocket)
                put("paint", lj.tuningStyle.paintHex); put("rim", lj.tuningStyle.rimHex)
            })
        })
        json.put("restorationStageByBike", JSONObject().apply {
            progress.restorationStageByBike.forEach { (k, v) -> put(k, v) }
        })
        json.put("basecamp", JSONObject().apply {
            put("level", progress.basecamp.level); put("wall", progress.basecamp.wallColorHex)
            put("banner", progress.basecamp.bannerText); put("trophies", progress.basecamp.trophiesCount)
        })
        json.put("touring", JSONObject().apply {
            put("city", progress.touring.currentCityId)
            put("unlocked", JSONArray().apply { progress.touring.unlockedCityIds.forEach { put(it) } })
            put("kings", JSONArray().apply { progress.touring.defeatedKingCityIds.forEach { put(it) } })
            put("fuel", progress.touring.fuelPercent)
            put("msg", progress.touring.eventMessage)
        })

        // Save 10 new rivalry/world/event features
        json.put("rivalWorkshop", JSONObject().apply {
            val rw = progress.rivalWorkshop
            put("owner", rw.ownerName); put("name", rw.workshopName)
            put("pRep", rw.playerReputation); put("rRep", rw.rivalReputation)
            put("pClosed", rw.playerClosedRacesLeft); put("rClosed", rw.rivalClosedRacesLeft)
            put("badStock", rw.badPartStock); put("gossip", rw.lastGossip)
            put("cd", rw.duelCooldownRaces); put("pw", rw.playerWinsVsRival); put("rw", rw.rivalWinsVsPlayer)
            rw.pendingBadOffer?.let { b ->
                put("badOffer", JSONObject().apply {
                    put("id", b.id); put("title", b.title); put("price", b.price); put("stock", b.stockGain); put("risk", b.defectRisk.toDouble())
                })
            }
        })
        json.put("rarePartTips", JSONObject().apply {
            val rt = progress.rarePartTips
            put("msg", rt.lastMessage); put("found", rt.foundCount); put("zonk", rt.zonkCount)
            put("tips", JSONArray().apply {
                rt.activeTips.forEach { t ->
                    put(JSONObject().apply {
                        put("id", t.id); put("src", t.source.name); put("city", t.cityId); put("target", t.targetName)
                        if (t.rarePartId != null) put("rpId", t.rarePartId)
                        if (t.junkerBikeId != null) put("jkId", t.junkerBikeId)
                        put("price", t.tipPrice); put("rel", t.reliabilityPercent); put("real", t.isReal)
                        put("bought", t.bought); put("left", t.racesLeft); put("jw", t.jockeyWantsIt)
                    })
                }
            })
        })
        json.put("nightMarket", JSONObject().apply {
            val nm = progress.nightMarket
            put("spot", nm.spotIndex); put("move", nm.daysUntilMove); put("night", nm.isNight)
            put("cut", nm.rivalStallPriceCut.toDouble()); put("snack", nm.jockeyAskedSnack); put("mini", nm.lastMiniGameResult)
            put("gear", JSONArray().apply { nm.unlockedGearIds.forEach { put(it) } })
        })
        json.put("rookie", JSONObject().apply {
            val rk = progress.rookie
            put("active", rk.active); put("name", rk.name); put("trait", rk.trait)
            put("bike", rk.bikeId); put("dream", rk.dreamBikeId); put("lvl", rk.level); put("xp", rk.xp)
            put("morale", rk.morale); put("loyalty", rk.loyalty); put("stage", rk.stageStep)
            if (rk.loanedBikeId != null) put("loan", rk.loanedBikeId)
            put("neglect", rk.neglectedRaces); put("ws", rk.workingAtWorkshop); put("jbiz", rk.workingAtJockeyBiz)
            put("jealous", rk.jockeyJealousy); put("note", rk.lastNote)
        })
        json.put("jockeyBusiness", JSONObject().apply {
            val jb = progress.jockeyBusiness
            put("type", jb.type.key); put("name", jb.businessName); put("city", jb.cityId)
            put("cap", jb.capitalCoins); put("inv", jb.playerInvestedCoins); put("profit", jb.lastCycleProfit)
            put("share", jb.totalPlayerSharePaid); put("status", jb.status.key); put("cycles", jb.cyclesRun)
            put("busy", jb.busyRefusingRide); put("rookie", jb.hiredRookie)
        })
        json.put("mechanicDuel", JSONObject().apply {
            val md = progress.mechanicDuel
            put("pending", md.activeOfferPending); put("wager", md.wagerCoins); put("style", md.rivalStyle.key)
            put("bike", md.bikeId); put("budget", md.budgetCoins); put("wins", md.wins); put("losses", md.losses)
            put("declines", md.declineStreak); put("last", md.lastResultNote); put("jComment", md.lastJockeyComment); put("cd", md.cooldownRaces)
        })
        json.put("jockeyDuel", JSONObject().apply {
            val jd = progress.jockeyDuel
            put("pending", jd.pendingChallenge); put("opp", jd.opponentName); put("bike", jd.opponentBikeId)
            put("pers", jd.opponentPersonality.key); put("wager", jd.wagerCoins); put("wins", jd.wins); put("losses", jd.losses)
            put("lastOpp", jd.lastOpponentName); put("inj", jd.injuredRacesLeft); put("rematch", jd.rematchRequested)
            put("src", jd.triggerSource); put("cd", jd.cooldownRaces)
        })
        json.put("directRecords", JSONObject().apply {
            progress.directRecords.forEach { (k, v) ->
                put(k, JSONObject().apply { put("w", v.wins); put("l", v.losses) })
            }
        })
        json.put("jockeyRaceStreak", progress.jockeyRaceStreak)
        json.put("jockeyUnusedStreak", progress.jockeyUnusedStreak)

        // Save 6th big update fields
        json.put("blackMarket", JSONObject().apply {
            val bm = progress.blackMarket
            put("day", bm.dayKey); put("sbAvail", bm.superbikeAvailableToday)
            put("sbRival", bm.superbikeBoughtByRival); put("rivalNote", bm.rivalPurchasedNote); put("notice", bm.lastNotice)
            put("prices", JSONObject().apply { bm.priceMultipliers.forEach { (k, v) -> put(k, v.toDouble()) } })
            put("stock", JSONObject().apply { bm.stockByItem.forEach { (k, v) -> put(k, v) } })
            put("owned", JSONArray().apply { bm.ownedItemIds.forEach { put(it) } })
            put("eq", JSONObject().apply {
                bm.equippedItemsByBike.forEach { (bk, s) -> put(bk, JSONArray().apply { s.forEach { put(it) } }) }
            })
            put("boosters", JSONObject().apply { bm.oneRaceBoosterIds.forEach { (k, v) -> put(k, v) } })
            put("impound", JSONArray().apply { bm.impoundedBikeIds.forEach { put(it) } })
        })
        json.put("bigBikeParts", JSONObject().apply {
            progress.bigBikePartsByBike.forEach { (bk, pm) ->
                put(bk, JSONObject().apply { pm.forEach { (pk, lvl) -> put(pk, lvl) } })
            }
        })
        json.put("jockeyTransfer", JSONObject().apply {
            val jt = progress.jockeyTransfer
            jt.secondJockey?.let { sj ->
                put("second", JSONObject().apply {
                    put("id", sj.id); put("name", sj.name); put("skill", sj.skillRating.toDouble())
                    put("sal", sj.salaryPerCycle); put("left", sj.contractRacesLeft); put("trait", sj.trait.key)
                    put("maxCc", sj.maxCcAllowed); put("w", sj.wins); put("l", sj.losses)
                    put("mor", sj.morale); put("fat", sj.fatigue); put("inj", sj.injuredRacesLeft)
                    put("unused", sj.unusedRaces); put("late", sj.lateSalaryCount); put("bond", sj.duoBond)
                    put("hHex", sj.helmetHex); put("sHex", sj.shirtHex)
                })
            }
            put("released", JSONArray().apply { jt.releasedOrSoldIds.forEach { put(it) } })
            put("rvs", JSONObject().apply { jt.racesVsCandidate.forEach { (k, v) -> put(k, v) } })
            jt.pendingOffer?.let { oo ->
                put("offer", JSONObject().apply {
                    put("tid", oo.targetJockeyId); put("name", oo.targetName); put("team", oo.buyerTeam)
                    put("coins", oo.offerCoins); put("raise", oo.keepSalaryRaise)
                })
            }
            if (jt.selfOfferCandidateId != null) put("selfOffer", jt.selfOfferCandidateId)
            put("dismSelf", JSONArray().apply { jt.dismissedSelfOfferIds.forEach { put(it) } })
            put("jeal", jt.permJealousy); put("duo", jt.duoChemistry)
            put("pUse", jt.permUsesRecent); put("sUse", jt.secondUsesRecent); put("msg", jt.lastMessage)
        })
        json.put("customOrders", JSONArray().apply {
            progress.customOrders.forEach { co ->
                put(JSONObject().apply {
                    put("id", co.id); put("cust", co.customerName); put("bike", co.bikeId)
                    put("goal", co.goal.key); put("diff", co.difficulty.name); put("budget", co.budgetCoins)
                    put("left", co.racesLeft); put("rival", co.isDisguisedRival); put("reg", co.isRegularCustomer)
                    if (co.helperAssigned != null) put("helper", co.helperAssigned); put("fb", co.lastFeedback)
                })
            }
        })
        json.put("balancing", JSONObject().apply {
            val bl = progress.balancing
            put("ws", bl.driverWinStreak); put("ls", bl.driverLoseStreak)
            put("rmem", JSONObject().apply {
                bl.rivalMemory.forEach { (k, v) ->
                    put(k, JSONObject().apply { put("w", v.winsVsPlayer); put("l", v.lossesVsPlayer); put("cnt", v.preferredCounter); put("gr", v.grudgeLevel); put("fx", v.flexNote) })
                }
            })
            if (bl.newcomerPendingName != null) put("newName", bl.newcomerPendingName)
            if (bl.newcomerPendingBikeId != null) put("newBike", bl.newcomerPendingBikeId)
            put("rejOrd", bl.rejectedOrdersStreak); put("rMech", bl.rakaMechanicSkill)
            put("rWin", bl.rakaWins); put("rLoss", bl.rakaLosses); put("rFat", bl.rakaFatigue)
            put("rInj", bl.rakaInjuredRacesLeft); put("rMode", bl.rakaLastMode); put("rUn", bl.rakaUnusedStreak)
            put("manShift", bl.manualShiftMode)
        })
        json.put("v7", JSONObject().apply {
            val v = progress.v7
            put("lic", v.purchasedLicenseLevel)
            put("ridden", JSONArray().apply { v.testRiddenBikeIds.forEach { put(it) } })
            put("rakaExp", v.rakaBigBikeExp)
            put("rakaFirst", v.rakaFirstBigBikeDone)
            put("titles", JSONArray().apply { v.unlockedTitles.forEach { put(it) } })
            put("recs", JSONObject().apply {
                v.modeRecords.forEach { (k, r) ->
                    put(k, JSONObject().apply { put("p", r.plays); put("w", r.wins); put("b", r.bestLabel); put("s", r.bestScore) })
                }
            })
            put("tk", JSONObject().apply {
                put("best", v.trackKing.bestWave); put("holder", v.trackKing.holderName); put("stolen", v.trackKing.stolenByRival)
            })
            put("br", JSONObject().apply { put("champs", v.bracket.championCount) })
            put("st", JSONObject().apply {
                put("champs", v.specTourney.championCount)
                put("bikes", JSONArray().apply { v.specTourney.championBikeIds.forEach { put(it) } })
            })
            put("t3", JSONObject().apply {
                put("combos", JSONObject().apply { v.team3v3.comboWins.forEach { (k, c) -> put(k, c) } })
                put("tops", JSONObject().apply { v.team3v3.topFinisherCounts.forEach { (k, c) -> put(k, c) } })
            })
            put("sm", JSONObject().apply {
                put("w", v.smuggled.wins); put("p", v.smuggled.plays)
                put("top", v.smuggled.bestTopSpeedKmh); put("best", v.smuggled.strongestBeatenName)
            })
        })

        prefs.edit().putString(KEY_SAVE, json.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "balap_malam_save_v1"
        private const val KEY_SAVE = "progress_json"
    }
}
