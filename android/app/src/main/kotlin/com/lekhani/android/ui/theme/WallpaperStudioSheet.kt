package com.lekhani.android.ui.theme

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import com.lekhani.android.data.settings.KeyboardPreferences
import com.lekhani.android.data.settings.WallpaperImageHelper
import com.lekhani.android.theme.KeyboardTheme

/**
 * Dedicated Material 3 bottom sheet for editing the custom keyboard wallpaper
 * with a live hardware-accelerated [LiveKeyboardMiniPreview] right above the controls.
 */
@OptIn(ExperimentalMaterial3Api::class)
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
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var opacity by remember(wallpaperUri) { mutableFloatStateOf(prefs.wallpaperOpacity) }
    var dim by remember(wallpaperUri) { mutableFloatStateOf(prefs.wallpaperDim) }
    var blur by remember(wallpaperUri) { mutableFloatStateOf(prefs.wallpaperBlur) }
    var matchColors by remember { mutableStateOf(prefs.wallpaperMatchColors) }
    var wallpaperVersion by remember { mutableIntStateOf(0) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (isEnglish) "Custom Wallpaper" else "কাস্টম ওয়ালপেপার",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Button(onClick = onDismiss) {
                    Text(if (isEnglish) "Done" else "সম্পন্ন")
                }
            }

            // Live real KeyboardCanvasView preview updating instantaneously with every slider drag
            LiveKeyboardMiniPreview(
                theme = theme,
                isEnglish = isEnglish,
                prefs = prefs,
                wallpaperVersion = wallpaperVersion,
            )

            // Photo picker / thumbnail / remove row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (wallpaperThumb != null) {
                    Image(
                        bitmap = wallpaperThumb,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp)),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Wallpaper,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                OutlinedButton(
                    onClick = onPickImage,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        if (wallpaperUri.isNotBlank()) {
                            if (isEnglish) "Replace Photo" else "ছবি বদলান"
                        } else {
                            if (isEnglish) "Choose Photo" else "ছবি নির্বাচন করুন"
                        }
                    )
                }
                if (wallpaperUri.isNotBlank()) {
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
                            imageVector = Icons.Filled.Delete,
                            contentDescription = if (isEnglish) "Remove wallpaper" else "ওয়ালপেপার মুছুন",
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }

            if (wallpaperUri.isNotBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    WallpaperSliderRow(
                        label = if (isEnglish) "Opacity" else "স্বচ্ছতা",
                        value = opacity,
                        range = 0.1f..0.95f,
                        onValueChange = {
                            opacity = it
                            prefs.wallpaperOpacity = it
                            wallpaperVersion++
                            onChanged()
                        },
                    )
                    WallpaperSliderRow(
                        label = if (isEnglish) "Dim" else "অন্ধকার",
                        value = dim,
                        range = 0f..0.75f,
                        onValueChange = {
                            dim = it
                            prefs.wallpaperDim = it
                            wallpaperVersion++
                            onChanged()
                        },
                    )
                    WallpaperSliderRow(
                        label = if (isEnglish) "Blur" else "ব্লার",
                        value = blur,
                        range = 0f..1f,
                        onValueChange = {
                            blur = it
                            prefs.wallpaperBlur = it
                            wallpaperVersion++
                            onChanged()
                        },
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = if (isEnglish) "Match wallpaper colors" else "ওয়ালপেপারের রঙ মেলান",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Switch(
                            checked = matchColors,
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
        }
    }
}

@Composable
private fun WallpaperSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(56.dp),
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = "${(value * 100).toInt()}%",
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(34.dp),
        )
    }
}
