package com.example.data

import androidx.compose.ui.graphics.ImageBitmap

enum class EdgeSide(val label: String) {
    LEFT("Izquierda"),
    RIGHT("Derecha")
}

enum class PanelThemeStyle(val label: String, val subtitle: String) {
    OBSIDIAN_GLASS("Cristal Oscuro", "Vidrio ahumado con reflejos cian"),
    CYBER_NEON("Neón X", "Borde luminoso eléctrico estilo gaming"),
    FROST_LIGHT("Luz Pura", "Acabado claro translúcido minimalista"),
    DYNAMIC_YOU("Dinámico", "Adaptado al tema Material del sistema")
}

enum class PanelLayoutStyle(val label: String, val subtitle: String) {
    CLASSIC_STRIP("Barra Clásica", "Columna compacta fiel al borde lateral"),
    BENTO_DOCK("Panel Bento", "Doble columna con telemetría y accesos")
}

enum class PanelToolType(
    val id: String,
    val title: String,
    val shortLabel: String,
    val description: String
) {
    SCREENSHOT(
        id = "screenshot",
        title = "Captura y Pizarra",
        shortLabel = "Captura",
        description = "Captura la pantalla actual para anotar o guardar en la galería"
    ),
    FLASHLIGHT(
        id = "flashlight",
        title = "Linterna",
        shortLabel = "Linterna",
        description = "Enciende o apaga el flash trasero de forma instantánea"
    ),
    CALCULATOR(
        id = "calculator",
        title = "Calculadora Flotante",
        shortLabel = "Calc",
        description = "Mini calculadora arrastrable sin salir de lo que haces"
    ),
    QUICK_NOTE(
        id = "quick_note",
        title = "Nota Rápida",
        shortLabel = "Nota",
        description = "Bloc adhesivo flotante con guardado automático"
    ),
    TIMER(
        id = "timer",
        title = "Temporizador / Crono",
        shortLabel = "Crono",
        description = "Cuenta regresiva y cronómetro flotante con vueltas"
    ),
    AUDIO_MEDIA(
        id = "audio_media",
        title = "Audio y Multimedia",
        shortLabel = "Audio",
        description = "Control de volumen, silencio y reproducción multimedia"
    ),
    BRIGHTNESS(
        id = "brightness",
        title = "Brillo y Pantalla",
        shortLabel = "Brillo",
        description = "Ajuste rápido de brillo y pantalla siempre activa"
    ),
    MEMORY_BOOST(
        id = "memory_boost",
        title = "Acelerador RAM",
        shortLabel = "Boost",
        description = "Telemetría real de RAM/almacenamiento y limpieza de caché"
    ),
    CLIPBOARD(
        id = "clipboard",
        title = "Portapapeles Rápido",
        shortLabel = "Clips",
        description = "Historial instantáneo de textos copiados recientemente"
    ),
    CONNECTIVITY(
        id = "connectivity",
        title = "Wi-Fi y Redes",
        shortLabel = "Redes",
        description = "Abre el panel rápido de Internet, Wi-Fi y Bluetooth"
    ),
    CAMERA(
        id = "camera",
        title = "Cámara Rápida",
        shortLabel = "Cámara",
        description = "Acceso directo al visor de cámara del dispositivo"
    ),
    FOCUS_GAME(
        id = "focus_game",
        title = "Modo Juego / Enfoque",
        shortLabel = "Enfoque",
        description = "Monitor de batería, temperatura y modo No Molestar"
    );

    companion object {
        fun fromId(id: String): PanelToolType? = entries.firstOrNull { it.id == id }
        val defaultOrder: List<PanelToolType> = entries.toList()
        val defaultEnabledIds: List<String> = listOf(
            SCREENSHOT.id,
            FLASHLIGHT.id,
            CALCULATOR.id,
            QUICK_NOTE.id,
            TIMER.id,
            AUDIO_MEDIA.id,
            MEMORY_BOOST.id,
            CLIPBOARD.id,
            CONNECTIVITY.id,
            FOCUS_GAME.id
        )
    }
}

enum class FloatingWindowType(val title: String) {
    CALCULATOR("Calculadora"),
    QUICK_NOTE("Nota Rápida"),
    TIMER("Temporizador"),
    AUDIO_BRIGHTNESS("Audio y Brillo"),
    MEMORY_FOCUS("Monitor y Enfoque"),
    CLIPBOARD("Portapapeles"),
    SCREENSHOT_EDITOR("Captura Rápida")
}

data class SmartEdgeConfig(
    val edgeSide: EdgeSide = EdgeSide.RIGHT,
    val verticalPositionFraction: Float = 0.45f,
    val handleHeightDp: Float = 96f,
    val handleWidthDp: Float = 7f,
    val handleOpacity: Float = 0.78f,
    val handleGlow: Boolean = true,
    val hapticFeedback: Boolean = true,
    val autoCollapseOnLaunch: Boolean = true,
    val multiWindowLaunch: Boolean = false,
    val showSuggestedApps: Boolean = true,
    val keepScreenOn: Boolean = false,
    val globalOverlayEnabled: Boolean = false,
    val themeStyle: PanelThemeStyle = PanelThemeStyle.OBSIDIAN_GLASS,
    val layoutStyle: PanelLayoutStyle = PanelLayoutStyle.CLASSIC_STRIP,
    val toolOrder: List<PanelToolType> = PanelToolType.defaultOrder,
    val enabledToolIds: Set<String> = PanelToolType.defaultEnabledIds.toSet(),
    val pinnedPackageNames: List<String> = emptyList()
) {
    val activeOrderedTools: List<PanelToolType>
        get() = toolOrder.filter { it.id in enabledToolIds }
}

data class InstalledAppInfo(
    val packageName: String,
    val label: String,
    val iconBitmap: ImageBitmap?,
    val launchCount: Int = 0
)

data class SystemTelemetry(
    val totalRamMb: Long = 0L,
    val availableRamMb: Long = 0L,
    val usedRamPercent: Int = 0,
    val totalStorageGb: Float = 0f,
    val freeStorageGb: Float = 0f,
    val batteryPercent: Int = 100,
    val batteryTempC: Float = 30.0f,
    val isCharging: Boolean = false
)

data class ClipboardSnippet(
    val id: Long,
    val text: String,
    val timestampMillis: Long
)

data class CalculatorState(
    val expression: String = "",
    val display: String = "0",
    val lastResult: String = ""
)

data class TimerState(
    val isStopwatchMode: Boolean = false,
    val countdownTotalSeconds: Int = 180,
    val countdownRemainingSeconds: Int = 180,
    val isCountdownRunning: Boolean = false,
    val stopwatchMillis: Long = 0L,
    val isStopwatchRunning: Boolean = false,
    val laps: List<Long> = emptyList()
)
