package com.example.maya.command

import com.example.maya.model.MayaCommand
import com.example.maya.model.QuickCommandSample
import com.example.maya.model.SettingsTarget
import com.example.maya.privacy.PrivacyGuard
import java.util.Calendar

/**
 * Bilingual Hindi / Hinglish / English natural language command parser.
 * Splits compound commands in a single sentence and executes PrivacyGuard FIRST.
 */
object CommandParser {

    val wakePhrases = listOf(
        "hello maya", "hey maya", "hi maya", "ok maya",
        "हेलो माया", "हे माया", "हैलो माया", "माया सुनो"
    )

    val quickExampleCommands: List<QuickCommandSample> = listOf(
        QuickCommandSample(
            id = "ex1",
            title = "YouTube + Song",
            commandText = "Hello Maya, YouTube खोलो और अरिजीत सिंह का गाना बजाओ",
            category = "Media • Multi",
            isCompound = true
        ),
        QuickCommandSample(
            id = "ex2",
            title = "WhatsApp Message",
            commandText = "Hello Maya, WhatsApp खोलो और राहुल को मैसेज भेजो",
            category = "Messaging • Multi",
            isCompound = true
        ),
        QuickCommandSample(
            id = "ex3",
            title = "Chrome + Search",
            commandText = "Hello Maya, Chrome खोलो और BGMI सर्च करो",
            category = "Search • Multi",
            isCompound = true
        ),
        QuickCommandSample(
            id = "ex4",
            title = "Flashlight ON",
            commandText = "Hello Maya, टॉर्च चालू करो",
            category = "Hardware"
        ),
        QuickCommandSample(
            id = "ex5",
            title = "Brightness 50%",
            commandText = "Hello Maya, फोन की ब्राइटनेस 50% कर दो",
            category = "Display"
        ),
        QuickCommandSample(
            id = "ex6",
            title = "Lock Phone",
            commandText = "Hello Maya, फोन लॉक कर दो",
            category = "System"
        ),
        QuickCommandSample(
            id = "ex7",
            title = "Instagram + Scroll",
            commandText = "Hello Maya, Instagram खोलो और नीचे स्क्रॉल करो",
            category = "Accessibility • Multi",
            isCompound = true
        )
    )

    fun containsWakeWord(raw: String): Boolean {
        val lower = raw.lowercase().trim()
        return wakePhrases.any { lower.contains(it) }
    }

    fun stripWakeWord(raw: String): String {
        var result = raw.trim()
        val lower = result.lowercase()
        for (phrase in wakePhrases) {
            val idx = lower.indexOf(phrase)
            if (idx >= 0) {
                result = result.removeRange(idx, idx + phrase.length)
                break
            }
        }
        return result.trimStart(',', '.', '!', '?', '।', ' ', '-', ':').trim()
    }

