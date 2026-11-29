package com.dk26.football

import android.app.Activity
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import kotlin.math.sin

/** Limited-time single-player event with an original animated fish-themed card presentation. */
class DelPieroEventActivity : Activity() {
    private lateinit var progress: StarEventProgress
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        progress = StarEventProgress(this)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.rgb(4, 17, 43))
            setPadding(dp(18), dp(10), dp(18), dp(10))
        }
        root.addView(text("ÉVÉNEMENT • ${DelPieroStarEvent.TITLE}", 27f, Color.WHITE))
        root.addView(text("Carte événement Alessandro Del Piero • 99 GEN • 10 PlayStyles actifs • 10 compétences à 99", 15f, Color.rgb(255, 222, 130)))
        root.addView(FishAnimationView(), LinearLayout.LayoutParams(-1, dp(135)))
        val card = text("99\nALESSANDRO\nDEL PIERO\n\nFINESSE • PUISSANCE • PASSE • CONTRÔLE • DRIBBLE\nVITESSE • AÉRIEN • INTERCEPTION • TACLE", 24f, Color.WHITE).apply {
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(16), dp(24), dp(16))
            background = android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(13, 69, 113), Color.rgb(58, 49, 130), Color.rgb(175, 123, 42))
            ).apply { cornerRadius = dp(20).toFloat(); setStroke(dp(2), Color.rgb(255, 221, 130)) }
            cameraDistance = 10000f * resources.displayMetrics.density
        }
        root.addView(card, LinearLayout.LayoutParams(dp(440), dp(215)).apply { setMargins(0, dp(8), 0, dp(8)) })
        card.animate().rotationYBy(360f).alpha(1f).setDuration(1200L).start()
        status = text("", 14f, Color.WHITE)
        root.addView(status)
        root.addView(Button(this).apply {
            text = if (progress.isClaimed()) "ÉVÉNEMENT RÉCLAMÉ" else "RÉCUPÉRER LA CARTE GRATUITEMENT"
            isEnabled = !progress.isClaimed()
            setOnClickListener {
                val claimed = progress.claim()
                status.text = if (claimed) "Del Piero est ajouté à ton effectif !" else "Carte déjà récupérée."
                Toast.makeText(this@DelPieroEventActivity, status.text, Toast.LENGTH_SHORT).show()
                (it as Button).isEnabled = false
                (it as Button).text = "ÉVÉNEMENT RÉCLAMÉ"
            }
        })
        root.addView(Button(this).apply { text = "RETOUR"; setOnClickListener { finish() } })
        setContentView(root)
    }

    private inner class FishAnimationView : View(this@DelPieroEventActivity) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val start = System.currentTimeMillis()
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val t = (System.currentTimeMillis() - start) / 1000f
            canvas.drawColor(Color.rgb(6, 28, 67))
            for (i in 0 until 8) {
                val x = ((i * width / 7f + t * (26 + i * 3)) % (width + 100f)) - 50f
                val y = height * (0.22f + (i % 4) * 0.19f) + sin(t * 2f + i) * 9f
                paint.color = intArrayOf(Color.CYAN, Color.YELLOW, Color.rgb(255, 160, 80), Color.WHITE)[i % 4]
                paint.style = Paint.Style.FILL
                canvas.drawOval(x - 15, y - 7, x + 15, y + 7, paint)
                val direction = if (i % 2 == 0) 1f else -1f
                val tail = PathFish.triangle(canvas, paint, x + direction * 13f, y, direction)
                canvas.drawPath(tail, paint)
            }
            paint.color = Color.argb(120, 180, 230, 255)
            for (i in 0 until 14) {
                val x = (i * 73f + t * 9f) % width.coerceAtLeast(1)
                val y = height - ((i * 31f + t * 24f) % height.coerceAtLeast(1))
                canvas.drawCircle(x, y, 2f + (i % 3), paint)
            }
            postInvalidateDelayed(33L)
        }
    }

    private object PathFish {
        fun triangle(canvas: Canvas, paint: Paint, x: Float, y: Float, direction: Float): android.graphics.Path =
            android.graphics.Path().apply {
                moveTo(x, y); lineTo(x + direction * 10f, y - 7f); lineTo(x + direction * 10f, y + 7f); close()
            }
    }

    private fun text(value: String, size: Float, color: Int) = TextView(this).apply {
        text = value; textSize = size; setTextColor(color); typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER
    }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
