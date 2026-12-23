package com.example.data

import java.util.Calendar
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Fuel grades available at the workshop.
 * Higher octane/racing fuel boosts HP, accel & top speed, but raises heat & blown-engine risk.
 */
enum class FuelType(
    val key: String,
    val label: String,
    val shortLabel: String,
    val powerMult: Float,
    val accelMult: Float,
    val topSpeedMult: Float,
    val heatMult: Float,
    val packCost: Int,
    val packRaces: Int,
    val note: String,
) {
    BENSIN(
        key = "bensin",
        label = "Bensin Biasa",
        shortLabel = "Bensin",
        powerMult = 1.00f,
        accelMult = 1.00f,
        topSpeedMult = 1.00f,
        heatMult = 0.96f,
        packCost = 0,
        packRaces = 999,
        note = "Gratis & dingin, cocok harian",
    ),
    PERTAMAX(
        key = "pertamax",
        label = "Pertamax 92",
        shortLabel = "Pertamax",
        powerMult = 1.06f,
        accelMult = 1.05f,
        topSpeedMult = 1.03f,
        heatMult = 1.08f,
        packCost = 180,
        packRaces = 5,
        note = "Pembakaran bersih +5% tenaga",
    ),
    BENSOL(
        key = "bensol",
        label = "Bensol Avgas",
        shortLabel = "Bensol",
        powerMult = 1.15f,
        accelMult = 1.13f,
        topSpeedMult = 1.07f,
        heatMult = 1.24f,
        packCost = 420,
        packRaces = 5,
        note = "Oktan tinggi! Mesin cepat panas",
    ),
    METANOL(
        key = "metanol",
        label = "Metanol Racing",
        shortLabel = "Metanol",
        powerMult = 1.26f,
        accelMult = 1.22f,
        topSpeedMult = 1.12f,
        heatMult = 1.44f,
        packCost = 850,
        packRaces = 4,
        note = "Gila buat drag! Wajib pendingin full",
    );

    val isFree: Boolean get() = this == BENSIN

    companion object {
        fun fromKey(key: String?): FuelType =
            entries.firstOrNull { it.key == key } ?: BENSIN
    }
}

enum class BikeCondition(
    val key: String,
    val label: String,
    val statMult: Float,
    val repairCostRatio: Float,
    val buyPriceRatio: Float,
    val sellPriceRatio: Float,
    val colorHex: Long,
) {
    SEHAT("sehat", "Sehat", 1.00f, 0.00f, 0.84f, 0.72f, 0xFF00E676),
    LUMAYAN("lumayan", "Lumayan", 0.89f, 0.14f, 0.66f, 0.56f, 0xFFFFB300),
    RONGSOK("rongsok", "Rongsok", 0.74f, 0.28f, 0.45f, 0.36f, 0xFFFF1744);

    companion object {
        fun fromKey(key: String?): BikeCondition =
            entries.firstOrNull { it.key == key } ?: SEHAT

        fun repairCostFor(bike: BikeDefinition, condition: BikeCondition): Int {
            if (condition == SEHAT) return 0
            val basePrice = if (bike.price > 0) bike.price else 1200
            return (basePrice * condition.repairCostRatio).roundToInt().coerceAtLeast(180)
        }

        fun sellValueFor(
            bike: BikeDefinition,
            upgrades: BikeUpgradeState,
            condition: BikeCondition,
        ): Int {
            val base = if (bike.price > 0) bike.price else if (bike.isTournamentReward) 22000 else 650
            val specVal = upgrades.engineSpec.upgradeCost * 0.42f
            val partVal = BikeCatalog.partsFor(bike).sumOf { part ->
                val lvl = upgrades.levelOf(part)
                if (lvl <= 1) 0 else (part.baseCost * (lvl - 1) * 0.55f).roundToInt()
            }
            return ((base + specVal + partVal) * condition.sellPriceRatio).roundToInt().coerceAtLeast(250)
        }
    }
}

data class UsedBikeListing(
    val id: String,
    val bikeId: String,
    val condition: BikeCondition,
    val colorIndex: Int,
    val askPrice: Int,
    val note: String,
)

