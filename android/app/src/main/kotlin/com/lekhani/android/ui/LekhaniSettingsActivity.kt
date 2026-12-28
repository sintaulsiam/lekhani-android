package com.lekhani.android.ui

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.database.ContentObserver
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import com.lekhani.android.ui.layoutflow.LayoutFlowScreen
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.border
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.key
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.zIndex
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.filled.DragHandle
import com.lekhani.android.ui.components.LekhaniBrandLogo
import com.lekhani.android.ui.components.LekhaniSwitch
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import com.lekhani.android.ui.onboarding.OnboardingWizard
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import com.lekhani.android.ui.preferences.ProbahoSettingsDialog
import com.lekhani.android.ui.preferences.AvroSettingsDialog
import com.lekhani.android.ui.preferences.LpsPhoneticSettingsDialog
import com.lekhani.android.ui.preferences.ProbhatSettingsDialog
import com.lekhani.android.ui.preferences.NationalSettingsDialog
import com.lekhani.android.ui.preferences.GboardSettingsDialog
import com.lekhani.android.ui.preferences.EnglishSettingsDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

import com.lekhani.android.data.clipboard.LekhaniClipboardStore
import com.lekhani.android.data.dictionary.LekhaniDictionaryManager
import com.lekhani.android.data.settings.KeyboardPreferences
import com.lekhani.android.ffi.LekhaniLayoutType
import com.lekhani.android.model.LayoutRegistry
import com.lekhani.android.theme.KeyboardTheme
import com.lekhani.android.theme.ThemeRegistry
import com.lekhani.android.ui.about.AboutPrivacyTab
import com.lekhani.android.ui.backup.BackupRestoreSheet
import com.lekhani.android.ui.clipboard.ClipboardManagerSheet
import com.lekhani.android.ui.dictionary.DictionaryManagementSheet
import com.lekhani.android.ui.preferences.PreferencesTabContent
import com.lekhani.android.ui.theme.ThemeStudioSheet
import com.lekhani.android.ui.theme.ToolbarCustomizationSheet

/**
 * LekhaniSettingsActivity
 * Main entry point and modern 4-tab Material 3 Settings app for Lekhani Keyboard.
 * Uncluttered navigation bar:
 * - Layouts
 * - Themes
 * - Preferences
 * - Clipboard
 * Dynamic multi-theme support mirroring selected KeyboardTheme live.
 */
class LekhaniSettingsActivity : ComponentActivity() {

    companion object {
        const val EXTRA_OPEN_CLIPBOARD = "open_clipboard"
        const val EXTRA_OPEN_DICTIONARY = "open_dictionary"
        const val EXTRA_OPEN_BACKUP = "open_backup"
        const val EXTRA_TAB_INDEX = "tab_index"
    }

    private val requestedTabState = mutableStateOf(0)
    private val requestedOpenDictionaryState = mutableStateOf(false)
    private val requestedOpenBackupState = mutableStateOf(false)
    private val pendingThemeImportState = mutableStateOf<String?>(null)

