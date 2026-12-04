package com.dk26.football

import android.content.Context
import org.json.JSONArray
import kotlin.random.Random

/** Local offline-only wallet. No real-money purchases or network requests. */
class PackEconomy(context: Context) {
    private val prefs = context.getSharedPreferences("dk26_pack_economy_v1", Context.MODE_PRIVATE)
    enum class Pack(val title: String, val cards: Int, val guaranteedRating: Int) {
        STARTER("Pack Découverte", 1, 0), PRO("Pack Pro", 3, 82), LEGENDS("Pack Légendes", 5, 90);
        val cost: Long get() = PACK_COST
    }
    data class PackResult(val players: List<MarketOffer>, val duplicateCoins: Long, val balance: Long)
    fun gems(): Long = readLong(KEY_GEMS, STARTING_GEMS).coerceIn(0L, MAX_CURRENCY)
    fun coins(): Long = readLong(KEY_COINS, 0L).coerceAtLeast(0L)
    fun ownedIds(): Set<String> = readIds(KEY_OWNED).toSet()
    fun collection(): List<String> = readIds(KEY_COLLECTION)
    private fun readLong(key: String, fallback: Long): Long = runCatching { prefs.getLong(key, fallback) }
        .getOrElse { runCatching { prefs.getInt(key, fallback.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()).toLong() }.getOrDefault(fallback) }

    @Synchronized fun buy(pack: Pack, random: Random = Random.Default): PackResult? {
        val wallet=gems(); val offers=DK26MarketCatalog.offers
        if (wallet < PACK_COST || offers.isEmpty()) return null
        val owned=ownedIds().toMutableSet(); val added=mutableListOf<String>()
        val pool=offers.filter { it.overall >= pack.guaranteedRating }.ifEmpty { offers }
        val weighted=pool.flatMap { offer -> List(when { offer.overall>=98 -> 1; offer.overall>=95 -> 3; offer.overall>=90 -> 8; offer.overall>=85 -> 18; else -> 35 }) { offer } }
        val pulled=List(pack.cards) { val card=weighted[random.nextInt(weighted.size)]; if (owned.add(card.id)) added+=card.id; card }
        val duplicates=pulled.count { it.id !in added }
        val bonus=duplicates*DUPLICATE_COINS
        val editor=prefs.edit().putLong(KEY_GEMS,wallet-PACK_COST)
            .putLong(KEY_COINS,(coins()+bonus).coerceAtMost(MAX_CURRENCY))
            .putString(KEY_OWNED,JSONArray(owned.toList()).toString())
            .putString(KEY_COLLECTION,JSONArray((readIds(KEY_COLLECTION)+added).distinct()).toString())
        editor.apply()
        return PackResult(pulled,bonus,gems())
    }
    @Synchronized fun awardMatchGems(won:Boolean,drew:Boolean):Long {
        val reward=when { won->35L; drew->20L; else->12L }
        prefs.edit().putLong(KEY_GEMS,(gems()+reward).coerceAtMost(MAX_CURRENCY)).apply(); return reward
    }
    @Synchronized fun claimDailyGems(dayKey:String):Boolean {
        val day=dayKey.take(16); if(day.isBlank()||prefs.getString(KEY_DAILY,null)==day)return false
        prefs.edit().putString(KEY_DAILY,day).putLong(KEY_GEMS,(gems()+50L).coerceAtMost(MAX_CURRENCY)).apply(); return true
    }
    private fun readIds(key:String):List<String> { val value=prefs.getString(key,null)?:return emptyList(); return runCatching { val j=JSONArray(value); (0 until j.length()).mapNotNull { j.optString(it).takeIf(String::isNotBlank) } }.getOrDefault(emptyList()) }
    private companion object {
        const val KEY_GEMS="gems"; const val KEY_COINS="duplicate_coins"; const val KEY_OWNED="owned"; const val KEY_COLLECTION="collection"; const val KEY_DAILY="daily_claim"
        const val STARTING_GEMS=1_000_000_000_000_000L; const val MAX_CURRENCY=9_000_000_000_000_000L
        const val PACK_COST=3_000L; const val DUPLICATE_COINS=120L
    }
}