object UsedMarketGenerator {
    private val notesHealthy = listOf("Tangan pertama, servis rutin", "Mesin kering, siap gas", "Surat lengkap, kinclong")
    private val notesOkay = listOf("Cat agak kusam, mesin oke", "Roller mulai aus sedikit", "Perlu stel klep ringan")
    private val notesRough = listOf("Lama nganggur di gudang", "Harus turun mesin ringan", "Murah banget, bahan project!")

    fun generateListings(count: Int = 6): List<UsedBikeListing> {
        val pool = BikeCatalog.allBikes.filter { !it.isTournamentReward && it.id != "beat_karbu" }
        return pool.shuffled().take(count).mapIndexed { idx, bike ->
            val roll = Random.nextInt(100)
            val cond = when {
                roll < 30 -> BikeCondition.SEHAT
                roll < 70 -> BikeCondition.LUMAYAN
                else -> BikeCondition.RONGSOK
            }
            val jitter = 0.93f + Random.nextFloat() * 0.12f
            val price = (bike.price * cond.buyPriceRatio * jitter).roundToInt().coerceAtLeast(350)
            val note = when (cond) {
                BikeCondition.SEHAT -> notesHealthy.random()
                BikeCondition.LUMAYAN -> notesOkay.random()
                BikeCondition.RONGSOK -> notesRough.random()
            }
            UsedBikeListing(
                id = "used_${System.nanoTime()}_$idx",
                bikeId = bike.id,
                condition = cond,
                colorIndex = Random.nextInt(bike.palette.size),
                askPrice = price,
                note = note,
            )
        }
    }
}

data class MechanicProfile(
    val id: String,
    val name: String,
    val title: String,
    val hireCost: Int,
    val discountFraction: Float, // 0.0 .. 0.32
    val heatReductionBonus: Float,
)

object MechanicCatalog {
    val all: List<MechanicProfile> = listOf(
        MechanicProfile("mech_default", "Mas Budi", "Mekanik Standar", 0, 0.00f, 0.00f),
        MechanicProfile("mech_sen", "Koh Hendra", "Montir Bubut", 2400, 0.12f, 0.05f),
        MechanicProfile("mech_nat", "Ustadz Tuning", "Tuner Nasional", 6500, 0.22f, 0.11f),
        MechanicProfile("mech_pro", "Prof. Kruk As", "Chief Engineer", 14000, 0.32f, 0.18f),
    )

    fun byId(id: String): MechanicProfile = all.firstOrNull { it.id == id } ?: all.first()
}

data class JockeyProfile(
    val id: String,
    val name: String,
    val weightKg: Int,
    val skillLevel: Int, // 1..5
    val hireCost: Int,
    val accelBonus: Float,       // light jockey -> sharper accel
    val wheelieDamping: Float,   // heavy jockey -> steadier, less wheelie
    val greenZoneBonus: Float,   // skilled jockey -> wider shift/launch window
    val reactionBonusSec: Float, // cleaner start reaction
    val tagline: String,
)

object JockeyCatalog {
    val all: List<JockeyProfile> = listOf(
        JockeyProfile("j_default", "Joki Amatir", 60, 1, 0, 0.00f, 0.05f, 0.00f, 0.00f, "Seimbang, gratis buat mulai"),
        JockeyProfile("j_raka", "Raka Kecil", 48, 2, 1600, 0.09f, -0.04f, 0.015f, 0.01f, "Super enteng! Akselerasi galak"),
        JockeyProfile("j_bagol", "Bagol Mantap", 72, 3, 2400, -0.02f, 0.32f, 0.030f, 0.02f, "Berisi & stabil, anti wheelie!"),
        JockeyProfile("j_dika", "Dika Pro", 52, 4, 5800, 0.07f, 0.14f, 0.055f, 0.035f, "Reflek cepat & zona hijau lebar"),
        JockeyProfile("j_zein", "Zein Maestro", 49, 5, 11500, 0.11f, 0.22f, 0.078f, 0.05f, "Legenda drag, start & oper presisi"),
    )

    fun byId(id: String): JockeyProfile = all.firstOrNull { it.id == id } ?: all.first()
}

