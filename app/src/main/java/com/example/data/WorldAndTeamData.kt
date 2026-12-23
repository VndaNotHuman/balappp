package com.example.data

import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

// ─────────────────────────────────────────────────────────────────────────────
// 1. CITY ROAM (Keliling Kota)
// ─────────────────────────────────────────────────────────────────────────────
enum class CityPoiType(val label: String) {
    BENGKEL("Bengkel"),
    DEALER("Dealer"),
    MINIMARKET("Minimarket"),
    BASECAMP("Basecamp"),
    START_STRIP("Trek Malam"),
    PASAR_GELAP("Pasar Gelap"),
}

data class CityPoiDef(
    val id: String,
    val name: String,
    val type: CityPoiType,
    val x: Float, // 0..1000 map coords
    val y: Float, // 0..640 map coords
    val colorHex: Long,
    val hint: String,
)

data class CityNpcRider(
    val id: String,
    val name: String,
    val bikeId: String,
    val specTier: Int,
    val x: Float,
    val y: Float,
    val betCoins: Int,
    val greeting: String,
)

object CityMapCatalog {
    val mapWidth = 1000f
    val mapHeight = 620f

    val pois: List<CityPoiDef> = listOf(
        CityPoiDef("poi_basecamp", "Basecamp", CityPoiType.BASECAMP, 190f, 180f, 0xFFF59E0B, "Tongkrongan & tim"),
        CityPoiDef("poi_bengkel", "Bengkel", CityPoiType.BENGKEL, 500f, 165f, 0xFF38BDF8, "Upgrade, ECU, rangka & restorasi"),
        CityPoiDef("poi_dealer", "Dealer", CityPoiType.DEALER, 815f, 190f, 0xFF22C55E, "Beli motor baru & bekas"),
        CityPoiDef("poi_minimarket", "Minimarket", CityPoiType.MINIMARKET, 260f, 470f, 0xFFEC4899, "Beli bensin, oli & jajan joki"),
        CityPoiDef("poi_strip", "Trek Malam", CityPoiType.START_STRIP, 745f, 470f, 0xFFEF4444, "Kumpul balap liar / drag"),
        CityPoiDef("poi_black_market", "Pasar Gelap", CityPoiType.PASAR_GELAP, 130f, 320f, 0xFFA855F7, "30 barang gelap & 5 motor selundupan (Buka tiap malam!)"),
    )

    fun npcsForCity(cityId: String): List<CityNpcRider> = when (cityId) {
        "kota_sebelah" -> listOf(
            CityNpcRider("npc_ks_1", "Doni Knalpot", "vario_gen2", 2, 340f, 320f, 450, "Woi anak baru, tes 201m yuk!"),
            CityNpcRider("npc_ks_2", "Agus Bypass", "satria_fu", 3, 660f, 315f, 650, "Berani adu top speed di kota sebelah?"),
            CityNpcRider("npc_ks_3", "Rendi Sonic", "mx_king", 3, 520f, 490f, 800, "Sini gua ajarin jalanan sini."),
        )
        "kota_pelabuhan" -> listOf(
            CityNpcRider("npc_kp_1", "Hendra Dermaga", "aerox", 3, 320f, 310f, 700, "Angin laut kenceng bro, gaspol!"),
            CityNpcRider("npc_kp_2", "Fikri Kontainer", "f1zr", 4, 650f, 325f, 950, "2-tak gua lagi wangi nih!"),
            CityNpcRider("npc_kp_3", "Koko Asap", "rx_king", 4, 510f, 495f, 1200, "Nguook! Berani nempel?"),
        )
        "kota_sirkuit" -> listOf(
            CityNpcRider("npc_kc_1", "Vino Pro", "nmax", 4, 340f, 320f, 1000, "Di kota sirkuit nggak ada ampun."),
            CityNpcRider("npc_kc_2", "Aldy Factory", "sleep_mio_250", 4, 670f, 310f, 1450, "Rangka rebah nih, masih berani?"),
            CityNpcRider("npc_kc_3", "Dewa Paddock", "nsr_150", 5, 505f, 495f, 1800, "Tunjukin kelas lu!"),
        )
        else -> listOf(
            CityNpcRider("npc_ka_1", "Ujang Kopi", "beat_karbu", 1, 350f, 320f, 220, "Gas tipis-tipis dulu bro?"),
            CityNpcRider("npc_ka_2", "Diki Matic", "mio_j", 2, 645f, 325f, 380, "Ayo tarik di lampu merah!"),
            CityNpcRider("npc_ka_3", "Bima Sutet", "jupiter_z", 2, 515f, 485f, 520, "Malam masih muda, gas yuk!"),
        )
    }

    val jockeyIdleChat = listOf(
        "Kota malam ini sepi enak buat narik nih bos.",
        "Tadi gua lihat motor kenceng lewat dekat Minimarket.",
        "Mampir Basecamp dulu nggak bos? Biar morale naik.",
        "Settingan motor bos udah enak banget buat disikat.",
        "Awas ada razia pas weekend ntar malem!",
        "Eh ada lawan nongkrong tuh, pencet tantang aja bos!",
    )
}

