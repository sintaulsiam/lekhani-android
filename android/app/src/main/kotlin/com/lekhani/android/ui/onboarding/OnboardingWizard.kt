package com.lekhani.android.ui.onboarding

import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.lekhani.android.data.settings.KeyboardPreferences
import com.lekhani.android.ffi.LekhaniLayoutType
import com.lekhani.android.model.LayoutRegistry
import com.lekhani.android.theme.ThemeRegistry
import com.lekhani.android.ui.components.LekhaniBrandLogo
import com.lekhani.android.ui.components.LekhaniSwitch
import com.lekhani.android.ui.theme.LiveKeyboardMiniPreview

@Composable
fun OnboardingWizard(
    keyboardPrefs: KeyboardPreferences,
    onOpenImeSettings: () -> Unit,
    onOpenImePicker: () -> Unit,
    onThemeChanged: (String) -> Unit,
    onFinish: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var step by remember { mutableIntStateOf(0) }
    var isEnglish by remember { mutableStateOf(keyboardPrefs.uiLanguage == "en") }
    var imeStatus by remember { mutableStateOf(queryImeStatus(context)) }

    val dpsPrefsInit = remember(context) {
        com.lekhani.android.data.settings.LekhaniPrefsProvider.getDevicePrefs(context)
    }
    val initialEnabledLayouts = remember(dpsPrefsInit) {
        LayoutRegistry.parseEnabledLayouts(dpsPrefsInit.getString(LayoutRegistry.PREF_ENABLED_LAYOUTS, null))
    }
    val initialActiveLayout = remember(dpsPrefsInit, initialEnabledLayouts) {
        dpsPrefsInit.getString(LayoutRegistry.PREF_ACTIVE_LAYOUT, null)
            ?.let { runCatching { LekhaniLayoutType.valueOf(it) }.getOrNull() }
            ?.takeIf { initialEnabledLayouts.contains(it) }
            ?: initialEnabledLayouts.firstOrNull()
            ?: LekhaniLayoutType.LPS_PHONETIC
    }
    var selectedPrimaryLayout by remember { mutableStateOf(initialActiveLayout) }
    var extraEnabledLayouts by remember {
        mutableStateOf(initialEnabledLayouts.filter { it != initialActiveLayout }.toSet())
    }
    var useClassicMode by remember {
        mutableStateOf(
            if (keyboardPrefs.hasCompletedOnboarding) keyboardPrefs.lpsClassicMode
            else keyboardPrefs.isLowRamDevice
        )
    }
    var selectedThemeId by remember { mutableStateOf(keyboardPrefs.themeId) }
    var selectedHeightScale by remember { mutableStateOf(keyboardPrefs.heightScale) }
    var numberRow by remember { mutableStateOf(keyboardPrefs.showDedicatedNumberRow) }
    var haptic by remember { mutableStateOf(keyboardPrefs.hapticEnabled) }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                imeStatus = queryImeStatus(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        // System IME picker is a dialog (does not trigger ON_RESUME on close); observe Secure settings directly
        val settingsObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                imeStatus = queryImeStatus(context)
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

    fun applyAndFinish() {
        val dpsPrefs = com.lekhani.android.data.settings.LekhaniPrefsProvider.getDevicePrefs(context)
        val baseEnabled = (listOf(selectedPrimaryLayout) + extraEnabledLayouts.toList()).distinct()

        dpsPrefs.edit()
            .putString(LayoutRegistry.PREF_ENABLED_LAYOUTS, LayoutRegistry.serializeEnabledLayouts(baseEnabled))
            .putString(LayoutRegistry.PREF_ACTIVE_LAYOUT, selectedPrimaryLayout.name)
            .apply()

        keyboardPrefs.lpsClassicMode = useClassicMode
        keyboardPrefs.pureAvroMode = useClassicMode
        keyboardPrefs.themeId = selectedThemeId
        keyboardPrefs.heightScale = selectedHeightScale
        keyboardPrefs.showDedicatedNumberRow = numberRow
        keyboardPrefs.hapticEnabled = haptic
        keyboardPrefs.hasCompletedOnboarding = true
        onThemeChanged(selectedThemeId)
        onFinish()
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            // Top bar: step indicator + Skip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val bnStep = when (step) { 0 -> "১"; 1 -> "২"; 2 -> "৩"; else -> "৪" }
                Text(
                    text = if (isEnglish) "Step ${step + 1} of 4" else "ধাপ $bnStep / ৪",
                    style = MaterialTheme.typography.labelLarge.copy(
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                )
                TextButton(onClick = {
                    keyboardPrefs.hasCompletedOnboarding = true
                    onFinish()
                }) {
                    Text(text = if (isEnglish) "Skip" else "এড়িয়ে যান")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (i in 0..3) {
                    val active = i == step
                    val completed = i < step
                    Box(
                        modifier = Modifier
                            .weight(if (active) 1.6f else 1f)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    active -> MaterialTheme.colorScheme.primary
                                    completed -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                    else -> MaterialTheme.colorScheme.surfaceContainerHighest
                                }
                            )
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        if (targetState > initialState) {
                            (slideInHorizontally { it / 3 } + fadeIn()) togetherWith
                                (slideOutHorizontally { -it / 3 } + fadeOut())
                        } else {
                            (slideInHorizontally { -it / 3 } + fadeIn()) togetherWith
                                (slideOutHorizontally { it / 3 } + fadeOut())
                        }
                    },
                    label = "onboarding_step"
                ) { currentStep ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        when (currentStep) {
                            0 -> StepWelcome(
                                isEnglish = isEnglish,
                                onSelectLanguage = { en ->
                                    isEnglish = en
                                    keyboardPrefs.uiLanguage = if (en) "en" else "bn"
                                }
                            )
                            1 -> StepActivate(
                                isEnglish = isEnglish,
                                isEnabled = imeStatus.first,
                                isActive = imeStatus.second,
                                onEnableClick = onOpenImeSettings,
                                onSelectClick = {
                                    onOpenImePicker()
                                    imeStatus = queryImeStatus(context)
                                }
                            )
                            2 -> StepLayoutAndMode(
                                isEnglish = isEnglish,
                                selectedLayout = selectedPrimaryLayout,
                                onSelectLayout = { picked ->
                                    selectedPrimaryLayout = picked
                                    extraEnabledLayouts = extraEnabledLayouts - picked
                                },
                                extraEnabledLayouts = extraEnabledLayouts,
                                onToggleExtraLayout = { layout ->
                                    extraEnabledLayouts = if (layout in extraEnabledLayouts) {
                                        extraEnabledLayouts - layout
                                    } else {
                                        extraEnabledLayouts + layout
                                    }
                                },
                                useClassicMode = useClassicMode,
                                onToggleClassic = { useClassicMode = it }
                            )
                            else -> StepPersonalize(
                                isEnglish = isEnglish,
                                keyboardPrefs = keyboardPrefs,
                                selectedThemeId = selectedThemeId,
                                onSelectTheme = {
                                    selectedThemeId = it
                                    keyboardPrefs.themeId = it
                                    onThemeChanged(it)
                                },
                                selectedHeightScale = selectedHeightScale,
                                onSelectHeight = {
                                    selectedHeightScale = it
                                    keyboardPrefs.heightScale = it
                                },
                                numberRow = numberRow,
                                onToggleNumberRow = {
                                    numberRow = it
                                    keyboardPrefs.showDedicatedNumberRow = it
                                },
                                haptic = haptic,
                                onToggleHaptic = { haptic = it }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (step > 0) {
                    OutlinedButton(
                        onClick = { step -= 1 },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(text = if (isEnglish) "Back" else "পিছনে")
                    }
                }
                Button(
                    onClick = {
                        if (step < 3) {
                            step += 1
                        } else {
                            applyAndFinish()
                        }
                    },
                    modifier = Modifier.weight(if (step > 0) 1.5f else 1f),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        text = when {
                            step < 3 -> if (isEnglish) "Continue" else "পরবর্তী"
                            else -> if (isEnglish) "Finish Setup" else "সেটআপ সম্পন্ন করুন"
                        },
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun WizardHeader(
    icon: ImageVector,
    title: String,
    subtitle: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(52.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun StepWelcome(
    isEnglish: Boolean,
    onSelectLanguage: (Boolean) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LekhaniBrandLogo(size = 52.dp)
        Text(
            text = if (isEnglish) "Welcome to Lekhani" else "লেখনী কীবোর্ডে স্বাগতম",
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
        )
        Text(
            text = if (isEnglish) {
                "Fast, intelligent Bengali & English typing that runs 100% offline on your device."
            } else {
                "দ্রুত ও নির্ভুল বাংলা-ইংরেজি টাইপিং, যা শতভাগ অফলাইনে আপনার ডিভাইসেই চলে।"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (isEnglish) "Interface Language" else "ইন্টারফেস ভাষা",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf(false to "বাংলা", true to "English").forEach { (en, label) ->
                    val selected = isEnglish == en
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                        border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectLanguage(en) }
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Shield,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Text(
                text = if (isEnglish) {
                    "Zero telemetry. Keystrokes, clipboard entries, and learned words never leave your phone."
                } else {
                    "কোনো তথ্য সংগ্রহ করা হয় না। আপনার টাইপিং, ক্লিপবোর্ড ও শেখা শব্দ ডিভাইসেই সুরক্ষিত থাকে।"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun StepActivate(
    isEnglish: Boolean,
    isEnabled: Boolean,
    isActive: Boolean,
    onEnableClick: () -> Unit,
    onSelectClick: () -> Unit,
) {
    WizardHeader(
        icon = Icons.Filled.Keyboard,
        title = if (isEnglish) "Activate Lekhani" else "কীবোর্ড সক্রিয় করুন",
        subtitle = if (isEnglish) {
            "Enable Lekhani in Android settings and select it as your active keyboard."
        } else {
            "অ্যান্ড্রয়েড সেটিংস থেকে লেখনী চালু করুন এবং সক্রিয় কীবোর্ড হিসেবে নির্বাচন করুন।"
        }
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                    text = if (isEnglish) "1. Enable in System Settings" else "১. সিস্টেম সেটিংস থেকে চালু করুন",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                )
                Text(
                    text = if (isEnabled) {
                        if (isEnglish) "Enabled" else "চালু আছে"
                    } else {
                        if (isEnglish) "Tap Enable and turn on Lekhani Keyboard" else "চালু করুন বোতামে ট্যাপ করে লেখনী অন করুন"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (isEnabled) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            } else {
                FilledTonalButton(onClick = onEnableClick) {
                    Text(if (isEnglish) "Enable" else "চালু করুন")
                }
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = if (isEnglish) "2. Select Active Keyboard" else "২. সক্রিয় কীবোর্ড নির্বাচন করুন",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                    )
                    Text(
                        text = if (isActive) {
                            if (isEnglish) "Active" else "সক্রিয় আছে"
                        } else {
                            if (isEnglish) "Switch input method / Current keyboard to Lekhani" else "ইনপুট মেথড বা বর্তমান কীবোর্ড হিসেবে লেখনী বেছে নিন"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (isActive) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                } else {
                    FilledTonalButton(
                        onClick = onSelectClick,
                        enabled = isEnabled
                    ) {
                        Text(if (isEnglish) "Select" else "বেছে নিন")
                    }
                }
            }
            if (isEnabled && !isActive) {
                TextButton(
                    onClick = onEnableClick,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text(
                        text = if (isEnglish) {
                            "Picker didn't open? Open Current Keyboard Settings"
                        } else {
                            "পিকার না এলে সিস্টেম কীবোর্ড সেটিংস খুলুন"
                        },
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun StepLayoutAndMode(
    isEnglish: Boolean,
    selectedLayout: LekhaniLayoutType,
    onSelectLayout: (LekhaniLayoutType) -> Unit,
    extraEnabledLayouts: Set<LekhaniLayoutType>,
    onToggleExtraLayout: (LekhaniLayoutType) -> Unit,
    useClassicMode: Boolean,
    onToggleClassic: (Boolean) -> Unit,
) {
    WizardHeader(
        icon = Icons.Filled.Translate,
        title = if (isEnglish) "Choose Bengali Style" else "বাংলা লেখার ধরন বেছে নিন",
        subtitle = if (isEnglish) {
            "Pick your primary layout and whether to use Smart AI or fast Classic rules."
        } else {
            "আপনার পছন্দের বাংলা লেআউট এবং স্মার্ট AI বা দ্রুত ক্লাসিক মোড বেছে নিন।"
        }
    )

    val layoutOptions = listOf(
        LekhaniLayoutType.LPS_PHONETIC,
        LekhaniLayoutType.AVRO,
        LekhaniLayoutType.PROBAHO,
        LekhaniLayoutType.NATIONAL,
        LekhaniLayoutType.PROBHAT,
        LekhaniLayoutType.GBOARD,
    )

    val supportsPhoneticModes =
        selectedLayout == LekhaniLayoutType.AVRO || selectedLayout == LekhaniLayoutType.LPS_PHONETIC

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        layoutOptions.chunked(2).forEach { rowItems ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowItems.forEach { layout ->
                    val selected = layout == selectedLayout
                    val title = if (isEnglish) LayoutRegistry.getEnglishName(layout) else LayoutRegistry.getBengaliName(layout)
                    val desc = LayoutRegistry.getDescription(layout, isEnglish)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelectLayout(layout) }
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = title,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            if (layout == LekhaniLayoutType.LPS_PHONETIC) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = if (isEnglish) "Recommended" else "প্রস্তাবিত",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = desc,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 16.sp),
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    AnimatedVisibility(visible = supportsPhoneticModes) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (isEnglish) "Phonetic Engine Mode" else "ফোনেটিক ইঞ্জিন মোড",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        false to (if (isEnglish) "Smart (AI)" else "স্মার্ট (AI)"),
                        true to (if (isEnglish) "Classic (Fast)" else "ক্লাসিক (দ্রুত)")
                    ).forEach { (classic, label) ->
                        val active = useClassicMode == classic
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onToggleClassic(classic) }
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Optional extra layouts to include in the spacebar switcher
    val secondaryChoices = (listOf(LekhaniLayoutType.ENGLISH) + layoutOptions)
        .filter { it != selectedLayout }
        .distinct()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = if (isEnglish) "Also enable in switcher" else "সুইচারে আরও যোগ করুন",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            secondaryChoices.forEach { layout ->
                val isOn = layout in extraEnabledLayouts
                val chipLabel = if (isEnglish) {
                    LayoutRegistry.getEnglishName(layout)
                } else {
                    LayoutRegistry.getBengaliName(layout)
                }
                Surface(
                    shape = CircleShape,
                    color = if (isOn) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceContainerLow,
                    border = if (isOn) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onToggleExtraLayout(layout) },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (isOn) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                        Text(
                            text = chipLabel,
                            fontSize = 12.sp,
                            fontWeight = if (isOn) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (isOn) MaterialTheme.colorScheme.onPrimaryContainer
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StepPersonalize(
    isEnglish: Boolean,
    keyboardPrefs: KeyboardPreferences,
    selectedThemeId: String,
    onSelectTheme: (String) -> Unit,
    selectedHeightScale: Float,
    onSelectHeight: (Float) -> Unit,
    numberRow: Boolean,
    onToggleNumberRow: (Boolean) -> Unit,
    haptic: Boolean,
    onToggleHaptic: (Boolean) -> Unit,
) {
    WizardHeader(
        icon = Icons.Filled.Tune,
        title = if (isEnglish) "Personalize Your Keyboard" else "কীবোর্ড সাজিয়ে নিন",
        subtitle = if (isEnglish) {
            "Pick a theme, keyboard height, and tactile preferences. You can change these anytime."
        } else {
            "থিম, উচ্চতা ও ভাইব্রেশন ঠিক করুন। পরে যেকোনো সময় সেটিংস থেকে পরিবর্তন করতে পারবেন।"
        }
    )

    val context = LocalContext.current
    val activePreviewTheme = remember(selectedThemeId) {
        if (selectedThemeId == keyboardPrefs.themeId) {
            com.lekhani.android.ime.ThemeSyncController.resolveActiveTheme(context, keyboardPrefs)
        } else {
            ThemeRegistry.resolveTheme(context, selectedThemeId)
        }
    }
    LiveKeyboardMiniPreview(
        theme = activePreviewTheme,
        isEnglish = isEnglish,
        prefs = keyboardPrefs,
    )

    val themes = listOf(
        ThemeRegistry.ID_MATERIAL_YOU to (if (isEnglish) "Material You" else "ম্যাটেরিয়াল ইউ"),
        ThemeRegistry.ID_FLOW_TEAL to (if (isEnglish) "Flow Teal" else "ফ্লো টিল"),
        ThemeRegistry.ID_DAYLIGHT_LIGHT to (if (isEnglish) "Daylight" else "ডেলাইট"),
        ThemeRegistry.ID_OLED_BLACK to (if (isEnglish) "OLED Black" else "অ্যামোলেড"),
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text(
                    text = if (isEnglish) "Theme" else "থিম",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                themes.forEach { (id, label) ->
                    val selected = selectedThemeId == id
                    val resolved = remember(id) { ThemeRegistry.resolveTheme(context, id) }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                        border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectTheme(id) }
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(Color(resolved.backgroundColor)),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(Color(resolved.accentColor))
                                )
                            }
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (isEnglish) "Keyboard Height" else "কীবোর্ডের উচ্চতা",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
            )
            val heights = listOf(
                0.88f to (if (isEnglish) "Compact" else "ছোট"),
                1.00f to (if (isEnglish) "Standard" else "মাঝারি"),
                1.12f to (if (isEnglish) "Tall" else "বড়"),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                heights.forEach { (scale, label) ->
                    val selected = kotlin.math.abs(selectedHeightScale - scale) < 0.04f
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectHeight(scale) }
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isEnglish) "Dedicated Number Row" else "উপরে আলাদা সংখ্যা সারি",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    modifier = Modifier.weight(1f).padding(end = 12.dp)
                )
                LekhaniSwitch(checked = numberRow, onCheckedChange = onToggleNumberRow)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isEnglish) "Keypress Vibration" else "কী চাপলে ভাইব্রেশন",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    modifier = Modifier.weight(1f).padding(end = 12.dp)
                )
                LekhaniSwitch(checked = haptic, onCheckedChange = onToggleHaptic)
            }
        }
    }

    var testTyping by remember { mutableStateOf("") }
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = if (isEnglish) "Try your keyboard" else "কীবোর্ড পরীক্ষা করুন",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
            )
            androidx.compose.material3.OutlinedTextField(
                value = testTyping,
                onValueChange = { testTyping = it },
                placeholder = {
                    Text(
                        if (isEnglish) "Tap here and type a word..."
                        else "এখানে ট্যাপ করে লিখে দেখুন..."
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private fun queryImeStatus(context: Context): Pair<Boolean, Boolean> {
    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        ?: return Pair(false, false)
    val enabled = imm.enabledInputMethodList.any { it.packageName == context.packageName }
    val activeId = android.provider.Settings.Secure.getString(
        context.contentResolver,
        android.provider.Settings.Secure.DEFAULT_INPUT_METHOD
    ) ?: ""
    val isActive = activeId.startsWith("${context.packageName}/")
    return Pair(enabled, isActive)
}
