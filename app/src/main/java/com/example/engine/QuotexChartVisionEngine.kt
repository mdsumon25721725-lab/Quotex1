package com.example.engine

import android.graphics.Bitmap
import android.graphics.Color
import com.example.model.ChartAnalysisResult
import com.example.model.DetectedPattern
import com.example.model.DetectedZone
import com.example.model.PatternType
import com.example.model.SignalDirection
import com.example.model.ZoneType
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Real on-device computer-vision candlestick analyzer for Quotex and similar dark-theme
 * trading apps. Scans actual green/red candle pixels from a captured screen Bitmap,
 * reconstructs candlesticks with true normalized coordinates, and detects Support/Resistance
 * zones, Order Blocks, candlestick patterns, and directional momentum probability.
 */
object QuotexChartVisionEngine {

    private data class PixelCandle(
        val index: Int,
        val xCenterFrac: Float,
        val isBullish: Boolean,
        val highFrac: Float,      // smaller = higher price on screen
        val lowFrac: Float,       // larger = lower price on screen
        val bodyTopFrac: Float,
        val bodyBotFrac: Float
    ) {
        val totalRange: Float get() = (lowFrac - highFrac).coerceAtLeast(0.002f)
        val bodyHeight: Float get() = (bodyBotFrac - bodyTopFrac).coerceAtLeast(0.001f)
        val upperWick: Float get() = (bodyTopFrac - highFrac).coerceAtLeast(0f)
        val lowerWick: Float get() = (lowFrac - bodyBotFrac).coerceAtLeast(0f)
        val closeFrac: Float get() = if (isBullish) bodyTopFrac else bodyBotFrac
        val openFrac: Float get() = if (isBullish) bodyBotFrac else bodyTopFrac
    }

