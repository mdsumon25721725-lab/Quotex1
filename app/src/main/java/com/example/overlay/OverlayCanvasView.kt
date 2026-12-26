package com.example.overlay

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.view.animation.LinearInterpolator
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.ChartAnalysisResult
import com.example.model.SignalDirection
import com.example.model.ZoneType

/**
 * Institutional-grade, click-through native overlay canvas drawn directly on top of
 * external trading apps (e.g., Quotex) via WindowManager.
 * Uses ultra-fine hairline strokes, muted matte-glass pills, micro diamond callouts,
 * and a precision optical scan sweep (zero cartoony neon bloat).
 */
class OverlayCanvasView(context: Context) : View(context) {

    private val density = context.resources.displayMetrics.density
    private val dp = { v: Float -> v * density }

    private val monoTypeface: Typeface =
        runCatching { ResourcesCompat.getFont(context, R.font.jetbrains_mono) }.getOrNull()
            ?: Typeface.MONOSPACE
    private val bnTypeface: Typeface =
        runCatching { ResourcesCompat.getFont(context, R.font.hind_siliguri) }.getOrNull()
            ?: Typeface.SANS_SERIF

    // Refined institutional palette
    private val colorObsidianGlass = Color.parseColor("#D80A0D12")
    private val colorPillBorder = Color.parseColor("#4D2E3A4E")
    private val colorBull = Color.parseColor("#16BD84")
    private val colorBear = Color.parseColor("#EA4C61")
    private val colorCyan = Color.parseColor("#5DA9F6")
    private val colorAmber = Color.parseColor("#E0A83B")
    private val colorViolet = Color.parseColor("#9C85E8")
    private val colorTextPrimary = Color.parseColor("#ECEFF4")
    private val colorTextMuted = Color.parseColor("#98A3B5")

    private var isScanning = false
    private var scanProgress = 0f
    private var revealProgress = 0f
    private var analysis: ChartAnalysisResult? = null
    private var errorText: String? = null
    private var statusOpacity = 1f

