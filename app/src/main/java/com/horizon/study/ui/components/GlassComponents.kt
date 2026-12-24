package com.horizon.study.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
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
import androidx.compose.ui.geometry.Offset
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
 * Dynamic rotatable multi-stop gradient backdrop + 4 soft professional Live Animated Backgrounds
 * (Aurora, Mesh, Waves, Bokeh) + optional subtle ambient light orbs.
 */
@Composable
fun AmbientGlassBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalGlassPalette.current
    val fx = com.horizon.study.ui.theme.LocalFx.current
    // Read only while drawing, so scrolling never recomposes the screen.
    val scroll = remember { mutableFloatStateOf(0f) }
    val connection = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                scroll.floatValue += consumed.y
                return Offset.Zero
            }
        }
    }
    val angleRad = palette.gradientAngleDeg * (PI / 180.0)
    val dx = cos(angleRad).toFloat()
    val dy = sin(angleRad).toFloat()
    val centerStop = palette.gradientCenterStop.coerceIn(0.10f, 0.90f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(connection)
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
        if (palette.liveBgEnabled) {
            LiveAnimatedBackground(
                style = palette.liveBgStyle,
                intensity = palette.liveBgIntensity,
                speed = palette.liveBgSpeed
            )
        }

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
            }
        }
        val scrollLight = fx.scrollLight.coerceIn(0f, 1f)
        if (scrollLight > 0f) Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 1f || h <= 1f) return@Canvas
            val shift = scroll.floatValue * 0.35f
            val bendFactor = fx.lightBend.coerceIn(0f, 1f)
            val widthFactor = 0.4f + fx.lightWidth.coerceIn(0f, 1f) * 1.2f
            repeat(3) { i ->
                val y = (h * (0.2f + 0.33f * i) + shift).mod(h * 1.3f) - h * 0.15f
                val bend = h * 0.18f * bendFactor * kotlin.math.sin(shift / 260f + i * 2f)
                val path = Path().apply {
                    moveTo(-w * 0.1f, y)
                    cubicTo(w * 0.3f, y - bend, w * 0.7f, y + bend, w * 1.1f, y - h * 0.08f)
                }
                listOf(90.dp, 44.dp, 3.dp).forEachIndexed { n, t ->
                    drawPath(
                        path,
                        palette.accentBright.copy(alpha = (scrollLight * if (n == 2) 0.22f else 0.05f).coerceIn(0f, 1f)),
                        style = Stroke(t.toPx() * widthFactor, cap = StrokeCap.Round)
                    )
                }
            }
        }
        content()
    }
}