    fun parse(rawInput: String): List<MayaCommand> {
        val cleaned = rawInput.trim()
        if (cleaned.isEmpty()) return emptyList()

        // Step 1: Hard PrivacyGuard check on full sentence BEFORE anything else
        val guard = PrivacyGuard.inspect(cleaned)
        if (guard.blocked) {
            return listOf(MayaCommand.PrivacyBlocked(guard.reasonHi, guard.reasonEn))
        }

        // Step 2: Check pure wake word
        val hadWakeWord = containsWakeWord(cleaned)
        val body = if (hadWakeWord) stripWakeWord(cleaned) else cleaned
        if (body.isEmpty() && hadWakeWord) {
            return listOf(MayaCommand.WakeGreeting)
        }

        // Step 3: Check Stop Speaking
        val bodyLower = body.lowercase()
        if (bodyLower == "stop" || bodyLower == "chup" || bodyLower == "चुप हो जाओ" || bodyLower == "रुको") {
            return listOf(MayaCommand.StopSpeaking)
        }

        // Step 4: Check "Remember that ..." memory proposals before splitting
        parseMemoryProposal(body)?.let { return listOf(it) }

        // Step 5: Split compound multi-commands
        val clauses = splitCompoundClauses(body)
        val commands = mutableListOf<MayaCommand>()

        var activeAppContext: String? = null
        for (clause in clauses) {
            val trimmed = clause.trim()
            if (trimmed.isEmpty()) continue
            val cmd = parseSingleClause(trimmed, activeAppContext)
            // Avoid redundant OpenApp when followed immediately by YouTube song/Chrome search/WhatsApp msg
            if (cmd is MayaCommand.OpenApp) {
                activeAppContext = cmd.appQuery.lowercase()
            } else if (cmd is MayaCommand.PlayMusic && activeAppContext?.contains("youtube") == true) {
                commands.removeAll { it is MayaCommand.OpenApp && it.appQuery.lowercase().contains("youtube") }
                commands.add(cmd.copy(preferYouTube = true))
                continue
            } else if (cmd is MayaCommand.WebSearch && activeAppContext?.contains("chrome") == true) {
                commands.removeAll { it is MayaCommand.OpenApp && it.appQuery.lowercase().contains("chrome") }
                commands.add(cmd.copy(openChrome = true))
                continue
            } else if (cmd is MayaCommand.PrepareWhatsApp && activeAppContext?.contains("whatsapp") == true) {
                commands.removeAll { it is MayaCommand.OpenApp && it.appQuery.lowercase().contains("whatsapp") }
            }
            commands.add(cmd)
        }

        return commands.ifEmpty { listOf(MayaCommand.AskAi(body)) }
    }

    private fun splitCompoundClauses(text: String): List<String> {
        // Protect phrases like "scroll up and down" or translation phrases
        val splitRegex = Regex(
            pattern = """\s+(?:और|तथा|फिर|उसके बाद|aur|phir|and\s+then|and|then)\s+|\s*;\s*|\s*,\s*""",
            option = RegexOption.IGNORE_CASE
        )
        return text.split(splitRegex).map { it.trim() }.filter { it.isNotEmpty() }
    }

    private fun parseMemoryProposal(text: String): MayaCommand.SaveMemoryProposal? {
        val hiMatch = Regex("""(?:याद रखो|याद रखना|सेव करो)\s*(?:कि)?\s*(.+)""", RegexOption.IGNORE_CASE)
            .find(text)
        val enMatch = Regex("""(?:remember that|remember my|save preference)\s+(.+)""", RegexOption.IGNORE_CASE)
            .find(text)
        val value = (hiMatch ?: enMatch)?.groupValues?.getOrNull(1)?.trim()
        if (!value.isNullOrBlank()) {
            val label = when {
                value.lowercase().contains("song") || value.contains("गाना") || value.contains("संगीत") -> "Music Preference"
                value.lowercase().contains("name") || value.contains("नाम") -> "Name Preference"
                value.lowercase().contains("coffee") || value.contains("कॉफी") || value.contains("चाय") -> "Drink Preference"
                else -> "Saved Preference"
            }
            return MayaCommand.SaveMemoryProposal(label, value)
        }
        return null
    }

