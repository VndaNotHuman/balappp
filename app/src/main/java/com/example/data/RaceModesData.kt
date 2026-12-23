package com.example.data

enum class RaceMode(val key: String, val label: String, val allowPoliceChase: Boolean) {
    QUICK_RACE("quick", "Balap Liar", allowPoliceChase = true),
    OFFICIAL_DRAG("official", "Drag Resmi", allowPoliceChase = false),
    CAREER("career", "Karir / Cerita", allowPoliceChase = true),
    TOURNAMENT("tournament", "Turnamen 16", allowPoliceChase = false),
    GHOST("ghost", "Lawan Ghost", allowPoliceChase = false),
    FFA_CLASS("ffa", "Kelas FFA", allowPoliceChase = false),
    STORY_RIVAL("rival", "Rival Tetap", allowPoliceChase = false),
    TEAM_2V2("team_2v2", "2v2 4 Motor Bareng", allowPoliceChase = false),
    TEAM_2V2_RELAY("team_relay", "2v2 Gantian", allowPoliceChase = false),
    LEAGUE("league", "Liga Musim", allowPoliceChase = false),
    STORY("story", "Cerita", allowPoliceChase = false),
    WEEKEND_EVENT("weekend", "Malam Minggu", allowPoliceChase = true),
    CITY_DUEL("city_duel", "Tantang Jalanan", allowPoliceChase = true),
    TOURING_KING("touring_king", "Raja Kota", allowPoliceChase = false),
    RIVAL_WORKSHOP_DUEL("rival_ws_duel", "Duel Bengkel Rival", allowPoliceChase = false),
    MECHANIC_DUEL("mech_duel", "Duel Mekanik", allowPoliceChase = false),
    JOCKEY_DUEL("jockey_duel", "Duel Joki", allowPoliceChase = false),
    ROOKIE_DEBUT("rookie_debut", "Debut Anak Baru", allowPoliceChase = false),
    DIRECT_NPC_DUEL("direct_npc", "Balap Langsung", allowPoliceChase = true),
    JOCKEY_SPAR("jockey_spar", "Latihan vs Joki", allowPoliceChase = false),
    ESTAFET_3("estafet_3", "Estafet Tim 3 Leg", allowPoliceChase = false),
    ELIMINATION("elimination", "Eliminasi 12 Motor", allowPoliceChase = false),
    TRACK_KING("track_king", "Raja Trek", allowPoliceChase = false),
    RANDOM_BIKE("random_bike", "Motor Acak", allowPoliceChase = false),
    HEAVY_RAIN("heavy_rain", "Balap Hujan Deras", allowPoliceChase = false),
    ENDURANCE_WHEELIE("endurance_wl", "Endurance Wheelie", allowPoliceChase = false),
    SPEC_EQUAL("spec_equal", "Motor Sama Semua", allowPoliceChase = false),
    BRACKET_16("bracket_16", "Bracket 16 Joki", allowPoliceChase = false),
    TOURNAMENT_SPEC("tourney_spec", "Turnamen Motor Sama", allowPoliceChase = false),
    TEAM_3V3("team_3v3", "Balapan 3 vs 3", allowPoliceChase = false),
    SMUGGLED_CHAOS("smuggled_chaos", "Mode Selundupan", allowPoliceChase = false),
}

data class TeamRaceLegSummary(
    val raceNumber: Int,
    val playerPos: Int,
    val teammatePos: Int,
    val enemy1Pos: Int,
    val enemy2Pos: Int,
    val playerTeamPts: Int,
    val enemyTeamPts: Int,
)

data class TeamMatchState(
    val teammateName: String,
    val teammateBikeId: String,
    val enemy1Name: String,
    val enemy1BikeId: String = "vario_gen2",
    val enemy2Name: String,
    val enemy2BikeId: String,
    val format: Team2v2Format = Team2v2Format.FOUR_PACK,
    val currentRaceIndex: Int = 0, // 0 = Race 1, 1 = Race 2
    val playerTeamScore: Int = 0,
    val enemyTeamScore: Int = 0,
    val legs: List<TeamRaceLegSummary> = emptyList(),
    val race1PlayerTime: Float = 0f,
    val race1Enemy1Time: Float = 0f,
) {
    val isSeriesFinished: Boolean
        get() = if (format == Team2v2Format.FOUR_PACK) legs.isNotEmpty() else legs.size >= 2
    val playerTeamWon: Boolean get() = playerTeamScore >= enemyTeamScore
}

