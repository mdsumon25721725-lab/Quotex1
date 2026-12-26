package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppLanguage
import com.example.model.ChartOverlaySettings
import com.example.model.MarketScenario
import com.example.ui.components.AnalysisSummaryCard
import com.example.ui.components.AnimatedCandlestickChart
import com.example.ui.components.DetectedPatternsListCard
import com.example.ui.components.DetectedZonesListCard
import com.example.ui.components.FloatingOverlayLauncherCard
import com.example.ui.components.StealthFloatingHud
import com.example.ui.localization.AppStrings
import com.example.ui.theme.BearCrimson
import com.example.ui.theme.BullEmerald
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DeepNavySurface
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SignalAmber
import com.example.ui.viewmodel.LiveChartState

private val TIMEFRAMES = listOf("15s", "30s", "1m", "5m")

@Composable
fun LiveAnalyzerScreen(
    state: LiveChartState,
    overlaySettings: ChartOverlaySettings,
    language: AppLanguage,
    onSelectScenario: (MarketScenario) -> Unit,
    onSelectTimeframe: (String) -> Unit,
    onToggleRun: () -> Unit,
    onTriggerScan: () -> Unit,
    onToggleStealthHud: () -> Unit,
    onUpdateOverlaySettings: ((ChartOverlaySettings) -> ChartOverlaySettings) -> Unit,
    onGoToAiScanner: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Allow Back button to exit Stealth HUD mode cleanly
    if (overlaySettings.stealthHudEnabled) {
        BackHandler { onToggleStealthHud() }

        Box(
            modifier = modifier
                .fillMaxSize()
                .background(ObsidianBg)
                .padding(8.dp)
        ) {
            AnimatedCandlestickChart(
                candles = state.candles,
                analysis = state.analysis,
                scenario = state.scenario,
                overlaySettings = overlaySettings,
                language = language,
                scanProgress = state.scanProgress,
                revealStage = state.revealStage,
                modifier = Modifier.fillMaxSize()
            )

            StealthFloatingHud(
                analysis = state.analysis,
                isRunning = state.isRunning,
                settings = overlaySettings,
                language = language,
                onToggleRun = onToggleRun,
                onRescan = onTriggerScan,
                onUpdateSettings = onUpdateOverlaySettings,
                onExitStealth = onToggleStealthHud,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
            )
        }
        return
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 760.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Real floating overlay launcher for Quotex & other trading apps
        item {
            FloatingOverlayLauncherCard(language = language)
        }

        // Simulation label + AI scanner quick jump
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(DeepNavySurface)
                    .border(1.dp, HairlineBorder, RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = AppStrings.t(
                            language,
                            "প্র্যাকটিস / সিমুলেশন লাইভ চার্ট",
                            "Practice / Simulation Live Chart"
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = CyberCyan
                    )
                    Text(
                        text = AppStrings.t(
                            language,
                            "আসল Quotex স্ক্রিনশট বিশ্লেষণ করতে AI স্ক্যানার খুলুন",
                            "Open AI Scanner to analyze real Quotex screenshots"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    onClick = onGoToAiScanner,
                    shape = RoundedCornerShape(10.dp),
                    color = CyberCyan.copy(alpha = 0.16f),
                    modifier = Modifier.testTag("quick_ai_scanner_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = "Open AI Scanner",
                            tint = CyberCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = AppStrings.t(language, "AI স্ক্যান", "AI Scan"),
                            style = MaterialTheme.typography.labelLarge,
                            color = CyberCyan,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        // Market pair & Timeframe chips
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(MarketScenario.entries) { scenario ->
                        val selected = scenario == state.scenario
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectScenario(scenario) },
                            label = {
                                Text(
                                    text = scenario.pairName,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BullEmerald.copy(alpha = 0.18f),
                                selectedLabelColor = BullEmerald,
                                containerColor = DeepNavySurface,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.testTag("scenario_${scenario.id}")
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TIMEFRAMES.forEach { tf ->
                        val selected = tf == state.timeframe
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectTimeframe(tf) },
                            label = { Text(tf, style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyberCyan.copy(alpha = 0.2f),
                                selectedLabelColor = CyberCyan,
                                containerColor = DeepNavySurface,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.testTag("tf_$tf")
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    // Stealth / Hidden HUD Mode Toggle
                    Surface(
                        onClick = onToggleStealthHud,
                        shape = RoundedCornerShape(10.dp),
                        color = ElevatedSlate,
                        modifier = Modifier
                            .border(1.dp, HairlineBorder, RoundedCornerShape(10.dp))
                            .testTag("enter_stealth_hud_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.VisibilityOff,
                                contentDescription = AppStrings.t(language, "হাইডেন মোড", "Stealth HUD"),
                                tint = SignalAmber,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = AppStrings.t(language, "হাইডেন HUD", "Stealth"),
                                style = MaterialTheme.typography.labelLarge,
                                color = SignalAmber,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        }

        // Main Animated Candlestick Chart Canvas
        item {
            AnimatedCandlestickChart(
                candles = state.candles,
                analysis = state.analysis,
                scenario = state.scenario,
                overlaySettings = overlaySettings,
                language = language,
                scanProgress = state.scanProgress,
                revealStage = state.revealStage,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
            )
        }

        // Primary Start / Scan Animation Controls
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onToggleRun,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (state.isRunning) BearCrimson else BullEmerald,
                        contentColor = ObsidianBg
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.3f)
                        .height(52.dp)
                        .testTag("start_live_analysis_button")
                ) {
                    Icon(
                        imageVector = if (state.isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = if (state.isRunning) {
                            AppStrings.t(language, "বিশ্লেষণ থামান", "Stop Live")
                        } else {
                            AppStrings.t(language, "শুরু করুন (লাইভ এনিমেশন)", "START ANIMATION")
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onTriggerScan,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(0.7f)
                        .height(52.dp)
                        .testTag("rescan_live_chart_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Radar,
                        contentDescription = null,
                        tint = CyberCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(4.dp))
                    Text(
                        text = AppStrings.t(language, "স্ক্যান", "Scan"),
                        style = MaterialTheme.typography.labelLarge,
                        color = CyberCyan
                    )
                }
            }
        }

        // Overlay Layer Toggles
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    OverlayToggleChip(
                        active = overlaySettings.showZones,
                        label = AppStrings.t(language, "জোন", "Zones"),
                        icon = Icons.Filled.Layers,
                        activeColor = CyberCyan,
                        onClick = { onUpdateOverlaySettings { it.copy(showZones = !it.showZones) } },
                        tag = "toggle_zones_chip"
                    )
                }
                item {
                    OverlayToggleChip(
                        active = overlaySettings.showPatterns,
                        label = AppStrings.t(language, "ক্যান্ডেল মার্ক", "Candles"),
                        icon = Icons.Filled.ShowChart,
                        activeColor = SignalAmber,
                        onClick = { onUpdateOverlaySettings { it.copy(showPatterns = !it.showPatterns) } },
                        tag = "toggle_patterns_chip"
                    )
                }
                item {
                    OverlayToggleChip(
                        active = overlaySettings.showPrediction,
                        label = AppStrings.t(language, "সম্ভাবনা তীর", "Forecast"),
                        icon = Icons.Filled.TrendingUp,
                        activeColor = BullEmerald,
                        onClick = { onUpdateOverlaySettings { it.copy(showPrediction = !it.showPrediction) } },
                        tag = "toggle_prediction_chip"
                    )
                }
                item {
                    OverlayToggleChip(
                        active = overlaySettings.showEma,
                        label = "EMA 9/21",
                        icon = Icons.Filled.ShowChart,
                        activeColor = CyberCyan,
                        onClick = { onUpdateOverlaySettings { it.copy(showEma = !it.showEma) } },
                        tag = "toggle_ema_chip"
                    )
                }
            }
        }

        // Analysis Status Pill while scanning
        item {
            AnimatedVisibility(visible = state.scanProgress > 0.01f) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CyberCyan.copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = when (state.revealStage) {
                            1 -> AppStrings.t(language, "ধাপ ১/৩: সাপোর্ট ও রেজিস্ট্যান্স জোন শনাক্ত হচ্ছে...", "Step 1/3: Detecting Support & Resistance zones...")
                            2 -> AppStrings.t(language, "ধাপ ২/৩: ক্যান্ডেল প্যাটার্ন মার্ক করা হচ্ছে...", "Step 2/3: Marking candlestick patterns...")
                            else -> AppStrings.t(language, "ধাপ ৩/৩: পরবর্তী মুভ ও সম্ভাবনা (%) হিসাব হচ্ছে...", "Step 3/3: Calculating probability forecast...")
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = CyberCyan,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
        }

        // Probability Summary Card
        item {
            AnalysisSummaryCard(analysis = state.analysis, language = language)
        }

        // Detected Zones Card
        item {
            DetectedZonesListCard(analysis = state.analysis, language = language)
        }

        // Marked Candle Patterns Card
        item {
            DetectedPatternsListCard(analysis = state.analysis, language = language)
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun OverlayToggleChip(
    active: Boolean,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    activeColor: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    tag: String
) {
    FilterChip(
        selected = active,
        onClick = onClick,
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
        },
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontSize = 11.5.sp
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = activeColor.copy(alpha = 0.16f),
            selectedLabelColor = activeColor,
            containerColor = DeepNavySurface,
            labelColor = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        modifier = Modifier.testTag(tag)
    )
}
