package com.lekhani.android.ui.theme

import android.graphics.BitmapFactory
import android.net.Uri
import android.view.HapticFeedbackConstants
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.filled.Gradient
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Forest
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lekhani.android.data.settings.KeyboardPreferences
import com.lekhani.android.data.settings.WallpaperImageHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.lekhani.android.theme.ChromaMode
import com.lekhani.android.theme.ChromaStyle
import com.lekhani.android.theme.CustomThemeManager
import com.lekhani.android.theme.KeyboardTheme
import com.lekhani.android.theme.ThemeCategory
import com.lekhani.android.theme.ThemeChromaUtils
import com.lekhani.android.theme.ThemeRegistry

/**
 * Maps each [ThemeCategory] to a Material 3 vector icon.
 */
fun ThemeCategory.getIcon(): ImageVector = when (this) {
    ThemeCategory.ALL -> Icons.Filled.Apps
    ThemeCategory.GLASS_GRADIENT -> Icons.Filled.Gradient
    ThemeCategory.RGB_CHROMA -> Icons.Filled.Bolt
    ThemeCategory.MATERIALS -> Icons.Filled.Layers
    ThemeCategory.NEON -> Icons.Filled.Animation
    ThemeCategory.AESTHETIC -> Icons.Filled.Palette
    ThemeCategory.CLASSIC -> Icons.Filled.Star
    ThemeCategory.CONTRAST_NATURE -> Icons.Filled.Forest
    ThemeCategory.CUSTOM -> Icons.Filled.Tune
}

/**
 * Computes dynamic color transitions for Chroma preview elements in Compose.
 */
fun computeChromaComposeColor(mode: ChromaMode, phase: Float, xRatio: Float = 0.5f): Color {
    return Color(ThemeChromaUtils.getColorAtPhase(mode, phase, xRatio))
}

/**
 * ThemeStudioSheet
 * Redesigned, clean Material 3 Theme Studio.
 * - 2-Column visual keyboard thumbnail grid (instant visual identification, fills full height)
 * - On-demand bottom-anchored live preview bar (slides up when a theme card is tapped)
 * - Clean collapsible custom wallpaper controls
 * - Zero wasted vertical space: grid is always the primary focus
 */
