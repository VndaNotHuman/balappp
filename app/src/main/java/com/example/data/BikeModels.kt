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

enum class EngineSpec(
    val tier: Int,
    val displayName: String,
    val speedBonusKmh: Float,
    val accelBonus: Float,
    val powerBonusHp: Float,
    val upgradeCost: Int,
) {
    STANDAR(0, "Standar", 0f, 0f, 0f, 0),
    BORE_UP_54(1, "Bore Up 54", 11f, 0.14f, 3.2f, 450),
    BORE_UP_58(2, "Bore Up 58", 22f, 0.28f, 6.8f, 1100),
    BORE_UP_62(3, "Bore Up 62", 34f, 0.44f, 11.2f, 2200),
    BORE_UP_66(4, "Bore Up 66", 47f, 0.62f, 16.5f, 3900),
    SPEK_DEWA(5, "Spek Dewa", 63f, 0.85f, 23.5f, 6500);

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
    PISTON("piston", "Piston", "Kompresi & tarikan atas makin galak", 160, 2.2f, 0.045f, 0.9f),
    KLEP("klep", "Klep", "Aliran udara-bensin makin plong", 150, 2.0f, 0.038f, 0.8f),
    NOKEN_AS("noken_as", "Noken As", "Lift & durasi mantap di RPM tinggi", 170, 2.4f, 0.042f, 1.0f),
    KNALPOT("knalpot", "Knalpot", "Gas buang enteng + suara gahar", 140, 1.8f, 0.036f, 0.7f),
    KARBU_ECU("karbu_ecu", "Karbu / ECU", "Mapping bensin & pengapian jos", 180, 2.5f, 0.048f, 1.1f),
    BAN("ban", "Ban", "Grip aspal malam anti selip", 130, 0.8f, 0.055f, 0.3f),
    CVT("cvt", "CVT (Roller & Per)", "Akselerasi matic responsif anti gredek", 190, 2.2f, 0.068f, 0.9f, maticOnly = true),
    GEAR_SET("gear_set", "Gear Set", "Rasio gigi rapat, oper makin ngacir", 190, 2.6f, 0.065f, 0.9f, manualOnly = true);

    fun costForNextLevel(currentLevel: Int): Int {
        // currentLevel is 1..4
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
    val transmission: TransmissionType,
    val price: Int,
    val bodyStyle: BikeBodyStyle,
    val wheelStyle: WheelStyle,
    val baseTopSpeedKmh: Float,
    val baseAccel: Float, // relative rating 1.0 .. 2.8
    val basePowerHp: Float,
    val baseWeightKg: Float,
    val tagline: String,
    val defaultColorIndex: Int = 0,
    val palette: List<BikeColorOption>,
)

data class BikeUpgradeState(
    val engineSpecTier: Int = 0,
    val partLevels: Map<String, Int> = emptyMap(),
) {
    val engineSpec: EngineSpec get() = EngineSpec.fromTier(engineSpecTier)

    fun levelOf(part: UpgradePart): Int = (partLevels[part.key] ?: 1).coerceIn(1, 5)

    fun withEngineTier(tier: Int): BikeUpgradeState = copy(engineSpecTier = tier.coerceIn(0, 5))

    fun withPartLevel(part: UpgradePart, level: Int): BikeUpgradeState =
        copy(partLevels = partLevels + (part.key to level.coerceIn(1, 5)))
}

data class ComputedBikeStats(
    val topSpeedKmh: Float,
    val accelRating: Float, // Display & physics accel
    val powerHp: Float,
    val gripBonus: Float,
    val shiftWindowBonus: Float,
    val estimated201mSec: Float,
)

object BikeCatalog {
    val allBikes: List<BikeDefinition> = listOf(
        BikeDefinition(
            id = "beat_karbu",
            name = "Honda Beat Karbu",
            shortName = "Beat Karbu",
            transmission = TransmissionType.MATIC,
            price = 0,
            bodyStyle = BikeBodyStyle.BEAT_KARBU,
            wheelStyle = WheelStyle.CAST_5,
            baseTopSpeedKmh = 98f,
            baseAccel = 1.15f,
            basePowerHp = 8.2f,
            baseWeightKg = 89f,
            tagline = "Motor sejuta umat, enteng buat pemula!",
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
            transmission = TransmissionType.BEBEK_MANUAL,
            price = 1200,
            bodyStyle = BikeBodyStyle.SUPRA_KPH,
            wheelStyle = WheelStyle.SPOKE,
            baseTopSpeedKmh = 108f,
            baseAccel = 1.28f,
            basePowerHp = 9.8f,
            baseWeightKg = 96f,
            tagline = "Bebek legenda bapak, irit tapi bisa galak.",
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
            transmission = TransmissionType.BEBEK_MANUAL,
            price = 2800,
            bodyStyle = BikeBodyStyle.SATRIA_FU,
            wheelStyle = WheelStyle.CAST_SPORT,
            baseTopSpeedKmh = 126f,
            baseAccel = 1.56f,
            basePowerHp = 15.8f,
            baseWeightKg = 95f,
            tagline = "Ayam jago ramping lancip, DOHC teriak!",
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
            transmission = TransmissionType.MATIC,
            price = 3600,
            bodyStyle = BikeBodyStyle.BEAT_DELUXE,
            wheelStyle = WheelStyle.CAST_5,
            baseTopSpeedKmh = 112f,
            baseAccel = 1.48f,
            basePowerHp = 10.6f,
            baseWeightKg = 89f,
            tagline = "Ramping kekinian, tarikan bawah lincah abis.",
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
            transmission = TransmissionType.MANUAL_KOPLING,
            price = 5200,
            bodyStyle = BikeBodyStyle.MX_KING,
            wheelStyle = WheelStyle.CAST_SPORT,
            baseTopSpeedKmh = 132f,
            baseAccel = 1.68f,
            basePowerHp = 16.4f,
            baseWeightKg = 116f,
            tagline = "Raja jalanan, kopling padat & ban gambot.",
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
            transmission = TransmissionType.MATIC,
            price = 6800,
            bodyStyle = BikeBodyStyle.VARIO_OLD,
            wheelStyle = WheelStyle.CAST_SPORT,
            baseTopSpeedKmh = 124f,
            baseAccel = 1.62f,
            basePowerHp = 13.4f,
            baseWeightKg = 109f,
            tagline = "Muka galak mata dua, langganan balap malam.",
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
            transmission = TransmissionType.MATIC,
            price = 8900,
            bodyStyle = BikeBodyStyle.VARIO_GEN2,
            wheelStyle = WheelStyle.CAST_SPORT,
            baseTopSpeedKmh = 131f,
            baseAccel = 1.76f,
            basePowerHp = 15.2f,
            baseWeightKg = 112f,
            tagline = "Bodi lebih berisi, atasannya nendang terus!",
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
            transmission = TransmissionType.MATIC,
            price = 12500,
            bodyStyle = BikeBodyStyle.PCX,
            wheelStyle = WheelStyle.CAST_SPORT,
            baseTopSpeedKmh = 138f,
            baseAccel = 1.85f,
            basePowerHp = 17.5f,
            baseWeightKg = 131f,
            tagline = "Maxi bongsor sultan, mewah sekaligus kencang.",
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
                if (part == UpgradePart.BAN) gripBonus += extra * 0.06f
                if (part == UpgradePart.CVT || part == UpgradePart.GEAR_SET) {
                    shiftWindowBonus += extra * 0.015f
                }
            }
        }

        // Manual gets slight top-end efficiency bonus if shifted well
        val transFactor = if (bike.transmission.isManual) 0.96f else 1.0f
        val avgSpeedMs = (topSpeed / 3.6f) * (0.58f + (accel.coerceAtMost(3.2f) * 0.055f))
        val est201 = (201f / avgSpeedMs.coerceAtLeast(16f)) * transFactor

        return ComputedBikeStats(
            topSpeedKmh = topSpeed,
            accelRating = accel,
            powerHp = power,
            gripBonus = gripBonus,
            shiftWindowBonus = shiftWindowBonus,
            estimated201mSec = est201.coerceIn(5.6f, 16.5f),
        )
    }
}
