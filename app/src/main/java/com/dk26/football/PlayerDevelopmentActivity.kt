package com.dk26.football

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

/** Coins-based upgrade menu: ten player skills, up to ten levels each. */
class PlayerDevelopmentActivity : Activity() {
    private lateinit var player: FootballPlayer
    private lateinit var wallet: TextView
    private lateinit var rows: LinearLayout
    private lateinit var development: PlayerDevelopment

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        development = PlayerDevelopment(this)
        player = MatchPlayerLoadout.activePlayer(this) ?: DelPieroStarEvent.player

        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(12), dp(20), dp(8)); setBackgroundColor(Color.rgb(9, 24, 28)) }
        root.addView(label("PROGRESSION JOUEUR", 25f, Color.WHITE))
        root.addView(label("${player.fullName} • GEN ${player.overallRating} • PlayStyles et aptitudes appliqués en match", 14f, Color.CYAN))
        wallet = label("", 15f, Color.YELLOW); root.addView(wallet)
        rows = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }; root.addView(rows, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(Button(this).apply { text = "RETOUR"; setOnClickListener { finish() } })
        setContentView(root)
        refresh()
    }

    private fun refresh() {
        wallet.text = "PIÈCES : ${CareerProgress(this).load().coins}"
        rows.removeAllViews()
        PlayerDevelopment.Skill.entries.forEach { skill ->
            val level = development.level(player.id, skill)
            val row = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; setPadding(dp(8), 0, dp(8), 0) }
            row.addView(label("${skill.label}   Niveau $level/10   (+${level * 2})", 13f, Color.WHITE), LinearLayout.LayoutParams(0, dp(42), 1f))
            row.addView(Button(this).apply {
                text = if (level >= 10) "MAX" else "AMÉLIORER • ${development.upgradeCost(player.id, skill)} pièces"
                isEnabled = level < 10
                setOnClickListener {
                    if (development.upgrade(player.id, skill)) refresh()
                    else Toast.makeText(this@PlayerDevelopmentActivity, "Pièces insuffisantes ou niveau maximal", Toast.LENGTH_SHORT).show()
                }
            })
            rows.addView(row)
        }
    }
    private fun label(value: String, size: Float, color: Int) = TextView(this).apply { text = value; textSize = size; setTextColor(color); gravity = Gravity.CENTER_VERTICAL }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
