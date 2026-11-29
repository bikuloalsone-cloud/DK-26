package com.dk26.football

import android.app.Activity
import android.content.pm.ActivityInfo
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.opengl.GLSurfaceView
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import java.util.Locale

/** Match commands exposed by the offline touch controls. */
enum class GameCommand {
    PASS_SHORT,
    PASS_THROUGH,
    PASS_LONG,
    CROSS,
    SHOOT,
    SHOOT_POWER,
    SHOOT_PLACED,
    SHOOT_CURVE,
    SHOOT_VOLLEY,
    TACKLE_STANDING,
    TACKLE_SLIDE,
    PRESSING_ON,
    PRESSING_OFF
}

fun interface GameCommandListener {
    fun onGameCommand(command: GameCommand)
}

class GameControlsOverlay(
    activity: Activity,
    private val commandListener: GameCommandListener
) : FrameLayout(activity) {

    init {
        isClickable = false

        val leftPanel = createPanel(activity)
        val rightPanel = createPanel(activity)

        addButton(leftPanel, "PASSE", GameCommand.PASS_SHORT)
        addButton(leftPanel, "PROFONDEUR", GameCommand.PASS_THROUGH)
        addButton(leftPanel, "PASSE LONGUE", GameCommand.PASS_LONG)
        addButton(leftPanel, "CENTRE", GameCommand.CROSS)
        addButton(leftPanel, "TACLE", GameCommand.TACKLE_STANDING)
        addButton(leftPanel, "GLISSADE", GameCommand.TACKLE_SLIDE)

        addButton(rightPanel, "TIR", GameCommand.SHOOT)
        addButton(rightPanel, "TIR PUISSANT", GameCommand.SHOOT_POWER)
        addButton(rightPanel, "TIR PLACE", GameCommand.SHOOT_PLACED)
        addButton(rightPanel, "TIR ENROULÉ", GameCommand.SHOOT_CURVE)
        addButton(rightPanel, "VOLÉE", GameCommand.SHOOT_VOLLEY)
        addButton(rightPanel, "PRESSING", GameCommand.PRESSING_ON)
        addButton(rightPanel, "STOP PRESSING", GameCommand.PRESSING_OFF)

        val density = resources.displayMetrics.density
        val leftParams = LayoutParams(
            LayoutParams.WRAP_CONTENT,
            LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM or Gravity.START
        ).apply {
            setMargins((150 * density).toInt(), 0, 0, (12 * density).toInt())
        }
        val rightParams = LayoutParams(
            LayoutParams.WRAP_CONTENT,
            LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM or Gravity.END
        ).apply {
            setMargins(0, 0, (12 * density).toInt(), (12 * density).toInt())
        }

        addView(leftPanel, leftParams)
        addView(rightPanel, rightParams)
    }

    private fun createPanel(activity: Activity): LinearLayout =
        LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(5, 5, 5, 5)
            background = GradientDrawable().apply {
                setColor(Color.argb(115, 5, 12, 8))
                cornerRadius = 14f
            }
        }

    private fun addButton(
        panel: LinearLayout,
        label: String,
        command: GameCommand
    ) {
        val density = resources.displayMetrics.density
        val button = Button(context).apply {
            text = label
            textSize = 8f
            minHeight = 0
            minimumHeight = 0
            isAllCaps = false
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(5, 0, 5, 0)
            background = GradientDrawable().apply {
                setColor(Color.argb(205, 20, 65, 42))
                cornerRadius = 10f
                setStroke(1, Color.argb(190, 210, 230, 210))
            }
            setOnClickListener { commandListener.onGameCommand(command) }
        }
        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            (34 * density).toInt()
        ).apply {
            setMargins((2 * density).toInt(), (2 * density).toInt(), (2 * density).toInt(), (2 * density).toInt())
        }
        panel.addView(button, params)
    }
}

/** Android match screen: OpenGL pitch, virtual movement stick, action buttons and clock. */
class GameActivity : Activity(), GameCommandListener {

    private lateinit var gameView: GLSurfaceView
    private lateinit var renderer: DK26Renderer
    private lateinit var statusText: TextView
    private lateinit var clockText: TextView
    private val clockHandler = Handler(Looper.getMainLooper())
    private var elapsedMatchSeconds = 0L
    private var lastClockTick = 0L

