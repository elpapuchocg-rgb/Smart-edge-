package com.example.ui.panel

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.EdgeSide
import com.example.data.InstalledAppInfo
import com.example.data.PanelLayoutStyle
import com.example.data.PanelThemeStyle
import com.example.data.PanelToolType
import com.example.data.SmartEdgeConfig
import com.example.data.SystemTelemetry
import com.example.ui.theme.AmberPulse
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.IndigoNeon
import kotlin.math.roundToInt

data class PanelColors(
    val container: Color,
    val tileSurface: Color,
    val activeTileSurface: Color,
    val borderBrush: Brush,
    val contentPrimary: Color,
    val contentSecondary: Color,
    val accent: Color
)

@Composable
fun rememberPanelColors(themeStyle: PanelThemeStyle): PanelColors {
    val cs = MaterialTheme.colorScheme
    return remember(themeStyle, cs) {
        when (themeStyle) {
            PanelThemeStyle.OBSIDIAN_GLASS -> PanelColors(
                container = Color(0xEC0C1322),
                tileSurface = Color(0xFF172238),
                activeTileSurface = Color(0xFF004052),
                borderBrush = Brush.linearGradient(
                    listOf(Color(0x6600E5FF), Color(0x336C8CFF))
                ),
                contentPrimary = Color(0xFFF1F6FF),
                contentSecondary = Color(0xFF9FB2D0),
                accent = CyanElectric
            )
            PanelThemeStyle.CYBER_NEON -> PanelColors(
                container = Color(0xF2060911),
                tileSurface = Color(0xFF11192E),
                activeTileSurface = Color(0xFF1E2B66),
                borderBrush = Brush.linearGradient(
                    listOf(CyanElectric, IndigoNeon, AmberPulse)
                ),
                contentPrimary = Color(0xFFFFFFFF),
                contentSecondary = Color(0xFFA7BAFF),
                accent = CyanElectric
            )
            PanelThemeStyle.FROST_LIGHT -> PanelColors(
                container = Color(0xF4F7FAFF),
                tileSurface = Color(0xFFE7EFFA),
                activeTileSurface = Color(0xFFC9F2FF),
                borderBrush = Brush.linearGradient(
                    listOf(Color(0x550077B6), Color(0x333D5AFE))
                ),
                contentPrimary = Color(0xFF0D1628),
                contentSecondary = Color(0xFF4C5E7D),
                accent = Color(0xFF0077B6)
            )
            PanelThemeStyle.DYNAMIC_YOU -> PanelColors(
                container = cs.surface.copy(alpha = 0.96f),
                tileSurface = cs.surfaceVariant,
                activeTileSurface = cs.primaryContainer,
                borderBrush = Brush.linearGradient(
                    listOf(cs.primary.copy(alpha = 0.55f), cs.secondary.copy(alpha = 0.35f))
                ),
                contentPrimary = cs.onSurface,
                contentSecondary = cs.onSurfaceVariant,
                accent = cs.primary
            )
        }
    }
}

