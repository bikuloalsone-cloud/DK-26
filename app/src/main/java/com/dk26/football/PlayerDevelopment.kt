package com.dk26.football

import android.content.Context
import org.json.JSONObject

/** Offline attribute progression per owned card. Upgrades affect match action calculations. */
class PlayerDevelopment(context: Context) {
    private val prefs = context.getSharedPreferences("dk26_player_development_v1", Context.MODE_PRIVATE)

    enum class Skill(val label: String, val category: SkillAction) {
        FINISHING("Finition", SkillAction.FINESSE_SHOT),
        SHOT_POWER("Puissance de tir", SkillAction.POWER_SHOT),
        PASSING("Précision des passes", SkillAction.THROUGH_PASS),
        LONG_PASSING("Passes longues", SkillAction.LONG_PASS),
        BALL_CONTROL("Contrôle", SkillAction.QUICK_CONTROL),
        DRIBBLING("Dribble", SkillAction.TECHNICAL_DRIBBLE),
        SPEED("Vitesse", SkillAction.SPEED_BURST),
        DEFENDING("Défense", SkillAction.INTERCEPTION),
        TACKLING("Tacle", SkillAction.POWER_TACKLE),
        HEADING("Jeu aérien", SkillAction.AERIAL_DUEL)
    }

    fun level(playerId: String, skill: Skill): Int = prefs.getInt(key(playerId, skill), 0).coerceIn(0, 10)
    fun upgradeCost(playerId: String, skill: Skill): Long = 500L + level(playerId, skill) * 500L

    @Synchronized
    fun upgrade(playerId: String, skill: Skill): Boolean {
        val safeId = playerId.take(64)
        if (safeId.isBlank() || level(safeId, skill) >= 10) return false
        val cost = upgradeCost(safeId, skill)
        val wallet = CareerProgress(context).load().coins
        if (wallet < cost) return false
        if (!CareerProgress(context).spendCoins(cost)) return false
        prefs.edit().putInt(key(safeId, skill), level(safeId, skill) + 1).apply()
        return true
    }

    fun ratingBonus(playerId: String, skill: Skill): Int = level(playerId, skill) * 2

    fun readAll(playerId: String): Map<Skill, Int> = Skill.entries.associateWith { level(playerId, it) }

    private fun key(playerId: String, skill: Skill) = "${playerId.take(64)}_${skill.name}"
}

/** A one-off themed offline event card, with ten high-impact playstyles. */
object DelPieroStarEvent {
    const val PLAYER_ID = "event_del_piero_star_01"
    const val TITLE = "ÉTOILE DE TURIN"
    val player: FootballPlayer by lazy {
        val base = DK26MarketCatalog.find("legend_del_piero")?.toFootballPlayer()
            ?: MarketOffer(
                id = PLAYER_ID, firstName = "Alessandro", lastName = "Del Piero", era = "1990–2010",
                country = "Italie", position = PlayerPosition.ATTACKING_MIDFIELDER, overall = 99,
                price = 20_000, styles = emptySet(), preferredFoot = PreferredFoot.RIGHT
            ).toFootballPlayer()
        base.copy(
            id = PLAYER_ID,
            firstName = "Alessandro",
            lastName = "Del Piero — Événement",
            overallRating = 99,
            potential = 99,
            skillMoves = 5,
            weakFoot = 5,
            playStyles = setOf(
                PlayStyle.FINESSE_SHOT, PlayStyle.POWER_SHOT, PlayStyle.LONG_PASS,
                PlayStyle.THROUGH_PASS, PlayStyle.QUICK_CONTROL, PlayStyle.TECHNICAL_DRIBBLING,
                PlayStyle.SPEED_BURST, PlayStyle.AERIAL_THREAT, PlayStyle.INTERCEPTOR,
                PlayStyle.POWER_TACKLE
            ),
            attributes = base.attributes.copy(
                acceleration = 99, sprintSpeed = 99, finishing = 99, shotPower = 99,
                longShots = 99, positioning = 99, shortPassing = 99, longPassing = 99,
                vision = 99, crossing = 99, dribbling = 99, ballControl = 99,
                agility = 99, balance = 99, reactions = 99, stamina = 99,
                strength = 99, jumping = 99, aggression = 99, interceptions = 99,
                defensiveAwareness = 99, standingTackle = 99, slidingTackle = 99, heading = 99
            )
        )
    }
}

/** Selects an owned card for the match and translates PlayStyles/upgrades to action multipliers. */
object MatchPlayerLoadout {
    fun activePlayer(context: Context): FootballPlayer? {
        val progress = CareerProgress(context)
        if (progress.hasPlayer(DelPieroStarEvent.PLAYER_ID)) return DelPieroStarEvent.player
        return progress.load().roster.asSequence()
            .mapNotNull { DK26MarketCatalog.find(it)?.toFootballPlayer() }
            .firstOrNull()
    }

    fun effect(context: Context, action: SkillAction): SkillEffect? {
        val player = activePlayer(context) ?: return null
        val base = PlayerSkills.getEffect(PlayerSkills.createProfile(player), action)
        val skill = PlayerDevelopment.Skill.entries.firstOrNull { it.category == action } ?: return base
        val bonus = PlayerDevelopment(context).ratingBonus(player.id, skill)
        val upgradeMultiplier = 1f + bonus / 100f
        return base.copy(
            powerMultiplier = (base.powerMultiplier * upgradeMultiplier).coerceAtMost(1.75f),
            accuracyMultiplier = (base.accuracyMultiplier * upgradeMultiplier).coerceAtMost(1.5f),
            speedMultiplier = (base.speedMultiplier * upgradeMultiplier).coerceAtMost(1.45f),
            controlMultiplier = (base.controlMultiplier * upgradeMultiplier).coerceAtMost(1.5f)
        )
    }

    fun power(context: Context, action: SkillAction, base: Float): Float =
        (base * (effect(context, action)?.powerMultiplier ?: 1f)).coerceIn(0.1f, 1f)

    fun movementMultiplier(context: Context): Float {
        val player = activePlayer(context) ?: return 1f
        val profile = PlayerSkills.createProfile(player)
        val boost = effect(context, SkillAction.SPEED_BURST)?.speedMultiplier ?: 1f
        return (0.72f + profile.speed / 360f + (boost - 1f) * 0.6f).coerceIn(0.75f, 1.28f)
    }
}

/** Event state remains on-device and can only be claimed once. */
class StarEventProgress(context: Context) {
    private val prefs = context.getSharedPreferences("dk26_star_event_v1", Context.MODE_PRIVATE)
    fun isClaimed() = prefs.getBoolean("del_piero_claimed", false)
    fun claim(): Boolean {
        if (isClaimed()) return false
        prefs.edit().putBoolean("del_piero_claimed", true).apply()
        return CareerProgress(context).addPlayer(DelPieroStarEvent.PLAYER_ID)
    }
}
