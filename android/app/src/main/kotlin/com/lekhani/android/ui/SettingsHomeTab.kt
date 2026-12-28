package com.lekhani.android.ui

import android.content.Context
import android.content.SharedPreferences
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.lekhani.android.data.dictionary.LekhaniDictionaryManager
import com.lekhani.android.data.settings.KeyboardPreferences
import com.lekhani.android.ime.ThemeSyncController
import com.lekhani.android.ffi.LekhaniLayoutType
import com.lekhani.android.model.LayoutRegistry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal fun resolveSavedActiveLayout(prefs: SharedPreferences): LekhaniLayoutType {
    val fallback = LayoutRegistry.defaultActiveLayoutForLocale()
    val name = prefs.getString(LayoutRegistry.PREF_ACTIVE_LAYOUT, null) ?: return fallback
    return runCatching { LekhaniLayoutType.valueOf(name) }.getOrDefault(fallback)
}

internal fun queryImeEnabledAndDefault(context: Context): Pair<Boolean, Boolean> {
    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        ?: return Pair(false, false)
    val pkg = context.packageName
    val enabled = imm.enabledInputMethodList.any { it.packageName == pkg }
    val activeId = Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.DEFAULT_INPUT_METHOD
    ) ?: ""
    val isDefault = activeId.startsWith("$pkg/")
    return Pair(enabled, isDefault)
}

@Composable
internal fun rememberImeStatus(context: Context): Pair<Boolean, Boolean> {
    var status by remember { mutableStateOf(queryImeEnabledAndDefault(context)) }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                status = queryImeEnabledAndDefault(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        val settingsObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                status = queryImeEnabledAndDefault(context)
            }
        }
        val cr = context.contentResolver
        runCatching {
            cr.registerContentObserver(
                Settings.Secure.getUriFor(Settings.Secure.DEFAULT_INPUT_METHOD),
                false,
                settingsObserver
            )
            cr.registerContentObserver(
                Settings.Secure.getUriFor(Settings.Secure.ENABLED_INPUT_METHODS),
                false,
                settingsObserver
            )
        }

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching { cr.unregisterContentObserver(settingsObserver) }
        }
    }
    return status
}