fun toolIcon(tool: PanelToolType, isFlashOn: Boolean): ImageVector = when (tool) {
    PanelToolType.SCREENSHOT -> Icons.Rounded.Screenshot
    PanelToolType.FLASHLIGHT -> if (isFlashOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff
    PanelToolType.CALCULATOR -> Icons.Rounded.Calculate
    PanelToolType.QUICK_NOTE -> Icons.Rounded.EditNote
    PanelToolType.TIMER -> Icons.Rounded.Timer
    PanelToolType.AUDIO_MEDIA -> Icons.Rounded.GraphicEq
    PanelToolType.BRIGHTNESS -> Icons.Rounded.Brightness6
    PanelToolType.MEMORY_BOOST -> Icons.Rounded.Speed
    PanelToolType.CLIPBOARD -> Icons.Rounded.ContentPaste
    PanelToolType.CONNECTIVITY -> Icons.Rounded.Wifi
    PanelToolType.CAMERA -> Icons.Rounded.CameraAlt
    PanelToolType.FOCUS_GAME -> Icons.Rounded.Shield
}

@Composable
fun EdgeSwipeHandle(
    config: SmartEdgeConfig,
    isPanelExpanded: Boolean,
    onOpenPanel: () -> Unit,
    modifier: Modifier = Modifier,
    useDirectOverlayPosition: Boolean = false
) {
    if (isPanelExpanded) return

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val maxHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val handleHeightPx = with(androidx.compose.ui.platform.LocalDensity.current) {
            config.handleHeightDp.dp.toPx()
        }
        val yOffset = if (useDirectOverlayPosition) {
            ((maxHeightPx - handleHeightPx) / 2f).roundToInt().coerceAtLeast(0)
        } else {
            ((maxHeightPx - handleHeightPx) * config.verticalPositionFraction)
                .roundToInt()
                .coerceAtLeast(0)
        }

        var accumulatedDrag by remember { mutableFloatStateOf(0f) }
        val isLeft = config.edgeSide == EdgeSide.LEFT
        val pillColor = if (config.themeStyle == PanelThemeStyle.FROST_LIGHT) {
            Color(0xFF0077B6)
        } else {
            CyanElectric
        }

        // 48dp accessible hit zone wrapped around the slim visual handle
        Box(
            modifier = Modifier
                .align(if (isLeft) Alignment.TopStart else Alignment.TopEnd)
                .offset { IntOffset(0, yOffset) }
                .width(34.dp)
                .height(config.handleHeightDp.dp.coerceAtLeast(48.dp))
                .testTag("edge_swipe_handle")
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onOpenPanel
                )
                .pointerInput(config.edgeSide) {
                    detectHorizontalDragGestures(
                        onDragStart = { accumulatedDrag = 0f },
                        onHorizontalDrag = { _, dragAmount ->
                            accumulatedDrag += dragAmount
                            val triggered = if (isLeft) accumulatedDrag > 26f else accumulatedDrag < -26f
                            if (triggered) {
                                accumulatedDrag = 0f
                                onOpenPanel()
                            }
                        }
                    )
                },
            contentAlignment = if (isLeft) Alignment.CenterStart else Alignment.CenterEnd
        ) {
            val pillShape = if (isLeft) {
                RoundedCornerShape(topEnd = 10.dp, bottomEnd = 10.dp)
            } else {
                RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp)
            }

            Box(
                modifier = Modifier
                    .padding(horizontal = 2.dp)
                    .width(config.handleWidthDp.dp)
                    .height(config.handleHeightDp.dp)
                    .then(
                        if (config.handleGlow) {
                            Modifier.shadow(
                                elevation = 10.dp,
                                shape = pillShape,
                                ambientColor = pillColor,
                                spotColor = pillColor
                            )
                        } else Modifier
                    )
                    .clip(pillShape)
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                IndigoNeon.copy(alpha = config.handleOpacity),
                                pillColor.copy(alpha = config.handleOpacity),
                                IndigoNeon.copy(alpha = config.handleOpacity)
                            )
                        )
                    )
            )
        }
    }
}

