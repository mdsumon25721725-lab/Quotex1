package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import com.example.model.PatternType
import com.example.ui.theme.BearCrimson
import com.example.ui.theme.BullEmerald
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SignalAmber

@Composable
fun PatternDiagramCanvas(
    patternType: PatternType,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .size(width = 72.dp, height = 72.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(ObsidianBg)
            .border(1.dp, HairlineBorder, RoundedCornerShape(14.dp))
    ) {
        val w = size.width
        val h = size.height

        fun drawCandle(
            xFrac: Float,
            highFrac: Float,
            lowFrac: Float,
            topBodyFrac: Float,
            botBodyFrac: Float,
            color: Color,
            widthPx: Float = 11.dp.toPx()
        ) {
            val cx = w * xFrac
            drawLine(
                color = color,
                start = Offset(cx, h * highFrac),
                end = Offset(cx, h * lowFrac),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
            val top = h * topBodyFrac
            val bot = h * botBodyFrac
            val bodyH = (bot - top).coerceAtLeast(2.5.dp.toPx())
            drawRoundRect(
                color = color,
                topLeft = Offset(cx - widthPx / 2f, top),
                size = Size(widthPx, bodyH),
                cornerRadius = CornerRadius(2.dp.toPx())
            )
        }

        when (patternType) {
            PatternType.BULLISH_ENGULFING -> {
                drawCandle(0.35f, 0.34f, 0.70f, 0.42f, 0.62f, BearCrimson, 9.dp.toPx())
                drawCandle(0.65f, 0.16f, 0.80f, 0.24f, 0.72f, BullEmerald, 13.dp.toPx())
            }
            PatternType.BEARISH_ENGULFING -> {
                drawCandle(0.35f, 0.30f, 0.66f, 0.38f, 0.58f, BullEmerald, 9.dp.toPx())
                drawCandle(0.65f, 0.18f, 0.84f, 0.26f, 0.74f, BearCrimson, 13.dp.toPx())
            }
            PatternType.HAMMER, PatternType.PIN_BAR_BULL -> {
                drawCandle(0.5f, 0.20f, 0.84f, 0.24f, 0.40f, BullEmerald, 14.dp.toPx())
            }
            PatternType.SHOOTING_STAR, PatternType.PIN_BAR_BEAR -> {
                drawCandle(0.5f, 0.16f, 0.80f, 0.60f, 0.76f, BearCrimson, 14.dp.toPx())
            }
            PatternType.DOJI -> {
                drawCandle(0.5f, 0.18f, 0.82f, 0.49f, 0.51f, SignalAmber, 16.dp.toPx())
            }
            PatternType.BULLISH_MARUBOZU -> {
                drawCandle(0.5f, 0.16f, 0.84f, 0.18f, 0.82f, BullEmerald, 16.dp.toPx())
            }
            PatternType.BEARISH_MARUBOZU -> {
                drawCandle(0.5f, 0.16f, 0.84f, 0.18f, 0.82f, BearCrimson, 16.dp.toPx())
            }
            PatternType.MORNING_STAR -> {
                drawCandle(0.24f, 0.22f, 0.68f, 0.28f, 0.60f, BearCrimson, 9.dp.toPx())
                drawCandle(0.50f, 0.62f, 0.84f, 0.70f, 0.76f, SignalAmber, 8.dp.toPx())
                drawCandle(0.76f, 0.20f, 0.66f, 0.26f, 0.58f, BullEmerald, 9.dp.toPx())
            }
            PatternType.EVENING_STAR -> {
                drawCandle(0.24f, 0.30f, 0.76f, 0.38f, 0.70f, BullEmerald, 9.dp.toPx())
                drawCandle(0.50f, 0.16f, 0.36f, 0.22f, 0.28f, SignalAmber, 8.dp.toPx())
                drawCandle(0.76f, 0.30f, 0.78f, 0.38f, 0.72f, BearCrimson, 9.dp.toPx())
            }
        }
    }
}