/**
 * Clean crystal-clear Liquid Glass Card / Section Box.
 * Fixed in v1.7.0:
 *  - Uses strictly EXTERIOR-ONLY ClipOp.Difference shadow (zero dark square bleeding through card!)
 *  - Uses seamless soft directional rim (zero thick hard inner rectangle!)
 *  - Automatically inherits Section Bar settings when syncBarToAllUi is checked.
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
    val density = LocalDensity.current
    val scaledRadius = cornerRadius * palette.cornerScale.coerceIn(0.55f, 1.40f)
    val radiusPx = with(density) { scaledRadius.toPx() }
    val shape: Shape = remember(scaledRadius) { RoundedCornerShape(scaledRadius) }
    val baseFill = if (strong) palette.surfaceGlassStrong else palette.surfaceGlass
    val lightDir = lightVector(palette.lightAngleDeg)
    val depth = palette.cardDepth3d.coerceIn(0f, 1f)
    val glow = palette.borderGlow.coerceIn(0f, 1.5f)
    val borderW = palette.borderWidthDp.dp
    val fx = com.horizon.study.ui.theme.LocalFx.current

    val clickMod = if (onClick != null) {
        Modifier.wateryPress(scaleDown = 0.97f, onClick = onClick)
    } else Modifier

    val sheenBrush = Brush.linearGradient(
        colors = if (palette.isDark) {
            listOf(
                Color.White.copy(alpha = palette.glassSheenAlpha * 0.55f),
                Color.Transparent,
                Color.Black.copy(alpha = 0.08f * (0.4f + depth * 0.6f))
            )
        } else {
            listOf(
                Color.White.copy(alpha = (0.48f + glow * 0.14f).coerceAtMost(0.76f)),
                Color.Transparent,
                Color.Black.copy(alpha = 0.03f * depth)
            )
        },
        start = Offset(if (lightDir.x > 0) 0f else 900f, if (lightDir.y > 0) 0f else 600f),
        end = Offset(if (lightDir.x > 0) 900f else 0f, if (lightDir.y > 0) 600f else 0f)
    )

    val specularBorder = BorderStroke(
        width = borderW,
        brush = Brush.linearGradient(
            0f to palette.borderHighlight,
            0.48f to palette.borderSubtle,
            1f to palette.borderRimGlow
        )
    )

    Box(
        modifier = modifier
            .then(clickMod)
            .drawBehind {
                if (fx.outerGlow > 0f) for (i in 1..4) {
                    val d = 3.dp.toPx() * i
                    drawRoundRect(
                        palette.accentBright.copy(alpha = fx.outerGlow * 0.14f / i),
                        topLeft = Offset(-d, -d),
                        size = androidx.compose.ui.geometry.Size(size.width + 2 * d, size.height + 2 * d),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(radiusPx + d),
                        style = Stroke(3.dp.toPx())
                    )
                }
                if (depth > 0.06f) {
                    drawOuterOnlyShadow(
                        cornerRadiusPx = radiusPx,
                        elevationDp = depth * 12f,
                        lightAngleDeg = palette.lightAngleDeg,
                        alphaStrength = if (palette.isDark) 0.92f else 0.45f
                    )
                }
            }
            .clip(shape)
            .background(
                if (palette.syncBarToAllUi) Brush.verticalGradient(listOf(palette.barBackgroundTop, palette.barBackground))
                else androidx.compose.ui.graphics.SolidColor(baseFill)
            )
            .background(sheenBrush)
            .drawBehind {
                if (palette.lensOnCardsBevel && (depth > 0.04f || glow > 0.05f)) {
                    drawSoftGlassRim(
                        cornerRadius = radiusPx,
                        lightAngleDeg = palette.lightAngleDeg,
                        depth = depth * 0.85f,
                        edgeGlow = glow * 0.80f,
                        dispersion = if (palette.lensEnabled) palette.chromaticDispersion * 0.55f else 0f,
                        isDark = palette.isDark
                    )
                }
            }
            .drawBehind {
                val k = fx.edgeRefraction
                if (k > 0f) for (t in listOf(16.dp, 8.dp)) drawRoundRect(
                    Brush.linearGradient(listOf(Color.White.copy(alpha = 0.11f * k), Color.Transparent, palette.accentBright.copy(alpha = 0.10f * k))),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(radiusPx),
                    style = Stroke(t.toPx() * k)
                )
            }
            .border(specularBorder, shape)
    ) {
        Column(modifier = Modifier.padding(padding), content = content)
    }
}

/**
 * Circular Liquid Glass Button (+, Search, Back, Widget, Reset, etc.).
 * Fixed in v1.7.0:
 *  - REMOVED the hard white crescent drawOval sticker!
 *  - Replaced with a full-circle seamless soft radial/directional sheen that merges cleanly into glass!
 *  - Uses exterior-only ClipOp.Difference shadow (zero inner dark disc!).
 */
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
    val density = LocalDensity.current
    val use3d = palette.iconGlow3d
    val depth = if (use3d) palette.iconDepth3d.coerceIn(0f, 1f) else 0f
    val edgeGlow = if (use3d) palette.iconGlowStrength.coerceIn(0f, 1.5f) else 0f
    val lightDir = lightVector(palette.lightAngleDeg)
    val iconTint = tint ?: if (accentFill) Color.White else palette.textPrimary
    val radPx = with(density) { (size / 2f).toPx() }
    val litStart = Offset(if (lightDir.x > 0) 0f else 120f, if (lightDir.y > 0) 0f else 120f)
    val litEnd = Offset(if (lightDir.x > 0) 120f else 0f, if (lightDir.y > 0) 120f else 0f)

    val bgBrush = when {
        accentFill -> Brush.linearGradient(
            colorStops = arrayOf(
                0f to lerp(palette.accent, Color.White, (0.18f * (0.6f + edgeGlow * 0.3f)).coerceAtMost(0.32f)),
                0.50f to palette.accent,
                1f to lerp(palette.accent, Color.Black, 0.26f * (0.5f + depth * 0.5f))
            ),
            start = litStart,
            end = litEnd
        )
        palette.isDark -> Brush.linearGradient(
            colorStops = arrayOf(
                0f to lerp(palette.barTintBase, Color.White, 0.14f * (0.5f + edgeGlow * 0.4f))
                    .copy(alpha = (palette.barOpacity * 0.72f + 0.18f).coerceIn(0.24f, 0.85f)),
                0.52f to palette.barTintBase.copy(alpha = (palette.barOpacity * 0.60f + 0.14f).coerceIn(0.18f, 0.76f)),
                1f to Color.Black.copy(alpha = 0.26f)
            ),
            start = litStart,
            end = litEnd
        )
        else -> Brush.linearGradient(
            colorStops = arrayOf(
                0f to Color.White.copy(alpha = 0.96f),
                0.60f to palette.surfaceGlassStrong.copy(alpha = 0.88f),
                1f to lerp(palette.surfaceGlassStrong, Color(0xFFB5C7BF), 0.16f)
            ),
            start = litStart,
            end = litEnd
        )
    }

    val border = BorderStroke(
        width = palette.borderWidthDp.coerceIn(0.6f, 1.5f).dp,
        brush = Brush.linearGradient(
            colors = if (accentFill) {
                listOf(
                    Color.White.copy(alpha = (0.48f * (0.6f + edgeGlow * 0.3f)).coerceAtMost(0.75f)),
                    palette.accent.copy(alpha = 0.25f)
                )
            } else {
                listOf(palette.borderHighlight, palette.borderSubtle, palette.borderRimGlow)
            },
            start = litStart,
            end = litEnd
        )
    )

    Box(
        modifier = modifier
            .size(size)
            .wateryPress(scaleDown = 0.88f, onClick = onClick)
            .drawBehind {
                if (use3d && depth > 0.06f) {
                    drawOuterOnlyShadow(
                        cornerRadiusPx = radPx,
                        elevationDp = 2f + depth * 6f,
                        lightAngleDeg = palette.lightAngleDeg,
                        alphaStrength = if (palette.isDark) 0.95f else 0.45f
                    )
                }
            }
            .clip(CircleShape)
            .background(bgBrush)
            .border(border, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (use3d && depth > 0.06f) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.Black.copy(alpha = if (accentFill || palette.isDark) 0.28f else 0.12f),
                modifier = Modifier
                    .size(size * 0.54f)
                    .offset(
                        x = (-lightDir.x * (0.3f + depth * 0.65f)).dp,
                        y = (-lightDir.y * (0.45f + depth * 0.9f)).dp
                    )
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
    val density = LocalDensity.current
    val use3d = palette.iconGlow3d
    val depth = if (use3d) palette.cardDepth3d.coerceIn(0f, 1f) else 0f
    val pillRadiusPx = with(density) { 22.dp.toPx() }
    val bgBrush = when {
        primary -> Brush.verticalGradient(
            listOf(lerp(palette.accent, Color.White, 0.15f), palette.accent, lerp(palette.accent, Color.Black, 0.26f))
        )
        destructive -> Brush.verticalGradient(
            listOf(
                palette.danger.copy(alpha = if (palette.isDark) 0.28f else 0.16f),
                palette.danger.copy(alpha = if (palette.isDark) 0.18f else 0.10f)
            )
        )
        else -> Brush.verticalGradient(
            listOf(
                palette.surfaceGlassStrong.copy(alpha = (palette.surfaceGlassStrong.alpha + 0.06f).coerceAtMost(0.95f)),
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
        primary -> Brush.linearGradient(listOf(Color.White.copy(alpha = 0.48f), palette.accent.copy(alpha = 0.30f)))
        destructive -> Brush.linearGradient(listOf(palette.danger.copy(alpha = 0.48f), palette.danger.copy(alpha = 0.20f)))
        else -> Brush.linearGradient(listOf(palette.borderHighlight, palette.borderRimGlow))
    }

    Box(
        modifier = modifier
            .height(44.dp)
            .wateryPress(scaleDown = 0.93f, onClick = onClick)
            .drawBehind {
                if (primary && use3d && depth > 0.06f) {
                    drawOuterOnlyShadow(
                        cornerRadiusPx = pillRadiusPx,
                        elevationDp = 2f + depth * 6f,
                        lightAngleDeg = palette.lightAngleDeg,
                        alphaStrength = if (palette.isDark) 0.85f else 0.42f
                    )
                }
            }
            .clip(RoundedCornerShape(999.dp))
            .background(bgBrush)
            .border(palette.borderWidthDp.coerceIn(0.6f, 1.6f).dp, borderBrush, RoundedCornerShape(999.dp)),
        contentAlignment = Alignment.Center
    ) {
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
                            Color.White.copy(alpha = if (palette.isDark) 0.14f else 0.94f),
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
                            listOf(fill, if (palette.isDark) lerp(fill, Color.White, 0.36f) else fill.copy(alpha = 0.78f))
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
 * Fixed in v1.7.0:
 *  - Single seamless optical glass rim (removed double-stacked bevel seam!)
 *  - Strictly exterior-only shadow (zero inner dark rectangle inside transparent bar!)
 *  - Smooth blended bottom scrim fade (no hard dark cut-off line behind gesture bar!)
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
        BarSeparationStyle.FROSTED_FLOAT -> 0.90f
        BarSeparationStyle.ELEVATED_PILL -> 1.15f
        BarSeparationStyle.ULTRA_FROST -> 1.05f
    }).coerceIn(0.6f, 2.2f).dp

    Box(modifier = modifier.fillMaxWidth()) {
        // Ultra-soft seamless fade behind the floating bar (no hard cut-off band!)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0f to Color.Transparent,
                            0.65f to palette.barScrimColor.copy(alpha = palette.barScrimColor.alpha * 0.42f),
                            1f to palette.barScrimColor
                        )
                    )
                )
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .onGloballyPositioned { coords ->
                    barPosInRoot = coords.positionInRoot()
                }
                .drawBehind {
                    drawOuterOnlyShadow(
                        cornerRadiusPx = pillRadiusPx,
                        elevationDp = palette.barShadowElevationDp * 0.72f,
                        lightAngleDeg = palette.lightAngleDeg,
                        alphaStrength = if (palette.isDark) 1.05f else 0.55f
                    )
                }
                .height(66.dp)
                .clip(pillShape)
                .border(
                    width = borderWidth,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            palette.barBorderTop,
                            palette.borderSubtle,
                            palette.borderRimGlow
                        )
                    ),
                    shape = pillShape
                )
        ) {
            // 1. REAL Optical Lens Refracted Backdrop Layer (single unified rim — zero double stack!)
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
                edgeGlow = glow * 0.78f,
                depth = barDepth,
                tintColor = palette.barBackground,
                isDark = palette.isDark,
                modifier = Modifier.fillMaxSize()
            )

            // Fallback frosted gradient only when sibling backdrop capture is unavailable (API < 31)
            if (backdropLayer == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(listOf(palette.barBackgroundTop, palette.barBackground))
                        )
                )
            }

            // 2. Interactive Navigation Slots + Silky Floating Active Capsule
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
                        .clip(innerShape)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    lerp(palette.accent, Color.White, 0.14f),
                                    palette.accent,
                                    lerp(palette.accent, Color.Black, 0.22f)
                                )
                            )
                        )
                        .border(
                            width = 0.9.dp,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.48f),
                                    palette.accent.copy(alpha = 0.28f)
                                )
                            ),
                            shape = innerShape
                        )
                )

                Row(modifier = Modifier.fillMaxSize()) {
                    items.forEachIndexed { idx, item ->
                        val selected = idx == selectedIndex
                        val tint by animateColorAsState(
                            targetValue = if (selected) Color.White else palette.textPrimary.copy(alpha = if (palette.isDark) 0.80f else 0.72f),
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
        targetValue = if (checked) Color.White.copy(alpha = 0.42f) else palette.textTertiary.copy(alpha = 0.62f),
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
