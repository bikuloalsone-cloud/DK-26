package com.dk26.football

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Persisted single-player progress. All data remains on the device; no account or server is used. */
class CareerProgress(context: Context) {
    private val preferences = context.getSharedPreferences("dk26_career_v1", Context.MODE_PRIVATE)

    data class Snapshot(
        val clubName: String,
        val season: Int,
        val played: Int,
        val wins: Int,
        val draws: Int,
        val losses: Int,
        val goalsFor: Int,
        val goalsAgainst: Int,
        val coins: Int,
        val roster: List<String>
    ) {
        val points: Int get() = wins * 3 + draws
    }

    fun load(): Snapshot = Snapshot(
        clubName = preferences.getString(KEY_CLUB, DEFAULT_CLUB) ?: DEFAULT_CLUB,
        season = preferences.getInt(KEY_SEASON, 1).coerceAtLeast(1),
        played = preferences.getInt(KEY_PLAYED, 0).coerceAtLeast(0),
        wins = preferences.getInt(KEY_WINS, 0).coerceAtLeast(0),
        draws = preferences.getInt(KEY_DRAWS, 0).coerceAtLeast(0),
        losses = preferences.getInt(KEY_LOSSES, 0).coerceAtLeast(0),
        goalsFor = preferences.getInt(KEY_GF, 0).coerceAtLeast(0),
        goalsAgainst = preferences.getInt(KEY_GA, 0).coerceAtLeast(0),
        coins = preferences.getInt(KEY_COINS, 500).coerceAtLeast(0),
        roster = readRoster()
    )

    /** Records a completed result exactly once when called by a match result flow. */
    fun recordResult(goalsFor: Int, goalsAgainst: Int): Snapshot {
        val safeFor = goalsFor.coerceAtLeast(0)
        val safeAgainst = goalsAgainst.coerceAtLeast(0)
        val current = load()
        val win = safeFor > safeAgainst
        val draw = safeFor == safeAgainst
        val reward = when {
            win -> 100
            draw -> 50
            else -> 25
        }
        preferences.edit()
            .putInt(KEY_PLAYED, current.played + 1)
            .putInt(KEY_WINS, current.wins + if (win) 1 else 0)
            .putInt(KEY_DRAWS, current.draws + if (draw) 1 else 0)
            .putInt(KEY_LOSSES, current.losses + if (!win && !draw) 1 else 0)
            .putInt(KEY_GF, current.goalsFor + safeFor)
            .putInt(KEY_GA, current.goalsAgainst + safeAgainst)
            .putInt(KEY_COINS, current.coins + reward)
            .apply()
        return load()
    }

    fun startNewSeason(): Snapshot {
        val season = load().season + 1
        preferences.edit()
            .putInt(KEY_SEASON, season)
            .putInt(KEY_PLAYED, 0)
            .putInt(KEY_WINS, 0)
            .putInt(KEY_DRAWS, 0)
            .putInt(KEY_LOSSES, 0)
            .putInt(KEY_GF, 0)
            .putInt(KEY_GA, 0)
            .apply()
        return load()
    }

    fun renameClub(name: String): Snapshot {
        val safeName = name.trim().take(24)
        if (safeName.isNotEmpty()) preferences.edit().putString(KEY_CLUB, safeName).apply()
        return load()
    }

    /** Buy a fictional player card for coins; repeated purchases are rejected. */
    fun recruit(playerId: String, price: Int): Boolean {
        val safeId = playerId.trim().take(64)
        if (safeId.isEmpty() || price <= 0) return false
        val current = load()
        if (safeId in current.roster || current.coins < price) return false
        val roster = JSONArray().apply {
            current.roster.forEach(::put)
            put(safeId)
        }
        preferences.edit()
            .putInt(KEY_COINS, current.coins - price)
            .putString(KEY_ROSTER, roster.toString())
            .apply()
        return true
    }

    fun reset(): Snapshot {
        preferences.edit().clear().apply()
        return load()
    }

    private fun readRoster(): List<String> {
        val encoded = preferences.getString(KEY_ROSTER, null) ?: return emptyList()
        return runCatching {
            val json = JSONArray(encoded)
            (0 until json.length()).mapNotNull { index -> json.optString(index).takeIf(String::isNotBlank) }
        }.getOrDefault(emptyList())
    }

    private companion object {
        const val KEY_CLUB = "club"
        const val KEY_SEASON = "season"
        const val KEY_PLAYED = "played"
        const val KEY_WINS = "wins"
        const val KEY_DRAWS = "draws"
        const val KEY_LOSSES = "losses"
        const val KEY_GF = "goals_for"
        const val KEY_GA = "goals_against"
        const val KEY_COINS = "coins"
        const val KEY_ROSTER = "roster"
        const val DEFAULT_CLUB = "DK United"
    }
}

/** Simple, deterministic offline fixture list for the career/tournament menu. */
object OfflineCompetition {
    private val clubs = listOf("DK United", "Blue Comets", "Red Falcons", "North Stars", "Coastal FC", "Iron Wolves", "Green Valley", "Royal City")

    fun fixtures(round: Int): List<Pair<String, String>> {
        val offset = round.coerceAtLeast(0) % clubs.size
        val rotated = clubs.drop(offset) + clubs.take(offset)
        return rotated.chunked(2).map { it[0] to it[1] }
    }

    fun nextOpponent(round: Int, userClub: String): String =
        fixtures(round).flatten().firstOrNull { it != userClub } ?: clubs.first()
}

/** Serializable structured match options, passed by the menu to the match screen. */
data class MatchSetup(val mode: Mode, val homeTeam: String, val awayTeam: String) {
    enum class Mode { QUICK_MATCH, CAREER, TOURNAMENT, TRAINING }

    fun toJson(): String = JSONObject()
        .put("mode", mode.name)
        .put("home", homeTeam)
        .put("away", awayTeam)
        .toString()

    companion object {
        fun fromJson(value: String?): MatchSetup? = runCatching {
            val json = JSONObject(value ?: return null)
            MatchSetup(
                mode = Mode.valueOf(json.optString("mode")),
                homeTeam = json.optString("home", "DK United"),
                awayTeam = json.optString("away", "Blue Comets")
            )
        }.getOrNull()
    }
}
