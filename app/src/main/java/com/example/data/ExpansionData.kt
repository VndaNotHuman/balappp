package com.example.data

import androidx.compose.ui.graphics.Color
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Selectable race venues with distinct backdrops & asphalt grip levels.
 */
enum class TrackVenue(
    val key: String,
    val label: String,
    val gripMult: Float,
    val gripNote: String,
    val skyTopHex: Long,
    val skyBottomHex: Long,
) {
    JALAN_TOL(
        key = "tol",
        label = "Jalan Tol",
        gripMult = 1.00f,
        gripNote = "Grip standar, trek lurus panjang",
        skyTopHex = 0xFF070A16,
        skyBottomHex = 0xFF1B243B,
    ),
    JEMBATAN(
        key = "jembatan",
        label = "Jembatan",
        gripMult = 0.89f,
        gripNote = "Agak licin kena angin malam!",
        skyTopHex = 0xFF08101E,
        skyBottomHex = 0xFF182D42,
    ),
    MINIMARKET(
        key = "minimarket",
        label = "Depan Minimarket",
        gripMult = 0.98f,
        gripNote = "Aspal kampung rame penonton",
        skyTopHex = 0xFF0D0B1D,
        skyBottomHex = 0xFF281E3B,
    ),
    SIRKUIT(
        key = "sirkuit",
        label = "Sirkuit",
        gripMult = 1.12f,
        gripNote = "Grip paling nempel & aman",
        skyTopHex = 0xFF06131C,
        skyBottomHex = 0xFF152938,
    );

    companion object {
        fun fromKey(key: String?): TrackVenue =
            entries.firstOrNull { it.key == key } ?: JALAN_TOL
    }
}

enum class TireWidthStyle(val key: String, val label: String, val cost: Int) {
    NORMAL("normal", "Ban Standar", 0),
    CACING("cacing", "Ban Cacing", 450);

    companion object {
        fun fromKey(key: String?): TireWidthStyle =
            entries.firstOrNull { it.key == key } ?: NORMAL
    }
}

data class ColorPresetOption(
    val key: String,
    val label: String,
    val hex: Long,
) {
    val color: Color get() = Color(hex)
}

object PaintAndRimCatalog {
    const val PAINT_COST = 350
    const val RIM_STYLE_COST = 400
    const val RIM_COLOR_COST = 250

    val bodyColors: List<ColorPresetOption> = listOf(
        ColorPresetOption("red", "Merah Balap", 0xFFDC2626),
        ColorPresetOption("crimson", "Maroon", 0xFF9F1239),
        ColorPresetOption("orange", "Oranye Repsol", 0xFFEA580C),
        ColorPresetOption("amber", "Kuning Stabilo", 0xFFEAB308),
        ColorPresetOption("lime", "Hijau Ninja", 0xFF22C55E),
        ColorPresetOption("emerald", "Hijau Toska", 0xFF059669),
        ColorPresetOption("cyan", "Biru Cyan", 0xFF06B6D4),
        ColorPresetOption("blue", "Biru Yamaha", 0xFF2563EB),
        ColorPresetOption("navy", "Navy Metalik", 0xFF1E3A8A),
        ColorPresetOption("purple", "Ungu Janda", 0xFF9333EA),
        ColorPresetOption("pink", "Pink Drag", 0xFFEC4899),
        ColorPresetOption("white", "Putih Mutiara", 0xFFF1F5F9),
        ColorPresetOption("silver", "Silver Metalik", 0xFF94A3B8),
        ColorPresetOption("black", "Hitam Doff", 0xFF1E2430),
    )

    val rimColors: List<ColorPresetOption> = listOf(
        ColorPresetOption("silver", "Silver", 0xFFCBD5E1),
        ColorPresetOption("gold", "Emas Racing", 0xFFF59E0B),
        ColorPresetOption("black", "Hitam", 0xFF1F2937),
        ColorPresetOption("red", "Merah Anodize", 0xFFEF4444),
        ColorPresetOption("blue", "Biru Anodize", 0xFF3B82F6),
        ColorPresetOption("cyan", "Biru Muda", 0xFF06B6D4),
        ColorPresetOption("green", "Hijau Stabilo", 0xFF22C55E),
        ColorPresetOption("purple", "Ungu", 0xFFA855F7),
        ColorPresetOption("white", "Putih", 0xFFF8FAFC),
    )
}

