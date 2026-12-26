package com.example.engine

import com.example.model.Candle
import com.example.model.ChartAnalysisResult
import com.example.model.DetectedPattern
import com.example.model.DetectedZone
import com.example.model.MarketScenario
import com.example.model.PatternType
import com.example.model.SignalDirection
import com.example.model.ZoneType
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Generates realistic practice candlestick series and runs real algorithmic
 * technical analysis (S/R clustering, Order Blocks, Candle Patterns, EMA, RSI)
 * for the live animated chart studio.
 */
object LiveChartEngine {

    private val random = Random(2026)

    fun generateInitialCandles(
        scenario: MarketScenario,
        count: Int = 38
    ): List<Candle> {
        val candles = mutableListOf<Candle>()
        var price = scenario.basePrice
        val v = scenario.volatility
        val supportAnchor = scenario.basePrice - v * 4.5
        val resistAnchor = scenario.basePrice + v * 4.8

        for (i in 0 until count) {
            val wave = sin(i * 0.42) * v * 0.9
            var delta = (random.nextDouble() - 0.48) * v * 1.9 + wave * 0.35

            // Inject recognizable swing structure around anchors so S/R zones are educational & realistic
            if (price <= supportAnchor) delta = abs(delta) + v * 0.65
            if (price >= resistAnchor) delta = -abs(delta) - v * 0.65

            val open = price
            var close = open + delta

            // Create occasional classic candle setups near the end for clear visual marking
            if (i == count - 6) {
                // Hammer rejection near low
                close = open + v * 0.25
                val low = min(open, close) - v * 1.8
                val high = max(open, close) + v * 0.12
                candles.add(Candle(i, open, high, low, close, 1.3f))
                price = close
                continue
            }
            if (i == count - 3) {
                // Setup small opposing candle before engulfing
                close = open - v * 0.45
                val high = max(open, close) + v * 0.25
                val low = min(open, close) - v * 0.2
                candles.add(Candle(i, open, high, low, close, 0.9f))
                price = close
                continue
            }
            if (i == count - 2) {
                // Bullish engulfing candle
                close = open + v * 1.45
                val high = max(open, close) + v * 0.22
                val low = min(open, close) - v * 0.18
                candles.add(Candle(i, open, high, low, close, 1.9f))
                price = close
                continue
            }

            val upperWick = random.nextDouble(0.15, 0.85) * v
            val lowerWick = random.nextDouble(0.15, 0.85) * v
            val high = max(open, close) + upperWick
            val low = min(open, close) - lowerWick
            candles.add(Candle(i, open, high, low, close, random.nextFloat() * 1.2f + 0.6f))
            price = close
        }
        return candles
    }

    fun nextCandle(
        scenario: MarketScenario,
        existing: List<Candle>,
        bias: Double = 0.0
    ): Candle {
        val last = existing.last()
        val v = scenario.volatility
        val recentLow = existing.takeLast(20).minOf { it.low }
        val recentHigh = existing.takeLast(20).maxOf { it.high }
        val mid = (recentLow + recentHigh) / 2.0

        val meanRevert = ((mid - last.close) / max(recentHigh - recentLow, v)).coerceIn(-0.45, 0.45) * v * 0.75
        val randStep = (random.nextDouble() - 0.5) * v * 2.1 + bias * v * 0.6 + meanRevert
        val open = last.close
        val close = open + randStep
        val high = max(open, close) + random.nextDouble(0.08, 0.92) * v
        val low = min(open, close) - random.nextDouble(0.08, 0.92) * v
        return Candle(
            index = last.index + 1,
            open = open,
            high = high,
            low = low,
            close = close,
            volume = random.nextFloat() * 1.4f + 0.5f
        )
    }

    fun computeEma(candles: List<Candle>, period: Int): List<Double> {
        if (candles.isEmpty()) return emptyList()
        val k = 2.0 / (period + 1)
        val result = ArrayList<Double>(candles.size)
        var ema = candles.first().close
        result.add(ema)
        for (i in 1 until candles.size) {
            ema = candles[i].close * k + ema * (1.0 - k)
            result.add(ema)
        }
        return result
    }

    fun computeRsi(candles: List<Candle>, period: Int = 14): Float {
        if (candles.size < period + 1) return 50f
        var gainSum = 0.0
        var lossSum = 0.0
        val start = candles.size - period
        for (i in start until candles.size) {
            val change = candles[i].close - candles[i - 1].close
            if (change > 0) gainSum += change else lossSum += abs(change)
        }
        if (lossSum == 0.0) return 90f
        val rs = (gainSum / period) / (lossSum / period)
        return (100.0 - (100.0 / (1.0 + rs))).toFloat().coerceIn(5f, 95f)
    }

