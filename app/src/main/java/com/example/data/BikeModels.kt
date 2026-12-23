package com.example.data

import androidx.compose.ui.graphics.Color
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.roundToInt

enum class TransmissionType(val label: String, val isManual: Boolean) {
    MATIC("Matic CVT", false),
    BEBEK_MANUAL("Bebek Manual", true),
    MANUAL_KOPLING("Manual Kopling", true),
}

enum class WheelStyle {
    SPOKE, // Jari-jari
    CAST_5, // Palang 5
    CAST_SPORT, // Palang sporty / Y-spoke
}

enum class BikeBodyStyle {
    BEAT_KARBU,
    SUPRA_KPH,
    SATRIA_FU,
    BEAT_DELUXE,
    MX_KING,
    VARIO_OLD,
    VARIO_GEN2,
    PCX,
    MIO_KARBU,
    MIO_J,
    AEROX,
    NMAX,
    JUPITER_Z,
    VEGA_R,
    F1ZR,
    RX_KING,
}

enum class RaceDistance(
    val key: String,
    val meters: Float,
    val label: String,
    val mapName: String,
    val hint: String,
    val coinMultiplier: Float,
    val skyTopHex: Long,
    val skyBottomHex: Long,
) {
    M201(
        key = "201m",
        meters = 201f,
        label = "201m",
        mapName = "Jl. Sudirman Malam",
        hint = "Start & akselerasi paling menentukan",
        coinMultiplier = 1.25f,
        skyTopHex = 0xFF060914,
        skyBottomHex = 0xFF1A2238,
    ),
    M401(
        key = "401m",
        meters = 401f,
        label = "401m",
        mapName = "Tol Ringroad",
        hint = "Seimbang antara start & top end",
        coinMultiplier = 2.15f,
        skyTopHex = 0xFF0B081B,
        skyBottomHex = 0xFF211A3D,
    ),
    M800(
        key = "800m",
        meters = 800f,
        label = "800m",
        mapName = "Lurusan Pelabuhan",
        hint = "Oper gigi rapi & top speed penting",
        coinMultiplier = 3.35f,
        skyTopHex = 0xFF06131D,
        skyBottomHex = 0xFF122C3B,
    ),
    M1000(
        key = "1km",
        meters = 1000f,
        label = "1km",
        mapName = "Jembatan Suramadu",
        hint = "Gigi atas & nafas mesin panjang",
        coinMultiplier = 4.45f,
        skyTopHex = 0xFF14091B,
        skyBottomHex = 0xFF2B1732,
    ),
    M2000(
        key = "2km",
        meters = 2000f,
        label = "2km",
        mapName = "Jalur Pantura",
        hint = "Full top speed & endurance malam",
        coinMultiplier = 6.5f,
        skyTopHex = 0xFF081214,
        skyBottomHex = 0xFF182A2E,
    );

    companion object {
        fun fromKey(key: String?): RaceDistance =
            entries.firstOrNull { it.key == key } ?: M201
    }
}

enum class EngineSpec(
    val tier: Int,
    val displayName: String,
    val shortPistonLabel: String,
    val targetPistonMm: Float,
    val boreStepOffsetMm: Float,
    val speedBonusKmh: Float,
    val accelBonus: Float,
    val powerBonusHp: Float,
    val upgradeCost: Int,
) {
    STANDAR(0, "Standar", "Standar", 0f, 0f, 0f, 0f, 0f, 0),
    BORE_UP_54(1, "Bore Up 54", "54", 54f, 2.5f, 6f, 0.13f, 2.4f, 450),
    BORE_UP_58(2, "Bore Up 58", "58", 58f, 5.0f, 13f, 0.27f, 5.2f, 1100),
    BORE_UP_62(3, "Bore Up 62", "62", 62f, 7.5f, 21f, 0.42f, 8.8f, 2200),
    BORE_UP_66(4, "Bore Up 66", "66", 66f, 10.0f, 30f, 0.58f, 13.0f, 3900),
    SPEK_DEWA(5, "Spek Dewa", "Spek Dewa", 70f, 13.0f, 40f, 0.78f, 18.0f, 6500);

    companion object {
        fun fromTier(tier: Int): EngineSpec =
            entries.firstOrNull { it.tier == tier.coerceIn(0, entries.lastIndex) } ?: STANDAR
    }
}

