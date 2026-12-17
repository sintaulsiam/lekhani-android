package com.lekhani.android.ui.preferences

import com.lekhani.android.ui.components.LekhaniSwitch

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import com.lekhani.android.ffi.LekhaniLayoutType
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.lekhani.android.data.settings.KeyboardPreferences
import com.lekhani.android.ui.avro.AvroCheatSheetDialog

/**
 * Reusable row displaying a tri-state cascading setting override:
 * [ Follow Global (On/Off) ] [ Always On ] [ Always Off ]
 */
@Composable
fun LayoutOverrideRow(
    title: String,
    subtitle: String,
    override: KeyboardPreferences.SettingOverride,
    globalActive: Boolean,
    isEnglish: Boolean,
    onOverrideChanged: (KeyboardPreferences.SettingOverride) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))

        val globalStateText = if (globalActive) {
            if (isEnglish) "On" else "চালু"
        } else {
            if (isEnglish) "Off" else "বন্ধ"
        }

        val items = listOf(
            Triple(
                KeyboardPreferences.SettingOverride.FOLLOW_GLOBAL,
                if (isEnglish) "Global ($globalStateText)" else "গ্লোবাল ($globalStateText)",
                override == KeyboardPreferences.SettingOverride.FOLLOW_GLOBAL
            ),
            Triple(
                KeyboardPreferences.SettingOverride.ALWAYS_ON,
                if (isEnglish) "Always On" else "সর্বদা চালু",
                override == KeyboardPreferences.SettingOverride.ALWAYS_ON
            ),
            Triple(
                KeyboardPreferences.SettingOverride.ALWAYS_OFF,
                if (isEnglish) "Always Off" else "সর্বদা বন্ধ",
                override == KeyboardPreferences.SettingOverride.ALWAYS_OFF
            )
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
                items.forEach { (option, label, isSelected) ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                else Color.Transparent
                            )
                            .clickable { onOverrideChanged(option) }
                            .padding(vertical = 7.dp, horizontal = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            fontSize = 11.sp
                        ),
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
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
}

/**
 * Reusable section for configuring per-layout overrides with cascading fallback to global defaults.
 */
