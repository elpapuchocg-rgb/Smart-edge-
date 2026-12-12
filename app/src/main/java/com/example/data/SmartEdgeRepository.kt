package com.example.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private val Context.smartEdgeDataStore: DataStore<Preferences> by preferencesDataStore(name = "smart_edge_prefs")

class SmartEdgeRepository(private val context: Context) {

    private object Keys {
        val EDGE_SIDE = stringPreferencesKey("edge_side")
        val VERTICAL_POS = floatPreferencesKey("vertical_pos")
        val HANDLE_HEIGHT = floatPreferencesKey("handle_height")
        val HANDLE_WIDTH = floatPreferencesKey("handle_width")
        val HANDLE_OPACITY = floatPreferencesKey("handle_opacity")
        val HANDLE_GLOW = booleanPreferencesKey("handle_glow")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val AUTO_COLLAPSE = booleanPreferencesKey("auto_collapse")
        val MULTI_WINDOW = booleanPreferencesKey("multi_window")
        val SHOW_SUGGESTED = booleanPreferencesKey("show_suggested")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val GLOBAL_OVERLAY = booleanPreferencesKey("global_overlay")
        val THEME_STYLE = stringPreferencesKey("theme_style")
        val LAYOUT_STYLE = stringPreferencesKey("layout_style")
        val TOOL_ORDER = stringPreferencesKey("tool_order")
        val ENABLED_TOOLS = stringPreferencesKey("enabled_tools")
        val PINNED_APPS = stringPreferencesKey("pinned_apps")
        val QUICK_NOTE = stringPreferencesKey("quick_note")
        val CLIPBOARD_HISTORY = stringPreferencesKey("clipboard_history")
        val LAUNCH_COUNTS = stringPreferencesKey("launch_counts")
    }

    val configFlow: Flow<SmartEdgeConfig> = context.smartEdgeDataStore.data.map { prefs ->
        val edgeSide = prefs[Keys.EDGE_SIDE]?.let {
            runCatching { EdgeSide.valueOf(it) }.getOrNull()
        } ?: EdgeSide.RIGHT

        val themeStyle = prefs[Keys.THEME_STYLE]?.let {
            runCatching { PanelThemeStyle.valueOf(it) }.getOrNull()
        } ?: PanelThemeStyle.OBSIDIAN_GLASS

        val layoutStyle = prefs[Keys.LAYOUT_STYLE]?.let {
            runCatching { PanelLayoutStyle.valueOf(it) }.getOrNull()
        } ?: PanelLayoutStyle.CLASSIC_STRIP

        val toolOrderIds = decodeStringList(prefs[Keys.TOOL_ORDER])
        val parsedOrder = if (toolOrderIds.isNotEmpty()) {
            val mapped = toolOrderIds.mapNotNull { PanelToolType.fromId(it) }
            val missing = PanelToolType.entries.filter { it !in mapped }
            mapped + missing
        } else {
            PanelToolType.defaultOrder
        }

        val enabledIds = prefs[Keys.ENABLED_TOOLS]?.let { raw ->
            decodeStringList(raw).toSet()
        } ?: PanelToolType.defaultEnabledIds.toSet()

        val pinnedPackages = decodeStringList(prefs[Keys.PINNED_APPS])

        SmartEdgeConfig(
            edgeSide = edgeSide,
            verticalPositionFraction = (prefs[Keys.VERTICAL_POS] ?: 0.45f).coerceIn(0.15f, 0.85f),
            handleHeightDp = (prefs[Keys.HANDLE_HEIGHT] ?: 96f).coerceIn(48f, 160f),
            handleWidthDp = (prefs[Keys.HANDLE_WIDTH] ?: 7f).coerceIn(4f, 14f),
            handleOpacity = (prefs[Keys.HANDLE_OPACITY] ?: 0.78f).coerceIn(0.2f, 1.0f),
            handleGlow = prefs[Keys.HANDLE_GLOW] ?: true,
            hapticFeedback = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
            autoCollapseOnLaunch = prefs[Keys.AUTO_COLLAPSE] ?: true,
            multiWindowLaunch = prefs[Keys.MULTI_WINDOW] ?: false,
            showSuggestedApps = prefs[Keys.SHOW_SUGGESTED] ?: true,
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: false,
            globalOverlayEnabled = prefs[Keys.GLOBAL_OVERLAY] ?: false,
            themeStyle = themeStyle,
            layoutStyle = layoutStyle,
            toolOrder = parsedOrder,
            enabledToolIds = enabledIds,
            pinnedPackageNames = pinnedPackages
        )
    }

