package com.example.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.maya.MayaViewModel
import com.example.maya.model.MayaTab
import com.example.ui.screens.BrainScreen
import com.example.ui.screens.ControlsScreen
import com.example.ui.screens.CoreScreen
import com.example.ui.screens.ShieldScreen
import com.example.ui.theme.ArcBlue
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.HudBorder
import com.example.ui.theme.HudSurface
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OrbitronFamily
import com.example.ui.theme.SignalCrimson
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextOnCyan
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun MayaApp(viewModel: MayaViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val rmsLevel by viewModel.rmsLevel.collectAsStateWithLifecycle()
    val memories by viewModel.memories.collectAsStateWithLifecycle()
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()
    val logs by viewModel.logs.collectAsStateWithLifecycle()

    // Refresh permissions & installed apps whenever user returns from Settings
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshSystemState()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Back navigation returns secondary tabs to Core first
    BackHandler(enabled = uiState.currentTab != MayaTab.CORE) {
        viewModel.selectTab(MayaTab.CORE)
    }

    // Compose runtime permission launcher
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshSystemState()
    }

    val requestCorePermissions = {
        val perms = buildList {
            add(Manifest.permission.RECORD_AUDIO)
            add(Manifest.permission.READ_CONTACTS)
            add(Manifest.permission.CALL_PHONE)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        permissionLauncher.launch(perms.toTypedArray())
    }

    val handleOrbClick = {
        if (uiState.micEnabled && !uiState.permissions.microphoneGranted) {
            permissionLauncher.launch(arrayOf(Manifest.permission.RECORD_AUDIO))
        } else {
            viewModel.triggerMicListening()
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        val useRail = maxWidth >= 700.dp

        // Subtle Futuristic Arc-Reactor Background Atmosphere & HUD Grid
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ArcBlue.copy(alpha = 0.14f),
                        ArcCyan.copy(alpha = 0.04f),
                        ObsidianVoid
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.24f),
                    radius = size.maxDimension * 0.65f
                )
            )
            // Subtle precision HUD grid lines
            val step = 52.dp.toPx()
            val gridColor = HudBorder.copy(alpha = 0.14f)
            var x = 0f
            while (x < size.width) {
                drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                x += step
            }
            var y = 0f
            while (y < size.height) {
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                y += step
            }
        }

        if (useRail) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                NavigationRail(
                    containerColor = ObsidianDeep.copy(alpha = 0.94f),
                    modifier = Modifier.fillMaxHeight()
                ) {
                    MayaTab.entries.forEach { tab ->
                        val selected = uiState.currentTab == tab
                        NavigationRailItem(
                            selected = selected,
                            onClick = { viewModel.selectTab(tab) },
                            icon = {
                                Icon(
                                    imageVector = tabIcon(tab, selected),
                                    contentDescription = tab.label
                                )
                            },
                            label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = TextOnCyan,
                                selectedTextColor = ArcCyan,
                                indicatorColor = ArcCyan,
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextMuted
                            ),
                            modifier = Modifier.testTag("nav_rail_${tab.name.lowercase()}")
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    MayaHudTopBar(
                        micEnabled = uiState.micEnabled,
                        accessibilityActive = uiState.permissions.accessibilityEnabled
                    )
                    MayaTabContent(
                        uiState = uiState,
                        rmsLevel = rmsLevel,
                        memories = memories,
                        reminders = reminders,
                        logs = logs,
                        viewModel = viewModel,
                        onOrbClick = handleOrbClick,
                        onRequestPermissions = requestCorePermissions,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        } else {
            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                topBar = {
                    Box(modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
                        MayaHudTopBar(
                            micEnabled = uiState.micEnabled,
                            accessibilityActive = uiState.permissions.accessibilityEnabled
                        )
                    }
                },
                bottomBar = {
                    NavigationBar(
                        containerColor = HudSurface.copy(alpha = 0.96f),
                        windowInsets = WindowInsets.navigationBars,
                        tonalElevation = 0.dp
                    ) {
                        MayaTab.entries.forEach { tab ->
                            val selected = uiState.currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = TextOnCyan,
                                    selectedTextColor = ArcCyan,
                                    indicatorColor = ArcCyan,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextMuted
                                ),
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            ) { innerPadding ->
                MayaTabContent(
                    uiState = uiState,
                    rmsLevel = rmsLevel,
                    memories = memories,
                    reminders = reminders,
                    logs = logs,
                    viewModel = viewModel,
                    onOrbClick = handleOrbClick,
                    onRequestPermissions = requestCorePermissions,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                )
            }
        }
    }
}

@Composable
private fun MayaHudTopBar(
    micEnabled: Boolean,
    accessibilityActive: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                text = "MAYA AI",
                fontFamily = OrbitronFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                letterSpacing = 2.4.sp,
                color = ArcCyan
            )
            Text(
                text = "PRIVACY-FIRST VOICE CORE",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatusDotLabel(
                label = if (accessibilityActive) "ACC ON" else "ACC OFF",
                color = if (accessibilityActive) SignalEmerald else TextMuted
            )
            StatusDotLabel(
                label = if (micEnabled) "READY" else "MUTED",
                color = if (micEnabled) SignalEmerald else SignalCrimson
            )
        }
    }
}

