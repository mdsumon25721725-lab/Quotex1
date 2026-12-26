package com.example.ui.components

import android.net.Uri
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.AppLanguage
import com.example.model.ChartAnalysisResult
import com.example.model.ChartOverlaySettings
import com.example.model.SignalDirection
import com.example.model.ZoneType
import com.example.ui.theme.BearCrimson
import com.example.ui.theme.BullEmerald
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.HindSiliguriFamily
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OrderViolet
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.TextPrimary

@Composable
fun AnnotatedScreenshotCanvas(
    imageUri: Uri,
    analysis: ChartAnalysisResult?,
    isScanning: Boolean,
    overlaySettings: ChartOverlaySettings,
    language: AppLanguage,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val infinite = rememberInfiniteTransition(label = "screenshot_optical_scan")
    val scanPos by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1750, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "optical_beam"
    )

    val labelStyle = remember {
        TextStyle(
            fontFamily = HindSiliguriFamily,
            fontSize = 9.sp,
            fontWeight = FontWeight.Medium,
            color = TextPrimary
        )
    }
    val monoStyle = remember {
        TextStyle(
            fontFamily = JetBrainsMonoFamily,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(ObsidianBg)
            .border(0.85.dp, if (isScanning) CyberCyan.copy(alpha = 0.7f) else HairlineBorder, RoundedCornerShape(14.dp))
    ) {
        AsyncImage(
            model = imageUri,
            contentDescription = stringResource(R.string.cd_selected_chart),
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Refined optical sweep while Gemini analyzes the image
            if (isScanning) {
                val beamX = w * scanPos
                val bw = 38.dp.toPx()
                drawRect(color = ObsidianBg.copy(alpha = 0.25f))
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            CyberCyan.copy(alpha = 0.16f),
                            BullEmerald.copy(alpha = 0.28f),
                            Color.Transparent
                        ),
                        startX = beamX - bw,
                        endX = beamX + 6.dp.toPx()
                    ),
                    topLeft = Offset((beamX - bw).coerceAtLeast(0f), 0f),
                    size = Size(bw + 6.dp.toPx(), h)
                )
                drawLine(
                    color = Color(0xFFE0F2FE).copy(alpha = 0.9f),
                    start = Offset(beamX, 0f),
                    end = Offset(beamX, h),
                    strokeWidth = 1.2.dp.toPx()
                )

                // Hairline corner frame ticks
                val cLen = 18.dp.toPx()
                val stroke = 1.4.dp.toPx()
                val pad = 10.dp.toPx()
                drawLine(CyberCyan, Offset(pad, pad), Offset(pad + cLen, pad), stroke)
                drawLine(CyberCyan, Offset(pad, pad), Offset(pad, pad + cLen), stroke)
                drawLine(CyberCyan, Offset(w - pad, pad), Offset(w - pad - cLen, pad), stroke)
                drawLine(CyberCyan, Offset(w - pad, pad), Offset(w - pad, pad + cLen), stroke)
                drawLine(CyberCyan, Offset(pad, h - pad), Offset(pad + cLen, h - pad), stroke)
                drawLine(CyberCyan, Offset(pad, h - pad), Offset(pad, h - pad - cLen), stroke)
                drawLine(CyberCyan, Offset(w - pad, h - pad), Offset(w - pad - cLen, h - pad), stroke)
                drawLine(CyberCyan, Offset(w - pad, h - pad), Offset(w - pad, h - pad - cLen), stroke)
            }

            if (analysis != null && !isScanning) {
                val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)

                if (overlaySettings.showZones) {
                    analysis.zones.forEach { z ->
                        val zColor = when (z.type) {
                            ZoneType.SUPPORT -> BullEmerald
                            ZoneType.RESISTANCE -> BearCrimson
                            ZoneType.ORDER_BLOCK_BULL -> CyberCyan
                            ZoneType.ORDER_BLOCK_BEAR -> OrderViolet
                        }
                        val bandH = (h * z.heightPercent).coerceAtLeast(14.dp.toPx())
                        val topY = (h * z.yCenterPercent - bandH / 2f).coerceIn(4f, h - bandH - 4f)
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    zColor.copy(alpha = 0.04f),
                                    zColor.copy(alpha = 0.16f),
                                    zColor.copy(alpha = 0.04f)
                                ),
                                startY = topY,
                                endY = topY + bandH
                            ),
                            topLeft = Offset(0f, topY),
                            size = Size(w, bandH)
                        )
                        drawLine(zColor.copy(alpha = 0.72f), Offset(0f, topY), Offset(w, topY), 0.9.dp.toPx(), pathEffect = dash)
                        drawLine(zColor.copy(alpha = 0.72f), Offset(0f, topY + bandH), Offset(w, topY + bandH), 0.9.dp.toPx(), pathEffect = dash)

                        val shortCode = when (z.type) {
                            ZoneType.SUPPORT -> "SUP"
                            ZoneType.RESISTANCE -> "RES"
                            ZoneType.ORDER_BLOCK_BULL -> "OB+"
                            ZoneType.ORDER_BLOCK_BEAR -> "OB−"
                        }
                        val m = textMeasurer.measure("$shortCode ${z.strengthPercent}%", monoStyle.copy(color = zColor))
                        val pw = m.size.width + 8.dp.toPx()
                        val ph = m.size.height + 3.dp.toPx()
                        val px = w - pw - 6.dp.toPx()
                        drawRoundRect(
                            color = Color(0xE80A0D12),
                            topLeft = Offset(px, topY + 2.dp.toPx()),
                            size = Size(pw, ph),
                            cornerRadius = CornerRadius(3.dp.toPx())
                        )
                        drawRoundRect(
                            color = zColor.copy(alpha = 0.65f),
                            topLeft = Offset(px, topY + 2.dp.toPx()),
                            size = Size(pw, ph),
                            cornerRadius = CornerRadius(3.dp.toPx()),
                            style = Stroke(width = 0.7.dp.toPx())
                        )
                        drawText(m, topLeft = Offset(px + 4.dp.toPx(), topY + 3.5.dp.toPx()))
                    }
                }

                if (overlaySettings.showPatterns) {
                    analysis.patterns.forEach { p ->
                        val cx = w * p.xPercent
                        val cy = h * p.yPercent
                        val pColor = when (p.signal) {
                            SignalDirection.CALL -> BullEmerald
                            SignalDirection.PUT -> BearCrimson
                            SignalDirection.WAIT -> SignalAmber
                        }
                        val dR = 4.dp.toPx()
                        val diamond = Path().apply {
                            moveTo(cx, cy - dR)
                            lineTo(cx + dR, cy)
                            lineTo(cx, cy + dR)
                            lineTo(cx - dR, cy)
                            close()
                        }
                        drawPath(diamond, color = pColor)

                        val label = if (language == AppLanguage.BN) p.nameBn.substringBefore(" (") else p.nameEn
                        val m = textMeasurer.measure(label, labelStyle)
                        val pw = m.size.width + 8.dp.toPx()
                        val ph = m.size.height + 3.dp.toPx()
                        val px = (cx - pw / 2f).coerceIn(6.dp.toPx(), w - pw - 6.dp.toPx())
                        val above = cy > h * 0.5f
                        val py = if (above) (cy - ph - 16.dp.toPx()).coerceAtLeast(6.dp.toPx()) else (cy + 16.dp.toPx()).coerceAtMost(h - ph - 6.dp.toPx())

                        drawLine(
                            color = pColor.copy(alpha = 0.72f),
                            start = Offset(cx, cy + if (above) -dR else dR),
                            end = Offset(cx, if (above) py + ph else py),
                            strokeWidth = 0.8.dp.toPx()
                        )
                        drawRoundRect(
                            color = Color(0xF00A0D12),
                            topLeft = Offset(px, py),
                            size = Size(pw, ph),
                            cornerRadius = CornerRadius(3.dp.toPx())
                        )
                        drawRoundRect(
                            color = pColor.copy(alpha = 0.7f),
                            topLeft = Offset(px, py),
                            size = Size(pw, ph),
                            cornerRadius = CornerRadius(3.dp.toPx()),
                            style = Stroke(width = 0.7.dp.toPx())
                        )
                        drawText(m, topLeft = Offset(px + 4.dp.toPx(), py + 1.5.dp.toPx()))
                    }
                }

                if (overlaySettings.showPrediction) {
                    val dColor = when (analysis.direction) {
                        SignalDirection.CALL -> BullEmerald
                        SignalDirection.PUT -> BearCrimson
                        SignalDirection.WAIT -> SignalAmber
                    }
                    val arrow = when (analysis.direction) {
                        SignalDirection.CALL -> "▲ CALL"
                        SignalDirection.PUT -> "▼ PUT"
                        SignalDirection.WAIT -> "● WAIT"
                    }
                    val m = textMeasurer.measure("$arrow  ${analysis.probabilityPercent}%", monoStyle.copy(color = ObsidianBg))
                    val pw = m.size.width + 14.dp.toPx()
                    val ph = m.size.height + 8.dp.toPx()
                    drawRoundRect(
                        color = dColor,
                        topLeft = Offset(w - pw - 8.dp.toPx(), 8.dp.toPx()),
                        size = Size(pw, ph),
                        cornerRadius = CornerRadius(4.dp.toPx())
                    )
                    drawText(m, topLeft = Offset(w - pw - 1.dp.toPx(), 12.dp.toPx()))
                }
            }
        }
    }
}