data class SponsorProfile(
    val id: String,
    val name: String,
    val bonusPerWin: Int,
    val minWins: Int,
    val minTournamentWins: Int,
    val tagline: String,
)

object SponsorCatalog {
    val all: List<SponsorProfile> = listOf(
        SponsorProfile("sp_warkop", "Warkop Jaya", 100, 0, 0, "Kopi gratis + bonus menang kecil"),
        SponsorProfile("sp_oli", "Oli Kilat Racing", 280, 5, 0, "Syarat: 5 kemenangan"),
        SponsorProfile("sp_ban", "Ban Aspal Malam", 580, 15, 0, "Syarat: 15 kemenangan"),
        SponsorProfile("sp_sultan", "Sultan Motorsport", 1250, 25, 1, "Syarat: 25 menang & 1× Juara Turnamen"),
    )

    fun byId(id: String): SponsorProfile = all.firstOrNull { it.id == id } ?: all.first()
}

data class DailyMissionDef(
    val id: String,
    val title: String,
    val goal: Int,
    val rewardCoins: Int,
    val bonusFuelPack: FuelType? = null,
)

object DailyMissionCatalog {
    fun currentDayKey(): Int {
        val cal = Calendar.getInstance()
        return cal.get(Calendar.YEAR) * 366 + cal.get(Calendar.DAY_OF_YEAR)
    }

    private val templates = listOf(
        DailyMissionDef("win_bebek", "Menang 3× pakai motor Bebek", 3, 950, FuelType.PERTAMAX),
        DailyMissionDef("sub8_201", "Tembus di bawah 8.0 dtk di 201m", 1, 1400, FuelType.BENSOL),
        DailyMissionDef("win_bet", "Menang taruhan 1×", 1, 1100),
        DailyMissionDef("race_2t", "Balap 2× pakai motor 2-Tak", 2, 900, FuelType.PERTAMAX),
        DailyMissionDef("win_official", "Menang 2× di Drag Resmi", 2, 1300),
        DailyMissionDef("win_team", "Menang 1× Balap Tim 2v2", 1, 1650, FuelType.BENSOL),
        DailyMissionDef("race_sleep", "Geber 2× motor Rangka Rebah", 2, 1800, FuelType.METANOL),
        DailyMissionDef("win_any", "Menang 4 balapan hari ini", 4, 1200),
    )

    fun missionsForDay(dayKey: Int): List<DailyMissionDef> {
        val start = kotlin.math.abs(dayKey) % templates.size
        return List(4) { i -> templates[(start + i * 2) % templates.size] }.distinctBy { it.id }
    }
}

enum class PhotoBackground(val key: String, val label: String) {
    GARAGE("garage", "Garasi"),
    NIGHT_STREET("street", "Jalan Malam"),
    CIRCUIT("circuit", "Sirkuit"),
    BEACH("beach", "Pantai");

    companion object {
        fun fromKey(key: String?): PhotoBackground =
            entries.firstOrNull { it.key == key } ?: GARAGE
    }
}

data class DynoPoint(
    val rpm: Int,
    val hp: Float,
    val torqueNm: Float,
)

data class DynoResult(
    val points: List<DynoPoint>,
    val peakHp: Float,
    val peakHpRpm: Int,
    val peakTorqueNm: Float,
    val peakTorqueRpm: Int,
    val mechanicComment: String,
    val rpmLimit: Int,
)

