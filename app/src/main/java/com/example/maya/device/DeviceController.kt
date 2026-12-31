package com.example.maya.device

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.provider.AlarmClock
import android.provider.ContactsContract
import android.provider.MediaStore
import android.provider.Settings
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.maya.accessibility.MayaAccessibilityService
import com.example.maya.model.InstalledAppInfo
import com.example.maya.model.PermissionStatusSnapshot
import com.example.maya.model.SettingsTarget
import java.net.URLEncoder

/**
 * Real Android device controller executing genuine hardware & intent actions
 * within Android 12+ privacy and security boundaries.
 */
class DeviceController(private val context: Context) {

    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    private val appAliases = mapOf(
        "यूट्यूब" to "com.google.android.youtube",
        "youtube" to "com.google.android.youtube",
        "व्हाट्सएप" to "com.whatsapp",
        "व्हाट्सऐप" to "com.whatsapp",
        "whatsapp" to "com.whatsapp",
        "क्रोम" to "com.android.chrome",
        "chrome" to "com.android.chrome",
        "इंस्टाग्राम" to "com.instagram.android",
        "instagram" to "com.instagram.android",
        "स्पॉटिफाई" to "com.spotify.music",
        "spotify" to "com.spotify.music",
        "मैप्स" to "com.google.android.apps.maps",
        "maps" to "com.google.android.apps.maps",
        "जीमेल" to "com.google.android.gm",
        "gmail" to "com.google.android.gm",
        "टेलीग्राम" to "org.telegram.messenger",
        "telegram" to "org.telegram.messenger",
        "कैमरा" to "camera",
        "camera" to "camera",
        "सेटिंग्स" to "settings",
        "settings" to "settings"
    )

    private var torchCameraId: String? = findTorchCameraId()

    private fun findTorchCameraId(): String? {
        return try {
            cameraManager?.cameraIdList?.firstOrNull { id ->
                val chars = cameraManager.getCameraCharacteristics(id)
                chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to query camera flash", e)
            null
        }
    }

    fun hasFlashlight(): Boolean = torchCameraId != null ||
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH)

    fun setTorch(enable: Boolean): Boolean {
        val camId = torchCameraId ?: findTorchCameraId().also { torchCameraId = it } ?: return false
        return try {
            cameraManager?.setTorchMode(camId, enable)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Flashlight toggle failed", e)
            false
        }
    }

    fun getVolumePercent(): Int {
        val am = audioManager ?: return 50
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val cur = am.getStreamVolume(AudioManager.STREAM_MUSIC)
        return ((cur * 100f) / max).toInt().coerceIn(0, 100)
    }

    fun setVolumePercent(percent: Int): Int {
        val am = audioManager ?: return 0
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val clamped = percent.coerceIn(0, 100)
        val target = Math.round((clamped / 100f) * max).coerceIn(0, max)
        am.setStreamVolume(AudioManager.STREAM_MUSIC, target, AudioManager.FLAG_SHOW_UI)
        return ((target * 100f) / max).toInt()
    }

    fun adjustVolume(deltaPercent: Int): Int {
        return setVolumePercent(getVolumePercent() + deltaPercent)
    }

    fun muteMediaVolume(): Int = setVolumePercent(0)

    fun canWriteSystemSettings(): Boolean = Settings.System.canWrite(context)

