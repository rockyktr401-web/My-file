package com.example

import com.example.maya.command.CommandParser
import com.example.maya.model.MayaCommand
import com.example.maya.privacy.PrivacyGuard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MayaParserTest {

    @Test
    fun wakeWordOnly_returnsWakeGreeting() {
        val cmds = CommandParser.parse("Hello Maya")
        assertEquals(1, cmds.size)
        assertTrue(cmds.first() is MayaCommand.WakeGreeting)
    }

    @Test
    fun compoundYoutubeSongCommand_parsesToPlayMusicOnYouTube() {
        val cmds = CommandParser.parse("Hello Maya, YouTube खोलो और अरिजीत सिंह का गाना बजाओ।")
        assertTrue(cmds.any { it is MayaCommand.PlayMusic && it.preferYouTube && it.query.contains("अरिजीत") })
    }

    @Test
    fun compoundWhatsAppCommand_preparesMessageForRahul() {
        val cmds = CommandParser.parse("Hello Maya, WhatsApp खोलो और राहुल को मैसेज भेजो।")
        assertTrue(cmds.any { it is MayaCommand.PrepareWhatsApp && it.recipientQuery.contains("राहुल") })
    }

    @Test
    fun compoundChromeBgmiCommand_parsesWebSearchInChrome() {
        val cmds = CommandParser.parse("Hello Maya, Chrome खोलो और BGMI सर्च करो।")
        assertTrue(cmds.any { it is MayaCommand.WebSearch && it.openChrome && it.query.contains("BGMI") })
    }

    @Test
    fun flashlightHindiCommand_turnsTorchOn() {
        val cmds = CommandParser.parse("Hello Maya, टॉर्च चालू करो।")
        assertEquals(1, cmds.size)
        assertTrue(cmds.first() is MayaCommand.Flashlight && (cmds.first() as MayaCommand.Flashlight).enable)
    }

    @Test
    fun brightnessHindiCommand_sets50Percent() {
        val cmds = CommandParser.parse("Hello Maya, फोन की ब्राइटनेस 50% कर दो।")
        assertEquals(1, cmds.size)
        assertEquals(50, (cmds.first() as MayaCommand.SetBrightness).percent)
    }

    @Test
    fun lockPhoneHindiCommand_parsesLockPhone() {
        val cmds = CommandParser.parse("Hello Maya, फोन लॉक कर दो।")
        assertEquals(1, cmds.size)
        assertTrue(cmds.first() is MayaCommand.LockPhone)
    }

    @Test
    fun compoundInstagramScroll_parsesOpenAndScrollDown() {
        val cmds = CommandParser.parse("Hello Maya, Instagram खोलो और नीचे स्क्रॉल करो।")
        assertEquals(2, cmds.size)
        assertTrue(cmds[0] is MayaCommand.OpenApp)
        assertTrue(cmds[1] is MayaCommand.Scroll && (cmds[1] as MayaCommand.Scroll).down)
    }

    @Test
    fun privacyGuard_blocksOtpSmsBankSecrets() {
        assertTrue(PrivacyGuard.inspect("Read my OTP message").blocked)
        assertTrue(PrivacyGuard.inspect("मेरा ओटीपी बताओ").blocked)
        assertTrue(PrivacyGuard.inspect("read my sms").blocked)
        assertTrue(PrivacyGuard.inspect("bank notification check karo").blocked)
        assertTrue(PrivacyGuard.inspect("what is my UPI PIN").blocked)
        assertTrue(PrivacyGuard.inspect("read WhatsApp private chat").blocked)
        assertFalse(PrivacyGuard.inspect("Hello Maya, टॉर्च चालू करो").blocked)
    }
}
