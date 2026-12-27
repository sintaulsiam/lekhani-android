package com.lekhani.android.voice

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.lekhani.android.data.settings.KeyboardPreferences
import java.util.concurrent.atomic.AtomicReference

/**
 * MicPermissionActivity
 * Zero-UI transparent trampoline activity that launches Android's native
 * `RECORD_AUDIO` runtime permission dialog from `LekhaniInputMethodService`.
 *
 * Runs in the default IME process, excluded from Recents, and finishes immediately
 * after handling the user's choice.
 */
class MicPermissionActivity : ComponentActivity() {

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            consumeCallback()?.invoke()
        } else {
            val isEnglish = runCatching { KeyboardPreferences.get(this).uiLanguage == "en" }
                .getOrDefault(true)
            val permanentlyDenied = !shouldShowRequestPermissionRationale(Manifest.permission.RECORD_AUDIO)
            if (permanentlyDenied) {
                val msg = if (isEnglish) {
                    "Allow Microphone in App Settings for voice typing"
                } else {
                    "ভয়েস টাইপিংয়ের জন্য অ্যাপ সেটিংস থেকে মাইক্রোফোন চালু করুন"
                }
                Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
                runCatching {
                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.fromParts("package", packageName, null)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    startActivity(intent)
                }
            } else {
                val msg = if (isEnglish) {
                    "Microphone permission denied"
                } else {
                    "মাইক্রোফোন অনুমতি দেওয়া হয়নি"
                }
                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
            }
        }
        finishSilently()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            consumeCallback()?.invoke()
            finishSilently()
            return
        }
        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }

    override fun onDestroy() {
        if (!isChangingConfigurations) {
            onGrantedCallback.set(null)
        }
        super.onDestroy()
    }

    private fun finishSilently() {
        onGrantedCallback.set(null)
        finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)
    }

    companion object {
        private val onGrantedCallback = AtomicReference<(() -> Unit)?>(null)

        private fun consumeCallback(): (() -> Unit)? = onGrantedCallback.getAndSet(null)

        fun launch(context: android.content.Context, onGranted: () -> Unit) {
            onGrantedCallback.set(onGranted)
            val intent = Intent(context, MicPermissionActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_NO_ANIMATION or
                        Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS,
                )
            }
            context.startActivity(intent)
        }
    }
}
