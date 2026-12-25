package com.horizon.study.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.horizon.study.ui.theme.LocalGlassPalette
import com.horizon.study.ui.theme.LocalMotionConfig

/**
 * Watery tactile press bounce modifier — reacts dynamically to Appearance MotionStyle & bounce strength.
 */
fun Modifier.wateryPress(
    scaleDown: Float = 0.92f,
    onClick: (() -> Unit)? = null
): Modifier = composed {
    val motion = LocalMotionConfig.current
    val morph = com.horizon.study.ui.theme.LocalFx.current.pressMorph.coerceIn(0f, 1f)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) scaleDown else 1f,
        animationSpec = motion.pressSpring(),
        label = "watery_press_scale"
    )
    val base = this.graphicsLayer {
        scaleX = (scale + (1f - scale) * morph * 0.65f).coerceIn(0.82f, 1.03f)
        scaleY = scale.coerceIn(0.80f, 1.02f)
    }
    if (onClick != null) {
        base.clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick
        )
    } else {
        base
    }
}

/**
 * Seamless sculpted 3D optical glass icon badge.
 * Fixed in v1.7.0:
 *  - ZERO hard-edged oval/meniscus cap (uses full-surface silky directional gradient)
 *  - ZERO dark filled box behind translucent icon (uses ClipOp.Difference exterior-only shadow)
 *  - Unified with Light Source Angle, Icon Depth, Border Glow & Master Sync toggle.
 */