    private fun parseSingleClause(raw: String, activeAppContext: String?): MayaCommand {
        val text = raw.trim().trimEnd('.', '।', '!', '?')
        val lower = text.lowercase()

        // Privacy safety double-check per clause
        val guard = PrivacyGuard.inspect(text)
        if (guard.blocked) {
            return MayaCommand.PrivacyBlocked(guard.reasonHi, guard.reasonEn)
        }

        // 1. Flashlight / Torch
        if (containsAny(lower, "torch", "flashlight", "टॉर्च", "फ्लैशलाइट", "फ्लैश लाइट")) {
            val turnOff = containsAny(lower, "off", "band", "बंद", "बन्द", "close", "disable", "हटाओ")
            return MayaCommand.Flashlight(enable = !turnOff)
        }

        // 2. Lock Phone
        if (containsAny(lower, "lock phone", "lock screen", "lock the phone", "फोन लॉक", "फ़ोन लॉक", "स्क्रीन लॉक", "phone lock", "मोबाइल लॉक", "लॉक कर")) {
            return MayaCommand.LockPhone
        }

        // 3. Scroll Up / Down
        if (containsAny(lower, "scroll", "स्क्रॉल", "स्क्रोल")) {
            val up = containsAny(lower, "up", "ऊपर", "upar")
            return MayaCommand.Scroll(down = !up)
        }
        if (containsAny(lower, "नीचे जाओ", "niche jao")) {
            return MayaCommand.Scroll(down = true)
        }
        if (containsAny(lower, "ऊपर जाओ", "upar jao")) {
            return MayaCommand.Scroll(down = false)
        }

        // 4. Go Back / Go Home
        if (containsAny(lower, "go back", "back jao", "पीछे जाओ", "वापस जाओ", "बैक करो", "बैक जाओ") || lower == "back") {
            return MayaCommand.GoBack
        }
        if (containsAny(lower, "go home", "home screen", "होम स्क्रीन", "होम पर जाओ", "होम जाओ") || lower == "home") {
            return MayaCommand.GoHome
        }

        // 5. Brightness
        if (containsAny(lower, "brightness", "ब्राइटनेस", "रोशनी", "चमक")) {
            val pct = extractPercent(lower)
            return when {
                pct != null -> MayaCommand.SetBrightness(percent = pct)
                containsAny(lower, "up", "increase", "बढ़ा", "ज्यादा", "high", "तेज", "बढा", "full") ->
                    if (lower.contains("full")) MayaCommand.SetBrightness(percent = 100)
                    else MayaCommand.SetBrightness(delta = 20)
                containsAny(lower, "down", "decrease", "कम", "धीमी", "low") ->
                    MayaCommand.SetBrightness(delta = -20)
                else -> MayaCommand.OpenSettings(SettingsTarget.DISPLAY)
            }
        }

        // 6. Volume
        if (containsAny(lower, "volume", "sound", "वॉल्यूम", "आवाज", "आवाज़", "mute", "म्यूट")) {
            if (containsAny(lower, "mute", "म्यूट", "silent", "साइलेंट")) {
                return MayaCommand.SetVolume(mute = true)
            }
            val pct = extractPercent(lower)
            return when {
                pct != null -> MayaCommand.SetVolume(percent = pct)
                containsAny(lower, "up", "increase", "बढ़ा", "ज्यादा", "high", "तेज", "full", "बढा") ->
                    if (lower.contains("full")) MayaCommand.SetVolume(percent = 100)
                    else MayaCommand.SetVolume(delta = 20)
                containsAny(lower, "down", "decrease", "कम", "धीमी", "low") ->
                    MayaCommand.SetVolume(delta = -20)
                else -> MayaCommand.OpenSettings(SettingsTarget.SOUND)
            }
        }

        // 7. Wi-Fi & Bluetooth
        if (containsAny(lower, "wi-fi", "wifi", "वाईफाई", "वाई-फाई", "internet setting", "मोबाइल डेटा")) {
            return MayaCommand.OpenSettings(SettingsTarget.WIFI_PANEL)
        }
        if (containsAny(lower, "bluetooth", "ब्लूटूथ")) {
            return MayaCommand.OpenSettings(SettingsTarget.BLUETOOTH)
        }
        if (containsAny(lower, "accessibility", "एक्सेसिबिलिटी")) {
            return MayaCommand.OpenSettings(SettingsTarget.ACCESSIBILITY)
        }
        if (containsAny(lower, "settings", "सेटिंग्स", "सेटिंग")) {
            return MayaCommand.OpenSettings(SettingsTarget.GENERAL)
        }

        // 8. Alarm
        if (containsAny(lower, "alarm", "अलार्म")) {
            val (hour, minute) = extractTime(lower)
            return MayaCommand.SetAlarm(hour = hour, minute = minute, label = "Maya AI Alarm")
        }

        // 9. Reminder
        if (containsAny(lower, "reminder", "remind me", "रिमाइंडर", "याद दिला")) {
            val minutes = extractMinutes(lower) ?: 10
            val title = text
                .replace(Regex("""(?i)set\s+a?\s*reminder\s*(for|to)?|remind\s+me\s*(to|in|after)?|रिमाइंडर\s*(लगाओ|सेट करो)?|याद दिला(ना|ओ)"""), "")
                .replace(Regex("""(?i)\d+\s*(min|minute|minutes|मिनट|hour|hours|घंटे)"""), "")
                .replace(Regex("""(?i)\b(in|after|में|बाद)\b"""), "")
                .trim()
                .ifBlank { "Scheduled task" }
            return MayaCommand.SetReminder(title = title, delayMinutes = minutes)
        }

        // 10. WhatsApp message preparation
        if (containsAny(lower, "whatsapp", "व्हाट्सएप", "व्हाट्सऐप", "मैसेज भेज", "message bhej", "send message", "send a message", "को मैसेज")) {
            if (containsAny(lower, "message", "मैसेज", "msg", "भेज", "bhej", "send")) {
                val parsed = parseWhatsAppDetails(text)
                return MayaCommand.PrepareWhatsApp(parsed.first, parsed.second)
            }
            return MayaCommand.OpenApp("WhatsApp")
        }

        // 11. Phone Call
        if (containsAny(lower, "call ", "कॉल कर", "फोन लगा", "फ़ोन लगा", "phone laga", "dial ")) {
            val target = text
                .replace(Regex("""(?i)\b(make a call to|call|dial|please)\b"""), "")
                .replace(Regex("""(?:को\s*कॉल\s*करो|कॉल\s*करो|को\s*फोन\s*लगाओ|फोन\s*लगाओ|फ़ोन\s*लगाओ|को\s*कॉल\s*लगाओ)"""), "")
                .trim()
                .ifBlank { "Unknown contact" }
            return MayaCommand.MakeCall(target)
        }

        // 12. Play Songs / Music / YouTube
        if (containsAny(lower, "गाना बजा", "गाने बजा", "सॉन्ग बजा", "song", "music", "बजाओ", "play ")) {
            val preferYt = lower.contains("youtube") || lower.contains("यूट्यूब") || activeAppContext?.contains("youtube") == true
            val songQuery = text
                .replace(Regex("""(?i)\b(on youtube|youtube|open|play|songs?|music|please|bajao|baja)\b"""), "")
                .replace(Regex("""(?:यूट्यूब\s*पर|यूट्यूब|का\s*गाना\s*बजाओ|के\s*गाने\s*बजाओ|गाना\s*बजाओ|गाने\s*बजाओ|गाना|गाने|बजाओ|बजा)"""), "")
                .trim()
                .ifBlank { "Trending Hindi songs" }
            return MayaCommand.PlayMusic(query = songQuery, preferYouTube = preferYt)
        }

        // 13. Web / Google / Chrome Search
        if (containsAny(lower, "search", "सर्च", "खोजो", "google ", "गूगल ")) {
            val openChrome = lower.contains("chrome") || lower.contains("क्रोम") || activeAppContext?.contains("chrome") == true
            val searchQuery = text
                .replace(Regex("""(?i)\b(on google|on chrome|search for|search|google|in chrome|please|karo)\b"""), "")
                .replace(Regex("""(?:सर्च\s*करो|सर्च|खोजो|गूगल\s*पर|क्रोम\s*पर)"""), "")
                .trim()
                .ifBlank { text }
            return MayaCommand.WebSearch(query = searchQuery, openChrome = openChrome)
        }

        // 14. Translation
        if (containsAny(lower, "translate", "अनुवाद", "ट्रांसलेट")) {
            val targetLang = when {
                containsAny(lower, "hindi", "हिंदी", "हिन्दी") -> "Hindi"
                containsAny(lower, "marathi", "मराठी") -> "Marathi"
                containsAny(lower, "spanish", "स्पेनिश") -> "Spanish"
                containsAny(lower, "french", "फ्रेंच") -> "French"
                else -> "English"
            }
            val content = text
                .replace(Regex("""(?i)\b(translate|into|to|in|english|hindi|spanish|french|marathi)\b"""), "")
                .replace(Regex("""(?:का\s*अनुवाद\s*करो|अनुवाद\s*करो|ट्रांसलेट\s*करो|अंग्रेजी\s*में|हिंदी\s*में)"""), "")
                .trim()
                .ifBlank { text }
            return MayaCommand.Translate(content, targetLang)
        }

        // 15. Open installed apps
        if (containsAny(lower, "open ", "launch ", "खोलो", "ओपन", "चलाओ", "kholo")) {
            val appName = text
                .replace(Regex("""(?i)\b(open|launch|start|please|app|kholo)\b"""), "")
                .replace(Regex("""(?:खोलो|ओपन\s*करो|ओपन|चलाओ|ऐप)"""), "")
                .trim()
            if (appName.isNotEmpty()) {
                return MayaCommand.OpenApp(appName)
            }
        }

        // Fallback: Ask AI Brain
        return MayaCommand.AskAi(text)
    }

