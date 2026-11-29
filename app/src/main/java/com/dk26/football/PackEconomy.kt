package com.dk26.football

import android.content.Context
import org.json.JSONArray
import kotlin.random.Random

/** Local, offline-only gem/packs wallet; no real-money purchases or network calls. */
class PackEconomy(context: Context) {
    private val prefs = context.getSharedPreferences("dk26_pack_economy_v1", Context.MODE_PRIVATE)

    enum class Pack(val title: String, val cost: Int, val cards: Int, val guaranteedRating: Int) {
        STARTER("Pack Découverte", 100, 1, 0),
        PRO("Pack Pro", 250, 3, 82),
        LEGENDS("Pack Légendes", 500, 5, 90)
    }

    data class PackResult(val players: List<MarketOffer>, val duplicateCoins: Int, val balance: Int)

    fun gems(): Int = prefs.getInt(KEY_GEMS, 600).coerceAtLeast(0)
    fun coins(): Int = prefs.getInt(KEY_COINS, 0).coerceAtLeast(0)
    fun ownedIds(): Set<String> = readIds(KEY_OWNED).toSet()
    fun collection(): List<String> = readIds(KEY_COLLECTION)

    @Synchronized
    fun buy(pack: Pack, random: Random = Random.Default): PackResult? {
        val wallet = gems()
        if (wallet < pack.cost || DK26MarketCatalog.offers.isEmpty()) return null

        val owned = ownedIds().toMutableSet()
        val newlyAdded = mutableListOf<String>()
        val pulled = List(pack.cards) {
            val pool = DK26MarketCatalog.offers.filter { it.overall >= pack.guaranteedRating }
                .ifEmpty { DK26MarketCatalog.offers }
            // High-rated cards remain rare; pack tier raises the floor, not the odds to 100%.
            val weighted = pool.flatMap { offer ->
                val weight = when {
                    offer.overall >= 98 -> 1
                    offer.overall >= 95 -> 3
                    offer.overall >= 90 -> 8
                    offer.overall >= 85 -> 18
                    else -> 35
                }
                List(weight) { offer }
            }
            val card = weighted[random.nextInt(weighted.size)]
            if (owned.add(card.id)) newlyAdded += card.id
            card
        }
        val duplicates = pulled.count { it.id !in newlyAdded }
        val duplicateCoins = duplicates * 120
        val collection = (readIds(KEY_COLLECTION) + newlyAdded).distinct()
        prefs.edit()
            .putInt(KEY_GEMS, wallet - pack.cost)
            .putInt(KEY_COINS, coins() + duplicateCoins)
            .putString(KEY_OWNED, JSONArray(owned.toList()).toString())
            .putString(KEY_COLLECTION, JSONArray(collection).toString())
            .apply()
        return PackResult(pulled, duplicateCoins, gems())
    }

    /** Reward a user for offline play. Call once after a completed result, never per frame. */
    @Synchronized
    fun awardMatchGems(won: Boolean, drew: Boolean): Int {
        val reward = when { won -> 35; drew -> 20; else -> 12 }
        prefs.edit().putInt(KEY_GEMS, gems() + reward).apply()
        return reward
    }

    @Synchronized
    fun claimDailyGems(dayKey: String): Boolean {
        val day = dayKey.take(16)
        if (day.isBlank() || prefs.getString(KEY_DAILY, null) == day) return false
        prefs.edit().putString(KEY_DAILY, day).putInt(KEY_GEMS, gems() + 50).apply()
        return true
    }

    private fun readIds(key: String): List<String> {
        val value = prefs.getString(key, null) ?: return emptyList()
        return runCatching {
            val json = JSONArray(value)
            (0 until json.length()).mapNotNull { json.optString(it).takeIf(String::isNotBlank) }
        }.getOrDefault(emptyList())
    }

    private companion object {
        const val KEY_GEMS = "gems"
        const val KEY_COINS = "duplicate_coins"
        const val KEY_OWNED = "owned"
        const val KEY_COLLECTION = "collection"
        const val KEY_DAILY = "daily_claim"
    }
}
