package com.codebyarnob.tvora.ui.components

import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.codebyarnob.tvora.core.model.CompatibilityStatus
import com.codebyarnob.tvora.core.model.PackageRiskLevel
import com.codebyarnob.tvora.core.model.PackageSafetyTier
import com.codebyarnob.tvora.ui.theme.TvoraColors
import com.codebyarnob.tvora.ui.theme.TvoraSemanticColors

enum class GlassElevation {
    FLAT,
    CARD,
    ELEVATED,
    MODAL
}

fun HapticFeedback.confirmIfEnabled(enabled: Boolean) {
    if (enabled) performHapticFeedback(HapticFeedbackType.LongPress)
}

/**
 * Shared multi-layer Liquid Glass surface container with calibrated translucent body,
 * directional specular light catch, and anisotropic rim border.
 */
@Composable
fun TvoraGlassContainer(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    accentBorder: Color? = null,
    elevation: GlassElevation = GlassElevation.CARD,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = TvoraColors.current
    val isDark = colors.canvas.red < 0.2f

    val glassFill = buildGlassFillBrush(isDark, elevation, accentBorder)
    val rimBrush = buildGlassRimBrush(isDark, accentBorder)
    val topSheen = buildTopSpecularBrush(isDark, elevation)

    Box(
        modifier = modifier
            .clip(shape)
            .background(glassFill, shape)
            .border(
                width = when (elevation) {
                    GlassElevation.MODAL, GlassElevation.ELEVATED -> 1.15.dp
                    else -> 0.9.dp
                },
                brush = rimBrush,
                shape = shape
            )
    ) {
        // Directional top-left specular gleam simulating glass refraction
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (elevation == GlassElevation.ELEVATED || elevation == GlassElevation.MODAL) 76.dp else 54.dp)
                .background(topSheen)
        )
        // Subtle bottom inner depth anchor
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            if (isDark) Color(0x36020508) else Color(0x1494A3B8)
                        )
                    )
                )
        )
        content()
    }
}

private fun buildGlassFillBrush(
    isDark: Boolean,
    elevation: GlassElevation,
    accent: Color?
): Brush {
    val tintBoost = accent?.copy(alpha = if (isDark) 0.08f else 0.05f)
    return if (isDark) {
        val topAlpha = when (elevation) {
            GlassElevation.FLAT -> 0.72f
            GlassElevation.CARD -> 0.84f
            GlassElevation.ELEVATED -> 0.90f
            GlassElevation.MODAL -> 0.95f
        }
        val midColor = if (tintBoost != null) Color(0xFF152230) else Color(0xFF131D28)
        Brush.linearGradient(
            colorStops = arrayOf(
                0.00f to Color(0xFF1E2D3D).copy(alpha = topAlpha),
                0.42f to midColor.copy(alpha = (topAlpha - 0.05f).coerceAtLeast(0.6f)),
                0.78f to Color(0xFF0E151E).copy(alpha = (topAlpha - 0.03f).coerceAtLeast(0.62f)),
                1.00f to Color(0xFF0A1017).copy(alpha = (topAlpha + 0.04f).coerceAtMost(0.98f))
            ),
            start = Offset(0f, 0f),
            end = Offset(900f, 900f)
        )
    } else {
        val alpha = when (elevation) {
            GlassElevation.FLAT -> 0.82f
            GlassElevation.CARD -> 0.90f
            GlassElevation.ELEVATED -> 0.94f
            GlassElevation.MODAL -> 0.97f
        }
        Brush.linearGradient(
            colorStops = arrayOf(
                0.00f to Color.White.copy(alpha = alpha),
                0.45f to Color(0xFFF6FAFD).copy(alpha = (alpha - 0.04f).coerceAtLeast(0.75f)),
                1.00f to Color(0xFFEAF1F7).copy(alpha = alpha)
            ),
            start = Offset(0f, 0f),
            end = Offset(900f, 900f)
        )
    }
}

