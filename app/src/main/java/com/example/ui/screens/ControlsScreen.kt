package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.maya.MayaUiState
import com.example.maya.command.CommandParser
import com.example.maya.model.InstalledAppInfo
import com.example.maya.model.SettingsTarget
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.DevanagariFamily
import com.example.ui.theme.HudBorder
import com.example.ui.theme.HudBorderBright
import com.example.ui.theme.HudSurface
import com.example.ui.theme.HudSurfaceVariant
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextOnCyan
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ControlsScreen(
    uiState: MayaUiState,
    onRunCommand: (String) -> Unit,
    onToggleFlashlight: () -> Unit,
    onVolumeChange: (Int) -> Unit,
    onBrightnessChange: (Int) -> Unit,
    onOpenSettings: (SettingsTarget) -> Unit,
    onLaunchApp: (InstalledAppInfo) -> Unit,
    modifier: Modifier = Modifier
) {
    var appFilter by remember { mutableStateOf("") }
    val filteredApps = remember(uiState.installedApps, appFilter) {
        if (appFilter.isBlank()) uiState.installedApps.take(16)
        else uiState.installedApps.filter { it.appName.contains(appFilter, ignoreCase = true) }.take(24)
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "HARDWARE & QUICK CONTROLS",
                    style = MaterialTheme.typography.labelMedium,
                    color = ArcCyan
                )
            }

            // Hardware Toggles Card (Flashlight, Wi-Fi Panel, Bluetooth, Settings, Alarm)
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = HudSurface,
                    border = BorderStroke(1.dp, HudBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HudActionTile(
                                icon = if (uiState.flashlightOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                                label = if (uiState.flashlightOn) "Torch ON" else "Torch OFF",
                                active = uiState.flashlightOn,
                                onClick = onToggleFlashlight,
                                tag = "tile_flashlight",
                                modifier = Modifier.weight(1f)
                            )
                            HudActionTile(
                                icon = Icons.Rounded.Wifi,
                                label = "Wi-Fi Panel",
                                active = false,
                                onClick = { onOpenSettings(SettingsTarget.WIFI_PANEL) },
                                tag = "tile_wifi",
                                modifier = Modifier.weight(1f)
                            )
                            HudActionTile(
                                icon = Icons.Rounded.Bluetooth,
                                label = "Bluetooth",
                                active = false,
                                onClick = { onOpenSettings(SettingsTarget.BLUETOOTH) },
                                tag = "tile_bluetooth",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HudActionTile(
                                icon = Icons.Rounded.Alarm,
                                label = "Set Alarm",
                                active = false,
                                onClick = { onRunCommand("Set alarm for 7:00 AM") },
                                tag = "tile_alarm",
                                modifier = Modifier.weight(1f)
                            )
                            HudActionTile(
                                icon = Icons.Rounded.Settings,
                                label = "Settings",
                                active = false,
                                onClick = { onOpenSettings(SettingsTarget.GENERAL) },
                                tag = "tile_settings",
                                modifier = Modifier.weight(1f)
                            )
                            HudActionTile(
                                icon = Icons.Rounded.Lock,
                                label = "Lock",
                                active = false,
                                onClick = { onRunCommand("फोन लॉक कर दो") },
                                tag = "tile_lock",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Volume & Brightness Sliders
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = HudSurface,
                    border = BorderStroke(1.dp, HudBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = null,
                                tint = ArcCyan,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Media Volume",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${uiState.volumePercent}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = ArcCyan
                            )
                        }
                        Slider(
                            value = uiState.volumePercent.toFloat(),
                            onValueChange = { onVolumeChange(it.toInt()) },
                            valueRange = 0f..100f,
                            colors = SliderDefaults.colors(
                                thumbColor = ArcCyan,
                                activeTrackColor = ArcCyan,
                                inactiveTrackColor = HudBorder
                            ),
                            modifier = Modifier.testTag("volume_slider")
                        )

                        var dragBrightness by remember(uiState.brightnessPercent) {
                            mutableStateOf(uiState.brightnessPercent.toFloat())
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Brightness6,
                                contentDescription = null,
                                tint = SignalAmber,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Brightness",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = if (uiState.permissions.writeSettingsGranted) {
                                    "${dragBrightness.toInt()}%"
                                } else {
                                    "Needs Grant"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = if (uiState.permissions.writeSettingsGranted) SignalAmber else TextMuted
                            )
                        }
                        Slider(
                            value = dragBrightness,
                            onValueChange = { dragBrightness = it },
                            onValueChangeFinished = { onBrightnessChange(dragBrightness.toInt()) },
                            valueRange = 5f..100f,
                            colors = SliderDefaults.colors(
                                thumbColor = SignalAmber,
                                activeTrackColor = SignalAmber,
                                inactiveTrackColor = HudBorder
                            ),
                            modifier = Modifier.testTag("brightness_slider")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(25, 50, 75, 100).forEach { pct ->
                                Surface(
                                    onClick = { onBrightnessChange(pct) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = HudSurfaceVariant,
                                    border = BorderStroke(1.dp, HudBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("brightness_preset_$pct")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "$pct%",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TextPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Accessibility Navigation Actions
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "GESTURE & NAV CONTROL",
                        style = MaterialTheme.typography.labelMedium,
                        color = ArcCyan
                    )
                    Text(
                        text = if (uiState.permissions.accessibilityEnabled) "SERVICE ACTIVE" else "OPT-IN REQUIRED",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (uiState.permissions.accessibilityEnabled) SignalEmerald else SignalAmber
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HudActionTile(
                        icon = Icons.Rounded.ArrowUpward,
                        label = "Scroll Up",
                        active = uiState.permissions.accessibilityEnabled,
                        onClick = { onRunCommand("ऊपर स्क्रॉल करो") },
                        tag = "nav_scroll_up",
                        modifier = Modifier.weight(1f)
                    )
                    HudActionTile(
                        icon = Icons.Rounded.ArrowDownward,
                        label = "Scroll Down",
                        active = uiState.permissions.accessibilityEnabled,
                        onClick = { onRunCommand("नीचे स्क्रॉल करो") },
                        tag = "nav_scroll_down",
                        modifier = Modifier.weight(1f)
                    )
                    HudActionTile(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        label = "Back",
                        active = uiState.permissions.accessibilityEnabled,
                        onClick = { onRunCommand("पीछे जाओ") },
                        tag = "nav_back",
                        modifier = Modifier.weight(1f)
                    )
                    HudActionTile(
                        icon = Icons.Rounded.Home,
                        label = "Home",
                        active = uiState.permissions.accessibilityEnabled,
                        onClick = { onRunCommand("होम स्क्रीन पर जाओ") },
                        tag = "nav_home",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // All 7 Voice Command Examples
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "MULTI-COMMAND EXAMPLES (TAP TO RUN)",
                    style = MaterialTheme.typography.labelMedium,
                    color = ArcCyan
                )
            }

            items(CommandParser.quickExampleCommands, key = { it.id }) { sample ->
                Surface(
                    onClick = { onRunCommand(sample.commandText) },
                    shape = RoundedCornerShape(16.dp),
                    color = HudSurface,
                    border = BorderStroke(1.dp, HudBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sample_cmd_${sample.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = sample.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = sample.category.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (sample.isCompound) SignalEmerald else ArcCyan
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = sample.commandText,
                                fontFamily = DevanagariFamily,
                                fontSize = 13.sp,
                                color = TextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ArcCyan.copy(alpha = 0.16f),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Run command",
                                    tint = ArcCyan,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Real Installed App Launcher Discovery
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Apps,
                            contentDescription = null,
                            tint = ArcCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "INSTALLED APPS (${uiState.installedApps.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = ArcCyan
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = appFilter,
                    onValueChange = { appFilter = it },
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = TextMuted)
                    },
                    placeholder = {
                        Text("Filter installed apps...", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = HudSurface,
                        unfocusedContainerColor = HudSurface,
                        focusedBorderColor = ArcCyan,
                        unfocusedBorderColor = HudBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("app_filter_input")
                )
            }

            if (filteredApps.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = HudSurface,
                        border = BorderStroke(1.dp, HudBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No matching apps found on this device.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                val rows = filteredApps.chunked(2)
                items(rows) { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { app ->
                            Surface(
                                onClick = { onLaunchApp(app) },
                                shape = RoundedCornerShape(14.dp),
                                color = HudSurface,
                                border = BorderStroke(1.dp, HudBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 52.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = app.appName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = "Open ${app.appName}",
                                        tint = ArcCyan,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun HudActionTile(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (active) ArcCyan.copy(alpha = 0.18f) else HudSurfaceVariant,
        border = BorderStroke(
            1.dp,
            if (active) ArcCyan else HudBorder
        ),
        modifier = modifier
            .heightIn(min = 72.dp)
            .testTag(tag)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) ArcCyan else TextPrimary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (active) ArcCyan else TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
