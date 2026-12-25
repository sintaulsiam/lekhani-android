package com.lekhani.android.ui.theme

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.lekhani.android.data.settings.KeyboardPreferences
import com.lekhani.android.data.settings.WallpaperImageHelper
import com.lekhani.android.theme.CustomThemeManager
import com.lekhani.android.theme.KeyboardTheme

/**
 * Full-screen Material 3 Expressive Wallpaper Studio page (no modal drag handle,
 * unified active accent color, live [LiveKeyboardMiniPreview], and one-tap
 * "Save as Theme" to persist unlimited wallpaper configurations into [CustomThemeManager]).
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
                // Clean full-screen top app bar (zero drag handle, unified accent)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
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
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier.padding(end = 8.dp),
                    ) {
                        Text(if (isEnglish) "Done" else "সম্পন্ন")
                    }
                }

                // Scrollable editor body with pinned top preview look
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Live hardware-accelerated KeyboardCanvasView preview
                    LiveKeyboardMiniPreview(
                        theme = theme,
                        isEnglish = isEnglish,
                        prefs = prefs,
                        wallpaperVersion = wallpaperVersion,
                    )

                    // Unified neutral action strip (zero clashing pastel blue buttons)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (wallpaperThumb != null) {
                            Image(
                                bitmap = wallpaperThumb,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp)),
                            )
                        }
                        OutlinedButton(
                            onClick = onPickImage,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.onSurface,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Wallpaper,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (wallpaperUri.isNotBlank()) {
                                    if (isEnglish) "Replace" else "বদলান"
                                } else {
                                    if (isEnglish) "Choose Photo" else "ছবি নির্বাচন"
                                }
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
                                    WallpaperImageHelper.deleteStoredWallpaper(context)
                                    wallpaperVersion++
                                    onWallpaperRemoved()
                                    onChanged()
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
                        // Single cohesive tonal surface card for all wallpaper adjustments
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isEnglish) "Show wallpaper" else "ওয়ালপেপার দেখান",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = if (isEnglish) "Keeps your saved photo & tweaks when off" else "বন্ধ করলেও আপনার ছবি ও সেটিংস সংরক্ষিত থাকে",
                                            style = MaterialTheme.typography.labelSmall,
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

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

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

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = if (isEnglish) "Match wallpaper colors" else "ওয়ালপেপারের রঙ মেলান",
                                        style = MaterialTheme.typography.bodyMedium,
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
                            }
                        }

                        // One-tap Save as Custom Theme (multiple saved wallpaper configs for free!)
                        OutlinedButton(
                            onClick = {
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
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.primary,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.BookmarkAdd,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(if (isEnglish) "Save as Custom Theme" else "কাস্টম থিম হিসেবে সংরক্ষণ করুন")
                        }
                    } else {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Wallpaper,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(32.dp),
                                )
                                Text(
                                    text = if (isEnglish) "No wallpaper selected" else "কোনো ওয়ালপেপার নির্বাচন করা হয়নি",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = if (isEnglish) "Choose a photo to customize opacity, dim, blur & zoom." else "স্বচ্ছতা, অন্ধকার, ব্লার ও জুম ঠিক করতে একটি ছবি বেছে নিন।",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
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
            fontSize = 12.sp,
            color = if (enabled) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.width(56.dp),
        )
        Slider(
            value = value,
            enabled = enabled,
            onValueChange = onValueChange,
            valueRange = range,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = valueText,
            fontSize = 11.sp,
            color = if (enabled) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.width(38.dp),
        )
    }
}
