package com.example.ui.panel

import android.graphics.Bitmap
import android.graphics.Paint
import android.media.AudioManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Minimize
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CalculatorState
import com.example.data.ClipboardSnippet
import com.example.data.FloatingWindowType
import com.example.data.PanelThemeStyle
import com.example.data.SmartEdgeConfig
import com.example.data.SystemTelemetry
import com.example.data.TimerState
import com.example.ui.theme.AmberPulse
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.IndigoNeon
import kotlin.math.roundToInt

@Composable
fun FloatingMiniWindowHost(
    activeWindow: FloatingWindowType?,
    config: SmartEdgeConfig,
    calculatorState: CalculatorState,
    quickNoteText: String,
    timerState: TimerState,
    telemetry: SystemTelemetry,
    clipboardHistory: List<ClipboardSnippet>,
    mediaVolume: Float,
    ringVolume: Float,
    alarmVolume: Float,
    ringerMode: Int,
    brightnessFraction: Float,
    isDndActive: Boolean,
    capturedBitmap: Bitmap?,
    canWriteSystemSettings: Boolean,
    onClose: () -> Unit,
    onCalcKey: (String) -> Unit,
    onCopyText: (String) -> Unit,
    onNoteChange: (String) -> Unit,
    onStopwatchModeChange: (Boolean) -> Unit,
    onSelectCountdownPreset: (Int) -> Unit,
    onToggleCountdown: () -> Unit,
    onToggleStopwatch: () -> Unit,
    onLapStopwatch: () -> Unit,
    onResetStopwatch: () -> Unit,
    onMediaVolumeChange: (Float) -> Unit,
    onRingVolumeChange: (Float) -> Unit,
    onAlarmVolumeChange: (Float) -> Unit,
    onCycleRinger: () -> Unit,
    onMediaPrev: () -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onKeepScreenOnChange: (Boolean) -> Unit,
    onOpenWriteSettings: () -> Unit,
    onBoostMemory: () -> Unit,
    onToggleDnd: () -> Unit,
    onClearClipboard: () -> Unit,
    onSaveAnnotatedBitmap: (Bitmap) -> Unit,
    modifier: Modifier = Modifier
) {
    if (activeWindow == null) return
    BackHandler(onBack = onClose)

    val colors = rememberPanelColors(config.themeStyle)
    var isMinimized by remember(activeWindow) { mutableStateOf(false) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val maxW = constraints.maxWidth.toFloat()
        val maxH = constraints.maxHeight.toFloat()

        val windowWidthDp = if (activeWindow == FloatingWindowType.SCREENSHOT_EDITOR) 320.dp else 296.dp
        val windowWidthPx = with(density) { windowWidthDp.toPx() }
        val approxHeightPx = with(density) { (if (isMinimized) 56.dp else 360.dp).toPx() }

        var offsetX by remember(activeWindow) {
            mutableFloatStateOf(((maxW - windowWidthPx) / 2f).coerceAtLeast(16f))
        }
        var offsetY by remember(activeWindow) {
            mutableFloatStateOf(((maxH - approxHeightPx) / 2.4f).coerceAtLeast(48f))
        }

        if (isMinimized) {
            Surface(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            offsetX.roundToInt().coerceIn(0, (maxW - 180f).toInt().coerceAtLeast(0)),
                            offsetY.roundToInt().coerceIn(0, (maxH - 120f).toInt().coerceAtLeast(0))
                        )
                    }
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            offsetX = (offsetX + dragAmount.x).coerceIn(0f, (maxW - 180f).coerceAtLeast(0f))
                            offsetY = (offsetY + dragAmount.y).coerceIn(0f, (maxH - 120f).coerceAtLeast(0f))
                        }
                    }
                    .clickable { isMinimized = false },
                shape = CircleShape,
                color = colors.container,
                border = BorderStroke(1.2.dp, colors.borderBrush),
                shadowElevation = 14.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInFull,
                        contentDescription = "Expandir",
                        tint = colors.accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = activeWindow.title,
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.contentPrimary
                    )
                    IconButton(onClick = onClose, modifier = Modifier.size(22.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Cerrar",
                            tint = colors.contentSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        } else {
            Surface(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            offsetX.roundToInt().coerceIn(0, (maxW - windowWidthPx).toInt().coerceAtLeast(0)),
                            offsetY.roundToInt().coerceIn(0, (maxH - approxHeightPx).toInt().coerceAtLeast(0))
                        )
                    }
                    .width(windowWidthDp)
                    .testTag("floating_mini_window"),
                shape = RoundedCornerShape(24.dp),
                color = colors.container,
                border = BorderStroke(1.3.dp, colors.borderBrush),
                shadowElevation = 22.dp
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    // Draggable Header Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .pointerInput(Unit) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    offsetX = (offsetX + dragAmount.x).coerceIn(0f, (maxW - windowWidthPx).coerceAtLeast(0f))
                                    offsetY = (offsetY + dragAmount.y).coerceIn(0f, (maxH - approxHeightPx).coerceAtLeast(0f))
                                }
                            }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.DragIndicator,
                                contentDescription = "Arrastrar ventana",
                                tint = colors.contentSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = activeWindow.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.accent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row {
                            IconButton(
                                onClick = { isMinimized = true },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Minimize,
                                    contentDescription = "Minimizar ventana",
                                    tint = colors.contentSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            IconButton(
                                onClick = onClose,
                                modifier = Modifier.size(30.dp).testTag("mini_window_close")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Cerrar ventana",
                                    tint = colors.contentSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    when (activeWindow) {
                        FloatingWindowType.CALCULATOR -> CalculatorMiniContent(
                            state = calculatorState,
                            colors = colors,
                            onKey = onCalcKey,
                            onCopy = { onCopyText(calculatorState.display) }
                        )
                        FloatingWindowType.QUICK_NOTE -> QuickNoteMiniContent(
                            note = quickNoteText,
                            colors = colors,
                            onNoteChange = onNoteChange,
                            onCopy = { onCopyText(quickNoteText) }
                        )
                        FloatingWindowType.TIMER -> TimerMiniContent(
                            state = timerState,
                            colors = colors,
                            onModeChange = onStopwatchModeChange,
                            onPreset = onSelectCountdownPreset,
                            onToggleCountdown = onToggleCountdown,
                            onToggleStopwatch = onToggleStopwatch,
                            onLap = onLapStopwatch,
                            onReset = onResetStopwatch
                        )
                        FloatingWindowType.AUDIO_BRIGHTNESS -> AudioBrightnessMiniContent(
                            colors = colors,
                            mediaVolume = mediaVolume,
                            ringVolume = ringVolume,
                            alarmVolume = alarmVolume,
                            ringerMode = ringerMode,
                            brightnessFraction = brightnessFraction,
                            keepScreenOn = config.keepScreenOn,
                            canWriteSystem = canWriteSystemSettings,
                            onMediaVolumeChange = onMediaVolumeChange,
                            onRingVolumeChange = onRingVolumeChange,
                            onAlarmVolumeChange = onAlarmVolumeChange,
                            onCycleRinger = onCycleRinger,
                            onMediaPrev = onMediaPrev,
                            onMediaPlayPause = onMediaPlayPause,
                            onMediaNext = onMediaNext,
                            onBrightnessChange = onBrightnessChange,
                            onKeepScreenOnChange = onKeepScreenOnChange,
                            onOpenWriteSettings = onOpenWriteSettings
                        )
                        FloatingWindowType.MEMORY_FOCUS -> MemoryFocusMiniContent(
                            telemetry = telemetry,
                            isDndActive = isDndActive,
                            colors = colors,
                            onBoost = onBoostMemory,
                            onToggleDnd = onToggleDnd
                        )
                        FloatingWindowType.CLIPBOARD -> ClipboardMiniContent(
                            snippets = clipboardHistory,
                            colors = colors,
                            onCopySnippet = onCopyText,
                            onClear = onClearClipboard
                        )
                        FloatingWindowType.SCREENSHOT_EDITOR -> ScreenshotAnnotatorContent(
                            bitmap = capturedBitmap,
                            colors = colors,
                            onSave = onSaveAnnotatedBitmap
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CalculatorMiniContent(
    state: CalculatorState,
    colors: PanelColors,
    onKey: (String) -> Unit,
    onCopy: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = colors.tileSurface
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                horizontalAlignment = Alignment.End
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onCopy, modifier = Modifier.size(26.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Copiar resultado",
                            tint = colors.contentSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Text(
                        text = state.lastResult.ifEmpty { "Listo" },
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.contentSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = state.display,
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.contentPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("calc_display")
                )
            }
        }

        val rows = listOf(
            listOf("C", "±", "%", "÷"),
            listOf("7", "8", "9", "×"),
            listOf("4", "5", "6", "-"),
            listOf("1", "2", "3", "+"),
            listOf("0", ".", "DEL", "=")
        )
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                row.forEach { key ->
                    val isOp = key in setOf("÷", "×", "-", "+", "=")
                    val isCtrl = key in setOf("C", "±", "%")
                    val bg = when {
                        key == "=" -> colors.accent
                        isOp -> colors.activeTileSurface
                        isCtrl -> colors.tileSurface.copy(alpha = 0.7f)
                        else -> colors.tileSurface
                    }
                    val fg = when {
                        key == "=" -> Color(0xFF001C24)
                        isOp -> colors.accent
                        else -> colors.contentPrimary
                    }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .testTag("calc_key_$key")
                            .clickable { onKey(key) },
                        color = bg,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (key == "DEL") {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                    contentDescription = "Borrar",
                                    tint = fg,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Text(
                                    text = key,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = fg,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickNoteMiniContent(
    note: String,
    colors: PanelColors,
    onNoteChange: (String) -> Unit,
    onCopy: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = note,
            onValueChange = onNoteChange,
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
                .testTag("quick_note_input"),
            placeholder = { Text("Escribe una idea, recordatorio o lista rápida...") },
            shape = RoundedCornerShape(16.dp)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${note.length} caracteres · Guardado auto",
                style = MaterialTheme.typography.labelSmall,
                color = colors.contentSecondary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                IconButton(onClick = { onNoteChange("") }, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Limpiar nota",
                        tint = CoralAlert,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onCopy, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "Copiar nota",
                        tint = colors.accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TimerMiniContent(
    state: TimerState,
    colors: PanelColors,
    onModeChange: (Boolean) -> Unit,
    onPreset: (Int) -> Unit,
    onToggleCountdown: () -> Unit,
    onToggleStopwatch: () -> Unit,
    onLap: () -> Unit,
    onReset: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(false to "Temporizador", true to "Cronómetro").forEach { (isSw, title) ->
                val selected = state.isStopwatchMode == isSw
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onModeChange(isSw) },
                    color = if (selected) colors.activeTileSurface else colors.tileSurface,
                    border = if (selected) BorderStroke(1.dp, colors.accent) else null
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) colors.accent else colors.contentSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
            }
        }

        if (!state.isStopwatchMode) {
            val mins = state.countdownRemainingSeconds / 60
            val secs = state.countdownRemainingSeconds % 60
            Text(
                text = String.format("%02d:%02d", mins, secs),
                style = MaterialTheme.typography.displaySmall,
                color = colors.contentPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(60 to "1m", 180 to "3m", 300 to "5m", 600 to "10m").forEach { (sec, label) ->
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onPreset(sec) },
                        color = colors.tileSurface
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.contentPrimary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 7.dp)
                        )
                    }
                }
            }
            Button(
                onClick = onToggleCountdown,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = Color(0xFF001C24))
            ) {
                Icon(
                    imageVector = if (state.isCountdownRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = null
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (state.isCountdownRunning) "Pausar" else "Iniciar")
            }
        } else {
            val totalSec = state.stopwatchMillis / 1000
            val mins = totalSec / 60
            val secs = totalSec % 60
            val cs = (state.stopwatchMillis % 1000) / 10
            Text(
                text = String.format("%02d:%02d.%02d", mins, secs, cs),
                style = MaterialTheme.typography.displaySmall,
                color = colors.contentPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onToggleStopwatch,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = Color(0xFF001C24))
                ) {
                    Icon(
                        imageVector = if (state.isStopwatchRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (state.isStopwatchRunning) "Pausa" else "Iniciar")
                }
                FilledTonalButton(onClick = onLap, enabled = state.stopwatchMillis > 0) {
                    Icon(Icons.Rounded.Flag, contentDescription = "Vuelta", modifier = Modifier.size(18.dp))
                }
                OutlinedButton(onClick = onReset) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Reiniciar", modifier = Modifier.size(18.dp))
                }
            }
            if (state.laps.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(84.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    state.laps.forEachIndexed { idx, lapMs ->
                        val s = lapMs / 1000
                        Text(
                            text = "Vuelta ${state.laps.size - idx} · ${String.format("%02d:%02d.%02d", s / 60, s % 60, (lapMs % 1000) / 10)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.contentSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AudioBrightnessMiniContent(
    colors: PanelColors,
    mediaVolume: Float,
    ringVolume: Float,
    alarmVolume: Float,
    ringerMode: Int,
    brightnessFraction: Float,
    keepScreenOn: Boolean,
    canWriteSystem: Boolean,
    onMediaVolumeChange: (Float) -> Unit,
    onRingVolumeChange: (Float) -> Unit,
    onAlarmVolumeChange: (Float) -> Unit,
    onCycleRinger: () -> Unit,
    onMediaPrev: () -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onKeepScreenOnChange: (Boolean) -> Unit,
    onOpenWriteSettings: () -> Unit
) {
    Column(
        modifier = Modifier
            .height(310.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Media Transport + Ringer
        Surface(
            color = colors.tileSurface,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onMediaPrev, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "Anterior", tint = colors.contentPrimary)
                    }
                    IconButton(onClick = onMediaPlayPause, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Reproducir o pausar", tint = colors.accent)
                    }
                    IconButton(onClick = onMediaNext, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "Siguiente", tint = colors.contentPrimary)
                    }
                }
                val (ringerIcon, ringerLabel) = when (ringerMode) {
                    AudioManager.RINGER_MODE_VIBRATE -> Icons.Rounded.Vibration to "Vibrar"
                    AudioManager.RINGER_MODE_SILENT -> Icons.Rounded.VolumeOff to "Silencio"
                    else -> Icons.Rounded.NotificationsActive to "Normal"
                }
                Surface(
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onCycleRinger),
                    color = colors.activeTileSurface
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(ringerIcon, contentDescription = ringerLabel, tint = colors.accent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(ringerLabel, style = MaterialTheme.typography.labelSmall, color = colors.contentPrimary)
                    }
                }
            }
        }

        SliderControlRow(
            icon = Icons.Rounded.Brightness6,
            label = "Brillo ${(brightnessFraction * 100).roundToInt()}%",
            value = brightnessFraction,
            accent = AmberPulse,
            textColor = colors.contentPrimary,
            onValueChange = onBrightnessChange
        )
        if (!canWriteSystem) {
            OutlinedButton(
                onClick = onOpenWriteSettings,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Permitir brillo global del sistema", style = MaterialTheme.typography.labelSmall)
            }
        }

        SliderControlRow(
            icon = Icons.Rounded.MusicNote,
            label = "Multimedia ${(mediaVolume * 100).roundToInt()}%",
            value = mediaVolume,
            accent = colors.accent,
            textColor = colors.contentPrimary,
            onValueChange = onMediaVolumeChange
        )
        SliderControlRow(
            icon = Icons.Rounded.VolumeUp,
            label = "Timbre ${(ringVolume * 100).roundToInt()}%",
            value = ringVolume,
            accent = IndigoNeon,
            textColor = colors.contentPrimary,
            onValueChange = onRingVolumeChange
        )
        SliderControlRow(
            icon = Icons.Rounded.Alarm,
            label = "Alarma ${(alarmVolume * 100).roundToInt()}%",
            value = alarmVolume,
            accent = EmeraldActive,
            textColor = colors.contentPrimary,
            onValueChange = onAlarmVolumeChange
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Pantalla siempre activa",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.contentPrimary
            )
            Switch(checked = keepScreenOn, onCheckedChange = onKeepScreenOnChange)
        }
    }
}

