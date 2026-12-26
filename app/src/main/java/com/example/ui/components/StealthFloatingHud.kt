package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppLanguage
import com.example.model.ChartAnalysisResult
import com.example.model.ChartOverlaySettings
import com.example.model.SignalDirection
import com.example.ui.localization.AppStrings
import com.example.ui.theme.BearCrimson
import com.example.ui.theme.BullEmerald
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DeepNavySurface
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SignalAmber
import kotlin.math.roundToInt

/**
 * In-app collapsible, draggable Stealth / Mini HUD floating panel.
 * Lets users hide dashboard clutter and operate overlays smoothly on top
 * of the full-screen chart without requesting restricted OS overlay permissions.
 */
@Composable
fun StealthFloatingHud(
    analysis: ChartAnalysisResult,
    isRunning: Boolean,
    settings: ChartOverlaySettings,
    language: AppLanguage,
    onToggleRun: () -> Unit,
    onRescan: () -> Unit,
    onUpdateSettings: ((ChartOverlaySettings) -> ChartOverlaySettings) -> Unit,
    onExitStealth: () -> Unit,
    modifier: Modifier = Modifier
) {
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }
    var isCollapsed by remember { mutableStateOf(false) }

    val dirColor = when (analysis.direction) {
        SignalDirection.CALL -> BullEmerald
        SignalDirection.PUT -> BearCrimson
        SignalDirection.WAIT -> SignalAmber
    }

    Box(
        modifier = modifier
            .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
            .alpha(settings.hudAlpha.coerceIn(0.45f, 1f))
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    offsetX += dragAmount.x
                    offsetY += dragAmount.y
                }
            }
    ) {
        AnimatedVisibility(
            visible = isCollapsed,
            enter = fadeIn() + scaleIn(),
            exit = fadeOut() + scaleOut()
        ) {
            Surface(
                shape = CircleShape,
                color = DeepNavySurface.copy(alpha = 0.92f),
                modifier = Modifier
                    .border(1.5.dp, dirColor, CircleShape)
                    .clickable { isCollapsed = false }
                    .testTag("stealth_hud_expand_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Visibility,
                        contentDescription = "Expand HUD",
                        tint = dirColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "${analysis.probabilityPercent}%",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = dirColor
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = !isCollapsed,
            enter = fadeIn() + scaleIn(),
            exit = fadeOut() + scaleOut()
        ) {
            Column(
                modifier = Modifier
                    .width(236.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(DeepNavySurface.copy(alpha = 0.94f))
                    .border(1.dp, HairlineBorder, RoundedCornerShape(18.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Header row with Drag handle, live probability badge, hide & exit buttons
                Row(
                    modifier = Modifier.width(212.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.DragIndicator,
                            contentDescription = "Drag HUD",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = AppStrings.t(language, "হাইডেন HUD", "Stealth HUD"),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { isCollapsed = true },
                            modifier = Modifier.testTag("stealth_hud_collapse_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.VisibilityOff,
                                contentDescription = "Minimize HUD",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = onExitStealth,
                            modifier = Modifier.testTag("stealth_hud_exit_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CloseFullscreen,
                                contentDescription = "Exit Stealth Mode",
                                tint = CyberCyan,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Live Signal Mini Banner
                Row(
                    modifier = Modifier
                        .width(212.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(dirColor.copy(alpha = 0.14f))
                        .border(1.dp, dirColor.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = AppStrings.directionShort(language, analysis.direction),
                        style = MaterialTheme.typography.labelLarge,
                        color = dirColor
                    )
                    Text(
                        text = "${analysis.probabilityPercent}%",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = dirColor
                    )
                }

                // Quick controls row
                Row(
                    modifier = Modifier.width(212.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = onToggleRun,
                        shape = RoundedCornerShape(12.dp),
                        color = if (isRunning) BearCrimson else BullEmerald,
                        modifier = Modifier.testTag("stealth_hud_start_stop")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = "Start or Pause",
                                tint = ObsidianBg,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (isRunning) {
                                    AppStrings.t(language, "থামান", "Stop")
                                } else {
                                    AppStrings.t(language, "শুরু", "Start")
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = ObsidianBg
                            )
                        }
                    }

                    IconButton(
                        onClick = onRescan,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(ElevatedSlate)
                            .testTag("stealth_hud_rescan")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Radar,
                            contentDescription = "Rescan chart",
                            tint = CyberCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Layer toggle icons
                Row(
                    modifier = Modifier.width(212.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    HudToggleIcon(
                        active = settings.showZones,
                        icon = Icons.Filled.Layers,
                        contentDescription = "Toggle Zones",
                        activeColor = CyberCyan,
                        onClick = { onUpdateSettings { it.copy(showZones = !it.showZones) } }
                    )
                    HudToggleIcon(
                        active = settings.showPatterns,
                        icon = Icons.Filled.AutoGraph,
                        contentDescription = "Toggle Patterns",
                        activeColor = SignalAmber,
                        onClick = { onUpdateSettings { it.copy(showPatterns = !it.showPatterns) } }
                    )
                    HudToggleIcon(
                        active = settings.showPrediction,
                        icon = Icons.Filled.TrendingUp,
                        contentDescription = "Toggle Prediction",
                        activeColor = BullEmerald,
                        onClick = { onUpdateSettings { it.copy(showPrediction = !it.showPrediction) } }
                    )
                }

                // Opacity / Stealth transparency slider
                Column(modifier = Modifier.width(212.dp)) {
                    Text(
                        text = AppStrings.t(
                            language,
                            "স্বচ্ছতা: ${(settings.hudAlpha * 100).toInt()}%",
                            "Opacity: ${(settings.hudAlpha * 100).toInt()}%"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Slider(
                        value = settings.hudAlpha,
                        onValueChange = { v -> onUpdateSettings { it.copy(hudAlpha = v) } },
                        valueRange = 0.45f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = CyberCyan,
                            activeTrackColor = CyberCyan,
                            inactiveTrackColor = HairlineBorder
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun HudToggleIcon(
    active: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    activeColor: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) activeColor.copy(alpha = 0.2f) else ElevatedSlate)
            .border(
                1.dp,
                if (active) activeColor else HairlineBorder,
                RoundedCornerShape(10.dp)
            )
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (active) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}
