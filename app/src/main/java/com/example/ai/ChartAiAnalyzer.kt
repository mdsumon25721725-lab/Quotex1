package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.example.model.ChartAnalysisResult
import com.example.model.DetectedPattern
import com.example.model.DetectedZone
import com.example.model.PatternType
import com.example.model.SignalDirection
import com.example.model.ZoneType
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.max

private const val TAG = "ChartAiAnalyzer"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class ChartAiAnalyzer {

    companion object {
        fun ensureFirebaseReady(context: Context): Boolean {
            return try {
                if (FirebaseApp.getApps(context).isNotEmpty()) {
                    true
                } else {
                    FirebaseApp.initializeApp(context) != null
                }
            } catch (e: Exception) {
                Log.w(TAG, "FirebaseApp unavailable in this build: ${e.message}")
                false
            }
        }
    }

    private val zoneSchema = Schema.obj(
        properties = mapOf(
            "type" to Schema.enumeration(
                values = listOf("SUPPORT", "RESISTANCE", "ORDER_BLOCK_BULL", "ORDER_BLOCK_BEAR"),
                description = "Zone category visible on the chart"
            ),
            "labelBn" to Schema.string(description = "Short Bengali label for the zone"),
            "labelEn" to Schema.string(description = "Short English label for the zone"),
            "yCenterPercent" to Schema.double(
                description = "Vertical position of zone center as fraction 0.08 (top) to 0.92 (bottom)"
            ),
            "heightPercent" to Schema.double(
                description = "Zone band height as fraction 0.04 to 0.14"
            ),
            "strengthPercent" to Schema.integer(description = "Zone strength score 55 to 95"),
            "explanationBn" to Schema.string(description = "Concise Bengali explanation"),
            "explanationEn" to Schema.string(description = "Concise English explanation")
        )
    )

    private val patternSchema = Schema.obj(
        properties = mapOf(
            "nameBn" to Schema.string(description = "Bengali candle pattern name"),
            "nameEn" to Schema.string(description = "English candle pattern name"),
            "signal" to Schema.enumeration(
                values = listOf("CALL", "PUT", "WAIT"),
                description = "Bias signaled by this candle pattern"
            ),
            "xPercent" to Schema.double(
                description = "Horizontal position of the candle pattern from 0.10 (left) to 0.90 (right)"
            ),
            "yPercent" to Schema.double(
                description = "Vertical position of the candle pattern from 0.10 (top) to 0.90 (bottom)"
            ),
            "confidence" to Schema.integer(description = "Pattern clarity confidence 50 to 95"),
            "noteBn" to Schema.string(description = "One-line Bengali note explaining this candle"),
            "noteEn" to Schema.string(description = "One-line English note explaining this candle")
        )
    )

    private val analysisSchema = Schema.obj(
        properties = mapOf(
            "direction" to Schema.enumeration(
                values = listOf("CALL", "PUT", "WAIT"),
                description = "Most probable next move direction"
            ),
            "probabilityPercent" to Schema.integer(
                description = "Estimated directional probability from 50 to 88 (never claim 100)"
            ),
            "trendLabelBn" to Schema.string(description = "Short Bengali market trend label"),
            "trendLabelEn" to Schema.string(description = "Short English market trend label"),
            "summaryBn" to Schema.string(description = "Clear 1-2 sentence Bengali summary"),
            "summaryEn" to Schema.string(description = "Clear 1-2 sentence English summary"),
            "reasonsBn" to Schema.array(
                items = Schema.string(),
                description = "3 to 4 concise Bengali reasons supporting the probability"
            ),
            "reasonsEn" to Schema.array(
                items = Schema.string(),
                description = "3 to 4 concise English reasons supporting the probability"
            ),
            "zones" to Schema.array(
                items = zoneSchema,
                description = "2 to 4 key Support, Resistance, or Order Block zones visible"
            ),
            "patterns" to Schema.array(
                items = patternSchema,
                description = "2 to 5 notable candlestick patterns marked by coordinates"
            ),
            "riskNoteBn" to Schema.string(description = "Short Bengali risk reminder"),
            "riskNoteEn" to Schema.string(description = "Short English risk reminder")
        )
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = analysisSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun analyzeScreenshot(
        context: Context,
        imageUri: Uri,
        assetLabel: String,
        timeframe: String
    ): ChartAnalysisResult {
        val bitmap = withContext(Dispatchers.IO) {
            decodeScaledBitmap(context, imageUri, maxDimension = 1280)
        } ?: throw IllegalArgumentException("Could not decode selected chart image.")
        return analyzeBitmap(bitmap, assetLabel, timeframe)
    }

    suspend fun analyzeBitmap(
        bitmap: Bitmap,
        assetLabel: String,
        timeframe: String
    ): ChartAnalysisResult {
        val scaled = withContext(Dispatchers.Default) {
            val maxSide = max(bitmap.width, bitmap.height)
            if (maxSide <= 1280) {
                bitmap
            } else {
                val scale = 1280f / maxSide.toFloat()
                Bitmap.createScaledBitmap(
                    bitmap,
                    (bitmap.width * scale).toInt().coerceAtLeast(1),
                    (bitmap.height * scale).toInt().coerceAtLeast(1),
                    true
                )
            }
        }

        val prompt = content {
            image(scaled)
            text(
                """
                Analyze this candlestick trading chart screenshot (e.g. from Quotex or any binary/forex/crypto chart app) for educational technical analysis.
                Asset hint: ${assetLabel.ifBlank { "Live Chart Screen" }}
                Timeframe hint: $timeframe

                Identify:
                1. Major Support, Resistance, Bullish Order Block, and Bearish Order Block zones with accurate normalized yCenterPercent (0.0 top to 1.0 bottom) and heightPercent.
                2. Notable candlestick patterns (Bullish/Bearish Engulfing, Hammer, Shooting Star, Doji, Marubozu, Pin Bar) with accurate normalized xPercent (0.0 left to 1.0 right) and yPercent (0.0 top to 1.0 bottom) so overlays align directly on the candles.
                3. Realistic directional bias (CALL, PUT, or WAIT) and estimated probabilityPercent strictly between 50 and 88 (never guarantee profit or claim 100%).
                4. Write natural, beginner-friendly Bengali explanations alongside English equivalents.
                If the image is NOT a trading chart, set direction to WAIT, probabilityPercent to 50, zones and patterns to empty arrays, and politely explain in Bengali that a clear candlestick chart screen is needed.
                """.trimIndent()
            )
        }

        val jsonString = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("AI returned an empty analysis response.")
        }

        return parseAnalysisJson(
            jsonString = jsonString,
            assetLabel = assetLabel.ifBlank { "Live Screen" },
            timeframe = timeframe
        )
    }

    private fun parseAnalysisJson(
        jsonString: String,
        assetLabel: String,
        timeframe: String
    ): ChartAnalysisResult {
        val json = JSONObject(jsonString)

        val direction = when (json.optString("direction", "WAIT").uppercase()) {
            "CALL" -> SignalDirection.CALL
            "PUT" -> SignalDirection.PUT
            else -> SignalDirection.WAIT
        }
        val probability = json.optInt("probabilityPercent", 50).coerceIn(50, 88)
        val trendBn = json.optString("trendLabelBn", "বিশ্লেষণ সম্পন্ন")
        val trendEn = json.optString("trendLabelEn", "Analysis Complete")
        val summaryBn = json.optString("summaryBn", "")
        val summaryEn = json.optString("summaryEn", "")
        val riskNoteBn = json.optString(
            "riskNoteBn",
            "এটি শিক্ষামূলক AI বিশ্লেষণ। ট্রেডে সর্বদা ঝুঁকি ব্যবস্থাপনা অনুসরণ করুন।"
        )
        val riskNoteEn = json.optString(
            "riskNoteEn",
            "Educational AI analysis only. Always manage risk carefully."
        )

        val reasonsBn = json.optJSONArray("reasonsBn").toStringList()
        val reasonsEn = json.optJSONArray("reasonsEn").toStringList()

        val zones = mutableListOf<DetectedZone>()
        val zonesArr = json.optJSONArray("zones") ?: JSONArray()
        for (i in 0 until zonesArr.length()) {
            val z = zonesArr.optJSONObject(i) ?: continue
            val zType = when (z.optString("type").uppercase()) {
                "SUPPORT" -> ZoneType.SUPPORT
                "RESISTANCE" -> ZoneType.RESISTANCE
                "ORDER_BLOCK_BULL" -> ZoneType.ORDER_BLOCK_BULL
                "ORDER_BLOCK_BEAR" -> ZoneType.ORDER_BLOCK_BEAR
                else -> ZoneType.SUPPORT
            }
            zones.add(
                DetectedZone(
                    id = "ai_z_$i",
                    type = zType,
                    labelBn = z.optString("labelBn", "জোন"),
                    labelEn = z.optString("labelEn", "Zone"),
                    yCenterPercent = z.optDouble("yCenterPercent", 0.5).toFloat().coerceIn(0.08f, 0.92f),
                    heightPercent = z.optDouble("heightPercent", 0.08).toFloat().coerceIn(0.04f, 0.16f),
                    strengthPercent = z.optInt("strengthPercent", 75).coerceIn(50, 96),
                    explanationBn = z.optString("explanationBn", ""),
                    explanationEn = z.optString("explanationEn", "")
                )
            )
        }

        val patterns = mutableListOf<DetectedPattern>()
        val patArr = json.optJSONArray("patterns") ?: JSONArray()
        for (i in 0 until patArr.length()) {
            val p = patArr.optJSONObject(i) ?: continue
            val sig = when (p.optString("signal").uppercase()) {
                "CALL" -> SignalDirection.CALL
                "PUT" -> SignalDirection.PUT
                else -> SignalDirection.WAIT
            }
            val pNameEn = p.optString("nameEn", "Pattern")
            patterns.add(
                DetectedPattern(
                    id = "ai_p_$i",
                    type = guessPatternType(pNameEn),
                    candleIndex = i,
                    nameBn = p.optString("nameBn", pNameEn),
                    nameEn = pNameEn,
                    signal = sig,
                    xPercent = p.optDouble("xPercent", 0.5).toFloat().coerceIn(0.08f, 0.92f),
                    yPercent = p.optDouble("yPercent", 0.5).toFloat().coerceIn(0.10f, 0.90f),
                    confidence = p.optInt("confidence", 70).coerceIn(50, 96),
                    noteBn = p.optString("noteBn", ""),
                    noteEn = p.optString("noteEn", "")
                )
            )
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
            patterns = patterns,
            riskNoteBn = riskNoteBn,
            riskNoteEn = riskNoteEn,
            isAiGenerated = true
        )
    }

    private fun guessPatternType(name: String): PatternType? {
        val lower = name.lowercase()
        return when {
            "bullish engulf" in lower -> PatternType.BULLISH_ENGULFING
            "bearish engulf" in lower -> PatternType.BEARISH_ENGULFING
            "hammer" in lower -> PatternType.HAMMER
            "shooting" in lower -> PatternType.SHOOTING_STAR
            "doji" in lower -> PatternType.DOJI
            "morning" in lower -> PatternType.MORNING_STAR
            "evening" in lower -> PatternType.EVENING_STAR
            "pin bar" in lower && "bear" in lower -> PatternType.PIN_BAR_BEAR
            "pin bar" in lower -> PatternType.PIN_BAR_BULL
            "marubozu" in lower && "bear" in lower -> PatternType.BEARISH_MARUBOZU
            "marubozu" in lower -> PatternType.BULLISH_MARUBOZU
            else -> null
        }
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return (0 until length()).mapNotNull { idx ->
            optString(idx).takeIf { it.isNotBlank() }
        }
    }

    private fun decodeScaledBitmap(context: Context, uri: Uri, maxDimension: Int): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        val origW = boundsOpts.outWidth
        val origH = boundsOpts.outHeight
        if (origW <= 0 || origH <= 0) return null

        var sampleSize = 1
        while (max(origW / sampleSize, origH / sampleSize) > maxDimension) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return null

        val maxSide = max(decoded.width, decoded.height)
        if (maxSide <= maxDimension) return decoded
        val scale = maxDimension.toFloat() / maxSide.toFloat()
        val targetW = (decoded.width * scale).toInt().coerceAtLeast(1)
        val targetH = (decoded.height * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(decoded, targetW, targetH, true)
    }
}
