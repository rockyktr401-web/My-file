package com.example.maya.privacy

/**
 * Hard-coded zero-trust Privacy Guard for Maya AI.
 * Runs locally BEFORE any command parsing, AI routing, or device action.
 * Never accesses OTPs, SMS, bank alerts, passwords, UPI PINs, or private chats.
 */
object PrivacyGuard {

    data class BlockResult(
        val blocked: Boolean,
        val reasonHi: String = "",
        val reasonEn: String = "",
        val category: String = ""
    )

    private val otpPatterns = listOf(
        "otp", "ओटीपी", "one time password", "verification code",
        "वेरिफिकेशन कोड", "2fa", "auth code"
    )

    private val smsPatterns = listOf(
        "read sms", "read my sms", "read message", "read my messages",
        "sms पढ़", "मैसेज पढ़", "संदेश पढ़", "inboxes", "inbox read",
        "whatsapp chat", "व्हाट्सएप चैट", "private chat", "प्राइवेट चैट",
        "last text", "who texted", "kisne message", "किसने मैसेज"
    )

    private val bankPatterns = listOf(
        "bank notification", "bank alert", "bank balance", "बैंक बैलेंस",
        "बैंक नोटिफिकेशन", "बैंक मैसेज", "account balance", "debit card",
        "credit card", "cvv", "transaction alert", "ifsc", "net banking"
    )

    private val secretPatterns = listOf(
        "upi pin", "यूपीआई पिन", "atm pin", "एटीएम पिन", "my password",
        "मेरा पासवर्ड", "saved password", "passcode", "screen pin",
        "read notification", "नोटिफिकेशन पढ़", "notifications padh",
        "secret record", "record secretly", "चुपके से रिकॉर्ड"
    )

    fun inspect(rawInput: String): BlockResult {
        val text = rawInput.lowercase().trim()
        if (text.isEmpty()) return BlockResult(false)

        if (otpPatterns.any { text.contains(it) }) {
            return BlockResult(
                blocked = true,
                reasonHi = "बॉस, आपकी सुरक्षा के लिए मैं कभी भी OTP या वेरिफिकेशन कोड नहीं पढ़ती और न ही एक्सेस करती हूँ।",
                reasonEn = "Privacy Shield blocked: Maya AI never reads or accesses OTP codes.",
                category = "OTP_BLOCKED"
            )
        }

        if (secretPatterns.any { text.contains(it) }) {
            return BlockResult(
                blocked = true,
                reasonHi = "बॉस, प्राइवेसी पॉलिसी के तहत मैं पासवर्ड, PIN, UPI PIN, निजी नोटिफिकेशन या गुप्त रिकॉर्डिंग बिल्कुल एक्सेस नहीं करती।",
                reasonEn = "Privacy Shield blocked: Passwords, PINs, UPI PINs, private notifications, and secret recording are strictly off-limits.",
                category = "SECRET_BLOCKED"
            )
        }

        if (bankPatterns.any { text.contains(it) }) {
            return BlockResult(
                blocked = true,
                reasonHi = "बॉस, मैं आपके बैंक नोटिफिकेशन, बैलेंस या कार्ड विवरण को कभी एक्सेस नहीं करती।",
                reasonEn = "Privacy Shield blocked: Banking alerts and financial details are strictly protected.",
                category = "BANK_BLOCKED"
            )
        }

        if (smsPatterns.any { text.contains(it) }) {
            return BlockResult(
                blocked = true,
                reasonHi = "बॉस, मेरे पास SMS या नोटिफिकेशन की परमिशन नहीं है। मैं आपके निजी मैसेज या WhatsApp चैट कभी नहीं पढ़ती।",
                reasonEn = "Privacy Shield blocked: Maya AI never holds SMS or notification permissions and never reads private chats.",
                category = "MESSAGE_BLOCKED"
            )
        }

        return BlockResult(blocked = false)
    }

    val privacyGuarantees: List<Pair<String, String>> = listOf(
        "No OTP Access" to "Cannot read one-time passwords or verification codes.",
        "No SMS Permission" to "READ_SMS & RECEIVE_SMS are not declared in manifest.",
        "No Notification Listener" to "Zero access to bank alerts, chats, or system notifications.",
        "No Private Chat Reading" to "Accessibility config sets canRetrieveWindowContent=\"false\".",
        "No Password / UPI Access" to "Never captures PINs, passwords, CVV, or screen text.",
        "No Secret Recording" to "Visible Mic OFF kill-switch & foreground notification when active.",
        "No Cloud Data Upload" to "Memories, logs, and contacts stay 100% locally on your device.",
        "Explicit Confirmations" to "Always confirms before calls, WhatsApp messages, locks, or saving memories."
    )
}
