package com.example.data

import kotlin.random.Random

// ─────────────────────────────────────────────────────────────────────────────
// UPDATE V7: 11 NEW MODES, RECORDS, TITLES, SIMPLIFIED LICENSES, RAKA MOGE EXP
// ─────────────────────────────────────────────────────────────────────────────

data class ModeRecord(
    val plays: Int = 0,
    val wins: Int = 0,
    val bestLabel: String = "-",
    val bestScore: Int = 0,
) {
    fun shortText(): String = if (plays == 0) "Belum dimainkan" else "$plays main • $wins menang • Terbaik: $bestLabel"
}

enum class TeamTacticOrder(val key: String, val label: String, val shortLabel: String) {
    NONE("none", "Bebas", "BEBAS"),
    HOLD_POS("hold", "Jaga Posisi", "JAGA POS"),
    OPEN_LANE("open", "Buka Jalan", "BUKA JALAN"),
    PRESS_ACE("press", "Pepet Lawan Kuat", "PEPET ACE"),
    NO_PASS_MATE("team", "Jangan Salip Teman", "NO SALIP"),
}

enum class SpecBikeClass(val key: String, val label: String) {
    BEBEK("bebek", "Bebek"),
    MATIC("matic", "Matic"),
    TWO_STROKE("2tak", "2-Tak"),
    MOGE("moge", "Motor Gede"),
    RANDOM("acak", "Acak (+Hadiah)"),
}

enum class RandomBikeTheme(val key: String, val label: String) {
    MIX("campur", "Campuran Adil"),
    ALL_SMUGGLED("selundupan", "Semua Selundupan"),
    ALL_TWO_STROKE("2tak", "Semua 2-Tak"),
    ALL_BIG("moge", "Semua Motor Gede"),
    ALL_BEBEK("bebek", "Semua Bebek"),
}

enum class RainForecast(val key: String, val label: String, val intensity: Float, val rewardMult: Float) {
    DRIZZLE("gerimis", "Gerimis Malam", 0.45f, 1.25f),
    HEAVY("deras", "Hujan Deras", 0.78f, 1.45f),
    STORM("badai", "Badai Petir!", 1.0f, 1.70f),
}

enum class V7DriverSlot(val key: String, val label: String) {
    SELF("self", "Kamu"),
    PERMANENT("perm", "Joki Permanen"),
    SECOND("second", "Joki Kedua"),
    ROOKIE("raka", "Raka"),
}

data class V7SlotAssignment(
    val driver: V7DriverSlot = V7DriverSlot.SELF,
    val bikeId: String = "beat_karbu",
    val isLoaner: Boolean = false,
)

// ── #3 Estafet Tim 3 Leg ────────────────────────────────────────────────────
data class RelayRunState(
    val active: Boolean = false,
    val isBigClass: Boolean = false,
    val currentLeg: Int = 0, // 0, 1, 2
    val legs: List<V7SlotAssignment> = listOf(
        V7SlotAssignment(V7DriverSlot.ROOKIE, "beat_karbu"),
        V7SlotAssignment(V7DriverSlot.SELF, "beat_karbu"),
        V7SlotAssignment(V7DriverSlot.PERMANENT, "beat_karbu"),
    ),
    val enemyNames: List<String> = emptyList(),
    val enemyBikeIds: List<String> = emptyList(),
    val enemyTeamName: String = "Bengkel Rival",
    val carryGapSec: Float = 0f, // positive = player ahead, negative = player behind
    val legSummaries: List<String> = emptyList(),
    val totalRewardCoins: Int = 0,
    val lastLoserDriver: String = "",
)

// ── #5 Raja Trek (Endless Survival) ──────────────────────────────────────────
data class TrackKingChallenger(
    val wave: Int,
    val name: String,
    val origin: String,
    val bikeId: String,
    val threatLabel: String,
    val skillMult: Float,
    val rewardCoins: Int,
)

