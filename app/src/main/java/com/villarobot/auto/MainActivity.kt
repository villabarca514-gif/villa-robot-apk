package com.villarobot.auto

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

/**
 * VILLA RO-BOT — MainActivity (IG PRO · Cycle 10 + Pause 5m)
 * Mpamorona: MAHEFANIRINA Lazaniaina jean Patrick
 */
class MainActivity : AppCompatActivity() {

    private val uiHandler = Handler(Looper.getMainLooper())
    private var selectedMode = VillaAccessibilityService.BotMode.BOTH

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val bg = Color.parseColor("#090A0C")
        val cardBg = Color.parseColor("#111317")
        val gold = Color.parseColor("#D4AF37")
        val goldLight = Color.parseColor("#E9C964")
        val cream = Color.parseColor("#F4F1EA")
        val muted = Color.parseColor("#A9A396")
        val red = Color.parseColor("#DC2626")

        val scroll = ScrollView(this).apply {
            setBackgroundColor(bg)
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
            setPadding(48, 72, 48, 64)
        }
        scroll.addView(root)

        val title = TextView(this).apply {
            text = "VILLA RO-BOT · IG PRO"
            textSize = 24f
            setTextColor(goldLight)
        }
        val creator = TextView(this).apply {
            text = "Mpamorona: MAHEFANIRINA Lazaniaina jean Patrick"
            setTextColor(muted)
        }
        val statusView = TextView(this).apply {
            text = "OFF · En pause (manuel)"
            textSize = 15f
            setTextColor(cream)
            setBackgroundColor(cardBg)
            setPadding(24, 24, 24, 24)
        }
        val metricsView = TextView(this).apply {
            text = "TÂCHES: 0 | 0/10 cycle | DURÉE: 00:00"
            setTextColor(goldLight)
            setPadding(0, 18, 0, 24)
        }

        val modeRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        val modeBtn = Button(this).apply {
            text = "Mode: ${selectedMode.label}"
            setOnClickListener {
                selectedMode = when (selectedMode) {
                    VillaAccessibilityService.BotMode.BOTH -> VillaAccessibilityService.BotMode.FOLLOW
                    VillaAccessibilityService.BotMode.FOLLOW -> VillaAccessibilityService.BotMode.LIKE
                    VillaAccessibilityService.BotMode.LIKE -> VillaAccessibilityService.BotMode.BOTH
                }
                VillaAccessibilityService.mode = selectedMode
                text = "Mode: ${selectedMode.label}"
            }
        }
        modeRow.addView(modeBtn)

        val tasksInput = EditText(this).apply {
            hint = "Isan'ny tâche (1..100)"
            setText("20")
        }
        val minutesInput = EditText(this).apply {
            hint = "Ora (30..60 mn)"
            setText("30")
        }
        val cycleInput = EditText(this).apply {
            hint = "Cycle alohan'ny pause (ohatra 10)"
            setText("10")
        }
        val pauseInput = EditText(this).apply {
            hint = "Faharetan'ny pause sécurité (mn, ohatra 5)"
            setText("5")
        }

        val accessBtn = Button(this).apply {
            text = "1. Velomy Accessibilité"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }
        val startBtn = Button(this).apply {
            text = "► START (DÉMARRAGE)"
            setOnClickListener {
                val limit = tasksInput.text.toString().toIntOrNull() ?: 20
                val mins = minutesInput.text.toString().toIntOrNull() ?: 30
                val cycle = cycleInput.text.toString().toIntOrNull() ?: 10
                val pauseMin = pauseInput.text.toString().toIntOrNull() ?: 5
                VillaAccessibilityService.startAutomation(limit, mins, selectedMode, cycle, pauseMin)
            }
        }
        val pauseBtn = Button(this).apply {
            text = "PAUSE / REPR."
            setOnClickListener { VillaAccessibilityService.togglePause() }
        }
        val stopBtn = Button(this).apply {
            text = "■ STOP (ARRÊTÉ)"
            setOnClickListener { VillaAccessibilityService.stopAutomation() }
        }
        val resetBtn = Button(this).apply {
            text = "RESET"
            setOnClickListener { VillaAccessibilityService.resetAutomation() }
        }

        fun refreshHud() {
            val elapsed = if (VillaAccessibilityService.startedAtMs > 0L) {
                System.currentTimeMillis() - VillaAccessibilityService.startedAtMs
            } else 0L
            statusView.text = "${VillaAccessibilityService.statusText} · ${VillaAccessibilityService.stepLabel}"
            metricsView.text = "TÂCHES: ${VillaAccessibilityService.completedTasks} | " +
                "${VillaAccessibilityService.cycleCount}/${VillaAccessibilityService.cycleSize} cycle | " +
                "DURÉE: ${VillaAccessibilityService.formatDuration(elapsed)}"
        }

        VillaAccessibilityService.onStateChanged = {
            runOnUiThread { refreshHud() }
        }
        val ticker = object : Runnable {
            override fun run() {
                refreshHud()
                uiHandler.postDelayed(this, 1000L)
            }
        }
        uiHandler.post(ticker)

        listOf(
            title, creator, statusView, metricsView, modeRow,
            tasksInput, minutesInput, cycleInput, pauseInput,
            accessBtn, startBtn, pauseBtn, stopBtn, resetBtn
        ).forEach { view ->
            if (view is EditText) {
                view.setTextColor(cream)
                view.setHintTextColor(muted)
            }
            if (view is Button) {
                when (view) {
                    startBtn -> { view.setBackgroundColor(gold); view.setTextColor(bg) }
                    stopBtn -> { view.setBackgroundColor(red); view.setTextColor(Color.WHITE) }
                    else -> { view.setBackgroundColor(cardBg); view.setTextColor(cream) }
                }
            }
            root.addView(view)
        }
        setContentView(scroll)
    }

    override fun onDestroy() {
        super.onDestroy()
        uiHandler.removeCallbacksAndMessages(null)
        VillaAccessibilityService.onStateChanged = null
    }
}