    private val clockTick = object : Runnable {
        override fun run() {
            val now = SystemClock.elapsedRealtime()
            if (lastClockTick != 0L) {
                elapsedMatchSeconds += ((now - lastClockTick) / 1000L).coerceAtLeast(0L)
            }
            lastClockTick = now
            clockText.text = String.format(
                Locale.ROOT,
                "MATCH  %02d:%02d",
                elapsedMatchSeconds / 60,
                elapsedMatchSeconds % 60
            )
            clockHandler.postDelayed(this, 1000L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        hideSystemUi()

        val root = FrameLayout(this)
        renderer = DK26Renderer()
        gameView = GLSurfaceView(this).apply {
            setEGLContextClientVersion(2)
            setRenderer(renderer)
            renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
            preserveEGLContextOnPause = true
        }
        root.addView(gameView, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        ))

        statusText = makeHudLabel("DK 26  |  MATCH HORS LIGNE", 14f)
        val statusParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.TOP or Gravity.CENTER_HORIZONTAL
        ).apply { topMargin = dp(8) }
        root.addView(statusText, statusParams)

        clockText = makeHudLabel("MATCH  00:00", 12f)
        val clockParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.TOP or Gravity.START
        ).apply { setMargins(dp(10), dp(8), 0, 0) }
        root.addView(clockText, clockParams)

        // The movement control is now available in the actual launcher match screen.
        val joystickSize = dp(156)
        val joystick = VirtualJoystickView(this).apply {
            onMove = { horizontal, vertical ->
                if (::gameView.isInitialized) {
                    gameView.queueEvent {
                        renderer.setMovementInput(horizontal, vertical)
                    }
                }
            }
        }
        root.addView(joystick, FrameLayout.LayoutParams(
            joystickSize,
            joystickSize,
            Gravity.BOTTOM or Gravity.START
        ).apply { setMargins(dp(8), 0, 0, dp(8)) })

        root.addView(GameControlsOverlay(this, this), FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        ))
        setContentView(root)
    }

    private fun makeHudLabel(textValue: String, size: Float): TextView = TextView(this).apply {
        text = textValue
        textSize = size
        setTextColor(Color.WHITE)
        typeface = Typeface.DEFAULT_BOLD
        setPadding(dp(12), dp(7), dp(12), dp(7))
        background = GradientDrawable().apply {
            setColor(Color.argb(185, 5, 20, 12))
            cornerRadius = dp(10).toFloat()
            setStroke(dp(1), Color.argb(130, 210, 230, 210))
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    @Suppress("DEPRECATION")
    private fun hideSystemUi() {
        window.decorView.systemUiVisibility =
            View.SYSTEM_UI_FLAG_FULLSCREEN or
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
    }

    override fun onGameCommand(command: GameCommand) {
        when (command) {
            GameCommand.PASS_SHORT -> executeBallCommand("PASSE") { renderer.passBall(0f, 0.35f) }
            GameCommand.PASS_THROUGH -> executeBallCommand("PASSE EN PROFONDEUR") { renderer.throughPassBall(0f, 0.55f) }
            GameCommand.PASS_LONG -> executeBallCommand("PASSE LONGUE") { renderer.longPassBall(0f, 0.72f) }
            GameCommand.CROSS -> executeBallCommand("CENTRE") { renderer.crossBall(0.65f, 0.68f) }
            GameCommand.SHOOT -> executeBallCommand("TIR") { renderer.shootBall(0f, 0.65f) }
            GameCommand.SHOOT_POWER -> executeBallCommand("TIR PUISSANT") { renderer.powerShotBall(0f, 1f) }
            GameCommand.SHOOT_PLACED -> executeBallCommand("TIR PLACE") { renderer.placedShotBall(0.25f, 0.62f) }
            GameCommand.SHOOT_CURVE -> executeBallCommand("TIR ENROULÉ") { renderer.placedShotBall(-0.40f, 0.75f) }
            GameCommand.SHOOT_VOLLEY -> executeBallCommand("VOLÉE") { renderer.shootBall(0f, 0.85f) }
            GameCommand.TACKLE_STANDING -> showPending("TACLE : IA DÉFENSIVE À IMPLÉMENTER")
            GameCommand.TACKLE_SLIDE -> showPending("GLISSADE : ANIMATION À IMPLÉMENTER")
            GameCommand.PRESSING_ON -> showPending("PRESSING : IA À IMPLÉMENTER")
            GameCommand.PRESSING_OFF -> showPending("PRESSING ARRÊTÉ")
        }
    }

    private fun executeBallCommand(label: String, action: () -> Unit) {
        gameView.queueEvent(action)
        showPending(label)
    }

    private fun showPending(label: String) {
        statusText.text = "DK 26  |  $label"
    }

    override fun onPause() {
        clockHandler.removeCallbacks(clockTick)
        lastClockTick = 0L
        if (::gameView.isInitialized) gameView.onPause()
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        if (::gameView.isInitialized) gameView.onResume()
        if (::clockText.isInitialized) {
            lastClockTick = SystemClock.elapsedRealtime()
            clockHandler.removeCallbacks(clockTick)
            clockHandler.post(clockTick)
        }
    }

    override fun onDestroy() {
        clockHandler.removeCallbacks(clockTick)
        super.onDestroy()
    }
}
