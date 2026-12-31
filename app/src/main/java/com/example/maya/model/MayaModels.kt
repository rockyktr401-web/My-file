package com.example.maya.model

enum class AssistantPhase {
    STANDBY,
    LISTENING,
    THINKING,
    SPEAKING,
    MIC_OFF
}

enum class VoiceLanguage(val label: String, val bcp47: String) {
    AUTO_HI_EN("Auto (Hi / En)", "hi-IN"),
    HINDI("हिंदी (hi-IN)", "hi-IN"),
    ENGLISH_IN("English (en-IN)", "en-IN")
}

enum class MayaTab(val label: String) {
    CORE("Core"),
    CONTROLS("Controls"),
    BRAIN("Brain"),
    SHIELD("Privacy")
}

enum class SettingsTarget {
    GENERAL,
    WIFI_PANEL,
    BLUETOOTH,
    DISPLAY,
    SOUND,
    ACCESSIBILITY,
    APP_INFO,
    WRITE_SETTINGS
}

sealed interface MayaCommand {
    data object WakeGreeting : MayaCommand
    data class OpenApp(val appQuery: String, val searchQuery: String? = null) : MayaCommand
    data class MakeCall(val targetQuery: String) : MayaCommand
    data class PrepareWhatsApp(val recipientQuery: String, val message: String) : MayaCommand
    data class PlayMusic(val query: String, val preferYouTube: Boolean = false) : MayaCommand
    data class WebSearch(val query: String, val openChrome: Boolean = false) : MayaCommand
    data class Scroll(val down: Boolean) : MayaCommand
    data object GoBack : MayaCommand
    data object GoHome : MayaCommand
    data object LockPhone : MayaCommand
    data class Flashlight(val enable: Boolean) : MayaCommand
    data class SetVolume(val percent: Int? = null, val delta: Int = 0, val mute: Boolean = false) : MayaCommand
    data class SetBrightness(val percent: Int? = null, val delta: Int = 0) : MayaCommand
    data class OpenSettings(val target: SettingsTarget) : MayaCommand
    data class SetAlarm(val hour: Int, val minute: Int, val label: String) : MayaCommand
    data class SetReminder(val title: String, val delayMinutes: Int) : MayaCommand
    data class Translate(val text: String, val targetLanguage: String) : MayaCommand
    data class SaveMemoryProposal(val key: String, val value: String) : MayaCommand
    data class AskAi(val query: String) : MayaCommand
    data class PrivacyBlocked(val reasonHi: String, val reasonEn: String) : MayaCommand
    data object StopSpeaking : MayaCommand
}

enum class ConfirmationKind {
    CALL,
    WHATSAPP_MESSAGE,
    LOCK_DEVICE,
    SAVE_MEMORY,
    OPEN_SPECIAL_PERMISSION
}

data class PendingConfirmation(
    val id: Long = System.currentTimeMillis(),
    val kind: ConfirmationKind,
    val title: String,
    val summary: String,
    val payloadPrimary: String = "",
    val payloadSecondary: String = "",
    val requiresPermissionHint: String? = null
)

data class CommandExecutionResult(
    val spokenText: String,
    val displayText: String,
    val success: Boolean,
    val isAiSample: Boolean = false,
    val isPrivacyBlocked: Boolean = false,
    val confirmation: PendingConfirmation? = null,
    val categoryTag: String = "SYSTEM"
)

data class InstalledAppInfo(
    val appName: String,
    val packageName: String
)

data class PermissionStatusSnapshot(
    val microphoneGranted: Boolean,
    val contactsGranted: Boolean,
    val callPhoneGranted: Boolean,
    val notificationsGranted: Boolean,
    val writeSettingsGranted: Boolean,
    val accessibilityEnabled: Boolean,
    val hasFlashlight: Boolean
)

data class QuickCommandSample(
    val id: String,
    val title: String,
    val commandText: String,
    val category: String,
    val isCompound: Boolean = false
)

data class AiBrainReply(
    val answerText: String,
    val spokenText: String,
    val isSampleMode: Boolean = true,
    val noticeText: String = "Cloud AI requires Firebase AI Logic (declined during setup). Showing local / sample response."
)
