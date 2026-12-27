package com.lekhani.android.ui.theme

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.lekhani.android.data.settings.KeyboardPreferences
import com.lekhani.android.data.settings.WallpaperImageHelper
import com.lekhani.android.theme.CustomThemeManager
import com.lekhani.android.theme.KeyboardTheme
import kotlinx.coroutines.launch

/**
 * Full-screen flat Wallpaper Studio page directly on [MaterialTheme.colorScheme.surface]
 * with hairline dividers, live [LiveKeyboardMiniPreview], and one-tap
 * "Save as custom theme" into [CustomThemeManager].
 */
@Composable
internal fun WallpaperStudioSheet(
    theme: KeyboardTheme,
    prefs: KeyboardPreferences,
    wallpaperUri: String,
    wallpaperThumb: ImageBitmap?,
    isEnglish: Boolean,
    onPickImage: () -> Unit,
    onWallpaperRemoved: () -> Unit,
    onChanged: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var enabled by remember { mutableStateOf(prefs.wallpaperEnabled) }
    var opacity by remember(wallpaperUri) { mutableFloatStateOf(prefs.wallpaperOpacity) }
    var dim by remember(wallpaperUri) { mutableFloatStateOf(prefs.wallpaperDim) }
    var blur by remember(wallpaperUri) { mutableFloatStateOf(prefs.wallpaperBlur) }
    var zoom by remember(wallpaperUri) { mutableFloatStateOf(prefs.wallpaperZoom) }
    var matchColors by remember { mutableStateOf(prefs.wallpaperMatchColors) }
    var wallpaperVersion by remember { mutableIntStateOf(0) }
    val dividerColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding(),
            ) {
                // Minimal native top bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = if (isEnglish) "Back" else "ফিরে যান",
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Text(
                        text = if (isEnglish) "Wallpaper" else "ওয়ালপেপার",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            text = if (isEnglish) "Done" else "সম্পন্ন",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        )
                    }
                }

                HorizontalDivider(color = dividerColor)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 28.dp),
                ) {
                    // Live hardware-accelerated preview
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                    ) {
                        LiveKeyboardMiniPreview(
                            theme = theme,
                            isEnglish = isEnglish,
                            prefs = prefs,
                            wallpaperVersion = wallpaperVersion,
                        )
                    }

                    HorizontalDivider(color = dividerColor)

                    // Flat photo action row (no floating pills)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onPickImage)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (wallpaperThumb != null) {
                            Image(
                                bitmap = wallpaperThumb,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(6.dp)),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Wallpaper,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (wallpaperUri.isNotBlank()) {
                                    if (isEnglish) "Replace photo" else "ছবি বদলান"
                                } else {
                                    if (isEnglish) "Choose photo" else "ছবি নির্বাচন করুন"
                                },
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = if (wallpaperUri.isNotBlank()) {
                                    if (isEnglish) "Tap to pick a different image" else "অন্য ছবি বাছাই করতে ট্যাপ করুন"
                                } else {
                                    if (isEnglish) "Adjust opacity, dim, blur and zoom" else "স্বচ্ছতা, অন্ধকার, ব্লার ও জুম ঠিক করুন"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (wallpaperUri.isNotBlank()) {
                            IconButton(
                                onClick = {
                                    opacity = 0.35f
                                    dim = 0.25f
                                    blur = 0f
                                    zoom = 1.0f
                                    prefs.wallpaperOpacity = opacity
                                    prefs.wallpaperDim = dim
                                    prefs.wallpaperBlur = blur
                                    prefs.wallpaperZoom = zoom
                                    wallpaperVersion++
                                    onChanged()
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.RestartAlt,
                                    contentDescription = if (isEnglish) "Reset" else "রিসেট",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(
                                onClick = {
                                    prefs.customWallpaperUri = ""
                                    wallpaperVersion++
                                    onWallpaperRemoved()
                                    onChanged()
                                    kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                                        WallpaperImageHelper.deleteStoredWallpaper(context)
                                    }
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = if (isEnglish) "Remove" else "মুছুন",
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }

                    if (wallpaperUri.isNotBlank()) {
                        HorizontalDivider(color = dividerColor)

                        // Show wallpaper toggle row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val next = !enabled
                                    enabled = next
                                    prefs.wallpaperEnabled = next
                                    wallpaperVersion++
                                    onChanged()
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                Text(
                                    text = if (isEnglish) "Show wallpaper" else "ওয়ালপেপার দেখান",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = if (isEnglish) "Keeps your photo and sliders when off" else "বন্ধ করলেও ছবি ও সেটিংস সংরক্ষিত থাকে",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = enabled,
                                onCheckedChange = {
                                    enabled = it
                                    prefs.wallpaperEnabled = it
                                    wallpaperVersion++
                                    onChanged()
                                },
                            )
                        }

                        HorizontalDivider(color = dividerColor)

                        // Sliders directly on the page surface
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            WallpaperSliderRow(
                                label = if (isEnglish) "Opacity" else "স্বচ্ছতা",
                                valueText = "${(opacity * 100).toInt()}%",
                                value = opacity,
                                range = 0.1f..0.95f,
                                enabled = enabled,
                                onValueChange = {
                                    opacity = it
                                    prefs.wallpaperOpacity = it
                                    wallpaperVersion++
                                    onChanged()
                                },
                            )
                            WallpaperSliderRow(
                                label = if (isEnglish) "Dim" else "অন্ধকার",
                                valueText = "${(dim * 100).toInt()}%",
                                value = dim,
                                range = 0f..0.75f,
                                enabled = enabled,
                                onValueChange = {
                                    dim = it
                                    prefs.wallpaperDim = it
                                    wallpaperVersion++
                                    onChanged()
                                },
                            )
                            WallpaperSliderRow(
                                label = if (isEnglish) "Blur" else "ব্লার",
                                valueText = "${(blur * 100).toInt()}%",
                                value = blur,
                                range = 0f..1f,
                                enabled = enabled,
                                onValueChange = {
                                    blur = it
                                    prefs.wallpaperBlur = it
                                    wallpaperVersion++
                                    onChanged()
                                },
                            )
                            WallpaperSliderRow(
                                label = if (isEnglish) "Zoom" else "জুম",
                                valueText = String.format("%.1f×", zoom),
                                value = zoom,
                                range = 1.0f..2.5f,
                                enabled = enabled,
                                onValueChange = {
                                    zoom = it
                                    prefs.wallpaperZoom = it
                                    wallpaperVersion++
                                    onChanged()
                                },
                            )
                        }

                        HorizontalDivider(color = dividerColor)

                        // Match wallpaper colors toggle row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = enabled) {
                                    val next = !matchColors
                                    matchColors = next
                                    prefs.wallpaperMatchColors = next
                                    wallpaperVersion++
                                    onChanged()
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = if (isEnglish) "Match wallpaper colors" else "ওয়ালপেপারের রঙ মেলান",
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Switch(
                                checked = matchColors,
                                enabled = enabled,
                                onCheckedChange = {
                                    matchColors = it
                                    prefs.wallpaperMatchColors = it
                                    wallpaperVersion++
                                    onChanged()
                                },
                            )
                        }

                        HorizontalDivider(color = dividerColor)

                        // Flat action row to save current setup as a custom theme
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val manager = CustomThemeManager.get(context)
                                    val stamp = (System.currentTimeMillis() / 1000L) % 10000L
                                    val saved = theme.copy(
                                        id = "",
                                        nameEnglish = "${theme.nameEnglish} Photo $stamp",
                                        nameBengali = "${theme.nameBengali} ছবি $stamp",
                                        isCustom = true,
                                        wallpaperUri = wallpaperUri,
                                        wallpaperOpacity = opacity,
                                        wallpaperDim = dim,
                                        wallpaperBlur = blur,
                                        wallpaperZoom = zoom,
                                    )
                                    manager.saveCustomTheme(saved)
                                    Toast.makeText(
                                        context,
                                        if (isEnglish) "Saved as custom theme" else "কাস্টম থিম হিসেবে সংরক্ষিত হয়েছে",
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.BookmarkAdd,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isEnglish) "Save as custom theme" else "কাস্টম থিম হিসেবে সংরক্ষণ করুন",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = if (isEnglish) "Saves this photo and sliders into your themes" else "এই ছবি ও সেটিংস আপনার থিমে সংরক্ষণ করে",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    } else {
                        HorizontalDivider(color = dividerColor)
                        Spacer(Modifier.height(32.dp))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = if (isEnglish) "No wallpaper selected" else "কোনো ওয়ালপেপার নির্বাচন করা হয়নি",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = if (isEnglish) "Choose a photo above to customize opacity, dim, blur and zoom." else "স্বচ্ছতা, অন্ধকার, ব্লার ও জুম ঠিক করতে উপরে একটি ছবি বেছে নিন।",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WallpaperSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    enabled: Boolean,
    onValueChange: (Float) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.width(60.dp),
        )
        Slider(
            value = value,
            enabled = enabled,
            onValueChange = onValueChange,
            valueRange = range,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = valueText,
            fontSize = 12.sp,
            textAlign = TextAlign.End,
            color = if (enabled) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.width(40.dp),
        )
    }
}