    private fun parseWhatsAppDetails(text: String): Pair<String, String> {
        // Hindi: "राहुल को मैसेज भेजो कि मैं 10 मिनट में आ रहा हूँ" or "राहुल को मैसेज भेजो"
        val hiPattern = Regex("""(?:whatsapp|व्हाट्सएप|व्हाट्सऐप)?\s*([^\s,]+(?:\s+[^\s,]+)?)\s+को\s+(?:मैसेज|message|msg)\s*(?:भेजो|लिखो|send)?\s*(?:कि|ki|:|-)?\s*(.*)""", RegexOption.IGNORE_CASE)
        hiPattern.find(text)?.let { match ->
            val recipient = match.groupValues[1]
                .replace(Regex("""(?i)whatsapp|व्हाट्सएप|व्हाट्सऐप|खोलो|और"""), "")
                .trim()
                .ifBlank { "Friend" }
            val msg = match.groupValues[2].trim()
            return recipient to msg
        }

        // English: "send message to Rahul saying hello"
        val enPattern = Regex("""(?:to)\s+([A-Za-z0-9\s]+?)(?:\s+(?:saying|that|message|:|-)\s+(.*))?$""", RegexOption.IGNORE_CASE)
        enPattern.find(text)?.let { match ->
            val recipient = match.groupValues[1].trim().ifBlank { "Friend" }
            val msg = match.groupValues[2].trim()
            return recipient to msg
        }

        return "Contact" to ""
    }