@Composable
fun LayoutOverrideSection(
    layout: LekhaniLayoutType,
    prefs: KeyboardPreferences,
    isEnglish: Boolean
) {
    var stripOverride by remember(layout) { mutableStateOf(prefs.getCandidateStripOverride(layout)) }
    var autocorrectOverride by remember(layout) { mutableStateOf(prefs.getAutocorrectOverride(layout)) }
    var numberRowOverride by remember(layout) { mutableStateOf(prefs.getNumberRowOverride(layout)) }
    var nextWordOverride by remember(layout) { mutableStateOf(prefs.getNextWordOverride(layout)) }
    var swipeUpFlickOverride by remember(layout) { mutableStateOf(prefs.getSwipeUpFlickOverride(layout)) }

    val hasAnyOverride = stripOverride != KeyboardPreferences.SettingOverride.FOLLOW_GLOBAL ||
        autocorrectOverride != KeyboardPreferences.SettingOverride.FOLLOW_GLOBAL ||
        numberRowOverride != KeyboardPreferences.SettingOverride.FOLLOW_GLOBAL ||
        nextWordOverride != KeyboardPreferences.SettingOverride.FOLLOW_GLOBAL ||
        swipeUpFlickOverride != KeyboardPreferences.SettingOverride.FOLLOW_GLOBAL

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isEnglish) "Layout Overrides" else "লেআউট ওভাররাইড সেটিংস",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                if (hasAnyOverride) {
                    TextButton(
                        onClick = {
                            prefs.resetLayoutOverrides(layout)
                            stripOverride = KeyboardPreferences.SettingOverride.FOLLOW_GLOBAL
                            autocorrectOverride = KeyboardPreferences.SettingOverride.FOLLOW_GLOBAL
                            numberRowOverride = KeyboardPreferences.SettingOverride.FOLLOW_GLOBAL
                            nextWordOverride = KeyboardPreferences.SettingOverride.FOLLOW_GLOBAL
                            swipeUpFlickOverride = KeyboardPreferences.SettingOverride.FOLLOW_GLOBAL
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Text(
                            text = if (isEnglish) "Reset to Global" else "ডিফল্টে রিসেট",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }

            // Candidate Strip Override
            LayoutOverrideRow(
                title = if (isEnglish) "Candidate & Suggestion Strip" else "সাজেশন ও ক্যান্ডিডেট বার",
                subtitle = if (isEnglish) "Show word suggestions above the keyboard" else "কীবোর্ডের উপরে শব্দের পরামর্শ দেখাবে",
                override = stripOverride,
                globalActive = prefs.candidateStripEnabled,
                isEnglish = isEnglish,
                onOverrideChanged = {
                    stripOverride = it
                    prefs.setCandidateStripOverride(layout, it)
                }
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

            // Auto-Correction Override
            LayoutOverrideRow(
                title = if (isEnglish) "Auto-Correction / Typo Recovery" else "স্বয়ংক্রিয় বানান সংশোধন",
                subtitle = if (isEnglish) "Automatically recover and correct typos" else "ভুল বানানে স্বয়ংক্রিয় সংশোধন করবে",
                override = autocorrectOverride,
                globalActive = prefs.autocorrectEnabled,
                isEnglish = isEnglish,
                onOverrideChanged = {
                    autocorrectOverride = it
                    prefs.setAutocorrectOverride(layout, it)
                }
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

            // Dedicated Number Row Override
            LayoutOverrideRow(
                title = if (isEnglish) "Dedicated Number Row" else "স্বতন্ত্র সংখ্যা সারি",
                subtitle = if (isEnglish) "Display dedicated number row on this layout" else "এই লেআউটে উপরে আলাদা সংখ্যা সারি দেখাবে",
                override = numberRowOverride,
                globalActive = prefs.showDedicatedNumberRow,
                isEnglish = isEnglish,
                onOverrideChanged = {
                    numberRowOverride = it
                    prefs.setNumberRowOverride(layout, it)
                }
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

            // Next-Word Prediction Override
            LayoutOverrideRow(
                title = if (isEnglish) "Next-Word Predictions" else "পরবর্তী শব্দ অনুমান",
                subtitle = if (isEnglish) "Predict subsequent words as you type" else "বাক্যে পরবর্তী সম্ভাব্য শব্দের পরামর্শ দেবে",
                override = nextWordOverride,
                globalActive = prefs.nextWordPredictionEnabled,
                isEnglish = isEnglish,
                onOverrideChanged = {
                    nextWordOverride = it
                    prefs.setNextWordOverride(layout, it)
                }
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

            // Swipe-Up Flick Override
            LayoutOverrideRow(
                title = if (isEnglish) "Swipe-Up / Down Flicks" else "ফ্লিক জেসচার (উপরে/নিচে)",
                subtitle = if (isEnglish) "Flick up for Shift character or down for hint" else "কী-তে উপরে ফ্লিক করে শিফট অক্ষর ও নিচে ফ্লিক করে হিন্ট লিখবে",
                override = swipeUpFlickOverride,
                globalActive = prefs.swipeUpFlickEnabled,
                isEnglish = isEnglish,
                onOverrideChanged = {
                    swipeUpFlickOverride = it
                    prefs.setSwipeUpFlickOverride(layout, it)
                }
            )
        }
    }
}

/**
 * Reusable section for configuring Bengali Smart Input features (Kar promotion, Hasanta conjuncts,
 * Geminate double-taps, Hasanta haptic) with cascading overrides per layout.
 */
@Composable
fun BengaliSmartInputSection(
    layout: LekhaniLayoutType,
    prefs: KeyboardPreferences,
    isEnglish: Boolean
) {
    var smartKarOverride by remember { mutableStateOf(prefs.getSmartInitialKarOverride(layout)) }
    var hasantaConjunctsOverride by remember { mutableStateOf(prefs.getHasantaConjunctsOverride(layout)) }
    var geminateOverride by remember { mutableStateOf(prefs.getGeminateDoubleTapOverride(layout)) }
    var hasantaHapticOverride by remember { mutableStateOf(prefs.getHasantaHapticOverride(layout)) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (isEnglish) "Bengali Smart Input" else "বাংলা স্মার্ট টাইপিং সেটিংস",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )

            // Auto-Fix Initial Vowels
            LayoutOverrideRow(
                title = if (isEnglish) "Auto-Fix Initial Vowels" else "শুরুতে স্বরবর্ণ সংশোধন",
                subtitle = if (isEnglish) "Convert vowel signs at word start to full vowels\u00A0(া → আ)"
                       else "শব্দের শুরুতে কার চিহ্ন দিলে স্বরবর্ণে রূপান্তর করবে\u00A0(া → আ)",
                override = smartKarOverride,
                globalActive = prefs.smartInitialKarEnabled,
                isEnglish = isEnglish,
                onOverrideChanged = {
                    smartKarOverride = it
                    prefs.setSmartInitialKarOverride(layout, it)
                }
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

            // Conjunct Suggestions
            LayoutOverrideRow(
                title = if (isEnglish) "Conjunct Suggestions" else "যুক্তবর্ণ সাজেশন",
                subtitle = if (isEnglish) "Show conjunct suggestions when typing Hasanta\u00A0(্)"
                       else "হসন্ত\u00A0(্) চাপলে সম্ভাব্য যুক্তবর্ণের সাজেশন দেখাবে",
                override = hasantaConjunctsOverride,
                globalActive = prefs.hasantaConjunctsEnabled,
                isEnglish = isEnglish,
                onOverrideChanged = {
                    hasantaConjunctsOverride = it
                    prefs.setHasantaConjunctsOverride(layout, it)
                }
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

            // Double-Tap for Conjuncts
            LayoutOverrideRow(
                title = if (isEnglish) "Double-Tap for Conjuncts" else "ডাবল ট্যাপে দ্বিত্ব বর্ণ",
                subtitle = if (isEnglish) "Double-tap a consonant for geminates\u00A0(ত → ত্ত, ব → ব্ব). Tap a 3rd time for separate letters\u00A0(বলল, তত)."
                       else "ব্যঞ্জনবর্ণে ডাবল ট্যাপে দ্বিত্ব রূপ\u00A0(ত → ত্ত, ব → ব্ব)। পৃথক অক্ষরের জন্য ৩য় বার চাপুন\u00A0(বলল, তত)।",
                override = geminateOverride,
                globalActive = prefs.geminateDoubleTapEnabled,
                isEnglish = isEnglish,
                onOverrideChanged = {
                    geminateOverride = it
                    prefs.setGeminateDoubleTapOverride(layout, it)
                }
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

            // Hasanta Vibration
            LayoutOverrideRow(
                title = if (isEnglish) "Hasanta Vibration" else "হসন্ত ভাইব্রেশন",
                subtitle = if (isEnglish) "Subtle vibration when Hasanta\u00A0(্) is pressed"
                       else "হসন্ত\u00A0(্) চাপলে মৃদু ভাইব্রেশন প্রদান করবে",
                override = hasantaHapticOverride,
                globalActive = prefs.hasantaHapticEnabled,
                isEnglish = isEnglish,
                onOverrideChanged = {
                    hasantaHapticOverride = it
                    prefs.setHasantaHapticOverride(layout, it)
                }
            )
        }
    }
}

/**
 * Dedicated settings dialog for Lekhani প্রবাহ (Flow) layout.
 */
@Composable
fun ProbahoSettingsDialog(
    prefs: KeyboardPreferences,
    isEnglish: Boolean = false,
    onDismiss: () -> Unit
) {
    var showBilateralAura by remember { mutableStateOf(prefs.showBilateralAura) }

    LayoutSettingsScaffold(
        title = if (isEnglish) "Lekhani প্রবাহ (Flow) Settings" else "লেখনী প্রবাহ সেটিংস",
        subtitle = if (isEnglish) "Ergonomic two-thumb layout" else "দ্বি-আঙুল এরগনোমিক লেআউট",
        isEnglish = isEnglish,
        onDismiss = onDismiss,
    ) {
        LayoutKeymapPreviewCard(
            layout = LekhaniLayoutType.PROBAHO,
            isEnglish = isEnglish,
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Bilateral Thumb Aura
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = if (isEnglish) "Thumb Zone Tint" else "থাম্ব জোন আভা",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                        )
                        Text(
                            text = if (isEnglish) "Subtle color tint for vowel and consonant zones"
                                   else "স্বরবর্ণ ও ব্যঞ্জনবর্ণ অঞ্চলে রঙের আভা দেখাবে",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    LekhaniSwitch(
                        checked = showBilateralAura,
                        onCheckedChange = {
                            showBilateralAura = it
                            prefs.showBilateralAura = it
                        }
                    )
                }
            }
        }

        // Bengali Smart Input Section
        BengaliSmartInputSection(
            layout = LekhaniLayoutType.PROBAHO,
            prefs = prefs,
            isEnglish = isEnglish
        )

        // Layout Overrides Card
        LayoutOverrideSection(
            layout = LekhaniLayoutType.PROBAHO,
            prefs = prefs,
            isEnglish = isEnglish
        )
    }
}

/**
 * Dedicated settings dialog for Avro Phonetic layout.
 */
@Composable
fun AvroSettingsDialog(
    prefs: KeyboardPreferences,
    isEnglish: Boolean = false,
    onDismiss: () -> Unit
) {
    var avroShowEnglishPreview by remember { mutableStateOf(prefs.avroShowEnglishPreview) }
    var avroDynamicRecomposition by remember { mutableStateOf(prefs.avroDynamicRecomposition) }
    var avroStripOrder by remember { mutableStateOf(prefs.avroStripOrder) }
    var avroPhoneticBackspaceReopening by remember { mutableStateOf(prefs.avroPhoneticBackspaceReopening) }
    var avroNumeralsBengali by remember { mutableStateOf(prefs.avroNumeralsBengali) }
    var pureAvroMode by remember { mutableStateOf(prefs.pureAvroMode) }
    var showCheatSheet by remember { mutableStateOf(false) }

    LayoutSettingsScaffold(
        title = if (isEnglish) "Avro Phonetic Settings" else "অভ্র ফোনেটিক সেটিংস",
        subtitle = if (isEnglish) "Phonetic typing and previews" else "উচ্চারণভিত্তিক টাইপিং ও প্রিভিউ",
        isEnglish = isEnglish,
        onDismiss = onDismiss,
    ) {
        LayoutKeymapPreviewCard(
            layout = LekhaniLayoutType.AVRO,
            isEnglish = isEnglish,
        )
                    // Avro Guide & Cheat Sheet Banner
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = if (isEnglish) "Complex Words & Conjunct Guide" else "যুক্তবর্ণ ও শব্দ সহায়িকা",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = if (isEnglish) "How to type difficult conjuncts and Sanskrit words"
                                           else "কঠিন যুক্তবর্ণ ও তৎসম শব্দ লেখার সহজ সহায়িকা",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            FilledTonalButton(
                                onClick = { showCheatSheet = true },
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isEnglish) "Guide" else "সহায়িকা")
                            }
                        }
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // English Input Preview
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        text = if (isEnglish) "English Input Preview" else "ইংরেজি প্রিভিউ",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                                    )
                                    Text(
                                        text = if (isEnglish) "Show typed English letters above Bengali preview"
                                               else "বাংলা প্রিভিউয়ের উপরে টাইপ করা ইংরেজি অক্ষর দেখাবে",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                LekhaniSwitch(
                                    checked = avroShowEnglishPreview,
                                    onCheckedChange = {
                                        avroShowEnglishPreview = it
                                        prefs.avroShowEnglishPreview = it
                                    }
                                )
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                            // Smart Recomposition
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        text = if (isEnglish) "Smart Recomposition" else "শব্দ সমন্বয়",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                                    )
                                    Text(
                                        text = if (isEnglish) "Refine previous letters as word builds"
                                               else "টাইপ করার সাথে সাথে পূর্ববর্তী অক্ষরের উচ্চারণ সমন্বয় করবে",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                LekhaniSwitch(
                                    checked = avroDynamicRecomposition,
                                    onCheckedChange = {
                                        avroDynamicRecomposition = it
                                        prefs.avroDynamicRecomposition = it
                                    }
                                )
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                            // Classic Mode (Zero AI)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        text = if (isEnglish) "Classic Mode" else "ক্লাসিক মোড",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                                    )
                                    Text(
                                        text = if (isEnglish) "Strict desktop Avro rules without AI ranking"
                                               else "AI ছাড়া স্ট্যান্ডার্ড অভ্র নিয়ম",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                LekhaniSwitch(
                                    checked = pureAvroMode,
                                    onCheckedChange = {
                                        pureAvroMode = it
                                        prefs.pureAvroMode = it
                                    }
                                )
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                            // Candidate Strip Priority
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = if (isEnglish) "Suggestion Priority" else "সাজেশন অগ্রাধিকার",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                                )
                                Text(
                                    text = if (isEnglish) "First suggestion in the candidate bar"
                                           else "সাজেশন বারে সবার শুরুতে যা দেখাবে",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                val priorityOptions = listOf(
                                    Pair(KeyboardPreferences.STRIP_ORDER_BENGALI_FIRST, if (isEnglish) "Bengali First" else "বাংলা আগে"),
                                    Pair(KeyboardPreferences.STRIP_ORDER_ENGLISH_FIRST, if (isEnglish) "English First" else "ইংরেজি আগে")
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                                        .border(
                                            width = 1.dp,
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .padding(3.dp),
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    priorityOptions.forEach { (order, label) ->
                                        val isSel = avroStripOrder == order
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(7.dp))
                                                .background(
                                                    if (isSel) MaterialTheme.colorScheme.primaryContainer
                                                    else Color.Transparent
                                                )
                                                .clickable {
                                                    avroStripOrder = order
                                                    prefs.avroStripOrder = order
                                                }
                                                .padding(vertical = 7.dp, horizontal = 4.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Medium,
                                                    fontSize = 12.sp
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

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                            // Reopen Word on Backspace
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        text = if (isEnglish) "Reopen Word on Backspace" else "ব্যাকস্পেসে শব্দ এডিট",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                                    )
                                    Text(
                                        text = if (isEnglish) "Resume phonetic editing when deleting back into a word"
                                               else "শব্দ লেখার পর ব্যাকস্পেস দিলে পূর্বের রূপ ফিরিয়ে আনবে",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                LekhaniSwitch(
                                    checked = avroPhoneticBackspaceReopening,
                                    onCheckedChange = {
                                        avroPhoneticBackspaceReopening = it
                                        prefs.avroPhoneticBackspaceReopening = it
                                    }
                                )
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                            // Bengali Numbers in Avro
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        text = if (isEnglish) "Bengali Numbers (১, ২, ৩)" else "বাংলা সংখ্যা (১, ২, ৩)",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                                    )
                                    Text(
                                        text = if (isEnglish) "Type Bengali numbers on number keys by default"
                                               else "সংখ্যা সারিতে ডিফল্টভাবে বাংলা সংখ্যা লিখবে",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                LekhaniSwitch(
                                    checked = avroNumeralsBengali,
                                    onCheckedChange = {
                                        avroNumeralsBengali = it
                                        prefs.avroNumeralsBengali = it
                                    }
                                )
                            }
                        }
                    }

                    // Layout Overrides Card
                    LayoutOverrideSection(
                        layout = LekhaniLayoutType.AVRO,
                        prefs = prefs,
                        isEnglish = isEnglish
                    )
    }

    if (showCheatSheet) {
        AvroCheatSheetDialog(
            isEnglish = isEnglish,
            onDismiss = { showCheatSheet = false }
        )
    }
}

/**
 * Dedicated settings sheet for Lekhani Phonetic (LPS) Smart Disambiguation layout.
 */
@Composable
fun LpsPhoneticSettingsDialog(
    prefs: KeyboardPreferences,
    isEnglish: Boolean = false,
    onDismiss: () -> Unit
) {
    var disambiguationChips by remember { mutableStateOf(prefs.lpsDisambiguationChips) }
    var smartAutocorrect by remember { mutableStateOf(prefs.lpsSmartAutocorrect) }
    var lpsClassicMode by remember { mutableStateOf(prefs.lpsClassicMode) }
    var showEnglishPreview by remember { mutableStateOf(prefs.avroShowEnglishPreview) }

    LayoutSettingsScaffold(
        title = if (isEnglish) "Lekhani Phonetic Settings" else "লেখনী ফোনেটিক সেটিংস",
        subtitle = if (isEnglish) "Smart disambiguated phonetic preferences" else "স্মার্ট ও সহজবোধ্য ফোনেটিক কনফিগারেশন",
        isEnglish = isEnglish,
        onDismiss = onDismiss,
    ) {
        LayoutKeymapPreviewCard(
            layout = LekhaniLayoutType.LPS_PHONETIC,
            isEnglish = isEnglish,
        )

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (isEnglish) "Smart Phonetic Controls" else "স্মার্ট ফোনেটিক নিয়ন্ত্রণ",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = if (isEnglish) "Letter Disambiguation Chips" else "অক্ষর বাছাই চিপ",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                        )
                        Text(
                            text = if (isEnglish) {
                                "Quick alternate letters (ত/ট, দ/ড) while typing"
                            } else {
                                "টাইপিংয়ে দ্রুত বিকল্প বর্ণ (ত/ট, দ/ড)"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    LekhaniSwitch(
                        checked = disambiguationChips,
                        onCheckedChange = {
                            disambiguationChips = it
                            prefs.lpsDisambiguationChips = it
                        }
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = if (isEnglish) "Smart Autocorrect & Learning" else "স্মার্ট অটো-কারেক্ট ও লার্নিং",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                        )
                        Text(
                            text = if (isEnglish) {
                                "Typo recovery, smart ranking, and word learning"
                            } else {
                                "বানান সংশোধন, স্মার্ট র‍্যাংকিং ও শব্দ শেখা"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    LekhaniSwitch(
                        checked = smartAutocorrect,
                        onCheckedChange = {
                            smartAutocorrect = it
                            prefs.lpsSmartAutocorrect = it
                        }
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = if (isEnglish) "Classic Mode" else "ক্লাসিক মোড",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                        )
                        Text(
                            text = if (isEnglish) {
                                "Strict phonetic rules without AI ranking"
                            } else {
                                "AI ছাড়া স্ট্যান্ডার্ড ফোনেটিক নিয়ম"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    LekhaniSwitch(
                        checked = lpsClassicMode,
                        onCheckedChange = {
                            lpsClassicMode = it
                            prefs.lpsClassicMode = it
                        }
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = if (isEnglish) "English Input Preview" else "ইংরেজি প্রিভিউ",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                        )
                        Text(
                            text = if (isEnglish) {
                                "Show typed English letters in the candidate strip"
                            } else {
                                "সাজেশন বারে টাইপ করা ইংরেজি অক্ষর দেখাবে"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    LekhaniSwitch(
                        checked = showEnglishPreview,
                        onCheckedChange = {
                            showEnglishPreview = it
                            prefs.avroShowEnglishPreview = it
                        }
                    )
                }
            }
        }

        LayoutOverrideSection(
            layout = LekhaniLayoutType.LPS_PHONETIC,
            prefs = prefs,
            isEnglish = isEnglish
        )
    }
}

/**
 * Dedicated settings dialog for Probhat (প্রভাত) layout.
 */
@Composable
fun ProbhatSettingsDialog(
    prefs: KeyboardPreferences,
    isEnglish: Boolean = false,
    onDismiss: () -> Unit
) {
    LayoutSettingsScaffold(
        title = if (isEnglish) "Probhat Settings" else "প্রভাত লেআউট সেটিংস",
        subtitle = if (isEnglish) "Probhat layout preferences" else "প্রভাত লেআউট কনফিগারেশন",
        isEnglish = isEnglish,
        onDismiss = onDismiss,
    ) {
        LayoutKeymapPreviewCard(
            layout = LekhaniLayoutType.PROBHAT,
            isEnglish = isEnglish,
        )

        // Bengali Smart Input Overrides
        BengaliSmartInputSection(
            layout = LekhaniLayoutType.PROBHAT,
            prefs = prefs,
            isEnglish = isEnglish
        )

        // Layout Overrides Card
        LayoutOverrideSection(
            layout = LekhaniLayoutType.PROBHAT,
            prefs = prefs,
            isEnglish = isEnglish
        )
    }
}

/**
 * Dedicated settings dialog for National (জাতীয় - BBS) layout.
 */
@Composable
fun NationalSettingsDialog(
    prefs: KeyboardPreferences,
    isEnglish: Boolean = false,
    onDismiss: () -> Unit
) {
    var nationalJuktobornoAssist by remember { mutableStateOf(prefs.nationalJuktobornoAssist) }
    var nationalNumeralsBengali by remember { mutableStateOf(prefs.nationalNumeralsBengali) }

    LayoutSettingsScaffold(
        title = if (isEnglish) "National (BBS) Settings" else "জাতীয় (BBS) লেআউট সেটিংস",
        subtitle = if (isEnglish) "Official BBS National layout" else "সরকারি মানসম্মত ফিক্সড লেআউট",
        isEnglish = isEnglish,
        onDismiss = onDismiss,
    ) {
        LayoutKeymapPreviewCard(
            layout = LekhaniLayoutType.NATIONAL,
            isEnglish = isEnglish,
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            )
        ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // Juktoborno Assist
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        text = if (isEnglish) "Juktoborno Assist" else "যুক্তবর্ণ সহায়িকা",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                                    )
                                    Text(
                                        text = if (isEnglish) "Show conjunct previews and suggestions when typing Hasanta\u00A0(্)"
                                               else "হসন্ত\u00A0(্) চাপলে সম্ভাব্য যুক্তবর্ণের সাজেশন দেখাবে",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                LekhaniSwitch(
                                    checked = nationalJuktobornoAssist,
                                    onCheckedChange = {
                                        nationalJuktobornoAssist = it
                                        prefs.nationalJuktobornoAssist = it
                                    }
                                )
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                            // Bengali Numbers in National
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        text = if (isEnglish) "Bengali Numbers\u00A0(১, ২, ৩)" else "বাংলা সংখ্যা\u00A0(১, ২, ৩)",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                                    )
                                    Text(
                                        text = if (isEnglish) "Type Bengali numbers on the number row"
                                               else "সংখ্যা সারিতে ডিফল্টভাবে বাংলা সংখ্যা লিখবে",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                LekhaniSwitch(
                                    checked = nationalNumeralsBengali,
                                    onCheckedChange = {
                                        nationalNumeralsBengali = it
                                        prefs.nationalNumeralsBengali = it
                                    }
                                )
                            }
                        }
                    }

                    // Bengali Smart Input Section
                    BengaliSmartInputSection(
                        layout = LekhaniLayoutType.NATIONAL,
                        prefs = prefs,
                        isEnglish = isEnglish
                    )

                    // Layout Overrides Card
                    LayoutOverrideSection(
                        layout = LekhaniLayoutType.NATIONAL,
                        prefs = prefs,
                        isEnglish = isEnglish
                    )
    }
}

/**
 * Dedicated settings dialog for Gboard Style layout.
 */
@Composable
fun GboardSettingsDialog(
    prefs: KeyboardPreferences,
    isEnglish: Boolean = false,
    onDismiss: () -> Unit
) {
    var gboardAlternatePopups by remember { mutableStateOf(prefs.gboardAlternatePopups) }
    var gboardDynamicPhalaRow by remember { mutableStateOf(prefs.gboardDynamicPhalaRow) }

    LayoutSettingsScaffold(
        title = if (isEnglish) "Gboard Style Settings" else "জি-বোর্ড স্টাইল সেটিংস",
        subtitle = if (isEnglish) "Familiar Android Bengali layout" else "অ্যান্ড্রয়েড পরিচিত লেআউট",
        isEnglish = isEnglish,
        onDismiss = onDismiss,
    ) {
        LayoutKeymapPreviewCard(
            layout = LekhaniLayoutType.GBOARD,
            isEnglish = isEnglish,
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            )
        ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // Alternate Popups
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        text = if (isEnglish) "Alternate Character Popups" else "পপআপ সহায়িকা বর্ণ",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                                    )
                                    Text(
                                        text = if (isEnglish) "Show alternate letters on long-press"
                                               else "কী-তে লং-প্রেস করলে সম্পর্কিত বর্ণ ও চিহ্ন দেখাবে",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                LekhaniSwitch(
                                    checked = gboardAlternatePopups,
                                    onCheckedChange = {
                                        gboardAlternatePopups = it
                                        prefs.gboardAlternatePopups = it
                                    }
                                )
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                            // Dynamic Phala Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        text = if (isEnglish) "Dynamic Phala Row" else "ডাইনামিক ফলা সারি",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                                    )
                                    Text(
                                        text = if (isEnglish) "Show contextual Ya/Ba/Ra-phala keys after consonants"
                                               else "ব্যঞ্জনবর্ণের পর নিচের সারিতে য-ফলা, ব-ফলা ও র-ফলা দেখাবে",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                LekhaniSwitch(
                                    checked = gboardDynamicPhalaRow,
                                    onCheckedChange = {
                                        gboardDynamicPhalaRow = it
                                        prefs.gboardDynamicPhalaRow = it
                                    }
                                )
                            }
                        }
                    }

                    // Bengali Smart Input (Layout Overrides)
                    BengaliSmartInputSection(
                        layout = LekhaniLayoutType.GBOARD,
                        prefs = prefs,
                        isEnglish = isEnglish
                    )

                    // Layout Specific Overrides
                    LayoutOverrideSection(
                        layout = LekhaniLayoutType.GBOARD,
                        prefs = prefs,
                        isEnglish = isEnglish
                    )
    }
}