    fun analyzeChart(
        candles: List<Candle>,
        scenario: MarketScenario,
        timeframe: String
    ): ChartAnalysisResult {
        if (candles.size < 8) {
            return ChartAnalysisResult(
                assetLabel = scenario.pairName,
                timeframe = timeframe,
                direction = SignalDirection.WAIT,
                probabilityPercent = 50,
                trendLabelBn = "তথ্য সংগ্রহ চলছে...",
                trendLabelEn = "Collecting data...",
                summaryBn = "বিশ্লেষণের জন্য আরও কিছু ক্যান্ডেল প্রয়োজন।",
                summaryEn = "Need a few more candles to compute analysis.",
                reasonsBn = emptyList(),
                reasonsEn = emptyList(),
                zones = emptyList(),
                patterns = emptyList()
            )
        }

        val minLow = candles.minOf { it.low }
        val maxHigh = candles.maxOf { it.high }
        val span = (maxHigh - minLow).coerceAtLeast(scenario.volatility * 2)
        val zoneThickness = span * 0.085

        // 1. Detect Swing Highs (Resistance) & Swing Lows (Support)
        val swingHighs = mutableListOf<Double>()
        val swingLows = mutableListOf<Double>()
        for (i in 2 until candles.size - 2) {
            val c = candles[i]
            if (c.high >= candles[i - 1].high && c.high >= candles[i - 2].high &&
                c.high >= candles[i + 1].high && c.high >= candles[i + 2].high
            ) {
                swingHighs.add(c.high)
            }
            if (c.low <= candles[i - 1].low && c.low <= candles[i - 2].low &&
                c.low <= candles[i + 1].low && c.low <= candles[i + 2].low
            ) {
                swingLows.add(c.low)
            }
        }

        val resistancePrice = swingHighs.maxOrNull() ?: maxHigh
        val supportPrice = swingLows.minOrNull() ?: minLow

        val zones = mutableListOf<DetectedZone>()
        zones.add(
            DetectedZone(
                id = "res_main",
                type = ZoneType.RESISTANCE,
                labelBn = "রেজিস্ট্যান্স জোন (বিক্রয় চাপ)",
                labelEn = "Resistance Zone (Supply)",
                priceLow = resistancePrice - zoneThickness,
                priceHigh = resistancePrice + zoneThickness * 0.2,
                strengthPercent = (72 + swingHighs.size.coerceAtMost(4) * 5).coerceAtMost(92),
                explanationBn = "এখানে দাম আগে বাধা পেয়ে নিচে ফিরেছিল।",
                explanationEn = "Previous swing highs rejected price from this ceiling."
            )
        )
        zones.add(
            DetectedZone(
                id = "sup_main",
                type = ZoneType.SUPPORT,
                labelBn = "সাপোর্ট জোন (ক্রয় চাপ)",
                labelEn = "Support Zone (Demand)",
                priceLow = supportPrice - zoneThickness * 0.2,
                priceHigh = supportPrice + zoneThickness,
                strengthPercent = (74 + swingLows.size.coerceAtMost(4) * 4).coerceAtMost(93),
                explanationBn = "এখানে বায়াররা বারবার দাম উপরে ঠেলে তুলেছে।",
                explanationEn = "Previous swing lows attracted strong buying pressure."
            )
        )

        // Find a Bullish Order Block (last bearish candle before a large bullish impulse)
        for (i in candles.size - 5 downTo 3) {
            val prev = candles[i - 1]
            val curr = candles[i]
            if (!prev.isBullish && curr.isBullish && curr.bodySize > prev.bodySize * 1.6) {
                zones.add(
                    DetectedZone(
                        id = "ob_bull_$i",
                        type = ZoneType.ORDER_BLOCK_BULL,
                        labelBn = "বুলিশ অর্ডার ব্লক",
                        labelEn = "Bullish Order Block",
                        priceLow = prev.low,
                        priceHigh = prev.high,
                        strengthPercent = 79,
                        explanationBn = "শক্তিশালী আপ-মুভের আগের ডিমান্ড এরিয়া।",
                        explanationEn = "Last bearish candle before bullish displacement."
                    )
                )
                break
            }
        }

        // Find a Bearish Order Block if space allows
        for (i in candles.size - 4 downTo 4) {
            val prev = candles[i - 1]
            val curr = candles[i]
            if (prev.isBullish && !curr.isBullish && curr.bodySize > prev.bodySize * 1.65) {
                zones.add(
                    DetectedZone(
                        id = "ob_bear_$i",
                        type = ZoneType.ORDER_BLOCK_BEAR,
                        labelBn = "বেয়ারিশ অর্ডার ব্লক",
                        labelEn = "Bearish Order Block",
                        priceLow = prev.low,
                        priceHigh = prev.high,
                        strengthPercent = 76,
                        explanationBn = "শক্তিশালী ডাউন-মুভের আগের সাপ্লাই এরিয়া।",
                        explanationEn = "Last bullish candle before sharp drop."
                    )
                )
                break
            }
        }

        // 2. Detect Candlestick Patterns across the visible series
        val patterns = mutableListOf<DetectedPattern>()
        for (i in 2 until candles.size) {
            val c = candles[i]
            val prev = candles[i - 1]
            val avgRange = candles.subList(max(0, i - 6), i).map { it.totalRange }.average().coerceAtLeast(1e-9)

            val pattern = when {
                // Bullish Engulfing
                !prev.isBullish && c.isBullish && c.close > prev.open && c.open <= prev.close && c.bodySize > prev.bodySize * 1.15 ->
                    DetectedPattern(
                        id = "pat_$i",
                        type = PatternType.BULLISH_ENGULFING,
                        candleIndex = i,
                        nameBn = "বুলিশ এঙ্গালফিং",
                        nameEn = "Bullish Engulfing",
                        signal = SignalDirection.CALL,
                        confidence = 80,
                        noteBn = "আগের লাল ক্যান্ডেল ঢেকে ফেলেছে — বায়ার শক্তিশালী।",
                        noteEn = "Engulfed previous red candle — buyers in control."
                    )
                // Bearish Engulfing
                prev.isBullish && !c.isBullish && c.open >= prev.close && c.close < prev.open && c.bodySize > prev.bodySize * 1.15 ->
                    DetectedPattern(
                        id = "pat_$i",
                        type = PatternType.BEARISH_ENGULFING,
                        candleIndex = i,
                        nameBn = "বেয়ারিশ এঙ্গালফিং",
                        nameEn = "Bearish Engulfing",
                        signal = SignalDirection.PUT,
                        confidence = 79,
                        noteBn = "আগের সবুজ ক্যান্ডেল ঢেকে ফেলেছে — সেলার শক্তিশালী।",
                        noteEn = "Engulfed previous green candle — sellers taking over."
                    )
                // Hammer / Bullish Pin Bar
                c.lowerWick > c.bodySize * 2.1 && c.upperWick < c.bodySize * 0.8 && c.totalRange > avgRange * 0.7 ->
                    DetectedPattern(
                        id = "pat_$i",
                        type = PatternType.HAMMER,
                        candleIndex = i,
                        nameBn = "হ্যামার (রিজেকশন)",
                        nameEn = "Hammer",
                        signal = SignalDirection.CALL,
                        confidence = 74,
                        noteBn = "নিচ থেকে লম্বা রিজেকশন উইক — উপরে ঘোরার ইঙ্গিত।",
                        noteEn = "Long lower wick rejection — possible bullish bounce."
                    )
                // Shooting Star
                c.upperWick > c.bodySize * 2.1 && c.lowerWick < c.bodySize * 0.8 && c.totalRange > avgRange * 0.7 ->
                    DetectedPattern(
                        id = "pat_$i",
                        type = PatternType.SHOOTING_STAR,
                        candleIndex = i,
                        nameBn = "শুটিং স্টার",
                        nameEn = "Shooting Star",
                        signal = SignalDirection.PUT,
                        confidence = 73,
                        noteBn = "উপর থেকে সেলার রিজেকশন — নিচে নামতে পারে।",
                        noteEn = "Long upper rejection wick — bearish reversal risk."
                    )
                // Bullish Marubozu
                c.isBullish && c.bodySize / c.totalRange > 0.80 && c.totalRange > avgRange * 1.25 ->
                    DetectedPattern(
                        id = "pat_$i",
                        type = PatternType.BULLISH_MARUBOZU,
                        candleIndex = i,
                        nameBn = "মারুবোজু (আপ)",
                        nameEn = "Bull Marubozu",
                        signal = SignalDirection.CALL,
                        confidence = 76,
                        noteBn = "প্রায় উইকহীন বড় সবুজ ক্যান্ডেল — তীব্র আপ মোমেন্টাম।",
                        noteEn = "Full-body green surge — strong bullish momentum."
                    )
                // Bearish Marubozu
                !c.isBullish && c.bodySize / c.totalRange > 0.80 && c.totalRange > avgRange * 1.25 ->
                    DetectedPattern(
                        id = "pat_$i",
                        type = PatternType.BEARISH_MARUBOZU,
                        candleIndex = i,
                        nameBn = "মারুবোজু (ডাউন)",
                        nameEn = "Bear Marubozu",
                        signal = SignalDirection.PUT,
                        confidence = 75,
                        noteBn = "প্রায় উইকহীন বড় লাল ক্যান্ডেল — তীব্র ডাউন চাপ।",
                        noteEn = "Full-body red candle — strong bearish pressure."
                    )
                // Doji
                c.bodySize / c.totalRange < 0.14 && c.totalRange > avgRange * 0.55 ->
                    DetectedPattern(
                        id = "pat_$i",
                        type = PatternType.DOJI,
                        candleIndex = i,
                        nameBn = "ডোজি (অনিশ্চয়তা)",
                        nameEn = "Doji",
                        signal = SignalDirection.WAIT,
                        confidence = 55,
                        noteBn = "বায়ার-সেলার সমান — পরবর্তী ক্যান্ডেলের জন্য অপেক্ষা করুন।",
                        noteEn = "Market indecision — await confirmation candle."
                    )
                else -> null
            }
            if (pattern != null) {
                patterns.add(pattern)
            }
        }

        // Keep the latest 6 patterns neatly spaced so the chart labels never overcrowd
        val filteredPatterns = mutableListOf<DetectedPattern>()
        for (p in patterns.asReversed()) {
            if (filteredPatterns.none { abs(it.candleIndex - p.candleIndex) <= 3 }) {
                filteredPatterns.add(p)
            }
            if (filteredPatterns.size >= 6) break
        }
        filteredPatterns.reverse()

        // 3. Technical indicators & Probability Scoring
        val emaFast = computeEma(candles, 9)
        val emaSlow = computeEma(candles, 21)
        val fastNow = emaFast.last()
        val slowNow = emaSlow.last()
        val rsi = computeRsi(candles, 14)
        val lastClose = candles.last().close

        var bullScore = 50.0
        val reasonsBn = mutableListOf<String>()
        val reasonsEn = mutableListOf<String>()

        if (fastNow > slowNow) {
            bullScore += 11
            reasonsBn.add("EMA(9) এখন EMA(21)-এর উপরে — স্বল্পমেয়াদি ট্রেন্ড ঊর্ধ্বমুখী।")
            reasonsEn.add("EMA(9) is above EMA(21), confirming short-term bullish structure.")
        } else {
            bullScore -= 11
            reasonsBn.add("EMA(9) এখন EMA(21)-এর নিচে — স্বল্পমেয়াদি ট্রেন্ড নিম্নমুখী।")
            reasonsEn.add("EMA(9) is below EMA(21), indicating short-term bearish bias.")
        }

        when {
            rsi < 34 -> {
                bullScore += 13
                reasonsBn.add("RSI ${rsi.toInt()} (ওভারসোল্ড) — দাম ঘুরে উপরে উঠতে পারে।")
                reasonsEn.add("RSI ${rsi.toInt()} is oversold, raising bounce probability.")
            }
            rsi > 66 -> {
                bullScore -= 13
                reasonsBn.add("RSI ${rsi.toInt()} (ওভারবট) — দাম কিছুটা নিচে নামতে পারে।")
                reasonsEn.add("RSI ${rsi.toInt()} is overbought, raising pullback risk.")
            }
            rsi >= 52 -> {
                bullScore += 4
                reasonsBn.add("RSI ${rsi.toInt()} — মাঝারি বায়ার মোমেন্টাম বজায় আছে।")
                reasonsEn.add("RSI ${rsi.toInt()} shows moderate upward momentum.")
            }
            else -> {
                bullScore -= 4
                reasonsBn.add("RSI ${rsi.toInt()} — মাঝারি সেলার চাপ বিদ্যমান।")
                reasonsEn.add("RSI ${rsi.toInt()} reflects moderate selling pressure.")
            }
        }

        val distToSupport = abs(lastClose - supportPrice) / span
        val distToResist = abs(resistancePrice - lastClose) / span
        if (distToSupport < 0.24) {
            bullScore += 11
            reasonsBn.add("বর্তমান দাম সাপোর্ট জোনের খুব কাছাকাছি — বাউন্স হতে পারে।")
            reasonsEn.add("Price is testing the Support Zone — potential bounce setup.")
        } else if (distToResist < 0.24) {
            bullScore -= 11
            reasonsBn.add("বর্তমান দাম রেজিস্ট্যান্স জোনে — রিজেকশনের সম্ভাবনা।")
            reasonsEn.add("Price is pressing Resistance Zone — rejection risk elevated.")
        }

        val latestPattern = filteredPatterns.lastOrNull { candles.last().index - it.candleIndex <= 4 }
        if (latestPattern != null) {
            when (latestPattern.signal) {
                SignalDirection.CALL -> {
                    bullScore += 10
                    reasonsBn.add("সাম্প্রতিক প্যাটার্ন: ${latestPattern.nameBn} (আপ সিগন্যাল)।")
                    reasonsEn.add("Recent pattern: ${latestPattern.nameEn} (Bullish bias).")
                }
                SignalDirection.PUT -> {
                    bullScore -= 10
                    reasonsBn.add("সাম্প্রতিক প্যাটার্ন: ${latestPattern.nameBn} (ডাউন সিগন্যাল)।")
                    reasonsEn.add("Recent pattern: ${latestPattern.nameEn} (Bearish bias).")
                }
                SignalDirection.WAIT -> {
                    reasonsBn.add("সাম্প্রতিক ক্যান্ডেল ডোজি — কনফার্মেশনের অপেক্ষা ভালো।")
                    reasonsEn.add("Recent Doji candle suggests caution and confirmation.")
                }
            }
        }

        val clampedBull = bullScore.coerceIn(14.0, 88.0)
        val direction: SignalDirection
        val probability: Int
        when {
            clampedBull >= 57 -> {
                direction = SignalDirection.CALL
                probability = clampedBull.toInt().coerceIn(58, 86)
            }
            clampedBull <= 43 -> {
                direction = SignalDirection.PUT
                probability = (100 - clampedBull).toInt().coerceIn(58, 86)
            }
            else -> {
                direction = SignalDirection.WAIT
                probability = (50 + abs(clampedBull - 50)).toInt().coerceIn(50, 56)
            }
        }

        val trendBn = when {
            fastNow > slowNow && rsi > 52 -> "বুলিশ আপট্রেন্ড"
            fastNow < slowNow && rsi < 48 -> "বেয়ারিশ ডাউনট্রেন্ড"
            else -> "সাইডওয়েজ / রেঞ্জিং"
        }
        val trendEn = when {
            fastNow > slowNow && rsi > 52 -> "Bullish Uptrend"
            fastNow < slowNow && rsi < 48 -> "Bearish Downtrend"
            else -> "Sideways / Ranging"
        }

        val summaryBn = when (direction) {
            SignalDirection.CALL -> "টেকনিক্যাল সূচক ও জোন অনুযায়ী পরের ক্যান্ডেল উপরে (CALL) যাওয়ার সম্ভাবনা $probability%।"
            SignalDirection.PUT -> "টেকনিক্যাল সূচক ও জোন অনুযায়ী পরের ক্যান্ডেল নিচে (PUT) যাওয়ার সম্ভাবনা $probability%।"
            SignalDirection.WAIT -> "মার্কেট এখন দ্বিধান্বিত অবস্থায় আছে; পরিষ্কার ব্রেকআউট বা রিজেকশনের জন্য অপেক্ষা করুন।"
        }
        val summaryEn = when (direction) {
            SignalDirection.CALL -> "Technical structure and zones indicate a $probability% probability of an upward (CALL) move."
            SignalDirection.PUT -> "Technical structure and zones indicate a $probability% probability of a downward (PUT) move."
            SignalDirection.WAIT -> "Market is indecisive inside a range; wait for a clear breakout or rejection."
        }

        return ChartAnalysisResult(
            assetLabel = scenario.pairName,
            timeframe = timeframe,
            direction = direction,
            probabilityPercent = probability,
            trendLabelBn = trendBn,
            trendLabelEn = trendEn,
            summaryBn = summaryBn,
            summaryEn = summaryEn,
            reasonsBn = reasonsBn,
            reasonsEn = reasonsEn,
            rsiValue = rsi,
            emaBiasBn = if (fastNow >= slowNow) "EMA ক্রস: আপ" else "EMA ক্রস: ডাউন",
            emaBiasEn = if (fastNow >= slowNow) "EMA Cross: Bullish" else "EMA Cross: Bearish",
            zones = zones,
            patterns = filteredPatterns,
            riskNoteBn = "এটি প্র্যাকটিস/সিমুলেশন চার্টের গাণিতিক বিশ্লেষণ। রিয়েল ট্রেডে ঝুঁকি ব্যবস্থাপনা মেনে চলুন।",
            riskNoteEn = "Simulation chart algorithmic reading. Always apply strict risk management on live accounts.",
            isAiGenerated = false
        )
    }
}