/**
 * Branded aftermarket exhausts with unique torque curves & procedural sound profiles.
 */
enum class ExhaustBrand(
    val key: String,
    val displayName: String,
    val charLabel: String,
    val soundTag: String,
    val bassFactor: Float,
    val raspFactor: Float,
    val lowRpmBonus: Float,
    val highRpmBonus: Float,
    val topSpeedBonusKmh: Float,
    val cost: Int,
    val isRare: Boolean = false,
    val tipTintHex: Long = 0xFFCBD5E1,
) {
    STANDAR("std", "Knalpot Standar", "Halus & seimbang", "Standar", 1.0f, 0.8f, 0.0f, 0.0f, 0f, 0, false, 0xFF94A3B8),
    PROLINER("proliner", "Proliner TR1", "Galak RPM bawah", "Bass Nendang", 1.24f, 0.9f, 0.14f, 0.02f, 2.5f, 650, false, 0xFFF59E0B),
    R9("r9", "R9 Mugello", "Ngebass bulat", "Ngebass", 1.38f, 0.78f, 0.09f, 0.08f, 4.0f, 950, false, 0xFF60A5FA),
    CLD("cld", "CLD Monster", "Teriak RPM atas", "Cempreng", 0.76f, 1.35f, 0.03f, 0.16f, 6.0f, 1350, false, 0xFFE2E8F0),
    DBS("dbs", "DBS Racing", "Drag full power", "Padat Garang", 1.15f, 1.22f, 0.11f, 0.13f, 7.2f, 1850, false, 0xFFF43F5E),
    AKRA_RARE("akra_rare", "Akra Titanium", "LANGKA • Semua RPM", "Titanium GP", 1.26f, 1.28f, 0.18f, 0.22f, 11.0f, 0, true, 0xFF38BDF8);

    companion object {
        fun fromKey(key: String?): ExhaustBrand =
            entries.firstOrNull { it.key == key } ?: STANDAR
    }
}

/**
 * Rare parts NOT sold in Workshop — earned only from Tournaments, Story Rivals, or Daily Missions!
 */
enum class RarePartSlot(val label: String) {
    KNALPOT("Knalpot"),
    ECU("ECU / CDI"),
    PISTON("Piston"),
    NOKEN_AS("Noken As"),
    KRUK_AS("Kruk As"),
    CVT_GEAR("CVT / Gear"),
    ANTI_OVERHEAT("Anti Overheat"),
    OIL_COOLER("Oil Cooler"),
}

data class RarePartDef(
    val id: String,
    val name: String,
    val slot: RarePartSlot,
    val speedBonusKmh: Float,
    val accelBonus: Float,
    val powerBonusHp: Float,
    val heatProtection: Float = 0f,
    val rpmBonus: Int = 0,
    val sourceHint: String,
)

object RarePartCatalog {
    val all: List<RarePartDef> = listOf(
        RarePartDef("rare_knalpot_akra", "Knalpot Akra Titanium", RarePartSlot.KNALPOT, 8.5f, 0.19f, 3.2f, 0.05f, 0, "Kalahkan Rival / Turnamen"),
        RarePartDef("rare_ecu_motec", "ECU Motec GP Pro", RarePartSlot.ECU, 7.0f, 0.17f, 2.8f, 0.08f, 1000, "Kalahkan Rival / Misi"),
        RarePartDef("rare_piston_forged", "Piston Forged GP", RarePartSlot.PISTON, 6.2f, 0.21f, 3.8f, 0.06f, 0, "Kalahkan Rival"),
        RarePartDef("rare_noken_factory", "Noken As Factory", RarePartSlot.NOKEN_AS, 7.5f, 0.16f, 2.9f, 0.04f, 0, "Menang Turnamen"),
        RarePartDef("rare_kruk_billet", "Kruk As Billet CNC", RarePartSlot.KRUK_AS, 6.8f, 0.18f, 3.1f, 0.18f, 0, "Kalahkan Bos Rival"),
        RarePartDef("rare_cvt_carbon", "Set Transmisi Carbon", RarePartSlot.CVT_GEAR, 7.8f, 0.24f, 2.5f, 0.05f, 0, "Misi Harian / Turnamen"),
        RarePartDef("rare_anti_overheat", "Part Anti Overheat", RarePartSlot.ANTI_OVERHEAT, 1.5f, 0.04f, 0.8f, 1.25f, 0, "Peta Part Langka / Pasar Malam / Turnamen"),
        RarePartDef("rare_oil_cooler", "Oil Cooler Racing", RarePartSlot.OIL_COOLER, 1.0f, 0.02f, 0.5f, 0.52f, 0, "Peta Part Langka / Pasar Malam / Turnamen"),
    )

