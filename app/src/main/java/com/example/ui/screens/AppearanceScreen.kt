package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.EdgeSide
import com.example.data.PanelLayoutStyle
import com.example.data.PanelThemeStyle
import com.example.data.SmartEdgeConfig
import com.example.ui.panel.rememberPanelColors
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.IndigoNeon
import kotlin.math.roundToInt

@Composable
fun AppearanceScreen(
    config: SmartEdgeConfig,
    onEdgeSideChange: (EdgeSide) -> Unit,
    onVerticalPositionChange: (Float) -> Unit,
    onHandleHeightChange: (Float) -> Unit,
    onHandleWidthChange: (Float) -> Unit,
    onHandleOpacityChange: (Float) -> Unit,
    onHandleGlowChange: (Boolean) -> Unit,
    onHapticChange: (Boolean) -> Unit,
    onAutoCollapseChange: (Boolean) -> Unit,
    onKeepScreenOnChange: (Boolean) -> Unit,
    onThemeStyleChange: (PanelThemeStyle) -> Unit,
    onLayoutStyleChange: (PanelLayoutStyle) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Live Edge Handle Mockup Preview
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Miniature Phone Mockup
                        BoxWithConstraints(
                            modifier = Modifier
                                .width(108.dp)
                                .height(190.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color(0xFF0A0F1D))
                                .border(2.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
                        ) {
                            val totalH = constraints.maxHeight.toFloat()
                            val miniPillH = (config.handleHeightDp * 0.45f).dp
                            val pillPx = with(androidx.compose.ui.platform.LocalDensity.current) { miniPillH.toPx() }
                            val yOff = ((totalH - pillPx) * config.verticalPositionFraction).roundToInt().coerceAtLeast(0)
                            val isLeft = config.edgeSide == EdgeSide.LEFT

                            // Notch
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 6.dp)
                                    .width(28.dp)
                                    .height(5.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF1F2B44))
                            )

                            // Miniature Handle
                            Box(
                                modifier = Modifier
                                    .align(if (isLeft) Alignment.TopStart else Alignment.TopEnd)
                                    .offset { IntOffset(0, yOff) }
                                    .width((config.handleWidthDp * 0.7f).coerceAtLeast(3f).dp)
                                    .height(miniPillH)
                                    .then(
                                        if (config.handleGlow) {
                                            Modifier.shadow(8.dp, CircleShape, ambientColor = CyanElectric, spotColor = CyanElectric)
                                        } else Modifier
                                    )
                                    .clip(CircleShape)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                IndigoNeon.copy(alpha = config.handleOpacity),
                                                CyanElectric.copy(alpha = config.handleOpacity)
                                            )
                                        )
                                    )
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Pestaña del Borde", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Ajusta en qué lateral aparece la barra y su tamaño exacto para deslizarla con comodidad.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                EdgeSide.entries.forEachIndexed { idx, side ->
                                    SegmentedButton(
                                        selected = config.edgeSide == side,
                                        onClick = { onEdgeSideChange(side) },
                                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = 2),
                                        modifier = Modifier.testTag("edge_side_${side.name.lowercase()}")
                                    ) {
                                        Text(side.label)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Edge Sliders
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LabeledSlider(
                            label = "Posición vertical (${(config.verticalPositionFraction * 100).roundToInt()}%)",
                            value = config.verticalPositionFraction,
                            range = 0.15f..0.85f,
                            onValueChange = onVerticalPositionChange
                        )
                        LabeledSlider(
                            label = "Longitud de pestaña (${config.handleHeightDp.roundToInt()} dp)",
                            value = config.handleHeightDp,
                            range = 48f..160f,
                            onValueChange = onHandleHeightChange
                        )
                        LabeledSlider(
                            label = "Grosor (${config.handleWidthDp.roundToInt()} dp)",
                            value = config.handleWidthDp,
                            range = 4f..14f,
                            onValueChange = onHandleWidthChange
                        )
                        LabeledSlider(
                            label = "Opacidad (${(config.handleOpacity * 100).roundToInt()}%)",
                            value = config.handleOpacity,
                            range = 0.2f..1.0f,
                            onValueChange = onHandleOpacityChange
                        )
                    }
                }
            }

            // Panel Layout Format
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Formato del Panel", style = MaterialTheme.typography.titleMedium)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            PanelLayoutStyle.entries.forEach { layout ->
                                val selected = config.layoutStyle == layout
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(16.dp))
                                        .testTag("layout_${layout.name.lowercase()}")
                                        .clickable { onLayoutStyleChange(layout) },
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = layout.label,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(
                                            text = layout.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Panel Theme Style
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Estilo Visual del Panel", style = MaterialTheme.typography.titleMedium)
                        PanelThemeStyle.entries.chunked(2).forEach { rowStyles ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowStyles.forEach { style ->
                                    val selected = config.themeStyle == style
                                    val previewColors = rememberPanelColors(style)
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(16.dp))
                                            .testTag("theme_${style.name.lowercase()}")
                                            .clickable { onThemeStyleChange(style) },
                                        color = previewColors.container,
                                        border = BorderStroke(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) previewColors.accent else MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        shape = RoundedCornerShape(16.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(10.dp)
                                                        .clip(CircleShape)
                                                        .background(previewColors.accent)
                                                )
                                                Text(
                                                    text = style.label,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = previewColors.contentPrimary,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = style.subtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = previewColors.contentSecondary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Behavior Switches
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Comportamiento", style = MaterialTheme.typography.titleMedium)
                        BehaviorRow(
                            title = "Brillo neón en la pestaña",
                            subtitle = "Resalta el borde con un halo sutil luminoso",
                            checked = config.handleGlow,
                            onCheckedChange = onHandleGlowChange
                        )
                        BehaviorRow(
                            title = "Vibración háptica",
                            subtitle = "Pequeño pulso táctil al deslizar o pulsar herramientas",
                            checked = config.hapticFeedback,
                            onCheckedChange = onHapticChange
                        )
                        BehaviorRow(
                            title = "Auto-ocultar al abrir app",
                            subtitle = "Cierra el panel automáticamente tras lanzar una app",
                            checked = config.autoCollapseOnLaunch,
                            onCheckedChange = onAutoCollapseChange
                        )
                        BehaviorRow(
                            title = "Mantener pantalla activa",
                            subtitle = "Evita que la pantalla se apague dentro del estudio",
                            checked = config.keepScreenOn,
                            onCheckedChange = onKeepScreenOnChange
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Text(text = label, style = MaterialTheme.typography.labelLarge)
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range
        )
    }
}

@Composable
private fun BehaviorRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
