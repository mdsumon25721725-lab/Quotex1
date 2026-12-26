package com.example.ui.components

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppLanguage
import com.example.model.SignalDirection
import com.example.ui.localization.AppStrings
import com.example.ui.theme.BearCrimson
import com.example.ui.theme.BullEmerald
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Swiss-chronometer style institutional telemetry dial (clean ticks, thin arc, crisp numeral).
 */
@Composable
fun ProbabilityGauge(
    probabilityPercent: Int,
    direction: SignalDirection,
    language: AppLanguage,
    modifier: Modifier = Modifier,
    size: Dp = 108.dp
) {
    val accentColor = when (direction) {
        SignalDirection.CALL -> BullEmerald
        SignalDirection.PUT -> BearCrimson
        SignalDirection.WAIT -> SignalAmber
    }

    val animatedProgress by animateFloatAsState(
        targetValue = (probabilityPercent.coerceIn(0, 100) / 100f),
        animationSpec = tween(durationMillis = 680, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)),
        label = "dial_sweep"
    )

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val strokeW = 4.6.dp.toPx()
            val inset = 11.dp.toPx()
            val arcSize = Size(this.size.width - inset * 2f, this.size.height - inset * 2f)
            val radiusOuter = this.size.minDimension / 2f - 2.dp.toPx()
            val radiusInner = radiusOuter - 4.dp.toPx()

            // 24 precision perimeter tick marks
            val startDeg = 135f
            val totalSweep = 270f
            val ticks = 24
            for (i in 0..ticks) {
                val deg = startDeg + (totalSweep / ticks) * i
                val rad = deg * (PI / 180.0)
                val isLit = (i.toFloat() / ticks) <= animatedProgress
                val tickLen = if (i % 6 == 0) radiusInner - 1.5.dp.toPx() else radiusInner
                drawLine(
                    color = if (isLit) accentColor.copy(alpha = 0.72f) else HairlineBorder,
                    start = Offset(
                        center.x + (cos(rad) * tickLen).toFloat(),
                        center.y + (sin(rad) * tickLen).toFloat()
                    ),
                    end = Offset(
                        center.x + (cos(rad) * radiusOuter).toFloat(),
                        center.y + (sin(rad) * radiusOuter).toFloat()
                    ),
                    strokeWidth = if (i % 6 == 0) 1.3.dp.toPx() else 0.75.dp.toPx()
                )
            }

            // Track
            drawArc(
                color = HairlineBorder,
                startAngle = startDeg,
                sweepAngle = totalSweep,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokeW, cap = StrokeCap.Butt)
            )

            // Active progress arc
            drawArc(
                color = accentColor,
                startAngle = startDeg,
                sweepAngle = totalSweep * animatedProgress,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokeW, cap = StrokeCap.Butt)
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "${probabilityPercent}%",
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                color = TextPrimary,
                letterSpacing = (-0.5).sp
            )
            Text(
                text = AppStrings.directionShort(language, direction),
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 9.sp,
                color = accentColor
            )
            Text(
                text = "PROB",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 7.5.sp,
                color = TextMuted
            )
        }
    }
}
