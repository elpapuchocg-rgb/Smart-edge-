package com.example

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.View
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.PanelLayoutStyle
import com.example.data.PanelThemeStyle
import com.example.ui.SmartEdgeViewModel
import com.example.ui.panel.EdgeSwipeHandle
import com.example.ui.panel.FloatingMiniWindowHost
import com.example.ui.panel.SmartPanelOverlay
import com.example.ui.screens.AppearanceScreen
import com.example.ui.screens.LiveStudioScreen
import com.example.ui.screens.ToolsAndAppsScreen
import com.example.ui.theme.SmartEdgeTheme

enum class StudioTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    LIVE("En Vivo", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
    TOOLS("Herramientas", Icons.Rounded.Tune, Icons.Outlined.Tune),
    APPEARANCE("Diseño", Icons.Rounded.Palette, Icons.Outlined.Palette)
}

class MainActivity : ComponentActivity() {

    private val viewModel: SmartEdgeViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val config by viewModel.config.collectAsStateWithLifecycle()
            val isDark = when (config.themeStyle) {
                PanelThemeStyle.FROST_LIGHT -> false
                PanelThemeStyle.OBSIDIAN_GLASS, PanelThemeStyle.CYBER_NEON -> true
                PanelThemeStyle.DYNAMIC_YOU -> androidx.compose.foundation.isSystemInDarkTheme()
            }
            val dynamicColor = config.themeStyle == PanelThemeStyle.DYNAMIC_YOU

