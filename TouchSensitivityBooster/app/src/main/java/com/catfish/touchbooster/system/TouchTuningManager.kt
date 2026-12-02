package com.catfish.touchbooster.system

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.view.ViewConfiguration
import androidx.core.content.ContextCompat

data class SystemTouchState(
    val canWriteSystemSettings: Boolean,
    val canWriteSecureSettings: Boolean,
    val currentPointerSpeed: Int,
    val currentLongPressTimeoutMs: Int,
    val scaledTouchSlopPx: Int,
    val tapTimeoutMs: Int,
    val displayRefreshRateHz: Float
)

class TouchTuningManager(private val context: Context) {

    companion object {
        const val DEFAULT_POINTER_SPEED = 0
        const val DEFAULT_LONG_PRESS_MS = 400
        const val MIN_POINTER_SPEED = -7
        const val MAX_POINTER_SPEED = 7
        const val MIN_LONG_PRESS_MS = 150
        const val MAX_LONG_PRESS_MS = 1000
        private const val PREFS_NAME = "touch_booster_prefs"
        private const val KEY_SAVED_POINTER = "saved_pointer_speed"
        private const val KEY_SAVED_LONG_PRESS = "saved_long_press_ms"
        private const val KEY_HAS_BACKUP = "has_backup"
    }

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun readSystemState(): SystemTouchState {
        val canWriteSys = Settings.System.canWrite(context)
        val canWriteSec = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.WRITE_SECURE_SETTINGS
        ) == PackageManager.PERMISSION_GRANTED

        val pointerSpeed = runCatching {
            Settings.System.getInt(context.contentResolver, "pointer_speed", DEFAULT_POINTER_SPEED)
        }.getOrDefault(DEFAULT_POINTER_SPEED)

        val longPressMs = runCatching {
            Settings.Secure.getInt(
                context.contentResolver,
                Settings.Secure.LONG_PRESS_TIMEOUT,
                DEFAULT_LONG_PRESS_MS
            )
        }.getOrDefault(DEFAULT_LONG_PRESS_MS)

        val viewConfig = ViewConfiguration.get(context)
        val refreshRate = runCatching {
            context.display.mode.refreshRate
        }.getOrDefault(60f)

        return SystemTouchState(
            canWriteSystemSettings = canWriteSys,
            canWriteSecureSettings = canWriteSec,
            currentPointerSpeed = pointerSpeed,
            currentLongPressTimeoutMs = longPressMs,
            scaledTouchSlopPx = viewConfig.scaledTouchSlop,
            tapTimeoutMs = ViewConfiguration.getTapTimeout(),
            displayRefreshRateHz = refreshRate
        )
    }

    fun backupDefaultsIfNeeded() {
        if (prefs.getBoolean(KEY_HAS_BACKUP, false)) return
        val current = readSystemState()
        prefs.edit()
            .putInt(KEY_SAVED_POINTER, current.currentPointerSpeed)
            .putInt(KEY_SAVED_LONG_PRESS, current.currentLongPressTimeoutMs)
            .putBoolean(KEY_HAS_BACKUP, true)
            .apply()
    }

    fun applyPointerSpeed(speed: Int): Result<Int> {
        if (!Settings.System.canWrite(context)) {
            return Result.failure(SecurityException("Modify system settings permission is not granted."))
        }
        backupDefaultsIfNeeded()
        val clamped = speed.coerceIn(MIN_POINTER_SPEED, MAX_POINTER_SPEED)
        return runCatching {
            val ok = Settings.System.putInt(context.contentResolver, "pointer_speed", clamped)
            if (!ok) error("System rejected pointer_speed update.")
            clamped
        }
    }

    fun applyLongPressTimeout(timeoutMs: Int): Result<Int> {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.WRITE_SECURE_SETTINGS
        ) == PackageManager.PERMISSION_GRANTED

        if (!granted) {
            return Result.failure(
                SecurityException("WRITE_SECURE_SETTINGS not granted. Grant via ADB for system-wide tap delay tuning.")
            )
        }
        backupDefaultsIfNeeded()
        val clamped = timeoutMs.coerceIn(MIN_LONG_PRESS_MS, MAX_LONG_PRESS_MS)
        return runCatching {
            val ok = Settings.Secure.putInt(
                context.contentResolver,
                Settings.Secure.LONG_PRESS_TIMEOUT,
                clamped
            )
            if (!ok) error("System rejected long_press_timeout update.")
            clamped
        }
    }

    fun restoreDefaults(): String {
        val savedPointer = prefs.getInt(KEY_SAVED_POINTER, DEFAULT_POINTER_SPEED)
        val savedLongPress = prefs.getInt(KEY_SAVED_LONG_PRESS, DEFAULT_LONG_PRESS_MS)
        val messages = mutableListOf<String>()

        if (Settings.System.canWrite(context)) {
            applyPointerSpeed(savedPointer)
            messages.add("Pointer speed restored to $savedPointer")
        }
        if (ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_SECURE_SETTINGS
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            applyLongPressTimeout(savedLongPress)
            messages.add("Long-press delay restored to ${savedLongPress}ms")
        }
        return if (messages.isEmpty()) {
            "No system overrides were active."
        } else {
            messages.joinToString(" • ")
        }
    }

    fun adbGrantCommand(): String =
        "adb shell pm grant ${context.packageName} android.permission.WRITE_SECURE_SETTINGS"

    fun copyAdbCommandToClipboard() {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("ADB Grant Command", adbGrantCommand()))
    }

    fun openWriteSettingsPermission() {
        val intent = Intent(
            Settings.ACTION_MANAGE_WRITE_SETTINGS,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    fun openDisplaySettings() {
        safeStartSettings(Settings.ACTION_DISPLAY_SETTINGS)
    }

    fun openAccessibilitySettings() {
        safeStartSettings(Settings.ACTION_ACCESSIBILITY_SETTINGS)
    }

    fun openDeveloperSettings() {
        safeStartSettings(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)
    }

    fun findInstalledPackage(candidates: List<String>): String? {
        val pm = context.packageManager
        return candidates.firstOrNull { pkg ->
            pm.getLaunchIntentForPackage(pkg) != null
        }
    }

    fun launchGame(candidates: List<String>): Boolean {
        val pkg = findInstalledPackage(candidates) ?: return false
        val launchIntent = context.packageManager.getLaunchIntentForPackage(pkg) ?: return false
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(launchIntent)
        return true
    }

    private fun safeStartSettings(action: String) {
        val intent = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            context.startActivity(
                Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }
}
