package com.dk26.football

import android.content.Context

/** Offline attribute progression per owned player; upgrade levels influence match modifiers. */
class PlayerDevelopment(private val context: Context) {
    private val prefs = context.getSharedPreferences("dk26_player_development_v1", Context.MODE_PRIVATE)
    enum class Skill(val label:String,val action:SkillAction) {
        FINISHING("Finition",SkillAction.FINESSE_SHOT), SHOT_POWER("Puissance de tir",SkillAction.POWER_SHOT),
        PASSING("Précision des passes",SkillAction.THROUGH_PASS), LONG_PASSING("Passes longues",SkillAction.LONG_PASS),
        BALL_CONTROL("Contrôle",SkillAction.QUICK_CONTROL), DRIBBLING("Dribble",SkillAction.TECHNICAL_DRIBBLE),
        SPEED("Vitesse",SkillAction.SPEED_BURST), DEFENDING("Défense",SkillAction.INTERCEPTION),
        TACKLING("Tacle",SkillAction.POWER_TACKLE), HEADING("Jeu aérien",SkillAction.AERIAL_DUEL)
    }
    fun level(id:String,skill:Skill)=prefs.getInt(key(id,skill),0).coerceIn(0,10)
    fun upgradeCost(id:String,skill:Skill)=500L+level(id,skill)*500L
    @Synchronized fun upgrade(id:String,skill:Skill):Boolean {
        if(id.isBlank()||!CareerProgress(context).hasPlayer(id)||level(id,skill)>=10)return false
        if(!CareerProgress(context).spendCoins(upgradeCost(id,skill)))return false
        prefs.edit().putInt(key(id,skill),level(id,skill)+1).apply(); return true
    }
    fun ratingBonus(id:String,skill:Skill)=level(id,skill)*2
    private fun key(id:String,skill:Skill)="${id.take(64)}_${skill.name}"
}

object DelPieroStarEvent {
    const val PLAYER_ID="event_del_piero_star_01"; const val TITLE="ÉTOILE DE TURIN"
    val player:FootballPlayer by lazy {
        val base=MarketOffer(PLAYER_ID,"Alessandro","Del Piero","1990–2010","Italie",PlayerPosition.ATTACKING_MIDFIELDER,99,20_000,emptySet()).toFootballPlayer()
        base.copy(id=PLAYER_ID,lastName="Del Piero — Événement",overallRating=99,potential=99,skillMoves=5,weakFoot=5,
            playStyles=setOf(PlayStyle.FINESSE_SHOT,PlayStyle.POWER_SHOT,PlayStyle.LONG_PASS,PlayStyle.THROUGH_PASS,PlayStyle.QUICK_CONTROL,PlayStyle.TECHNICAL_DRIBBLING,PlayStyle.SPEED_BURST,PlayStyle.AERIAL_THREAT,PlayStyle.INTERCEPTOR,PlayStyle.POWER_TACKLE),
            attributes=base.attributes.copy(acceleration=99,sprintSpeed=99,finishing=99,shotPower=99,longShots=99,positioning=99,shortPassing=99,longPassing=99,vision=99,crossing=99,dribbling=99,ballControl=99,agility=99,balance=99,reactions=99,stamina=99,strength=99,jumping=99,aggression=99,interceptions=99,defensiveAwareness=99,standingTackle=99,slidingTackle=99,heading=99))
    }
}

object MatchPlayerLoadout {
    fun activePlayer(context:Context):FootballPlayer? {
        val ids=CareerProgress(context).load().roster
        if(DelPieroStarEvent.PLAYER_ID in ids)return DelPieroStarEvent.player
        return ids.asSequence().mapNotNull { id->DK26MarketCatalog.find(id)?.toFootballPlayer() }.firstOrNull()
    }
    fun effect(context:Context,action:SkillAction):SkillEffect? {
        val player=activePlayer(context)?:return null
        var effect=PlayerSkills.getEffect(PlayerSkills.createProfile(player),action)
        val skill=PlayerDevelopment.Skill.entries.firstOrNull { it.action==action }
        if(skill!=null) {
            val mult=1f+PlayerDevelopment(context).ratingBonus(player.id,skill)/100f
            effect=effect.copy(powerMultiplier=(effect.powerMultiplier*mult).coerceAtMost(1.35f),accuracyMultiplier=(effect.accuracyMultiplier*mult).coerceAtMost(1.25f),speedMultiplier=(effect.speedMultiplier*mult).coerceAtMost(1.25f),controlMultiplier=(effect.controlMultiplier*mult).coerceAtMost(1.25f))
        }
        return effect
    }
    fun power(context:Context,action:SkillAction,base:Float):Float { val e=effect(context,action)?:return base; return (base*e.powerMultiplier).coerceIn(0.1f,1f) }
    fun movementMultiplier(context:Context):Float {
        val p=activePlayer(context)?:return 1f
        val speed=PlayerSkills.createProfile(p).speed
        val e=effect(context,SkillAction.SPEED_BURST)?.speedMultiplier?:1f
        return (0.78f+speed/400f+(e-1f)*0.45f).coerceIn(0.78f,1.25f)
    }
}

class StarEventProgress(context:Context) {
    private val career=CareerProgress(context)
    fun isClaimed()=career.hasPlayer(DelPieroStarEvent.PLAYER_ID)
    @Synchronized fun claim():Boolean=career.addPlayer(DelPieroStarEvent.PLAYER_ID)
}
