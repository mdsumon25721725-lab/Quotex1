package com.example.ui

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CandlestickChart
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CandlestickChart
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.AppLanguage
import com.example.model.AppTab
import com.example.ui.localization.AppStrings
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.LiveAnalyzerScreen
import com.example.ui.screens.PatternGuideScreen
import com.example.ui.screens.ScreenshotScannerScreen
import com.example.ui.theme.BullEmerald
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DeepNavySurface
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.viewmodel.MainViewModel

private data class NavItem(
    val tab: AppTab,
    val labelBn: String,
    val labelEn: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val NAV_ITEMS = listOf(
    NavItem(
        tab = AppTab.LIVE,
        labelBn = "লাইভ চার্ট",
        labelEn = "Live Chart",
        selectedIcon = Icons.Filled.CandlestickChart,
        unselectedIcon = Icons.Outlined.CandlestickChart
    ),
    NavItem(
        tab = AppTab.SCANNER,
        labelBn = "AI স্ক্যানার",
        labelEn = "AI Scanner",
        selectedIcon = Icons.Filled.AutoAwesome,
        unselectedIcon = Icons.Outlined.AutoAwesome
    ),
    NavItem(
        tab = AppTab.GUIDE,
        labelBn = "গাইড",
        labelEn = "Guide",
        selectedIcon = Icons.Filled.MenuBook,
        unselectedIcon = Icons.Outlined.MenuBook
    ),
    NavItem(
        tab = AppTab.HISTORY,
        labelBn = "ইতিহাস",
        labelEn = "History",
        selectedIcon = Icons.Filled.History,
        unselectedIcon = Icons.Outlined.History
    )
)

@Composable
fun ChartPulseApp(
    viewModel: MainViewModel = viewModel()
) {
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val language by viewModel.language.collectAsStateWithLifecycle()
    val overlaySettings by viewModel.overlaySettings.collectAsStateWithLifecycle()
    val liveState by viewModel.liveState.collectAsStateWithLifecycle()
    val selectedImageUri by viewModel.selectedImageUri.collectAsStateWithLifecycle()
    val aiScanState by viewModel.aiScanState.collectAsStateWithLifecycle()
    val aiAssetInput by viewModel.aiAssetInput.collectAsStateWithLifecycle()
    val aiTimeframe by viewModel.aiTimeframe.collectAsStateWithLifecycle()
    val historyItems by viewModel.historyItems.collectAsStateWithLifecycle()
    val selectedHistoryDetail by viewModel.selectedHistoryDetail.collectAsStateWithLifecycle()

    val isFullScreenStealth = selectedTab == AppTab.LIVE && overlaySettings.stealthHudEnabled

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(DeepNavySurface, ObsidianBg)
                )
            )
    ) {
        val useRail = maxWidth >= 680.dp && !isFullScreenStealth

        Scaffold(
            containerColor = ObsidianBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                if (!isFullScreenStealth) {
                    ChartPulseTopBar(
                        language = language,
                        isLiveRunning = liveState.isRunning,
                        onToggleLanguage = viewModel::toggleLanguage
                    )
                }
            },
            bottomBar = {
                if (!useRail && !isFullScreenStealth) {
                    NavigationBar(
                        containerColor = DeepNavySurface,
                        tonalElevation = 0.dp
                    ) {
                        NAV_ITEMS.forEach { item ->
                            val selected = selectedTab == item.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = AppStrings.t(language, item.labelBn, item.labelEn)
                                    )
                                },
                                label = {
                                    Text(
                                        text = AppStrings.t(language, item.labelBn, item.labelEn),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = BullEmerald,
                                    selectedTextColor = BullEmerald,
                                    indicatorColor = BullEmerald.copy(alpha = 0.16f),
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag("nav_${item.tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = DeepNavySurface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets(0.dp))
                    ) {
                        NAV_ITEMS.forEach { item ->
                            val selected = selectedTab == item.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = AppStrings.t(language, item.labelBn, item.labelEn)
                                    )
                                },
                                label = {
                                    Text(
                                        text = AppStrings.t(language, item.labelBn, item.labelEn),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = BullEmerald,
                                    selectedTextColor = BullEmerald,
                                    indicatorColor = BullEmerald.copy(alpha = 0.16f),
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag("rail_${item.tab.route}")
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Crossfade(
                        targetState = selectedTab,
                        label = "tab_crossfade"
                    ) { tab ->
                        when (tab) {
                            AppTab.LIVE -> LiveAnalyzerScreen(
                                state = liveState,
                                overlaySettings = overlaySettings,
                                language = language,
                                onSelectScenario = viewModel::selectScenario,
                                onSelectTimeframe = viewModel::selectTimeframe,
                                onToggleRun = viewModel::toggleLiveEngine,
                                onTriggerScan = viewModel::triggerScanAnimation,
                                onToggleStealthHud = viewModel::toggleStealthHud,
                                onUpdateOverlaySettings = viewModel::updateOverlaySettings,
                                onGoToAiScanner = { viewModel.selectTab(AppTab.SCANNER) }
                            )
                            AppTab.SCANNER -> ScreenshotScannerScreen(
                                selectedImageUri = selectedImageUri,
                                assetInput = aiAssetInput,
                                timeframe = aiTimeframe,
                                scanState = aiScanState,
                                overlaySettings = overlaySettings,
                                language = language,
                                onImagePicked = viewModel::onImagePicked,
                                onClearImage = viewModel::clearPickedImage,
                                onAssetChange = viewModel::setAiAssetInput,
                                onTimeframeChange = viewModel::setAiTimeframe,
                                onStartAiScan = viewModel::analyzeSelectedScreenshot,
                                onUpdateOverlaySettings = viewModel::updateOverlaySettings,
                                onBack = { viewModel.selectTab(AppTab.LIVE) }
                            )
                            AppTab.GUIDE -> PatternGuideScreen(
                                language = language,
                                onBack = { viewModel.selectTab(AppTab.LIVE) }
                            )
                            AppTab.HISTORY -> HistoryScreen(
                                items = historyItems,
                                selectedDetail = selectedHistoryDetail,
                                language = language,
                                onOpenDetail = viewModel::openHistoryDetail,
                                onDismissDetail = viewModel::dismissHistoryDetail,
                                onDeleteItem = viewModel::deleteHistoryItem,
                                onBack = { viewModel.selectTab(AppTab.LIVE) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChartPulseTopBar(
    language: AppLanguage,
    isLiveRunning: Boolean,
    onToggleLanguage: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(DeepNavySurface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(BullEmerald.copy(alpha = 0.25f), CyberCyan.copy(alpha = 0.22f))
                            )
                        )
                        .border(1.dp, BullEmerald.copy(alpha = 0.6f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.CandlestickChart,
                        contentDescription = null,
                        tint = BullEmerald,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "ChartPulse",
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (isLiveRunning) BullEmerald else CyberCyan)
                        )
                    }
                    Text(
                        text = AppStrings.t(
                            language,
                            "শিক্ষামূলক চার্ট অ্যানালাইজার • লাভের নিশ্চয়তা নয়",
                            "Educational chart analyzer • Not financial advice"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 9.5.sp
                    )
                }
            }

            Surface(
                onClick = onToggleLanguage,
                shape = RoundedCornerShape(10.dp),
                color = ElevatedSlate,
                modifier = Modifier
                    .border(1.dp, HairlineBorder, RoundedCornerShape(10.dp))
                    .testTag("toggle_language_button")
            ) {
                Text(
                    text = if (language == AppLanguage.BN) "BN / EN" else "EN / BN",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = CyberCyan,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(HairlineBorder)
                .padding(top = 1.dp)
        )
    }
}
