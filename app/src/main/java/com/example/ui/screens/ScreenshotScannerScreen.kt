package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.AppLanguage
import com.example.model.ChartOverlaySettings
import com.example.ui.components.AnalysisSummaryCard
import com.example.ui.components.AnnotatedScreenshotCanvas
import com.example.ui.components.DetectedPatternsListCard
import com.example.ui.components.DetectedZonesListCard
import com.example.ui.localization.AppStrings
import com.example.ui.theme.BearCrimson
import com.example.ui.theme.BullEmerald
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DeepNavySurface
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SignalAmber
import com.example.ui.viewmodel.AiScanUiState

private val AI_TIMEFRAMES = listOf("15s", "30s", "1m", "5m", "15m")

@Composable
fun ScreenshotScannerScreen(
    selectedImageUri: Uri?,
    assetInput: String,
    timeframe: String,
    scanState: AiScanUiState,
    overlaySettings: ChartOverlaySettings,
    language: AppLanguage,
    onImagePicked: (Uri?) -> Unit,
    onClearImage: () -> Unit,
    onAssetChange: (String) -> Unit,
    onTimeframeChange: (String) -> Unit,
    onStartAiScan: () -> Unit,
    onUpdateOverlaySettings: ((ChartOverlaySettings) -> ChartOverlaySettings) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    // Zero-permission Android Photo Picker (strictly Google Play Policy compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> onImagePicked(uri) }
    )

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_scanner_hero_1798275045466)
    } else {
        null
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 760.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero banner when no screenshot is selected yet
        if (selectedImageUri == null) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(DeepNavySurface)
                        .border(1.dp, HairlineBorder, RoundedCornerShape(22.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AsyncImage(
                        model = R.drawable.img_scanner_hero_1798275045466,
                        contentDescription = stringResource(R.string.cd_hero_banner),
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(16.dp))
                    )

                    Text(
                        text = AppStrings.t(
                            language,
                            "আপনার Quotex বা যেকোনো চার্ট স্ক্রিনশট আপলোড করুন",
                            "Upload any Quotex or trading chart screenshot"
                        ),
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = AppStrings.t(
                            language,
                            "AI সরাসরি আপনার চার্টের উপরে সাপোর্ট/রেজিস্ট্যান্স জোন, প্রতিটি ক্যান্ডেল প্যাটার্ন মার্ক করে এবং পরবর্তী মুভমেন্টের সম্ভাবনা (%) জানিয়ে দেবে।",
                            "AI marks Support/Resistance zones, Order Blocks, candlestick patterns, and next-move probability (%) directly on your screenshot."
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Button(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BullEmerald,
                            contentColor = ObsidianBg
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("pick_chart_screenshot_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AddPhotoAlternate,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = AppStrings.t(
                                language,
                                "গ্যালারি থেকে চার্ট স্ক্রিনশট নিন",
                                "Select Chart Screenshot"
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        } else {
            // Selected Screenshot + Live Laser Scanning & Annotated Overlay
            item {
                val successResult = (scanState as? AiScanUiState.Success)?.result
                val isScanning = scanState is AiScanUiState.Scanning

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        AnnotatedScreenshotCanvas(
                            imageUri = selectedImageUri,
                            analysis = successResult,
                            isScanning = isScanning,
                            overlaySettings = overlaySettings,
                            language = language,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(300.dp)
                        )
                        IconButton(
                            onClick = onClearImage,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(8.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(ObsidianBg.copy(alpha = 0.8f))
                                .testTag("clear_selected_image_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Remove screenshot",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    if (successResult != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = overlaySettings.showZones,
                                onClick = { onUpdateOverlaySettings { it.copy(showZones = !it.showZones) } },
                                leadingIcon = { Icon(Icons.Filled.Layers, null, modifier = Modifier.size(16.dp)) },
                                label = { Text(AppStrings.t(language, "জোন", "Zones")) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CyberCyan.copy(alpha = 0.18f),
                                    selectedLabelColor = CyberCyan
                                )
                            )
                            FilterChip(
                                selected = overlaySettings.showPatterns,
                                onClick = { onUpdateOverlaySettings { it.copy(showPatterns = !it.showPatterns) } },
                                leadingIcon = { Icon(Icons.Filled.ShowChart, null, modifier = Modifier.size(16.dp)) },
                                label = { Text(AppStrings.t(language, "প্যাটার্ন", "Patterns")) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SignalAmber.copy(alpha = 0.18f),
                                    selectedLabelColor = SignalAmber
                                )
                            )
                            FilterChip(
                                selected = overlaySettings.showPrediction,
                                onClick = { onUpdateOverlaySettings { it.copy(showPrediction = !it.showPrediction) } },
                                leadingIcon = { Icon(Icons.Filled.TrendingUp, null, modifier = Modifier.size(16.dp)) },
                                label = { Text(AppStrings.t(language, "তীর", "Arrow")) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BullEmerald.copy(alpha = 0.18f),
                                    selectedLabelColor = BullEmerald
                                )
                            )
                        }
                    }
                }
            }

            // Asset hint + Timeframe selector + Start AI Scan button
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(DeepNavySurface)
                        .border(1.dp, HairlineBorder, RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = assetInput,
                        onValueChange = onAssetChange,
                        singleLine = true,
                        label = {
                            Text(AppStrings.t(language, "পেয়ারের নাম (ঐচ্ছিক)", "Asset / Pair (Optional)"))
                        },
                        placeholder = { Text("EUR/USD OTC") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_asset_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AI_TIMEFRAMES.forEach { tf ->
                            FilterChip(
                                selected = tf == timeframe,
                                onClick = { onTimeframeChange(tf) },
                                label = { Text(tf, style = MaterialTheme.typography.labelMedium) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CyberCyan.copy(alpha = 0.2f),
                                    selectedLabelColor = CyberCyan
                                ),
                                modifier = Modifier.testTag("ai_tf_$tf")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onStartAiScan,
                            enabled = scanState !is AiScanUiState.Scanning,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyberCyan,
                                contentColor = ObsidianBg
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1.3f)
                                .height(52.dp)
                                .testTag("start_ai_scan_button")
                        ) {
                            if (scanState is AiScanUiState.Scanning) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = ObsidianBg
                                )
                                Spacer(modifier = Modifier.size(8.dp))
                                Text(
                                    text = AppStrings.t(language, "বিশ্লেষণ চলছে...", "Scanning..."),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(
                                    text = AppStrings.t(language, "AI স্ক্যান শুরু করুন", "START AI SCAN"),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(0.7f)
                                .height(52.dp)
                                .testTag("change_screenshot_button")
                        ) {
                            Text(
                                text = AppStrings.t(language, "পরিবর্তন", "Change"),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }

        // Error card surfacing real errors transparently
        if (scanState is AiScanUiState.Error) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(BearCrimson.copy(alpha = 0.14f))
                        .border(1.dp, BearCrimson, RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.ErrorOutline,
                        contentDescription = null,
                        tint = BearCrimson,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = AppStrings.t(language, "বিশ্লেষণে সমস্যা হয়েছে", "Analysis Error"),
                            style = MaterialTheme.typography.labelLarge,
                            color = BearCrimson
                        )
                        Text(
                            text = scanState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Full AI Analysis Breakdown
        if (scanState is AiScanUiState.Success) {
            item {
                AnalysisSummaryCard(analysis = scanState.result, language = language)
            }
            item {
                DetectedZonesListCard(analysis = scanState.result, language = language)
            }
            item {
                DetectedPatternsListCard(analysis = scanState.result, language = language)
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}
