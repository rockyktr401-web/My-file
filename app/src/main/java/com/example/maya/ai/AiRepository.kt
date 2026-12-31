package com.example.maya.ai

import com.example.maya.model.AiBrainReply
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Single AI Brain abstraction.
 * Because the user declined Firebase setup, the app uses LocalPlaceholderAiRepository,
 * keeping all logic offline/local with clearly labeled sample responses for cloud AI tasks.
 */
interface AiRepository {
    val isCloudConnected: Boolean
    val statusNotice: String
    suspend fun ask(question: String, approvedMemories: List<String>): AiBrainReply
    suspend fun translate(text: String, targetLanguage: String): AiBrainReply
}

class LocalPlaceholderAiRepository : AiRepository {
    override val isCloudConnected: Boolean = false
    override val statusNotice: String =
        "Cloud AI (Gemini) requires Firebase AI Logic, which was declined during setup. Using local on-device assistant & clearly labeled sample replies."

    override suspend fun ask(
        question: String,
        approvedMemories: List<String>
    ): AiBrainReply {
        val q = question.lowercase().trim()
        val now = Date()

        // Truly local real-time answers
        when {
            q.contains("time") || q.contains("समय") || q.contains("कितने बजे") || q.contains("baje") -> {
                val t = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(now)
                return AiBrainReply(
                    answerText = "अभी का समय है: $t",
                    spokenText = "बॉस, अभी $t हुए हैं।",
                    isSampleMode = false,
                    noticeText = "Answered locally on-device."
                )
            }

            q.contains("date") || q.contains("तारीख") || q.contains("आज क्या") || q.contains("day") || q.contains("वार") -> {
                val d = SimpleDateFormat("EEEE, dd MMMM yyyy", Locale.getDefault()).format(now)
                return AiBrainReply(
                    answerText = "आज की तारीख: $d",
                    spokenText = "बॉस, आज $d है।",
                    isSampleMode = false,
                    noticeText = "Answered locally on-device."
                )
            }

            q.contains("who are you") || q.contains("तुम कौन") || q.contains("kaun ho") || q.contains("introduce") -> {
                return AiBrainReply(
                    answerText = "मैं MAYA AI हूँ — आपकी प्राइवेसी-फर्स्ट वॉइस असिस्टेंट। मैं ऐप्स खोल सकती हूँ, कॉल/WhatsApp तैयार कर सकती हूँ, गाने चला सकती हूँ, टॉर्च, वॉल्यूम, ब्राइटनेस, अलार्म, रिमाइंडर और स्क्रॉल/बैक/होम कंट्रोल कर सकती हूँ।",
                    spokenText = "मैं माया ए आई हूँ बॉस, आपकी निजी वॉइस असिस्टेंट।",
                    isSampleMode = false,
                    noticeText = "Answered locally on-device."
                )
            }

            q.contains("namaste") || q.contains("नमस्ते") || q.contains("kaise ho") || q.contains("कैसे हो") || q.contains("how are you") -> {
                return AiBrainReply(
                    answerText = "नमस्ते बॉस! मैं बिल्कुल तैयार हूँ। बताइए क्या करना है?",
                    spokenText = "नमस्ते बॉस, मैं बिल्कुल ठीक और तैयार हूँ। बताइए क्या करना है?",
                    isSampleMode = false,
                    noticeText = "Answered locally on-device."
                )
            }

            q.contains("remember") || q.contains("मेरी पसंद") || q.contains("what do you know about me") || q.contains("याद है") -> {
                val reply = if (approvedMemories.isEmpty()) {
                    "बॉस, अभी आपने कोई प्रेफरेंस सेव करने की अनुमति नहीं दी है। आप 'याद रखो कि मुझे कॉफी पसंद है' कहकर या Brain टैब से जोड़ सकते हैं।"
                } else {
                    "आपकी अनुमति से सेव की गई जानकारी:\n• " + approvedMemories.joinToString("\n• ")
                }
                return AiBrainReply(
                    answerText = reply,
                    spokenText = if (approvedMemories.isEmpty()) {
                        "अभी कोई मेमोरी सेव नहीं है बॉस।"
                    } else {
                        "बॉस, आपकी सेव की गई ${approvedMemories.size} प्रेफरेंस मेरे पास लोकली मौजूद हैं।"
                    },
                    isSampleMode = false,
                    noticeText = "Loaded locally from Room database."
                )
            }

            q.contains("privacy") || q.contains("सुरक्षा") || q.contains("safe") -> {
                return AiBrainReply(
                    answerText = "आपकी प्राइवेसी सर्वोच्च है: मेरे पास SMS, OTP, नोटिफिकेशन लिसनर या पासवर्ड एक्सेस नहीं है। सारा डेटा इसी डिवाइस पर रहता है।",
                    spokenText = "आपकी प्राइवेसी सुरक्षित है बॉस। मैं कोई OTP, SMS या पर्सनल डेटा नहीं पढ़ती।",
                    isSampleMode = false,
                    noticeText = "Answered locally on-device."
                )
            }

            q.contains("thank") || q.contains("शुक्रिया") || q.contains("धन्यवाद") || q.contains("shukriya") -> {
                return AiBrainReply(
                    answerText = "स्वागत है बॉस! कभी भी कहिए 'Hello Maya'।",
                    spokenText = "स्वागत है बॉस, आपकी सेवा में हमेशा हाज़िर हूँ।",
                    isSampleMode = false,
                    noticeText = "Answered locally on-device."
                )
            }
        }

        // Clearly labeled sample fallback for open-ended cloud AI questions
        val sampleAnswer = "[Sample AI Response — Firebase Required]\n" +
            "आपका सवाल: \"$question\"\n\n" +
            "लाइव Gemini AI उत्तर पाने के लिए Firebase AI Logic को सक्षम करना आवश्यक है (सेटअप के दौरान इसे अस्वीकार किया गया था)। " +
            "फ़िलहाल मैं सभी रियल फ़ोन कमांड्स (ऐप्स, कॉल, WhatsApp, टॉर्च, वॉल्यूम, ब्राइटनेस, अलार्म, रिमाइंडर, स्क्रॉल, बैक, होम, लॉक और वेब सर्च) सीधे ऑफ़लाइन/ऑन-डिवाइस चला सकती हूँ।"
        return AiBrainReply(
            answerText = sampleAnswer,
            spokenText = "बॉस, इस सवाल का लाइव ए आई उत्तर पाने के लिए फायरबेस कनेक्ट करना होगा। चाहें तो मैं इसे गूगल पर सर्च कर सकती हूँ।",
            isSampleMode = true,
            noticeText = statusNotice
        )
    }

