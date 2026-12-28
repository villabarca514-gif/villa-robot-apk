package com.villarobot.auto

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * VILLA RO-BOT — Native Android AccessibilityService (v4 · IG PRO)
 * Mpamorona: MAHEFANIRINA Lazaniaina jean Patrick
 */
class VillaAccessibilityService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private var step = Step.IDLE
    private var retries = 0
    private var scrollTries = 0

    enum class Step {
        IDLE,
        OPEN_TASK_ON_PLATFORM,
        WAIT_INSTAGRAM_LOAD,
        CLICK_IG_ACTION,
        GO_RECENTS_BACK_TO_PLATFORM,
        CLICK_PLATFORM_VERIFY,
        CYCLE_PAUSE
    }

    enum class BotMode(val label: String) {
        BOTH("Abo + Like"),
        FOLLOW("Abo"),
        LIKE("Like")
    }

    enum class TaskKind { FOLLOW, LIKE, UNKNOWN }

    private var activeTaskKind: TaskKind = TaskKind.UNKNOWN

    companion object {
        @Volatile var isRunning: Boolean = false
        @Volatile var isPaused: Boolean = false
        @Volatile var mode: BotMode = BotMode.BOTH
        @Volatile var maxTasks: Int = 20
        @Volatile var maxMinutes: Int = 30
        @Volatile var cycleSize: Int = 10
        @Volatile var pauseMinutes: Int = 5
        @Volatile var completedTasks: Int = 0
        @Volatile var cycleCount: Int = 0
        @Volatile var startedAtMs: Long = 0L
        @Volatile var pauseUntilMs: Long = 0L
        @Volatile var stepLabel: String = "Vonona"
        @Volatile var statusText: String = "OFF"
        @Volatile var lastSeenPkg: String = "-"
        @Volatile var lastActionLog: String = "Tsy mbola nisy hetsika."

        const val TASKS_URL = "https://app.turboabonnes.com/tasks"
        const val APP_PACKAGE = "com.villarobot.auto"
        const val IG_PACKAGE = "com.instagram.android"
        val BROWSER_PACKAGES = listOf(
            "com.android.chrome",
            "com.kiwibrowser.browser",
            "com.lemurbrowser.exts",
            "com.sec.android.app.sbrowser",
            "org.mozilla.firefox"
        )

        var instance: VillaAccessibilityService? = null
        var onStateChanged: (() -> Unit)? = null

        fun isConnected(): Boolean = instance != null

        fun startAutomation(
            limit: Int,
            minutes: Int,
            selectedMode: BotMode = mode,
            cycle: Int = cycleSize,
            pauseMin: Int = pauseMinutes
        ): Boolean {
            val svc = instance
            if (svc == null) {
                isRunning = false
                statusText = "OFF"
                stepLabel = "Velomy aloha ny Accessibilité!"
                lastActionLog = "Tsy mandeha ny Accessibilité."
                onStateChanged?.invoke()
                return false
            }
            maxTasks = limit.coerceIn(1, 100)
            maxMinutes = minutes.coerceIn(30, 60)
            mode = selectedMode
            cycleSize = cycle.coerceIn(1, 50)
            pauseMinutes = pauseMin.coerceIn(1, 30)
            isPaused = false
            isRunning = true
            statusText = "LIVE"
            if (startedAtMs == 0L) startedAtMs = System.currentTimeMillis()
            svc.beginLoop()
            onStateChanged?.invoke()
            return true
        }

        fun togglePause() {
            if (!isRunning) return
            isPaused = !isPaused
            if (isPaused) {
                statusText = "PAUSE"
                stepLabel = "En pause (manuel)"
                lastActionLog = "Naato vetivety."
                instance?.handler?.removeCallbacksAndMessages(null)
            } else {
                statusText = "LIVE"
                stepLabel = "Manohy indray..."
                lastActionLog = "Manohy ny asa..."
                instance?.scheduleNextTick(700L)
            }
            onStateChanged?.invoke()
        }

        fun stopAutomation() {
            isRunning = false
            isPaused = false
            pauseUntilMs = 0L
            statusText = "OFF"
            stepLabel = "ARRÊTÉ"
            lastActionLog = "Najanon'ny mpampiasa."
            instance?.handler?.removeCallbacksAndMessages(null)
            instance?.step = Step.IDLE
            onStateChanged?.invoke()
        }

        fun resetAutomation() {
            stopAutomation()
            completedTasks = 0
            cycleCount = 0
            startedAtMs = 0L
            pauseUntilMs = 0L
            stepLabel = "Vonona"
            lastActionLog = "Naverina amin'ny 0."
            onStateChanged?.invoke()
        }

        fun formatDuration(ms: Long): String {
            val totalSec = (ms / 1000L).coerceAtLeast(0L)
            val m = totalSec / 60L
            val s = totalSec % 60L
            return "%02d:%02d".format(m, s)
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        lastActionLog = "Accessibilité mifandray tsara!"
        onStateChanged?.invoke()
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacksAndMessages(null)
        if (instance === this) instance = null
        onStateChanged?.invoke()
    }

    private fun norm(raw: CharSequence?): String {
        return raw?.toString()
            ?.replace('\u2019', '\'')
            ?.replace('\u2018', '\'')
            ?.trim()
            ?.lowercase()
            .orEmpty()
    }

    private fun beginLoop() {
        handler.removeCallbacksAndMessages(null)
        retries = 0
        scrollTries = 0
        pauseUntilMs = 0L
        step = Step.OPEN_TASK_ON_PLATFORM
        stepLabel = "Manokatra TurboAbonnes..."
        lastActionLog = "Manokatra navigateur -> app.turboabonnes.com"
        openTasksInBrowser()
        scheduleNextTick(3200L)
    }

    fun openTasksInBrowser() {
        for (pkg in BROWSER_PACKAGES) {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(TASKS_URL)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                setPackage(pkg)
            }
            try {
                startActivity(intent)
                return
            } catch (_: Exception) {
            }
        }
        val anyBrowser = Intent(Intent.ACTION_VIEW, Uri.parse(TASKS_URL)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            startActivity(anyBrowser)
        } catch (_: Exception) {
            stepLabel = "Tsy hita ny navigateur"
            lastActionLog = "Apetraho Chrome na Lemur Browser."
            onStateChanged?.invoke()
        }
    }

    private fun scheduleNextTick(delayMs: Long) {
        handler.removeCallbacksAndMessages(null)
        handler.postDelayed({
            if (!isRunning || isPaused) return@postDelayed
            val elapsedMin = (System.currentTimeMillis() - startedAtMs) / 60000L
            if (completedTasks >= maxTasks || elapsedMin >= maxMinutes) {
                isRunning = false
                step = Step.IDLE
                statusText = "OFF"
                stepLabel = "Vita daholo : $completedTasks/$maxTasks"
                lastActionLog = "Vita ny tanjona!"
                onStateChanged?.invoke()
                return@postDelayed
            }
            runCurrentStep()
        }, delayMs)
    }

    private fun runCurrentStep() {
        if (step == Step.CYCLE_PAUSE) {
            val remMs = pauseUntilMs - System.currentTimeMillis()
            if (remMs > 0L) {
                statusText = "PAUSE"
                val m = (remMs / 1000L) / 60L
                val s = (remMs / 1000L) % 60L
                stepLabel = "$cycleSize tâches · Pause ${m}m${"%02d".format(s)}s"
                onStateChanged?.invoke()
                scheduleNextTick(1000L)
                return
            } else {
                pauseUntilMs = 0L
                cycleCount = 0
                statusText = "LIVE"
                stepLabel = "Manohy cycle vaovao..."
                step = Step.OPEN_TASK_ON_PLATFORM
                openTasksInBrowser()
                onStateChanged?.invoke()
                scheduleNextTick(2500L)
                return
            }
        }

        val root = rootInActiveWindow ?: run {
            lastActionLog = "Miandry écran..."
            onStateChanged?.invoke()
            scheduleNextTick(1200L)
            return
        }

        val pkg = root.packageName?.toString().orEmpty()
        lastSeenPkg = pkg.ifEmpty { "-" }

        if (pkg == APP_PACKAGE) {
            retries += 1
            stepLabel = "Manokatra navigateur..."
            lastActionLog = "Mbola ao amin'ny VILLA RO-BOT — mamindra ho Chrome..."
            onStateChanged?.invoke()
            if (retries >= 2) {
                retries = 0
                openTasksInBrowser()
                scheduleNextTick(3200L)
            } else {
                scheduleNextTick(1500L)
            }
            return
        }

        when (step) {
            Step.OPEN_TASK_ON_PLATFORM -> {
                if (pkg == IG_PACKAGE) {
                    retries = 0
                    step = Step.CLICK_IG_ACTION
                    stepLabel = "2. Miditra Instagram..."
                    lastActionLog = "Efa ao anatin'ny Instagram."
                    onStateChanged?.invoke()
                    scheduleNextTick(1500L)
                    return
                }

                stepLabel = "1. Mitady tâche (${mode.label})..."
                onStateChanged?.invoke()

                val targetLabels = when (mode) {
                    BotMode.FOLLOW -> listOf(
                        "s'abonner", "suivre", "follow", "abonnement",
                        "exécuter", "executer", "faire", "ouvrir", "open", "commencer", "démarrer"
                    )
                    BotMode.LIKE -> listOf(
                        "j'aime", "like", "aimer",
                        "exécuter", "executer", "faire", "ouvrir", "open", "commencer", "démarrer"
                    )
                    BotMode.BOTH -> listOf(
                        "s'abonner", "suivre", "follow", "j'aime", "like", "aimer",
                        "exécuter", "executer", "faire", "execute", "open", "ouvrir", "commencer", "démarrer"
                    )
                }

                val clickedLabel = clickMatchingNode(
                    root,
                    includeWords = targetLabels,
                    excludeContains = listOf(
                        "vérifier", "verifier", "check", "verify", "cancel", "annuler",
                        "terminé", "termine", "facebook", "tiktok", "youtube", "telegram",
                        "twitter", "x.com", "skip", "passer", "ignorer", "déconnexion", "logout",
                        "abonné", "following", "paramètres", "settings"
                    ),
                    allowContains = true
                )

                if (clickedLabel != null) {
                    activeTaskKind = when {
                        clickedLabel.contains("aim") || clickedLabel.contains("like") -> TaskKind.LIKE
                        clickedLabel.contains("abonn") || clickedLabel.contains("suiv") || clickedLabel.contains("follow") -> TaskKind.FOLLOW
                        mode == BotMode.LIKE -> TaskKind.LIKE
                        mode == BotMode.FOLLOW -> TaskKind.FOLLOW
                        else -> TaskKind.UNKNOWN
                    }
                    retries = 0
                    scrollTries = 0
                    step = Step.WAIT_INSTAGRAM_LOAD
                    lastActionLog = "Voatsindry: $clickedLabel"
                    onStateChanged?.invoke()
                    scheduleNextTick(3000L)
                } else {
                    if (scrollTries < 3 && scrollForward(root)) {
                        scrollTries += 1
                        lastActionLog = "Midina mitady tâche ($scrollTries/3)..."
                        onStateChanged?.invoke()
                        scheduleNextTick(1500L)
                    } else {
                        retries += 1
                        lastActionLog = "Tsy hita ny bokotra tâche ($pkg) #$retries"
                        onStateChanged?.invoke()
                        if (retries >= 6) {
                            retries = 0
                            scrollTries = 0
                            openTasksInBrowser()
                        }
                        scheduleNextTick(2200L)
                    }
                }
            }

            Step.WAIT_INSTAGRAM_LOAD -> {
                if (pkg == IG_PACKAGE) {
                    retries = 0
                    step = Step.CLICK_IG_ACTION
                    stepLabel = "2. Miditra Instagram..."
                    lastActionLog = "Instagram nisokatra."
                    onStateChanged?.invoke()
                    scheduleNextTick(1500L)
                } else if (retries >= 4) {
                    retries = 0
                    step = Step.CLICK_IG_ACTION
                    lastActionLog = "Andramo kitihina ao amin'ny $pkg..."
                    onStateChanged?.invoke()
                    scheduleNextTick(1200L)
                } else {
                    retries += 1
                    lastActionLog = "Miandry Instagram ($retries/4)..."
                    onStateChanged?.invoke()
                    scheduleNextTick(1300L)
                }
            }

            Step.CLICK_IG_ACTION -> {
                val actionWords = when (activeTaskKind) {
                    TaskKind.LIKE -> listOf("j'aime", "like", "aimer", "me gusta")
                    TaskKind.FOLLOW -> listOf("s'abonner", "suivre", "follow", "seguir")
                    TaskKind.UNKNOWN -> when (mode) {
                        BotMode.LIKE -> listOf("j'aime", "like", "aimer", "me gusta")
                        BotMode.FOLLOW -> listOf("s'abonner", "suivre", "follow", "seguir")
                        BotMode.BOTH -> listOf("s'abonner", "suivre", "follow", "j'aime", "like", "aimer", "me gusta")
                    }
                }
                stepLabel = if (activeTaskKind == TaskKind.LIKE) "2. Like IG..." else "2. Abo IG..."
                onStateChanged?.invoke()

                val clicked = clickMatchingNode(
                    root,
                    includeWords = actionWords,
                    excludeContains = listOf(
                        "abonné", "following", "requested", "demandé", "unlike",
                        "je n'aime plus", "comment", "share", "partager",
                        "message", "contacter", "envoyer", "rechercher", "vérifier", "verifier"
                    ),
                    matchPrefix = true
                )
                if (clicked != null) {
                    retries = 0
                    lastActionLog = "IG voatsindry: $clicked"
                    step = Step.GO_RECENTS_BACK_TO_PLATFORM
                    onStateChanged?.invoke()
                    scheduleNextTick(1800L)
                } else if (retries >= 3) {
                    retries = 0
                    lastActionLog = "Tsy hita ny bokotra IG -> miverina TurboAbonnes."
                    step = Step.GO_RECENTS_BACK_TO_PLATFORM
                    onStateChanged?.invoke()
                    scheduleNextTick(1000L)
                } else {
                    retries += 1
                    lastActionLog = "Mitady bokotra IG ($retries/3)..."
                    onStateChanged?.invoke()
                    scheduleNextTick(1300L)
                }
            }

            Step.GO_RECENTS_BACK_TO_PLATFORM -> {
                stepLabel = "3. Miverina TurboAbonnes..."
                lastActionLog = "Manindry Recent Apps..."
                onStateChanged?.invoke()
                performGlobalAction(GLOBAL_ACTION_RECENTS)
                handler.postDelayed({
                    if (!isRunning || isPaused) return@postDelayed
                    val recentsRoot = rootInActiveWindow
                    val switched = recentsRoot != null && clickMatchingNode(
                        recentsRoot,
                        includeWords = listOf("turboabonnes", "chrome", "kiwi", "lemur", "internet"),
                        excludeContains = listOf("instagram", "clear all", "tout effacer", "villa ro-bot"),
                        allowContains = true
                    ) != null
                    if (!switched) {
                        openTasksInBrowser()
                    }
                    retries = 0
                    step = Step.CLICK_PLATFORM_VERIFY
                    scheduleNextTick(2400L)
                }, 950L)
            }

            Step.CLICK_PLATFORM_VERIFY -> {
                stepLabel = "4. Vérification TurboAbonnes..."
                onStateChanged?.invoke()
                val verified = clickMatchingNode(
                    root,
                    includeWords = listOf("vérifier", "verifier", "check", "verify", "valider", "confirmer", "hamarino"),
                    excludeContains = listOf("annuler", "cancel", "skip", "ignorer", "passer"),
                    allowContains = true
                )
                if (verified != null) {
                    completedTasks += 1
                    cycleCount += 1
                    retries = 0
                    lastActionLog = "Validé: $verified ($completedTasks/$maxTasks)"

                    if (cycleCount >= cycleSize && completedTasks < maxTasks) {
                        pauseUntilMs = System.currentTimeMillis() + (pauseMinutes * 60_000L)
                        step = Step.CYCLE_PAUSE
                        statusText = "PAUSE"
                        stepLabel = "$cycleSize tâches · Pause ${pauseMinutes}m..."
                        onStateChanged?.invoke()
                        scheduleNextTick(1000L)
                    } else {
                        stepLabel = "Validé : $completedTasks/$maxTasks ($cycleCount/$cycleSize cycle)"
                        step = Step.OPEN_TASK_ON_PLATFORM
                        onStateChanged?.invoke()
                        scheduleNextTick(2800L)
                    }
                } else if (retries >= 5) {
                    retries = 0
                    lastActionLog = "Tsy hita Vérifier -> mitady tâche vaovao."
                    step = Step.OPEN_TASK_ON_PLATFORM
                    onStateChanged?.invoke()
                    scheduleNextTick(2000L)
                } else {
                    retries += 1
                    lastActionLog = "Mitady Vérifier ($retries/5)..."
                    onStateChanged?.invoke()
                    scheduleNextTick(1500L)
                }
            }

            Step.CYCLE_PAUSE, Step.IDLE -> Unit
        }
    }

    private fun clickMatchingNode(
        root: AccessibilityNodeInfo,
        includeWords: List<String>,
        excludeContains: List<String>,
        allowContains: Boolean = false,
        matchPrefix: Boolean = false
    ): String? {
        val stack = ArrayDeque<AccessibilityNodeInfo>()
        stack.add(root)
        while (stack.isNotEmpty()) {
            val node = stack.removeLast()
            if (node.isVisibleToUser) {
                val candidates = listOf(
                    norm(node.text),
                    norm(node.contentDescription)
                ).filter { it.isNotEmpty() && it.length <= 80 }

                for (label in candidates) {
                    val excluded = excludeContains.any { label.contains(it) }
                    if (excluded) continue
                    val matched = includeWords.any { word ->
                        when {
                            allowContains -> label.contains(word)
                            matchPrefix -> label == wo