data class TrackKingState(
    val active: Boolean = false,
    val wave: Int = 1,
    val bankedCoins: Int = 0,
    val wearHeatCarry: Float = 0f,
    val oilCarryPct: Int = 100,
    val driverFatigueCarry: Int = 0,
    val bestWave: Int = 0,
    val holderName: String = "Belum Ada",
    val holderUsesByDriver: Map<String, Int> = emptyMap(),
    val stolenByRival: Boolean = false,
    val currentChallenger: TrackKingChallenger? = null,
    val selectedDriver: V7DriverSlot = V7DriverSlot.SELF,
    val selectedBikeId: String = "beat_karbu",
    val lastBanner: String = "",
)

// ── #6 Motor Acak ────────────────────────────────────────────────────────────
data class RandomBikeDraw(
    val bikeId: String = "satria_fu",
    val theme: RandomBikeTheme = RandomBikeTheme.MIX,
    val charTraits: List<String> = emptyList(),
    val isUnderdog: Boolean = false,
    val fixedOneThing: Boolean = false,
    val gearOffset: Int = 0, // -2..+2
    val tweakLabel: String = "",
)

// ── #10 Bracket 16 Joki ──────────────────────────────────────────────────────
data class BracketParticipant(
    val id: String,
    val name: String,
    val team: String,
    val bikeId: String,
    val seed: Int,
    val skillMult: Float,
    val isPlayer: Boolean = false,
)

data class BracketMatch(
    val round: Int, // 0=16besar, 1=8besar, 2=semi, 3=final
    val index: Int,
    val p1: BracketParticipant,
    val p2: BracketParticipant,
    val winnerId: String? = null,
)

data class Bracket16State(
    val active: Boolean = false,
    val isSpecEqual: Boolean = false,
    val specBikeId: String = "satria_fu",
    val currentRound: Int = 0, // 0..3
    val eliminatedDriverKeys: Set<String> = emptySet(),
    val participants: List<BracketParticipant> = emptyList(),
    val matches: List<BracketMatch> = emptyList(),
    val carryFatigue: Int = 0,
    val carryOilPct: Int = 100,
    val championCount: Int = 0,
    val lastGossip: String = "",
)

// ── #11 Turnamen Motor Sama Semua ────────────────────────────────────────────
data class SpecTourneyEntry(
    val id: String,
    val name: String,
    val team: String,
    val points: Int = 0,
    val isPlayer: Boolean = false,
    val skillMult: Float = 0.8f,
)

data class SpecTourneyState(
    val active: Boolean = false,
    val selectedClass: SpecBikeClass = SpecBikeClass.RANDOM,
    val bikeId: String = "smuggle_rx_king",
    val round: Int = 0, // 0=Penyisihan, 1=Semifinal, 2=Final
    val entries: List<SpecTourneyEntry> = emptyList(),
    val championCount: Int = 0,
    val championBikeIds: Set<String> = emptySet(),
    val carryFatigue: Int = 0,
    val carryOilPct: Int = 100,
    val lastSummary: String = "",
)

// ── #12 3 vs 3 Config ────────────────────────────────────────────────────────
data class Team3v3Config(
    val slots: List<V7SlotAssignment> = listOf(
        V7SlotAssignment(V7DriverSlot.PERMANENT, "beat_karbu"),
        V7SlotAssignment(V7DriverSlot.SELF, "beat_karbu"),
        V7SlotAssignment(V7DriverSlot.ROOKIE, "beat_karbu"),
    ),
    val enemyTeamName: String = "Geng Bengkel Rival",
    val enemyNames: List<String> = listOf("Boss Rival", "Bima Liar", "Koko Turbo"),
    val enemyBikeIds: List<String> = listOf("satria_fu", "mx_king", "rx_king"),
    val comboWins: Map<String, Int> = emptyMap(),
    val topFinisherCounts: Map<String, Int> = emptyMap(),
)

