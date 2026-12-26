package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.AiProvider
import com.example.data.model.TaskStatus
import com.example.ui.theme.AmberQuartz
import com.example.ui.theme.AmberQuartzDim
import com.example.ui.theme.ChronoMint
import com.example.ui.theme.ChronoMintDim
import com.example.ui.theme.CoralSignal
import com.example.ui.theme.CoralSignalDim
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.ElectricIndigoDim
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.SlateTextSecondary
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceLow
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun statusColor(status: TaskStatus): Color = when (status) {
    TaskStatus.QUEUED -> ChronoMint
    TaskStatus.WAKING_UP -> AmberQuartz
    TaskStatus.RUNNING -> ElectricIndigo
    TaskStatus.RETRYING -> AmberQuartz
    TaskStatus.COMPLETED -> ChronoMint
    TaskStatus.FAILED -> CoralSignal
    TaskStatus.PAUSED -> SlateTextSecondary
}

fun statusContainerColor(status: TaskStatus): Color = when (status) {
    TaskStatus.QUEUED -> ChronoMintDim
    TaskStatus.WAKING_UP -> AmberQuartzDim
    TaskStatus.RUNNING -> ElectricIndigoDim
    TaskStatus.RETRYING -> AmberQuartzDim
    TaskStatus.COMPLETED -> ChronoMintDim
    TaskStatus.FAILED -> CoralSignalDim
    TaskStatus.PAUSED -> SurfaceElevated
}

@Composable
fun PrecisionCard(
    modifier: Modifier = Modifier,
    borderColor: Color = OutlineSubtle,
    containerColor: Color = SurfaceLow,
    cornerRadius: Dp = 20.dp,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        content = content,
    )
}

@Composable
fun StatusBadge(
    status: TaskStatus,
    modifier: Modifier = Modifier,
    labelOverride: String? = null,
) {
    val fg = statusColor(status)
    val bg = statusContainerColor(status)
    val pulseAlpha = if (status.isActive) {
        val transition = rememberInfiniteTransition(label = "status_pulse")
        val a by transition.animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(750, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "dot_alpha",
        )
        a
    } else {
        1f
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(100.dp),
        color = bg,
        border = BorderStroke(0.5.dp, fg.copy(alpha = 0.32f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .alpha(pulseAlpha)
                    .background(fg, CircleShape)
            )
            Text(
                text = (labelOverride ?: status.label).uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = fg,
            )
        }
    }
}

@Composable
fun ProviderPill(
    provider: AiProvider,
    modelName: String? = null,
    modifier: Modifier = Modifier,
) {
    val accent = if (provider == AiProvider.GEMINI) ChronoMint else ElectricIndigo
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = SurfaceElevated,
        border = BorderStroke(0.5.dp, accent.copy(alpha = 0.25f)),
    ) {
        Text(
            text = if (modelName.isNullOrBlank()) provider.shortLabel else "${provider.shortLabel} · $modelName",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            maxLines = 1,
        )
    }
}

@Composable
fun ChronoCountdownRing(
    progress: Float,
    modifier: Modifier = Modifier,
    accentColor: Color = ChronoMint,
    secondaryColor: Color = ElectricIndigo,
    strokeWidth: Dp = 6.dp,
    content: @Composable () -> Unit,
) {
    val clamped = progress.coerceIn(0f, 1f)
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx + 6.dp.toPx()
            val arcDiameter = (size.minDimension - inset * 2f).coerceAtLeast(10f)
            val topLeft = Offset((size.width - arcDiameter) / 2f, (size.height - arcDiameter) / 2f)
            val arcSize = Size(arcDiameter, arcDiameter)
            val center = Offset(size.width / 2f, size.height / 2f)
            val tickOuter = size.minDimension / 2f
            val tickInnerMajor = tickOuter - 5.dp.toPx()
            val tickInnerMinor = tickOuter - 3.dp.toPx()

            // Outer precision horology tick ring
            for (i in 0 until 60) {
                val angle = (i * 6.0 - 90.0) * PI / 180.0
                val isMajor = i % 5 == 0
                val inner = if (isMajor) tickInnerMajor else tickInnerMinor
                drawLine(
                    color = if (isMajor) Color(0xFF2D3849) else Color(0xFF171E28),
                    start = Offset(
                        center.x + (cos(angle) * inner).toFloat(),
                        center.y + (sin(angle) * inner).toFloat(),
                    ),
                    end = Offset(
                        center.x + (cos(angle) * tickOuter).toFloat(),
                        center.y + (sin(angle) * tickOuter).toFloat(),
                    ),
                    strokeWidth = if (isMajor) 1.5.dp.toPx() else 1.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }

            // Track ring
            drawArc(
                color = Color(0xFF141B24),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )

            // Active luminous sweep arc
            val sweep = (clamped * 360f).coerceAtLeast(6f)
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(accentColor, secondaryColor, accentColor),
                ),
                startAngle = -90f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )

            // Glowing tip node
            val endAngleRad = (-90f + sweep) * PI / 180.0
            val radius = arcDiameter / 2f
            val tip = Offset(
                center.x + (cos(endAngleRad) * radius).toFloat(),
                center.y + (sin(endAngleRad) * radius).toFloat(),
            )
            drawCircle(color = accentColor.copy(alpha = 0.25f), radius = strokePx * 1.45f, center = tip)
            drawCircle(color = accentColor, radius = strokePx * 0.65f, center = tip)
        }
        content()
    }
}
