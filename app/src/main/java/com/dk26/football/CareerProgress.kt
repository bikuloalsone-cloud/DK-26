package com.dk26.football

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Persisted single-player progress; currency is stored as Long to preserve the requested balances. */
class CareerProgress(context: Context) {
    private val preferences = context.getSharedPreferences("dk26_career_v1", Context.MODE_PRIVATE)

    data class Snapshot(
        val clubName: String, val season: Int, val played: Int, val wins: Int, val draws: Int,
        val losses: Int, val goalsFor: Int, val goalsAgainst: Int, val coins: Long,
        val roster: List<String>
    ) { val points: Int get() = wins * 3 + draws }

    private fun longValue(key: String, default: Long): Long = runCatching { preferences.getLong(key, default) }
        .getOrElse { runCatching { preferences.getInt(key, default.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()).toLong() }.getOrDefault(default) }

    fun load() = Snapshot(
        preferences.getString(KEY_CLUB, DEFAULT_CLUB) ?: DEFAULT_CLUB,
        preferences.getInt(KEY_SEASON, 1).coerceAtLeast(1),
        preferences.getInt(KEY_PLAYED, 0).coerceAtLeast(0),
        preferences.getInt(KEY_WINS, 0).coerceAtLeast(0),
        preferences.getInt(KEY_DRAWS, 0).coerceAtLeast(0),
        preferences.getInt(KEY_LOSSES, 0).coerceAtLeast(0),
        preferences.getInt(KEY_GF, 0).coerceAtLeast(0),
        preferences.getInt(KEY_GA, 0).coerceAtLeast(0),
        longValue(KEY_COINS, STARTING_COINS).coerceIn(0L, MAX_CURRENCY), readRoster()
    )

    @Synchronized fun spendCoins(amount: Long): Boolean {
        if (amount <= 0L) return false
        val current = load().coins
        if (current < amount) return false
        return preferences.edit().putLong(KEY_COINS, current - amount).commit()
    }

    @Synchronized fun addCoins(amount: Long): Long {
        if (amount <= 0L) return load().coins
        val updated = (load().coins + amount).coerceAtMost(MAX_CURRENCY)
        preferences.edit().putLong(KEY_COINS, updated).apply()
        return updated
    }

    fun hasPlayer(id: String): Boolean = id in load().roster

    @Synchronized fun addPlayer(id: String): Boolean {
        val safeId = id.trim().take(64)
        if (safeId.isBlank()) return false
        val current = load().roster
        if (safeId in current) return true
        val encoded = JSONArray().apply { current.forEach(::put); put(safeId) }
        return preferences.edit().putString(KEY_ROSTER, encoded.toString()).commit()
    }

    @Synchronized fun recruit(playerId: String, price: Int): Boolean {
        if (price !in 1..MAX_PLAYER_PRICE) return false
        val safeId = playerId.trim().take(64)
        if (safeId.isBlank() || hasPlayer(safeId) || !spendCoins(price.toLong())) return false
        return addPlayer(safeId)
    }

    fun recordResult(goalsFor: Int, goalsAgainst: Int): Snapshot {
        val gf = goalsFor.coerceAtLeast(0); val ga = goalsAgainst.coerceAtLeast(0); val old = load()
        val win = gf > ga; val draw = gf == ga
        preferences.edit().putInt(KEY_PLAYED, old.played + 1)
            .putInt(KEY_WINS, old.wins + if (win) 1 else 0)
            .putInt(KEY_DRAWS, old.draws + if (draw) 1 else 0)
            .putInt(KEY_LOSSES, old.losses + if (!win && !draw) 1 else 0)
            .putInt(KEY_GF, old.goalsFor + gf).putInt(KEY_GA, old.goalsAgainst + ga)
            .putLong(KEY_COINS, (old.coins + if (win) 100 else if (draw) 50 else 25).coerceAtMost(MAX_CURRENCY)).apply()
        return load()
    }

    fun startNewSeason(): Snapshot {
        preferences.edit().putInt(KEY_SEASON, load().season + 1).putInt(KEY_PLAYED, 0)
            .putInt(KEY_WINS, 0).putInt(KEY_DRAWS, 0).putInt(KEY_LOSSES, 0)
            .putInt(KEY_GF, 0).putInt(KEY_GA, 0).apply()
        return load()
    }

    fun renameClub(name: String): Snapshot {
        name.trim().take(24).takeIf(String::isNotEmpty)?.let { preferences.edit().putString(KEY_CLUB, it).apply() }
        return load()
    }

    fun reset(): Snapshot { preferences.edit().clear().apply(); return load() }

    private fun readRoster(): List<String> {
        val encoded = preferences.getString(KEY_ROSTER, null) ?: return emptyList()
        return runCatching { val json = JSONArray(encoded); (0 until json.length()).mapNotNull { json.optString(it).takeIf(String::isNotBlank) } }.getOrDefault(emptyList())
    }

    private companion object {
        const val KEY_CLUB="club"; const val KEY_SEASON="season"; const val KEY_PLAYED="played"
        const val KEY_WINS="wins"; const val KEY_DRAWS="draws"; const val KEY_LOSSES="losses"
        const val KEY_GF="goals_for"; const val KEY_GA="goals_against"; const val KEY_COINS="coins"
        const val KEY_ROSTER="roster"; const val DEFAULT_CLUB="DK United"
        const val STARTING_COINS=999_999_999_999_999L
        const val MAX_CURRENCY=9_000_000_000_000_000L
        const val MAX_PLAYER_PRICE=20_000
    }
}

object OfflineCompetition {
    private val clubs = listOf("DK United", "Blue Comets", "Red Falcons", "North Stars", "Coastal FC", "Iron Wolves", "Green Valley", "Royal City")
    fun fixtures(round: Int): List<Pair<String, String>> { val r=round.coerceAtLeast(0)%clubs.size; val c=clubs.drop(r)+clubs.take(r); return c.chunked(2).map { it[0] to it[1] } }
    fun nextOpponent(round: Int, userClub: String): String =
        fixtures(round).asSequence().flatMap { sequenceOf(it.first, it.second) }.firstOrNull { it != userClub } ?: clubs.first()
}

data class MatchSetup(val mode: Mode, val homeTeam: String, val awayTeam: String, val difficulty: Difficulty = Difficulty.NORMAL) {
    enum class Mode { QUICK_MATCH, CAREER, TOURNAMENT, TRAINING }
    enum class Difficulty { EASY, NORMAL, HARD, LEGEND }
    fun toJson() = JSONObject().put("mode", mode.name).put("home", homeTeam).put("away", awayTeam).put("difficulty", difficulty.name).toString()
    companion object {
        fun fromJson(value: String?): MatchSetup? = runCatching {
            val j=JSONObject(value ?: return null)
            MatchSetup(Mode.valueOf(j.optString("mode")), j.optString("home","DK United"), j.optString("away","Blue Comets"),
                runCatching { Difficulty.valueOf(j.optString("difficulty","NORMAL")) }.getOrDefault(Difficulty.NORMAL))
        }.getOrNull()
    }
}
