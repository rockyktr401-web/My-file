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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.maya.MayaUiState
import com.example.maya.data.CommandLogEntity
import com.example.maya.data.MemoryEntity
import com.example.maya.data.ReminderEntity
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.DevanagariFamily
import com.example.ui.theme.HudBorder
import com.example.ui.theme.HudSurface
import com.example.ui.theme.HudSurfaceVariant
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalAmberContainer
import com.example.ui.theme.SignalCrimson
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextOnCyan
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BrainScreen(
    uiState: MayaUiState,
    memories: List<MemoryEntity>,
    reminders: List<ReminderEntity>,
    logs: List<CommandLogEntity>,
    onSubmitPrompt: (String) -> Unit,
    onAddMemory: (String, String) -> Unit,
    onDeleteMemory: (Long) -> Unit,
    onAddReminder: (String, Int) -> Unit,
    onToggleReminder: (Long, Boolean) -> Unit,
    onDeleteReminder: (Long) -> Unit,
    onClearLogs: () -> Unit,
    modifier: Modifier = Modifier
) {
    var memoryInput by remember { mutableStateOf("") }
    var reminderInput by remember { mutableStateOf("") }
    var reminderMinutes by remember { mutableStateOf("10") }
    var brainInput by remember { mutableStateOf("") }

    val timeFmt = remember { SimpleDateFormat("hh:mm a • dd MMM", Locale.getDefault()) }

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
            // Firebase AI Logic Notice Banner
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SignalAmberContainer,
                    border = BorderStroke(1.dp, SignalAmber.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = SignalAmber,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "Local Brain Mode (Sample Cloud AI)",
                                style = MaterialTheme.typography.titleMedium,
                                color = SignalAmber
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = uiState.aiNoticeText,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }

            // Quick Ask / Translate / Internet Search Tools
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
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Psychology, contentDescription = null, tint = ArcCyan, modifier = Modifier.size(18.dp))
                            Text(
                                text = "ASK • TRANSLATE • SEARCH",
                                style = MaterialTheme.typography.labelMedium,
                                color = ArcCyan
                            )
                        }
                        OutlinedTextField(
                            value = brainInput,
                            onValueChange = { brainInput = it },
                            placeholder = {
                                Text(
                                    "Ask a question, phrase to translate, or search...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = HudSurfaceVariant,
                                unfocusedContainerColor = HudSurfaceVariant,
                                focusedBorderColor = ArcCyan,
                                unfocusedBorderColor = HudBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("brain_query_input")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    if (brainInput.isNotBlank()) {
                                        onSubmitPrompt(brainInput)
                                        brainInput = ""
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = TextOnCyan),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("brain_ask_button")
                            ) {
                                Text("Ask", fontWeight = FontWeight.Bold)
                            }
                            Surface(
                                onClick = {
                                    val q = brainInput.ifBlank { "नमस्ते" }
                                    onSubmitPrompt("Translate $q to English")
                                    brainInput = ""
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = HudSurfaceVariant,
                                border = BorderStroke(1.dp, HudBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("brain_translate_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(Icons.Rounded.Translate, contentDescription = null, tint = ArcCyan, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Translate", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                                }
                            }
                            Surface(
                                onClick = {
                                    if (brainInput.isNotBlank()) {
                                        onSubmitPrompt("Google search $brainInput")
                                        brainInput = ""
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = HudSurfaceVariant,
                                border = BorderStroke(1.dp, HudBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("brain_search_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(Icons.Rounded.Search, contentDescription = null, tint = SignalEmerald, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Search", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                                }
                            }
                        }
                    }
                }
            }

            // User-Approved Local Memories Vault
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = ArcCyan, modifier = Modifier.size(18.dp))
                    Text(
                        text = "USER-APPROVED MEMORIES (${memories.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = ArcCyan
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = memoryInput,
                        onValueChange = { memoryInput = it },
                        placeholder = {
                            Text("e.g. Call me Boss / Favorite singer Arijit", style = MaterialTheme.typography.bodySmall, color = TextMuted)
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
                            .weight(1f)
                            .testTag("memory_input")
                    )
                    Surface(
                        onClick = {
                            if (memoryInput.isNotBlank()) {
                                onAddMemory("Approved Preference", memoryInput)
                                memoryInput = ""
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = ArcCyan,
                        modifier = Modifier
                            .size(52.dp)
                            .testTag("add_memory_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Add, contentDescription = "Save approved memory", tint = TextOnCyan)
                        }
                    }
                }
            }

            if (memories.isEmpty()) {
                item {
                    EmptyVaultCard("No saved preferences yet. Maya only stores memories you explicitly approve.")
                }
            } else {
                items(memories, key = { "mem_${it.id}" }) { mem ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = HudSurface,
                        border = BorderStroke(1.dp, HudBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(mem.label.uppercase(), style = MaterialTheme.typography.labelSmall, color = ArcCyan)
                                Text(mem.value, fontFamily = DevanagariFamily, fontSize = 14.sp, color = TextPrimary)
                            }
                            IconButton(onClick = { onDeleteMemory(mem.id) }) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete memory",
                                    tint = TextMuted,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Local Reminders
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Alarm, contentDescription = null, tint = SignalEmerald, modifier = Modifier.size(18.dp))
                    Text(
                        text = "LOCAL REMINDERS (${reminders.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = SignalEmerald
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = reminderInput,
                        onValueChange = { reminderInput = it },
                        placeholder = {
                            Text("Reminder title...", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = HudSurface,
                            unfocusedContainerColor = HudSurface,
                            focusedBorderColor = SignalEmerald,
                            unfocusedBorderColor = HudBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("reminder_title_input")
                    )
                    OutlinedTextField(
                        value = reminderMinutes,
                        onValueChange = { reminderMinutes = it.filter { c -> c.isDigit() }.take(3) },
                        label = { Text("Min", style = MaterialTheme.typography.labelSmall) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = HudSurface,
                            unfocusedContainerColor = HudSurface,
                            focusedBorderColor = SignalEmerald,
                            unfocusedBorderColor = HudBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier.width(72.dp)
                    )
                    Surface(
                        onClick = {
                            if (reminderInput.isNotBlank()) {
                                onAddReminder(reminderInput, reminderMinutes.toIntOrNull() ?: 10)
                                reminderInput = ""
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = SignalEmerald,
                        modifier = Modifier
                            .size(52.dp)
                            .testTag("add_reminder_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add reminder", tint = TextOnCyan)
                        }
                    }
                }
            }

            if (reminders.isEmpty()) {
                item {
                    EmptyVaultCard("No active reminders. Try saying \"Remind me to drink water in 15 minutes\".")
                }
            } else {
                items(reminders, key = { "rem_${it.id}" }) { rem ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = HudSurface,
                        border = BorderStroke(1.dp, HudBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { onToggleReminder(rem.id, !rem.completed) }) {
                                Icon(
                                    imageVector = if (rem.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = if (rem.completed) "Mark incomplete" else "Mark done",
                                    tint = if (rem.completed) SignalEmerald else TextSecondary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = rem.title,
                                    fontFamily = DevanagariFamily,
                                    fontSize = 14.sp,
                                    color = if (rem.completed) TextMuted else TextPrimary,
                                    textDecoration = if (rem.completed) TextDecoration.LineThrough else null
                                )
                                Text(
                                    text = timeFmt.format(Date(rem.triggerAtMillis)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                            IconButton(onClick = { onDeleteReminder(rem.id) }) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete reminder",
                                    tint = TextMuted,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Local Command Audit Log
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.History, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
                        Text(
                            text = "LOCAL AUDIT LOG (${logs.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                    }
                    if (logs.isNotEmpty()) {
                        TextButton(
                            onClick = onClearLogs,
                            modifier = Modifier.testTag("clear_logs_button")
                        ) {
                            Text("Clear", color = SignalCrimson, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            if (logs.isEmpty()) {
                item {
                    EmptyVaultCard("Your command history stays 100% locally on this device.")
                }
            } else {
                items(logs.take(15), key = { "log_${it.id}" }) { entry ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = HudSurface,
                        border = BorderStroke(
                            1.dp,
                            if (entry.isPrivacyBlocked) SignalCrimson.copy(alpha = 0.6f) else HudBorder
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (entry.isPrivacyBlocked) {
                                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = SignalCrimson, modifier = Modifier.size(14.dp))
                                    }
                                    Text(
                                        text = entry.category,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (entry.isPrivacyBlocked) SignalCrimson else ArcCyan
                                    )
                                }
                                Text(
                                    text = timeFmt.format(Date(entry.timestamp)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = entry.inputText,
                                fontFamily = DevanagariFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = entry.responseText,
                                fontFamily = DevanagariFamily,
                                fontSize = 12.sp,
                                color = TextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun EmptyVaultCard(text: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = HudSurface,
        border = BorderStroke(1.dp, HudBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = TextMuted,
            modifier = Modifier.padding(14.dp)
        )
    }
}