@Composable
fun Glass3DIconBadge(
    icon: ImageVector,
    contentDescription: String? = null,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    cornerRadius: Dp = 12.dp,
    tint: Color? = null,
    emphasized: Boolean = false
) {
    val palette = LocalGlassPalette.current
    val cs = com.horizon.study.ui.theme.LocalFx.current.controlStyle
    val density = LocalDensity.current
    val use3d = palette.iconGlow3d
    val depth = if (use3d) cs.depth3d.coerceIn(0f, 1f) else 0f
    val edgeGlow = if (use3d) cs.innerLight.coerceIn(0f, 1.4f) else 0f
    val coreTint = tint ?: if (emphasized) palette.accent else if (palette.isDark) palette.accentBright else palette.accent
    val scaledRadius = cornerRadius * cs.cornerScale.coerceIn(0.45f, 1.45f)
    val radiusPx = with(density) { scaledRadius.toPx() }
    val shape = remember(scaledRadius) { RoundedCornerShape(scaledRadius) }

    val lightDir = lightVector(palette.lightAngleDeg)
    val litStart = Offset(if (lightDir.x > 0) 0f else 120f, if (lightDir.y > 0) 0f else 120f)
    val litEnd = Offset(if (lightDir.x > 0) 120f else 0f, if (lightDir.y > 0) 120f else 0f)

    Box(
        modifier = modifier
            .size(size)
            .drawBehind {
                if (this@drawBehind.size.width <= 1f) return@drawBehind
                drawShapeOuterGlow(radiusPx, cs.outerGlow, coreTint)
                if (use3d && depth > 0.04f) {
                    drawOuterOnlyShadow(
                        cornerRadiusPx = radiusPx,
                        elevationDp = 1.5f + depth * 6.5f,
                        lightAngleDeg = palette.lightAngleDeg,
                        alphaStrength = if (palette.isDark) 0.94f else 0.48f
                    )
                }
            }
            .clip(shape)
            .background(
                if (!use3d) {
                    val baseCol = lerp(palette.surfaceGlassStrong, coreTint, cs.tintMix.coerceIn(0f, 1f))
                    Brush.linearGradient(
                        listOf(baseCol.copy(alpha = cs.opacity.coerceIn(0.18f, 0.98f)), baseCol.copy(alpha = (cs.opacity * 0.88f).coerceIn(0.14f, 0.96f))),
                        start = litStart,
                        end = litEnd
                    )
                } else if (emphasized) {
                    Brush.linearGradient(
                        colorStops = arrayOf(
                            0f to lerp(coreTint, Color.White, (0.20f * (0.6f + edgeGlow * 0.35f)).coerceAtMost(0.38f)),
                            0.48f to coreTint.copy(alpha = (0.45f + cs.opacity * 0.55f).coerceIn(0.35f, 1f)),
                            1f to lerp(coreTint, Color.Black, 0.28f * (0.5f + depth * 0.5f))
                        ),
                        start = litStart,
                        end = litEnd
                    )
                } else if (palette.isDark) {
                    val baseTint = lerp(palette.barTintBase, coreTint, cs.tintMix.coerceIn(0f, 1f) * 0.55f)
                    Brush.linearGradient(
                        colorStops = arrayOf(
                            0f to lerp(baseTint, Color.White, 0.12f * (0.45f + edgeGlow * 0.45f))
                                .copy(alpha = (0.20f + cs.opacity * 0.76f).coerceIn(0.12f, 0.98f)),
                            0.55f to baseTint.copy(alpha = (0.14f + cs.opacity * 0.72f).coerceIn(0.10f, 0.94f)),
                            1f to Color.Black.copy(alpha = (0.18f + depth * 0.28f).coerceIn(0.10f, 0.54f))
                        ),
                        start = litStart,
                        end = litEnd
                    )
                } else {
                    val baseTint = lerp(Color.White, coreTint, cs.tintMix.coerceIn(0f, 1f) * 0.45f)
                    Brush.linearGradient(
                        colorStops = arrayOf(
                            0f to Color.White.copy(alpha = (0.48f + cs.opacity * 0.50f).coerceAtMost(0.99f)),
                            0.58f to baseTint.copy(alpha = (0.42f + cs.opacity * 0.50f).coerceAtMost(0.96f)),
                            1f to lerp(Color(0xFFD5E1DC), coreTint, cs.tintMix * 0.35f).copy(alpha = (0.48f + cs.opacity * 0.46f).coerceAtMost(0.96f))
                        ),
                        start = litStart,
                        end = litEnd
                    )
                }
            )
            .drawBehind {
                if (use3d && this@drawBehind.size.width > 1f) {
                    drawOpticalGlassBevel(
                        cornerRadiusPx = radiusPx,
                        thickness = cs.glassThickness * 0.88f,
                        innerLight = edgeGlow,
                        bend = cs.bend,
                        magnification = cs.magnification,
                        lightAngleDeg = palette.lightAngleDeg,
                        isDark = palette.isDark,
                        dispersion = cs.dispersion,
                        blurHint = cs.blurDp / 36f,
                        tintMix = cs.tintMix,
                        accentColor = coreTint
                    )
                }
            }
            .border(
                width = cs.borderWidthDp.coerceIn(0.4f, 3.4f).dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = ((if (palette.isDark) 0.38f else 0.92f) * (0.38f + edgeGlow * 0.44f)).coerceIn(0.12f, 0.95f)),
                        coreTint.copy(alpha = 0.14f + cs.tintMix * 0.22f),
                        Color.White.copy(alpha = (0.12f * edgeGlow).coerceIn(0f, 0.30f))
                    ),
                    start = litStart,
                    end = litEnd
                ),
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        val iconColor = when {
            emphasized -> palette.onAccent
            palette.isDark -> Color(0xFFECF6F2)
            else -> coreTint
        }
        val rimInset = shapeSafeInset(cs, scale = 0.62f)
        val iconSize = (size - rimInset * 1.6f).coerceIn(size * 0.34f, size * 0.52f)
        if (use3d && depth > 0.06f) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.Black.copy(alpha = if (palette.isDark || emphasized) 0.26f else 0.11f),
                modifier = Modifier
                    .size(iconSize)
                    .offset(
                        x = (-lightDir.x * (0.22f + depth * 0.40f)).dp,
                        y = (-lightDir.y * (0.32f + depth * 0.55f)).dp
                    )
            )
        }
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconColor,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Seamless 3D nav symbol for the floating lens bottom bar.
 */
@Composable
fun GlassNav3DIcon(
    icon: ImageVector,
    contentDescription: String,
    selected: Boolean,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val motion = LocalMotionConfig.current
    val use3d = palette.iconGlow3d
    val depth = if (use3d) palette.iconDepth3d.coerceIn(0f, 1f) else 0f
    val lightDir = lightVector(palette.lightAngleDeg)

    val scale by animateFloatAsState(
        targetValue = if (selected) 1.07f + depth * 0.04f else 0.95f,
        animationSpec = motion.floatSpring(),
        label = "nav_icon_scale"
    )
    val liftY by animateDpAsState(
        targetValue = if (selected) (-0.9 - depth * 0.6).dp else 0.dp,
        animationSpec = motion.dpSpring(),
        label = "nav_icon_lift"
    )

    Box(
        modifier = modifier
            .size(28.dp)
            .offset(y = liftY)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        contentAlignment = Alignment.Center
    ) {
        if (use3d && depth > 0.06f) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.Black.copy(alpha = if (selected || palette.isDark) 0.24f * (0.4f + depth * 0.6f) else 0.11f),
                modifier = Modifier
                    .size(21.dp)
                    .offset(
                        x = (-lightDir.x * (0.22f + depth * 0.42f)).dp,
                        y = (-lightDir.y * (0.34f + depth * 0.58f)).dp
                    )
            )
        }
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(21.dp)
        )
    }
}
