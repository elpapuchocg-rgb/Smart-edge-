package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.media.AudioManager
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.KeyEvent
import android.view.WindowManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.core.app.NotificationCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.MainActivity
import com.example.R
import com.example.data.CalculatorState
import com.example.data.EdgeSide
import com.example.data.FloatingWindowType
import com.example.data.InstalledAppInfo
import com.example.data.PanelToolType
import com.example.data.SmartEdgeConfig
import com.example.data.SmartEdgeRepository
import com.example.data.TimerState
import com.example.system.DeviceControlManager
import com.example.ui.panel.EdgeSwipeHandle
import com.example.ui.panel.FloatingMiniWindowHost
import com.example.ui.panel.SmartPanelOverlay
import com.example.ui.theme.SmartEdgeTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

class SmartEdgeOverlayService : Service(), LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var windowManager: WindowManager
    private lateinit var repository: SmartEdgeRepository
    private lateinit var deviceControl: DeviceControlManager

    private var handleView: ComposeView? = null
    private var panelView: ComposeView? = null
    private var panelParams: WindowManager.LayoutParams? = null
    private var handleParams: WindowManager.LayoutParams? = null

    private val configState = MutableStateFlow(SmartEdgeConfig())
    private val installedAppsState = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    private val isExpandedState = MutableStateFlow(false)
    private val activeMiniWindowState = MutableStateFlow<FloatingWindowType?>(null)
    private val quickNoteState = MutableStateFlow("")
    private val calcState = MutableStateFlow(CalculatorState())
    private val timerState = MutableStateFlow(TimerState())
    private val clipboardState = MutableStateFlow<List<com.example.data.ClipboardSnippet>>(emptyList())
    private val telemetryState by lazy { MutableStateFlow(deviceControl.readTelemetry()) }

    private var countdownJob: Job? = null
    private var stopwatchJob: Job? = null
    private var isStopping by mutableStateOf(false)

    companion object {
        private const val CHANNEL_ID = "smartedge_overlay_channel"
        private const val NOTIFICATION_ID = 4201
        const val ACTION_STOP = "com.example.action.STOP_SMART_EDGE_OVERLAY"
    }

    override fun onCreate() {
        super.onCreate()
        savedStateController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)

        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        repository = SmartEdgeRepository(this)
        deviceControl = DeviceControlManager(this)

        startForegroundNotification()

        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }

        observeState()
        attachEdgeHandleWindow()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            isStopping = true
            serviceScope.launch {
                repository.updateConfig { it.copy(globalOverlayEnabled = false) }
                stopSelf()
            }
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    private fun observeState() {
        serviceScope.launch {
            repository.configFlow.collect { cfg ->
                configState.value = cfg
                updateHandleLayoutParams(cfg)
            }
        }
        serviceScope.launch {
            repository.quickNoteFlow.collect { quickNoteState.value = it }
        }
        serviceScope.launch {
            repository.clipboardHistoryFlow.collect { clipboardState.value = it }
        }
        serviceScope.launch {
            installedAppsState.value = repository.loadInstalledApps(emptyMap())
        }
        serviceScope.launch {
            while (true) {
                telemetryState.value = deviceControl.readTelemetry()
                delay(5000L)
            }
        }
    }

    private fun overlayWindowType(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }
    }

    private fun attachEdgeHandleWindow() {
        val density = resources.displayMetrics.density
        val cfg = configState.value
        val winHeightPx = ((cfg.handleHeightDp.coerceAtLeast(48f) + 24f) * density).toInt()
        val params = WindowManager.LayoutParams(
            (38 * density).toInt(),
            winHeightPx,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = (if (cfg.edgeSide == EdgeSide.LEFT) Gravity.START else Gravity.END) or Gravity.TOP
            y = ((resources.displayMetrics.heightPixels - winHeightPx) * cfg.verticalPositionFraction).toInt()
        }
        handleParams = params

        val composeView = ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@SmartEdgeOverlayService)
            setViewTreeViewModelStoreOwner(this@SmartEdgeOverlayService)
            setViewTreeSavedStateRegistryOwner(this@SmartEdgeOverlayService)
            setContent {
                val currentCfg by configState.collectAsState()
                val expanded by isExpandedState.collectAsState()
                val miniWin by activeMiniWindowState.collectAsState()
                SmartEdgeTheme {
                    EdgeSwipeHandle(
                        config = currentCfg,
                        isPanelExpanded = expanded || miniWin != null,
                        onOpenPanel = { openOverlayPanel() },
                        useDirectOverlayPosition = true
                    )
                }
            }
        }
        handleView = composeView
        runCatching { windowManager.addView(composeView, params) }
    }

    private fun updateHandleLayoutParams(cfg: SmartEdgeConfig) {
        val view = handleView ?: return
        val params = handleParams ?: return
        val density = resources.displayMetrics.density
        val winHeightPx = ((cfg.handleHeightDp.coerceAtLeast(48f) + 24f) * density).toInt()
        params.height = winHeightPx
        params.gravity = (if (cfg.edgeSide == EdgeSide.LEFT) Gravity.START else Gravity.END) or Gravity.TOP
        params.y = ((resources.displayMetrics.heightPixels - winHeightPx) * cfg.verticalPositionFraction).toInt()
        runCatching { windowManager.updateViewLayout(view, params) }
    }

    private fun openOverlayPanel() {
        if (configState.value.hapticFeedback) deviceControl.vibrateTick(15L)
        telemetryState.value = deviceControl.readTelemetry()
        deviceControl.readCurrentClipboardText()?.let { txt ->
            serviceScope.launch { repository.addClipboardSnippet(txt) }
        }
        isExpandedState.value = true
        ensurePanelWindowAttached()
    }

    private fun closeOverlayPanelIfIdle() {
        isExpandedState.value = false
        if (activeMiniWindowState.value == null) {
            detachPanelWindow()
        } else {
            updatePanelFocusable(activeMiniWindowState.value == FloatingWindowType.QUICK_NOTE)
        }
    }

    private fun ensurePanelWindowAttached() {
        if (panelView != null) {
            updatePanelFocusable(isExpandedState.value || activeMiniWindowState.value == FloatingWindowType.QUICK_NOTE)
            return
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )
        panelParams = params

        val composeView = ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@SmartEdgeOverlayService)
            setViewTreeViewModelStoreOwner(this@SmartEdgeOverlayService)
            setViewTreeSavedStateRegistryOwner(this@SmartEdgeOverlayService)
            setContent {
                val cfg by configState.collectAsState()
                val expanded by isExpandedState.collectAsState()
                val miniWin by activeMiniWindowState.collectAsState()
                val apps by installedAppsState.collectAsState()
                val telemetry by telemetryState.collectAsState()
                val flashOn by deviceControl.isFlashlightOn.collectAsState()
                val note by quickNoteState.collectAsState()
                val calc by calcState.collectAsState()
                val timer by timerState.collectAsState()
                val clips by clipboardState.collectAsState()

                val appMap = apps.associateBy { it.packageName }
                val pinned = cfg.pinnedPackageNames.mapNotNull { appMap[it] }

                SmartEdgeTheme {
                    Box(modifier = Modifier.fillMaxSize()) {
                        SmartPanelOverlay(
                            isExpanded = expanded,
                            config = cfg,
                            telemetry = telemetry,
                            pinnedApps = pinned,
                            suggestedApps = emptyList(),
                            isFlashlightOn = flashOn,
                            isDndActive = deviceControl.isDndEnabled(),
                            onDismiss = { closeOverlayPanelIfIdle() },
                            onToolClick = { tool -> handleOverlayTool(tool) },
                            onAppClick = { app ->
                                deviceControl.launchApp(app.packageName, cfg.multiWindowLaunch)
                                if (cfg.autoCollapseOnLaunch) closeOverlayPanelIfIdle()
                            },
                            onBoostClick = {
                                serviceScope.launch {
                                    val (_, updated) = deviceControl.performMemoryTrim()
                                    telemetryState.value = updated
                                }
                            },
                            onMediaPrev = { deviceControl.dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS) },
                            onMediaPlayPause = { deviceControl.dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) },
                            onMediaNext = { deviceControl.dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT) },
                            onOpenCustomize = {
                                val intent = Intent(this@SmartEdgeOverlayService, MainActivity::class.java).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                startActivity(intent)
                                closeOverlayPanelIfIdle()
                            }
                        )

                        FloatingMiniWindowHost(
                            activeWindow = miniWin,
                            config = cfg,
                            calculatorState = calc,
                            quickNoteText = note,
                            timerState = timer,
                            telemetry = telemetry,
                            clipboardHistory = clips,
                            mediaVolume = deviceControl.getVolumeFraction(AudioManager.STREAM_MUSIC),
                            ringVolume = deviceControl.getVolumeFraction(AudioManager.STREAM_RING),
                            alarmVolume = deviceControl.getVolumeFraction(AudioManager.STREAM_ALARM),
                            ringerMode = deviceControl.getRingerMode(),
                            brightnessFraction = deviceControl.getSystemBrightnessFraction(),
                            isDndActive = deviceControl.isDndEnabled(),
                            capturedBitmap = null,
                            canWriteSystemSettings = deviceControl.canWriteSystemSettings(),
                            onClose = {
                                activeMiniWindowState.value = null
                                if (!isExpandedState.value) detachPanelWindow()
                            },
                            onCalcKey = { key -> handleCalcKey(key) },
                            onCopyText = { text -> deviceControl.copyToClipboard("SmartEdge", text) },
                            onNoteChange = { text ->
                                quickNoteState.value = text
                                serviceScope.launch { repository.saveQuickNote(text) }
                            },
                            onStopwatchModeChange = { sw -> timerState.value = timerState.value.copy(isStopwatchMode = sw) },
                            onSelectCountdownPreset = { sec ->
                                countdownJob?.cancel()
                                timerState.value = timerState.value.copy(
                                    isStopwatchMode = false,
                                    countdownTotalSeconds = sec,
                                    countdownRemainingSeconds = sec,
                                    isCountdownRunning = false
                                )
                            },
                            onToggleCountdown = { toggleCountdown() },
                            onToggleStopwatch = { toggleStopwatch() },
                            onLapStopwatch = {
                                val cur = timerState.value
                                if (cur.stopwatchMillis > 0) {
                                    timerState.value = cur.copy(laps = listOf(cur.stopwatchMillis) + cur.laps)
                                }
                            },
                            onResetStopwatch = {
                                stopwatchJob?.cancel()
                                timerState.value = timerState.value.copy(stopwatchMillis = 0L, isStopwatchRunning = false, laps = emptyList())
                            },
                            onMediaVolumeChange = { deviceControl.setVolumeFraction(AudioManager.STREAM_MUSIC, it) },
                            onRingVolumeChange = { deviceControl.setVolumeFraction(AudioManager.STREAM_RING, it) },
                            onAlarmVolumeChange = { deviceControl.setVolumeFraction(AudioManager.STREAM_ALARM, it) },
                            onCycleRinger = { deviceControl.cycleRingerMode() },
                            onMediaPrev = { deviceControl.dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS) },
                            onMediaPlayPause = { deviceControl.dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) },
                            onMediaNext = { deviceControl.dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT) },
                            onBrightnessChange = { deviceControl.setSystemBrightnessIfAllowed(it) },
                            onKeepScreenOnChange = { keep ->
                                serviceScope.launch { repository.updateConfig { it.copy(keepScreenOn = keep) } }
                            },
                            onOpenWriteSettings = { deviceControl.openWriteSettingsPermission() },
                            onBoostMemory = {
                                serviceScope.launch {
                                    val (_, updated) = deviceControl.performMemoryTrim()
                                    telemetryState.value = updated
                                }
                            },
                            onToggleDnd = { deviceControl.toggleDndOrOpenSettings() },
                            onClearClipboard = { serviceScope.launch { repository.clearClipboardHistory() } },
                            onSaveAnnotatedBitmap = { bmp ->
                                serviceScope.launch { deviceControl.saveBitmapToGallery(bmp) }
                            }
                        )
                    }
                }
            }
        }
        panelView = composeView
        runCatching { windowManager.addView(composeView, params) }
    }

    private fun updatePanelFocusable(focusable: Boolean) {
        val view = panelView ?: return
        val params = panelParams ?: return
        params.flags = if (focusable) {
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
        } else {
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
        }
        runCatching { windowManager.updateViewLayout(view, params) }
    }

    private fun detachPanelWindow() {
        panelView?.let { runCatching { windowManager.removeView(it) } }
        panelView = null
        panelParams = null
    }

    private fun handleOverlayTool(tool: PanelToolType) {
        when (tool) {
            PanelToolType.FLASHLIGHT -> deviceControl.toggleFlashlight()
            PanelToolType.CALCULATOR -> openMiniInOverlay(FloatingWindowType.CALCULATOR)
            PanelToolType.QUICK_NOTE -> openMiniInOverlay(FloatingWindowType.QUICK_NOTE)
            PanelToolType.TIMER -> openMiniInOverlay(FloatingWindowType.TIMER)
            PanelToolType.AUDIO_MEDIA, PanelToolType.BRIGHTNESS -> openMiniInOverlay(FloatingWindowType.AUDIO_BRIGHTNESS)
            PanelToolType.MEMORY_BOOST, PanelToolType.FOCUS_GAME -> openMiniInOverlay(FloatingWindowType.MEMORY_FOCUS)
            PanelToolType.CLIPBOARD -> openMiniInOverlay(FloatingWindowType.CLIPBOARD)
            PanelToolType.CONNECTIVITY -> {
                deviceControl.openInternetPanel()
                closeOverlayPanelIfIdle()
            }
            PanelToolType.CAMERA -> {
                deviceControl.openCamera()
                closeOverlayPanelIfIdle()
            }
            PanelToolType.SCREENSHOT -> {
                openMiniInOverlay(FloatingWindowType.SCREENSHOT_EDITOR)
            }
        }
    }

    private fun openMiniInOverlay(type: FloatingWindowType) {
        activeMiniWindowState.value = type
        if (configState.value.autoCollapseOnLaunch) {
            isExpandedState.value = false
        }
        updatePanelFocusable(type == FloatingWindowType.QUICK_NOTE)
    }

    private fun handleCalcKey(key: String) {
        val current = calcState.value
        when (key) {
            "C" -> calcState.value = CalculatorState()
            "DEL" -> {
                val expr = current.expression.dropLast(1)
                calcState.value = current.copy(expression = expr, display = expr.ifEmpty { "0" })
            }
            "=" -> {
                val result = runCatching {
                    val expr = current.expression.replace("×", "*").replace("÷", "/").replace("%", "/100.0")
                    evalSimple(expr)
                }.getOrNull()
                if (result != null) {
                    val fmt = if (result % 1.0 == 0.0) result.toLong().toString() else String.format(java.util.Locale.US, "%.4f", result).trimEnd('0').trimEnd('.')
                    calcState.value = CalculatorState(fmt, fmt, "${current.expression} = $fmt")
                }
            }
            "±" -> {
                val expr = if (current.expression.startsWith("-")) current.expression.drop(1) else "-${current.expression}"
                calcState.value = current.copy(expression = expr, display = expr)
            }
            else -> {
                val next = current.expression + key
                calcState.value = current.copy(expression = next, display = next)
            }
        }
    }

    private fun evalSimple(s: String): Double {
        var pos = -1
        var ch = 0
        fun next() { ch = if (++pos < s.length) s[pos].code else -1 }
        fun eat(c: Int): Boolean {
            while (ch == ' '.code) next()
            if (ch == c) { next(); return true }
            return false
        }
        fun parseFactor(): Double {
            if (eat('+'.code)) return parseFactor()
            if (eat('-'.code)) return -parseFactor()
            val start = pos
            while (ch in '0'.code..'9'.code || ch == '.'.code) next()
            return s.substring(start, pos).toDouble()
        }
        fun parseTerm(): Double {
            var x = parseFactor()
            while (true) {
                x = when {
                    eat('*'.code) -> x * parseFactor()
                    eat('/'.code) -> x / parseFactor()
                    else -> return x
                }
            }
        }
        fun parseExpr(): Double {
            var x = parseTerm()
            while (true) {
                x = when {
                    eat('+'.code) -> x + parseTerm()
                    eat('-'.code) -> x - parseTerm()
                    else -> return x
                }
            }
        }
        next()
        return parseExpr()
    }

    private fun toggleCountdown() {
        val state = timerState.value
        if (state.isCountdownRunning) {
            countdownJob?.cancel()
            timerState.value = state.copy(isCountdownRunning = false)
        } else {
            val startFrom = if (state.countdownRemainingSeconds <= 0) state.countdownTotalSeconds else state.countdownRemainingSeconds
            timerState.value = state.copy(isCountdownRunning = true, countdownRemainingSeconds = startFrom)
            countdownJob?.cancel()
            countdownJob = serviceScope.launch {
                while (timerState.value.countdownRemainingSeconds > 0 && timerState.value.isCountdownRunning) {
                    delay(1000L)
                    val rem = (timerState.value.countdownRemainingSeconds - 1).coerceAtLeast(0)
                    timerState.value = timerState.value.copy(countdownRemainingSeconds = rem)
                    if (rem == 0) {
                        timerState.value = timerState.value.copy(isCountdownRunning = false)
                        deviceControl.vibrateTick(220L)
                    }
                }
            }
        }
    }

    private fun toggleStopwatch() {
        val state = timerState.value
        if (state.isStopwatchRunning) {
            stopwatchJob?.cancel()
            timerState.value = state.copy(isStopwatchRunning = false)
        } else {
            timerState.value = state.copy(isStopwatchRunning = true)
            val base = System.currentTimeMillis() - state.stopwatchMillis
            stopwatchJob?.cancel()
            stopwatchJob = serviceScope.launch {
                while (timerState.value.isStopwatchRunning) {
                    delay(60L)
                    timerState.value = timerState.value.copy(stopwatchMillis = System.currentTimeMillis() - base)
                }
            }
        }
    }

    private fun startForegroundNotification() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.service_notification_channel),
                NotificationManager.IMPORTANCE_LOW
            )
            nm.createNotificationChannel(channel)
        }

        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, SmartEdgeOverlayService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE
        )

        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(getString(R.string.service_notification_title))
            .setContentText(getString(R.string.service_notification_text))
            .setContentIntent(openIntent)
            .setOngoing(true)
            .addAction(0, getString(R.string.service_action_stop), stopIntent)
            .build()

        startForeground(NOTIFICATION_ID, notification)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        handleView?.let { runCatching { windowManager.removeView(it) } }
        detachPanelWindow()
        deviceControl.cleanup()
        serviceScope.cancel()
        store.clear()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
    }
}
