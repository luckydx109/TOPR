package com.horizon.study.ui.components

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.horizon.study.data.BarSeparationStyle
import com.horizon.study.ui.theme.HorizonMotion
import com.horizon.study.ui.theme.LocalGlassPalette
import com.horizon.study.ui.theme.LocalMotionConfig
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Dynamic rotatable multi-stop gradient backdrop matching TOPR's logo by default,
 * with user-tunable top/mid/bottom colors, gradient angle, focal center stop,
 * intensity, and optional subtle ambient light orbs (for shining through lens glass!).
 */
@Composable
fun AmbientGlassBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalGlassPalette.current
    val angleRad = palette.gradientAngleDeg * (PI / 180.0)
    val dx = cos(angleRad).toFloat()
    val dy = sin(angleRad).toFloat()
    val centerStop = palette.gradientCenterStop.coerceIn(0.10f, 0.90f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f
                val radius = maxOf(size.width, size.height) * 0.68f
                val start = Offset(cx - dx * radius, cy - dy * radius)
                val end = Offset(cx + dx * radius, cy + dy * radius)
                drawRect(
                    brush = Brush.linearGradient(
                        colorStops = arrayOf(
                            0f to palette.bgTop,
                            centerStop to palette.bgMid,
                            1f to palette.bgBottom
                        ),
                        start = start,
                        end = end
                    )
                )
            }
    ) {
        if (palette.showAmbientOrbs && palette.orbIntensity > 0.02f) {
            val transition = rememberInfiniteTransition(label = "liquid_drift")
            val drift by transition.animateFloat(
                initialValue = -1f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 18_000, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "drift"
            )
            val blurMod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && palette.blurRadiusDp > 1f) {
                Modifier.blur((palette.blurRadiusDp * 0.9f).dp)
            } else Modifier

            Box(modifier = Modifier.fillMaxSize().then(blurMod)) {
                Box(
                    modifier = Modifier
                        .size(400.dp)
                        .align(Alignment.TopStart)
                        .graphicsLayer {
                            translationX = -100f + drift * 34f
                            translationY = -80f + drift * 22f
                        }
                        .background(Brush.radialGradient(listOf(palette.orbPrimary, Color.Transparent)), CircleShape)
                )
                Box(
                    modifier = Modifier
                        .size(370.dp)
                        .align(Alignment.CenterEnd)
                        .graphicsLayer {
                            translationX = 110f - drift * 28f
                            translationY = -30f + drift * 38f
                        }
                        .background(Brush.radialGradient(listOf(palette.orbSecondary, Color.Transparent)), CircleShape)
                )
                Box(
                    modifier = Modifier
                        .size(360.dp)
                        .align(Alignment.BottomStart)
                        .graphicsLayer {
                            translationX = -30f + drift * 40f
                            translationY = 120f - drift * 24f
                        }
                        .background(Brush.radialGradient(listOf(palette.orbTertiary, Color.Transparent)), CircleShape)
                )
            }
        }
        content()
    }
}

