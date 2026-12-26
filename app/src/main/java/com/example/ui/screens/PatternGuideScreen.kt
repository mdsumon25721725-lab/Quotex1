package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.example.model.SignalDirection
import com.example.model.ZoneType
import com.example.ui.components.MetricPill
import com.example.ui.components.PatternDiagramCanvas
import com.example.ui.localization.AppStrings
import com.example.ui.theme.BearCrimson
import com.example.ui.theme.BullEmerald
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DeepNavySurface
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.OrderViolet
import com.example.ui.theme.SignalAmber

@Composable
fun PatternGuideScreen(
    language: AppLanguage,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 760.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = AppStrings.t(
                        language,
                        "ক্যান্ডেলস্টিক ও জোন শেখার গাইড",
                        "Candlestick & Zone Guide"
                    ),
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = AppStrings.t(
                        language,
                        "সহজ বাংলায় কোন ক্যান্ডেল ও জোন কী নির্দেশ করে তা শিখুন।",
                        "Quickly understand what every marked candle and zone means."
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Zones section
        item {
            Text(
                text = AppStrings.t(language, "গুরুত্বপূর্ণ জোনসমূহ", "Key Market Zones"),
                style = MaterialTheme.typography.titleMedium,
                color = CyberCyan
            )
        }

        items(AppStrings.zoneGuides, key = { it.id }) { zone ->
            val color = when (zone.zoneType) {
                ZoneType.SUPPORT -> BullEmerald
                ZoneType.RESISTANCE -> BearCrimson
                ZoneType.ORDER_BLOCK_BULL -> CyberCyan
                ZoneType.ORDER_BLOCK_BEAR -> OrderViolet
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(DeepNavySurface)
                    .border(1.dp, HairlineBorder, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 5.dp)
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(color)
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = AppStrings.t(language, zone.nameBn, zone.nameEn),
                        style = MaterialTheme.typography.titleMedium,
                        color = color
                    )
                    Text(
                        text = AppStrings.t(language, zone.roleBn, zone.roleEn),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Candlestick patterns section
        item {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = AppStrings.t(language, "ক্যান্ডেল প্যাটার্ন ডিকশনারি", "Candlestick Patterns"),
                style = MaterialTheme.typography.titleMedium,
                color = SignalAmber
            )
        }

        items(AppStrings.candleGuides, key = { it.id }) { item ->
            val pColor = when (item.signal) {
                SignalDirection.CALL -> BullEmerald
                SignalDirection.PUT -> BearCrimson
                SignalDirection.WAIT -> SignalAmber
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(DeepNavySurface)
                    .border(1.dp, HairlineBorder, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                PatternDiagramCanvas(patternType = item.patternType)

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = AppStrings.t(language, item.nameBn, item.nameEn),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MetricPill(
                            text = AppStrings.directionShort(language, item.signal),
                            color = pColor
                        )
                        MetricPill(
                            text = AppStrings.t(
                                language,
                                "শক্তি ${item.winStrengthPercent}%",
                                "Strength ${item.winStrengthPercent}%"
                            ),
                            color = CyberCyan
                        )
                    }
                    Text(
                        text = AppStrings.t(language, item.shortDescBn, item.shortDescEn),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = AppStrings.t(language, item.howToReadBn, item.howToReadEn),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(ElevatedSlate)
                            .padding(8.dp)
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}