    private var scanAnimator: ValueAnimator? = null
    private var revealAnimator: ValueAnimator? = null

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val dashEffect = DashPathEffect(floatArrayOf(dp(6f), dp(4f)), 0f)

    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = bnTypeface
        textSize = dp(10.5f)
        color = colorTextPrimary
    }
    private val monoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = monoTypeface
        textSize = dp(10f)
        isFakeBoldText = true
        color = colorTextPrimary
    }
    private val hudTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = monoTypeface
        textSize = dp(12.5f)
        isFakeBoldText = true
        color = colorTextPrimary
    }
    private val hudSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = bnTypeface
        textSize = dp(11f)
        color = colorTextMuted
    }

    private val rectF = RectF()
    private val path = Path()

    fun setOverlayOpacity(alpha: Float) {
        statusOpacity = alpha.coerceIn(0.35f, 1f)
        invalidate()
    }

    fun startOpticalScan() {
        analysis = null
        errorText = null
        isScanning = true
        revealProgress = 0f
        revealAnimator?.cancel()
        scanAnimator?.cancel()
        scanAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 1750L
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener {
                scanProgress = it.animatedValue as Float
                invalidate()
            }
            start()
        }
        invalidate()
    }

    fun showAnalysis(result: ChartAnalysisResult) {
        isScanning = false
        errorText = null
        scanAnimator?.cancel()
        analysis = result
        revealAnimator?.cancel()
        revealProgress = 0f
        revealAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 950L
            interpolator = DecelerateInterpolator(1.6f)
            addUpdateListener {
                revealProgress = it.animatedValue as Float
                invalidate()
            }
            start()
        }
        invalidate()
    }

    fun showError(message: String) {
        isScanning = false
        analysis = null
        scanAnimator?.cancel()
        revealAnimator?.cancel()
        errorText = message
        invalidate()
    }

    fun clearAll() {
        isScanning = false
        analysis = null
        errorText = null
        revealProgress = 0f
        scanAnimator?.cancel()
        revealAnimator?.cancel()
        invalidate()
    }

    override fun onDetachedFromWindow() {
        scanAnimator?.cancel()
        revealAnimator?.cancel()
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        // 1. Optical laser scan mode (ultra-refined, non-cartoony)
        if (isScanning) {
            // Very subtle viewport darkening vignette
            fillPaint.shader = null
            fillPaint.color = Color.argb(36, 10, 13, 18)
            canvas.drawRect(0f, 0f, w, h, fillPaint)

            // Ultra-fine reference crosshair grid
            strokePaint.pathEffect = null
            strokePaint.strokeWidth = dp(0.6f)
            strokePaint.color = Color.argb(28, 93, 169, 246)
            for (i in 1..5) {
                val y = h * (i / 6f)
                canvas.drawLine(0f, y, w, y, strokePaint)
            }
            for (i in 1..4) {
                val x = w * (i / 5f)
                canvas.drawLine(x, 0f, x, h, strokePaint)
            }

            // Sleek horizontal optical beam + exponential fade shimmer
            val beamY = h * (0.10f + 0.80f * scanProgress)
            val trailH = dp(42f)
            fillPaint.shader = LinearGradient(
                0f, beamY - trailH,
                0f, beamY + dp(4f),
                intArrayOf(
                    Color.TRANSPARENT,
                    Color.argb(36, 93, 169, 246),
                    Color.argb(120, 22, 189, 132),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.55f, 0.92f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawRect(0f, beamY - trailH, w, beamY + dp(4f), fillPaint)
            fillPaint.shader = null

            strokePaint.strokeWidth = dp(1.2f)
            strokePaint.color = Color.argb(220, 224, 242, 254)
            canvas.drawLine(0f, beamY, w, beamY, strokePaint)

            // Precision corner frame ticks
            drawCornerTicks(canvas, w, h, colorCyan)

            // Top slim telemetry pill
            drawTopStatusChip(
                canvas = canvas,
                w = w,
                badgeColor = colorCyan,
                title = "SCANNING CHART",
                subtitle = "জোন ও ক্যান্ডেল প্যাটার্ন বিশ্লেষণ চলছে..."
            )
            return
        }

        // 2. Error banner (minimalist)
        errorText?.let { err ->
            drawTopStatusChip(
                canvas = canvas,
                w = w,
                badgeColor = colorBear,
                title = "SCAN ERROR",
                subtitle = err.take(58)
            )
            return
        }

        // 3. Real AI Analysis Overlay
        val result = analysis ?: return
        val zoneAlpha = ((revealProgress / 0.45f).coerceIn(0f, 1f) * statusOpacity)
        val patAlpha = (((revealProgress - 0.25f) / 0.40f).coerceIn(0f, 1f) * statusOpacity)
        val predAlpha = (((revealProgress - 0.55f) / 0.45f).coerceIn(0f, 1f) * statusOpacity)

        // Zones (Support, Resistance, Order Blocks)
        if (zoneAlpha > 0.02f) {
            result.zones.forEach { z ->
                val baseColor = when (z.type) {
                    ZoneType.SUPPORT -> colorBull
                    ZoneType.RESISTANCE -> colorBear
                    ZoneType.ORDER_BLOCK_BULL -> colorCyan
                    ZoneType.ORDER_BLOCK_BEAR -> colorViolet
                }
                val bandH = (h * z.heightPercent).coerceIn(dp(16f), dp(78f))
                val topY = (h * z.yCenterPercent - bandH / 2f).coerceIn(dp(64f), h - bandH - dp(24f))
                val botY = topY + bandH

                // Subtle vertical translucent wash
                fillPaint.shader = LinearGradient(
                    0f, topY, 0f, botY,
                    intArrayOf(
                        withAlpha(baseColor, (0.04f * zoneAlpha)),
                        withAlpha(baseColor, (0.14f * zoneAlpha)),
                        withAlpha(baseColor, (0.04f * zoneAlpha))
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, topY, w, botY, fillPaint)
                fillPaint.shader = null

                // Ultra-thin hairline boundary lines
                strokePaint.pathEffect = dashEffect
                strokePaint.strokeWidth = dp(0.9f)
                strokePaint.color = withAlpha(baseColor, 0.72f * zoneAlpha)
                canvas.drawLine(0f, topY, w, topY, strokePaint)
                canvas.drawLine(0f, botY, w, botY, strokePaint)
                strokePaint.pathEffect = null

                // Right-aligned micro tag
                val shortCode = when (z.type) {
                    ZoneType.SUPPORT -> "SUP"
                    ZoneType.RESISTANCE -> "RES"
                    ZoneType.ORDER_BLOCK_BULL -> "OB+"
                    ZoneType.ORDER_BLOCK_BEAR -> "OB−"
                }
                val tag = "$shortCode ${z.strengthPercent}%"
                val tw = monoPaint.measureText(tag)
                val pw = tw + dp(12f)
                val ph = dp(17f)
                val px = w - pw - dp(8f)
                val py = topY + dp(2f)
                rectF.set(px, py, px + pw, py + ph)
                fillPaint.color = withAlpha(colorObsidianGlass, 0.90f * zoneAlpha)
                canvas.drawRoundRect(rectF, dp(3f), dp(3f), fillPaint)
                strokePaint.strokeWidth = dp(0.75f)
                strokePaint.color = withAlpha(baseColor, 0.75f * zoneAlpha)
                canvas.drawRoundRect(rectF, dp(3f), dp(3f), strokePaint)
                monoPaint.color = withAlpha(baseColor, zoneAlpha)
                canvas.drawText(tag, px + dp(6f), py + dp(12f), monoPaint)
            }
        }

        // Pattern Callouts (Micro diamond + thin leader tick + crisp glass tag)
        if (patAlpha > 0.02f) {
            result.patterns.forEach { p ->
                val cx = w * p.xPercent
                val cy = h * p.yPercent
                val pColor = when (p.signal) {
                    SignalDirection.CALL -> colorBull
                    SignalDirection.PUT -> colorBear
                    SignalDirection.WAIT -> colorAmber
                }
                val r = dp(4.5f)
                // Micro diamond pin
                path.reset()
                path.moveTo(cx, cy - r)
                path.lineTo(cx + r, cy)
                path.lineTo(cx, cy + r)
                path.lineTo(cx - r, cy)
                path.close()
                fillPaint.color = withAlpha(pColor, 0.92f * patAlpha)
                canvas.drawPath(path, fillPaint)

                // Hairline leader tick
                val above = cy > h * 0.45f
                val tickEndY = if (above) (cy - dp(22f)).coerceAtLeast(dp(70f)) else (cy + dp(22f)).coerceAtMost(h - dp(40f))
                strokePaint.strokeWidth = dp(0.85f)
                strokePaint.color = withAlpha(pColor, 0.8f * patAlpha)
                canvas.drawLine(cx, cy + if (above) -r else r, cx, tickEndY, strokePaint)

                // Crisp minimalist glass pill
                val tag = p.nameBn.substringBefore(" (")
                val tw = labelPaint.measureText(tag)
                val pw = tw + dp(12f)
                val ph = dp(19f)
                val px = (cx - pw / 2f).coerceIn(dp(8f), w - pw - dp(8f))
                val py = if (above) tickEndY - ph else tickEndY
                rectF.set(px, py, px + pw, py + ph)
                fillPaint.color = withAlpha(colorObsidianGlass, 0.92f * patAlpha)
                canvas.drawRoundRect(rectF, dp(4f), dp(4f), fillPaint)
                strokePaint.strokeWidth = dp(0.75f)
                strokePaint.color = withAlpha(pColor, 0.72f * patAlpha)
                canvas.drawRoundRect(rectF, dp(4f), dp(4f), strokePaint)
                labelPaint.color = withAlpha(colorTextPrimary, patAlpha)
                canvas.drawText(tag, px + dp(6f), py + dp(13.5f), labelPaint)
            }
        }

        // Precision Directional Vector & Top Telemetry Strip
        if (predAlpha > 0.02f) {
            val dColor = when (result.direction) {
                SignalDirection.CALL -> colorBull
                SignalDirection.PUT -> colorBear
                SignalDirection.WAIT -> colorAmber
            }
            val dirWord = when (result.direction) {
                SignalDirection.CALL -> "▲ CALL"
                SignalDirection.PUT -> "▼ PUT"
                SignalDirection.WAIT -> "● WAIT"
            }

            // Sleek trajectory vector aligned cleanly in Quotex's right-side open expiry space
            val startX = w * 0.56f
            val endX = w * 0.84f
            val baseY = h * 0.46f
            val targetY = when (result.direction) {
                SignalDirection.CALL -> h * 0.30f
                SignalDirection.PUT -> h * 0.62f
                SignalDirection.WAIT -> h * 0.46f
            }
            val curEndX = startX + (endX - startX) * predAlpha
            val curEndY = baseY + (targetY - baseY) * predAlpha

            // Faint directional channel
            strokePaint.strokeWidth = dp(2f)
            strokePaint.color = withAlpha(dColor, 0.90f * predAlpha)
            strokePaint.strokeCap = Paint.Cap.ROUND
            path.reset()
            path.moveTo(startX, baseY)
            path.quadTo((startX + curEndX) / 2f, baseY + (curEndY - baseY) * 0.32f, curEndX, curEndY)
            canvas.drawPath(path, strokePaint)

            // Crisp open chevron arrowhead
            if (result.direction != SignalDirection.WAIT) {
                val head = dp(8f)
                val dirSign = if (result.direction == SignalDirection.CALL) 1f else -1f
                canvas.drawLine(curEndX, curEndY, curEndX - head, curEndY + head * 0.35f * dirSign, strokePaint)
                canvas.drawLine(curEndX, curEndY, curEndX - head * 0.35f, curEndY + head * 1.15f * dirSign, strokePaint)
            }

            // Slim top telemetry bar with explicit engine source tag
            val engineTag = if (result.isAiGenerated) "AI" else "LIVE CV"
            val summary = "$engineTag • ${result.zones.size} জোন • ${result.patterns.size} প্যাটার্ন • ${result.trendLabelBn}"
            drawTopStatusChip(
                canvas = canvas,
                w = w,
                badgeColor = dColor,
                title = "$dirWord  ${result.probabilityPercent}%",
                subtitle = summary
            )
        }
    }

    private fun drawCornerTicks(canvas: Canvas, w: Float, h: Float, color: Int) {
        val pad = dp(16f)
        val len = dp(18f)
        strokePaint.pathEffect = null
        strokePaint.strokeWidth = dp(1.4f)
        strokePaint.color = withAlpha(color, 0.78f)
        canvas.drawLine(pad, pad, pad + len, pad, strokePaint)
        canvas.drawLine(pad, pad, pad, pad + len, strokePaint)
        canvas.drawLine(w - pad, pad, w - pad - len, pad, strokePaint)
        canvas.drawLine(w - pad, pad, w - pad, pad + len, strokePaint)
        canvas.drawLine(pad, h - pad, pad + len, h - pad, strokePaint)
        canvas.drawLine(pad, h - pad, pad, h - pad - len, strokePaint)
        canvas.drawLine(w - pad, h - pad, w - pad - len, h - pad, strokePaint)
        canvas.drawLine(w - pad, h - pad, w - pad, h - pad - len, strokePaint)
    }

    private fun drawTopStatusChip(
        canvas: Canvas,
        w: Float,
        badgeColor: Int,
        title: String,
        subtitle: String
    ) {
        val topMargin = dp(80f)
        val maxTextW = w - dp(68f)
        val safeSub = if (hudSubPaint.measureText(subtitle) > maxTextW) {
            var s = subtitle
            while (s.length > 4 && hudSubPaint.measureText("$s…") > maxTextW) {
                s = s.dropLast(1)
            }
            "$s…"
        } else {
            subtitle
        }
        val titleW = hudTitlePaint.measureText(title)
        val subW = hudSubPaint.measureText(safeSub)
        val contentW = maxOf(titleW + dp(18f), subW)
        val pillW = (contentW + dp(30f)).coerceAtMost(w - dp(32f))
        val pillH = dp(48f)
        val left = (w - pillW) / 2f

        rectF.set(left, topMargin, left + pillW, topMargin + pillH)
        fillPaint.color = withAlpha(colorObsidianGlass, 0.94f * statusOpacity)
        canvas.drawRoundRect(rectF, dp(12f), dp(12f), fillPaint)
        strokePaint.pathEffect = null
        strokePaint.strokeWidth = dp(0.9f)
        strokePaint.color = withAlpha(badgeColor, 0.78f * statusOpacity)
        canvas.drawRoundRect(rectF, dp(12f), dp(12f), strokePaint)

        // Left vertical accent indicator
        fillPaint.color = withAlpha(badgeColor, statusOpacity)
        canvas.drawRoundRect(
            RectF(left + dp(8f), topMargin + dp(10f), left + dp(10.5f), topMargin + pillH - dp(10f)),
            dp(2f), dp(2f), fillPaint
        )

        hudTitlePaint.color = withAlpha(badgeColor, statusOpacity)
        canvas.drawText(title, left + dp(18f), topMargin + dp(21f), hudTitlePaint)

        hudSubPaint.color = withAlpha(colorTextPrimary, 0.88f * statusOpacity)
        canvas.drawText(safeSub, left + dp(18f), topMargin + dp(38f), hudSubPaint)
    }

    private fun withAlpha(color: Int, alphaFraction: Float): Int {
        val a = (Color.alpha(color) * alphaFraction.coerceIn(0f, 1f)).toInt().coerceIn(0, 255)
        return Color.argb(a, Color.red(color), Color.green(color), Color.blue(color))
    }
}
