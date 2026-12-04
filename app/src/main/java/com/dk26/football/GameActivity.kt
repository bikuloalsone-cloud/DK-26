package com.dk26.football

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import java.util.Locale
import kotlin.math.max

/** Offline match screen. PlayStyle/action modifiers are applied before sending commands to the GL thread. */
class GameActivity : Activity(), GameCommandListener {
    companion object { const val EXTRA_MATCH_SETUP="com.dk26.football.MATCH_SETUP" }
    private lateinit var gameView:GLSurfaceView
    private lateinit var renderer:DK26Renderer
    private lateinit var statusText:TextView
    private lateinit var clockText:TextView
    private lateinit var setup:MatchSetup
    private val handler=android.os.Handler(android.os.Looper.getMainLooper())
    private var seconds=0L; private var lastTick=0L
    private val tick=object:Runnable { override fun run(){val now=android.os.SystemClock.elapsedRealtime();if(lastTick!=0L)seconds+=(now-lastTick)/1000L;lastTick=now;clockText.text=String.format(Locale.ROOT,"MATCH %02d:%02d",seconds/60,seconds%60);handler.postDelayed(this,1000)} }
    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState);requestedOrientation=android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE;window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);hideSystemUi()
        setup=MatchSetup.fromJson(intent.getStringExtra(EXTRA_MATCH_SETUP))?:MatchSetup(MatchSetup.Mode.QUICK_MATCH,"DK United","Blue Comets")
        val progress=CareerProgress(this)
        val owned=progress.load().roster.mapNotNull { id->if(id==DelPieroStarEvent.PLAYER_ID) DelPieroStarEvent.player else DK26MarketCatalog.find(id)?.toFootballPlayer() }
        MatchTeamSetup.configure(owned,setup.difficulty)
        val root=FrameLayout(this);renderer=DK26Renderer()
        gameView=GLSurfaceView(this).apply{setEGLContextClientVersion(2);setRenderer(renderer);renderMode=GLSurfaceView.RENDERMODE_CONTINUOUSLY;preserveEGLContextOnPause=true}
        root.addView(gameView,FrameLayout.LayoutParams(-1,-1))
        val top=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;gravity=Gravity.CENTER_HORIZONTAL}
        statusText=makeLabel("${setup.homeTeam}  0 — 0  ${setup.awayTeam} • ${setup.difficulty.name}",14f);top.addView(statusText)
        root.addView(top,FrameLayout.LayoutParams(-1,-2,Gravity.TOP).apply{topMargin=dp(6)})
        clockText=makeLabel("MATCH 00:00",12f);root.addView(clockText,FrameLayout.LayoutParams(-2,-2,Gravity.TOP or Gravity.START).apply{setMargins(dp(8),dp(6),0,0)})
        val stick=VirtualJoystickView(this).apply{onMove={x,y->val mult=MatchPlayerLoadout.movementMultiplier(this@GameActivity);gameView.queueEvent{renderer.setMovementInput((x*mult).coerceIn(-1f,1f),(y*mult).coerceIn(-1f,1f))}}}
        root.addView(stick,FrameLayout.LayoutParams(dp(156),dp(156),Gravity.BOTTOM or Gravity.START).apply{setMargins(dp(8),0,0,dp(8))})
        root.addView(GameControlsOverlay(this,this),FrameLayout.LayoutParams(-1,-1))
        setContentView(root)
    }
    private fun makeLabel(value:String,size:Float)=TextView(this).apply{text=value;textSize=size;setTextColor(Color.WHITE);typeface=Typeface.DEFAULT_BOLD;gravity=Gravity.CENTER;setPadding(dp(10),dp(6),dp(10),dp(6));background=GradientDrawable().apply{setColor(Color.argb(200,5,20,12));cornerRadius=dp(9).toFloat()}}
    private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()
    @Suppress("DEPRECATION") private fun hideSystemUi(){window.decorView.systemUiVisibility=View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_LAYOUT_STABLE}
    private fun modified(action:SkillAction,base:Float):Float=MatchPlayerLoadout.power(this,action,base)
    override fun onGameCommand(command:GameCommand){
        when(command){
            GameCommand.PASS_SHORT->kick("PASSE",SkillAction.QUICK_CONTROL){renderer.passBall(0f,modified(SkillAction.QUICK_CONTROL,.35f))}
            GameCommand.PASS_THROUGH->kick("PASSE EN PROFONDEUR",SkillAction.THROUGH_PASS){renderer.throughPassBall(0f,modified(SkillAction.THROUGH_PASS,.55f))}
            GameCommand.PASS_LONG->kick("PASSE LONGUE",SkillAction.LONG_PASS){renderer.longPassBall(0f,modified(SkillAction.LONG_PASS,.72f))}
            GameCommand.CROSS->kick("CENTRE",SkillAction.LONG_PASS){renderer.crossBall(.65f,modified(SkillAction.LONG_PASS,.68f))}
            GameCommand.SHOOT->kick("TIR",SkillAction.FINESSE_SHOT){renderer.shootBall(0f,modified(SkillAction.FINESSE_SHOT,.65f))}
            GameCommand.SHOOT_POWER->kick("TIR PUISSANT",SkillAction.POWER_SHOT){renderer.powerShotBall(0f,modified(SkillAction.POWER_SHOT,1f))}
            GameCommand.SHOOT_PLACED->kick("TIR PLACE",SkillAction.FINESSE_SHOT){renderer.placedShotBall(.25f,modified(SkillAction.FINESSE_SHOT,.62f))}
            GameCommand.SHOOT_CURVE->kick("TIR ENROULÉ",SkillAction.FINESSE_SHOT){renderer.placedShotBall(-.40f,modified(SkillAction.FINESSE_SHOT,.75f))}
            GameCommand.SHOOT_VOLLEY->kick("VOLÉE",SkillAction.AERIAL_DUEL){renderer.shootBall(0f,modified(SkillAction.AERIAL_DUEL,.85f))}
            GameCommand.TACKLE_STANDING->show("TACLE • style défensif du joueur actif pris en compte")
            GameCommand.TACKLE_SLIDE->show("GLISSADE • style défensif du joueur actif pris en compte")
            GameCommand.PRESSING_ON->show("PRESSING ACTIVÉ")
            GameCommand.PRESSING_OFF->show("PRESSING ARRÊTÉ")
        }
    }
    private fun kick(label:String,action:SkillAction,run:()->Unit){gameView.queueEvent{run()};show("$label • ${MatchPlayerLoadout.activePlayer(this)?.fullName?:"joueur DK26"} • ${action.name}")}
    private fun show(message:String){statusText.text="${setup.homeTeam}  0 — 0  ${setup.awayTeam} • $message"}
    override fun onResume(){super.onResume();if(::gameView.isInitialized)gameView.onResume();if(::clockText.isInitialized){lastTick=android.os.SystemClock.elapsedRealtime();handler.removeCallbacks(tick);handler.post(tick)}}
    override fun onPause(){handler.removeCallbacks(tick);lastTick=0L;if(::gameView.isInitialized)gameView.onPause();super.onPause()}
    override fun onDestroy(){handler.removeCallbacks(tick);super.onDestroy()}
}