    val quickNoteFlow: Flow<String> = context.smartEdgeDataStore.data.map { prefs ->
        prefs[Keys.QUICK_NOTE] ?: ""
    }

    val clipboardHistoryFlow: Flow<List<ClipboardSnippet>> = context.smartEdgeDataStore.data.map { prefs ->
        decodeClipboardHistory(prefs[Keys.CLIPBOARD_HISTORY])
    }

    val launchCountsFlow: Flow<Map<String, Int>> = context.smartEdgeDataStore.data.map { prefs ->
        decodeLaunchCounts(prefs[Keys.LAUNCH_COUNTS])
    }

    suspend fun updateConfig(transform: (SmartEdgeConfig) -> SmartEdgeConfig) {
        context.smartEdgeDataStore.edit { prefs ->
            val current = SmartEdgeConfig(
                edgeSide = prefs[Keys.EDGE_SIDE]?.let { runCatching { EdgeSide.valueOf(it) }.getOrNull() } ?: EdgeSide.RIGHT,
                verticalPositionFraction = prefs[Keys.VERTICAL_POS] ?: 0.45f,
                handleHeightDp = prefs[Keys.HANDLE_HEIGHT] ?: 96f,
                handleWidthDp = prefs[Keys.HANDLE_WIDTH] ?: 7f,
                handleOpacity = prefs[Keys.HANDLE_OPACITY] ?: 0.78f,
                handleGlow = prefs[Keys.HANDLE_GLOW] ?: true,
                hapticFeedback = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
                autoCollapseOnLaunch = prefs[Keys.AUTO_COLLAPSE] ?: true,
                multiWindowLaunch = prefs[Keys.MULTI_WINDOW] ?: false,
                showSuggestedApps = prefs[Keys.SHOW_SUGGESTED] ?: true,
                keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: false,
                globalOverlayEnabled = prefs[Keys.GLOBAL_OVERLAY] ?: false,
                themeStyle = prefs[Keys.THEME_STYLE]?.let { runCatching { PanelThemeStyle.valueOf(it) }.getOrNull() } ?: PanelThemeStyle.OBSIDIAN_GLASS,
                layoutStyle = prefs[Keys.LAYOUT_STYLE]?.let { runCatching { PanelLayoutStyle.valueOf(it) }.getOrNull() } ?: PanelLayoutStyle.CLASSIC_STRIP,
                toolOrder = decodeStringList(prefs[Keys.TOOL_ORDER]).mapNotNull { PanelToolType.fromId(it) }.ifEmpty { PanelToolType.defaultOrder },
                enabledToolIds = prefs[Keys.ENABLED_TOOLS]?.let { decodeStringList(it).toSet() } ?: PanelToolType.defaultEnabledIds.toSet(),
                pinnedPackageNames = decodeStringList(prefs[Keys.PINNED_APPS])
            )
            val updated = transform(current)
            prefs[Keys.EDGE_SIDE] = updated.edgeSide.name
            prefs[Keys.VERTICAL_POS] = updated.verticalPositionFraction
            prefs[Keys.HANDLE_HEIGHT] = updated.handleHeightDp
            prefs[Keys.HANDLE_WIDTH] = updated.handleWidthDp
            prefs[Keys.HANDLE_OPACITY] = updated.handleOpacity
            prefs[Keys.HANDLE_GLOW] = updated.handleGlow
            prefs[Keys.HAPTIC_FEEDBACK] = updated.hapticFeedback
            prefs[Keys.AUTO_COLLAPSE] = updated.autoCollapseOnLaunch
            prefs[Keys.MULTI_WINDOW] = updated.multiWindowLaunch
            prefs[Keys.SHOW_SUGGESTED] = updated.showSuggestedApps
            prefs[Keys.KEEP_SCREEN_ON] = updated.keepScreenOn
            prefs[Keys.GLOBAL_OVERLAY] = updated.globalOverlayEnabled
            prefs[Keys.THEME_STYLE] = updated.themeStyle.name
            prefs[Keys.LAYOUT_STYLE] = updated.layoutStyle.name
            prefs[Keys.TOOL_ORDER] = encodeStringList(updated.toolOrder.map { it.id })
            prefs[Keys.ENABLED_TOOLS] = encodeStringList(updated.enabledToolIds.toList())
            prefs[Keys.PINNED_APPS] = encodeStringList(updated.pinnedPackageNames)
        }
    }

