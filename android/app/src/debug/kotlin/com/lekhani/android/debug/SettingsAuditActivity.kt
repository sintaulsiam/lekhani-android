package com.lekhani.android.debug

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.lekhani.android.data.clipboard.LekhaniClipboardStore
import com.lekhani.android.data.clipboard.RetentionPeriod
import com.lekhani.android.data.dictionary.LekhaniDictionaryManager
import com.lekhani.android.data.settings.KeyboardPreferences
import com.lekhani.android.ffi.LekhaniLayoutType
import com.lekhani.android.theme.ThemeRegistry
import com.lekhani.android.ui.LekhaniAppTheme
import com.lekhani.android.ui.about.AboutPrivacyTab
import com.lekhani.android.ui.avro.AvroCheatSheetDialog
import com.lekhani.android.ui.backup.BackupRestoreSheet
import com.lekhani.android.ui.clipboard.ClipboardManagerSheet
import com.lekhani.android.ui.clipboard.CombinedTextDialog
import com.lekhani.android.ui.clipboard.RetentionPeriodDialog
import com.lekhani.android.ui.dictionary.DictionaryManagementSheet
import com.lekhani.android.ui.layoutflow.LayoutFlowScreen
import com.lekhani.android.ui.onboarding.OnboardingWizard
import com.lekhani.android.ui.preferences.AvroSettingsDialog
import com.lekhani.android.ui.preferences.EnglishSettingsDialog
import com.lekhani.android.ui.preferences.GboardSettingsDialog
import com.lekhani.android.ui.preferences.LpsPhoneticSettingsDialog
import com.lekhani.android.ui.preferences.NationalSettingsDialog
import com.lekhani.android.ui.preferences.PreferencesTabContent
import com.lekhani.android.ui.preferences.ProbahoSettingsDialog
import com.lekhani.android.ui.preferences.ProbhatSettingsDialog
import com.lekhani.android.ui.theme.HapticsSoundSheet
import com.lekhani.android.ui.theme.ThemeEditorScreen
import com.lekhani.android.ui.theme.ThemeImportDialog
import com.lekhani.android.ui.theme.ThemePackExportDialog
import com.lekhani.android.ui.theme.ThemePreviewBottomBar
import com.lekhani.android.ui.theme.ThemeShareDialog
import com.lekhani.android.ui.theme.ThemeStudioSheet
import com.lekhani.android.ui.theme.ToolbarCustomizationSheet
import com.lekhani.android.ui.tools.ToolsFeedbackTab

/**
 * Debug-only visual QA harness that renders EVERY screen, sheet, dialog,
 * and preview state in the Lekhani Settings app using the REAL Compose UI,
 * real Material 3 theme, and real edge-to-edge system insets.
 *
 * Excluded automatically from release builds (lives under `src/debug`).
 */
class SettingsAuditActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val screen = intent.getStringExtra("screen") ?: "prefs_0"
        val isDark = intent.getBooleanExtra("dark", false)
        val isEnglish = intent.getBooleanExtra("en", true)

        val prefs = KeyboardPreferences.get(this)
        val dictManager = LekhaniDictionaryManager()
        val clipboardStore = LekhaniClipboardStore(this)

        setContent {
            val mode = if (isDark) KeyboardPreferences.AppThemeMode.DARK else KeyboardPreferences.AppThemeMode.LIGHT
            LekhaniAppTheme(appThemeMode = mode) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    AuditTarget(
                        screen = screen,
                        prefs = prefs,
                        dictManager = dictManager,
                        clipboardStore = clipboardStore,
                        isEnglish = isEnglish,
                    )
                }
            }
        }
    }
}