@Composable
private fun StatusDotLabel(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .background(color, CircleShape)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color
        )
    }
}

@Composable
private fun MayaTabContent(
    uiState: com.example.maya.MayaUiState,
    rmsLevel: Float,
    memories: List<com.example.maya.data.MemoryEntity>,
    reminders: List<com.example.maya.data.ReminderEntity>,
    logs: List<com.example.maya.data.CommandLogEntity>,
    viewModel: MayaViewModel,
    onOrbClick: () -> Unit,
    onRequestPermissions: () -> Unit,
    modifier: Modifier = Modifier
) {
    when (uiState.currentTab) {
        MayaTab.CORE -> CoreScreen(
            uiState = uiState,
            rmsLevel = rmsLevel,
            onOrbClick = onOrbClick,
            onToggleMic = viewModel::toggleMicMaster,
            onSubmitCommand = { viewModel.handleVoiceOrTextInput(it) },
            onConfirmAction = viewModel::confirmPendingAction,
            onDismissConfirm = viewModel::dismissPendingConfirmation,
            onClearBanner = viewModel::clearStatusBanner,
            modifier = modifier
        )

        MayaTab.CONTROLS -> ControlsScreen(
            uiState = uiState,
            onRunCommand = { cmd ->
                viewModel.selectTab(MayaTab.CORE)
                viewModel.handleVoiceOrTextInput(cmd)
            },
            onToggleFlashlight = viewModel::toggleFlashlightManual,
            onVolumeChange = viewModel::setVolumeManual,
            onBrightnessChange = viewModel::setBrightnessManual,
            onOpenSettings = viewModel::openSettingsTarget,
            onLaunchApp = viewModel::launchInstalledApp,
            modifier = modifier
        )

        MayaTab.BRAIN -> BrainScreen(
            uiState = uiState,
            memories = memories,
            reminders = reminders,
            logs = logs,
            onSubmitPrompt = { prompt ->
                viewModel.selectTab(MayaTab.CORE)
                viewModel.handleVoiceOrTextInput(prompt)
            },
            onAddMemory = viewModel::addManualMemory,
            onDeleteMemory = viewModel::deleteMemory,
            onAddReminder = viewModel::addManualReminder,
            onToggleReminder = viewModel::toggleReminder,
            onDeleteReminder = viewModel::deleteReminder,
            onClearLogs = viewModel::clearLogs,
            modifier = modifier
        )

        MayaTab.SHIELD -> ShieldScreen(
            uiState = uiState,
            onToggleMic = viewModel::toggleMicMaster,
            onToggleWakeWord = viewModel::toggleWakeWordService,
            onToggleConfirmSensitive = viewModel::setConfirmSensitiveActions,
            onSelectLanguage = viewModel::setVoiceLanguage,
            onVoiceTuningChange = viewModel::setVoiceTuning,
            onTestVoice = viewModel::testFemaleHindiVoice,
            onRequestRuntimePermissions = onRequestPermissions,
            onOpenSettings = viewModel::openSettingsTarget,
            modifier = modifier
        )
    }
}

private fun tabIcon(tab: MayaTab, selected: Boolean) = when (tab) {
    MayaTab.CORE -> if (selected) Icons.Rounded.Dashboard else Icons.Outlined.Dashboard
    MayaTab.CONTROLS -> if (selected) Icons.Rounded.Tune else Icons.Outlined.Tune
    MayaTab.BRAIN -> if (selected) Icons.Rounded.Psychology else Icons.Outlined.Psychology
    MayaTab.SHIELD -> if (selected) Icons.Rounded.Shield else Icons.Outlined.Shield
}
