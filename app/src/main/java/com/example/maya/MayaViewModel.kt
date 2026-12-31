package com.example.maya

import android.app.Application
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.maya.accessibility.MayaAccessibilityService
import com.example.maya.ai.AiRepository
import com.example.maya.ai.LocalPlaceholderAiRepository
import com.example.maya.command.CommandParser
import com.example.maya.data.CommandLogEntity
import com.example.maya.data.MayaDatabase
import com.example.maya.data.MayaRepository
import com.example.maya.data.MemoryEntity
import com.example.maya.data.PreferencesManager
import com.example.maya.data.ReminderEntity
import com.example.maya.device.DeviceController
import com.example.maya.model.AssistantPhase
import com.example.maya.model.ConfirmationKind
import com.example.maya.model.InstalledAppInfo
import com.example.maya.model.MayaCommand
import com.example.maya.model.MayaTab
import com.example.maya.model.PendingConfirmation
import com.example.maya.model.PermissionStatusSnapshot
import com.example.maya.model.SettingsTarget
import com.example.maya.model.VoiceLanguage
import com.example.maya.voice.VoiceEngine
import com.example.maya.voice.WakeWordService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class MayaUiState(
    val currentTab: MayaTab = MayaTab.CORE,
    val phase: AssistantPhase = AssistantPhase.STANDBY,
    val micEnabled: Boolean = true,
    val wakeWordEnabled: Boolean = false,
    val wakeServiceRunning: Boolean = false,
    val confirmSensitiveActions: Boolean = true,
    val voiceLanguage: VoiceLanguage = VoiceLanguage.AUTO_HI_EN,
    val voiceRate: Float = 1.02f,
    val voicePitch: Float = 1.08f,
    val activeVoiceName: String = "Hindi Female (hi-IN)",
    val speechAvailable: Boolean = true,
    val transcript: String = "",
    val partialTranscript: String = "",
    val responseText: String = "नमस्ते बॉस! \"Hello Maya\" कहें या नीचे माइक टैप करें।",
    val responseCategory: String = "READY",
    val isAiSampleResponse: Boolean = false,
    val isPrivacyBlockedAlert: Boolean = false,
    val lastExecutionSteps: List<String> = emptyList(),
    val statusBanner: String? = null,
    val pendingConfirmation: PendingConfirmation? = null,
    val flashlightOn: Boolean = false,
    val volumePercent: Int = 60,
    val brightnessPercent: Int = 55,
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val permissions: PermissionStatusSnapshot = PermissionStatusSnapshot(
        microphoneGranted = false,
        contactsGranted = false,
        callPhoneGranted = false,
        notificationsGranted = false,
        writeSettingsGranted = false,
        accessibilityEnabled = false,
        hasFlashlight = false
    ),
    val aiNoticeText: String = ""
)

class MayaViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = PreferencesManager(application)
    private val deviceController = DeviceController(application)
    private val aiRepository: AiRepository = LocalPlaceholderAiRepository()
    private val repository = MayaRepository(MayaDatabase.getInstance(application).mayaDao())

    private val _uiState = MutableStateFlow(
        MayaUiState(
            micEnabled = prefs.micEnabled,
            wakeWordEnabled = prefs.wakeWordEnabled,
            confirmSensitiveActions = prefs.confirmSensitiveActions,
            voiceLanguage = prefs.voiceLanguage,
            voiceRate = prefs.voiceRate,
            voicePitch = prefs.voicePitch,
            phase = if (prefs.micEnabled) AssistantPhase.STANDBY else AssistantPhase.MIC_OFF,
            volumePercent = deviceController.getVolumePercent(),
            brightnessPercent = deviceController.getBrightnessPercent(),
            permissions = deviceController.getPermissionSnapshot(),
            aiNoticeText = aiRepository.statusNotice
        )
    )
    val uiState: StateFlow<MayaUiState> = _uiState.asStateFlow()

    val memories: StateFlow<List<MemoryEntity>> = repository.memories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val reminders: StateFlow<List<ReminderEntity>> = repository.reminders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val logs: StateFlow<List<CommandLogEntity>> = repository.logs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val voiceEngine = VoiceEngine(
        context = application,
        onResult = { heard -> handleVoiceOrTextInput(heard, fromWakeService = false) },
        onPartial = { partial ->
            _uiState.update { it.copy(partialTranscript = partial) }
        },
        onListeningChanged = { listening ->
            _uiState.update { state ->
                val nextPhase = when {
                    !state.micEnabled -> AssistantPhase.MIC_OFF
                    listening -> AssistantPhase.LISTENING
                    state.phase == AssistantPhase.LISTENING -> AssistantPhase.STANDBY
                    else -> state.phase
                }
                state.copy(
                    phase = nextPhase,
                    partialTranscript = if (!listening) "" else state.partialTranscript
                )
            }
        },
        onSpeakingChanged = { speaking ->
            _uiState.update { state ->
                val nextPhase = when {
                    !state.micEnabled -> AssistantPhase.MIC_OFF
                    speaking -> AssistantPhase.SPEAKING
                    state.phase == AssistantPhase.SPEAKING -> AssistantPhase.STANDBY
                    else -> state.phase
                }
                state.copy(phase = nextPhase)
            }
        },
        onError = { errMsg ->
            _uiState.update { state ->
                state.copy(
                    phase = if (state.micEnabled) AssistantPhase.STANDBY else AssistantPhase.MIC_OFF,
                    statusBanner = errMsg,
                    partialTranscript = ""
                )
            }
        }
    )

    val rmsLevel: StateFlow<Float> = voiceEngine.rmsLevel

    init {
        voiceEngine.updateVoiceTuning(prefs.voiceRate, prefs.voicePitch)

        viewModelScope.launch {
            voiceEngine.activeVoiceName.collect { name ->
                _uiState.update { it.copy(activeVoiceName = name) }
            }
        }
        viewModelScope.launch {
            voiceEngine.isSpeechAvailable.collect { available ->
                _uiState.update { it.copy(speechAvailable = available) }
            }
        }
        viewModelScope.launch {
            WakeWordService.isRunning.collect { running ->
                _uiState.update { it.copy(wakeServiceRunning = running) }
            }
        }
        viewModelScope.launch {
            MayaAccessibilityService.isConnected.collect { connected ->
                _uiState.update {
                    it.copy(permissions = it.permissions.copy(accessibilityEnabled = connected))
                }
            }
        }

        refreshSystemState()
    }

    fun selectTab(tab: MayaTab) {
        _uiState.update { it.copy(currentTab = tab) }
        if (tab == MayaTab.SHIELD || tab == MayaTab.CONTROLS) {
            refreshSystemState()
        }
    }

    fun refreshSystemState() {
        viewModelScope.launch {
            val apps = withContext(Dispatchers.IO) { deviceController.discoverInstalledApps() }
            _uiState.update {
                it.copy(
                    volumePercent = deviceController.getVolumePercent(),
                    brightnessPercent = deviceController.getBrightnessPercent(),
                    permissions = deviceController.getPermissionSnapshot(),
                    installedApps = apps
                )
            }
        }
    }

    fun onWakeIntentReceived(wakeText: String) {
        if (!_uiState.value.micEnabled) return
        vibratePulse()
        voiceEngine.playWakeChime()
        handleVoiceOrTextInput(wakeText, fromWakeService = true)
    }

    fun triggerMicListening() {
        val state = _uiState.value
        if (!state.micEnabled) {
            _uiState.update {
                it.copy(statusBanner = "Microphone is OFF. Enable Mic switch first.")
            }
            return
        }
        if (state.phase == AssistantPhase.LISTENING) {
            voiceEngine.stopListening()
            return
        }
        if (state.phase == AssistantPhase.SPEAKING) {
            voiceEngine.stopSpeaking()
        }
        vibratePulse()
        _uiState.update { it.copy(statusBanner = null, isPrivacyBlockedAlert = false) }
        voiceEngine.startListening(state.voiceLanguage)
    }

    fun toggleMicMaster(enabled: Boolean) {
        prefs.micEnabled = enabled
        if (!enabled) {
            voiceEngine.stopListening()
            voiceEngine.stopSpeaking()
            if (WakeWordService.isRunning.value) {
                WakeWordService.stop(getApplication())
            }
            prefs.wakeWordEnabled = false
            _uiState.update {
                it.copy(
                    micEnabled = false,
                    wakeWordEnabled = false,
                    phase = AssistantPhase.MIC_OFF,
                    statusBanner = "Microphone kill switch active — zero listening."
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    micEnabled = true,
                    phase = AssistantPhase.STANDBY,
                    statusBanner = "Microphone enabled. Say \"Hello Maya\" or tap the orb."
                )
            }
        }
    }

    fun toggleWakeWordService(enabled: Boolean) {
        if (enabled && !_uiState.value.micEnabled) {
            _uiState.update {
                it.copy(statusBanner = "Turn Microphone ON before enabling wake word.")
            }
            return
        }
        val perms = deviceController.getPermissionSnapshot()
        if (enabled && !perms.microphoneGranted) {
            _uiState.update {
                it.copy(statusBanner = "Grant Microphone permission first in Privacy tab.")
            }
            return
        }
        prefs.wakeWordEnabled = enabled
        _uiState.update { it.copy(wakeWordEnabled = enabled) }
        if (enabled) {
            WakeWordService.start(getApplication())
            _uiState.update {
                it.copy(statusBanner = "Background \"Hello Maya\" listener active (notification visible).")
            }
        } else {
            WakeWordService.stop(getApplication())
            _uiState.update {
                it.copy(statusBanner = "Background wake word listener stopped.")
            }
        }
    }

    fun setVoiceLanguage(language: VoiceLanguage) {
        prefs.voiceLanguage = language
        _uiState.update { it.copy(voiceLanguage = language) }
    }

    fun setVoiceTuning(rate: Float, pitch: Float) {
        prefs.voiceRate = rate
        prefs.voicePitch = pitch
        voiceEngine.updateVoiceTuning(rate, pitch)
        _uiState.update { it.copy(voiceRate = rate, voicePitch = pitch) }
    }

    fun setConfirmSensitiveActions(enabled: Boolean) {
        prefs.confirmSensitiveActions = enabled
        _uiState.update { it.copy(confirmSensitiveActions = enabled) }
    }

    fun testFemaleHindiVoice() {
        val greeting = "जी बॉस, बताइए क्या करना है? मैं माया ए आई हूँ।"
        _uiState.update {
            it.copy(
                responseText = greeting,
                responseCategory = "VOICE CHECK",
                isAiSampleResponse = false,
                isPrivacyBlockedAlert = false
            )
        }
        voiceEngine.speak(greeting)
    }

    fun handleVoiceOrTextInput(rawText: String, fromWakeService: Boolean = false) {
        val cleaned = rawText.trim()
        if (cleaned.isEmpty()) return

        _uiState.update {
            it.copy(
                transcript = cleaned,
                partialTranscript = "",
                phase = AssistantPhase.THINKING,
                statusBanner = null,
                isPrivacyBlockedAlert = false,
                isAiSampleResponse = false,
                lastExecutionSteps = emptyList()
            )
        }

        viewModelScope.launch {
            delay(220L) // Brief visual thinking beat for HUD feedback
            val commands = CommandParser.parse(cleaned)
            val stepNotes = mutableListOf<String>()
            val displayLines = mutableListOf<String>()
            var spokenSummary = ""
            var anySuccess = true
            var isSample = false
            var isBlocked = false
            var pendingConfirm: PendingConfirmation? = null
            var category = "COMMAND"

            for ((index, cmd) in commands.withIndex()) {
                val prefix = if (commands.size > 1) "Step ${index + 1}: " else ""
                when (cmd) {
                    is MayaCommand.PrivacyBlocked -> {
                        isBlocked = true
                        anySuccess = false
                        category = "PRIVACY BLOCKED"
                        displayLines.add(cmd.reasonHi + "\n" + cmd.reasonEn)
                        spokenSummary = cmd.reasonHi
                        stepNotes.add("${prefix}Blocked by Privacy Shield")
                    }

                    MayaCommand.WakeGreeting -> {
                        category = "WAKE WORD"
                        val reply = "जी बॉस, बताइए क्या करना है?"
                        displayLines.add(reply)
                        spokenSummary = reply
                        stepNotes.add("${prefix}Wake word acknowledged")
                        if (fromWakeService && _uiState.value.micEnabled) {
                            viewModelScope.launch {
                                delay(1600L)
                                if (_uiState.value.micEnabled && _uiState.value.phase != AssistantPhase.LISTENING) {
                                    voiceEngine.startListening(_uiState.value.voiceLanguage)
                                }
                            }
                        }
                    }

                    MayaCommand.StopSpeaking -> {
                        voiceEngine.stopSpeaking()
                        category = "VOICE"
                        displayLines.add("ठीक है बॉस, रुक गई।")
                        spokenSummary = ""
                    }

                    is MayaCommand.Flashlight -> {
                        category = "HARDWARE"
                        val ok = deviceController.setTorch(cmd.enable)
                        if (ok) {
                            _uiState.update { it.copy(flashlightOn = cmd.enable) }
                            val msg = if (cmd.enable) "टॉर्च चालू कर दी है बॉस।" else "टॉर्च बंद कर दी है बॉस।"
                            displayLines.add(msg)
                            spokenSummary = msg
                            stepNotes.add("${prefix}Flashlight ${if (cmd.enable) "ON" else "OFF"}")
                        } else {
                            anySuccess = false
                            val msg = "इस डिवाइस/एम्युलेटर में फ्लैशलाइट हार्डवेयर उपलब्ध नहीं है।"
                            displayLines.add(msg)
                            spokenSummary = msg
                            stepNotes.add("${prefix}Flashlight unavailable")
                        }
                    }

                    is MayaCommand.SetVolume -> {
                        category = "AUDIO"
                        val newPct = when {
                            cmd.mute -> deviceController.muteMediaVolume()
                            cmd.percent != null -> deviceController.setVolumePercent(cmd.percent)
                            else -> deviceController.adjustVolume(cmd.delta)
                        }
                        _uiState.update { it.copy(volumePercent = newPct) }
                        val msg = if (cmd.mute) "मीडिया वॉल्यूम म्यूट कर दिया गया है।" else "वॉल्यूम $newPct% कर दिया है बॉस।"
                        displayLines.add(msg)
                        spokenSummary = msg
                        stepNotes.add("${prefix}Volume → $newPct%")
                    }

                    is MayaCommand.SetBrightness -> {
                        category = "DISPLAY"
                        val target = cmd.percent ?: (deviceController.getBrightnessPercent() + cmd.delta).coerceIn(5, 100)
                        if (deviceController.setBrightnessPercent(target)) {
                            _uiState.update { it.copy(brightnessPercent = target) }
                            val msg = "फोन की ब्राइटनेस $target% कर दी है बॉस।"
                            displayLines.add(msg)
                            spokenSummary = msg
                            stepNotes.add("${prefix}Brightness → $target%")
                        } else {
                            pendingConfirm = PendingConfirmation(
                                kind = ConfirmationKind.OPEN_SPECIAL_PERMISSION,
                                title = "Allow Brightness Control",
                                summary = "Android requires \"Modify System Settings\" permission to change screen brightness to $target%.",
                                payloadPrimary = SettingsTarget.WRITE_SETTINGS.name
                            )
                            val msg = "ब्राइटनेस $target% करने के लिए 'Modify System Settings' परमिशन चालू करें।"
                            displayLines.add(msg)
                            spokenSummary = msg
                            stepNotes.add("${prefix}Needs WRITE_SETTINGS permission")
                        }
                    }

                    is MayaCommand.OpenApp -> {
                        category = "APP LAUNCH"
                        val (ok, label) = deviceController.openAppByQuery(cmd.appQuery)
                        if (ok) {
                            val msg = "$label खोल रही हूँ बॉस।"
                            displayLines.add(msg)
                            spokenSummary = msg
                            stepNotes.add("${prefix}Opened $label")
                        } else {
                            anySuccess = false
                            val msg = "बॉस, '$label' ऐप इस डिवाइस पर इंस्टॉल नहीं मिला।"
                            displayLines.add(msg)
                            spokenSummary = msg
                            stepNotes.add("${prefix}App not found: $label")
                        }
                    }

                    is MayaCommand.PlayMusic -> {
                        category = "MEDIA"
                        val ok = deviceController.playMusicOrYouTube(cmd.query, cmd.preferYouTube)
                        val where = if (cmd.preferYouTube) "YouTube" else "Music / YouTube"
                        val msg = if (ok) "$where पर '${cmd.query}' चला रही हूँ बॉस।" else "मीडिया प्लेयर नहीं खुल पाया।"
                        displayLines.add(msg)
                        spokenSummary = msg
                        stepNotes.add("${prefix}Play '${cmd.query}' on $where")
                    }

                    is MayaCommand.WebSearch -> {
                        category = "WEB SEARCH"
                        val ok = deviceController.webSearch(cmd.query, cmd.openChrome)
                        val target = if (cmd.openChrome) "Chrome" else "Browser"
                        val msg = if (ok) "$target में '${cmd.query}' सर्च कर रही हूँ बॉस।" else "ब्राउज़र नहीं खुल पाया।"
                        displayLines.add(msg)
                        spokenSummary = msg
                        stepNotes.add("${prefix}Search '${cmd.query}' in $target")
                    }

                    is MayaCommand.MakeCall -> {
                        category = "CALL"
                        val (resolvedName, number) = deviceController.findContactNumber(cmd.targetQuery)
                        val label = if (number != null) "$resolvedName ($number)" else resolvedName
                        if (_uiState.value.confirmSensitiveActions) {
                            pendingConfirm = PendingConfirmation(
                                kind = ConfirmationKind.CALL,
                                title = "Confirm Phone Call",
                                summary = if (number != null) {
                                    "Call $label?"
                                } else {
                                    "No saved number found for '$resolvedName' (check Contacts permission). Open Phone dialer?"
                                },
                                payloadPrimary = number ?: cmd.targetQuery
                            )
                            val msg = "बॉस, क्या मैं $resolvedName को कॉल करूँ? कृपया कन्फर्म करें।"
                            displayLines.add(msg)
                            spokenSummary = msg
                            stepNotes.add("${prefix}Awaiting call confirmation: $resolvedName")
                        } else {
                            val (ok, info) = deviceController.executeCall(number ?: cmd.targetQuery)
                            val msg = if (ok) "$info को कॉल लगा रही हूँ।" else "डायलर खोल दिया गया है।"
                            displayLines.add(msg)
                            spokenSummary = msg
                            stepNotes.add("${prefix}Dialed $info")
                        }
                    }

                    is MayaCommand.PrepareWhatsApp -> {
                        category = "WHATSAPP"
                        val msgPreview = cmd.message.ifBlank { "(Message will be typed inside WhatsApp)" }
                        if (_uiState.value.confirmSensitiveActions) {
                            pendingConfirm = PendingConfirmation(
                                kind = ConfirmationKind.WHATSAPP_MESSAGE,
                                title = "Confirm WhatsApp Message",
                                summary = "Open WhatsApp for ${cmd.recipientQuery}\nMessage: $msgPreview\n\nMaya never reads your WhatsApp chats.",
                                payloadPrimary = cmd.recipientQuery,
                                payloadSecondary = cmd.message
                            )
                            val msg = "बॉस, ${cmd.recipientQuery} के लिए WhatsApp मैसेज तैयार है। भेजने से पहले कन्फर्म करें।"
                            displayLines.add(msg)
                            spokenSummary = msg
                            stepNotes.add("${prefix}Awaiting WhatsApp confirmation")
                        } else {
                            val (ok, target) = deviceController.executeWhatsApp(cmd.recipientQuery, cmd.message)
                            val msg = if (ok) "$target के लिए WhatsApp खोल दिया है।" else "WhatsApp उपलब्ध नहीं है।"
                            displayLines.add(msg)
                            spokenSummary = msg
                            stepNotes.add("${prefix}Opened WhatsApp for $target")
                        }
                    }

                    is MayaCommand.Scroll -> {
                        category = "ACCESSIBILITY"
                        if (MayaAccessibilityService.instance != null) {
                            if (commands.size > 1) delay(900L) // Wait briefly after launching app
                            val ok = deviceController.performScroll(cmd.down)
                            val dir = if (cmd.down) "नीचे" else "ऊपर"
                            val msg = if (ok) "$dir स्क्रॉल कर दिया बॉस।" else "स्क्रॉल नहीं हो सका।"
                            displayLines.add(msg)
                            spokenSummary = msg
                            stepNotes.add("${prefix}Scrolled ${if (cmd.down) "down" else "up"}")
                        } else {
                            anySuccess = false
                            pendingConfirm = PendingConfirmation(
                                kind = ConfirmationKind.OPEN_SPECIAL_PERMISSION,
                                title = "Enable Voice Control Accessibility",
                                summary = "Required ONLY for Scroll, Back, Home & Lock. Screen text reading is permanently disabled (canRetrieveWindowContent=\"false\").",
                                payloadPrimary = SettingsTarget.ACCESSIBILITY.name
                            )
                            val msg = "स्क्रॉल करने के लिए Privacy टैब से Accessibility Service चालू करें।"
                            displayLines.add(msg)
                            spokenSummary = msg
                            stepNotes.add("${prefix}Accessibility Service not enabled")
                        }
                    }

                    MayaCommand.GoBack -> {
                        category = "ACCESSIBILITY"
                        if (deviceController.performBack()) {
                            displayLines.add("पीछे जा रही हूँ बॉस।")
                            spokenSummary = "पीछे जा रही हूँ बॉस।"
                            stepNotes.add("${prefix}Global Back")
                        } else {
                            anySuccess = false
                            displayLines.add("बैक एक्शन के लिए Accessibility Service चालू करें।")
                            spokenSummary = "इसके लिए Accessibility Service चालू करें।"
                            stepNotes.add("${prefix}Accessibility needed for Back")
                        }
                    }

                    MayaCommand.GoHome -> {
                        category = "ACCESSIBILITY"
                        if (deviceController.performHome()) {
                            displayLines.add("होम स्क्रीन पर जा रही हूँ बॉस।")
                            spokenSummary = "होम स्क्रीन पर जा रही हूँ बॉस।"
                            stepNotes.add("${prefix}Global Home")
                        } else {
                            anySuccess = false
                            displayLines.add("होम एक्शन के लिए Accessibility Service चालू करें।")
                            spokenSummary = "इसके लिए Accessibility Service चालू करें।"
                            stepNotes.add("${prefix}Accessibility needed for Home")
                        }
                    }

                    MayaCommand.LockPhone -> {
                        category = "SYSTEM"
                        if (MayaAccessibilityService.instance == null) {
                            anySuccess = false
                            pendingConfirm = PendingConfirmation(
                                kind = ConfirmationKind.OPEN_SPECIAL_PERMISSION,
                                title = "Enable Screen Lock Control",
                                summary = "Android permits locking via AccessibilityService (Android 9+). Window content reading remains strictly OFF.",
                                payloadPrimary = SettingsTarget.ACCESSIBILITY.name
                            )
                            val msg = "फोन लॉक करने के लिए Accessibility Service चालू करें।"
                            displayLines.add(msg)
                            spokenSummary = msg
                            stepNotes.add("${prefix}Accessibility needed for Lock")
                        } else if (_uiState.value.confirmSensitiveActions) {
                            pendingConfirm = PendingConfirmation(
                                kind = ConfirmationKind.LOCK_DEVICE,
                                title = "Confirm Device Lock",
                                summary = "Lock the phone screen now?"
                            )
                            val msg = "बॉस, क्या मैं फोन लॉक कर दूँ? कृपया कन्फर्म करें।"
                            displayLines.add(msg)
                            spokenSummary = msg
                            stepNotes.add("${prefix}Awaiting lock confirmation")
                        } else {
                            val ok = deviceController.performLockScreen()
                            displayLines.add(if (ok) "फोन लॉक कर रही हूँ।" else "Android ने लॉक करने की अनुमति नहीं दी।")
                            spokenSummary = if (ok) "फोन लॉक कर रही हूँ।" else "लॉक नहीं हो सका।"
                        }
                    }

                    is MayaCommand.OpenSettings -> {
                        category = "SETTINGS"
                        val ok = deviceController.openSettings(cmd.target)
                        val msg = when (cmd.target) {
                            SettingsTarget.WIFI_PANEL -> "Wi-Fi पैनल खोल रही हूँ बॉस (Android 10+ में यूज़र पुष्टि आवश्यक होती है)।"
                            SettingsTarget.BLUETOOTH -> "Bluetooth सेटिंग्स खोल रही हूँ बॉस।"
                            SettingsTarget.ACCESSIBILITY -> "Accessibility सेटिंग्स खोल रही हूँ।"
                            SettingsTarget.DISPLAY -> "Display सेटिंग्स खोल रही हूँ।"
                            SettingsTarget.SOUND -> "Sound सेटिंग्स खोल रही हूँ।"
                            else -> "फ़ोन सेटिंग्स खोल रही हूँ बॉस।"
                        }
                        displayLines.add(if (ok) msg else "सेटिंग्स नहीं खुल पाईं।")
                        spokenSummary = if (ok) msg else "सेटिंग्स नहीं खुल पाईं।"
                        stepNotes.add("${prefix}Opened ${cmd.target.name}")
                    }

                    is MayaCommand.SetAlarm -> {
                        category = "ALARM"
                        val timeStr = String.format(Locale.getDefault(), "%02d:%02d", cmd.hour, cmd.minute)
                        val ok = deviceController.setSystemAlarm(cmd.hour, cmd.minute, cmd.label)
                        val msg = if (ok) "$timeStr का अलार्म सेट कर रही हूँ बॉस।" else "अलार्म ऐप नहीं मिला।"
                        displayLines.add(msg)
                        spokenSummary = msg
                        stepNotes.add("${prefix}Alarm → $timeStr")
                    }

                    is MayaCommand.SetReminder -> {
                        category = "REMINDER"
                        val triggerAt = System.currentTimeMillis() + cmd.delayMinutes * 60_000L
                        val rowId = repository.addReminder(cmd.title, triggerAt)
                        deviceController.scheduleLocalReminder(rowId.toInt(), cmd.title, triggerAt)
                        val timeLabel = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(triggerAt))
                        val msg = "'${cmd.title}' के लिए $timeLabel (${cmd.delayMinutes} मिनट में) लोकल रिमाइंडर सेट कर दिया है बॉस।"
                        displayLines.add(msg)
                        spokenSummary = msg
                        stepNotes.add("${prefix}Reminder at $timeLabel")
                    }

                    is MayaCommand.Translate -> {
                        category = "TRANSLATE"
                        val reply = aiRepository.translate(cmd.text, cmd.targetLanguage)
                        isSample = reply.isSampleMode
                        displayLines.add(reply.answerText)
                        spokenSummary = reply.spokenText
                        stepNotes.add("${prefix}${if (reply.isSampleMode) "Sample translation" else "Local translation"}")
                    }

                    is MayaCommand.SaveMemoryProposal -> {
                        category = "MEMORY"
                        pendingConfirm = PendingConfirmation(
                            kind = ConfirmationKind.SAVE_MEMORY,
                            title = "Approve Local Memory",
                            summary = "Save this preference locally on your device?\n\"${cmd.value}\"\n\nMaya only remembers items you explicitly approve.",
                            payloadPrimary = cmd.key,
                            payloadSecondary = cmd.value
                        )
                        val msg = "बॉस, क्या मैं आपकी अनुमति से '${cmd.value}' को लोकल मेमोरी में सेव करूँ?"
                        displayLines.add(msg)
                        spokenSummary = msg
                        stepNotes.add("${prefix}Awaiting memory approval")
                    }

                    is MayaCommand.AskAi -> {
                        category = "AI BRAIN"
                        val memList = memories.first().map { "${it.label}: ${it.value}" }
                        val reply = aiRepository.ask(cmd.query, memList)
                        isSample = reply.isSampleMode
                        displayLines.add(reply.answerText)
                        spokenSummary = reply.spokenText
                        stepNotes.add("${prefix}${if (reply.isSampleMode) "Sample AI reply (Firebase declined)" else "Local AI reply"}")
                    }
                }
            }

            val finalDisplay = displayLines.joinToString("\n")
            val finalSpoken = if (commands.size > 1 && spokenSummary.isNotBlank()) {
                "${commands.size} कमांड पूरे हो रहे हैं। $spokenSummary"
            } else {
                spokenSummary
            }

            // Persist local audit log (never uploaded)
            repository.logCommand(
                inputText = cleaned,
                responseText = finalDisplay,
                category = category,
                success = anySuccess,
                isPrivacyBlocked = isBlocked
            )

            _uiState.update {
                it.copy(
                    responseText = finalDisplay,
                    responseCategory = category,
                    isAiSampleResponse = isSample,
                    isPrivacyBlockedAlert = isBlocked,
                    lastExecutionSteps = stepNotes,
                    pendingConfirmation = pendingConfirm,
                    phase = if (it.micEnabled) AssistantPhase.STANDBY else AssistantPhase.MIC_OFF
                )
            }

            if (finalSpoken.isNotBlank() && _uiState.value.micEnabled) {
                voiceEngine.speak(finalSpoken)
            }
        }
    }

    fun confirmPendingAction() {
        val pending = _uiState.value.pendingConfirmation ?: return
        _uiState.update { it.copy(pendingConfirmation = null) }

        viewModelScope.launch {
            when (pending.kind) {
                ConfirmationKind.CALL -> {
                    val (ok, info) = deviceController.executeCall(pending.payloadPrimary)
                    val msg = if (ok) "$info को कॉल लगा रही हूँ।" else "डायलर खोल दिया है।"
                    _uiState.update { it.copy(responseText = msg, responseCategory = "CALL") }
                    voiceEngine.speak(msg)
                }

                ConfirmationKind.WHATSAPP_MESSAGE -> {
                    val (ok, target) = deviceController.executeWhatsApp(
                        pending.payloadPrimary,
                        pending.payloadSecondary
                    )
                    val msg = if (ok) "$target के लिए WhatsApp खोल दिया है।" else "WhatsApp नहीं मिल सका।"
                    _uiState.update { it.copy(responseText = msg, responseCategory = "WHATSAPP") }
                    voiceEngine.speak(msg)
                }

                ConfirmationKind.LOCK_DEVICE -> {
                    val ok = deviceController.performLockScreen()
                    val msg = if (ok) "फोन लॉक कर दिया है बॉस।" else "लॉक करने की अनुमति नहीं मिली।"
                    _uiState.update { it.copy(responseText = msg, responseCategory = "SYSTEM") }
                }

                ConfirmationKind.SAVE_MEMORY -> {
                    repository.saveApprovedMemory(pending.payloadPrimary, pending.payloadSecondary)
                    val msg = "बॉस, आपकी अनुमति से यह जानकारी लोकल मेमोरी में सेव कर ली गई है।"
                    _uiState.update { it.copy(responseText = msg, responseCategory = "MEMORY SAVED") }
                    voiceEngine.speak(msg)
                }

                ConfirmationKind.OPEN_SPECIAL_PERMISSION -> {
                    val target = SettingsTarget.entries.firstOrNull { it.name == pending.payloadPrimary }
                        ?: SettingsTarget.ACCESSIBILITY
                    deviceController.openSettings(target)
                }
            }
        }
    }

    fun dismissPendingConfirmation() {
        _uiState.update {
            it.copy(
                pendingConfirmation = null,
                statusBanner = "Action cancelled by user."
            )
        }
    }

    fun toggleFlashlightManual() {
        val next = !_uiState.value.flashlightOn
        val ok = deviceController.setTorch(next)
        if (ok) {
            _uiState.update { it.copy(flashlightOn = next, statusBanner = "Flashlight ${if (next) "ON" else "OFF"}") }
        } else {
            _uiState.update { it.copy(statusBanner = "No camera flash hardware available on this device.") }
        }
    }

    fun setVolumeManual(percent: Int) {
        val actual = deviceController.setVolumePercent(percent)
        _uiState.update { it.copy(volumePercent = actual) }
    }

    fun setBrightnessManual(percent: Int) {
        if (deviceController.setBrightnessPercent(percent)) {
            _uiState.update { it.copy(brightnessPercent = percent) }
        } else {
            _uiState.update {
                it.copy(
                    pendingConfirmation = PendingConfirmation(
                        kind = ConfirmationKind.OPEN_SPECIAL_PERMISSION,
                        title = "Allow Brightness Control",
                        summary = "Grant \"Modify System Settings\" to let Maya adjust display brightness.",
                        payloadPrimary = SettingsTarget.WRITE_SETTINGS.name
                    )
                )
            }
        }
    }

    fun openSettingsTarget(target: SettingsTarget) {
        deviceController.openSettings(target)
    }

    fun launchInstalledApp(app: InstalledAppInfo) {
        val ok = deviceController.openAppByPackage(app.packageName)
        if (!ok) {
            _uiState.update { it.copy(statusBanner = "Unable to launch ${app.appName}") }
        }
    }

    fun addManualMemory(label: String, value: String) {
        if (value.isBlank()) return
        viewModelScope.launch {
            repository.saveApprovedMemory(label.ifBlank { "Preference" }, value.trim())
            _uiState.update { it.copy(statusBanner = "Approved memory saved locally.") }
        }
    }

    fun deleteMemory(id: Long) {
        viewModelScope.launch { repository.deleteMemory(id) }
    }

    fun addManualReminder(title: String, minutesAhead: Int) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val triggerAt = System.currentTimeMillis() + minutesAhead.coerceAtLeast(1) * 60_000L
            val id = repository.addReminder(title.trim(), triggerAt)
            deviceController.scheduleLocalReminder(id.toInt(), title.trim(), triggerAt)
            _uiState.update { it.copy(statusBanner = "Reminder scheduled in $minutesAhead min.") }
        }
    }

    fun toggleReminder(id: Long, completed: Boolean) {
        viewModelScope.launch { repository.toggleReminder(id, completed) }
    }

    fun deleteReminder(id: Long) {
        viewModelScope.launch { repository.deleteReminder(id) }
    }

    fun clearLogs() {
        viewModelScope.launch {
            repository.clearLogs()
            _uiState.update { it.copy(statusBanner = "Local command log cleared.") }
        }
    }

    fun clearStatusBanner() {
        _uiState.update { it.copy(statusBanner = null) }
    }

    private fun vibratePulse() {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getApplication<Application>().getSystemService(VibratorManager::class.java)
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getApplication<Application>().getSystemService(Vibrator::class.java)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(45L, VibrationEffect.DEFAULT_AMPLITUDE))
            }
        } catch (_: Exception) {
        }
    }

    override fun onCleared() {
        super.onCleared()
        voiceEngine.release()
    }
}