    fun analyze(
        bitmap: Bitmap,
        assetLabel: String = "Quotex Live",
        timeframe: String = "Auto"
    ): ChartAnalysisResult {
        val w = bitmap.width
        val h = bitmap.height
        if (w < 80 || h < 120) {
            return emptyResult(assetLabel, timeframe, "স্ক্রিন সাইজ খুব ছোট।", "Frame too small to analyze.")
        }

        // Crop away top broker bar & bottom Buy/Sell controls
        val startX = (w * 0.01f).toInt()
        val endX = (w * 0.87f).toInt()
        val startY = (h * 0.14f).toInt()
        val endY = (h * 0.72f).toInt()

        val colStep = max(1, (endX - startX) / 220)
        val rowStep = max(1, (endY - startY) / 180)

        data class ColHit(
            val x: Int,
            val bullCount: Int,
            val bearCount: Int,
            val minY: Int,
            val maxY: Int
        )

        val hits = ArrayList<ColHit>(240)
        var x = startX
        while (x < endX) {
            var bullCount = 0
            var bearCount = 0
            var minY = endY
            var maxY = startY
            var y = startY
            while (y < endY) {
                val pixel = bitmap.getPixel(x, y)
                val r = Color.red(pixel)
                val g = Color.green(pixel)
                val b = Color.blue(pixel)

                val isBull = g >= 105 && (g - r) >= 24 && (g - b) >= 12
                val isBear = r >= 125 && (r - g) >= 30 && (r - b) >= 22

                if (isBull) {
                    bullCount++
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                } else if (isBear) {
                    bearCount++
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
                y += rowStep
            }
            if (bullCount + bearCount >= 3) {
                hits.add(ColHit(x, bullCount, bearCount, minY, maxY))
            }
            x += colStep
        }

        // Group contiguous horizontal columns into actual candlesticks
        val candles = mutableListOf<PixelCandle>()
        val maxGap = colStep * 2
        var i = 0
        while (i < hits.size) {
            val groupStart = i
            var groupEnd = i
            while (groupEnd + 1 < hits.size && (hits[groupEnd + 1].x - hits[groupEnd].x) <= maxGap) {
                groupEnd++
            }
            val groupSize = groupEnd - groupStart + 1
            if (groupSize >= 1) {
                var sumBull = 0
                var sumBear = 0
                var gMinY = endY
                var gMaxY = startY
                var maxColHits = 0
                for (k in groupStart..groupEnd) {
                    val col = hits[k]
                    sumBull += col.bullCount
                    sumBear += col.bearCount
                    if (col.minY < gMinY) gMinY = col.minY
                    if (col.maxY > gMaxY) gMaxY = col.maxY
                    val t = col.bullCount + col.bearCount
                    if (t > maxColHits) maxColHits = t
                }
                val isBull = sumBull >= sumBear
                val candleHeight = (gMaxY - gMinY)
                if (candleHeight >= rowStep * 3) {
                    // Estimate body bounds from dense vertical rows around the center column
                    val centerX = (hits[groupStart].x + hits[groupEnd].x) / 2
                    val bodyRows = ArrayList<Int>()
                    val sideThreshold = max(1, (groupSize * 0.55f).toInt())
                    var yy = gMinY
                    while (yy <= gMaxY) {
                        var match = 0
                        for (k in groupStart..groupEnd) {
                            val px = bitmap.getPixel(hits[k].x, yy)
                            val r = Color.red(px)
                            val g = Color.green(px)
                            val b = Color.blue(px)
                            val ok = if (isBull) {
                                g >= 105 && (g - r) >= 24 && (g - b) >= 12
                            } else {
                                r >= 125 && (r - g) >= 30 && (r - b) >= 22
                            }
                            if (ok) match++
                        }
                        if (match >= sideThreshold || groupSize <= 2) {
                            bodyRows.add(yy)
                        }
                        yy += rowStep
                    }
                    val bodyTop = (bodyRows.firstOrNull() ?: gMinY).toFloat() / h
                    val bodyBot = (bodyRows.lastOrNull() ?: gMaxY).toFloat() / h

                    candles.add(
                        PixelCandle(
                            index = candles.size,
                            xCenterFrac = centerX.toFloat() / w,
                            isBullish = isBull,
                            highFrac = gMinY.toFloat() / h,
                            lowFrac = gMaxY.toFloat() / h,
                            bodyTopFrac = min(bodyTop, bodyBot),
                            bodyBotFrac = max(bodyTop, bodyBot)
                        )
                    )
                }
            }
            i = groupEnd + 1
        }

        if (candles.size < 4) {
            return emptyResult(
                assetLabel,
                timeframe,
                "স্ক্রিনে স্পষ্ট ক্যান্ডেলস্টিক চার্ট দেখা যাচ্ছে না — Quotex চার্ট খুলে আবার ট্যাপ করুন।",
                "No clear candlestick chart detected — open a Quotex chart and tap again."
            )
        }

        val overallHighFrac = candles.minOf { it.highFrac }
        val overallLowFrac = candles.maxOf { it.lowFrac }
        val spanFrac = (overallLowFrac - overallHighFrac).coerceAtLeast(0.12f)
        val last = candles.last()

        // 1. Zones from real detected wicks
        val zones = mutableListOf<DetectedZone>()
        val resTouches = candles.count { abs(it.highFrac - overallHighFrac) < spanFrac * 0.14f }
        val supTouches = candles.count { abs(it.lowFrac - overallLowFrac) < spanFrac * 0.14f }

        zones.add(
            DetectedZone(
                id = "cv_res",
                type = ZoneType.RESISTANCE,
                labelBn = "রেজিস্ট্যান্স জোন (সেলার চাপ)",
                labelEn = "Resistance Zone",
                yCenterPercent = (overallHighFrac + spanFrac * 0.03f).coerceIn(0.16f, 0.72f),
                heightPercent = (spanFrac * 0.10f).coerceIn(0.035f, 0.08f),
                strengthPercent = (72 + min(resTouches, 4) * 5).coerceAtMost(93),
                explanationBn = "এখানে উপরের উইকগুলো বারবার বাধা পেয়েছে।",
                explanationEn = "Upper wicks rejected from this ceiling."
            )
        )
        zones.add(
            DetectedZone(
                id = "cv_sup",
                type = ZoneType.SUPPORT,
                labelBn = "সাপোর্ট জোন (বায়ার চাপ)",
                labelEn = "Support Zone",
                yCenterPercent = (overallLowFrac - spanFrac * 0.03f).coerceIn(0.20f, 0.74f),
                heightPercent = (spanFrac * 0.10f).coerceIn(0.035f, 0.08f),
                strengthPercent = (74 + min(supTouches, 4) * 5).coerceAtMost(94),
                explanationBn = "নিচের এই স্তরে বায়ারদের শক্ত সাপোর্ট রয়েছে।",
                explanationEn = "Lower wicks found demand at this floor."
            )
        )

        // Find strongest impulse move for an Order Block
        val avgBody = candles.map { it.bodyHeight }.average().toFloat().coerceAtLeast(0.005f)
        for (idx in candles.size - 1 downTo 1) {
            val curr = candles[idx]
            val prev = candles[idx - 1]
            if (curr.bodyHeight > avgBody * 1.9f && curr.isBullish != prev.isBullish) {
                zones.add(
                    DetectedZone(
                        id = "cv_ob",
                        type = if (curr.isBullish) ZoneType.ORDER_BLOCK_BULL else ZoneType.ORDER_BLOCK_BEAR,
                        labelBn = if (curr.isBullish) "বুলিশ অর্ডার ব্লক" else "বেয়ারিশ অর্ডার ব্লক",
                        labelEn = if (curr.isBullish) "Bullish OB" else "Bearish OB",
                        yCenterPercent = ((prev.highFrac + prev.lowFrac) / 2f).coerceIn(0.18f, 0.72f),
                        heightPercent = (prev.totalRange).coerceIn(0.03f, 0.075f),
                        strengthPercent = 80,
                        explanationBn = if (curr.isBullish) "বড় সবুজ মুভের আগের ডিমান্ড এরিয়া।" else "বড় লাল মুভের আগের সাপ্লাই এরিয়া।",
                        explanationEn = "Origin candle before strong displacement."
                    )
                )
                break
            }
        }

        // 2. Real Candlestick Pattern Recognition
        val patterns = mutableListOf<DetectedPattern>()
        for (idx in 1 until candles.size) {
            val c = candles[idx]
            val prev = candles[idx - 1]
            val pat = when {
                !prev.isBullish && c.isBullish && c.bodyHeight > prev.bodyHeight * 1.2f &&
                    c.bodyTopFrac <= prev.bodyTopFrac && c.bodyBotFrac >= prev.bodyBotFrac ->
                    DetectedPattern(
                        id = "cv_p_$idx",
                        type = PatternType.BULLISH_ENGULFING,
                        candleIndex = idx,
                        nameBn = "বুলিশ এঙ্গালফিং",
                        nameEn = "Bullish Engulfing",
                        signal = SignalDirection.CALL,
                        xPercent = c.xCenterFrac,
                        yPercent = c.lowFrac.coerceIn(0.16f, 0.72f),
                        confidence = 80,
                        noteBn = "আগের লাল ক্যান্ডেল ঢেকে ফেলেছে।",
                        noteEn = "Engulfed previous bearish candle."
                    )
                prev.isBullish && !c.isBullish && c.bodyHeight > prev.bodyHeight * 1.2f &&
                    c.bodyTopFrac <= prev.bodyTopFrac && c.bodyBotFrac >= prev.bodyBotFrac ->
                    DetectedPattern(
                        id = "cv_p_$idx",
                        type = PatternType.BEARISH_ENGULFING,
                        candleIndex = idx,
                        nameBn = "বেয়ারিশ এঙ্গালফিং",
                        nameEn = "Bearish Engulfing",
                        signal = SignalDirection.PUT,
                        xPercent = c.xCenterFrac,
                        yPercent = c.highFrac.coerceIn(0.16f, 0.72f),
                        confidence = 80,
                        noteBn = "আগের সবুজ ক্যান্ডেল ঢেকে ফেলেছে।",
                        noteEn = "Engulfed previous bullish candle."
                    )
                c.bodyHeight > avgBody * 1.8f && c.bodyHeight / c.totalRange > 0.72f ->
                    DetectedPattern(
                        id = "cv_p_$idx",
                        type = if (c.isBullish) PatternType.BULLISH_MARUBOZU else PatternType.BEARISH_MARUBOZU,
                        candleIndex = idx,
                        nameBn = if (c.isBullish) "বুলিশ মারুবোজু" else "বেয়ারিশ মারুবোজু",
                        nameEn = if (c.isBullish) "Bull Marubozu" else "Bear Marubozu",
                        signal = if (c.isBullish) SignalDirection.CALL else SignalDirection.PUT,
                        xPercent = c.xCenterFrac,
                        yPercent = (if (c.isBullish) c.lowFrac else c.highFrac).coerceIn(0.16f, 0.72f),
                        confidence = 76,
                        noteBn = if (c.isBullish) "শক্তিশালী বায়ার মোমেন্টাম।" else "শক্তিশালী সেলার চাপ।",
                        noteEn = "Strong full-body momentum candle."
                    )
                c.lowerWick > c.bodyHeight * 1.9f && c.upperWick < c.bodyHeight * 0.9f ->
                    DetectedPattern(
                        id = "cv_p_$idx",
                        type = PatternType.HAMMER,
                        candleIndex = idx,
                        nameBn = "হ্যামার (রিজেকশন)",
                        nameEn = "Hammer",
                        signal = SignalDirection.CALL,
                        xPercent = c.xCenterFrac,
                        yPercent = c.lowFrac.coerceIn(0.16f, 0.72f),
                        confidence = 74,
                        noteBn = "নিচ থেকে লম্বা বায়ার রিজেকশন উইক।",
                        noteEn = "Strong lower wick rejection."
                    )
                c.upperWick > c.bodyHeight * 1.9f && c.lowerWick < c.bodyHeight * 0.9f ->
                    DetectedPattern(
                        id = "cv_p_$idx",
                        type = PatternType.SHOOTING_STAR,
                        candleIndex = idx,
                        nameBn = "শুটিং স্টার",
                        nameEn = "Shooting Star",
                        signal = SignalDirection.PUT,
                        xPercent = c.xCenterFrac,
                        yPercent = c.highFrac.coerceIn(0.16f, 0.72f),
                        confidence = 73,
                        noteBn = "উপর থেকে সেলার রিজেকশন উইক।",
                        noteEn = "Strong upper wick rejection."
                    )
                c.bodyHeight / c.totalRange < 0.16f && c.totalRange > avgBody * 0.7f ->
                    DetectedPattern(
                        id = "cv_p_$idx",
                        type = PatternType.DOJI,
                        candleIndex = idx,
                        nameBn = "ডোজি",
                        nameEn = "Doji",
                        signal = SignalDirection.WAIT,
                        xPercent = c.xCenterFrac,
                        yPercent = c.highFrac.coerceIn(0.16f, 0.72f),
                        confidence = 58,
                        noteBn = "মার্কেটে অনিশ্চয়তা — অপেক্ষা করুন।",
                        noteEn = "Market indecision candle."
                    )
                else -> null
            }
            if (pat != null) patterns.add(pat)
        }

        // Keep up to 5 well-spaced patterns so live overlay stays surgical & readable
        val spaced = mutableListOf<DetectedPattern>()
        for (p in patterns.asReversed()) {
            if (spaced.none { abs(it.xPercent - p.xPercent) < 0.12f }) {
                spaced.add(p)
            }
            if (spaced.size >= 5) break
        }
        spaced.reverse()

        // 3. Real Probability Calculation from extracted candles
        var bullScore = 50.0
        val reasonsBn = mutableListOf<String>()
        val reasonsEn = mutableListOf<String>()

        val recent = candles.takeLast(min(5, candles.size))
        val bullCount = recent.count { it.isBullish }
        val bearCount = recent.size - bullCount
        val slopeDelta = (recent.first().closeFrac - recent.last().closeFrac) / spanFrac // positive = going UP

        if (slopeDelta > 0.12f) {
            bullScore += 11
            reasonsBn.add("শেষ ${recent.size} ক্যান্ডেলে ঊর্ধ্বমুখী মোমেন্টাম ($bullCount সবুজ)।")
            reasonsEn.add("Recent ${recent.size} candles trend upward ($bullCount bullish).")
        } else if (slopeDelta < -0.12f) {
            bullScore -= 11
            reasonsBn.add("শেষ ${recent.size} ক্যান্ডেলে নিম্নমুখী চাপ ($bearCount লাল)।")
            reasonsEn.add("Recent ${recent.size} candles trend downward ($bearCount bearish).")
        }

        // Support / Resistance bounce pressure
        val distToSup = abs(overallLowFrac - last.lowFrac) / spanFrac
        val distToRes = abs(last.highFrac - overallHighFrac) / spanFrac
        if (distToSup < 0.22f) {
            bullScore += 12
            reasonsBn.add("দাম এখন সাপোর্ট জোনের খুব কাছে — রিবাউন্ড হওয়ার সম্ভাবনা।")
            reasonsEn.add("Price is hugging Support Zone — bounce probability rising.")
        } else if (distToRes < 0.22f) {
            bullScore -= 12
            reasonsBn.add("দাম এখন রেজিস্ট্যান্স জোনের কাছে — রিজেকশন ঝুঁকি।")
            reasonsEn.add("Price is testing Resistance Zone — pullback risk elevated.")
        }

        // Latest candle wick rejection
        if (last.lowerWick > last.upperWick * 1.6f && last.lowerWick > last.bodyHeight * 0.7f) {
            bullScore += 7
            reasonsBn.add("শেষ ক্যান্ডেলে নিচে থেকে বায়ার রিজেকশন দেখা গেছে।")
            reasonsEn.add("Latest candle shows lower buyer wick rejection.")
        } else if (last.upperWick > last.lowerWick * 1.6f && last.upperWick > last.bodyHeight * 0.7f) {
            bullScore -= 7
            reasonsBn.add("শেষ ক্যান্ডেলে উপর থেকে সেলার রিজেকশন দেখা গেছে।")
            reasonsEn.add("Latest candle shows upper seller wick rejection.")
        }

        spaced.lastOrNull()?.let { lp ->
            when (lp.signal) {
                SignalDirection.CALL -> {
                    bullScore += 8
                    reasonsBn.add("প্যাটার্ন: ${lp.nameBn} (আপ সিগন্যাল)।")
                    reasonsEn.add("Pattern: ${lp.nameEn} (Bullish).")
                }
                SignalDirection.PUT -> {
                    bullScore -= 8
                    reasonsBn.add("প্যাটার্ন: ${lp.nameBn} (ডাউন সিগন্যাল)।")
                    reasonsEn.add("Pattern: ${lp.nameEn} (Bearish).")
                }
                SignalDirection.WAIT -> Unit
            }
        }

        val clampedBull = bullScore.coerceIn(16.0, 84.0)
        val direction: SignalDirection
        val probability: Int
        when {
            clampedBull >= 56 -> {
                direction = SignalDirection.CALL
                probability = clampedBull.toInt().coerceIn(56, 84)
            }
            clampedBull <= 44 -> {
                direction = SignalDirection.PUT
                probability = (100 - clampedBull).toInt().coerceIn(56, 84)
            }
            else -> {
                direction = SignalDirection.WAIT
                probability = (50 + abs(clampedBull - 50)).toInt().coerceIn(50, 55)
            }
        }

        val trendBn = when {
            direction == SignalDirection.CALL -> "বুলিশ বাউন্স / আপ (${candles.size} ক্যান্ডেল)"
            direction == SignalDirection.PUT -> "বেয়ারিশ চাপ / ডাউন (${candles.size} ক্যান্ডেল)"
            else -> "রেঞ্জিং / অপেক্ষা (${candles.size} ক্যান্ডেল)"
        }
        val trendEn = when {
            direction == SignalDirection.CALL -> "Bullish Bias (${candles.size} candles)"
            direction == SignalDirection.PUT -> "Bearish Bias (${candles.size} candles)"
            else -> "Neutral Range (${candles.size} candles)"
        }

        val summaryBn = when (direction) {
            SignalDirection.CALL -> "লাইভ চার্ট স্ক্যান অনুযায়ী পরের মুভ উপরে (CALL) যাওয়ার সম্ভাবনা $probability%।"
            SignalDirection.PUT -> "লাইভ চার্ট স্ক্যান অনুযায়ী পরের মুভ নিচে (PUT) যাওয়ার সম্ভাবনা $probability%।"
            SignalDirection.WAIT -> "মার্কেট এখন মাঝামাঝি রেঞ্জে; পরিষ্কার ব্রেকআউট পর্যন্ত অপেক্ষা করুন।"
        }
        val summaryEn = when (direction) {
            SignalDirection.CALL -> "Live screen scan detects $probability% upward (CALL) bias."
            SignalDirection.PUT -> "Live screen scan detects $probability% downward (PUT) bias."
            SignalDirection.WAIT -> "Price is balanced; wait for confirmation."
        }

        return ChartAnalysisResult(
            assetLabel = assetLabel,
            timeframe = timeframe,
            direction = direction,
            probabilityPercent = probability,
            trendLabelBn = trendBn,
            trendLabelEn = trendEn,
            summaryBn = summaryBn,
            summaryEn = summaryEn,
            reasonsBn = reasonsBn,
            reasonsEn = reasonsEn,
            zones = zones,
            patterns = spaced,
            riskNoteBn = "অন-ডিভাইস লাইভ CV স্ক্যান (শিক্ষামূলক বিশ্লেষণ — নিশ্চিত লাভ নয়)।",
            riskNoteEn = "On-device live CV scan (educational analysis only).",
            isAiGenerated = false
        )
    }

    private fun emptyResult(asset: String, tf: String, msgBn: String, msgEn: String) =
        ChartAnalysisResult(
            assetLabel = asset,
            timeframe = tf,
            direction = SignalDirection.WAIT,
            probabilityPercent = 50,
            trendLabelBn = "চার্ট পাওয়া যায়নি",
            trendLabelEn = "No Chart Found",
            summaryBn = msgBn,
            summaryEn = msgEn,
            reasonsBn = emptyList(),
            reasonsEn = emptyList(),
            zones = emptyList(),
            patterns = emptyList(),
            isAiGenerated = false
        )
}
