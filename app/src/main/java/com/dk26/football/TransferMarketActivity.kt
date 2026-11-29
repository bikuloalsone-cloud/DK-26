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

/** Offline transfer market with original DK-26 reveal effects (no FC Mobile assets). */
class TransferMarketActivity : Activity() {
    private lateinit var progress: CareerProgress
    private lateinit var wallet: TextView
    private lateinit var list: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_FULLSCREEN or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        progress = CareerProgress(this)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(7, 18, 30))
            setPadding(dp(18), dp(10), dp(18), dp(8))
        }
        root.addView(text("MARCHÉ DES LÉGENDES DK 26", 25f, Color.WHITE))
        wallet = text("", 15f, Color.rgb(255, 215, 90))
        root.addView(wallet)
        root.addView(text("Cartes originales • évaluations de jeu • effets des PlayStyles actifs", 12f, Color.LTGRAY))
        val scroll = ScrollView(this)
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(list)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        val back = Button(this).apply {
            text = "RETOUR AU MENU"
            setOnClickListener { finish() }
        }
        root.addView(back, LinearLayout.LayoutParams(-1, dp(48)))
        setContentView(root)
        refresh()
    }

    private fun refresh() {
        wallet.text = "PIÈCES : ${progress.load().coins}"
        list.removeAllViews()
        DK26MarketCatalog.offers.forEach { offer ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(12), dp(10), dp(12), dp(10))
                background = GradientDrawable(
                    GradientDrawable.Orientation.TL_BR,
                    intArrayOf(Color.rgb(17, 49, 75), Color.rgb(40, 28, 72), Color.rgb(104, 72, 26))
                ).apply { cornerRadius = dp(14).toFloat(); setStroke(dp(1), Color.rgb(232, 190, 96)) }
                cameraDistance = 8000f * resources.displayMetrics.density
            }
            val detail = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            detail.addView(text("${offer.overall}  •  ${offer.position.name.replace('_', ' ')}", 13f, Color.rgb(255, 220, 110)))
            detail.addView(text(offer.fullName, 21f, Color.WHITE))
            detail.addView(text("${offer.country} • Ère ${offer.era}", 12f, Color.LTGRAY))
            detail.addView(text("Styles : ${offer.styles.joinToString(" • ") { it.name.replace('_', ' ') }}", 11f, Color.rgb(200, 230, 255)))
            card.addView(detail, LinearLayout.LayoutParams(0, -2, 1f))
            val price = Button(this).apply {
                text = if (offer.id in progress.load().roster) "RECRUTÉ" else "${offer.price} pièces\nRECRUTER"
                isEnabled = offer.id !in progress.load().roster
                setOnClickListener {
                    if (progress.recruit(offer.id, offer.price)) {
                        // Register the generated player so the market PlayStyles can be used by game systems.
                        DK26MarketCatalog.find(offer.id)?.toFootballPlayer()?.let { player ->
                            runCatching { PlayerCatalog.add(player) }
                        }
                        Toast.makeText(this@TransferMarketActivity, "${offer.fullName} rejoint ton effectif", Toast.LENGTH_SHORT).show()
                        reveal(card)
                        refresh()
                    } else {
                        Toast.makeText(this@TransferMarketActivity, "Pièces insuffisantes ou joueur déjà recruté", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            card.addView(price)
            list.addView(card, LinearLayout.LayoutParams(-1, dp(116)).apply { setMargins(0, dp(5), 0, dp(5)) })
            card.setOnClickListener { reveal(card) }
        }
    }

    /** Distinct original card entrance: brief tilt, glow-color pulse, settle. */
    private fun reveal(view: View) {
        view.animate().cancel()
        view.rotationY = -12f
        view.alpha = 0.82f
        view.scaleX = 0.97f
        view.scaleY = 0.97f
        view.animate().rotationY(0f).alpha(1f).scaleX(1f).scaleY(1f)
            .setDuration(420L).start()
    }

    private fun text(value: String, size: Float, color: Int) = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        typeface = Typeface.DEFAULT_BOLD
        setPadding(dp(5), dp(3), dp(5), dp(3))
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
