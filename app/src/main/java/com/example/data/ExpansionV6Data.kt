package com.example.data

import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

// ─────────────────────────────────────────────────────────────────────────────
// #7 BIG BIKE CLASSES & LICENSES (250cc - 1000cc)
// ─────────────────────────────────────────────────────────────────────────────
enum class BikeClassTier(
    val tier: Int,
    val label: String,
    val minCc: Int,
    val maxCc: Int,
    val requiredLicense: Int,
    val isBigBike: Boolean,
) {
    SMALL(0, "Kelas Kecil (<250cc)", 50, 249, 0, false),
    CC_250(1, "250cc Twin", 250, 349, 0, true),
    CC_400(2, "400cc Sport", 350, 520, 0, true),
    CC_600(3, "600cc Supersport", 521, 625, 1, true),
    CC_650(4, "650cc Naked", 626, 700, 1, true),
    CC_750(5, "750cc Sport", 701, 825, 1, true),
    CC_900(6, "900cc Hyper Naked", 826, 950, 2, true),
    CC_1000(7, "1000cc Superbike", 951, 1300, 2, true);

    companion object {
        fun forCc(cc: Int): BikeClassTier = entries.firstOrNull { cc in it.minCc..it.maxCc } ?: if (cc >= 951) CC_1000 else SMALL
    }
}

data class RacingLicenseDef(
    val level: Int,
    val name: String,
    val unlockedClassLabel: String,
    val reqReputation: Int,
    val coinPrice: Int,
    val reqTournamentWins: Int = 0,
    val reqRaceWins: Int = 0,
)

object LicenseCatalog {
    val all: List<RacingLicenseDef> = listOf(
        RacingLicenseDef(0, "Tanpa Lisensi", "Bebek, Matic, 250cc & 400cc langsung kebuka!", 0, 0),
        RacingLicenseDef(1, "Lisensi Motor Gede (600–750cc)", "Supersport 600, Naked 650 & Sport 750", 55, 8500),
        RacingLicenseDef(2, "Lisensi Superbike (900–1000cc)", "Hyper Naked 900 & Superbike 1000cc", 70, 22000),
    )

    fun autoLevelByRep(reputation: Int): Int =
        all.lastOrNull { reputation >= it.reqReputation }?.level ?: 0

    fun unlockedLevel(reputation: Int, purchasedLevel: Int): Int =
        maxOf(autoLevelByRep(reputation), purchasedLevel).coerceIn(0, 2)

    fun unlockedLevel(reputation: Int, tournamentWins: Int, raceWins: Int): Int =
        autoLevelByRep(reputation)

    fun byLevel(level: Int): RacingLicenseDef = all.firstOrNull { it.level == level } ?: all.first()

    fun nextAfter(level: Int): RacingLicenseDef? = all.firstOrNull { it.level == level + 1 }
}

// Exclusive Big-Bike Parts (cannot be mixed with small-bike parts!)
enum class BigBikePartType(
    val key: String,
    val label: String,
    val baseCost: Int,
    val speedPerLvl: Float,
    val accelPerLvl: Float,
    val powerPerLvl: Float,
    val heatProtPerLvl: Float,
    val note: String,
) {
    MOGE_OIL_COOLER("moge_oil_cooler", "Oil Cooler Moge", 3200, 1.5f, 0.04f, 1.2f, 0.24f, "Khusus 250cc–1000cc, tekan suhu ekstrem"),
    MOGE_ANTI_OVERHEAT("moge_anti_overheat", "Anti Overheat Moge", 5600, 2.0f, 0.05f, 1.5f, 0.42f, "Aman gaspol motor gede sampai 300°C"),
    MOGE_NOS_BOTTLE("moge_nos", "NOS Botol Gede Moge", 4200, 4.5f, 0.14f, 5.0f, -0.06f, "Semprotan NOS jauh lebih padat"),
    MOGE_WIDE_TIRE("moge_tire", "Ban Lebar Moge", 2900, 1.0f, 0.12f, 0.5f, 0.04f, "Cengkeram torsi 650–1000cc anti spin"),
    MOGE_EXHAUST("moge_exhaust", "Knalpot Titanium Moge", 4600, 5.8f, 0.10f, 6.2f, 0.02f, "Napas atas teriak makin brutal"),
    MOGE_SPROCKET("moge_sprocket", "Gir Racing Moge", 2400, 3.2f, 0.09f, 1.8f, 0.0f, "Rasio khusus motor gede"),
}