            LaunchedEffect(config.keepScreenOn) {
                if (config.keepScreenOn) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            SmartEdgeTheme(darkTheme = isDark, dynamicColor = dynamicColor) {
                SmartEdgeAppRoot(
                    viewModel = viewModel,
                    onApplyWindowBrightness = { fraction ->
                        val lp = window.attributes
                        lp.screenBrightness = fraction.coerceIn(0.05f, 1f)
                        window.attributes = lp
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshPermissionsAndHardware()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartEdgeAppRoot(
    viewModel: SmartEdgeViewModel,
    onApplyWindowBrightness: (Float) -> Unit
) {
    val config by viewModel.config.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val pinnedApps by viewModel.pinnedApps.collectAsStateWithLifecycle()
    val suggestedApps by viewModel.suggestedApps.collectAsStateWithLifecycle()
    val isPanelExpanded by viewModel.isPanelExpanded.collectAsStateWithLifecycle()
    val activeMiniWindow by viewModel.activeMiniWindow.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val isFlashlightOn by viewModel.isFlashlightOn.collectAsStateWithLifecycle()
    val mediaVolume by viewModel.mediaVolume.collectAsStateWithLifecycle()
    val ringVolume by viewModel.ringVolume.collectAsStateWithLifecycle()
    val alarmVolume by viewModel.alarmVolume.collectAsStateWithLifecycle()
    val ringerMode by viewModel.ringerMode.collectAsStateWithLifecycle()
    val brightnessFraction by viewModel.brightnessFraction.collectAsStateWithLifecycle()
    val isDndActive by viewModel.isDndActive.collectAsStateWithLifecycle()
    val hasOverlayPermission by viewModel.hasOverlayPermission.collectAsStateWithLifecycle()
    val quickNote by viewModel.quickNote.collectAsStateWithLifecycle()
    val clipboardHistory by viewModel.clipboardHistory.collectAsStateWithLifecycle()
    val calculatorState by viewModel.calculatorState.collectAsStateWithLifecycle()
    val timerState by viewModel.timerState.collectAsStateWithLifecycle()
    val capturedBitmap by viewModel.capturedBitmap.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(StudioTab.LIVE) }
    val snackbarHostState = remember { SnackbarHostState() }
    val rootView = LocalView.current

    if (currentTab != StudioTab.LIVE && !isPanelExpanded && activeMiniWindow == null) {
        BackHandler { currentTab = StudioTab.LIVE }
    }

    LaunchedEffect(Unit) {
        viewModel.uiMessages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.requestScreenCapture.collect {
            captureViewBitmap(rootView) { bitmap ->
                viewModel.onScreenBitmapCaptured(bitmap)
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 640.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = when (currentTab) {
                                StudioTab.LIVE -> "SmartEdge Studio"
                                StudioTab.TOOLS -> "Herramientas y Apps"
                                StudioTab.APPEARANCE -> "Diseño del Borde"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        StudioTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        StudioTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (currentTab) {
                        StudioTab.LIVE -> LiveStudioScreen(
                            config = config,
                            telemetry = telemetry,
                            pinnedApps = pinnedApps,
                            hasOverlayPermission = hasOverlayPermission,
                            onOpenPanel = { viewModel.openPanel() },
                            onToggleLayoutStyle = {
                                val next = if (config.layoutStyle == PanelLayoutStyle.CLASSIC_STRIP) {
                                    PanelLayoutStyle.BENTO_DOCK
                                } else {
                                    PanelLayoutStyle.CLASSIC_STRIP
                                }
                                viewModel.setLayoutStyle(next)
                            },
                            onToggleGlobalOverlay = { viewModel.setGlobalOverlayEnabled(it) },
                            onOpenOverlayPermission = { viewModel.deviceControl.openOverlayPermissionSettings() },
                            onOpenMiniWindow = { viewModel.openMiniWindow(it) },
                            onTriggerScreenshot = {
                                captureViewBitmap(rootView) { bmp ->
                                    viewModel.onScreenBitmapCaptured(bmp)
                                }
                            },
                            onBoostMemory = { viewModel.runMemoryBoost() },
                            onLaunchApp = { viewModel.launchApp(it) },
                            onNavigateToAppsTab = { currentTab = StudioTab.TOOLS }
                        )
                        StudioTab.TOOLS -> ToolsAndAppsScreen(
                            config = config,
                            installedApps = installedApps,
                            isFlashlightOn = isFlashlightOn,
                            onToggleTool = { viewModel.toggleToolEnabled(it) },
                            onMoveToolUp = { viewModel.moveToolUp(it) },
                            onMoveToolDown = { viewModel.moveToolDown(it) },
                            onTogglePinnedApp = { viewModel.togglePinnedApp(it) },
                            onToggleSuggestedApps = { viewModel.setShowSuggestedApps(it) },
                            onToggleMultiWindow = { viewModel.setMultiWindowLaunch(it) }
                        )
                        StudioTab.APPEARANCE -> AppearanceScreen(
                            config = config,
                            onEdgeSideChange = { viewModel.setEdgeSide(it) },
                            onVerticalPositionChange = { viewModel.setVerticalPosition(it) },
                            onHandleHeightChange = { viewModel.setHandleHeight(it) },
                            onHandleWidthChange = { viewModel.setHandleWidth(it) },
                            onHandleOpacityChange = { viewModel.setHandleOpacity(it) },
                            onHandleGlowChange = { viewModel.setHandleGlow(it) },
                            onHapticChange = { viewModel.setHapticFeedback(it) },
                            onAutoCollapseChange = { viewModel.setAutoCollapse(it) },
                            onKeepScreenOnChange = { viewModel.setKeepScreenOn(it) },
                            onThemeStyleChange = { viewModel.setThemeStyle(it) },
                            onLayoutStyleChange = { viewModel.setLayoutStyle(it) }
                        )
                    }
                }
            }
        }

        // In-App Live Edge Handle + Smart Panel + Draggable Floating Mini-Windows
        EdgeSwipeHandle(
            config = config,
            isPanelExpanded = isPanelExpanded || activeMiniWindow != null,
            onOpenPanel = { viewModel.openPanel() }
        )

        SmartPanelOverlay(
            isExpanded = isPanelExpanded,
            config = config,
            telemetry = telemetry,
            pinnedApps = pinnedApps,
            suggestedApps = suggestedApps,
            isFlashlightOn = isFlashlightOn,
            isDndActive = isDndActive,
            onDismiss = { viewModel.closePanel() },
            onToolClick = { viewModel.onToolClicked(it) },
            onAppClick = { viewModel.launchApp(it) },
            onBoostClick = { viewModel.runMemoryBoost() },
            onMediaPrev = { viewModel.sendMediaPrev() },
            onMediaPlayPause = { viewModel.sendMediaPlayPause() },
            onMediaNext = { viewModel.sendMediaNext() },
            onOpenCustomize = { currentTab = StudioTab.APPEARANCE }
        )

        FloatingMiniWindowHost(
            activeWindow = activeMiniWindow,
            config = config,
            calculatorState = calculatorState,
            quickNoteText = quickNote,
            timerState = timerState,
            telemetry = telemetry,
            clipboardHistory = clipboardHistory,
            mediaVolume = mediaVolume,
            ringVolume = ringVolume,
            alarmVolume = alarmVolume,
            ringerMode = ringerMode,
            brightnessFraction = brightnessFraction,
            isDndActive = isDndActive,
            capturedBitmap = capturedBitmap,
            canWriteSystemSettings = viewModel.deviceControl.canWriteSystemSettings(),
            onClose = { viewModel.closeMiniWindow() },
            onCalcKey = { viewModel.onCalcKey(it) },
            onCopyText = { viewModel.copySnippet(it) },
            onNoteChange = { viewModel.saveQuickNote(it) },
            onStopwatchModeChange = { viewModel.setStopwatchMode(it) },
            onSelectCountdownPreset = { viewModel.setCountdownPreset(it) },
            onToggleCountdown = { viewModel.toggleCountdown() },
            onToggleStopwatch = { viewModel.toggleStopwatch() },
            onLapStopwatch = { viewModel.lapStopwatch() },
            onResetStopwatch = { viewModel.resetStopwatch() },
            onMediaVolumeChange = { viewModel.updateMediaVolume(it) },
            onRingVolumeChange = { viewModel.updateRingVolume(it) },
            onAlarmVolumeChange = { viewModel.updateAlarmVolume(it) },
            onCycleRinger = { viewModel.cycleRingerMode() },
            onMediaPrev = { viewModel.sendMediaPrev() },
            onMediaPlayPause = { viewModel.sendMediaPlayPause() },
            onMediaNext = { viewModel.sendMediaNext() },
            onBrightnessChange = {
                viewModel.updateBrightness(it)
                onApplyWindowBrightness(it)
            },
            onKeepScreenOnChange = { viewModel.setKeepScreenOn(it) },
            onOpenWriteSettings = { viewModel.deviceControl.openWriteSettingsPermission() },
            onBoostMemory = { viewModel.runMemoryBoost() },
            onToggleDnd = { viewModel.toggleDnd() },
            onClearClipboard = { viewModel.clearClipboardHistory() },
            onSaveAnnotatedBitmap = { viewModel.saveAnnotatedBitmap(it) }
        )
    }
}

private fun captureViewBitmap(view: View, onCaptured: (Bitmap) -> Unit) {
    val width = view.width.coerceAtLeast(1)
    val height = view.height.coerceAtLeast(1)
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val activity = view.context as? ComponentActivity
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && activity != null) {
        runCatching {
            PixelCopy.request(
                activity.window,
                bitmap,
                { result ->
                    if (result == PixelCopy.SUCCESS) {
                        onCaptured(bitmap)
                    } else {
                        val canvas = Canvas(bitmap)
                        view.draw(canvas)
                        onCaptured(bitmap)
                    }
                },
                Handler(Looper.getMainLooper())
            )
            return
        }
    }
    val canvas = Canvas(bitmap)
    view.draw(canvas)
    onCaptured(bitmap)
}