enum class RivalStyle(
    val label: String,
    val launchDelayBias: Float,
    val launchBonusBias: Float,
    val topEndBias: Float,
    val shiftAccBias: Float,
    val falseStartChance: Float,
) {
    LAUNCH_PRO("Jago Start", -0.055f, 0.14f, -0.015f, 0.06f, 0.0f),
    TOP_END_KING("Top Speed Tinggi", 0.07f, -0.06f, 0.055f, 0.08f, 0.0f),
    RECKLESS_FALSE("Nekat Gaspol", -0.03f, 0.10f, 0.015f, -0.06f, 0.18f),
    TWO_STROKE_BEAST("2-Tak Galak", -0.02f, 0.12f, 0.03f, 0.05f, 0.04f),
    BALANCED("Seimbang", 0.0f, 0.02f, 0.01f, 0.02f, 0.02f),
}

data class RivalProfile(
    val id: String,
    val name: String,
    val nickname: String,
    val bikeId: String,
    val style: RivalStyle,
    val colorIndex: Int = 0,
)

data class CareerStage(
    val id: String,
    val chapter: Int,
    val stageNumber: Int,
    val rivalName: String,
    val rivalStyle: RivalStyle,
    val bikeId: String,
    val engineTier: Int,
    val partLevel: Int,
    val distance: RaceDistance,
    val weather: WeatherCondition,
    val isBoss: Boolean,
    val rewardCoins: Int,
    val dialog: String,
)

data class CareerChapter(
    val number: Int,
    val title: String,
    val subtitle: String,
    val bossRewardBonus: Int,
    val stages: List<CareerStage>,
)

object RivalCatalog {
    val profiles: List<RivalProfile> = listOf(
        RivalProfile("r_ujang", "Ujang Kopi", "Si Kilat Gang", "beat_karbu", RivalStyle.LAUNCH_PRO, 0),
        RivalProfile("r_diki", "Diki Knalpot", "Brebet Malam", "mio_karbu", RivalStyle.RECKLESS_FALSE, 2),
        RivalProfile("r_bima", "Bima Sutet", "Tarikan Bawah", "vega_r", RivalStyle.BALANCED, 0),
        RivalProfile("r_ardi", "Ardi Bengkel", "Bapak Supra", "supra_kph", RivalStyle.TOP_END_KING, 1),
        RivalProfile("r_rizki", "Rizki Jupie", "Jalur Kiri", "jupiter_z", RivalStyle.LAUNCH_PRO, 2),
        RivalProfile("r_fikri", "Fikri Matic", "Injeksi Halus", "mio_j", RivalStyle.BALANCED, 1),
        RivalProfile("r_aldy", "Aldy Ayam", "DOHC Teriak", "satria_fu", RivalStyle.TOP_END_KING, 0),
        RivalProfile("r_ilham", "Ilham Deluxe", "Santai Ngebut", "beat_deluxe", RivalStyle.LAUNCH_PRO, 0),
        RivalProfile("r_bagas", "Bagas Asap", "2-Tak Liar", "f1zr", RivalStyle.TWO_STROKE_BEAST, 1),
        RivalProfile("r_rendy", "Rendy Kopling", "Underbone Pro", "mx_king", RivalStyle.BALANCED, 0),
        RivalProfile("r_yoga", "Yoga Kopdar", "Lampu LED", "vario_old", RivalStyle.RECKLESS_FALSE, 2),
        RivalProfile("r_satria", "Satria Vario", "Raja Ringroad", "vario_gen2", RivalStyle.TOP_END_KING, 3),
        RivalProfile("r_farhan", "Farhan VVA", "Gambot Ngerem", "aerox", RivalStyle.LAUNCH_PRO, 0),
        RivalProfile("r_tio", "Tio Touring", "Maxi Sultan", "nmax", RivalStyle.TOP_END_KING, 0),
        RivalProfile("r_dani", "Dani PCX", "Mewah Kencang", "pcx", RivalStyle.BALANCED, 1),
        RivalProfile("r_koko", "Koko Jambret", "Raja Nguook", "rx_king", RivalStyle.TWO_STROKE_BEAST, 0),
    )