@Composable
internal fun SettingsHomeHub(
    context: Context,
    prefs: SharedPreferences,
    keyboardPrefs: KeyboardPreferences,
    dictManager: LekhaniDictionaryManager,
    isEnglish: Boolean,
    onOpenImeSettings: () -> Unit,
    onOpenImePicker: () -> Unit,
    onNavigateTab: (Int) -> Unit,
    onOpenPrefCategory: (Int) -> Unit,
    onSearchInPreferences: (String) -> Unit,
    onOpenTestTyping: () -> Unit,
    onOpenClipboard: () -> Unit,
    onOpenToolbarCustomizer: () -> Unit,
    onOpenDictionaryManager: () -> Unit,
    onOpenBackupRestore: () -> Unit,
    onOpenAbout: () -> Unit,
    onRunWizard: () -> Unit,
) {
    val (isEnabled, isActive) = rememberImeStatus(context)

    var query by remember { mutableStateOf("") }
    val activeLayout = remember(prefs) { resolveSavedActiveLayout(prefs) }
    val enabledLayoutsCount = remember(prefs) {
        LayoutRegistry.parseEnabledLayouts(prefs.getString(LayoutRegistry.PREF_ENABLED_LAYOUTS, null)).size
    }
    val activeLayoutName = remember(activeLayout, isEnglish) {
        if (isEnglish) LayoutRegistry.getEnglishName(activeLayout) else LayoutRegistry.getBengaliName(activeLayout)
    }
    val activeTheme = remember(keyboardPrefs.themeId) {
        ThemeSyncController.resolveActiveTheme(context, keyboardPrefs)
    }
    val activeThemeName = if (isEnglish) activeTheme.nameEnglish else activeTheme.nameBengali
    val appThemeModeLabel = when (keyboardPrefs.appThemeMode) {
        KeyboardPreferences.AppThemeMode.LIGHT -> if (isEnglish) "Light" else "লাইট"
        KeyboardPreferences.AppThemeMode.DARK -> if (isEnglish) "Dark" else "ডার্ক"
        KeyboardPreferences.AppThemeMode.DYNAMIC -> if (isEnglish) "Dynamic" else "ডায়নামিক"
        KeyboardPreferences.AppThemeMode.MATCH_KEYBOARD -> if (isEnglish) "Sync" else "সিঙ্ক"
        KeyboardPreferences.AppThemeMode.SYSTEM -> if (isEnglish) "System" else "সিস্টেম"
    }
    val hapticsBadge = remember(keyboardPrefs.hapticEnabled, keyboardPrefs.soundEnabled, isEnglish) {
        val vib = keyboardPrefs.hapticEnabled
        val snd = keyboardPrefs.soundEnabled
        when {
            vib && snd -> if (isEnglish) "On" else "চালু"
            vib -> if (isEnglish) "Vibrate" else "কম্পন"
            snd -> if (isEnglish) "Sound" else "সাউন্ড"
            else -> if (isEnglish) "Silent" else "নীরব"
        }
    }
    val dictWordCount by produceState(initialValue = -1, dictManager) {
        value = withContext(Dispatchers.IO) {
            runCatching { dictManager.getUserWords().size }.getOrDefault(0)
        }
    }
    val clipboardRetentionLabel = remember(keyboardPrefs.clipboardRetentionMinutes, isEnglish) {
        val mins = keyboardPrefs.clipboardRetentionMinutes
        when {
            mins <= 0 -> if (isEnglish) "Forever" else "স্থায়ী"
            mins >= 60 && mins % 60 == 0 -> if (isEnglish) "${mins / 60}h" else "${mins / 60}ঘ"
            else -> if (isEnglish) "${mins}m" else "${mins}মি"
        }
    }
    val supportsPhoneticModes = activeLayout == LekhaniLayoutType.AVRO || activeLayout == LekhaniLayoutType.LPS_PHONETIC

    data class HubItem(
        val title: String,
        val subtitle: String,
        val icon: ImageVector,
        val keywords: String,
        val badge: String? = null,
        val onClick: () -> Unit,
    )

    data class HubSection(
        val label: String,
        val items: List<HubItem>,
    )

    val typingSection = HubSection(
        label = if (isEnglish) "Typing" else "টাইপিং",
        items = listOf(
            HubItem(
                title = if (isEnglish) "Languages & Layouts" else "ভাষা ও লেআউট",
                subtitle = if (supportsPhoneticModes) {
                    if (isEnglish) "$activeLayoutName · Smart / Classic" else "$activeLayoutName · স্মার্ট / ক্লাসিক"
                } else {
                    if (isEnglish) "Active: $activeLayoutName" else "সক্রিয়: $activeLayoutName"
                },
                icon = Icons.Filled.Keyboard,
                keywords = "layout language avro lps classic smart probaho national probhat gboard",
                badge = if (isEnglish) "$enabledLayoutsCount active" else "$enabledLayoutsCount টি",
                onClick = { onNavigateTab(1) }
            ),
            HubItem(
                title = if (isEnglish) "Smart Input & Gestures" else "স্মার্ট ইনপুট ও জেশ্চার",
                subtitle = if (isEnglish) "Autocorrect, height, swipe & number row" else "অটো-কারেক্ট, উচ্চতা, সোয়াইপ ও সংখ্যা সারি",
                icon = Icons.Filled.Tune,
                keywords = "typing autocorrect height swipe gesture number row smart input",
                onClick = { onNavigateTab(3) }
            ),
            HubItem(
                title = if (isEnglish) "Toolbar & Quick Tools" else "টুলবার ও কুইক টুলস",
                subtitle = if (isEnglish) "Customize top strip shortcuts" else "কীবোর্ডের উপরের শর্টকাট সাজান",
                icon = Icons.Filled.Edit,
                keywords = "toolbar tools shortcuts",
                onClick = onOpenToolbarCustomizer
            ),
        )
    )

    val lookAndFeelSection = HubSection(
        label = if (isEnglish) "Look & Feel" else "লুক ও অনুভূতি",
        items = listOf(
            HubItem(
                title = if (isEnglish) "Theme Studio" else "থিম স্টুডিও",
                subtitle = if (isEnglish) "Active: $activeThemeName" else "সক্রিয়: $activeThemeName",
                icon = Icons.Filled.Palette,
                keywords = "theme color dark light material you rgb",
                badge = appThemeModeLabel,
                onClick = { onNavigateTab(2) }
            ),
            HubItem(
                title = if (isEnglish) "Haptics & Sound" else "কম্পন ও সাউন্ড",
                subtitle = if (isEnglish) "Key vibration, sound packs & volume" else "কী ভাইব্রেশন, সাউন্ড প্যাক ও ভলিউম",
                icon = Icons.AutoMirrored.Filled.VolumeUp,
                keywords = "haptic vibration sound volume tactile bubble mechanical",
                badge = hapticsBadge,
                onClick = { onOpenPrefCategory(4) }
            ),
        )
    )

    val dataSection = HubSection(
        label = if (isEnglish) "Your Data" else "আপনার ডেটা",
        items = listOf(
            HubItem(
                title = if (isEnglish) "Personal Dictionary" else "ব্যক্তিগত শব্দকোষ",
                subtitle = if (isEnglish) "Custom words & text shortcuts" else "নিজস্ব শব্দ ও টেক্সট শর্টকাট",
                icon = Icons.AutoMirrored.Filled.MenuBook,
                keywords = "dictionary words shortcuts custom learned",
                badge = if (dictWordCount >= 0) {
                    if (isEnglish) "$dictWordCount words" else "$dictWordCount টি"
                } else null,
                onClick = onOpenDictionaryManager
            ),
            HubItem(
                title = if (isEnglish) "Clipboard Manager" else "ক্লিপবোর্ড ম্যানেজার",
                subtitle = if (isEnglish) "Pinned clips, history & retention" else "পিন করা ক্লিপ, ইতিহাস ও সময়সীমা",
                icon = Icons.AutoMirrored.Filled.Assignment,
                keywords = "clipboard paste pin history",
                badge = clipboardRetentionLabel,
                onClick = onOpenClipboard
            ),
            HubItem(
                title = if (isEnglish) "Backup & Restore" else "ব্যাকআপ ও রিস্টোর",
                subtitle = if (isEnglish) "Save or restore settings and learned memory" else "সেটিংস ও শেখা শব্দ ব্যাকআপ বা রিস্টোর করুন",
                icon = Icons.Filled.ContentCopy,
                keywords = "backup restore export import",
                onClick = onOpenBackupRestore
            ),
        )
    )

    val sections = listOf(typingSection, lookAndFeelSection, dataSection)
    val allItems = sections.flatMap { it.items }

    val filtered = if (query.isBlank()) {
        null
    } else {
        val q = query.trim().lowercase()
        val matched = allItems.filter {
            it.title.lowercase().contains(q) ||
                it.subtitle.lowercase().contains(q) ||
                it.keywords.contains(q)
        }
        if (matched.isNotEmpty()) {
            matched
        } else {
            listOf(
                HubItem(
                    title = if (isEnglish) "Search \"$query\" in Preferences" else "পছন্দে \"$query\" খুঁজুন",
                    subtitle = if (isEnglish) "Open full Typing, Gestures, Sound & Display settings" else "টাইপিং, জেশ্চার, সাউন্ড ও ডিসপ্লে সেটিংসে যান",
                    icon = Icons.Filled.Search,
                    keywords = q,
                    onClick = { onSearchInPreferences(query.trim()) }
                )
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Priority #1: Auto-collapsing IME status / activation banner ABOVE search
        if (isEnabled && isActive) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (isEnglish) "Active Keyboard · 100% Offline" else "সক্রিয় কীবোর্ড · শতভাগ অফলাইন",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    FilledTonalButton(
                        onClick = onOpenTestTyping,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                        modifier = Modifier.height(30.dp)
                    ) {
                        Text(
                            text = if (isEnglish) "Test" else "পরীক্ষা",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        } else {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text(
                            text = if (!isEnabled) {
                                if (isEnglish) "Enable Lekhani Keyboard" else "লেখনী কীবোর্ড চালু করুন"
                            } else {
                                if (isEnglish) "Select Lekhani as Active" else "লেখনী কীবোর্ড নির্বাচন করুন"
                            },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            text = if (isEnglish) "Tap to complete activation" else "সক্রিয় করতে ট্যাপ করুন",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                        )
                    }
                    Button(
                        onClick = { if (!isEnabled) onOpenImeSettings() else onOpenImePicker() },
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                        modifier = Modifier.height(36.dp),
                    ) {
                        Text(
                            text = if (!isEnabled) (if (isEnglish) "Enable" else "চালু করুন") else (if (isEnglish) "Select" else "বেছে নিন"),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        )
                    }
                }
            }
        }

        // Search pill
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text(
                            text = if (isEnglish) "Search settings..." else "সেটিংস খুঁজুন...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }, modifier = Modifier.size(28.dp)) {
                        Icon(
                            imageVector = Icons.Filled.Clear,
                            contentDescription = if (isEnglish) "Clear" else "মুছুন",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // Grouped M3 Expressive surfaceContainerLow items (24dp outer, 8dp inner corners)
        @Composable
        fun renderHubGroup(groupItems: List<HubItem>) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                groupItems.forEachIndexed { idx, item ->
                    val topRadius = if (idx == 0) 24.dp else 8.dp
                    val bottomRadius = if (idx == groupItems.lastIndex) 24.dp else 8.dp
                    val rowShape = RoundedCornerShape(
                        topStart = topRadius,
                        topEnd = topRadius,
                        bottomStart = bottomRadius,
                        bottomEnd = bottomRadius
                    )
                    Surface(
                        shape = rowShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(rowShape)
                            .clickable { item.onClick() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (!item.badge.isNullOrBlank()) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                ) {
                                    Text(
                                        text = item.badge,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        maxLines = 1,
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        if (filtered != null) {
            renderHubGroup(filtered)
        } else {
            sections.forEach { section ->
                Text(
                    text = section.label,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 12.dp, top = 4.dp, bottom = 0.dp)
                )
                renderHubGroup(section.items)
            }

            // Demoted subtle footer row: Setup Wizard & About
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onRunWizard() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isEnglish) "Setup Wizard" else "সেটআপ উইজার্ড",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onOpenAbout() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isEnglish) "About Lekhani" else "লেখনী পরিচিতি",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