@Composable
fun SmartPanelOverlay(
    isExpanded: Boolean,
    config: SmartEdgeConfig,
    telemetry: SystemTelemetry,
    pinnedApps: List<InstalledAppInfo>,
    suggestedApps: List<InstalledAppInfo>,
    isFlashlightOn: Boolean,
    isDndActive: Boolean,
    onDismiss: () -> Unit,
    onToolClick: (PanelToolType) -> Unit,
    onAppClick: (InstalledAppInfo) -> Unit,
    onBoostClick: () -> Unit,
    onMediaPrev: () -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onOpenCustomize: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (isExpanded) {
        BackHandler(onBack = onDismiss)
    }

    val colors = rememberPanelColors(config.themeStyle)
    val isLeft = config.edgeSide == EdgeSide.LEFT

    Box(modifier = modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = isExpanded,
            enter = fadeIn(spring(stiffness = Spring.StiffnessMedium)),
            exit = fadeOut(spring(stiffness = Spring.StiffnessMedium))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.42f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
            )
        }

        AnimatedVisibility(
            visible = isExpanded,
            modifier = Modifier
                .align(if (isLeft) Alignment.CenterStart else Alignment.CenterEnd)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 14.dp),
            enter = slideInHorizontally(
                animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
                initialOffsetX = { fullWidth -> if (isLeft) -fullWidth - 40 else fullWidth + 40 }
            ) + fadeIn(),
            exit = slideOutHorizontally(
                animationSpec = spring(stiffness = Spring.StiffnessMedium),
                targetOffsetX = { fullWidth -> if (isLeft) -fullWidth - 40 else fullWidth + 40 }
            ) + fadeOut()
        ) {
            val panelWidth = if (config.layoutStyle == PanelLayoutStyle.CLASSIC_STRIP) 152.dp else 284.dp
            Surface(
                modifier = Modifier
                    .width(panelWidth)
                    .heightIn(max = 640.dp)
                    .testTag("smart_panel_drawer"),
                shape = RoundedCornerShape(28.dp),
                color = colors.container,
                border = BorderStroke(1.2.dp, colors.borderBrush),
                tonalElevation = 12.dp,
                shadowElevation = 20.dp
            ) {
                if (config.layoutStyle == PanelLayoutStyle.CLASSIC_STRIP) {
                    ClassicStripPanelContent(
                        config = config,
                        colors = colors,
                        telemetry = telemetry,
                        pinnedApps = pinnedApps,
                        suggestedApps = suggestedApps,
                        isFlashlightOn = isFlashlightOn,
                        isDndActive = isDndActive,
                        onDismiss = onDismiss,
                        onToolClick = onToolClick,
                        onAppClick = onAppClick,
                        onBoostClick = onBoostClick,
                        onOpenCustomize = onOpenCustomize
                    )
                } else {
                    BentoDockPanelContent(
                        config = config,
                        colors = colors,
                        telemetry = telemetry,
                        pinnedApps = pinnedApps,
                        suggestedApps = suggestedApps,
                        isFlashlightOn = isFlashlightOn,
                        isDndActive = isDndActive,
                        onDismiss = onDismiss,
                        onToolClick = onToolClick,
                        onAppClick = onAppClick,
                        onBoostClick = onBoostClick,
                        onMediaPrev = onMediaPrev,
                        onMediaPlayPause = onMediaPlayPause,
                        onMediaNext = onMediaNext,
                        onOpenCustomize = onOpenCustomize
                    )
                }
            }
        }
    }
}

