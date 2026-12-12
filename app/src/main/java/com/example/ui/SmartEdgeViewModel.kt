package com.example.ui

import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.media.AudioManager
import android.os.Build
import android.view.KeyEvent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CalculatorState
import com.example.data.ClipboardSnippet
import com.example.data.EdgeSide
import com.example.data.FloatingWindowType
import com.example.data.InstalledAppInfo
import com.example.data.PanelLayoutStyle
import com.example.data.PanelThemeStyle
import com.example.data.PanelToolType
import com.example.data.SmartEdgeConfig
import com.example.data.SmartEdgeRepository
import com.example.data.SystemTelemetry
import com.example.data.TimerState
import com.example.service.SmartEdgeOverlayService
import com.example.system.DeviceControlManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SmartEdgeViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SmartEdgeRepository(application)
    val deviceControl = DeviceControlManager(application)

    val config: StateFlow<SmartEdgeConfig> = repository.configFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = SmartEdgeConfig()
    )

    val quickNote: StateFlow<String> = repository.quickNoteFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = ""
    )

    val clipboardHistory: StateFlow<List<ClipboardSnippet>> = repository.clipboardHistoryFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = emptyList()
    )

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    val pinnedApps: StateFlow<List<InstalledAppInfo>> = combine(
        config,
        installedApps
    ) { cfg, allApps ->
        val map = allApps.associateBy { it.packageName }
        cfg.pinnedPackageNames.mapNotNull { map[it] }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val suggestedApps: StateFlow<List<InstalledAppInfo>> = combine(
        config,
        installedApps,
        repository.launchCountsFlow
    ) { cfg, allApps, counts ->
        if (!cfg.showSuggestedApps) emptyList()
        else {
            val pinnedSet = cfg.pinnedPackageNames.toSet()
            allApps
                .filter { it.packageName !in pinnedSet }
                .sortedByDescending { counts[it.packageName] ?: 0 }
                .take(3)
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _isPanelExpanded = MutableStateFlow(false)
    val isPanelExpanded: StateFlow<Boolean> = _isPanelExpanded.asStateFlow()

    private val _activeMiniWindow = MutableStateFlow<FloatingWindowType?>(null)
    val activeMiniWindow: StateFlow<FloatingWindowType?> = _activeMiniWindow.asStateFlow()

    private val _telemetry = MutableStateFlow(deviceControl.readTelemetry())
    val telemetry: StateFlow<SystemTelemetry> = _telemetry.asStateFlow()

    val isFlashlightOn: StateFlow<Boolean> = deviceControl.isFlashlightOn
    val hasFlashlight: StateFlow<Boolean> = deviceControl.hasFlashlight

    private val _mediaVolume = MutableStateFlow(deviceControl.getVolumeFraction(AudioManager.STREAM_MUSIC))
    val mediaVolume: StateFlow<Float> = _mediaVolume.asStateFlow()

    private val _ringVolume = MutableStateFlow(deviceControl.getVolumeFraction(AudioManager.STREAM_RING))
    val ringVolume: StateFlow<Float> = _ringVolume.asStateFlow()

    private val _alarmVolume = MutableStateFlow(deviceControl.getVolumeFraction(AudioManager.STREAM_ALARM))
    val alarmVolume: StateFlow<Float> = _alarmVolume.asStateFlow()

    private val _ringerMode = MutableStateFlow(deviceControl.getRingerMode())
    val ringerMode: StateFlow<Int> = _ringerMode.asStateFlow()

    private val _brightnessFraction = MutableStateFlow(deviceControl.getSystemBrightnessFraction())
    val brightnessFraction: StateFlow<Float> = _brightnessFraction.asStateFlow()

    private val _isDndActive = MutableStateFlow(deviceControl.isDndEnabled())
    val isDndActive: StateFlow<Boolean> = _isDndActive.asStateFlow()

    private val _hasOverlayPermission = MutableStateFlow(deviceControl.canDrawOverlays())
    val hasOverlayPermission: StateFlow<Boolean> = _hasOverlayPermission.asStateFlow()

    private val _capturedBitmap = MutableStateFlow<Bitmap?>(null)
    val capturedBitmap: StateFlow<Bitmap?> = _capturedBitmap.asStateFlow()

    private val _calculatorState = MutableStateFlow(CalculatorState())
    val calculatorState: StateFlow<CalculatorState> = _calculatorState.asStateFlow()

    private val _timerState = MutableStateFlow(TimerState())
    val timerState: StateFlow<TimerState> = _timerState.asStateFlow()

    private val _uiMessages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val uiMessages = _uiMessages.asSharedFlow()

    private val _requestScreenCapture = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val requestScreenCapture = _requestScreenCapture.asSharedFlow()

    private var countdownJob: Job? = null
    private var stopwatchJob: Job? = null

    init {
        refreshInstalledApps()
        startTelemetryPolling()
        syncClipboard()
    }

    private fun startTelemetryPolling() {
        viewModelScope.launch {
            while (true) {
                _telemetry.value = deviceControl.readTelemetry()
                _hasOverlayPermission.value = deviceControl.canDrawOverlays()
                _isDndActive.value = deviceControl.isDndEnabled()
                delay(4000L)
            }
        }
    }

    fun refreshPermissionsAndHardware() {
        _hasOverlayPermission.value = deviceControl.canDrawOverlays()
        _isDndActive.value = deviceControl.isDndEnabled()
        _mediaVolume.value = deviceControl.getVolumeFraction(AudioManager.STREAM_MUSIC)
        _ringVolume.value = deviceControl.getVolumeFraction(AudioManager.STREAM_RING)
        _alarmVolume.value = deviceControl.getVolumeFraction(AudioManager.STREAM_ALARM)
        _ringerMode.value = deviceControl.getRingerMode()
        _telemetry.value = deviceControl.readTelemetry()
        syncClipboard()
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            val apps = repository.loadInstalledApps(emptyMap())
            _installedApps.value = apps
            repository.seedDefaultPinnedAppsIfEmpty(apps)
        }
    }

    fun syncClipboard() {
        val current = deviceControl.readCurrentClipboardText()
        if (!current.isNullOrBlank()) {
            viewModelScope.launch { repository.addClipboardSnippet(current) }
        }
    }

    fun openPanel() {
        if (config.value.hapticFeedback) deviceControl.vibrateTick(14L)
        refreshPermissionsAndHardware()
        _isPanelExpanded.value = true
    }

    fun closePanel() {
        _isPanelExpanded.value = false
    }

    fun togglePanel() {
        if (_isPanelExpanded.value) closePanel() else openPanel()
    }

    fun openMiniWindow(window: FloatingWindowType) {
        if (config.value.hapticFeedback) deviceControl.vibrateTick(14L)
        _activeMiniWindow.value = window
        if (config.value.autoCollapseOnLaunch) {
            _isPanelExpanded.value = false
        }
    }

    fun closeMiniWindow() {
        _activeMiniWindow.value = null
    }

    fun onToolClicked(tool: PanelToolType) {
        if (config.value.hapticFeedback) deviceControl.vibrateTick(16L)
        when (tool) {
            PanelToolType.SCREENSHOT -> {
                _isPanelExpanded.value = false
                _requestScreenCapture.tryEmit(Unit)
            }
            PanelToolType.FLASHLIGHT -> {
                deviceControl.toggleFlashlight()
                    .onSuccess { on ->
                        emitMessage(if (on) "Linterna encendida" else "Linterna apagada")
                    }
                    .onFailure { err ->
                        emitMessage(err.message ?: "Flash no disponible")
                    }
            }
            PanelToolType.CALCULATOR -> openMiniWindow(FloatingWindowType.CALCULATOR)
            PanelToolType.QUICK_NOTE -> openMiniWindow(FloatingWindowType.QUICK_NOTE)
            PanelToolType.TIMER -> openMiniWindow(FloatingWindowType.TIMER)
            PanelToolType.AUDIO_MEDIA -> openMiniWindow(FloatingWindowType.AUDIO_BRIGHTNESS)
            PanelToolType.BRIGHTNESS -> openMiniWindow(FloatingWindowType.AUDIO_BRIGHTNESS)
            PanelToolType.MEMORY_BOOST -> {
                openMiniWindow(FloatingWindowType.MEMORY_FOCUS)
                runMemoryBoost()
            }
            PanelToolType.CLIPBOARD -> {
                syncClipboard()
                openMiniWindow(FloatingWindowType.CLIPBOARD)
            }
            PanelToolType.CONNECTIVITY -> {
                deviceControl.openInternetPanel()
                if (config.value.autoCollapseOnLaunch) closePanel()
            }
            PanelToolType.CAMERA -> {
                val ok = deviceControl.openCamera()
                if (!ok) emitMessage("No se encontró una app de cámara")
                else if (config.value.autoCollapseOnLaunch) closePanel()
            }
            PanelToolType.FOCUS_GAME -> openMiniWindow(FloatingWindowType.MEMORY_FOCUS)
        }
    }

    fun onScreenBitmapCaptured(bitmap: Bitmap) {
        _capturedBitmap.value = bitmap
        _activeMiniWindow.value = FloatingWindowType.SCREENSHOT_EDITOR
    }

    fun saveAnnotatedBitmap(bitmap: Bitmap) {
        viewModelScope.launch {
            deviceControl.saveBitmapToGallery(bitmap)
                .onSuccess { msg ->
                    emitMessage(msg)
                    _activeMiniWindow.value = null
                    _capturedBitmap.value = null
                }
                .onFailure { err ->
                    emitMessage("Error al guardar: ${err.localizedMessage ?: "desconocido"}")
                }
        }
    }

    fun launchApp(app: InstalledAppInfo, forceMultiWindow: Boolean = false) {
        if (config.value.hapticFeedback) deviceControl.vibrateTick(16L)
        val multi = forceMultiWindow || config.value.multiWindowLaunch
        val launched = deviceControl.launchApp(app.packageName, multi)
        if (launched) {
            viewModelScope.launch { repository.incrementLaunchCount(app.packageName) }
            if (config.value.autoCollapseOnLaunch) closePanel()
        } else {
            emitMessage("No se pudo abrir ${app.label}")
        }
    }

    fun runMemoryBoost() {
        viewModelScope.launch {
            val (freedMb, updated) = deviceControl.performMemoryTrim()
            _telemetry.value = updated
            val msg = if (freedMb > 0) {
                "Memoria optimizada: +${freedMb} MB disponibles (${updated.availableRamMb} MB libres)"
            } else {
                "Memoria actualizada: ${updated.availableRamMb} MB libres (${100 - updated.usedRamPercent}% disponible)"
            }
            emitMessage(msg)
        }
    }

    fun updateMediaVolume(fraction: Float) {
        _mediaVolume.value = fraction
        deviceControl.setVolumeFraction(AudioManager.STREAM_MUSIC, fraction)
    }

    fun updateRingVolume(fraction: Float) {
        _ringVolume.value = fraction
        deviceControl.setVolumeFraction(AudioManager.STREAM_RING, fraction)
    }

    fun updateAlarmVolume(fraction: Float) {
        _alarmVolume.value = fraction
        deviceControl.setVolumeFraction(AudioManager.STREAM_ALARM, fraction)
    }

    fun cycleRingerMode() {
        _ringerMode.value = deviceControl.cycleRingerMode()
    }

    fun sendMediaPlayPause() = deviceControl.dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
    fun sendMediaNext() = deviceControl.dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
    fun sendMediaPrev() = deviceControl.dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)

    fun updateBrightness(fraction: Float) {
        _brightnessFraction.value = fraction.coerceIn(0.05f, 1f)
        deviceControl.setSystemBrightnessIfAllowed(fraction)
    }

    fun toggleDnd() {
        val toggled = deviceControl.toggleDndOrOpenSettings()
        if (toggled) {
            _isDndActive.value = deviceControl.isDndEnabled()
            emitMessage(if (_isDndActive.value) "Modo Enfoque / No Molestar activado" else "Modo No Molestar desactivado")
        } else {
            emitMessage("Concede permiso de No Molestar para activarlo automáticamente")
        }
    }

    fun saveQuickNote(text: String) {
        viewModelScope.launch { repository.saveQuickNote(text) }
    }

    fun copySnippet(text: String) {
        deviceControl.copyToClipboard("SmartEdge", text)
        emitMessage("Texto copiado al portapapeles")
    }

    fun clearClipboardHistory() {
        viewModelScope.launch { repository.clearClipboardHistory() }
    }

    // --- Calculator Logic ---
    fun onCalcKey(key: String) {
        val current = _calculatorState.value
        when (key) {
            "C" -> _calculatorState.value = CalculatorState()
            "DEL" -> {
                val expr = current.expression.dropLast(1)
                _calculatorState.value = current.copy(
                    expression = expr,
                    display = if (expr.isEmpty()) "0" else expr
                )
            }
            "=" -> {
                val evaluated = evaluateMathExpression(current.expression)
                if (evaluated != null) {
                    _calculatorState.value = CalculatorState(
                        expression = evaluated,
                        display = evaluated,
                        lastResult = "${current.expression} = $evaluated"
                    )
                } else {
                    emitMessage("Expresión no válida")
                }
            }
            "±" -> {
                val expr = current.expression
                val updated = if (expr.startsWith("-")) expr.drop(1) else if (expr.isNotEmpty()) "-$expr" else "-"
                _calculatorState.value = current.copy(expression = updated, display = updated)
            }
            else -> {
                val ops = setOf("+", "-", "×", "÷", "%")
                val expr = current.expression
                val next = if (key in ops && expr.isNotEmpty() && expr.last().toString() in ops) {
                    expr.dropLast(1) + key
                } else if (key in ops && expr.isEmpty()) {
                    if (key == "-") "-" else ""
                } else {
                    expr + key
                }
                _calculatorState.value = current.copy(
                    expression = next,
                    display = next.ifEmpty { "0" }
                )
            }
        }
    }

    private fun evaluateMathExpression(raw: String): String? {
        if (raw.isBlank()) return null
        return runCatching {
            val sanitized = raw.replace("×", "*").replace("÷", "/").replace("%", "/100.0")
            val result = SimpleExprParser(sanitized).parse()
            if (result.isNaN() || result.isInfinite()) return null
            if (result % 1.0 == 0.0 && kotlin.math.abs(result) < 1e12) {
                result.toLong().toString()
            } else {
                String.format(java.util.Locale.US, "%.6f", result).trimEnd('0').trimEnd('.')
            }
        }.getOrNull()
    }

    // --- Timer & Stopwatch Logic ---
    fun setStopwatchMode(stopwatch: Boolean) {
        _timerState.value = _timerState.value.copy(isStopwatchMode = stopwatch)
    }

    fun setCountdownPreset(seconds: Int) {
        countdownJob?.cancel()
        _timerState.value = _timerState.value.copy(
            isStopwatchMode = false,
            countdownTotalSeconds = seconds,
            countdownRemainingSeconds = seconds,
            isCountdownRunning = false
        )
    }

    fun toggleCountdown() {
        val state = _timerState.value
        if (state.isCountdownRunning) {
            countdownJob?.cancel()
            _timerState.value = state.copy(isCountdownRunning = false)
        } else {
            val startFrom = if (state.countdownRemainingSeconds <= 0) state.countdownTotalSeconds else state.countdownRemainingSeconds
            _timerState.value = state.copy(isCountdownRunning = true, countdownRemainingSeconds = startFrom)
            countdownJob?.cancel()
            countdownJob = viewModelScope.launch {
                while (_timerState.value.countdownRemainingSeconds > 0 && _timerState.value.isCountdownRunning) {
                    delay(1000L)
                    val rem = (_timerState.value.countdownRemainingSeconds - 1).coerceAtLeast(0)
                    _timerState.value = _timerState.value.copy(countdownRemainingSeconds = rem)
                    if (rem == 0) {
                        _timerState.value = _timerState.value.copy(isCountdownRunning = false)
                        deviceControl.vibrateTick(240L)
                        emitMessage("¡Temporizador finalizado!")
                    }
                }
            }
        }
    }

    fun toggleStopwatch() {
        val state = _timerState.value
        if (state.isStopwatchRunning) {
            stopwatchJob?.cancel()
            _timerState.value = state.copy(isStopwatchRunning = false)
        } else {
            _timerState.value = state.copy(isStopwatchRunning = true)
            val baseTime = System.currentTimeMillis() - state.stopwatchMillis
            stopwatchJob?.cancel()
            stopwatchJob = viewModelScope.launch {
                while (_timerState.value.isStopwatchRunning) {
                    delay(50L)
                    _timerState.value = _timerState.value.copy(
                        stopwatchMillis = System.currentTimeMillis() - baseTime
                    )
                }
            }
        }
    }

    fun lapStopwatch() {
        val current = _timerState.value
        if (current.stopwatchMillis > 0) {
            _timerState.value = current.copy(laps = (listOf(current.stopwatchMillis) + current.laps).take(8))
        }
    }

    fun resetStopwatch() {
        stopwatchJob?.cancel()
        _timerState.value = _timerState.value.copy(
            stopwatchMillis = 0L,
            isStopwatchRunning = false,
            laps = emptyList()
        )
    }

    // --- Configuration Updates ---
    fun setEdgeSide(side: EdgeSide) = updateCfg { it.copy(edgeSide = side) }
    fun setVerticalPosition(fraction: Float) = updateCfg { it.copy(verticalPositionFraction = fraction.coerceIn(0.15f, 0.85f)) }
    fun setHandleHeight(dp: Float) = updateCfg { it.copy(handleHeightDp = dp.coerceIn(48f, 160f)) }
    fun setHandleWidth(dp: Float) = updateCfg { it.copy(handleWidthDp = dp.coerceIn(4f, 14f)) }
    fun setHandleOpacity(opacity: Float) = updateCfg { it.copy(handleOpacity = opacity.coerceIn(0.2f, 1.0f)) }
    fun setHandleGlow(glow: Boolean) = updateCfg { it.copy(handleGlow = glow) }
    fun setHapticFeedback(enabled: Boolean) = updateCfg { it.copy(hapticFeedback = enabled) }
    fun setAutoCollapse(enabled: Boolean) = updateCfg { it.copy(autoCollapseOnLaunch = enabled) }
    fun setMultiWindowLaunch(enabled: Boolean) = updateCfg { it.copy(multiWindowLaunch = enabled) }
    fun setShowSuggestedApps(enabled: Boolean) = updateCfg { it.copy(showSuggestedApps = enabled) }
    fun setKeepScreenOn(enabled: Boolean) = updateCfg { it.copy(keepScreenOn = enabled) }
    fun setThemeStyle(style: PanelThemeStyle) = updateCfg { it.copy(themeStyle = style) }
    fun setLayoutStyle(style: PanelLayoutStyle) = updateCfg { it.copy(layoutStyle = style) }

    fun toggleToolEnabled(tool: PanelToolType) {
        updateCfg { cfg ->
            val next = cfg.enabledToolIds.toMutableSet()
            if (tool.id in next) {
                if (next.size > 2) next.remove(tool.id)
                else emitMessage("Mantén al menos 2 herramientas activas")
            } else {
                next.add(tool.id)
            }
            cfg.copy(enabledToolIds = next)
        }
    }

    fun moveToolUp(tool: PanelToolType) {
        updateCfg { cfg ->
            val list = cfg.toolOrder.toMutableList()
            val idx = list.indexOf(tool)
            if (idx > 0) {
                list.removeAt(idx)
                list.add(idx - 1, tool)
            }
            cfg.copy(toolOrder = list)
        }
    }

    fun moveToolDown(tool: PanelToolType) {
        updateCfg { cfg ->
            val list = cfg.toolOrder.toMutableList()
            val idx = list.indexOf(tool)
            if (idx in 0 until list.lastIndex) {
                list.removeAt(idx)
                list.add(idx + 1, tool)
            }
            cfg.copy(toolOrder = list)
        }
    }

    fun togglePinnedApp(packageName: String) {
        updateCfg { cfg ->
            val list = cfg.pinnedPackageNames.toMutableList()
            if (packageName in list) {
                list.remove(packageName)
            } else {
                if (list.size >= 12) {
                    emitMessage("Máximo 12 apps ancladas en el panel")
                } else {
                    list.add(packageName)
                }
            }
            cfg.copy(pinnedPackageNames = list)
        }
    }

    fun setGlobalOverlayEnabled(enabled: Boolean) {
        val ctx = getApplication<Application>()
        if (enabled && !deviceControl.canDrawOverlays()) {
            deviceControl.openOverlayPermissionSettings()
            emitMessage("Activa 'Mostrar sobre otras apps' para SmartEdge")
            return
        }
        updateCfg { it.copy(globalOverlayEnabled = enabled) }
        val serviceIntent = Intent(ctx, SmartEdgeOverlayService::class.java)
        if (enabled) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                ctx.startForegroundService(serviceIntent)
            } else {
                ctx.startService(serviceIntent)
            }
            emitMessage("Panel flotante global activado en el borde")
        } else {
            ctx.stopService(serviceIntent)
            emitMessage("Panel flotante global desactivado")
        }
    }

    private fun updateCfg(block: (SmartEdgeConfig) -> SmartEdgeConfig) {
        viewModelScope.launch { repository.updateConfig(block) }
    }

    private fun emitMessage(msg: String) {
        _uiMessages.tryEmit(msg)
    }

    override fun onCleared() {
        super.onCleared()
        deviceControl.cleanup()
    }
}