@Composable
fun ThemeStudioSheet(
    prefs: KeyboardPreferences,
    isEnglish: Boolean = false,
    onThemeChanged: ((String) -> Unit)? = null,
    onAppThemeModeChanged: ((KeyboardPreferences.AppThemeMode) -> Unit)? = null,
    onClose: () -> Unit,
    showBackButton: Boolean = false,
    pendingImportPayload: String? = null,
    onConsumePendingImport: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val customThemeManager = remember { CustomThemeManager.get(context) }
    var customThemes by remember { mutableStateOf(customThemeManager.getAllCustomThemes()) }
    var themeToEdit by remember { mutableStateOf<KeyboardTheme?>(null) }
    var showEditorDialog by remember { mutableStateOf(false) }
    var themeToShare by remember { mutableStateOf<KeyboardTheme?>(null) }
    var showPackExportDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var importPayloadDraft by remember { mutableStateOf("") }

    androidx.compose.runtime.LaunchedEffect(pendingImportPayload) {
        if (!pendingImportPayload.isNullOrBlank()) {
            importPayloadDraft = pendingImportPayload
            showImportDialog = true
            onConsumePendingImport?.invoke()
        }
    }

    val themeFilePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val payload = customThemeManager.readThemePayloadFromUri(uri)
            if (payload != null) {
                importPayloadDraft = payload
                showImportDialog = true
            } else {
                android.widget.Toast.makeText(
                    context,
                    if (isEnglish) "Could not read theme file" else "থিম ফাইলটি পড়া যায়নি",
                    android.widget.Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }

    var selectedThemeId by remember { mutableStateOf(prefs.themeId) }
    var rippleOverrideVersion by remember { mutableIntStateOf(0) }
    val gridState = androidx.compose.foundation.lazy.rememberLazyListState()
    var savedRippleOverride by remember { mutableStateOf(prefs.rippleStyleOverride) }
    var selectedCategory by remember { mutableStateOf(ThemeCategory.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var toneFilter by remember { mutableIntStateOf(0) } // 0 = All, 1 = Dark, 2 = Light
    var wallpaperUri by remember { mutableStateOf(prefs.customWallpaperUri) }
    var wallpaperOpacity by remember { mutableFloatStateOf(prefs.wallpaperOpacity) }
    var wallpaperDim by remember { mutableFloatStateOf(prefs.wallpaperDim) }
    var wallpaperBlur by remember { mutableFloatStateOf(prefs.wallpaperBlur) }
    var wallpaperMatchColors by remember { mutableStateOf(prefs.wallpaperMatchColors) }
    var showWallpaperPanel by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showSearchBar by remember { mutableStateOf(false) }
    val searchFocusRequester = remember { FocusRequester() }
    val coroutineScope = rememberCoroutineScope()

    val wallpaperThumb = remember(wallpaperUri, wallpaperBlur) {
        if (wallpaperUri.isNotBlank()) {
            WallpaperImageHelper.loadWallpaperBitmap(context, wallpaperUri, maxDim = 256, blurAmount = wallpaperBlur)?.asImageBitmap()
        } else null
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            coroutineScope.launch {
                val savedUri = withContext(Dispatchers.IO) {
                    WallpaperImageHelper.savePickedWallpaper(context, uri)
                }
                if (savedUri != null) {
                    wallpaperUri = savedUri
                    prefs.customWallpaperUri = savedUri
                    showWallpaperPanel = true
                } else {
                    android.widget.Toast.makeText(
                        context,
                        if (isEnglish) "Could not load selected image" else "ছবিটি লোড করা যায়নি",
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    val allPresetThemes = remember(context) {
        val matYou = ThemeRegistry.createMaterialYouTheme(context)
        listOf(matYou) + ThemeRegistry.PRESET_THEMES.filter { it.id != matYou.id }
    }

    // Single shared animation clock for all visible Chroma cards (avoids per-card infinite transitions)
    val sharedChromaTransition = rememberInfiniteTransition(label = "SharedGridChroma")
    val sharedChromaPhase by sharedChromaTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "SharedGridChromaPhase"
    )

    val filteredThemes = remember(selectedCategory, customThemes, allPresetThemes, searchQuery, toneFilter) {
        val tokens = searchQuery.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
        val base = when {
            tokens.isNotEmpty() -> customThemes + allPresetThemes
            selectedCategory == ThemeCategory.ALL -> customThemes + allPresetThemes
            selectedCategory == ThemeCategory.CUSTOM -> customThemes
            else -> {
                val presetsInCat = allPresetThemes.filter { it.category == selectedCategory }
                val customsInCat = customThemes.filter { it.category == selectedCategory }
                customsInCat + presetsInCat
            }
        }
        val filtered = base.filter { t ->
            val toneOk = when (toneFilter) {
                1 -> t.isDark
                2 -> !t.isDark
                else -> true
            }
            if (!toneOk) return@filter false
            if (tokens.isEmpty()) return@filter true
            val effectsText = buildString {
                if (t.hasPressEffect(com.lekhani.android.theme.PressEffect.JELLY_SQUASH)) append(" jelly জেলি")
                if (t.hasPressEffect(com.lekhani.android.theme.PressEffect.KEY_TILT)) append(" tilt টিল্ট origami")
                if (t.hasPressEffect(com.lekhani.android.theme.PressEffect.LENGTH_METER)) append(" meter মিটার")
                if (t.hasPressEffect(com.lekhani.android.theme.PressEffect.KEY_TRAIL)) append(" trail chalk ট্রেইল")
                if (t.hasPressEffect(com.lekhani.android.theme.PressEffect.HEATMAP)) append(" heat heatmap হিট")
                if (t.hasPressEffect(com.lekhani.android.theme.PressEffect.GOLD_SEAM_FLASH)) append(" gold kintsugi গোল্ড")
            }
            val haystack = buildString {
                append(t.nameEnglish.lowercase())
                append(' ')
                append(t.nameBengali.lowercase())
                append(' ')
                append(t.surfaceStyle.titleEnglish.lowercase())
                append(' ')
                append(t.category.name.lowercase())
                append(' ')
                append(if (t.isDark) "dark night ডার্ক" else "light day লাইট")
                if (t.isRgbChroma) append(" rgb chroma glow neon")
                if (t.isCustom) append(" custom কাস্টম")
                if (t.description.isNotBlank()) append(' ').append(t.description.lowercase())
                if (t.author.isNotBlank()) append(' ').append(t.author.lowercase())
                append(effectsText)
            }
            tokens.all { tok -> haystack.contains(tok) }
        }
        if (tokens.isEmpty()) {
            filtered
        } else {
            val fullQuery = tokens.joinToString(" ")
            filtered.sortedByDescending { t ->
                val en = t.nameEnglish.lowercase()
                val bn = t.nameBengali.lowercase()
                when {
                    en == fullQuery || bn == fullQuery -> 4
                    en.startsWith(fullQuery) || bn.startsWith(fullQuery) -> 3
                    en.contains(fullQuery) || bn.contains(fullQuery) -> 2
                    else -> 1
                }
            }
        }
    }

    // ── Preview bar state ─────────────────────────────────────────────────────
    // previewThemeId: the theme currently showing in the bottom bar (null = bar hidden)
    // isTestingLive / testInput live here so theme switches and Apply never tear down keyboard focus.
    var previewThemeId by remember { mutableStateOf<String?>(null) }
    var previewRippleStyle by remember { mutableStateOf<String?>(null) }
    var previewEffectsMask by remember { mutableStateOf<Int?>(null) }
    var effectsOverrideVersion by remember { mutableIntStateOf(0) }
    var isTestingLive by remember { mutableStateOf(false) }
    var testInput by remember { mutableStateOf("") }
    val previewTheme = remember(previewThemeId, customThemes, allPresetThemes) {
        previewThemeId?.let { pid ->
            customThemes.firstOrNull { it.id == pid }
                ?: allPresetThemes.firstOrNull { it.id == pid }
                ?: ThemeRegistry.resolveTheme(context, pid)
        }
    }

    // Sync temporary preview directly to the real IME without overwriting saved prefs.
    androidx.compose.runtime.LaunchedEffect(previewThemeId, previewRippleStyle, previewEffectsMask) {
        val pid = previewThemeId
        if (pid != null) {
            prefs.previewEffectsMask = previewEffectsMask ?: -1
            prefs.setThemePreview(pid, previewRippleStyle.orEmpty())
        } else {
            prefs.clearThemePreview()
        }
    }

    // Guarantee any unapplied preview reverts when leaving Theme Studio OR switching away (ON_STOP).
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_STOP) {
                prefs.clearThemePreview()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            prefs.clearThemePreview()
        }
    }

    val groupedSections = remember(selectedCategory, filteredThemes, searchQuery) {
        if (selectedCategory != ThemeCategory.ALL && searchQuery.isBlank()) {
            listOf(null to filteredThemes.chunked(2))
        } else {
            val sectionOrder = listOf(
                ThemeCategory.CUSTOM,
                ThemeCategory.GLASS_GRADIENT,
                ThemeCategory.CLASSIC,
                ThemeCategory.MATERIALS,
                ThemeCategory.RGB_CHROMA,
                ThemeCategory.NEON,
                ThemeCategory.AESTHETIC,
                ThemeCategory.CONTRAST_NATURE,
            )
            sectionOrder.mapNotNull { cat ->
                val list = filteredThemes.filter { it.category == cat }
                if (list.isEmpty()) null else cat to list.chunked(2)
            }
        }
    }

    // Auto-scroll to the previewed row when opening the real keyboard so it stays visible.
    androidx.compose.runtime.LaunchedEffect(isTestingLive, previewThemeId) {
        if (isTestingLive && previewThemeId != null) {
            val pid = previewThemeId
            var flatIdx = 0
            for ((sectionCat, rows) in groupedSections) {
                if (sectionCat != null) flatIdx++
                val matchOffset = rows.indexOfFirst { pair -> pair.any { it.id == pid } }
                if (matchOffset >= 0) {
                    gridState.animateScrollToItem((flatIdx + matchOffset).coerceAtLeast(0))
                    break
                }
                flatIdx += rows.size
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(modifier = Modifier.fillMaxSize().imePadding()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
            // ── Clean Header (hidden during live keyboard test to maximize card space) ──
            if (!isTestingLive) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (showBackButton) {
                        IconButton(onClick = onClose, modifier = Modifier.size(34.dp)) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = if (isEnglish) "Back" else "ফিরে যান",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        text = if (isEnglish) "Themes" else "থিম",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = {
                            if (showSearchBar && searchQuery.isNotEmpty()) {
                                searchQuery = ""
                            }
                            showSearchBar = !showSearchBar
                        },
                        modifier = Modifier.size(38.dp),
                    ) {
                        Icon(
                            imageVector = if (showSearchBar) Icons.Filled.Close else Icons.Filled.Search,
                            contentDescription = if (isEnglish) "Search" else "খুঁজুন",
                            modifier = Modifier.size(20.dp),
                            tint = if (showSearchBar || searchQuery.isNotEmpty())
                                MaterialTheme.colorScheme.primary
                            else
                                MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Box {
                        IconButton(
                            onClick = { showMoreMenu = true },
                            modifier = Modifier.size(38.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = if (isEnglish) "More options" else "আরও অপশন",
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        DropdownMenu(
                            expanded = showMoreMenu,
                            onDismissRequest = { showMoreMenu = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text(if (isEnglish) "Wallpaper" else "ওয়ালপেপার") },
                                leadingIcon = { Icon(Icons.Filled.Wallpaper, contentDescription = null) },
                                onClick = {
                                    showMoreMenu = false
                                    showWallpaperPanel = !showWallpaperPanel
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(if (isEnglish) "Import theme or pack" else "থিম বা প্যাক ইমপোর্ট") },
                                leadingIcon = { Icon(Icons.Filled.FileDownload, contentDescription = null) },
                                onClick = {
                                    showMoreMenu = false
                                    showImportDialog = true
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(if (isEnglish) "Share theme pack" else "থিম প্যাক শেয়ার") },
                                leadingIcon = { Icon(Icons.Filled.CollectionsBookmark, contentDescription = null) },
                                onClick = {
                                    showMoreMenu = false
                                    showPackExportDialog = true
                                },
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(2.dp))

                    Button(
                        onClick = {
                            val baseline = customThemes.firstOrNull { it.id == selectedThemeId }
                                ?: allPresetThemes.firstOrNull { it.id == selectedThemeId }
                                ?: ThemeRegistry.THEME_FLOW_TEAL
                            themeToEdit = baseline.copy(
                                id = "custom_${System.currentTimeMillis()}",
                                nameBengali = "${baseline.nameBengali} কপি",
                                nameEnglish = "${baseline.nameEnglish} Copy",
                                isCustom = true,
                                category = ThemeCategory.CUSTOM
                            )
                            showEditorDialog = true
                        },
                        modifier = Modifier.height(34.dp),
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isEnglish) "New" else "নতুন",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            }

            // ── Collapsible Wallpaper Panel ───────────────────────────────
            AnimatedVisibility(
                visible = showWallpaperPanel,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                if (wallpaperThumb != null) {
                                    Image(
                                        bitmap = wallpaperThumb,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                }
                                Text(
                                    text = if (wallpaperUri.isNotBlank())
                                        (if (isEnglish) "Custom Wallpaper" else "কাস্টম ওয়ালপেপার")
                                    else
                                        (if (isEnglish) "No Wallpaper Set" else "কোনো ওয়ালপেপার নেই"),
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                OutlinedButton(
                                    onClick = { photoPickerLauncher.launch("image/*") },
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                ) {
                                    Text(if (isEnglish) "Choose Image" else "ছবি নির্বাচন", fontSize = 11.sp)
                                }
                                if (wallpaperUri.isNotBlank()) {
                                    IconButton(
                                        onClick = {
                                            wallpaperUri = ""
                                            prefs.customWallpaperUri = ""
                                            WallpaperImageHelper.deleteStoredWallpaper(context)
                                        },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                        if (wallpaperUri.isNotBlank()) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isEnglish) "Opacity" else "স্বচ্ছতা",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.width(52.dp)
                                    )
                                    Slider(
                                        value = wallpaperOpacity,
                                        onValueChange = {
                                            wallpaperOpacity = it
                                            prefs.wallpaperOpacity = it
                                        },
                                        valueRange = 0.1f..0.95f,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${(wallpaperOpacity * 100).toInt()}%",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.width(34.dp)
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isEnglish) "Dim" else "অন্ধকার",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.width(52.dp)
                                    )
                                    Slider(
                                        value = wallpaperDim,
                                        onValueChange = {
                                            wallpaperDim = it
                                            prefs.wallpaperDim = it
                                        },
                                        valueRange = 0f..0.75f,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${(wallpaperDim * 100).toInt()}%",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.width(34.dp)
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isEnglish) "Blur" else "ব্লার",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.width(52.dp)
                                    )
                                    Slider(
                                        value = wallpaperBlur,
                                        onValueChange = {
                                            wallpaperBlur = it
                                            prefs.wallpaperBlur = it
                                        },
                                        valueRange = 0f..1f,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${(wallpaperBlur * 100).toInt()}%",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.width(34.dp)
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = if (isEnglish) "Match wallpaper colors" else "ওয়ালপেপারের রঙ মেলান",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    androidx.compose.material3.Switch(
                                        checked = wallpaperMatchColors,
                                        onCheckedChange = {
                                            wallpaperMatchColors = it
                                            prefs.wallpaperMatchColors = it
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // (Preview bar is now anchored at the bottom — see Box overlay below)

            // ── Collapsible Search & Dark/Light Quick Filter ──────────────
            AnimatedVisibility(
                visible = showSearchBar || searchQuery.isNotEmpty(),
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                androidx.compose.runtime.LaunchedEffect(showSearchBar) {
                    if (showSearchBar) {
                        searchFocusRequester.requestFocus()
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = if (isEnglish) "Search themes..." else "থিম খুঁজুন...",
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                    )
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    textStyle = TextStyle(
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(searchFocusRequester)
                                )
                            }
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { searchQuery = "" },
                            modifier = Modifier.size(22.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = if (isEnglish) "Clear search" else "মুছুন",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                        }
                    }
                }
            }

            // ── Single Sleek Filter Strip (Tone + Categories) ─────────────
            Box(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                listOf(
                    1 to (if (isEnglish) "Dark" else "ডার্ক"),
                    2 to (if (isEnglish) "Light" else "লাইট"),
                ).forEach { (toneId, label) ->
                    val isToneSel = toneFilter == toneId
                    Surface(
                        shape = CircleShape,
                        color = if (isToneSel) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                toneFilter = if (isToneSel) 0 else toneId
                            }
                    ) {
                        Text(
                            text = label,
                            fontSize = 11.5.sp,
                            fontWeight = if (isToneSel) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (isToneSel) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(18.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                )

                val categories = listOf(
                    ThemeCategory.ALL,
                    ThemeCategory.GLASS_GRADIENT,
                    ThemeCategory.RGB_CHROMA,
                    ThemeCategory.MATERIALS,
                    ThemeCategory.NEON,
                    ThemeCategory.AESTHETIC,
                    ThemeCategory.CLASSIC,
                    ThemeCategory.CONTRAST_NATURE,
                    ThemeCategory.CUSTOM,
                )
                categories.forEach { cat ->
                    val isSelected = selectedCategory == cat
                    val title = when (cat) {
                        ThemeCategory.ALL -> if (isEnglish) "All" else "সব"
                        ThemeCategory.GLASS_GRADIENT -> if (isEnglish) "Glass" else "গ্লাস"
                        ThemeCategory.RGB_CHROMA -> if (isEnglish) "Chroma" else "ক্রোমা"
                        ThemeCategory.MATERIALS -> if (isEnglish) "Materials" else "ম্যাটেরিয়াল"
                        ThemeCategory.NEON -> if (isEnglish) "Neon" else "নিওন"
                        ThemeCategory.AESTHETIC -> if (isEnglish) "Aesthetic" else "এসথেটিক"
                        ThemeCategory.CLASSIC -> if (isEnglish) "Classic" else "ক্লাসিক"
                        ThemeCategory.CONTRAST_NATURE -> if (isEnglish) "Nature" else "প্রকৃতি"
                        ThemeCategory.CUSTOM -> if (isEnglish) "Custom" else "কাস্টম"
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                selectedCategory = cat
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = cat.getIcon(),
                                contentDescription = null,
                                modifier = Modifier.size(13.dp),
                                tint = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = title,
                                fontSize = 11.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(20.dp)
                    .height(32.dp)
                    .background(
                        androidx.compose.ui.graphics.Brush.horizontalGradient(
                            listOf(Color.Transparent, MaterialTheme.colorScheme.background)
                        )
                    )
            )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // ── Understated Active Theme Row (hidden during live test to save space) ──
            if (!isTestingLive) {
            val activeThemeObj = remember(selectedThemeId, customThemes, allPresetThemes) {
                customThemes.firstOrNull { it.id == selectedThemeId }
                    ?: allPresetThemes.firstOrNull { it.id == selectedThemeId }
                    ?: ThemeRegistry.resolveTheme(context, selectedThemeId)
            }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        previewThemeId = activeThemeObj.id
                        previewRippleStyle = prefs.getRippleOverrideForTheme(activeThemeObj.id)
                            .ifBlank { activeThemeObj.rippleStyle.name }
                        previewEffectsMask = null
                    },
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Compact miniature keyboard color swatch (bg + accent bar)
                    Box(
                        modifier = Modifier
                            .size(width = 28.dp, height = 20.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .then(
                                if (activeThemeObj.hasGradient()) {
                                    Modifier.background(
                                        androidx.compose.ui.graphics.Brush.linearGradient(
                                            listOf(Color(activeThemeObj.bgGradStart), Color(activeThemeObj.bgGradEnd))
                                        )
                                    )
                                } else {
                                    Modifier.background(Color(activeThemeObj.backgroundColor))
                                }
                            )
                            .border(0.6.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(5.dp)),
                        contentAlignment = if (activeThemeObj.isRgbChroma && activeThemeObj.chromaStyle == ChromaStyle.LABEL_WAVE) Alignment.Center else Alignment.BottomEnd,
                    ) {
                        if (activeThemeObj.isRgbChroma && activeThemeObj.chromaStyle == ChromaStyle.LABEL_WAVE) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                listOf(0xFFFB7185, 0xFF4ADE80, 0xFF38BDF8).forEach { col ->
                                    Box(
                                        modifier = Modifier
                                            .size(width = 5.dp, height = 2.5.dp)
                                            .clip(CircleShape)
                                            .background(Color(col))
                                    )
                                }
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .padding(3.dp)
                                    .size(width = 9.dp, height = 5.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(Color(activeThemeObj.accentColor))
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isEnglish) "Current theme" else "বর্তমান থিম",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = if (isEnglish) activeThemeObj.nameEnglish else activeThemeObj.nameBengali,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(
                        imageVector = Icons.Filled.Tune,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            }

            // ── 2-Column Visual Keyboard Grid ─────────────────────────────
            LazyColumn(
                state = gridState,
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = if (previewTheme != null) (if (isTestingLive) 150.dp else 260.dp) else 12.dp)
            ) {
                // Curated "Our Best" showcase shelf (shown on unfiltered All view)
                if (selectedCategory == ThemeCategory.ALL && searchQuery.isBlank() && toneFilter == 0) {
                    item(key = "featured_shelf") {
                        val featuredThemes = remember(allPresetThemes) {
                            ThemeRegistry.FEATURED_THEME_IDS.mapNotNull { fid ->
                                allPresetThemes.firstOrNull { it.id == fid }
                            }
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.Star,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isEnglish) "Our Best" else "সেরা থিম",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                                Text(
                                    text = "${featuredThemes.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                featuredThemes.forEach { ft ->
                                    Box(modifier = Modifier.width(156.dp)) {
                                        ThemeGridThumbnailCard(
                                            theme = ft,
                                            isSelected = selectedThemeId == ft.id,
                                            isPreviewing = previewThemeId == ft.id,
                                            isEnglish = isEnglish,
                                            sharedChromaPhase = sharedChromaPhase,
                                            onSelect = {
                                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                                previewThemeId = ft.id
                                                previewRippleStyle = prefs.getRippleOverrideForTheme(ft.id)
                                                    .ifBlank { ft.rippleStyle.name }
                                                previewEffectsMask = null
                                            },
                                            onApply = {
                                                selectedThemeId = ft.id
                                                prefs.themeId = ft.id
                                                prefs.clearThemePreview()
                                                onThemeChanged?.invoke(ft.id)
                                                if (!isTestingLive) {
                                                    previewThemeId = null
                                                    previewRippleStyle = null
                                                    previewEffectsMask = null
                                                }
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                if (filteredThemes.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            Text(
                                text = if (searchQuery.isNotBlank() || toneFilter != 0) {
                                    if (isEnglish) "No themes match your filter." else "আপনার ফিল্টারের সাথে কোনো থিম মেলেনি।"
                                } else {
                                    if (isEnglish) "No custom themes created yet." else "কোনো কাস্টম থিম তৈরি করা হয়নি।"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                } else {
                    groupedSections.forEach { (sectionCat, rows) ->
                        if (sectionCat != null) {
                            item(key = "header_${sectionCat.name}") {
                                val count = rows.sumOf { it.size }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp, bottom = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = sectionCat.getIcon(),
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (isEnglish) sectionCat.titleEnglish else sectionCat.titleBengali,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Text(
                                        text = "$count",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        items(
                            count = rows.size,
                            key = { idx -> "${sectionCat?.name ?: selectedCategory.name}_row_${rows[idx].first().id}" }
                        ) { rowIdx ->
                            val pair = rows[rowIdx]
                            val renderCard: @Composable (KeyboardTheme) -> Unit = { themeItem ->
                                val cardRippleStyle = if (themeItem.isRgbChroma && themeItem.chromaMode == com.lekhani.android.theme.ChromaMode.REACTIVE_RIPPLE) {
                                    remember(themeItem.id, rippleOverrideVersion) {
                                        val raw = prefs.getRippleOverrideForTheme(themeItem.id).ifBlank { themeItem.rippleStyle.name }
                                        runCatching { com.lekhani.android.theme.RippleStyle.valueOf(raw) }.getOrDefault(themeItem.rippleStyle)
                                    }
                                } else null
                                ThemeGridThumbnailCard(
                                    theme = themeItem,
                                    isSelected = selectedThemeId == themeItem.id,
                                    isPreviewing = previewThemeId == themeItem.id,
                                    isEnglish = isEnglish,
                                    sharedChromaPhase = sharedChromaPhase,
                                    activeRippleStyle = cardRippleStyle,
                                    onSelect = {
                                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                        if (!isTestingLive && previewThemeId == themeItem.id) {
                                            previewThemeId = null
                                            previewRippleStyle = null
                                            previewEffectsMask = null
                                        } else {
                                            previewThemeId = themeItem.id
                                            previewRippleStyle = prefs.getRippleOverrideForTheme(themeItem.id)
                                                .ifBlank { themeItem.rippleStyle.name }
                                            previewEffectsMask = null
                                        }
                                    },
                                    onApply = {
                                        selectedThemeId = themeItem.id
                                        prefs.themeId = themeItem.id
                                        prefs.clearThemePreview()
                                        onThemeChanged?.invoke(themeItem.id)
                                        if (!isTestingLive) {
                                            previewThemeId = null
                                            previewRippleStyle = null
                                            previewEffectsMask = null
                                        }
                                    },
                                    onFork = if (!themeItem.isCustom) {
                                        {
                                            themeToEdit = themeItem.copy(
                                                id = "custom_${System.currentTimeMillis()}",
                                                nameEnglish = "${themeItem.nameEnglish} Copy",
                                                nameBengali = "${themeItem.nameBengali} কপি",
                                                isCustom = true,
                                                category = ThemeCategory.CUSTOM,
                                            )
                                            previewThemeId = null
                                            showEditorDialog = true
                                        }
                                    } else null,
                                    onShare = {
                                        themeToShare = themeItem
                                    },
                                    onEdit = if (themeItem.isCustom) {
                                        {
                                            themeToEdit = themeItem
                                            showEditorDialog = true
                                        }
                                    } else null,
                                    onDelete = if (themeItem.isCustom) {
                                        {
                                            customThemeManager.deleteCustomTheme(themeItem.id)
                                            customThemes = customThemeManager.getAllCustomThemes()
                                            if (selectedThemeId == themeItem.id) {
                                                val fallback = ThemeRegistry.THEME_FLOW_TEAL.id
                                                selectedThemeId = fallback
                                                prefs.themeId = fallback
                                                onThemeChanged?.invoke(fallback)
                                            }
                                        }
                                    } else null
                                )
                            }
                            if (pair.size == 1) {
                                renderCard(pair[0])
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(modifier = Modifier.weight(1f)) { renderCard(pair[0]) }
                                    Box(modifier = Modifier.weight(1f)) { renderCard(pair[1]) }
                                }
                            }
                        }
                    }
                }
            }
            } // end Column

            // ── Bottom-Anchored On-Demand Preview Bar ─────────────────────
            AnimatedVisibility(
                visible = previewTheme != null,
                enter = slideInVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) { it } + fadeIn(),
                exit = slideOutVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) { it } + fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                previewTheme?.let { theme ->
                    val savedForTheme = remember(theme.id, rippleOverrideVersion) {
                        prefs.getRippleOverrideForTheme(theme.id).ifBlank { theme.rippleStyle.name }
                    }
                    val effectiveRipple = remember(theme, previewRippleStyle, savedForTheme) {
                        val raw = previewRippleStyle ?: savedForTheme
                        runCatching { com.lekhani.android.theme.RippleStyle.valueOf(raw) }.getOrDefault(theme.rippleStyle)
                    }
                    val savedEffectsMask = remember(theme.id, effectsOverrideVersion) {
                        prefs.getEffectsOverrideForTheme(theme.id)
                    }
                    val effectiveEffectsMask = previewEffectsMask ?: savedEffectsMask ?: theme.pressEffectsMask
                    val isApplied = selectedThemeId == theme.id &&
                        (!theme.isRgbChroma || theme.chromaMode != com.lekhani.android.theme.ChromaMode.REACTIVE_RIPPLE ||
                            effectiveRipple.name == savedForTheme) &&
                        effectiveEffectsMask == (savedEffectsMask ?: theme.pressEffectsMask)
                    val cycleTheme: (Int) -> Unit = { delta ->
                        if (filteredThemes.isNotEmpty()) {
                            val curIdx = filteredThemes.indexOfFirst { it.id == theme.id }
                            val nextIdx = if (curIdx < 0) 0 else (curIdx + delta + filteredThemes.size) % filteredThemes.size
                            val next = filteredThemes[nextIdx]
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            previewThemeId = next.id
                            previewRippleStyle = prefs.getRippleOverrideForTheme(next.id)
                                .ifBlank { next.rippleStyle.name }
                            previewEffectsMask = null
                        }
                    }
                    ThemePreviewBottomBar(
                        theme = theme,
                        isApplied = isApplied,
                        isEnglish = isEnglish,
                        prefs = prefs,
                        selectedRippleStyle = effectiveRipple,
                        onRippleStyleSelected = { style ->
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            previewRippleStyle = style.name
                        },
                        selectedEffectsMask = effectiveEffectsMask,
                        onEffectsMaskChanged = { mask ->
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            previewEffectsMask = mask
                        },
                        isTestingLive = isTestingLive,
                        onToggleTestingLive = { isTestingLive = !isTestingLive },
                        testInput = testInput,
                        onTestInputChange = { testInput = it },
                        onPrevTheme = if (filteredThemes.size > 1) ({ cycleTheme(-1) }) else null,
                        onNextTheme = if (filteredThemes.size > 1) ({ cycleTheme(1) }) else null,
                        onApply = {
                            view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                            selectedThemeId = theme.id
                            prefs.themeId = theme.id
                            if (theme.isRgbChroma && theme.chromaMode == com.lekhani.android.theme.ChromaMode.REACTIVE_RIPPLE) {
                                val nextOverride = if (effectiveRipple == theme.rippleStyle) "" else effectiveRipple.name
                                prefs.setRippleOverrideForTheme(theme.id, nextOverride)
                                rippleOverrideVersion++
                            }
                            val nextEffectsOverride = if (effectiveEffectsMask == theme.pressEffectsMask) null else effectiveEffectsMask
                            prefs.setEffectsOverrideForTheme(theme.id, nextEffectsOverride)
                            effectsOverrideVersion++
                            prefs.clearThemePreview()
                            onThemeChanged?.invoke(theme.id)
                            if (!isTestingLive) {
                                previewThemeId = null
                                previewRippleStyle = null
                                previewEffectsMask = null
                            }
                        },
                        onFork = {
                            themeToEdit = if (theme.isCustom) {
                                theme
                            } else {
                                theme.copy(
                                    id = "custom_${System.currentTimeMillis()}",
                                    nameEnglish = "${theme.nameEnglish} Copy",
                                    nameBengali = "${theme.nameBengali} কপি",
                                    isCustom = true,
                                    category = ThemeCategory.CUSTOM,
                                )
                            }
                            isTestingLive = false
                            previewThemeId = null
                            previewRippleStyle = null
                            previewEffectsMask = null
                            prefs.clearThemePreview()
                            showEditorDialog = true
                        },
                        onShare = {
                            themeToShare = theme.copy(rippleStyle = effectiveRipple)
                        },
                        onDismiss = {
                            isTestingLive = false
                            previewThemeId = null
                            previewRippleStyle = null
                            previewEffectsMask = null
                            prefs.clearThemePreview()
                        }
                    )
                }
            }
        } // end Box

        if (showEditorDialog && themeToEdit != null) {
            androidx.compose.ui.window.Dialog(
                onDismissRequest = {
                    showEditorDialog = false
                    themeToEdit = null
                },
                properties = androidx.compose.ui.window.DialogProperties(
                    usePlatformDefaultWidth = false,
                    decorFitsSystemWindows = true,
                ),
            ) {
                ThemeEditorScreen(
                    initialTheme = themeToEdit!!,
                    baseThemes = customThemes + allPresetThemes,
                    isEnglish = isEnglish,
                    onSave = { savedTheme ->
                        val persisted = customThemeManager.saveCustomTheme(savedTheme)
                        customThemes = customThemeManager.getAllCustomThemes()
                        selectedThemeId = persisted.id
                        prefs.themeId = persisted.id
                        onThemeChanged?.invoke(persisted.id)
                        showEditorDialog = false
                        themeToEdit = null
                    },
                    onShare = { draftTheme ->
                        themeToShare = draftTheme
                    },
                    onCancel = {
                        showEditorDialog = false
                        themeToEdit = null
                    },
                )
            }
        }

        themeToShare?.let { shareTarget ->
            ThemeShareDialog(
                theme = shareTarget,
                isEnglish = isEnglish,
                onDismiss = { themeToShare = null },
            )
        }

        if (showPackExportDialog) {
            ThemePackExportDialog(
                availableThemes = customThemes + allPresetThemes,
                initialSelectedIds = customThemes.take(10).mapTo(HashSet()) { it.id },
                isEnglish = isEnglish,
                onDismiss = { showPackExportDialog = false },
            )
        }

        if (showImportDialog) {
            ThemeImportDialog(
                initialPayload = importPayloadDraft,
                isEnglish = isEnglish,
                onPickFile = {
                    themeFilePickerLauncher.launch("*/*")
                },
                onImportThemes = { themesToImport, applyFirst ->
                    val imported = customThemeManager.importThemes(themesToImport)
                    customThemes = customThemeManager.getAllCustomThemes()
                    if (applyFirst && imported.isNotEmpty()) {
                        val first = imported.first()
                        selectedThemeId = first.id
                        prefs.themeId = first.id
                        onThemeChanged?.invoke(first.id)
                    }
                    val count = imported.size
                    android.widget.Toast.makeText(
                        context,
                        if (isEnglish) "Imported $count theme${if (count == 1) "" else "s"}"
                        else "$count টি থিম ইমপোর্ট হয়েছে",
                        android.widget.Toast.LENGTH_SHORT,
                    ).show()
                    showImportDialog = false
                    importPayloadDraft = ""
                },
                onDismiss = {
                    showImportDialog = false
                    importPayloadDraft = ""
                },
            )
        }
    }
}

/**
 * Modern 2-Column Miniature Keyboard Thumbnail Card.
 * Renders an authentic, scaled representation of the keyboard with real theme colors,
 * key borders, candidate strip, and glowing indicators.
 */
