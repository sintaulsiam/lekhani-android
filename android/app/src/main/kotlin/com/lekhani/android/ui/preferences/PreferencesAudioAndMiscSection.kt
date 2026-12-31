package com.lekhani.android.ui.preferences

import com.lekhani.android.ui.components.LekhaniSwitch

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SettingsBackupRestore
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Swipe
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VerticalSplit
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.material3.TextButton
import kotlinx.coroutines.launch
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.lekhani.android.data.dictionary.LekhaniDictionaryManager
import com.lekhani.android.data.settings.KeyboardPreferences
import com.lekhani.android.ui.components.SettingsActionRow
import com.lekhani.android.ui.components.SettingsSectionCard
import com.lekhani.android.ui.components.SettingsSwitchRow
import com.lekhani.android.update.AppUpdateManager
import com.lekhani.android.update.UpdateState
import kotlinx.coroutines.Job
import java.util.Locale
import kotlin.math.roundToInt
import com.lekhani.android.feedback.LekhaniFeedbackManager


@Composable
internal fun PreferencesAudioAndMiscSection(
    prefs: KeyboardPreferences,
    dictManager: LekhaniDictionaryManager,
    feedbackManager: LekhaniFeedbackManager,
    isEnglish: Boolean,
    showSound: Boolean,
    showFormFactor: Boolean,
    showTools: Boolean,
    showDictionaryQuickCard: Boolean,
    showPrivacy: Boolean,
    onOpenToolbarCustomizer: () -> Unit,
    onOpenDictionaryManager: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenBackupRestore: (() -> Unit)?,
    onOpenClipboard: (() -> Unit)?,
) {
    val context = LocalContext.current
    val view = LocalView.current
    var formFactor by remember { mutableStateOf(prefs.formFactor) }
    var clipboardRetention by remember { mutableIntStateOf(prefs.clipboardRetentionMinutes) }
    var hapticEnabled by remember { mutableStateOf(prefs.hapticEnabled) }
    var hapticDuration by remember { mutableFloatStateOf(prefs.hapticDurationMs.toFloat()) }
    var soundEnabled by remember { mutableStateOf(prefs.soundEnabled) }
    var soundVolume by remember { mutableFloatStateOf(prefs.soundVolume) }
    var activeSoundPack by remember { mutableStateOf(prefs.soundPack) }
    var voiceMode by remember { mutableStateOf(prefs.voiceRecognitionMode) }
    var voiceAutoPunctuation by remember { mutableStateOf(prefs.voiceAutoPunctuation) }
    DisposableEffect(context) {
        val rawPrefs = com.lekhani.android.data.settings.LekhaniPrefsProvider.getDevicePrefs(context)
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            when (key) {
                KeyboardPreferences.KEY_SOUND_ENABLED -> {
                    soundEnabled = prefs.soundEnabled
                    feedbackManager.updateCache()
                }
                KeyboardPreferences.KEY_SOUND_VOLUME -> {
                    soundVolume = prefs.soundVolume
                    feedbackManager.updateCache()
                }
                KeyboardPreferences.KEY_SOUND_PACK -> {
                    activeSoundPack = prefs.soundPack
                    feedbackManager.updateCache()
                }
                KeyboardPreferences.KEY_HAPTIC_ENABLED -> {
                    hapticEnabled = prefs.hapticEnabled
                    feedbackManager.updateCache()
                }
                KeyboardPreferences.KEY_HAPTIC_DURATION_MS -> {
                    hapticDuration = prefs.hapticDurationMs.toFloat()
                    feedbackManager.updateCache()
                }
                KeyboardPreferences.KEY_FORM_FACTOR -> formFactor = prefs.formFactor
                KeyboardPreferences.KEY_CLIPBOARD_RETENTION_MINUTES -> clipboardRetention = prefs.clipboardRetentionMinutes
                KeyboardPreferences.KEY_VOICE_RECOGNITION_MODE -> voiceMode = prefs.voiceRecognitionMode
                KeyboardPreferences.KEY_VOICE_AUTO_PUNCTUATION -> voiceAutoPunctuation = prefs.voiceAutoPunctuation
            }
        }
        rawPrefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { rawPrefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    var testHapticCounter by remember { mutableIntStateOf(0) }
    val userWordsCount = dictManager.getUserWords().size
    val autocorrectCount = dictManager.getAutocorrectRules().size
    val powerManager = remember { context.getSystemService(android.content.Context.POWER_SERVICE) as? android.os.PowerManager }
    val isIgnoringBattery by remember {
        mutableStateOf(
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                powerManager?.isIgnoringBatteryOptimizations(context.packageName) ?: true
            } else {
                true
            }
        )
    }

        // ── 4. Sound & Haptics Card ─────────────────────────────────────────
        if (showSound) {
            SettingsSectionCard(
                title = if (isEnglish) "Sound & Haptics" else "সাউন্ড ও কম্পন",
                icon = Icons.Filled.Vibration
            ) {

                    // Vibration Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = if (isEnglish) "Vibration" else "ভাইব্রেশন",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                            )
                            Text(
                                text = if (isEnglish) "Vibrate on key press" else "কী চাপলে ভাইব্রেশন হবে",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LekhaniSwitch(
                            checked = hapticEnabled,
                            onCheckedChange = {
                                hapticEnabled = it
                                prefs.hapticEnabled = it
                                feedbackManager.updateCache()
                            }
                        )
                    }

                    if (hapticEnabled) {
                        val strengthLabel = when {
                            hapticDuration <= 15f -> if (isEnglish) "Light" else "হালকা"
                            hapticDuration <= 35f -> if (isEnglish) "Medium" else "মাঝারি"
                            else -> if (isEnglish) "Strong" else "জোরালো"
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isEnglish) "Vibration strength" else "ভাইব্রেশনের মাত্রা",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                            )
                            Text(
                                text = "$strengthLabel (${hapticDuration.toInt()} ms)",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = hapticDuration,
                            onValueChange = {
                                val snapped = ((it / 5f).roundToInt() * 5).coerceIn(5, 60).toFloat()
                                hapticDuration = snapped
                                prefs.hapticDurationMs = snapped.toInt()
                            },
                            onValueChangeFinished = {
                                feedbackManager.updateCache()
                                feedbackManager.onKeyFeedback(view)
                            },
                            valueRange = 5f..60f
                        )
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(3.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                listOf(
                                    10 to (if (isEnglish) "Light 10ms" else "হালকা ১০ms"),
                                    20 to (if (isEnglish) "Med 20ms" else "মাঝারি ২০ms"),
                                    45 to (if (isEnglish) "Strong 45ms" else "জোরালো ৪৫ms")
                                ).forEach { (ms, label) ->
                                    val isSelected = hapticDuration.toInt() == ms
                                    Surface(
                                        shape = CircleShape,
                                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(CircleShape)
                                            .clickable {
                                                hapticDuration = ms.toFloat()
                                                prefs.hapticDurationMs = ms
                                                feedbackManager.updateCache()
                                                feedbackManager.onKeyFeedback(view)
                                            }
                                    ) {
                                        Text(
                                            text = label,
                                            fontSize = 11.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            softWrap = false,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                    // Sound Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = if (isEnglish) "Keypress Sound" else "কী চাপলে শব্দ",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                            )
                            Text(
                                text = if (isEnglish) "Play click sound on key press" else "কী চাপলে অডিও সাউন্ড হবে",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LekhaniSwitch(
                            checked = soundEnabled,
                            onCheckedChange = {
                                soundEnabled = it
                                prefs.soundEnabled = it
                                feedbackManager.updateCache()
                            }
                        )
                    }

                    if (soundEnabled) {
                        // Sound Pack Selector
                        Text(
                            text = if (isEnglish) "Sound Pack" else "সাউন্ড প্যাক",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                        )
                        val packs = listOf(
                            Pair(KeyboardPreferences.SOUND_SYSTEM, if (isEnglish) "System" else "সিস্টেম"),
                            Pair(KeyboardPreferences.SOUND_BUBBLE, if (isEnglish) "Bubble" else "বাবল"),
                            Pair(KeyboardPreferences.SOUND_MECHANICAL, if (isEnglish) "Mechanical" else "মেকানিক্যাল")
                        )
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(3.dp),
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                            packs.forEach { (pack, label) ->
                                val isSel = activeSoundPack == pack
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(CircleShape)
                                        .background(
                                            if (isSel) MaterialTheme.colorScheme.primaryContainer
                                            else Color.Transparent
                                        )
                                        .clickable {
                                            activeSoundPack = pack
                                            prefs.soundPack = pack
                                            feedbackManager.updateCache()
                                            feedbackManager.onKeyFeedback(view)
                                        }
                                        .padding(vertical = 7.dp, horizontal = 2.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Medium,
                                            fontSize = 11.5.sp
                                        ),
                                        color = if (isSel) MaterialTheme.colorScheme.onPrimaryContainer
                                               else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                        }

                        // Sound Volume Slider
                        Text(
                            text = if (isEnglish) "Sound Volume: ${(soundVolume * 100).toInt()}%"
                                   else "শব্দের মাত্রা: ${(soundVolume * 100).toInt()}%",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                        )
                        Slider(
                            value = soundVolume,
                            onValueChange = {
                                soundVolume = it
                                prefs.soundVolume = it
                            },
                            onValueChangeFinished = {
                                feedbackManager.updateCache()
                                feedbackManager.onKeyFeedback(view)
                            },
                            valueRange = 0.1f..1.0f,
                            steps = 8
                        )
                    }
            }

            SettingsSectionCard(
                title = if (isEnglish) "Voice Typing" else "ভয়েস টাইপিং",
                icon = Icons.Filled.Mic
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        val options = listOf(
                            Triple(KeyboardPreferences.VoiceRecognitionMode.ON_DEVICE_ONLY, "On-device", "অফলাইন"),
                            Triple(KeyboardPreferences.VoiceRecognitionMode.AUTO_FALLBACK, "Auto", "অটো"),
                            Triple(KeyboardPreferences.VoiceRecognitionMode.SYSTEM_DEFAULT, "System", "সিস্টেম"),
                        )
                        options.forEach { (mode, en, bn) ->
                            val selected = voiceMode == mode
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(CircleShape)
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primaryContainer
                                        else Color.Transparent
                                    )
                                    .clickable {
                                        voiceMode = mode
                                        prefs.voiceRecognitionMode = mode
                                    }
                                    .padding(vertical = 8.dp, horizontal = 2.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = if (isEnglish) en else bn,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
                Text(
                    text = when (voiceMode) {
                        KeyboardPreferences.VoiceRecognitionMode.ON_DEVICE_ONLY ->
                            if (isEnglish) "Uses downloaded voice packs only."
                            else "শুধুমাত্র ডাউনলোড করা ভয়েস প্যাক ব্যবহার করে।"
                        KeyboardPreferences.VoiceRecognitionMode.AUTO_FALLBACK ->
                            if (isEnglish) "Uses offline packs first, falls back to system speech."
                            else "প্রথমে অফলাইন প্যাক, না থাকলে সিস্টেম ভয়েস ব্যবহার করে।"
                        KeyboardPreferences.VoiceRecognitionMode.SYSTEM_DEFAULT ->
                            if (isEnglish) "Uses Android's built-in speech recognizer."
                            else "অ্যান্ড্রয়েডের ডিফল্ট স্পিচ রিকগনাইজার ব্যবহার করে।"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = if (isEnglish) "Auto punctuation" else "স্বয়ংক্রিয় যতিচিহ্ন",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                        )
                        Text(
                            text = if (isEnglish) "Smart capitalization and punctuation for Bangla & English"
                            else "বাংলা ও ইংরেজির জন্য স্বয়ংক্রিয় যতিচিহ্ন",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    LekhaniSwitch(
                        checked = voiceAutoPunctuation,
                        onCheckedChange = {
                            voiceAutoPunctuation = it
                            prefs.voiceAutoPunctuation = it
                        }
                    )
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 4.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                )

                val isOfflineVoiceFlavor = com.lekhani.android.BuildConfig.FLAVOR.equals("offlineVoice", ignoreCase = true)
                if (!isOfflineVoiceFlavor) {
                    LekhaniVoiceCompanionRow(isEnglish = isEnglish)
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = if (isEnglish) "Offline Packs" else "অফলাইন প্যাক",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (voiceMode == KeyboardPreferences.VoiceRecognitionMode.SYSTEM_DEFAULT) {
                            Text(
                                text = if (isEnglish) "Not used in System mode" else "সিস্টেম মোডে ব্যবহৃত নয়",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    val dlScope = androidx.compose.runtime.rememberCoroutineScope()
                    listOf(
                        Triple(
                            com.lekhani.android.voice.SherpaOnnxPackManager.BENGALI_PACK,
                            "Bengali",
                            "বাংলা",
                        ),
                        Triple(
                            com.lekhani.android.voice.SherpaOnnxPackManager.ENGLISH_PACK,
                            "English",
                            "ইংরেজি",
                        ),
                    ).forEach { (spec, labelEn, labelBn) ->
                        var installed by remember(spec.packId) {
                            mutableStateOf(
                                com.lekhani.android.voice.SherpaOnnxPackManager.isPackInstalled(context, spec.languageTag)
                            )
                        }
                        var downloading by remember(spec.packId) { mutableStateOf(false) }
                        var progress by remember(spec.packId) { mutableFloatStateOf(0f) }
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        text = if (isEnglish) labelEn else labelBn,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = when {
                                            downloading -> "${(progress * 100).toInt()}%"
                                            installed -> if (isEnglish) "Installed · ${spec.approxSizeMb} MB"
                                                         else "ইনস্টল করা · ${spec.approxSizeMb} MB"
                                            else -> "${spec.approxSizeMb} MB"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (installed) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (installed) {
                                    TextButton(
                                        onClick = {
                                            com.lekhani.android.voice.SherpaOnnxPackManager.deletePack(context, spec.languageTag)
                                            installed = false
                                        },
                                        colors = ButtonDefaults.textButtonColors(
                                            contentColor = MaterialTheme.colorScheme.error
                                        )
                                    ) {
                                        Text(if (isEnglish) "Remove" else "মুছুন")
                                    }
                                } else {
                                    FilledTonalButton(
                                        enabled = !downloading,
                                        onClick = {
                                            downloading = true
                                            progress = 0f
                                            dlScope.launch {
                                                val result = com.lekhani.android.voice.SherpaOnnxPackManager
                                                    .downloadAndInstallPack(context, spec.languageTag) { frac ->
                                                        progress = frac
                                                    }
                                                downloading = false
                                                if (result.isSuccess) {
                                                    installed = true
                                                    android.widget.Toast.makeText(
                                                        context,
                                                        if (isEnglish) "Voice pack installed" else "ভয়েস প্যাক ইনস্টল হয়েছে",
                                                        android.widget.Toast.LENGTH_SHORT
                                                    ).show()
                                                } else {
                                                    android.widget.Toast.makeText(
                                                        context,
                                                        result.exceptionOrNull()?.message
                                                            ?: if (isEnglish) "Download failed" else "ডাউনলোড ব্যর্থ হয়েছে",
                                                        android.widget.Toast.LENGTH_SHORT
                                                    ).show()
                                                }
                                            }
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                    ) {
                                        Text(
                                            text = if (downloading) {
                                                if (isEnglish) "Downloading" else "ডাউনলোড"
                                            } else {
                                                if (isEnglish) "Download" else "ডাউনলোড"
                                            },
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                            if (downloading) {
                                androidx.compose.material3.LinearProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 4.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                )

                Text(
                    text = if (isEnglish) "System Voice Packs" else "সিস্টেম ভয়েস প্যাক",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            com.lekhani.android.voice.SystemVoiceAsrEngine.triggerOfflineModelDownload(context, "bn-BD")
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Download,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(text = if (isEnglish) "Bangla" else "বাংলা", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = {
                            com.lekhani.android.voice.SystemVoiceAsrEngine.triggerOfflineModelDownload(context, "en-US")
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Download,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(text = if (isEnglish) "English" else "ইংরেজি", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        // ── 5. Form Factor Card ────────────────────────────────────────────
        if (showFormFactor) {
            SettingsSectionCard(
                title = if (isEnglish) "Form Factor & Modes" else "কীবোর্ড মোড",
                icon = Icons.Filled.Smartphone
            ) {

                    FormFactorPrefOption(
                        title = if (isEnglish) "Standard" else "সাধারণ",
                        subtitle = if (isEnglish) "Full width" else "পূর্ণ প্রস্থ",
                        icon = Icons.Filled.Smartphone,
                        selected = formFactor == KeyboardPreferences.FormFactor.STANDARD,
                        onSelect = {
                            formFactor = KeyboardPreferences.FormFactor.STANDARD
                            prefs.formFactor = KeyboardPreferences.FormFactor.STANDARD
                        }
                    )
                    FormFactorPrefOption(
                        title = if (isEnglish) "One-Handed" else "একহাতে ব্যবহার",
                        subtitle = if (isEnglish) "Compact side dock" else "এক হাতে টাইপিং",
                        icon = Icons.Filled.Smartphone,
                        selected = formFactor == KeyboardPreferences.FormFactor.ONE_HANDED_RIGHT || formFactor == KeyboardPreferences.FormFactor.ONE_HANDED_LEFT,
                        onSelect = {
                            formFactor = KeyboardPreferences.FormFactor.ONE_HANDED_RIGHT
                            prefs.formFactor = KeyboardPreferences.FormFactor.ONE_HANDED_RIGHT
                        }
                    )
                    FormFactorPrefOption(
                        title = if (isEnglish) "Floating" else "ভাসমান",
                        subtitle = if (isEnglish) "Movable mini keyboard" else "যেকোনো জায়গায় সরানো যায়",
                        icon = Icons.Filled.PictureInPictureAlt,
                        selected = formFactor == KeyboardPreferences.FormFactor.FLOATING,
                        onSelect = {
                            formFactor = KeyboardPreferences.FormFactor.FLOATING
                            prefs.formFactor = KeyboardPreferences.FormFactor.FLOATING
                        }
                    )
                    FormFactorPrefOption(
                        title = if (isEnglish) "Split" else "বিভক্ত",
                        subtitle = if (isEnglish) "Two-thumb layout for wide screens" else "বড় স্ক্রিনের জন্য দুই ভাগ",
                        icon = Icons.Filled.VerticalSplit,
                        selected = formFactor == KeyboardPreferences.FormFactor.SPLIT,
                        onSelect = {
                            formFactor = KeyboardPreferences.FormFactor.SPLIT
                            prefs.formFactor = KeyboardPreferences.FormFactor.SPLIT
                        }
                    )
            }
        }

        // ── 6. Tools & Vocabulary Card ─────────────────────────────────────
        if (showTools) {
            SettingsSectionCard(
                title = if (isEnglish) "Tools & Vocabulary" else "টুলস ও শব্দকোষ",
                icon = Icons.Filled.Book
            ) {

                    // Toolbar customizer button
                    SettingsActionRow(
                        title = if (isEnglish) "Strip Toolbar" else "টুলবার বিন্যাস",
                        actionLabel = if (isEnglish) "Customize" else "সাজান",
                        onClick = onOpenToolbarCustomizer
                    )

                    if (!showDictionaryQuickCard) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                        SettingsActionRow(
                            title = if (isEnglish) "Personal Dictionary ($userWordsCount)" else "ব্যক্তিগত ডিকশনারি ($userWordsCount)",
                            actionLabel = if (isEnglish) "Manage" else "ব্যবস্থাপনা",
                            onClick = onOpenDictionaryManager
                        )
                    }

                    if (onOpenBackupRestore != null) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                        // Backup & Restore
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = if (isEnglish) "Backup & Restore" else "ব্যাকআপ ও রিস্টোর",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                                )
                                Text(
                                    text = if (isEnglish) "Export or restore memory, shortcuts & settings" else "টাইপিং স্মৃতি, শর্টকাট ও সেটিংস ব্যাকআপ নিন",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            FilledTonalButton(
                                onClick = onOpenBackupRestore,
                                shape = CircleShape
                            ) {
                                Text(if (isEnglish) "Backup" else "ব্যাকআপ")
                            }
                        }
                    }
            }
        }

        // ── 7. Privacy & About Card ─────────────────────────────────────────
        if (showPrivacy) {
            SettingsSectionCard(
                title = if (isEnglish) "Privacy & About" else "গোপনীয়তা ও পরিচিতি",
                icon = Icons.Filled.Security
            ) {
                Text(
                    text = if (isEnglish) "Keystrokes and learned words stay on your device."
                           else "টাইপিং ও ব্যক্তিগত শব্দ শুধু আপনার ডিভাইসেই থাকে।",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                SettingsActionRow(
                    title = if (isEnglish) "About & Updates" else "পরিচিতি ও আপডেট",
                    subtitle = "v${com.lekhani.android.BuildConfig.VERSION_NAME}",
                    actionLabel = if (isEnglish) "Open" else "খুলুন",
                    onClick = onOpenAbout
                )
            }
        }

}

@Composable
internal fun FormFactorPrefOption(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onSelect),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f) else Color.Transparent
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                        else MaterialTheme.colorScheme.surfaceContainerHigh
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            RadioButton(
                selected = selected,
                onClick = onSelect
            )
        }
    }
}

@Composable
private fun LekhaniVoiceCompanionRow(isEnglish: Boolean) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()

    var installedVersion by remember {
        mutableStateOf(
            AppUpdateManager.getInstalledPackageVersion(
                context,
                AppUpdateManager.VOICE_COMPANION_PACKAGE,
            )
        )
    }
    var updateState by remember { mutableStateOf<UpdateState>(UpdateState.Idle) }
    var downloadJob by remember { mutableStateOf<Job?>(null) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val latestInstalled = AppUpdateManager.getInstalledPackageVersion(
                    context,
                    AppUpdateManager.VOICE_COMPANION_PACKAGE,
                )
                val wasInstalled = installedVersion
                installedVersion = latestInstalled
                val ready = updateState as? UpdateState.ReadyToInstall
                if (ready != null && latestInstalled != null &&
                    !AppUpdateManager.isVersionNewer(ready.info.versionName, latestInstalled)
                ) {
                    updateState = UpdateState.Idle
                } else if (wasInstalled == null && latestInstalled != null && updateState is UpdateState.Error) {
                    updateState = UpdateState.Idle
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val companionInstalled = installedVersion != null

    fun openCompanion() {
        runCatching {
            val intent = android.content.Intent().apply {
                component = android.content.ComponentName(
                    AppUpdateManager.VOICE_COMPANION_PACKAGE,
                    "com.lekhani.voice.VoiceSettingsActivity",
                )
                addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun openReleasesFallback() {
        runCatching {
            val intent = android.content.Intent(
                android.content.Intent.ACTION_VIEW,
                android.net.Uri.parse("https://github.com/sintaulsiam/lekhani-android/releases"),
            ).apply { addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK) }
            context.startActivity(intent)
        }
    }

    fun startDownload(info: com.lekhani.android.update.ReleaseInfo) {
        downloadJob?.cancel()
        updateState = UpdateState.Downloading(info, 0, 0L, info.fileSize)
        downloadJob = coroutineScope.launch {
            val result = AppUpdateManager.downloadApk(
                context = context,
                info = info,
                expectedPackageName = AppUpdateManager.VOICE_COMPANION_PACKAGE,
            ) { pct, read, total ->
                updateState = UpdateState.Downloading(info, pct, read, total)
            }
            result.fold(
                onSuccess = { apkFile ->
                    updateState = UpdateState.ReadyToInstall(info, apkFile)
                    if (AppUpdateManager.canInstallPackages(context)) {
                        AppUpdateManager.triggerInstall(context, apkFile).onFailure { err ->
                            updateState = UpdateState.Error(
                                err.localizedMessage ?: if (isEnglish) "Install failed" else "ইনস্টল ব্যর্থ হয়েছে",
                                isNetworkError = false,
                            )
                        }
                    }
                },
                onFailure = { err ->
                    if (err is kotlinx.coroutines.CancellationException) return@fold
                    updateState = UpdateState.Error(
                        err.localizedMessage ?: if (isEnglish) "Download failed" else "ডাউনলোড ব্যর্থ হয়েছে",
                    )
                },
            )
        }
    }

    fun checkAndOptionallyDownload(autoDownloadIfMissing: Boolean) {
        updateState = UpdateState.Checking
        coroutineScope.launch {
            val result = AppUpdateManager.fetchLatestVoiceRelease()
            result.fold(
                onSuccess = { info ->
                    val currentVer = AppUpdateManager.getInstalledPackageVersion(
                        context,
                        AppUpdateManager.VOICE_COMPANION_PACKAGE,
                    )
                    installedVersion = currentVer
                    val isNewer = currentVer == null || AppUpdateManager.isVersionNewer(info.versionName, currentVer)
                    if (autoDownloadIfMissing && currentVer == null) {
                        startDownload(info)
                    } else {
                        updateState = UpdateState.Available(info, isNewer)
                    }
                },
                onFailure = { err ->
                    updateState = UpdateState.Error(
                        err.localizedMessage ?: if (isEnglish) "Could not reach GitHub" else "গিটহাবে সংযোগ করা যায়নি",
                    )
                },
            )
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = "Lekhani Voice",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val statusText: String
                val statusColor: Color
                when (val state = updateState) {
                    is UpdateState.Checking -> {
                        statusText = if (isEnglish) "Checking for updates..." else "আপডেট যাচাই করা হচ্ছে..."
                        statusColor = MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    is UpdateState.Available -> {
                        if (state.isNewer) {
                            statusText = if (isEnglish) "Update available · v${state.info.versionName}"
                                         else "আপডেট আছে · v${state.info.versionName}"
                            statusColor = MaterialTheme.colorScheme.primary
                        } else {
                            statusText = if (isEnglish) "Up to date · v${installedVersion ?: state.info.versionName}"
                                         else "হালনাগাদ · v${installedVersion ?: state.info.versionName}"
                            statusColor = MaterialTheme.colorScheme.primary
                        }
                    }
                    is UpdateState.Downloading -> {
                        val dlMb = String.format(Locale.US, "%.1f", state.bytesDownloaded / (1024f * 1024f))
                        val totalText = if (state.totalBytes > 0L) {
                            " / ${String.format(Locale.US, "%.1f", state.totalBytes / (1024f * 1024f))} MB"
                        } else ""
                        statusText = if (isEnglish) "Downloading $dlMb$totalText MB (${state.progressPercent}%)"
                                     else "ডাউনলোড হচ্ছে $dlMb$totalText MB (${state.progressPercent}%)"
                        statusColor = MaterialTheme.colorScheme.primary
                    }
                    is UpdateState.ReadyToInstall -> {
                        statusText = if (isEnglish) "Ready to install · v${state.info.versionName}"
                                     else "ইনস্টলের জন্য প্রস্তুত · v${state.info.versionName}"
                        statusColor = MaterialTheme.colorScheme.primary
                    }
                    is UpdateState.Error -> {
                        statusText = state.message
                        statusColor = MaterialTheme.colorScheme.error
                    }
                    is UpdateState.Idle -> {
                        statusText = if (companionInstalled) {
                            val ver = installedVersion?.let { " · v$it" }.orEmpty()
                            if (isEnglish) "Installed$ver" else "ইনস্টল করা আছে$ver"
                        } else {
                            if (isEnglish) "Optional offline voice app" else "ঐচ্ছিক অফলাইন ভয়েস অ্যাপ"
                        }
                        statusColor = if (companionInstalled) MaterialTheme.colorScheme.primary
                                      else MaterialTheme.colorScheme.onSurfaceVariant
                    }
                }
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodySmall,
                    color = statusColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                when (val state = updateState) {
                    is UpdateState.Checking -> {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                        )
                    }
                    is UpdateState.Downloading -> {
                        IconButton(
                            onClick = {
                                downloadJob?.cancel()
                                downloadJob = null
                                updateState = UpdateState.Idle
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = if (isEnglish) "Cancel download" else "ডাউনলোড বাতিল করুন",
                            )
                        }
                    }
                    is UpdateState.ReadyToInstall -> {
                        Button(
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            onClick = {
                                AppUpdateManager.triggerInstall(context, state.apkFile).onFailure { err ->
                                    updateState = UpdateState.Error(
                                        err.localizedMessage ?: if (isEnglish) "Install failed" else "ইনস্টল ব্যর্থ হয়েছে",
                                        isNetworkError = false,
                                    )
                                }
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Filled.InstallMobile,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isEnglish) "Install" else "ইনস্টল", maxLines = 1)
                        }
                    }
                    is UpdateState.Available -> {
                        if (state.isNewer) {
                            Button(
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                onClick = { startDownload(state.info) },
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Download,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (companionInstalled) {
                                        if (isEnglish) "Update" else "আপডেট"
                                    } else {
                                        if (isEnglish) "Install" else "ইনস্টল"
                                    },
                                    maxLines = 1,
                                )
                            }
                        } else if (companionInstalled) {
                            FilledTonalButton(
                                shape = RoundedCornerShape(10.dp),
                                onClick = { openCompanion() },
                            ) {
                                Text(if (isEnglish) "Open" else "খুলুন", maxLines = 1)
                            }
                        }
                    }
                    is UpdateState.Error -> {
                        TextButton(
                            onClick = { openReleasesFallback() },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        ) {
                            Text(if (isEnglish) "Web" else "ওয়েব", maxLines = 1)
                        }
                        OutlinedButton(
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            onClick = { checkAndOptionallyDownload(autoDownloadIfMissing = !companionInstalled) },
                        ) {
                            Text(if (isEnglish) "Retry" else "আবার চেষ্টা", maxLines = 1)
                        }
                    }
                    is UpdateState.Idle -> {
                        if (companionInstalled) {
                            IconButton(
                                onClick = { checkAndOptionallyDownload(autoDownloadIfMissing = false) },
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = if (isEnglish) "Check for Lekhani Voice updates"
                                                         else "লেখনী ভয়েস আপডেট যাচাই করুন",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            FilledTonalButton(
                                shape = RoundedCornerShape(10.dp),
                                onClick = { openCompanion() },
                            ) {
                                Text(if (isEnglish) "Open" else "খুলুন", maxLines = 1)
                            }
                        } else {
                            OutlinedButton(
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                onClick = { checkAndOptionallyDownload(autoDownloadIfMissing = true) },
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Download,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (isEnglish) "Install" else "ইনস্টল", maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        val downloading = updateState as? UpdateState.Downloading
        if (downloading != null) {
            LinearProgressIndicator(
                progress = { (downloading.progressPercent / 100f).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(4.dp)),
                strokeCap = StrokeCap.Round,
            )
        }
    }
}
