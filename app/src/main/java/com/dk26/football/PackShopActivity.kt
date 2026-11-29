package com.dk26.football

import android.app.Activity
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
import android.widget.Toast
import java.time.LocalDate

/** Offline gem shop and randomized card packs with stated odds and duplicate conversion. */
class PackShopActivity : Activity() {
    private lateinit var economy: PackEconomy
    private lateinit var wallet: TextView
    private lateinit var cards: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        economy = PackEconomy(this)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(20), dp(12), dp(20), dp(10))
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(8, 18, 38), Color.rgb(27, 24, 58), Color.rgb(9, 54, 43)))
        }
        root.addView(label("BOUTIQUE DK 26", 30f, Color.WHITE))
        wallet = label("", 17f, Color.rgb(255, 220, 95))
        root.addView(wallet)
        root.addView(label("Packs hors ligne • aucune dépense réelle • doublon = 120 pièces", 12f, Color.LTGRAY))
        val scroll = ScrollView(this)
        cards = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(cards)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(Button(this).apply { text = "RETOUR"; setOnClickListener { finish() } })
        setContentView(root)
        refresh()
    }

    private fun refresh() {
        wallet.text = "GEMMES : ${economy.gems()}    •    COLLECTION : ${economy.collection().size} cartes"
        cards.removeAllViews()
        val daily = Button(this).apply {
            text = "RÉCOMPENSE QUOTIDIENNE  •  +50 GEMMES"
            setOnClickListener {
                val claimed = economy.claimDailyGems(LocalDate.now().toString())
                toast(if (claimed) "50 gemmes ajoutées" else "Récompense déjà récupérée aujourd'hui")
                refresh()
            }
        }
        cards.addView(daily, LinearLayout.LayoutParams(-1, dp(52)).apply { setMargins(0, dp(7), 0, dp(7)) })
        PackEconomy.Pack.entries.forEach { pack ->
            val panel = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(14), dp(10), dp(14), dp(10))
                background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                    intArrayOf(Color.rgb(24, 64, 82), Color.rgb(63, 39, 91), Color.rgb(115, 82, 27)))
                    .apply { cornerRadius = dp(14).toFloat(); setStroke(dp(1), Color.rgb(244, 205, 107)) }
            }
            panel.addView(label(pack.title, 21f, Color.WHITE))
            panel.addView(label("${pack.cards} carte(s) • ${pack.cost} gemmes • note minimale garantie ${if (pack.guaranteedRating == 0) "aucune" else pack.guaranteedRating}", 13f, Color.LTGRAY))
            panel.addView(label("Probabilités par carte : 98+ 1%, 95–97 3%, 90–94 8%, 85–89 18%, autres 70% (conditionnées au minimum du pack)", 11f, Color.rgb(220, 235, 255)))
            panel.addView(Button(this).apply {
                text = "OUVRIR • ${pack.cost} GEMMES"
                setOnClickListener {
                    val result = economy.buy(pack)
                    if (result == null) {
                        toast("Gemmes insuffisantes")
                    } else {
                        result.players.forEach { offer -> runCatching { PlayerCatalog.add(offer.toFootballPlayer()) } }
                        val reveal = result.players.joinToString("\n") { "${it.overall}  ${it.fullName} • ${it.position.name}" }
                        android.app.AlertDialog.Builder(this@PackShopActivity)
                            .setTitle("PACK OUVERT !")
                            .setMessage(reveal + if (result.duplicateCoins > 0) "\n+${result.duplicateCoins} pièces pour les doublons" else "")
                            .setPositiveButton("SUPER") { _, _ -> refresh() }
                            .show()
                    }
                }
            })
            cards.addView(panel, LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, dp(6), 0, dp(6)) })
        }
        cards.addView(label("Équipe difficile aléatoire : les adversaires de tournoi reçoivent désormais une composition renforcée en conception ; le réglage de l'IA et l'intégration des cartes sur le terrain sont une étape gameplay séparée.", 11f, Color.LTGRAY))
    }

    private fun toast(value: String) = Toast.makeText(this, value, Toast.LENGTH_SHORT).show()
    private fun label(value: String, size: Float, color: Int) = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        typeface = Typeface.DEFAULT_BOLD
        gravity = Gravity.CENTER
        setPadding(dp(5), dp(4), dp(5), dp(4))
    }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
