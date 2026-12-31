package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.maya.MayaUiState
import com.example.maya.model.SettingsTarget
import com.example.maya.model.VoiceLanguage
import com.example.maya.privacy.PrivacyGuard
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.HudBorder
import com.example.ui.theme.HudSurface
import com.example.ui.theme.HudSurfaceVariant
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalCrimson
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.SignalEmeraldContainer
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextOnCyan
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ShieldScreen(
    uiState: MayaUiState,
    onToggleMic: (Boolean) -> Unit,
    onToggleWakeWord: (Boolean) -> Unit,
    onToggleConfirmSensitive: (Boolean) -> Unit,
    onSelectLanguage: (VoiceLanguage) -> Unit,
    onVoiceTuningChange: (Float, Float) -> Unit,
    onTestVoice: () -> Unit,
    onRequestRuntimePermissions: () -> Unit,
    onOpenSettings: (SettingsTarget) -> Unit,
    modifier: Modifier = Modifier
) {
    val perms = uiState.permissions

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
            // Top Privacy Shield Hero Card
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = SignalEmeraldContainer,
                    border = BorderStroke(1.dp, SignalEmerald.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = "Privacy shield verified",
                            tint = SignalEmerald,
                            modifier = Modifier.size(36.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ZERO-TRUST PRIVACY SHIELD",
                                style = MaterialTheme.typography.labelLarge,
                                color = SignalEmerald
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "No SMS, OTP, Notification Listener, or Password permissions exist anywhere in this app.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }

            // Voice & Wake Word Controls
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = HudSurface,
                    border = BorderStroke(1.dp, HudBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "VOICE & WAKE WORD ENGINE",
                            style = MaterialTheme.typography.labelMedium,
                            color = ArcCyan
                        )

                        ToggleRow(
                            title = "Master Microphone",
                            subtitle = if (uiState.micEnabled) "Enabled (user-controlled)" else "KILL SWITCH ACTIVE — Zero listening",
                            checked = uiState.micEnabled,
                            onCheckedChange = onToggleMic,
                            activeColor = SignalEmerald,
                            tag = "shield_mic_switch"
                        )

                        ToggleRow(
                            title = "Background \"Hello Maya\"",
                            subtitle = "Battery-efficient foreground service with persistent Mic OFF notification",
                            checked = uiState.wakeWordEnabled,
                            onCheckedChange = onToggleWakeWord,
                            activeColor = ArcCyan,
                            tag = "shield_wake_switch"
                        )

                        ToggleRow(
                            title = "Confirm Sensitive Actions",
                            subtitle = "Ask confirmation before calls, WhatsApp messages & phone locks",
                            checked = uiState.confirmSensitiveActions,
                            onCheckedChange = onToggleConfirmSensitive,
                            activeColor = SignalAmber,
                            tag = "shield_confirm_switch"
                        )

                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Recognition Language",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            VoiceLanguage.entries.forEach { lang ->
                                val selected = uiState.voiceLanguage == lang
                                Surface(
                                    onClick = { onSelectLanguage(lang) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) ArcCyan else HudSurfaceVariant,
                                    border = BorderStroke(1.dp, if (selected) ArcCyan else HudBorder),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = lang.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (selected) TextOnCyan else TextPrimary
                                        )
                                    }
                                }
                            }
                        }

                        // Natural Hindi Female Voice Tuning
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, tint = ArcCyan, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "TTS Voice: ${uiState.activeVoiceName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            Text(
                                text = "Pitch: ${"%.2f".format(uiState.voicePitch)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                            Slider(
                                value = uiState.voicePitch,
                                onValueChange = { onVoiceTuningChange(uiState.voiceRate, it) },
                                valueRange = 0.85f..1.35f,
                                colors = SliderDefaults.colors(
                                    thumbColor = ArcCyan,
                                    activeTrackColor = ArcCyan,
                                    inactiveTrackColor = HudBorder
                                )
                            )
                            OutlinedButton(
                                onClick = onTestVoice,
                                border = BorderStroke(1.dp, ArcCyan),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("test_hindi_voice_button")
                            ) {
                                Text("Test Female Hindi Voice (\"जी बॉस...\")", color = ArcCyan)
                            }
                        }
                    }
                }
            }

            // Permissions Status & Action Matrix
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ANDROID PERMISSIONS",
                        style = MaterialTheme.typography.labelMedium,
                        color = ArcCyan
                    )
                    Button(
                        onClick = onRequestRuntimePermissions,
                        colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = TextOnCyan),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("grant_permissions_button")
                    ) {
                        Text("Grant", fontWeight = FontWeight.Bold)
                    }
                }
            }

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
                        PermissionRow(
                            icon = Icons.Rounded.Mic,
                            name = "Microphone",
                            purpose = "Voice commands & opt-in \"Hello Maya\" wake word",
                            granted = perms.microphoneGranted,
                            onFix = onRequestRuntimePermissions
                        )
                        PermissionRow(
                            icon = Icons.Rounded.Contacts,
                            name = "Contacts (On-Device Only)",
                            purpose = "Resolves names like 'Rahul' for calls & WhatsApp",
                            granted = perms.contactsGranted,
                            onFix = onRequestRuntimePermissions
                        )
                        PermissionRow(
                            icon = Icons.Rounded.Call,
                            name = "Phone Call (Optional)",
                            purpose = "Places call after confirmation; falls back to dialer",
                            granted = perms.callPhoneGranted,
                            onFix = onRequestRuntimePermissions
                        )
                        PermissionRow(
                            icon = Icons.Rounded.Notifications,
                            name = "Notifications (Android 13+)",
                            purpose = "Shows Wake Word status & local reminders",
                            granted = perms.notificationsGranted,
                            onFix = onRequestRuntimePermissions
                        )
                        PermissionRow(
                            icon = Icons.Rounded.Brightness6,
                            name = "Modify System Settings",
                            purpose = "Needed to adjust display brightness percentage",
                            granted = perms.writeSettingsGranted,
                            onFix = { onOpenSettings(SettingsTarget.WRITE_SETTINGS) }
                        )
                        PermissionRow(
                            icon = Icons.Rounded.AccessibilityNew,
                            name = "Accessibility Service (Opt-In)",
                            purpose = "Scroll, Back, Home & Lock ONLY (no text reading)",
                            granted = perms.accessibilityEnabled,
                            onFix = { onOpenSettings(SettingsTarget.ACCESSIBILITY) }
                        )
                    }
                }
            }

            // Hard Privacy Guarantees List
            item {
                Text(
                    text = "HARD PRIVACY GUARANTEES",
                    style = MaterialTheme.typography.labelMedium,
                    color = SignalEmerald
                )
            }

            items(PrivacyGuard.privacyGuarantees) { (title, desc) ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = HudSurface,
                    border = BorderStroke(1.dp, HudBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = SignalEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(desc, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                }
            }

            // Honest Android 12–16 Limitations
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = HudSurface,
                    border = BorderStroke(1.dp, SignalAmber.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Info, contentDescription = null, tint = SignalAmber, modifier = Modifier.size(18.dp))
                            Text(
                                text = "ANDROID 12+ LIMITATIONS",
                                style = MaterialTheme.typography.labelMedium,
                                color = SignalAmber
                            )
                        }
                        Text(
                            text = "• Wi-Fi / Bluetooth: Android 10+ prevents apps from toggling radios silently; Maya opens the official Wi-Fi Settings Panel and Bluetooth Settings.\n" +
                                "• Screen Lock & Scrolling: Requires user to manually enable Maya AI Accessibility Service (window text reading stays OFF).\n" +
                                "• WhatsApp Messages: WhatsApp does not permit silent background sending; Maya prepares the message for your final tap.\n" +
                                "• Background Wake Word: Android restricts continuous silent mic capture; Maya uses a transparent foreground notification with a battery-saving backoff loop.\n" +
                                "• Cloud AI Brain: Gemini Q&A & full translation require Firebase AI Logic (currently declined / sample mode).",
                            style = MaterialTheme.typography.bodySmall,
                            lineHeight = 18.sp,
                            color = TextSecondary
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    activeColor: androidx.compose.ui.graphics.Color,
    tag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = TextOnCyan,
                checkedTrackColor = activeColor,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = HudSurfaceVariant
            ),
            modifier = Modifier.testTag(tag)
        )
    }
}

@Composable
private fun PermissionRow(
    icon: ImageVector,
    name: String,
    purpose: String,
    granted: Boolean,
    onFix: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (granted) SignalEmerald else SignalAmber,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Text(purpose, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        if (granted) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = "Granted", tint = SignalEmerald, modifier = Modifier.size(18.dp))
                Text("ON", style = MaterialTheme.typography.labelSmall, color = SignalEmerald)
            }
        } else {
            Surface(
                onClick = onFix,
                shape = RoundedCornerShape(10.dp),
                color = HudSurfaceVariant,
                border = BorderStroke(1.dp, SignalAmber),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.Warning, contentDescription = null, tint = SignalAmber, modifier = Modifier.size(14.dp))
                    Text("Enable", style = MaterialTheme.typography.labelSmall, color = SignalAmber)
                }
            }
        }
    }
}
