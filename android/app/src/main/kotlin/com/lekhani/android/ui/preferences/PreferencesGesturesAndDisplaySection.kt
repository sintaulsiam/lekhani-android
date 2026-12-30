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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Check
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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


@Composable
internal fun PreferencesGesturesAndDisplaySection(
    prefs: KeyboardPreferences,
    isEnglish: Boolean,
    showGestures: Boolean,
    showDisplay: Boolean,
) {
    val context = LocalContext.current
    var spacebarSwipeMode by remember { mutableStateOf(prefs.spacebarSwipeMode) }
    var volumeKeyCursorMode by remember { mutableStateOf(prefs.volumeKeyCursorMode) }
    var bottomRowKeyMode by remember { mutableStateOf(prefs.bottomRowKeyMode) }
    var swipeToDelete by remember { mutableStateOf(prefs.swipeToDeleteEnabled) }
    var showKeyPreviews by remember { mutableStateOf(prefs.showKeyPreviews) }
    var showLayoutNameOnSpacebar by remember { mutableStateOf(prefs.showLayoutNameOnSpacebar) }
    var keyGlowRipple by remember { mutableStateOf(prefs.keyGlowRippleEnabled) }
    var showKeyHints by remember { mutableStateOf(prefs.showKeyHints) }
    var swipeUpFlickEnabled by remember { mutableStateOf(prefs.swipeUpFlickEnabled) }
    var longPressClipboardShortcuts by remember { mutableStateOf(prefs.longPressClipboardShortcuts) }
    var fontStyle by remember { mutableStateOf(prefs.fontStyle) }
    var fontScale by remember { mutableFloatStateOf(prefs.fontScale) }
    var heightScale by remember { mutableFloatStateOf(prefs.heightScale) }
    var heightScaleLandscape by remember { mutableFloatStateOf(prefs.heightScaleLandscape) }
    var keyMarginH by remember { mutableFloatStateOf(prefs.keyMarginH) }
    var keyMarginV by remember { mutableFloatStateOf(prefs.keyMarginV) }
    var bottomChinPadding by remember { mutableFloatStateOf(prefs.bottomChinPadding) }
    var showKeyBorders by remember { mutableStateOf(prefs.showKeyBorders) }
    DisposableEffect(context) {
        val rawPrefs = com.lekhani.android.data.settings.LekhaniPrefsProvider.getDevicePrefs(context)
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            when (key) {
                KeyboardPreferences.KEY_SPACEBAR_SWIPE_MODE -> spacebarSwipeMode = prefs.spacebarSwipeMode
                KeyboardPreferences.KEY_VOLUME_KEY_CURSOR_MODE -> volumeKeyCursorMode = prefs.volumeKeyCursorMode
                KeyboardPreferences.KEY_BOTTOM_ROW_KEY_MODE -> bottomRowKeyMode = prefs.bottomRowKeyMode
                KeyboardPreferences.KEY_SWIPE_TO_DELETE -> swipeToDelete = prefs.swipeToDeleteEnabled
                KeyboardPreferences.KEY_SHOW_KEY_PREVIEWS -> showKeyPreviews = prefs.showKeyPreviews
                KeyboardPreferences.KEY_SHOW_LAYOUT_NAME_ON_SPACEBAR -> showLayoutNameOnSpacebar = prefs.showLayoutNameOnSpacebar
                KeyboardPreferences.KEY_KEY_GLOW_RIPPLE -> keyGlowRipple = prefs.keyGlowRippleEnabled
                KeyboardPreferences.KEY_SHOW_KEY_HINTS -> showKeyHints = prefs.showKeyHints
                KeyboardPreferences.KEY_SWIPE_UP_FLICK -> swipeUpFlickEnabled = prefs.swipeUpFlickEnabled
                KeyboardPreferences.KEY_LONG_PRESS_CLIPBOARD_SHORTCUTS -> longPressClipboardShortcuts = prefs.longPressClipboardShortcuts
                KeyboardPreferences.KEY_FONT_STYLE -> fontStyle = prefs.fontStyle
                KeyboardPreferences.KEY_FONT_SCALE -> fontScale = prefs.fontScale
                KeyboardPreferences.KEY_HEIGHT_SCALE -> heightScale = prefs.heightScale
                KeyboardPreferences.KEY_HEIGHT_SCALE_LANDSCAPE -> heightScaleLandscape = prefs.heightScaleLandscape
                KeyboardPreferences.KEY_MARGIN_H -> keyMarginH = prefs.keyMarginH
                KeyboardPreferences.KEY_MARGIN_V -> keyMarginV = prefs.keyMarginV
                KeyboardPreferences.KEY_BOTTOM_CHIN -> bottomChinPadding = prefs.bottomChinPadding
                KeyboardPreferences.KEY_SHOW_KEY_BORDERS -> showKeyBorders = prefs.showKeyBorders
            }
        }
        rawPrefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { rawPrefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

        // ── 2. Gestures & Navigation Card ──────────────────────────────────
        if (showGestures) {
            SettingsSectionCard(
                title = if (isEnglish) "Gestures & Navigation" else "জেশ্চার ও নেভিগেশন",
                icon = Icons.Filled.Swipe
            ) {

                    // Spacebar Swipe Action
                    Text(
                        text = if (isEnglish) "Spacebar Swipe Action" else "স্পেসবারে সোয়াইপ মোড",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    com.lekhani.android.ui.components.SettingsSegmentedRow(
                        options = listOf(
                            KeyboardPreferences.SpacebarSwipeMode.CURSOR_NAV to
                                (if (isEnglish) "Cursor" else "কার্সর"),
                            KeyboardPreferences.SpacebarSwipeMode.LAYOUT_SWITCH to
                                (if (isEnglish) "Layout" else "লেআউট"),
                            KeyboardPreferences.SpacebarSwipeMode.DISABLED to
                                (if (isEnglish) "Off" else "বন্ধ"),
                        ),
                        selectedValue = spacebarSwipeMode,
                        onSelect = { mode ->
                            spacebarSwipeMode = mode
                            prefs.spacebarSwipeMode = mode
                        },
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    // Spacebar Hold (400 ms long-press)
                    var spacebarHoldAction by remember { mutableStateOf(prefs.spacebarHoldAction) }
                    val dualHoldLabel = when (spacebarSwipeMode) {
                        KeyboardPreferences.SpacebarSwipeMode.LAYOUT_SWITCH -> if (isEnglish) "Cursor" else "কার্সর"
                        KeyboardPreferences.SpacebarSwipeMode.CURSOR_NAV -> if (isEnglish) "Layout" else "লেআউট"
                        KeyboardPreferences.SpacebarSwipeMode.DISABLED -> if (isEnglish) "Picker" else "পিকার"
                    }
                    Text(
                        text = if (isEnglish) "Spacebar Hold (Long-Press)" else "স্পেসবার ধরে রাখা (লং-প্রেস)",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    val holdOptions = if (spacebarSwipeMode == KeyboardPreferences.SpacebarSwipeMode.DISABLED) {
                        listOf(
                            KeyboardPreferences.SpacebarHoldAction.LAYOUT_PICKER to (if (isEnglish) "Picker" else "পিকার"),
                            KeyboardPreferences.SpacebarHoldAction.OFF to (if (isEnglish) "Off" else "বন্ধ"),
                        )
                    } else {
                        listOf(
                            KeyboardPreferences.SpacebarHoldAction.DUAL_GESTURE to dualHoldLabel,
                            KeyboardPreferences.SpacebarHoldAction.LAYOUT_PICKER to (if (isEnglish) "Picker" else "পিকার"),
                            KeyboardPreferences.SpacebarHoldAction.OFF to (if (isEnglish) "Off" else "বন্ধ"),
                        )
                    }
                    val effectiveHoldSelection = if (
                        spacebarSwipeMode == KeyboardPreferences.SpacebarSwipeMode.DISABLED &&
                        spacebarHoldAction == KeyboardPreferences.SpacebarHoldAction.DUAL_GESTURE
                    ) {
                        KeyboardPreferences.SpacebarHoldAction.LAYOUT_PICKER
                    } else {
                        spacebarHoldAction
                    }
                    com.lekhani.android.ui.components.SettingsSegmentedRow(
                        options = holdOptions,
                        selectedValue = effectiveHoldSelection,
                        onSelect = { action ->
                            spacebarHoldAction = action
                            prefs.spacebarHoldAction = action
                        },
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                    // Bottom Row Key Mode
                    Text(
                        text = if (isEnglish) "Bottom Row Key (Beside Space)" else "নিচের সারির বোতাম (স্পেসের বামে)",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    com.lekhani.android.ui.components.SettingsSegmentedRow(
                        options = listOf(
                            KeyboardPreferences.BottomRowKeyMode.LANGUAGE_SWITCH to
                                (if (isEnglish) "Globe" else "ভাষা"),
                            KeyboardPreferences.BottomRowKeyMode.EMOJI to
                                (if (isEnglish) "Emoji" else "ইমোজি"),
                            KeyboardPreferences.BottomRowKeyMode.SMART to
                                (if (isEnglish) "Comma (,)" else "কমা (,)"),
                        ),
                        selectedValue = bottomRowKeyMode,
                        onSelect = { mode ->
                            bottomRowKeyMode = mode
                            prefs.bottomRowKeyMode = mode
                        },
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                    // Swipe to Delete
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = if (isEnglish) "Swipe to Delete" else "সোয়াইপ করে মুছুন",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                            )
                            Text(
                                text = if (isEnglish) "Slide left from backspace to delete" else "মুছতে ব্যাকস্পেস থেকে বামে সোয়াইপ করুন",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LekhaniSwitch(
                            checked = swipeToDelete,
                            onCheckedChange = {
                                swipeToDelete = it
                                prefs.swipeToDeleteEnabled = it
                            }
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                    // Volume Key Cursor
                    Text(
                        text = if (isEnglish) "Volume Key Cursor" else "ভলিউম কী দিয়ে কার্সর",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    com.lekhani.android.ui.components.SettingsSegmentedRow(
                        options = listOf(
                            KeyboardPreferences.VolumeKeyCursorMode.DISABLED to
                                (if (isEnglish) "Off" else "বন্ধ"),
                            KeyboardPreferences.VolumeKeyCursorMode.UP_LEFT_DOWN_RIGHT to
                                (if (isEnglish) "Up = Left" else "আপ = বামে"),
                            KeyboardPreferences.VolumeKeyCursorMode.UP_RIGHT_DOWN_LEFT to
                                (if (isEnglish) "Up = Right" else "আপ = ডানে"),
                        ),
                        selectedValue = volumeKeyCursorMode,
                        onSelect = { mode ->
                            volumeKeyCursorMode = mode
                            prefs.volumeKeyCursorMode = mode
                        },
                    )
            }
        }

        // ── 3. Display & Keys Card ─────────────────────────────────────────
        if (showDisplay) {
            SettingsSectionCard(
                title = if (isEnglish) "Display & Keys" else "ডিসপ্লে ও কী বিন্যাস",
                icon = Icons.Filled.Palette
            ) {

                    // Font Style — clean row opening a visual 2-column font preview sheet
                    val fontOptions = remember(isEnglish) {
                        listOf(
                            Triple(KeyboardPreferences.FONT_SYSTEM, if (isEnglish) "Noto Sans" else "নোটো স্যান্স", androidx.compose.ui.text.font.FontFamily(androidx.compose.ui.text.font.Font(com.lekhani.android.R.font.noto_sans_bengali))),
                            Triple(KeyboardPreferences.FONT_HIND_SILIGURI, if (isEnglish) "Hind Siliguri" else "হিন্দ শিলিগুড়ি", androidx.compose.ui.text.font.FontFamily(androidx.compose.ui.text.font.Font(com.lekhani.android.R.font.hind_siliguri))),
                            Triple(KeyboardPreferences.FONT_BALOO_DA_2, if (isEnglish) "Baloo Da 2" else "বালু দা ২", androidx.compose.ui.text.font.FontFamily(androidx.compose.ui.text.font.Font(com.lekhani.android.R.font.baloo_da_2))),
                            Triple(KeyboardPreferences.FONT_NOTO_SERIF_BENGALI, if (isEnglish) "Noto Serif" else "নোটো সেরিফ", androidx.compose.ui.text.font.FontFamily(androidx.compose.ui.text.font.Font(com.lekhani.android.R.font.noto_serif_bengali))),
                            Triple(KeyboardPreferences.FONT_TIRO_BANGLA, if (isEnglish) "Tiro Bangla" else "তিরো বাংলা", androidx.compose.ui.text.font.FontFamily(androidx.compose.ui.text.font.Font(com.lekhani.android.R.font.tiro_bangla))),
                            Triple(KeyboardPreferences.FONT_JETBRAINS_MONO, "JetBrains Mono", androidx.compose.ui.text.font.FontFamily(androidx.compose.ui.text.font.Font(com.lekhani.android.R.font.jetbrains_mono))),
                            Triple(KeyboardPreferences.FONT_SPACE_MONO, "Space Mono", androidx.compose.ui.text.font.FontFamily(androidx.compose.ui.text.font.Font(com.lekhani.android.R.font.space_mono))),
                            Triple(KeyboardPreferences.FONT_SANS_SERIF, "Sans", androidx.compose.ui.text.font.FontFamily.SansSerif),
                            Triple(KeyboardPreferences.FONT_SERIF, "Serif", androidx.compose.ui.text.font.FontFamily.Serif),
                            Triple(KeyboardPreferences.FONT_MONOSPACE, "Mono", androidx.compose.ui.text.font.FontFamily.Monospace),
                        )
                    }
                    val activeFontLabel = fontOptions.firstOrNull { it.first == fontStyle }?.second
                        ?: (if (isEnglish) "Noto Sans" else "নোটো স্যান্স")
                    var showFontSheet by remember { mutableStateOf(false) }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable { showFontSheet = true }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (isEnglish) "Font Style" else "কী ফন্ট স্টাইল",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isEnglish) "$activeFontLabel · Tap to preview all" else "$activeFontLabel · সব ফন্ট দেখুন",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (showFontSheet) {
                        @OptIn(ExperimentalMaterial3Api::class)
                        ModalBottomSheet(
                            onDismissRequest = { showFontSheet = false },
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .padding(bottom = 24.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = if (isEnglish) "Keycap Font" else "কী-ক্যাপ ফন্ট",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                fontOptions.chunked(2).forEach { pair ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        pair.forEach { (styleId, label, family) ->
                                            val isSel = fontStyle == styleId
                                            Surface(
                                                onClick = {
                                                    fontStyle = styleId
                                                    prefs.fontStyle = styleId
                                                    showFontSheet = false
                                                },
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(14.dp),
                                                color = if (isSel) MaterialTheme.colorScheme.primaryContainer
                                                else MaterialTheme.colorScheme.surfaceContainerHigh,
                                                border = androidx.compose.foundation.BorderStroke(
                                                    if (isSel) 1.5.dp else 1.dp,
                                                    if (isSel) MaterialTheme.colorScheme.primary
                                                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                                )
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = "অ ক · Ab",
                                                            fontFamily = family,
                                                            fontSize = 18.sp,
                                                            color = if (isSel) MaterialTheme.colorScheme.onPrimaryContainer
                                                            else MaterialTheme.colorScheme.onSurface
                                                        )
                                                        if (isSel) {
                                                            Icon(
                                                                imageVector = Icons.Filled.Check,
                                                                contentDescription = null,
                                                                tint = MaterialTheme.colorScheme.primary,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    }
                                                    Text(
                                                        text = label,
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Medium
                                                        ),
                                                        color = if (isSel) MaterialTheme.colorScheme.onPrimaryContainer
                                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                        if (pair.size == 1) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Keyboard Height (Portrait)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isEnglish) "Keyboard Height (Portrait)" else "কীবোর্ডের উচ্চতা (পোর্ট্রেট)",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                            )
                            Text(
                                text = "${(heightScale * 100).toInt()}%",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        val portraitPresets = listOf(
                            0.88f to (if (isEnglish) "Compact" else "ছোট"),
                            1.00f to (if (isEnglish) "Normal" else "স্বাভাবিক"),
                            1.10f to (if (isEnglish) "Tall" else "লম্বা"),
                            1.20f to (if (isEnglish) "Extra" else "অতিরিক্ত")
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
                                portraitPresets.forEach { (preset, label) ->
                                    val isSel = kotlin.math.abs(heightScale - preset) < 0.025f
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(CircleShape)
                                            .background(
                                                if (isSel) MaterialTheme.colorScheme.primaryContainer
                                                else Color.Transparent
                                            )
                                            .clickable {
                                                heightScale = preset
                                                prefs.heightScale = preset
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
                        Slider(
                            value = heightScale,
                            onValueChange = {
                                heightScale = it
                                prefs.heightScale = it
                            },
                            valueRange = 0.80f..1.25f,
                            steps = 8
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                    // Keyboard Height (Landscape)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isEnglish) "Keyboard Height (Landscape)" else "কীবোর্ডের উচ্চতা (ল্যান্ডস্কেপ)",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                            )
                            Text(
                                text = "${(heightScaleLandscape * 100).toInt()}%",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        val landscapePresets = listOf(
                            0.72f to (if (isEnglish) "Compact" else "ছোট"),
                            0.82f to (if (isEnglish) "Balanced" else "স্বাভাবিক"),
                            0.96f to (if (isEnglish) "Tall" else "লম্বা")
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
                                landscapePresets.forEach { (preset, label) ->
                                    val isSel = kotlin.math.abs(heightScaleLandscape - preset) < 0.025f
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(CircleShape)
                                            .background(
                                                if (isSel) MaterialTheme.colorScheme.primaryContainer
                                                else Color.Transparent
                                            )
                                            .clickable {
                                                heightScaleLandscape = preset
                                                prefs.heightScaleLandscape = preset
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
                        Slider(
                            value = heightScaleLandscape,
                            onValueChange = {
                                heightScaleLandscape = it
                                prefs.heightScaleLandscape = it
                            },
                            valueRange = 0.65f..1.10f,
                            steps = 8
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                    // Key Spacing & Density
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = if (isEnglish) "Key Spacing" else "কী-এর মধ্যকার ফাঁকা জায়গা",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                                )
                                Text(
                                    text = if (isEnglish) "Adjust gap between keycaps and key density"
                                           else "কী-ক্যাপের ফাঁকা জায়গা ও ঘনত্ব নির্ধারণ করুন",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "${String.format(java.util.Locale.US, "%.1f", keyMarginH)} × ${String.format(java.util.Locale.US, "%.1f", keyMarginV)} dp",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        val spacingPresets = listOf(
                            Triple(1.5f, 2.5f, if (isEnglish) "Tight" else "ঘন"),
                            Triple(3.0f, 4.0f, if (isEnglish) "Balanced" else "স্বাভাবিক"),
                            Triple(4.8f, 6.0f, if (isEnglish) "Spacious" else "প্রশস্ত")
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
                                spacingPresets.forEach { (hVal, vVal, label) ->
                                    val isSel = kotlin.math.abs(keyMarginH - hVal) < 0.4f &&
                                        kotlin.math.abs(keyMarginV - vVal) < 0.4f
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(CircleShape)
                                            .background(
                                                if (isSel) MaterialTheme.colorScheme.primaryContainer
                                                else Color.Transparent
                                            )
                                            .clickable {
                                                keyMarginH = hVal
                                                keyMarginV = vVal
                                                prefs.keyMarginH = hVal
                                                prefs.keyMarginV = vVal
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
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                    // Font Scale
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (isEnglish) "Key Font Size" else "ফন্ট সাইজ স্কেল",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                            )
                            Text(
                                text = "${(fontScale * 100).toInt()}%",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = fontScale,
                            onValueChange = {
                                fontScale = it
                                prefs.fontScale = it
                            },
                            valueRange = 0.8f..1.3f,
                            steps = 4
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                    // Bottom Spacing (Ergonomics)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = if (isEnglish) "Extra Bottom Margin" else "অতিরিক্ত নিচের ফাঁকা জায়গা",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                                )
                                Text(
                                    text = if (isEnglish) "Optional lift above the automatic system navigation bar inset"
                                           else "সিস্টেম ন্যাভিগেশন বারের ওপরে ঐচ্ছিক অতিরিক্ত দূরত্ব",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = if (bottomChinPadding.toInt() == 0) {
                                    if (isEnglish) "None (0 dp)" else "বন্ধ (০ dp)"
                                } else {
                                    "${bottomChinPadding.toInt()} dp"
                                },
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = bottomChinPadding,
                            onValueChange = {
                                bottomChinPadding = it
                                prefs.bottomChinPadding = it
                            },
                            valueRange = 0f..24f,
                            steps = 5
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                    // Key Borders
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = if (isEnglish) "Key Borders" else "কী বর্ডার",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                            )
                            Text(
                                text = if (isEnglish) "Show outlines around keys" else "কী-এর চারপাশে বর্ডার দেখাবে",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LekhaniSwitch(
                            checked = showKeyBorders,
                            onCheckedChange = {
                                showKeyBorders = it
                                prefs.showKeyBorders = it
                            }
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                    // Key Previews (Popups)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = if (isEnglish) "Key Press Popups" else "কী প্রেস প্রিভিউ বাবল",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                            )
                            Text(
                                text = if (isEnglish) "Show character preview above pressed key" else "কী চাপলে উপরে প্রিভিউ বাবল দেখাবে",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LekhaniSwitch(
                            checked = showKeyPreviews,
                            onCheckedChange = {
                                showKeyPreviews = it
                                prefs.showKeyPreviews = it
                            }
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                    // Key Subscripts (Hints)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = if (isEnglish) "Key Hints" else "কী সহায়িকা",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                            )
                            Text(
                                text = if (isEnglish) "Show shifted characters on keys"
                                       else "কী-এর কোণায় শিফট বর্ণ দেখাবে",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LekhaniSwitch(
                            checked = showKeyHints,
                            onCheckedChange = {
                                showKeyHints = it
                                prefs.showKeyHints = it
                            }
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                    // Swipe Up Flick
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = if (isEnglish) "Swipe-Up for Shift" else "উপরে সোয়াইপ করে শিফট",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                            )
                            Text(
                                text = if (isEnglish) "Flick key upward to type shifted letter"
                                       else "কী-এর উপর সোয়াইপ করে শিফট বর্ণ লিখুন",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LekhaniSwitch(
                            checked = swipeUpFlickEnabled,
                            onCheckedChange = {
                                swipeUpFlickEnabled = it
                                prefs.swipeUpFlickEnabled = it
                            }
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                    // Long-Press Clipboard Shortcuts (C, V, X, A)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = if (isEnglish) "Long-Press Shortcuts (Copy, Paste, Undo)" else "লং প্রেস শর্টকাট (কপি, পেস্ট, আনডু)",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                            )
                            Text(
                                text = if (isEnglish) "Long-press C copy, V paste, X cut, A select all, Z undo, Y redo on English / Avro"
                                       else "ইংরেজি ও অভ্রতে C কপি, V পেস্ট, X কাট, A সিলেক্ট অল, Z আনডু, Y রিডু",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LekhaniSwitch(
                            checked = longPressClipboardShortcuts,
                            onCheckedChange = {
                                longPressClipboardShortcuts = it
                                prefs.longPressClipboardShortcuts = it
                            }
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                    // Show Layout Name on Spacebar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = if (isEnglish) "Layout Name on Spacebar" else "স্পেসবারে লেআউটের নাম",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                            )
                            Text(
                                text = if (isEnglish) "Show layout label on spacebar" else "স্পেসবারে লেআউটের নাম দেখাবে",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LekhaniSwitch(
                            checked = showLayoutNameOnSpacebar,
                            onCheckedChange = {
                                showLayoutNameOnSpacebar = it
                                prefs.showLayoutNameOnSpacebar = it
                            }
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                    // Key Glow Ripple
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = if (isEnglish) "Touch Ripple" else "টাচ রিপল",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                            )
                            Text(
                                text = if (isEnglish) "Visual ripple effect on key press" else "কী চাপলে রিপল অ্যানিমেশন দেখাবে",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LekhaniSwitch(
                            checked = keyGlowRipple,
                            onCheckedChange = {
                                keyGlowRipple = it
                                prefs.keyGlowRippleEnabled = it
                            }
                        )
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    var motionMode by remember { mutableStateOf(prefs.motionMode) }
                    val isPowerSave = remember(context, motionMode) {
                        runCatching {
                            context.getSystemService(android.os.PowerManager::class.java)?.isPowerSaveMode == true
                        }.getOrDefault(false)
                    }
                    val sysAnimEnabled = remember(motionMode) {
                        runCatching { android.animation.ValueAnimator.areAnimatorsEnabled() }.getOrDefault(true)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (isEnglish) "Effects Motion" else "ইফেক্ট মোশন",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                        )
                        com.lekhani.android.ui.components.SettingsSegmentedRow(
                            label = if (isEnglish) "Mode" else "মোড",
                            options = listOf(
                                KeyboardPreferences.MotionMode.AUTO to (if (isEnglish) "Auto" else "অটো"),
                                KeyboardPreferences.MotionMode.ON to (if (isEnglish) "On" else "চালু"),
                                KeyboardPreferences.MotionMode.OFF to (if (isEnglish) "Off" else "বন্ধ"),
                            ),
                            selectedValue = motionMode,
                            onSelect = { mode ->
                                motionMode = mode
                                prefs.motionMode = mode
                            },
                        )
                        Text(
                            text = when {
                                motionMode == KeyboardPreferences.MotionMode.AUTO && isPowerSave ->
                                    if (isEnglish) "Paused by Battery Saver." else "ব্যাটারি সেভার চালু থাকায় থামানো আছে।"
                                motionMode == KeyboardPreferences.MotionMode.AUTO && !sysAnimEnabled ->
                                    if (isEnglish) "System animations are off." else "সিস্টেম অ্যানিমেশন বন্ধ আছে।"
                                motionMode == KeyboardPreferences.MotionMode.AUTO ->
                                    if (isEnglish) "Respects Battery Saver and system animation settings." else "ব্যাটারি সেভার ও সিস্টেম অ্যানিমেশন সেটিংস মেনে চলে।"
                                motionMode == KeyboardPreferences.MotionMode.ON ->
                                    if (isEnglish) "Keeps ripples and animations active even in Battery Saver." else "ব্যাটারি সেভারেও রিপল ও অ্যানিমেশন চালু রাখে।"
                                else ->
                                    if (isEnglish) "Disables all ripples, trails, and theme animations." else "সব রিপল, ট্রেইল ও থিম অ্যানিমেশন বন্ধ রাখে।"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
            }
        }
}