private fun buildGlassRimBrush(isDark: Boolean, accentBorder: Color?): Brush = when {
    accentBorder != null -> Brush.linearGradient(
        colorStops = arrayOf(
            0.00f to accentBorder.copy(alpha = 0.88f),
            0.38f to (if (isDark) Color(0x60FFFFFF) else Color.White).copy(alpha = 0.65f),
            0.75f to accentBorder.copy(alpha = 0.34f),
            1.00f to accentBorder.copy(alpha = 0.16f)
        )
    )
    isDark -> Brush.linearGradient(
        colorStops = arrayOf(
            0.00f to Color(0x62FFFFFF),
            0.28f to Color(0x2EFFFFFF),
            0.70f to Color(0x14FFFFFF),
            1.00f to Color(0x24FFFFFF)
        )
    )
    else -> Brush.linearGradient(
        colorStops = arrayOf(
            0.00f to Color.White,
            0.45f to Color(0xDCE2E8F0),
            1.00f to Color(0x99CBD5E1)
        )
    )
}

private fun buildTopSpecularBrush(isDark: Boolean, elevation: GlassElevation): Brush {
    val peak = when {
        !isDark -> 0.62f
        elevation == GlassElevation.ELEVATED || elevation == GlassElevation.MODAL -> 0.14f
        elevation == GlassElevation.CARD -> 0.11f
        else -> 0.07f
    }
    return Brush.verticalGradient(
        colorStops = arrayOf(
            0.00f to Color.White.copy(alpha = peak),
            0.45f to Color.White.copy(alpha = peak * 0.32f),
            1.00f to Color.Transparent
        )
    )
}

@Composable
fun TvoraCard(
    modifier: Modifier = Modifier,
    accentBorder: Color? = null,
    elevation: GlassElevation = GlassElevation.CARD,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = TvoraColors.current
    TvoraGlassContainer(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        accentBorder = accentBorder,
        elevation = elevation
    ) {
        Surface(
            color = Color.Transparent,
            contentColor = colors.textPrimary,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                content = content
            )
        }
    }
}

@Composable
fun TvoraGroupedSurface(
    modifier: Modifier = Modifier,
    accentBorder: Color? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = TvoraColors.current
    TvoraGlassContainer(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        accentBorder = accentBorder,
        elevation = GlassElevation.CARD
    ) {
        Surface(
            color = Color.Transparent,
            contentColor = colors.textPrimary,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth(), content = content)
        }
    }
}

@Composable
fun TvoraGlassBottomBar(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = TvoraColors.current
    val isDark = colors.canvas.red < 0.2f
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    if (isDark) {
                        listOf(
                            Color(0xE8101822),
                            Color(0xF5090D12)
                        )
                    } else {
                        listOf(
                            Color(0xECFFFFFF),
                            Color(0xF6F1F5F9)
                        )
                    }
                )
            )
    ) {
        // Crisp directional specular top hairline
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            if (isDark) Color(0x52FFFFFF) else Color(0xFFCBD5E1),
                            colors.emerald.copy(alpha = 0.45f),
                            if (isDark) Color(0x45FFFFFF) else Color(0xFFCBD5E1),
                            Color.Transparent
                        )
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
            content = content
        )
    }
}

@Composable
fun TvoraGlassLoadingCard(
    modifier: Modifier = Modifier,
    lines: Int = 3
) {
    val colors = TvoraColors.current
    val transition = rememberInfiniteTransition(label = "tvora_glass_shimmer")
    val phase by transition.animateFloat(
        initialValue = -0.5f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_phase"
    )
    TvoraCard(modifier = modifier) {
        repeat(lines.coerceIn(1, 6)) { idx ->
            val fraction = when (idx) {
                0 -> 0.56f
                lines - 1 -> 0.72f
                else -> 0.94f
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(if (idx == 0) 16.dp else 12.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                colors.surfaceElevated,
                                colors.emerald.copy(alpha = 0.16f),
                                colors.surfaceElevated
                            ),
                            start = Offset(phase * 600f, 0f),
                            end = Offset(phase * 600f + 240f, 60f)
                        )
                    )
            )
            if (idx < lines - 1) Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
fun TvoraActionListRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    activeTint: Boolean = true,
    showDivider: Boolean = true,
    onClick: () -> Unit
) {
    val colors = TvoraColors.current
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val badgeShape = RoundedCornerShape(12.dp)
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(badgeShape)
                    .background(
                        Brush.radialGradient(
                            if (activeTint) {
                                listOf(
                                    colors.emeraldContainer,
                                    colors.emeraldContainer.copy(alpha = 0.65f)
                                )
                            } else {
                                listOf(
                                    colors.surfaceElevated,
                                    colors.surfaceCard
                                )
                            }
                        )
                    )
                    .border(
                        0.8.dp,
                        if (activeTint) colors.emerald.copy(alpha = 0.32f) else colors.border.copy(alpha = 0.5f),
                        badgeShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (activeTint) colors.emerald else colors.textMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.textMuted,
                modifier = Modifier.size(20.dp)
            )
        }
        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                color = colors.border.copy(alpha = 0.42f)
            )
        }
    }
}

