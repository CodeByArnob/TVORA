package com.codebyarnob.tvora.ui.scan

import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.codebyarnob.tvora.core.model.ScanProgress
import com.codebyarnob.tvora.core.model.ScanStage
import com.codebyarnob.tvora.core.model.ScanStageState
import com.codebyarnob.tvora.core.model.ScanStageStatus
import com.codebyarnob.tvora.ui.components.GlassElevation
import com.codebyarnob.tvora.ui.components.StatusPill
import com.codebyarnob.tvora.ui.components.TvoraCard
import com.codebyarnob.tvora.ui.theme.TvoraColors
import java.util.Locale

@Composable
fun ScanProgressScreen(
    progress: ScanProgress?,
    onTogglePause: () -> Unit = {},
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = TvoraColors.current
    val activeProgress = progress ?: ScanProgress(
        stage = ScanStage.INIT,
        isIndeterminate = true,
        currentOperation = "Initializing scanner..."
    )
    val isPaused = activeProgress.isPaused
    val isCompleted = activeProgress.stage == ScanStage.FINALIZING && activeProgress.percentComplete >= 0.999f
    val animateRadar = !isPaused && !isCompleted

    val lifecycleOwner = LocalContext.current as? LifecycleOwner
    DisposableEffect(lifecycleOwner, isPaused, isCompleted) {
        val observer = LifecycleEventObserver { _, event ->
            if ((event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) &&
                !isPaused && !isCompleted
            ) {
                onTogglePause()
            }
        }
        lifecycleOwner?.lifecycle?.addObserver(observer)
        onDispose { lifecycleOwner?.lifecycle?.removeObserver(observer) }
    }

    val transition = rememberInfiniteTransition(label = "tvora_radar_scan")
    val sweepAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "radar_sweep"
    )
    val ringPulse by transition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ring_pulse"
    )
    val animatedPercent by animateFloatAsState(
        targetValue = activeProgress.percentComplete.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 280),
        label = "pct_anim"
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            TvoraCard(
                accentBorder = colors.emerald.copy(alpha = 0.5f),
                elevation = GlassElevation.ELEVATED
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isPaused) "SCAN PAUSED" else activeProgress.stage.name.replace('_', ' '),
                            style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.4.sp),
                            color = if (isPaused) colors.amber else colors.emerald
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = activeProgress.currentOperation,
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    StatusPill(
                        text = if (activeProgress.isIndeterminate) "Measuring..." else "${(animatedPercent * 100).toInt()}%",
                        color = colors.emerald,
                        containerColor = colors.emeraldContainer
                    )
                }

                Spacer(Modifier.height(16.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(188.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(176.dp)) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val maxR = size.minDimension / 2f - 6.dp.toPx()

                        val rings = listOf(0.32f, 0.55f, 0.78f, 1.0f)
                        rings.forEachIndexed { idx, frac ->
                            val pulseScale = if (animateRadar && idx >= 2) ringPulse else 1f
                            drawCircle(
                                color = if (idx == 3) colors.emerald.copy(alpha = 0.42f) else colors.cyan.copy(alpha = 0.22f),
                                radius = maxR * frac * pulseScale,
                                center = center,
                                style = Stroke(width = if (idx == 3) 2.2.dp.toPx() else 1.2.dp.toPx())
                            )
                        }

                        if (animateRadar) {
                            rotate(degrees = sweepAngle, pivot = center) {
                                drawArc(
                                    brush = Brush.sweepGradient(
                                        0.0f to Color.Transparent,
                                        0.68f to Color.Transparent,
                                        0.92f to colors.emerald.copy(alpha = 0.28f),
                                        1.0f to colors.emerald.copy(alpha = 0.72f)
                                    ),
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = true,
                                    topLeft = Offset(center.x - maxR, center.y - maxR),
                                    size = Size(maxR * 2f, maxR * 2f)
                                )
                                drawLine(
                                    brush = Brush.linearGradient(
                                        listOf(colors.emerald, colors.cyan),
                                        start = center,
                                        end = Offset(center.x + maxR, center.y)
                                    ),
                                    start = center,
                                    end = Offset(center.x + maxR, center.y),
                                    strokeWidth = 2.5.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            }
                        }

                        drawCircle(
                            color = colors.emerald.copy(alpha = if (animateRadar) 0.9f else 0.45f),
                            radius = 7.dp.toPx() * (if (animateRadar) ringPulse else 1f),
                            center = center
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                if (activeProgress.isIndeterminate) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = colors.emerald,
                        trackColor = colors.surfaceElevated
                    )
                } else {
                    LinearProgressIndicator(
                        progress = { animatedPercent },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = colors.emerald,
                        trackColor = colors.surfaceElevated
                    )
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MetricChip(
                        label = "Packages",
                        value = if (activeProgress.totalPackages > 0) {
                            "${activeProgress.packagesScanned} / ${activeProgress.totalPackages}"
                        } else {
                            "${activeProgress.packagesScanned}"
                        }
                    )
                    MetricChip(
                        label = "Files Seen",
                        value = "${activeProgress.filesScanned}"
                    )
                    MetricChip(
                        label = "Elapsed",
                        value = String.format(Locale.US, "%.1fs", activeProgress.elapsedMs / 1000.0)
                    )
                }

                if (activeProgress.currentPackageName.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Inspecting: ${activeProgress.currentPackageName}",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                        color = colors.cyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onTogglePause,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(50)
                    ) {
                        Icon(
                            imageVector = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (isPaused) "Resume" else "Pause")
                    }
                    Button(
                        onClick = onCancel,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.criticalContainer,
                            contentColor = colors.critical
                        )
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Cancel Scan")
                    }
                }
            }
        }

        item {
            TvoraCard {
                Text(
                    text = "10-Stage Inspection Pipeline",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    activeProgress.stageStates.forEach { state ->
                        StageRow(state = state)
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricChip(label: String, value: String) {
    val colors = TvoraColors.current
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
        Text(
            value,
            style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace),
            color = colors.textPrimary
        )
    }
}

@Composable
private fun StageRow(state: ScanStageState) {
    val colors = TvoraColors.current
    val active = state.status == ScanStageStatus.RUNNING
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (active) colors.emeraldContainer.copy(alpha = 0.42f) else Color.Transparent)
            .border(
                width = if (active) 0.8.dp else 0.dp,
                color = if (active) colors.emerald.copy(alpha = 0.45f) else Color.Transparent,
                shape = RoundedCornerShape(12.dp)
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        when (state.status) {
            ScanStageStatus.COMPLETED -> Icon(
                Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = colors.emerald,
                modifier = Modifier.size(18.dp)
            )
            ScanStageStatus.RUNNING -> CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = colors.emerald
            )
            ScanStageStatus.UNSUPPORTED,
            ScanStageStatus.SKIPPED -> Icon(
                Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = colors.amber,
                modifier = Modifier.size(18.dp)
            )
            ScanStageStatus.PENDING -> Icon(
                Icons.Rounded.RadioButtonUnchecked,
                contentDescription = null,
                tint = colors.textMuted,
                modifier = Modifier.size(18.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = state.stage.label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                color = if (active) colors.textPrimary else colors.textSecondary
            )
            if (state.detail.isNotBlank()) {
                Text(
                    text = state.detail,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (state.status == ScanStageStatus.UNSUPPORTED) colors.amber else colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
