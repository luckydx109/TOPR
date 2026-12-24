package com.horizon.study.ui.screens

import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.horizon.study.data.AppSettings
import com.horizon.study.data.BarSeparationStyle
import com.horizon.study.data.CardTintMode
import com.horizon.study.data.GlassPreset
import com.horizon.study.data.HorizonRepository
import com.horizon.study.data.LiveBgStyle
import com.horizon.study.data.MotionStyle
import com.horizon.study.data.ThemeMode
import com.horizon.study.ui.components.Glass3DIconBadge
import com.horizon.study.ui.components.GlassCard
import com.horizon.study.ui.components.GlassIconButton
import com.horizon.study.ui.components.GlassPillButton
import com.horizon.study.ui.components.GlassSegmentedControl
import com.horizon.study.ui.components.LiveAnimatedBackground
import com.horizon.study.ui.components.OpticalBackdropSurface
import com.horizon.study.ui.components.drawOuterOnlyShadow
import com.horizon.study.ui.components.wateryPress
import com.horizon.study.ui.theme.HorizonAccents
import com.horizon.study.ui.theme.LocalGlassPalette
import com.horizon.study.ui.theme.LocalMotionConfig
import com.horizon.study.ui.theme.applyGlassPreset
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val BG_SWATCHES = listOf(
    Color(0xFF14211D), // Logo Graphite-Emerald
    Color(0xFF0E1815), // Logo Mid
    Color(0xFF090F0D), // Logo Deep
    Color(0xFF032017), // Deep Forest
    Color(0xFF0B1117), // Midnight Slate
    Color(0xFF111827), // Navy Ink
    Color(0xFF1A1423), // Plum Dusk
    Color(0xFF1E1712), // Espresso
    Color(0xFFF2F4F3), // Soft Silver Light
    Color(0xFFEEF7F3)  // Mint Cream Light
)

/**
 * Full-flexibility Appearance, Live Background & Optical Lens Studio.
 * - Master tick box ("Apply Section Bar style to all UI") unifies every card, button & icon!
 * - 4 soft professional Live Backgrounds (Aurora / Mesh / Waves / Bokeh) with ON/OFF, intensity & speed.
 * - Draggable Live Optical Lens Preview (real AGSL refraction on Android 13+).
 */