// ─────────────────────────────────────────────────────────────────────────────
// 2. OWNED WORKSHOP (Punya Bengkel Sendiri)
// ─────────────────────────────────────────────────────────────────────────────
enum class WorkshopJobType(val label: String, val stockUsed: Int, val basePayout: Int, val workSteps: Int) {
    SERVIS_RINGAN("Servis Ringan", 1, 220, 2),
    GANTI_OLI_CVT("Ganti Oli / CVT", 2, 390, 3),
    BORE_UP_HARIAN("Bore Up Harian", 3, 720, 4),
    TURUN_MESIN("Turun Mesin Total", 4, 1150, 5),
}

data class WorkshopCustomerJob(
    val id: String,
    val customerName: String,
    val bikeId: String,
    val jobType: WorkshopJobType,
    val payoutCoins: Int,
    val progress: Int = 0, // 0..workSteps
    val note: String,
) {
    val isDone: Boolean get() = progress >= jobType.workSteps
}

data class WorkshopStaffMember(
    val id: String,
    val name: String,
    val speedBonus: Int, // extra progress steps per tap/tick
    val hireCost: Int,
    val salaryPerRace: Int,
    val note: String,
)

data class OwnedWorkshopState(
    val level: Int = 1, // 1..5
    val stockParts: Int = 10,
    val hiredStaffIds: Set<String> = emptySet(),
    val activeJobs: List<WorkshopCustomerJob> = emptyList(),
    val totalJobsDone: Int = 0,
    val totalEarnedCoins: Int = 0,
    val jockeyHelping: Boolean = false,
) {
    val maxJobs: Int get() = (2 + level).coerceAtMost(6)
    val upgradeCost: Int get() = 1400 * level * level
    val restockCost: Int get() = 320 // buys +10 stock parts
    val payoutMult: Float get() = 1f + (level - 1) * 0.22f
}

object WorkshopCatalog {
    val staffPool: List<WorkshopStaffMember> = listOf(
        WorkshopStaffMember("ws_andi", "Andi Magang", 1, 1200, 45, "Rajin bantu servis ringan"),
        WorkshopStaffMember("ws_rudi", "Rudi Bubut", 2, 2900, 95, "Cepat garap bore up & turun mesin"),
        WorkshopStaffMember("ws_koh", "Koh Akiong", 3, 6200, 175, "Mekanik senior super ngebut"),
    )

    private val names = listOf("Tio", "Raka", "Siti", "Fajar", "Dimas", "Gilang", "Nando", "Bagus", "Irfan", "Rizal")
    private val notes = listOf(
        "Motor brebet pas pagi nih mas",
        "Mau disetting biar enteng nanjak",
        "Tarikan atas loyo, tolong cek",
        "Suara mesin agak kasar nih",
        "Biar siap buat kopdar malam minggu!",
    )

    fun generateJob(level: Int, idx: Int = 0): WorkshopCustomerJob {
        val types = WorkshopJobType.entries.filter {
            when (it) {
                WorkshopJobType.TURUN_MESIN -> level >= 2
                WorkshopJobType.BORE_UP_HARIAN -> level >= 1
                else -> true
            }
        }
        val jt = types.random()
        val bike = BikeCatalog.allBikes.filter { !it.isSleepEngine }.random()
        val mult = 1f + (level - 1) * 0.22f
        val payout = (jt.basePayout * mult * (0.9f + Random.nextFloat() * 0.25f)).roundToInt()
        return WorkshopCustomerJob(
            id = "wj_${System.nanoTime()}_$idx",
            customerName = names.random(),
            bikeId = bike.id,
            jobType = jt,
            payoutCoins = payout,
            progress = 0,
            note = notes.random(),
        )
    }

    fun initialJobs(level: Int): List<WorkshopCustomerJob> =
        (0 until (2 + level).coerceAtMost(3)).map { generateJob(level, it) }
}

// ─────────────────────────────────────────────────────────────────────────────
// 3. LEAGUE SEASON (Musim / Liga Balap 10 Ronde)
// ─────────────────────────────────────────────────────────────────────────────
data class LeagueRoundDef(
    val roundNumber: Int, // 1..10
    val venueName: String,
    val distance: RaceDistance,
    val rewardCoins: Int,
)

data class LeagueEntry(
    val id: String,
    val name: String,
    val bikeId: String,
    val points: Int = 0,
    val isPlayer: Boolean = false,
    val isJockey: Boolean = false,
)

data class LeagueSeasonState(
    val seasonNumber: Int = 1,
    val currentRound: Int = 1, // 1..10
    val entries: List<LeagueEntry> = LeagueCatalog.defaultEntries(null, null),
    val trophiesWon: Int = 0,
    val lastSummary: String = "",
) {
    val isSeasonFinished: Boolean get() = currentRound > 10
    fun sortedStandings(): List<LeagueEntry> = entries.sortedByDescending { it.points }
}

