package com.horizon.study.ui.screens

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Contrast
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.horizon.study.data.AppSettings
import com.horizon.study.data.BarSeparationStyle
import com.horizon.study.data.CardTintMode
import com.horizon.study.data.GlassPreset
import com.horizon.study.data.HorizonRepository
import com.horizon.study.data.LiveBgStyle
import com.horizon.study.data.MotionStyle
import com.horizon.study.data.ShapeCategory
import com.horizon.study.data.ShapeGlassStyle
import com.horizon.study.data.TabTransitionStyle
import com.horizon.study.data.ThemeMode
import com.horizon.study.data.applyGlassToShapes
import com.horizon.study.data.applyMotionToShapes
import com.horizon.study.ui.components.Glass3DIconBadge
import com.horizon.study.ui.components.GlassCard
import com.horizon.study.ui.components.GlassIconButton
import com.horizon.study.ui.components.GlassLiquidSwitch
import com.horizon.study.ui.components.GlassPillButton
import com.horizon.study.ui.components.GlassProgressBar
import com.horizon.study.ui.components.GlassSegmentedControl
import com.horizon.study.ui.components.LiveAnimatedBackground
import com.horizon.study.ui.components.OpticalBackdropSurface
import com.horizon.study.ui.components.OpticalScrollViewport
import com.horizon.study.ui.components.bottomEdgeStrength
import com.horizon.study.ui.components.drawOuterOnlyShadow
import com.horizon.study.ui.components.opticalHorizontalScrollEdges
import com.horizon.study.ui.components.topEdgeStrength
import com.horizon.study.ui.components.wateryPress
import com.horizon.study.ui.theme.HorizonAccents
import com.horizon.study.ui.theme.HorizonMotion
import com.horizon.study.ui.theme.LocalGlassPalette
import com.horizon.study.ui.theme.LocalMotionConfig
import com.horizon.study.ui.theme.applyGlassPreset
import com.horizon.study.ui.theme.presetPreviewColors
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val BG_SWATCHES = listOf(
    Color(0xFF14211D), // Logo Graphite-Emerald
    Color(0xFF000000), // Apple Pure Black
    Color(0xFF0B101B), // Midnight iOS Blue
    Color(0xFF032016), // Deep Forest
    Color(0xFF151233), // Cosmic Indigo
    Color(0xFFF3F6F5), // Soft Frost Light
    Color(0xFFF5F5F7), // Apple Daylight Light
    Color(0xFFEAF3F0), // Pearl Sage Light
    Color(0xFFFAF7F2)  // Warm Sand Light
)

/**
 * Full-flexibility Appearance, Template Gallery, Live Background, Optical Lens & Creative Motion Studio.
 */