@Composable
private fun ClassicStripPanelContent(
    config: SmartEdgeConfig,
    colors: PanelColors,
    telemetry: SystemTelemetry,
    pinnedApps: List<InstalledAppInfo>,
    suggestedApps: List<InstalledAppInfo>,
    isFlashlightOn: Boolean,
    isDndActive: Boolean,
    onDismiss: () -> Unit,
    onToolClick: (PanelToolType) -> Unit,
    onAppClick: (InstalledAppInfo) -> Unit,
    onBoostClick: () -> Unit,
    onOpenCustomize: (() -> Unit)?
) {
    Column(
        modifier = Modifier
            .padding(horizontal = 10.dp, vertical = 12.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "SmartEdge",
                style = MaterialTheme.typography.labelLarge,
                color = colors.accent,
                fontWeight = FontWeight.Bold
            )
            Row {
                if (onOpenCustomize != null) {
                    IconButton(
                        onClick = {
                            onDismiss()
                            onOpenCustomize()
                        },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Personalizar panel",
                            tint = colors.contentSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(30.dp).testTag("panel_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Cerrar panel",
                        tint = colors.contentSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // Compact 2-column tools grid
        val tools = config.activeOrderedTools
        tools.chunked(2).forEach { rowTools ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowTools.forEach { tool ->
                    val isActive = (tool == PanelToolType.FLASHLIGHT && isFlashlightOn) ||
                        (tool == PanelToolType.FOCUS_GAME && isDndActive)
                    PanelToolTile(
                        tool = tool,
                        isActive = isActive,
                        isFlashlightOn = isFlashlightOn,
                        colors = colors,
                        onClick = { onToolClick(tool) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (rowTools.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        HorizontalDivider(color = colors.contentSecondary.copy(alpha = 0.18f))

        // Pinned Apps
        Text(
            text = "Apps rápidas",
            style = MaterialTheme.typography.labelSmall,
            color = colors.contentSecondary,
            modifier = Modifier.fillMaxWidth()
        )

        if (pinnedApps.isEmpty()) {
            Text(
                text = "Ancla apps en la pestaña Herramientas",
                style = MaterialTheme.typography.bodySmall,
                color = colors.contentSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(vertical = 6.dp)
            )
        } else {
            pinnedApps.chunked(2).forEach { rowApps ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowApps.forEach { app ->
                        PanelAppTile(
                            app = app,
                            colors = colors,
                            onClick = { onAppClick(app) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (rowApps.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        if (suggestedApps.isNotEmpty()) {
            Text(
                text = "Sugeridas",
                style = MaterialTheme.typography.labelSmall,
                color = colors.accent.copy(alpha = 0.9f),
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                suggestedApps.take(3).forEach { app ->
                    PanelMiniAppIcon(
                        app = app,
                        colors = colors,
                        onClick = { onAppClick(app) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Bottom RAM Pill
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onBoostClick),
            color = colors.tileSurface,
            shape = RoundedCornerShape(14.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Memory,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${telemetry.usedRamPercent}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.contentPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (telemetry.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                        contentDescription = null,
                        tint = EmeraldActive,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "${telemetry.batteryPercent}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.contentPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun BentoDockPanelContent(
    config: SmartEdgeConfig,
    colors: PanelColors,
    telemetry: SystemTelemetry,
    pinnedApps: List<InstalledAppInfo>,
    suggestedApps: List<InstalledAppInfo>,
    isFlashlightOn: Boolean,
    isDndActive: Boolean,
    onDismiss: () -> Unit,
    onToolClick: (PanelToolType) -> Unit,
    onAppClick: (InstalledAppInfo) -> Unit,
    onBoostClick: () -> Unit,
    onMediaPrev: () -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onOpenCustomize: (() -> Unit)?
) {
    Column(
        modifier = Modifier
            .padding(14.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "SmartEdge Bento",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.accent,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (config.multiWindowLaunch) "Modo Ventana Múltiple" else "Acceso Instantáneo",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.contentSecondary
                )
            }
            Row {
                if (onOpenCustomize != null) {
                    IconButton(
                        onClick = {
                            onDismiss()
                            onOpenCustomize()
                        },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Editar panel",
                            tint = colors.contentSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(34.dp).testTag("panel_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Cerrar panel",
                        tint = colors.contentSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Telemetry + Media Bento Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onBoostClick),
                color = colors.tileSurface,
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "RAM ${telemetry.usedRamPercent}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.contentPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${telemetry.batteryPercent}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldActive
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { (telemetry.usedRamPercent / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(CircleShape),
                        color = colors.accent,
                        trackColor = colors.contentSecondary.copy(alpha = 0.2f)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Toca para optimizar",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.contentSecondary
                    )
                }
            }

            Surface(
                modifier = Modifier.weight(1f),
                color = colors.tileSurface,
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Multimedia",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.contentSecondary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onMediaPrev, modifier = Modifier.size(28.dp)) {
                            Icon(
                                Icons.Rounded.SkipPrevious,
                                contentDescription = "Anterior",
                                tint = colors.contentPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(onClick = onMediaPlayPause, modifier = Modifier.size(32.dp)) {
                            Icon(
                                Icons.Rounded.PlayArrow,
                                contentDescription = "Reproducir o pausar",
                                tint = colors.accent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        IconButton(onClick = onMediaNext, modifier = Modifier.size(28.dp)) {
                            Icon(
                                Icons.Rounded.SkipNext,
                                contentDescription = "Siguiente",
                                tint = colors.contentPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // 3-column Tools Grid
        val tools = config.activeOrderedTools
        tools.chunked(3).forEach { rowTools ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowTools.forEach { tool ->
                    val isActive = (tool == PanelToolType.FLASHLIGHT && isFlashlightOn) ||
                        (tool == PanelToolType.FOCUS_GAME && isDndActive)
                    PanelToolTile(
                        tool = tool,
                        isActive = isActive,
                        isFlashlightOn = isFlashlightOn,
                        colors = colors,
                        onClick = { onToolClick(tool) },
                        modifier = Modifier.weight(1f)
                    )
                }
                repeat(3 - rowTools.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        HorizontalDivider(color = colors.contentSecondary.copy(alpha = 0.18f))

        // Apps Dock (4 per row)
        Text(
            text = "Apps Ancladas",
            style = MaterialTheme.typography.labelMedium,
            color = colors.contentSecondary
        )

        if (pinnedApps.isEmpty()) {
            Text(
                text = "Sin apps ancladas aún",
                style = MaterialTheme.typography.bodySmall,
                color = colors.contentSecondary
            )
        } else {
            pinnedApps.chunked(4).forEach { rowApps ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowApps.forEach { app ->
                        PanelAppTile(
                            app = app,
                            colors = colors,
                            onClick = { onAppClick(app) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(4 - rowApps.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        if (suggestedApps.isNotEmpty()) {
            Text(
                text = "Sugeridas para ti",
                style = MaterialTheme.typography.labelSmall,
                color = colors.accent
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                suggestedApps.forEach { app ->
                    PanelAppTile(
                        app = app,
                        colors = colors,
                        onClick = { onAppClick(app) },
                        modifier = Modifier.weight(1f)
                    )
                }
                repeat((3 - suggestedApps.size).coerceAtLeast(0)) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun PanelToolTile(
    tool: PanelToolType,
    isActive: Boolean,
    isFlashlightOn: Boolean,
    colors: PanelColors,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(60.dp)
            .clip(RoundedCornerShape(16.dp))
            .testTag("panel_tool_${tool.id}")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (isActive) colors.activeTileSurface else colors.tileSurface,
        border = if (isActive) BorderStroke(1.dp, colors.accent) else null
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = toolIcon(tool, isFlashlightOn),
                contentDescription = tool.title,
                tint = if (isActive) colors.accent else colors.contentPrimary,
                modifier = Modifier.size(21.dp)
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = tool.shortLabel,
                style = MaterialTheme.typography.labelSmall,
                color = if (isActive) colors.accent else colors.contentSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun PanelAppTile(
    app: InstalledAppInfo,
    colors: PanelColors,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.tileSurface),
            contentAlignment = Alignment.Center
        ) {
            if (app.iconBitmap != null) {
                Image(
                    bitmap = app.iconBitmap,
                    contentDescription = app.label,
                    modifier = Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)),
                    contentScale = ContentScale.Crop
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Apps,
                    contentDescription = app.label,
                    tint = colors.accent,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = app.label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
            color = colors.contentPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun PanelMiniAppIcon(
    app: InstalledAppInfo,
    colors: PanelColors,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(colors.tileSurface)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (app.iconBitmap != null) {
            Image(
                bitmap = app.iconBitmap,
                contentDescription = app.label,
                modifier = Modifier.size(26.dp).clip(RoundedCornerShape(8.dp))
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Apps,
                contentDescription = app.label,
                tint = colors.accent,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