object LeagueCatalog {
    val rounds: List<LeagueRoundDef> = listOf(
        LeagueRoundDef(1, "Jl. Sudirman Malam", RaceDistance.M201, 450),
        LeagueRoundDef(2, "Kawasan Industri", RaceDistance.M402, 520),
        LeagueRoundDef(3, "Ringroad Selatan", RaceDistance.M402, 580),
        LeagueRoundDef(4, "Lurusan Pelabuhan", RaceDistance.M800, 680),
        LeagueRoundDef(5, "Bypass Timur", RaceDistance.M402, 740),
        LeagueRoundDef(6, "Jembatan Suramadu", RaceDistance.M1000, 860),
        LeagueRoundDef(7, "Jalur Bandara", RaceDistance.M800, 940),
        LeagueRoundDef(8, "Tol Tengah Kota", RaceDistance.M1000, 1050),
        LeagueRoundDef(9, "Jalur Pantura", RaceDistance.M2000, 1280),
        LeagueRoundDef(10, "Final Sirkuit Nasional", RaceDistance.M1000, 1800),
    )

    fun pointsForPos(pos: Int): Int = when (pos) {
        1 -> 25
        2 -> 18
        3 -> 15
        4 -> 12
        5 -> 10
        6 -> 8
        7 -> 6
        else -> 4
    }