// ─────────────────────────────────────────────────────────────────────────────
// #8 PASAR GELAP: 30 DISTINCT BLACK MARKET ITEMS
// ─────────────────────────────────────────────────────────────────────────────
enum class BlackMarketCategory(val label: String) {
    MESIN("Mesin"),
    ELEKTRONIK("Elektronik"),
    BAHAN_BAKAR("Bahan Bakar"),
    NOS("NOS"),
    KNALPOT("Knalpot"),
    TRANSMISI("Transmisi"),
    BAN_KAKI("Ban & Kaki-Kaki"),
    RINGANIN("Ringanin Motor"),
    PENDINGIN("Pendingin"),
}

data class BlackMarketItemDef(
    val id: String,
    val number: Int,
    val name: String,
    val category: BlackMarketCategory,
    val basePrice: Int,
    val buffText: String,
    val downsideText: String,
    val speedBonusKmh: Float = 0f,
    val accelBonus: Float = 0f,
    val powerBonusHp: Float = 0f,
    val heatMult: Float = 1.0f,          // < 1 cooler, > 1 hotter
    val fuelBurnMult: Float = 1.0f,
    val gripBonus: Float = 0f,
    val stabilityBonus: Float = 0f,
    val noiseLevel: Float = 0f,          // raises police raid chance
    val extraNitroCharges: Int = 0,
    val nitroPowerMult: Float = 1.0f,
    val bannedInOfficial: Boolean = true,
    val injectionOrBigOnly: Boolean = false,
    val radiatorOrBigOnly: Boolean = false,
    val oneRaceOnly: Boolean = false,
    val riskyForRookie: Boolean = false,
    val deniesOfficialService: Boolean = false,
)

