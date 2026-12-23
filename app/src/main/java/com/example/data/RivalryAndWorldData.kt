package com.example.data

import kotlin.math.roundToInt
import kotlin.random.Random

// ─────────────────────────────────────────────────────────────────────────────
// 1. BENGKEL RIVAL (Competing arrogant workshop in town)
// ─────────────────────────────────────────────────────────────────────────────
data class RivalBadPartOffer(
    val id: String,
    val title: String,
    val price: Int,
    val stockGain: Int = 5,
    val defectRisk: Float = 0.72f,
)

data class RivalWorkshopState(
    val ownerName: String = "Koh Anton Arogan",
    val workshopName: String = "Bengkel Bintang Kilat",
    val playerReputation: Int = 55, // 0..100
    val rivalReputation: Int = 62,  // 0..100
    val playerClosedRacesLeft: Int = 0,
    val rivalClosedRacesLeft: Int = 0,
    val badPartStock: Int = 0,
    val pendingBadOffer: RivalBadPartOffer? = null,
    val lastGossip: String = "",
    val duelCooldownRaces: Int = 1,
    val playerWinsVsRival: Int = 0,
    val rivalWinsVsPlayer: Int = 0,
) {
    val isRivalClosed: Boolean get() = rivalClosedRacesLeft > 0
    val isPlayerClosed: Boolean get() = playerClosedRacesLeft > 0
    val canTriggerDecisiveRace: Boolean get() = duelCooldownRaces <= 0 && !isRivalClosed && !isPlayerClosed
}

object RivalWorkshopCatalog {
    val gossips = listOf(
        "Koh Anton: \"Bengkel sebelah alatnya masih karatan, mending servis di gua!\"",
        "Anak warkop: \"Katanya bengkel lu stoknya sering kosong ya bro?\"",
        "Koh Anton: \"Harga mahal kerja lambat, pelanggan lu pindah ke tempat gua semua!\"",
        "Gosip kota: \"Rival lu nyebar info part bengkel lu katanya KW.\"",
        "Koh Anton: \"Kalau berani, adu penentu di trek malam biar jelas siapa raja bengkel!\"",
    )

    val jockeyRivalLines = listOf(
        "Bos! Si Anton sombong banget tuh, tantang aja biar bengkelnya tutup!",
        "Gua benci banget sama muka songongnya pemilik Bengkel Bintang Kilat!",
        "Jangan mau diremehin bos, sikat di trek!",
    )

    fun makeBadOffer(): RivalBadPartOffer = RivalBadPartOffer(
        id = "bad_${System.nanoTime()}",
        title = listOf("Paket Piston KW Murah", "Oli Curah Murah", "Roller Tiruan").random(),
        price = 110 + Random.nextInt(80),
        stockGain = 6,
        defectRisk = 0.72f,
    )
}

// ─────────────────────────────────────────────────────────────────────────────
// 2. PETA PART LANGKA (Rare part & junker tips in other cities)
// ─────────────────────────────────────────────────────────────────────────────
enum class RarePartTipSource(val label: String) {
    WARKOP("Obrolan Warkop"),
    CUSTOMER("Pelanggan Puas"),
    MANAGER("Manajer Tim"),
    JOCKEY_FRIEND("Teman Joki"),
}

data class RarePartTip(
    val id: String,
    val source: RarePartTipSource,
    val cityId: String,
    val targetName: String,
    val rarePartId: String? = null,
    val junkerBikeId: String? = null,
    val tipPrice: Int,
    val reliabilityPercent: Int, // 25..95
    val isReal: Boolean,
    val bought: Boolean = false,
    val racesLeft: Int = 4, // expires if player wastes too much time
    val jockeyWantsIt: Boolean = false,
) {
    val city: CityDef get() = CityCatalog.byId(cityId)
}

data class RarePartTipsState(
    val activeTips: List<RarePartTip> = emptyList(),
    val lastMessage: String = "",
    val foundCount: Int = 0,
    val zonkCount: Int = 0,
)

object RarePartTipCatalog {
    private val tippableRareIds = listOf(
        "rare_anti_overheat",
        "rare_oil_cooler",
        "rare_knalpot_akra",
        "rare_ecu_motec",
        "rare_piston_forged",
        "rare_kruk_billet",
    )