// ── #15 Mode Selundupan ──────────────────────────────────────────────────────
data class SmuggledChaosState(
    val wins: Int = 0,
    val plays: Int = 0,
    val bestTopSpeedKmh: Int = 0,
    val strongestBeatenName: String = "-",
    val raidPending: Boolean = false,
    val raidBikeId: String? = null,
    val raidFineCoins: Int = 4500,
    val lastNotice: String = "",
) {
    val hasTitleRajaSelundupan: Boolean get() = wins >= 3
}

// ── Combined V7 Persistent State (backwards-compatible in PlayerProgress!) ──
data class ExpansionV7State(
    val purchasedLicenseLevel: Int = 0, // 0, 1 (600-750cc), 2 (900-1000cc)
    val testRiddenBikeIds: Set<String> = emptySet(),
    val rakaBigBikeExp: Int = 0,
    val rakaFirstBigBikeDone: Boolean = false,
    val modeRecords: Map<String, ModeRecord> = emptyMap(),
    val unlockedTitles: Set<String> = emptySet(),
    val relay: RelayRunState = RelayRunState(),
    val trackKing: TrackKingState = TrackKingState(),
    val randomDraw: RandomBikeDraw = RandomBikeDraw(),
    val rainForecast: RainForecast = RainForecast.HEAVY,
    val specClass: SpecBikeClass = SpecBikeClass.RANDOM,
    val specEqualBikeId: String = "smuggle_rx_king",
    val bracket: Bracket16State = Bracket16State(),
    val specTourney: SpecTourneyState = SpecTourneyState(),
    val team3v3: Team3v3Config = Team3v3Config(),
    val smuggled: SmuggledChaosState = SmuggledChaosState(),
) {
    fun recordOf(modeKey: String): ModeRecord = modeRecords[modeKey] ?: ModeRecord()

    fun rakaBigBikeStatus(): String = when {
        rakaBigBikeExp >= 8 -> "Raka udah terbiasa motor gede & selundupan!"
        rakaBigBikeExp >= 3 -> "Raka mulai terbiasa motor gede (${rakaBigBikeExp}/8)"
        rakaBigBikeExp >= 1 -> "Raka masih kaget sama tenaga 1000cc (${rakaBigBikeExp}/8)"
        else -> "Raka udah berani naik semua motor (0/8 exp)"
    }
}

object V7Catalog {
    fun bikeSetupSummary(
        bike: BikeDefinition,
        upgrades: BikeUpgradeState,
        tuning: BikeTuning,
    ): String {
        val tags = mutableListOf<String>()
        if (tuning.rearSprocket >= 41 || bike.baseAccel >= 2.6f) tags.add("galak di awal")
        if (tuning.rearSprocket <= 37 || bike.baseTopSpeedKmh >= 200f) tags.add("napas panjang")
        if (upgrades.engineSpecTier >= 3 || bike.isSmuggled || bike.isBigBike) tags.add("cepat panas")
        if (bike.isTwoStroke) tags.add("2-tak liar")
        if (bike.transmission == TransmissionType.MATIC) tags.add("CVT mulus")
        if (tags.isEmpty()) tags.add("seimbang")
        return tags.take(2).joinToString(" • ")
    }