    val sleepProfiles: List<RivalProfile> = listOf(
        RivalProfile("rs_mio200", "Aji Tidur", "Sleep 200", "sleep_mio_200", RivalStyle.LAUNCH_PRO, 0),
        RivalProfile("rs_beat200", "Rama Ceper", "Beat Rebahan", "sleep_beat_200", RivalStyle.RECKLESS_FALSE, 1),
        RivalProfile("rs_jup200", "Nanda Bebek", "Jupie Rebah", "sleep_jupiter_200", RivalStyle.BALANCED, 0),
        RivalProfile("rs_mio250", "Bintang 250", "Piston 70", "sleep_mio_250", RivalStyle.TOP_END_KING, 2),
        RivalProfile("rs_fu250", "Fajar DOHC", "FU Rebah", "sleep_satria_250", RivalStyle.TOP_END_KING, 1),
        RivalProfile("rs_ffa300", "Dewa FFA", "Monster 300++", "sleep_ffa_300", RivalStyle.TOP_END_KING, 0),
    )

    fun byId(id: String): RivalProfile =
        (profiles + sleepProfiles).firstOrNull { it.id == id } ?: profiles.first()
}

object CareerCatalog {
    val chapters: List<CareerChapter> = listOf(
        CareerChapter(
            number = 1,
            title = "Bab 1: Balap Kampung",
            subtitle = "Lurusan aspal sempit dekat warkop",
            bossRewardBonus = 1800,
            stages = listOf(
                CareerStage("c1_1", 1, 1, "Ujang Kopi", RivalStyle.LAUNCH_PRO, "beat_karbu", 0, 1, RaceDistance.M201, WeatherCondition.CLEAR, false, 450, "Ayo tes Beat lo di depan warkop!"),
                CareerStage("c1_2", 1, 2, "Diki Knalpot", RivalStyle.RECKLESS_FALSE, "mio_karbu", 0, 2, RaceDistance.M201, WeatherCondition.CLEAR, false, 600, "Gue gaspol duluan nih, jangan kaget!"),
                CareerStage("c1_3", 1, 3, "Bima Sutet", RivalStyle.BALANCED, "vega_r", 1, 2, RaceDistance.M402, WeatherCondition.FOG, false, 800, "Malam berkabut, berani gas panjang?"),
                CareerStage("c1_b", 1, 4, "BOS RT.05: Pak Asep", RivalStyle.TOP_END_KING, "supra_kph", 1, 3, RaceDistance.M402, WeatherCondition.CLEAR, true, 1400, "Supra bapak udah bore up 54, lawan dulu!"),
            ),
        ),
        CareerChapter(
            number = 2,
            title = "Bab 2: Jalan Kota",
            subtitle = "Lampu jalan terang & rawan razia",
            bossRewardBonus = 3600,
            stages = listOf(
                CareerStage("c2_1", 2, 1, "Rizki Jupie", RivalStyle.LAUNCH_PRO, "jupiter_z", 1, 3, RaceDistance.M402, WeatherCondition.CLEAR, false, 1000, "Start lo lambat? Siap-siap ditinggal."),
                CareerStage("c2_2", 2, 2, "Yoga Kopdar", RivalStyle.RECKLESS_FALSE, "vario_old", 2, 3, RaceDistance.M402, WeatherCondition.RAIN, false, 1300, "Aspal basah gini jangan lupa ban basah!"),
                CareerStage("c2_3", 2, 3, "Aldy Ayam", RivalStyle.TOP_END_KING, "satria_fu", 2, 4, RaceDistance.M800, WeatherCondition.CLEAR, false, 1650, "Di atas 100 km/j baru kerasa DOHC-nya."),
                CareerStage("c2_b", 2, 4, "BOS KOTA: Bagas 2-Tak", RivalStyle.TWO_STROKE_BEAST, "f1zr", 3, 4, RaceDistance.M800, WeatherCondition.RAIN, true, 2600, "Asap biru gue bakal nutupin visor lo!"),
            ),
        ),
        CareerChapter(
            number = 3,
            title = "Bab 3: Jalan Bypass",
            subtitle = "Trek panjang, suhu mesin & top speed",
            bossRewardBonus = 6500,
            stages = listOf(
                CareerStage("c3_1", 3, 1, "Rendy Kopling", RivalStyle.BALANCED, "mx_king", 3, 4, RaceDistance.M800, WeatherCondition.FOG, false, 2200, "Kopling presisi, jangan sampai miss shift."),
                CareerStage("c3_2", 3, 2, "Farhan VVA", RivalStyle.LAUNCH_PRO, "aerox", 3, 4, RaceDistance.M1000, WeatherCondition.RAIN, false, 2700, "Cek radiator lo, 1km bikin mesin panas!"),
                CareerStage("c3_3", 3, 3, "Tio Touring", RivalStyle.TOP_END_KING, "nmax", 4, 4, RaceDistance.M1000, WeatherCondition.CLEAR, false, 3300, "Lurusan panjang punya gue, bos!"),
                CareerStage("c3_b", 3, 4, "BOS BYPASS: Koko King", RivalStyle.TWO_STROKE_BEAST, "rx_king", 4, 5, RaceDistance.M2000, WeatherCondition.FOG, true, 4800, "Raja jalanan 2-tak nggak pernah ngasih ampun!"),
            ),
        ),
        CareerChapter(
            number = 4,
            title = "Bab 4: Sirkuit Resmi",
            subtitle = "Puncak prestasi drag malam profesional",
            bossRewardBonus = 12000,
            stages = listOf(
                CareerStage("c4_1", 4, 1, "Satria Vario", RivalStyle.TOP_END_KING, "vario_gen2", 4, 5, RaceDistance.M402, WeatherCondition.CLEAR, false, 3800, "Waktu reaksi harus di bawah 0.2 detik!"),
                CareerStage("c4_2", 4, 2, "Dani PCX", RivalStyle.BALANCED, "pcx", 4, 5, RaceDistance.M1000, WeatherCondition.RAIN, false, 4500, "Tuning ban & tekanan harus pas di sirkuit."),
                CareerStage("c4_3", 4, 3, "Koko Jambret Pro", RivalStyle.TWO_STROKE_BEAST, "rx_king", 5, 5, RaceDistance.M1000, WeatherCondition.CLEAR, false, 5600, "Spek Dewa 2-tak siap teriak!"),
                CareerStage("c4_b", 4, 4, "JUARA NASIONAL: Raka NSR", RivalStyle.TWO_STROKE_BEAST, "nsr_150", 5, 5, RaceDistance.M2000, WeatherCondition.CLEAR, true, 9000, "Kalahkan gue di 2km buat buktiin siapa raja sebenarnya!"),
            ),
        ),
    )

    fun stageById(id: String): CareerStage? =
        chapters.flatMap { it.stages }.firstOrNull { it.id == id }
}

object TournamentHelper {
    val roundNames = listOf("16 Besar", "8 Besar", "Semifinal", "Final")
    val roundDistances = listOf(RaceDistance.M201, RaceDistance.M402, RaceDistance.M800, RaceDistance.M1000)
    const val CHAMPION_COIN_BONUS = 25_000
    const val RARE_REWARD_BIKE_ID = "nsr_150"

    fun roundLabel(roundIndex: Int): String = roundNames.getOrElse(roundIndex) { "Final" }

    fun createNewBracket(prevWins: Int): SavedTournamentState {
        val shuffled = RivalCatalog.profiles.shuffled().map { it.id }
        return SavedTournamentState(
            roundIndex = 0,
            activeRivalIds = shuffled,
            wonChampionships = prevWins,
            isEliminated = false,
            isChampion = false,
        )
    }

    fun roundPrize(roundIndex: Int): Int = when (roundIndex) {
        0 -> 1200
        1 -> 2400
        2 -> 4200
        else -> 8000
    }
}