    override suspend fun translate(text: String, targetLanguage: String): AiBrainReply {
        val normalized = text.lowercase().trim()
        val lang = targetLanguage.lowercase().trim()

        val phraseBookHiToEn = mapOf(
            "नमस्ते" to "Hello",
            "आप कैसे हैं" to "How are you?",
            "धन्यवाद" to "Thank you",
            "मुझे पानी चाहिए" to "I need water",
            "शुभ प्रभात" to "Good morning",
            "शुभ रात्रि" to "Good night",
            "माफ़ कीजिए" to "Excuse me / Sorry",
            "मैं ठीक हूँ" to "I am fine",
            "यह कितने का है" to "How much does this cost?",
            "मदद करो" to "Please help"
        )
        val phraseBookEnToHi = mapOf(
            "hello" to "नमस्ते",
            "how are you" to "आप कैसे हैं?",
            "thank you" to "धन्यवाद",
            "good morning" to "शुभ प्रभात",
            "good night" to "शुभ रात्रि",
            "i am fine" to "मैं ठीक हूँ",
            "sorry" to "माफ़ कीजिए",
            "help me" to "मेरी मदद करें",
            "where is the station" to "स्टेशन कहाँ है?",
            "i love music" to "मुझे संगीत पसंद है"
        )

        val localHit = when {
            lang.contains("en") || lang.contains("english") || lang.contains("अंग्रे") ->
                phraseBookHiToEn.entries.firstOrNull { normalized.contains(it.key) }?.value
            lang.contains("hi") || lang.contains("hindi") || lang.contains("हिंद") ->
                phraseBookEnToHi.entries.firstOrNull { normalized.contains(it.key) }?.value
            else -> null
        }

        if (localHit != null) {
            return AiBrainReply(
                answerText = "अनुवाद ($targetLanguage): $localHit",
                spokenText = "इसका अनुवाद है: $localHit",
                isSampleMode = false,
                noticeText = "Translated using local offline phrasebook."
            )
        }

        return AiBrainReply(
            answerText = "[Sample Translation — Firebase Required]\n" +
                "Input: \"$text\" → Target: $targetLanguage\n\n" +
                "पूर्ण AI अनुवाद के लिए Firebase AI Logic सक्षम करें।",
            spokenText = "बॉस, इस वाक्य के लाइव अनुवाद के लिए फायरबेस कनेक्ट करना आवश्यक है।",
            isSampleMode = true,
            noticeText = statusNotice
        )
    }
}
