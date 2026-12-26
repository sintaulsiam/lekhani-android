package com.lekhani.android.ui.theme

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.BubbleChart
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LinearScale
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Umbrella
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material.icons.filled.WbIncandescent
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.lekhani.android.data.settings.KeyboardPreferences
import com.lekhani.android.theme.ChromaMode
import com.lekhani.android.theme.KeySurfaceStyle
import com.lekhani.android.theme.KeyboardTheme
import com.lekhani.android.theme.PressEffect
import com.lekhani.android.theme.RippleStyle

private data class EffectOption(
    val effect: PressEffect,
    val icon: ImageVector,
    val exclusiveNoteEn: String? = null,
    val exclusiveNoteBn: String? = null,
)

/**
 * Clean, flat, single-layer Effects picker matching the Wallpaper Studio style:
 * live preview pinned at top, two clear sections ("On Tap" & "On Phone Motion"),
 * vector icon + name + concise subtitle + Switch directly on [surface].
 */
@Composable
internal fun EffectsPickerSheet(
    theme: KeyboardTheme,
    prefs: KeyboardPreferences,
    selectedEffectsMask: Int,
    isEnglish: Boolean,
    onEffectsMaskChanged: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val dividerColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    val previewTheme = remember(theme, selectedEffectsMask) {
        theme.copy(pressEffectsMask = selectedEffectsMask)
    }
    var demoTrigger by remember { mutableIntStateOf(0) }

    val tapEffects = remember {
        listOf(
            EffectOption(PressEffect.JELLY_SQUASH, Icons.Filled.BubbleChart),
            EffectOption(PressEffect.KEY_TILT, Icons.AutoMirrored.Filled.RotateRight),
            EffectOption(PressEffect.LENGTH_METER, Icons.Filled.LinearScale),
            EffectOption(PressEffect.KEY_TRAIL, Icons.Filled.BlurOn),
            EffectOption(PressEffect.HEATMAP, Icons.Filled.LocalFireDepartment),
            EffectOption(PressEffect.GOLD_SEAM_FLASH, Icons.Filled.AutoAwesome),
            EffectOption(PressEffect.FOCUS_LAMP, Icons.Filled.WbIncandescent),
            EffectOption(PressEffect.BUBBLE_DIMPLE, Icons.Filled.BubbleChart),
            EffectOption(PressEffect.INK_BLOOM, Icons.Filled.WaterDrop),
            EffectOption(PressEffect.STARFIELD_LINES, Icons.Filled.AutoAwesome),
            EffectOption(PressEffect.FLORAL_CORNERS, Icons.Filled.BlurOn),
        )
    }

    val motionEffects = remember {
        listOf(
            EffectOption(PressEffect.LIQUID_FLUID, Icons.Filled.WaterDrop),
            EffectOption(PressEffect.WATER_BASIN, Icons.Filled.Waves),
            EffectOption(PressEffect.WATER_RIPPLES, Icons.Filled.BlurOn),
            EffectOption(PressEffect.FIRE_GLOW, Icons.Filled.LocalFireDepartment),
            EffectOption(PressEffect.FERRO_PULL, Icons.Filled.Vibration),
            EffectOption(PressEffect.HOURGLASS_SAND, Icons.Filled.Grain),
            EffectOption(PressEffect.GLASS_GLINT, Icons.Filled.WbSunny),
            EffectOption(PressEffect.DEPTH_PARALLAX, Icons.Filled.Layers),
            EffectOption(PressEffect.PRISM_FOIL, Icons.Filled.Waves),
            EffectOption(PressEffect.DRIFT_PARTICLES, Icons.Filled.Grain),
            EffectOption(PressEffect.SHAKE_JIGGLE, Icons.Filled.Vibration),
            EffectOption(PressEffect.RAIN_ON_GLASS, Icons.Filled.Umbrella),
        )
    }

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
                        text = if (isEnglish) "Effects" else "ইফেক্ট",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    if (selectedEffectsMask != theme.pressEffectsMask) {
                        IconButton(onClick = { onEffectsMaskChanged(theme.pressEffectsMask) }) {
                            Icon(
                                imageVector = Icons.Filled.RestartAlt,
                                contentDescription = if (isEnglish) "Reset" else "রিসেট",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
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

                // Pinned live preview so every toggle is seen immediately
                val builtInSummary = remember(theme, isEnglish) {
                    buildList {
                        val s = theme.surfaceStyle
                        if (s == KeySurfaceStyle.KINTSUGI || s == KeySurfaceStyle.TINY_CITY ||
                            s == KeySurfaceStyle.GARDEN_BLOOM || s == KeySurfaceStyle.CLOCKWORK ||
                            s == KeySurfaceStyle.JAMDANI_WEAVE || s == KeySurfaceStyle.AURORA_BLOBS ||
                            s == KeySurfaceStyle.SYNTHWAVE_GRID || s == KeySurfaceStyle.CONSTELLATION_DRIFT ||
                            s == KeySurfaceStyle.ALPONA_NAKSHA || s == KeySurfaceStyle.DRAGON_SCALE ||
                            s == KeySurfaceStyle.TOPO_CONTOUR || s == KeySurfaceStyle.ORIGAMI
                        ) {
                            add(if (isEnglish) s.titleEnglish else s.titleBengali)
                        }
                        if (theme.isRgbChroma && theme.chromaMode != ChromaMode.NONE) {
                            add(if (isEnglish) theme.chromaMode.titleEnglish else theme.chromaMode.titleBengali)
                        }
                        if (theme.rippleStyle != RippleStyle.RING) {
                            add(if (isEnglish) theme.rippleStyle.titleEnglish else theme.rippleStyle.titleBengali)
                        }
                    }.joinToString(" · ")
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LiveKeyboardMiniPreview(
                        theme = previewTheme,
                        isEnglish = isEnglish,
                        prefs = prefs,
                        demoTrigger = demoTrigger,
                    )
                    if (builtInSummary.isNotEmpty()) {
                        Text(
                            text = if (isEnglish) "Built into theme: $builtInSummary" else "থিমে যুক্ত আছে: $builtInSummary",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                HorizontalDivider(color = dividerColor)

                // Scrollable flat list of effects
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 28.dp),
                ) {
                    EffectsSectionHeader(if (isEnglish) "On Tap" else "ট্যাপে")
                    for (option in tapEffects) {
                        val isChecked = (selectedEffectsMask and option.effect.bit) != 0
                        EffectToggleRow(
                            option = option,
                            checked = isChecked,
                            isEnglish = isEnglish,
                            onToggle = {
                                val nextMask = PressEffect.toggleInMask(selectedEffectsMask, option.effect)
                                onEffectsMaskChanged(nextMask)
                                if ((nextMask and option.effect.bit) != 0) demoTrigger++
                            },
                        )
                        // Inline Length Meter limit presets when Length Meter is ON
                        if (option.effect == PressEffect.LENGTH_METER && isChecked) {
                            var meterLimit by remember { mutableIntStateOf(prefs.lengthMeterLimit) }
                            val limits = remember { listOf(160, 280, 500, 1000) }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 52.dp, end = 16.dp, bottom = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = if (isEnglish) "Limit" else "সীমা",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(end = 4.dp),
                                )
                                for (preset in limits) {
                                    val selected = meterLimit == preset
                                    Surface(
                                        onClick = {
                                            meterLimit = preset
                                            prefs.lengthMeterLimit = preset
                                            demoTrigger++
                                        },
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceContainerLow,
                                    ) {
                                        Text(
                                            text = "$preset",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        )
                                    }
                                }
                            }
                        }
                        // Inline Heatmap persistence & clear controls right where users expect them
                        if (option.effect == PressEffect.HEATMAP && isChecked) {
                            var heatPersist by remember { mutableStateOf(prefs.heatmapPersistEnabled) }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 52.dp, end = 16.dp, bottom = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = if (isEnglish) "Save heatmap counts" else "হিটম্যাপ হিসাব সংরক্ষণ",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(
                                    onClick = { prefs.clearHeatmapData() },
                                ) {
                                    Text(
                                        text = if (isEnglish) "Clear" else "মুছুন",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                }
                                Switch(
                                    checked = heatPersist,
                                    onCheckedChange = {
                                        heatPersist = it
                                        prefs.heatmapPersistEnabled = it
                                        if (!it) prefs.clearHeatmapData()
                                    },
                                )
                            }
                        }
                        HorizontalDivider(
                            color = dividerColor,
                            modifier = Modifier.padding(start = 52.dp),
                        )
                    }

                    EffectsSectionHeader(if (isEnglish) "On Phone Motion" else "ফোনের নড়াচড়ায়")
                    for ((index, option) in motionEffects.withIndex()) {
                        val isChecked = (selectedEffectsMask and option.effect.bit) != 0
                        EffectToggleRow(
                            option = option,
                            checked = isChecked,
                            isEnglish = isEnglish,
                            onToggle = {
                                val nextMask = PressEffect.toggleInMask(selectedEffectsMask, option.effect)
                                onEffectsMaskChanged(nextMask)
                                if ((nextMask and option.effect.bit) != 0) demoTrigger++
                            },
                        )
                        // Inline Water / Liquid intensity presets (Calm / Balanced / Playful)
                        if (option.effect == PressEffect.LIQUID_FLUID && isChecked) {
                            var liquidMode by remember { mutableStateOf(prefs.liquidMotionMode) }
                            val modes = remember { KeyboardPreferences.LiquidMotionMode.entries }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 52.dp, end = 16.dp, bottom = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = if (isEnglish) "Feel" else "অনুভূতি",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(end = 4.dp),
                                )
                                for (mode in modes) {
                                    val selected = liquidMode == mode
                                    val label = when (mode) {
                                        KeyboardPreferences.LiquidMotionMode.CALM ->
                                            if (isEnglish) "Calm" else "শান্ত"
                                        KeyboardPreferences.LiquidMotionMode.BALANCED ->
                                            if (isEnglish) "Balanced" else "ভারসাম্য"
                                        KeyboardPreferences.LiquidMotionMode.PLAYFUL ->
                                            if (isEnglish) "Playful" else "প্রাণবন্ত"
                                    }
                                    Surface(
                                        onClick = {
                                            liquidMode = mode
                                            prefs.liquidMotionMode = mode
                                            demoTrigger++
                                        },
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceContainerLow,
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        )
                                    }
                                }
                            }
                        }
                        if (index < motionEffects.lastIndex) {
                            HorizontalDivider(
                                color = dividerColor,
                                modifier = Modifier.padding(start = 52.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EffectsSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 6.dp),
    )
}

@Composable
private fun EffectToggleRow(
    option: EffectOption,
    checked: Boolean,
    isEnglish: Boolean,
    onToggle: () -> Unit,
) {
    val effect = option.effect
    val baseHint = pressEffectHint(effect, isEnglish)
    val subtitle = if (option.exclusiveNoteEn != null) {
        val note = if (isEnglish) option.exclusiveNoteEn else (option.exclusiveNoteBn ?: option.exclusiveNoteEn)
        "$baseHint · $note"
    } else {
        baseHint
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start,
    ) {
        Icon(
            imageVector = option.icon,
            contentDescription = null,
            tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(14.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
        ) {
            Text(
                text = if (isEnglish) effect.titleEnglish else effect.titleBengali,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = { onToggle() },
        )
    }
}

internal fun summarizeActiveEffects(mask: Int, isEnglish: Boolean): String {
    if (mask == 0) return if (isEnglish) "None" else "কোনোটি নয়"
    val names = mutableListOf<String>()
    for (eff in PressEffect.entries) {
        if (eff != PressEffect.NONE && (mask and eff.bit) != 0) {
            names += if (isEnglish) eff.titleEnglish else eff.titleBengali
        }
    }
    if (names.isEmpty()) return if (isEnglish) "None" else "কোনোটি নয়"
    return if (names.size <= 2) names.joinToString(", ")
    else "${names.take(2).joinToString(", ")} +${names.size - 2}"
}