    fun byId(id: String): RarePartDef? = all.firstOrNull { it.id == id }
}

/**
 * Easy 1-slider Carb/Injection fuel mixture calculator (Kering / Pas / Basah).
 * Optimal value shifts dynamically with CC, bore up tier, and fuel grade.
 */
enum class SparkPlugStatus(val label: String, val plugColorHex: Long, val desc: String) {
    KERING("Kering", 0xFFF8FAFC, "Putih — Tarikan galak, mesin panas!"),
    PAS("Pas", 0xFFA16207, "Coklat Bata — Tenaga paling gede!"),
    BASAH("Basah", 0xFF1F2937, "Hitam Jelaga — Brebet, ngebul & lemot");
}

data class CarbEvalResult(
    val status: SparkPlugStatus,
    val optimalValue: Int,
    val powerMult: Float,
    val accelMult: Float,
    val heatMult: Float,
    val isSputtering: Boolean,
    val mechanicComment: String,
)

object CarbFuelCalculator {
    /**
     * Optimal AFR slider value (0 = super Kering, 100 = super Basah).
     * High bore-up & racing fuel (Bensol/Metanol) crave richer fuel mixture!
     */
    fun optimalFor(engineSpecTier: Int, effectiveCc: Int, fuel: FuelType): Int {
        val boreShift = engineSpecTier * 4
        val ccShift = ((effectiveCc - 110) / 30f).roundToInt().coerceIn(0, 12)
        val fuelShift = when (fuel) {
            FuelType.BENSIN -> 0
            FuelType.PERTAMAX -> 4
            FuelType.BENSOL -> 9
            FuelType.METANOL -> 15
        }
        return (46 + boreShift + ccShift + fuelShift).coerceIn(38, 76)
    }

    fun evaluate(setting: Int, engineSpecTier: Int, effectiveCc: Int, fuel: FuelType): CarbEvalResult {
        val opt = optimalFor(engineSpecTier, effectiveCc, fuel)
        val diff = setting - opt // negative = Kering, positive = Basah
        return when {
            diff < -12 -> CarbEvalResult(
                status = SparkPlugStatus.KERING,
                optimalValue = opt,
                powerMult = 0.99f,
                accelMult = 1.045f,
                heatMult = 1.24f + abs(diff + 12) * 0.008f,
                isSputtering = false,
                mechanicComment = "Kekeringan nih, businya putih! Tarikan enteng tapi rawan jebol panas.",
            )
            diff > 12 -> CarbEvalResult(
                status = SparkPlugStatus.BASAH,
                optimalValue = opt,
                powerMult = 0.87f - (diff - 12) * 0.002f,
                accelMult = 0.88f,
                heatMult = 0.90f,
                isSputtering = true,
                mechanicComment = "Kebasahan nih, businya hitam! Motor jadi brebet, ngebul, dan lemot.",
            )
            else -> {
                val closeness = 1f - (abs(diff) / 14f).coerceIn(0f, 1f)
                CarbEvalResult(
                    status = SparkPlugStatus.PAS,
                    optimalValue = opt,
                    powerMult = 1.02f + closeness * 0.06f,
                    accelMult = 1.02f + closeness * 0.05f,
                    heatMult = 0.95f,
                    isSputtering = false,
                    mechanicComment = if (closeness > 0.72f) {
                        "Busi coklat bata mantap! Spuyer udah pas banget, tenaga keluar maksimal."
                    } else {
                        "Settingan udah lumayan pas, tinggal geser dikit lagi biar makin jos."
                    },
                )
            }
        }
    }
}