    fun getBrightnessPercent(): Int {
        return try {
            val raw = Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS)
            ((raw / 255f) * 100f).toInt().coerceIn(0, 100)
        } catch (_: Exception) {
            50
        }
    }

    fun setBrightnessPercent(percent: Int): Boolean {
        if (!canWriteSystemSettings()) return false
        return try {
            val clamped = percent.coerceIn(5, 100)
            val value = ((clamped / 100f) * 255f).toInt().coerceIn(1, 255)
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            )
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS,
                value
            )
            true
        } catch (e: Exception) {
            Log.e(TAG, "Brightness update failed", e)
            false
        }
    }

    fun discoverInstalledApps(): List<InstalledAppInfo> {
        val pm = context.packageManager
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return try {
            val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(launcherIntent, PackageManager.ResolveInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(launcherIntent, 0)
            }
            resolved
                .map {
                    InstalledAppInfo(
                        appName = it.loadLabel(pm).toString(),
                        packageName = it.activityInfo.packageName
                    )
                }
                .filter { it.packageName != context.packageName }
                .distinctBy { it.packageName }
                .sortedBy { it.appName.lowercase() }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to discover installed apps", e)
            emptyList()
        }
    }

    fun openAppByQuery(query: String): Pair<Boolean, String> {
        val q = query.trim().lowercase()
        val alias = appAliases.entries.firstOrNull { q.contains(it.key) }?.value

        if (alias == "settings") {
            return openSettings(SettingsTarget.GENERAL) to "Settings"
        }
        if (alias == "camera") {
            return tryStart(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)) to "Camera"
        }

        val pm = context.packageManager
        if (alias != null) {
            val directIntent = pm.getLaunchIntentForPackage(alias)
            if (directIntent != null) {
                directIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                return tryStart(directIntent) to query
            }
        }

        val apps = discoverInstalledApps()
        val matched = apps.firstOrNull {
            it.appName.lowercase() == q ||
                it.appName.lowercase().contains(q) ||
                q.contains(it.appName.lowercase())
        }
        if (matched != null) {
            val intent = pm.getLaunchIntentForPackage(matched.packageName)
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                return tryStart(intent) to matched.appName
            }
        }

        // Graceful fallback for YouTube / Chrome web URLs if package not installed
        return when (alias) {
            "com.google.android.youtube" ->
                tryStart(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com"))) to "YouTube (Web)"
            "com.instagram.android" ->
                tryStart(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.instagram.com"))) to "Instagram (Web)"
            else -> false to query
        }
    }

    fun openAppByPackage(packageName: String): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return tryStart(intent)
    }

    /**
     * Looks up a phone number locally on-device ONLY when READ_CONTACTS is granted.
     * Never uploads contact data anywhere.
     */
    fun findContactNumber(nameOrNumber: String): Pair<String, String?> {
        val trimmed = nameOrNumber.trim()
        val digitsOnly = trimmed.filter { it.isDigit() || it == '+' }
        if (digitsOnly.length >= 6 && digitsOnly.count { it.isDigit() } >= 6) {
            return trimmed to digitsOnly
        }
        val hasContacts = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasContacts) return trimmed to null

        return try {
            val cursor = context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER
                ),
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?",
                arrayOf("%$trimmed%"),
                null
            )
            cursor?.use {
                if (it.moveToFirst()) {
                    val foundName = it.getString(0) ?: trimmed
                    val foundNumber = it.getString(1)
                    return foundName to foundNumber
                }
            }
            trimmed to null
        } catch (e: Exception) {
            Log.e(TAG, "Local contact lookup failed", e)
            trimmed to null
        }
    }

    @SuppressLint("MissingPermission")
    fun executeCall(numberOrName: String): Pair<Boolean, String> {
        val (displayName, number) = findContactNumber(numberOrName)
        if (number.isNullOrBlank()) {
            val dialIntent = Intent(Intent.ACTION_DIAL)
            tryStart(dialIntent)
            return false to displayName
        }
        val hasCallPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED
        val intent = if (hasCallPerm) {
            Intent(Intent.ACTION_CALL, Uri.parse("tel:$number"))
        } else {
            Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number"))
        }
        return tryStart(intent) to "$displayName ($number)"
    }

    fun executeWhatsApp(recipient: String, message: String): Pair<Boolean, String> {
        val (_, number) = findContactNumber(recipient)
        val encodedMsg = URLEncoder.encode(message, "UTF-8")
        if (!number.isNullOrBlank()) {
            val cleanNum = number.filter { it.isDigit() }
            val uri = Uri.parse("https://api.whatsapp.com/send?phone=$cleanNum&text=$encodedMsg")
            val waIntent = Intent(Intent.ACTION_VIEW, uri).apply {
                setPackage("com.whatsapp")
            }
            if (tryStart(waIntent)) return true to recipient
            if (tryStart(Intent(Intent.ACTION_VIEW, uri))) return true to "$recipient (Web)"
        }
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message.ifBlank { "Hi $recipient" })
            setPackage("com.whatsapp")
        }
        if (tryStart(sendIntent)) return true to recipient
        val fallbackOpen = openAppByQuery("WhatsApp")
        return fallbackOpen.first to recipient
    }

    fun playMusicOrYouTube(query: String, preferYouTube: Boolean): Boolean {
        val encoded = URLEncoder.encode(query, "UTF-8")
        if (preferYouTube) {
            val ytIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://www.youtube.com/results?search_query=$encoded")
            ).apply {
                setPackage("com.google.android.youtube")
            }
            if (tryStart(ytIntent)) return true
            return tryStart(
                Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://www.youtube.com/results?search_query=$encoded")
                )
            )
        }

        val mediaIntent = Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH).apply {
            putExtra(MediaStore.EXTRA_MEDIA_FOCUS, "vnd.android.cursor.item/*")
            putExtra(SearchManager.QUERY, query)
        }
        if (tryStart(mediaIntent)) return true

        // Reliable YouTube search fallback
        return playMusicOrYouTube(query, preferYouTube = true)
    }

    fun webSearch(query: String, openChrome: Boolean): Boolean {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val url = "https://www.google.com/search?q=$encoded"
        if (openChrome) {
            val chromeIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                setPackage("com.android.chrome")
            }
            if (tryStart(chromeIntent)) return true
        }
        val webSearchIntent = Intent(Intent.ACTION_WEB_SEARCH).apply {
            putExtra(SearchManager.QUERY, query)
        }
        if (tryStart(webSearchIntent)) return true
        return tryStart(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }

    fun openSettings(target: SettingsTarget): Boolean {
        val intent = when (target) {
            SettingsTarget.GENERAL -> Intent(Settings.ACTION_SETTINGS)
            SettingsTarget.WIFI_PANEL -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    Intent(Settings.Panel.ACTION_WIFI)
                } else {
                    Intent(Settings.ACTION_WIFI_SETTINGS)
                }
            }
            SettingsTarget.BLUETOOTH -> Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
            SettingsTarget.DISPLAY -> Intent(Settings.ACTION_DISPLAY_SETTINGS)
            SettingsTarget.SOUND -> Intent(Settings.ACTION_SOUND_SETTINGS)
            SettingsTarget.ACCESSIBILITY -> Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            SettingsTarget.APP_INFO -> Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:${context.packageName}")
            )
            SettingsTarget.WRITE_SETTINGS -> Intent(
                Settings.ACTION_MANAGE_WRITE_SETTINGS,
                Uri.parse("package:${context.packageName}")
            )
        }
        return tryStart(intent)
    }

    fun setSystemAlarm(hour: Int, minute: Int, label: String): Boolean {
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour)
            putExtra(AlarmClock.EXTRA_MINUTES, minute)
            putExtra(AlarmClock.EXTRA_MESSAGE, label)
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
        }
        return tryStart(intent)
    }

    fun scheduleLocalReminder(id: Int, title: String, triggerAtMillis: Long) {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(ReminderReceiver.EXTRA_TITLE, title)
            putExtra(ReminderReceiver.EXTRA_ID, id)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            alarmManager?.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pending
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to schedule local reminder", e)
        }
    }

    fun performScroll(down: Boolean): Boolean =
        MayaAccessibilityService.instance?.performScroll(down) ?: false

    fun performBack(): Boolean =
        MayaAccessibilityService.instance?.performBack() ?: false

    fun performHome(): Boolean =
        MayaAccessibilityService.instance?.performHome() ?: false

    fun performLockScreen(): Boolean =
        MayaAccessibilityService.instance?.performLockScreen() ?: false

    fun getPermissionSnapshot(): PermissionStatusSnapshot {
        fun granted(perm: String) =
            ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED

        val notifOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            granted(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            true
        }

        return PermissionStatusSnapshot(
            microphoneGranted = granted(Manifest.permission.RECORD_AUDIO),
            contactsGranted = granted(Manifest.permission.READ_CONTACTS),
            callPhoneGranted = granted(Manifest.permission.CALL_PHONE),
            notificationsGranted = notifOk,
            writeSettingsGranted = canWriteSystemSettings(),
            accessibilityEnabled = MayaAccessibilityService.isConnected.value,
            hasFlashlight = hasFlashlight()
        )
    }

    private fun tryStart(intent: Intent): Boolean {
        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.w(TAG, "Could not start intent: ${intent.action}", e)
            false
        }
    }

    companion object {
        private const val TAG = "DeviceController"
    }
}