    suspend fun saveQuickNote(note: String) {
        context.smartEdgeDataStore.edit { prefs ->
            prefs[Keys.QUICK_NOTE] = note
        }
    }

    suspend fun addClipboardSnippet(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        context.smartEdgeDataStore.edit { prefs ->
            val current = decodeClipboardHistory(prefs[Keys.CLIPBOARD_HISTORY])
                .filterNot { it.text == trimmed }
            val newList = (listOf(ClipboardSnippet(System.currentTimeMillis(), trimmed, System.currentTimeMillis())) + current)
                .take(15)
            prefs[Keys.CLIPBOARD_HISTORY] = encodeClipboardHistory(newList)
        }
    }

    suspend fun clearClipboardHistory() {
        context.smartEdgeDataStore.edit { prefs ->
            prefs[Keys.CLIPBOARD_HISTORY] = "[]"
        }
    }

    suspend fun incrementLaunchCount(packageName: String) {
        context.smartEdgeDataStore.edit { prefs ->
            val current = decodeLaunchCounts(prefs[Keys.LAUNCH_COUNTS]).toMutableMap()
            current[packageName] = (current[packageName] ?: 0) + 1
            prefs[Keys.LAUNCH_COUNTS] = encodeLaunchCounts(current)
        }
    }

    suspend fun seedDefaultPinnedAppsIfEmpty(availableApps: List<InstalledAppInfo>) {
        context.smartEdgeDataStore.edit { prefs ->
            if (prefs[Keys.PINNED_APPS] == null && availableApps.isNotEmpty()) {
                val defaults = availableApps.take(6).map { it.packageName }
                prefs[Keys.PINNED_APPS] = encodeStringList(defaults)
            }
        }
    }

    suspend fun loadInstalledApps(launchCounts: Map<String, Int>): List<InstalledAppInfo> =
        withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(mainIntent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(mainIntent, 0)
            }

            val selfPackage = context.packageName
            resolveInfos
                .asSequence()
                .mapNotNull { info ->
                    val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                    if (pkg == selfPackage) return@mapNotNull null
                    val label = info.loadLabel(pm)?.toString()?.trim().orEmpty().ifEmpty { pkg }
                    val icon = runCatching { drawableToImageBitmap(info.loadIcon(pm)) }.getOrNull()
                    InstalledAppInfo(
                        packageName = pkg,
                        label = label,
                        iconBitmap = icon,
                        launchCount = launchCounts[pkg] ?: 0
                    )
                }
                .distinctBy { it.packageName }
                .sortedBy { it.label.lowercase() }
                .toList()
        }

    private fun drawableToImageBitmap(drawable: Drawable, sizePx: Int = 96): ImageBitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            val bmp = drawable.bitmap
            if (bmp.width <= sizePx * 2 && bmp.height <= sizePx * 2) {
                return bmp.asImageBitmap()
            }
        }
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap.asImageBitmap()
    }

    private fun encodeStringList(list: List<String>): String {
        val array = JSONArray()
        list.forEach { array.put(it) }
        return array.toString()
    }

    private fun decodeStringList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val value = array.optString(i)
                    if (value.isNotEmpty()) add(value)
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeClipboardHistory(list: List<ClipboardSnippet>): String {
        val array = JSONArray()
        list.forEach { item ->
            val obj = JSONObject()
            obj.put("id", item.id)
            obj.put("text", item.text)
            obj.put("ts", item.timestampMillis)
            array.put(obj)
        }
        return array.toString()
    }

    private fun decodeClipboardHistory(raw: String?): List<ClipboardSnippet> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val text = obj.optString("text")
                    if (text.isNotBlank()) {
                        add(
                            ClipboardSnippet(
                                id = obj.optLong("id", i.toLong()),
                                text = text,
                                timestampMillis = obj.optLong("ts", 0L)
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeLaunchCounts(map: Map<String, Int>): String {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        return obj.toString()
    }

    private fun decodeLaunchCounts(raw: String?): Map<String, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val result = mutableMapOf<String, Int>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                result[k] = obj.optInt(k, 0)
            }
            result
        }.getOrDefault(emptyMap())
    }
}