/**
 * Persistent Story Rivals — escalating difficulty up to Sleep Engine FFA boss!
 */
data class StoryRivalDef(
    val id: String,
    val order: Int,
    val name: String,
    val nickname: String,
    val bikeId: String,
    val engineTier: Int,
    val partLevel: Int,
    val distance: RaceDistance,
    val venue: TrackVenue,
    val style: RivalStyle,
    val rewardCoins: Int,
    val rewardRarePartId: String,
    val tauntBefore: String,
    val quoteLose: String,
)

object StoryRivalCatalog {
    val rivals: List<StoryRivalDef> = listOf(
        StoryRivalDef(
            id = "rv_1_dodi",
            order = 1,
            name = "Dodi Kopdar",
            nickname = "Si Knalpot Brong",
            bikeId = "mio_karbu",
            engineTier = 1,
            partLevel = 2,
            distance = RaceDistance.M201,
            venue = TrackVenue.MINIMARKET,
            style = RivalStyle.LAUNCH_PRO,
            rewardCoins = 1200,
            rewardRarePartId = "rare_piston_forged",
            tauntBefore = "Motor lu masih standar? Sini gua ajarin start di depan minimarket!",
            quoteLose = "Lah kok bisa ngebut sih motor lu...",
        ),
        StoryRivalDef(
            id = "rv_2_rehan",
            order = 2,
            name = "Rehan Jupie",
            nickname = "Jagoan Gang",
            bikeId = "jupiter_z",
            engineTier = 2,
            partLevel = 3,
            distance = RaceDistance.M201,
            venue = TrackVenue.JALAN_TOL,
            style = RivalStyle.BALANCED,
            rewardCoins = 2200,
            rewardRarePartId = "rare_cvt_carbon",
            tauntBefore = "Dodi cerita lu kenceng. Ayo buktiin lawan Jupiter gua!",
            quoteLose = "Oke deh, gua akui operan lu rapi banget.",
        ),
        StoryRivalDef(
            id = "rv_3_bayu",
            order = 3,
            name = "Bayu Asap",
            nickname = "Raja 2-Tak Jembatan",
            bikeId = "f1zr",
            engineTier = 3,
            partLevel = 4,
            distance = RaceDistance.M402,
            venue = TrackVenue.JEMBATAN,
            style = RivalStyle.TWO_STROKE_BEAST,
            rewardCoins = 3800,
            rewardRarePartId = "rare_ecu_motec",
            tauntBefore = "Di jembatan licin gini, bau oli samping gua yang bakal lu cium!",
            quoteLose = "Gila, mesin 2-tak gua kesalip di 402m!",
        ),
        StoryRivalDef(
            id = "rv_4_koko",
            order = 4,
            name = "Koko Jambret",
            nickname = "RX King Legendaris",
            bikeId = "rx_king",
            engineTier = 4,
            partLevel = 4,
            distance = RaceDistance.M402,
            venue = TrackVenue.JALAN_TOL,
            style = RivalStyle.TWO_STROKE_BEAST,
            rewardCoins = 5500,
            rewardRarePartId = "rare_knalpot_akra",
            tauntBefore = "Nguook dulu bos! Berani tarung 402m lawan Raja Jalanan?",
            quoteLose = "Serius ini motor lu kenceng banget, ambil dah knalpot gua!",
        ),
        StoryRivalDef(
            id = "rv_5_angga",
            order = 5,
            name = "Angga Pro-Arm",
            nickname = "Monster Sirkuit",
            bikeId = "nsr_150",
            engineTier = 4,
            partLevel = 5,
            distance = RaceDistance.M800,
            venue = TrackVenue.SIRKUIT,
            style = RivalStyle.TOP_END_KING,
            rewardCoins = 8000,
            rewardRarePartId = "rare_noken_factory",
            tauntBefore = "Sirkuit ini punya gua. NSR gua nggak pernah kalah di 800m!",
            quoteLose = "Mantap! Lu siap ketemu bos terakhir...",
        ),
        StoryRivalDef(
            id = "rv_6_dewa",
            order = 6,
            name = "Bos Hendra FFA",
            nickname = "Raja Rangka Rebah 300++",
            bikeId = "sleep_ffa_300",
            engineTier = 5,
            partLevel = 5,
            distance = RaceDistance.M402,
            venue = TrackVenue.SIRKUIT,
            style = RivalStyle.TOP_END_KING,
            rewardCoins = 15000,
            rewardRarePartId = "rare_kruk_billet",
            tauntBefore = "Rangka Rebah FFA gua siap bikin lu nangis di garis finish!",
            quoteLose = "Lu beneran legenda Balap Malam sekarang...",
        ),
    )