private class SimpleExprParser(private val str: String) {
    private var pos = -1
    private var ch = 0

    private fun nextChar() {
        ch = if (++pos < str.length) str[pos].code else -1
    }

    private fun eat(charToEat: Int): Boolean {
        while (ch == ' '.code) nextChar()
        if (ch == charToEat) {
            nextChar()
            return true
        }
        return false
    }

    fun parse(): Double {
        nextChar()
        val x = parseExpression()
        if (pos < str.length) throw RuntimeException("Unexpected: ${ch.toChar()}")
        return x
    }

    private fun parseExpression(): Double {
        var x = parseTerm()
        while (true) {
            when {
                eat('+'.code) -> x += parseTerm()
                eat('-'.code) -> x -= parseTerm()
                else -> return x
            }
        }
    }

    private fun parseTerm(): Double {
        var x = parseFactor()
        while (true) {
            when {
                eat('*'.code) -> x *= parseFactor()
                eat('/'.code) -> x /= parseFactor()
                else -> return x
            }
        }
    }

    private fun parseFactor(): Double {
        if (eat('+'.code)) return parseFactor()
        if (eat('-'.code)) return -parseFactor()
        val startPos = pos
        if ((ch in '0'.code..'9'.code) || ch == '.'.code) {
            while ((ch in '0'.code..'9'.code) || ch == '.'.code) nextChar()
            return str.substring(startPos, pos).toDouble()
        }
        throw RuntimeException("Unexpected character")
    }
}
