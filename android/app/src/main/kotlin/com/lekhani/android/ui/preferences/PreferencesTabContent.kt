package com.lekhani.android.ui.preferences

import com.lekhani.android.ui.components.LekhaniSwitch

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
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
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lekhani.android.data.dictionary.LekhaniDictionaryManager
import com.lekhani.android.data.settings.KeyboardPreferences
import com.lekhani.android.ui.components.SettingsActionRow
import com.lekhani.android.ui.components.SettingsSectionCard
import com.lekhani.android.ui.components.SettingsSwitchRow
import kotlin.math.roundToInt
import com.lekhani.android.feedback.LekhaniFeedbackManager

/**
 * Filter categories for organizing preferences cleanly.
 */
private enum class PrefCategory(val titleEn: String, val titleBn: String) {
    ALL("All", "সকল"),
    TYPING("Typing", "টাইপিং"),
    GESTURES("Gestures", "জেশ্চার"),
    DISPLAY("Display", "ডিসপ্লে"),
    SOUND("Sound & Haptics", "সাউন্ড ও কম্পন"),
    FORM_FACTOR("Modes", "কীবোর্ড মোড"),
    TOOLS("Tools & Privacy", "টুলস ও নিরাপত্তা")
}

/**
 * PreferencesTabContent
 * Unified Material 3 Preferences screen with live search and category pill navigation:
 * 1. App Theme Mode & Display Appearance
 * 2. General Typing, Numbers & Punctuation
 * 3. Gestures (Spacebar swipe, Backspace swipe-delete, Glide typing)
 * 4. Display & Keycap Customization (Fonts, Subscript hints, Popups)
 * 5. Sound & Haptic Vibration Feedback
 * 6. Form Factors & Sizing (One-handed, Floating, Split)
 * 7. Tools & Privacy (Dictionary, Typo learning, Zero-telemetry)
 */
