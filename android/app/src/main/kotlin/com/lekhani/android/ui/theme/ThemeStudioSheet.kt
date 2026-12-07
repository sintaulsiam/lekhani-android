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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.filled.Gradient
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Forest
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
    ThemeCategory.ALL -> Icons.Filled.AutoAwesome
    ThemeCategory.RGB_CHROMA -> Icons.Filled.Gradient
    ThemeCategory.NEON -> Icons.Filled.Bolt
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
) {
    val context = LocalContext.current
    val view = LocalView.current
    val customThemeManager = remember { CustomThemeManager.get(context) }
    var customThemes by remember { mutableStateOf(customThemeManager.getAllCustomThemes()) }
    var themeToEdit by remember { mutableStateOf<KeyboardTheme?>(null) }
    var showEditorDialog by remember { mutableStateOf(false) }

    var selectedThemeId by remember { mutableStateOf(prefs.themeId) }
    var selectedCategory by remember { mutableStateOf(ThemeCategory.ALL) }
    var wallpaperUri by remember { mutableStateOf(prefs.customWallpaperUri) }
    var wallpaperOpacity by remember { mutableFloatStateOf(prefs.wallpaperOpacity) }
    var wallpaperDim by remember { mutableFloatStateOf(prefs.wallpaperDim) }
    var showWallpaperPanel by remember { mutableStateOf(wallpaperUri.isNotBlank()) }
    val coroutineScope = rememberCoroutineScope()

    val wallpaperThumb = remember(wallpaperUri) {
        if (wallpaperUri.isNotBlank()) {
            WallpaperImageHelper.loadWallpaperBitmap(context, wallpaperUri, maxDim = 256)?.asImageBitmap()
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
        ThemeRegistry.PRESET_THEMES + listOf(ThemeRegistry.createMaterialYouTheme(context))
    }

    val filteredThemes = remember(selectedCategory, customThemes, allPresetThemes) {
        when (selectedCategory) {
            ThemeCategory.ALL -> customThemes + allPresetThemes
            ThemeCategory.CUSTOM -> customThemes
            else -> {
                val presetsInCat = allPresetThemes.filter { it.category == selectedCategory }
                val customsInCat = customThemes.filter { it.category == selectedCategory }
                customsInCat + presetsInCat
            }
        }
    }

    // ── Preview bar state ─────────────────────────────────────────────────────
    // previewThemeId: the theme currently showing in the bottom bar (null = bar hidden)
    var previewThemeId by remember { mutableStateOf<String?>(null) }
    val previewTheme = remember(previewThemeId, customThemes, allPresetThemes) {
        previewThemeId?.let { pid ->
            customThemes.firstOrNull { it.id == pid }
                ?: allPresetThemes.firstOrNull { it.id == pid }
                ?: ThemeRegistry.resolveTheme(context, pid)
        }
    }

    val chunkedThemes = remember(filteredThemes) {
        filteredThemes.chunked(2)
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
            // ── Clean Header ──────────────────────────────────────────────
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = { showWallpaperPanel = !showWallpaperPanel },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = if (showWallpaperPanel || wallpaperUri.isNotBlank())
                                MaterialTheme.colorScheme.primaryContainer
                            else
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Wallpaper,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                            tint = if (showWallpaperPanel || wallpaperUri.isNotBlank())
                                MaterialTheme.colorScheme.primary
                            else
                                MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isEnglish) "Wallpaper" else "ওয়ালপেপার",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Button(
                        onClick = {
                            // Always start from neutral baseline, not active theme
                            val baseline = ThemeRegistry.THEME_FLOW_TEAL
                            themeToEdit = baseline.copy(
                                id = "custom_${System.currentTimeMillis()}",
                                nameBengali = "আমার থিম",
                                nameEnglish = "My Custom Theme",
                                isCustom = true,
                                category = ThemeCategory.CUSTOM
                            )
                            showEditorDialog = true
                        },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isEnglish) "New" else "নতুন",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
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
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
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
                            }
                        }
                    }
                }
            }

            // (Preview bar is now anchored at the bottom — see Box overlay below)

            // ── Category Filter Chips ─────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val categories = listOf(
                    ThemeCategory.ALL,
                    ThemeCategory.RGB_CHROMA,
                    ThemeCategory.NEON,
                    ThemeCategory.AESTHETIC,
                    ThemeCategory.CLASSIC,
                    ThemeCategory.CONTRAST_NATURE,
                    ThemeCategory.CUSTOM,
                )
                categories.forEach { cat ->
                    val isSelected = selectedCategory == cat
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            selectedCategory = cat
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = cat.getIcon(),
                                contentDescription = null,
                                modifier = Modifier.size(13.dp),
                                tint = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        label = {
                            val title = when (cat) {
                                ThemeCategory.ALL -> if (isEnglish) "All" else "সব"
                                ThemeCategory.RGB_CHROMA -> if (isEnglish) "Chroma" else "ক্রোমা"
                                ThemeCategory.NEON -> if (isEnglish) "Neon" else "নিওন"
                                ThemeCategory.AESTHETIC -> if (isEnglish) "Aesthetic" else "এসথেটিক"
                                ThemeCategory.CLASSIC -> if (isEnglish) "Classic" else "ক্লাসিক"
                                ThemeCategory.CONTRAST_NATURE -> if (isEnglish) "Nature" else "প্রকৃতি"
                                ThemeCategory.CUSTOM -> if (isEnglish) "Custom" else "কাস্টম"
                            }
                            Text(title, fontSize = 11.5.sp)
                        },
                        shape = RoundedCornerShape(8.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // ── 2-Column Visual Keyboard Grid ─────────────────────────────
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (filteredThemes.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                            )
                        ) {
                            Text(
                                text = if (isEnglish) "No custom themes created yet." else "কোনো কাস্টম থিম তৈরি করা হয়নি।",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                } else {
                    items(chunkedThemes.size) { rowIdx ->
                        val pair = chunkedThemes[rowIdx]
                        if (pair.size == 1) {
                            // Orphaned single card: full-width
                            val theme1 = pair[0]
                            ThemeGridThumbnailCard(
                                theme = theme1,
                                isSelected = selectedThemeId == theme1.id,
                                isPreviewing = previewThemeId == theme1.id,
                                isEnglish = isEnglish,
                                onSelect = {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    // Toggle preview: tap same card = dismiss, different card = open
                                    previewThemeId = if (previewThemeId == theme1.id) null else theme1.id
                                },
                                onApply = {
                                    selectedThemeId = theme1.id
                                    prefs.themeId = theme1.id
                                    onThemeChanged?.invoke(theme1.id)
                                    previewThemeId = null
                                },
                                onEdit = if (theme1.isCustom) {
                                    {
                                        themeToEdit = theme1
                                        showEditorDialog = true
                                    }
                                } else null,
                                onDelete = if (theme1.isCustom) {
                                    {
                                        customThemeManager.deleteCustomTheme(theme1.id)
                                        customThemes = customThemeManager.getAllCustomThemes()
                                        if (selectedThemeId == theme1.id) {
                                            val fallback = ThemeRegistry.THEME_FLOW_TEAL.id
                                            selectedThemeId = fallback
                                            prefs.themeId = fallback
                                            onThemeChanged?.invoke(fallback)
                                        }
                                    }
                                } else null
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(modifier = Modifier.weight(1f)) {
                                    val theme1 = pair[0]
                                    ThemeGridThumbnailCard(
                                        theme = theme1,
                                        isSelected = selectedThemeId == theme1.id,
                                        isPreviewing = previewThemeId == theme1.id,
                                        isEnglish = isEnglish,
                                        onSelect = {
                                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                            previewThemeId = if (previewThemeId == theme1.id) null else theme1.id
                                        },
                                        onApply = {
                                            selectedThemeId = theme1.id
                                            prefs.themeId = theme1.id
                                            onThemeChanged?.invoke(theme1.id)
                                            previewThemeId = null
                                        },
                                        onEdit = if (theme1.isCustom) {
                                            {
                                                themeToEdit = theme1
                                                showEditorDialog = true
                                            }
                                        } else null,
                                        onDelete = if (theme1.isCustom) {
                                            {
                                                customThemeManager.deleteCustomTheme(theme1.id)
                                                customThemes = customThemeManager.getAllCustomThemes()
                                                if (selectedThemeId == theme1.id) {
                                                    val fallback = ThemeRegistry.THEME_FLOW_TEAL.id
                                                    selectedThemeId = fallback
                                                    prefs.themeId = fallback
                                                    onThemeChanged?.invoke(fallback)
                                                }
                                            }
                                        } else null
                                    )
                                }

                                Box(modifier = Modifier.weight(1f)) {
                                    val theme2 = pair[1]
                                    ThemeGridThumbnailCard(
                                        theme = theme2,
                                        isSelected = selectedThemeId == theme2.id,
                                        isPreviewing = previewThemeId == theme2.id,
                                        isEnglish = isEnglish,
                                        onSelect = {
                                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                            previewThemeId = if (previewThemeId == theme2.id) null else theme2.id
                                        },
                                        onApply = {
                                            selectedThemeId = theme2.id
                                            prefs.themeId = theme2.id
                                            onThemeChanged?.invoke(theme2.id)
                                            previewThemeId = null
                                        },
                                        onEdit = if (theme2.isCustom) {
                                            {
                                                themeToEdit = theme2
                                                showEditorDialog = true
                                            }
                                        } else null,
                                        onDelete = if (theme2.isCustom) {
                                            {
                                                customThemeManager.deleteCustomTheme(theme2.id)
                                                customThemes = customThemeManager.getAllCustomThemes()
                                                if (selectedThemeId == theme2.id) {
                                                    val fallback = ThemeRegistry.THEME_FLOW_TEAL.id
                                                    selectedThemeId = fallback
                                                    prefs.themeId = fallback
                                                    onThemeChanged?.invoke(fallback)
                                                }
                                            }
                                        } else null
                                    )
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
                    ThemePreviewBottomBar(
                        theme = theme,
                        isApplied = selectedThemeId == theme.id,
                        isEnglish = isEnglish,
                        prefs = prefs,
                        onApply = {
                            view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                            selectedThemeId = theme.id
                            prefs.themeId = theme.id
                            onThemeChanged?.invoke(theme.id)
                            previewThemeId = null
                        },
                        onDismiss = { previewThemeId = null }
                    )
                }
            }
        } // end Box

        if (showEditorDialog && themeToEdit != null) {
            ThemeEditorDialog(
                initialTheme = themeToEdit!!,
                isEnglish = isEnglish,
                onSave = { savedTheme ->
                    customThemeManager.saveCustomTheme(savedTheme)
                    customThemes = customThemeManager.getAllCustomThemes()
                    selectedThemeId = savedTheme.id
                    prefs.themeId = savedTheme.id
                    onThemeChanged?.invoke(savedTheme.id)
                    showEditorDialog = false
                    themeToEdit = null
                },
                onDismiss = {
                    showEditorDialog = false
                    themeToEdit = null
                }
            )
        }
    }
}

/**
 * Modern 2-Column Miniature Keyboard Thumbnail Card.
 * Renders an authentic, scaled representation of the keyboard with real theme colors,
 * key borders, candidate strip, and glowing indicators.
 */