    fun defaultEntries(jockeyName: String?, jockeyBikeId: String?): List<LeagueEntry> {
        val list = mutableListOf(
            LeagueEntry("player", "Kamu", "beat_karbu", 0, isPlayer = true),
            LeagueEntry("r_1", "Aldy DOHC", "satria_fu", 0),
            LeagueEntry("r_2", "Koko 2-Tak", "rx_king", 0),
            LeagueEntry("r_3", "Farhan VVA", "aerox", 0),
            LeagueEntry("r_4", "Rendy Kopling", "mx_king", 0),
            LeagueEntry("r_5", "Satria Vario", "vario_gen2", 0),
            LeagueEntry("r_6", "Bagas Asap", "f1zr", 0),
        )
        if (!jockeyName.isNullOrBlank() && !jockeyBikeId.isNullOrBlank()) {
            list.add(LeagueEntry("jockey", "Joki: $jockeyName", jockeyBikeId, 0, isJockey = true))
        }
        return list
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 4. SPONSOR & KONTRAK
// ─────────────────────────────────────────────────────────────────────────────
enum class ContractGoalType(val label: String) {
    WINS("Menang Balap"),
    WHEELIES("Start Wheelie"),
    TOURNAMENT("Menang Turnamen"),
}

data class SponsorContractDef(
    val id: String,
    val brandName: String,
    val stickerText: String,
    val goalType: ContractGoalType,
    val targetCount: Int,
    val raceLimit: Int,
    val winBonusCoins: Int,
    val completionBonus: Int,
    val tier: Int,
)

data class ActiveSponsorContract(
    val contractId: String,
    val progress: Int = 0,
    val racesUsed: Int = 0,
    val level: Int = 1, // increases on renewal
) {
    val def: SponsorContractDef get() = SponsorContractCatalog.byId(contractId)
    val effectiveWinBonus: Int get() = def.winBonusCoins + (level - 1) * 80
    val effectiveCompletionBonus: Int get() = def.completionBonus + (level - 1) * 450
}

object SponsorContractCatalog {
    val offers: List<SponsorContractDef> = listOf(
        SponsorContractDef("sc_kopi", "Kopi Balap", "KOPI BALAP", ContractGoalType.WINS, 3, 5, 110, 650, 1),
        SponsorContractDef("sc_oli", "Oli Kilat", "OLI KILAT", ContractGoalType.WINS, 5, 8, 175, 1250, 2),
        SponsorContractDef("sc_ban", "Ban Cacing Pro", "BCP RACING", ContractGoalType.WHEELIES, 3, 6, 150, 950, 2),
        SponsorContractDef("sc_knalpot", "Titanium Exhaust", "TI-EXHAUST", ContractGoalType.WINS, 7, 10, 260, 2100, 3),
        SponsorContractDef("sc_gp", "Apex Motorsport", "APEX GP", ContractGoalType.TOURNAMENT, 1, 8, 380, 3600, 4),
    )

    fun byId(id: String): SponsorContractDef = offers.firstOrNull { it.id == id } ?: offers.first()
}

// ─────────────────────────────────────────────────────────────────────────────
// 5. STORY MODE (Cerita Multi-Bab + Pilihan Bercabang)
// ─────────────────────────────────────────────────────────────────────────────
data class StoryChoice(
    val id: String,
    val text: String,
    val replyDialog: String,
    val bonusCoins: Int = 0,
    val moraleDelta: Int = 0,
)

data class StoryChapterDef(
    val number: Int,
    val title: String,
    val introDialog: String,
    val rivalName: String,
    val rivalBikeId: String,
    val rivalSpecTier: Int,
    val distance: RaceDistance,
    val rewardCoins: Int,
    val jockeyLine: String,
    val choices: List<StoryChoice>,
)

data class StoryModeState(
    val unlockedChapter: Int = 1,
    val clearedChapters: Set<Int> = emptySet(),
    val chosenBranchByChapter: Map<Int, String> = emptyMap(),
)

object StoryCatalog {
    val chapters: List<StoryChapterDef> = listOf(
        StoryChapterDef(
            number = 1,
            title = "Bab 1: Pendatang Baru",
            introDialog = "Lampu jalan redup di ujung gang. Ujang menantang motor pertamamu di depan tongkrongan.",
            rivalName = "Ujang Gang",
            rivalBikeId = "mio_karbu",
            rivalSpecTier = 1,
            distance = RaceDistance.M201,
            rewardCoins = 850,
            jockeyLine = "Gas pelan dulu bos, kita buktiin mental!",
            choices = listOf(
                StoryChoice("c1_a", "Sikat habis tanpa ampun!", "Ujang langsung panas! Hadiah taruhan naik.", bonusCoins = 220, moraleDelta = 6),
                StoryChoice("c1_b", "Jaga respek, ajak main bersih.", "Tongkrongan respect sama lu, morale tim naik.", bonusCoins = 80, moraleDelta = 12),
            ),
        ),
        StoryChapterDef(
            number = 2,
            title = "Bab 2: Nama Mulai Naik",
            introDialog = "Kabar motor kamu sampai ke jalur bypass. Bos bengkel seberang ngirim jagoannya!",
            rivalName = "Rendy Bypass",
            rivalBikeId = "satria_fu",
            rivalSpecTier = 2,
            distance = RaceDistance.M402,
            rewardCoins = 1650,
            jockeyLine = "Jangan kepancing start awal, atas kita lebih galak!",
            choices = listOf(
                StoryChoice("c2_a", "Terima taruhan gede!", "Gila! Semua orang nonton, hadiah nambah gede.", bonusCoins = 420, moraleDelta = 4),
                StoryChoice("c2_b", "Fokus setting mesin dulu.", "Mekanik senyum, tim makin solid buat race.", bonusCoins = 150, moraleDelta = 14),
            ),
        ),
        StoryChapterDef(
            number = 3,
            title = "Bab 3: Geng Rival Kota",
            introDialog = "Geng Malam Hitam menutup jalan pelabuhan. Menang di sini buka nama di seluruh kota!",
            rivalName = "Koko Hitam",
            rivalBikeId = "rx_king",
            rivalSpecTier = 3,
            distance = RaceDistance.M800,
            rewardCoins = 2850,
            jockeyLine = "Awas 2-tak dia teriak di atas, shift harus pas!",
            choices = listOf(
                StoryChoice("c3_a", "Bawa joki sebagai duet!", "Semangat tim meledak!", bonusCoins = 300, moraleDelta = 16),
                StoryChoice("c3_b", "Tantang ketua geng langsung!", "Bos rival emosi, bonus kemenangan lebih besar.", bonusCoins = 600, moraleDelta = 5),
            ),
        ),
        StoryChapterDef(
            number = 4,
            title = "Bab 4: Raja Jalanan",
            introDialog = "Malam puncak! Raja Jalanan turun bawa rangka rebah 300cc. Ini penentuan tahta!",
            rivalName = "Dewa Jalanan",
            rivalBikeId = "sleep_ffa_300",
            rivalSpecTier = 4,
            distance = RaceDistance.M1000,
            rewardCoins = 5500,
            jockeyLine = "Ini malam sejarah kita bos! Full gaspol!",
            choices = listOf(
                StoryChoice("c4_a", "Gas demi gelar Raja Jalanan!", "Penonton bersorak, hadiah puncak dibuka!", bonusCoins = 900, moraleDelta = 10),
                StoryChoice("c4_b", "Janji bagi hadiah ke tim.", "Semua tim kompak dukung 100%!", bonusCoins = 400, moraleDelta = 20),
            ),
        ),
    )
}

// ─────────────────────────────────────────────────────────────────────────────
// 6. MODIF RANGKA BEBAS (Custom Frame / Swingarm / Fork / Seat / Handlebar)
// ─────────────────────────────────────────────────────────────────────────────
data class BikeFrameMod(
    val frameCut: Float = 0f,        // 0f (stock) .. 1f (extreme low/chopped)
    val swingArmStretch: Float = 0f, // 0f (stock) .. 1f (long drag arm)
    val forkAngleDeg: Float = 0f,    // -10f (steep) .. 22f (raked out drag)
    val seatOffsetY: Float = 0f,     // -8f (high) .. +12f (low slammed)
    val handleOffsetY: Float = 0f,   // -10f (high) .. +14f (low drag clip-on)
    val isCracked: Boolean = false,
) {
    val isModified: Boolean
        get() = frameCut > 0.02f || swingArmStretch > 0.02f || abs(forkAngleDeg) > 0.5f ||
            abs(seatOffsetY) > 0.5f || abs(handleOffsetY) > 0.5f

    /** Long swingarm stabilizes wheelie but slightly slows agile launch/weight. */
    val wheelieFactor: Float
        get() = (1f - swingArmStretch * 0.55f + frameCut * 0.25f).coerceIn(0.35f, 1.35f)

    /** Lower/extreme frame gives aero speed bonus. */
    val topSpeedBonusKmh: Float
        get() = (frameCut * 6.5f + (handleOffsetY.coerceAtLeast(0f) / 14f) * 2.5f - (if (isCracked) 12f else 0f))

    /** Long swingarm slightly heavier handling on tight starts, helps stability. */
    val accelMult: Float
        get() = (1f + frameCut * 0.045f - swingArmStretch * 0.025f - (if (isCracked) 0.14f else 0f))

    /** Extreme frame increases crack/flip risk on bad crashes/over-wheelie. */
    val crackRiskMult: Float
        get() = 1f + frameCut * 0.85f + (if (forkAngleDeg > 14f) 0.25f else 0f)

    val repairCost: Int get() = if (isCracked) 680 else 0

    companion object {
        val STOCK = BikeFrameMod()
        const val APPLY_COST = 450
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 7. ECU MAPPING (Fuel & Ignition Low/Mid/High + 3 Presets)
// ─────────────────────────────────────────────────────────────────────────────
enum class EcuMapSlot(val key: String, val label: String) {
    HARIAN("harian", "Harian"),
    DRAG("drag", "Drag"),
    FFA("ffa", "FFA"),
}

data class EcuMapCurve(
    val fuelLow: Int = 0,   // -20..+20
    val fuelMid: Int = 0,
    val fuelHigh: Int = 0,
    val ignLow: Int = 0,    // -15..+15
    val ignMid: Int = 0,
    val ignHigh: Int = 0,
) {
    companion object {
        val DEFAULT_HARIAN = EcuMapCurve(0, 0, 0, 0, 0, 0)
        val DEFAULT_DRAG = EcuMapCurve(4, 6, 8, 3, 6, 8)
        val DEFAULT_FFA = EcuMapCurve(6, 8, 12, 4, 8, 10)
    }
}

data class EcuMapEval(
    val powerMult: Float,
    val heatMult: Float,
    val sputters: Boolean,
    val comment: String,
    val scorePercent: Int,
)

object EcuMapEvaluator {
    fun evaluate(curve: EcuMapCurve, specTier: Int, fuel: FuelType): EcuMapEval {
        val idealFuel = specTier * 2 + when (fuel) {
            FuelType.BENSIN -> 0
            FuelType.PERTAMAX -> 2
            FuelType.BENSOL -> 5
            FuelType.METANOL -> 9
        }
        val idealIgn = (specTier * 1.5f).roundToInt() + 2
        val fuelErr = abs(curve.fuelLow - idealFuel * 0.6f) + abs(curve.fuelMid - idealFuel) + abs(curve.fuelHigh - idealFuel * 1.2f)
        val ignErr = abs(curve.ignLow - idealIgn * 0.5f) + abs(curve.ignMid - idealIgn) + abs(curve.ignHigh - idealIgn * 1.1f)
        val tooRich = (curve.fuelLow + curve.fuelMid + curve.fuelHigh) > (idealFuel * 3 + 22)
        val tooLean = (curve.fuelMid + curve.fuelHigh) < (idealFuel * 2 - 14)
        val tooAdvanced = curve.ignHigh > 11

        val score = (100f - fuelErr * 1.35f - ignErr * 1.65f).roundToInt().coerceIn(30, 100)
        val powerMult = when {
            tooRich -> 0.89f
            score >= 82 -> 1.07f + (score - 82) * 0.0028f
            score >= 60 -> 1.00f + (score - 60) * 0.0025f
            else -> 0.90f + score * 0.0014f
        }
        val heatMult = when {
            tooLean && tooAdvanced -> 1.38f
            tooLean -> 1.24f
            tooAdvanced -> 1.18f
            tooRich -> 0.92f
            else -> 0.98f
        }
        val comment = when {
            tooLean && tooAdvanced -> "BAHAYA! Timing kelewat maju & bensin kering, rawan jebol!"
            tooRich -> "Basah banget nih map-nya, knalpot ngebul & brebet!"
            tooLean -> "Agak kering di RPM atas, tambahin fuel biar aman."
            score >= 85 -> "Mantap jiwa! Kurva fuel & ignition udah presisi banget."
            else -> "Lumayan enak, coba naikin mid-high biar tenaga keluar."
        }
        return EcuMapEval(
            powerMult = powerMult.coerceIn(0.84f, 1.14f),
            heatMult = heatMult.coerceIn(0.88f, 1.45f),
            sputters = tooRich,
            comment = comment,
            scorePercent = score,
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 8. PASAR PART (Dynamic Daily Prices + Haggle + Rare Used Parts)
// ─────────────────────────────────────────────────────────────────────────────
data class MarketPartDef(
    val id: String,
    val name: String,
    val basePrice: Int,
    val desc: String,
)

data class RareUsedPartOffer(
    val id: String,
    val rarePartId: String,
    val askPrice: Int,
    val minAcceptPrice: Int,
    val sellerAnger: Int = 0, // 0..3; at 3 seller refuses
    val note: String,
)

data class PartsMarketState(
    val dayKey: Int = 0,
    val todayPrices: Map<String, Int> = emptyMap(),
    val yesterdayPrices: Map<String, Int> = emptyMap(),
    val inventory: Map<String, Int> = emptyMap(),
    val rareOffer: RareUsedPartOffer? = null,
)

object PartsMarketCatalog {
    val parts: List<MarketPartDef> = listOf(
        MarketPartDef("mp_roller", "Set Roller Racing", 260, "Komponen CVT laku keras di pasar"),
        MarketPartDef("mp_piston", "Piston Forged 58", 540, "Harga naik pas malam minggu!"),
        MarketPartDef("mp_klep", "Klep Titanium", 680, "Favorit bengkel bore up"),
        MarketPartDef("mp_cdi", "CDI / ECU Unlimiter", 820, "Barang panas buat drag"),
        MarketPartDef("mp_oli", "Oli Sintetis Ester", 310, "Dibutuhkan tiap habis balap"),
    )

    fun refreshForDay(dayKey: Int, prev: PartsMarketState?): PartsMarketState {
        val oldToday = prev?.todayPrices?.takeIf { it.isNotEmpty() }
            ?: parts.associate { it.id to it.basePrice }
        val newToday = parts.associate { p ->
            val factor = 0.72f + Random.nextFloat() * 0.68f
            p.id to (p.basePrice * factor).roundToInt().coerceAtLeast(120)
        }
        val rare = if (Random.nextFloat() < 0.75f) {
            val rp = RarePartCatalog.all.random()
            val ask = 1800 + Random.nextInt(1400)
            RareUsedPartOffer(
                id = "rp_${System.nanoTime()}",
                rarePartId = rp.id,
                askPrice = ask,
                minAcceptPrice = (ask * 0.72f).roundToInt(),
                sellerAnger = 0,
                note = "Barang copotan langka, bisa nawar!",
            )
        } else null
        return PartsMarketState(
            dayKey = dayKey,
            todayPrices = newToday,
            yesterdayPrices = oldToday,
            inventory = prev?.inventory ?: emptyMap(),
            rareOffer = rare,
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 9. EVENT MALAM MINGGU
// ─────────────────────────────────────────────────────────────────────────────
data class WeekendEventState(
    val inGameDay: Int = 5, // 1=Senin .. 5=Jumat (announcement), 6=Sabtu Malam (ACTIVE!), 7=Minggu
    val eventWins: Int = 0,
    val lastRewardNote: String = "",
) {
    val isActive: Boolean get() = inGameDay == 6
    val isAnnouncedSoon: Boolean get() = inGameDay == 5
    val dayName: String
        get() = when (inGameDay) {
            1 -> "Senin"
            2 -> "Selasa"
            3 -> "Rabu"
            4 -> "Kamis"
            5 -> "Jumat"
            6 -> "Malam Minggu!"
            else -> "Minggu"
        }
}

// ─────────────────────────────────────────────────────────────────────────────
// 10. TIM BALAP FULL (Max 3 Jockeys, 1 Mechanic, 1 Manager)
// ─────────────────────────────────────────────────────────────────────────────
enum class FullTeamRole(val label: String) {
    JOCKEY("Joki"),
    MECHANIC("Mekanik"),
    MANAGER("Manajer"),
}

data class FullTeamMember(
    val id: String,
    val name: String,
    val role: FullTeamRole,
    val trait: String,
    val skill: Float, // 0.45..0.98
    val salaryPerRace: Int,
    val morale: Int = 80, // 0..100
    val hireCost: Int = 0,
    val level: Int = 1,
    val isPermanentOriginal: Boolean = false,
)

object FullTeamCatalog {
    val marketMembers: List<FullTeamMember> = listOf(
        FullTeamMember("tm_j_doni", "Doni Agresif", FullTeamRole.JOCKEY, "Galak tapi rawan razia", 0.78f, 95, 80, 1800, 1),
        FullTeamMember("tm_j_nanda", "Nanda Kalem", FullTeamRole.JOCKEY, "Stabil & hemat mesin", 0.72f, 80, 84, 1500, 1),
        FullTeamMember("tm_j_surya", "Surya Pro", FullTeamRole.JOCKEY, "Start hijau super presisi", 0.88f, 155, 85, 3900, 2),
        FullTeamMember("tm_m_budi", "Koh Jaya", FullTeamRole.MECHANIC, "Kerja cepat tapi mahal", 0.84f, 120, 82, 2400, 1),
        FullTeamMember("tm_mg_rara", "Rara Sponsor", FullTeamRole.MANAGER, "Bonus sponsor +25%", 0.82f, 110, 86, 2600, 1),
    )
}

// ─────────────────────────────────────────────────────────────────────────────
// 11. JOKI PERMANEN JADI HIDUP & 12. AJAK JALAN-JALAN
// ─────────────────────────────────────────────────────────────────────────────
enum class JockeyRideMode(val key: String, val label: String) {
    HOME("home", "Di Basecamp"),
    OWN_BIKE("own", "Bawa Motor Sendiri"),
    PILLION("pillion", "Boncengan"),
}

data class JockeyTuningStyle(
    val name: String = "Agresif Start",
    val carbAfr: Int = 52,
    val frontSprocket: Int = 15,
    val rearSprocket: Int = 40,
    val paintHex: Long = 0xFF22C55E,
    val rimHex: Long = 0xFFF59E0B,
)

data class JockeyRequest(
    val id: String,
    val title: String,
    val detail: String,
    val costCoins: Int,
    val rewardMorale: Int,
    val targetBikeId: String? = null,
    val ageRaces: Int = 0,
)

data class LivingJockeyState(
    val walletCoins: Int = 350,
    val assignedPlayerBikeId: String? = null,
    val ownedBikeIds: List<String> = emptyList(),
    val savingsGoalCoins: Int = 1800,
    val newsLog: List<String> = listOf("Joki siap ngegas bareng tim!"),
    val activeRequest: JockeyRequest? = null,
    val refusalCount: Int = 0,
    val rideMode: JockeyRideMode = JockeyRideMode.HOME,
    val fatigue: Int = 0, // 0..100
    val tuningStyle: JockeyTuningStyle = JockeyTuningStyle(),
) {
    fun bestBikeId(ownedFallback: String?): String? {
        val candidates = (ownedBikeIds + listOfNotNull(assignedPlayerBikeId)).distinct()
        if (candidates.isEmpty()) return ownedFallback
        return candidates.maxByOrNull { id ->
            BikeCatalog.byId(id)?.baseTopSpeedKmh ?: 0f
        } ?: ownedFallback
    }
}

object LivingJockeySim {
    fun generateRequest(jockeyLevel: Int, currentOwned: List<String>): JockeyRequest {
        val choices = listOf(
            JockeyRequest("jr_oli_${System.nanoTime()}", "Beli Oli Racing", "Minta jatah oli biar mesin awet.", 220 + jockeyLevel * 40, 12),
            JockeyRequest("jr_ban_${System.nanoTime()}", "Upgrade Ban Drag", "Pengen ban lebih gigit pas start!", 380 + jockeyLevel * 60, 15),
            JockeyRequest("jr_helm_${System.nanoTime()}", "Helm Full Face Baru", "Biar makin pede di trek malam.", 480 + jockeyLevel * 70, 14),
        )
        if (jockeyLevel >= 2 && currentOwned.size < 2 && Random.nextFloat() < 0.35f) {
            return JockeyRequest(
                "jr_bike_${System.nanoTime()}",
                "Minta Motor Latihan (Mio)",
                "Pengen motor sendiri buat liga!",
                1150,
                22,
                targetBikeId = "mio_j",
            )
        }
        return choices.random()
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 13. RESTORASI MOTOR RONGSOK (5 Stages)
// ─────────────────────────────────────────────────────────────────────────────
enum class RestorationStage(val step: Int, val label: String, val costMult: Float) {
    RUSTY(0, "Berkarat Parah", 0.0f),
    CLEANED(1, "Bersihkan Karat", 0.14f),
    ENGINE(2, "Perbaiki Mesin", 0.28f),
    PARTS(3, "Ganti Part Rusak", 0.24f),
    BODY(4, "Benerin Bodi", 0.20f),
    PAINTED(5, "Cat Ulang Kinclong!", 0.18f);

    companion object {
        fun fromStep(step: Int): RestorationStage =
            entries.firstOrNull { it.step == step.coerceIn(0, 5) } ?: RUSTY
    }
}

data class JunkerOffer(
    val id: String,
    val bikeId: String,
    val hintLabel: String,
    val askPrice: Int,
)

object RestorationCatalog {
    val rareJunkers = listOf(
        JunkerOffer("jk_rx", "rx_king", "Motor 2-Tak Klasik Berkarat?", 950),
        JunkerOffer("jk_f1z", "f1zr", "Bebek 2-Tak Lama di Gudang", 680),
        JunkerOffer("jk_nsr", "nsr_150", "Sport Fairing Tua Berdebu!", 2400),
        JunkerOffer("jk_satria", "satria_fu", "Ayago Rangka Berkarat", 820),
    )

    fun costForNextStage(bike: BikeDefinition, currentStep: Int): Int {
        val next = RestorationStage.fromStep((currentStep + 1).coerceAtMost(5))
        val base = (bike.price.takeIf { it > 0 } ?: 15000)
        return (base * next.costMult * 0.48f).roundToInt().coerceAtLeast(220)
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 14. BASECAMP TONGKRONGAN
// ─────────────────────────────────────────────────────────────────────────────
enum class BasecampTier(val level: Int, val label: String, val upgradeCost: Int, val moraleBonus: Int, val sponsorMult: Float) {
    STREET(1, "Pinggir Jalan", 0, 2, 1.0f),
    SMALL_SHOP(2, "Garasi Kecil", 2600, 6, 1.12f),
    BIG_GARAGE(3, "Garasi Besar", 6400, 12, 1.25f),
    FULL_HQ(4, "HQ Tim Full", 13500, 20, 1.42f);

    companion object {
        fun fromLevel(lvl: Int): BasecampTier = entries.firstOrNull { it.level == lvl.coerceIn(1, 4) } ?: STREET
    }
}

data class BasecampState(
    val level: Int = 1,
    val wallColorHex: Long = 0xFF1E293B,
    val bannerText: String = "BALAP MALAM",
    val trophiesCount: Int = 0,
) {
    val tier: BasecampTier get() = BasecampTier.fromLevel(level)
}

// ─────────────────────────────────────────────────────────────────────────────
// 15. TOURING ANTAR KOTA
// ─────────────────────────────────────────────────────────────────────────────
data class CityDef(
    val id: String,
    val name: String,
    val shortName: String,
    val distanceKm: Int,
    val fuelCost: Int,
    val priceMult: Float,
    val streetKingName: String,
    val streetKingBikeId: String,
    val streetKingSpecTier: Int,
    val kingRewardCoins: Int,
    val colorHex: Long,
    val note: String,
)

data class TouringState(
    val currentCityId: String = "kota_awal",
    val unlockedCityIds: Set<String> = setOf("kota_awal"),
    val defeatedKingCityIds: Set<String> = emptySet(),
    val fuelPercent: Int = 100,
    val ridingToCityId: String? = null,
    val travelProgress: Float = 0f, // 0..1
    val eventMessage: String = "",
) {
    val currentCity: CityDef get() = CityCatalog.byId(currentCityId)
}

object CityCatalog {
    val all: List<CityDef> = listOf(
        CityDef(
            id = "kota_awal",
            name = "Kota Awal",
            shortName = "KOTA AWAL",
            distanceKm = 0,
            fuelCost = 0,
            priceMult = 1.00f,
            streetKingName = "Ujang Raja Gang",
            streetKingBikeId = "vario_old",
            streetKingSpecTier = 2,
            kingRewardCoins = 1200,
            colorHex = 0xFF38BDF8,
            note = "Kampung halaman & markas awal",
        ),
        CityDef(
            id = "kota_sebelah",
            name = "Kota Sebelah",
            shortName = "KOTA SEBELAH",
            distanceKm = 45,
            fuelCost = 28,
            priceMult = 0.88f,
            streetKingName = "Rendra Bypass",
            streetKingBikeId = "satria_fu",
            streetKingSpecTier = 3,
            kingRewardCoins = 2600,
            colorHex = 0xFF22C55E,
            note = "Harga part lebih murah, cocok kulakan!",
        ),
        CityDef(
            id = "kota_pelabuhan",
            name = "Kota Pelabuhan",
            shortName = "PELABUHAN",
            distanceKm = 90,
            fuelCost = 42,
            priceMult = 1.24f,
            streetKingName = "Koko Dermaga",
            streetKingBikeId = "rx_king",
            streetKingSpecTier = 4,
            kingRewardCoins = 4200,
            colorHex = 0xFFF59E0B,
            note = "Harga jual motor & part tinggi di sini!",
        ),
        CityDef(
            id = "kota_sirkuit",
            name = "Kota Sirkuit",
            shortName = "SIRKUIT",
            distanceKm = 140,
            fuelCost = 58,
            priceMult = 1.15f,
            streetKingName = "Dewa Paddock",
            streetKingBikeId = "sleep_ffa_300",
            streetKingSpecTier = 5,
            kingRewardCoins = 7500,
            colorHex = 0xFFEF4444,
            note = "Kandang motor langka & para raja!",
        ),
    )

    fun byId(id: String): CityDef = all.firstOrNull { it.id == id } ?: all.first()

    fun nextCityAfter(id: String): CityDef? {
        val idx = all.indexOfFirst { it.id == id }
        return if (idx in 0 until all.lastIndex) all[idx + 1] else null
    }
}
