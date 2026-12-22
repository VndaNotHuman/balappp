package com.example.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class SavedProgress(
    val coins: Int = 1500,
    val ownedBikeIds: Set<String> = setOf("beat_karbu"),
    val selectedBikeId: String = "beat_karbu",
    val selectedColorByBike: Map<String, Int> = emptyMap(),
    val upgradesByBike: Map<String, BikeUpgradeState> = emptyMap(),
    val bestTimesByBike: Map<String, Float> = emptyMap(),
    val wins: Int = 0,
    val losses: Int = 0,
    val muted: Boolean = false,
)

class GameStorage(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): SavedProgress {
        val raw = prefs.getString(KEY_SAVE, null) ?: return SavedProgress()
        return runCatching {
            val json = JSONObject(raw)
            val owned = mutableSetOf("beat_karbu")
            val ownedArr = json.optJSONArray("ownedBikeIds") ?: JSONArray()
            for (i in 0 until ownedArr.length()) {
                owned.add(ownedArr.getString(i))
            }

            val colors = mutableMapOf<String, Int>()
            val colorsObj = json.optJSONObject("selectedColorByBike")
            if (colorsObj != null) {
                for (key in colorsObj.keys()) {
                    colors[key] = colorsObj.optInt(key, 0)
                }
            }

            val upgrades = mutableMapOf<String, BikeUpgradeState>()
            val upgradesObj = json.optJSONObject("upgradesByBike")
            if (upgradesObj != null) {
                for (bikeId in upgradesObj.keys()) {
                    val bikeUp = upgradesObj.getJSONObject(bikeId)
                    val tier = bikeUp.optInt("engineSpecTier", 0).coerceIn(0, 5)
                    val partsMap = mutableMapOf<String, Int>()
                    val partsObj = bikeUp.optJSONObject("parts")
                    if (partsObj != null) {
                        for (partKey in partsObj.keys()) {
                            partsMap[partKey] = partsObj.optInt(partKey, 1).coerceIn(1, 5)
                        }
                    }
                    upgrades[bikeId] = BikeUpgradeState(tier, partsMap)
                }
            }

            val bestTimes = mutableMapOf<String, Float>()
            val timesObj = json.optJSONObject("bestTimesByBike")
            if (timesObj != null) {
                for (bikeId in timesObj.keys()) {
                    val t = timesObj.optDouble(bikeId, -1.0).toFloat()
                    if (t > 0f) bestTimes[bikeId] = t
                }
            }

            val selectedId = json.optString("selectedBikeId", "beat_karbu").let {
                if (it in owned) it else "beat_karbu"
            }

            SavedProgress(
                coins = json.optInt("coins", 1500).coerceAtLeast(0),
                ownedBikeIds = owned,
                selectedBikeId = selectedId,
                selectedColorByBike = colors,
                upgradesByBike = upgrades,
                bestTimesByBike = bestTimes,
                wins = json.optInt("wins", 0).coerceAtLeast(0),
                losses = json.optInt("losses", 0).coerceAtLeast(0),
                muted = json.optBoolean("muted", false),
            )
        }.getOrDefault(SavedProgress())
    }

    fun save(progress: SavedProgress) {
        val json = JSONObject()
        json.put("coins", progress.coins)
        json.put("selectedBikeId", progress.selectedBikeId)
        json.put("wins", progress.wins)
        json.put("losses", progress.losses)
        json.put("muted", progress.muted)

        val ownedArr = JSONArray()
        progress.ownedBikeIds.forEach { ownedArr.put(it) }
        json.put("ownedBikeIds", ownedArr)

        val colorsObj = JSONObject()
        progress.selectedColorByBike.forEach { (k, v) -> colorsObj.put(k, v) }
        json.put("selectedColorByBike", colorsObj)

        val upgradesObj = JSONObject()
        progress.upgradesByBike.forEach { (bikeId, up) ->
            val bikeUp = JSONObject()
            bikeUp.put("engineSpecTier", up.engineSpecTier)
            val partsObj = JSONObject()
            up.partLevels.forEach { (partKey, lvl) -> partsObj.put(partKey, lvl) }
            bikeUp.put("parts", partsObj)
            upgradesObj.put(bikeId, bikeUp)
        }
        json.put("upgradesByBike", upgradesObj)

        val timesObj = JSONObject()
        progress.bestTimesByBike.forEach { (k, v) -> timesObj.put(k, v.toDouble()) }
        json.put("bestTimesByBike", timesObj)

        prefs.edit().putString(KEY_SAVE, json.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "balap_malam_save_v1"
        private const val KEY_SAVE = "progress_json"
    }
}