enum class UpgradePart(
    val key: String,
    val displayName: String,
    val description: String,
    val baseCost: Int,
    val speedPerLevel: Float,
    val accelPerLevel: Float,
    val powerPerLevel: Float,
    val manualOnly: Boolean = false,
    val maticOnly: Boolean = false,
) {
    PISTON("piston", "Piston", "Kompresi & tarikan atas makin galak", 160, 0.95f, 0.042f, 0.70f),
    KLEP("klep", "Klep", "Aliran udara-bensin makin plong", 150, 0.85f, 0.036f, 0.60f),
    NOKEN_AS("noken_as", "Noken As", "Lift & durasi mantap di RPM tinggi", 170, 1.05f, 0.040f, 0.75f),
    KNALPOT("knalpot", "Knalpot", "Ubah knalpot jadi racing & titanium", 140, 0.75f, 0.034f, 0.55f),
    KARBU_ECU("karbu_ecu", "ECU / CDI", "Naikkan limit RPM +1.000 per level", 180, 1.00f, 0.045f, 0.85f),
    BAN("ban", "Ban", "Ban makin lebar + sidewall racing", 130, 0.30f, 0.052f, 0.20f),
    CVT("cvt", "CVT & Velg", "Akselerasi matic + ubah velg racing", 190, 0.85f, 0.062f, 0.65f, maticOnly = true),
    GEAR_SET("gear_set", "Gear Set & Velg", "Rasio gigi rapat + ubah velg racing", 190, 1.15f, 0.060f, 0.70f, manualOnly = true);

    fun titleFor(bike: BikeDefinition): String = when (this) {
        KARBU_ECU -> if (bike.isInjection) "ECU Racing" else "CDI Racing"
        else -> displayName
    }

    fun costForNextLevel(currentLevel: Int): Int {
        val mult = when (currentLevel) {
            1 -> 1.0f
            2 -> 1.9f
            3 -> 3.1f
            else -> 4.8f
        }
        return (baseCost * mult).toInt()
    }
}

data class BikeColorOption(
    val name: String,
    val primaryHex: Long,
    val accentHex: Long,
) {
    val primaryColor: Color get() = Color(primaryHex)
    val accentColor: Color get() = Color(accentHex)
}

data class BikeDefinition(
    val id: String,
    val name: String,
    val shortName: String,
    val stockBoreMm: Float,
    val strokeMm: Float,
    val transmission: TransmissionType,
    val isInjection: Boolean,
    val isTwoStroke: Boolean = false,
    val price: Int,
    val bodyStyle: BikeBodyStyle,
    val wheelStyle: WheelStyle,
    val baseTopSpeedKmh: Float,
    val baseAccel: Float,
    val basePowerHp: Float,
    val baseWeightKg: Float,
    val tagline: String,
    val defaultColorIndex: Int = 0,
    val palette: List<BikeColorOption>,
) {
    val stockCc: Int
        get() = ((PI / 4.0) * stockBoreMm * stockBoreMm * strokeMm / 1000.0).roundToInt()

    val ccLabel: String get() = "${stockCc}cc"
}

data class BikeVisualUpgrades(
    val exhaustLevel: Int = 1,
    val rimLevel: Int = 1,
    val tireLevel: Int = 1,
)

