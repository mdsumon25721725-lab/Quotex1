package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CandlestickChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppLanguage
import com.example.model.ChartAnalysisResult
import com.example.model.SignalDirection
import com.example.model.ZoneType
import com.example.ui.localization.AppStrings
import com.example.ui.theme.BearCrimson
import com.example.ui.theme.BullEmerald
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DeepNavySurface
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.OrderViolet
import com.example.ui.theme.SignalAmber

@Composable
fun AnalysisSummaryCard(
    analysis: ChartAnalysisResult,
    language: AppLanguage,
    modifier: Modifier = Modifier
) {
    val dirColor = when (analysis.direction) {
        SignalDirection.CALL -> BullEmerald
        SignalDirection.PUT -> BearCrimson
        SignalDirection.WAIT -> SignalAmber
    }
    val dirIcon = when (analysis.direction) {
        SignalDirection.CALL -> Icons.Filled.ArrowUpward
        SignalDirection.PUT -> Icons.Filled.ArrowDownward
        SignalDirection.WAIT -> Icons.Filled.HourglassEmpty
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(DeepNavySurface)
            .border(0.85.dp, dirColor.copy(alpha = 0.42f), RoundedCornerShape(14.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ProbabilityGauge(
                probabilityPercent = analysis.probabilityPercent,
                direction = analysis.direction,
                language = language,
                size = 108.dp
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = dirColor.copy(alpha = 0.16f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = dirIcon,
                                contentDescription = AppStrings.directionShort(language, analysis.direction),
                                tint = dirColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = AppStrings.directionBadge(language, analysis.direction),
                                style = MaterialTheme.typography.labelLarge,
                                color = dirColor,
                                fontSize = 11.5.sp
                            )
                        }
                    }
                    if (analysis.isAiGenerated) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = "AI analyzed",
                            tint = CyberCyan,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Text(
                    text = AppStrings.t(language, analysis.trendLabelBn, analysis.trendLabelEn),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = AppStrings.t(language, analysis.summaryBn, analysis.summaryEn),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (!analysis.isAiGenerated) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetricPill(
                            text = "RSI ${analysis.rsiValue.toInt()}",
                            color = CyberCyan
                        )
                        MetricPill(
                            text = AppStrings.t(language, analysis.emaBiasBn, analysis.emaBiasEn),
                            color = SignalAmber
                        )
                    }
                }
            }
        }

        // Reasons bullets
        val reasons = if (language == AppLanguage.BN) analysis.reasonsBn else analysis.reasonsEn
        if (reasons.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ElevatedSlate)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = AppStrings.t(
                        language,
                        "কেন এই সম্ভাবনা (${analysis.probabilityPercent}%) দেখানো হচ্ছে:",
                        "Why this ${analysis.probabilityPercent}% probability:"
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = CyberCyan
                )
                reasons.forEach { reason ->
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = dirColor,
                            modifier = Modifier
                                .padding(top = 3.dp)
                                .size(14.dp)
                        )
                        Text(
                            text = reason,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Risk note
        val risk = AppStrings.t(language, analysis.riskNoteBn, analysis.riskNoteEn)
        if (risk.isNotBlank()) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Info,
                    contentDescription = null,
                    tint = SignalAmber,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(14.dp)
                )
                Text(
                    text = risk,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 15.sp
                )
            }
        }
    }
}

@Composable
fun DetectedZonesListCard(
    analysis: ChartAnalysisResult,
    language: AppLanguage,
    modifier: Modifier = Modifier
) {
    if (analysis.zones.isEmpty()) return

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(DeepNavySurface)
            .border(1.dp, HairlineBorder, RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Layers,
                contentDescription = null,
                tint = CyberCyan,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = AppStrings.t(
                    language,
                    "শনাক্তকৃত জোনসমূহ (${analysis.zones.size})",
                    "Detected Zones (${analysis.zones.size})"
                ),
                style = MaterialTheme.typography.titleMedium
            )
        }

        analysis.zones.forEach { z ->
            val zColor = when (z.type) {
                ZoneType.SUPPORT -> BullEmerald
                ZoneType.RESISTANCE -> BearCrimson
                ZoneType.ORDER_BLOCK_BULL -> CyberCyan
                ZoneType.ORDER_BLOCK_BEAR -> OrderViolet
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ElevatedSlate)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(zColor)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = AppStrings.t(language, z.labelBn, z.labelEn),
                        style = MaterialTheme.typography.labelLarge,
                        color = zColor
                    )
                    val exp = AppStrings.t(language, z.explanationBn, z.explanationEn)
                    if (exp.isNotBlank()) {
                        Text(
                            text = exp,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                MetricPill(text = "${z.strengthPercent}%", color = zColor)
            }
        }
    }
}

@Composable
fun DetectedPatternsListCard(
    analysis: ChartAnalysisResult,
    language: AppLanguage,
    modifier: Modifier = Modifier
) {
    if (analysis.patterns.isEmpty()) return

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(DeepNavySurface)
            .border(1.dp, HairlineBorder, RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.CandlestickChart,
                contentDescription = null,
                tint = SignalAmber,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = AppStrings.t(
                    language,
                    "মার্ক করা ক্যান্ডেল প্যাটার্ন (${analysis.patterns.size})",
                    "Marked Candle Patterns (${analysis.patterns.size})"
                ),
                style = MaterialTheme.typography.titleMedium
            )
        }

        analysis.patterns.forEach { p ->
            val pColor = when (p.signal) {
                SignalDirection.CALL -> BullEmerald
                SignalDirection.PUT -> BearCrimson
                SignalDirection.WAIT -> SignalAmber
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ElevatedSlate)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = AppStrings.t(language, p.nameBn, p.nameEn),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        MetricPill(
                            text = AppStrings.directionShort(language, p.signal),
                            color = pColor
                        )
                    }
                    val note = AppStrings.t(language, p.noteBn, p.noteEn)
                    if (note.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = note,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = "${p.confidence}%",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = pColor
                )
            }
        }
    }
}

@Composable
fun MetricPill(
    text: String,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = color.copy(alpha = 0.14f),
        modifier = modifier
    ) {
        Text(
            text = text,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 10.sp,
            color = color,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}