@Composable
fun AppearanceStudioScreen(
    settings: AppSettings,
    repository: HorizonRepository,
    onClose: () -> Unit
) {
    val palette = LocalGlassPalette.current
    var studioTab by remember { mutableIntStateOf(0) } // 0=Lens, 1=Depth, 2=Colors & Bg, 3=Motion
    var bgSlot by remember { mutableIntStateOf(0) } // 0=Top, 1=Mid, 2=Bottom
    var previewPop by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Minimal Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                onClick = onClose
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Appearance Studio",
                    color = palette.textPrimary,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp
                )
                Text(
                    text = "${settings.glassPreset.label} · ${if (settings.liveBgEnabled) settings.liveBgStyle.label else "Static"} · ${if (settings.syncBarToAllUi) "Unified" else "Custom"}",
                    color = palette.textTertiary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            GlassIconButton(
                icon = Icons.Rounded.Refresh,
                contentDescription = "Reset to Logo Default",
                onClick = { repository.updateSettings { applyGlassPreset(GlassPreset.LOGO_GRAPHITE, it) } }
            )
        }

        // Pinned Draggable LIVE Optical Lens Preview (shows live animated background!)
        LiveOpticalLensPreview(
            previewPop = previewPop,
            onTogglePop = { previewPop = !previewPop },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
        )

        Spacer(Modifier.height(10.dp))

        // Quick 1-Tap Preset Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GlassPreset.entries.forEach { preset ->
                val selected = settings.glassPreset == preset
                Box(
                    modifier = Modifier
                        .wateryPress(scaleDown = 0.90f) {
                            repository.updateSettings { applyGlassPreset(preset, it) }
                        }
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (selected) palette.accent else palette.surfaceGlassStrong)
                        .border(
                            1.dp,
                            if (selected) Color.White.copy(alpha = 0.45f) else palette.borderSubtle,
                            RoundedCornerShape(999.dp)
                        )
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = preset.label,
                        color = if (selected) Color.White else palette.textPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // 4 Clean Studio Tabs
        Box(modifier = Modifier.padding(horizontal = 18.dp)) {
            GlassSegmentedControl(
                options = listOf("Lens", "Depth", "Live Bg", "Motion"),
                selectedIndex = studioTab,
                onSelect = { studioTab = it }
            )
        }

        Spacer(Modifier.height(10.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (studioTab) {
                0 -> {
                    // MASTER TICK BOX: Sync Section Bar Settings to All Buttons, Icons & Boxes!
                    GlassCard(cornerRadius = 22.dp, padding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .wateryPress(scaleDown = 0.97f) {
                                    repository.updateSettings { it.copy(syncBarToAllUi = !it.syncBarToAllUi) }
                                },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = settings.syncBarToAllUi,
                                onCheckedChange = { checked ->
                                    repository.updateSettings { it.copy(syncBarToAllUi = checked) }
                                },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = palette.accent,
                                    uncheckedColor = palette.textTertiary,
                                    checkmarkColor = Color.White
                                )
                            )
                            Spacer(Modifier.width(6.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Apply Bar Style to All UI",
                                    color = palette.textPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (settings.syncBarToAllUi) {
                                        "On · Opacity, depth, glow & tint sync to every card, button & icon"
                                    } else {
                                        "Off · Customize bar, cards & icons separately"
                                    },
                                    color = palette.textTertiary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    // Optical Lens Controls
                    GlassCard(cornerRadius = 24.dp, padding = PaddingValues(16.dp)) {
                        StudioHeader(Icons.Rounded.Visibility, "Optical Lens (Light Bending)")
                        Spacer(Modifier.height(8.dp))
                        StudioSwitchRow(
                            title = "Glass Lens Refraction",
                            subtitle = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                "Real AGSL bending behind section bar"
                            } else {
                                "Soft glass rim & blur (AGSL needs Android 13+)"
                            },
                            checked = settings.lensEnabled,
                            onToggle = { on -> repository.updateSettings { it.copy(lensEnabled = on) } }
                        )
                        StudioSliderRow(
                            label = "Lens Bend Intensity",
                            valueText = "${(settings.lensBendStrength * 100).roundToInt()}%",
                            value = settings.lensBendStrength,
                            range = 0f..1f,
                            enabled = settings.lensEnabled,
                            onChange = { v -> repository.updateSettings { it.copy(lensBendStrength = v) } }
                        )
                        StudioSliderRow(
                            label = "Glass Thickness (Mota Kanch)",
                            valueText = "${(settings.glassThickness * 100).roundToInt()}%",
                            value = settings.glassThickness,
                            range = 0f..1f,
                            onChange = { v -> repository.updateSettings { it.copy(glassThickness = v) } }
                        )
                        StudioSliderRow(
                            label = "Chromatic Prism Edge",
                            valueText = "${(settings.chromaticDispersion * 100).roundToInt()}%",
                            value = settings.chromaticDispersion,
                            range = 0f..1f,
                            enabled = settings.lensEnabled,
                            onChange = { v -> repository.updateSettings { it.copy(chromaticDispersion = v) } }
                        )
                        StudioSliderRow(
                            label = "Lens Magnification",
                            valueText = String.format("%.2fx", settings.lensMagnification),
                            value = settings.lensMagnification,
                            range = 0.95f..1.20f,
                            enabled = settings.lensEnabled,
                            onChange = { v -> repository.updateSettings { it.copy(lensMagnification = v) } }
                        )
                        HorizontalDivider(color = palette.divider, modifier = Modifier.padding(vertical = 6.dp))
                        StudioSwitchRow(
                            title = "Soft Optical Rim on Cards",
                            subtitle = "Seamless glass edge light across all boxes",
                            checked = settings.lensOnCardsBevel,
                            onToggle = { on -> repository.updateSettings { it.copy(lensOnCardsBevel = on) } }
                        )
                    }

                    // Transparency & Frost
                    GlassCard(cornerRadius = 24.dp, padding = PaddingValues(16.dp)) {
                        StudioHeader(Icons.Rounded.Layers, "Glass Opacity & Frost")
                        Spacer(Modifier.height(8.dp))
                        StudioSliderRow(
                            label = if (settings.syncBarToAllUi) "Unified Glass Opacity (All UI)" else "Bottom Bar Opacity",
                            valueText = "${(settings.barOpacity * 100).roundToInt()}%",
                            value = settings.barOpacity,
                            range = 0.18f..0.98f,
                            onChange = { v -> repository.updateSettings { it.copy(barOpacity = v) } }
                        )
                        if (!settings.syncBarToAllUi) {
                            if (!settings.syncBarToAllUi) StudioSliderRow(
                                label = "Card Glass Opacity",
                                valueText = "${(settings.glassOpacity * 100).roundToInt()}%",
                                value = settings.glassOpacity,
                                range = 0.08f..0.96f,
                                onChange = { v -> repository.updateSettings { it.copy(glassOpacity = v) } }
                            )
                            if (!settings.syncBarToAllUi) StudioSliderRow(
                                label = "Strong Card Opacity",
                                valueText = "${(settings.strongGlassOpacity * 100).roundToInt()}%",
                                value = settings.strongGlassOpacity,
                                range = 0.20f..0.98f,
                                onChange = { v -> repository.updateSettings { it.copy(strongGlassOpacity = v) } }
                            )
                        }
                        StudioSliderRow(
                            label = "Frost Blur Depth",
                            valueText = "${settings.blurRadiusDp.roundToInt()} dp",
                            value = settings.blurRadiusDp,
                            range = 0f..60f,
                            onChange = { v -> repository.updateSettings { it.copy(blurRadiusDp = v) } }
                        )
                    }
                }

                1 -> {
                    // TAB 2: SEAMLESS 3D DEPTH, LIGHTING ANGLE & GEOMETRY
                    GlassCard(cornerRadius = 24.dp, padding = PaddingValues(16.dp)) {
                        StudioHeader(Icons.Rounded.AutoAwesome, "Seamless 3D Depth & Edge Light")
                        Spacer(Modifier.height(8.dp))
                        StudioSwitchRow(
                            title = "3D Glass Icons & Depth",
                            subtitle = "Soft directional shade & exterior shadow",
                            checked = settings.iconGlow3d,
                            onToggle = { on -> repository.updateSettings { it.copy(iconGlow3d = on) } }
                        )
                        StudioSliderRow(
                            label = if (settings.syncBarToAllUi) "Unified 3D Depth (All UI)" else "Section Bar 3D Depth",
                            valueText = "${(settings.barDepth3d * 100).roundToInt()}%",
                            value = settings.barDepth3d,
                            range = 0f..1f,
                            onChange = { v -> repository.updateSettings { it.copy(barDepth3d = v) } }
                        )
                        StudioSliderRow(
                            label = if (settings.syncBarToAllUi) "Unified Specular Rim Glow" else "Rim Specular Glow",
                            valueText = "${(settings.borderGlow * 100).roundToInt()}%",
                            value = settings.borderGlow,
                            range = 0f..1.5f,
                            onChange = { v -> repository.updateSettings { it.copy(borderGlow = v) } }
                        )
                        if (!settings.syncBarToAllUi) {
                            HorizontalDivider(color = palette.divider, modifier = Modifier.padding(vertical = 6.dp))
                            if (!settings.syncBarToAllUi) StudioSliderRow(
                                label = "Card / Box 3D Depth",
                                valueText = "${(settings.cardDepth3d * 100).roundToInt()}%",
                                value = settings.cardDepth3d,
                                range = 0f..1f,
                                onChange = { v -> repository.updateSettings { it.copy(cardDepth3d = v) } }
                            )
                            if (!settings.syncBarToAllUi) StudioSliderRow(
                                label = "Icon 3D Depth",
                                valueText = "${(settings.iconDepth3d * 100).roundToInt()}%",
                                value = settings.iconDepth3d,
                                range = 0f..1f,
                                enabled = settings.iconGlow3d,
                                onChange = { v -> repository.updateSettings { it.copy(iconDepth3d = v) } }
                            )
                            if (!settings.syncBarToAllUi) StudioSliderRow(
                                label = "Icon Edge Light",
                                valueText = "${(settings.iconGlowStrength * 100).roundToInt()}%",
                                value = settings.iconGlowStrength,
                                range = 0f..1.5f,
                                enabled = settings.iconGlow3d,
                                onChange = { v -> repository.updateSettings { it.copy(iconGlowStrength = v) } }
                            )
                        }
                    }

                    GlassCard(cornerRadius = 24.dp, padding = PaddingValues(16.dp)) {
                        StudioHeader(Icons.Rounded.Layers, "Lighting & Geometry")
                        Spacer(Modifier.height(8.dp))
                        StudioSliderRow(
                            label = "Light Source Angle",
                            valueText = "${settings.lightAngleDeg.roundToInt()}°",
                            value = settings.lightAngleDeg,
                            range = 0f..360f,
                            onChange = { v -> repository.updateSettings { it.copy(lightAngleDeg = v) } }
                        )
                        StudioSliderRow(label = "Scroll Light Refraction", valueText = "${(settings.scrollLight * 100).roundToInt()}%", value = settings.scrollLight, range = 0f..1f, onChange = { v -> repository.updateSettings { it.copy(scrollLight = v) } })
                        StudioSliderRow(label = "Light Bend", valueText = "${(settings.lightBend * 100).roundToInt()}%", value = settings.lightBend, range = 0f..1f, onChange = { v -> repository.updateSettings { it.copy(lightBend = v) } })
                        StudioSliderRow(label = "Liquid Press Morph", valueText = "${(settings.pressMorph * 100).roundToInt()}%", value = settings.pressMorph, range = 0f..1f, onChange = { v -> repository.updateSettings { it.copy(pressMorph = v) } })
                        StudioSliderRow(label = "UI Animation Speed", valueText = "${(settings.animSpeed * 100).roundToInt()}%", value = settings.animSpeed, range = 0.5f..2f, onChange = { v -> repository.updateSettings { it.copy(animSpeed = v) } })
                        StudioSliderRow(label = "Outer Soft Glow", valueText = "${(settings.outerGlow * 100).roundToInt()}%", value = settings.outerGlow, range = 0f..1f, onChange = { v -> repository.updateSettings { it.copy(outerGlow = v) } })
                        StudioSliderRow(label = "Edge Light Refraction", valueText = "${(settings.edgeRefraction * 100).roundToInt()}%", value = settings.edgeRefraction, range = 0f..1f, onChange = { v -> repository.updateSettings { it.copy(edgeRefraction = v) } })
                        StudioSliderRow(label = "Wallpaper Light Width", valueText = "${(settings.lightWidth * 100).roundToInt()}%", value = settings.lightWidth, range = 0f..1f, onChange = { v -> repository.updateSettings { it.copy(lightWidth = v) } })
                        StudioSliderRow(
                            label = "Corner Roundness",
                            valueText = "${(settings.cornerScale * 100).roundToInt()}%",
                            value = settings.cornerScale,
                            range = 0.55f..1.40f,
                            onChange = { v -> repository.updateSettings { it.copy(cornerScale = v) } }
                        )
                        StudioSliderRow(
                            label = "Border Thickness",
                            valueText = String.format("%.1f dp", settings.borderWidthDp),
                            value = settings.borderWidthDp,
                            range = 0.5f..2.6f,
                            onChange = { v -> repository.updateSettings { it.copy(borderWidthDp = v) } }
                        )
                    }
                }

                2 -> {
                    // TAB 3: LIVE ANIMATED BACKGROUNDS (4 SOFT STYLES) + COLORS & GRADIENT
                    GlassCard(cornerRadius = 24.dp, padding = PaddingValues(16.dp)) {
                        StudioHeader(Icons.Rounded.AutoAwesome, "Live Background")
                        Spacer(Modifier.height(8.dp))
                        StudioSwitchRow(
                            title = "Animated Live Background",
                            subtitle = "Soft background motion shining through liquid glass",
                            checked = settings.liveBgEnabled,
                            onToggle = { on -> repository.updateSettings { it.copy(liveBgEnabled = on) } }
                        )
                        if (settings.liveBgEnabled) {
                            Spacer(Modifier.height(8.dp))
                            val bgStyles = LiveBgStyle.entries
                            GlassSegmentedControl(
                                options = bgStyles.map { it.label },
                                selectedIndex = bgStyles.indexOf(settings.liveBgStyle).coerceAtLeast(0),
                                onSelect = { idx -> repository.updateSettings { it.copy(liveBgStyle = bgStyles[idx]) } }
                            )
                            Spacer(Modifier.height(8.dp))
                            StudioSliderRow(
                                label = "Live Bg Intensity",
                                valueText = "${(settings.liveBgIntensity * 100).roundToInt()}%",
                                value = settings.liveBgIntensity,
                                range = 0f..1f,
                                onChange = { v -> repository.updateSettings { it.copy(liveBgIntensity = v) } }
                            )
                            StudioSliderRow(
                                label = "Animation Speed",
                                valueText = String.format("%.1fx", settings.liveBgSpeed),
                                value = settings.liveBgSpeed,
                                range = 0.2f..2.0f,
                                onChange = { v -> repository.updateSettings { it.copy(liveBgSpeed = v) } }
                            )
                        }
                    }

                    GlassCard(cornerRadius = 24.dp, padding = PaddingValues(16.dp)) {
                        StudioHeader(Icons.Rounded.Palette, "Theme & Accent Color")
                        Spacer(Modifier.height(10.dp))
                        val themeModes = ThemeMode.entries
                        GlassSegmentedControl(
                            options = listOf("System", "Light", "Dark"),
                            selectedIndex = themeModes.indexOf(settings.themeMode).coerceAtLeast(0),
                            onSelect = { idx -> repository.updateSettings { it.copy(themeMode = themeModes[idx]) } }
                        )
                        Spacer(Modifier.height(12.dp))
                        ColorSwatchRow(
                            label = "Accent",
                            swatches = HorizonAccents.palette,
                            selectedColor = palette.accent,
                            onPick = { c -> repository.updateSettings { it.copy(customAccentArgb = c.toArgb().toLong()) } },
                            onReset = { repository.updateSettings { it.copy(customAccentArgb = 0L) } }
                        )
                        Spacer(Modifier.height(6.dp))
                        HslColorSliders(
                            color = palette.accent,
                            onChange = { c -> repository.updateSettings { it.copy(customAccentArgb = c.toArgb().toLong()) } }
                        )
                    }

                    GlassCard(cornerRadius = 24.dp, padding = PaddingValues(16.dp)) {
                        StudioHeader(Icons.Rounded.Layers, "Background Gradient & Tint")
                        Spacer(Modifier.height(10.dp))
                        GlassSegmentedControl(
                            options = listOf("Top", "Middle", "Bottom"),
                            selectedIndex = bgSlot,
                            onSelect = { bgSlot = it }
                        )
                        Spacer(Modifier.height(10.dp))
                        val activeBgColor = when (bgSlot) {
                            0 -> palette.bgTop
                            1 -> palette.bgMid
                            else -> palette.bgBottom
                        }
                        ColorSwatchRow(
                            label = when (bgSlot) { 0 -> "Top"; 1 -> "Mid"; else -> "Bottom" },
                            swatches = BG_SWATCHES,
                            selectedColor = activeBgColor,
                            onPick = { c ->
                                val argb = c.toArgb().toLong()
                                repository.updateSettings { s ->
                                    when (bgSlot) {
                                        0 -> s.copy(customBgTopArgb = argb)
                                        1 -> s.copy(customBgMidArgb = argb)
                                        else -> s.copy(customBgBottomArgb = argb)
                                    }
                                }
                            },
                            onReset = {
                                repository.updateSettings { s ->
                                    when (bgSlot) {
                                        0 -> s.copy(customBgTopArgb = 0L)
                                        1 -> s.copy(customBgMidArgb = 0L)
                                        else -> s.copy(customBgBottomArgb = 0L)
                                    }
                                }
                            }
                        )
                        Spacer(Modifier.height(6.dp))
                        HslColorSliders(
                            color = activeBgColor,
                            onChange = { c ->
                                val argb = c.toArgb().toLong()
                                repository.updateSettings { s ->
                                    when (bgSlot) {
                                        0 -> s.copy(customBgTopArgb = argb)
                                        1 -> s.copy(customBgMidArgb = argb)
                                        else -> s.copy(customBgBottomArgb = argb)
                                    }
                                }
                            }
                        )
                        HorizontalDivider(color = palette.divider, modifier = Modifier.padding(vertical = 8.dp))
                        StudioSliderRow(
                            label = "Gradient Angle",
                            valueText = "${settings.gradientAngleDeg.roundToInt()}°",
                            value = settings.gradientAngleDeg,
                            range = 0f..360f,
                            onChange = { v -> repository.updateSettings { it.copy(gradientAngleDeg = v) } }
                        )
                        StudioSliderRow(
                            label = "Middle Stop Position",
                            valueText = "${(settings.gradientCenterStop * 100).roundToInt()}%",
                            value = settings.gradientCenterStop,
                            range = 0.10f..0.90f,
                            onChange = { v -> repository.updateSettings { it.copy(gradientCenterStop = v) } }
                        )
                        StudioSliderRow(
                            label = "Gradient Intensity",
                            valueText = "${(settings.gradientIntensity * 100).roundToInt()}%",
                            value = settings.gradientIntensity,
                            range = 0f..1.5f,
                            onChange = { v -> repository.updateSettings { it.copy(gradientIntensity = v) } }
                        )
                        Spacer(Modifier.height(6.dp))
                        Text("Glass Tint", color = palette.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        val tints = CardTintMode.entries
                        GlassSegmentedControl(
                            options = tints.map { it.label },
                            selectedIndex = tints.indexOf(settings.cardTintMode).coerceAtLeast(0),
                            onSelect = { idx -> repository.updateSettings { it.copy(cardTintMode = tints[idx]) } }
                        )
                    }
                }

                else -> {
                    // TAB 4: MOTION PHYSICS & BAR SEPARATION
                    GlassCard(cornerRadius = 24.dp, padding = PaddingValues(16.dp)) {
                        StudioHeader(Icons.Rounded.WaterDrop, "Watery Motion & Bounce")
                        Spacer(Modifier.height(10.dp))
                        val motionStyles = MotionStyle.entries
                        GlassSegmentedControl(
                            options = motionStyles.map { it.label },
                            selectedIndex = motionStyles.indexOf(settings.motionStyle).coerceAtLeast(0),
                            onSelect = { idx -> repository.updateSettings { it.copy(motionStyle = motionStyles[idx]) } }
                        )
                        if (settings.motionStyle == MotionStyle.WATERY_BOUNCE) {
                            Spacer(Modifier.height(10.dp))
                            StudioSliderRow(
                                label = "Bounce Elasticity",
                                valueText = "${(settings.bounceStrength * 100).roundToInt()}%",
                                value = settings.bounceStrength,
                                range = 0.05f..1.0f,
                                onChange = { v -> repository.updateSettings { it.copy(bounceStrength = v) } }
                            )
                        }
                    }

                    GlassCard(cornerRadius = 24.dp, padding = PaddingValues(16.dp)) {
                        StudioHeader(Icons.Rounded.Layers, "Bottom Section Bar Style")
                        Spacer(Modifier.height(10.dp))
                        val barStyles = BarSeparationStyle.entries
                        GlassSegmentedControl(
                            options = barStyles.map { it.label },
                            selectedIndex = barStyles.indexOf(settings.barSeparationStyle).coerceAtLeast(0),
                            onSelect = { idx -> repository.updateSettings { it.copy(barSeparationStyle = barStyles[idx]) } }
                        )
                    }

                    GlassPillButton(
                        label = "Reset to Logo Default",
                        icon = Icons.Rounded.Refresh,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { repository.updateSettings { applyGlassPreset(GlassPreset.LOGO_GRAPHITE, it) } }
                    )
                }
            }
        }
    }
}