    fun generateRandomDraw(themeOverride: RandomBikeTheme? = null): RandomBikeDraw {
        val theme = themeOverride ?: if (Random.nextFloat() < 0.35f) {
            RandomBikeTheme.entries.filter { it != RandomBikeTheme.MIX }.random()
        } else {
            RandomBikeTheme.MIX
        }
        val pool = when (theme) {
            RandomBikeTheme.ALL_SMUGGLED -> BikeCatalog.allBikes.filter { BikeCatalog.isSmuggledFamily(it.id) }
            RandomBikeTheme.ALL_TWO_STROKE -> BikeCatalog.allBikes.filter { it.isTwoStroke }
            RandomBikeTheme.ALL_BIG -> BikeCatalog.allBikes.filter { it.isBigBike }
            RandomBikeTheme.ALL_BEBEK -> BikeCatalog.allBikes.filter { !it.isBigBike && it.transmission != TransmissionType.MATIC && !it.isTwoStroke }
            RandomBikeTheme.MIX -> BikeCatalog.allBikes
        }.ifEmpty { BikeCatalog.allBikes }
        val picked = pool.random()
        val traits = buildList {
            if (picked.baseAccel >= 2.4f) add("Galak di awal") else add("Loyo di bawah")
            if (picked.baseTopSpeedKmh >= 185f) add("Napas panjang")
            if (picked.isTwoStroke || picked.isSmuggled) add("Gampang wheelie")
            if (picked.isBigBike || picked.isSmuggled) add("Cepat panas & boros")
        }
        return RandomBikeDraw(
            bikeId = picked.id,
            theme = theme,
            charTraits = traits,
            isUnderdog = Random.nextFloat() < 0.45f,
            fixedOneThing = false,
            gearOffset = listOf(-2, -1, 1, 2).random(),
        )
    }

    fun generateSpecBikeId(specClass: SpecBikeClass): String {
        val pool = when (specClass) {
            SpecBikeClass.BEBEK -> listOf("jupiter_z", "vega_r", "supra_kph", "satria_fu", "mx_king")
            SpecBikeClass.MATIC -> listOf("beat_karbu", "mio_karbu", "vario_gen2", "aerox", "smuggle_mio_thai")
            SpecBikeClass.TWO_STROKE -> listOf("f1zr", "rx_king", "smuggle_rx_king", "ninja_rr")
            SpecBikeClass.MOGE -> listOf("veloce_r25", "vortex_400", "zephyr_600", "apex_1000", "smuggle_superbike_1000")
            SpecBikeClass.RANDOM -> listOf(
                "jupiter_z", "sleep_beat_200", "smuggle_rx_king", "smuggle_satria_fu",
                "smuggle_mio_thai", "veloce_r25", "zephyr_600", "apex_1000", "smuggle_superbike_1000",
            )
        }
        return pool.random()
    }

    fun generateTrackKingChallenger(wave: Int, playerBike: BikeDefinition, releasedJockeyIds: Set<String>): TrackKingChallenger {
        val pool = when {
            wave <= 2 -> BikeCatalog.allBikes.filter { !it.isBigBike && !it.isSmuggled }
            wave <= 4 -> BikeCatalog.allBikes.filter { !it.isBigBike || it.classTier == BikeClassTier.CC_250 }
            wave <= 6 -> BikeCatalog.allBikes.filter { BikeCatalog.isSmuggledFamily(it.id) || it.classTier.tier in 1..3 }
            else -> BikeCatalog.allBikes.filter { it.isBigBike || it.isSmuggled }
        }.ifEmpty { listOf(playerBike) }
        val pickedBike = pool.random()
        val rivalPool = listOf(
            "Dika Gang" to "Anak Tongkrongan",
            "Tio Matic" to "Tim Sebelah",
            "Raka Rival" to "Bengkel Rival",
            "Hendra Bore" to "Pendatang Utara",
            "Gilang 2Tak" to "Geng Pantura",
            "Bos Rival" to "Pemilik Bengkel Rival",
        )
        val releasedNames = TransferJockeyCatalog.all.filter { it.id in releasedJockeyIds }.map { it.name to "Mantan Joki Timmu!" }
        val (name, origin) = if (wave >= 3 && releasedNames.isNotEmpty() && Random.nextFloat() < 0.35f) {
            releasedNames.random()
        } else {
            rivalPool.random()
        }
        val skillMult = (0.76f + wave * 0.048f).coerceAtMost(1.16f)
        val threat = when {
            wave <= 2 -> "RINGAN"
            wave <= 4 -> "SEIMBANG"
            wave <= 6 -> "BERAT"
            else -> "DI ATAS JOKI"
        }
        return TrackKingChallenger(
            wave = wave,
            name = name,
            origin = origin,
            bikeId = pickedBike.id,
            threatLabel = threat,
            skillMult = skillMult,
            rewardCoins = 420 + wave * 280,
        )
    }