@Composable
private fun AuditTarget(
    screen: String,
    prefs: KeyboardPreferences,
    dictManager: LekhaniDictionaryManager,
    clipboardStore: LekhaniClipboardStore,
    isEnglish: Boolean,
) {
    when (screen) {
        "onboarding" -> OnboardingWizard(
            keyboardPrefs = prefs,
            onOpenImeSettings = {},
            onOpenImePicker = {},
            onThemeChanged = {},
            onFinish = {},
        )
        "prefs_0" -> Box(Modifier.fillMaxSize().statusBarsPadding()) {
            PreferencesTabContent(
                prefs = prefs, dictManager = dictManager, isEnglish = isEnglish,
                onOpenToolbarCustomizer = {}, onOpenDictionaryManager = {}, onOpenAbout = {},
                initialCategoryIndex = 0,
            )
        }
        "prefs_1" -> Box(Modifier.fillMaxSize().statusBarsPadding()) {
            PreferencesTabContent(
                prefs = prefs, dictManager = dictManager, isEnglish = isEnglish,
                onOpenToolbarCustomizer = {}, onOpenDictionaryManager = {}, onOpenAbout = {},
                initialCategoryIndex = 1,
            )
        }
        "prefs_2" -> Box(Modifier.fillMaxSize().statusBarsPadding()) {
            PreferencesTabContent(
                prefs = prefs, dictManager = dictManager, isEnglish = isEnglish,
                onOpenToolbarCustomizer = {}, onOpenDictionaryManager = {}, onOpenAbout = {},
                initialCategoryIndex = 2,
            )
        }
        "prefs_3" -> Box(Modifier.fillMaxSize().statusBarsPadding()) {
            PreferencesTabContent(
                prefs = prefs, dictManager = dictManager, isEnglish = isEnglish,
                onOpenToolbarCustomizer = {}, onOpenDictionaryManager = {}, onOpenAbout = {},
                initialCategoryIndex = 3,
            )
        }
        "prefs_search" -> Box(Modifier.fillMaxSize().statusBarsPadding()) {
            PreferencesTabContent(
                prefs = prefs, dictManager = dictManager, isEnglish = isEnglish,
                onOpenToolbarCustomizer = {}, onOpenDictionaryManager = {}, onOpenAbout = {},
                initialSearchQuery = "key",
            )
        }
        "theme_studio" -> ThemeStudioSheet(
            prefs = prefs, isEnglish = isEnglish, onClose = {}, showBackButton = true,
        )
        "theme_editor" -> ThemeEditorScreen(
            initialTheme = ThemeRegistry.THEME_CRYSTAL_DAYBREAK,
            isEnglish = isEnglish,
            onSave = {}, onShare = {}, onCancel = {},
        )
        "theme_editor_reactive" -> ThemeEditorScreen(
            initialTheme = ThemeRegistry.THEME_TAP_WAVE_AURORA,
            isEnglish = isEnglish,
            onSave = {}, onShare = {}, onCancel = {},
        )
        "theme_share" -> ThemeShareDialog(
            theme = ThemeRegistry.THEME_TAP_WAVE_AURORA, isEnglish = isEnglish, onDismiss = {},
        )
        "theme_pack_export" -> ThemePackExportDialog(
            availableThemes = ThemeRegistry.PRESET_THEMES.take(8),
            initialSelectedIds = setOf(ThemeRegistry.ID_TAP_WAVE_AURORA, ThemeRegistry.ID_FLOW_TEAL),
            isEnglish = isEnglish,
            onDismiss = {},
        )
        "theme_import" -> ThemeImportDialog(
            initialPayload = "",
            isEnglish = isEnglish,
            onPickFile = {}, onImportThemes = { _, _ -> }, onDismiss = {},
        )
        "theme_preview_glass" -> BottomPreviewHost(ThemeRegistry.THEME_CRYSTAL_DAYBREAK, prefs, isEnglish)
        "theme_preview_reactive" -> BottomPreviewHost(ThemeRegistry.THEME_TAP_WAVE_AURORA, prefs, isEnglish)
        "theme_preview_chroma" -> BottomPreviewHost(ThemeRegistry.THEME_RGB_WAVE_AMOLED, prefs, isEnglish)
        "theme_preview_standard" -> BottomPreviewHost(ThemeRegistry.THEME_FLOW_TEAL, prefs, isEnglish)
        "theme_preview_dragon" -> BottomPreviewHost(ThemeRegistry.THEME_FIRE_DRAGON, prefs, isEnglish)
        "layout_flow" -> LayoutFlowScreen(
            enabledLayouts = listOf(LekhaniLayoutType.PROBAHO, LekhaniLayoutType.AVRO, LekhaniLayoutType.ENGLISH),
            activeLayout = LekhaniLayoutType.PROBAHO,
            isEnglish = isEnglish,
            onLayoutsReordered = {}, onActiveLayoutChanged = {}, onResetToDefault = {}, onBack = {},
        )
        "layout_probaho" -> ProbahoSettingsDialog(prefs = prefs, isEnglish = isEnglish, onDismiss = {})
        "layout_avro" -> AvroSettingsDialog(prefs = prefs, isEnglish = isEnglish, onDismiss = {})
        "layout_lps" -> LpsPhoneticSettingsDialog(prefs = prefs, isEnglish = isEnglish, onDismiss = {})
        "layout_probhat" -> ProbhatSettingsDialog(prefs = prefs, isEnglish = isEnglish, onDismiss = {})
        "layout_national" -> NationalSettingsDialog(prefs = prefs, isEnglish = isEnglish, onDismiss = {})
        "layout_gboard" -> GboardSettingsDialog(prefs = prefs, isEnglish = isEnglish, onDismiss = {})
        "layout_english" -> EnglishSettingsDialog(prefs = prefs, isEnglish = isEnglish, onDismiss = {})
        "avro_cheatsheet" -> AvroCheatSheetDialog(isEnglish = isEnglish, onDismiss = {})
        "toolbar" -> ToolbarCustomizationSheet(prefs = prefs, isEnglish = isEnglish, onClose = {})
        "haptics" -> HapticsSoundSheet(prefs = prefs, onClose = {}, isEnglish = isEnglish)
        "dictionary" -> DictionaryManagementSheet(dictManager = dictManager, isEnglish = isEnglish, onClose = {})
        "backup" -> BackupRestoreSheet(dictManager = dictManager, isEnglish = isEnglish, onClose = {})
        "clipboard" -> ClipboardManagerSheet(
            clipboardStore = clipboardStore, prefs = prefs, isEnglish = isEnglish, showBackButton = true, onClose = {},
        )
        "clip_retention" -> RetentionPeriodDialog(
            currentPeriod = RetentionPeriod.TWENTY_FOUR_HOURS, isEnglish = isEnglish, onSelectPeriod = {}, onDismiss = {},
        )
        "clip_combined" -> CombinedTextDialog(
            text = "First copied snippet\nSecond copied snippet\nআমি বাংলায় লিখি",
            itemCount = 3, isEnglish = isEnglish, onDismiss = {},
        )
        "tools" -> Box(Modifier.fillMaxSize().statusBarsPadding()) {
            ToolsFeedbackTab(
                prefs = prefs, dictManager = dictManager, isEnglish = isEnglish,
                onOpenToolbarCustomizer = {}, onOpenDictionaryManager = {}, onOpenClipboardManager = {},
            )
        }
        "about" -> Box(Modifier.fillMaxSize().statusBarsPadding()) {
            AboutPrivacyTab(isEnglish = isEnglish)
        }
    }
}

@Composable
private fun BottomPreviewHost(
    theme: com.lekhani.android.theme.KeyboardTheme,
    prefs: KeyboardPreferences,
    isEnglish: Boolean,
) {
    Box(
        modifier = Modifier.fillMaxSize().navigationBarsPadding(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        ThemePreviewBottomBar(
            theme = theme,
            isApplied = false,
            isEnglish = isEnglish,
            prefs = prefs,
            selectedRippleStyle = theme.rippleStyle,
            onApply = {},
            onFork = {},
            onShare = {},
            onDismiss = {},
        )
    }
}