/**
 * Interactive Live Optical Lens Sandbox showing the user's selected Live Background
 * flowing directly behind a draggable thick-glass refracting bar!
 */
@Composable
private fun LiveOpticalLensPreview(
    previewPop: Boolean,
    onTogglePop: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val motion = LocalMotionConfig.current
    val density = LocalDensity.current
    val previewBackdrop = rememberGraphicsLayer()
    val boxRadiusDp = (26f * palette.cornerScale.coerceIn(0.6f, 1.3f)).dp
    val boxRadiusPx = with(density) { boxRadiusDp.toPx() }
    val boxShape = RoundedCornerShape(boxRadiusDp)
    val lensRadius = (24f * palette.cornerScale.coerceIn(0.65f, 1.3f)).dp
    val lensShape = RoundedCornerShape(lensRadius)
    val lensRadiusPx = with(density) { lensRadius.toPx() }
    val blurPx = with(density) { palette.blurRadiusDp.dp.toPx() }

    var rootOrigin by remember { mutableStateOf(Offset.Zero) }
    var lensOrigin by remember { mutableStateOf(Offset.Zero) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }

    val angleRad = palette.gradientAngleDeg * (PI / 180.0)
    val dx = cos(angleRad).toFloat()
    val dy = sin(angleRad).toFloat()

    Box(
        modifier = modifier
            .height(152.dp)
            .drawBehind {
                drawOuterOnlyShadow(
                    cornerRadiusPx = boxRadiusPx,
                    elevationDp = 4f + palette.cardDepth3d * 8f,
                    lightAngleDeg = palette.lightAngleDeg,
                    alphaStrength = if (palette.isDark) 0.9f else 0.45f
                )
            }
            .clip(boxShape)
            .border(palette.borderWidthDp.coerceIn(0.6f, 1.6f).dp, palette.borderHighlight, boxShape)
    ) {
        // Recorded pattern + live animated background behind the lens bar
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { coords -> rootOrigin = coords.positionInRoot() }
                .drawWithContent {
                    previewBackdrop.record { this@drawWithContent.drawContent() }
                    drawLayer(previewBackdrop)
                }
                .drawBehind {
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.5f
                    val r = maxOf(size.width, size.height) * 0.65f
                    drawRect(
                        Brush.linearGradient(
                            colorStops = arrayOf(
                                0f to palette.bgTop,
                                palette.gradientCenterStop to palette.bgMid,
                                1f to palette.bgBottom
                            ),
                            start = Offset(cx - dx * r, cy - dy * r),
                            end = Offset(cx + dx * r, cy + dy * r)
                        )
                    )
                }
        ) {
            if (palette.liveBgEnabled) {
                LiveAnimatedBackground(
                    style = palette.liveBgStyle,
                    intensity = palette.liveBgIntensity,
                    speed = palette.liveBgSpeed
                )
            }

            Canvas(modifier = Modifier.fillMaxSize()) {
                val lineCol = palette.accentBright.copy(alpha = if (palette.isDark) 0.22f else 0.24f)
                var x = 0f
                while (x < size.width) {
                    drawLine(lineCol, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.2f)
                    x += 28.dp.toPx()
                }
                var y = 0f
                while (y < size.height) {
                    drawLine(lineCol, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.2f)
                    y += 28.dp.toPx()
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("TOPR · 24 DEC", color = palette.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
                Text("08:45:12", color = palette.accentBright, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
            }
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Physics Ch.1", color = palette.textSecondary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                Text(if (palette.liveBgEnabled) palette.liveBgStyle.label.uppercase() else "STATIC", color = palette.accentBright, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
            }
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(width = 232.dp, height = 26.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(palette.accent.copy(alpha = 0.62f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "DRAG GLASS TO BEND LIGHT",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.9.sp
                )
            }
        }

        // Draggable Floating Lens Slab (single unified rim + exterior-only shadow)
        val popScale by animateFloatAsState(
            targetValue = if (previewPop) 1.04f else 1.0f,
            animationSpec = motion.floatSpring(),
            label = "lens_pop"
        )
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .offset { IntOffset(dragOffset.x.roundToInt(), dragOffset.y.roundToInt()) }
                .graphicsLayer {
                    scaleX = popScale
                    scaleY = popScale
                }
                .width(230.dp)
                .height(60.dp)
                .onGloballyPositioned { coords -> lensOrigin = coords.positionInRoot() }
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDrag = { change, amount ->
                            change.consume()
                            dragOffset = Offset(
                                (dragOffset.x + amount.x).coerceIn(-120f, 120f),
                                (dragOffset.y + amount.y).coerceIn(-75f, 75f)
                            )
                        }
                    )
                }
                .drawBehind {
                    drawOuterOnlyShadow(
                        cornerRadiusPx = lensRadiusPx,
                        elevationDp = 5f + palette.barDepth3d * 10f,
                        lightAngleDeg = palette.lightAngleDeg,
                        alphaStrength = if (palette.isDark) 1.0f else 0.50f
                    )
                }
                .clip(lensShape)
                .border(
                    palette.borderWidthDp.coerceIn(0.6f, 1.8f).dp,
                    Brush.verticalGradient(listOf(palette.barBorderTop, palette.borderRimGlow)),
                    lensShape
                )
        ) {
            OpticalBackdropSurface(
                backdropLayer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) previewBackdrop else null,
                offsetInBackdrop = lensOrigin - rootOrigin,
                cornerRadiusPx = lensRadiusPx,
                blurPx = blurPx,
                lensEnabled = palette.lensEnabled,
                thickness = palette.glassThickness,
                bendStrength = palette.lensBendStrength,
                dispersion = palette.chromaticDispersion,
                magnification = palette.lensMagnification,
                lightAngleDeg = palette.lightAngleDeg,
                edgeGlow = palette.borderGlow * 0.78f,
                depth = palette.barDepth3d,
                tintColor = palette.barBackground,
                isDark = palette.isDark,
                modifier = Modifier.fillMaxSize()
            )
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Glass3DIconBadge(icon = Icons.Rounded.Schedule, size = 34.dp, cornerRadius = 11.dp)
                Glass3DIconBadge(icon = Icons.Rounded.CheckCircle, size = 34.dp, cornerRadius = 11.dp)
                Glass3DIconBadge(
                    icon = Icons.Rounded.Timer,
                    size = 38.dp,
                    cornerRadius = 12.dp,
                    emphasized = true,
                    modifier = Modifier.wateryPress(scaleDown = 0.86f, onClick = onTogglePop)
                )
                Glass3DIconBadge(icon = Icons.Rounded.AutoAwesome, size = 34.dp, cornerRadius = 11.dp)
            }
        }
    }
}

