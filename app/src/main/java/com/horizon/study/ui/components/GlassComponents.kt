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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.horizon.study.data.BarSeparationStyle
import com.horizon.study.ui.theme.HorizonMotion
import com.horizon.study.ui.theme.LocalGlassPalette
import com.horizon.study.ui.theme.LocalMotionConfig

/**
 * GPU-friendly liquid glass ambient backdrop.
 * Translates pre-shaded blurred orb layers via graphicsLayer (zero per-frame Canvas redraw)
 * and responds live to Appearance blur radius & ambient orb toggles.
 */
@Composable
fun AmbientGlassBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalGlassPalette.current
    val transition = rememberInfiniteTransition(label = "liquid_drift")
    val drift by transition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16_000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "drift"
    )

    val bgBrush = remember(palette.bgTop, palette.bgMid, palette.bgBottom) {
        Brush.linearGradient(
            colors = listOf(palette.bgTop, palette.bgMid, palette.bgBottom),
            start = Offset.Zero,
            end = Offset(900f, 2100f)
        )
    }

    val blurMod = remember(palette.blurRadiusDp) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && palette.blurRadiusDp > 1f) {
            Modifier.blur((palette.blurRadiusDp * 0.85f).dp)
        } else {
            Modifier
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgBrush)
    ) {
        if (palette.showAmbientOrbs) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(blurMod)
            ) {
                Box(
                    modifier = Modifier
                        .size(420.dp)
                        .align(Alignment.TopStart)
                        .graphicsLayer {
                            translationX = -90f + drift * 42f
                            translationY = -70f + drift * 28f
                        }
                        .background(
                            Brush.radialGradient(listOf(palette.orbPrimary, Color.Transparent)),
                            CircleShape
                        )
                )
                Box(
                    modifier = Modifier
                        .size(390.dp)
                        .align(Alignment.CenterEnd)
                        .graphicsLayer {
                            translationX = 110f - drift * 36f
                            translationY = -40f + drift * 48f
                        }
                        .background(
                            Brush.radialGradient(listOf(palette.orbSecondary, Color.Transparent)),
                            CircleShape
                        )
                )
                Box(
                    modifier = Modifier
                        .size(380.dp)
                        .align(Alignment.BottomStart)
                        .graphicsLayer {
                            translationX = -30f + drift * 46f
                            translationY = 120f - drift * 32f
                        }
                        .background(
                            Brush.radialGradient(listOf(palette.orbTertiary, Color.Transparent)),
                            CircleShape
                        )
                )
            }
        }

        // Ultra-subtle satin veil for crisp text readability across both Dark & Light glass
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (palette.isDark) Color.Black.copy(alpha = 0.05f)
                    else Color.White.copy(alpha = 0.14f)
                )
        )

        content()
    }
}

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
    val scaledRadius = cornerRadius * palette.cornerScale.coerceIn(0.65f, 1.35f)
    val shape: Shape = remember(scaledRadius) { RoundedCornerShape(scaledRadius) }
    val baseFill = if (strong) palette.surfaceGlassStrong else palette.surfaceGlass

    val specularBorder = remember(palette.borderHighlight, palette.borderSubtle, palette.borderRimGlow) {
        BorderStroke(
            width = 1.15.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    palette.borderHighlight,
                    palette.borderSubtle,
                    palette.borderRimGlow
                )
            )
        )
    }

    val sheenBrush = remember(palette.isDark, palette.glassSheenAlpha) {
        Brush.linearGradient(
            colors = if (palette.isDark) {
                listOf(
                    Color.White.copy(alpha = palette.glassSheenAlpha),
                    Color(0xFF6EE7B7).copy(alpha = palette.glassSheenAlpha * 0.32f),
                    Color.Transparent
                )
            } else {
                listOf(
                    Color.White.copy(alpha = palette.glassSheenAlpha),
                    Color.White.copy(alpha = palette.glassSheenAlpha * 0.28f),
                    Color.Transparent
                )
            },
            start = Offset(0f, 0f),
            end = Offset(600f, 500f)
        )
    }

    val clickMod = if (onClick != null) {
        Modifier.wateryPress(scaleDown = 0.97f, onClick = onClick)
    } else Modifier

    Box(
        modifier = modifier
            .then(clickMod)
            .clip(shape)
            .background(baseFill)
            .background(sheenBrush)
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
    val glow = palette.iconGlowStrength.coerceIn(0f, 1.5f)
    val iconTint = tint ?: if (accentFill) Color.White else palette.textPrimary

    val bgBrush = when {
        accentFill -> Brush.verticalGradient(
            listOf(
                Color(0xFF34D399).copy(alpha = 0.96f),
                palette.accent,
                Color(0xFF044632)
            )
        )
        palette.isDark -> Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.16f),
                palette.surfaceGlassStrong,
                Color(0xFF042118).copy(alpha = 0.88f)
            )
        )
        else -> Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.96f),
                palette.surfaceGlassStrong
            )
        )
    }

    val border = if (accentFill) {
        BorderStroke(1.1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.65f), palette.accent.copy(alpha = 0.55f))))
    } else {
        BorderStroke(1.1.dp, Brush.linearGradient(listOf(palette.borderHighlight, palette.borderRimGlow)))
    }

    Box(
        modifier = modifier
            .size(size)
            .wateryPress(scaleDown = 0.87f, onClick = onClick)
            .then(
                if (use3d && accentFill && glow > 0.05f) {
                    Modifier.shadow(
                        elevation = (8f * glow).dp,
                        shape = CircleShape,
                        ambientColor = palette.accent,
                        spotColor = palette.accent
                    )
                } else Modifier
            )
            .clip(CircleShape)
            .background(bgBrush)
            .border(border, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (use3d) {
            // Subtle glossy top crescent reflection inside circular button
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawOval(
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (accentFill) 0.42f else if (palette.isDark) 0.24f else 0.72f),
                            Color.Transparent
                        )
                    ),
                    topLeft = Offset(this.size.width * 0.18f, 2f),
                    size = Size(this.size.width * 0.64f, this.size.height * 0.42f)
                )
            }
            // Subtle 3D extruded shadow beneath glyph
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.Black.copy(alpha = if (accentFill || palette.isDark) 0.36f else 0.12f),
                modifier = Modifier
                    .size(size * 0.54f)
                    .offset(x = 0.6.dp, y = 1.1.dp)
            )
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
    val bgBrush = when {
        primary -> Brush.verticalGradient(
            listOf(Color(0xFF28C38A), palette.accent, Color(0xFF065B40))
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
        primary -> Brush.linearGradient(listOf(Color.White.copy(alpha = 0.55f), palette.accent.copy(alpha = 0.4f)))
        destructive -> Brush.linearGradient(listOf(palette.danger.copy(alpha = 0.55f), palette.danger.copy(alpha = 0.25f)))
        else -> Brush.linearGradient(listOf(palette.borderHighlight, palette.borderRimGlow))
    }

    Box(
        modifier = modifier
            .height(44.dp)
            .wateryPress(scaleDown = 0.93f, onClick = onClick)
            .then(
                if (primary && use3d) {
                    Modifier.shadow(
                        elevation = (7f * palette.iconGlowStrength.coerceIn(0f, 1.3f)).dp,
                        shape = RoundedCornerShape(999.dp),
                        ambientColor = palette.accent,
                        spotColor = palette.accent
                    )
                } else Modifier
            )
            .clip(RoundedCornerShape(999.dp))
            .background(bgBrush)
            .border(1.1.dp, borderBrush, RoundedCornerShape(999.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (use3d && primary) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.28f), Color.Transparent),
                        endY = this.size.height * 0.50f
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
                        fontSize = 12.5.sp,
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
                            listOf(fill, if (palette.isDark) Color(0xFF9CE8C8) else fill.copy(alpha = 0.78f))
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
 * Distinct, elevated, richly frosted floating Bottom Navigation Bar with
 * soft backdrop separation scrim (so scrolling cards never merge visually with the bar),
 * top-lit double glass rim, subtle emerald glow, watery spring pill slide, and 3D icons.
 */
@Composable
fun GlassBottomBar(
    items: List<NavTabItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val motion = LocalMotionConfig.current
    val pillRadius = (32f * palette.cornerScale.coerceIn(0.75f, 1.25f)).dp
    val innerRadius = (26f * palette.cornerScale.coerceIn(0.75f, 1.25f)).dp
    val pillShape = remember(pillRadius) { RoundedCornerShape(pillRadius) }
    val innerShape = remember(innerRadius) { RoundedCornerShape(innerRadius) }

    Box(modifier = modifier.fillMaxWidth()) {
        // Separation backdrop scrim beneath the floating bar so scrolling cards soften & never merge
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(112.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            palette.barScrimColor.copy(alpha = palette.barScrimColor.alpha * 0.48f),
                            palette.barScrimColor
                        )
                    )
                )
        )

        val borderWidth = when (palette.barSeparationStyle) {
            BarSeparationStyle.FROSTED_FLOAT -> 1.3.dp
            BarSeparationStyle.ELEVATED_PILL -> 1.6.dp
            BarSeparationStyle.ULTRA_FROST -> 1.5.dp
        }

        // Elevated frosted capsule dock
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .shadow(
                    elevation = palette.barShadowElevationDp.dp,
                    shape = pillShape,
                    ambientColor = if (palette.isDark) palette.accent.copy(alpha = 0.45f) else Color(0xFF04251B).copy(alpha = 0.30f),
                    spotColor = Color.Black.copy(alpha = if (palette.isDark) 0.72f else 0.28f)
                ),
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
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(palette.barBackgroundTop, palette.barBackground)
                        )
                    )
            ) {
                // Fine frosted specular top highlight edge along the dock
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                ) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (palette.isDark) 0.14f else 0.72f),
                                Color.Transparent
                            )
                        ),
                        cornerRadius = CornerRadius(pillRadius.toPx(), pillRadius.toPx())
                    )
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(66.dp)
                        .padding(5.dp)
                ) {
                    val slotWidth = maxWidth / items.size.coerceAtLeast(1)
                    val indicatorOffset by animateDpAsState(
                        targetValue = slotWidth * selectedIndex,
                        animationSpec = motion.dpSpring(),
                        label = "nav_slide"
                    )

                    // 3D Active Floating Liquid Capsule
                    Box(
                        modifier = Modifier
                            .offset(x = indicatorOffset)
                            .width(slotWidth)
                            .fillMaxHeight()
                            .clip(innerShape)
                            .background(
                                Brush.verticalGradient(
                                    colors = if (palette.isDark) {
                                        listOf(
                                            palette.accentBright.copy(alpha = 0.26f),
                                            palette.accent.copy(alpha = 0.28f),
                                            Color(0xFF043D2B).copy(alpha = 0.55f)
                                        )
                                    } else {
                                        listOf(
                                            Color.White.copy(alpha = 0.92f),
                                            palette.accent.copy(alpha = 0.18f)
                                        )
                                    }
                                )
                            )
                            .border(
                                width = 1.1.dp,
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = if (palette.isDark) 0.44f else 0.95f),
                                        palette.accent.copy(alpha = if (palette.isDark) 0.48f else 0.28f)
                                    )
                                ),
                                shape = innerShape
                            )
                    )

                    Row(modifier = Modifier.fillMaxSize()) {
                        items.forEachIndexed { idx, item ->
                            val selected = idx == selectedIndex
                            val tint by animateColorAsState(
                                targetValue = if (selected) palette.accentBright.takeIf { palette.isDark } ?: palette.accent else palette.textSecondary,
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
