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

enum class WheelStyle(val label: String) {
    SPOKE("Jari-jari"),
    CAST_5("Palang 5"),
    CAST_SPORT("Racing"),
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
    NSR_150,
    SLEEP_MIO_200,
    SLEEP_MIO_250,
    SLEEP_BEAT_200,
    SLEEP_JUPITER_200,
    SLEEP_SATRIA_250,
    SLEEP_FFA_300,
    BIG_SPORT,
    BIG_NAKED,
    BIG_SUPERBIKE,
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
    M402(
        key = "402m",
        meters = 402f,
        label = "402m",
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
        hint = "Gigi atas, suhu & nafas mesin",
        coinMultiplier = 4.45f,
        skyTopHex = 0xFF14091B,
        skyBottomHex = 0xFF2B1732,
    ),
    M2000(
        key = "2km",
        meters = 2000f,
        label = "2km",
        mapName = "Jalur Pantura",
        hint = "Full top speed & rawan overheat!",
        coinMultiplier = 6.5f,
        skyTopHex = 0xFF081214,
        skyBottomHex = 0xFF182A2E,
    );

    companion object {
        fun fromKey(key: String?): RaceDistance = when (key) {
            "401m", "402m" -> M402
            else -> entries.firstOrNull { it.key == key } ?: M201
        }
    }
}

enum class WeatherCondition(val key: String, val label: String) {
    CLEAR("clear", "Cerah Malam"),
    RAIN("rain", "Hujan"),
    FOG("fog", "Kabut");

    companion object {
        fun fromKey(key: String?): WeatherCondition =
            entries.firstOrNull { it.key == key } ?: CLEAR
    }
}

enum class WeatherSelection(val key: String, val label: String) {
    RANDOM("random", "Acak"),
    CLEAR("clear", "Cerah"),
    RAIN("rain", "Hujan"),
    FOG("fog", "Kabut");

    fun resolve(): WeatherCondition = when (this) {
        RANDOM -> WeatherCondition.entries.random()
        CLEAR -> WeatherCondition.CLEAR
        RAIN -> WeatherCondition.RAIN
        FOG -> WeatherCondition.FOG
    }

    companion object {
        fun fromKey(key: String?): WeatherSelection =
            entries.firstOrNull { it.key == key } ?: RANDOM
    }
}

enum class TireCompound(val key: String, val label: String, val cost: Int) {
    DRY("dry", "Ban Kering", 0),
    WET("wet", "Ban Basah", 950);

    companion object {
        fun fromKey(key: String?): TireCompound =
            entries.firstOrNull { it.key == key } ?: DRY
    }
}

enum class DecalStyle(val key: String, val label: String) {
    NONE("none", "Polos"),
    RACING("racing", "Racing Line"),
    FLAME("flame", "Api Malam"),
    TRIBAL("tribal", "Tribal"),
    NUMBER("number", "No. Start");

    companion object {
        fun fromKey(key: String?): DecalStyle =
            entries.firstOrNull { it.key == key } ?: RACING
    }
}

enum class SeatColorOption(val key: String, val label: String, val colorHex: Long) {
    BLACK("black", "Hitam", 0xFF111827),
    RED("red", "Merah", 0xFF991B1B),
    BROWN("brown", "Coklat", 0xFF78350F),
    BLUE("blue", "Biru", 0xFF1E3A8A),
    GOLD("gold", "Emas", 0xFF92400E);

    val color: Color get() = Color(colorHex)

    companion object {
        fun fromKey(key: String?): SeatColorOption =
            entries.firstOrNull { it.key == key } ?: BLACK
    }
}

enum class RimOverride(val key: String, val label: String) {
    DEFAULT("default", "Standar"),
    SPOKE("spoke", "Jari-jari"),
    RACING("racing", "Racing");

    companion object {
        fun fromKey(key: String?): RimOverride =
            entries.firstOrNull { it.key == key } ?: DEFAULT
    }
}

enum class ExhaustModelOverride(val key: String, val label: String) {
    DEFAULT("default", "Standar"),
    RACING("racing", "Racing"),
    KOLONG("kolong", "Kolong"),
    DUAL("dual", "Dual Tip");

    companion object {
        fun fromKey(key: String?): ExhaustModelOverride =
            entries.firstOrNull { it.key == key } ?: DEFAULT
    }
}

data class BikeCustomization(
    val decal: DecalStyle = DecalStyle.RACING,
    val seatColor: SeatColorOption = SeatColorOption.BLACK,
    val showMirrors: Boolean = true,
    val rimOverride: RimOverride = RimOverride.DEFAULT,
    val exhaustOverride: ExhaustModelOverride = ExhaustModelOverride.DEFAULT,
    val customPaintHex: Long? = null,
    val customRimColorHex: Long? = null,
    val tireWidthStyle: TireWidthStyle = TireWidthStyle.NORMAL,
    val exhaustBrand: ExhaustBrand = ExhaustBrand.STANDAR,
)