object BlackMarketCatalog {
    val allItems: List<BlackMarketItemDef> = listOf(
        // MESIN (1-6)
        BlackMarketItemDef("bm_karbu", 1, "Karbu Selundupan", BlackMarketCategory.MESIN, 1450, "Tenaga naik gede di semua putaran", "Boros & gampang brebet kalau setting ngaco", 6f, 0.16f, 4.2f, 1.08f, 1.28f),
        BlackMarketItemDef("bm_bore", 2, "Blok Bore Gelap", BlackMarketCategory.MESIN, 2400, "CC naik jauh di atas batas kelas", "Cepat panas & rawan DQ scrutineering resmi", 11f, 0.25f, 8.5f, 1.26f, 1.20f, bannedInOfficial = true),
        BlackMarketItemDef("bm_piston", 3, "Piston Forged Gelap", BlackMarketCategory.MESIN, 1850, "Tahan kompresi tinggi, tenaga naik", "Wajib bensin bagus, bensin biasa ngelitik", 5f, 0.13f, 3.8f, 1.05f),
        BlackMarketItemDef("bm_cam", 4, "Cam Racing Gelap", BlackMarketCategory.MESIN, 1650, "Putaran atas teriak, top speed naik", "Putaran bawah loyo, start lemot", 9.5f, -0.05f, 4.6f, 1.06f),
        BlackMarketItemDef("bm_kruk", 5, "Kruk As Stroke Up", BlackMarketCategory.MESIN, 2200, "Torsi bawah serem, akselerasi nyentak", "Getaran gede, part lain cepat aus", 3.5f, 0.28f, 5.2f, 1.12f, 1.14f),
        BlackMarketItemDef("bm_klep", 6, "Klep Titanium", BlackMarketCategory.MESIN, 2750, "RPM tinggi tanpa floating", "Mahal; kalau putus servisnya bikin nangis", 6.5f, 0.14f, 4.5f, 1.04f, bannedInOfficial = false),
        // ELEKTRONIK (7-10)
        BlackMarketItemDef("bm_cdi", 7, "CDI No Limiter", BlackMarketCategory.ELEKTRONIK, 1550, "RPM tanpa batas!", "Over-rev dikit mesin bisa jebol", 7.5f, 0.15f, 3.5f, 1.22f, bannedInOfficial = true),
        BlackMarketItemDef("bm_ecu", 8, "ECU Remap Gelap", BlackMarketCategory.ELEKTRONIK, 2600, "Tenaga halus naik semua RPM (injeksi/moge)", "Bengkel resmi nolak servis motor ini", 8.0f, 0.18f, 6.0f, 1.06f, injectionOrBigOnly = true, deniesOfficialService = true),
        BlackMarketItemDef("bm_koil", 9, "Koil Api Besar", BlackMarketCategory.ELEKTRONIK, 980, "Pembakaran sempurna, respon gas tajam", "Busi cepat mati", 2.8f, 0.11f, 2.0f, 1.04f, bannedInOfficial = false),
        BlackMarketItemDef("bm_busi", 10, "Busi Iridium Selundupan", BlackMarketCategory.ELEKTRONIK, 620, "Start gampang, tenaga stabil", "Banyak barang palsu kualitas jelek", 1.8f, 0.08f, 1.2f, 0.98f, bannedInOfficial = false),
        // BAHAN BAKAR (11-13)
        BlackMarketItemDef("bm_bensol", 11, "Bensol", BlackMarketCategory.BAHAN_BAKAR, 880, "Oktan tinggi, tenaga naik, mesin lebih adem", "Mahal, stok sering habis", 4.5f, 0.12f, 3.4f, 0.86f, 1.15f, oneRaceOnly = true),
        BlackMarketItemDef("bm_octboost", 12, "Oktan Booster Gelap", BlackMarketCategory.BAHAN_BAKAR, 450, "Bensin biasa langsung galak", "Efek cuma 1 balap!", 3.2f, 0.11f, 2.5f, 1.06f, oneRaceOnly = true),
        BlackMarketItemDef("bm_metanol", 13, "Campuran Metanol", BlackMarketCategory.BAHAN_BAKAR, 1150, "Tenaga naik gede & mesin adem banget", "Korosif, selang & karbu cepat rusak", 8.0f, 0.22f, 6.5f, 0.72f, 1.38f, oneRaceOnly = true, bannedInOfficial = true),
        // NOS (14-16)
        BlackMarketItemDef("bm_nos_big", 14, "Botol NOS Gede", BlackMarketCategory.NOS, 2100, "Semprotan NOS jadi 3–4× per balap", "Bobot berat, kurang lincah", 3.0f, -0.02f, 2.0f, 1.10f, extraNitroCharges = 2, bannedInOfficial = true),
        BlackMarketItemDef("bm_nos_dry", 15, "NOS Kering Gelap", BlackMarketCategory.NOS, 1950, "Semprotan NOS lebih galak dari biasa", "Suhu mesin lonjak serem, rawan jebol", 5.5f, 0.10f, 4.8f, 1.28f, nitroPowerMult = 1.24f, bannedInOfficial = true),
        BlackMarketItemDef("bm_solenoid", 16, "Solenoid Racing", BlackMarketCategory.NOS, 1300, "NOS nyembur lebih cepat & rata", "Botol NOS cepat habis", 2.0f, 0.08f, 1.8f, 1.06f, nitroPowerMult = 1.14f, bannedInOfficial = false),
        // KNALPOT (17-18)
        BlackMarketItemDef("bm_exhaust", 17, "Knalpot Full System Gelap", BlackMarketCategory.KNALPOT, 1900, "Napas panjang, top speed naik", "Berisik banget, polisi gampang dengar!", 8.5f, 0.12f, 5.2f, 0.96f, noiseLevel = 0.45f, bannedInOfficial = true),
        BlackMarketItemDef("bm_header", 18, "Header Titanium", BlackMarketCategory.KNALPOT, 1550, "Ringan & gas buang lancar", "Gampang penyok kena benturan", 5.0f, 0.09f, 3.0f, 0.94f, noiseLevel = 0.18f, bannedInOfficial = false),
        // TRANSMISI (19-21)
        BlackMarketItemDef("bm_gear", 19, "Gir Rasio Custom", BlackMarketCategory.TRANSMISI, 1700, "Rasio gigi bebas di luar standar", "Salah setting motor malah loyo", 6.0f, 0.14f, 2.2f, 1.0f, bannedInOfficial = false),
        BlackMarketItemDef("bm_chain", 20, "Rantai 415 Ringan", BlackMarketCategory.TRANSMISI, 920, "Putaran roda enteng, akselerasi naik", "Cepat mulur / rawan putus di motor galak", 2.2f, 0.14f, 1.2f, 1.0f, bannedInOfficial = false),
        BlackMarketItemDef("bm_kevlar", 21, "Kampas Kopling Kevlar", BlackMarketCategory.TRANSMISI, 1250, "Anti selip pas start galak & GEBER", "Tuas kopling berat", 1.5f, 0.16f, 1.5f, 0.97f, bannedInOfficial = false),
        // BAN & KAKI-KAKI (22-25)
        BlackMarketItemDef("bm_slick", 22, "Ban Slick Gelap", BlackMarketCategory.BAN_KAKI, 1600, "Nempel banget di trek kering", "Licin parah pas hujan & ilegal di kota", 2.5f, 0.18f, 0f, 1.0f, gripBonus = 0.18f, noiseLevel = 0.15f, bannedInOfficial = true),
        BlackMarketItemDef("bm_magnesium", 23, "Velg Magnesium", BlackMarketCategory.BAN_KAKI, 2350, "Jauh lebih ringan, lincah & akselerasi naik", "Gampang retak kena lubang", 3.5f, 0.19f, 1.0f, 1.0f, gripBonus = 0.05f, bannedInOfficial = false),
        BlackMarketItemDef("bm_shock", 24, "Shock Tabung Gelap", BlackMarketCategory.BAN_KAKI, 1480, "Stabil pas wheelie, NOS & top speed", "Keras, kurang nyaman keliling kota", 2.0f, 0.06f, 0f, 1.0f, stabilityBonus = 0.25f, bannedInOfficial = false),
        BlackMarketItemDef("bm_radial", 25, "Rem Radial Gelap", BlackMarketCategory.BAN_KAKI, 1380, "Ngerem pakem banget buat late braking", "Raka gampang ngunci roda depan!", 1.2f, 0.04f, 0f, 1.0f, stabilityBonus = 0.18f, riskyForRookie = true, bannedInOfficial = false),
        // RINGANIN MOTOR (26-28)
        BlackMarketItemDef("bm_carbon", 26, "Bodi Karbon", BlackMarketCategory.RINGANIN, 3600, "Bobot turun drastis, semua sektor naik", "Mahal banget, jatuh dikit retak", 5.5f, 0.20f, 2.8f, 1.0f, stabilityBonus = 0.10f, bannedInOfficial = false),
        BlackMarketItemDef("bm_tank", 27, "Tangki Aluminium", BlackMarketCategory.RINGANIN, 1280, "Ringan & bensin lebih adem", "Kapasitas bensin kecil, sering isi bensin", 2.5f, 0.10f, 0.8f, 0.94f, fuelBurnMult = 1.22f, bannedInOfficial = false),
        BlackMarketItemDef("bm_bolts", 28, "Baut Titanium Set", BlackMarketCategory.RINGANIN, 950, "Bobot turun tipis tapi kerasa", "Mahal buat barang sekecil itu", 1.8f, 0.07f, 0.6f, 0.99f, bannedInOfficial = false),
        // PENDINGIN (29-30)
        BlackMarketItemDef("bm_radiator", 29, "Radiator Gede Gelap", BlackMarketCategory.PENDINGIN, 2450, "Suhu turun jauh (radiator/moge)", "Berat & rawan bocor kena kerikil", -0.8f, -0.02f, 1.2f, 0.68f, radiatorOrBigOnly = true, bannedInOfficial = false),
        BlackMarketItemDef("bm_oilcool", 30, "Oil Cooler Gede Gelap", BlackMarketCategory.PENDINGIN, 2700, "Oli jauh lebih adem & awet banget", "Selang rawan bocor kalau masang ngaco", 0.5f, 0.02f, 1.5f, 0.62f, bannedInOfficial = false),
    )