    fun byId(id: String): StoryRivalDef? = rivals.firstOrNull { it.id == id }
    fun nextUndefeated(defeatedIds: Set<String>): StoryRivalDef? =
        rivals.firstOrNull { it.id !in defeatedIds }
}

/**
 * Oil service condition labels.
 */
object OilServiceHelper {
    fun labelFor(oilPercent: Int): String = when {
        oilPercent >= 70 -> "Bagus"
        oilPercent >= 35 -> "Lumayan"
        else -> "Jelek"
    }

    fun colorHexFor(oilPercent: Int): Long = when {
        oilPercent >= 70 -> 0xFF00E676
        oilPercent >= 35 -> 0xFFFFB300
        else -> 0xFFFF1744
    }

    fun serviceCostFor(bike: BikeDefinition, oilPercent: Int): Int {
        val base = if (bike.price > 0) (bike.price * 0.045f).roundToInt() else 120
        val wearMult = 1f + ((100 - oilPercent.coerceIn(0, 100)) / 100f) * 1.1f
        return (base * wearMult).roundToInt().coerceIn(90, 950)
    }

    fun powerMultFor(oilPercent: Int): Float = when {
        oilPercent >= 70 -> 1.00f
        oilPercent >= 35 -> 0.94f
        else -> 0.85f
    }

    fun heatMultFor(oilPercent: Int): Float = when {
        oilPercent >= 70 -> 1.00f
        oilPercent >= 35 -> 1.14f
        else -> 1.34f
    }
}

/**
 * 2v2 Team race formats (both separate inside PLAY menu!).
 */
enum class Team2v2Format(val key: String, val label: String, val subtitle: String) {
    FOUR_PACK("4pack", "4 Motor Bareng", "Semua 4 motor start & kelihatan bareng di 1 trek!"),
    RELAY("relay", "Gantian", "Race 1 kamu balap, Race 2 teman setim AI yang balap (nonton)!"),
}

/**
 * Jockey modes inside PLAY menu.
 */
enum class JockeyControlMode(val key: String, val label: String) {
    SELF("self", "Sendiri"),
    RENTAL("rental", "Joki Sewa"),
    PERMANENT("permanent", "Joki Permanen"),
    SECOND("second", "Joki Kedua"),
    ROOKIE("rookie", "Raka (Cadangan)"),
}

/**
 * One-race Rental Jockeys (paid upfront before race start).
 */
data class RentalJockeyDef(
    val id: String,
    val name: String,
    val tierLabel: String,
    val weightKg: Int,
    val skillRating: Float, // 0.35 .. 0.96
    val launchDelaySec: Float,
    val shiftAccuracy: Float,
    val overheatRiskMult: Float,
    val rentCost: Int,
    val helmetHex: Long,
    val shirtHex: Long,
    val note: String,
)

object RentalJockeyCatalog {
    val all: List<RentalJockeyDef> = listOf(
        RentalJockeyDef(
            id = "rj_murah",
            name = "Udin Santai",
            tierLabel = "Murah",
            weightKg = 78,
            skillRating = 0.48f,
            launchDelaySec = 0.24f,
            shiftAccuracy = 0.56f,
            overheatRiskMult = 1.25f,
            rentCost = 150,
            helmetHex = 0xFF94A3B8,
            shirtHex = 0xFF475569,
            note = "Agak berat, kadang telat oper & start",
        ),
        RentalJockeyDef(
            id = "rj_tengah",
            name = "Bima Tengah",
            tierLabel = "Menengah",
            weightKg = 62,
            skillRating = 0.72f,
            launchDelaySec = 0.14f,
            shiftAccuracy = 0.78f,
            overheatRiskMult = 1.00f,
            rentCost = 380,
            helmetHex = 0xFF38BDF8,
            shirtHex = 0xFF0369A1,
            note = "Berat standar, oper gigi lumayan rapi",
        ),
        RentalJockeyDef(
            id = "rj_pro",
            name = "Raka Pro",
            tierLabel = "Pro",
            weightKg = 47,
            skillRating = 0.91f,
            launchDelaySec = 0.06f,
            shiftAccuracy = 0.93f,
            overheatRiskMult = 0.78f,
            rentCost = 850,
            helmetHex = 0xFFF59E0B,
            shirtHex = 0xFFB45309,
            note = "Kurus ringan, start galak & pas hijau!",
        ),
    )