/**
 * Physically-lit thick optical glass card / section box.
 * Uses directional cast shadow (cardDepth3d), crisp Fresnel specular rim (lightAngleDeg),
 * thick bevel chamfer shading, and subtle chromatic prism inner edge (when lensOnCardsBevel is ON).
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    strong: Boolean = false,
    padding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalGlassPalette.current
    val scaledRadius = cornerRadius * palette.cornerScale.coerceIn(0.55f, 1.40f)
    val shape: Shape = remember(scaledRadius) { RoundedCornerShape(scaledRadius) }
    val baseFill = if (strong) palette.surfaceGlassStrong else palette.surfaceGlass
    val lightDir = lightVector(palette.lightAngleDeg)
    val depth = palette.cardDepth3d.coerceIn(0f, 1f)
    val glow = palette.borderGlow.coerceIn(0f, 1.5f)
    val borderW = palette.borderWidthDp.dp
    val showThickBevel = palette.lensOnCardsBevel && (depth > 0.04f || palette.glassThickness > 0.04f)

    val clickMod = if (onClick != null) {
        Modifier.wateryPress(scaleDown = 0.97f, onClick = onClick)
    } else Modifier

    val shadowMod = if (depth > 0.08f) {
        Modifier.shadow(
            elevation = (depth * 14f).dp,
            shape = shape,
            ambientColor = Color.Black.copy(alpha = if (palette.isDark) 0.55f else 0.22f),
            spotColor = Color.Black.copy(alpha = if (palette.isDark) 0.72f else 0.26f)
        )
    } else Modifier

    val sheenBrush = Brush.linearGradient(
        colors = if (palette.isDark) {
            listOf(
                Color.White.copy(alpha = palette.glassSheenAlpha * 0.72f),
                Color.Transparent,
                Color.Black.copy(alpha = 0.14f * (0.4f + depth * 0.6f))
            )
        } else {
            listOf(
                Color.White.copy(alpha = (0.55f + glow * 0.18f).coerceAtMost(0.85f)),
                Color.Transparent,
                Color.Black.copy(alpha = 0.04f * depth)
            )
        },
        start = Offset(if (lightDir.x > 0) 0f else 900f, if (lightDir.y > 0) 0f else 600f),
        end = Offset(if (lightDir.x > 0) 900f else 0f, if (lightDir.y > 0) 600f else 0f)
    )

    val specularBorder = BorderStroke(
        width = borderW,
        brush = Brush.linearGradient(
            0f to palette.borderHighlight,
            0.46f to palette.borderSubtle,
            1f to palette.borderRimGlow
        )
    )

    Box(
        modifier = modifier
            .then(clickMod)
            .then(shadowMod)
            .clip(shape)
            .background(baseFill)
            .background(sheenBrush)
            .drawBehind {
                if (showThickBevel) {
                    drawPhysicalGlassBevel(
                        cornerRadius = scaledRadius.toPx(),
                        lightAngleDeg = palette.lightAngleDeg,
                        depth = depth,
                        edgeGlow = glow,
                        thickness = palette.glassThickness,
                        dispersion = if (palette.lensEnabled) palette.chromaticDispersion * 0.75f else 0f,
                        isDark = palette.isDark
                    )
                }
            }
            .border(specularBorder, shape)
    ) {
        Column(modifier = Modifier.padding(padding), content = content)
    }
}

@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    tint: Color? = null,
    accentFill: Boolean = false
) {
    val palette = LocalGlassPalette.current
    val use3d = palette.iconGlow3d
    val depth = if (use3d) palette.iconDepth3d.coerceIn(0f, 1f) else 0f
    val lightDir = lightVector(palette.lightAngleDeg)
    val iconTint = tint ?: if (accentFill) Color.White else palette.textPrimary

    val bgBrush = when {
        accentFill -> Brush.verticalGradient(
            listOf(
                lerp(palette.accent, Color.White, 0.16f),
                palette.accent,
                lerp(palette.accent, Color.Black, 0.36f)
            )
        )
        palette.isDark -> Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.14f),
                palette.surfaceGlassStrong.copy(alpha = 0.90f),
                Color.Black.copy(alpha = 0.34f)
            )
        )
        else -> Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.96f), palette.surfaceGlassStrong)
        )
    }

    val border = if (accentFill) {
        BorderStroke(palette.borderWidthDp.coerceAtMost(1.8f).dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.62f), palette.accent.copy(alpha = 0.4f))))
    } else {
        BorderStroke(palette.borderWidthDp.coerceAtMost(1.8f).dp, Brush.linearGradient(listOf(palette.borderHighlight, palette.borderRimGlow)))
    }

    Box(
        modifier = modifier
            .size(size)
            .wateryPress(scaleDown = 0.87f, onClick = onClick)
            .then(
                if (use3d && depth > 0.08f) {
                    Modifier.shadow(
                        elevation = (depth * 8f).dp,
                        shape = CircleShape,
                        ambientColor = Color.Black.copy(alpha = 0.55f),
                        spotColor = Color.Black.copy(alpha = 0.72f)
                    )
                } else Modifier
            )
            .clip(CircleShape)
            .background(bgBrush)
            .border(border, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (use3d) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawOval(
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = (if (accentFill) 0.36f else if (palette.isDark) 0.22f else 0.72f) * (0.4f + palette.iconGlowStrength * 0.4f)),
                            Color.Transparent
                        )
                    ),
                    topLeft = Offset(this.size.width * 0.16f, 2f),
                    size = Size(this.size.width * 0.68f, this.size.height * 0.38f)
                )
            }
            if (depth > 0.06f) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.Black.copy(alpha = if (accentFill || palette.isDark) 0.38f else 0.14f),
                    modifier = Modifier
                        .size(size * 0.54f)
                        .offset(
                            x = (-lightDir.x * (0.4f + depth * 0.8f)).dp,
                            y = (-lightDir.y * (0.6f + depth * 1.1f)).dp
                        )
                )
            }
        }
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(size * 0.54f)
        )
    }
}

@Composable
fun GlassPillButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    primary: Boolean = false,
    destructive: Boolean = false
) {
    val palette = LocalGlassPalette.current
    val use3d = palette.iconGlow3d
    val depth = if (use3d) palette.cardDepth3d.coerceIn(0f, 1f) else 0f
    val bgBrush = when {
        primary -> Brush.verticalGradient(
            listOf(lerp(palette.accent, Color.White, 0.16f), palette.accent, lerp(palette.accent, Color.Black, 0.34f))
        )
        destructive -> Brush.verticalGradient(
            listOf(
                palette.danger.copy(alpha = if (palette.isDark) 0.32f else 0.18f),
                palette.danger.copy(alpha = if (palette.isDark) 0.20f else 0.10f)
            )
        )
        else -> Brush.verticalGradient(
            listOf(
                palette.surfaceGlassStrong.copy(alpha = (palette.surfaceGlassStrong.alpha + 0.08f).coerceAtMost(0.98f)),
                palette.surfaceGlassStrong
            )
        )
    }
    val fg = when {
        primary -> Color.White
        destructive -> palette.danger
        else -> palette.textPrimary
    }
    val borderBrush = when {
        primary -> Brush.linearGradient(listOf(Color.White.copy(alpha = 0.58f), palette.accent.copy(alpha = 0.42f)))
        destructive -> Brush.linearGradient(listOf(palette.danger.copy(alpha = 0.55f), palette.danger.copy(alpha = 0.25f)))
        else -> Brush.linearGradient(listOf(palette.borderHighlight, palette.borderRimGlow))
    }

    Box(
        modifier = modifier
            .height(44.dp)
            .wateryPress(scaleDown = 0.93f, onClick = onClick)
            .then(
                if (primary && use3d && depth > 0.08f) {
                    Modifier.shadow(
                        elevation = (depth * 9f).dp,
                        shape = RoundedCornerShape(999.dp),
                        ambientColor = Color.Black.copy(alpha = 0.5f),
                        spotColor = Color.Black.copy(alpha = 0.65f)
                    )
                } else Modifier
            )
            .clip(RoundedCornerShape(999.dp))
            .background(bgBrush)
            .border(palette.borderWidthDp.coerceAtMost(1.8f).dp, borderBrush, RoundedCornerShape(999.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (use3d && primary) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.26f), Color.Transparent),
                        endY = this.size.height * 0.48f
                    ),
                    cornerRadius = CornerRadius(this.size.height / 2f, this.size.height / 2f)
                )
            }
        }
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(7.dp))
            }
            Text(
                text = label,
                color = fg,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun GlassSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val motion = LocalMotionConfig.current
    val shape = remember { RoundedCornerShape(999.dp) }
    val outerPadding = 4.dp
    val safeIndex = selectedIndex.coerceIn(0, (options.size - 1).coerceAtLeast(0))

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(42.dp)
            .clip(shape)
            .background(palette.surfaceGlassSubtle)
            .border(1.dp, palette.borderSubtle, shape)
            .padding(outerPadding)
    ) {
        val segmentWidth = maxWidth / options.size.coerceAtLeast(1)
        val indicatorOffset by animateDpAsState(
            targetValue = segmentWidth * safeIndex,
            animationSpec = motion.dpSpring(),
            label = "segment_slide"
        )

        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(segmentWidth)
                .fillMaxHeight()
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (palette.isDark) 0.16f else 0.96f),
                            palette.surfaceGlassStrong
                        )
                    )
                )
                .border(1.dp, palette.borderHighlight, shape)
        )

        Row(modifier = Modifier.fillMaxSize()) {
            options.forEachIndexed { idx, label ->
                val selected = idx == safeIndex
                val textColor by animateColorAsState(
                    targetValue = if (selected) palette.textPrimary else palette.textSecondary,
                    animationSpec = HorizonMotion.crisp(150),
                    label = "seg_color"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(shape)
                        .wateryPress(scaleDown = 0.92f) { onSelect(idx) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = textColor,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun GlassProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 6.dp,
    tint: Color? = null
) {
    val palette = LocalGlassPalette.current
    val fill = tint ?: palette.accent
    val clamped = progress.coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(999.dp))
            .background(if (palette.isDark) Color.White.copy(alpha = 0.14f) else Color(0xFF053325).copy(alpha = 0.11f))
    ) {
        if (clamped > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(fill, if (palette.isDark) lerp(fill, Color.White, 0.42f) else fill.copy(alpha = 0.78f))
                        )
                    )
            )
        }
    }
}

data class NavTabItem(
    val label: String,
    val icon: ImageVector
)

/**
 * Floating Optical Liquid Glass Bottom Section Bar.
 * When a sibling backdropLayer is provided, uses REAL AGSL thick-glass lens refraction (API 33+)
 * so scrolling cards, text, and icons literally bend, magnify, and subtly split into prism edges
 * behind the bar like looking through thick curved glass!
 */