    fun generateBracket16(
        playerName: String,
        playerBikeId: String,
        playerRep: Int,
        isSpecEqual: Boolean,
        specBikeId: String,
        releasedJockeyIds: Set<String>,
    ): Bracket16State {
        val npcNames = listOf(
            "Koh Anton" to "Pasar Gelap", "Bos Rival" to "Bengkel Rival", "Reno Utara" to "Pendatang",
            "Diki Bintang" to "Bintang Kilat", "Bara Hujan" to "Pantura", "Rezki Senyap" to "Pelabuhan",
            "Aldy DOHC" to "Geng Barat", "Bagas Asap" to "2-Tak Liar", "Satria Vario" to "Ringroad",
            "Yoga LED" to "Kopdar", "Farhan VVA" to "Kota Tengah", "Dani PCX" to "Maxi Club",
            "Tio Matic" to "Anak Gang", "Fikri Halus" to "Tim Selatan", "Ujang Kopi" to "Warkop Malam",
        ).toMutableList()
        TransferJockeyCatalog.all.filter { it.id in releasedJockeyIds }.forEachIndexed { i, c ->
            if (i < npcNames.size) npcNames[i] = c.name to "Mantan Timmu!"
        }
        val list = mutableListOf<BracketParticipant>()
        val playerSeed = (17 - (playerRep / 6).coerceIn(1, 15)).coerceIn(1, 16)
        list.add(BracketParticipant("player", playerName, "Tim Kamu", if (isSpecEqual) specBikeId else playerBikeId, playerSeed, 0.9f, true))
        val bikePool = BikeCatalog.allBikes.filter { !it.isTournamentReward }
        npcNames.take(15).forEachIndexed { idx, (name, team) ->
            val seed = idx + 1
            val bId = if (isSpecEqual) specBikeId else bikePool.random().id
            val sk = (0.72f + (16 - seed) * 0.016f).coerceIn(0.70f, 1.04f)
            list.add(BracketParticipant("npc_$idx", name, team, bId, seed, sk, false))
        }
        val ordered = list.sortedBy { it.seed }.toMutableList()
        // Pair #1 vs #16, #2 vs #15, ...
        val r0Matches = (0 until 8).map { i ->
            BracketMatch(0, i, ordered[i], ordered[15 - i], null)
        }
        return Bracket16State(
            active = true,
            isSpecEqual = isSpecEqual,
            specBikeId = specBikeId,
            currentRound = 0,
            participants = ordered,
            matches = r0Matches,
            lastGossip = "Tongkrongan ramai bahas bagan 16 joki malam ini!",
        )
    }

    fun generateSpecTourney(specClass: SpecBikeClass): SpecTourneyState {
        val bikeId = generateSpecBikeId(specClass)
        val entries = mutableListOf(
            SpecTourneyEntry("player", "Kamu", "Tim Kamu", 0, true, 1.0f),
        )
        val names = listOf(
            "Bos Rival" to "Bengkel Rival", "Reno Superbike" to "Utara", "Diki Bintang" to "Bintang Kilat",
            "Bara Hujan" to "Pantura", "Rezki Senyap" to "Pelabuhan", "Aldi Warkop" to "Anak Jalanan",
            "Bagas Asap" to "2-Tak Liar", "Satria Vario" to "Ringroad", "Tio Touring" to "Maxi Club",
            "Farhan VVA" to "Kota Tengah", "Dani Stunt" to "Selatan",
        )
        names.forEachIndexed { idx, (n, t) ->
            entries.add(SpecTourneyEntry("st_$idx", n, t, 0, false, 0.76f + (idx % 5) * 0.055f))
        }
        return SpecTourneyState(
            active = true,
            selectedClass = specClass,
            bikeId = bikeId,
            round = 0,
            entries = entries,
            lastSummary = "Semua peserta wajib pakai ${BikeCatalog.byId(bikeId).shortName} standar turnamen!",
        )
    }
}