    fun generateTip(source: RarePartTipSource, dreamBikeId: String?): RarePartTip {
        val otherCities = CityCatalog.all.filter { it.id != "kota_awal" }
        val city = otherCities.random()
        val isExpensive = Random.nextFloat() < 0.55f
        val rel = if (isExpensive) 76 + Random.nextInt(20) else 28 + Random.nextInt(32)
        val price = if (isExpensive) 650 + Random.nextInt(450) else 150 + Random.nextInt(180)
        val isReal = Random.nextInt(100) < rel
        val isPart = Random.nextFloat() < 0.78f
        val rpId = if (isPart) tippableRareIds.random() else null
        val rpName = rpId?.let { RarePartCatalog.byId(it)?.name } ?: "Motor Rongsok Langka"
        val jkId = if (!isPart) listOf("rx_king", "nsr_150", "f1zr", "satria_fu").random() else null
        val targetName = if (isPart) rpName else "${BikeCatalog.byId(jkId ?: "rx_king").shortName} Rongsok"
        val jockeyWants = dreamBikeId != null && (jkId == dreamBikeId || rpId == "rare_anti_overheat" || rpId == "rare_oil_cooler")
        return RarePartTip(
            id = "tip_${System.nanoTime()}",
            source = source,
            cityId = city.id,
            targetName = targetName,
            rarePartId = rpId,
            junkerBikeId = jkId,
            tipPrice = price,
            reliabilityPercent = rel,
            isReal = isReal,
            bought = false,
            racesLeft = 3 + Random.nextInt(3),
            jockeyWantsIt = jockeyWants,
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 3. PASAR MALAM (Moving night market with stalls & mini-games)
// ─────────────────────────────────────────────────────────────────────────────
enum class NightMarketSpot(val key: String, val label: String, val x: Float, val y: Float) {
    ALUN_ALUN("alun", "Alun-Alun Kota", 500f, 320f),
    LAPANGAN("lapangan", "Lapangan Belakang", 200f, 330f),
    DERMAGA("dermaga", "Parkiran Timur", 815f, 335f),
}

enum class NightMarketStallItem(
    val id: String,
    val label: String,
    val category: String,
    val baseCost: Int,
    val note: String,
) {
    HELM_DRAG("nm_helm", "Helm Full-Face Neon", "Helm & Gear", 380, "Naikin gaya & semangat joki +10%"),
    JAKET_TIM("nm_jaket", "Jaket Racing Malam", "Helm & Gear", 460, "Aura tim makin sangar, morale +14%"),
    STIKER_KILAT("nm_stiker", "Stiker Hologram", "Stiker", 140, "Tempelan kece buat motor"),
    MAKANAN_TIM("nm_makan", "Nasi Goreng & Kopi Tim", "Makanan", 95, "Kurangin capek joki -25% & morale +8%"),
    JAJAN_JOKI("nm_jajan", "Es Kopi & Martabak Joki", "Makanan", 65, "Bikin joki permanen makin betah!"),
}

data class NightMarketState(
    val spotIndex: Int = 0,
    val daysUntilMove: Int = 3,
    val isNight: Boolean = true,
    val rivalStallPriceCut: Float = 0.78f,
    val jockeyAskedSnack: Boolean = false,
    val lastMiniGameResult: String = "",
    val unlockedGearIds: Set<String> = emptySet(),
) {
    val spot: NightMarketSpot get() = NightMarketSpot.entries[spotIndex.coerceIn(0, NightMarketSpot.entries.lastIndex)]
}

// ─────────────────────────────────────────────────────────────────────────────
// 4. ANAK BARU MINTA DIAJARIN (Rookie mentee at basecamp)
// ─────────────────────────────────────────────────────────────────────────────
enum class RookieStage(val step: Int, val label: String) {
    INTRO(0, "Baru Datang"),
    CITY_RIDE(1, "Latihan Keliling Kota"),
    EASY_RACE(2, "Balap Santai NPC"),
    DEBUT_MATCH(3, "Siap Debut Geng Sebelah"),
    GRADUATED(4, "Resmi Joki Tambahan!"),
    RECRUITED_RIVAL(5, "Direkrut Bengkel Rival!"),
}

data class RookieState(
    val active: Boolean = true,
    val name: String = "Raka",
    val trait: String = "Gugup di start tapi tekun belajar",
    val bikeId: String = "vega_r",
    val dreamBikeId: String = "satria_fu",
    val level: Int = 1,
    val xp: Int = 0,
    val morale: Int = 70,
    val loyalty: Int = 60, // 0..100
    val stageStep: Int = 0,
    val loanedBikeId: String? = null,
    val neglectedRaces: Int = 0,
    val workingAtWorkshop: Boolean = false,
    val workingAtJockeyBiz: Boolean = false,
    val jockeyJealousy: Int = 35, // drops as player treats both fairly
    val lastNote: String = "Bang, ajarin gua balap dong! Motor gua masih bebek standar nih...",
) {
    val stage: RookieStage get() = RookieStage.entries.firstOrNull { it.step == stageStep } ?: RookieStage.INTRO
    val isGraduated: Boolean get() = stageStep == RookieStage.GRADUATED.step
    val joinedRival: Boolean get() = stageStep == RookieStage.RECRUITED_RIVAL.step
    val skillRating: Float get() = (0.36f + level * 0.08f + xp * 0.002f).coerceIn(0.35f, 0.90f)
}

// ─────────────────────────────────────────────────────────────────────────────
// 5. JOKI PERMANEN BUKA USAHA SENDIRI
// ─────────────────────────────────────────────────────────────────────────────
enum class JockeyBusinessType(val key: String, val label: String) {
    NONE("none", "Belum Ada Usaha"),
    COFFEE_STALL("coffee", "Lapak Kopi Basecamp"),
    BRANCH_WORKSHOP("branch", "Bengkel Cabang Kota"),
}

enum class JockeyBusinessStatus(val key: String, val label: String) {
    UNTUNG("untung", "Untung!"),
    SEPI("sepi", "Sepi"),
    RUGI("rugi", "Rugi"),
    BANGKRUT("bangkrut", "Bangkrut"),
}

data class JockeyBusinessState(
    val type: JockeyBusinessType = JockeyBusinessType.NONE,
    val businessName: String = "",
    val cityId: String = "kota_awal",
    val capitalCoins: Int = 0,
    val playerInvestedCoins: Int = 0,
    val lastCycleProfit: Int = 0,
    val totalPlayerSharePaid: Int = 0,
    val status: JockeyBusinessStatus = JockeyBusinessStatus.SEPI,
    val cyclesRun: Int = 0,
    val busyRefusingRide: Boolean = false,
    val hiredRookie: Boolean = false,
) {
    val isOpen: Boolean get() = type != JockeyBusinessType.NONE && status != JockeyBusinessStatus.BANGKRUT
}

// ─────────────────────────────────────────────────────────────────────────────
// 7. DUEL MEKANIK (Setting duel on identical bikes with limited budget/timer)
// ─────────────────────────────────────────────────────────────────────────────
enum class MechanicDuelStyle(val key: String, val label: String, val hint: String) {
    AGRESIF_AWAL("aggro", "Galak Awal", "Fokus start & akselerasi, tapi rawan panas di akhir!"),
    TOP_SPEED("top", "Top Speed", "Gear panjang & adem buat ujung trek"),
    DINGIN_AMAN("cool", "Adem & Awet", "Utamakan oil cooler & radiator biar stabil"),
    SEIMBANG("bal", "Seimbang", "Settingan rapi di semua sektor"),
}

data class MechanicDuelTune(
    val gearRear: Int = 40,       // 34..46
    val carbAfr: Int = 52,        // 30..75
    val tirePsi: Int = 29,        // 22..36
    val exhaustLevel: Int = 1,    // 1..3
    val boreTier: Int = 1,        // 1..3
    val radiatorLevel: Int = 1,   // 1..3
    val hasOilCooler: Boolean = false,
) {
    fun cost(budgetBase: Int = 0): Int =
        budgetBase + (exhaustLevel - 1) * 350 + (boreTier - 1) * 550 + (radiatorLevel - 1) * 300 + (if (hasOilCooler) 450 else 0)
}

data class MechanicDuelState(
    val activeOfferPending: Boolean = false,
    val wagerCoins: Int = 1200,
    val rivalStyle: MechanicDuelStyle = MechanicDuelStyle.AGRESIF_AWAL,
    val bikeId: String = "jupiter_z",
    val budgetCoins: Int = 1800,
    val wins: Int = 0,
    val losses: Int = 0,
    val declineStreak: Int = 0,
    val lastResultNote: String = "",
    val lastJockeyComment: String = "",
    val cooldownRaces: Int = 2,
)

// ─────────────────────────────────────────────────────────────────────────────
// 8. DUEL JOKI PERMANEN (1v1 jockey vs jockey with live instructions!)
// ─────────────────────────────────────────────────────────────────────────────
enum class JockeyInstruction(val key: String, val label: String, val shortLabel: String, val helpText: String) {
    FOKUS("fokus", "Fokus Gaspol!", "FOKUS", "Top speed maksimal (+9%). Minus: start biasa, cepat panas & rawan senggolan."),
    GEBER("geber", "Geber Tahan RPM!", "GEBER", "Akselerasi nyentak (+11% setelah turun gigi/start). Minus: boros, cepat panas & rawan spin."),
    TAHAN("tahan", "Tahan Wheelie!", "TAHAN", "Ban depan napak & stabil saat NOS/top speed. Minus: akselerasi turun tipis."),
    AMAN("aman", "Main Aman Adem!", "AMAN", "Mesin jauh lebih adem (-34% panas) & paling sering diturutin. Minus: tenaga turun dikit."),
    MOMENTUM("momentum", "Tarik Momentum!", "MOMENTUM", "Spesial 2× per balap (start & slipstream/nyalip). Pas momennya: +10% selama 3 detik!"),
}

enum class NpcJockeyPersonality(val key: String, val label: String) {
    GALAK_START("galak", "Galak di Start"),
    SABAR_AKHIR("sabar", "Sabar Nunggu Akhir"),
    GAMPANG_PANIK("panik", "Panik Kalau Dipepet"),
    STABIL("stabil", "Stabil & Dingin"),
}

data class JockeyDuelState(
    val pendingChallenge: Boolean = false,
    val opponentName: String = "Diki Bintang",
    val opponentBikeId: String = "satria_fu",
    val opponentPersonality: NpcJockeyPersonality = NpcJockeyPersonality.GALAK_START,
    val wagerCoins: Int = 900,
    val wins: Int = 0,
    val losses: Int = 0,
    val lastOpponentName: String = "Belum ada",
    val injuredRacesLeft: Int = 0,
    val rematchRequested: Boolean = false,
    val triggerSource: String = "Bengkel Rival",
    val cooldownRaces: Int = 2,
)

// ─────────────────────────────────────────────────────────────────────────────
// 9. DIRECT NPC / MECHANIC CHALLENGE & SPARRING
// ─────────────────────────────────────────────────────────────────────────────
data class DirectChallengeRecord(
    val wins: Int = 0,
    val losses: Int = 0,
) {
    val wantsHigherBet: Boolean get() = wins >= 2 && wins > losses
    val wantsEqualizedBike: Boolean get() = wins >= 3
}

object DirectChallengeCatalog {
    data class SpecialNpc(
        val id: String,
        val name: String,
        val roleLabel: String,
        val bikeId: String,
        val isRivalMechanic: Boolean,
        val personality: NpcJockeyPersonality,
        val mechStyle: MechanicDuelStyle,
        val baseBet: Int,
        val x: Float,
        val y: Float,
    )

    val specialNpcs: List<SpecialNpc> = listOf(
        SpecialNpc("sp_mech_rival", "Tomi Mekanik Rival", "Mekanik Bintang Kilat", "jupiter_z", true, NpcJockeyPersonality.GALAK_START, MechanicDuelStyle.AGRESIF_AWAL, 650, 610f, 190f),
        SpecialNpc("sp_j_aldo", "Aldo Warkop", "Joki NPC", "satria_fu", false, NpcJockeyPersonality.GAMPANG_PANIK, MechanicDuelStyle.SEIMBANG, 420, 390f, 470f),
        SpecialNpc("sp_j_rezki", "Rezki Senyap", "Joki NPC", "mx_king", false, NpcJockeyPersonality.SABAR_AKHIR, MechanicDuelStyle.TOP_SPEED, 550, 825f, 465f),
    )

    fun refusalReasonOrNull(id: String, tickSeed: Int): String? {
        val hash = (id.hashCode() + tickSeed) % 10
        return when (hash) {
            1, -1 -> "Lagi sibuk bongkar mesin pelanggan, ntar lagi aja!"
            2, -2 -> "Tangan lagi cedera ringan habis jatuh kemarin."
            else -> null
        }
    }
}