@Composable
private fun ColorSwatchRow(
    label: String,
    swatches: List<Color>,
    selectedColor: Color,
    onPick: (Color) -> Unit,
    onReset: () -> Unit
) {
    val palette = LocalGlassPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = palette.textSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(50.dp)
        )
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            swatches.forEach { c ->
                val isSel = c.toArgb() == selectedColor.toArgb()
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .wateryPress(scaleDown = 0.82f) { onPick(c) }
                        .clip(CircleShape)
                        .background(c)
                        .border(
                            width = if (isSel) 2.2.dp else 1.dp,
                            color = if (isSel) Color.White else palette.borderSubtle,
                            shape = CircleShape
                        )
                )
            }
        }
        Spacer(Modifier.width(6.dp))
        Text(
            text = "Reset",
            color = palette.accentBright,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .wateryPress(scaleDown = 0.90f, onClick = onReset)
                .padding(horizontal = 4.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun HslColorSliders(
    color: Color,
    onChange: (Color) -> Unit
) {
    val hsv = remember(color) {
        FloatArray(3).also { android.graphics.Color.colorToHSV(color.toArgb(), it) }
    }
    var h by remember(color) { mutableStateOf(hsv[0]) }
    var s by remember(color) { mutableStateOf(hsv[1]) }
    var v by remember(color) { mutableStateOf(hsv[2]) }

    Column {
        StudioSliderRow(
            label = "Hue",
            valueText = "${h.roundToInt()}°",
            value = h,
            range = 0f..360f,
            onChange = { next ->
                h = next
                onChange(Color(android.graphics.Color.HSVToColor(floatArrayOf(h, s, v))))
            }
        )
        StudioSliderRow(
            label = "Saturation",
            valueText = "${(s * 100).roundToInt()}%",
            value = s,
            range = 0f..1f,
            onChange = { next ->
                s = next
                onChange(Color(android.graphics.Color.HSVToColor(floatArrayOf(h, s, v))))
            }
        )
        StudioSliderRow(
            label = "Brightness",
            valueText = "${(v * 100).roundToInt()}%",
            value = v,
            range = 0.02f..1f,
            onChange = { next ->
                v = next
                onChange(Color(android.graphics.Color.HSVToColor(floatArrayOf(h, s, v))))
            }
        )
    }
}

@Composable
private fun StudioHeader(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String) {
    val palette = LocalGlassPalette.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Glass3DIconBadge(icon = icon, size = 30.dp, cornerRadius = 10.dp)
        Spacer(Modifier.width(10.dp))
        Text(
            text = title,
            color = palette.textPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun StudioSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    enabled: Boolean = true,
    onChange: (Float) -> Unit
) {
    val palette = LocalGlassPalette.current
    val labelAlpha = if (enabled) 1f else 0.45f
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                color = palette.textSecondary.copy(alpha = labelAlpha),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = valueText,
                color = (if (palette.isDark) palette.accentBright else palette.accent).copy(alpha = labelAlpha),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            enabled = enabled,
            colors = SliderDefaults.colors(
                thumbColor = if (palette.isDark) palette.accentBright else palette.accent,
                activeTrackColor = palette.accent,
                inactiveTrackColor = palette.divider
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun StudioSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onToggle: (Boolean) -> Unit
) {
    val palette = LocalGlassPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = palette.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = palette.textTertiary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        }
        Switch(
            checked = checked,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = palette.accent,
                uncheckedTrackColor = palette.surfaceGlassSubtle,
                uncheckedBorderColor = palette.borderSubtle
            )
        )
    }
}
