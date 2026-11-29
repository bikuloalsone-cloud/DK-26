package com.dk26.football

import kotlin.random.Random

enum class TeamSide { BLUE, RED }
data class MatchPlayer(val player:FootballPlayer,val team:TeamSide,var x:Float,var z:Float,val shirtColor:FloatArray,val model:Player3DModel)
data class MatchTeam(val name:String,val side:TeamSide,val players:List<MatchPlayer>)

/** Formation, saved user roster and randomized opponent strength are configured before GL starts. */
object MatchTeamSetup {
    private data class Slot(val number:Int,val position:PlayerPosition,val x:Float,val z:Float)
    private val slots=listOf(Slot(1,PlayerPosition.GOALKEEPER,0f,-47f),Slot(2,PlayerPosition.RIGHT_BACK,24f,-34f),Slot(3,PlayerPosition.CENTRE_BACK,8f,-35f),Slot(4,PlayerPosition.CENTRE_BACK,-8f,-35f),Slot(5,PlayerPosition.LEFT_BACK,-24f,-34f),Slot(6,PlayerPosition.DEFENSIVE_MIDFIELDER,0f,-22f),Slot(8,PlayerPosition.CENTRAL_MIDFIELDER,-12f,-12f),Slot(10,PlayerPosition.ATTACKING_MIDFIELDER,12f,-10f),Slot(7,PlayerPosition.RIGHT_WINGER,20f,12f),Slot(9,PlayerPosition.STRIKER,0f,20f),Slot(11,PlayerPosition.LEFT_WINGER,-20f,12f))
    private val blue=floatArrayOf(.035f,.16f,.85f,1f); private val red=floatArrayOf(.85f,.045f,.035f,1f)
    @Volatile private var userRoster:List<FootballPlayer> = emptyList()
    @Volatile private var difficulty=MatchSetup.Difficulty.NORMAL
    fun configure(owned:List<FootballPlayer>,level:MatchSetup.Difficulty) { userRoster=owned.take(11); difficulty=level }
    fun createMatch()=listOf(createTeam(TeamSide.BLUE),createTeam(TeamSide.RED))

    private fun createTeam(side:TeamSide):MatchTeam {
        val name=if(side==TeamSide.BLUE)"DK UNITED" else opponentName()
        val color=if(side==TeamSide.BLUE)blue else red
        val available=if(side==TeamSide.BLUE)userRoster.toMutableList() else mutableListOf()
        val players=slots.mapIndexed { index,slot ->
            val owned=if(side==TeamSide.BLUE) available.filter { it.position==slot.position||slot.position in it.alternativePositions }.maxByOrNull { it.overallRating }?.also { available.remove(it) } else null
            val player=owned?:createPlayer("${side.name.lowercase()}-${slot.number}-${if(side==TeamSide.RED)Random.nextInt(1_000_000) else 0}",slot.number,slot.position,name,index,side==TeamSide.RED)
            val direction=if(side==TeamSide.BLUE)1f else -1f
            MatchPlayer(player,side,slot.x,slot.z*direction,color.copyOf(),Player3DModel.create(player,color))
        }
        return MatchTeam(name,side,players)
    }
    private fun opponentName()=listOf("Iron Wolves","Royal City","Red Falcons","North Stars","Coastal FC","Black Vipers","Storm Eleven","Elite United").random()

    private fun createPlayer(id:String,number:Int,pos:PlayerPosition,team:String,index:Int,opponent:Boolean):FootballPlayer {
        val floor=when(difficulty){MatchSetup.Difficulty.EASY->64;MatchSetup.Difficulty.NORMAL->72;MatchSetup.Difficulty.HARD->82;MatchSetup.Difficulty.LEGEND->90}
        val rating=(floor+Random.nextInt(if(opponent) 0 else 8,if(opponent) 9 else 16)).coerceAtMost(98)
        fun s(v:Int)=v.coerceIn(1,99)
        val gk=pos==PlayerPosition.GOALKEEPER
        val def=pos in setOf(PlayerPosition.CENTRE_BACK,PlayerPosition.LEFT_BACK,PlayerPosition.RIGHT_BACK,PlayerPosition.DEFENSIVE_MIDFIELDER)
        val wide=pos==PlayerPosition.LEFT_WINGER||pos==PlayerPosition.RIGHT_WINGER
        val attrs=PlayerAttributes(s(if(wide)rating+2 else rating-6),s(if(wide)rating+2 else rating-5),s(if(pos==PlayerPosition.STRIKER)rating+1 else rating-8),s(rating),s(rating-3),s(rating),s(rating-2),s(rating-4),s(rating-1),s(rating-5),s(if(wide)rating+1 else rating-3),s(rating-1),s(rating-2),s(rating-2),s(rating),s(rating-3),s(if(def)rating else rating-8),s(rating-2),s(rating-4),s(if(def)rating+1 else rating-14),s(if(def)rating else rating-12),s(if(def)rating else rating-15),s(if(def)rating-2 else rating-17),s(if(pos==PlayerPosition.STRIKER||pos==PlayerPosition.CENTRE_BACK)rating else rating-8))
        val appearance=PlayerAppearance(index%6,if(gk||pos==PlayerPosition.CENTRE_BACK)187 else 180,76,index%4,1f,1f,1f,index%3,0,index%8,index%5,index%4,1)
        val styles=when {gk->setOf(PlayStyle.REFLEX_SAVES,PlayStyle.RUSH_OUT);def->setOf(PlayStyle.INTERCEPTOR,PlayStyle.POWER_TACKLE,PlayStyle.AERIAL_THREAT);wide->setOf(PlayStyle.SPEED_BURST,PlayStyle.TECHNICAL_DRIBBLING,PlayStyle.FINESSE_SHOT);pos==PlayerPosition.STRIKER->setOf(PlayStyle.POWER_SHOT,PlayStyle.AERIAL_THREAT);else->setOf(PlayStyle.THROUGH_PASS,PlayStyle.LONG_PASS,PlayStyle.QUICK_CONTROL)}
        return FootballPlayer(id,"Joueur",number.toString(),"DK26",2000,team,number,pos,emptyList(),if(number%2==0)PreferredFoot.RIGHT else PreferredFoot.LEFT,rating,(rating+5).coerceAtMost(99),3,if(wide)4 else 3,3,3,appearance,attrs,if(gk)GoalkeeperAttributes(rating,rating-2,rating-4,rating,rating-1,rating-8) else null,styles)
    }
}