    fun byId(id: String): RentalJockeyDef = all.firstOrNull { it.id == id } ?: all.first()
}

/**
 * Permanent Team Jockeys (recruit once, level up, train, morale changes on win/loss).
 */
data class PermanentJockeyCandidate(
    val id: String,
    val name: String,
    val nickname: String,
    val baseWeightKg: Int,
    val baseSkill: Float,
    val recruitCost: Int,
    val winSalary: Int,
    val helmetHex: Long,
    val shirtHex: Long,
    val quoteBefore: String,
    val quoteWin: String,
    val quoteLose: String,
)

object PermanentJockeyCatalog {
    val all: List<PermanentJockeyCandidate> = listOf(
        PermanentJockeyCandidate(
            id = "pj_fajar",
            name = "Fajar Bocil",
            nickname = "Joki Ringan Kampung",
            baseWeightKg = 54,
            baseSkill = 0.62f,
            recruitCost = 2200,
            winSalary = 80,
            helmetHex = 0xFF22C55E,
            shirtHex = 0xFF15803D,
            quoteBefore = "Tenang bos, start hijau gua sikat!",
            quoteWin = "WOOO! Menang bos, gajian nih!",
            quoteLose = "Maaf bos, tadi agak kelewat oper...",
        ),
        PermanentJockeyCandidate(
            id = "pj_rido",
            name = "Rido Kalem",
            nickname = "Spesialis Mulus",
            baseWeightKg = 58,
            baseSkill = 0.70f,
            recruitCost = 3600,
            winSalary = 120,
            helmetHex = 0xFFEC4899,
            shirtHex = 0xFF9D174D,
            quoteBefore = "Gas santai tapi pasti masuk finish duluan.",
            quoteWin = "Rapi jali bos! Mesin juga aman dingin.",
            quoteLose = "Aduh, motor agak berat di atas nih bos.",
        ),
        PermanentJockeyCandidate(
            id = "pj_genta",
            name = "Genta Kilat",
            nickname = "Bakat Muda Sirkuit",
            baseWeightKg = 50,
            baseSkill = 0.76f,
            recruitCost = 5800,
            winSalary = 180,
            helmetHex = 0xFFA855F7,
            shirtHex = 0xFF6B21A8,
            quoteBefore = "Biar gua yang bikin rival lu pada diem!",
            quoteWin = "Gampang bos! Siap naik level nih!",
            quoteLose = "Sial, tadi ban agak spin pas launch!",
        ),
    )

    fun byId(id: String): PermanentJockeyCandidate? = all.firstOrNull { it.id == id }
}

data class ActivePermanentJockey(
    val candidateId: String,
    val level: Int = 1,
    val wins: Int = 0,
    val morale: Int = 75, // 0..100
    val weightKg: Int = 54,
    val trainedBonus: Float = 0f,
) {
    val candidate: PermanentJockeyCandidate
        get() = PermanentJockeyCatalog.byId(candidateId) ?: PermanentJockeyCatalog.all.first()

    val effectiveSkill: Float
        get() {
            val moraleMod = ((morale - 50) / 50f) * 0.14f
            val lvlBonus = (level - 1) * 0.042f
            return (candidate.baseSkill + lvlBonus + trainedBonus + moraleMod).coerceIn(0.35f, 0.99f)
        }

    val trainCost: Int
        get() = 450 + (level - 1) * 280

    val moraleLabel: String
        get() = when {
            morale >= 80 -> "Gacor (${morale}%)"
            morale >= 50 -> "Stabil (${morale}%)"
            else -> "Drop (${morale}%)"
        }
}