    fun byId(id: String): BlackMarketItemDef? = allItems.firstOrNull { it.id == id }
    fun byCategory(cat: BlackMarketCategory): List<BlackMarketItemDef> = allItems.filter { it.category == cat }
}

data class BlackMarketState(
    val dayKey: Int = 0,
    val priceMultipliers: Map<String, Float> = emptyMap(),
    val stockByItem: Map<String, Int> = emptyMap(),
    val ownedItemIds: Set<String> = emptySet(),
    val equippedItemsByBike: Map<String, Set<String>> = emptyMap(),
    val oneRaceBoosterIds: Map<String, Int> = emptyMap(),
    val superbikeAvailableToday: Boolean = false,
    val superbikeBoughtByRival: Boolean = false,
    val rivalPurchasedNote: String = "",
    val impoundedBikeIds: Set<String> = emptySet(),
    val raidActive: Boolean = false,
    val raidPendingBikeId: String? = null,
    val raidPendingItemId: String? = null,
    val raidPendingFine: Int = 1800,
    val lastNotice: String = "",
) {
    fun priceOf(def: BlackMarketItemDef): Int {
        val m = priceMultipliers[def.id] ?: 1.0f
        return (def.basePrice * m).roundToInt().coerceAtLeast(250)
    }

    fun sellBackPrice(def: BlackMarketItemDef): Int = (priceOf(def) * 0.42f).roundToInt()

    fun stockOf(id: String): Int = stockByItem[id] ?: 2

    fun equippedOn(bikeId: String): List<BlackMarketItemDef> =
        equippedItemsByBike[bikeId].orEmpty().mapNotNull { BlackMarketCatalog.byId(it) }

    fun hasBannedItemOn(bikeId: String): Boolean =
        equippedOn(bikeId).any { it.bannedInOfficial }

    fun refreshIfNeeded(currentDay: Int): BlackMarketState {
        if (dayKey == currentDay && priceMultipliers.isNotEmpty()) return this
        val newPrices = BlackMarketCatalog.allItems.associate { it.id to (0.78f + Random.nextFloat() * 0.56f) }
        val newStock = BlackMarketCatalog.allItems.associate { item ->
            item.id to when {
                item.id == "bm_bensol" || item.id == "bm_metanol" -> if (Random.nextFloat() < 0.72f) 1 + Random.nextInt(2) else 0
                item.basePrice >= 2500 -> if (Random.nextFloat() < 0.65f) 1 else 0
                else -> 1 + Random.nextInt(3)
            }
        }
        val sbAvail = Random.nextFloat() < 0.45f
        val rivalTookSb = !sbAvail && Random.nextFloat() < 0.40f
        return copy(
            dayKey = currentDay,
            priceMultipliers = newPrices,
            stockByItem = newStock,
            superbikeAvailableToday = sbAvail,
            superbikeBoughtByRival = rivalTookSb,
            rivalPurchasedNote = if (rivalTookSb) "Koh Anton duluan borong Superbike 1000 Gelap hari ini!" else "",
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// #1 TRANSFER JOKI & JOKI KEDUA
// ─────────────────────────────────────────────────────────────────────────────
enum class JockeyTrait(val key: String, val label: String, val desc: String) {
    RAIN_MASTER("rain", "Jago Hujan", "Kencang & minim selip pas lintasan basah"),
    LAUNCH_BEAST("launch", "Galak Start", "Start cepat & nyentak di 200m awal"),
    LATE_CLOSER("closer", "Sabar Akhir", "Simpan tenaga di awal, nyalip brutal di akhir"),
    BEBEK_ONLY("bebek", "Spesialis Bebek/Kecil", "Jago motor kecil/bebek, loyo bawa moge!"),
    MOGE_PRO("moge", "Spesialis Moge", "Tenang & ganas di 250cc–1000cc"),
    WHEELIE_PRO("wheelie", "Spesialis Wheelie", "Jago jaga keseimbangan & poin wheelie panjang!"),
}

data class TransferJockeyCandidate(
    val id: String,
    val name: String,
    val originTeam: String,
    val skillRating: Float,
    val transferFee: Int,
    val salaryPerCycle: Int,
    val reqRacesAgainst: Int,
    val reqReputation: Int,
    val trait: JockeyTrait,
    val maxCcAllowed: Int,
    val bikeId: String,
    val helmetHex: Long,
    val shirtHex: Long,
)

object TransferJockeyCatalog {
    val all: List<TransferJockeyCandidate> = listOf(
        TransferJockeyCandidate("tj_aldi", "Aldi Warkop", "Anak Jalanan", 0.60f, 0, 60, 2, 0, JockeyTrait.BEBEK_ONLY, 1000, "satria_fu", 0xFF38BDF8, 0xFF0284C7),
        TransferJockeyCandidate("tj_rezki", "Rezki Senyap", "Tim Pelabuhan", 0.72f, 250, 110, 2, 0, JockeyTrait.LATE_CLOSER, 1000, "mx_king", 0xFFA855F7, 0xFF6B21A8),
        TransferJockeyCandidate("tj_bara", "Bara Hujan", "Geng Pantura", 0.79f, 450, 160, 2, 0, JockeyTrait.RAIN_MASTER, 1000, "vario_gen2", 0xFF10B981, 0xFF047857),
        TransferJockeyCandidate("tj_diki", "Diki Bintang", "Bengkel Bintang Kilat", 0.85f, 1800, 320, 2, 0, JockeyTrait.LAUNCH_BEAST, 1000, "veloce_r25", 0xFFF59E0B, 0xFFB45309),
        TransferJockeyCandidate("tj_reno", "Reno Superbike", "Pendatang Kota Utara", 0.91f, 3800, 540, 2, 0, JockeyTrait.MOGE_PRO, 1000, "zephyr_600", 0xFFEF4444, 0xFF991B1B),
        TransferJockeyCandidate("tj_dani_wl", "Dani Stunt", "Anak Malam Selatan", 0.76f, 650, 190, 2, 0, JockeyTrait.WHEELIE_PRO, 1000, "rx_king", 0xFF22D3EE, 0xFF0E7490),
    )

    fun byId(id: String): TransferJockeyCandidate? = all.firstOrNull { it.id == id }
}

data class ContractedJockey(
    val id: String,
    val name: String,
    val skillRating: Float,
    val salaryPerCycle: Int,
    val contractRacesLeft: Int,
    val trait: JockeyTrait,
    val maxCcAllowed: Int,
    val wins: Int = 0,
    val losses: Int = 0,
    val morale: Int = 76,
    val fatigue: Int = 0,
    val injuredRacesLeft: Int = 0,
    val unusedRaces: Int = 0,
    val lateSalaryCount: Int = 0,
    val duoBond: Int = 20, // 0..100 bond with permanent jockey
    val helmetHex: Long = 0xFF38BDF8,
    val shirtHex: Long = 0xFF0284C7,
) {
    val isReady: Boolean get() = injuredRacesLeft <= 0 && fatigue < 85
    val statusLabel: String get() = when {
        injuredRacesLeft > 0 -> "Cedera ($injuredRacesLeft balap)"
        fatigue >= 70 -> "Capek ($fatigue%)"
        else -> "Siap Balap"
    }
    val effectiveSkill: Float get() {
        val m = ((morale - 50) / 50f) * 0.12f
        val f = (fatigue / 100f) * 0.14f
        return (skillRating + m - f).coerceIn(0.32f, 0.97f)
    }
}

data class IncomingTransferOffer(
    val targetJockeyId: String, // "rookie" or contracted jockey id
    val targetName: String,
    val buyerTeam: String,
    val offerCoins: Int,
    val keepSalaryRaise: Int,
)

data class JockeyTransferState(
    val secondJockey: ContractedJockey? = null,
    val releasedOrSoldIds: Set<String> = emptySet(),
    val racesVsCandidate: Map<String, Int> = emptyMap(),
    val pendingOffer: IncomingTransferOffer? = null,
    val selfOfferCandidateId: String? = null, // candidate who chats player after 2 races!
    val dismissedSelfOfferIds: Set<String> = emptySet(),
    val permJealousy: Int = 0,          // 0..100
    val duoChemistry: Int = 15,         // 0..100 (boosts 2v2 / 3v3 / estafet!)
    val permUsesRecent: Int = 0,
    val secondUsesRecent: Int = 0,
    val lastMessage: String = "",
)

// ─────────────────────────────────────────────────────────────────────────────
// #2 ORDERAN CUSTOM PELANGGAN BENGKEL
// ─────────────────────────────────────────────────────────────────────────────
enum class CustomOrderGoal(val key: String, val label: String, val requestText: String) {
    SNAPPY_ECONOMY("snap_eco", "Galak + Irit", "Bikin motor saya galak di awal tapi nggak boros ya!"),
    TOP_SPEED("top", "Full Top Speed", "Top speed aja, akselerasi belakangan."),
    COOL_TOURING("cool", "Adem Touring", "Yang penting adem, sering saya pakai touring jauh."),
    WHEELIE_STABLE("wheelie", "Wheelie Stabil", "Enak buat wheelie tapi tetap stabil!"),
    MOGE_POWER("moge_pwr", "Moge Kencang Adem", "Moge saya harus galak & nggak overheat di tol!"),
}

enum class CustomOrderDifficulty(val label: String, val rewardMult: Float, val repReward: Int, val repPenalty: Int) {
    BIASA("Pelanggan Biasa", 1.0f, 4, 4),
    ANAK_BALAP("Anak Balap", 1.55f, 8, 7),
    RIVAL_NYAMAR("?? Pelanggan Misterius", 1.85f, 12, 11),
}

data class CustomOrderTune(
    val gearRear: Int = 40,          // 34..46 (big = accel/wheelie, small = top speed)
    val carbSize: Int = 24,          // 18..34 (big = power/boros, small = irit)
    val tirePsi: Int = 29,           // 22..36
    val coolingTier: Int = 1,        // 0..3 (0=std, 1=rad, 2=oil cooler, 3=anti overheat)
    val shockTier: Int = 1,          // 0..2
    val useOwnRarePart: Boolean = false,
) {
    fun cost(isBigBike: Boolean): Int {
        val m = if (isBigBike) 1.6f else 1.0f
        val base = ((carbSize - 18) * 35 + coolingTier * 360 + shockTier * 220 + abs(gearRear - 40) * 30) * m
        return base.roundToInt()
    }
}

data class CustomWorkshopOrder(
    val id: String,
    val customerName: String,
    val bikeId: String,
    val goal: CustomOrderGoal,
    val difficulty: CustomOrderDifficulty,
    val budgetCoins: Int,
    val racesLeft: Int,
    val isDisguisedRival: Boolean = false,
    val isRegularCustomer: Boolean = false,
    val helperAssigned: String? = null, // "raka" or "perm"
    val lastFeedback: String = "",
)

object CustomOrderCatalog {
    private val normalNames = listOf("Mas Deni", "Teh Rina", "Kang Eko", "Bang Fajar", "Bli Komang", "Pak Hendra")
    private val racerNames = listOf("Bima Gaspol", "Tyo Rebah", "Gilang FFA", "Reza Malam")

    fun generate(reputation: Int, hasBigBikeUnlocked: Boolean): CustomWorkshopOrder {
        val isRival = Random.nextFloat() < 0.16f
        val isRacer = !isRival && Random.nextFloat() < 0.40f
        val diff = when {
            isRival -> CustomOrderDifficulty.RIVAL_NYAMAR
            isRacer -> CustomOrderDifficulty.ANAK_BALAP
            else -> CustomOrderDifficulty.BIASA
        }
        val useMoge = hasBigBikeUnlocked && Random.nextFloat() < 0.32f
        val bikeId = if (useMoge) {
            listOf("veloce_r25", "vortex_400", "brutus_650", "apex_1000").random()
        } else {
            listOf("beat_karbu", "mio_karbu", "jupiter_z", "satria_fu", "mx_king", "aerox").random()
        }
        val goal = if (useMoge) CustomOrderGoal.MOGE_POWER else CustomOrderGoal.entries.filter { it != CustomOrderGoal.MOGE_POWER }.random()
        val budgetBase = if (useMoge) 2600 + Random.nextInt(1400) else if (isRacer) 1800 + Random.nextInt(900) else 1050 + Random.nextInt(600)
        return CustomWorkshopOrder(
            id = "co_${System.nanoTime()}",
            customerName = if (isRival) "Tamu Misterius" else if (isRacer) racerNames.random() else normalNames.random(),
            bikeId = bikeId,
            goal = goal,
            difficulty = diff,
            budgetCoins = budgetBase,
            racesLeft = 2 + Random.nextInt(2),
            isDisguisedRival = isRival,
            isRegularCustomer = reputation >= 72 && Random.nextFloat() < 0.3f,
        )
    }

    /** Returns match score 0..100 based on customer's request, heat, economy, and tune! */
    fun evaluate(order: CustomWorkshopOrder, tune: CustomOrderTune): Pair<Int, String> {
        var score = 50
        when (order.goal) {
            CustomOrderGoal.SNAPPY_ECONOMY -> {
                if (tune.gearRear >= 41) score += 22 else score -= 12
                if (tune.carbSize <= 24) score += 24 else score -= (tune.carbSize - 24) * 5
                if (tune.coolingTier >= 1) score += 8
            }
            CustomOrderGoal.TOP_SPEED -> {
                if (tune.gearRear <= 38) score += 28 else score -= (tune.gearRear - 38) * 5
                if (tune.carbSize >= 28) score += 20 else score -= 10
                if (tune.tirePsi >= 30) score += 6
            }
            CustomOrderGoal.COOL_TOURING -> {
                score += tune.coolingTier * 18 - 18
                if (tune.carbSize <= 26) score += 12 else score -= 12
                if (tune.useOwnRarePart) score += 14
            }
            CustomOrderGoal.WHEELIE_STABLE -> {
                if (tune.gearRear >= 42) score += 20 else score -= 10
                score += tune.shockTier * 18 - 10
                if (tune.tirePsi <= 27) score += 12
            }
            CustomOrderGoal.MOGE_POWER -> {
                if (tune.carbSize >= 28) score += 18 else score -= 12
                score += tune.coolingTier * 16 - 14
                if (tune.useOwnRarePart) score += 14
                if (tune.shockTier >= 1) score += 8
            }
        }
        val clamped = score.coerceIn(10, 100)
        val note = when {
            clamped >= 82 -> if (order.isDisguisedRival) "Ternyata dia Koh Anton nyamar! Dia kaget settinganmu gila!" else "COCOK BANGET! Pelanggan puas & bawa teman!"
            clamped >= 58 -> "Lumayan cocok dengan permintaan pelanggan."
            else -> if (order.goal == CustomOrderGoal.SNAPPY_ECONOMY && tune.carbSize > 26) "Terlalu boros! Karbu kegedean, pelanggan komplain!" else "Settingan meleset jauh, pelanggan kecewa!"
        }
        return clamped to note
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// #3 BALANCING, RIVAL MEMORY & PRE-RACE THREAT LABEL
// ─────────────────────────────────────────────────────────────────────────────
data class RivalMemoryEntry(
    val winsVsPlayer: Int = 0,
    val lossesVsPlayer: Int = 0,
    val preferredCounter: String = "balanced", // "early", "late", "anti_wheelie"
    val grudgeLevel: Int = 0, // 0..10
    val flexNote: String = "",
)

data class BalancingState(
    val driverWinStreak: Int = 0,
    val driverLoseStreak: Int = 0,
    val lastTacticHistory: List<String> = emptyList(),
    val rivalMemory: Map<String, RivalMemoryEntry> = emptyMap(),
    val newcomerPendingName: String? = null,
    val newcomerPendingBikeId: String? = null,
    val rejectedOrdersStreak: Int = 0,
    val rakaMechanicSkill: Int = 1,
    val rakaWins: Int = 0,
    val rakaLosses: Int = 0,
    val rakaFatigue: Int = 0,
    val rakaInjuredRacesLeft: Int = 0,
    val rakaLastMode: String = "-",
    val rakaUnusedStreak: Int = 0,
    val manualShiftMode: Boolean = false,
) {
    val rakaReady: Boolean get() = rakaInjuredRacesLeft <= 0 && rakaFatigue < 85
}

enum class OpponentThreatLevel(val label: String, val stars: Int) {
    LIGHT("Ringan", 1),
    BALANCED("Seimbang", 2),
    HEAVY("Berat", 3),
    ELITE("Di Atas Joki!", 4),
}