@Composable
fun PreferencesTabContent(
    prefs: KeyboardPreferences,
    dictManager: LekhaniDictionaryManager,
    isEnglish: Boolean = false,
    onOpenToolbarCustomizer: () -> Unit,
    onOpenDictionaryManager: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenBackupRestore: (() -> Unit)? = null,
    onOpenClipboard: (() -> Unit)? = null,
    onOpenLayoutsTab: (() -> Unit)? = null,
    onAppThemeModeChanged: ((KeyboardPreferences.AppThemeMode) -> Unit)? = null,
    initialSearchQuery: String = "",
    initialCategoryIndex: Int = 1,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()

    var searchQuery by remember(initialSearchQuery) { mutableStateOf(initialSearchQuery) }
    var selectedCategory by remember(initialCategoryIndex) {
        mutableStateOf(PrefCategory.values().getOrElse(initialCategoryIndex) { PrefCategory.TYPING })
    }

    var appThemeMode by remember { mutableStateOf(prefs.appThemeMode) }
    var formFactor by remember { mutableStateOf(prefs.formFactor) }
    var spacebarSwipeMode by remember { mutableStateOf(prefs.spacebarSwipeMode) }
    var volumeKeyCursorMode by remember { mutableStateOf(prefs.volumeKeyCursorMode) }
    var bottomRowKeyMode by remember { mutableStateOf(prefs.bottomRowKeyMode) }
    var swipeToDelete by remember { mutableStateOf(prefs.swipeToDeleteEnabled) }
    var glideTyping by remember { mutableStateOf(prefs.glideTypingEnabled) }
    var spacebarAutocomplete by remember { mutableStateOf(prefs.spacebarAutocompleteEnabled) }
    var autoLearnWords by remember { mutableStateOf(prefs.autoLearnWordsEnabled) }
    var doubleSpaceDari by remember { mutableStateOf(prefs.doubleSpaceDariEnabled) }
    var codeShield by remember { mutableStateOf(prefs.codeShieldEnabled) }
    var smartPunctuationSpacing by remember { mutableStateOf(prefs.smartPunctuationSpacing) }
    var showDedicatedNumberRow by remember { mutableStateOf(prefs.showDedicatedNumberRow) }
    var candidateStripEnabled by remember { mutableStateOf(prefs.candidateStripEnabled) }
    var autocorrectEnabled by remember { mutableStateOf(prefs.autocorrectEnabled) }
    var nextWordPredictionEnabled by remember { mutableStateOf(prefs.nextWordPredictionEnabled) }
    var autoSwitchNumpad by remember { mutableStateOf(prefs.autoSwitchNumpad) }
    var showKeyPreviews by remember { mutableStateOf(prefs.showKeyPreviews) }
    var showLayoutNameOnSpacebar by remember { mutableStateOf(prefs.showLayoutNameOnSpacebar) }
    var keyGlowRipple by remember { mutableStateOf(prefs.keyGlowRippleEnabled) }
    var showKeyHints by remember { mutableStateOf(prefs.showKeyHints) }
    var swipeUpFlickEnabled by remember { mutableStateOf(prefs.swipeUpFlickEnabled) }
    var longPressClipboardShortcuts by remember { mutableStateOf(prefs.longPressClipboardShortcuts) }

    var smartInitialKarEnabled by remember { mutableStateOf(prefs.smartInitialKarEnabled) }
    var hasantaConjunctsEnabled by remember { mutableStateOf(prefs.hasantaConjunctsEnabled) }
    var geminateDoubleTapEnabled by remember { mutableStateOf(prefs.geminateDoubleTapEnabled) }
    var hasantaHapticEnabled by remember { mutableStateOf(prefs.hasantaHapticEnabled) }

    var fontStyle by remember { mutableStateOf(prefs.fontStyle) }
    var fontScale by remember { mutableFloatStateOf(prefs.fontScale) }
    var bottomChinPadding by remember { mutableFloatStateOf(prefs.bottomChinPadding) }
    var clipboardRetention by remember { mutableIntStateOf(prefs.clipboardRetentionMinutes) }

    var hapticEnabled by remember { mutableStateOf(prefs.hapticEnabled) }
    var hapticDuration by remember { mutableFloatStateOf(prefs.hapticDurationMs.toFloat()) }

    var soundEnabled by remember { mutableStateOf(prefs.soundEnabled) }
    var soundVolume by remember { mutableFloatStateOf(prefs.soundVolume) }
    var activeSoundPack by remember { mutableStateOf(prefs.soundPack) }

    val context = LocalContext.current
    val view = LocalView.current
    val feedbackManager = remember { LekhaniFeedbackManager(context) }
    var testHapticCounter by remember { mutableIntStateOf(0) }

    DisposableEffect(Unit) {
        onDispose {
            feedbackManager.release()
        }
    }

    val dictCounts by produceState(initialValue = 0 to 0, dictManager) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            dictManager.getUserWords().size to dictManager.getAutocorrectRules().size
        }
    }
    val userWordsCount = dictCounts.first
    val autocorrectCount = dictCounts.second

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

    // Helper search matching
    val query = searchQuery.trim()
    fun matchesSearch(vararg terms: String): Boolean {
        if (query.isBlank()) return true
        return terms.any { it.contains(query, ignoreCase = true) }
    }

    val showDictionaryQuickCard = (selectedCategory == PrefCategory.ALL || selectedCategory == PrefCategory.TOOLS) &&
            matchesSearch("dictionary", "vocabulary", "shortcut", "autocorrect", "personal", "শব্দকোষ", "ডিকশনারি", "শর্টকাট", "নিয়ম", "কাস্টম শব্দ")

    val showAppearance = (selectedCategory == PrefCategory.ALL || selectedCategory == PrefCategory.DISPLAY) &&
            matchesSearch("app appearance", "theme mode", "dark", "light", "system", "sync keyboard", "অ্যাপিয়ারেন্স", "থিম", "ডার্ক", "লাইট")

    val showTyping = (selectedCategory == PrefCategory.ALL || selectedCategory == PrefCategory.TYPING) &&
            matchesSearch("typing", "number row", "numpad", "spacing", "dari", "spacebar", "autocomplete", "autocorrect", "candidate", "strip", "prediction", "learn", "glide", "code shield", "avro", "probaho", "smart initial kar", "hasanta", "conjunct", "geminate", "double tap", "যুক্তবর্ণ", "কার", "হসন্ত", "দ্বিত্ব", "টাইপিং", "সংখ্যা সারি", "নম্বর", "দাঁড়ি", "সাজেশন", "কোড শিল্ড", "ক্যান্ডিডেট বার", "অটোকারেক্ট", "ভবিষ্যদ্বাণী")

    val showGestures = (selectedCategory == PrefCategory.ALL || selectedCategory == PrefCategory.GESTURES) &&
            matchesSearch("gestures", "swipe", "spacebar swipe", "cursor slide", "delete", "bottom row", "volume", "জেশ্চার", "সোয়াইপ", "স্পেসবার", "কার্সর", "মোছা", "ভলিউম")

    val showDisplay = (selectedCategory == PrefCategory.ALL || selectedCategory == PrefCategory.DISPLAY) &&
            matchesSearch("display", "font", "scale", "borders", "popups", "previews", "spacebar label", "hints", "subscripts", "flick", "ripple", "copy", "paste", "clipboard", "ডিসপ্লে", "ফন্ট", "স্কেল", "বর্ডার", "প্রিভিউ", "সংকেত", "সাবস্ক্রিপ্ট", "ফ্লিক", "কপি", "পেস্ট")

    val showSound = (selectedCategory == PrefCategory.ALL || selectedCategory == PrefCategory.SOUND) &&
            matchesSearch("sound", "haptics", "vibration", "volume", "bubble", "mechanical", "system", "সাউন্ড", "ভাইব্রেশন", "কম্পন", "শব্দ", "ভলিউম")

    val showFormFactor = (selectedCategory == PrefCategory.ALL || selectedCategory == PrefCategory.FORM_FACTOR) &&
            matchesSearch("form factor", "modes", "standard", "one-handed", "floating", "split", "কীবোর্ড মোড", "সাধারণ", "একহাতে", "ভাসমান", "বিভক্ত")

    val showTools = (selectedCategory == PrefCategory.ALL || selectedCategory == PrefCategory.TOOLS) &&
            matchesSearch("tools", "vocabulary", "toolbar", "dictionary", "typo", "clipboard", "backup", "restore", "export", "import", "টুলবার", "শব্দকোষ", "ডিকশনারি", "ক্লিপবোর্ড", "ব্যাকআপ", "রিস্টোর")

    val showPrivacy = (selectedCategory == PrefCategory.ALL || selectedCategory == PrefCategory.TOOLS) &&
            matchesSearch("privacy", "battery", "offline", "about", "telemetry", "নিরাপত্তা", "ব্যাটারি", "অফলাইন", "পরিচিতি")

    val anyCardShown = showDictionaryQuickCard || showAppearance || showTyping || showGestures || showDisplay || showSound || showFormFactor || showTools || showPrivacy

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // ── Compact Search Pill ───────────────────────────────────────────────
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = if (isEnglish) "Search settings..." else "সেটিংস খুঁজুন...",
                            style = MaterialTheme.typography.bodyMedium,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { searchQuery = "" },
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Clear,
                            contentDescription = if (isEnglish) "Clear" else "মুছুন",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // ── Category Filter Pills ─────────────────────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            PrefCategory.values().forEach { cat ->
                val isSelected = (selectedCategory == cat && searchQuery.isEmpty())
                FilterChip(
                    selected = isSelected,
                    onClick = {
                        selectedCategory = cat
                        searchQuery = ""
                    },
                    label = {
                        Text(
                            text = if (isEnglish) cat.titleEn else cat.titleBn,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    shape = CircleShape
                )
            }
        }

        // ── Empty Search State ────────────────────────────────────────────────
        if (!anyCardShown) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 20.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        modifier = Modifier.size(36.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (isEnglish) "No settings matching \"$searchQuery\""
                               else "\"$searchQuery\" সম্পর্কিত কোনো সেটিংস পাওয়া যায়নি",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(onClick = { searchQuery = ""; selectedCategory = PrefCategory.ALL }) {
                        Text(if (isEnglish) "Reset Search" else "অনুসন্ধান রিসেট করুন")
                    }
                }
            }
        }

        // ── Quick Access: Personal Dictionary & Shortcuts ───────────────────
        // Show Personal Dictionary quick card only when searching (since Home already has Personal Dictionary)
        if (searchQuery.isNotEmpty() && showDictionaryQuickCard) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenDictionaryManager() },
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isEnglish) "Personal Dictionary & Shortcuts" else "ব্যক্তিগত শব্দকোষ ও শর্টকাট",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (isEnglish)
                                "$userWordsCount custom words • $autocorrectCount shortcuts"
                            else
                                "$userWordsCount টি কাস্টম শব্দ • $autocorrectCount টি শর্টকাট",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    FilledTonalButton(
                        onClick = onOpenDictionaryManager,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    ) {
                        Text(if (isEnglish) "Open" else "খুলুন", fontSize = 12.sp)
                    }
                }
            }
        }

        // ── 0. App Appearance Card ──────────────────────────────────────────
        if (showAppearance) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Palette,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = if (isEnglish) "App Appearance" else "অ্যাপ অ্যাপিয়ারেন্স",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 2.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                    )

                    val modes = listOf(
                        Triple(KeyboardPreferences.AppThemeMode.SYSTEM, Icons.Filled.BrightnessAuto, if (isEnglish) "System" else "সিস্টেম"),
                        Triple(KeyboardPreferences.AppThemeMode.LIGHT, Icons.Filled.LightMode, if (isEnglish) "Light" else "লাইট"),
                        Triple(KeyboardPreferences.AppThemeMode.DARK, Icons.Filled.DarkMode, if (isEnglish) "Dark" else "ডার্ক"),
                        Triple(KeyboardPreferences.AppThemeMode.MATCH_KEYBOARD, Icons.Filled.Palette, if (isEnglish) "Sync Keyboard" else "কীবোর্ড সিঙ্ক"),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        modes.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                pair.forEach { (mode, icon, title) ->
                                    val isSel = appThemeMode == mode
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(CircleShape)
                                            .clickable {
                                                appThemeMode = mode
                                                prefs.appThemeMode = mode
                                                onAppThemeModeChanged?.invoke(mode)
                                            },
                                        shape = CircleShape,
                                        color = if (isSel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                        border = BorderStroke(
                                            width = if (isSel) 1.5.dp else 1.dp,
                                            color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                        ),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center,
                                        ) {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = null,
                                                modifier = Modifier.size(15.dp),
                                                tint = if (isSel) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = title,
                                                fontSize = 12.sp,
                                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSel) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                softWrap = false,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // ── 1. Typing & Autocomplete Card ──────────────────────────────────
        if (showTyping) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                )
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Tune,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = if (isEnglish) "Typing & Autocomplete" else "টাইপিং ও সাজেশন",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 2.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                    )

                    // Candidate & Suggestion Strip (Global Master)
                    SettingsSwitchRow(
                        title = if (isEnglish) "Candidate & Suggestion Strip" else "সাজেশন ও ক্যান্ডিডেট বার",
                        checked = candidateStripEnabled,
                        onCheckedChange = {
                            candidateStripEnabled = it
                            prefs.candidateStripEnabled = it
                        }
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                    // Auto-Correction (Global Master)
                    SettingsSwitchRow(
                        title = if (isEnglish) "Auto-Correction" else "স্বয়ংক্রিয় বানান সংশোধন",
                        checked = autocorrectEnabled,
                        onCheckedChange = {
                            autocorrectEnabled = it
                            prefs.autocorrectEnabled = it
                        }
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                    // Next-Word Prediction (Global Master)
                    SettingsSwitchRow(
                        title = if (isEnglish) "Next-Word Prediction" else "পরবর্তী শব্দের অনুমান",
                        checked = nextWordPredictionEnabled,
                        onCheckedChange = {
                            nextWordPredictionEnabled = it
                            prefs.nextWordPredictionEnabled = it
                        }
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                    // Dedicated Number Row Toggle
                    SettingsSwitchRow(
                        title = if (isEnglish) "Dedicated Number Row" else "স্বতন্ত্র সংখ্যা সারি",
                        checked = showDedicatedNumberRow,
                        onCheckedChange = {
                            showDedicatedNumberRow = it
                            prefs.showDedicatedNumberRow = it
                        }
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                    // Auto Switch Numpad
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = if (isEnglish) "Auto-Switch to Numeric Pad" else "স্বয়ংক্রিয় নম্বর প্যাড",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                            )
                            Text(
                                text = if (isEnglish) "Show numeric pad for phone and PIN fields" else "ফোন নম্বর বা পিন ফিল্ডে নম্বর প্যাড দেখাবে",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LekhaniSwitch(
                            checked = autoSwitchNumpad,
                            onCheckedChange = {
                                autoSwitchNumpad = it
                                prefs.autoSwitchNumpad = it
                            }
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                    // Smart Punctuation Spacing
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = if (isEnglish) "Smart Punctuation Spacing" else "যতিচিহ্নে স্বয়ংক্রিয় স্পেস",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                            )
                            Text(
                                text = if (isEnglish) "Add space after punctuation" else "যতিচিহ্নের পর স্পেস যুক্ত করবে",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LekhaniSwitch(
                            checked = smartPunctuationSpacing,
                            onCheckedChange = {
                                smartPunctuationSpacing = it
                                prefs.smartPunctuationSpacing = it
                            }
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                    // Double Space Dari
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = if (isEnglish) "Double Space Dari\u00A0(।)" else "ডাবল স্পেসে দাঁড়ি\u00A0(।)",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                            )
                            Text(
                                text = if (isEnglish) "Double-tap space to insert Dari\u00A0(।)" else "টানা দুইবার স্পেস চাপলে দাঁড়ি\u00A0(।) বসবে",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LekhaniSwitch(
                            checked = doubleSpaceDari,
                            onCheckedChange = {
                                doubleSpaceDari = it
                                prefs.doubleSpaceDariEnabled = it
                            }
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                    // Spacebar Autocomplete
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = if (isEnglish) "Spacebar Autocomplete" else "স্পেসবারে স্বয়ংক্রিয় শব্দ নির্বাচন",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                            )
                            Text(
                                text = if (isEnglish) "Spacebar inserts top suggestion" else "স্পেসবার চাপলে প্রথম সাজেশন নির্বাচন হবে",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LekhaniSwitch(
                            checked = spacebarAutocomplete,
                            onCheckedChange = {
                                spacebarAutocomplete = it
                                prefs.spacebarAutocompleteEnabled = it
                            }
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                    // Auto-learn Words
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = if (isEnglish) "Auto-Learn Words" else "নতুন শব্দ শেখা",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                            )
                            Text(
                                text = if (isEnglish) "Remember frequently typed words locally" else "ঘনঘন টাইপ করা শব্দগুলো মনে রাখবে",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LekhaniSwitch(
                            checked = autoLearnWords,
                            onCheckedChange = {
                                autoLearnWords = it
                                prefs.autoLearnWordsEnabled = it
                            }
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                    // Glide Typing
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = if (isEnglish) "Glide Typing" else "গ্লাইড টাইপিং",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                            )
                            Text(
                                text = if (isEnglish) "Slide finger across letters to type (English)" else "আঙুল টেনে ইংরেজি শব্দ লিখুন",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LekhaniSwitch(
                            checked = glideTyping,
                            onCheckedChange = {
                                glideTyping = it
                                prefs.glideTypingEnabled = it
                            }
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                    // Code Shield
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = if (isEnglish) "Code Shield" else "কোড শিল্ড",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                            )
                            Text(
                                text = if (isEnglish) "Pause suggestions in code, URLs, and passwords" else "কোড, ইউআরএল ও পাসওয়ার্ডে সাজেশন বন্ধ রাখবে",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LekhaniSwitch(
                            checked = codeShield,
                            onCheckedChange = {
                                codeShield = it
                                prefs.codeShieldEnabled = it
                            }
                        )
                    }
                }
            }
        }

        // ── 2b. Bengali Smart Input (Global Defaults) ───────────────────────
        if (showTyping) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                )
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Keyboard,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = if (isEnglish) "Bengali Smart Input" else "বাংলা স্মার্ট ইনপুট",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = if (isEnglish) "Typing behavior for fixed layouts (National, Probhat, Gboard)"
                                       else "ফিক্সড লেআউটের জন্য টাইপিং আচরণ",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 2.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                    )

                    // 1. Smart Initial Kar to Vowel
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = if (isEnglish) "Auto-Fix Initial Vowels" else "শব্দের শুরুতে কার রূপান্তর",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                            )
                            Text(
                                text = if (isEnglish) "Convert standalone vowel signs at word starts\u00A0(া → আ)"
                                       else "শব্দের শুরুতে কার চিহ্ন চাপলে পূর্ণ স্বরবর্ণে রূপান্তর করবে\u00A0(যেমন: া → আ)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LekhaniSwitch(
                            checked = smartInitialKarEnabled,
                            onCheckedChange = {
                                smartInitialKarEnabled = it
                                prefs.smartInitialKarEnabled = it
                            }
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                    // 2. Conjunct Suggestions on Hasanta
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = if (isEnglish) "Conjunct Suggestions on Hasanta" else "হসন্ত চাপলে যুক্তবর্ণ সাজেশন",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                            )
                            Text(
                                text = if (isEnglish) "Show valid conjuncts when pressing Hasanta\u00A0(্)"
                                       else "ব্যঞ্জনবর্ণের পর হসন্ত\u00A0(্) চাপলে সম্ভাব্য সকল যুক্তবর্ণ দেখাবে",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LekhaniSwitch(
                            checked = hasantaConjunctsEnabled,
                            onCheckedChange = {
                                hasantaConjunctsEnabled = it
                                prefs.hasantaConjunctsEnabled = it
                            }
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                    // 3. Double-Tap for Geminate Conjuncts
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = if (isEnglish) "Double-Tap for Conjuncts" else "ডাবল ট্যাপে দ্বিত্ব যুক্তবর্ণ",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                            )
                            Text(
                                text = if (isEnglish) "Quickly double-tap consonant to form conjunct\u00A0(ত x 2 → ত্ত)"
                                       else "একই বর্ণ পরপর দুইবার চাপলে দ্বিত্ব যুক্তবর্ণ তৈরি করবে\u00A0(যেমন: ত x ২ → ত্ত)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LekhaniSwitch(
                            checked = geminateDoubleTapEnabled,
                            onCheckedChange = {
                                geminateDoubleTapEnabled = it
                                prefs.geminateDoubleTapEnabled = it
                            }
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                    // 4. Hasanta Key Vibration Feedback
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = if (isEnglish) "Hasanta Vibration Feedback" else "হসন্ত চাপলে হ্যাপটিক ভাইব্রেশন",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                            )
                            Text(
                                text = if (isEnglish) "Distinct tactile tick feedback when pressing Hasanta\u00A0(্)"
                                       else "হসন্ত\u00A0(্) চাপলে আলাদা সূক্ষ্ম স্পর্শ অনুভূতি প্রদান করবে",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LekhaniSwitch(
                            checked = hasantaHapticEnabled,
                            onCheckedChange = {
                                hasantaHapticEnabled = it
                                prefs.hasantaHapticEnabled = it
                            }
                        )
                    }
                }
            }
        }

        PreferencesGesturesAndDisplaySection(
            prefs = prefs,
            isEnglish = isEnglish,
            showGestures = showGestures,
            showDisplay = showDisplay,
        )

        PreferencesAudioAndMiscSection(
            prefs = prefs,
            dictManager = dictManager,
            feedbackManager = feedbackManager,
            isEnglish = isEnglish,
            showSound = showSound,
            showFormFactor = showFormFactor,
            showTools = showTools,
            showDictionaryQuickCard = showDictionaryQuickCard,
            showPrivacy = showPrivacy,
            onOpenToolbarCustomizer = onOpenToolbarCustomizer,
            onOpenDictionaryManager = onOpenDictionaryManager,
            onOpenAbout = onOpenAbout,
            onOpenBackupRestore = onOpenBackupRestore,
            onOpenClipboard = onOpenClipboard,
        )
        Spacer(modifier = Modifier.height(16.dp))
    }
}

