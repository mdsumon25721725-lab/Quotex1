package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.local.ScanHistoryEntity
import com.example.model.AppLanguage
import com.example.model.ChartAnalysisResult
import com.example.model.SignalDirection
import com.example.ui.components.AnalysisSummaryCard
import com.example.ui.components.DetectedPatternsListCard
import com.example.ui.components.DetectedZonesListCard
import com.example.ui.components.MetricPill
import com.example.ui.localization.AppStrings
import com.example.ui.theme.BearCrimson
import com.example.ui.theme.BullEmerald
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DeepNavySurface
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SignalAmber
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
    items: List<ScanHistoryEntity>,
    selectedDetail: ChartAnalysisResult?,
    language: AppLanguage,
    onOpenDetail: (ScanHistoryEntity) -> Unit,
    onDismissDetail: () -> Unit,
    onDeleteItem: (Long) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val dateFormatter = remember {
        SimpleDateFormat("dd MMM • HH:mm", Locale.getDefault())
    }

    if (items.isEmpty()) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Filled.History,
                contentDescription = null,
                tint = CyberCyan.copy(alpha = 0.7f),
                modifier = Modifier.size(56.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = AppStrings.t(language, "কোনো স্ক্যান ইতিহাস নেই", "No saved AI scans yet"),
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = AppStrings.t(
                    language,
                    "AI স্ক্যানার ট্যাবে গিয়ে চার্ট স্ক্রিনশট বিশ্লেষণ করলে সেগুলো এখানে সংরক্ষিত থাকবে।",
                    "Charts analyzed in the AI Scanner tab are saved here automatically on your device."
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text(
                    text = AppStrings.t(
                        language,
                        "সংরক্ষিত AI বিশ্লেষণ (${items.size})",
                        "Saved AI Analyses (${items.size})"
                    ),
                    style = MaterialTheme.typography.headlineSmall
                )
            }

            items(items, key = { it.id }) { entity ->
                val dir = runCatching { SignalDirection.valueOf(entity.direction) }.getOrDefault(SignalDirection.WAIT)
                val color = when (dir) {
                    SignalDirection.CALL -> BullEmerald
                    SignalDirection.PUT -> BearCrimson
                    SignalDirection.WAIT -> SignalAmber
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(DeepNavySurface)
                        .border(1.dp, HairlineBorder, RoundedCornerShape(16.dp))
                        .clickable { onOpenDetail(entity) }
                        .padding(14.dp)
                        .testTag("history_item_${entity.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(color.copy(alpha = 0.14f))
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "${entity.probabilityPercent}%",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = color
                        )
                        Text(
                            text = dir.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = color
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "${entity.assetLabel} • ${entity.timeframe}",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = AppStrings.t(language, entity.summaryBn, entity.summaryEn),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            MetricPill(
                                text = AppStrings.t(language, "${entity.zonesCount} জোন", "${entity.zonesCount} zones"),
                                color = CyberCyan
                            )
                            MetricPill(
                                text = AppStrings.t(language, "${entity.patternsCount} প্যাটার্ন", "${entity.patternsCount} patterns"),
                                color = SignalAmber
                            )
                            Text(
                                text = dateFormatter.format(Date(entity.timestampMillis)),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.align(Alignment.CenterVertically)
                            )
                        }
                    }

                    IconButton(
                        onClick = { onDeleteItem(entity.id) },
                        modifier = Modifier.testTag("delete_history_${entity.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = stringResource(R.string.cd_delete_history),
                            tint = BearCrimson,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }

    if (selectedDetail != null) {
        Dialog(
            onDismissRequest = onDismissDetail,
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = ObsidianBg,
                modifier = Modifier
                    .fillMaxWidth(0.94f)
                    .widthIn(max = 640.dp)
                    .border(1.dp, HairlineBorder, RoundedCornerShape(24.dp))
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${selectedDetail.assetLabel} • ${selectedDetail.timeframe}",
                            style = MaterialTheme.typography.titleLarge
                        )
                        IconButton(onClick = onDismissDetail) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = stringResource(R.string.cd_close_dialog),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    AnalysisSummaryCard(analysis = selectedDetail, language = language)
                    DetectedZonesListCard(analysis = selectedDetail, language = language)
                    DetectedPatternsListCard(analysis = selectedDetail, language = language)
                }
            }
        }
    }
}