object DynoCalculator {
    fun runDyno(
        bike: BikeDefinition,
        upgrades: BikeUpgradeState,
        stats: ComputedBikeStats,
        condition: BikeCondition,
        fuel: FuelType,
    ): DynoResult {
        val rpmLimit = stats.rpmLimit.coerceIn(9000, 15000)
        val steps = 22
        val minRpm = 2000
        val peakHpFrac = if (bike.isTwoStroke) 0.87f else if (bike.transmission.isManual) 0.82f else 0.76f
        val peakTqFrac = if (bike.isTwoStroke) 0.68f else if (bike.transmission.isManual) 0.62f else 0.56f
        val peakHpTarget = stats.powerHp
        val peakHpRpmTarget = (rpmLimit * peakHpFrac).roundToInt()

        val points = mutableListOf<DynoPoint>()
        var bestHp = 0f
        var bestHpRpm = minRpm
        var bestTq = 0f
        var bestTqRpm = minRpm

        val klepBoost = (upgrades.levelOf(UpgradePart.KLEP) - 1) * 0.028f
        val nokenBoost = (upgrades.levelOf(UpgradePart.NOKEN_AS) - 1) * 0.032f

        for (i in 0..steps) {
            val frac = i.toFloat() / steps.toFloat()
            val rpm = (minRpm + (rpmLimit - minRpm) * frac).roundToInt()
            val norm = rpm.toFloat() / rpmLimit.toFloat()

            // Realistic bell-like dyno curve shifted by transmission, 2-stroke band & cam/valve upgrades
            val spread = if (bike.isTwoStroke) 0.24f else 0.31f + nokenBoost
            val distHp = (norm - peakHpFrac) / spread
            var hpCurve = exp((-distHp * distHp * 1.45f).toDouble()).toFloat()
            // Top-end falloff softens when klep & noken as are upgraded
            if (norm > peakHpFrac) {
                val dropPenalty = ((norm - peakHpFrac) * (1.25f - klepBoost - nokenBoost)).coerceAtLeast(0f)
                hpCurve *= (1f - dropPenalty * 0.45f).coerceIn(0.45f, 1.0f)
            }
            val hp = (peakHpTarget * hpCurve.coerceIn(0.14f, 1.0f))

            // Torque (Nm) derived from HP: Nm = HP * 7024 / RPM (approx metric PS->HP)
            val distTq = (norm - peakTqFrac) / 0.34f
            val baseTq = (peakHpTarget * 7024f / max(peakHpRpmTarget, 4000).toFloat()) * 1.18f
            val tq = (baseTq * exp((-distTq * distTq * 1.15f).toDouble()).toFloat()).coerceAtLeast(hp * 0.35f)

            points.add(DynoPoint(rpm = rpm, hp = hp, torqueNm = tq))
            if (hp > bestHp) {
                bestHp = hp
                bestHpRpm = rpm
            }
            if (tq > bestTq) {
                bestTq = tq
                bestTqRpm = rpm
            }
        }

        val klepLvl = upgrades.levelOf(UpgradePart.KLEP)
        val nokenLvl = upgrades.levelOf(UpgradePart.NOKEN_AS)
        val ecuLvl = upgrades.levelOf(UpgradePart.KARBU_ECU)
        val radLvl = upgrades.levelOf(UpgradePart.RADIATOR)

        val comment = when {
            condition == BikeCondition.RONGSOK -> "Mesin pincang nih bos! Servis dulu biar tenaganya balik."
            condition == BikeCondition.LUMAYAN -> "Lumayan, tapi kondisi belum 100%. Benerin dikit makin jos."
            stats.heatRiskLabel == "RAWAN JEBOL!" -> "Power gila tapi rawan jebol! Tambah Radiator & Kruk As dulu."
            fuel == FuelType.METANOL && radLvl < 3 -> "Metanol bikin HP melonjak, tapi ati-ati panas di trek jauh!"
            klepLvl <= 2 && upgrades.engineSpecTier >= 2 -> "Tenaga atasnya loyo, coba gedein klep biar plong."
            nokenLvl <= 2 && upgrades.engineSpecTier >= 2 -> "Noken as masih standar nih, nafas tengah kurang galak."
            ecuLvl <= 2 && stats.powerHp > 14f -> "Limiter kependekan, upgrade ECU/CDI biar tembus 15.000 RPM!"
            bestHp >= 35f -> "Edan! Grafik melambung tinggi, siap sikat kelas FFA!"
            bestHp >= 20f -> "Settingan udah enak banget, tinggal jaga reaksi start!"
            else -> "Kurva rapi & adem. Naik bore up atau BBM racing buat loncatan HP."
        }

        return DynoResult(
            points = points,
            peakHp = bestHp,
            peakHpRpm = bestHpRpm,
            peakTorqueNm = bestTq,
            peakTorqueRpm = bestTqRpm,
            mechanicComment = comment,
            rpmLimit = rpmLimit,
        )
    }
}
