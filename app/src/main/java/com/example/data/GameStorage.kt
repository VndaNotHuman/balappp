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
                wins = json.optInt("wins", 0).coerceAtLeast(0),
                losses = json.optInt("losses", 0).coerceAtLeast(0),
                muted = json.optBoolean("muted", false),
            )
        }.getOrDefault(freshDefault())
    }

    private fun freshDefault(): SavedProgress = SavedProgress(
        usedMarketListings = UsedMarketGenerator.generateListings(),
        dailyMissionDayKey = DailyMissionCatalog.currentDayKey(),
    )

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

        prefs.edit().putString(KEY_SAVE, json.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "balap_malam_save_v1"
        private const val KEY_SAVE = "progress_json"
    }
}