@Composable
private fun SliderControlRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: Float,
    accent: Color,
    textColor: Color,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = textColor)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent)
        )
    }
}

@Composable
private fun MemoryFocusMiniContent(
    telemetry: SystemTelemetry,
    isDndActive: Boolean,
    colors: PanelColors,
    onBoost: () -> Unit,
    onToggleDnd: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            color = colors.tileSurface,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Memoria RAM", style = MaterialTheme.typography.labelMedium, color = colors.contentSecondary)
                    Text(
                        text = "${telemetry.availableRamMb} MB libres / ${telemetry.totalRamMb} MB",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.accent,
                        fontWeight = FontWeight.Bold
                    )
                }
                LinearProgressIndicator(
                    progress = { (telemetry.usedRamPercent / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),
                    color = colors.accent,
                    trackColor = colors.contentSecondary.copy(alpha = 0.2f)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (telemetry.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                            contentDescription = null,
                            tint = EmeraldActive,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${telemetry.batteryPercent}% · ${telemetry.batteryTempC}°C",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.contentPrimary
                        )
                    }
                    Text(
                        text = String.format("Disco libre: %.1f GB", telemetry.freeStorageGb),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.contentSecondary
                    )
                }
            }
        }

        Button(
            onClick = onBoost,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = Color(0xFF001C24))
        ) {
            Text("Optimizar Memoria Ahora")
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onToggleDnd),
            color = if (isDndActive) colors.activeTileSurface else colors.tileSurface,
            border = if (isDndActive) BorderStroke(1.dp, EmeraldActive) else null
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsOff,
                        contentDescription = null,
                        tint = if (isDndActive) EmeraldActive else colors.contentSecondary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Modo Enfoque / No Molestar",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.contentPrimary
                        )
                        Text(
                            text = if (isDndActive) "Activo (notificaciones silenciadas)" else "Toca para activar",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.contentSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ClipboardMiniContent(
    snippets: List<ClipboardSnippet>,
    colors: PanelColors,
    onCopySnippet: (String) -> Unit,
    onClear: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (snippets.isEmpty()) {
            Text(
                text = "Aún no hay textos guardados. Copia algo y abre el panel para capturarlo aquí.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.contentSecondary,
                modifier = Modifier.padding(vertical = 16.dp)
            )
        } else {
            LazyColumn(
                modifier = Modifier.height(210.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(snippets, key = { it.id }) { item ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onCopySnippet(item.text) },
                        color = colors.tileSurface
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = item.text,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.contentPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copiar",
                                tint = colors.accent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
            OutlinedButton(onClick = onClear, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Vaciar historial")
            }
        }
    }
}

private data class DrawStroke(val points: List<Offset>, val color: Color)

@Composable
private fun ScreenshotAnnotatorContent(
    bitmap: Bitmap?,
    colors: PanelColors,
    onSave: (Bitmap) -> Unit
) {
    val strokes = remember { mutableStateListOf<DrawStroke>() }
    var currentPoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var selectedColor by remember { mutableStateOf(CyanElectric) }
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(230.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(colors.tileSurface)
                .onSizeChanged { canvasSize = it }
                .pointerInput(selectedColor) {
                    detectDragGestures(
                        onDragStart = { start ->
                            currentPoints = listOf(start)
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            currentPoints = currentPoints + change.position
                        },
                        onDragEnd = {
                            if (currentPoints.size > 1) {
                                strokes.add(DrawStroke(currentPoints, selectedColor))
                            }
                            currentPoints = emptyList()
                        }
                    )
                }
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "Captura de pantalla",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
            Canvas(modifier = Modifier.fillMaxSize()) {
                val all = strokes + if (currentPoints.isNotEmpty()) listOf(DrawStroke(currentPoints, selectedColor)) else emptyList()
                all.forEach { stroke ->
                    if (stroke.points.size > 1) {
                        val path = Path().apply {
                            moveTo(stroke.points.first().x, stroke.points.first().y)
                            for (i in 1 until stroke.points.size) {
                                lineTo(stroke.points[i].x, stroke.points[i].y)
                            }
                        }
                        drawPath(
                            path = path,
                            color = stroke.color,
                            style = Stroke(width = 7f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }
                }
            }
        }

        // Brush Color Picker + Undo
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(CyanElectric, AmberPulse, CoralAlert, Color.White).forEach { c ->
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(c)
                            .border(
                                width = if (selectedColor == c) 2.5.dp else 1.dp,
                                color = if (selectedColor == c) colors.contentPrimary else Color.Gray,
                                shape = CircleShape
                            )
                            .clickable { selectedColor = c }
                    )
                }
            }
            IconButton(
                onClick = { if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex) },
                modifier = Modifier.size(34.dp)
            ) {
                Icon(Icons.Rounded.Undo, contentDescription = "Deshacer trazo", tint = colors.contentPrimary)
            }
        }

        Button(
            onClick = {
                val base = bitmap ?: Bitmap.createBitmap(720, 480, Bitmap.Config.ARGB_8888).apply {
                    eraseColor(android.graphics.Color.parseColor("#0E1524"))
                }
                val mutable = base.copy(Bitmap.Config.ARGB_8888, true)
                val canvas = android.graphics.Canvas(mutable)
                val scaleX = mutable.width.toFloat() / canvasSize.width.coerceAtLeast(1)
                val scaleY = mutable.height.toFloat() / canvasSize.height.coerceAtLeast(1)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 8f * ((scaleX + scaleY) / 2f)
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                }
                strokes.forEach { stroke ->
                    paint.color = stroke.color.toArgb()
                    val androidPath = android.graphics.Path()
                    if (stroke.points.isNotEmpty()) {
                        androidPath.moveTo(stroke.points.first().x * scaleX, stroke.points.first().y * scaleY)
                        for (i in 1 until stroke.points.size) {
                            androidPath.lineTo(stroke.points[i].x * scaleX, stroke.points[i].y * scaleY)
                        }
                        canvas.drawPath(androidPath, paint)
                    }
                }
                onSave(mutable)
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = Color(0xFF001C24))
        ) {
            Icon(Icons.Rounded.SaveAlt, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Guardar en Galería")
        }
    }
}