    private fun containsAny(haystack: String, vararg needles: String): Boolean {
        return needles.any { haystack.contains(it) }
    }

    private fun extractPercent(text: String): Int? {
        val m = Regex("""(\d{1,3})\s*(?:%|percent|प्रतिशत|परसेंट)?""").find(text)
        return m?.groupValues?.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 100)
    }

    private fun extractMinutes(text: String): Int? {
        val hourMatch = Regex("""(\d+)\s*(?:hour|hours|hr|घंटे|घंटा)""").find(text)
        if (hourMatch != null) {
            return (hourMatch.groupValues[1].toIntOrNull() ?: 1) * 60
        }
        val minMatch = Regex("""(\d+)\s*(?:min|minute|minutes|मिनट)""").find(text)
        return minMatch?.groupValues?.getOrNull(1)?.toIntOrNull()
    }

    private fun extractTime(text: String): Pair<Int, Int> {
        val cal = Calendar.getInstance()
        val match = Regex("""(\d{1,2})(?::(\d{2}))?\s*(am|pm|बजे|सुबह|शाम)?""").find(text)
        if (match != null) {
            var hour = match.groupValues[1].toIntOrNull() ?: ((cal.get(Calendar.HOUR_OF_DAY) + 1) % 24)
            val minute = match.groupValues[2].toIntOrNull() ?: 0
            val suffix = match.groupValues[3].lowercase()
            if ((suffix == "pm" || suffix == "शाम") && hour in 1..11) {
                hour += 12
            } else if (suffix == "am" && hour == 12) {
                hour = 0
            }
            return hour.coerceIn(0, 23) to minute.coerceIn(0, 59)
        }
        // Default: next hour
        return ((cal.get(Calendar.HOUR_OF_DAY) + 1) % 24) to 0
    }
}
