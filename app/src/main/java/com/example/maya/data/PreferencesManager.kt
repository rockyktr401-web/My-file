package com.example.maya.data

import android.content.Context
import com.example.maya.model.VoiceLanguage

class PreferencesManager(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var micEnabled: Boolean
        get() = prefs.getBoolean(KEY_MIC_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_MIC_ENABLED, value).apply()

    var wakeWordEnabled: Boolean
        get() = prefs.getBoolean(KEY_WAKE_WORD_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_WAKE_WORD_ENABLED, value).apply()

    var confirmSensitiveActions: Boolean
        get() = prefs.getBoolean(KEY_CONFIRM_SENSITIVE, true)
        set(value) = prefs.edit().putBoolean(KEY_CONFIRM_SENSITIVE, value).apply()

    var voiceLanguage: VoiceLanguage
        get() {
            val saved = prefs.getString(KEY_LANGUAGE, VoiceLanguage.AUTO_HI_EN.name)
            return VoiceLanguage.entries.firstOrNull { it.name == saved } ?: VoiceLanguage.AUTO_HI_EN
        }
        set(value) = prefs.edit().putString(KEY_LANGUAGE, value.name).apply()

    var voiceRate: Float
        get() = prefs.getFloat(KEY_VOICE_RATE, 1.02f)
        set(value) = prefs.edit().putFloat(KEY_VOICE_RATE, value).apply()

    var voicePitch: Float
        get() = prefs.getFloat(KEY_VOICE_PITCH, 1.08f)
        set(value) = prefs.edit().putFloat(KEY_VOICE_PITCH, value).apply()

    companion object {
        private const val PREFS_NAME = "maya_local_prefs"
        private const val KEY_MIC_ENABLED = "mic_enabled"
        private const val KEY_WAKE_WORD_ENABLED = "wake_word_enabled"
        private const val KEY_CONFIRM_SENSITIVE = "confirm_sensitive"
        private const val KEY_LANGUAGE = "voice_language"
        private const val KEY_VOICE_RATE = "voice_rate"
        private const val KEY_VOICE_PITCH = "voice_pitch"
    }
}