@Composable
fun GlassBottomBar(
    items: List<NavTabItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    backdropLayer: GraphicsLayer? = null,
    backdropOriginInRoot: Offset = Offset.Zero
) {
    val palette = LocalGlassPalette.current
    val motion = LocalMotionConfig.current
    val density = LocalDensity.current
    val pillRadius = (32f * palette.cornerScale.coerceIn(0.65f, 1.30f)).dp
    val innerRadius = (26f * palette.cornerScale.coerceIn(0.65f, 1.30f)).dp
    val pillShape = remember(pillRadius) { RoundedCornerShape(pillRadius) }
    val innerShape = remember(innerRadius) { RoundedCornerShape(innerRadius) }
    val pillRadiusPx = with(density) { pillRadius.toPx() }
    val blurPx = with(density) { palette.blurRadiusDp.dp.toPx() }

    var barPosInRoot by remember { mutableStateOf(Offset.Zero) }
    val barDepth = palette.barDepth3d.coerceIn(0f, 1f)
    val glow = palette.borderGlow.coerceIn(0f, 1.5f)
    val borderWidth = (palette.borderWidthDp * when (palette.barSeparationStyle) {
        BarSeparationStyle.FROSTED_FLOAT -> 1.0f
        BarSeparationStyle.ELEVATED_PILL -> 1.25f
        BarSeparationStyle.ULTRA_FROST -> 1.15f
    }).coerceIn(0.6f, 3.0f).dp

    Box(modifier = modifier.fillMaxWidth()) {
        // Subtle separation gradient scrim below the floating bar so scrolling cards never merge visually
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(108.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            palette.barScrimColor.copy(alpha = palette.barScrimColor.alpha * 0.45f),
                            palette.barScrimColor
                        )
                    )
                )
        )

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .shadow(
                    elevation = palette.barShadowElevationDp.dp,
                    shape = pillShape,
                    ambientColor = Color.Black.copy(alpha = if (palette.isDark) 0.55f else 0.25f),
                    spotColor = Color.Black.copy(alpha = if (palette.isDark) 0.78f else 0.30f)
                )
                .onGloballyPositioned { coords ->
                    barPosInRoot = coords.positionInRoot()
                },
            shape = pillShape,
            color = Color.Transparent,
            shadowElevation = 0.dp,
            border = BorderStroke(
                width = borderWidth,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        palette.barBorderTop,
                        palette.borderSubtle,
                        palette.borderRimGlow
                    )
                )
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(66.dp)
                    .clip(pillShape)
            ) {
                // 1. REAL Optical Lens Refracted Backdrop Layer (bends scrolling content!)
                OpticalBackdropSurface(
                    backdropLayer = backdropLayer,
                    offsetInBackdrop = barPosInRoot - backdropOriginInRoot,
                    cornerRadiusPx = pillRadiusPx,
                    blurPx = blurPx,
                    lensEnabled = palette.lensEnabled,
                    thickness = palette.glassThickness,
                    bendStrength = palette.lensBendStrength,
                    dispersion = palette.chromaticDispersion,
                    magnification = palette.lensMagnification,
                    lightAngleDeg = palette.lightAngleDeg,
                    edgeGlow = glow,
                    depth = barDepth,
                    tintColor = palette.barBackground,
                    isDark = palette.isDark,
                    modifier = Modifier.fillMaxSize()
                )

                // Fallback tint overlay when backdrop layer isn't captured (e.g. API < 31 or lens disabled)
                if (backdropLayer == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(listOf(palette.barBackgroundTop, palette.barBackground))
                            )
                    )
                }

                // 2. Crisp thin specular glass meniscus edge along lit top bevel
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawPhysicalGlassBevel(
                        cornerRadius = pillRadiusPx,
                        lightAngleDeg = palette.lightAngleDeg,
                        depth = barDepth * 0.85f,
                        edgeGlow = glow,
                        thickness = palette.glassThickness * 0.8f,
                        dispersion = if (palette.lensEnabled) palette.chromaticDispersion * 0.5f else 0f,
                        isDark = palette.isDark
                    )
                }

                // 3. Interactive Navigation Slots + High-Contrast Floating Pill Indicator
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(5.dp)
                ) {
                    val slotWidth = maxWidth / items.size.coerceAtLeast(1)
                    val indicatorOffset by animateDpAsState(
                        targetValue = slotWidth * selectedIndex,
                        animationSpec = motion.dpSpring(),
                        label = "nav_slide"
                    )

                    Box(
                        modifier = Modifier
                            .offset(x = indicatorOffset)
                            .width(slotWidth)
                            .fillMaxHeight()
                            .shadow(
                                elevation = (if (barDepth > 0.1f) 3f + barDepth * 6f else 0f).dp,
                                shape = innerShape,
                                ambientColor = Color.Black.copy(alpha = 0.45f),
                                spotColor = Color.Black.copy(alpha = 0.55f)
                            )
                            .clip(innerShape)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        lerp(palette.accent, Color.White, 0.14f),
                                        palette.accent,
                                        lerp(palette.accent, Color.Black, 0.25f)
                                    )
                                )
                            )
                            .border(
                                width = 1.dp,
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.55f),
                                        palette.accent.copy(alpha = 0.40f)
                                    )
                                ),
                                shape = innerShape
                            )
                    )

                    Row(modifier = Modifier.fillMaxSize()) {
                        items.forEachIndexed { idx, item ->
                            val selected = idx == selectedIndex
                            val tint by animateColorAsState(
                                targetValue = if (selected) Color.White else palette.textPrimary.copy(alpha = if (palette.isDark) 0.78f else 0.72f),
                                animationSpec = HorizonMotion.crisp(150),
                                label = "nav_tint"
                            )
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(innerShape)
                                    .wateryPress(scaleDown = 0.88f) { onSelect(idx) },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                GlassNav3DIcon(
                                    icon = item.icon,
                                    contentDescription = item.label,
                                    selected = selected,
                                    tint = tint
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = item.label,
                                    color = tint,
                                    fontSize = 10.5.sp,
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GlassCheckButton(
    checked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 26.dp,
    accentColor: Color? = null,
    checkIcon: ImageVector
) {
    val palette = LocalGlassPalette.current
    val motion = LocalMotionConfig.current
    val activeColor = accentColor ?: palette.accent
    val bg by animateColorAsState(
        targetValue = if (checked) activeColor else Color.Transparent,
        animationSpec = HorizonMotion.crisp(150),
        label = "check_bg"
    )
    val border by animateColorAsState(
        targetValue = if (checked) Color.White.copy(alpha = 0.45f) else palette.textTertiary.copy(alpha = 0.65f),
        animationSpec = HorizonMotion.crisp(150),
        label = "check_border"
    )
    val checkScale by animateFloatAsState(
        targetValue = if (checked) 1f else 0.94f,
        animationSpec = motion.floatSpring(),
        label = "check_scale"
    )

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = checkScale
                scaleY = checkScale
            }
            .wateryPress(scaleDown = 0.80f, onClick = onToggle)
            .clip(CircleShape)
            .background(bg)
            .border(1.8.dp, border, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (checked) {
            Icon(
                imageVector = checkIcon,
                contentDescription = "Completed",
                tint = Color.White,
                modifier = Modifier.size(size * 0.62f)
            )
        }
    }
}
