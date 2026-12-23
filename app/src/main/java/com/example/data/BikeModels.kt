package com.example.data

import androidx.compose.ui.graphics.Color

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
        coinMultiplier = 1.0f,
        skyTopHex = 0xFF060914,
        skyBottomHex = 0xFF1A2238,
    ),
    M401(
        key = "401m",
        meters = 401f,
        label = "401m",
        mapName = "Tol Ringroad",
        hint = "Seimbang antara start & top end",
        coinMultiplier = 1.65f,
        skyTopHex = 0xFF0B081B,
        skyBottomHex = 0xFF211A3D,
    ),
    M800(
        key = "800m",
        meters = 800f,
        label = "800m",
        mapName = "Lurusan Pelabuhan",
        hint = "Oper gigi rapi & top speed penting",
        coinMultiplier = 2.45f,
        skyTopHex = 0xFF06131D,
        skyBottomHex = 0xFF122C3B,
    ),
    M1000(
        key = "1km",
        meters = 1000f,
        label = "1km",
        mapName = "Jembatan Suramadu",
        hint = "Gigi atas & nafas mesin panjang",
        coinMultiplier = 3.2f,
        skyTopHex = 0xFF14091B,
        skyBottomHex = 0xFF2B1732,
    ),
    M2000(
        key = "2km",
        meters = 2000f,
        label = "2km",
        mapName = "Jalur Pantura",
        hint = "Full top speed & endurance malam",
        coinMultiplier = 4.6f,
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
    val speedBonusKmh: Float,
    val accelBonus: Float,
    val powerBonusHp: Float,
    val upgradeCost: Int,
) {
    STANDAR(0, "Standar", "Standar", 0f, 0f, 0f, 0),
    BORE_UP_54(1, "Bore Up 54", "54", 6f, 0.13f, 2.4f, 450),
    BORE_UP_58(2, "Bore Up 58", "58", 13f, 0.27f, 5.2f, 1100),
    BORE_UP_62(3, "Bore Up 62", "62", 21f, 0.42f, 8.8f, 2200),
    BORE_UP_66(4, "Bore Up 66", "66", 30f, 0.58f, 13.0f, 3900),
    SPEK_DEWA(5, "Spek Dewa", "Spek Dewa", 40f, 0.78f, 18.0f, 6500);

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
    KNALPOT("knalpot", "Knalpot", "Gas buang enteng + suara gahar", 140, 0.75f, 0.034f, 0.55f),
    KARBU_ECU("karbu_ecu", "Karbu / ECU", "Mapping bensin & pengapian jos", 180, 1.00f, 0.045f, 0.85f),
    BAN("ban", "Ban", "Grip aspal malam anti selip", 130, 0.30f, 0.052f, 0.20f),
    CVT("cvt", "CVT (Roller & Per)", "Akselerasi matic responsif anti gredek", 190, 0.85f, 0.062f, 0.65f, maticOnly = true),
    GEAR_SET("gear_set", "Gear Set", "Rasio gigi rapat, oper makin ngacir", 190, 1.15f, 0.060f, 0.70f, manualOnly = true);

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
    val engineCc: Int,
    val transmission: TransmissionType,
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
    val ccLabel: String get() = "${engineCc}cc"
}

data class BikeUpgradeState(
    val engineSpecTier: Int = 0,
    val partLevels: Map<String, Int> = emptyMap(),
) {
    val engineSpec: EngineSpec get() = EngineSpec.fromTier(engineSpecTier)

    fun levelOf(part: UpgradePart): Int = (partLevels[part.key] ?: 1).coerceIn(1, 5)

    fun isAllPartsMaxedFor(bike: BikeDefinition): Boolean =
        BikeCatalog.partsFor(bike).all { levelOf(it) >= 5 }

    /**
     * Indonesian street drag naming rule:
     * If engine is bored up AND all non-engine parts are max level 5,
     * label it "54 Free", "58 Free", "62 Free", "66 Free", etc.!
     */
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
    val topSpeedKmh: Float,
    val accelRating: Float,
    val powerHp: Float,
    val gripBonus: Float,
    val shiftWindowBonus: Float,
    val estimated201mSec: Float,
)