/**
 * Dedicated settings dialog for English (QWERTY) layout.
 */
@Composable
fun EnglishSettingsDialog(
    prefs: KeyboardPreferences,
    isEnglish: Boolean = false,
    onDismiss: () -> Unit
) {
    var englishAutoCapitalize by remember { mutableStateOf(prefs.englishAutoCapitalize) }
    var englishPredictiveSuggestions by remember { mutableStateOf(prefs.englishPredictiveSuggestions) }
    var englishAutocorrect by remember { mutableStateOf(prefs.isAutocorrectActive(LekhaniLayoutType.ENGLISH)) }

    LayoutSettingsScaffold(
        title = if (isEnglish) "English (QWERTY) Settings" else "ইংরেজি (QWERTY) সেটিংস",
        subtitle = if (isEnglish) "Alphanumeric & password entry" else "ইংরেজি টাইপিং ও টেক্সট এন্ট্রি",
        isEnglish = isEnglish,
        onDismiss = onDismiss,
    ) {
        LayoutKeymapPreviewCard(
            layout = LekhaniLayoutType.ENGLISH,
            isEnglish = isEnglish,
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            )
        ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // Auto-Capitalization
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        text = if (isEnglish) "Auto-Capitalization" else "স্বয়ংক্রিয় ক্যাপিটালাইজেশন",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                                    )
                                    Text(
                                        text = if (isEnglish) "Capitalize the first letter of sentences"
                                               else "প্রতিটি বাক্যের প্রথম অক্ষর স্বয়ংক্রিয়ভাবে বড় হাতের করবে",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                LekhaniSwitch(
                                    checked = englishAutoCapitalize,
                                    onCheckedChange = {
                                        englishAutoCapitalize = it
                                        prefs.englishAutoCapitalize = it
                                    }
                                )
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                            // Predictive Suggestions
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        text = if (isEnglish) "Predictive Suggestions" else "শব্দ সাজেশন্স",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                                    )
                                    Text(
                                        text = if (isEnglish) "Show word suggestions while typing"
                                               else "ইংরেজি লেখার সময় পরবর্তী সম্ভাব্য শব্দ ও সাজেশন দেখাবে",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                LekhaniSwitch(
                                    checked = englishPredictiveSuggestions,
                                    onCheckedChange = {
                                        englishPredictiveSuggestions = it
                                        prefs.englishPredictiveSuggestions = it
                                    }
                                )
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                            // Auto-correct on Spacebar
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        text = if (isEnglish) "Auto-correct on Spacebar" else "স্পেসবারে অটো-কারেক্ট",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                                    )
                                    Text(
                                        text = if (isEnglish) "Automatically replace typos on space (Banglish words stay safe)"
                                               else "টাইপো হলে স্পেসবারে ঠিক করবে (বাংলিশ শব্দ অপরিবর্তিত থাকবে)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                LekhaniSwitch(
                                    checked = englishAutocorrect,
                                    onCheckedChange = {
                                        englishAutocorrect = it
                                        prefs.setAutocorrectOverride(
                                            LekhaniLayoutType.ENGLISH,
                                            if (it) KeyboardPreferences.SettingOverride.ALWAYS_ON
                                            else KeyboardPreferences.SettingOverride.ALWAYS_OFF
                                        )
                                    }
                                )
                            }
                        }
                    }

                    // Layout Specific Overrides
                    LayoutOverrideSection(
                        layout = LekhaniLayoutType.ENGLISH,
                        prefs = prefs,
                        isEnglish = isEnglish
                    )
    }
}