data class BikeUpgradeState(
    val engineSpecTier: Int = 0,
    val partLevels: Map<String, Int> = emptyMap(),
) {
    val engineSpec: EngineSpec get() = EngineSpec.fromTier(engineSpecTier)

    fun levelOf(part: UpgradePart): Int = (partLevels[part.key] ?: 1).coerceIn(1, 5)

    /**
     * Exact RPM rev limit controlled by ECU / CDI upgrade level:
     * Lv 1 = 9.000 RPM, Lv 2 = 10.000, Lv 3 = 11.000, Lv 4 = 12.000, Lv 5 = 13.000 RPM
     */
    fun rpmLimit(): Int = 8000 + levelOf(UpgradePart.KARBU_ECU) * 1000

    /**
     * Visual upgrades passed directly to BikeRenderer so parts visibly change on the bike!
     */
    fun visualUpgradesFor(bike: BikeDefinition): BikeVisualUpgrades {
        val rimPart = if (bike.transmission.isManual) UpgradePart.GEAR_SET else UpgradePart.CVT
        return BikeVisualUpgrades(
            exhaustLevel = levelOf(UpgradePart.KNALPOT),
            rimLevel = levelOf(rimPart),
            tireLevel = levelOf(UpgradePart.BAN),
        )
    }

    /**
     * Real piston bore diameter after bore up.
     * If stock bore is smaller than spec piston (e.g. Beat 50mm -> 54/58/62/66/70), use spec piston.
     * If stock bore is already bigger (e.g. Satria FU 62mm, PCX 60mm), add progressive offset so CC always climbs!
     */
    fun effectiveBoreMm(bike: BikeDefinition): Float {
        if (engineSpec == EngineSpec.STANDAR) return bike.stockBoreMm
        return max(engineSpec.targetPistonMm, bike.stockBoreMm + engineSpec.boreStepOffsetMm)
    }

    /** Exact cylinder displacement from π/4 × bore² × stroke / 1000 */
    fun effectiveCc(bike: BikeDefinition): Int {
        val bore = effectiveBoreMm(bike).toDouble()
        val stroke = bike.strokeMm.toDouble()
        return ((PI / 4.0) * bore * bore * stroke / 1000.0).roundToInt()
    }

    fun isAllPartsMaxedFor(bike: BikeDefinition): Boolean =
        BikeCatalog.partsFor(bike).all { levelOf(it) >= 5 }

    fun displaySpecLabel(bike: BikeDefinition): String {
        val allMaxed = isAllPartsMaxedFor(bike)
        return if (allMaxed) {
            when (engineSpec) {
                EngineSpec.STANDAR -> "Standar Free"
                EngineSpec.SPEK_DEWA -> "Spek Dewa Free"
                else -> "${engineSpec.shortPistonLabel} Free"
            }
        } else {
            engineSpec.displayName
        }
    }

    fun withEngineTier(tier: Int): BikeUpgradeState = copy(engineSpecTier = tier.coerceIn(0, 5))

    fun withPartLevel(part: UpgradePart, level: Int): BikeUpgradeState =
        copy(partLevels = partLevels + (part.key to level.coerceIn(1, 5)))
}

data class ComputedBikeStats(
    val effectiveCc: Int,
    val effectiveBoreMm: Float,
    val rpmLimit: Int,
    val topSpeedKmh: Float,
    val accelRating: Float,
    val powerHp: Float,
    val gripBonus: Float,
    val shiftWindowBonus: Float,
    val estimated201mSec: Float,
)

