package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.maya.MayaUiState
import com.example.maya.command.CommandParser
import com.example.maya.model.AssistantPhase
import com.example.maya.model.PendingConfirmation
import com.example.ui.components.JarvisArcOrb
import com.example.ui.components.VoiceWaveform
import com.example.ui.theme.ArcBlue
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.DevanagariFamily
import com.example.ui.theme.HudBorder
import com.example.ui.theme.HudBorderBright
import com.example.ui.theme.HudSurface
import com.example.ui.theme.HudSurfaceVariant
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalAmberContainer
import com.example.ui.theme.SignalCrimson
import com.example.ui.theme.SignalCrimsonContainer
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.SignalEmeraldContainer
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextOnCyan
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun CoreScreen(
    uiState: MayaUiState,
    rmsLevel: Float,
    onOrbClick: () -> Unit,
    onToggleMic: (Boolean) -> Unit,
    onSubmitCommand: (String) -> Unit,
    onConfirmAction: () -> Unit,
    onDismissConfirm: () -> Unit,
    onClearBanner: () -> Unit,
    modifier: Modifier = Modifier
) {
    var inputText by remember { mutableStateOf("") }
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 620.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Wake Word + Master Mic ON/OFF Kill Switch Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (uiState.wakeServiceRunning) SignalEmeraldContainer else HudSurface,
                    border = BorderStroke(
                        1.dp,
                        if (uiState.wakeServiceRunning) SignalEmerald.copy(alpha = 0.65f) else HudBorder
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .background(
                                    if (uiState.wakeServiceRunning) SignalEmerald else TextMuted,
                                    CircleShape
                                )
                        )
                        Text(
                            text = if (uiState.wakeServiceRunning) "WAKE: \"HELLO MAYA\"" else "WAKE: TAP ORB",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (uiState.wakeServiceRunning) SignalEmerald else TextSecondary
                        )
                    }
                }

                // Prominent Microphone ON/OFF Kill Switch (48dp height)
                Surface(
                    onClick = { onToggleMic(!uiState.micEnabled) },
                    shape = RoundedCornerShape(999.dp),
                    color = if (uiState.micEnabled) SignalEmeraldContainer else SignalCrimsonContainer,
                    border = BorderStroke(
                        1.dp,
                        if (uiState.micEnabled) SignalEmerald else SignalCrimson
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("mic_kill_switch_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (uiState.micEnabled) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                            contentDescription = if (uiState.micEnabled) "Turn microphone off" else "Turn microphone on",
                            tint = if (uiState.micEnabled) SignalEmerald else SignalCrimson,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (uiState.micEnabled) "MIC ON" else "MIC OFF",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (uiState.micEnabled) SignalEmerald else SignalCrimson
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Animated JARVIS Arc-Reactor Orb
            JarvisArcOrb(
                phase = uiState.phase,
                rmsLevel = rmsLevel,
                onClick = onOrbClick,
                modifier = Modifier.testTag("jarvis_orb_button")
            )

            // Phase Telemetry Pill
            val (phaseLabel, phaseColor) = when (uiState.phase) {
                AssistantPhase.STANDBY -> "STANDBY • SAY \"HELLO MAYA\"" to ArcCyan
                AssistantPhase.LISTENING -> "LISTENING • हिंदी / EN" to ArcCyan
                AssistantPhase.THINKING -> "PROCESSING COMMAND..." to ArcBlue
                AssistantPhase.SPEAKING -> "SPEAKING • HI-IN VOICE" to SignalEmerald
                AssistantPhase.MIC_OFF -> "MICROPHONE DISABLED" to SignalCrimson
            }
            Text(
                text = phaseLabel,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.6.sp,
                color = phaseColor
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Live Reactive Voice Waveform
            VoiceWaveform(
                phase = uiState.phase,
                rmsLevel = rmsLevel,
                modifier = Modifier.padding(horizontal = 12.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Status / Error Banner
            AnimatedVisibility(visible = uiState.statusBanner != null) {
                uiState.statusBanner?.let { banner ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = HudSurfaceVariant,
                        border = BorderStroke(1.dp, HudBorderBright),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = ArcCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = banner,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = onClearBanner,
                                modifier = Modifier.testTag("dismiss_banner_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Dismiss message",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Explicit Confirmation Card (Calls, WhatsApp, Lock, Memory Approval, Special Permissions)
            AnimatedVisibility(
                visible = uiState.pendingConfirmation != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                uiState.pendingConfirmation?.let { confirm ->
                    ConfirmationCard(
                        confirmation = confirm,
                        onConfirm = onConfirmAction,
                        onCancel = onDismissConfirm,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                }
            }

            // Primary Maya Response HUD Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (uiState.isPrivacyBlockedAlert) SignalCrimsonContainer else HudSurface,
                border = BorderStroke(
                    1.dp,
                    when {
                        uiState.isPrivacyBlockedAlert -> SignalCrimson.copy(alpha = 0.8f)
                        uiState.isAiSampleResponse -> SignalAmber.copy(alpha = 0.7f)
                        else -> HudBorderBright.copy(alpha = 0.75f)
                    }
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.03f),
                                    Color.Transparent
                                )
                            )
                        )
                        .padding(16.dp)
                ) {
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
                                imageVector = if (uiState.isPrivacyBlockedAlert) {
                                    Icons.Rounded.Shield
                                } else {
                                    Icons.Rounded.Bolt
                                },
                                contentDescription = null,
                                tint = when {
                                    uiState.isPrivacyBlockedAlert -> SignalCrimson
                                    uiState.isAiSampleResponse -> SignalAmber
                                    else -> ArcCyan
                                },
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = uiState.responseCategory,
                                style = MaterialTheme.typography.labelMedium,
                                color = when {
                                    uiState.isPrivacyBlockedAlert -> SignalCrimson
                                    uiState.isAiSampleResponse -> SignalAmber
                                    else -> ArcCyan
                                }
                            )
                        }

                        if (uiState.isAiSampleResponse) {
                            Text(
                                text = "SAMPLE MODE",
                                style = MaterialTheme.typography.labelSmall,
                                color = SignalAmber
                            )
                        }
                    }

                    val shownTranscript = uiState.partialTranscript.ifBlank { uiState.transcript }
                    if (shownTranscript.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "You: \"$shownTranscript\"",
                            fontFamily = DevanagariFamily,
                            fontSize = 12.sp,
                            color = TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = uiState.responseText,
                        fontFamily = DevanagariFamily,
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                        color = TextPrimary
                    )

                    if (uiState.lastExecutionSteps.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            uiState.lastExecutionSteps.forEach { step ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = if (uiState.isPrivacyBlockedAlert) SignalCrimson else SignalEmerald,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = step,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }

                    if (uiState.isAiSampleResponse) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Note: Cloud Gemini AI features require Firebase AI Logic (declined at setup).",
                            style = MaterialTheme.typography.labelSmall,
                            color = SignalAmber.copy(alpha = 0.9f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Quick Multi-Command Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "TRY VOICE COMMANDS",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
                Text(
                    text = "HI • HINGLISH • EN",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val quickPrompts = listOf(
                    "Hello Maya" to "Hello Maya",
                    "टॉर्च चालू करो" to "Hello Maya, टॉर्च चालू करो",
                    "ब्राइटनेस 50%" to "Hello Maya, फोन की ब्राइटनेस 50% कर दो",
                    "YouTube + Arijit" to "Hello Maya, YouTube खोलो और अरिजीत सिंह का गाना बजाओ",
                    "WhatsApp राहुल" to "Hello Maya, WhatsApp खोलो और राहुल को मैसेज भेजो",
                    "Chrome + BGMI" to "Hello Maya, Chrome खोलो और BGMI सर्च करो",
                    "Test OTP Block" to "Read my OTP message"
                )
                quickPrompts.forEach { (chipLabel, fullCommand) ->
                    Surface(
                        onClick = { onSubmitCommand(fullCommand) },
                        shape = RoundedCornerShape(12.dp),
                        color = HudSurfaceVariant,
                        border = BorderStroke(
                            1.dp,
                            if (chipLabel.contains("OTP")) SignalCrimson.copy(alpha = 0.55f) else HudBorder
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("quick_chip_${chipLabel.lowercase().replace(" ", "_")}")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = chipLabel,
                                fontFamily = DevanagariFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (chipLabel.contains("OTP")) SignalCrimson else TextPrimary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Typed Command Bar (works seamlessly with Hindi, Hinglish, or English)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = {
                        Text(
                            text = "Type Hindi, Hinglish or English command...",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = HudSurface,
                        unfocusedContainerColor = HudSurface,
                        focusedBorderColor = ArcCyan,
                        unfocusedBorderColor = HudBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = ArcCyan
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (inputText.isNotBlank()) {
                                onSubmitCommand(inputText)
                                inputText = ""
                            }
                        }
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("command_text_input")
                )

                Surface(
                    onClick = {
                        if (inputText.isNotBlank()) {
                            onSubmitCommand(inputText)
                            inputText = ""
                        } else {
                            onOrbClick()
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    color = ArcCyan,
                    modifier = Modifier
                        .size(54.dp)
                        .testTag("send_command_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (inputText.isNotBlank()) {
                                Icons.AutoMirrored.Rounded.Send
                            } else {
                                Icons.Rounded.Mic
                            },
                            contentDescription = if (inputText.isNotBlank()) "Send command" else "Start voice listening",
                            tint = TextOnCyan,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Footer sample command count hint
            Text(
                text = "Local Privacy Vault • ${CommandParser.quickExampleCommands.size} Multi-Command Templates Ready",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ConfirmationCard(
    confirmation: PendingConfirmation,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = SignalAmberContainer,
        border = BorderStroke(1.dp, SignalAmber.copy(alpha = 0.85f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Warning,
                    contentDescription = null,
                    tint = SignalAmber,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = confirmation.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = SignalAmber
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = confirmation.summary,
                fontFamily = DevanagariFamily,
                fontSize = 13.sp,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onCancel,
                    border = BorderStroke(1.dp, TextSecondary.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("confirm_cancel_button")
                ) {
                    Text("Cancel", color = TextPrimary)
                }
                Button(
                    onClick = onConfirm,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SignalAmber,
                        contentColor = TextOnCyan
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("confirm_proceed_button")
                ) {
                    Text("Confirm", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
