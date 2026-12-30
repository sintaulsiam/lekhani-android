package com.lekhani.android.ui.preferences

import com.lekhani.android.ui.components.LekhaniSwitch

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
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
    SOUND("Sound", "সাউন্ড"),
    FORM_FACTOR("Modes", "মোড"),
    TOOLS("Privacy", "টুলস")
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
    initialCategoryIndex: Int = 0,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()

    var searchQuery by remember(initialSearchQuery) { mutableStateOf(initialSearchQuery) }
    var selectedCategory by remember(initialCategoryIndex) {
        mutableStateOf(PrefCategory.values().getOrElse(initialCategoryIndex) { PrefCategory.ALL })
    }

    var resetVersion by remember { mutableIntStateOf(0) }
    var showResetPrefsDialog by remember { mutableStateOf(false) }
    var showClearLearnedDialog by remember { mutableStateOf(false) }
    var showResetSpatialDialog by remember { mutableStateOf(false) }
    var showAdvancedTyping by remember { mutableStateOf(false) }

    var appThemeMode by remember(resetVersion) { mutableStateOf(prefs.appThemeMode) }
    var formFactor by remember(resetVersion) { mutableStateOf(prefs.formFactor) }
    var spacebarSwipeMode by remember(resetVersion) { mutableStateOf(prefs.spacebarSwipeMode) }
    var volumeKeyCursorMode by remember(resetVersion) { mutableStateOf(prefs.volumeKeyCursorMode) }
    var bottomRowKeyMode by remember(resetVersion) { mutableStateOf(prefs.bottomRowKeyMode) }
    var swipeToDelete by remember(resetVersion) { mutableStateOf(prefs.swipeToDeleteEnabled) }
    var glideTyping by remember(resetVersion) { mutableStateOf(prefs.glideTypingEnabled) }
    var spacebarAutocomplete by remember(resetVersion) { mutableStateOf(prefs.spacebarAutocompleteEnabled) }
    var autoLearnWords by remember(resetVersion) { mutableStateOf(prefs.autoLearnWordsEnabled) }
    var doubleSpaceDari by remember(resetVersion) { mutableStateOf(prefs.doubleSpaceDariEnabled) }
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
                KeyboardPreferences.KEY_SHOW_DEDICATED_NUMBER_ROW -> showDedicatedNumberRow = prefs.showDedicatedNumberRow
                KeyboardPreferences.KEY_SHOW_KEY_PREVIEWS -> showKeyPreviews = prefs.showKeyPreviews
                KeyboardPreferences.KEY_SHOW_LAYOUT_NAME_ON_SPACEBAR -> showLayoutNameOnSpacebar = prefs.showLayoutNameOnSpacebar
                KeyboardPreferences.KEY_SHOW_KEY_HINTS -> showKeyHints = prefs.showKeyHints
                KeyboardPreferences.KEY_SWIPE_UP_FLICK -> swipeUpFlickEnabled = prefs.swipeUpFlickEnabled
                KeyboardPreferences.KEY_LONG_PRESS_CLIPBOARD_SHORTCUTS -> longPressClipboardShortcuts = prefs.longPressClipboardShortcuts
                KeyboardPreferences.KEY_FONT_STYLE -> fontStyle = prefs.fontStyle
                KeyboardPreferences.KEY_FONT_SCALE -> fontScale = prefs.fontScale
                KeyboardPreferences.KEY_BOTTOM_CHIN -> bottomChinPadding = prefs.bottomChinPadding
                KeyboardPreferences.KEY_CLIPBOARD_RETENTION_MINUTES -> clipboardRetention = prefs.clipboardRetentionMinutes
                KeyboardPreferences.KEY_SPACEBAR_AUTOCOMPLETE_ENABLED -> spacebarAutocomplete = prefs.spacebarAutocompleteEnabled
                KeyboardPreferences.KEY_AUTO_LEARN_WORDS_ENABLED -> autoLearnWords = prefs.autoLearnWordsEnabled
            }
        }
        rawPrefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose {
            rawPrefs.unregisterOnSharedPreferenceChangeListener(listener)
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

    // Multi-token search matching (matches e.g. "voice mode", "dark theme", "key height")
    val query = searchQuery.trim()
    val queryTokens = remember(query) {
        query.lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
    }
    fun matchesSearch(vararg terms: String): Boolean {
        if (queryTokens.isEmpty()) return true
        val haystack = terms.joinToString(" ").lowercase()
        return queryTokens.all { token -> haystack.contains(token) }
    }

    val showDictionaryQuickCard = (selectedCategory == PrefCategory.ALL || selectedCategory == PrefCategory.TOOLS) &&
            matchesSearch("dictionary", "vocabulary", "shortcut", "autocorrect", "personal", "custom word", "learned", "শব্দকোষ", "ডিকশনারি", "শর্টকাট", "নিয়ম", "কাস্টম শব্দ")

    val showAppearance = (selectedCategory == PrefCategory.ALL || selectedCategory == PrefCategory.DISPLAY) &&
            (queryTokens.isEmpty() || matchesSearch("appearance", "theme", "app theme", "dark", "light", "system", "match", "dynamic", "material", "color", "heatmap", "heat", "থিম", "ডার্ক", "লাইট", "রং"))

    val showTyping = (selectedCategory == PrefCategory.ALL || selectedCategory == PrefCategory.TYPING) &&
            matchesSearch("typing", "keyboard", "number row", "numpad", "spacing", "dari", "spacebar", "autocomplete", "autocorrect", "candidate", "strip", "prediction", "next word", "learn", "auto learn", "glide", "code shield", "avro", "lps", "classic", "smart", "probaho", "smart initial kar", "hasanta", "conjunct", "geminate", "double tap", "যুক্তবর্ণ", "কার", "হসন্ত", "দ্বিত্ব", "টাইপিং", "সংখ্যা সারি", "নম্বর", "দাঁড়ি", "সাজেশন", "কোড শিল্ড", "ক্যান্ডিডেট বার", "অটোকারেক্ট", "ভবিষ্যদ্বাণী")

    val showGestures = (selectedCategory == PrefCategory.ALL || selectedCategory == PrefCategory.GESTURES) &&
            matchesSearch("gestures", "key", "keys", "swipe", "spacebar swipe", "carousel", "cursor slide", "delete", "bottom row", "volume", "volume key", "জেশ্চার", "সোয়াইপ", "স্পেসবার", "কার্সর", "মোছা", "ভলিউম")

    val showDisplay = (selectedCategory == PrefCategory.ALL || selectedCategory == PrefCategory.DISPLAY) &&
            matchesSearch("display", "key", "keys", "keyboard", "height", "size", "font", "font style", "hind siliguri", "baloo", "serif", "mono", "jetbrains", "scale", "borders", "popups", "previews", "spacebar label", "hints", "subscripts", "flick", "ripple", "copy", "paste", "clipboard", "ডিসপ্লে", "ফন্ট", "স্কেল", "বর্ডার", "প্রিভিউ", "সংকেত", "সাবস্ক্রিপ্ট", "ফ্লিক", "কপি", "পেস্ট")

    val showSound = (selectedCategory == PrefCategory.ALL || selectedCategory == PrefCategory.SOUND) &&
            matchesSearch("sound", "key", "keypress", "haptics", "vibration", "volume", "bubble", "mechanical", "system", "voice", "mic", "microphone", "speech", "offline", "pack", "model", "bangla", "english", "auto", "recognition", "সাউন্ড", "ভাইব্রেশন", "কম্পন", "শব্দ", "ভলিউম", "ভয়েস", "মাইক", "প্যাক", "অফলাইন")

    val showFormFactor = (selectedCategory == PrefCategory.ALL || selectedCategory == PrefCategory.FORM_FACTOR) &&
            matchesSearch("form factor", "modes", "standard", "one-handed", "floating", "split", "resize", "কীবোর্ড মোড", "সাধারণ", "একহাতে", "ভাসমান", "বিভক্ত")

    val showTools = (selectedCategory == PrefCategory.ALL || selectedCategory == PrefCategory.TOOLS) &&
            matchesSearch("tools", "vocabulary", "toolbar", "dictionary", "typo", "clipboard", "backup", "restore", "export", "import", "qr", "share", "টুলবার", "শব্দকোষ", "ডিকশনারি", "ক্লিপবোর্ড", "ব্যাকআপ", "রিস্টোর")

    val showPrivacy = (selectedCategory == PrefCategory.ALL || selectedCategory == PrefCategory.TOOLS) &&
            matchesSearch("privacy", "battery", "offline", "about", "telemetry", "password", "incognito", "clear", "reset", "নিরাপত্তা", "ব্যাটারি", "অফলাইন", "পরিচিতি")

    val isHubView = selectedCategory == PrefCategory.ALL && query.isBlank()
    val anyCardShown = showDictionaryQuickCard || showAppearance || showTyping || showGestures || showDisplay || showSound || showFormFactor || showTools || showPrivacy

    androidx.compose.runtime.LaunchedEffect(selectedCategory) {
        scrollState.scrollTo(0)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // ── Compact Borderless Search Pill (matches Home & Vocabulary) ────────
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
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

        // ── Sub-page Back Header (clean drill-down navigation) ────────────────
        if (selectedCategory != PrefCategory.ALL && query.isBlank()) {
            androidx.activity.compose.BackHandler {
                selectedCategory = PrefCategory.ALL
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    onClick = { selectedCategory = PrefCategory.ALL },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = if (isEnglish) "Back" else "পিছনে",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Text(
                    text = if (isEnglish) selectedCategory.titleEn else selectedCategory.titleBn,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // ── Clean Grouped Preferences Hub (replaces long scroll wall) ─────────
        if (isHubView) {
            val fontLabel = when (fontStyle) {
                KeyboardPreferences.FONT_HIND_SILIGURI -> if (isEnglish) "Hind Siliguri" else "হিন্দ শিলিগুড়ি"
                KeyboardPreferences.FONT_BALOO_DA_2 -> if (isEnglish) "Baloo Da 2" else "বালু দা ২"
                KeyboardPreferences.FONT_NOTO_SERIF_BENGALI -> if (isEnglish) "Noto Serif" else "নোটো সেরিফ"
                KeyboardPreferences.FONT_TIRO_BANGLA -> if (isEnglish) "Tiro Bangla" else "তিরো বাংলা"
                KeyboardPreferences.FONT_JETBRAINS_MONO -> "JetBrains Mono"
                KeyboardPreferences.FONT_SPACE_MONO -> "Space Mono"
                KeyboardPreferences.FONT_SERIF -> "Serif"
                KeyboardPreferences.FONT_SANS_SERIF -> "Sans"
                KeyboardPreferences.FONT_MONOSPACE -> "Mono"
                else -> if (isEnglish) "Noto Sans" else "নোটো স্যান্স"
            }
            val hubRows = listOf(
                Triple(
                    PrefCategory.TYPING,
                    Icons.Filled.Tune,
                    (if (isEnglish) "Typing & Smart Input" else "টাইপিং ও স্মার্ট ইনপুট") to
                        (if (isEnglish) "Suggestions, auto-correct, Bengali smart rules" else "সাজেশন, সংশোধন ও বাংলা স্মার্ট নিয়ম")
                ),
                Triple(
                    PrefCategory.DISPLAY,
                    Icons.Filled.Palette,
                    (if (isEnglish) "Display & Fonts" else "ডিসপ্লে ও ফন্ট") to
                        (if (isEnglish) "$fontLabel · App theme & key sizing" else "$fontLabel · থিম ও কী আকার")
                ),
                Triple(
                    PrefCategory.GESTURES,
                    Icons.Filled.Swipe,
                    (if (isEnglish) "Gestures & Navigation" else "জেশ্চার ও নেভিগেশন") to
                        (if (isEnglish) "Spacebar swipe, delete swipe, shortcuts" else "স্পেসবার, মোছা সোয়াইপ ও শর্টকাট")
                ),
                Triple(
                    PrefCategory.SOUND,
                    Icons.AutoMirrored.Filled.VolumeUp,
                    (if (isEnglish) "Sound & Haptics" else "সাউন্ড ও হ্যাপটিক্স") to
                        (if (isEnglish) "Vibration, sound style, volume" else "কম্পন, সাউন্ড স্টাইল ও ভলিউম")
                ),
                Triple(
                    PrefCategory.FORM_FACTOR,
                    Icons.Filled.Smartphone,
                    (if (isEnglish) "Keyboard Modes" else "কীবোর্ড মোড") to
                        (if (isEnglish) "Standard, one-handed, floating, split" else "সাধারণ, একহাতে, ভাসমান, বিভক্ত")
                ),
                Triple(
                    PrefCategory.TOOLS,
                    Icons.Filled.Security,
                    (if (isEnglish) "Tools & Privacy" else "টুলস ও প্রাইভেসি") to
                        (if (isEnglish) "Dictionary, backup, toolbar, reset" else "শব্দকোষ, ব্যাকআপ, টুলবার ও রিসেট")
                ),
            )
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    hubRows.forEachIndexed { idx, (cat, icon, copy) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedCategory = cat }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.size(38.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = copy.first,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = copy.second,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        if (idx < hubRows.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 68.dp, end = 16.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f),
                            )
                        }
                    }
                }
            }
        }

        // ── Empty Search State ────────────────────────────────────────────────
        if (!isHubView && !anyCardShown) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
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

        if (!isHubView) {
        // ── Quick Access: Personal Dictionary & Shortcuts ───────────────────
        // Show Personal Dictionary quick card only when searching (since Home already has Personal Dictionary)
        if (searchQuery.isNotEmpty() && showDictionaryQuickCard) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onOpenDictionaryManager() },
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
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
            SettingsSectionCard(
                title = if (isEnglish) "App Appearance" else "অ্যাপ অ্যাপিয়ারেন্স",
                icon = Icons.Filled.Palette
            ) {

                    val modes = listOf(
                        Triple(KeyboardPreferences.AppThemeMode.SYSTEM, Icons.Filled.BrightnessAuto, if (isEnglish) "System" else "সিস্টেম"),
                        Triple(KeyboardPreferences.AppThemeMode.LIGHT, Icons.Filled.LightMode, if (isEnglish) "Light" else "লাইট"),
                        Triple(KeyboardPreferences.AppThemeMode.DARK, Icons.Filled.DarkMode, if (isEnglish) "Dark" else "ডার্ক"),
                        Triple(KeyboardPreferences.AppThemeMode.MATCH_KEYBOARD, Icons.Filled.Palette, if (isEnglish) "Sync" else "সিঙ্ক"),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        modes.forEach { (mode, icon, title) ->
                            val isSel = appThemeMode == mode
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        appThemeMode = mode
                                        prefs.appThemeMode = mode
                                        onAppThemeModeChanged?.invoke(mode)
                                    },
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSel) MaterialTheme.colorScheme.surface else androidx.compose.ui.graphics.Color.Transparent,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = title,
                                        fontSize = 11.5.sp,
                                        fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (isSel) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                    }
            }
        }

        // ── 1. Suggestions & Correction Card ────────────────────────────────
        if (showTyping) {
            SettingsSectionCard(
                title = if (isEnglish) "Suggestions & Correction" else "সাজেশন ও সংশোধন",
                icon = Icons.Filled.Tune
            ) {
                SettingsSwitchRow(
                    title = if (isEnglish) "Candidate & Suggestion Strip" else "সাজেশন ও ক্যান্ডিডেট বার",
                    checked = candidateStripEnabled,
                    onCheckedChange = {
                        candidateStripEnabled = it
                        prefs.candidateStripEnabled = it
                    }
                )
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f))
                SettingsSwitchRow(
                    title = if (isEnglish) "Auto-Correction" else "স্বয়ংক্রিয় বানান সংশোধন",
                    checked = autocorrectEnabled,
                    onCheckedChange = {
                        autocorrectEnabled = it
                        prefs.autocorrectEnabled = it
                    }
                )
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f))
                SettingsSwitchRow(
                    title = if (isEnglish) "Next-Word Prediction" else "পরবর্তী শব্দের অনুমান",
                    checked = nextWordPredictionEnabled,
                    onCheckedChange = {
                        nextWordPredictionEnabled = it
                        prefs.nextWordPredictionEnabled = it
                    }
                )
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f))
                SettingsSwitchRow(
                    title = if (isEnglish) "Spacebar Autocomplete" else "স্পেসবারে স্বয়ংক্রিয় শব্দ নির্বাচন",
                    subtitle = if (isEnglish) "Spacebar inserts top suggestion" else "স্পেসবার চাপলে প্রথম সাজেশন নির্বাচন হবে",
                    checked = spacebarAutocomplete,
                    onCheckedChange = {
                        spacebarAutocomplete = it
                        prefs.spacebarAutocompleteEnabled = it
                    }
                )
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f))
                SettingsSwitchRow(
                    title = if (isEnglish) "Auto-Learn Words" else "নতুন শব্দ শেখা",
                    subtitle = if (isEnglish) "Remember frequently typed words locally" else "ঘনঘন টাইপ করা শব্দগুলো মনে রাখবে",
                    checked = autoLearnWords,
                    onCheckedChange = {
                        autoLearnWords = it
                        prefs.autoLearnWordsEnabled = it
                    }
                )
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f))
                SettingsSwitchRow(
                    title = if (isEnglish) "Code Shield" else "কোড শিল্ড",
                    subtitle = if (isEnglish) "Pause suggestions in code, URLs, and passwords" else "কোড, ইউআরএল ও পাসওয়ার্ডে সাজেশন বন্ধ রাখবে",
                    checked = codeShield,
                    onCheckedChange = {
                        codeShield = it
                        prefs.codeShieldEnabled = it
                    }
                )
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isEnglish) "Adaptive touch accuracy" else "স্পর্শ নির্ভুলতা সমন্বয়",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        )
                        Text(
                            text = if (isEnglish) "Calibrated locally from clean word commits" else "সঠিক শব্দ থেকে লোকালি শেখা হয়",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TextButton(
                        onClick = {
                            prefs.spatialCalibrationJson = null
                            android.widget.Toast.makeText(
                                context,
                                if (isEnglish) "Touch calibration reset" else "স্পর্শ সমন্বয় রিসেট হয়েছে",
                                android.widget.Toast.LENGTH_SHORT
                            ).show()
                        }
                    ) {
                        Text(text = if (isEnglish) "Reset" else "রিসেট")
                    }
                }
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onOpenDictionaryManager() }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isEnglish) "Shortcuts & Overrides" else "শর্টকাট ও ওভাররাইড",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        )
                        Text(
                            text = if (isEnglish) "$autocorrectCount custom rules" else "$autocorrectCount টি কাস্টম নিয়ম",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            SettingsSectionCard(
                title = if (isEnglish) "Input & Punctuation" else "ইনপুট ও যতিচিহ্ন",
                icon = Icons.Filled.Dialpad
            ) {
                SettingsSwitchRow(
                    title = if (isEnglish) "Dedicated Number Row" else "স্বতন্ত্র সংখ্যা সারি",
                    checked = showDedicatedNumberRow,
                    onCheckedChange = {
                        showDedicatedNumberRow = it
                        prefs.showDedicatedNumberRow = it
                    }
                )
            }

            // Collapsible Advanced Typing section (auto-expanded when searching)
            val isAdvancedExpanded = showAdvancedTyping || queryTokens.isNotEmpty()
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(enabled = queryTokens.isEmpty()) {
                        showAdvancedTyping = !showAdvancedTyping
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isEnglish) "Advanced Typing Options" else "উন্নত টাইপিং অপশন",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (isEnglish) {
                                "Glide, smart punctuation, Bengali conjuncts & Hasanta"
                            } else {
                                "গ্লাইড, যতিচিহ্ন, যুক্তবর্ণ ও হসন্ত নিয়মাবলি"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = if (isAdvancedExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            AnimatedVisibility(
                visible = isAdvancedExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SettingsSectionCard(
                        title = if (isEnglish) "Smart Punctuation & Glide" else "যতিচিহ্ন ও গ্লাইড",
                        icon = Icons.Filled.Dialpad
                    ) {
                        SettingsSwitchRow(
                            title = if (isEnglish) "Auto-Switch to Numeric Pad" else "স্বয়ংক্রিয় নম্বর প্যাড",
                            subtitle = if (isEnglish) "Show numeric pad for phone and PIN fields" else "ফোন নম্বর বা পিন ফিল্ডে নম্বর প্যাড দেখাবে",
                            checked = autoSwitchNumpad,
                            onCheckedChange = {
                                autoSwitchNumpad = it
                                prefs.autoSwitchNumpad = it
                            }
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f))
                        SettingsSwitchRow(
                            title = if (isEnglish) "Smart Punctuation Spacing" else "যতিচিহ্নে স্বয়ংক্রিয় স্পেস",
                            checked = smartPunctuationSpacing,
                            onCheckedChange = {
                                smartPunctuationSpacing = it
                                prefs.smartPunctuationSpacing = it
                            }
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f))
                        SettingsSwitchRow(
                            title = if (isEnglish) "Double Space Dari\u00A0(.. → ।)" else "ডাবল স্পেসে দাঁড়ি\u00A0(.. → ।)",
                            checked = doubleSpaceDari,
                            onCheckedChange = {
                                doubleSpaceDari = it
                                prefs.doubleSpaceDariEnabled = it
                            }
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f))
                        SettingsSwitchRow(
                            title = if (isEnglish) "Glide Typing" else "গ্লাইড টাইপিং",
                            subtitle = if (isEnglish) "Slide finger across letters to type (English)" else "আঙুল টেনে ইংরেজি শব্দ লিখুন",
                            checked = glideTyping,
                            onCheckedChange = {
                                glideTyping = it
                                prefs.glideTypingEnabled = it
                            }
                        )
                    }

                    // ── 2b. Bengali Smart Input (Global Defaults) ───────────────────────
                    SettingsSectionCard(
                        title = if (isEnglish) "Bengali Smart Input" else "বাংলা স্মার্ট ইনপুট",
                        icon = Icons.Filled.Keyboard
                    ) {
                        SettingsSwitchRow(
                            title = if (isEnglish) "Auto-Fix Initial Vowels" else "শব্দের শুরুতে কার রূপান্তর",
                            subtitle = if (isEnglish) "Convert standalone vowel signs at word starts\u00A0(া → আ)"
                            else "শব্দের শুরুতে কার চিহ্ন চাপলে পূর্ণ স্বরবর্ণে রূপান্তর করবে\u00A0(যেমন: া → আ)",
                            checked = smartInitialKarEnabled,
                            onCheckedChange = {
                                smartInitialKarEnabled = it
                                prefs.smartInitialKarEnabled = it
                            }
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f))
                        SettingsSwitchRow(
                            title = if (isEnglish) "Conjunct Suggestions on Hasanta" else "হসন্ত চাপলে যুক্তবর্ণ সাজেশন",
                            subtitle = if (isEnglish) "Show valid conjuncts when pressing Hasanta\u00A0(্)"
                            else "ব্যঞ্জনবর্ণের পর হসন্ত\u00A0(্) চাপলে সম্ভাব্য সকল যুক্তবর্ণ দেখাবে",
                            checked = hasantaConjunctsEnabled,
                            onCheckedChange = {
                                hasantaConjunctsEnabled = it
                                prefs.hasantaConjunctsEnabled = it
                            }
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f))
                        SettingsSwitchRow(
                            title = if (isEnglish) "Double-Tap for Conjuncts" else "ডাবল ট্যাপে দ্বিত্ব যুক্তবর্ণ",
                            subtitle = if (isEnglish) "Quickly double-tap consonant to form conjunct\u00A0(ত x 2 → ত্ত)"
                            else "একই বর্ণ পরপর দুইবার চাপলে দ্বিত্ব যুক্তবর্ণ তৈরি করবে\u00A0(যেমন: ত x ২ → ত্ত)",
                            checked = geminateDoubleTapEnabled,
                            onCheckedChange = {
                                geminateDoubleTapEnabled = it
                                prefs.geminateDoubleTapEnabled = it
                            }
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f))
                        SettingsSwitchRow(
                            title = if (isEnglish) "Hasanta Vibration Feedback" else "হসন্ত চাপলে হ্যাপটিক ভাইব্রেশন",
                            subtitle = if (isEnglish) "Distinct tactile tick feedback when pressing Hasanta\u00A0(্)"
                            else "হসন্ত\u00A0(্) চাপলে আলাদা সূক্ষ্ম স্পর্শ অনুভূতি প্রদান করবে",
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
        if (showPrivacy) {
            SettingsSectionCard(
                title = if (isEnglish) "Reset & Cleanup" else "রিসেট ও পরিষ্কার",
                icon = Icons.Filled.RestartAlt,
            ) {
                SettingsActionRow(
                    title = if (isEnglish) "Reset Spatial Calibration" else "স্পর্শ সমন্বয় রিসেট করুন",
                    subtitle = if (isEnglish) {
                        "Clear adaptive touch offset calibration across layouts"
                    } else {
                        "সকল লেআউটের শেখা স্পর্শ সমন্বয় মুছে ফেলুন"
                    },
                    actionLabel = if (isEnglish) "Reset" else "রিসেট",
                    onClick = { showResetSpatialDialog = true }
                )
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f))
                SettingsActionRow(
                    title = if (isEnglish) "Clear Learned Words" else "শেখা শব্দ মুছুন",
                    subtitle = if (isEnglish) {
                        "Remove typing history & bigram memory (keeps custom shortcuts)"
                    } else {
                        "টাইপিং ইতিহাস ও শেখা শব্দ মুছে ফেলবে (কাস্টম শর্টকাট অক্ষত থাকবে)"
                    },
                    actionLabel = if (isEnglish) "Clear" else "মুছুন",
                    onClick = { showClearLearnedDialog = true }
                )
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f))
                SettingsActionRow(
                    title = if (isEnglish) "Reset All Settings to Defaults" else "সব সেটিংস ডিফল্টে রিসেট করুন",
                    subtitle = if (isEnglish) {
                        "Restore typing, gesture, display, and sound preferences (keeps theme & dictionary)"
                    } else {
                        "টাইপিং, জেসচার, ডিসপ্লে এবং সাউন্ড সেটিংস ডিফল্টে ফিরিয়ে আনবে (থিম ও ডিকশনারি অক্ষত থাকবে)"
                    },
                    actionLabel = if (isEnglish) "Reset" else "রিসেট",
                    onClick = { showResetPrefsDialog = true }
                )
            }
        }
        } // end if (!isHubView)
        Spacer(modifier = Modifier.height(16.dp))
    }

    if (showResetSpatialDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showResetSpatialDialog = false },
            title = {
                Text(if (isEnglish) "Reset Spatial Calibration?" else "স্পর্শ সমন্বয় রিসেট করবেন?")
            },
            text = {
                Text(
                    if (isEnglish) {
                        "Adaptive touch offsets learned from your clean word commits will be cleared."
                    } else {
                        "সঠিক শব্দ টাইপ থেকে শেখা স্পর্শ সমন্বয় মুছে যাবে।"
                    }
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    ),
                    onClick = {
                        showResetSpatialDialog = false
                        prefs.spatialCalibrationJson = null
                        android.widget.Toast.makeText(
                            context,
                            if (isEnglish) "Touch calibration reset" else "স্পর্শ সমন্বয় রিসেট হয়েছে",
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                    }
                ) {
                    Text(if (isEnglish) "Reset" else "রিসেট করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetSpatialDialog = false }) {
                    Text(if (isEnglish) "Cancel" else "বাতিল")
                }
            }
        )
    }

    if (showClearLearnedDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showClearLearnedDialog = false },
            title = {
                Text(if (isEnglish) "Clear Learned Words?" else "শেখা শব্দ মুছবেন?")
            },
            text = {
                Text(
                    if (isEnglish) {
                        "Your learned word frequency and bigram history will be cleared. Your custom dictionary words and shortcuts stay safe."
                    } else {
                        "টাইপিং ইতিহাস ও শেখা শব্দ মুছে যাবে। আপনার কাস্টম শব্দ ও শর্টকাট অক্ষত থাকবে।"
                    }
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    ),
                    onClick = {
                        showClearLearnedDialog = false
                        dictManager.clearLearnedHistory()
                        val learnedFile = LekhaniDictionaryManager.getUserLearnedFile(context)
                        runCatching { dictManager.saveLearned(learnedFile.absolutePath) }
                        android.widget.Toast.makeText(
                            context,
                            if (isEnglish) "Learned history cleared" else "শেখা ইতিহাস মুছে ফেলা হয়েছে",
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                    }
                ) {
                    Text(if (isEnglish) "Clear" else "মুছুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearLearnedDialog = false }) {
                    Text(if (isEnglish) "Cancel" else "বাতিল")
                }
            }
        )
    }

    if (showResetPrefsDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showResetPrefsDialog = false },
            title = {
                Text(if (isEnglish) "Reset All Preferences?" else "সব সেটিংস রিসেট করবেন?")
            },
            text = {
                Text(
                    if (isEnglish) {
                        "Typing, gesture, display, and sound preferences will be restored to defaults. Your theme, custom words, and learned dictionary stay safe."
                    } else {
                        "টাইপিং, জেসচার, ডিসপ্লে এবং সাউন্ড সেটিংস ডিফল্টে ফিরে যাবে। আপনার থিম ও ডিকশনারি অক্ষত থাকবে।"
                    }
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    ),
                    onClick = {
                        showResetPrefsDialog = false
                        prefs.resetAllSettingsToDefaults()
                        resetVersion++
                        android.widget.Toast.makeText(
                            context,
                            if (isEnglish) "Preferences reset to defaults" else "সেটিংস ডিফল্টে রিসেট হয়েছে",
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                    }
                ) {
                    Text(if (isEnglish) "Reset" else "রিসেট করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetPrefsDialog = false }) {
                    Text(if (isEnglish) "Cancel" else "বাতিল")
                }
            }
        )
    }
}

