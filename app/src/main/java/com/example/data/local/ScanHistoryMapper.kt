package com.example.data.local

import com.example.model.ChartAnalysisResult
import com.example.model.DetectedPattern
import com.example.model.DetectedZone
import com.example.model.SignalDirection
import com.example.model.ZoneType
import org.json.JSONArray
import org.json.JSONObject

object ScanHistoryMapper {
    private const val REASON_SEP = "|||"

    fun toEntity(result: ChartAnalysisResult): ScanHistoryEntity {
        val zonesArr = JSONArray()
        result.zones.forEach { z ->
            zonesArr.put(
                JSONObject().apply {
                    put("id", z.id)
                    put("type", z.type.name)
                    put("labelBn", z.labelBn)
                    put("labelEn", z.labelEn)
                    put("yCenterPercent", z.yCenterPercent.toDouble())
                    put("heightPercent", z.heightPercent.toDouble())
                    put("strengthPercent", z.strengthPercent)
                    put("explanationBn", z.explanationBn)
                    put("explanationEn", z.explanationEn)
                }
            )
        }

        val patArr = JSONArray()
        result.patterns.forEach { p ->
            patArr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("nameBn", p.nameBn)
                    put("nameEn", p.nameEn)
                    put("signal", p.signal.name)
                    put("xPercent", p.xPercent.toDouble())
                    put("yPercent", p.yPercent.toDouble())
                    put("confidence", p.confidence)
                    put("noteBn", p.noteBn)
                    put("noteEn", p.noteEn)
                }
            )
        }

        return ScanHistoryEntity(
            assetLabel = result.assetLabel,
            timeframe = result.timeframe,
            direction = result.direction.name,
            probabilityPercent = result.probabilityPercent,
            trendLabelBn = result.trendLabelBn,
            trendLabelEn = result.trendLabelEn,
            summaryBn = result.summaryBn,
            summaryEn = result.summaryEn,
            reasonsJoinedBn = result.reasonsBn.joinToString(REASON_SEP),
            reasonsJoinedEn = result.reasonsEn.joinToString(REASON_SEP),
            zonesCount = result.zones.size,
            patternsCount = result.patterns.size,
            zonesJson = zonesArr.toString(),
            patternsJson = patArr.toString(),
            timestampMillis = result.timestampMillis
        )
    }

    fun toDomain(entity: ScanHistoryEntity): ChartAnalysisResult {
        val zones = mutableListOf<DetectedZone>()
        val zArr = runCatching { JSONArray(entity.zonesJson) }.getOrNull() ?: JSONArray()
        for (i in 0 until zArr.length()) {
            val o = zArr.optJSONObject(i) ?: continue
            zones.add(
                DetectedZone(
                    id = o.optString("id", "h_z_$i"),
                    type = runCatching { ZoneType.valueOf(o.optString("type")) }.getOrDefault(ZoneType.SUPPORT),
                    labelBn = o.optString("labelBn"),
                    labelEn = o.optString("labelEn"),
                    yCenterPercent = o.optDouble("yCenterPercent", 0.5).toFloat(),
                    heightPercent = o.optDouble("heightPercent", 0.08).toFloat(),
                    strengthPercent = o.optInt("strengthPercent", 75),
                    explanationBn = o.optString("explanationBn"),
                    explanationEn = o.optString("explanationEn")
                )
            )
        }

        val patterns = mutableListOf<DetectedPattern>()
        val pArr = runCatching { JSONArray(entity.patternsJson) }.getOrNull() ?: JSONArray()
        for (i in 0 until pArr.length()) {
            val o = pArr.optJSONObject(i) ?: continue
            patterns.add(
                DetectedPattern(
                    id = o.optString("id", "h_p_$i"),
                    type = null,
                    candleIndex = i,
                    nameBn = o.optString("nameBn"),
                    nameEn = o.optString("nameEn"),
                    signal = runCatching { SignalDirection.valueOf(o.optString("signal")) }.getOrDefault(SignalDirection.WAIT),
                    xPercent = o.optDouble("xPercent", 0.5).toFloat(),
                    yPercent = o.optDouble("yPercent", 0.5).toFloat(),
                    confidence = o.optInt("confidence", 70),
                    noteBn = o.optString("noteBn"),
                    noteEn = o.optString("noteEn")
                )
            )
        }

        return ChartAnalysisResult(
            id = entity.id.toString(),
            assetLabel = entity.assetLabel,
            timeframe = entity.timeframe,
            direction = runCatching { SignalDirection.valueOf(entity.direction) }.getOrDefault(SignalDirection.WAIT),
            probabilityPercent = entity.probabilityPercent,
            trendLabelBn = entity.trendLabelBn,
            trendLabelEn = entity.trendLabelEn,
            summaryBn = entity.summaryBn,
            summaryEn = entity.summaryEn,
            reasonsBn = entity.reasonsJoinedBn.split(REASON_SEP).filter { it.isNotBlank() },
            reasonsEn = entity.reasonsJoinedEn.split(REASON_SEP).filter { it.isNotBlank() },
            zones = zones,
            patterns = patterns,
            isAiGenerated = true,
            timestampMillis = entity.timestampMillis
        )
    }
}