@Composable
fun AppearanceStudioScreen(
    settings: AppSettings,
    repository: HorizonRepository,
    onClose: () -> Unit
) {
    val palette = LocalGlassPalette.current
    val motion = LocalMotionConfig.current
    var studioTab by remember { mutableIntStateOf(0) } // 0=Lens, 1=Shapes, 2=Depth, 3=Colors, 4=Motion
    var shapeCategory by remember { mutableStateOf(ShapeCategory.ALL) }
    var previewSwitchOn by remember { mutableStateOf(true) }
    var previewSegIdx by remember { mutableIntStateOf(1) }
    var templateFilter by remember { mutableIntStateOf(0) } // 0=All, 1=Dark, 2=Light
    var bgSlot by remember { mutableIntStateOf(0) } // 0=Top, 1=Mid, 2=Bottom
    var previewPop by remember { mutableStateOf(false) }

    val visiblePresets = remember(templateFilter) {
        when (templateFilter) {
            1 -> GlassPreset.entries.filter { !it.isLightTemplate }
            2 -> GlassPreset.entries.filter { it.isLightTemplate }
            else -> GlassPreset.entries
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Uniform symmetrical Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                size = 38.dp,
                onClick = onClose
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Appearance Studio",
                    color = palette.textPrimary,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.4).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${settings.glassPreset.label} · ${if (settings.liveBgEnabled) settings.liveBgStyle.label else "Static"} · ${settings.tabTransitionStyle.label}",
                    color = palette.textTertiary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            GlassIconButton(
                icon = Icons.Rounded.Refresh,
                contentDescription = "Reset to Default",
                size = 38.dp,
                onClick = { repository.updateSettings { applyGlassPreset(GlassPreset.DEFAULT_TOPR, it) } }
            )
        }

        // Pinned Draggable LIVE Optical Lens Preview
        LiveOpticalLensPreview(
            previewPop = previewPop,
            onTogglePop = { previewPop = !previewPop },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        )

        Spacer(Modifier.height(10.dp))

        // Filter row: All / Dark / Light templates
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf("All", "Dark", "Light").forEachIndexed { idx, label ->
                val sel = templateFilter == idx
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .wateryPress(scaleDown = 0.90f) { templateFilter = idx }
                        .background(if (sel) palette.accent else palette.surfaceGlassSubtle)
                        .border(1.dp, if (sel) palette.accent else palette.borderSubtle, RoundedCornerShape(999.dp))
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = label,
                        color = if (sel) palette.onAccent else palette.textSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = "${visiblePresets.size} themes",
                color = palette.textTertiary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }

        Spacer(Modifier.height(8.dp))

        // Visual Template Swatch Cards (Dark & Light) with smooth optical side fades
        val presetScroll = rememberScrollState()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .opticalHorizontalScrollEdges(presetScroll)
                .horizontalScroll(presetScroll)
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            visiblePresets.forEach { preset ->
                val pv = presetPreviewColors(preset)
                val selected = settings.glassPreset == preset
                Column(
                    modifier = Modifier
                        .width(92.dp)
                        .wateryPress(scaleDown = 0.91f) {
                            repository.updateSettings { applyGlassPreset(preset, it) }
                        }
                        .clip(RoundedCornerShape(16.dp))
                        .background(Brush.verticalGradient(listOf(pv.bgTop, pv.bgBottom)))
                        .border(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) palette.accent else pv.ink.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(16.dp)
                        )
                        .padding(9.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(pv.accent)
                                .border(1.dp, Color.White.copy(alpha = 0.45f), CircleShape)
                        )
                        Text(
                            text = "Aa",
                            color = pv.ink,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(pv.glass.copy(alpha = 0.85f))
                            .border(0.6.dp, pv.ink.copy(alpha = 0.18f), RoundedCornerShape(999.dp))
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = preset.label,
                        color = pv.ink,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // 5 Clean Studio Tabs (aligned 20.dp)
        Box(modifier = Modifier.padding(horizontal = 20.dp)) {
            GlassSegmentedControl(
                options = listOf("Lens", "Shapes", "Depth", "Colors", "Motion"),
                selectedIndex = studioTab,
                onSelect = { studioTab = it }
            )
        }

        Spacer(Modifier.height(10.dp))

        AnimatedContent(
            targetState = studioTab,
            transitionSpec = {
                val fwd = targetState >= initialState
                val ms = motion.scaledMs(250, 80)
                (slideInHorizontally(tween(ms, easing = HorizonMotion.WaterEase)) { if (fwd) it / 5 else -it / 5 } +
                    fadeIn(tween(ms))) togetherWith
                    (slideOutHorizontally(tween(motion.scaledMs(160, 50))) { if (fwd) -it / 6 else it / 6 } +
                        fadeOut(tween(motion.scaledMs(120, 40))))
            },
            label = "studio_tab_switch",
            modifier = Modifier.weight(1f)
        ) { activeTab ->
            val tabScroll = rememberScrollState()
            OpticalScrollViewport(
                modifier = Modifier.fillMaxSize(),
                topStrength = tabScroll.topEdgeStrength(),
                bottomStrength = tabScroll.bottomEdgeStrength(),
                bottomFadeDp = 32.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(tabScroll)
                        .padding(horizontal = 20.dp)
                        .padding(top = 4.dp, bottom = 26.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                when (activeTab) {
                    0 -> {
                        // One-Tap Optical Strength Boost
                        GlassCard(cornerRadius = 22.dp, padding = PaddingValues(14.dp)) {
                            Text(
                                text = "QUICK INTENSITY",
                                color = palette.textTertiary,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.0.sp
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    "Subtle" to 0.30f,
                                    "Balanced" to 0.56f,
                                    "Pro" to 0.78f,
                                    "Ultra" to 1.0f
                                ).forEach { (label, k) ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .wateryPress(scaleDown = 0.90f) {
                                                val bend = (0.22f + k * 0.74f).coerceIn(0f, 1f)
                                                val thick = (0.26f + k * 0.66f).coerceIn(0f, 1f)
                                                val disp = (k * 0.68f).coerceIn(0f, 1f)
                                                val bDepth = (0.30f + k * 0.66f).coerceIn(0f, 1f)
                                                val cDepth = (0.25f + k * 0.62f).coerceIn(0f, 1f)
                                                val glow = (0.35f + k * 0.95f).coerceIn(0f, 1.5f)
                                                val iLight = (0.30f + glow * 0.56f).coerceIn(0f, 1.4f)
                                                repository.updateSettings { s ->
                                                    s.copy(
                                                        lensEnabled = true,
                                                        lensBendStrength = bend,
                                                        glassThickness = thick,
                                                        chromaticDispersion = disp,
                                                        barDepth3d = bDepth,
                                                        cardDepth3d = cDepth,
                                                        borderGlow = glow,
                                                        glassSheenSweep = (0.18f + k * 0.68f).coerceIn(0f, 1f)
                                                    ).applyGlassToShapes { st ->
                                                        st.copy(
                                                            glassThickness = thick,
                                                            bend = bend,
                                                            dispersion = disp,
                                                            depth3d = bDepth,
                                                            innerLight = iLight
                                                        )
                                                    }
                                                }
                                            }
                                            .background(palette.surfaceGlassSubtle)
                                            .border(1.dp, palette.borderSubtle, RoundedCornerShape(12.dp))
                                            .padding(horizontal = 4.dp, vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            color = palette.textPrimary,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        // Master Unified Sync + Auto Contrast Lock
                        GlassCard(cornerRadius = 22.dp, padding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)) {
                            StudioCheckRow(
                                title = "Apply Bar Style to All UI",
                                subtitle = "Sync opacity, depth & rim across cards & icons",
                                checked = settings.syncBarToAllUi,
                                onToggle = { on -> repository.updateSettings { it.copy(syncBarToAllUi = on) } }
                            )
                            HorizontalDivider(color = palette.divider, modifier = Modifier.padding(vertical = 4.dp))
                            StudioCheckRow(
                                title = "Auto Contrast Lock",
                                subtitle = "Keeps text readable on any custom bg/color",
                                checked = settings.autoContrastLock,
                                onToggle = { on -> repository.updateSettings { it.copy(autoContrastLock = on) } }
                            )
                        }

                        // Optical Lens Controls
                        GlassCard(cornerRadius = 24.dp, padding = PaddingValues(16.dp)) {
                            StudioHeader(Icons.Rounded.Visibility, "Optical Lens")
                            Spacer(Modifier.height(8.dp))
                            StudioSwitchRow(
                                title = "Glass Lens Refraction",
                                subtitle = when {
                                    !settings.lensEnabled -> "Off"
                                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> "Refraction active"
                                    else -> "Soft rim mode (Android 12 and below)"
                                },
                                checked = settings.lensEnabled,
                                onToggle = { on -> repository.updateSettings { it.copy(lensEnabled = on) } }
                            )
                            StudioSliderRow(
                                label = "Bend Intensity",
                                valueText = "${(settings.lensBendStrength * 100).roundToInt()}%",
                                value = settings.lensBendStrength,
                                range = 0f..1f,
                                enabled = settings.lensEnabled,
                                onChange = { v ->
                                    repository.updateSettings { s ->
                                        s.copy(lensBendStrength = v).applyGlassToShapes { it.copy(bend = v) }
                                    }
                                }
                            )
                            StudioSliderRow(
                                label = "Glass Thickness",
                                valueText = "${(settings.glassThickness * 100).roundToInt()}%",
                                value = settings.glassThickness,
                                range = 0f..1f,
                                onChange = { v ->
                                    repository.updateSettings { s ->
                                        s.copy(glassThickness = v).applyGlassToShapes { it.copy(glassThickness = v) }
                                    }
                                }
                            )
                            StudioSliderRow(
                                label = "Prism Dispersion",
                                valueText = "${(settings.chromaticDispersion * 100).roundToInt()}%",
                                value = settings.chromaticDispersion,
                                range = 0f..1f,
                                enabled = settings.lensEnabled,
                                onChange = { v ->
                                    repository.updateSettings { s ->
                                        s.copy(chromaticDispersion = v).applyGlassToShapes { it.copy(dispersion = v) }
                                    }
                                }
                            )
                            StudioSliderRow(
                                label = "Magnification",
                                valueText = String.format(Locale.US, "%.2fx", settings.lensMagnification),
                                value = settings.lensMagnification,
                                range = 0.95f..1.25f,
                                enabled = settings.lensEnabled,
                                onChange = { v ->
                                    repository.updateSettings { s ->
                                        s.copy(lensMagnification = v).applyGlassToShapes { it.copy(magnification = v) }
                                    }
                                }
                            )
                            HorizontalDivider(color = palette.divider, modifier = Modifier.padding(vertical = 6.dp))
                            StudioSwitchRow(
                                title = "Soft Rim on Cards",
                                subtitle = "Seamless edge light on boxes",
                                checked = settings.lensOnCardsBevel,
                                onToggle = { on -> repository.updateSettings { it.copy(lensOnCardsBevel = on) } }
                            )
                        }

                        // Transparency & Frost
                        GlassCard(cornerRadius = 24.dp, padding = PaddingValues(16.dp)) {
                            StudioHeader(Icons.Rounded.Layers, "Opacity & Frost")
                            Spacer(Modifier.height(8.dp))
                            StudioSliderRow(
                                label = if (settings.syncBarToAllUi) "Unified Opacity" else "Bar Opacity",
                                valueText = "${(settings.barOpacity * 100).roundToInt()}%",
                                value = settings.barOpacity,
                                range = 0.18f..0.98f,
                                onChange = { v ->
                                    repository.updateSettings { s ->
                                        if (s.syncBarToAllUi) {
                                            s.copy(barOpacity = v).applyGlassToShapes { it.copy(opacity = v) }
                                        } else {
                                            s.copy(
                                                barOpacity = v,
                                                barStyle = s.barStyle.copy(opacity = v),
                                                selectorStyle = s.selectorStyle.copy(opacity = (v + 0.14f).coerceIn(0.18f, 0.98f))
                                            )
                                        }
                                    }
                                }
                            )
                            if (!settings.syncBarToAllUi) {
                                StudioSliderRow(
                                    label = "Card Opacity",
                                    valueText = "${(settings.glassOpacity * 100).roundToInt()}%",
                                    value = settings.glassOpacity,
                                    range = 0.08f..0.96f,
                                    onChange = { v ->
                                        repository.updateSettings { s ->
                                            s.copy(
                                                glassOpacity = v,
                                                boxStyle = s.boxStyle.copy(opacity = v),
                                                controlStyle = s.controlStyle.copy(opacity = (v + 0.08f).coerceIn(0.08f, 0.98f)),
                                                switchStyle = s.switchStyle.copy(opacity = (v + 0.10f).coerceIn(0.08f, 0.98f))
                                            )
                                        }
                                    }
                                )
                                StudioSliderRow(
                                    label = "Strong Card Opacity",
                                    valueText = "${(settings.strongGlassOpacity * 100).roundToInt()}%",
                                    value = settings.strongGlassOpacity,
                                    range = 0.20f..0.98f,
                                    onChange = { v -> repository.updateSettings { it.copy(strongGlassOpacity = v) } }
                                )
                            }
                            StudioSliderRow(
                                label = "Frost Blur",
                                valueText = "${settings.blurRadiusDp.roundToInt()} dp",
                                value = settings.blurRadiusDp,
                                range = 0f..60f,
                                onChange = { v ->
                                    val shapeBlur = v.coerceIn(0f, 36f)
                                    repository.updateSettings { s ->
                                        s.copy(blurRadiusDp = v).applyGlassToShapes { it.copy(blurDp = shapeBlur) }
                                    }
                                }
                            )
                        }

                        // Independent Scroll & Slide Liquid Glass Controls (NOT linked to Section Bar)
                        GlassCard(cornerRadius = 24.dp, padding = PaddingValues(16.dp)) {
                            StudioHeader(Icons.Rounded.AutoAwesome, "Scroll & Slide Liquid Glass")
                            Spacer(Modifier.height(8.dp))
                            StudioSwitchRow(
                                title = "Liquid Scroll Edges",
                                subtitle = "Separate from bottom section bar",
                                checked = settings.scrollEdgeEnabled,
                                onToggle = { on -> repository.updateSettings { it.copy(scrollEdgeEnabled = on) } }
                            )
                            if (settings.scrollEdgeEnabled) {
                                Spacer(Modifier.height(8.dp))
                                // Quick 1-tap Scroll Glass Presets
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    data class ScrollPreset(
                                        val label: String,
                                        val intensity: Float,
                                        val dir: Float,
                                        val morph: Float,
                                        val blur: Float,
                                        val bend: Float,
                                        val sizeDp: Float,
                                        val depth: Float,
                                        val fade: Float
                                    )
                                    listOf(
                                        ScrollPreset("Off", 0f, -0.75f, 0.50f, 0.45f, 0.62f, 48f, 0.55f, 0.75f),
                                        ScrollPreset("Soft", 0.45f, -0.50f, 0.35f, 0.35f, 0.40f, 38f, 0.35f, 0.80f),
                                        ScrollPreset("Liquid", 0.72f, -0.75f, 0.50f, 0.45f, 0.62f, 48f, 0.55f, 0.75f),
                                        ScrollPreset("Deep", 1.0f, -1.0f, 0.85f, 0.75f, 0.92f, 72f, 0.85f, 0.88f)
                                    ).forEach { p ->
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(12.dp))
                                                .wateryPress(scaleDown = 0.90f) {
                                                    repository.updateSettings { s ->
                                                        s.copy(
                                                            scrollEdgeEnabled = true,
                                                            scrollEdgeIntensity = p.intensity,
                                                            scrollEdgeDirection = p.dir,
                                                            scrollEdgeMorph = p.morph,
                                                            scrollEdgeBlur = p.blur,
                                                            scrollEdgeBend = p.bend,
                                                            scrollEdgeSizeDp = p.sizeDp,
                                                            scrollEdgeDepth = p.depth,
                                                            scrollEdgeFade = p.fade
                                                        )
                                                    }
                                                }
                                                .background(palette.surfaceGlassSubtle)
                                                .border(1.dp, palette.borderSubtle, RoundedCornerShape(12.dp))
                                                .padding(vertical = 7.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = p.label,
                                                color = palette.textPrimary,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                val dirPct = (settings.scrollEdgeDirection * 100).roundToInt()
                                val dirLabel = when {
                                    dirPct < -2 -> "Inward ${-dirPct}%"
                                    dirPct > 2 -> "Outward $dirPct%"
                                    else -> "Flat 0%"
                                }
                                StudioSliderRow(
                                    label = "Direction (In / Out)",
                                    valueText = dirLabel,
                                    value = settings.scrollEdgeDirection,
                                    range = -1f..1f,
                                    onChange = { v -> repository.updateSettings { it.copy(scrollEdgeDirection = v) } }
                                )
                                StudioSliderRow(
                                    label = "Intensity",
                                    valueText = "${(settings.scrollEdgeIntensity * 100).roundToInt()}%",
                                    value = settings.scrollEdgeIntensity,
                                    range = 0f..1f,
                                    onChange = { v -> repository.updateSettings { it.copy(scrollEdgeIntensity = v) } }
                                )
                                StudioSliderRow(
                                    label = "Bend Amount",
                                    valueText = "${(settings.scrollEdgeBend * 100).roundToInt()}%",
                                    value = settings.scrollEdgeBend,
                                    range = 0f..1f,
                                    onChange = { v -> repository.updateSettings { it.copy(scrollEdgeBend = v) } }
                                )
                                StudioSliderRow(
                                    label = "Morph / Arch",
                                    valueText = "${(settings.scrollEdgeMorph * 100).roundToInt()}%",
                                    value = settings.scrollEdgeMorph,
                                    range = 0f..1f,
                                    onChange = { v -> repository.updateSettings { it.copy(scrollEdgeMorph = v) } }
                                )
                                StudioSliderRow(
                                    label = "Depth Roll",
                                    valueText = "${(settings.scrollEdgeDepth * 100).roundToInt()}%",
                                    value = settings.scrollEdgeDepth,
                                    range = 0f..1f,
                                    onChange = { v -> repository.updateSettings { it.copy(scrollEdgeDepth = v) } }
                                )
                                StudioSliderRow(
                                    label = "Soft Blur",
                                    valueText = "${(settings.scrollEdgeBlur * 100).roundToInt()}%",
                                    value = settings.scrollEdgeBlur,
                                    range = 0f..1f,
                                    onChange = { v -> repository.updateSettings { it.copy(scrollEdgeBlur = v) } }
                                )
                                StudioSliderRow(
                                    label = "Size / Reach",
                                    valueText = "${settings.scrollEdgeSizeDp.roundToInt()} dp",
                                    value = settings.scrollEdgeSizeDp,
                                    range = 18f..96f,
                                    onChange = { v -> repository.updateSettings { it.copy(scrollEdgeSizeDp = v) } }
                                )
                                StudioSliderRow(
                                    label = "Alpha Fade",
                                    valueText = "${(settings.scrollEdgeFade * 100).roundToInt()}%",
                                    value = settings.scrollEdgeFade,
                                    range = 0f..1f,
                                    onChange = { v -> repository.updateSettings { it.copy(scrollEdgeFade = v) } }
                                )
                                HorizontalDivider(color = palette.divider, modifier = Modifier.padding(vertical = 6.dp))
                                StudioSwitchRow(
                                    title = "Apply to Horizontal Strips",
                                    subtitle = "Templates, swatches, breadcrumbs & toolbar",
                                    checked = settings.scrollEdgeHorizontal,
                                    onToggle = { on -> repository.updateSettings { it.copy(scrollEdgeHorizontal = on) } }
                                )
                            }
                        }
                    }

                    1 -> {
                        // TAB 2: COMMON SHAPE MATERIALS (EDIT ALL TOGETHER OR INDIVIDUALLY)
                        val curShape = when (shapeCategory) {
                            ShapeCategory.ALL -> settings.boxStyle
                            ShapeCategory.SELECTOR -> settings.selectorStyle
                            ShapeCategory.BARS -> settings.barStyle
                            ShapeCategory.BOXES -> settings.boxStyle
                            ShapeCategory.SWITCHES -> settings.switchStyle
                            ShapeCategory.CONTROLS -> settings.controlStyle
                            ShapeCategory.WIDGETS -> settings.widgetStyle
                        }
                        val applyShape: ((ShapeGlassStyle) -> ShapeGlassStyle) -> Unit = { transform ->
                            repository.updateSettings { s ->
                                when (shapeCategory) {
                                    ShapeCategory.ALL -> s.copy(
                                        selectorStyle = transform(s.selectorStyle),
                                        barStyle = transform(s.barStyle),
                                        boxStyle = transform(s.boxStyle),
                                        switchStyle = transform(s.switchStyle),
                                        controlStyle = transform(s.controlStyle),
                                        widgetStyle = transform(s.widgetStyle)
                                    )
                                    ShapeCategory.SELECTOR -> s.copy(selectorStyle = transform(s.selectorStyle))
                                    ShapeCategory.BARS -> s.copy(barStyle = transform(s.barStyle))
                                    ShapeCategory.BOXES -> s.copy(boxStyle = transform(s.boxStyle))
                                    ShapeCategory.SWITCHES -> s.copy(switchStyle = transform(s.switchStyle))
                                    ShapeCategory.CONTROLS -> s.copy(controlStyle = transform(s.controlStyle))
                                    ShapeCategory.WIDGETS -> s.copy(widgetStyle = transform(s.widgetStyle))
                                }
                            }
                        }
                        val catHint = when (shapeCategory) {
                            ShapeCategory.ALL -> "Edits selectors, bars, boxes, switches, controls & widgets together"
                            ShapeCategory.SELECTOR -> "Active pill inside bottom bar & segmented tabs (edited separately from track)"
                            ShapeCategory.BARS -> "Background tracks for bottom bar & Focus/Tasks/Manage segmented bars"
                            ShapeCategory.BOXES -> "All glass cards & content boxes — make thicker or heavier"
                            ShapeCategory.SWITCHES -> "All 3D liquid-glass toggle switches app-wide"
                            ShapeCategory.CONTROLS -> "Circles, icon buttons, pills & 3D icon badges"
                            ShapeCategory.WIDGETS -> "Home screen Countdown, Tasks & Notes, and Focus widgets (no waves)"
                        }

                        // Category Selector Card
                        GlassCard(cornerRadius = 22.dp, padding = PaddingValues(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "SHAPE CATEGORY",
                                    color = palette.textTertiary,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.8.sp
                                )
                                Text(
                                    text = if (shapeCategory == ShapeCategory.ALL) "Editing All (6)" else "Editing ${shapeCategory.label}",
                                    color = palette.accentText,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Spacer(Modifier.height(9.dp))
                            val catScroll = rememberScrollState()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .opticalHorizontalScrollEdges(catScroll, edgeFadeDp = 18.dp)
                                    .horizontalScroll(catScroll),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ShapeCategory.entries.forEach { cat ->
                                    val sel = shapeCategory == cat
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .wateryPress(scaleDown = 0.91f) { shapeCategory = cat }
                                            .background(if (sel) palette.accent else palette.surfaceGlassSubtle)
                                            .border(
                                                width = if (sel) 1.4.dp else 1.dp,
                                                color = if (sel) palette.accent else palette.borderSubtle,
                                                shape = RoundedCornerShape(999.dp)
                                            )
                                            .padding(horizontal = 13.dp, vertical = 7.dp)
                                    ) {
                                        Text(
                                            text = cat.label,
                                            color = if (sel) palette.onAccent else palette.textSecondary,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(7.dp))
                            Text(
                                text = catHint,
                                color = palette.textTertiary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // Live Interactive Preview Card (tappable to test Boxes ripple, bounce & morph!)
                        GlassCard(
                            cornerRadius = 24.dp,
                            padding = PaddingValues(14.dp),
                            onClick = { previewSwitchOn = !previewSwitchOn }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "LIVE PREVIEW · TAP CONTROLS",
                                    color = palette.textTertiary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.7.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            GlassSegmentedControl(
                                options = listOf("Tab A", "Tab B", "Tab C"),
                                selectedIndex = previewSegIdx,
                                onSelect = { previewSegIdx = it }
                            )
                            Spacer(Modifier.height(12.dp))
                            val previewProgress = when (previewSegIdx) {
                                0 -> 0.35f
                                1 -> 0.68f
                                else -> 0.92f
                            }
                            GlassProgressBar(
                                progress = previewProgress,
                                height = 7.dp
                            )
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    GlassLiquidSwitch(
                                        checked = previewSwitchOn,
                                        onCheckedChange = { previewSwitchOn = it }
                                    )
                                    Text(
                                        text = if (previewSwitchOn) "Glass On" else "Glass Off",
                                        color = palette.textSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Glass3DIconBadge(icon = Icons.Rounded.WaterDrop, size = 34.dp, cornerRadius = 11.dp)
                                    GlassIconButton(
                                        icon = Icons.Rounded.AutoAwesome,
                                        contentDescription = "Test ripple",
                                        size = 38.dp,
                                        onClick = { previewSwitchOn = !previewSwitchOn }
                                    )
                                }
                            }
                        }

                        // 1-Tap Material Presets + All 15 Bar-Grade Sliders
                        GlassCard(cornerRadius = 24.dp, padding = PaddingValues(16.dp)) {
                            StudioHeader(Icons.Rounded.Layers, "${shapeCategory.label} · Glass Body")
                            Spacer(Modifier.height(10.dp))
                            val shapePresets = listOf(
                                "Minimal" to ShapeGlassStyle(0.10f, 0.90f, 0f, 0.0f, 0.12f, 0.0f, 0.0f, 0.0f, 1.0f, 0.9f, 1.0f, 0.0f, 0.0f, 0.0f, 0.0f),
                                "Clear" to ShapeGlassStyle(0.28f, 0.30f, 10f, 0.35f, 0.45f, 0.0f, 0.25f, 0.12f, 1.02f, 0.85f, 1.0f, 0.04f, 0.38f, 0.20f, 0.22f),
                                "Thick" to ShapeGlassStyle(0.84f, 0.78f, 22f, 0.80f, 0.80f, 0.15f, 0.65f, 0.38f, 1.08f, 1.55f, 1.05f, 0.10f, 0.50f, 0.32f, 0.42f),
                                "Heavy" to ShapeGlassStyle(0.96f, 0.92f, 28f, 0.94f, 0.88f, 0.25f, 0.74f, 0.45f, 1.12f, 2.0f, 1.0f, 0.16f, 0.46f, 0.28f, 0.38f)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                shapePresets.forEach { (label, stylePreset) ->
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .wateryPress(scaleDown = 0.92f) {
                                                applyShape { old ->
                                                    if (shapeCategory == ShapeCategory.WIDGETS) {
                                                        stylePreset.copy(bounce = 0f, pressMorph = 0f, ripple = 0f)
                                                    } else {
                                                        stylePreset.copy(tintMix = old.tintMix)
                                                    }
                                                }
                                            }
                                            .background(palette.surfaceGlassSubtle)
                                            .border(1.dp, palette.borderSubtle, RoundedCornerShape(12.dp))
                                            .padding(horizontal = 4.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = label,
                                            color = palette.textPrimary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            StudioSliderRow(
                                label = "Glass Thickness",
                                valueText = "${(curShape.glassThickness * 100).roundToInt()}%",
                                value = curShape.glassThickness,
                                range = 0f..1f,
                                onChange = { v -> applyShape { it.copy(glassThickness = v) } }
                            )
                            StudioSliderRow(
                                label = "Opacity / Heavy",
                                valueText = "${(curShape.opacity * 100).roundToInt()}%",
                                value = curShape.opacity,
                                range = 0.08f..0.98f,
                                onChange = { v -> applyShape { it.copy(opacity = v) } }
                            )
                            StudioSliderRow(
                                label = "Blur / Frost Haze",
                                valueText = "${curShape.blurDp.roundToInt()} dp",
                                value = curShape.blurDp,
                                range = 0f..36f,
                                onChange = { v -> applyShape { it.copy(blurDp = v) } }
                            )
                            StudioSliderRow(
                                label = "3D Depth",
                                valueText = "${(curShape.depth3d * 100).roundToInt()}%",
                                value = curShape.depth3d,
                                range = 0f..1f,
                                onChange = { v -> applyShape { it.copy(depth3d = v) } }
                            )
                            StudioSliderRow(
                                label = "Corner Roundness",
                                valueText = "${(curShape.cornerScale * 100).roundToInt()}%",
                                value = curShape.cornerScale,
                                range = 0.45f..1.45f,
                                onChange = { v -> applyShape { it.copy(cornerScale = v) } }
                            )
                            StudioSliderRow(
                                label = "Border Thickness",
                                valueText = String.format(Locale.US, "%.1f dp", curShape.borderWidthDp),
                                value = curShape.borderWidthDp,
                                range = 0.4f..3.4f,
                                onChange = { v -> applyShape { it.copy(borderWidthDp = v) } }
                            )
                            StudioSliderRow(
                                label = "Accent Tint Mix",
                                valueText = "${(curShape.tintMix * 100).roundToInt()}%",
                                value = curShape.tintMix,
                                range = 0f..1f,
                                onChange = { v -> applyShape { it.copy(tintMix = v) } }
                            )
                        }

                        // Optical Lens & Edges Card
                        GlassCard(cornerRadius = 24.dp, padding = PaddingValues(16.dp)) {
                            StudioHeader(Icons.Rounded.AutoAwesome, "Optical Lens & Edges")
                            Spacer(Modifier.height(6.dp))
                            StudioSliderRow(
                                label = "Inner Light",
                                valueText = "${(curShape.innerLight * 100).roundToInt()}%",
                                value = curShape.innerLight,
                                range = 0f..1.4f,
                                onChange = { v -> applyShape { it.copy(innerLight = v) } }
                            )
                            StudioSliderRow(
                                label = "Outer Glow",
                                valueText = "${(curShape.outerGlow * 100).roundToInt()}%",
                                value = curShape.outerGlow,
                                range = 0f..1f,
                                onChange = { v -> applyShape { it.copy(outerGlow = v) } }
                            )
                            StudioSliderRow(
                                label = "Optical Light Bend",
                                valueText = "${(curShape.bend * 100).roundToInt()}%",
                                value = curShape.bend,
                                range = 0f..1f,
                                onChange = { v -> applyShape { it.copy(bend = v) } }
                            )
                            StudioSliderRow(
                                label = "Prism Dispersion",
                                valueText = "${(curShape.dispersion * 100).roundToInt()}%",
                                value = curShape.dispersion,
                                range = 0f..1f,
                                onChange = { v -> applyShape { it.copy(dispersion = v) } }
                            )
                            StudioSliderRow(
                                label = "Magnification",
                                valueText = String.format(Locale.US, "%.2fx", curShape.magnification),
                                value = curShape.magnification,
                                range = 0.95f..1.25f,
                                onChange = { v -> applyShape { it.copy(magnification = v) } }
                            )
                        }

                        // Touch & Motion Card (progressive soft→medium→harsh curve)
                        if (shapeCategory != ShapeCategory.WIDGETS) {
                            GlassCard(cornerRadius = 24.dp, padding = PaddingValues(16.dp)) {
                                StudioHeader(Icons.Rounded.WaterDrop, "Touch & Motion")
                                Text(
                                    text = "Low = off / whisper soft · Mid = smooth · High = bold & harsh",
                                    color = palette.textTertiary,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(top = 4.dp, bottom = 6.dp)
                                )
                                StudioSliderRow(
                                    label = "Bounce Elasticity",
                                    valueText = "${(curShape.bounce * 100).roundToInt()}%",
                                    value = curShape.bounce,
                                    range = 0f..1f,
                                    onChange = { v -> applyShape { it.copy(bounce = v) } }
                                )
                                StudioSliderRow(
                                    label = "Press Morph / Squash",
                                    valueText = "${(curShape.pressMorph * 100).roundToInt()}%",
                                    value = curShape.pressMorph,
                                    range = 0f..1f,
                                    onChange = { v -> applyShape { it.copy(pressMorph = v) } }
                                )
                                StudioSliderRow(
                                    label = "Touch Ripple",
                                    valueText = "${(curShape.ripple * 100).roundToInt()}%",
                                    value = curShape.ripple,
                                    range = 0f..1f,
                                    onChange = { v -> applyShape { it.copy(ripple = v) } }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (shapeCategory != ShapeCategory.ALL) {
                                GlassPillButton(
                                    label = "Reset",
                                    icon = Icons.Rounded.Refresh,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        val def = AppSettings()
                                        repository.updateSettings { s ->
                                            when (shapeCategory) {
                                                ShapeCategory.SELECTOR -> s.copy(selectorStyle = def.selectorStyle)
                                                ShapeCategory.BARS -> s.copy(barStyle = def.barStyle)
                                                ShapeCategory.BOXES -> s.copy(boxStyle = def.boxStyle)
                                                ShapeCategory.SWITCHES -> s.copy(switchStyle = def.switchStyle)
                                                ShapeCategory.CONTROLS -> s.copy(controlStyle = def.controlStyle)
                                                ShapeCategory.WIDGETS -> s.copy(widgetStyle = def.widgetStyle)
                                                ShapeCategory.ALL -> s
                                            }
                                        }
                                    }
                                )
                            }
                            GlassPillButton(
                                label = "Reset All",
                                icon = Icons.Rounded.Refresh,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    val def = AppSettings()
                                    repository.updateSettings { s ->
                                        s.copy(
                                            selectorStyle = def.selectorStyle,
                                            barStyle = def.barStyle,
                                            boxStyle = def.boxStyle,
                                            switchStyle = def.switchStyle,
                                            controlStyle = def.controlStyle,
                                            widgetStyle = def.widgetStyle
                                        )
                                    }
                                }
                            )
                        }
                    }

                    2 -> {
                        // TAB 3: SEAMLESS 3D DEPTH, LIGHTING & GEOMETRY
                        GlassCard(cornerRadius = 24.dp, padding = PaddingValues(16.dp)) {
                            StudioHeader(Icons.Rounded.AutoAwesome, "3D Depth & Edge Light")
                            Spacer(Modifier.height(8.dp))
                            StudioSwitchRow(
                                title = "3D Glass Icons",
                                subtitle = "Soft shadow & directional highlight",
                                checked = settings.iconGlow3d,
                                onToggle = { on -> repository.updateSettings { it.copy(iconGlow3d = on) } }
                            )
                            StudioSliderRow(
                                label = if (settings.syncBarToAllUi) "Unified 3D Depth" else "Bar 3D Depth",
                                valueText = "${(settings.barDepth3d * 100).roundToInt()}%",
                                value = settings.barDepth3d,
                                range = 0f..1f,
                                onChange = { v ->
                                    repository.updateSettings { s ->
                                        if (s.syncBarToAllUi) {
                                            s.copy(barDepth3d = v, cardDepth3d = v, iconDepth3d = v)
                                                .applyGlassToShapes { it.copy(depth3d = v) }
                                        } else {
                                            s.copy(
                                                barDepth3d = v,
                                                barStyle = s.barStyle.copy(depth3d = v),
                                                selectorStyle = s.selectorStyle.copy(depth3d = v)
                                            )
                                        }
                                    }
                                }
                            )
                            StudioSliderRow(
                                label = if (settings.syncBarToAllUi) "Unified Rim Glow" else "Rim Glow",
                                valueText = "${(settings.borderGlow * 100).roundToInt()}%",
                                value = settings.borderGlow,
                                range = 0f..1.5f,
                                onChange = { v ->
                                    val iLight = (0.30f + v * 0.56f).coerceIn(0f, 1.4f)
                                    repository.updateSettings { s ->
                                        if (s.syncBarToAllUi) {
                                            s.copy(borderGlow = v, iconGlowStrength = v)
                                                .applyGlassToShapes { it.copy(innerLight = iLight) }
                                        } else {
                                            s.copy(
                                                borderGlow = v,
                                                barStyle = s.barStyle.copy(innerLight = iLight),
                                                selectorStyle = s.selectorStyle.copy(innerLight = iLight)
                                            )
                                        }
                                    }
                                }
                            )
                            if (!settings.syncBarToAllUi) {
                                HorizontalDivider(color = palette.divider, modifier = Modifier.padding(vertical = 6.dp))
                                StudioSliderRow(
                                    label = "Card 3D Depth",
                                    valueText = "${(settings.cardDepth3d * 100).roundToInt()}%",
                                    value = settings.cardDepth3d,
                                    range = 0f..1f,
                                    onChange = { v ->
                                        repository.updateSettings { s ->
                                            s.copy(
                                                cardDepth3d = v,
                                                boxStyle = s.boxStyle.copy(depth3d = v),
                                                controlStyle = s.controlStyle.copy(depth3d = v),
                                                switchStyle = s.switchStyle.copy(depth3d = v)
                                            )
                                        }
                                    }
                                )
                                StudioSliderRow(
                                    label = "Icon 3D Depth",
                                    valueText = "${(settings.iconDepth3d * 100).roundToInt()}%",
                                    value = settings.iconDepth3d,
                                    range = 0f..1f,
                                    enabled = settings.iconGlow3d,
                                    onChange = { v ->
                                        repository.updateSettings { s ->
                                            s.copy(
                                                iconDepth3d = v,
                                                controlStyle = s.controlStyle.copy(depth3d = v)
                                            )
                                        }
                                    }
                                )
                                StudioSliderRow(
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
                            StudioHeader(Icons.Rounded.Contrast, "Lighting & Geometry")
                            Spacer(Modifier.height(8.dp))
                            StudioSliderRow(
                                label = "Light Angle",
                                valueText = "${settings.lightAngleDeg.roundToInt()}°",
                                value = settings.lightAngleDeg,
                                range = 0f..360f,
                                onChange = { v -> repository.updateSettings { it.copy(lightAngleDeg = v) } }
                            )
                            StudioSwitchRow(
                                title = "Shining Light Ray",
                                subtitle = "Off saves battery (stops idle sweep)",
                                checked = settings.sheenSweepEnabled,
                                onToggle = { on -> repository.updateSettings { it.copy(sheenSweepEnabled = on) } }
                            )
                            StudioSliderRow(
                                label = "Glass Sheen Sweep",
                                valueText = "${(settings.glassSheenSweep * 100).roundToInt()}%",
                                value = settings.glassSheenSweep,
                                range = 0f..1f,
                                enabled = settings.sheenSweepEnabled,
                                onChange = { v -> repository.updateSettings { it.copy(glassSheenSweep = v) } }
                            )
                            StudioSliderRow("Outer Soft Glow", "${(settings.outerGlow * 100).roundToInt()}%", settings.outerGlow, 0f..1f) { v ->
                                repository.updateSettings { s ->
                                    s.copy(outerGlow = v).applyGlassToShapes { it.copy(outerGlow = v) }
                                }
                            }
                            StudioSliderRow("Corner Roundness", "${(settings.cornerScale * 100).roundToInt()}%", settings.cornerScale, 0.45f..1.45f) { v ->
                                repository.updateSettings { s ->
                                    s.copy(cornerScale = v).applyGlassToShapes { it.copy(cornerScale = v) }
                                }
                            }
                            StudioSliderRow("Border Thickness", String.format(Locale.US, "%.1f dp", settings.borderWidthDp), settings.borderWidthDp, 0.4f..3.4f) { v ->
                                repository.updateSettings { s ->
                                    s.copy(borderWidthDp = v).applyGlassToShapes { it.copy(borderWidthDp = v) }
                                }
                            }
                        }
                    }

                    3 -> {
                        // TAB 4: LIVE BACKGROUNDS (4 STYLES) + COLORS & GRADIENT
                        GlassCard(cornerRadius = 24.dp, padding = PaddingValues(16.dp)) {
                            StudioHeader(Icons.Rounded.AutoAwesome, "Live Background")
                            Spacer(Modifier.height(8.dp))
                            StudioSwitchRow(
                                title = "Animated Backdrop",
                                subtitle = "Soft light shining through glass",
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
                                    label = "Intensity",
                                    valueText = "${(settings.liveBgIntensity * 100).roundToInt()}%",
                                    value = settings.liveBgIntensity,
                                    range = 0f..1f,
                                    onChange = { v -> repository.updateSettings { it.copy(liveBgIntensity = v) } }
                                )
                                StudioSliderRow(
                                    label = "Speed",
                                    valueText = String.format("%.1fx", settings.liveBgSpeed),
                                    value = settings.liveBgSpeed,
                                    range = 0.2f..2.0f,
                                    onChange = { v -> repository.updateSettings { it.copy(liveBgSpeed = v) } }
                                )
                            }
                        }

                        GlassCard(cornerRadius = 24.dp, padding = PaddingValues(16.dp)) {
                            StudioHeader(Icons.Rounded.Palette, "Theme & Accent")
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
                                slotKey = "accent",
                                color = palette.accent,
                                onChange = { c -> repository.updateSettings { it.copy(customAccentArgb = c.toArgb().toLong()) } }
                            )
                        }

                        GlassCard(cornerRadius = 24.dp, padding = PaddingValues(16.dp)) {
                            StudioHeader(Icons.Rounded.Layers, "Gradient & Tint")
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
                                slotKey = "bg_$bgSlot",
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
                            StudioSliderRow("Angle", "${settings.gradientAngleDeg.roundToInt()}°", settings.gradientAngleDeg, 0f..360f) { v ->
                                repository.updateSettings { it.copy(gradientAngleDeg = v) }
                            }
                            StudioSliderRow("Center Stop", "${(settings.gradientCenterStop * 100).roundToInt()}%", settings.gradientCenterStop, 0.10f..0.90f) { v ->
                                repository.updateSettings { it.copy(gradientCenterStop = v) }
                            }
                            StudioSliderRow("Intensity", "${(settings.gradientIntensity * 100).roundToInt()}%", settings.gradientIntensity, 0f..1.5f) { v ->
                                repository.updateSettings { it.copy(gradientIntensity = v) }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text("Glass Tint", color = palette.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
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
                        // TAB 4: CREATIVE ANIMATIONS, PHYSICS, DENSITY & BAR STYLE
                        GlassCard(cornerRadius = 24.dp, padding = PaddingValues(16.dp)) {
                            StudioHeader(Icons.Rounded.Animation, "Page Transitions")
                            Spacer(Modifier.height(10.dp))
                            val trStyles = TabTransitionStyle.entries
                            GlassSegmentedControl(
                                options = trStyles.map { it.label },
                                selectedIndex = trStyles.indexOf(settings.tabTransitionStyle).coerceAtLeast(0),
                                onSelect = { idx -> repository.updateSettings { it.copy(tabTransitionStyle = trStyles[idx]) } }
                            )
                            Spacer(Modifier.height(10.dp))
                            StudioSwitchRow(
                                title = "Card Cascade Reveal",
                                subtitle = "Staggered spring entry on screens",
                                checked = settings.staggerCards,
                                onToggle = { on -> repository.updateSettings { it.copy(staggerCards = on) } }
                            )
                            HorizontalDivider(color = palette.divider, modifier = Modifier.padding(vertical = 4.dp))
                            StudioSwitchRow(
                                title = "Tick Spark Burst",
                                subtitle = "Stroke draw-in + radial micro-burst",
                                checked = settings.tickBurstEnabled,
                                onToggle = { on -> repository.updateSettings { it.copy(tickBurstEnabled = on) } }
                            )
                            HorizontalDivider(color = palette.divider, modifier = Modifier.padding(vertical = 4.dp))
                            StudioSwitchRow(
                                title = "Rolling Digit Flip",
                                subtitle = "Odometer flip on timers & clocks",
                                checked = settings.rollingDigits,
                                onToggle = { on -> repository.updateSettings { it.copy(rollingDigits = on) } }
                            )
                            HorizontalDivider(color = palette.divider, modifier = Modifier.padding(vertical = 4.dp))
                            StudioSwitchRow(
                                title = "Shining Light Ray",
                                subtitle = "Diagonal card sweep (off saves battery)",
                                checked = settings.sheenSweepEnabled,
                                onToggle = { on -> repository.updateSettings { it.copy(sheenSweepEnabled = on) } }
                            )
                            HorizontalDivider(color = palette.divider, modifier = Modifier.padding(vertical = 4.dp))
                            StudioSwitchRow(
                                title = "Ambient Idle Animations",
                                subtitle = "Focus comet & floating empty orbs (off saves battery)",
                                checked = settings.ambientAnimsEnabled,
                                onToggle = { on -> repository.updateSettings { it.copy(ambientAnimsEnabled = on) } }
                            )
                        }

                        GlassCard(cornerRadius = 24.dp, padding = PaddingValues(16.dp)) {
                            StudioHeader(Icons.Rounded.WaterDrop, "Motion Physics")
                            Spacer(Modifier.height(10.dp))
                            val motionStyles = MotionStyle.entries
                            GlassSegmentedControl(
                                options = motionStyles.map { it.label },
                                selectedIndex = motionStyles.indexOf(settings.motionStyle).coerceAtLeast(0),
                                onSelect = { idx -> repository.updateSettings { it.copy(motionStyle = motionStyles[idx]) } }
                            )
                            Spacer(Modifier.height(10.dp))
                            if (settings.motionStyle == MotionStyle.WATERY_BOUNCE || settings.motionStyle == MotionStyle.CINEMATIC) {
                                StudioSliderRow(
                                    label = "Bounce Elasticity",
                                    valueText = "${(settings.bounceStrength * 100).roundToInt()}%",
                                    value = settings.bounceStrength,
                                    range = 0.05f..1.0f,
                                    onChange = { v ->
                                        repository.updateSettings { s ->
                                            s.copy(bounceStrength = v).applyMotionToShapes { it.copy(bounce = v) }
                                        }
                                    }
                                )
                            }
                            StudioSliderRow("UI Speed", "${(settings.animSpeed * 100).roundToInt()}%", settings.animSpeed, 0.5f..2.0f) { v ->
                                repository.updateSettings { it.copy(animSpeed = v) }
                            }
                            StudioSliderRow("Liquid Press Morph", "${(settings.pressMorph * 100).roundToInt()}%", settings.pressMorph, 0f..1f) { v ->
                                repository.updateSettings { s ->
                                    s.copy(pressMorph = v).applyMotionToShapes { it.copy(pressMorph = v) }
                                }
                            }
                            StudioSliderRow("Spacing Density", "${(settings.densityScale * 100).roundToInt()}%", settings.densityScale, 0.85f..1.15f) { v ->
                                repository.updateSettings { it.copy(densityScale = v) }
                            }
                        }

                        GlassCard(cornerRadius = 24.dp, padding = PaddingValues(16.dp)) {
                            StudioHeader(Icons.Rounded.Layers, "Bottom Bar Style")
                            Spacer(Modifier.height(10.dp))
                            val barStyles = BarSeparationStyle.entries
                            GlassSegmentedControl(
                                options = barStyles.map { it.label },
                                selectedIndex = barStyles.indexOf(settings.barSeparationStyle).coerceAtLeast(0),
                                onSelect = { idx -> repository.updateSettings { it.copy(barSeparationStyle = barStyles[idx]) } }
                            )
                        }

                        GlassPillButton(
                            label = "Reset to Default",
                            icon = Icons.Rounded.Refresh,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { repository.updateSettings { applyGlassPreset(GlassPreset.DEFAULT_TOPR, it) } }
                        )
                    }
                }
                }
            }
        }
    }
}

/**
 * Interactive Live Optical Lens Sandbox showing the selected Live Background
 * flowing directly behind a draggable thick-glass refracting bar.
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
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var lensSize by remember { mutableStateOf(IntSize.Zero) }
    var lensOrigin by remember { mutableStateOf(Offset.Zero) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }

    val angleRad = palette.gradientAngleDeg * (PI / 180.0)
    val dx = cos(angleRad).toFloat()
    val dy = sin(angleRad).toFloat()

    Box(
        modifier = modifier
            .height(144.dp)
            .onSizeChanged { containerSize = it }
            .drawBehind {
                if (size.width <= 1f || size.height <= 1f) return@drawBehind
                drawOuterOnlyShadow(
                    cornerRadiusPx = boxRadiusPx,
                    elevationDp = 4f + palette.cardDepth3d * 8f,
                    lightAngleDeg = palette.lightAngleDeg,
                    alphaStrength = if (palette.isDark) 0.9f else 0.42f
                )
            }
            .clip(boxShape)
            .border(palette.borderWidthDp.coerceIn(0.6f, 1.6f).dp, palette.borderHighlight, boxShape)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { coords -> rootOrigin = coords.positionInRoot() }
                .drawWithContent {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && (palette.lensEnabled || palette.blurRadiusDp > 0.7f)) {
                        previewBackdrop.record { this@drawWithContent.drawContent() }
                        drawLayer(previewBackdrop)
                    } else {
                        drawContent()
                    }
                }
                .drawBehind {
                    if (size.width <= 1f || size.height <= 1f) return@drawBehind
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
                if (size.width <= 1f || size.height <= 1f) return@Canvas
                val lineCol = palette.accentBright.copy(alpha = if (palette.isDark) 0.22f else 0.20f)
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
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("TOPR · LIVE", color = palette.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.width(8.dp))
                Text("08:45:12", color = palette.accentText, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
            }
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(if (palette.isDark) "DARK GLASS" else "LIGHT GLASS", color = palette.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                Text(if (palette.liveBgEnabled) palette.liveBgStyle.label.uppercase() else "STATIC", color = palette.accentText, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
            }
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 16.dp)
                    .wrapContentWidth()
                    .heightIn(min = 25.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(palette.accent.copy(alpha = 0.78f))
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "DRAG TO BEND LIGHT",
                    color = palette.onAccent,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.9.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        val popScale by animateFloatAsState(
            targetValue = if (previewPop) 1.05f else 1.0f,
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
                .width(228.dp)
                .height(58.dp)
                .onSizeChanged { lensSize = it }
                .onGloballyPositioned { coords -> lensOrigin = coords.positionInRoot() }
                .pointerInput(containerSize, lensSize) {
                    detectDragGestures(
                        onDrag = { change, amount ->
                            change.consume()
                            val maxX = ((containerSize.width - lensSize.width) * 0.5f).coerceAtLeast(0f)
                            val maxY = ((containerSize.height - lensSize.height) * 0.5f).coerceAtLeast(0f)
                            dragOffset = Offset(
                                (dragOffset.x + amount.x).coerceIn(-maxX, maxX),
                                (dragOffset.y + amount.y).coerceIn(-maxY, maxY)
                            )
                        }
                    )
                }
                .drawBehind {
                    if (size.width <= 1f || size.height <= 1f) return@drawBehind
                    drawOuterOnlyShadow(
                        cornerRadiusPx = lensRadiusPx,
                        elevationDp = 5f + palette.barDepth3d * 10f,
                        lightAngleDeg = palette.lightAngleDeg,
                        alphaStrength = if (palette.isDark) 1.0f else 0.45f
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
                backdropLayer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && (palette.lensEnabled || palette.blurRadiusDp > 0.7f)) previewBackdrop else null,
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
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(50.dp)
        )
        val swatchScroll = rememberScrollState()
        Row(
            modifier = Modifier
                .weight(1f)
                .opticalHorizontalScrollEdges(swatchScroll, edgeFadeDp = 18.dp)
                .horizontalScroll(swatchScroll),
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
                            width = if (isSel) 2.4.dp else 1.dp,
                            color = if (isSel) palette.textPrimary else palette.borderSubtle,
                            shape = CircleShape
                        )
                )
            }
        }
        Spacer(Modifier.width(6.dp))
        Text(
            text = "Reset",
            color = palette.accentText,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            modifier = Modifier
                .wateryPress(scaleDown = 0.90f, onClick = onReset)
                .padding(horizontal = 4.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun HslColorSliders(
    slotKey: String,
    color: Color,
    onChange: (Color) -> Unit
) {
    var h by remember(slotKey) {
        val arr = FloatArray(3)
        android.graphics.Color.colorToHSV(color.toArgb(), arr)
        mutableFloatStateOf(arr[0])
    }
    var s by remember(slotKey) {
        val arr = FloatArray(3)
        android.graphics.Color.colorToHSV(color.toArgb(), arr)
        mutableFloatStateOf(arr[1])
    }
    var v by remember(slotKey) {
        val arr = FloatArray(3)
        android.graphics.Color.colorToHSV(color.toArgb(), arr)
        mutableFloatStateOf(arr[2])
    }

    LaunchedEffect(slotKey, color.toArgb()) {
        val targetArgb = color.toArgb()
        val currentArgb = android.graphics.Color.HSVToColor(floatArrayOf(h, s, v))
        val dr = kotlin.math.abs(android.graphics.Color.red(targetArgb) - android.graphics.Color.red(currentArgb))
        val dg = kotlin.math.abs(android.graphics.Color.green(targetArgb) - android.graphics.Color.green(currentArgb))
        val db = kotlin.math.abs(android.graphics.Color.blue(targetArgb) - android.graphics.Color.blue(currentArgb))
        if (dr > 2 || dg > 2 || db > 2) {
            val arr = FloatArray(3)
            android.graphics.Color.colorToHSV(targetArgb, arr)
            if (arr[1] > 0.02f) h = arr[0]
            s = arr[1]
            v = arr[2].coerceAtLeast(0.02f)
        }
    }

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
private fun StudioHeader(icon: ImageVector, title: String) {
    val palette = LocalGlassPalette.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Glass3DIconBadge(icon = icon, size = 30.dp, cornerRadius = 10.dp)
        Spacer(Modifier.width(10.dp))
        Text(
            text = title,
            color = palette.textPrimary,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.ExtraBold,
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
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = valueText,
                color = palette.accentText.copy(alpha = labelAlpha),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            enabled = enabled,
            colors = SliderDefaults.colors(
                thumbColor = palette.accentText,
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
            Text(
                title,
                color = palette.textPrimary,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                subtitle,
                color = palette.textTertiary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(12.dp))
        com.horizon.study.ui.components.GlassLiquidSwitch(
            checked = checked,
            onCheckedChange = onToggle
        )
    }
}

@Composable
private fun StudioCheckRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onToggle: (Boolean) -> Unit
) {
    val palette = LocalGlassPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .wateryPress(scaleDown = 0.97f) { onToggle(!checked) },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onToggle,
            colors = CheckboxDefaults.colors(
                checkedColor = palette.accent,
                uncheckedColor = palette.textTertiary,
                checkmarkColor = palette.onAccent
            )
        )
        Spacer(Modifier.width(4.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                color = palette.textPrimary,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                subtitle,
                color = palette.textTertiary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