object BikeCatalog {
    // All 16 Indonesian motorcycles with real-world bore x stroke, CC, HP, and realistic stock top speed!
    val allBikes: List<BikeDefinition> = listOf(
        BikeDefinition(
            id = "beat_karbu",
            name = "Honda Beat Karbu",
            shortName = "Beat Karbu",
            stockBoreMm = 50.0f,
            strokeMm = 55.0f, // 108cc -> ~110cc class; 54mm=126cc, 58mm=145cc!
            transmission = TransmissionType.MATIC,
            isInjection = false,
            price = 0,
            bodyStyle = BikeBodyStyle.BEAT_KARBU,
            wheelStyle = WheelStyle.CAST_5,
            baseTopSpeedKmh = 96f,
            baseAccel = 1.08f,
            basePowerHp = 8.2f,
            baseWeightKg = 89f,
            tagline = "Matic ringan sejuta umat, pas buat pemula!",
            palette = listOf(
                BikeColorOption("Merah", 0xFFD92638, 0xFFF8FAFC),
                BikeColorOption("Putih", 0xFFE8EEF5, 0xFFEF4444),
                BikeColorOption("Biru", 0xFF2563EB, 0xFFFDE047),
                BikeColorOption("Hitam", 0xFF262D3B, 0xFFFF9800),
            ),
        ),
        BikeDefinition(
            id = "mio_karbu",
            name = "Yamaha Mio Karbu",
            shortName = "Mio Karbu",
            stockBoreMm = 50.0f,
            strokeMm = 57.9f, // 113.7cc
            transmission = TransmissionType.MATIC,
            isInjection = false,
            price = 850,
            bodyStyle = BikeBodyStyle.MIO_KARBU,
            wheelStyle = WheelStyle.CAST_5,
            baseTopSpeedKmh = 95f,
            baseAccel = 1.12f,
            basePowerHp = 8.3f,
            baseWeightKg = 87f,
            tagline = "Legenda matic enteng, tarikan bawah galak.",
            palette = listOf(
                BikeColorOption("Putih", 0xFFE2E8F0, 0xFFE11D48),
                BikeColorOption("Merah", 0xFFDC2626, 0xFFF8FAFC),
                BikeColorOption("Kuning", 0xFFEAB308, 0xFF1E293B),
                BikeColorOption("Hijau", 0xFF16A34A, 0xFFFDE047),
            ),
        ),
        BikeDefinition(
            id = "vega_r",
            name = "Yamaha Vega R",
            shortName = "Vega R",
            stockBoreMm = 51.0f,
            strokeMm = 54.0f, // 110.3cc
            transmission = TransmissionType.BEBEK_MANUAL,
            isInjection = false,
            price = 1050,
            bodyStyle = BikeBodyStyle.VEGA_R,
            wheelStyle = WheelStyle.SPOKE,
            baseTopSpeedKmh = 102f,
            baseAccel = 1.14f,
            basePowerHp = 8.9f,
            baseWeightKg = 92f,
            tagline = "Bebek ramping ringan, bandel diajak ngebut.",
            palette = listOf(
                BikeColorOption("Biru Perak", 0xFF1D4ED8, 0xFFE2E8F0),
                BikeColorOption("Merah Hitam", 0xFFB91C1C, 0xFF1E293B),
                BikeColorOption("Silver", 0xFF94A3B8, 0xFFEF4444),
                BikeColorOption("Hitam", 0xFF1E2430, 0xFFF59E0B),
            ),
        ),
        BikeDefinition(
            id = "supra_kph",
            name = "Honda Supra X 125 KPH",
            shortName = "Supra KPH",
            stockBoreMm = 52.4f,
            strokeMm = 57.9f, // 124.8cc
            transmission = TransmissionType.BEBEK_MANUAL,
            isInjection = false,
            price = 1200,
            bodyStyle = BikeBodyStyle.SUPRA_KPH,
            wheelStyle = WheelStyle.SPOKE,
            baseTopSpeedKmh = 105f,
            baseAccel = 1.16f,
            basePowerHp = 9.8f,
            baseWeightKg = 96f,
            tagline = "Bebek legenda bapak, irit tapi atasannya oke.",
            palette = listOf(
                BikeColorOption("Hitam Merah", 0xFF1F2633, 0xFFE11D48),
                BikeColorOption("Biru Perak", 0xFF1D4ED8, 0xFFCBD5E1),
                BikeColorOption("Merah", 0xFFBE123C, 0xFF1E293B),
                BikeColorOption("Hijau Botol", 0xFF0F766E, 0xFFE2E8F0),
            ),
        ),
        BikeDefinition(
            id = "jupiter_z",
            name = "Yamaha Jupiter Z",
            shortName = "Jupiter Z",
            stockBoreMm = 51.0f,
            strokeMm = 54.0f, // 110.3cc
            transmission = TransmissionType.BEBEK_MANUAL,
            isInjection = false,
            price = 1450,
            bodyStyle = BikeBodyStyle.JUPITER_Z,
            wheelStyle = WheelStyle.CAST_SPORT,
            baseTopSpeedKmh = 106f,
            baseAccel = 1.21f,
            basePowerHp = 9.6f,
            baseWeightKg = 96f,
            tagline = "Bebek balap legendaris, lincah & kencang.",
            palette = listOf(
                BikeColorOption("Biru Putih", 0xFF0284C7, 0xFFF8FAFC),
                BikeColorOption("Merah Hitam", 0xFFDC2626, 0xFF1E293B),
                BikeColorOption("Kuning Hitam", 0xFFEAB308, 0xFF111827),
                BikeColorOption("Hitam Emas", 0xFF1F2633, 0xFFF59E0B),
            ),
        ),
        BikeDefinition(
            id = "mio_j",
            name = "Yamaha Mio J",
            shortName = "Mio J",
            stockBoreMm = 50.0f,
            strokeMm = 57.9f, // 113.7cc
            transmission = TransmissionType.MATIC,
            isInjection = true,
            price = 1700,
            bodyStyle = BikeBodyStyle.MIO_J,
            wheelStyle = WheelStyle.CAST_5,
            baseTopSpeedKmh = 99f,
            baseAccel = 1.15f,
            basePowerHp = 8.9f,
            baseWeightKg = 92f,
            tagline = "Injeksi gesit & responsif buat jalanan malam.",
            palette = listOf(
                BikeColorOption("Putih Biru", 0xFFE2E8F0, 0xFF2563EB),
                BikeColorOption("Merah", 0xFFE11D48, 0xFF1E293B),
                BikeColorOption("Hitam", 0xFF1E2430, 0xFF22C55E),
                BikeColorOption("Biru", 0xFF2563EB, 0xFFFACC15),
            ),
        ),
        BikeDefinition(
            id = "satria_fu",
            name = "Suzuki Satria FU",
            shortName = "Satria FU",
            stockBoreMm = 62.0f,
            strokeMm = 48.8f, // 147.3cc
            transmission = TransmissionType.BEBEK_MANUAL,
            isInjection = false,
            price = 2800,
            bodyStyle = BikeBodyStyle.SATRIA_FU,
            wheelStyle = WheelStyle.CAST_SPORT,
            baseTopSpeedKmh = 128f,
            baseAccel = 1.44f,
            basePowerHp = 15.8f,
            baseWeightKg = 95f,
            tagline = "Ayam jago DOHC ramping, teriak di atas!",
            palette = listOf(
                BikeColorOption("Biru MotoGP", 0xFF0284C7, 0xFFFACC15),
                BikeColorOption("Putih Biru", 0xFFE2E8F0, 0xFF0EA5E9),
                BikeColorOption("Merah Hitam", 0xFFDC2626, 0xFF1E293B),
                BikeColorOption("Hitam Ungu", 0xFF272738, 0xFFA855F7),
            ),
        ),
        BikeDefinition(
            id = "beat_deluxe",
            name = "Honda Beat Deluxe",
            shortName = "Beat Deluxe",
            stockBoreMm = 47.0f,
            strokeMm = 63.1f, // 109.5cc
            transmission = TransmissionType.MATIC,
            isInjection = true,
            price = 3600,
            bodyStyle = BikeBodyStyle.BEAT_DELUXE,
            wheelStyle = WheelStyle.CAST_5,
            baseTopSpeedKmh = 99f,
            baseAccel = 1.14f,
            basePowerHp = 8.9f,
            baseWeightKg = 89f,
            tagline = "eSP injeksi irit & enteng, stop-and-go lincah.",
            palette = listOf(
                BikeColorOption("Hijau Doff", 0xFF2E5A4C, 0xFFD97706),
                BikeColorOption("Hitam Doff", 0xFF222834, 0xFFCBD5E1),
                BikeColorOption("Silver", 0xFF94A3B8, 0xFF0F172A),
                BikeColorOption("Biru Doff", 0xFF1E40AF, 0xFF38BDF8),
            ),
        ),
        BikeDefinition(
            id = "f1zr",
            name = "Yamaha F1ZR",
            shortName = "F1ZR",
            stockBoreMm = 52.0f,
            strokeMm = 52.0f, // 110.4cc 2-tak
            transmission = TransmissionType.BEBEK_MANUAL,
            isInjection = false,
            isTwoStroke = true,
            price = 4200,
            bodyStyle = BikeBodyStyle.F1ZR,
            wheelStyle = WheelStyle.CAST_SPORT,
            baseTopSpeedKmh = 124f,
            baseAccel = 1.50f,
            basePowerHp = 13.8f,
            baseWeightKg = 94f,
            tagline = "Bebek 2-tak legendaris, jambakan bawah super galak!",
            palette = listOf(
                BikeColorOption("Merah Putih", 0xFFDC2626, 0xFFF8FAFC),
                BikeColorOption("Biru Caltex", 0xFF0284C7, 0xFFFACC15),
                BikeColorOption("Hijau Toska", 0xFF0D9488, 0xFFF8FAFC),
                BikeColorOption("Hitam Oranye", 0xFF1E2430, 0xFFF97316),
            ),
        ),
        BikeDefinition(
            id = "mx_king",
            name = "Yamaha MX King",
            shortName = "MX King",
            stockBoreMm = 57.0f,
            strokeMm = 58.7f, // 149.7cc
            transmission = TransmissionType.MANUAL_KOPLING,
            isInjection = true,
            price = 5200,
            bodyStyle = BikeBodyStyle.MX_KING,
            wheelStyle = WheelStyle.CAST_SPORT,
            baseTopSpeedKmh = 124f,
            baseAccel = 1.40f,
            basePowerHp = 15.2f,
            baseWeightKg = 116f,
            tagline = "Kopling padat, torsi menengah & top end jos.",
            palette = listOf(
                BikeColorOption("Biru Racing", 0xFF1D4ED8, 0xFF06B6D4),
                BikeColorOption("Merah", 0xFFE11D48, 0xFFF8FAFC),
                BikeColorOption("Kuning Stabilo", 0xFFEAB308, 0xFF1E293B),
                BikeColorOption("Hitam Emas", 0xFF1E2430, 0xFFF59E0B),
            ),
        ),
        BikeDefinition(
            id = "vario_old",
            name = "Honda Vario LED Old",
            shortName = "Vario LED Old",
            stockBoreMm = 52.4f,
            strokeMm = 57.9f, // 124.8cc
            transmission = TransmissionType.MATIC,
            isInjection = true,
            price = 6800,
            bodyStyle = BikeBodyStyle.VARIO_OLD,
            wheelStyle = WheelStyle.CAST_SPORT,
            baseTopSpeedKmh = 107f,
            baseAccel = 1.22f,
            basePowerHp = 11.1f,
            baseWeightKg = 109f,
            tagline = "Matic langganan kopdar malam.",
            palette = listOf(
                BikeColorOption("Putih", 0xFFE2E8F0, 0xFFEF4444),
                BikeColorOption("Merah Marun", 0xFF9F1239, 0xFFFB7185),
                BikeColorOption("Hitam Doff", 0xFF1E2430, 0xFFFBBF24),
                BikeColorOption("Abu-Abu", 0xFF64748B, 0xFF38BDF8),
            ),
        ),
        BikeDefinition(
            id = "vario_gen2",
            name = "Honda Vario Gen 2",
            shortName = "Vario Gen 2",
            stockBoreMm = 57.3f,
            strokeMm = 57.9f, // 149.3cc
            transmission = TransmissionType.MATIC,
            isInjection = true,
            price = 8900,
            bodyStyle = BikeBodyStyle.VARIO_GEN2,
            wheelStyle = WheelStyle.CAST_SPORT,
            baseTopSpeedKmh = 114f,
            baseAccel = 1.30f,
            basePowerHp = 13.0f,
            baseWeightKg = 112f,
            tagline = "Matic berisi, tarikan bawah sampai atas padat.",
            palette = listOf(
                BikeColorOption("Merah Doff", 0xFFB91C1C, 0xFF1E293B),
                BikeColorOption("Putih Biru", 0xFFE5EAF2, 0xFF2563EB),
                BikeColorOption("Biru Doff", 0xFF1E3A8A, 0xFF38BDF8),
                BikeColorOption("Hitam Emas", 0xFF1C222D, 0xFFEAB308),
            ),
        ),
        BikeDefinition(
            id = "aerox",
            name = "Yamaha Aerox",
            shortName = "Aerox",
            stockBoreMm = 58.0f,
            strokeMm = 58.7f, // 155.1cc
            transmission = TransmissionType.MATIC,
            isInjection = true,
            price = 9800,
            bodyStyle = BikeBodyStyle.AEROX,
            wheelStyle = WheelStyle.CAST_SPORT,
            baseTopSpeedKmh = 121f,
            baseAccel = 1.38f,
            basePowerHp = 15.2f,
            baseWeightKg = 122f,
            tagline = "Matic gambot sporty VVA, garang di jalanan malam!",
            palette = listOf(
                BikeColorOption("Hitam Emas", 0xFF1E2430, 0xFFFACC15),
                BikeColorOption("Biru Racing", 0xFF1D4ED8, 0xFF38BDF8),
                BikeColorOption("Merah", 0xFFDC2626, 0xFFF8FAFC),
                BikeColorOption("Silver Cyan", 0xFF94A3B8, 0xFF06B6D4),
            ),
        ),
        BikeDefinition(
            id = "nmax",
            name = "Yamaha NMAX",
            shortName = "NMAX",
            stockBoreMm = 58.0f,
            strokeMm = 58.7f, // 155.1cc
            transmission = TransmissionType.MATIC,
            isInjection = true,
            price = 11400,
            bodyStyle = BikeBodyStyle.NMAX,
            wheelStyle = WheelStyle.CAST_SPORT,
            baseTopSpeedKmh = 119f,
            baseAccel = 1.34f,
            basePowerHp = 15.1f,
            baseWeightKg = 130f,
            tagline = "Maxi bongsor nyaman, torsi VVA halus tapi dalam.",
            palette = listOf(
                BikeColorOption("Hitam Doff", 0xFF1B202C, 0xFFD97706),
                BikeColorOption("Putih", 0xFFF1F5F9, 0xFF2563EB),
                BikeColorOption("Abu-Abu", 0xFF64748B, 0xFF0EA5E9),
                BikeColorOption("Merah Marun", 0xFF881337, 0xFFE2E8F0),
            ),
        ),
        BikeDefinition(
            id = "pcx",
            name = "Honda PCX",
            shortName = "Honda PCX",
            stockBoreMm = 60.0f,
            strokeMm = 55.5f, // 156.9cc
            transmission = TransmissionType.MATIC,
            isInjection = true,
            price = 12500,
            bodyStyle = BikeBodyStyle.PCX,
            wheelStyle = WheelStyle.CAST_SPORT,
            baseTopSpeedKmh = 118f,
            baseAccel = 1.33f,
            basePowerHp = 15.8f,
            baseWeightKg = 131f,
            tagline = "Maxi bongsor 4-valve mewah sekaligus kencang.",
            palette = listOf(
                BikeColorOption("Putih Mutiara", 0xFFF1F5F9, 0xFF3B82F6),
                BikeColorOption("Hitam Sultan", 0xFF1B202C, 0xFFD97706),
                BikeColorOption("Merah Marun", 0xFF881337, 0xFFE2E8F0),
                BikeColorOption("Silver Titanium", 0xFF7B8798, 0xFF0EA5E9),
            ),
        ),
        BikeDefinition(
            id = "rx_king",
            name = "Yamaha RX King",
            shortName = "RX King",
            stockBoreMm = 58.0f,
            strokeMm = 51.0f, // 134.7cc (~135cc 2-tak!)
            transmission = TransmissionType.MANUAL_KOPLING,
            isInjection = false,
            isTwoStroke = true,
            price = 14500,
            bodyStyle = BikeBodyStyle.RX_KING,
            wheelStyle = WheelStyle.SPOKE,
            baseTopSpeedKmh = 136f,
            baseAccel = 1.62f,
            basePowerHp = 18.2f,
            baseWeightKg = 100f,
            tagline = "Raja jalanan 2-tak legendaris, nguook gila!",
            palette = listOf(
                BikeColorOption("Hitam Cobra", 0xFF181C26, 0xFFEAB308),
                BikeColorOption("Biru Legenda", 0xFF1E40AF, 0xFFE2E8F0),
                BikeColorOption("Merah Marun", 0xFF9F1239, 0xFFFDE047),
                BikeColorOption("Hijau Botol", 0xFF0F766E, 0xFFE2E8F0),
            ),
        ),
    )

