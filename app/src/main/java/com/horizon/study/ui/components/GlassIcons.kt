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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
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
 * Physically-lit sculpted 3D optical glass icon badge (NO fake blurry circle glow!).
 * Uses a real directional cast shadow, visible extruded glass chamfer lip (driven by iconDepth3d),
 * directional Fresnel specular rim & curved top meniscus (driven by lightAngleDeg),
 * subtle optical prism edge glint, and a dual-layer floating inner glyph.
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
    val depth = if (use3d) palette.iconDepth3d.coerceIn(0f, 1f) else 0f
    val edgeGlow = if (use3d) palette.iconGlowStrength.coerceIn(0f, 1.5f) else 0f
    val coreTint = tint ?: if (emphasized) palette.accent else if (palette.isDark) palette.accentBright else palette.accent
    val scaledRadius = cornerRadius * palette.cornerScale.coerceIn(0.55f, 1.40f)
    val shape = remember(scaledRadius) { RoundedCornerShape(scaledRadius) }

    val lightDir = lightVector(palette.lightAngleDeg)
    val shadowOffsetX = (-lightDir.x * (1.2f + depth * 2.2f)).dp
    val shadowOffsetY = (-lightDir.y * (1.8f + depth * 3.0f)).dp
    val lipPx = if (use3d) (1.2f + depth * 3.6f) else 0f

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        // 1. Real directional drop shadow underneath (tight, grounded — zero fake neon halo)
        if (use3d && depth > 0.05f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .offset(x = shadowOffsetX * 0.55f, y = shadowOffsetY * 0.7f)
                    .shadow(
                        elevation = (2f + depth * 8f).dp,
                        shape = shape,
                        ambientColor = Color.Black.copy(alpha = 0.55f),
                        spotColor = Color.Black.copy(alpha = if (palette.isDark) 0.72f else 0.30f)
                    )
                    .clip(shape)
                    .background(
                        lerp(Color.Black, coreTint, 0.25f)
                            .copy(alpha = (0.28f + depth * 0.34f).coerceIn(0f, 0.65f))
                    )
            )
        }

        // 2. Main sculpted glass tile face
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(shape)
                .background(
                    if (!use3d) {
                        Brush.verticalGradient(
                            listOf(coreTint.copy(alpha = 0.22f), coreTint.copy(alpha = 0.14f))
                        )
                    } else if (emphasized) {
                        Brush.linearGradient(
                            colors = listOf(
                                lerp(coreTint, Color.White, 0.20f),
                                coreTint,
                                lerp(coreTint, Color.Black, 0.42f)
                            ),
                            start = Offset(if (lightDir.x > 0) 0f else 140f, if (lightDir.y > 0) 0f else 140f),
                            end = Offset(if (lightDir.x > 0) 140f else 0f, if (lightDir.y > 0) 140f else 0f)
                        )
                    } else if (palette.isDark) {
                        Brush.linearGradient(
                            colors = listOf(
                                lerp(Color(0xFF1F332C), coreTint, 0.26f).copy(alpha = 0.92f),
                                Color(0xFF101D18).copy(alpha = 0.92f),
                                Color(0xFF070E0C).copy(alpha = 0.96f)
                            )
                        )
                    } else {
                        Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.98f),
                                lerp(Color.White, coreTint, 0.12f),
                                lerp(Color(0xFFD5E1DC), coreTint, 0.10f)
                            )
                        )
                    }
                )
                .border(
                    width = (if (use3d) 1.0f + depth * 0.45f else 0.85f).dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = ((if (palette.isDark) 0.56f else 0.98f) * (0.45f + edgeGlow * 0.45f)).coerceIn(0.18f, 1f)),
                            coreTint.copy(alpha = if (use3d) 0.22f else 0.18f),
                            Color.White.copy(alpha = if (use3d) (0.16f * edgeGlow).coerceIn(0f, 0.34f) else 0.12f)
                        )
                    ),
                    shape = shape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (use3d) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cr = CornerRadius(scaledRadius.toPx(), scaledRadius.toPx())
                    val litStart = Offset(
                        this.size.width * (0.5f + lightDir.x * 0.65f),
                        this.size.height * (0.5f + lightDir.y * 0.65f)
                    )
                    val litEnd = Offset(
                        this.size.width * (0.5f - lightDir.x * 0.65f),
                        this.size.height * (0.5f - lightDir.y * 0.65f)
                    )

                    // Crisp angled meniscus specular highlight band along lit surface (real glass reflection)
                    val sheenH = this.size.height * (0.30f + depth * 0.14f)
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = (if (emphasized) 0.42f else if (palette.isDark) 0.26f else 0.78f) * (0.45f + edgeGlow * 0.4f)),
                                Color.Transparent
                            ),
                            startY = 0f,
                            endY = sheenH
                        ),
                        topLeft = Offset(this.size.width * 0.08f, 1.5f),
                        size = Size(this.size.width * 0.84f, sheenH),
                        cornerRadius = CornerRadius(scaledRadius.toPx() * 0.85f, scaledRadius.toPx() * 0.85f)
                    )

                    // Thick bottom glass chamfer / recessed shadow lip
                    if (lipPx > 0.5f) {
                        drawRoundRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = if (palette.isDark) 0.14f else 0.55f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = if (palette.isDark) 0.46f * depth else 0.18f * depth)
                                ),
                                start = litStart,
                                end = litEnd
                            ),
                            topLeft = Offset(lipPx * 0.5f, lipPx * 0.5f),
                            size = Size(
                                (this.size.width - lipPx).coerceAtLeast(1f),
                                (this.size.height - lipPx).coerceAtLeast(1f)
                            ),
                            cornerRadius = cr,
                            style = Stroke(width = lipPx)
                        )
                    }

                    // Subtle chromatic glass chamfer glint when dispersion enabled
                    if (palette.chromaticDispersion > 0.06f && edgeGlow > 0.1f) {
                        val da = (palette.chromaticDispersion * 0.20f * edgeGlow).coerceIn(0f, 0.26f)
                        drawRoundRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFF67E8F9).copy(alpha = da),
                                    Color.Transparent,
                                    Color(0xFFA7F3D0).copy(alpha = da)
                                ),
                                start = litStart,
                                end = litEnd
                            ),
                            topLeft = Offset(1.5f, 1.5f),
                            size = Size((this.size.width - 3f).coerceAtLeast(1f), (this.size.height - 3f).coerceAtLeast(1f)),
                            cornerRadius = cr,
                            style = Stroke(width = 1.2f)
                        )
                    }
                }
            }

            // Dual-layer sculpted glyph inside the glass tile (directional shadow opposite light!)
            val iconColor = when {
                emphasized -> Color.White
                palette.isDark -> Color(0xFFECF6F2)
                else -> coreTint
            }
            val iconSize = size * 0.54f
            if (use3d && depth > 0.05f) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.Black.copy(alpha = if (palette.isDark || emphasized) 0.44f else 0.15f),
                    modifier = Modifier
                        .size(iconSize)
                        .offset(
                            x = (-lightDir.x * (0.4f + depth * 0.9f)).dp,
                            y = (-lightDir.y * (0.6f + depth * 1.3f)).dp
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
}

/**
 * Physically sculpted 3D nav symbol for the floating lens bottom bar.
 * Zero fake blurry circle halo — uses directional extrusion shadow + watery bounce lift!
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
        targetValue = if (selected) 1.10f + depth * 0.04f else 0.95f,
        animationSpec = motion.floatSpring(),
        label = "nav_icon_scale"
    )
    val liftY by animateDpAsState(
        targetValue = if (selected) (-1.2 - depth * 0.8).dp else 0.dp,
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
        if (use3d && depth > 0.05f) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.Black.copy(alpha = if (selected || palette.isDark) 0.42f * (0.5f + depth * 0.5f) else 0.14f),
                modifier = Modifier
                    .size(22.dp)
                    .offset(
                        x = (-lightDir.x * (0.4f + depth * 0.9f)).dp,
                        y = (-lightDir.y * (0.7f + depth * 1.4f)).dp
                    )
            )
        }
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
    }
}
