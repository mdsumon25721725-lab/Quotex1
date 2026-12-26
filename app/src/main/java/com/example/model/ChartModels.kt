package com.example.model

enum class AppLanguage(val code: String, val label: String) {
    BN("BN", "বাংলা"),
    EN("EN", "English")
}

enum class AppTab(val route: String) {
    LIVE("live_chart"),
    SCANNER("ai_scanner"),
    GUIDE("pattern_guide"),
    HISTORY("history")
}

enum class SignalDirection {
    CALL,
    PUT,
    WAIT
}

enum class ZoneType {
    SUPPORT,
    RESISTANCE,
    ORDER_BLOCK_BULL,
    ORDER_BLOCK_BEAR
}

enum class PatternType {
    BULLISH_ENGULFING,
    BEARISH_ENGULFING,
    HAMMER,
    SHOOTING_STAR,
    DOJI,
    MORNING_STAR,
    EVENING_STAR,
    BULLISH_MARUBOZU,
    BEARISH_MARUBOZU,
    PIN_BAR_BULL,
    PIN_BAR_BEAR
}

enum class MarketScenario(
    val id: String,
    val pairName: String,
    val basePrice: Double,
    val volatility: Double,
    val digits: Int
) {
    EURUSD_OTC("eurusd_otc", "EUR/USD OTC", 1.08420, 0.00055, 5),
    GBPJPY_OTC("gbpjpy_otc", "GBP/JPY OTC", 191.450, 0.085, 3),
    XAUUSD("xauusd", "GOLD (XAU)", 2642.50, 1.90, 2),
    BTCUSD("btcusd", "BTC/USD", 96420.0, 140.0, 1)
}

data class Candle(
    val index: Int,
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double,
    val volume: Float = 1f
) {
    val isBullish: Boolean get() = close >= open
    val bodySize: Double get() = kotlin.math.abs(close - open)
    val totalRange: Double get() = (high - low).coerceAtLeast(1e-9)
    val upperWick: Double get() = high - maxOf(open, close)
    val lowerWick: Double get() = minOf(open, close) - low
}

data class DetectedZone(
    val id: String,
    val type: ZoneType,
    val labelBn: String,
    val labelEn: String,
    val priceLow: Double = 0.0,
    val priceHigh: Double = 0.0,
    val yCenterPercent: Float = 0.5f,
    val heightPercent: Float = 0.08f,
    val xStartPercent: Float = 0f,
    val xEndPercent: Float = 1f,
    val strengthPercent: Int = 78,
    val explanationBn: String = "",
    val explanationEn: String = ""
)

data class DetectedPattern(
    val id: String,
    val type: PatternType?,
    val candleIndex: Int,
    val nameBn: String,
    val nameEn: String,
    val signal: SignalDirection,
    val xPercent: Float = 0.5f,
    val yPercent: Float = 0.5f,
    val confidence: Int = 70,
    val noteBn: String = "",
    val noteEn: String = ""
)

data class ChartAnalysisResult(
    val id: String = System.currentTimeMillis().toString(),
    val assetLabel: String,
    val timeframe: String,
    val direction: SignalDirection,
    val probabilityPercent: Int,
    val trendLabelBn: String,
    val trendLabelEn: String,
    val summaryBn: String,
    val summaryEn: String,
    val reasonsBn: List<String>,
    val reasonsEn: List<String>,
    val rsiValue: Float = 50f,
    val emaBiasBn: String = "",
    val emaBiasEn: String = "",
    val zones: List<DetectedZone>,
    val patterns: List<DetectedPattern>,
    val targetPriceOffsetPercent: Float = 0.14f,
    val riskNoteBn: String = "",
    val riskNoteEn: String = "",
    val isAiGenerated: Boolean = false,
    val timestampMillis: Long = System.currentTimeMillis()
)

data class ChartOverlaySettings(
    val showZones: Boolean = true,
    val showPatterns: Boolean = true,
    val showEma: Boolean = true,
    val showPrediction: Boolean = true,
    val showGrid: Boolean = true,
    val stealthHudEnabled: Boolean = false,
    val hudAlpha: Float = 0.90f
)

data class CandleGuideItem(
    val id: String,
    val patternType: PatternType,
    val nameBn: String,
    val nameEn: String,
    val signal: SignalDirection,
    val winStrengthPercent: Int,
    val shortDescBn: String,
    val shortDescEn: String,
    val howToReadBn: String,
    val howToReadEn: String
)

data class ZoneGuideItem(
    val id: String,
    val zoneType: ZoneType,
    val nameBn: String,
    val nameEn: String,
    val roleBn: String,
    val roleEn: String
)
