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
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Main menu for the offline DK-26 modes and local career save. */
class MainMenuActivity : Activity() {
    private lateinit var progress: CareerProgress
    private lateinit var stats: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        progress = CareerProgress(this)

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            setBackgroundColor(Color.rgb(8, 24, 19))
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(14), dp(24), dp(14))
        }
        scroll.addView(content)
        content.addView(label("DK 26", 38f, Color.WHITE))
        content.addView(label("FOOTBALL • HORS LIGNE", 13f, Color.rgb(144, 224, 172)))
        stats = label("", 14f, Color.WHITE)
        stats.setPadding(dp(12), dp(10), dp(12), dp(10))
        content.addView(stats)
        refreshStats()

        addMode(content, "MATCH RAPIDE", "Lancer une rencontre hors ligne", MatchSetup.Mode.QUICK_MATCH)
        addMode(content, "CARRIÈRE", "Saison locale, résultats et progression", MatchSetup.Mode.CAREER)
        addMode(content, "TOURNOI", "Compétition hors ligne à huit clubs", MatchSetup.Mode.TOURNAMENT)
        addMode(content, "ENTRAÎNEMENT", "Prendre le contrôle et travailler les gestes", MatchSetup.Mode.TRAINING)
        addButton(content, "MARCHÉ DES LÉGENDES", "Recruter et collectionner des joueurs historiques") {
            startActivity(Intent(this, TransferMarketActivity::class.java))
        }
        addButton(content, "NOUVELLE SAISON", "Réinitialiser le classement de saison") {
            progress.startNewSeason()
            refreshStats()
        }
        addButton(content, "RENOMMER MON CLUB", "Choisir le nom de ton club") { showRenameDialog() }
        setContentView(scroll)
    }

    private fun addMode(parent: LinearLayout, title: String, subtitle: String, mode: MatchSetup.Mode) {
        addButton(parent, title, subtitle) {
            val snapshot = progress.load()
            val opponent = when (mode) {
                MatchSetup.Mode.TRAINING -> "Entraînement"
                MatchSetup.Mode.CAREER -> OfflineCompetition.nextOpponent(snapshot.played, snapshot.clubName)
                MatchSetup.Mode.TOURNAMENT -> OfflineCompetition.nextOpponent(snapshot.played / 2, snapshot.clubName)
                MatchSetup.Mode.QUICK_MATCH -> "Blue Comets"
            }
            startActivity(Intent(this, GameActivity::class.java).putExtra(
                GameActivity.EXTRA_MATCH_SETUP, MatchSetup(mode, snapshot.clubName, opponent).toJson()
            ))
        }
    }

    private fun addButton(parent: LinearLayout, title: String, subtitle: String, action: () -> Unit) {
        val button = Button(this).apply {
            text = "$title\n$subtitle"
            textSize = 14f
            isAllCaps = false
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            background = GradientDrawable().apply {
                setColor(Color.rgb(19, 76, 49))
                cornerRadius = dp(12).toFloat()
                setStroke(dp(1), Color.rgb(80, 175, 112))
            }
            setOnClickListener { action() }
        }
        parent.addView(button, LinearLayout.LayoutParams(dp(420), dp(66)).apply {
            setMargins(dp(4), dp(4), dp(4), dp(4))
        })
    }

    private fun label(text: String, size: Float, color: Int) = TextView(this).apply {
        this.text = text
        textSize = size
        setTextColor(color)
        gravity = Gravity.CENTER
        typeface = Typeface.DEFAULT_BOLD
    }

    private fun refreshStats() {
        val s = progress.load()
        stats.text = "${s.clubName}  •  SAISON ${s.season}\n${s.played} MJ  •  ${s.wins} V / ${s.draws} N / ${s.losses} D  •  ${s.points} pts  •  ${s.coins} pièces"
    }

    private fun showRenameDialog() {
        val input = android.widget.EditText(this).apply {
            setText(progress.load().clubName)
            setSingleLine(true)
            setTextColor(Color.WHITE)
        }
        android.app.AlertDialog.Builder(this).setTitle("Nom du club").setView(input)
            .setNegativeButton("Annuler", null)
            .setPositiveButton("Enregistrer") { _, _ ->
                progress.renameClub(input.text.toString())
                refreshStats()
            }.show()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
