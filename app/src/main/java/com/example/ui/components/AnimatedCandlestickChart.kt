package com.example.ui.components

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.LiveChartEngine
import com.example.model.AppLanguage
import com.example.model.Candle
import com.example.model.ChartAnalysisResult
import com.example.model.ChartOverlaySettings
import com.example.model.MarketScenario
import com.example.model.SignalDirection
import com.example.model.ZoneType
import com.example.ui.theme.BearCrimson
import com.example.ui.theme.BullEmerald
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.GridLineColor
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.HindSiliguriFamily
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OrderViolet
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

private val InstitutionalEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

@Composable
fun AnimatedCandlestickChart(
    candles: List<Candle>,
    analysis: ChartAnalysisResult,
    scenario: MarketScenario,
    overlaySettings: ChartOverlaySettings,
    language: AppLanguage,
    scanProgress: Float,
    revealStage: Int,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val emaFast = remember(candles) { LiveChartEngine.computeEma(candles, 9) }
    val emaSlow = remember(candles) { LiveChartEngine.computeEma(candles, 21) }

    val zoneAlpha by animateFloatAsState(
        targetValue = if (overlaySettings.showZones && revealStage >= 1) 1f else 0f,
        animationSpec = tween(380, easing = InstitutionalEasing),
        label = "zone_alpha"
    )
    val patternAlpha by animateFloatAsState(
        targetValue = if (overlaySettings.showPatterns && revealStage >= 2) 1f else 0f,
        animationSpec = tween(380, easing = InstitutionalEasing),
        label = "pattern_alpha"
    )
    val predAlpha by animateFloatAsState(
        targetValue = if (overlaySettings.showPrediction && revealStage >= 3) 1f else 0f,
        animationSpec = tween(420, easing = InstitutionalEasing),
        label = "pred_alpha"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "terminal_tick")
    val liveDotPulse by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "live_dot"
    )
    val streamPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "stream_phase"
    )

    val tagTextStyle = remember {
        TextStyle(
            fontFamily = HindSiliguriFamily,
            fontSize = 9.sp,
            fontWeight = FontWeight.Medium,
            color = TextPrimary
        )
    }
    val monoAxisStyle = remember {
        TextStyle(
            fontFamily = JetBrainsMonoFamily,
            fontSize = 8.8.sp,
            fontWeight = FontWeight.Normal,
            color = TextMuted
        )
    }
    val monoTagStyle = remember {
        TextStyle(
            fontFamily = JetBrainsMonoFamily,
            fontSize = 8.6.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )
    }
    val pricePillStyle = remember {
        TextStyle(
            fontFamily = JetBrainsMonoFamily,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = ObsidianBg
        )
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(ObsidianBg)
            .border(0.85.dp, HairlineBorder, RoundedCornerShape(14.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (candles.isEmpty()) return@Canvas

            val rightAxisWidth = 60.dp.toPx()
            val topPad = 20.dp.toPx()
            val bottomPad = 18.dp.toPx()
            val leftPad = 8.dp.toPx()
            val forecastReserve = 60.dp.toPx()
            val volHeight = 28.dp.toPx()

            val chartW = (size.width - leftPad - rightAxisWidth - forecastReserve).coerceAtLeast(40f)
            val fullPlotW = (size.width - leftPad - rightAxisWidth).coerceAtLeast(60f)
            val chartH = (size.height - topPad - bottomPad).coerceAtLeast(60f)
            val plotBottom = topPad + chartH

            val rawMin = candles.minOf { it.low }
            val rawMax = candles.maxOf { it.high }
            val rawSpan = (rawMax - rawMin).coerceAtLeast(scenario.volatility * 2)
            val minP = rawMin - rawSpan * 0.16
            val maxP = rawMax + rawSpan * 0.14
            val span = (maxP - minP).coerceAtLeast(1e-9)

            fun priceToY(price: Double): Float {
                val frac = ((price - minP) / span).toFloat().coerceIn(0f, 1f)
                return topPad + chartH * (1f - frac)
            }

            // 1. Hairline TradingView-style grid & monospaced price axis
            if (overlaySettings.showGrid) {
                val hLines = 5
                for (i in 0..hLines) {
                    val y = topPad + (chartH / hLines) * i
                    drawLine(
                        color = GridLineColor,
                        start = Offset(leftPad, y),
                        end = Offset(size.width - rightAxisWidth, y),
                        strokeWidth = 0.7.dp.toPx()
                    )
                    val pVal = maxP - (span / hLines) * i
                    val formatted = String.format(Locale.US, "%.${scenario.digits}f", pVal)
                    val measured = textMeasurer.measure(formatted, monoAxisStyle)
                    drawText(
                        textLayoutResult = measured,
                        topLeft = Offset(size.width - rightAxisWidth + 6.dp.toPx(), y - measured.size.height / 2f)
                    )
                }
                val vLines = 6
                for (i in 1..vLines) {
                    val x = leftPad + (fullPlotW / vLines) * i
                    drawLine(
                        color = GridLineColor.copy(alpha = 0.65f),
                        start = Offset(x, topPad),
                        end = Offset(x, plotBottom),
                        strokeWidth = 0.6.dp.toPx()
                    )
                }
            }

            // Subtle axis divider line
            drawLine(
                color = HairlineBorder,
                start = Offset(size.width - rightAxisWidth, 0f),
                end = Offset(size.width - rightAxisWidth, size.height),
                strokeWidth = 0.7.dp.toPx()
            )

            // 2. Subtle institutional Zone bands (right-aligned micro tags, zero visual clutter)
            if (zoneAlpha > 0.02f) {
                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                analysis.zones.forEach { zone ->
                    val zColor = when (zone.type) {
                        ZoneType.SUPPORT -> BullEmerald
                        ZoneType.RESISTANCE -> BearCrimson
                        ZoneType.ORDER_BLOCK_BULL -> CyberCyan
                        ZoneType.ORDER_BLOCK_BEAR -> OrderViolet
                    }
                    val yTop = priceToY(zone.priceHigh)
                    val yBot = priceToY(zone.priceLow)
                    val bandTop = min(yTop, yBot)
                    val bandH = abs(yBot - yTop).coerceAtLeast(9.dp.toPx())

                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                zColor.copy(alpha = 0.03f * zoneAlpha),
                                zColor.copy(alpha = 0.11f * zoneAlpha),
                                zColor.copy(alpha = 0.03f * zoneAlpha)
                            ),
                            startY = bandTop,
                            endY = bandTop + bandH
                        ),
                        topLeft = Offset(leftPad, bandTop),
                        size = Size(fullPlotW, bandH)
                    )
                    drawLine(
                        color = zColor.copy(alpha = 0.56f * zoneAlpha),
                        start = Offset(leftPad, bandTop),
                        end = Offset(leftPad + fullPlotW, bandTop),
                        strokeWidth = 0.85.dp.toPx(),
                        pathEffect = dashEffect
                    )
                    drawLine(
                        color = zColor.copy(alpha = 0.56f * zoneAlpha),
                        start = Offset(leftPad, bandTop + bandH),
                        end = Offset(leftPad + fullPlotW, bandTop + bandH),
                        strokeWidth = 0.85.dp.toPx(),
                        pathEffect = dashEffect
                    )

                    val shortCode = when (zone.type) {
                        ZoneType.SUPPORT -> "SUP"
                        ZoneType.RESISTANCE -> "RES"
                        ZoneType.ORDER_BLOCK_BULL -> "OB+"
                        ZoneType.ORDER_BLOCK_BEAR -> "OB−"
                    }
                    val labelText = "$shortCode ${zone.strengthPercent}%"
                    val m = textMeasurer.measure(labelText, monoTagStyle.copy(color = zColor.copy(alpha = zoneAlpha)))
                    val pillW = m.size.width + 8.dp.toPx()
                    val pillH = m.size.height + 3.dp.toPx()
                    val px = size.width - rightAxisWidth - pillW - 4.dp.toPx()
                    val py = (bandTop + 2.dp.toPx()).coerceIn(topPad, plotBottom - pillH)
                    drawRoundRect(
                        color = Color(0xE00A0D12),
                        topLeft = Offset(px, py),
                        size = Size(pillW, pillH),
                        cornerRadius = CornerRadius(3.dp.toPx())
                    )
                    drawRoundRect(
                        color = zColor.copy(alpha = 0.5f * zoneAlpha),
                        topLeft = Offset(px, py),
                        size = Size(pillW, pillH),
                        cornerRadius = CornerRadius(3.dp.toPx()),
                        style = Stroke(width = 0.6.dp.toPx())
                    )
                    drawText(m, topLeft = Offset(px + 4.dp.toPx(), py + 1.5.dp.toPx()))
                }
            }

            val stepX = chartW / candles.size.coerceAtLeast(1)
            val bodyW = (stepX * 0.62f).coerceIn(2.6.dp.toPx(), 9.dp.toPx())
            val maxVol = candles.maxOf { it.volume }.coerceAtLeast(0.1f)

            // 3. Subtle Floor Volume Histogram
            candles.forEachIndexed { idx, c ->
                val cx = leftPad + idx * stepX + stepX / 2f
                val vh = (c.volume / maxVol) * volHeight
                val vColor = if (c.isBullish) BullEmerald else BearCrimson
                drawRect(
                    color = vColor.copy(alpha = 0.14f),
                    topLeft = Offset(cx - bodyW / 2f, plotBottom - vh),
                    size = Size(bodyW, vh)
                )
            }

            // 4. Razor-Sharp Flat-Edged Institutional Candlesticks
            candles.forEachIndexed { idx, c ->
                val cx = leftPad + idx * stepX + stepX / 2f
                val color = if (c.isBullish) BullEmerald else BearCrimson
                val yHigh = priceToY(c.high)
                val yLow = priceToY(c.low)
                val yOpen = priceToY(c.open)
                val yClose = priceToY(c.close)
                val bTop = min(yOpen, yClose)
                val bHeight = max(abs(yClose - yOpen), 1.4.dp.toPx())

                // Crisp wick
                drawLine(
                    color = color,
                    start = Offset(cx, yHigh),
                    end = Offset(cx, yLow),
                    strokeWidth = 1.05.dp.toPx()
                )
                // Clean flat body (0.6.dp subtle radius — never puffy!)
                drawRoundRect(
                    color = color,
                    topLeft = Offset(cx - bodyW / 2f, bTop),
                    size = Size(bodyW, bHeight),
                    cornerRadius = CornerRadius(0.6.dp.toPx())
                )
            }

            // 5. Hairline EMA(9) & EMA(21) Moving Averages
            if (overlaySettings.showEma && emaFast.size == candles.size) {
                val fastPath = Path()
                val slowPath = Path()
                emaFast.forEachIndexed { idx, v ->
                    val x = leftPad + idx * stepX + stepX / 2f
                    val y = priceToY(v)
                    if (idx == 0) fastPath.moveTo(x, y) else fastPath.lineTo(x, y)
                }
                emaSlow.forEachIndexed { idx, v ->
                    val x = leftPad + idx * stepX + stepX / 2f
                    val y = priceToY(v)
                    if (idx == 0) slowPath.moveTo(x, y) else slowPath.lineTo(x, y)
                }
                drawPath(
                    path = slowPath,
                    color = SignalAmber.copy(alpha = 0.65f),
                    style = Stroke(width = 1.15.dp.toPx(), cap = StrokeCap.Round)
                )
                drawPath(
                    path = fastPath,
                    color = CyberCyan.copy(alpha = 0.85f),
                    style = Stroke(width = 1.25.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // 6. Live Price Line + Subtle Tick Dot + Axis Price Pill
            val lastCandle = candles.last()
            val lastCx = leftPad + (candles.size - 1) * stepX + stepX / 2f
            val lastY = priceToY(lastCandle.close)
            val lastColor = if (lastCandle.isBullish) BullEmerald else BearCrimson

            drawLine(
                color = lastColor.copy(alpha = 0.55f),
                start = Offset(leftPad, lastY),
                end = Offset(size.width - rightAxisWidth, lastY),
                strokeWidth = 0.8.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f), 0f)
            )
            // Minimal pulsing live tick indicator
            drawCircle(
                color = lastColor.copy(alpha = liveDotPulse * 0.28f),
                radius = 7.dp.toPx(),
                center = Offset(lastCx, lastY)
            )
            drawCircle(
                color = lastColor,
                radius = 2.6.dp.toPx(),
                center = Offset(lastCx, lastY)
            )

            val priceText = String.format(Locale.US, "%.${scenario.digits}f", lastCandle.close)
            val pMeasured = textMeasurer.measure(priceText, pricePillStyle)
            val tagH = pMeasured.size.height + 5.dp.toPx()
            drawRoundRect(
                color = lastColor,
                topLeft = Offset(size.width - rightAxisWidth + 2.dp.toPx(), lastY - tagH / 2f),
                size = Size(rightAxisWidth - 4.dp.toPx(), tagH),
                cornerRadius = CornerRadius(3.dp.toPx())
            )
            drawText(
                textLayoutResult = pMeasured,
                topLeft = Offset(size.width - rightAxisWidth + 6.dp.toPx(), lastY - pMeasured.size.height / 2f)
            )

            // 7. Surgical Diamond Pattern Markers + Hairline Leader Ticks
            if (patternAlpha > 0.02f) {
                val baseIndex = candles.first().index
                analysis.patterns.forEach { pat ->
                    val localIdx = pat.candleIndex - baseIndex
                    if (localIdx !in candles.indices) return@forEach
                    val c = candles[localIdx]
                    val cx = leftPad + localIdx * stepX + stepX / 2f
                    val pColor = when (pat.signal) {
                        SignalDirection.CALL -> BullEmerald
                        SignalDirection.PUT -> BearCrimson
                        SignalDirection.WAIT -> SignalAmber
                    }
                    val above = pat.signal == SignalDirection.PUT
                    val anchorY = if (above) priceToY(c.high) else priceToY(c.low)
                    val dR = 3.2.dp.toPx()
                    val diamondY = anchorY + if (above) -6.dp.toPx() else 6.dp.toPx()

                    val diamond = Path().apply {
                        moveTo(cx, diamondY - dR)
                        lineTo(cx + dR, diamondY)
                        lineTo(cx, diamondY + dR)
                        lineTo(cx - dR, diamondY)
                        close()
                    }
                    drawPath(diamond, color = pColor.copy(alpha = patternAlpha))

                    val labelY = if (above) {
                        (diamondY - 22.dp.toPx()).coerceAtLeast(topPad)
                    } else {
                        (diamondY + 10.dp.toPx()).coerceAtMost(plotBottom - 16.dp.toPx())
                    }
                    drawLine(
                        color = pColor.copy(alpha = 0.6f * patternAlpha),
                        start = Offset(cx, diamondY + if (above) -dR else dR),
                        end = Offset(cx, if (above) labelY + 14.dp.toPx() else labelY),
                        strokeWidth = 0.75.dp.toPx()
                    )

                    val tag = if (language == AppLanguage.BN) {
                        pat.nameBn.substringBefore(" (")
                    } else {
                        pat.nameEn
                    }
                    val measured = textMeasurer.measure(tag, tagTextStyle.copy(color = TextPrimary.copy(alpha = patternAlpha)))
                    val pw = measured.size.width + 8.dp.toPx()
                    val ph = measured.size.height + 3.dp.toPx()
                    val px = (cx - pw / 2f).coerceIn(leftPad, leftPad + fullPlotW - pw)
                    drawRoundRect(
                        color = Color(0xEC0E121A),
                        topLeft = Offset(px, labelY),
                        size = Size(pw, ph),
                        cornerRadius = CornerRadius(3.dp.toPx())
                    )
                    drawRoundRect(
                        color = pColor.copy(alpha = 0.58f * patternAlpha),
                        topLeft = Offset(px, labelY),
                        size = Size(pw, ph),
                        cornerRadius = CornerRadius(3.dp.toPx()),
                        style = Stroke(width = 0.7.dp.toPx())
                    )
                    drawText(measured, topLeft = Offset(px + 4.dp.toPx(), labelY + 1.5.dp.toPx()))
                }
            }

            // 8. Minimalist Forecast Trajectory & Open Chevron Arrowhead
            if (predAlpha > 0.02f) {
                val startX = leftPad + (candles.size - 0.5f) * stepX
                val endX = (leftPad + fullPlotW - 8.dp.toPx()).coerceAtLeast(startX + 22.dp.toPx())
                val dirColor = when (analysis.direction) {
                    SignalDirection.CALL -> BullEmerald
                    SignalDirection.PUT -> BearCrimson
                    SignalDirection.WAIT -> SignalAmber
                }
                val shift = when (analysis.direction) {
                    SignalDirection.CALL -> -chartH * 0.21f
                    SignalDirection.PUT -> chartH * 0.21f
                    SignalDirection.WAIT -> 0f
                }
                val targetY = (lastY + shift).coerceIn(topPad + 18.dp.toPx(), plotBottom - 18.dp.toPx())
                val midX = (startX + endX) / 2f

                // Restrained translucent channel cone
                val cone = Path().apply {
                    moveTo(startX, lastY)
                    lineTo(endX, (targetY - 14.dp.toPx()).coerceAtLeast(topPad))
                    lineTo(endX, (targetY + 14.dp.toPx()).coerceAtMost(plotBottom))
                    close()
                }
                drawPath(
                    path = cone,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            dirColor.copy(alpha = 0.14f * predAlpha),
                            dirColor.copy(alpha = 0.02f * predAlpha)
                        ),
                        startX = startX,
                        endX = endX
                    )
                )

                val curve = Path().apply {
                    moveTo(startX, lastY)
                    quadraticTo(midX, (lastY + targetY) / 2f - shift * 0.14f, endX, targetY)
                }
                drawPath(
                    path = curve,
                    color = dirColor.copy(alpha = 0.9f * predAlpha),
                    style = Stroke(
                        width = 1.6.dp.toPx(),
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f), -streamPhase * 22f)
                    )
                )

                // Crisp open chevron tip
                if (analysis.direction != SignalDirection.WAIT) {
                    val hLen = 5.5.dp.toPx()
                    val sign = if (analysis.direction == SignalDirection.CALL) 1f else -1f
                    drawLine(
                        color = dirColor.copy(alpha = predAlpha),
                        start = Offset(endX, targetY),
                        end = Offset(endX - hLen, targetY + hLen * 0.35f * sign),
                        strokeWidth = 1.6.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = dirColor.copy(alpha = predAlpha),
                        start = Offset(endX, targetY),
                        end = Offset(endX - hLen * 0.35f, targetY + hLen * 1.15f * sign),
                        strokeWidth = 1.6.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Compact monospace % readout
                val arrowSym = when (analysis.direction) {
                    SignalDirection.CALL -> "▲"
                    SignalDirection.PUT -> "▼"
                    SignalDirection.WAIT -> "●"
                }
                val fm = textMeasurer.measure(
                    "$arrowSym ${analysis.probabilityPercent}%",
                    pricePillStyle.copy(color = ObsidianBg.copy(alpha = predAlpha))
                )
                val fW = fm.size.width + 8.dp.toPx()
                val fH = fm.size.height + 4.dp.toPx()
                val fY = when (analysis.direction) {
                    SignalDirection.CALL -> (targetY - fH - 8.dp.toPx()).coerceAtLeast(topPad)
                    SignalDirection.PUT -> (targetY + 8.dp.toPx()).coerceAtMost(plotBottom - fH)
                    SignalDirection.WAIT -> targetY - fH / 2f
                }
                val fX = (endX - fW / 2f).coerceIn(leftPad, size.width - rightAxisWidth - fW - 2.dp.toPx())
                drawRoundRect(
                    color = dirColor.copy(alpha = predAlpha),
                    topLeft = Offset(fX, fY),
                    size = Size(fW, fH),
                    cornerRadius = CornerRadius(4.dp.toPx())
                )
                drawText(fm, topLeft = Offset(fX + 4.dp.toPx(), fY + 2.dp.toPx()))
            }

            // 9. Precision Optical Scan Sweep (ultra-thin silver-emerald line + soft fade)
            if (scanProgress > 0.01f && scanProgress < 0.99f) {
                val beamX = leftPad + fullPlotW * scanProgress
                val beamW = 30.dp.toPx()
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            CyberCyan.copy(alpha = 0.14f),
                            BullEmerald.copy(alpha = 0.24f),
                            Color.Transparent
                        ),
                        startX = beamX - beamW,
                        endX = beamX + 4.dp.toPx()
                    ),
                    topLeft = Offset((beamX - beamW).coerceAtLeast(leftPad), topPad),
                    size = Size(beamW + 4.dp.toPx(), chartH)
                )
                drawLine(
                    color = Color(0xFFE0F2FE).copy(alpha = 0.88f),
                    start = Offset(beamX, topPad),
                    end = Offset(beamX, plotBottom),
                    strokeWidth = 1.1.dp.toPx()
                )
            }
        }
    }
}