object BikeCatalog {
    // Realistic real-world Indonesian motorcycle CC, HP, weight, and stock GPS top speed!
    val allBikes: List<BikeDefinition> = listOf(
        BikeDefinition(
            id = "beat_karbu",
            name = "Honda Beat Karbu",
            shortName = "Beat Karbu",
            engineCc = 110,
            transmission = TransmissionType.MATIC,
            price = 0,
            bodyStyle = BikeBodyStyle.BEAT_KARBU,
            wheelStyle = WheelStyle.CAST_5,
            baseTopSpeedKmh = 96f,
            baseAccel = 1.08f,
            basePowerHp = 8.2f,
            baseWeightKg = 89f,
            tagline = "110cc ringan sejuta umat, pas buat pemula!",
            palette = listOf(
                BikeColorOption("Merah", 0xFFD92638, 0xFFF8FAFC),
                BikeColorOption("Putih", 0xFFE8EEF5, 0xFFEF4444),
                BikeColorOption("Biru", 0xFF2563EB, 0xFFFDE047),
                BikeColorOption("Hitam", 0xFF262D3B, 0xFFFF9800),
            ),
        ),
        BikeDefinition(
            id = "supra_kph",
            name = "Honda Supra X 125 KPH",
            shortName = "Supra KPH",
            engineCc = 125,
            transmission = TransmissionType.BEBEK_MANUAL,
            price = 1200,
            bodyStyle = BikeBodyStyle.SUPRA_KPH,
            wheelStyle = WheelStyle.SPOKE,
            baseTopSpeedKmh = 105f,
            baseAccel = 1.16f,
            basePowerHp = 9.8f,
            baseWeightKg = 96f,
            tagline = "Bebek 125cc legenda, irit tapi atasannya oke.",
            palette = listOf(
                BikeColorOption("Hitam Merah", 0xFF1F2633, 0xFFE11D48),
                BikeColorOption("Biru Perak", 0xFF1D4ED8, 0xFFCBD5E1),
                BikeColorOption("Merah", 0xFFBE123C, 0xFF1E293B),
                BikeColorOption("Hijau Botol", 0xFF0F766E, 0xFFE2E8F0),
            ),
        ),
        BikeDefinition(
            id = "satria_fu",
            name = "Suzuki Satria FU",
            shortName = "Satria FU",
            engineCc = 150,
            transmission = TransmissionType.BEBEK_MANUAL,
            price = 2800,
            bodyStyle = BikeBodyStyle.SATRIA_FU,
            wheelStyle = WheelStyle.CAST_SPORT,
            baseTopSpeedKmh = 128f,
            baseAccel = 1.44f,
            basePowerHp = 15.8f,
            baseWeightKg = 95f,
            tagline = "Ayam jago 150cc DOHC ramping, teriak di atas!",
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
            engineCc = 110,
            transmission = TransmissionType.MATIC,
            price = 3600,
            bodyStyle = BikeBodyStyle.BEAT_DELUXE,
            wheelStyle = WheelStyle.CAST_5,
            baseTopSpeedKmh = 99f,
            baseAccel = 1.14f,
            basePowerHp = 8.9f,
            baseWeightKg = 89f,
            tagline = "110cc eSP irit & enteng, stop-and-go lincah.",
            palette = listOf(
                BikeColorOption("Hijau Doff", 0xFF2E5A4C, 0xFFD97706),
                BikeColorOption("Hitam Doff", 0xFF222834, 0xFFCBD5E1),
                BikeColorOption("Silver", 0xFF94A3B8, 0xFF0F172A),
                BikeColorOption("Biru Doff", 0xFF1E40AF, 0xFF38BDF8),
            ),
        ),
        BikeDefinition(
            id = "mx_king",
            name = "Yamaha MX King",
            shortName = "MX King",
            engineCc = 150,
            transmission = TransmissionType.MANUAL_KOPLING,
            price = 5200,
            bodyStyle = BikeBodyStyle.MX_KING,
            wheelStyle = WheelStyle.CAST_SPORT,
            baseTopSpeedKmh = 124f,
            baseAccel = 1.40f,
            basePowerHp = 15.2f,
            baseWeightKg = 116f,
            tagline = "150cc kopling padat, torsi menengah & top end jos.",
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
            engineCc = 125,
            transmission = TransmissionType.MATIC,
            price = 6800,
            bodyStyle = BikeBodyStyle.VARIO_OLD,
            wheelStyle = WheelStyle.CAST_SPORT,
            baseTopSpeedKmh = 107f,
            baseAccel = 1.22f,
            basePowerHp = 11.1f,
            baseWeightKg = 109f,
            tagline = "Matic 125cc langganan kopdar malam.",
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
            engineCc = 150,
            transmission = TransmissionType.MATIC,
            price = 8900,
            bodyStyle = BikeBodyStyle.VARIO_GEN2,
            wheelStyle = WheelStyle.CAST_SPORT,
            baseTopSpeedKmh = 114f,
            baseAccel = 1.30f,
            basePowerHp = 13.0f,
            baseWeightKg = 112f,
            tagline = "Matic 150cc berisi, tarikan bawah sampai atas padat.",
            palette = listOf(
                BikeColorOption("Merah Doff", 0xFFB91C1C, 0xFF1E293B),
                BikeColorOption("Putih Biru", 0xFFE5EAF2, 0xFF2563EB),
                BikeColorOption("Biru Doff", 0xFF1E3A8A, 0xFF38BDF8),
                BikeColorOption("Hitam Emas", 0xFF1C222D, 0xFFEAB308),
            ),
        ),
        BikeDefinition(
            id = "pcx",
            name = "Honda PCX",
            shortName = "Honda PCX",
            engineCc = 160,
            transmission = TransmissionType.MATIC,
            price = 12500,
            bodyStyle = BikeBodyStyle.PCX,
            wheelStyle = WheelStyle.CAST_SPORT,
            baseTopSpeedKmh = 118f,
            baseAccel = 1.33f,
            basePowerHp = 15.8f,
            baseWeightKg = 131f,
            tagline = "Maxi bongsor 160cc 4-valve, nyaman tapi kencang.",
            palette = listOf(
                BikeColorOption("Putih Mutiara", 0xFFF1F5F9, 0xFF3B82F6),
                BikeColorOption("Hitam Sultan", 0xFF1B202C, 0xFFD97706),
                BikeColorOption("Merah Marun", 0xFF881337, 0xFFE2E8F0),
                BikeColorOption("Silver Titanium", 0xFF7B8798, 0xFF0EA5E9),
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
        var topSpeed = bike.baseTopSpeedKmh + spec.speedBonusKmh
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

        // Realistic ceiling: Beat 110cc max ~162 km/j, Satria FU 150cc max ~194 km/j
        topSpeed = topSpeed.coerceAtMost(bike.baseTopSpeedKmh + 68f)

        val transFactor = if (bike.transmission.isManual) 0.96f else 1.0f
        val avgSpeedMs = (topSpeed / 3.6f) * (0.56f + (accel.coerceAtMost(3.1f) * 0.052f))
        val est201 = (201f / avgSpeedMs.coerceAtLeast(15f)) * transFactor

        return ComputedBikeStats(
            topSpeedKmh = topSpeed,
            accelRating = accel,
            powerHp = power,
            gripBonus = gripBonus,
            shiftWindowBonus = shiftWindowBonus,
            estimated201mSec = est201.coerceIn(6.2f, 15.8f),
        )
    }
}
