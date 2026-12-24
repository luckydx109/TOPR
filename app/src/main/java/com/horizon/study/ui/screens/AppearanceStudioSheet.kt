package com.horizon.study.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RoundedCorner
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.horizon.study.data.AppSettings
import com.horizon.study.data.BarSeparationStyle
import com.horizon.study.data.GlassPreset
import com.horizon.study.data.HorizonRepository
import com.horizon.study.data.MotionStyle
import com.horizon.study.data.ThemeMode
import com.horizon.study.ui.components.Glass3DIconBadge
import com.horizon.study.ui.components.GlassCard
import com.horizon.study.ui.components.GlassIconButton
import com.horizon.study.ui.components.GlassPillButton
import com.horizon.study.ui.components.GlassSegmentedControl
import com.horizon.study.ui.components.wateryPress
import com.horizon.study.ui.theme.LocalGlassPalette
import com.horizon.study.ui.theme.LocalMotionConfig
import kotlin.math.roundToInt

/**
 * Clean, live-preview Appearance Studio allowing full customization of
 * TOPR's glass strength, frost blur, border rim glow, corner roundness,
 * 3D icon glow, bottom bar separation, ambient orbs, and watery bounce physics.
 */
@Composable
fun AppearanceStudioScreen(
    settings: AppSettings,
    repository: HorizonRepository,
    onClose: () -> Unit
) {
    val palette = LocalGlassPalette.current
    val motion = LocalMotionConfig.current
    var previewChecked by remember { mutableStateOf(true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Minimal Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp),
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
                    text = "Appearance",
                    color = palette.textPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp
                )
                Text(
                    text = "Glass · 3D Icons · Watery Motion",
                    color = palette.textTertiary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            GlassIconButton(
                icon = Icons.Rounded.Refresh,
                contentDescription = "Reset Appearance",
                onClick = {
                    repository.updateSettings { s ->
                        s.copy(
                            glassPreset = GlassPreset.EMERALD_CLEAR,
                            glassOpacity = 0.62f,
                            blurRadiusDp = 38f,
                            borderGlow = 0.80f,
                            cornerScale = 1.0f,
                            iconGlow3d = true,
                            iconGlowStrength = 0.85f,
                            showAmbientOrbs = true,
                            motionStyle = MotionStyle.WATERY_BOUNCE,
                            bounceStrength = 0.65f,
                            barSeparationStyle = BarSeparationStyle.FROSTED_FLOAT,
                            barOpacity = 0.90f
                        )
                    }
                }
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // LIVE INTERACTIVE PREVIEW CARD
            GlassCard(cornerRadius = 26.dp, strong = false, padding = PaddingValues(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Glass3DIconBadge(
                        icon = Icons.Rounded.AutoAwesome,
                        size = 42.dp,
                        cornerRadius = 14.dp,
                        emphasized = true
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Live Glass Preview",
                            color = palette.textPrimary,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${settings.glassPreset.label} · ${(settings.glassOpacity * 100).roundToInt()}% · ${settings.motionStyle.label}",
                            color = palette.textSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    val popScale by animateFloatAsState(
                        targetValue = if (previewChecked) 1.0f else 0.90f,
                        animationSpec = motion.floatSpring(),
                        label = "preview_pop"
                    )
                    val chipBg by animateColorAsState(
                        targetValue = if (previewChecked) palette.accent else palette.surfaceGlassStrong,
                        label = "preview_chip_bg"
                    )
                    Box(
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = popScale
                                scaleY = popScale
                            }
                            .clip(RoundedCornerShape(999.dp))
                            .background(chipBg)
                            .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(999.dp))
                            .wateryPress(scaleDown = 0.88f) { previewChecked = !previewChecked }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = "Tap Bounce",
                            color = if (previewChecked) Color.White else palette.textPrimary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Mini frosted nav bar preview
                val barShape = RoundedCornerShape(22.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(
                            elevation = (palette.barShadowElevationDp * 0.6f).dp,
                            shape = barShape,
                            ambientColor = palette.accent.copy(alpha = 0.35f),
                            spotColor = Color.Black.copy(alpha = 0.55f)
                        )
                        .clip(barShape)
                        .background(
                            Brush.verticalGradient(listOf(palette.barBackgroundTop, palette.barBackground))
                        )
                        .border(
                            1.2.dp,
                            Brush.linearGradient(listOf(palette.barBorderTop, palette.borderRimGlow)),
                            barShape
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Glass3DIconBadge(icon = Icons.Rounded.Schedule, size = 32.dp, cornerRadius = 11.dp)
                    Glass3DIconBadge(icon = Icons.Rounded.CheckCircle, size = 32.dp, cornerRadius = 11.dp)
                    Glass3DIconBadge(icon = Icons.Rounded.Timer, size = 36.dp, cornerRadius = 12.dp, emphasized = true)
                    Glass3DIconBadge(icon = Icons.Rounded.Layers, size = 32.dp, cornerRadius = 11.dp)
                }
            }

            // 1. THEME & GLASS PRESET
            GlassCard(cornerRadius = 24.dp, padding = PaddingValues(16.dp)) {
                StudioHeader(Icons.Rounded.Layers, "Theme & Glass Style")
                Spacer(Modifier.height(10.dp))
                val themeModes = ThemeMode.entries
                GlassSegmentedControl(
                    options = listOf("System", "Light", "Dark"),
                    selectedIndex = themeModes.indexOf(settings.themeMode).coerceAtLeast(0),
                    onSelect = { idx -> repository.updateSettings { it.copy(themeMode = themeModes[idx]) } }
                )
                Spacer(Modifier.height(10.dp))
                val presets = GlassPreset.entries
                GlassSegmentedControl(
                    options = presets.map { it.label },
                    selectedIndex = presets.indexOf(settings.glassPreset).coerceAtLeast(0),
                    onSelect = { idx ->
                        val p = presets[idx]
                        repository.updateSettings { s ->
                            when (p) {
                                GlassPreset.EMERALD_CLEAR -> s.copy(glassPreset = p, glassOpacity = 0.62f, borderGlow = 0.80f)
                                GlassPreset.FROSTED_MIST -> s.copy(glassPreset = p, glassOpacity = 0.74f, borderGlow = 0.92f)
                                GlassPreset.DEEP_OBSIDIAN -> s.copy(glassPreset = p, glassOpacity = 0.78f, borderGlow = 0.55f)
                            }
                        }
                    }
                )
            }

            // 2. GLASS STRENGTH, BLUR & RIM GLOW
            GlassCard(cornerRadius = 24.dp, padding = PaddingValues(16.dp)) {
                StudioHeader(Icons.Rounded.BlurOn, "Glass Strength & Frost")
                Spacer(Modifier.height(10.dp))

                StudioSliderRow(
                    label = "Glass Opacity",
                    valueText = "${(settings.glassOpacity * 100).roundToInt()}%",
                    value = settings.glassOpacity,
                    range = 0.25f..0.95f,
                    onChange = { v -> repository.updateSettings { it.copy(glassOpacity = v) } }
                )
                StudioSliderRow(
                    label = "Frost Blur Depth",
                    valueText = "${settings.blurRadiusDp.roundToInt()} dp",
                    value = settings.blurRadiusDp,
                    range = 0f..72f,
                    onChange = { v -> repository.updateSettings { it.copy(blurRadiusDp = v) } }
                )
                StudioSliderRow(
                    label = "Border Rim Glow",
                    valueText = "${(settings.borderGlow * 100).roundToInt()}%",
                    value = settings.borderGlow,
                    range = 0f..1.5f,
                    onChange = { v -> repository.updateSettings { it.copy(borderGlow = v) } }
                )
                StudioSliderRow(
                    label = "Corner Roundness",
                    valueText = "${(settings.cornerScale * 100).roundToInt()}%",
                    value = settings.cornerScale,
                    range = 0.65f..1.35f,
                    onChange = { v -> repository.updateSettings { it.copy(cornerScale = v) } }
                )

                HorizontalDivider(color = palette.divider, modifier = Modifier.padding(vertical = 6.dp))

                StudioSwitchRow(
                    title = "Ambient Glass Orbs",
                    subtitle = "Soft emerald background depth",
                    checked = settings.showAmbientOrbs,
                    onToggle = { on -> repository.updateSettings { it.copy(showAmbientOrbs = on) } }
                )
            }

            // 3. 3D GLASS ICONS & BOTTOM BAR SEPARATION
            GlassCard(cornerRadius = 24.dp, padding = PaddingValues(16.dp)) {
                StudioHeader(Icons.Rounded.RoundedCorner, "Icons & Bottom Bar")
                Spacer(Modifier.height(10.dp))

                StudioSwitchRow(
                    title = "3D Glass-Glow Icons",
                    subtitle = "Specular meniscus, shadow & halo",
                    checked = settings.iconGlow3d,
                    onToggle = { on -> repository.updateSettings { it.copy(iconGlow3d = on) } }
                )
                if (settings.iconGlow3d) {
                    Spacer(Modifier.height(4.dp))
                    StudioSliderRow(
                        label = "Icon Glow Strength",
                        valueText = "${(settings.iconGlowStrength * 100).roundToInt()}%",
                        value = settings.iconGlowStrength,
                        range = 0f..1.5f,
                        onChange = { v -> repository.updateSettings { it.copy(iconGlowStrength = v) } }
                    )
                }

                HorizontalDivider(color = palette.divider, modifier = Modifier.padding(vertical = 8.dp))

                Text(
                    text = "Bottom Bar Separation",
                    color = palette.textSecondary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                val barStyles = BarSeparationStyle.entries
                GlassSegmentedControl(
                    options = barStyles.map { it.label },
                    selectedIndex = barStyles.indexOf(settings.barSeparationStyle).coerceAtLeast(0),
                    onSelect = { idx -> repository.updateSettings { it.copy(barSeparationStyle = barStyles[idx]) } }
                )
                Spacer(Modifier.height(10.dp))
                StudioSliderRow(
                    label = "Bar Frost Opacity",
                    valueText = "${(settings.barOpacity * 100).roundToInt()}%",
                    value = settings.barOpacity,
                    range = 0.68f..0.98f,
                    onChange = { v -> repository.updateSettings { it.copy(barOpacity = v) } }
                )
            }

            // 4. WATERY SMOOTHNESS & BOUNCE PHYSICS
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
                        range = 0.1f..1.0f,
                        onChange = { v -> repository.updateSettings { it.copy(bounceStrength = v) } }
                    )
                }
            }

            GlassPillButton(
                label = "Reset Appearance to Default",
                icon = Icons.Rounded.Refresh,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    repository.updateSettings { s ->
                        s.copy(
                            glassPreset = GlassPreset.EMERALD_CLEAR,
                            glassOpacity = 0.62f,
                            blurRadiusDp = 38f,
                            borderGlow = 0.80f,
                            cornerScale = 1.0f,
                            iconGlow3d = true,
                            iconGlowStrength = 0.85f,
                            showAmbientOrbs = true,
                            motionStyle = MotionStyle.WATERY_BOUNCE,
                            bounceStrength = 0.65f,
                            barSeparationStyle = BarSeparationStyle.FROSTED_FLOAT,
                            barOpacity = 0.90f
                        )
                    }
                }
            )
        }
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
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun StudioSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    val palette = LocalGlassPalette.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                color = palette.textSecondary,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = valueText,
                color = if (palette.isDark) palette.accentBright else palette.accent,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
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
            Text(subtitle, color = palette.textTertiary, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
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
