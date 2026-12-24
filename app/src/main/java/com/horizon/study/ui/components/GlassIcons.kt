package com.horizon.study.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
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
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) scaleDown else 1f,
        animationSpec = motion.pressSpring(),
        label = "watery_press_scale"
    )
    val base = this.graphicsLayer {
        scaleX = scale
        scaleY = scale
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
 * Sculpted 3D Liquid Glass icon badge with ambient outer halo, glass cushion gradient,
 * curved top specular meniscus, bottom inner bounce light, and dual-layer floating icon symbol.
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
    val use3d = palette.iconGlow3d
    val glow = palette.iconGlowStrength.coerceIn(0f, 1.5f)
    val coreTint = tint ?: if (palette.isDark) palette.accentBright else palette.accent
    val scaledRadius = cornerRadius * palette.cornerScale.coerceIn(0.65f, 1.35f)
    val shape = remember(scaledRadius) { RoundedCornerShape(scaledRadius) }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        if (use3d && glow > 0.05f) {
            // Soft outer emerald ambient glow halo behind the 3D jewel badge
            Canvas(
                modifier = Modifier
                    .size(size * 1.48f)
                    .graphicsLayer { alpha = (glow * if (emphasized) 0.85f else 0.52f).coerceIn(0f, 1f) }
            ) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            coreTint.copy(alpha = if (palette.isDark) 0.42f else 0.24f),
                            coreTint.copy(alpha = 0.08f),
                            Color.Transparent
                        )
                    ),
                    radius = this.size.minDimension * 0.5f
                )
            }
        }

        // 3D Glass Cushion Body
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(shape)
                .background(
                    if (!use3d) {
                        Brush.verticalGradient(
                            listOf(coreTint.copy(alpha = 0.16f), coreTint.copy(alpha = 0.10f))
                        )
                    } else if (emphasized) {
                        Brush.verticalGradient(
                            colors = listOf(
                                coreTint.copy(alpha = if (palette.isDark) 0.92f else 0.96f),
                                palette.accent.copy(alpha = if (palette.isDark) 0.86f else 0.92f),
                                Color(0xFF044632).copy(alpha = 0.95f)
                            )
                        )
                    } else if (palette.isDark) {
                        Brush.verticalGradient(
                            colors = listOf(
                                coreTint.copy(alpha = 0.36f),
                                Color(0xFF073125).copy(alpha = 0.86f),
                                Color(0xFF031A13).copy(alpha = 0.94f)
                            )
                        )
                    } else {
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.96f),
                                coreTint.copy(alpha = 0.20f),
                                Color(0xFFE6F5EE).copy(alpha = 0.90f)
                            )
                        )
                    }
                )
                .border(
                    width = if (use3d) 1.15.dp else 0.8.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (palette.isDark) 0.62f * (0.5f + glow * 0.4f).coerceAtMost(1.3f) else 0.98f),
                            coreTint.copy(alpha = if (use3d) 0.38f else 0.20f),
                            coreTint.copy(alpha = if (use3d) 0.60f else 0.22f)
                        )
                    ),
                    shape = shape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (use3d) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Curved upper glass specular meniscus sheen
                    val padX = this.size.width * 0.11f
                    val meniscusH = this.size.height * 0.44f
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (emphasized) 0.48f else if (palette.isDark) 0.34f else 0.82f),
                                Color.White.copy(alpha = 0.04f)
                            ),
                            startY = 0f,
                            endY = meniscusH
                        ),
                        topLeft = Offset(padX, 2f),
                        size = Size(this.size.width - padX * 2f, meniscusH),
                        cornerRadius = CornerRadius(this.size.width * 0.30f, this.size.width * 0.30f)
                    )

                    // Bottom inner bounce rim glow
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                coreTint.copy(alpha = (0.34f * glow).coerceIn(0f, 0.55f))
                            ),
                            startY = this.size.height * 0.55f,
                            endY = this.size.height
                        ),
                        topLeft = Offset(2f, 2f),
                        size = Size(this.size.width - 4f, this.size.height - 4f),
                        cornerRadius = CornerRadius(scaledRadius.toPx(), scaledRadius.toPx()),
                        style = Stroke(width = 2.2f)
                    )
                }
            }

            // Dual-layer icon for crisp 3D depth floating inside the glass
            val iconColor = when {
                emphasized -> Color.White
                palette.isDark -> Color(0xFFECFDF5)
                else -> coreTint
            }
            val iconSize = size * 0.54f
            if (use3d) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.Black.copy(alpha = if (palette.isDark) 0.42f else 0.16f),
                    modifier = Modifier
                        .size(iconSize)
                        .offset(x = 0.7.dp, y = 1.2.dp)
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
}

/**
 * 3D Glass-glow symbol specially crafted for the floating frosted Bottom Navigation Bar.
 * Lifts & springs with watery bounce when selected.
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
    val glow = palette.iconGlowStrength.coerceIn(0f, 1.5f)

    val scale by animateFloatAsState(
        targetValue = if (selected) 1.12f else 0.96f,
        animationSpec = motion.floatSpring(),
        label = "nav_icon_scale"
    )
    val liftY by animateDpAsState(
        targetValue = if (selected) (-1.5).dp else 0.dp,
        animationSpec = motion.dpSpring(),
        label = "nav_icon_lift"
    )

    Box(
        modifier = modifier
            .size(26.dp)
            .offset(y = liftY)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        contentAlignment = Alignment.Center
    ) {
        if (selected && use3d && glow > 0.05f) {
            Canvas(modifier = Modifier.size(34.dp)) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            (if (palette.isDark) palette.accentBright else palette.accent)
                                .copy(alpha = (0.38f * glow).coerceIn(0f, 0.56f)),
                            Color.Transparent
                        )
                    )
                )
            }
        }
        if (use3d) {
            // Subtle extruded shadow layer for crisp 3D pop
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.Black.copy(alpha = if (palette.isDark) 0.45f else 0.14f),
                modifier = Modifier
                    .size(22.dp)
                    .offset(x = 0.5.dp, y = 1.1.dp)
            )
        }
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        if (selected && use3d) {
            // Tiny specular highlight dot at top-left edge for jewel-like finish
            Canvas(modifier = Modifier.size(24.dp)) {
                drawCircle(
                    color = Color.White.copy(alpha = if (palette.isDark) 0.48f else 0.65f),
                    radius = 2.2.dp.toPx(),
                    center = Offset(this.size.width * 0.30f, this.size.height * 0.18f)
                )
            }
        }
    }
}