    val opponentRandomColors: List<BikeColorOption> = listOf(
        BikeColorOption("Merah", 0xFFEF4444, 0xFFF8FAFC),
        BikeColorOption("Biru", 0xFF2563EB, 0xFF38BDF8),
        BikeColorOption("Hijau", 0xFF10B981, 0xFFFDE047),
        BikeColorOption("Kuning", 0xFFF59E0B, 0xFF1E293B),
        BikeColorOption("Ungu", 0xFF9333EA, 0xFFE2E8F0),
        BikeColorOption("Oranye", 0xFFF97316, 0xFF0F172A),
        BikeColorOption("Putih", 0xFFE2E8F0, 0xFFEF4444),
        BikeColorOption("Toska", 0xFF06B6D4, 0xFF0F172A),
        BikeColorOption("Pink", 0xFFEC4899, 0xFFF8FAFC),
    )

    fun byId(id: String): BikeDefinition =
        allBikes.firstOrNull { it.id == id } ?: allBikes.first()

    fun partsFor(bike: BikeDefinition): List<UpgradePart> =
        UpgradePart.entries.filter { part ->
            when {
                part.manualOnly -> bike.transmission.isManual
                part.maticOnly -> !bike.transmission.isManual
                else -> true
            }
        }

    fun computeStats(bike: BikeDefinition, upgrades: BikeUpgradeState): ComputedBikeStats {
        val spec = upgrades.engineSpec
        val effectiveCc = upgrades.effectiveCc(bike)
        val effectiveBore = upgrades.effectiveBoreMm(bike)
        val rpmLimit = upgrades.rpmLimit()
        val ecuExtraLevels = upgrades.levelOf(UpgradePart.KARBU_ECU) - 1

        var topSpeed = bike.baseTopSpeedKmh + spec.speedBonusKmh + (ecuExtraLevels * 1.4f)
        var accel = bike.baseAccel + spec.accelBonus
        var power = bike.basePowerHp + spec.powerBonusHp
        var gripBonus = 0f
        var shiftWindowBonus = 0f

        for (part in partsFor(bike)) {
            val extra = upgrades.levelOf(part) - 1
            if (extra > 0) {
                topSpeed += extra * part.speedPerLevel
                accel += extra * part.accelPerLevel
                power += extra * part.powerPerLevel
                if (part == UpgradePart.BAN) gripBonus += extra * 0.055f
                if (part == UpgradePart.CVT || part == UpgradePart.GEAR_SET) {
                    shiftWindowBonus += extra * 0.015f
                }
            }
        }

        // Realistic ceiling per bike class
        topSpeed = topSpeed.coerceAtMost(bike.baseTopSpeedKmh + 70f)

        val transFactor = if (bike.transmission.isManual) 0.96f else 1.0f
        val avgSpeedMs = (topSpeed / 3.6f) * (0.56f + (accel.coerceAtMost(3.1f) * 0.052f))
        val est201 = (201f / avgSpeedMs.coerceAtLeast(15f)) * transFactor

        return ComputedBikeStats(
            effectiveCc = effectiveCc,
            effectiveBoreMm = effectiveBore,
            rpmLimit = rpmLimit,
            topSpeedKmh = topSpeed,
            accelRating = accel,
            powerHp = power,
            gripBonus = gripBonus,
            shiftWindowBonus = shiftWindowBonus,
            estimated201mSec = est201.coerceIn(5.8f, 15.8f),
        )
    }
}