@Composable
fun TvoraHeroTvPreview(modifier: Modifier = Modifier) {
    val colors = TvoraColors.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(176.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(168.dp)
        ) {
            val w = size.width
            val h = size.height
            val tvW = w * 0.86f
            val tvH = h * 0.86f
            val left = (w - tvW) / 2f
            val top = 4.dp.toPx()

            drawRoundRect(
                brush = Brush.radialGradient(
                    colors = listOf(colors.emerald.copy(alpha = 0.18f), Color.Transparent),
                    center = Offset(w * 0.5f, top + tvH * 0.48f),
                    radius = tvW * 0.58f
                ),
                topLeft = Offset(0f, 0f),
                size = Size(w, h)
            )

            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF15212B), Color(0xFF0A0F14))
                ),
                topLeft = Offset(left, top),
                size = Size(tvW, tvH),
                cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
            )
            drawRoundRect(
                brush = Brush.linearGradient(
                    listOf(Color(0x66FFFFFF), colors.emerald.copy(alpha = 0.45f), Color(0x20FFFFFF))
                ),
                topLeft = Offset(left, top),
                size = Size(tvW, tvH),
                cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                style = Stroke(width = 1.5.dp.toPx())
            )

            drawRoundRect(
                color = colors.textPrimary.copy(alpha = 0.78f),
                topLeft = Offset(left + 16.dp.toPx(), top + 16.dp.toPx()),
                size = Size(38.dp.toPx(), 10.dp.toPx()),
                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
            )
            repeat(3) { idx ->
                val pillX = left + tvW - 16.dp.toPx() - ((3 - idx) * 22.dp.toPx())
                drawRoundRect(
                    color = colors.border.copy(alpha = 0.85f),
                    topLeft = Offset(pillX, top + 16.dp.toPx()),
                    size = Size(18.dp.toPx(), 8.dp.toPx()),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
            }

            val dockPad = 14.dp.toPx()
            val gap = 8.dp.toPx()
            val tileW = (tvW - dockPad * 2 - gap * 3) / 4f
            val tileH = 38.dp.toPx()
            val tileTop = top + tvH - dockPad - tileH
            val tileTints = listOf(
                colors.emerald.copy(alpha = 0.85f),
                colors.cyan.copy(alpha = 0.65f),
                colors.surfaceElevated.copy(alpha = 0.95f),
                colors.surfaceCard.copy(alpha = 0.95f)
            )
            tileTints.forEachIndexed { idx, col ->
                val x = left + dockPad + idx * (tileW + gap)
                drawRoundRect(
                    color = col,
                    topLeft = Offset(x, tileTop),
                    size = Size(tileW, tileH),
                    cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx())
                )
                if (idx == 0) {
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.88f),
                        topLeft = Offset(x, tileTop),
                        size = Size(tileW, tileH),
                        cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                }
            }

            drawLine(
                color = colors.border,
                start = Offset(w * 0.42f, top + tvH + 10.dp.toPx()),
                end = Offset(w * 0.58f, top + tvH + 10.dp.toPx()),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun TvoraDevGuidePreview(
    stepIndex: Int,
    modifier: Modifier = Modifier
) {
    val colors = TvoraColors.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(112.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(106.dp)
        ) {
            val w = size.width
            val h = size.height
            val screenW = w * 0.82f
            val left = (w - screenW) / 2f
            drawRoundRect(
                color = colors.surfaceElevated,
                topLeft = Offset(left, 2.dp.toPx()),
                size = Size(screenW, h - 4.dp.toPx()),
                cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
            )
            drawRoundRect(
                color = colors.border.copy(alpha = 0.8f),
                topLeft = Offset(left, 2.dp.toPx()),
                size = Size(screenW, h - 4.dp.toPx()),
                cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                style = Stroke(width = 1.2.dp.toPx())
            )

            when (stepIndex) {
                0 -> {
                    repeat(3) { row ->
                        val y = 18.dp.toPx() + row * 18.dp.toPx()
                        drawRoundRect(
                            color = colors.border.copy(alpha = 0.65f),
                            topLeft = Offset(left + 20.dp.toPx(), y),
                            size = Size(screenW * 0.45f, 7.dp.toPx()),
                            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                        )
                    }
                    val hiY = 72.dp.toPx()
                    drawRoundRect(
                        color = colors.emeraldContainer,
                        topLeft = Offset(left + 16.dp.toPx(), hiY),
                        size = Size(screenW - 32.dp.toPx(), 20.dp.toPx()),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                    drawRoundRect(
                        color = colors.emerald,
                        topLeft = Offset(left + 16.dp.toPx(), hiY),
                        size = Size(screenW - 32.dp.toPx(), 20.dp.toPx()),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                        style = Stroke(width = 1.2.dp.toPx())
                    )
                    repeat(7) { dot ->
                        drawCircle(
                            color = colors.emerald,
                            radius = 2.dp.toPx(),
                            center = Offset(left + screenW - 28.dp.toPx() - dot * 6.dp.toPx(), hiY + 10.dp.toPx())
                        )
                    }
                }
                1 -> {
                    val rowY = 40.dp.toPx()
                    drawRoundRect(
                        color = colors.border.copy(alpha = 0.7f),
                        topLeft = Offset(left + 20.dp.toPx(), rowY - 18.dp.toPx()),
                        size = Size(screenW * 0.35f, 7.dp.toPx()),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    )
                    drawRoundRect(
                        color = colors.surfaceCard,
                        topLeft = Offset(left + 16.dp.toPx(), rowY),
                        size = Size(screenW - 32.dp.toPx(), 28.dp.toPx()),
                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                    )
                    drawRoundRect(
                        color = colors.textPrimary.copy(alpha = 0.7f),
                        topLeft = Offset(left + 26.dp.toPx(), rowY + 11.dp.toPx()),
                        size = Size(screenW * 0.42f, 6.dp.toPx()),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    )
                    val swX = left + screenW - 52.dp.toPx()
                    drawRoundRect(
                        color = colors.emerald,
                        topLeft = Offset(swX, rowY + 7.dp.toPx()),
                        size = Size(28.dp.toPx(), 14.dp.toPx()),
                        cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx())
                    )
                    drawCircle(
                        color = Color(0xFF032117),
                        radius = 5.dp.toPx(),
                        center = Offset(swX + 21.dp.toPx(), rowY + 14.dp.toPx())
                    )
                }
                else -> {
                    val dlgW = screenW * 0.72f
                    val dlgLeft = left + (screenW - dlgW) / 2f
                    drawRoundRect(
                        color = colors.surfaceCard,
                        topLeft = Offset(dlgLeft, 14.dp.toPx()),
                        size = Size(dlgW, h - 28.dp.toPx()),
                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                    )
                    drawRoundRect(
                        color = colors.emerald,
                        topLeft = Offset(dlgLeft + 14.dp.toPx(), 42.dp.toPx()),
                        size = Size(10.dp.toPx(), 10.dp.toPx()),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                    )
                    drawRoundRect(
                        color = colors.textSecondary.copy(alpha = 0.7f),
                        topLeft = Offset(dlgLeft + 30.dp.toPx(), 44.dp.toPx()),
                        size = Size(dlgW * 0.55f, 6.dp.toPx()),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    )
                    drawRoundRect(
                        color = colors.emerald,
                        topLeft = Offset(dlgLeft + dlgW - 46.dp.toPx(), 64.dp.toPx()),
                        size = Size(34.dp.toPx(), 16.dp.toPx()),
                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                    )
                }
            }
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    color: Color,
    containerColor: Color,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    val pillShape = RoundedCornerShape(50)
    Surface(
        modifier = modifier.border(
            width = 0.8.dp,
            brush = Brush.linearGradient(
                listOf(color.copy(alpha = 0.55f), color.copy(alpha = 0.18f))
            ),
            shape = pillShape
        ),
        color = Color.Transparent,
        shape = pillShape
    ) {
        Box(
            modifier = Modifier.background(
                Brush.linearGradient(
                    listOf(
                        containerColor.copy(alpha = 0.92f),
                        containerColor.copy(alpha = 0.70f)
                    )
                )
            )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = color,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelMedium,
                    color = color,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun RiskLevelBadge(level: PackageRiskLevel, modifier: Modifier = Modifier) {
    val colors = TvoraColors.current
    val (fg, bg) = when (level) {
        PackageRiskLevel.SAFE_TO_REVIEW -> colors.emerald to colors.emeraldContainer
        PackageRiskLevel.LOW_RISK -> colors.cyan to colors.cyanContainer
        PackageRiskLevel.CAUTION -> colors.amber to colors.amberContainer
        PackageRiskLevel.SYSTEM_CRITICAL -> colors.critical to colors.criticalContainer
        PackageRiskLevel.UNKNOWN -> colors.textSecondary to colors.surfaceElevated
    }
    StatusPill(text = level.label, color = fg, containerColor = bg, modifier = modifier)
}

@Composable
fun SafetyTierBadge(tier: PackageSafetyTier, modifier: Modifier = Modifier) {
    val (fg, bg) = tierColors(tier, TvoraColors.current)
    StatusPill(text = tier.label, color = fg, containerColor = bg, modifier = modifier)
}

fun tierColors(tier: PackageSafetyTier, colors: TvoraSemanticColors): Pair<Color, Color> = when (tier) {
    PackageSafetyTier.SAFE_TO_REVIEW -> colors.emerald to colors.emeraldContainer
    PackageSafetyTier.RECOMMENDED_TO_KEEP -> colors.cyan to colors.cyanContainer
    PackageSafetyTier.CAUTION -> colors.amber to colors.amberContainer
    PackageSafetyTier.SYSTEM_CRITICAL -> colors.critical to colors.criticalContainer
    PackageSafetyTier.UNKNOWN -> colors.textSecondary to colors.surfaceElevated
}

@Composable
fun CompatibilityBadge(status: CompatibilityStatus, modifier: Modifier = Modifier) {
    val colors = TvoraColors.current
    val (fg, bg) = when (status) {
        CompatibilityStatus.FULLY_SUPPORTED -> colors.emerald to colors.emeraldContainer
        CompatibilityStatus.PARTIALLY_SUPPORTED -> colors.cyan to colors.cyanContainer
        CompatibilityStatus.EXPERIMENTAL -> colors.amber to colors.amberContainer
        CompatibilityStatus.UNSUPPORTED -> colors.critical to colors.criticalContainer
    }
    StatusPill(
        text = status.title,
        color = fg,
        containerColor = bg,
        icon = Icons.Rounded.Shield,
        modifier = modifier
    )
}

@Composable
fun TvoraBrandMark(size: Dp = 44.dp) {
    val colors = TvoraColors.current
    Canvas(modifier = Modifier.size(size)) {
        val stroke = size.toPx() * 0.085f
        val left = size.toPx() * 0.14f
        val top = size.toPx() * 0.22f
        val width = size.toPx() * 0.72f
        val height = size.toPx() * 0.50f
        drawRoundRect(
            brush = Brush.linearGradient(listOf(colors.emerald, colors.cyan)),
            topLeft = Offset(left, top),
            size = Size(width, height),
            cornerRadius = CornerRadius(size.toPx() * 0.12f, size.toPx() * 0.12f),
            style = Stroke(width = stroke)
        )
        drawLine(
            color = colors.cyan,
            start = Offset(size.toPx() * 0.34f, size.toPx() * 0.82f),
            end = Offset(size.toPx() * 0.66f, size.toPx() * 0.82f),
            strokeWidth = stroke * 0.85f,
            cap = StrokeCap.Round
        )
        val wave = Path().apply {
            moveTo(left + width * 0.18f, top + height * 0.55f)
            lineTo(left + width * 0.32f, top + height * 0.55f)
            lineTo(left + width * 0.42f, top + height * 0.26f)
            lineTo(left + width * 0.54f, top + height * 0.74f)
            lineTo(left + width * 0.66f, top + height * 0.44f)
            lineTo(left + width * 0.76f, top + height * 0.55f)
            lineTo(left + width * 0.84f, top + height * 0.55f)
        }
        drawPath(
            path = wave,
            color = colors.emerald,
            style = Stroke(width = stroke * 0.78f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
fun RadarDiscoveryPulse(isScanning: Boolean, modifier: Modifier = Modifier) {
    val colors = TvoraColors.current
    val transition = rememberInfiniteTransition(label = "tvora_radar")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = EaseInOutSine),
            repeatMode = RepeatMode.Restart
        ),
        label = "radar_wave"
    )

    Box(
        modifier = modifier.size(84.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(84.dp)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxR = size.minDimension / 2f
            if (isScanning) {
                val r1 = maxR * progress
                val r2 = maxR * ((progress + 0.5f) % 1f)
                drawCircle(
                    color = colors.emerald.copy(alpha = (1f - progress) * 0.48f),
                    radius = r1,
                    center = center,
                    style = Stroke(width = 3f)
                )
                drawCircle(
                    color = colors.cyan.copy(alpha = (1f - ((progress + 0.5f) % 1f)) * 0.38f),
                    radius = r2,
                    center = center,
                    style = Stroke(width = 2.5f)
                )
            } else {
                drawCircle(
                    color = colors.border,
                    radius = maxR * 0.82f,
                    center = center,
                    style = Stroke(width = 2f)
                )
            }
        }
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(if (isScanning) colors.emeraldContainer else colors.surfaceElevated)
                .border(1.dp, if (isScanning) colors.emerald else colors.border, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Tv,
                contentDescription = null,
                tint = if (isScanning) colors.emerald else colors.textSecondary,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    val colors = TvoraColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
            }
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(12.dp))
            trailing()
        }
    }
}

@Composable
fun ErrorNoticeCard(
    title: String,
    message: String,
    remediation: String? = null,
    primaryActionLabel: String? = null,
    onPrimaryAction: (() -> Unit)? = null,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null
) {
    val colors = TvoraColors.current
    TvoraCard(accentBorder = colors.critical.copy(alpha = 0.65f), elevation = GlassElevation.ELEVATED) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = colors.critical
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.critical
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textPrimary
        )
        if (!remediation.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                color = colors.surfaceElevated.copy(alpha = 0.85f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(0.8.dp, colors.border.copy(alpha = 0.6f))
            ) {
                Text(
                    text = remediation,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
        if (primaryActionLabel != null && onPrimaryAction != null) {
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onPrimaryAction,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.emerald,
                        contentColor = Color(0xFF032117)
                    )
                ) {
                    Text(primaryActionLabel)
                }
                if (secondaryActionLabel != null && onSecondaryAction != null) {
                    OutlinedButton(onClick = onSecondaryAction) {
                        Text(secondaryActionLabel)
                    }
                }
            }
        }
    }
}

@Composable
fun StorageUsageMeter(
    usedBytes: Long,
    totalBytes: Long,
    availableLabel: String,
    totalLabel: String
) {
    val colors = TvoraColors.current
    val ratio = if (totalBytes > 0L) (usedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
    val barColor = when {
        ratio >= 0.88f -> colors.critical
        ratio >= 0.72f -> colors.amber
        else -> colors.emerald
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "TV Internal Storage",
                style = MaterialTheme.typography.labelLarge,
                color = colors.textPrimary
            )
            Text(
                text = "$availableLabel free of $totalLabel",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
        }
        LinearProgressIndicator(
            progress = { ratio },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = barColor,
            trackColor = colors.surfaceElevated
        )
    }
}