data class BikeTuning(
    /** Matic: 7g (galak start) .. 15g (top speed) */
    val rollerWeightG: Float = 11f,
    /** Matic: 1000 .. 2000 RPM per CVT */
    val cvtSpringRpm: Int = 1200,
    /** Manual: 13 .. 17 front sprocket */
    val frontSprocket: Int = 15,
    /** Manual: 34 .. 46 rear sprocket */
    val rearSprocket: Int = 39,
    /** All bikes: 22 .. 36 PSI */
    val tirePsi: Int = 29,
    /** Custom RPM rev limiter cap (clamped to unlocked ECU/CDI limit up to 15.000 RPM) */
    val targetRpmLimit: Int = 15000,
    /** Easy 1-slider carb / injection AFR setting: 0 = Kering, 50 = Pas (varies with CC/fuel), 100 = Basah */
    val carbAfrSetting: Int = 50,
) {
    val gearRatio: Float
        get() = rearSprocket.coerceIn(34, 46).toFloat() / frontSprocket.coerceIn(13, 17).toFloat()

    companion object {
        val DEFAULT = BikeTuning()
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
    val heatLoad: Float,
) {
    STANDAR(0, "Standar", "Standar", 0f, 0f, 0f, 0f, 0f, 0, 0.0f),
    BORE_UP_54(1, "Bore Up 54", "54", 54f, 2.5f, 6f, 0.13f, 2.4f, 450, 0.18f),
    BORE_UP_58(2, "Bore Up 58", "58", 58f, 5.0f, 13f, 0.27f, 5.2f, 1100, 0.38f),
    BORE_UP_62(3, "Bore Up 62", "62", 62f, 7.5f, 21f, 0.42f, 8.8f, 2200, 0.62f),
    BORE_UP_66(4, "Bore Up 66", "66", 66f, 10.0f, 30f, 0.58f, 13.0f, 3900, 0.88f),
    SPEK_DEWA(5, "Spek Dewa", "Spek Dewa", 70f, 13.0f, 40f, 0.78f, 18.0f, 6500, 1.15f);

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
    val heatProtectionPerLevel: Float = 0f,
    val manualOnly: Boolean = false,
    val maticOnly: Boolean = false,
    val isSupportPart: Boolean = false,
) {
    PISTON("piston", "Piston", "Kompresi & tarikan atas makin galak", 160, 0.95f, 0.042f, 0.70f),
    KLEP("klep", "Klep", "Aliran plong & lebih tahan panas", 150, 0.85f, 0.036f, 0.60f, heatProtectionPerLevel = 0.055f),
    NOKEN_AS("noken_as", "Noken As", "Lift & durasi mantap di RPM tinggi", 170, 1.05f, 0.040f, 0.75f),
    KNALPOT("knalpot", "Knalpot", "Ubah knalpot jadi racing & titanium", 140, 0.75f, 0.034f, 0.55f),
    KARBU_ECU("karbu_ecu", "ECU / CDI", "Naikkan limit RPM hingga 15.000 RPM!", 180, 1.00f, 0.045f, 0.85f),
    BAN("ban", "Ban", "Ban makin lebar + sidewall racing", 130, 0.30f, 0.052f, 0.20f),
    CVT("cvt", "CVT & Velg", "Akselerasi matic + ubah velg racing", 190, 0.85f, 0.062f, 0.65f, maticOnly = true),
    GEAR_SET("gear_set", "Gear Set & Velg", "Rasio gigi rapat + ubah velg racing", 190, 1.15f, 0.060f, 0.70f, manualOnly = true),
    // Supporting cooling & durability parts to prevent blown engine on high bore up!
    RADIATOR("radiator", "Radiator / Pendingin", "Dinginkan mesin agar tidak overheat", 210, 0.15f, 0.01f, 0.15f, heatProtectionPerLevel = 0.105f, isSupportPart = true),
    OLI_RACING("oli_racing", "Oli Racing", "Kurangi gesekan & panas bore up", 160, 0.20f, 0.018f, 0.20f, heatProtectionPerLevel = 0.080f, isSupportPart = true),
    KRUK_AS("kruk_as", "Kruk As Racing", "Tahan kompresi tinggi anti jebol", 260, 0.55f, 0.032f, 0.50f, heatProtectionPerLevel = 0.095f, isSupportPart = true);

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
    val isSleepEngine: Boolean = false,
    val price: Int,
    val isTournamentReward: Boolean = false,
    val shortSwapCode: String = "",
    val bodyStyle: BikeBodyStyle,
    val wheelStyle: WheelStyle,
    val baseTopSpeedKmh: Float,
    val baseAccel: Float,
    val basePowerHp: Float,
    val baseWeightKg: Float,
    val tagline: String,
    val defaultColorIndex: Int = 0,
    val palette: List<BikeColorOption>,
    val isSmuggled: Boolean = false,
    val isBlackMarketOnly: Boolean = false,
    val classTierOverride: BikeClassTier? = null,
    val requiredLicenseTier: Int = 0,
    val maxRpmOverride: Int? = null,
    val specialNote: String = "",
) {
    val isBigBike: Boolean get() = classTier.isBigBike
    val classTier: BikeClassTier
        get() = classTierOverride ?: BikeClassTier.forCc(((kotlin.math.PI / 4.0) * stockBoreMm * stockBoreMm * strokeMm / 1000.0).roundToInt())
    val stockCc: Int
        get() = ((PI / 4.0) * stockBoreMm * stockBoreMm * strokeMm / 1000.0).roundToInt()

    val ccLabel: String get() = "${stockCc}cc"

    val swapCode: String
        get() = shortSwapCode.ifBlank { shortName.split(" ").firstOrNull() ?: shortName }

    val isBebek: Boolean
        get() = transmission == TransmissionType.BEBEK_MANUAL && !isSleepEngine
}

data class BikeVisualUpgrades(
    val exhaustLevel: Int = 1,
    val rimLevel: Int = 1,
    val tireLevel: Int = 1,
    val custom: BikeCustomization = BikeCustomization(),
    val teamNameSticker: String = "",
    val riderHelmetHex: Long? = null,
    val riderShirtHex: Long? = null,
    val sponsorStickerText: String = "",
    val frameMod: BikeFrameMod = BikeFrameMod.STOCK,
    val restorationStage: Int = 5, // 0..4 rusty/project, 5 = fully restored/clean
    val showPillionPassenger: Boolean = false,
)

data class BikeUpgradeState(
    val engineSpecTier: Int = 0,
    val partLevels: Map<String, Int> = emptyMap(),
) {
    val engineSpec: EngineSpec get() = EngineSpec.fromTier(engineSpecTier)

    fun levelOf(part: UpgradePart): Int = (partLevels[part.key] ?: 1).coerceIn(1, 5)

    /**
     * Exact RPM rev limit unlocked by ECU / CDI upgrade level (buffed to 15.000 RPM max!):
     * Lv 1 = 9.000, Lv 2 = 10.000, Lv 3 = 11.500, Lv 4 = 13.000, Lv 5 = 15.000 RPM
     */
    fun rpmLimit(): Int = when (levelOf(UpgradePart.KARBU_ECU)) {
        1 -> 9000
        2 -> 10000
        3 -> 11500
        4 -> 13000
        else -> 15000
    }

    fun visualUpgradesFor(
        bike: BikeDefinition,
        custom: BikeCustomization = BikeCustomization(),
        teamNameSticker: String = "",
        riderHelmetHex: Long? = null,
        riderShirtHex: Long? = null,
        sponsorStickerText: String = "",
        frameMod: BikeFrameMod = BikeFrameMod.STOCK,
        restorationStage: Int = 5,
        showPillionPassenger: Boolean = false,
    ): BikeVisualUpgrades {
        val rimPart = if (bike.transmission.isManual) UpgradePart.GEAR_SET else UpgradePart.CVT
        return BikeVisualUpgrades(
            exhaustLevel = levelOf(UpgradePart.KNALPOT),
            rimLevel = levelOf(rimPart),
            tireLevel = levelOf(UpgradePart.BAN),
            custom = custom,
            teamNameSticker = teamNameSticker,
            riderHelmetHex = riderHelmetHex,
            riderShirtHex = riderShirtHex,
            sponsorStickerText = sponsorStickerText,
            frameMod = frameMod,
            restorationStage = restorationStage,
            showPillionPassenger = showPillionPassenger,
        )
    }

    fun effectiveBoreMm(bike: BikeDefinition): Float {
        if (engineSpec == EngineSpec.STANDAR) return bike.stockBoreMm
        return max(engineSpec.targetPistonMm, bike.stockBoreMm + engineSpec.boreStepOffsetMm)
    }

    fun effectiveCc(bike: BikeDefinition): Int {
        val bore = effectiveBoreMm(bike).toDouble()
        val stroke = bike.strokeMm.toDouble()
        return ((PI / 4.0) * bore * bore * stroke / 1000.0).roundToInt()
    }

    /** Preserves "XX Free" naming for existing maxed bikes. */
    fun isAllPartsMaxedFor(bike: BikeDefinition): Boolean =
        BikeCatalog.partsFor(bike).filter { !it.isSupportPart }.all { levelOf(it) >= 5 }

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
    val unlockedRpmLimit: Int,
    val topSpeedKmh: Float,
    val accelRating: Float,
    val powerHp: Float,
    val gripBonus: Float,
    val shiftWindowBonus: Float,
    val heatProtection: Float,
    val heatRiskLabel: String,
    val estimated201mSec: Float,
)

object BikeCatalog {
    // Original 16 bikes preserved + 1 exclusive Tournament Champion reward bike (NSR 150 SP)!
    val allBikes: List<BikeDefinition> = listOf(
        BikeDefinition(
            id = "beat_karbu",
            name = "Honda Beat Karbu",
            shortName = "Beat Karbu",
            stockBoreMm = 50.0f,
            strokeMm = 55.0f,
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
            strokeMm = 57.9f,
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
            strokeMm = 54.0f,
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
            strokeMm = 57.9f,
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
            strokeMm = 54.0f,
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
            strokeMm = 57.9f,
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
            strokeMm = 48.8f,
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
            strokeMm = 63.1f,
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
            strokeMm = 52.0f,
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
            strokeMm = 58.7f,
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
            strokeMm = 57.9f,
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
            strokeMm = 57.9f,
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
            strokeMm = 58.7f,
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
            strokeMm = 58.7f,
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
            strokeMm = 55.5f,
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
            strokeMm = 51.0f,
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
        // Exclusive Rare Bike Reward for winning 16-Player Knockout Tournament!
        BikeDefinition(
            id = "nsr_150",
            name = "Honda NSR 150 SP",
            shortName = "NSR 150 SP",
            stockBoreMm = 59.0f,
            strokeMm = 54.5f, // 149cc 2-stroke legend!
            transmission = TransmissionType.MANUAL_KOPLING,
            isInjection = false,
            isTwoStroke = true,
            price = 0,
            isTournamentReward = true,
            bodyStyle = BikeBodyStyle.NSR_150,
            wheelStyle = WheelStyle.CAST_SPORT,
            baseTopSpeedKmh = 152f,
            baseAccel = 1.78f,
            basePowerHp = 26.5f,
            baseWeightKg = 112f,
            tagline = "Motor LANGKA hadiah juara Turnamen! Fairing 2-tak buas.",
            palette = listOf(
                BikeColorOption("Repsol", 0xFFF97316, 0xFFDC2626),
                BikeColorOption("Rothmans", 0xFF1E3A8A, 0xFFF8FAFC),
                BikeColorOption("Hitam Emas", 0xFF111827, 0xFFFACC15),
                BikeColorOption("Hijau Neon", 0xFF16A34A, 0xFFE2E8F0),
            ),
        ),
        // ── 6 NEW RANGKA REBAH / SLEEP ENGINE 200cc++ DRAG BIKES ──
        BikeDefinition(
            id = "sleep_mio_200",
            name = "Mio Rangka Rebah 200cc",
            shortName = "Mio Rebah 200",
            shortSwapCode = "MR200",
            stockBoreMm = 66.0f,
            strokeMm = 58.5f, // ~200cc sleep engine
            transmission = TransmissionType.MATIC,
            isInjection = false,
            isSleepEngine = true,
            price = 19500,
            bodyStyle = BikeBodyStyle.SLEEP_MIO_200,
            wheelStyle = WheelStyle.CAST_SPORT,
            baseTopSpeedKmh = 148f,
            baseAccel = 1.92f,
            basePowerHp = 27.0f,
            baseWeightKg = 64f,
            tagline = "Sleep engine 200cc ceper ekstrem! Khusus Drag Resmi/Turnamen/FFA.",
            palette = listOf(
                BikeColorOption("Biru Chrome", 0xFF0284C7, 0xFFFACC15),
                BikeColorOption("Merah Metalik", 0xFFDC2626, 0xFFE2E8F0),
                BikeColorOption("Ungu Stabilo", 0xFF9333EA, 0xFF00E5FF),
                BikeColorOption("Hijau Ninja", 0xFF16A34A, 0xFFFDE047),
            ),
        ),
        BikeDefinition(
            id = "sleep_beat_200",
            name = "Beat Karbu Rangka Rebah 200cc",
            shortName = "Beat Rebah 200",
            shortSwapCode = "BR200",
            stockBoreMm = 66.0f,
            strokeMm = 58.5f, // ~200cc
            transmission = TransmissionType.MATIC,
            isInjection = false,
            isSleepEngine = true,
            price = 21500,
            bodyStyle = BikeBodyStyle.SLEEP_BEAT_200,
            wheelStyle = WheelStyle.CAST_SPORT,
            baseTopSpeedKmh = 152f,
            baseAccel = 1.98f,
            basePowerHp = 28.5f,
            baseWeightKg = 63f,
            tagline = "Mesin Beat ditidurin piston 66! Tarikan bawah meledak.",
            palette = listOf(
                BikeColorOption("Merah Putih", 0xFFEF4444, 0xFFF8FAFC),
                BikeColorOption("Kuning Drag", 0xFFEAB308, 0xFF111827),
                BikeColorOption("Cyan Titanium", 0xFF0891B2, 0xFFFDE047),
                BikeColorOption("Hitam Merah", 0xFF1E2430, 0xFFEF4444),
            ),
        ),
        BikeDefinition(
            id = "sleep_jupiter_200",
            name = "Jupiter Rangka Rebah 200cc",
            shortName = "Jupiter Rebah 200",
            shortSwapCode = "JR200",
            stockBoreMm = 66.0f,
            strokeMm = 58.5f, // ~200cc
            transmission = TransmissionType.BEBEK_MANUAL,
            isInjection = false,
            isSleepEngine = true,
            price = 23500,
            bodyStyle = BikeBodyStyle.SLEEP_JUPITER_200,
            wheelStyle = WheelStyle.SPOKE,
            baseTopSpeedKmh = 158f,
            baseAccel = 2.04f,
            basePowerHp = 30.8f,
            baseWeightKg = 65f,
            tagline = "Bebek tidur legendaris 200cc! Khusus lintasan resmi.",
            palette = listOf(
                BikeColorOption("Biru Yamaha", 0xFF1D4ED8, 0xFFF8FAFC),
                BikeColorOption("Oranye Stabilo", 0xFFF97316, 0xFF0F172A),
                BikeColorOption("Silver Chrome", 0xFF94A3B8, 0xFFDC2626),
                BikeColorOption("Hitam Emas", 0xFF111827, 0xFFFACC15),
            ),
        ),
        BikeDefinition(
            id = "sleep_mio_250",
            name = "Mio Rangka Rebah 250cc",
            shortName = "Mio Rebah 250",
            shortSwapCode = "MR250",
            stockBoreMm = 70.0f,
            strokeMm = 65.0f, // ~250cc
            transmission = TransmissionType.MATIC,
            isInjection = false,
            isSleepEngine = true,
            price = 28500,
            bodyStyle = BikeBodyStyle.SLEEP_MIO_250,
            wheelStyle = WheelStyle.CAST_SPORT,
            baseTopSpeedKmh = 166f,
            baseAccel = 2.18f,
            basePowerHp = 35.5f,
            baseWeightKg = 66f,
            tagline = "Piston 70 stroke up! Rawan spin & overheat kalau kurang part.",
            palette = listOf(
                BikeColorOption("Pink Stabilo", 0xFFEC4899, 0xFFF8FAFC),
                BikeColorOption("Toska Neon", 0xFF06B6D4, 0xFF0F172A),
                BikeColorOption("Merah Chrome", 0xFFB91C1C, 0xFFFACC15),
                BikeColorOption("Hitam Biru", 0xFF111827, 0xFF38BDF8),
            ),
        ),
        BikeDefinition(
            id = "sleep_satria_250",
            name = "Satria FU Rangka Rebah 250cc",
            shortName = "FU Rebah 250",
            shortSwapCode = "FUR250",
            stockBoreMm = 72.0f,
            strokeMm = 61.5f, // ~250cc
            transmission = TransmissionType.MANUAL_KOPLING,
            isInjection = false,
            isSleepEngine = true,
            price = 34000,
            bodyStyle = BikeBodyStyle.SLEEP_SATRIA_250,
            wheelStyle = WheelStyle.CAST_SPORT,
            baseTopSpeedKmh = 178f,
            baseAccel = 2.30f,
            basePowerHp = 40.5f,
            baseWeightKg = 68f,
            tagline = "DOHC 250cc rangka ceper ekstrem! Teriak sampai 15.000 RPM.",
            palette = listOf(
                BikeColorOption("Biru Suzuki", 0xFF0284C7, 0xFFFDE047),
                BikeColorOption("Hitam Chrome", 0xFF181C26, 0xFF00E5FF),
                BikeColorOption("Merah Ferrari", 0xFFDC2626, 0xFFF8FAFC),
                BikeColorOption("Kuning Racing", 0xFFEAB308, 0xFF111827),
            ),
        ),
        BikeDefinition(
            id = "sleep_ffa_300",
            name = "Rangka Rebah FFA 300cc++",
            shortName = "Rebah FFA 300+",
            shortSwapCode = "FFA300",
            stockBoreMm = 78.0f,
            strokeMm = 66.0f, // ~315cc monster!
            transmission = TransmissionType.MANUAL_KOPLING,
            isInjection = true,
            isSleepEngine = true,
            price = 48000,
            bodyStyle = BikeBodyStyle.SLEEP_FFA_300,
            wheelStyle = WheelStyle.CAST_SPORT,
            baseTopSpeedKmh = 198f,
            baseAccel = 2.55f,
            basePowerHp = 52.0f,
            baseWeightKg = 70f,
            tagline = "Monster kelas bebas 300cc++! Paling mahal, paling kasar, paling kencang!",
            palette = listOf(
                BikeColorOption("Carbon Titanium", 0xFF111827, 0xFF00E5FF),
                BikeColorOption("Emas Sultan", 0xFFD97706, 0xFF111827),
                BikeColorOption("Crimson Monster", 0xFF991B1B, 0xFFFDE047),
                BikeColorOption("Putih Mutiara", 0xFFF1F5F9, 0xFFEF4444),
            ),
        ),
        // ── 16 BIG BIKES (250cc - 1000cc, fictional original names!) ──
        BikeDefinition(
            id = "veloce_r25", name = "Veloce R25 Twin", shortName = "Veloce R25", shortSwapCode = "VR25",
            stockBoreMm = 60.0f, strokeMm = 44.1f, transmission = TransmissionType.MANUAL_KOPLING, isInjection = true,
            price = 52000, bodyStyle = BikeBodyStyle.BIG_SPORT, wheelStyle = WheelStyle.CAST_SPORT,
            baseTopSpeedKmh = 178f, baseAccel = 2.02f, basePowerHp = 36f, baseWeightKg = 158f,
            tagline = "250cc sport twin jinak & stabil, napas panjang buat naik kelas.",
            palette = listOf(BikeColorOption("Biru Balap", 0xFF1D4ED8, 0xFFF8FAFC), BikeColorOption("Hitam Merah", 0xFF181C26, 0xFFEF4444)),
            classTierOverride = BikeClassTier.CC_250, requiredLicenseTier = 1, maxRpmOverride = 13500,
        ),
        BikeDefinition(
            id = "kurozaka_250s", name = "Kurozaka 250S", shortName = "Kurozaka 250", shortSwapCode = "KZ25",
            stockBoreMm = 62.0f, strokeMm = 41.2f, transmission = TransmissionType.MANUAL_KOPLING, isInjection = true,
            price = 58000, bodyStyle = BikeBodyStyle.BIG_SPORT, wheelStyle = WheelStyle.CAST_SPORT,
            baseTopSpeedKmh = 183f, baseAccel = 2.16f, basePowerHp = 39f, baseWeightKg = 152f,
            tagline = "250cc twin galak di awal! Respons gas tajam.",
            palette = listOf(BikeColorOption("Hijau Lime", 0xFF16A34A, 0xFF111827), BikeColorOption("Putih Neon", 0xFFE2E8F0, 0xFF00E5FF)),
            classTierOverride = BikeClassTier.CC_250, requiredLicenseTier = 1, maxRpmOverride = 14000,
        ),
        BikeDefinition(
            id = "strada_250gt", name = "Strada 250 GT", shortName = "Strada 250", shortSwapCode = "ST25",
            stockBoreMm = 58.0f, strokeMm = 47.2f, transmission = TransmissionType.MANUAL_KOPLING, isInjection = true,
            price = 55000, bodyStyle = BikeBodyStyle.BIG_NAKED, wheelStyle = WheelStyle.CAST_SPORT,
            baseTopSpeedKmh = 175f, baseAccel = 2.08f, basePowerHp = 35f, baseWeightKg = 160f,
            tagline = "250cc naked santai tapi tahan panas buat touring & tol.",
            palette = listOf(BikeColorOption("Abu Titanium", 0xFF475569, 0xFFF59E0B), BikeColorOption("Merah Marun", 0xFF991B1B, 0xFFFDE047)),
            classTierOverride = BikeClassTier.CC_250, requiredLicenseTier = 1, maxRpmOverride = 12800,
        ),
        BikeDefinition(
            id = "vortex_400", name = "Vortex 400R", shortName = "Vortex 400R", shortSwapCode = "VX40",
            stockBoreMm = 67.0f, strokeMm = 56.6f, transmission = TransmissionType.MANUAL_KOPLING, isInjection = true,
            price = 78000, bodyStyle = BikeBodyStyle.BIG_SPORT, wheelStyle = WheelStyle.CAST_SPORT,
            baseTopSpeedKmh = 205f, baseAccel = 2.38f, basePowerHp = 52f, baseWeightKg = 166f,
            tagline = "400cc lebih galak dari 250! Siap libas 402m & 1km.",
            palette = listOf(BikeColorOption("Oranye Api", 0xFFEA580C, 0xFF111827), BikeColorOption("Biru Malam", 0xFF1E3A8A, 0xFF38BDF8)),
            classTierOverride = BikeClassTier.CC_400, requiredLicenseTier = 2, maxRpmOverride = 14200,
        ),
        BikeDefinition(
            id = "aether_400x", name = "Aether 400X", shortName = "Aether 400X", shortSwapCode = "AE40",
            stockBoreMm = 66.0f, strokeMm = 58.3f, transmission = TransmissionType.MANUAL_KOPLING, isInjection = true,
            price = 82000, bodyStyle = BikeBodyStyle.BIG_NAKED, wheelStyle = WheelStyle.CAST_SPORT,
            baseTopSpeedKmh = 199f, baseAccel = 2.44f, basePowerHp = 50f, baseWeightKg = 162f,
            tagline = "400cc seimbang, stabil & enak buat nyalip rapat.",
            palette = listOf(BikeColorOption("Perak Gelap", 0xFF64748B, 0xFF00E5FF), BikeColorOption("Kuning Racing", 0xFFEAB308, 0xFF111827)),
            classTierOverride = BikeClassTier.CC_400, requiredLicenseTier = 2, maxRpmOverride = 13800,
        ),
        BikeDefinition(
            id = "zephyr_600", name = "Zephyr 600RR", shortName = "Zephyr 600", shortSwapCode = "ZP60",
            stockBoreMm = 67.0f, strokeMm = 42.5f, transmission = TransmissionType.MANUAL_KOPLING, isInjection = true,
            price = 128000, bodyStyle = BikeBodyStyle.BIG_SPORT, wheelStyle = WheelStyle.CAST_SPORT,
            baseTopSpeedKmh = 252f, baseAccel = 2.74f, basePowerHp = 112f, baseWeightKg = 178f,
            tagline = "600cc supersport! Putaran atas teriak & galak di trek lurus.",
            palette = listOf(BikeColorOption("Merah Corsa", 0xFFDC2626, 0xFFF8FAFC), BikeColorOption("Cyan Track", 0xFF0891B2, 0xFFFDE047)),
            classTierOverride = BikeClassTier.CC_600, requiredLicenseTier = 3, maxRpmOverride = 15800,
        ),
        BikeDefinition(
            id = "kaze_600t", name = "Kaze 600 Track", shortName = "Kaze 600", shortSwapCode = "KZ60",
            stockBoreMm = 68.0f, strokeMm = 41.2f, transmission = TransmissionType.MANUAL_KOPLING, isInjection = true,
            price = 135000, bodyStyle = BikeBodyStyle.BIG_SPORT, wheelStyle = WheelStyle.CAST_SPORT,
            baseTopSpeedKmh = 256f, baseAccel = 2.66f, basePowerHp = 116f, baseWeightKg = 174f,
            tagline = "600cc napas panjang, agak jinak di start tapi meledak di atas!",
            palette = listOf(BikeColorOption("Hijau Track", 0xFF15803D, 0xFFF8FAFC), BikeColorOption("Hitam Emas", 0xFF111827, 0xFFFACC15)),
            classTierOverride = BikeClassTier.CC_600, requiredLicenseTier = 3, maxRpmOverride = 16000,
        ),
        BikeDefinition(
            id = "brutus_650", name = "Brutus 650N", shortName = "Brutus 650", shortSwapCode = "BR65",
            stockBoreMm = 83.0f, strokeMm = 60.0f, transmission = TransmissionType.MANUAL_KOPLING, isInjection = true,
            price = 118000, bodyStyle = BikeBodyStyle.BIG_NAKED, wheelStyle = WheelStyle.CAST_SPORT,
            baseTopSpeedKmh = 228f, baseAccel = 2.86f, basePowerHp = 78f, baseWeightKg = 186f,
            tagline = "650cc naked torsi bawah gede! Enak nyalip tapi top kalah supersport.",
            palette = listOf(BikeColorOption("Hitam Matte", 0xFF1F2937, 0xFFF59E0B), BikeColorOption("Merah Bata", 0xFFB91C1C, 0xFF111827)),
            classTierOverride = BikeClassTier.CC_650, requiredLicenseTier = 3, maxRpmOverride = 12200,
        ),
        BikeDefinition(
            id = "toro_650s", name = "Toro 650 Street", shortName = "Toro 650", shortSwapCode = "TR65",
            stockBoreMm = 82.0f, strokeMm = 61.5f, transmission = TransmissionType.MANUAL_KOPLING, isInjection = true,
            price = 122000, bodyStyle = BikeBodyStyle.BIG_NAKED, wheelStyle = WheelStyle.CAST_SPORT,
            baseTopSpeedKmh = 232f, baseAccel = 2.80f, basePowerHp = 82f, baseWeightKg = 184f,
            tagline = "650cc street fighter lincah, cocok buat balap kota & fun FFA.",
            palette = listOf(BikeColorOption("Biru Cobalt", 0xFF2563EB, 0xFFFDE047), BikeColorOption("Putih Matte", 0xFFE2E8F0, 0xFFEF4444)),
            classTierOverride = BikeClassTier.CC_650, requiredLicenseTier = 3, maxRpmOverride = 12500,
        ),
        BikeDefinition(
            id = "spectre_750", name = "Spectre 750R", shortName = "Spectre 750", shortSwapCode = "SP75",
            stockBoreMm = 70.0f, strokeMm = 48.7f, transmission = TransmissionType.MANUAL_KOPLING, isInjection = true,
            price = 165000, bodyStyle = BikeBodyStyle.BIG_SPORT, wheelStyle = WheelStyle.CAST_SPORT,
            baseTopSpeedKmh = 268f, baseAccel = 3.04f, basePowerHp = 138f, baseWeightKg = 185f,
            tagline = "750cc seimbang & galak di semua jarak.",
            palette = listOf(BikeColorOption("Ungu Gelap", 0xFF7E22CE, 0xFF00E5FF), BikeColorOption("Biru Suzuki", 0xFF0284C7, 0xFFF8FAFC)),
            classTierOverride = BikeClassTier.CC_750, requiredLicenseTier = 4, maxRpmOverride = 15200,
        ),
        BikeDefinition(
            id = "valkyrie_750s", name = "Valkyrie 750S", shortName = "Valkyrie 750", shortSwapCode = "VK75",
            stockBoreMm = 71.0f, strokeMm = 47.3f, transmission = TransmissionType.MANUAL_KOPLING, isInjection = true,
            price = 172000, bodyStyle = BikeBodyStyle.BIG_SPORT, wheelStyle = WheelStyle.CAST_SPORT,
            baseTopSpeedKmh = 272f, baseAccel = 3.10f, basePowerHp = 142f, baseWeightKg = 182f,
            tagline = "750cc liar & ringan! Butuh tombol TAHAN pas NOS nyala.",
            palette = listOf(BikeColorOption("Hitam Neon", 0xFF0F172A, 0xFF00E5FF), BikeColorOption("Crimson", 0xFF991B1B, 0xFFFACC15)),
            classTierOverride = BikeClassTier.CC_750, requiredLicenseTier = 4, maxRpmOverride = 15400,
        ),
        BikeDefinition(
            id = "fury_900", name = "Fury 900 Naked", shortName = "Fury 900", shortSwapCode = "FR90",
            stockBoreMm = 78.0f, strokeMm = 59.1f, transmission = TransmissionType.MANUAL_KOPLING, isInjection = true,
            price = 215000, bodyStyle = BikeBodyStyle.BIG_NAKED, wheelStyle = WheelStyle.CAST_SPORT,
            baseTopSpeedKmh = 268f, baseAccel = 3.28f, basePowerHp = 148f, baseWeightKg = 188f,
            tagline = "900cc torsi serem! Salah GEBER ban belakang langsung spin.",
            palette = listOf(BikeColorOption("Oranye Neon", 0xFFF97316, 0xFF111827), BikeColorOption("Abu Carbon", 0xFF334155, 0xFFEF4444)),
            classTierOverride = BikeClassTier.CC_900, requiredLicenseTier = 4, maxRpmOverride = 13200,
        ),
        BikeDefinition(
            id = "diablo_900r", name = "Diablo 900R", shortName = "Diablo 900", shortSwapCode = "DB90",
            stockBoreMm = 79.0f, strokeMm = 57.6f, transmission = TransmissionType.MANUAL_KOPLING, isInjection = true,
            price = 228000, bodyStyle = BikeBodyStyle.BIG_NAKED, wheelStyle = WheelStyle.CAST_SPORT,
            baseTopSpeedKmh = 276f, baseAccel = 3.34f, basePowerHp = 155f, baseWeightKg = 184f,
            tagline = "900cc super liar! Wheelie brutal & bensin boros banget.",
            palette = listOf(BikeColorOption("Merah Setan", 0xFFDC2626, 0xFF111827), BikeColorOption("Hitam Merah", 0xFF111827, 0xFFEF4444)),
            classTierOverride = BikeClassTier.CC_900, requiredLicenseTier = 4, maxRpmOverride = 13600,
        ),
        BikeDefinition(
            id = "apex_1000", name = "Apex 1000RR", shortName = "Apex 1000RR", shortSwapCode = "AX1K",
            stockBoreMm = 79.0f, strokeMm = 50.9f, transmission = TransmissionType.MANUAL_KOPLING, isInjection = true,
            price = 320000, bodyStyle = BikeBodyStyle.BIG_SUPERBIKE, wheelStyle = WheelStyle.CAST_SPORT,
            baseTopSpeedKmh = 299f, baseAccel = 3.55f, basePowerHp = 198f, baseWeightKg = 190f,
            tagline = "Raja resmi 1000cc superbike! Harga, part, & servis paling mahal.",
            palette = listOf(BikeColorOption("Putih Biru Merah", 0xFFF1F5F9, 0xFFDC2626), BikeColorOption("Carbon Emas", 0xFF111827, 0xFFFACC15)),
            classTierOverride = BikeClassTier.CC_1000, requiredLicenseTier = 5, maxRpmOverride = 14800,
        ),
        BikeDefinition(
            id = "sovereign_1000", name = "Sovereign 1000GP", shortName = "Sovereign 1000", shortSwapCode = "SV1K",
            stockBoreMm = 80.0f, strokeMm = 49.7f, transmission = TransmissionType.MANUAL_KOPLING, isInjection = true,
            price = 345000, bodyStyle = BikeBodyStyle.BIG_SUPERBIKE, wheelStyle = WheelStyle.CAST_SPORT,
            baseTopSpeedKmh = 306f, baseAccel = 3.48f, basePowerHp = 205f, baseWeightKg = 186f,
            tagline = "Superbike 1000cc napas panjang! Mengamuk di 1km & 2km.",
            palette = listOf(BikeColorOption("Merah Italia", 0xFFB91C1C, 0xFFF8FAFC), BikeColorOption("Hitam Perak", 0xFF1E293B, 0xFF94A3B8)),
            classTierOverride = BikeClassTier.CC_1000, requiredLicenseTier = 5, maxRpmOverride = 15200,
        ),
        BikeDefinition(
            id = "phantom_1000", name = "Phantom 1000 Evo", shortName = "Phantom 1000", shortSwapCode = "PH1K",
            stockBoreMm = 81.0f, strokeMm = 48.5f, transmission = TransmissionType.MANUAL_KOPLING, isInjection = true,
            price = 375000, bodyStyle = BikeBodyStyle.BIG_SUPERBIKE, wheelStyle = WheelStyle.CAST_SPORT,
            baseTopSpeedKmh = 310f, baseAccel = 3.65f, basePowerHp = 212f, baseWeightKg = 182f,
            tagline = "Superbike resmi paling liar! Wajib pakai TAHAN & AMAN.",
            palette = listOf(BikeColorOption("Carbon Cyan", 0xFF090D16, 0xFF00E5FF), BikeColorOption("Hijau Evo", 0xFF16A34A, 0xFFFDE047)),
            classTierOverride = BikeClassTier.CC_1000, requiredLicenseTier = 5, maxRpmOverride = 15500,
        ),
        // ── 5 NEW SMUGGLED BIKES (Pasar Gelap only, NO PAPERS!) ──
        BikeDefinition(
            id = "smuggle_mio_thai", name = "Mio Sporty Mesin Thailand", shortName = "Mio Thailand", shortSwapCode = "MTH",
            stockBoreMm = 63.0f, strokeMm = 57.9f, transmission = TransmissionType.MATIC, isInjection = false,
            price = 8900, bodyStyle = BikeBodyStyle.MIO_KARBU, wheelStyle = WheelStyle.CAST_SPORT,
            baseTopSpeedKmh = 132f, baseAccel = 2.42f, basePowerHp = 26f, baseWeightKg = 76f,
            tagline = "Tanpa surat! Galak banget 0–100m, minus top speed mentok & boros parah.",
            palette = listOf(BikeColorOption("Kuning Thailand", 0xFFEAB308, 0xFF111827), BikeColorOption("Biru Candy", 0xFF0284C7, 0xFFFDE047)),
            isSmuggled = true, isBlackMarketOnly = true, classTierOverride = BikeClassTier.SMALL,
            specialNote = "TANPA SURAT • Rawan razia, galak 0-100m",
        ),
        BikeDefinition(
            id = "smuggle_rx_king", name = "RX King Gelap", shortName = "RX King Gelap", shortSwapCode = "RXG",
            stockBoreMm = 62.0f, strokeMm = 50.0f, transmission = TransmissionType.MANUAL_KOPLING, isInjection = false, isTwoStroke = true,
            price = 14800, bodyStyle = BikeBodyStyle.RX_KING, wheelStyle = WheelStyle.SPOKE,
            baseTopSpeedKmh = 156f, baseAccel = 2.38f, basePowerHp = 31f, baseWeightKg = 92f,
            tagline = "2-tak porting gelap knalpot kolong! Asap tebal, paling berisik, gampang wheelie.",
            palette = listOf(BikeColorOption("Hitam Bandit", 0xFF111827, 0xFFEF4444), BikeColorOption("Hijau Botol", 0xFF065F46, 0xFFFDE047)),
            isSmuggled = true, isBlackMarketOnly = true, classTierOverride = BikeClassTier.SMALL,
            specialNote = "TANPA SURAT • Polisi paling gampang dengar!",
        ),
        BikeDefinition(
            id = "smuggle_satria_fu", name = "Satria FU Selundupan", shortName = "FU Selundupan", shortSwapCode = "FUS",
            stockBoreMm = 66.0f, strokeMm = 48.8f, transmission = TransmissionType.MANUAL_KOPLING, isInjection = false,
            price = 13500, bodyStyle = BikeBodyStyle.SATRIA_FU, wheelStyle = WheelStyle.CAST_SPORT,
            baseTopSpeedKmh = 166f, baseAccel = 2.24f, basePowerHp = 30f, baseWeightKg = 94f,
            tagline = "RPM atas teriak gila! Bawah loyo, cocok buat turun gigi + GEBER. Raka benci!",
            palette = listOf(BikeColorOption("Biru Gelap", 0xFF1E3A8A, 0xFF00E5FF), BikeColorOption("Hitam Ungu", 0xFF181C26, 0xFFA855F7)),
            isSmuggled = true, isBlackMarketOnly = true, classTierOverride = BikeClassTier.SMALL, maxRpmOverride = 15500,
            specialNote = "TANPA SURAT • Raka benci, Joki Permanen suka!",
        ),
        BikeDefinition(
            id = "smuggle_sport_250", name = "Sport 250 Tanpa Surat", shortName = "Sport 250 Gelap", shortSwapCode = "S25G",
            stockBoreMm = 62.0f, strokeMm = 41.2f, transmission = TransmissionType.MANUAL_KOPLING, isInjection = true,
            price = 34000, bodyStyle = BikeBodyStyle.BIG_SPORT, wheelStyle = WheelStyle.CAST_SPORT,
            baseTopSpeedKmh = 192f, baseAccel = 2.26f, basePowerHp = 44f, baseWeightKg = 149f,
            tagline = "250cc selundupan tanpa limiter! Murah tapi dilarang ikut turnamen resmi 250.",
            palette = listOf(BikeColorOption("Hitam Polos", 0xFF111827, 0xFF94A3B8), BikeColorOption("Merah Gelap", 0xFF7F1D1D, 0xFFEF4444)),
            isSmuggled = true, isBlackMarketOnly = true, classTierOverride = BikeClassTier.CC_250, requiredLicenseTier = 0, maxRpmOverride = 14600,
            specialNote = "TANPA SURAT • Dilarang turnamen resmi 250!",
        ),
        BikeDefinition(
            id = "smuggle_superbike_1000", name = "Superbike 1000 Gelap", shortName = "SBK 1000 Gelap", shortSwapCode = "SBKG",
            stockBoreMm = 81.0f, strokeMm = 48.5f, transmission = TransmissionType.MANUAL_KOPLING, isInjection = true,
            price = 265000, bodyStyle = BikeBodyStyle.BIG_SUPERBIKE, wheelStyle = WheelStyle.CAST_SPORT,
            baseTopSpeedKmh = 328f, baseAccel = 3.82f, basePowerHp = 228f, baseWeightKg = 178f,
            tagline = "Stok 1! Tanpa limiter pabrik, rebutan sama Koh Anton! Cuma joki permanen yang berani.",
            palette = listOf(BikeColorOption("Stealth Carbon", 0xFF090D16, 0xFFEF4444), BikeColorOption("Phantom Purple", 0xFF3B0764, 0xFF00E5FF)),
            isSmuggled = true, isBlackMarketOnly = true, classTierOverride = BikeClassTier.CC_1000, requiredLicenseTier = 0, maxRpmOverride = 16000,
            specialNote = "TANPA SURAT • Stok 1 • Raka nolak mentah!",
        ),
    )

    val purchasableOrStandardBikes: List<BikeDefinition>
        get() = allBikes.filter { !it.isTournamentReward && !it.isBlackMarketOnly }

    val blackMarketBikes: List<BikeDefinition>
        get() = allBikes.filter { it.isBlackMarketOnly }

    val bigBikes: List<BikeDefinition>
        get() = allBikes.filter { it.isBigBike && !it.isBlackMarketOnly }

    fun isSmuggledFamily(bikeId: String): Boolean =
        bikeId == "sleep_beat_200" || byId(bikeId).isSmuggled

    val streetBikes: List<BikeDefinition>
        get() = allBikes.filter { !it.isSleepEngine && !it.isBigBike && !it.isBlackMarketOnly }

    val sleepEngineBikes: List<BikeDefinition>
        get() = allBikes.filter { it.isSleepEngine }

    fun swapEngineCost(donor: BikeDefinition): Int {
        val base = if (donor.price > 0) donor.price else if (donor.isTournamentReward) 18000 else 1200
        return (base * 0.72f + 900).roundToInt()
    }

    fun displayNameWithSwap(chassis: BikeDefinition, swappedEngineId: String?): String {
        if (swappedEngineId.isNullOrBlank() || swappedEngineId == chassis.id) return chassis.shortName
        val donor = byId(swappedEngineId)
        val tag = when (donor.id) {
            "satria_fu" -> "FU"
            "sleep_satria_250" -> "FU250"
            "mx_king" -> "MXK"
            "rx_king" -> "RXK"
            "nsr_150" -> "NSR"
            "sleep_ffa_300" -> "FFA300"
            else -> donor.swapCode
        }
        return "${chassis.shortName} Swap $tag"
    }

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

    fun computeStats(
        bike: BikeDefinition,
        upgrades: BikeUpgradeState,
        tuning: BikeTuning = BikeTuning.DEFAULT,
        swappedEngineBike: BikeDefinition? = null,
        fuel: FuelType = FuelType.BENSIN,
        condition: BikeCondition = BikeCondition.SEHAT,
        jockey: JockeyProfile? = null,
        mechanicHeatReduction: Float = 0f,
        oilPercent: Int = 100,
        exhaustBrand: ExhaustBrand = ExhaustBrand.STANDAR,
        rareParts: List<RarePartDef> = emptyList(),
        jockeyWeightOverrideKg: Int? = null,
        tireWidthStyle: TireWidthStyle = TireWidthStyle.NORMAL,
        frameMod: BikeFrameMod = BikeFrameMod.STOCK,
        ecuEval: EcuMapEval? = null,
        hasPillionPassenger: Boolean = false,
        blackMarketItems: List<BlackMarketItemDef> = emptyList(),
        bigBikePartLevels: Map<String, Int> = emptyMap(),
    ): ComputedBikeStats {
        val engBike = swappedEngineBike ?: bike
        val spec = upgrades.engineSpec
        val effectiveCc = upgrades.effectiveCc(engBike)
        val effectiveBore = upgrades.effectiveBoreMm(engBike)
        val rareRpmBonus = rareParts.sumOf { it.rpmBonus }
        val baseOverrideRpm = engBike.maxRpmOverride ?: upgrades.rpmLimit()
        val hasNoLimiter = blackMarketItems.any { it.id == "bm_cdi" }
        val unlockedRpm = max(upgrades.rpmLimit(), baseOverrideRpm) + rareRpmBonus + (if (hasNoLimiter) 1500 else 0)
        val effectiveRpm = tuning.targetRpmLimit.coerceIn(9000, unlockedRpm)
        val ecuExtraLevels = ((effectiveRpm - 9000) / 1000f).coerceAtLeast(0f)

        var topSpeed = engBike.baseTopSpeedKmh + spec.speedBonusKmh + (ecuExtraLevels * 1.45f)
        var accel = engBike.baseAccel + spec.accelBonus
        var power = engBike.basePowerHp + spec.powerBonusHp
        var gripBonus = 0f
        var shiftWindowBonus = 0f
        var heatProtection = mechanicHeatReduction

        for (part in partsFor(engBike)) {
            val extra = upgrades.levelOf(part) - 1
            if (extra > 0) {
                topSpeed += extra * part.speedPerLevel
                accel += extra * part.accelPerLevel
                power += extra * part.powerPerLevel
                heatProtection += extra * part.heatProtectionPerLevel
                if (part == UpgradePart.BAN) gripBonus += extra * 0.055f
                if (part == UpgradePart.CVT || part == UpgradePart.GEAR_SET) {
                    shiftWindowBonus += extra * 0.015f
                }
            }
        }

        // Branded aftermarket exhaust bonus
        topSpeed += exhaustBrand.topSpeedBonusKmh
        accel *= (1f + exhaustBrand.lowRpmBonus * 0.55f + exhaustBrand.highRpmBonus * 0.35f)
        power *= (1f + (exhaustBrand.lowRpmBonus + exhaustBrand.highRpmBonus) * 0.28f)

        // Rare parts bonus (not sold in shop!)
        rareParts.forEach { rp ->
            topSpeed += rp.speedBonusKmh
            accel += rp.accelBonus
            power += rp.powerBonusHp
            heatProtection += rp.heatProtection
        }

        // Ban Cacing (skinny drag tire = lighter rolling drag, slight grip tradeoff)
        if (tireWidthStyle == TireWidthStyle.CACING) {
            accel *= 1.045f
            topSpeed += 2.2f
            gripBonus -= 0.025f
        }

        // Apply player's own workshop tuning!
        if (!bike.transmission.isManual) {
            val rollerDelta = (11f - tuning.rollerWeightG.coerceIn(7f, 15f)) / 4f
            accel *= (1f + rollerDelta * 0.13f)
            topSpeed += (-rollerDelta) * 5.5f

            val springNorm = (tuning.cvtSpringRpm.coerceIn(1000, 2000) - 1200) / 800f
            accel *= (1f + springNorm * 0.07f)
            topSpeed -= springNorm * 2.0f
        }
        // Front & Rear sprocket ratio (available & impactful on all tuned setups!)
        val front = tuning.frontSprocket.coerceIn(13, 17).toFloat()
        val rear = tuning.rearSprocket.coerceIn(34, 46).toFloat()
        val ratioDelta = ((rear / front) - 2.60f).coerceIn(-0.85f, 0.95f)
        val ratioScale = if (bike.transmission.isManual) 1.0f else 0.45f
        accel *= (1f + ratioDelta * 0.22f * ratioScale)
        topSpeed -= ratioDelta * 12.5f * ratioScale

        // Easy 1-slider Carb/Injection AFR tuning (Kering / Pas / Basah)
        val carbEval = CarbFuelCalculator.evaluate(tuning.carbAfrSetting, spec.tier, effectiveCc, fuel)
        power *= carbEval.powerMult
        accel *= carbEval.accelMult

        // Tire PSI (22..36): lower = better launch grip, slight rolling resistance
        val psiDelta = (29 - tuning.tirePsi.coerceIn(22, 36)) / 7f
        gripBonus += psiDelta * 0.075f
        topSpeed -= psiDelta * 2.2f

        // Lighter sleep-engine chassis bonus
        if (bike.isSleepEngine && swappedEngineBike != null) {
            accel *= 1.07f
        }

        // Jockey weight override bonus (lighter jockey = sharper accel!)
        val effectiveJockeyAccelBonus = if (jockeyWeightOverrideKg != null) {
            ((60 - jockeyWeightOverrideKg) / 15f) * 0.085f
        } else {
            jockey?.accelBonus ?: 0f
        }

        // Oil condition multiplier
        val oilPowerMult = OilServiceHelper.powerMultFor(oilPercent)
        val oilHeatMult = OilServiceHelper.heatMultFor(oilPercent)

        // Apply custom Frame Mod, ECU Mapping, & Pillion Passenger weight
        val ecuPower = ecuEval?.powerMult ?: 1f
        val ecuHeat = ecuEval?.heatMult ?: 1f
        val pillionAccelMult = if (hasPillionPassenger) 0.92f else 1f
        power *= ecuPower
        accel *= frameMod.accelMult * pillionAccelMult * (0.94f + 0.06f * ecuPower)
        topSpeed += frameMod.topSpeedBonusKmh

        // Apply fuel, condition, oil & jockey multipliers!
        power *= fuel.powerMult * condition.statMult * oilPowerMult
        accel *= fuel.accelMult * condition.statMult * oilPowerMult * (1f + effectiveJockeyAccelBonus)
        topSpeed *= fuel.topSpeedMult * (0.86f + 0.14f * condition.statMult) * (0.93f + 0.07f * oilPowerMult)
        shiftWindowBonus += (jockey?.greenZoneBonus ?: 0f)

        // Black market items (30 distinct items!)
        var bmHeatMult = 1.0f
        blackMarketItems.forEach { bm ->
            topSpeed += bm.speedBonusKmh
            accel += bm.accelBonus
            power += bm.powerBonusHp
            gripBonus += bm.gripBonus
            bmHeatMult *= bm.heatMult
        }
        // Exclusive Big-Bike Parts (separated from small-bike parts)
        if (bike.isBigBike) {
            BigBikePartType.entries.forEach { bp ->
                val lvl = (bigBikePartLevels[bp.key] ?: 0).coerceIn(0, 3)
                if (lvl > 0) {
                    topSpeed += bp.speedPerLvl * lvl
                    accel += bp.accelPerLvl * lvl
                    power += bp.powerPerLvl * lvl
                    heatProtection += bp.heatProtPerLvl * lvl
                }
            }
        }

        val maxAllowedSpeed = engBike.baseTopSpeedKmh + (if (engBike.isBigBike) 72f else if (engBike.isSleepEngine) 105f else 92f)
        topSpeed = topSpeed.coerceIn(82f, maxAllowedSpeed * fuel.topSpeedMult)
        accel = accel.coerceAtLeast(0.72f)
        heatProtection = heatProtection.coerceIn(0f, 1.85f)

        // Extra heat from high RPM (> 11.5k), racing fuel, Kering AFR, bad oil & sleep-engine
        val rpmHeat = ((effectiveRpm - 11500) / 3500f).coerceAtLeast(0f) * 0.28f
        val sleepHeat = if (engBike.isSleepEngine) 0.34f else if (engBike.isBigBike) 0.26f else 0f
        val totalHeatLoad = (spec.heatLoad + rpmHeat + sleepHeat) * fuel.heatMult * carbEval.heatMult * oilHeatMult * ecuHeat * bmHeatMult
        val heatMargin = heatProtection - totalHeatLoad
        val heatRiskLabel = when {
            totalHeatLoad <= 0.14f -> "Sangat Aman"
            heatMargin >= 0.05f -> "Aman"
            heatMargin >= -0.22f -> "Waspada"
            heatMargin >= -0.50f -> "Panas!"
            else -> "RAWAN JEBOL!"
        }

        val transFactor = if (bike.transmission.isManual) 0.96f else 1.0f
        val avgSpeedMs = (topSpeed / 3.6f) * (0.56f + (accel.coerceAtMost(3.8f) * 0.052f))
        val est201 = (201f / avgSpeedMs.coerceAtLeast(15f)) * transFactor

        return ComputedBikeStats(
            effectiveCc = effectiveCc,
            effectiveBoreMm = effectiveBore,
            rpmLimit = effectiveRpm,
            unlockedRpmLimit = unlockedRpm,
            topSpeedKmh = topSpeed,
            accelRating = accel,
            powerHp = power,
            gripBonus = gripBonus.coerceAtLeast(-0.04f),
            shiftWindowBonus = shiftWindowBonus,
            heatProtection = heatProtection,
            heatRiskLabel = heatRiskLabel,
            estimated201mSec = est201.coerceIn(4.4f, 16.8f),
        )
    }
}
