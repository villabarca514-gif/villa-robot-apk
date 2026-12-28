package com.villarobot.auto

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity

/**
 * VILLA RO-BOT — MainActivity (v4 · AUTO BOT + VILLA APP WebView)
 * Mpamorona: MAHEFANIRINA Lazaniaina jean Patrick
 */
class MainActivity : AppCompatActivity() {

    private val uiHandler = Handler(Looper.getMainLooper())
    private var selectedMode = VillaAccessibilityService.BotMode.BOTH
    private val villaAppUrl = "https://ais-pre-t7rqjbe5m3ye36v6zb7bfx-79705790193.europe-west2.run.app"

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val bg = Color.parseColor("#090A0C")
        val cardBg = Color.parseColor("#111317")
        val gold = Color.parseColor("#D4AF37")
        val goldLight = Color.parseColor("#E9C964")
        val cream = Color.parseColor("#F4F1EA")
        val muted = Color.parseColor("#A9A396")
        val red = Color.parseColor("#DC2626")
        val green = Color.parseColor("#22C55E")

        val outer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
            )
        }

        val tabBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(cardBg)
            setPadding(16, 20, 16, 12)
        }
        val tabAutoBtn = Button(this).apply {
            text = "AUTO BOT"
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = 8
            }
        }
        val tabAppBtn = Button(this).apply {
            text = "VILLA APP"
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = 8
            }
        }
        tabBar.addView(tabAutoBtn)
        tabBar.addView(tabAppBtn)
        outer.addView(tabBar)

        val scroll = ScrollView(this).apply {
            setBackgroundColor(bg)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
            )
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
            setPadding(40, 32, 40, 56)
        }
        scroll.addView(root)

        val webView = WebView(this).apply {
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
            )
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.useWideViewPort = true
            settings.loadWithOverviewMode = true
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            webViewClient = WebViewClient()
            webChromeClient = WebChromeClient()
            loadUrl(villaAppUrl)
        }

        outer.addView(scroll)
        outer.addView(webView)

        fun showTab(showAuto: Boolean) {
            scroll.visibility = if (showAuto) View.VISIBLE else View.GONE
            webView.visibility = if (showAuto) View.GONE else View.VISIBLE
            tabAutoBtn.setBackgroundColor(if (showAuto) gold else bg)
            tabAutoBtn.setTextColor(if (showAuto) bg else cream)
            tabAppBtn.setBackgroundColor(if (!showAuto) gold else bg)
            tabAppBtn.setTextColor(if (!showAuto) bg else cream)
        }
        tabAutoBtn.setOnClickListener { showTab(true) }
        tabAppBtn.setOnClickListener { showTab(false) }
        showTab(true)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (webView.visibility == View.VISIBLE && webView.canGoBack()) {
                    webView.goBack()
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })

        fun addSpacer(heightPx: Int) {
            root.addView(View(this).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, heightPx
                )
            })
        }

        fun makeLabel(textStr: String): TextView = TextView(this).apply {
            text = textStr
            textSize = 12f
            setTextColor(muted)
            setPadding(4, 16, 4, 4)
        }

        fun makeNumberInput(value: String, hintStr: String): EditText = EditText(this).apply {
            hint = hintStr
            setText(value)
            inputType = InputType.TYPE_CLASS_NUMBER
            setTextColor(cream)
            setHintTextColor(muted)
            setBackgroundColor(cardBg)
            setPadding(24, 18, 24, 18)
        }

        val title = TextView(this).apply {
            text = "VILLA RO-BOT · IG PRO"
            textSize = 22f
            setTextColor(goldLight)
        }
        val creator = TextView(this).apply {
            text = "Mpamorona: MAHEFANIRINA Lazaniaina jean Patrick"
            textSize = 12f
            setTextColor(muted)
        }
        val accessBadge = TextView(this).apply {
            text = "Accessibilité: OFF ❌"
            textSize = 13f
            setTextColor(red)
            setBackgroundColor(cardBg)
            setPadding(24, 16, 24, 16)
        }
        val statusView = TextView(this).apply {
            text = "OFF · Vonona"
            textSize = 15f
            setTextColor(cream)
            setBackgroundColor(cardBg)
            setPadding(24, 20, 24, 12)
        }
        val logView = TextView(this).apply {
            text = "Tsy mbola nisy hetsika."
            textSize = 12f
            setTextColor(muted)
            setBackgroundColor(cardBg)
            setPadding(24, 0, 24, 20)
        }
        val metricsView = TextView(this).apply {
            text = "TÂCHES: 0 | 0/10 cycle | DURÉE: 00:00"
            textSize = 14f
            setTextColor(goldLight)
            gravity = Gravity.CENTER
            setPadding(0, 18, 0, 14)
        }

        val modeRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        val modeBothBtn = Button(this).apply {
            text = "Abo + Like"
            textSize = 12f
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val modeFollowBtn = Button(this).apply {
            text = "Abo"
            textSize = 12f
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val modeLikeBtn = Button(this).apply {
            text = "Like"
            textSize = 12f
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        fun refreshModeButtons() {
            val map = listOf(
                modeBothBtn to VillaAccessibilityService.BotMode.BOTH,
                modeFollowBtn to VillaAccessibilityService.BotMode.FOLLOW,
                modeLikeBtn to VillaAccessibilityService.BotMode.LIKE
            )
            map.forEach { (btn, m) ->
                val active = selectedMode == m
                btn.setBackgroundColor(if (active) gold else cardBg)
                btn.setTextColor(if (active) bg else cream)
            }
        }
        modeBothBtn.setOnClickListener {
            selectedMode = VillaAccessibilityService.BotMode.BOTH
            VillaAccessibilityService.mode = selectedMode
            refreshModeButtons()
        }
        modeFollowBtn.setOnClickListener {
            selectedMode = VillaAccessibilityService.BotMode.FOLLOW
            VillaAccessibilityService.mode = selectedMode
            refreshModeButtons()
        }
        modeLikeBtn.setOnClickListener {
            selectedMode = VillaAccessibilityService.BotMode.LIKE
            VillaAccessibilityService.mode = selectedMode
            refreshModeButtons()
        }
        modeRow.addView(modeBothBtn)
        modeRow.addView(modeFollowBtn)
        modeRow.addView(modeLikeBtn)
        refreshModeButtons()

        val tasksInput = makeNumberInput("20", "Isan'ny tâche (1..100)")
        val minutesInput = makeNumberInput("30", "Ora max (30..60)")
        val cycleInput = makeNumberInput("10", "Cycle (ohatra 10)")
        val pauseInput = makeNumberInput("5", "Pause sécurité mn (ohatra 5)")

        val accessBtn = Button(this).apply {
            text = "1. Velomy Accessibilité"
            setBackgroundColor(cardBg)
            setTextColor(goldLight)
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }
        val openTurboBtn = Button(this).apply {
            text = "2. Sokafy TurboAbonnes (Chrome)"
            setBackgroundColor(cardBg)
            setTextColor(cream)
            setOnClickListener {
                try {
                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(VillaAccessibilityService.TASKS_URL)))
                } catch (_: Exception) {
                    Toast.makeText(this@MainActivity, "Tsy hita ny navigateur", Toast.LENGTH_SHORT).show()
                }
            }
        }
        val startBtn = Button(this).apply {
            text = "► START (DÉMARRAGE)"
            setBackgroundColor(gold)
            setTextColor(bg)
            setOnClickListener {
                val limit = tasksInput.text.toString().toIntOrNull() ?: 20
                val mins = minutesInput.text.toString().toIntOrNull() ?: 30
                val cycle = cycleInput.text.toString().toIntOrNull() ?: 10
                val pauseMin = pauseInput.text.toString().toIntOrNull() ?: 5
                val started = VillaAccessibilityService.startAutomation(limit, mins, selectedMode, cycle, pauseMin)
                if (!started) {
                    Toast.makeText(this@MainActivity, "Velomy aloha ny Accessibilité VILLA RO-BOT!", Toast.LENGTH_LONG).show()
                    startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                }
            }
        }
        val pauseBtn = Button(this).apply {
            text = "PAUSE / REPR."
            setBackgroundColor(cardBg)
            setTextColor(cream)
            setOnClickListener { VillaAccessibilityService.togglePause() }
        }
        val stopBtn = Button(this).apply {
            text = "■ STOP (ARRÊTÉ)"
            setBackgroundColor(red)
            setTextColor(Color.WHITE)
            setOnClickListener { VillaAccessibilityService.stopAutomation() }
        }
        val resetBtn = Button(this).apply {
            text = "RESET"
            setBackgroundColor(cardBg)
            setTextColor(muted)
            setOnClickListener { VillaAccessibilityService.resetAutomation() }
        }

        fun refreshHud() {
            val connected = VillaAccessibilityService.isConnected()
            accessBadge.text = if (connected) "Accessibilité: ON ✅" else "Accessibilité: OFF ❌ (tsindrio 1.)"
            accessBadge.setTextColor(if (connected) green else red)
            val elapsed = if (VillaAccessibilityService.startedAtMs > 0L) {
                System.currentTimeMillis() - VillaAccessibilityService.startedAtMs
            } else 0L
            statusView.text = "${VillaAccessibilityService.statusText} · ${VillaAccessibilityService.stepLabel}"
            logView.text = "[${VillaAccessibilityService.lastSeenPkg}] ${VillaAccessibilityService.lastActionLog}"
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

        root.addView(title)
        root.addView(creator)
        addSpacer(20)
        root.addView(accessBadge)
        addSpacer(12)
        root.addView(statusView)
        root.addView(logView)
        root.addView(metricsView)
        root.addView(makeLabel("MODE"))
        root.addView(modeRow)
        root.addView(makeLabel("Isan'ny tâche (1–100)"))
        root.addView(tasksInput)
        root.addView(makeLabel("Ora max (minitra, 30–60)"))
        root.addView(minutesInput)
        root.addView(makeLabel("Cycle alohan'ny pause sécurité"))
        root.addView(cycleInput)
        root.addView(makeLabel("Pause sécurité (minitra)"))
        root.addView(pauseInput)
        addSpacer(20)
        root.addView(accessBtn)
        addSpacer(8)
        root.addView(openTurboBtn)
        addSpacer(12)
        root.addView(startBtn)
        addSpacer(8)
        root.addView(pauseBtn)
        addSpacer(8)
        root.addView(stopBtn)
        addSpacer(8)
        root.addView(resetBtn)

        setContentView(outer)
    }

    override fun onDestroy() {
        super.onDestroy()
        uiHandler.removeCallbacksAndMessages(null)
        VillaAccessibilityService.onStateChanged = null
    }
}