    private fun handleThemeShareIntent(intent: Intent?) {
        val dataStr = intent?.data?.toString() ?: return
        if (com.lekhani.android.theme.ThemeSchema.isShareLink(dataStr)) {
            pendingThemeImportState.value = dataStr
            requestedTabState.value = 2
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        try {
            com.lekhani.android.data.dictionary.LekhaniAssetInstaller.installAssetsIfNeeded(applicationContext)
        } catch (_: Exception) {}

        val startTab = if (intent?.getBooleanExtra(EXTRA_OPEN_CLIPBOARD, false) == true) {
            3
        } else {
            intent?.getIntExtra(EXTRA_TAB_INDEX, 0) ?: 0
        }
        requestedTabState.value = startTab
        if (intent?.getBooleanExtra(EXTRA_OPEN_DICTIONARY, false) == true) {
            requestedOpenDictionaryState.value = true
        }
        if (intent?.getBooleanExtra(EXTRA_OPEN_BACKUP, false) == true) {
            requestedOpenBackupState.value = true
        }
        handleThemeShareIntent(intent)

        setContent {
            val context = LocalContext.current
            val currentTab by requestedTabState
            val openDictionaryReq by requestedOpenDictionaryState
            val openBackupReq by requestedOpenBackupState
            val pendingThemeImport by pendingThemeImportState
            val keyboardPrefs = remember { KeyboardPreferences.get(context) }
            var currentThemeId by remember { mutableStateOf(keyboardPrefs.themeId) }
            var currentAppThemeMode by remember { mutableStateOf(keyboardPrefs.appThemeMode) }
            val activeTheme = remember(currentThemeId) {
                com.lekhani.android.ime.ThemeSyncController.resolveActiveTheme(context, keyboardPrefs)
            }

            LekhaniAppTheme(theme = activeTheme, appThemeMode = currentAppThemeMode) {
                val isLightSurface = MaterialTheme.colorScheme.background.luminance() > 0.5f
                LaunchedEffect(isLightSurface) {
                    val controller = WindowCompat.getInsetsController(window, window.decorView)
                    controller.isAppearanceLightStatusBars = isLightSurface
                    controller.isAppearanceLightNavigationBars = isLightSurface
                }
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    LekhaniSettingsScreen(
                        initialTab = currentTab,
                        initialOpenDictionary = openDictionaryReq,
                        initialOpenBackup = openBackupReq,
                        pendingThemeImportPayload = pendingThemeImport,
                        onConsumePendingThemeImport = { pendingThemeImportState.value = null },
                        onThemeChanged = { newThemeId ->
                            currentThemeId = newThemeId
                        },
                        onAppThemeModeChanged = { newMode ->
                            currentAppThemeMode = newMode
                        },
                        onOpenImeSettings = {
                            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
                        },
                        onOpenImePicker = {
                            window.decorView.postDelayed({
                                val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                                try {
                                    imm?.showInputMethodPicker()
                                } catch (_: Exception) {
                                    startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
                                }
                            }, 150L)
                        }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val tab = if (intent.getBooleanExtra(EXTRA_OPEN_CLIPBOARD, false)) {
            3
        } else {
            intent.getIntExtra(EXTRA_TAB_INDEX, -1).takeIf { it >= 0 }
        }
        if (tab != null) {
            requestedTabState.value = tab
        }
        if (intent.getBooleanExtra(EXTRA_OPEN_DICTIONARY, false)) {
            requestedOpenDictionaryState.value = true
        }
        if (intent.getBooleanExtra(EXTRA_OPEN_BACKUP, false)) {
            requestedOpenBackupState.value = true
        }
        handleThemeShareIntent(intent)
    }


}

@Composable
fun LekhaniSettingsScreen(
    initialTab: Int = 0,
    initialOpenDictionary: Boolean = false,
    initialOpenBackup: Boolean = false,
    pendingThemeImportPayload: String? = null,
    onConsumePendingThemeImport: () -> Unit = {},
    onThemeChanged: (String) -> Unit = {},
    onAppThemeModeChanged: (KeyboardPreferences.AppThemeMode) -> Unit = {},
    onOpenImeSettings: () -> Unit = {},
    onOpenImePicker: () -> Unit = {}
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val isCompactHeight = configuration.screenHeightDp < 540
    val isCompactWidth = configuration.screenWidthDp <= 360
    var selectedTab by remember { mutableIntStateOf(initialTab) }

    LaunchedEffect(initialTab) {
        selectedTab = initialTab
    }

    val deviceContext = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            context.createDeviceProtectedStorageContext()
        } else {
            context
        }
    }
    val prefs = remember {
        com.lekhani.android.data.settings.LekhaniPrefsProvider.getDevicePrefs(context)
    }

    val keyboardPrefs = remember { KeyboardPreferences.get(context) }
    val dictManager = remember { LekhaniDictionaryManager() }
    LaunchedEffect(dictManager) {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            dictManager.sanitizeUserAutocorrect(context)
            val userAc = com.lekhani.android.data.dictionary.LekhaniDictionaryManager.getUserAutocorrectFile(context)
            if (userAc.exists()) {
                dictManager.loadAutocorrect(userAc.absolutePath)
            }
            val userLearned = com.lekhani.android.data.dictionary.LekhaniDictionaryManager.getUserLearnedFile(context)
            if (userLearned.exists()) {
                dictManager.loadLearned(userLearned.absolutePath)
            }
        }
    }
    val clipboardStore = remember { LekhaniClipboardStore.getInstance(context) }

    var uiLanguage by remember { mutableStateOf(keyboardPrefs.uiLanguage) }
    val isEnglish = uiLanguage == "en"

    var showDictionarySheet by remember { mutableStateOf(initialOpenDictionary) }
    LaunchedEffect(initialOpenDictionary) {
        if (initialOpenDictionary) showDictionarySheet = true
    }
    var showBackupRestoreSheet by remember { mutableStateOf(initialOpenBackup) }
    LaunchedEffect(initialOpenBackup) {
        if (initialOpenBackup) showBackupRestoreSheet = true
    }
    var showToolbarSheet by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showLayoutFlowScreen by remember { mutableStateOf(false) }
    var selectedLayoutConfig by remember { mutableStateOf<LekhaniLayoutType?>(null) }
    var showOnboardingWizard by remember { mutableStateOf(!keyboardPrefs.hasCompletedOnboarding) }
    var showClipboardScreen by remember { mutableStateOf(initialTab == 3) }
    var showTestTypingDialog by remember { mutableStateOf(false) }
    var prefsInitialSearch by remember { mutableStateOf("") }
    var prefsInitialCategory by remember { mutableIntStateOf(0) }

    val mappedInitialTab = when (initialTab) {
        1 -> 2
        2 -> 3
        else -> 0
    }
    LaunchedEffect(initialTab) {
        selectedTab = when (initialTab) {
            1 -> 2
            2 -> 3
            else -> 0
        }
        if (initialTab == 3) showClipboardScreen = true
    }

    val navItems = if (isEnglish) {
        listOf(
            Triple("Home", Icons.Filled.Home, "Home"),
            Triple("Layouts", Icons.Filled.Keyboard, "Layouts"),
            Triple("Themes", Icons.Filled.Palette, "Themes"),
            Triple("Preferences", Icons.Filled.Tune, "Preferences"),
        )
    } else {
        listOf(
            Triple("হোম", Icons.Filled.Home, "Home"),
            Triple("লেআউট", Icons.Filled.Keyboard, "Layouts"),
            Triple("থিম", Icons.Filled.Palette, "Themes"),
            Triple("পছন্দ", Icons.Filled.Tune, "Preferences"),
        )
    }

    if (showOnboardingWizard) {
        OnboardingWizard(
            keyboardPrefs = keyboardPrefs,
            onOpenImeSettings = onOpenImeSettings,
            onOpenImePicker = onOpenImePicker,
            onThemeChanged = onThemeChanged,
            onFinish = {
                uiLanguage = keyboardPrefs.uiLanguage
                showOnboardingWizard = false
            }
        )
        return
    }

    if (showClipboardScreen) {
        BackHandler { showClipboardScreen = false }
        ClipboardManagerSheet(
            clipboardStore = clipboardStore,
            prefs = keyboardPrefs,
            isEnglish = isEnglish,
            showBackButton = true,
            onClose = { showClipboardScreen = false }
        )
        return
    }

    if (showLayoutFlowScreen) {
        var flowEnabledLayouts by remember(showLayoutFlowScreen) {
            mutableStateOf(LayoutRegistry.parseEnabledLayouts(prefs.getString(LayoutRegistry.PREF_ENABLED_LAYOUTS, null)))
        }
        var flowActiveLayout by remember(showLayoutFlowScreen) {
            mutableStateOf(resolveSavedActiveLayout(prefs))
        }

        // Live synchronization: updates active layout when user swipes spacebar in IME
        DisposableEffect(showLayoutFlowScreen) {
            val listener = SharedPreferences.OnSharedPreferenceChangeListener { sp, key ->
                if (key == LayoutRegistry.PREF_ACTIVE_LAYOUT) {
                    val updated = resolveSavedActiveLayout(sp)
                    if (flowActiveLayout != updated) {
                        flowActiveLayout = updated
                    }
                }
            }
            prefs.registerOnSharedPreferenceChangeListener(listener)
            onDispose {
                prefs.unregisterOnSharedPreferenceChangeListener(listener)
            }
        }

        LayoutFlowScreen(
            enabledLayouts = flowEnabledLayouts,
            activeLayout = flowActiveLayout,
            isEnglish = isEnglish,
            onLayoutsReordered = { newOrder ->
                flowEnabledLayouts = newOrder
                prefs.edit().putString(
                    LayoutRegistry.PREF_ENABLED_LAYOUTS,
                    LayoutRegistry.serializeEnabledLayouts(newOrder)
                ).apply()
            },
            onActiveLayoutChanged = { newActive ->
                flowActiveLayout = newActive
                prefs.edit().putString(LayoutRegistry.PREF_ACTIVE_LAYOUT, newActive.name).apply()
            },
            onResetToDefault = {
                val defaultLayout = LayoutRegistry.defaultActiveLayoutForLocale()
                flowEnabledLayouts = LayoutRegistry.DEFAULT_ENABLED_LAYOUTS
                flowActiveLayout = defaultLayout
                prefs.edit().putString(
                    LayoutRegistry.PREF_ENABLED_LAYOUTS,
                    LayoutRegistry.serializeEnabledLayouts(LayoutRegistry.DEFAULT_ENABLED_LAYOUTS)
                ).putString(
                    LayoutRegistry.PREF_ACTIVE_LAYOUT,
                    defaultLayout.name
                ).apply()
            },
            onBack = { showLayoutFlowScreen = false }
        )
    } else {
    BackHandler(enabled = selectedTab != 0) {
        selectedTab = 0
    }
    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            if (selectedTab == 0) {
            Column {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(
                                WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                            )
                            .padding(
                                horizontal = if (isCompactWidth) 10.dp else 16.dp,
                                vertical = if (isCompactHeight) 4.dp else 10.dp
                            ),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f, fill = false),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LekhaniBrandLogo(
                                size = if (isCompactHeight || isCompactWidth) 26.dp else 32.dp,
                                shapeCornerPercent = 25
                            )
                            Spacer(modifier = Modifier.width(if (isCompactWidth) 6.dp else 10.dp))
                            Text(
                                text = if (isEnglish) "Lekhani Keyboard" else "লেখনী কীবোর্ড",
                                style = (if (isCompactHeight || isCompactWidth) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium)
                                    .copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            // Bilingual Language Switcher Segment
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(if (isCompactWidth) 2.dp else 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(if (!isEnglish) MaterialTheme.colorScheme.primary else Color.Transparent)
                                            .clickable {
                                                uiLanguage = "bn"
                                                keyboardPrefs.uiLanguage = "bn"
                                            }
                                            .padding(
                                                horizontal = if (isCompactWidth) 7.dp else 10.dp,
                                                vertical = if (isCompactHeight) 2.dp else 4.dp
                                            )
                                    ) {
                                        Text(
                                            text = "বাংলা",
                                            fontSize = if (isCompactWidth) 11.sp else 12.sp,
                                            fontWeight = if (!isEnglish) FontWeight.Bold else FontWeight.Normal,
                                            color = if (!isEnglish) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(if (isEnglish) MaterialTheme.colorScheme.primary else Color.Transparent)
                                            .clickable {
                                                uiLanguage = "en"
                                                keyboardPrefs.uiLanguage = "en"
                                            }
                                            .padding(
                                                horizontal = if (isCompactWidth) 7.dp else 10.dp,
                                                vertical = if (isCompactHeight) 2.dp else 4.dp
                                            )
                                    ) {
                                        Text(
                                            text = "EN",
                                            fontSize = if (isCompactWidth) 11.sp else 12.sp,
                                            fontWeight = if (isEnglish) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isEnglish) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(if (isCompactWidth) 4.dp else 6.dp))

                            // Quick About & Privacy Dialog Trigger
                            IconButton(
                                onClick = { showAboutDialog = true },
                                modifier = Modifier.size(if (isCompactHeight || isCompactWidth) 36.dp else 48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Info,
                                    contentDescription = if (isEnglish) "About & Privacy" else "অ্যাপ সম্পর্কিত তথ্য",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(if (isCompactHeight || isCompactWidth) 20.dp else 22.dp)
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f),
                    thickness = 0.5.dp
                )
            }
            }
        },
        bottomBar = {
            Column {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.22f),
                    thickness = 0.5.dp
                )
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp,
                    modifier = if (isCompactHeight) Modifier.height(54.dp) else Modifier
                ) {
                    navItems.forEachIndexed { index, (label, icon, _) ->
                        NavigationBarItem(
                            selected = (selectedTab == index),
                            onClick = { selectedTab = index },
                            icon = {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = label,
                                    modifier = Modifier.size(if (isCompactHeight) 18.dp else 22.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = if (isCompactHeight) 9.5.sp else 11.sp
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
        ) {
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    val forward = targetState > initialState
                    val slideIn = slideInHorizontally(animationSpec = tween(220)) { width ->
                        if (forward) width / 8 else -width / 8
                    } + fadeIn(animationSpec = tween(180))
                    val slideOut = slideOutHorizontally(animationSpec = tween(180)) { width ->
                        if (forward) -width / 10 else width / 10
                    } + fadeOut(animationSpec = tween(140))
                    slideIn togetherWith slideOut
                },
                label = "settings_tab_transition"
            ) { tab ->
            when (tab) {
                0 -> SettingsHomeHub(
                    context = context,
                    prefs = prefs,
                    keyboardPrefs = keyboardPrefs,
                    dictManager = dictManager,
                    isEnglish = isEnglish,
                    onOpenImeSettings = onOpenImeSettings,
                    onOpenImePicker = onOpenImePicker,
                    onNavigateTab = { nextTab ->
                        if (nextTab != 3) prefsInitialSearch = ""
                        if (nextTab == 3) prefsInitialCategory = 0
                        selectedTab = nextTab
                    },
                    onOpenPrefCategory = { categoryIdx ->
                        prefsInitialSearch = ""
                        prefsInitialCategory = categoryIdx
                        selectedTab = 3
                    },
                    onSearchInPreferences = { q ->
                        prefsInitialSearch = q
                        prefsInitialCategory = 0
                        selectedTab = 3
                    },
                    onOpenTestTyping = { showTestTypingDialog = true },
                    onOpenClipboard = { showClipboardScreen = true },
                    onOpenToolbarCustomizer = { showToolbarSheet = true },
                    onOpenDictionaryManager = { showDictionarySheet = true },
                    onOpenBackupRestore = { showBackupRestoreSheet = true },
                    onOpenAbout = { showAboutDialog = true },
                    onRunWizard = { showOnboardingWizard = true },
                )
                1 -> LayoutsTabContent(
                    context = context,
                    prefs = prefs,
                    isEnglish = isEnglish,
                    onOpenImeSettings = onOpenImeSettings,
                    onOpenImePicker = onOpenImePicker,
                    onOpenLayoutFlow = { showLayoutFlowScreen = true },
                    onOpenLayoutConfig = { layout -> selectedLayoutConfig = layout },
                    onOpenTestTyping = { showTestTypingDialog = true }
                )
                2 -> ThemeStudioSheet(
                    prefs = keyboardPrefs,
                    isEnglish = isEnglish,
                    onThemeChanged = onThemeChanged,
                    onAppThemeModeChanged = onAppThemeModeChanged,
                    onClose = { selectedTab = 0 },
                    pendingImportPayload = pendingThemeImportPayload,
                    onConsumePendingImport = onConsumePendingThemeImport,
                )
                3 -> PreferencesTabContent(
                    prefs = keyboardPrefs,
                    dictManager = dictManager,
                    isEnglish = isEnglish,
                    onOpenToolbarCustomizer = { showToolbarSheet = true },
                    onOpenDictionaryManager = { showDictionarySheet = true },
                    onOpenAbout = { showAboutDialog = true },
                    onOpenBackupRestore = { showBackupRestoreSheet = true },
                    onOpenClipboard = { showClipboardScreen = true },
                    onOpenLayoutsTab = { selectedTab = 1 },
                    onAppThemeModeChanged = onAppThemeModeChanged,
                    initialSearchQuery = prefsInitialSearch,
                    initialCategoryIndex = prefsInitialCategory
                )
            }
            }
        }
    }

    if (showTestTypingDialog) {
        var testText by remember { mutableStateOf("") }
        val focusRequester = remember { FocusRequester() }
        LaunchedEffect(Unit) {
            kotlinx.coroutines.delay(120)
            try { focusRequester.requestFocus() } catch (_: Exception) {}
        }
        Dialog(onDismissRequest = { showTestTypingDialog = false }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isEnglish) "Test Keyboard" else "কীবোর্ড পরীক্ষা",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        IconButton(
                            onClick = { showTestTypingDialog = false },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                Icons.Filled.Clear,
                                contentDescription = if (isEnglish) "Close" else "বন্ধ করুন",
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    OutlinedTextField(
                        value = testText,
                        onValueChange = { testText = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester),
                        placeholder = { Text(if (isEnglish) "Type here to test..." else "এখানে লিখে পরীক্ষা করুন...") },
                        shape = RoundedCornerShape(14.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        if (testText.isNotEmpty()) {
                            TextButton(onClick = { testText = "" }) {
                                Text(if (isEnglish) "Clear" else "মুছুন")
                            }
                        }
                        FilledTonalButton(onClick = { showTestTypingDialog = false }) {
                            Text(if (isEnglish) "Done" else "সম্পন্ন")
                        }
                    }
                }
            }
        }
    }

    if (showAboutDialog) {
        Dialog(
            onDismissRequest = { showAboutDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding(),
                color = MaterialTheme.colorScheme.background
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { showAboutDialog = false }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = if (isEnglish) "Back" else "ফিরে যান"
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isEnglish) "About Lekhani Keyboard" else "লেখনী কীবোর্ড সম্পর্কে",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                    AboutPrivacyTab(
                        isEnglish = isEnglish,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }

    if (showToolbarSheet) {
        Dialog(
            onDismissRequest = { showToolbarSheet = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding(),
                color = MaterialTheme.colorScheme.background
            ) {
                ToolbarCustomizationSheet(
                    prefs = keyboardPrefs,
                    isEnglish = isEnglish,
                    onClose = { showToolbarSheet = false }
                )
            }
        }
    }

    if (showDictionarySheet) {
        Dialog(
            onDismissRequest = { showDictionarySheet = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding(),
                color = MaterialTheme.colorScheme.background
            ) {
                DictionaryManagementSheet(
                    dictManager = dictManager,
                    isEnglish = isEnglish,
                    onClose = { showDictionarySheet = false }
                )
            }
        }
    }

    if (showBackupRestoreSheet) {
        Dialog(
            onDismissRequest = { showBackupRestoreSheet = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding(),
                color = MaterialTheme.colorScheme.background
            ) {
                BackupRestoreSheet(
                    dictManager = dictManager,
                    isEnglish = isEnglish,
                    onClose = { showBackupRestoreSheet = false }
                )
            }
        }
    }

    when (selectedLayoutConfig) {
        LekhaniLayoutType.PROBAHO -> ProbahoSettingsDialog(
            prefs = keyboardPrefs,
            isEnglish = isEnglish,
            onDismiss = { selectedLayoutConfig = null }
        )
        LekhaniLayoutType.AVRO -> AvroSettingsDialog(
            prefs = keyboardPrefs,
            isEnglish = isEnglish,
            onDismiss = { selectedLayoutConfig = null }
        )
        LekhaniLayoutType.LPS_PHONETIC -> LpsPhoneticSettingsDialog(
            prefs = keyboardPrefs,
            isEnglish = isEnglish,
            onDismiss = { selectedLayoutConfig = null }
        )
        LekhaniLayoutType.PROBHAT -> ProbhatSettingsDialog(
            prefs = keyboardPrefs,
            isEnglish = isEnglish,
            onDismiss = { selectedLayoutConfig = null }
        )
        LekhaniLayoutType.NATIONAL -> NationalSettingsDialog(
            prefs = keyboardPrefs,
            isEnglish = isEnglish,
            onDismiss = { selectedLayoutConfig = null }
        )
        LekhaniLayoutType.GBOARD -> GboardSettingsDialog(
            prefs = keyboardPrefs,
            isEnglish = isEnglish,
            onDismiss = { selectedLayoutConfig = null }
        )
        LekhaniLayoutType.ENGLISH -> EnglishSettingsDialog(
            prefs = keyboardPrefs,
            isEnglish = isEnglish,
            onDismiss = { selectedLayoutConfig = null }
        )
        null -> Unit
    }
    }
}

private fun resolveSavedActiveLayout(prefs: SharedPreferences): LekhaniLayoutType {
    val fallback = LayoutRegistry.defaultActiveLayoutForLocale()
    val name = prefs.getString(LayoutRegistry.PREF_ACTIVE_LAYOUT, null) ?: return fallback
    return runCatching { LekhaniLayoutType.valueOf(name) }.getOrDefault(fallback)
}

private fun queryImeEnabledAndDefault(context: Context): Pair<Boolean, Boolean> {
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
private fun rememberImeStatus(context: Context): Pair<Boolean, Boolean> {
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
private fun SettingsHomeHub(
    context: Context,
    prefs: SharedPreferences,
    keyboardPrefs: KeyboardPreferences,
    dictManager: com.lekhani.android.data.dictionary.LekhaniDictionaryManager,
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
        com.lekhani.android.ime.ThemeSyncController.resolveActiveTheme(context, keyboardPrefs)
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
    val dictWordCount by androidx.compose.runtime.produceState(initialValue = -1, dictManager) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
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

        // Search pill (sits cleanly right beneath activation banner, or at top once active)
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
                    androidx.compose.foundation.text.BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.primary),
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

        // Grouped M3 Expressive surfaceContainerLow items (24dp outer, 4dp inner gaps)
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

@Composable
private fun LayoutsTabContent(
    context: Context,
    prefs: android.content.SharedPreferences,
    isEnglish: Boolean = false,
    onOpenImeSettings: () -> Unit,
    onOpenImePicker: () -> Unit,
    onOpenLayoutFlow: () -> Unit,
    onOpenLayoutConfig: (LekhaniLayoutType) -> Unit,
    onOpenTestTyping: () -> Unit,
) {
    val scrollState = rememberScrollState()

    var layoutPrefVersion by remember { mutableIntStateOf(0) }
    DisposableEffect(prefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == LayoutRegistry.PREF_ENABLED_LAYOUTS || key == LayoutRegistry.PREF_ACTIVE_LAYOUT) {
                layoutPrefVersion++
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose {
            prefs.unregisterOnSharedPreferenceChangeListener(listener)
        }
    }

    var orderedLayouts by remember(layoutPrefVersion) {
        val saved = LayoutRegistry.parseEnabledLayouts(prefs.getString(LayoutRegistry.PREF_ENABLED_LAYOUTS, null))
        val missing = LayoutRegistry.all.filter { !saved.contains(it) }
        mutableStateOf(saved + missing)
    }

    var enabledLayouts by remember(layoutPrefVersion) {
        mutableStateOf(
            LayoutRegistry.parseEnabledLayouts(prefs.getString(LayoutRegistry.PREF_ENABLED_LAYOUTS, null)).toSet()
        )
    }

    val activeLayout = remember(layoutPrefVersion) {
        resolveSavedActiveLayout(prefs)
    }

    fun persistLayouts(newOrder: List<LekhaniLayoutType>, newEnabled: Set<LekhaniLayoutType>) {
        orderedLayouts = newOrder
        enabledLayouts = newEnabled
        val enabledOrdered = newOrder.filter { newEnabled.contains(it) }
        prefs.edit().putString(
            LayoutRegistry.PREF_ENABLED_LAYOUTS,
            LayoutRegistry.serializeEnabledLayouts(enabledOrdered)
        ).apply()
        if (!newEnabled.contains(activeLayout)) {
            enabledOrdered.firstOrNull()?.let { primary ->
                prefs.edit().putString(LayoutRegistry.PREF_ACTIVE_LAYOUT, primary.name).apply()
            }
        }
    }

    fun toggleLayout(type: LekhaniLayoutType, isChecked: Boolean) {
        val updated = if (isChecked) {
            enabledLayouts + type
        } else {
            if (enabledLayouts.size > 1) enabledLayouts - type else enabledLayouts
        }
        persistLayouts(orderedLayouts, updated)
    }

    fun resetToDefaultLayoutOrder() {
        persistLayouts(LayoutRegistry.DEFAULT_ENABLED_LAYOUTS, LayoutRegistry.DEFAULT_ENABLED_LAYOUTS.toSet())
        prefs.edit().putString(LayoutRegistry.PREF_ACTIVE_LAYOUT, LayoutRegistry.defaultActiveLayoutForLocale().name).apply()
    }

    val (isEnabled, isDefault) = rememberImeStatus(context)
    var testText by remember { mutableStateOf("") }
    var showResetLayoutsDialog by remember { mutableStateOf(false) }

    if (showResetLayoutsDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showResetLayoutsDialog = false },
            title = {
                Text(if (isEnglish) "Reset Layout Order?" else "লেআউট ক্রম রিসেট করবেন?")
            },
            text = {
                Text(
                    if (isEnglish) {
                        "Restore the default enabled layouts and switch back to the default active layout."
                    } else {
                        "ডিফল্ট সক্রিয় লেআউট এবং ক্রম পুনরুদ্ধার করা হবে।"
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetLayoutsDialog = false
                        resetToDefaultLayoutOrder()
                    }
                ) {
                    Text(if (isEnglish) "Reset" else "রিসেট করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetLayoutsDialog = false }) {
                    Text(if (isEnglish) "Cancel" else "বাতিল")
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // ── Status & Activation ─────────────────────────────────────────────────
        if (isEnabled && isDefault) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isEnglish) "Active as default keyboard"
                                   else "ডিফল্ট কীবোর্ড চালু আছে",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                    }
                    FilledTonalButton(
                        onClick = onOpenImePicker,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        modifier = Modifier.height(30.dp)
                    ) {
                        Text(
                            text = if (isEnglish) "Switch" else "বদলান",
                            fontSize = 11.5.sp
                        )
                    }
                }
            }
        } else if (isEnabled && !isDefault) {
            // Step 1 already complete — keep it to one slim row
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text(
                            text = if (isEnglish) "Set as default keyboard" else "ডিফল্ট কীবোর্ড নির্বাচন করুন",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                        )
                    }
                    Button(
                        onClick = onOpenImePicker,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text(if (isEnglish) "Select" else "নির্বাচন", fontSize = 12.5.sp)
                    }
                }
            }
        } else {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = if (isEnglish) "Keyboard Setup" else "কীবোর্ড সেটআপ",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Step 1: Enable
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = if (isEnglish) "1. Enable Lekhani" else "১. লেখনী কীবোর্ড চালু করুন",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                            )
                            if (isEnabled) {
                                Text(
                                    text = if (isEnglish) "Enabled" else "চালু আছে",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }
                        }
                        if (!isEnabled) {
                            Button(
                                onClick = onOpenImeSettings,
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Text(if (isEnglish) "Enable" else "চালু করুন")
                            }
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

                    // Step 2: Set as Default
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = if (isEnglish) "2. Select as Default" else "২. ডিফল্ট কীবোর্ড নির্বাচন করুন",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                            )
                            if (isDefault) {
                                Text(
                                    text = if (isEnglish) "Active" else "সক্রিয় আছে",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }
                        }
                        if (!isDefault) {
                            FilledTonalButton(
                                onClick = {
                                    if (isEnabled) {
                                        onOpenImePicker()
                                    } else {
                                        onOpenImeSettings()
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Text(if (isEnglish) "Select" else "নির্বাচন")
                            }
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    if (!isEnabled) {
                        Spacer(modifier = Modifier.height(10.dp))
                        val restrictedTip = if (Build.VERSION.SDK_INT >= 33) {
                            if (isEnglish) " Grayed out? App Info → ⋮ → Allow restricted settings."
                            else " ধূসর থাকলে: অ্যাপ ইনফো → ⋮ → Allow restricted settings।"
                        } else ""
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = (if (isEnglish)
                                        "Android shows a standard warning for all keyboards. Typing stays on-device."
                                    else
                                        "সব কীবোর্ডেই অ্যান্ড্রয়েড সাধারণ সতর্কবার্তা দেখায়। আপনার টাইপিং ডিভাইসেই থাকে।") + restrictedTip,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // ── 3. Keyboard Layout Selection & Ordering (Flat M3 Expressive Cards) ──
        val haptic = LocalHapticFeedback.current
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isEnglish) "Layouts" else "লেআউট",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilledTonalButton(
                    onClick = onOpenTestTyping,
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                    modifier = Modifier.height(34.dp),
                ) {
                    Text(
                        text = if (isEnglish) "Test" else "পরীক্ষা",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
                FilledTonalButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onOpenLayoutFlow()
                    },
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                    modifier = Modifier.height(34.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (isEnglish) "Order" else "ক্রম",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            }
        }

        val enabledSorted = orderedLayouts.filter { enabledLayouts.contains(it) }
        val disabledSorted = LayoutRegistry.all.filter { !enabledLayouts.contains(it) }

        @Composable
        fun LayoutCardGroup(groupTitle: String, titleColor: Color, list: List<LekhaniLayoutType>) {
            if (list.isEmpty()) return
            Text(
                text = groupTitle,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = titleColor,
                    fontWeight = FontWeight.Bold
                ),
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                list.forEachIndexed { idx, type ->
                    key(type) {
                        val isChecked = enabledLayouts.contains(type)
                        val isHome = isChecked && (type == activeLayout)
                        val title = if (isEnglish) LayoutRegistry.getEnglishName(type) else LayoutRegistry.getBengaliName(type)
                        val desc = LayoutRegistry.getDescription(type, isEnglish)
                        val topR = if (idx == 0) 20.dp else 8.dp
                        val botR = if (idx == list.lastIndex) 20.dp else 8.dp

                        Surface(
                            shape = RoundedCornerShape(topStart = topR, topEnd = topR, bottomStart = botR, bottomEnd = botR),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(topStart = topR, topEnd = topR, bottomStart = botR, bottomEnd = botR))
                                .clickable { onOpenLayoutConfig(type) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = title,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isChecked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        )
                                        if (isHome) {
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                            ) {
                                                Text(
                                                    text = if (isEnglish) "Active" else "সক্রিয়",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        fontWeight = FontWeight.SemiBold,
                                                        fontSize = 10.sp,
                                                    ),
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = desc,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    )
                                    if (isChecked && (type == LekhaniLayoutType.LPS_PHONETIC || type == LekhaniLayoutType.AVRO)) {
                                        val kbP = remember { KeyboardPreferences.get(context) }
                                        var isClassic by remember {
                                            mutableStateOf(
                                                if (type == LekhaniLayoutType.AVRO) kbP.pureAvroMode else kbP.lpsClassicMode
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(3.dp),
                                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                listOf(
                                                    false to (if (isEnglish) "Smart" else "স্মার্ট"),
                                                    true to (if (isEnglish) "Classic" else "ক্লাসিক")
                                                ).forEach { (classicFlag, label) ->
                                                    val active = isClassic == classicFlag
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                                        modifier = Modifier
                                                            .clip(CircleShape)
                                                            .clickable {
                                                                isClassic = classicFlag
                                                                if (type == LekhaniLayoutType.AVRO) {
                                                                    kbP.pureAvroMode = classicFlag
                                                                } else {
                                                                    kbP.lpsClassicMode = classicFlag
                                                                }
                                                            }
                                                    ) {
                                                        Text(
                                                            text = label,
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                                                color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                                            ),
                                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = if (isEnglish) "Settings for $title" else "$title সেটিংস",
                                        tint = if (isChecked) {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                        },
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Box(
                                        modifier = Modifier
                                            .width(1.dp)
                                            .height(22.dp)
                                            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    LekhaniSwitch(
                                        checked = isChecked,
                                        enabled = !isChecked || enabledLayouts.size > 1,
                                        onCheckedChange = { toggleLayout(type, it) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        LayoutCardGroup(
            groupTitle = if (isEnglish) "Active Layouts" else "সক্রিয় লেআউট",
            titleColor = MaterialTheme.colorScheme.primary,
            list = enabledSorted
        )

        LayoutCardGroup(
            groupTitle = if (isEnglish) "More Layouts" else "অন্যান্য লেআউট",
            titleColor = MaterialTheme.colorScheme.onSurfaceVariant,
            list = disabledSorted
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
        ) {
            TextButton(onClick = { showResetLayoutsDialog = true }) {
                Icon(
                    imageVector = Icons.Filled.RestartAlt,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isEnglish) "Reset layout order" else "লেআউট ক্রম রিসেট করুন",
                    fontSize = 12.sp,
                )
            }
        }

        // Collapsible Optional Classic Slots
        val kbPrefs = remember { KeyboardPreferences.get(context) }
        var showClassicSlots by remember { mutableStateOf(kbPrefs.avroClassicLayoutEnabled || kbPrefs.lpsClassicLayoutEnabled) }
        var avroClassicEnabled by remember { mutableStateOf(kbPrefs.avroClassicLayoutEnabled) }
        var lpsClassicEnabled by remember { mutableStateOf(kbPrefs.lpsClassicLayoutEnabled) }

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .clickable { showClassicSlots = !showClassicSlots }
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isEnglish) "Optional Classic Slots" else "ঐচ্ছিক ক্লাসিক স্লট",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                        )
                        Text(
                            text = if (isEnglish) "Add separate Avro Classic / Lekhani Classic to spacebar switcher" else "স্পেসবার সুইচারে আলাদা অভ্র/লেখনী ক্লাসিক যোগ করুন",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = if (showClassicSlots) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (showClassicSlots) {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 10.dp),
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.22f)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf(
                            Triple(
                                if (isEnglish) "Avro Classic" else "অভ্র ক্লাসিক",
                                if (isEnglish) "Separate classic Avro slot in switcher" else "সুইচারে আলাদা ক্লাসিক অভ্র",
                                avroClassicEnabled to { v: Boolean ->
                                    avroClassicEnabled = v
                                    kbPrefs.avroClassicLayoutEnabled = v
                                }
                            ),
                            Triple(
                                if (isEnglish) "Lekhani Classic" else "লেখনী ক্লাসিক",
                                if (isEnglish) "Separate classic LPS slot in switcher" else "সুইচারে আলাদা ক্লাসিক লেখনী",
                                lpsClassicEnabled to { v: Boolean ->
                                    lpsClassicEnabled = v
                                    kbPrefs.lpsClassicLayoutEnabled = v
                                }
                            )
                        ).forEach { (cTitle, cDesc, statePair) ->
                            val (checked, onToggle) = statePair
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = cTitle,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                    Text(
                                        text = cDesc,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                LekhaniSwitch(checked = checked, onCheckedChange = onToggle)
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}


/**
 * LekhaniAppTheme
 * Independent Material 3 Expressive theme engine for Lekhani Settings & Studio.
 * Completely decoupled from keyboard canvas colors to guarantee WCAG AAA contrast,
 * clean typography, and zero layout visual breakage across all custom & extreme themes.
 */
@Composable
private fun DropPlacementIndicator(
    targetSlotNumber: Int,
    isDefaultSlot: Boolean,
    isEnglish: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp, horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(2.dp)
                .clip(CircleShape)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                        )
                    )
                )
        )
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shadowElevation = 4.dp
        ) {
            Text(
                text = if (isDefaultSlot) (if (isEnglish) "Slot 1 • Default" else "১ম স্থান • ডিফল্ট")
                       else (if (isEnglish) "Slot $targetSlotNumber" else "$targetSlotNumber নং স্থান"),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                ),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.5.dp)
            )
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .height(2.dp)
                .clip(CircleShape)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                            Color.Transparent
                        )
                    )
                )
        )
    }
}
